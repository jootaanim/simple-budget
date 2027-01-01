package com.jootaanim.budgetlog

import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate

internal fun MainActivity.buildInputScreen(): View {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "input_scroll"
    }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16f), dp(2f), dp(16f), dp(8f))
        tag = "input_screen"
    }
    scroll.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))

    // ── 제목 줄 (수정 중일 때만 '내역 수정' + 수정 취소)
    if (editingId != null) {
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(
            styledText(getString(R.string.input_edit_title), 16f, col(R.color.text_primary), bold = true).apply {
                tag = "input_title"
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        val cancel = pillButton(
            getString(R.string.input_edit_cancel), col(R.color.text_secondary), col(R.color.fill),
            tag = "input_edit_cancel", heightDp = 30f, radiusDp = 12f, sizeSp = 12f, hPadDp = 10f,
        )
        cancel.setOnClickListener {
            editingId = null
            inputDigits = ""
            inputMemo = ""
            inputDate = LocalDate.now()
            render()
        }
        titleRow.addView(cancel)
        col.addView(titleRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6f) })
    }

    // ── 유형 (지출 · 수입 · 이체)
    val seg = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = rounded(col(R.color.fill), 16f)
        setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
        tag = "input_type_seg"
    }
    val types = listOf(
        Triple(TxType.EXPENSE, R.string.input_type_expense, "input_type_expense"),
        Triple(TxType.INCOME, R.string.input_type_income, "input_type_income"),
        Triple(TxType.TRANSFER, R.string.input_type_transfer, "input_type_transfer"),
    )
    for ((type, res, tagName) in types) {
        val selected = inputType == type
        val segColor = when (type) {
            TxType.INCOME -> col(R.color.brand)
            TxType.TRANSFER -> col(R.color.text_secondary)
            else -> col(R.color.brand)
        }
        val tv = TextView(this).apply {
            text = getString(res)
            gravity = Gravity.CENTER
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(if (selected) col(R.color.white) else col(R.color.text_secondary))
            typeface = boldTypeface()
            includeFontPadding = false
            background = rounded(if (selected) segColor else 0x00000000, 13f)
            isClickable = true
            isFocusable = true
            tag = tagName
            layoutParams = LinearLayout.LayoutParams(0, dp(36f), 1f)
            setOnClickListener { switchInputType(type) }
        }
        seg.addView(tv)
    }
    col.addView(seg, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) })

    // ── 영수증 스캔 (지출·수입 입력 시) — 카메라로 찍기 · 앨범에서 선택(여러 장)
    if (inputType != TxType.TRANSFER) {
        col.addView(
            buildReceiptScanCard(),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) },
        )
        if (receiptNotice) {
            col.addView(
                styledText(getString(R.string.receipt_loaded), 12f, col(R.color.brand_deep), medium = true).apply {
                    gravity = Gravity.CENTER
                    background = rounded(col(R.color.brand_soft), 12f)
                    setPadding(dp(10f), dp(7f), dp(10f), dp(7f))
                    tag = "receipt_notice"
                },
                LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) },
            )
        }
    }

    // ── 금액 표시
    val amountCard = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = cardBackground(20f)
        setPadding(dp(18f), dp(9f), dp(18f), dp(9f))
        tag = "input_amount_card"
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) }
    }
    amountCard.addView(styledText(getString(R.string.input_amount), 13f, col(R.color.text_secondary)))
    val amountTv = styledText(
        money(inputDigits.toLongOrNull() ?: 0L), 26f,
        if (inputDigits.isEmpty()) col(R.color.text_faint) else col(R.color.text_primary),
        bold = true,
    ).apply {
        gravity = Gravity.END
        maxLines = 1
        tag = "input_amount"
    }
    inputAmountView = amountTv
    amountCard.addView(amountTv, LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(10f) })
    col.addView(amountCard)

    // ── 카테고리 (1탭 선택) 또는 이체 안내
    if (inputType != TxType.TRANSFER) {
        val host = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = "input_category_host"
        }
        inputCategoryHost = host
        host.addView(buildCategoryChips())
        col.addView(host, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6f) })
    } else {
        col.addView(
            styledText(getString(R.string.input_transfer_note), 12f, col(R.color.text_muted)).apply {
                setPadding(dp(4f), 0, dp(4f), dp(8f))
                tag = "input_transfer_note"
            }
        )
    }

    // ── 결제수단 + 날짜 (한 줄)
    val metaRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        tag = "input_meta_row"
    }
    for ((method, res, tagName) in listOf(
        Triple("card", R.string.method_card, "input_method_card"),
        Triple("cash", R.string.method_cash, "input_method_cash"),
        Triple("account", R.string.method_account, "input_method_account"),
    )) {
        val selected = inputMethod == method
        val chip = pillButton(
            getString(res),
            if (selected) col(R.color.white) else col(R.color.text_secondary),
            if (selected) col(R.color.text_primary) else col(R.color.card),
            strokeColor = if (selected) 0 else col(R.color.card_stroke),
            tag = tagName, heightDp = 30f, radiusDp = 15f, sizeSp = 12f, hPadDp = 10f,
        )
        chip.setOnClickListener {
            if (inputMethod != method) {
                inputMethod = method
                render()
            }
        }
        metaRow.addView(chip, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(5f) })
    }
    metaRow.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
    val datePrev = TextView(this).apply {
        text = "‹"
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f)
        setTextColor(col(R.color.text_secondary))
        isClickable = true
        isFocusable = true
        tag = "input_date_prev"
        layoutParams = LinearLayout.LayoutParams(dp(26f), dp(30f))
        setOnClickListener {
            inputDate = inputDate.minusDays(1)
            render()
        }
    }
    metaRow.addView(datePrev)
    val dateTv = styledText(shortDateKorean(inputDate), 13f, col(R.color.text_primary), bold = true).apply {
        gravity = Gravity.CENTER
        tag = "input_date"
        isClickable = true
        isFocusable = true
        setOnClickListener {
            inputDate = LocalDate.now()
            render()
        }
    }
    metaRow.addView(dateTv, LinearLayout.LayoutParams(WRAP, WRAP))
    val dateNext = TextView(this).apply {
        text = "›"
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f)
        setTextColor(col(R.color.text_secondary))
        isClickable = true
        isFocusable = true
        tag = "input_date_next"
        layoutParams = LinearLayout.LayoutParams(dp(26f), dp(30f))
        setOnClickListener {
            inputDate = inputDate.plusDays(1)
            render()
        }
    }
    metaRow.addView(dateNext)
    col.addView(metaRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) })

    // ── 메모
    val memo = EditText(this).apply {
        hint = getString(R.string.input_memo_hint)
        setHintTextColor(col(R.color.text_muted))
        setTextColor(col(R.color.text_primary))
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
        isSingleLine = true
        includeFontPadding = false
        background = rounded(col(R.color.card), 14f, 1f, col(R.color.card_stroke))
        setPadding(dp(14f), dp(9f), dp(14f), dp(9f))
        tag = "input_memo"
        setText(inputMemo)
        setSelection(text.length)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                inputMemo = s?.toString() ?: ""
            }
        })
    }
    inputMemoView = memo
    col.addView(memo, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) })

    // ── 숫자 키패드 (3×4) + 저장
    val pad = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "input_keypad"
    }
    val keys = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("00", "0", "del"),
    )
    for (rowKeys in keys) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (key in rowKeys) {
            val isDel = key == "del"
            val tv = TextView(this).apply {
                text = if (isDel) "⌫" else key
                gravity = Gravity.CENTER
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, if (isDel) 18f else 20f)
                setTextColor(if (isDel) col(R.color.red_deep) else col(R.color.text_primary))
                typeface = mediumTypeface()
                includeFontPadding = false
                background = rippleBg(col(R.color.card), 14f, strokeWidthDp = 1f, strokeColor = col(R.color.card_stroke))
                isClickable = true
                isFocusable = true
                contentDescription = if (isDel) getString(R.string.input_key_del) else key
                tag = if (isDel) "key_del" else "key_$key"
                layoutParams = LinearLayout.LayoutParams(0, dp(40f), 1f).apply {
                    setMargins(dp(2f), dp(2f), dp(2f), dp(2f))
                }
                setOnClickListener { onKeypad(key) }
            }
            row.addView(tv)
        }
        pad.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
    }
    col.addView(pad, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6f) })

    val save = pillButton(
        getString(R.string.input_save), col(R.color.white), col(R.color.brand),
        tag = "input_save", heightDp = 46f, radiusDp = 16f, sizeSp = 16f,
    )
    save.layoutParams = LinearLayout.LayoutParams(MATCH, dp(46f))
    save.setOnClickListener { saveInput() }
    col.addView(save)

    return scroll
}

