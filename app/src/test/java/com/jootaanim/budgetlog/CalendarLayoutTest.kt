package com.jootaanim.budgetlog

import android.content.Context
import android.graphics.drawable.RippleDrawable
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * v1.0.3 — 달력 날짜 숫자가 왼쪽 위로 쏠리던 문제 수정 검증.
 * 요일 헤더 · 날짜 셀 · 숫자 TextView 가 같은 가로 중심축에 있고, 선택 테두리 박스와 미니 금액도 가운데 정렬인지 실제 레이아웃 좌표로 확인한다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalendarLayoutTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun launch(): MainActivity {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        return controller.get()
    }

    private fun layoutFull(act: MainActivity, w: Int = 1080, h: Int = 1920) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, w, h)
        idle(2)
    }

    private fun find(root: View, tag: String): View? = findTagIn(root, tag)

    private fun absLeft(v: View): Int {
        var x = 0
        var cur: View? = v
        while (cur != null) {
            x += cur.left
            cur = cur.parent as? View
        }
        return x
    }

    private fun centerX(v: View): Float = absLeft(v) + v.width / 2f

    private fun weekdayHeaders(act: MainActivity): List<TextView> {
        val card = find(act.window.decorView, "cal_grid_card") as ViewGroup
        val headerRow = card.getChildAt(0) as ViewGroup
        return (0 until headerRow.childCount).map { headerRow.getChildAt(it) as TextView }
    }

    private fun gridRows(act: MainActivity): List<ViewGroup> {
        val grid = find(act.window.decorView, "cal_grid") as ViewGroup
        return (0 until grid.childCount).map { grid.getChildAt(it) as ViewGroup }
    }

    @Test
    fun weekdayHeaders_andDayCells_shareCenterAxis_andNumbersAreCentered() {
        val act = launch()
        val today = LocalDate.now()
        act.viewYear = today.year
        act.viewMonth = today.monthValue
        act.selectedDate = today
        act.selectTab(MainActivity.TAB_CALENDAR)
        idle()
        layoutFull(act)

        val headers = weekdayHeaders(act)
        assertEquals(7, headers.size)
        for (h in headers) {
            assertEquals("요일 헤더 가로 가운데", Gravity.CENTER_HORIZONTAL, h.gravity and Gravity.HORIZONTAL_GRAVITY_MASK)
            val lp = h.layoutParams as LinearLayout.LayoutParams
            assertEquals("요일 헤더 width=0", 0, lp.width)
            assertEquals("요일 헤더 weight=1", 1f, lp.weight, 0.0001f)
        }

        val rows = gridRows(act)
        assertTrue("달력 주 수 ≥ 4", rows.size >= 4)
        for ((r, row) in rows.withIndex()) {
            assertEquals("7칸", 7, row.childCount)
            for (c in 0 until 7) {
                val cell = row.getChildAt(c) as LinearLayout
                val lp = cell.layoutParams as LinearLayout.LayoutParams
                assertEquals("셀 width=0", 0, lp.width)
                assertEquals("셀 weight=1", 1f, lp.weight, 0.0001f)
                assertEquals("셀 가로 가운데", Gravity.CENTER_HORIZONTAL, cell.gravity and Gravity.HORIZONTAL_GRAVITY_MASK)
                assertEquals("셀 세로 가운데", Gravity.CENTER_VERTICAL, cell.gravity and Gravity.VERTICAL_GRAVITY_MASK)
                assertEquals("${r}행 ${c}열 셀 중심축 = 요일 헤더 중심축", centerX(headers[c]), centerX(cell), 1f)

                assertTrue("날짜 숫자 TextView", cell.childCount >= 1)
                val num = cell.getChildAt(0).asTextView("cal_day_num_")
                assertEquals("숫자 가로 가운데", Gravity.CENTER_HORIZONTAL, num.gravity and Gravity.HORIZONTAL_GRAVITY_MASK)
                assertEquals("숫자 세로 가운데", Gravity.CENTER_VERTICAL, num.gravity and Gravity.VERTICAL_GRAVITY_MASK)
                assertEquals("숫자 중심축 = 셀 중심축", centerX(cell), centerX(num), 1f)
                assertEquals("숫자 TextView 가 칸 폭 전체를 쓴다", cell.width, num.width)
                val nlp = num.layoutParams as LinearLayout.LayoutParams
                assertEquals(LinearLayout.LayoutParams.MATCH_PARENT, nlp.width)
                assertTrue("숫자가 칸 안에 들어온다", num.left >= 0 && num.right <= cell.width)
            }
        }
    }

    @Test
    fun selectedDay_number_isCenteredInsideBlueBorderBox_withBalancedPadding() {
        val act = launch()
        val today = LocalDate.now()
        act.viewYear = today.year
        act.viewMonth = today.monthValue
        act.selectedDate = today
        act.selectTab(MainActivity.TAB_CALENDAR)
        idle()
        layoutFull(act)

        val cell = find(act.window.decorView, "cal_day_$today")
        assertNotNull(cell)
        assertTrue("선택된 날짜는 둥근 테두리 박스 배경", cell!!.background is RippleDrawable)
        val num = find(act.window.decorView, "cal_day_num_$today") as TextView
        assertEquals(today.dayOfMonth.toString(), num.text.toString())

        val topGap = num.top
        val bottomGap = cell.height - num.bottom
        assertTrue("선택 박스 안 위·아래 여백 균형: 위 $topGap · 아래 $bottomGap", Math.abs(topGap - bottomGap) <= 2)
        assertTrue("위 여백에 여유 ≥ 8dp: $topGap", topGap >= act.dp(8f))
        assertTrue("아래 여백에 여유 ≥ 8dp: $bottomGap", bottomGap >= act.dp(8f))
        assertEquals("숫자 가로 중심", cell.width / 2f, (num.left + num.right) / 2f, 1.5f)
        assertEquals("숫자 세로 중심", cell.height / 2f, (num.top + num.bottom) / 2f, 1.5f)
        assertEquals("선택 박스 높이 40dp 유지", act.dp(40f), cell.height)

        // 다른 날짜를 눌러도 새 선택 칸에서 같은 정렬이 유지된다
        val other = LocalDate.of(today.year, today.monthValue, if (today.dayOfMonth == 1) 2 else 1)
        find(act.window.decorView, "cal_day_$other")!!.performClick()
        idle()
        layoutFull(act)
        val cell2 = find(act.window.decorView, "cal_day_$other")!!
        val num2 = find(act.window.decorView, "cal_day_num_$other") as TextView
        assertTrue(cell2.background is RippleDrawable)
        assertTrue("선택 박스 안 위·아래 여백 균형", Math.abs(num2.top - (cell2.height - num2.bottom)) <= 2)
        assertEquals("숫자 가로 중심", cell2.width / 2f, (num2.left + num2.right) / 2f, 1.5f)
    }

    @Test
    fun daysWithIncomeOrExpense_haveMiniAmountCenteredBelowNumber() {
        val act = launch()
        val today = LocalDate.now()
        val y = today.year
        val m = today.monthValue
        val expenseDay = LocalDate.of(y, m, 10)
        val incomeDay = LocalDate.of(y, m, 15)
        val plainDay = LocalDate.of(y, m, 20)
        act.store.addTransaction(
            Transaction(
                id = "t_exp", type = TxType.EXPENSE, amount = 12_000, categoryId = "food",
                method = "card", memo = "", date = expenseDay.toString(), createdAt = 1L,
            )
        )
        act.store.addTransaction(
            Transaction(
                id = "t_inc", type = TxType.INCOME, amount = 3_250_000, categoryId = "salary",
                method = "account", memo = "", date = incomeDay.toString(), createdAt = 2L,
            )
        )
        act.viewYear = y
        act.viewMonth = m
        act.selectedDate = today
        act.selectTab(MainActivity.TAB_CALENDAR)
        idle()
        layoutFull(act)

        for ((date, expectedLabel) in listOf(expenseDay to "1.2만", incomeDay to "325만")) {
            val cell = find(act.window.decorView, "cal_day_$date") as LinearLayout
            val num = find(act.window.decorView, "cal_day_num_$date") as TextView
            val amt = find(act.window.decorView, "cal_day_amt_$date") as TextView
            assertEquals(expectedLabel, amt.text.toString())
            assertEquals("미니 금액 가로 가운데", Gravity.CENTER_HORIZONTAL, amt.gravity and Gravity.HORIZONTAL_GRAVITY_MASK)
            assertEquals("미니 금액 중심축 = 셀 중심축", centerX(cell), centerX(amt), 1f)
            assertEquals("미니 금액 폭 = 칸 폭", cell.width, amt.width)
            assertTrue("미니 금액은 날짜 숫자 아래", amt.top >= num.bottom)
            assertTrue("미니 금액이 칸 안에 들어온다", amt.bottom <= cell.height)
            assertTrue("숫자+금액 묶음 위·아래 균형", Math.abs(num.top - (cell.height - amt.bottom)) <= 3)
            assertTrue("위 여백 ≥ 3dp", num.top >= act.dp(3f))
            assertEquals("숫자 가로 중심", cell.width / 2f, (num.left + num.right) / 2f, 1.5f)

            // 금액이 있는 날짜의 숫자도 왼쪽 위가 아니라 가운데 축 위에 있다
            assertEquals("숫자 중심축 = 셀 중심축", centerX(cell), centerX(num), 1f)
        }

        // 금액이 없는 날은 숫자만 칸 세로 가운데
        val plainCell = find(act.window.decorView, "cal_day_$plainDay")!!
        val plainNum = find(act.window.decorView, "cal_day_num_$plainDay") as TextView
        assertEquals("금액 없는 날 숫자 세로 중심", plainCell.height / 2f, (plainNum.top + plainNum.bottom) / 2f, 1.5f)
    }
}

private fun View.asTextView(tagPrefix: String): TextView {
    assertTrue("TextView 가 아니다: ${this.tag}", this is TextView)
    assertTrue("날짜 숫자 태그가 아니다: ${this.tag}", this.tag.toString().startsWith(tagPrefix))
    return this as TextView
}
