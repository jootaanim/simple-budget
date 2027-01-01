package com.jootaanim.budgetlog

import android.content.DialogInterface
import android.graphics.BitmapFactory
import android.net.Uri
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 일괄 검토 화면의 영수증 한 장 — OCR 결과를 사용자가 고칠 수 있도록 가변 상태로 들고 있는다. */
data class ReceiptDraft(
    val id: String,
    val thumbPath: String = "",
    val amount: Long? = null,
    val merchant: String = "",
    val date: LocalDate = LocalDate.now(),
    val categoryId: String = "food",
    val type: TxType = TxType.EXPENSE,
    val checked: Boolean = true,
    val failed: Boolean = false,
    val rawText: String = "",
)

// ───────────────────────── 상태 조작 (테스트에서 바로 호출) ─────────────────────────

internal fun MainActivity.defaultCategoryIdFor(type: TxType): String {
    val pool = store.categoriesOf(type)
    val preferred = if (type == TxType.INCOME) "salary" else "food"
    return (pool.firstOrNull { it.id == preferred } ?: pool.firstOrNull())?.id ?: "other"
}

/**
 * OCR 줄 목록 하나를 검토용 초안으로 만든다. lines 가 null 이면 인식 실패 항목(미체크·주의 표시).
 */
internal fun MainActivity.buildReceiptDraft(lines: List<String>?, thumbPath: String = ""): ReceiptDraft {
    val id = "rd_" + (++receiptDraftSeq) + "_" + System.nanoTime().toString(36).takeLast(4)
    val base = ReceiptDraft(id = id, thumbPath = thumbPath, date = LocalDate.now(), categoryId = defaultCategoryIdFor(TxType.EXPENSE))
    if (lines == null) {
        return base.copy(amount = null, merchant = "", checked = false, failed = true, rawText = "")
    }
    val text = lines.joinToString("\n")
    val data = ReceiptParser.parse(lines)
    val amount = data.amount?.takeIf { it in 1..MAX_RECEIPT_INPUT_AMOUNT }
    val pool = store.categoriesOf(TxType.EXPENSE)
    val suggested = ReceiptParser.suggestCategoryId(data.merchant, text, pool.map { it.id to categoryName(it) })
    val catId = suggested?.takeIf { id2 -> pool.any { it.id == id2 } } ?: base.categoryId
    return base.copy(
        amount = amount,
        merchant = data.merchant?.take(60).orEmpty(),
        date = data.date ?: LocalDate.now(),
        categoryId = catId,
        type = TxType.EXPENSE,
        checked = amount != null,
        failed = amount == null,
        rawText = text,
    )
}

/**
 * OCR 결과 묶음으로 일괄 검토 화면을 연다. 실제 OCR 경로도 사진마다 [buildReceiptDraft] 로 하나씩 더한다.
 */
internal fun MainActivity.startReceiptBatch(linesList: List<List<String>?>, thumbs: List<String> = emptyList()) {
    clearReceiptDrafts()
    for ((i, lines) in linesList.withIndex()) {
        receiptDrafts.add(buildReceiptDraft(lines, thumbs.getOrElse(i) { "" }))
    }
    receiptBatchRunning = false
    receiptBatchProgress = ""
    receiptNotice = false
    tab = MainActivity.TAB_ADD
    sub = MainActivity.SUB_RECEIPT_BATCH
    render()
}

/** 초안을 비우고 캐시에 만든 썸네일 파일도 함께 정리한다. */
internal fun MainActivity.clearReceiptDrafts() {
    for (d in receiptDrafts) {
        if (d.thumbPath.isNotBlank()) runCatching { java.io.File(d.thumbPath).delete() }
    }
    receiptDrafts.clear()
}

internal fun MainActivity.replaceReceiptDraft(updated: ReceiptDraft) {
    val i = receiptDrafts.indexOfFirst { it.id == updated.id }
    if (i >= 0) receiptDrafts[i] = updated
}

internal fun MainActivity.toggleReceiptDraft(id: String) {
    val i = receiptDrafts.indexOfFirst { it.id == id }
    if (i < 0) return
    receiptDrafts[i] = receiptDrafts[i].copy(checked = !receiptDrafts[i].checked)
    render()
}