private fun MainActivity.buildReceiptScanCard(): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = cardBackground(16f)
        setPadding(dp(12f), dp(6f), dp(8f), dp(6f))
        tag = "receipt_scan_card"
    }
    card.addView(
        styledText(getString(R.string.receipt_scan_title), 13f, col(R.color.text_primary), bold = true).apply {
            tag = "receipt_scan_title"
        },
        LinearLayout.LayoutParams(0, WRAP, 1f),
    )
    val camera = pillButton(
        getString(R.string.receipt_camera), col(R.color.brand_deep), col(R.color.brand_soft),
        tag = "receipt_camera", heightDp = 30f, radiusDp = 12f, sizeSp = 11.5f, hPadDp = 9f,
    )
    camera.setOnClickListener { onReceiptCameraClick() }
    card.addView(camera, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(4f) })
    val gallery = pillButton(
        getString(R.string.receipt_gallery), col(R.color.text_secondary), col(R.color.fill),
        tag = "receipt_gallery", heightDp = 30f, radiusDp = 12f, sizeSp = 11.5f, hPadDp = 9f,
    )
    gallery.setOnClickListener { onReceiptGalleryClick() }
    card.addView(gallery, LinearLayout.LayoutParams(WRAP, WRAP))
    return card
}

private fun MainActivity.shortDateKorean(d: LocalDate): String {
    val ko = resources.configuration.locales[0].language == "ko"
    val dow = listOf("월", "화", "수", "목", "금", "토", "일")[d.dayOfWeek.value - 1]
    return if (ko) "${d.monthValue}/${d.dayOfMonth} ($dow)" else "${d.monthValue}/${d.dayOfMonth}"
}

