package com.jootaanim.budgetlog

import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

const val OPERATOR_NAME = "psdus"
const val CONTACT_EMAIL = "psdus0331@gmail.com"

// ───────────────────────── 설정 화면 ─────────────────────────

internal fun MainActivity.buildSettingsScreen(): View {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "settings_scroll"
    }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16f), dp(2f), dp(16f), dp(20f))
        tag = "settings_screen"
    }
    scroll.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))

    // ── 앱 공유 · 더 보기 (가이드 14번 — 설정 제일 위, 헤더 바로 아래 첫 카드)
    col.addView(sectionTitle(R.string.section_share_more))
    val shareCard = sectionCard("settings_share_more_card")
    shareCard.addView(
        settingRow(
            getString(R.string.btn_share_app), "",
            "btn_share_app", "btn_share_app_value",
        ) { shareApp() }
    )
    shareCard.addView(divider())
    shareCard.addView(
        settingRow(
            getString(R.string.btn_dev_apps), "",
            "btn_dev_apps", "btn_dev_apps_value",
        ) { openMoreApps() }
    )
    col.addView(shareCard)

    // ── 예산
    col.addView(sectionTitle(R.string.settings_section_budget))
    val budgetCard = sectionCard("budget_card")
    val budgetValue = if (store.monthlyBudget > 0L) money(store.monthlyBudget) else getString(R.string.settings_budget_unset)
    budgetCard.addView(
        settingRow(
            getString(R.string.settings_budget), budgetValue,
            "row_budget", "row_budget_value",
        ) { showBudgetDialog() }
    )
    budgetCard.addView(divider())
    budgetCard.addView(
        settingRow(
            getString(R.string.settings_month_start),
            getString(R.string.settings_month_start_value, store.monthStart),
            "row_month_start", "row_month_start_value",
            desc = getString(R.string.settings_month_start_desc),
        ) { showMonthStartDialog() }
    )
    col.addView(budgetCard)

    // ── 반복 내역 · 카테고리
    col.addView(sectionTitle(R.string.settings_section_recurring))
    val recCard = sectionCard("recurring_card")
    recCard.addView(
        settingRow(
            getString(R.string.settings_section_recurring),
            "${store.recurring.size}",
            "row_recurring", "row_recurring_value",
            desc = getString(R.string.settings_recurring_desc),
        ) { openSub("recurring") }
    )
    col.addView(recCard)

    col.addView(sectionTitle(R.string.settings_section_categories))
    val catCard = sectionCard("categories_card")
    catCard.addView(
        settingRow(
            getString(R.string.settings_section_categories),
            "${store.categories.size}",
            "row_categories", "row_categories_value",
        ) { catFormReturn = null; openSub("categories") }
    )
    col.addView(catCard)

    // ── 데이터
    col.addView(sectionTitle(R.string.settings_section_data))
    val dataCard = sectionCard("data_card")
    dataCard.addView(
        settingRow(
            getString(R.string.settings_export_csv), "",
            "row_export_csv", "row_export_csv_value",
        ) { exportCsvClick() }
    )
    dataCard.addView(divider())
    dataCard.addView(
        settingRow(
            getString(R.string.settings_import_csv), "",
            "row_import_csv", "row_import_csv_value",
        ) { importCsvClick() }
    )
    dataCard.addView(divider())
    dataCard.addView(
        settingRow(
            getString(R.string.settings_clear_all), "",
            "row_clear_all", "row_clear_all_value",
            valueColorRes = R.color.red_deep,
        ) { confirmClearAll() }
    )
    col.addView(dataCard)
    col.addView(
        styledText(getString(R.string.settings_data_summary, store.transactions.size, store.categories.size), 12f, col(R.color.text_muted)).apply {
            setPadding(dp(4f), 0, dp(4f), dp(4f))
            tag = "data_summary"
        }
    )

    // ── 표시
    col.addView(sectionTitle(R.string.settings_section_display))
    val displayCard = sectionCard("display_card")
    displayCard.addView(
        settingRow(
            getString(R.string.settings_language), currentLanguageLabel(),
            "row_language", "row_language_value",
        ) { showLanguageDialog() }
    )
    displayCard.addView(divider())
    val themeLabel = when (store.theme) {
        BudgetStore.THEME_LIGHT -> getString(R.string.theme_light)
        BudgetStore.THEME_DARK -> getString(R.string.theme_dark)
        else -> getString(R.string.theme_system)
    }
    displayCard.addView(
        settingRow(
            getString(R.string.settings_theme), themeLabel,
            "row_theme", "row_theme_value",
        ) { showThemeDialog() }
    )
    col.addView(displayCard)

    // ── 앱 정보
    col.addView(sectionTitle(R.string.settings_section_about))
    val aboutCard = sectionCard("about_card")
    aboutCard.addView(
        settingRow(
            getString(R.string.settings_contact), OPERATOR_NAME,
            "row_contact", "row_contact_value",
        ) { showContactDialog() }
    )
    aboutCard.addView(divider())
    aboutCard.addView(
        settingRow(
            getString(R.string.settings_privacy), "",
            "row_privacy", "row_privacy_value",
        ) { openPrivacyPolicy() }
    )
    aboutCard.addView(divider())
    aboutCard.addView(
        settingRow(
            getString(R.string.settings_version), getString(R.string.app_version_label),
            "row_version", "row_version_value",
            clickable = false,
        ) { }
    )
    col.addView(aboutCard)

    col.addView(
        styledText(getString(R.string.settings_local_only), 12.5f, col(R.color.text_secondary)).apply {
            setLineSpacing(dp(3f).toFloat(), 1f)
            tag = "notice_local_only"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14f); leftMargin = dp(4f); rightMargin = dp(4f) }
    )
    col.addView(
        styledText(getString(R.string.settings_admob_notice), 12.5f, col(R.color.text_muted)).apply {
            setLineSpacing(dp(3f).toFloat(), 1f)
            tag = "notice_admob"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8f); leftMargin = dp(4f); rightMargin = dp(4f) }
    )
    return scroll
}