internal fun MainActivity.removeReceiptDraft(id: String) {
    receiptDrafts.removeAll { it.id == id }
    render()
}

internal fun MainActivity.validCheckedDrafts(): List<ReceiptDraft> =
    receiptDrafts.filter { it.checked && it.amount != null && it.amount > 0L }

internal fun MainActivity.batchTotal(): Long = validCheckedDrafts().sumOf { it.amount ?: 0L }

/** 체크된(그리고 금액이 있는) 영수증을 한 번에 저장한다. */
internal fun MainActivity.registerCheckedReceiptDrafts(): Int {
    if (receiptBatchRunning) {
        toast(getString(R.string.receipt_batch_wait))
        return 0
    }
    val targets = validCheckedDrafts()
    if (targets.isEmpty()) {
        toast(getString(R.string.receipt_batch_none))
        return 0
    }
    val now = System.currentTimeMillis()
    for ((i, d) in targets.withIndex()) {
        val type = d.type
        val catId = if (type == TxType.TRANSFER) {
            ""
        } else {
            val pool = store.categoriesOf(type)
            if (pool.any { it.id == d.categoryId }) d.categoryId else defaultCategoryIdFor(type)
        }
        store.addTransaction(
            Transaction(
                id = store.newId(),
                type = type,
                amount = d.amount ?: continue,
                categoryId = catId,
                method = "card",
                memo = d.merchant.trim(),
                date = d.date.toString(),
                createdAt = now + i,
            )
        )
    }
    clearReceiptDrafts()
    receiptBatchProgress = ""
    receiptBatchRunning = false
    sub = null
    tab = MainActivity.TAB_CALENDAR
    val today = LocalDate.now()
    selectedDate = today
    val p = store.periodForDate(today)
    viewYear = p.year
    viewMonth = p.month
    receiptNotice = false
    render()
    toast(getString(R.string.receipt_batch_registered, targets.size))
    return targets.size
}

// ───────────────────────── 여러 장 선택 → 순차 온디바이스 OCR ─────────────────────────