/** 유형을 바꾸면 그 유형에 맞는 카테고리로 바꿔 준다. */
internal fun MainActivity.switchInputType(type: TxType) {
    if (inputType == type) return
    inputType = type
    if (type == TxType.TRANSFER) {
        inputCategoryId = ""
    } else {
        val pool = store.categoriesOf(type)
        val stillValid = pool.any { it.id == inputCategoryId }
        if (!stillValid) {
            val preferred = if (type == TxType.EXPENSE) pool.firstOrNull { it.id == "food" } else pool.firstOrNull { it.id == "salary" }
            inputCategoryId = (preferred ?: pool.firstOrNull())?.id ?: ""
        }
    }
    render()
}

internal fun MainActivity.buildCategoryChips(): View {
    val wrapper = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "input_categories_wrapper"
    }
    // ── 카테고리 머리줄: 라벨 + 편집 · + 추가
    val head = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        tag = "input_category_header"
    }
    head.addView(
        styledText(getString(R.string.input_category), 13f, col(R.color.text_secondary), bold = true),
        LinearLayout.LayoutParams(0, WRAP, 1f)
    )
    val editBtn = pillButton(
        getString(R.string.input_category_manage), col(R.color.text_secondary), col(R.color.fill),
        tag = "input_category_manage", heightDp = 26f, radiusDp = 13f, sizeSp = 11.5f, hPadDp = 10f,
    )
    editBtn.setOnClickListener {
        catEditId = null
        catFormReturn = "input"
        openSub("categories")
    }
    head.addView(editBtn, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(4f) })
    val addBtn = pillButton(
        getString(R.string.input_category_add), col(R.color.brand_deep), col(R.color.brand_soft),
        tag = "input_category_add", heightDp = 26f, radiusDp = 13f, sizeSp = 11.5f, hPadDp = 10f,
    )
    addBtn.setOnClickListener { openCategoryFormForInput() }
    head.addView(addBtn)
    wrapper.addView(head, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(4f) })

    val scroller = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        tag = "input_categories_scroll"
    }
    val flow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        tag = "input_categories"
    }
    scroller.addView(flow, android.widget.FrameLayout.LayoutParams(WRAP, WRAP))
    val pool = store.categoriesOf(inputType)
    for (c in pool) {
        val selected = c.id == inputCategoryId
        val color = Defaults.categoryColor(this, c.colorIndex)
        val chip = TextView(this).apply {
            text = categoryName(c)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(if (selected) col(R.color.white) else col(R.color.text_primary))
            typeface = if (selected) boldTypeface() else mediumTypeface()
            includeFontPadding = false
            gravity = Gravity.CENTER
            background = rippleBg(if (selected) color else col(R.color.card), 14f, strokeWidthDp = if (selected) 0f else 1f, strokeColor = col(R.color.card_stroke))
            isClickable = true
            isFocusable = true
            tag = "input_cat_" + c.id
            setPadding(dp(12f), 0, dp(12f), 0)
            minimumHeight = dp(32f)
            setOnClickListener {
                if (inputCategoryId != c.id) {
                    inputCategoryId = c.id
                    render()
                }
            }
        }
        flow.addView(chip, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(6f) })
    }
    wrapper.addView(scroller, LinearLayout.LayoutParams(MATCH, WRAP))
    return wrapper
}

