package com.jootaanim.budgetlog

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 카테고리별 지출 도넛 차트 — 조각(비율, 색)을 원형으로 그린다. */
class DonutChartView(context: Context) : View(context) {
    var segments: List<Pair<Float, Int>> = emptyList()
    var centerTop: String = ""
    var centerBottom: String = ""

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val size = minOf(w, h)
        val stroke = size * 0.24f
        val cx = w / 2f
        val cy = h / 2f
        val r = (size - stroke) / 2f - 2f
        rect.set(cx - r, cy - r, cx + r, cy + r)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.strokeCap = Paint.Cap.BUTT
        paint.color = context.col(R.color.fill)
        canvas.drawArc(rect, 0f, 360f, false, paint)

        var start = -90f
        val total = segments.sumOf { it.first.toDouble() }.toFloat()
        if (total > 0f) {
            for ((frac, color) in segments) {
                val sweep = 360f * frac / total
                paint.color = color
                canvas.drawArc(rect, start, sweep, false, paint)
                start += sweep
            }
        }

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = context.col(R.color.text_primary)
        textPaint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        textPaint.textSize = size * 0.13f
        canvas.drawText(centerTop, cx, cy + size * 0.02f, textPaint)
        textPaint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        textPaint.color = context.col(R.color.text_secondary)
        textPaint.textSize = size * 0.085f
        canvas.drawText(centerBottom, cx, cy + size * 0.15f, textPaint)
    }
}

/** 최근 6개월 지출 막대 차트 — 마지막(이번 기간) 막대를 강조한다. */
class BarChartView(context: Context) : View(context) {
    var bars: List<Pair<String, Long>> = emptyList()
    var highlightColor: Int = context.col(R.color.brand)
    var barColor: Int = context.col(R.color.brand_track)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || bars.isEmpty()) return
        val labelH = dpLocal(18f)
        val chartH = h - labelH
        val maxVal = bars.maxOf { it.second }.coerceAtLeast(1L)
        val n = bars.size
        val slot = w / n
        val barW = slot * 0.46f

        for (i in 0 until n) {
            val (label, value) = bars[i]
            val cx = slot * i + slot / 2f
            val left = cx - barW / 2f
            val right = cx + barW / 2f

            // 트랙
            paint.color = context.col(R.color.fill)
            canvas.drawRoundRect(RectF(left, 0f, right, chartH), barW / 3f, barW / 3f, paint)

            val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            if (ratio > 0f) {
                val barH = (chartH * ratio).coerceAtLeast(barW / 3f)
                paint.color = if (i == n - 1) highlightColor else barColor
                canvas.drawRoundRect(RectF(left, chartH - barH, right, chartH), barW / 3f, barW / 3f, paint)
            }

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = dpLocal(11f)
            textPaint.color = context.col(if (i == n - 1) R.color.text_primary else R.color.text_muted)
            textPaint.typeface = if (i == n - 1) {
                android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            } else {
                android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
            }
            canvas.drawText(label, cx, h - dpLocal(4f), textPaint)
        }
    }

    private fun dpLocal(v: Float): Float = v * resources.displayMetrics.density
}

