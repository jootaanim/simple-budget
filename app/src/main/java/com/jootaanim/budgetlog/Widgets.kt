package com.jootaanim.budgetlog

import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun MainActivity.sectionCard(tagName: String): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    background = cardBackground(22f)
    setPadding(dp(18f), dp(6f), dp(18f), dp(6f))
    tag = tagName
    layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12f) }
}

internal fun MainActivity.sectionTitle(res: Int): TextView = styledText(
    getString(res), 14f, col(R.color.text_secondary), bold = true
).apply {
    setPadding(dp(4f), dp(14f), dp(4f), dp(8f))
}

internal fun MainActivity.divider(): View = View(this).apply {
    setBackgroundColor(col(R.color.divider))
    layoutParams = LinearLayout.LayoutParams(MATCH, dp(1f))
}

internal fun MainActivity.amountColor(type: TxType): Int = when (type) {
    TxType.EXPENSE -> col(R.color.text_primary)
    TxType.INCOME -> col(R.color.brand)
    TxType.TRANSFER -> col(R.color.text_secondary)
}

internal fun MainActivity.signedAmount(t: Transaction): String = when (t.type) {
    TxType.EXPENSE -> "-" + money(t.amount)
    TxType.INCOME -> "+" + money(t.amount)
    TxType.TRANSFER -> money(t.amount)
}

/** 달력 칸에 들어가는 짧은 금액 — 12,400 → "1.2만" (한국어) / "12.4k" (그 외). */
internal fun MainActivity.compactAmount(amount: Long): String {
    val ko = resources.configuration.locales[0].language == "ko"
    return if (ko) {
        when {
            amount >= 100_000_000L -> trimZero(amount / 100_000_000.0) + "억"
            amount >= 10_000L -> trimZero(amount / 10_000.0) + "만"
            amount >= 1_000L -> trimZero(amount / 1_000.0) + "천"
            else -> amount.toString()
        }
    } else {
        when {
            amount >= 1_000_000L -> trimZero(amount / 1_000_000.0) + "M"
            amount >= 1_000L -> trimZero(amount / 1_000.0) + "k"
            else -> amount.toString()
        }
    }
}

private fun trimZero(v: Double): String {
    val s = String.format(Locale.US, "%.1f", v)
    return if (s.endsWith(".0")) s.dropLast(2) else s
}

/** 내역 한 줄 — 카테고리 색 점 · 카테고리/메모 · 결제수단 · 금액. */
internal fun MainActivity.txRow(t: Transaction, showDate: Boolean = false): View {
    val cat = store.categoryById(t.categoryId)
    val colorIndex = cat?.colorIndex ?: 0
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(2f), dp(10f), dp(2f), dp(10f))
        isClickable = true
        isFocusable = true
        background = rippleBg(col(R.color.card), 12f)
        tag = "tx_row_" + t.id
        setOnClickListener { showTxActions(t) }
    }
    val dot = TextView(this).apply {
        text = categoryName(cat).take(1).ifEmpty { "·" }
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setTextColor(col(R.color.white))
        typeface = boldTypeface()
        includeFontPadding = false
        background = rounded(Defaults.categoryColor(this@txRow, colorIndex), 12f)
        layoutParams = LinearLayout.LayoutParams(dp(34f), dp(34f))
    }
    row.addView(dot)

    val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    texts.addView(
        styledText(categoryNameById(t.categoryId, t.type), 15f, col(R.color.text_primary), bold = true).apply {
            maxLines = 1
            tag = "tx_cat_" + t.id
        }
    )
    val sub = buildString {
        if (t.memo.isNotBlank()) append(t.memo)
        if (showDate) {
            if (isNotEmpty()) append(" · ")
            append(shortDate(t.date))
        }
        val method = if (t.type == TxType.TRANSFER) "" else Defaults.methodLabel(this@txRow, t.method)
        if (method.isNotEmpty()) {
            if (isNotEmpty()) append(" · ")
            append(method)
        }
    }
    if (sub.isNotEmpty()) {
        texts.addView(
            styledText(sub, 12f, col(R.color.text_secondary)).apply {
                maxLines = 1
                tag = "tx_sub_" + t.id
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(2f) }
        )
    }
    row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(12f) })

    row.addView(
        styledText(signedAmount(t), 15f, amountColor(t.type), bold = true).apply {
            gravity = Gravity.END
            tag = "tx_amount_" + t.id
        },
        LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(8f) }
    )
    return row
}

