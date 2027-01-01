package com.jootaanim.budgetlog

import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun MainActivity.buildCalendarScreen(): View {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "calendar_scroll"
    }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16f), dp(2f), dp(16f), dp(16f))
        tag = "calendar_screen"
    }
    scroll.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))

    val period = currentPeriod()

    // ── 월 이동 줄
    val nav = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        tag = "cal_nav"
    }
    val prev = TextView(this).apply {
        text = "‹"
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 22f)
        setTextColor(col(R.color.text_primary))
        background = rippleBg(col(R.color.card), 14f)
        isClickable = true
        isFocusable = true
        tag = "cal_prev"
        layoutParams = LinearLayout.LayoutParams(dp(40f), dp(40f))
        setOnClickListener { shiftPeriod(-1); render() }
    }
    nav.addView(prev)
    val title = styledText(periodTitle(period), 17f, col(R.color.text_primary), bold = true).apply {
        gravity = Gravity.CENTER
        tag = "cal_month_label"
    }
    nav.addView(title, LinearLayout.LayoutParams(0, WRAP, 1f))
    val todayBtn = pillButton(
        getString(R.string.cal_today), col(R.color.brand), col(R.color.brand_soft),
        tag = "cal_today_btn", heightDp = 32f, radiusDp = 12f, sizeSp = 12f, hPadDp = 10f,
    )
    todayBtn.setOnClickListener {
        val today = LocalDate.now()
        selectedDate = today
        val p = store.periodForDate(today)
        viewYear = p.year
        viewMonth = p.month
        render()
    }
    nav.addView(todayBtn, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(6f) })
    val next = TextView(this).apply {
        text = "›"
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 22f)
        setTextColor(col(R.color.text_primary))
        background = rippleBg(col(R.color.card), 14f)
        isClickable = true
        isFocusable = true
        tag = "cal_next"
        layoutParams = LinearLayout.LayoutParams(dp(40f), dp(40f))
        setOnClickListener { shiftPeriod(1); render() }
    }
    nav.addView(next)
    col.addView(nav, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) })

    // ── 요약 카드 (수입 · 지출 · 남은 예산 진행 바)
    val list = store.txInPeriod(period)
    val income = store.totalIncome(list)
    val expense = store.totalExpense(list)
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(18f), dp(10f), dp(18f), dp(10f))
        tag = "cal_summary"
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) }
    }
    val sums = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    val incomeBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    incomeBox.addView(styledText(getString(R.string.cal_income), 12f, col(R.color.text_secondary)))
    incomeBox.addView(
        styledText(money(income), 19f, col(R.color.brand), bold = true).apply {
            tag = "cal_income_value"
            setPadding(0, dp(3f), 0, 0)
        }
    )
    sums.addView(incomeBox, LinearLayout.LayoutParams(0, WRAP, 1f))
    val expenseBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    expenseBox.addView(styledText(getString(R.string.cal_expense), 12f, col(R.color.text_secondary)))
    expenseBox.addView(
        styledText(money(expense), 19f, col(R.color.text_primary), bold = true).apply {
            tag = "cal_expense_value"
            setPadding(0, dp(3f), 0, 0)
        }
    )
    sums.addView(expenseBox, LinearLayout.LayoutParams(0, WRAP, 1f))
    card.addView(sums)

    val budget = store.monthlyBudget
    if (budget > 0L) {
        val remaining = budget - expense
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12f), 0, 0)
        }
        line.addView(styledText(getString(R.string.cal_budget_left), 13f, col(R.color.text_secondary)))
        line.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        line.addView(
            styledText(
                money(kotlin.math.abs(remaining)),
                14f,
                if (remaining >= 0) col(R.color.brand) else col(R.color.red_deep),
                bold = true,
            ).apply { tag = "cal_budget_left_value" }
        )
        card.addView(line)

        val ratio = (expense.toFloat() / budget.toFloat()).coerceIn(0f, 1f)
        val track = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(col(R.color.brand_track), 5f)
            clipToOutline = true
            weightSum = 100f
            tag = "cal_budget_progress"
            layoutParams = LinearLayout.LayoutParams(MATCH, dp(8f)).apply { topMargin = dp(8f) }
        }
        if (ratio > 0f) {
            track.addView(
                View(this).apply {
                    setBackgroundColor(if (remaining >= 0) col(R.color.brand) else col(R.color.red_now))
                    tag = "cal_budget_fill"
                    layoutParams = LinearLayout.LayoutParams(0, MATCH, ratio * 100f)
                }
            )
        }
        if (ratio < 1f) {
            track.addView(
                View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, MATCH, (1f - ratio) * 100f)
                }
            )
        }
        card.addView(track)

        val detail = if (remaining >= 0) {
            getString(R.string.cal_budget_used, money(expense), money(budget))
        } else {
            getString(R.string.cal_budget_over, money(-remaining))
        }
        card.addView(
            styledText(detail, 12f, col(R.color.text_secondary)).apply {
                tag = "cal_budget_detail"
                setPadding(0, dp(6f), 0, 0)
            }
        )
    } else {
        val hint = styledText(getString(R.string.cal_budget_hint), 13f, col(R.color.brand), medium = true).apply {
            tag = "cal_budget_hint"
            setPadding(0, dp(10f), 0, 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { showBudgetDialog() }
        }
        card.addView(hint)
    }
    col.addView(card)

    // ── 달력 격자
    val calCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(8f), dp(10f), dp(8f), dp(10f))
        tag = "cal_grid_card"
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) }
    }
    val weekdays = listOf(
        R.string.wd_sun, R.string.wd_mon, R.string.wd_tue, R.string.wd_wed,
        R.string.wd_thu, R.string.wd_fri, R.string.wd_sat,
    )
    val headerRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    for ((i, res) in weekdays.withIndex()) {
        val tv = styledText(
            getString(res), 12f,
            if (i == 0) col(R.color.red_now) else if (i == 6) col(R.color.brand) else col(R.color.text_secondary),
            bold = true,
        ).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        }
        headerRow.addView(tv)
    }
    calCard.addView(headerRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(4f) })

    val daySums = store.dailySums(list)
    val first = period.start
    val dow = first.dayOfWeek.value % 7 // 일요일 = 0
    val cellStart = first.minusDays(dow.toLong())
    val totalDays = ChronoUnit.DAYS.between(cellStart, period.end).toInt() + 1
    val weeks = (totalDays + 6) / 7
    val today = LocalDate.now()
    val grid = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "cal_grid"
    }
    for (w in 0 until weeks) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (d in 0 until 7) {
            val date = cellStart.plusDays((w * 7 + d).toLong())
            val inPeriod = !date.isBefore(period.start) && !date.isAfter(period.end)
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                // 요일 헤더와 같은 weight=1 칸의 정중앙에 날짜 숫자·미니 금액을 세로·가로 모두 가운데로 모은다.
                gravity = Gravity.CENTER
                tag = "cal_day_" + date.toString()
                layoutParams = LinearLayout.LayoutParams(0, dp(40f), 1f).apply {
                    setMargins(dp(1f), dp(1f), dp(1f), dp(1f))
                }
                if (inPeriod) {
                    isClickable = true
                    isFocusable = true
                    val selected = date == selectedDate
                    background = if (selected) {
                        rippleBg(col(R.color.brand_soft), 10f, strokeWidthDp = 1.5f, strokeColor = col(R.color.brand))
                    } else {
                        rippleBg(0x00000000, 10f)
                    }
                    setOnClickListener {
                        selectedDate = date
                        render()
                    }
                }
            }
            val isToday = date == today && inPeriod
            val isSelected = date == selectedDate && inPeriod
            val numColor = when {
                !inPeriod -> col(R.color.text_faint)
                isSelected -> col(R.color.brand_deep)
                isToday -> col(R.color.brand)
                date.dayOfWeek.value == 7 -> col(R.color.red_now)
                date.dayOfWeek.value == 6 -> col(R.color.brand)
                else -> col(R.color.text_primary)
            }
            cell.addView(
                styledText(date.dayOfMonth.toString(), 12f, numColor, bold = isSelected || isToday).apply {
                    includeFontPadding = false
                    // 세로 LinearLayout 기본 LayoutParams 는 width=MATCH_PARENT 라 START 로 붙는다.
                    // 칸 전체 폭을 쓰되 TextView 자체 gravity=CENTER 로 칸 중심축에 글자를 맞춘다.
                    gravity = Gravity.CENTER
                    tag = "cal_day_num_" + date.toString()
                },
                LinearLayout.LayoutParams(MATCH, WRAP),
            )
            val sum = daySums[date]
            val label = when {
                !inPeriod || sum == null -> ""
                sum.expense > 0 -> compactAmount(sum.expense)
                sum.income > 0 -> compactAmount(sum.income)
                else -> ""
            }
            if (label.isNotEmpty()) {
                cell.addView(
                    styledText(
                        label, 9f,
                        if (sum!!.expense > 0) col(R.color.red_deep) else col(R.color.brand),
                        medium = true,
                    ).apply {
                        includeFontPadding = false
                        gravity = Gravity.CENTER
                        maxLines = 1
                        setPadding(0, dp(1f), 0, 0)
                        tag = "cal_day_amt_" + date.toString()
                    },
                    LinearLayout.LayoutParams(MATCH, WRAP),
                )
            }
            row.addView(cell)
        }
        grid.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
    }
    calCard.addView(grid)
    col.addView(calCard)

    // ── 선택한 날 내역
    val dayHeader = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(4f), dp(2f), dp(2f), dp(6f))
    }
    dayHeader.addView(
        styledText(longDate(selectedDate), 16f, col(R.color.text_primary), bold = true).apply {
            tag = "cal_selected_title"
        },
        LinearLayout.LayoutParams(0, WRAP, 1f)
    )
    val addDay = pillButton(
        getString(R.string.cal_add_this_day), col(R.color.brand), col(R.color.brand_soft),
        tag = "cal_add_day", heightDp = 32f, radiusDp = 12f, sizeSp = 12f, hPadDp = 10f,
    )
    addDay.setOnClickListener { openInputForDate(selectedDate) }
    dayHeader.addView(addDay)
    col.addView(dayHeader)

    val dayList = store.txOnDate(selectedDate)
    val dayListBox = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(14f), dp(4f), dp(14f), dp(4f))
        tag = "cal_day_list"
    }
    if (dayList.isEmpty()) {
        dayListBox.addView(
            styledText(getString(R.string.cal_no_tx), 13f, col(R.color.text_secondary)).apply {
                setPadding(dp(2f), dp(14f), dp(2f), dp(14f))
                tag = "cal_day_empty"
            }
        )
    } else {
        for ((i, t) in dayList.withIndex()) {
            if (i > 0) dayListBox.addView(divider())
            dayListBox.addView(txRow(t))
        }
    }
    col.addView(dayListBox, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12f) })

    return scroll
}

internal fun MainActivity.openInputForDate(date: LocalDate) {
    editingId = null
    inputDate = date
    inputDigits = ""
    inputMemo = ""
    receiptNotice = false
    tab = MainActivity.TAB_ADD
    sub = null
    render()
}