/** 입력 화면의 `+ 추가` — 지금 고른 유형(지출/수입)으로 새 카테고리 폼을 연다. */
internal fun MainActivity.openCategoryFormForInput() {
    catEditId = null
    catFormType = if (inputType == TxType.INCOME) TxType.INCOME else TxType.EXPENSE
    catFormColor = 0
    catFormName = ""
    catFormReturn = "input"
    openSub("category_new")
}

internal fun MainActivity.onKeypad(key: String) {
    when (key) {
        "del" -> inputDigits = if (inputDigits.isEmpty()) "" else inputDigits.dropLast(1)
        "00" -> {
            if (inputDigits.isNotEmpty() && inputDigits.length < 9) {
                inputDigits = (inputDigits + "00").take(9)
            }
        }
        else -> {
            if (inputDigits.isEmpty() && key == "0") {
                inputDigits = ""
            } else if (inputDigits.length < 9) {
                inputDigits += key
            }
        }
    }
    val amount = inputDigits.toLongOrNull() ?: 0L
    inputAmountView?.apply {
        text = money(amount)
        setTextColor(col(if (inputDigits.isEmpty()) R.color.text_faint else R.color.text_primary))
    }
}

internal fun MainActivity.saveInput() {
    val amount = inputDigits.toLongOrNull() ?: 0L
    if (amount <= 0L) {
        toast(getString(R.string.input_need_amount))
        return
    }
    var categoryId = inputCategoryId
    if (inputType != TxType.TRANSFER) {
        val pool = store.categoriesOf(inputType)
        if (pool.isEmpty()) {
            toast(getString(R.string.input_need_category))
            return
        }
        if (pool.none { it.id == categoryId }) {
            categoryId = pool.first().id
        }
    } else {
        categoryId = ""
    }
    val dateStr = inputDate.toString()
    val memo = inputMemo.trim()
    val editId = editingId
    if (editId != null) {
        val existing = store.transactions.firstOrNull { it.id == editId }
        if (existing != null) {
            store.updateTransaction(
                existing.copy(
                    type = inputType,
                    amount = amount,
                    categoryId = categoryId,
                    method = inputMethod,
                    memo = memo,
                    date = dateStr,
                )
            )
            toast(getString(R.string.input_updated))
        } else {
            store.addTransaction(
                Transaction(
                    id = store.newId(), type = inputType, amount = amount, categoryId = categoryId,
                    method = inputMethod, memo = memo, date = dateStr, createdAt = System.currentTimeMillis(),
                )
            )
            toast(getString(R.string.input_saved))
        }
        editingId = null
    } else {
        store.addTransaction(
            Transaction(
                id = store.newId(), type = inputType, amount = amount, categoryId = categoryId,
                method = inputMethod, memo = memo, date = dateStr, createdAt = System.currentTimeMillis(),
            )
        )
        toast(getString(R.string.input_saved))
    }
    inputDigits = ""
    inputMemo = ""
    receiptNotice = false
    render()
}