internal fun MainActivity.settingRow(
    title: String,
    value: String,
    tag: String,
    valueTag: String,
    desc: String? = null,
    valueColorRes: Int = R.color.text_secondary,
    clickable: Boolean = true,
    onClick: () -> Unit,
): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(2f), dp(13f), dp(2f), dp(13f))
        this.tag = tag
        if (clickable) {
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }
    val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    texts.addView(
        styledText(title, 15.5f, col(if (valueColorRes == R.color.red_deep) R.color.red_deep else R.color.text_primary), medium = true)
    )
    if (desc != null) {
        texts.addView(
            styledText(desc, 12.5f, col(R.color.text_secondary)).apply {
                setLineSpacing(dp(2f).toFloat(), 1f)
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3f) }
        )
    }
    row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f))
    row.addView(
        styledText(value, 14f, col(valueColorRes), bold = valueColorRes == R.color.red_deep).apply {
            this.tag = valueTag
        }
    )
    if (clickable) {
        row.addView(
            styledText("›", 19f, col(R.color.text_faint), bold = true),
            LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(6f) }
        )
    }
    return row
}

// ───────────────────────── 다이얼로그: 예산 · 월 시작일 · 전체 삭제 ─────────────────────────

internal fun MainActivity.showBudgetDialog() {
    val input = EditText(this).apply {
        hint = getString(R.string.settings_budget_hint)
        inputType = android.text.InputType.TYPE_CLASS_NUMBER
        setText(if (store.monthlyBudget > 0L) store.monthlyBudget.toString() else "")
        setSelection(text.length)
        tag = "dialog_budget_input"
    }
    val wrap = LinearLayout(this).apply {
        setPadding(dp(22f), dp(8f), dp(22f), 0)
        addView(input, LinearLayout.LayoutParams(MATCH, WRAP))
    }
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.settings_budget_dialog)
        .setView(wrap)
        .setNegativeButton(R.string.btn_cancel, null)
        .setNeutralButton(R.string.btn_delete) { _, _ ->
            store.setMonthlyBudget(0L)
            toast(getString(R.string.settings_budget_cleared))
            render()
        }
        .setPositiveButton(R.string.btn_save) { _, _ ->
            val text = input.text.toString().trim()
            if (text.isEmpty()) {
                store.setMonthlyBudget(0L)
                toast(getString(R.string.settings_budget_cleared))
                render()
                return@setPositiveButton
            }
            val amount = Money.parse(text)
            if (amount == null) {
                toast(getString(R.string.settings_invalid_number))
            } else {
                store.setMonthlyBudget(amount)
                toast(getString(R.string.settings_budget_saved))
                render()
            }
        }
        .show()
}

internal fun MainActivity.showMonthStartDialog() {
    val input = EditText(this).apply {
        inputType = android.text.InputType.TYPE_CLASS_NUMBER
        setText(store.monthStart.toString())
        setSelection(text.length)
        tag = "dialog_month_start_input"
    }
    val wrap = LinearLayout(this).apply {
        setPadding(dp(22f), dp(8f), dp(22f), 0)
        addView(input, LinearLayout.LayoutParams(MATCH, WRAP))
    }
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.settings_month_start_dialog)
        .setView(wrap)
        .setNegativeButton(R.string.btn_cancel, null)
        .setPositiveButton(R.string.btn_save) { _, _ ->
            val day = input.text.toString().trim().toIntOrNull()
            if (day == null || day !in 1..28) {
                toast(getString(R.string.settings_invalid_number))
            } else {
                store.setMonthStart(day)
                toast(getString(R.string.settings_month_start_saved, day))
                render()
            }
        }
        .show()
}