internal fun MainActivity.buildStatsScreen(): View {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "stats_scroll"
    }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16f), dp(2f), dp(16f), dp(16f))
        tag = "stats_screen"
    }
    scroll.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))

    val period = currentPeriod()
    val list = store.txInPeriod(period)
    val expense = store.totalExpense(list)
    val income = store.totalIncome(list)

    // ── 기간 이동
    val nav = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        tag = "stats_nav"
    }
    val prev = TextView(this).apply {
        text = "‹"
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 22f)
        setTextColor(col(R.color.text_primary))
        background = rippleBg(col(R.color.card), 14f)
        isClickable = true
        isFocusable = true
        tag = "stats_prev"
        layoutParams = LinearLayout.LayoutParams(dp(40f), dp(40f))
        setOnClickListener { shiftPeriod(-1); render() }
    }
    nav.addView(prev)
    nav.addView(
        styledText(periodTitle(period), 17f, col(R.color.text_primary), bold = true).apply {
            gravity = Gravity.CENTER
            tag = "stats_month_label"
        },
        LinearLayout.LayoutParams(0, WRAP, 1f)
    )
    val next = TextView(this).apply {
        text = "›"
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 22f)
        setTextColor(col(R.color.text_primary))
        background = rippleBg(col(R.color.card), 14f)
        isClickable = true
        isFocusable = true
        tag = "stats_next"
        layoutParams = LinearLayout.LayoutParams(dp(40f), dp(40f))
        setOnClickListener { shiftPeriod(1); render() }
    }
    nav.addView(next)
    col.addView(nav, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) })

    // ── 요약 카드
    val summary = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = cardBackground(22f)
        setPadding(dp(18f), dp(14f), dp(18f), dp(14f))
        tag = "stats_summary"
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) }
    }
    val expBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    expBox.addView(styledText(getString(R.string.stats_expense), 12f, col(R.color.text_secondary)))
    expBox.addView(
        styledText(money(expense), 20f, col(R.color.text_primary), bold = true).apply {
            tag = "stats_expense_value"
            setPadding(0, dp(3f), 0, 0)
        }
    )
    summary.addView(expBox, LinearLayout.LayoutParams(0, WRAP, 1f))
    val incBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    incBox.addView(styledText(getString(R.string.stats_income), 12f, col(R.color.text_secondary)))
    incBox.addView(
        styledText(money(income), 20f, col(R.color.brand), bold = true).apply {
            tag = "stats_income_value"
            setPadding(0, dp(3f), 0, 0)
        }
    )
    summary.addView(incBox, LinearLayout.LayoutParams(0, WRAP, 1f))
    col.addView(summary)

    if (store.monthlyBudget > 0L) {
        val pct = ((expense.toDouble() / store.monthlyBudget.toDouble()) * 100.0).toInt()
        col.addView(
            styledText(getString(R.string.stats_budget_rate, pct.toString()), 12f, col(R.color.text_secondary)).apply {
                setPadding(dp(4f), 0, dp(4f), dp(8f))
                tag = "stats_budget_rate"
            }
        )
    }

    // ── 카테고리별 지출 (도넛 + 목록)
    col.addView(sectionTitle(R.string.stats_by_category))
    val breakdown = store.categoryBreakdown(list)
    val catCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(16f), dp(14f), dp(16f), dp(12f))
        tag = "stats_category_card"
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) }
    }
    if (breakdown.isEmpty()) {
        catCard.addView(
            styledText(getString(R.string.stats_empty), 14f, col(R.color.text_secondary)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(18f), 0, dp(18f))
                tag = "stats_empty"
            }
        )
    } else {
        val donut = DonutChartView(this).apply {
            segments = breakdown.map { (c, sum) -> sum.toFloat() to Defaults.categoryColor(this@buildStatsScreen, c.colorIndex) }
            centerTop = compactAmount(expense)
            centerBottom = getString(R.string.stats_expense)
            tag = "stats_donut"
        }
        val donutWrap = FrameLayout(this).apply { tag = "stats_donut_wrap" }
        donutWrap.addView(
            donut,
            FrameLayout.LayoutParams(dp(160f), dp(160f)).apply { gravity = Gravity.CENTER }
        )
        catCard.addView(donutWrap, LinearLayout.LayoutParams(MATCH, dp(168f)).apply { bottomMargin = dp(6f) })

        for ((c, sum) in breakdown) {
            val pct = if (expense > 0) Math.round(sum * 100.0 / expense).toInt() else 0
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2f), dp(7f), dp(2f), dp(7f))
                tag = "stats_cat_" + c.id
            }
            row.addView(
                View(this).apply {
                    background = rounded(Defaults.categoryColor(this@buildStatsScreen, c.colorIndex), 5f)
                    layoutParams = LinearLayout.LayoutParams(dp(10f), dp(10f))
                }
            )
            row.addView(
                styledText(categoryName(c), 14f, col(R.color.text_primary), medium = true).apply {
                    maxLines = 1
                },
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(8f) }
            )
            row.addView(
                styledText("$pct%", 13f, col(R.color.text_secondary)).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(44f), WRAP).apply { gravity = Gravity.END }
                    gravity = Gravity.END
                }
            )
            row.addView(
                styledText(money(sum), 14f, col(R.color.text_primary), bold = true).apply {
                    gravity = Gravity.END
                    minWidth = dp(84f)
                },
                LinearLayout.LayoutParams(WRAP, WRAP)
            )
            catCard.addView(row)
        }
    }
    col.addView(catCard)

    // ── 최근 6개월 지출 막대 차트
    col.addView(sectionTitle(R.string.stats_trend))
    val trendCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(16f), dp(14f), dp(16f), dp(12f))
        tag = "stats_trend_card"
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10f) }
    }
    val months = ArrayList<Period>()
    var cur = period
    for (i in 0 until 6) {
        months.add(cur)
        cur = store.prevPeriod(cur)
    }
    months.reverse()
    val locale = resources.configuration.locales[0]
    val formatter = DateTimeFormatter.ofPattern("M", locale)
    val bars = months.map { p -> formatter.format(p.start) to store.totalExpense(store.txInPeriod(p)) }
    val chart = BarChartView(this).apply {
        this.bars = bars
        tag = "stats_bar_chart"
    }
    trendCard.addView(chart, LinearLayout.LayoutParams(MATCH, dp(128f)))
    col.addView(trendCard)

    return scroll
}
