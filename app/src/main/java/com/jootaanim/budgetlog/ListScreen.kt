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

internal fun MainActivity.buildListScreen(): View {
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16f), dp(2f), dp(16f), 0)
        tag = "list_screen"
    }

    // ── 상단 검색창 (내역·카테고리·금액 즉시 검색)
    val search = EditText(this).apply {
        hint = getString(R.string.list_search_hint)
        setHintTextColor(col(R.color.text_muted))
        setTextColor(col(R.color.text_primary))
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
        isSingleLine = true
        includeFontPadding = false
        background = rounded(col(R.color.card), 16f, 1f, col(R.color.card_stroke))
        setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
        tag = "list_search"
        setText(listQuery)
        setSelection(text.length)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val next = s?.toString() ?: ""
                if (next != listQuery) {
                    listQuery = next
                    refreshList()
                }
            }
        })
    }
    searchEdit = search
    col.addView(search, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) })

    // ── 필터 칩
    val chips = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        tag = "list_filters"
    }
    val filters = listOf(
        Triple(null, R.string.filter_all, "list_filter_all"),
        Triple(TxType.EXPENSE, R.string.filter_expense, "list_filter_expense"),
        Triple(TxType.INCOME, R.string.filter_income, "list_filter_income"),
        Triple(TxType.TRANSFER, R.string.filter_transfer, "list_filter_transfer"),
    )
    for ((type, res, tagName) in filters) {
        val selected = listFilter == type
        val chip = pillButton(
            getString(res),
            if (selected) col(R.color.white) else col(R.color.text_secondary),
            if (selected) col(R.color.brand) else col(R.color.card),
            strokeColor = if (selected) 0 else col(R.color.card_stroke),
            tag = tagName, heightDp = 32f, radiusDp = 16f, sizeSp = 12f, hPadDp = 12f,
        )
        chip.setOnClickListener {
            if (listFilter != type) {
                listFilter = type
                render()
            }
        }
        chips.addView(chip, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(6f) })
    }
    col.addView(chips, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6f) })

    val count = styledText("", 12f, col(R.color.text_muted)).apply {
        setPadding(dp(4f), dp(2f), dp(4f), dp(6f))
        tag = "list_count"
    }
    listCountView = count
    col.addView(count)

    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "list_scroll"
    }
    val box = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(14f), dp(4f), dp(14f), dp(4f))
        tag = "list_container"
        layoutParams = FrameLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12f) }
    }
    listContainer = box
    scroll.addView(box, FrameLayout.LayoutParams(MATCH, WRAP))
    col.addView(scroll, LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f })

    return col
}

/** 검색어·필터가 바뀔 때마다 목록만 다시 그린다(검색창 포커스 유지). */
internal fun MainActivity.refreshList() {
    val box = listContainer ?: return
    box.removeAllViews()
    val results = store.search(listQuery, listFilter) { categoryName(it) }
    listCountView?.text = getString(R.string.list_count, results.size)
    if (results.isEmpty()) {
        val emptyBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6f), dp(30f), dp(6f), dp(30f))
            tag = "list_empty"
        }
        emptyBox.addView(
            styledText(
                getString(if (listQuery.isBlank() && listFilter == null) R.string.list_empty else R.string.list_search_empty),
                15f, col(R.color.text_primary), bold = true,
            )
        )
        if (listQuery.isBlank() && listFilter == null) {
            emptyBox.addView(
                styledText(getString(R.string.list_empty_sub), 13f, col(R.color.text_secondary)).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(0, dp(6f), 0, 0)
                }
            )
        }
        box.addView(emptyBox)
        return
    }
    for ((i, t) in results.withIndex()) {
        if (i > 0) box.addView(divider())
        box.addView(txRow(t, showDate = true))
    }
}