internal fun MainActivity.confirmClearAll() {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.settings_clear_all)
        .setMessage(R.string.settings_clear_confirm)
        .setNegativeButton(R.string.btn_cancel, null)
        .setPositiveButton(R.string.btn_delete) { _, _ ->
            store.deleteAllTransactions()
            toast(getString(R.string.settings_cleared))
            render()
        }
        .show()
}

// ───────────────────────── 하위 화면 ─────────────────────────

internal fun MainActivity.buildSubScreen(name: String): View {
    return when (name) {
        MainActivity.SUB_RECEIPT_BATCH -> buildReceiptBatchScreen()
        "recurring" -> buildRecurringListScreen()
        "recurring_new", "recurring_edit" -> buildRecurringFormScreen()
        "categories" -> buildCategoryListScreen()
        "category_new" -> buildCategoryFormScreen()
        "category_edit" -> buildCategoryFormScreen()
        else -> buildSettingsScreen()
    }
}

private fun MainActivity.subHeader(titleRes: Int, onBack: (() -> Unit)? = null): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10f), dp(2f), dp(16f), dp(8f))
    }
    val back = TextView(this).apply {
        text = "‹"
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 26f)
        setTextColor(col(R.color.text_primary))
        background = rippleBg(col(R.color.card), 14f)
        isClickable = true
        isFocusable = true
        contentDescription = getString(R.string.back_desc)
        tag = "sub_back"
        layoutParams = LinearLayout.LayoutParams(dp(40f), dp(40f))
        setOnClickListener { if (onBack != null) onBack() else closeSub() }
    }
    row.addView(back)
    row.addView(
        styledText(getString(titleRes), 18f, col(R.color.text_primary), bold = true).apply {
            tag = "sub_title"
        },
        LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(6f) }
    )
    return row
}

private fun MainActivity.subScroll(tagName: String): Pair<ScrollView, LinearLayout> {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = tagName + "_scroll"
    }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16f), dp(2f), dp(16f), dp(20f))
        tag = tagName
    }
    scroll.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))
    return scroll to col
}

// ── 반복 내역 목록
internal fun MainActivity.buildRecurringListScreen(): View {
    val (scroll, col) = subScroll("recurring_screen")
    col.addView(subHeader(R.string.settings_section_recurring))

    val add = pillButton(
        getString(R.string.settings_recurring_add), col(R.color.white), col(R.color.brand),
        tag = "recurring_add", heightDp = 46f, radiusDp = 14f, sizeSp = 15f,
    )
    add.setOnClickListener {
        recEditId = null
        resetRecurringForm()
        openSub("recurring_new")
    }
    col.addView(add, LinearLayout.LayoutParams(MATCH, dp(46f)).apply { bottomMargin = dp(8f) })
    col.addView(
        styledText(getString(R.string.settings_recurring_desc), 12.5f, col(R.color.text_secondary)).apply {
            setPadding(dp(4f), 0, dp(4f), dp(10f))
        }
    )

    if (store.recurring.isEmpty()) {
        val empty = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = cardBackground(22f)
            setPadding(dp(18f), dp(28f), dp(18f), dp(28f))
            tag = "recurring_empty"
        }
        empty.addView(styledText(getString(R.string.settings_recurring_empty), 15f, col(R.color.text_primary), bold = true))
        empty.addView(
            styledText(getString(R.string.settings_recurring_empty_sub), 13f, col(R.color.text_secondary)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(6f), 0, 0)
            }
        )
        col.addView(empty, LinearLayout.LayoutParams(MATCH, WRAP))
        return scroll
    }

    val card = sectionCard("recurring_list_card")
    for ((i, r) in store.recurring.withIndex()) {
        if (i > 0) card.addView(divider())
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2f), dp(12f), dp(2f), dp(12f))
            isClickable = true
            isFocusable = true
            background = rippleBg(col(R.color.card), 12f)
            tag = "recurring_row_" + r.id
            setOnClickListener {
                recEditId = r.id
                loadRecurringForm(r)
                openSub("recurring_edit")
            }
        }
        val cat = store.categoryById(r.categoryId)
        val dot = TextView(this).apply {
            text = categoryName(cat).take(1).ifEmpty { "·" }
            gravity = Gravity.CENTER
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(col(R.color.white))
            typeface = boldTypeface()
            includeFontPadding = false
            background = rounded(Defaults.categoryColor(this@buildRecurringListScreen, cat?.colorIndex ?: 0), 12f)
            layoutParams = LinearLayout.LayoutParams(dp(34f), dp(34f))
        }
        row.addView(dot)
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val head = categoryNameById(r.categoryId, r.type) + if (r.memo.isNotBlank()) " · " + r.memo else ""
        texts.addView(
            styledText(head, 15f, col(R.color.text_primary), bold = true).apply {
                maxLines = 1
                tag = "recurring_title_" + r.id
            }
        )
        val sub = getString(R.string.settings_recurring_day, r.dayOfMonth) + " · " +
            typeLabel(r.type) + " · " +
            if (r.active) getString(R.string.settings_recurring_on) else getString(R.string.settings_recurring_off)
        texts.addView(
            styledText(sub, 12f, col(R.color.text_secondary)).apply {
                maxLines = 1
                setPadding(0, dp(2f), 0, 0)
            },
            LinearLayout.LayoutParams(MATCH, WRAP)
        )
        row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(12f) })
        row.addView(
            styledText(
                (if (r.type == TxType.INCOME) "+" else "-") + money(r.amount), 15f,
                if (r.type == TxType.INCOME) col(R.color.brand) else col(R.color.text_primary), bold = true,
            ).apply { tag = "recurring_amount_" + r.id }
        )
        card.addView(row)
    }
    col.addView(card)
    return scroll
}