internal fun MainActivity.startReceiptBatchFromUris(uris: List<Uri>) {
    clearReceiptDrafts()
    receiptBatchRunning = true
    receiptBatchProgress = getString(R.string.receipt_batch_progress, 0, uris.size)
    receiptNotice = false
    tab = MainActivity.TAB_ADD
    sub = MainActivity.SUB_RECEIPT_BATCH
    render()
    val app = this
    receiptScope.launch {
        for ((i, uri) in uris.withIndex()) {
            receiptBatchProgress = app.getString(R.string.receipt_batch_progress, i + 1, uris.size)
            if (app.sub == MainActivity.SUB_RECEIPT_BATCH) app.render()
            val pair: Pair<List<String>?, String> = try {
                val loader = app.receiptBatchLoader
                if (loader != null) {
                    loader(uri)
                } else {
                    withContext(Dispatchers.Default) {
                        val bmp = decodeReceiptBitmap(app, uri)
                        if (bmp == null) {
                            null to ""
                        } else {
                            try {
                                val thumb = saveReceiptThumb(app, bmp)
                                val lines = try {
                                    app.receiptOcrEngine.recognize(bmp)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    null
                                }
                                lines to thumb
                            } finally {
                                bmp.recycle()
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null to ""
            }
            if (app.sub != MainActivity.SUB_RECEIPT_BATCH) return@launch
            app.receiptDrafts.add(app.buildReceiptDraft(pair.first, pair.second))
            app.render()
        }
        app.receiptBatchRunning = false
        app.receiptBatchProgress = ""
        if (app.sub == MainActivity.SUB_RECEIPT_BATCH) app.render()
    }
}

// ───────────────────────── 화면 ─────────────────────────

internal fun MainActivity.buildReceiptBatchScreen(): View {
    val root = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16f), dp(2f), dp(16f), dp(10f))
        tag = "receipt_batch_screen"
    }

    // ── 상단: 뒤로 + 제목 + 진행률
    val top = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, 0, 0, dp(8f))
    }
    val back = TextView(this).apply {
        text = "‹"
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
        setTextColor(col(R.color.text_primary))
        background = rippleBg(col(R.color.card), 14f)
        isClickable = true
        isFocusable = true
        contentDescription = getString(R.string.back_desc)
        tag = "batch_back"
        layoutParams = LinearLayout.LayoutParams(dp(40f), dp(40f))
        setOnClickListener {
            if (receiptBatchRunning) {
                toast(getString(R.string.receipt_batch_wait))
            } else {
                clearReceiptDrafts()
                receiptBatchProgress = ""
                tab = MainActivity.TAB_ADD
                sub = null
                render()
            }
        }
    }
    top.addView(back)
    val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    titleCol.addView(
        styledText(getString(R.string.receipt_batch_title), 16f, col(R.color.text_primary), bold = true).apply {
            tag = "batch_title"
        }
    )
    val progressText = if (receiptBatchRunning) receiptBatchProgress else ""
    if (progressText.isNotEmpty()) {
        titleCol.addView(
            styledText(progressText, 12f, col(R.color.brand), bold = true).apply {
                setPadding(0, dp(2f), 0, 0)
                tag = "batch_progress"
            },
            LinearLayout.LayoutParams(MATCH, WRAP)
        )
    }
    top.addView(titleCol, LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(10f) })
    root.addView(top, LinearLayout.LayoutParams(MATCH, WRAP))

    // ── 목록 (스크롤)
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "batch_scroll"
    }
    val listCol = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "batch_list"
    }
    scroll.addView(listCol, FrameLayout.LayoutParams(MATCH, WRAP))
    root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f })

    if (receiptDrafts.isEmpty()) {
        val emptyBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = cardBackground(22f)
            setPadding(dp(20f), dp(28f), dp(20f), dp(28f))
            tag = "batch_empty"
        }
        val msg = if (receiptBatchRunning) getString(R.string.receipt_batch_progress, 0, 0) else getString(R.string.receipt_batch_empty)
        emptyBox.addView(
            styledText(getString(R.string.receipt_batch_analyzing), 14f, col(R.color.text_primary), bold = true).apply {
                gravity = Gravity.CENTER
                tag = "batch_empty_title"
            },
            LinearLayout.LayoutParams(MATCH, WRAP)
        )
        if (receiptBatchRunning && receiptBatchProgress.isNotEmpty()) {
            emptyBox.addView(
                styledText(receiptBatchProgress, 12.5f, col(R.color.brand), bold = true).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(6f), 0, 0)
                    tag = "batch_progress_big"
                },
                LinearLayout.LayoutParams(MATCH, WRAP)
            )
        } else if (!receiptBatchRunning) {
            emptyBox.addView(
                styledText(msg, 12.5f, col(R.color.text_secondary)).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(6f), 0, 0)
                    tag = "batch_empty_msg"
                },
                LinearLayout.LayoutParams(MATCH, WRAP)
            )
        }
        listCol.addView(emptyBox, LinearLayout.LayoutParams(MATCH, WRAP))
    } else {
        for (d in receiptDrafts) {
            listCol.addView(
                buildDraftCard(d),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) },
            )
        }
    }

    // ── 하단: 합계 + 일괄 등록
    val bottom = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(6f), 0, 0)
        tag = "batch_bottom"
    }
    val checkedValid = validCheckedDrafts()
    val totalText = if (receiptBatchRunning) getString(R.string.receipt_batch_analyzing)
    else getString(R.string.receipt_batch_total, money(batchTotal()))
    bottom.addView(
        styledText(totalText, 13f, col(R.color.text_secondary), bold = true).apply {
            gravity = Gravity.CENTER
            tag = "batch_total"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6f) }
    )
    val registerText = getString(R.string.receipt_batch_register, checkedValid.size)
    val register = pillButton(
        registerText,
        if (checkedValid.isEmpty() || receiptBatchRunning) col(R.color.text_muted) else col(R.color.white),
        if (checkedValid.isEmpty() || receiptBatchRunning) col(R.color.fill) else col(R.color.brand),
        tag = "batch_register", heightDp = 46f, radiusDp = 16f, sizeSp = 15f,
    )
    register.layoutParams = LinearLayout.LayoutParams(MATCH, dp(46f))
    register.setOnClickListener { registerCheckedReceiptDrafts() }
    bottom.addView(register)
    root.addView(bottom, LinearLayout.LayoutParams(MATCH, WRAP))

    return root
}