internal fun MainActivity.shortDate(iso: String): String {
    val d = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    val locale = resources.configuration.locales[0]
    return DateTimeFormatter.ofPattern("M/d", locale).format(d)
}

internal fun MainActivity.longDate(d: LocalDate): String {
    val locale = resources.configuration.locales[0]
    return DateTimeFormatter.ofPattern("M월 d일 EEE", locale).format(d)
}

internal fun MainActivity.periodTitle(p: Period): String {
    val locale = resources.configuration.locales[0]
    return DateTimeFormatter.ofPattern("y년 M월", locale).format(p.start)
}

/** 내역을 눌렀을 때 — 수정 / 삭제 선택. */
internal fun MainActivity.showTxActions(t: Transaction) {
    val view = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22f), dp(6f), dp(22f), dp(4f))
    }
    view.addView(styledText(categoryNameById(t.categoryId, t.type), 18f, col(R.color.text_primary), bold = true))
    view.addView(
        styledText(signedAmount(t) + "  ·  " + t.date, 14f, col(R.color.text_secondary)).apply {
            setPadding(0, dp(4f), 0, dp(10f))
        }
    )
    val editBtn = pillButton(
        getString(R.string.list_edit), col(R.color.white), col(R.color.brand),
        tag = "tx_action_edit",
        heightDp = 44f, radiusDp = 14f, sizeSp = 15f,
    )
    editBtn.layoutParams = LinearLayout.LayoutParams(MATCH, dp(44f)).apply { bottomMargin = dp(8f) }
    view.addView(editBtn)
    val deleteBtn = pillButton(
        getString(R.string.btn_delete), col(R.color.red_deep), col(R.color.red_soft),
        tag = "tx_action_delete",
        heightDp = 44f, radiusDp = 14f, sizeSp = 15f,
    )
    deleteBtn.layoutParams = LinearLayout.LayoutParams(MATCH, dp(44f))
    view.addView(deleteBtn)

    val dialog: AlertDialog = MaterialAlertDialogBuilder(this)
        .setView(view)
        .setNegativeButton(R.string.btn_cancel, null)
        .create()
    editBtn.setOnClickListener {
        dialog.dismiss()
        startEditTransaction(t)
    }
    deleteBtn.setOnClickListener {
        dialog.dismiss()
        confirmDeleteTransaction(t)
    }
    dialog.show()
}

internal fun MainActivity.confirmDeleteTransaction(t: Transaction) {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.list_delete_title)
        .setMessage(R.string.list_delete_msg)
        .setNegativeButton(R.string.btn_cancel, null)
        .setPositiveButton(R.string.btn_delete) { _, _ ->
            if (store.deleteTransaction(t.id)) {
                toast(getString(R.string.list_deleted))
                render()
            }
        }
        .show()
}

internal fun MainActivity.startEditTransaction(t: Transaction) {
    editingId = t.id
    inputType = t.type
    inputDigits = t.amount.toString()
    inputCategoryId = t.categoryId
    inputMethod = t.method
    inputMemo = t.memo
    inputDate = runCatching { LocalDate.parse(t.date) }.getOrDefault(LocalDate.now())
    tab = MainActivity.TAB_ADD
    sub = null
    render()
}

/** 뷰 트리에서 tag 가 같은 첫 뷰를 찾는다(테스트에서 화면 요소를 집을 때 쓴다). */
internal fun findTagIn(root: View, tag: String): View? {
    if (root.tag == tag) return root
    if (root is android.view.ViewGroup) {
        for (i in 0 until root.childCount) {
            val found = findTagIn(root.getChildAt(i), tag)
            if (found != null) return found
        }
    }
    return null
}

internal fun MainActivity.showToastShort(text: String) {
    Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}

internal fun MainActivity.boldText(text: String, sizeSp: Float, color: Int): TextView =
    styledText(text, sizeSp, color, bold = true).apply { typeface = Typeface.create("sans-serif", Typeface.BOLD) }