internal fun MainActivity.resetRecurringForm() {
    recType = TxType.EXPENSE
    recCategoryId = "housing"
    recMethod = "card"
    recDay = "25"
    recAmount = ""
    recMemo = ""
}

internal fun MainActivity.loadRecurringForm(r: Recurring) {
    recType = r.type
    recCategoryId = r.categoryId
    recMethod = r.method
    recDay = r.dayOfMonth.toString()
    recAmount = r.amount.toString()
    recMemo = r.memo
}

// ── 반복 내역 입력 폼
internal fun MainActivity.buildRecurringFormScreen(): View {
    val editing = recEditId != null
    val (scroll, col) = subScroll("recurring_form_screen")
    col.addView(subHeader(if (editing) R.string.settings_recurring_edit else R.string.settings_recurring_add))

    // 유형 (지출 · 수입)
    val seg = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = rounded(col(R.color.fill), 16f)
        setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
    }
    for ((type, res, tagName) in listOf(
        Triple(TxType.EXPENSE, R.string.input_type_expense, "rec_type_expense"),
        Triple(TxType.INCOME, R.string.input_type_income, "rec_type_income"),
    )) {
        val selected = recType == type
        val tv = TextView(this).apply {
            text = getString(res)
            gravity = Gravity.CENTER
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(if (selected) col(R.color.white) else col(R.color.text_secondary))
            typeface = boldTypeface()
            includeFontPadding = false
            background = rounded(if (selected) col(R.color.brand) else 0x00000000, 13f)
            isClickable = true
            isFocusable = true
            tag = tagName
            layoutParams = LinearLayout.LayoutParams(0, dp(38f), 1f)
            setOnClickListener {
                if (recType != type) {
                    recType = type
                    val pool = store.categoriesOf(type)
                    if (pool.none { it.id == recCategoryId }) {
                        recCategoryId = (pool.firstOrNull { it.id == if (type == TxType.EXPENSE) "housing" else "salary" } ?: pool.firstOrNull())?.id ?: ""
                    }
                    render()
                }
            }
        }
        seg.addView(tv)
    }
    col.addView(seg, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) })

    col.addView(formLabel(R.string.input_category))
    val flow = FlowLayout(this, 6f, 6f).apply { tag = "rec_categories" }
    for (c in store.categoriesOf(recType)) {
        val selected = c.id == recCategoryId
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
            tag = "rec_cat_" + c.id
            setPadding(dp(12f), 0, dp(12f), 0)
            minimumHeight = dp(32f)
            setOnClickListener {
                recCategoryId = c.id
                render()
            }
        }
        flow.addView(chip)
    }
    col.addView(flow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) })

    col.addView(formLabel(R.string.input_amount))
    val amountEdit = formEditText(recAmount, R.string.settings_budget_hint, numeric = true, tagName = "rec_amount") { recAmount = it }
    col.addView(amountEdit, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) })

    col.addView(formLabel(R.string.settings_recurring_day_label))
    val dayEdit = formEditText(recDay, R.string.settings_recurring_day_hint, numeric = true, tagName = "rec_day") { recDay = it }
    col.addView(dayEdit, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) })

    col.addView(formLabel(R.string.settings_recurring_memo_hint))
    val memoEdit = formEditText(recMemo, R.string.settings_recurring_memo_hint, numeric = false, tagName = "rec_memo") { recMemo = it }
    col.addView(memoEdit, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) })

    col.addView(formLabel(R.string.input_method))
    val methodRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    for ((method, res, tagName) in listOf(
        Triple("card", R.string.method_card, "rec_method_card"),
        Triple("cash", R.string.method_cash, "rec_method_cash"),
        Triple("account", R.string.method_account, "rec_method_account"),
    )) {
        val selected = recMethod == method
        val chip = pillButton(
            getString(res),
            if (selected) col(R.color.white) else col(R.color.text_secondary),
            if (selected) col(R.color.text_primary) else col(R.color.card),
            strokeColor = if (selected) 0 else col(R.color.card_stroke),
            tag = tagName, heightDp = 32f, radiusDp = 16f, sizeSp = 12f, hPadDp = 12f,
        )
        chip.setOnClickListener {
            recMethod = method
            render()
        }
        methodRow.addView(chip, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(6f) })
    }
    col.addView(methodRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(14f) })

    val save = pillButton(
        getString(R.string.btn_save), col(R.color.white), col(R.color.brand),
        tag = "rec_save", heightDp = 48f, radiusDp = 16f, sizeSp = 16f,
    )
    save.layoutParams = LinearLayout.LayoutParams(MATCH, dp(48f))
    save.setOnClickListener { saveRecurringForm() }
    col.addView(save)

    if (editing) {
        val del = pillButton(
            getString(R.string.btn_delete), col(R.color.red_deep), col(R.color.red_soft),
            tag = "rec_delete", heightDp = 44f, radiusDp = 16f, sizeSp = 14f,
        )
        del.layoutParams = LinearLayout.LayoutParams(MATCH, dp(44f)).apply { topMargin = dp(8f) }
        del.setOnClickListener { confirmDeleteRecurring(recEditId!!) }
        col.addView(del)
    }
    return scroll
}