private fun MainActivity.buildDraftCard(d: ReceiptDraft): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = cardBackground(18f)
        setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
        tag = "draft_card_${d.id}"
        isClickable = true
        isFocusable = true
        setOnClickListener { showReceiptDraftEditDialog(d.id) }
    }

    // 포함 체크 (기본 ON, 인식 실패는 OFF)
    val check = TextView(this).apply {
        text = if (d.checked) "✓" else ""
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setTextColor(col(R.color.white))
        typeface = boldTypeface()
        includeFontPadding = false
        contentDescription = getString(R.string.receipt_select_desc)
        background = if (d.checked) circleDrawable(col(R.color.brand))
        else circleDrawable(col(R.color.card), 1.5f, if (d.failed) col(R.color.red_now) else col(R.color.card_stroke))
        isClickable = true
        isFocusable = true
        tag = "draft_check_${d.id}"
        layoutParams = LinearLayout.LayoutParams(dp(24f), dp(24f))
        setOnClickListener { toggleReceiptDraft(d.id) }
    }
    card.addView(check)

    // 원본 영수증 썸네일
    val thumb = ImageView(this).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = rounded(col(R.color.fill), 8f)
        clipToOutline = true
        contentDescription = getString(R.string.receipt_thumbnail_desc)
        tag = "draft_thumb_${d.id}"
    }
    if (d.thumbPath.isNotBlank()) {
        val bmp = runCatching { BitmapFactory.decodeFile(d.thumbPath) }.getOrNull()
        if (bmp != null) thumb.setImageBitmap(bmp)
    }
    card.addView(thumb, LinearLayout.LayoutParams(dp(42f), dp(54f)).apply { leftMargin = dp(8f) })

    // 금액 · 가맹점 · 날짜/카테고리
    val mid = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "draft_info_${d.id}"
    }
    if (d.amount != null) {
        mid.addView(
            styledText(money(d.amount), 16f, col(R.color.text_primary), bold = true).apply {
                maxLines = 1
                tag = "draft_amount_text_${d.id}"
            },
            LinearLayout.LayoutParams(MATCH, WRAP)
        )
    } else {
        mid.addView(
            styledText(getString(R.string.receipt_amount_missing), 13f, col(R.color.red_deep), bold = true).apply {
                maxLines = 1
                tag = "draft_amount_text_${d.id}"
            },
            LinearLayout.LayoutParams(MATCH, WRAP)
        )
    }
    val name = d.merchant.ifBlank { getString(R.string.receipt_no_merchant) }
    val catName = categoryName(store.categoryById(d.categoryId)).ifBlank { getString(R.string.cat_other) }
    mid.addView(
        styledText(name, 12f, col(R.color.text_primary), medium = true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(3f), 0, 0)
            tag = "draft_summary_${d.id}"
        },
        LinearLayout.LayoutParams(MATCH, WRAP)
    )
    mid.addView(
        styledText("${d.date} · $catName", 11f, col(R.color.text_secondary)).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(2f), 0, 0)
            tag = "draft_meta_${d.id}"
        },
        LinearLayout.LayoutParams(MATCH, WRAP)
    )
    if (d.failed) {
        mid.addView(
            styledText(getString(R.string.receipt_draft_failed_hint), 11f, col(R.color.red_deep)).apply {
                maxLines = 2
                setPadding(0, dp(3f), 0, 0)
                tag = "draft_warn_${d.id}"
            },
            LinearLayout.LayoutParams(MATCH, WRAP)
        )
    }
    card.addView(mid, LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(9f) })

    // 수정 · 삭제 버튼
    val edit = pillButton(
        getString(R.string.receipt_edit), col(R.color.text_secondary), col(R.color.fill),
        tag = "draft_edit_${d.id}", heightDp = 28f, radiusDp = 12f, sizeSp = 11.5f, hPadDp = 8f,
    )
    edit.setOnClickListener { showReceiptDraftEditDialog(d.id) }
    card.addView(edit, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(6f) })

    val remove = TextView(this).apply {
        text = "✕"
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setTextColor(col(R.color.text_secondary))
        includeFontPadding = false
        contentDescription = getString(R.string.receipt_remove_desc)
        background = rippleBg(col(R.color.fill), 12f)
        isClickable = true
        isFocusable = true
        tag = "draft_remove_${d.id}"
        layoutParams = LinearLayout.LayoutParams(dp(28f), dp(28f)).apply { leftMargin = dp(4f) }
        setOnClickListener { removeReceiptDraft(d.id) }
    }
    card.addView(remove)
    return card
}