private fun MainActivity.formLabel(res: Int): TextView =
    styledText(getString(res), 13f, col(R.color.text_secondary), bold = true).apply {
        setPadding(dp(4f), 0, dp(4f), dp(6f))
    }

private fun MainActivity.formEditText(
    initial: String,
    hintRes: Int,
    numeric: Boolean,
    tagName: String,
    onChange: (String) -> Unit,
): EditText = EditText(this).apply {
    hint = getString(hintRes)
    setHintTextColor(col(R.color.text_muted))
    setTextColor(col(R.color.text_primary))
    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15f)
    isSingleLine = true
    includeFontPadding = false
    if (numeric) inputType = android.text.InputType.TYPE_CLASS_NUMBER
    background = rounded(col(R.color.card), 14f, 1f, col(R.color.card_stroke))
    setPadding(dp(14f), dp(11f), dp(14f), dp(11f))
    tag = tagName
    setText(initial)
    setSelection(text.length)
    addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            onChange(s?.toString() ?: "")
        }
    })
}

internal fun MainActivity.saveRecurringForm() {
    val amount = Money.parse(recAmount)
    if (amount == null || amount <= 0L) {
        toast(getString(R.string.input_need_amount))
        return
    }
    val day = recDay.trim().toIntOrNull()
    if (day == null || day !in 1..31) {
        toast(getString(R.string.settings_recurring_need_day))
        return
    }
    val pool = store.categoriesOf(recType)
    if (pool.isEmpty()) {
        toast(getString(R.string.input_need_category))
        return
    }
    val catId = if (pool.any { it.id == recCategoryId }) recCategoryId else pool.first().id
    val editId = recEditId
    if (editId != null) {
        val existing = store.recurring.firstOrNull { it.id == editId }
        if (existing != null) {
            store.upsertRecurring(
                existing.copy(
                    type = recType, amount = amount, categoryId = catId, method = recMethod,
                    memo = recMemo.trim(), dayOfMonth = day,
                )
            )
        } else {
            store.upsertRecurring(
                Recurring(
                    id = editId, type = recType, amount = amount, categoryId = catId, method = recMethod,
                    memo = recMemo.trim(), dayOfMonth = day,
                )
            )
        }
    } else {
        store.upsertRecurring(
            Recurring(
                id = store.newRecurringId(), type = recType, amount = amount, categoryId = catId,
                method = recMethod, memo = recMemo.trim(), dayOfMonth = day, startDate = java.time.LocalDate.now().toString(),
            )
        )
    }
    recEditId = null
    val added = store.applyRecurring()
    toast(getString(R.string.settings_recurring_saved))
    if (added > 0) toast(getString(R.string.settings_recurring_today_added, added))
    openSub("recurring")
}

internal fun MainActivity.confirmDeleteRecurring(id: String) {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.settings_recurring_delete_title)
        .setMessage(R.string.settings_recurring_delete_msg)
        .setNegativeButton(R.string.btn_cancel, null)
        .setPositiveButton(R.string.btn_delete) { _, _ ->
            store.deleteRecurring(id)
            recEditId = null
            toast(getString(R.string.settings_recurring_deleted))
            openSub("recurring")
        }
        .show()
}

// ── 카테고리 관리
internal fun MainActivity.buildCategoryListScreen(): View {
    val (scroll, col) = subScroll("category_screen")
    col.addView(subHeader(R.string.settings_section_categories))

    val add = pillButton(
        getString(R.string.settings_category_add), col(R.color.white), col(R.color.brand),
        tag = "category_add", heightDp = 46f, radiusDp = 14f, sizeSp = 15f,
    )
    add.setOnClickListener {
        catEditId = null
        catFormType = TxType.EXPENSE
        catFormColor = 0
        catFormName = ""
        openSub("category_new")
    }
    col.addView(add, LinearLayout.LayoutParams(MATCH, dp(46f)).apply { bottomMargin = dp(10f) })

    for (type in listOf(TxType.EXPENSE, TxType.INCOME)) {
        col.addView(sectionTitle(if (type == TxType.EXPENSE) R.string.input_type_expense else R.string.input_type_income))
        val card = sectionCard("category_list_card_" + type.key)
        val list = store.categoriesOf(type)
        for ((i, c) in list.withIndex()) {
            if (i > 0) card.addView(divider())
            val builtIn = c.builtInKey != null
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2f), dp(12f), dp(2f), dp(12f))
                tag = "category_row_" + c.id
                isClickable = true
                isFocusable = true
                background = rippleBg(col(R.color.card), 12f)
                setOnClickListener { openCategoryEdit(c) }
            }
            row.addView(
                View(this).apply {
                    background = rounded(Defaults.categoryColor(this@buildCategoryListScreen, c.colorIndex), 6f)
                    layoutParams = LinearLayout.LayoutParams(dp(14f), dp(14f))
                }
            )
            row.addView(
                styledText(categoryName(c), 15f, col(R.color.text_primary), medium = true).apply {
                    tag = "category_name_" + c.id
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(10f); rightMargin = dp(4f) }
            )
            if (builtIn) {
                row.addView(
                    styledText(getString(R.string.settings_category_builtin), 10.5f, col(R.color.text_muted)).apply {
                        setPadding(dp(6f), dp(2f), dp(6f), dp(2f))
                        background = rounded(col(R.color.fill), 10f)
                    }
                )
            }
            // 기본 카테고리도 똑같이 이름 수정·삭제할 수 있도록 각 행에 버튼을 둔다.
            row.addView(
                pillButton(
                    getString(R.string.list_edit), col(R.color.brand_deep), col(R.color.brand_soft),
                    tag = "category_edit_" + c.id, heightDp = 30f, radiusDp = 12f, sizeSp = 12f, hPadDp = 9f,
                ).apply {
                    setOnClickListener { openCategoryEdit(c) }
                },
                LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(6f) }
            )
            val canDelete = store.canDeleteCategory(c.id)
            row.addView(
                pillButton(
                    getString(R.string.btn_delete),
                    if (canDelete) col(R.color.red_deep) else col(R.color.text_faint),
                    if (canDelete) col(R.color.red_soft) else col(R.color.fill),
                    tag = "category_delete_" + c.id, heightDp = 30f, radiusDp = 12f, sizeSp = 12f, hPadDp = 9f,
                ).apply {
                    setOnClickListener { onCategoryDeleteClick(c) }
                },
                LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(4f) }
            )
            card.addView(row)
        }
        col.addView(card)
    }
    return scroll
}

/** 카테고리 행을 누르면 이름·색을 고치는 편집 화면을 연다(기본·사용자 모두). */
internal fun MainActivity.openCategoryEdit(c: Category) {
    catEditId = c.id
    catFormName = categoryName(c)
    catFormColor = c.colorIndex
    catFormType = c.type
    openSub("category_edit")
}

internal fun MainActivity.onCategoryDeleteClick(c: Category) {
    if (!store.canDeleteCategory(c.id)) {
        toast(getString(R.string.settings_category_min_one))
        return
    }
    confirmDeleteCategory(c)
}

internal fun MainActivity.confirmDeleteCategory(c: Category) {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.settings_category_delete_title)
        .setMessage(R.string.settings_category_delete_msg)
        .setNegativeButton(R.string.btn_cancel, null)
        .setPositiveButton(R.string.btn_delete) { _, _ ->
            if (store.deleteCategory(c.id)) {
                if (inputCategoryId == c.id) {
                    inputCategoryId = store.fallbackCategoryId(c.type)
                }
                if (recCategoryId == c.id) {
                    recCategoryId = store.fallbackCategoryId(c.type)
                }
                catEditId = null
                toast(getString(R.string.settings_category_deleted))
                openSub("categories")
            } else {
                toast(getString(R.string.settings_category_min_one))
            }
        }
        .show()
}