// ───────────────────────── 개별 수정 다이얼로그 ─────────────────────────

internal fun MainActivity.showReceiptDraftEditDialog(id: String) {
    val draft = receiptDrafts.firstOrNull { it.id == id } ?: return
    var type = draft.type
    val poolFor = { t: TxType ->
        if (t == TxType.TRANSFER) emptyList() else store.categoriesOf(t)
    }
    var categoryId = draft.categoryId.let { cid ->
        val pool = poolFor(type)
        if (pool.any { it.id == cid }) cid else defaultCategoryIdFor(type)
    }

    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20f), dp(6f), dp(20f), dp(4f))
        tag = "draft_edit_form"
    }

    // 지출 / 수입 선택
    val typeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    val typeExpense = pillButton(
        getString(R.string.input_type_expense), col(R.color.white), col(R.color.brand),
        tag = "draft_type_expense", heightDp = 32f, radiusDp = 14f, sizeSp = 12.5f,
    )
    val typeIncome = pillButton(
        getString(R.string.input_type_income), col(R.color.white), col(R.color.brand),
        tag = "draft_type_income", heightDp = 32f, radiusDp = 14f, sizeSp = 12.5f,
    )
    val categoryHost = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "draft_categories"
    }

    fun refreshTypeChips() {
        typeExpense.background = rippleBg(
            if (type == TxType.EXPENSE) col(R.color.brand) else col(R.color.fill), 14f,
        )
        typeExpense.setTextColor(if (type == TxType.EXPENSE) col(R.color.white) else col(R.color.text_secondary))
        typeIncome.background = rippleBg(
            if (type == TxType.INCOME) col(R.color.brand) else col(R.color.fill), 14f,
        )
        typeIncome.setTextColor(if (type == TxType.INCOME) col(R.color.white) else col(R.color.text_secondary))
    }

    fun rebuildCategoryChips() {
        categoryHost.removeAllViews()
        val pool = poolFor(type)
        if (pool.isEmpty()) return
        if (pool.none { it.id == categoryId }) categoryId = defaultCategoryIdFor(type)
        categoryHost.addView(
            styledText(getString(R.string.receipt_category), 12f, col(R.color.text_secondary), bold = true).apply {
                setPadding(0, dp(8f), 0, dp(4f))
            }
        )
        val scroller = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val flow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        scroller.addView(flow, FrameLayout.LayoutParams(WRAP, WRAP))
        for (c in pool) {
            val selected = c.id == categoryId
            val color = Defaults.categoryColor(this, c.colorIndex)
            val chip = TextView(this).apply {
                text = categoryName(c)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setTextColor(if (selected) col(R.color.white) else col(R.color.text_primary))
                typeface = if (selected) boldTypeface() else mediumTypeface()
                includeFontPadding = false
                gravity = Gravity.CENTER
                background = rippleBg(
                    if (selected) color else col(R.color.card), 14f,
                    strokeWidthDp = if (selected) 0f else 1f, strokeColor = col(R.color.card_stroke),
                )
                isClickable = true
                isFocusable = true
                tag = "draft_cat_${c.id}"
                setPadding(dp(11f), 0, dp(11f), 0)
                minimumHeight = dp(30f)
                setOnClickListener {
                    categoryId = c.id
                    rebuildCategoryChips()
                }
            }
            flow.addView(chip, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(5f) })
        }
        categoryHost.addView(scroller, LinearLayout.LayoutParams(MATCH, WRAP))
    }

    typeRow.addView(typeExpense, LinearLayout.LayoutParams(0, dp(32f), 1f).apply { rightMargin = dp(6f) })
    typeRow.addView(typeIncome, LinearLayout.LayoutParams(0, dp(32f), 1f))
    col.addView(typeRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6f) })

    fun fieldLabel(text: String) = styledText(text, 12f, col(R.color.text_secondary), bold = true).apply {
        setPadding(0, dp(8f), 0, dp(4f))
    }

    col.addView(fieldLabel(getString(R.string.receipt_amount_hint)))
    val amountEdit = EditText(this).apply {
        hint = getString(R.string.receipt_amount_hint)
        inputType = InputType.TYPE_CLASS_NUMBER
        isSingleLine = true
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        setTextColor(col(R.color.text_primary))
        setHintTextColor(col(R.color.text_muted))
        includeFontPadding = false
        background = rounded(col(R.color.fill), 12f, 1f, col(R.color.card_stroke))
        setPadding(dp(12f), dp(9f), dp(12f), dp(9f))
        tag = "draft_amount"
        setText(draft.amount?.toString().orEmpty())
    }
    col.addView(amountEdit, LinearLayout.LayoutParams(MATCH, WRAP))

    col.addView(fieldLabel(getString(R.string.receipt_memo_hint)))
    val memoEdit = EditText(this).apply {
        hint = getString(R.string.receipt_memo_hint)
        isSingleLine = true
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        setTextColor(col(R.color.text_primary))
        setHintTextColor(col(R.color.text_muted))
        includeFontPadding = false
        background = rounded(col(R.color.fill), 12f, 1f, col(R.color.card_stroke))
        setPadding(dp(12f), dp(9f), dp(12f), dp(9f))
        tag = "draft_memo"
        setText(draft.merchant)
    }
    col.addView(memoEdit, LinearLayout.LayoutParams(MATCH, WRAP))

    col.addView(fieldLabel(getString(R.string.receipt_date_hint)))
    val dateEdit = EditText(this).apply {
        hint = getString(R.string.receipt_date_hint)
        isSingleLine = true
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        setTextColor(col(R.color.text_primary))
        setHintTextColor(col(R.color.text_muted))
        includeFontPadding = false
        background = rounded(col(R.color.fill), 12f, 1f, col(R.color.card_stroke))
        setPadding(dp(12f), dp(9f), dp(12f), dp(9f))
        tag = "draft_date"
        setText(draft.date.toString())
    }
    col.addView(dateEdit, LinearLayout.LayoutParams(MATCH, WRAP))

    col.addView(categoryHost, LinearLayout.LayoutParams(MATCH, WRAP))

    val dialog = MaterialAlertDialogBuilder(this)
        .setTitle(R.string.receipt_edit_title)
        .setView(col)
        .setPositiveButton(R.string.btn_save, null)
        .setNegativeButton(R.string.btn_cancel, null)
        .create()

    typeExpense.setOnClickListener {
        if (type != TxType.EXPENSE) {
            type = TxType.EXPENSE
            refreshTypeChips()
            rebuildCategoryChips()
        }
    }
    typeIncome.setOnClickListener {
        if (type != TxType.INCOME) {
            type = TxType.INCOME
            refreshTypeChips()
            rebuildCategoryChips()
        }
    }
    refreshTypeChips()
    rebuildCategoryChips()

    dialog.show()
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
        val amountRaw = amountEdit.text?.toString().orEmpty().trim()
            .replace(",", "").replace("원", "").replace("₩", "").replace(" ", "")
        val amount = amountRaw.takeIf { it.isNotEmpty() }?.toLongOrNull()
        if (amountRaw.isNotEmpty() && (amount == null || amount <= 0L || amount > MAX_RECEIPT_INPUT_AMOUNT)) {
            toast(getString(R.string.receipt_need_amount))
            return@setOnClickListener
        }
        val dateRaw = dateEdit.text?.toString().orEmpty().trim()
        val date = if (dateRaw.isEmpty()) draft.date else ReceiptParser.parseDateInput(dateRaw)
        if (date == null) {
            toast(getString(R.string.receipt_date_invalid))
            return@setOnClickListener
        }
        val updated = draft.copy(
            type = type,
            amount = amount,
            merchant = memoEdit.text?.toString().orEmpty().trim().take(60),
            date = date,
            categoryId = categoryId,
            failed = amount == null,
            checked = amount != null,
        )
        replaceReceiptDraft(updated)
        dialog.dismiss()
        render()
    }
}