internal fun MainActivity.buildCategoryFormScreen(): View {
    val editing = catEditId != null
    val editingCategory = catEditId?.let { store.categoryById(it) }
    val (scroll, col) = subScroll("category_form_screen")
    col.addView(
        subHeader(if (editing) R.string.settings_category_edit else R.string.settings_category_add) {
            if (!editing && catFormReturn == "input") {
                closeSub()
            } else {
                // 편집·추가 폼에서 뒤로 → 카테고리 목록으로 돌아간다(입력 화면에서 들어온 경우는 유지).
                catEditId = null
                if (catFormReturn != "input") catFormReturn = null
                openSub("categories")
            }
        }
    )

    col.addView(formLabel(R.string.settings_category_name))
    val nameEdit = formEditText(catFormName, R.string.settings_category_name_hint, numeric = false, tagName = "cat_name") { catFormName = it }
    col.addView(nameEdit, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) })

    if (!editing) {
        col.addView(formLabel(R.string.input_category))
        val seg = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(col(R.color.fill), 16f)
            setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
        }
        for ((type, res, tagName) in listOf(
            Triple(TxType.EXPENSE, R.string.input_type_expense, "cat_type_expense"),
            Triple(TxType.INCOME, R.string.input_type_income, "cat_type_income"),
        )) {
            val selected = catFormType == type
            val tv = TextView(this).apply {
                text = getString(res)
                gravity = Gravity.CENTER
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(if (selected) col(R.color.white) else col(R.color.text_secondary))
                typeface = boldTypeface()
                includeFontPadding = false
                background = rounded(if (selected) col(R.color.brand) else 0x00000000, 13f)
                isClickable = true
                isFocusable = true
                tag = tagName
                layoutParams = LinearLayout.LayoutParams(0, dp(38f), 1f)
                setOnClickListener {
                    if (catFormType != type) {
                        catFormType = type
                        render()
                    }
                }
            }
            seg.addView(tv)
        }
        col.addView(seg, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) })
    } else if (editingCategory != null) {
        col.addView(
            styledText(getString(R.string.settings_category_delete_note), 12.5f, col(R.color.text_secondary)).apply {
                setLineSpacing(dp(2f).toFloat(), 1f)
                setPadding(dp(4f), 0, dp(4f), dp(10f))
                tag = "cat_delete_note"
            }
        )
    }

    col.addView(formLabel(R.string.settings_category_color))
    val colors = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        tag = "cat_colors"
    }
    for (i in 0 until 10) {
        val selected = catFormColor == i
        val circle = TextView(this).apply {
            text = if (selected) "✓" else ""
            gravity = Gravity.CENTER
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(col(R.color.white))
            typeface = boldTypeface()
            includeFontPadding = false
            background = if (selected) {
                android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(Defaults.categoryColor(this@buildCategoryFormScreen, i))
                    setStroke(dp(2f), col(R.color.text_primary))
                }
            } else {
                circleDrawable(Defaults.categoryColor(this@buildCategoryFormScreen, i))
            }
            isClickable = true
            isFocusable = true
            tag = "cat_color_$i"
            layoutParams = LinearLayout.LayoutParams(0, dp(30f), 1f).apply {
                setMargins(dp(2f), dp(2f), dp(2f), dp(2f))
            }
            setOnClickListener {
                catFormColor = i
                render()
            }
        }
        colors.addView(circle)
    }
    col.addView(colors, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(14f) })

    val save = pillButton(
        getString(R.string.btn_save), col(R.color.white), col(R.color.brand),
        tag = "cat_save", heightDp = 48f, radiusDp = 16f, sizeSp = 16f,
    )
    save.layoutParams = LinearLayout.LayoutParams(MATCH, dp(48f))
    save.setOnClickListener { saveCategoryForm() }
    col.addView(save)

    // 기본·사용자 카테고리 모두 삭제할 수 있다 — 같은 유형에 마지막 하나만 남으면 누를 수 없게 안내한다.
    if (editing && editingCategory != null) {
        val canDelete = store.canDeleteCategory(editingCategory.id)
        val del = pillButton(
            getString(R.string.btn_delete),
            if (canDelete) col(R.color.red_deep) else col(R.color.text_faint),
            if (canDelete) col(R.color.red_soft) else col(R.color.fill),
            tag = "cat_delete", heightDp = 44f, radiusDp = 16f, sizeSp = 14f,
        )
        del.layoutParams = LinearLayout.LayoutParams(MATCH, dp(44f)).apply { topMargin = dp(8f) }
        del.setOnClickListener {
            if (store.canDeleteCategory(editingCategory.id)) {
                confirmDeleteCategory(editingCategory)
            } else {
                toast(getString(R.string.settings_category_min_one))
            }
        }
        col.addView(del)
    }
    return scroll
}

internal fun MainActivity.saveCategoryForm() {
    val name = catFormName.trim()
    if (name.isEmpty()) {
        toast(getString(R.string.settings_category_name_empty))
        return
    }
    val editId = catEditId
    val existing = editId?.let { store.categoryById(it) }
    if (existing != null) {
        if (store.findCategoryByName(name, existing.type, exceptId = existing.id) != null) {
            toast(getString(R.string.settings_category_duplicate))
            return
        }
        if (!store.renameCategory(existing.id, name)) {
            toast(getString(R.string.settings_category_duplicate))
            return
        }
        if (existing.colorIndex != catFormColor) store.setCategoryColor(existing.id, catFormColor)
        catEditId = null
        toast(getString(R.string.settings_category_edited))
        openSub("categories")
        return
    }
    if (store.findCategoryByName(name, catFormType) != null) {
        toast(getString(R.string.settings_category_duplicate))
        return
    }
    val created = store.addCategoryChecked(name, catFormType, catFormColor)
    if (created == null) {
        toast(getString(R.string.settings_category_duplicate))
        return
    }
    catFormName = ""
    toast(getString(R.string.settings_category_saved))
    if (catFormReturn == "input") {
        catFormReturn = null
        catEditId = null
        if (catFormType == inputType || (inputType == TxType.TRANSFER && catFormType == TxType.EXPENSE)) {
            inputCategoryId = created.id
        }
        // 입력 화면으로 바로 돌아가 새 카테고리를 선택된 칩으로 보여 준다.
        closeSub()
    } else {
        openSub("categories")
    }
}

// ───────────────────────── 문의하기 · 앱 정보 ─────────────────────────

internal fun MainActivity.buildContactDialogView(): View {
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24f), dp(20f), dp(24f), dp(4f))
        tag = "contact_content"
    }
    col.addView(styledText(getString(R.string.contact_title), 19f, col(R.color.text_primary), bold = true))
    col.addView(
        styledText(
            getString(R.string.app_name) + " · " + getString(R.string.app_version_label),
            13f, col(R.color.text_secondary)
        ),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4f) }
    )

    col.addView(
        styledText(getString(R.string.contact_operator_label), 12f, col(R.color.text_muted), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(16f) }
    )
    col.addView(
        styledText(OPERATOR_NAME, 16f, col(R.color.text_primary), bold = true).apply {
            tag = "contact_operator"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3f) }
    )

    col.addView(
        styledText(getString(R.string.contact_email_label), 12f, col(R.color.text_muted), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f) }
    )
    col.addView(
        styledText(CONTACT_EMAIL, 16f, col(R.color.text_primary), bold = true).apply {
            tag = "contact_email"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3f) }
    )

    val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    val mailBtn = pillButton(
        getString(R.string.contact_open_email), col(R.color.brand_deep), col(R.color.brand_soft),
        tag = "contact_mail", heightDp = 40f, radiusDp = 12f, sizeSp = 13.5f,
    )
    mailBtn.setOnClickListener { sendEmail() }
    val copyBtn = pillButton(
        getString(R.string.contact_copy_email), col(R.color.text_secondary), col(R.color.fill),
        tag = "contact_copy", heightDp = 40f, radiusDp = 12f, sizeSp = 13.5f,
    )
    copyBtn.setOnClickListener { copyEmail() }
    btnRow.addView(mailBtn, LinearLayout.LayoutParams(0, dp(40f), 1f))
    btnRow.addView(copyBtn, LinearLayout.LayoutParams(0, dp(40f), 1f).apply { marginStart = dp(8f) })
    col.addView(btnRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f) })

    val d = View(this).apply { setBackgroundColor(col(R.color.divider)) }
    col.addView(d, LinearLayout.LayoutParams(MATCH, dp(1f)).apply { topMargin = dp(14f) })

    col.addView(linkRow(getString(R.string.contact_open_contact_page), "contact_page") { openContactPage() })
    col.addView(linkRow(getString(R.string.contact_open_privacy), "contact_privacy") { openPrivacyPolicy() })

    col.addView(
        styledText(
            getString(R.string.contact_admob_label) + "  " + getString(R.string.contact_admob_value),
            12.5f, col(R.color.text_secondary),
        ),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f) }
    )
    col.addView(
        styledText(
            getString(R.string.contact_version_label) + "  " + getString(R.string.app_version_label),
            12.5f, col(R.color.text_muted),
        ),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4f); bottomMargin = dp(10f) }
    )
    return col
}

private fun MainActivity.linkRow(label: String, tagName: String, onClick: () -> Unit): TextView =
    TextView(this).apply {
        text = label
        gravity = Gravity.CENTER_VERTICAL
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15f)
        setTextColor(col(R.color.brand_deep))
        typeface = boldTypeface()
        includeFontPadding = false
        isClickable = true
        isFocusable = true
        background = rippleBg(0x00000000, 12f)
        setPadding(dp(4f), dp(13f), dp(4f), dp(13f))
        this.tag = tagName
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP)
    }
