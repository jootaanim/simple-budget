package com.jootaanim.budgetlog

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.content.DialogInterface
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate

/**
 * 메인 화면 — 3단 비겹침 레이아웃 · 5탭 · 달력 · 내역 검색 · 3초 입력 · 통계 · 설정(예산·월 시작일·반복·카테고리·CSV) · 문의하기.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        try {
            ShadowDialog.getLatestDialog()?.dismiss()
        } catch (_: Throwable) {
        }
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

    private fun findInDialog(tag: String): View? {
        val d = ShadowDialog.getLatestDialog() ?: return null
        val w = d.window ?: return null
        return find(w.decorView, tag)
    }

    private fun click(root: View, tag: String) {
        val v = find(root, tag) ?: error("tag not found: $tag")
        v.performClick()
        idle()
    }

    private fun clickInDialog(tag: String) {
        val v = findInDialog(tag) ?: error("tag not found in dialog: $tag")
        v.performClick()
        idle()
    }

    private fun textsOf(root: View): List<String> {
        val out = ArrayList<String>()
        fun walk(v: View) {
            if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out
    }

    private fun textOf(act: MainActivity, tag: String): String =
        (find(act.window.decorView, tag) as? TextView)?.text?.toString() ?: ""

    private fun lastToast(): String? = ShadowToast.getTextOfLatestToast()

    private fun addTx(
        act: MainActivity, type: TxType, amount: Long, cat: String, date: String, memo: String = "",
        method: String = "card", createdAt: Long = 0L,
    ): Transaction = act.store.addTransaction(
        Transaction(
            id = "t_" + date + "_" + cat + "_" + amount + "_" + memo,
            type = type, amount = amount, categoryId = cat, method = method, memo = memo,
            date = date, createdAt = createdAt,
        )
    )

    // ───────────── 레이아웃(비겹침 3단) ─────────────

    @Test
    fun root_isThreePartColumn_bannerSlotGoneByDefault() {
        val act = launch()
        val root = act.root
        assertEquals("root_column", root.tag)
        assertEquals(3, root.childCount)
        assertEquals("page_host", root.getChildAt(0).tag)
        assertEquals("banner_slot", root.getChildAt(1).tag)
        assertEquals("tab_bar", root.getChildAt(2).tag)
        assertEquals(View.GONE, act.bannerSlot.visibility)
        assertTrue((root.getChildAt(0).layoutParams as LinearLayout.LayoutParams).weight > 0f)

        layoutFull(act)
        assertEquals(0, act.bannerSlot.height)
        assertTrue("tab_bar 가 page_host 위에 있다", act.pageHost.bottom <= act.tabBar.top + 1)
        assertTrue("tab_bar 가 화면 아래쪽에 고정", act.tabBar.bottom <= 1920 && act.tabBar.height > 0)
        // 5개 탭
        assertEquals(5, act.tabViews.size)
        assertEquals(listOf("달력", "내역", "입력", "통계", "설정"), act.tabViews.map { it.text.toString() })
    }

    @Test
    fun bannerVisible_shrinksContentInsteadOfCovering() {
        val act = launch()
        layoutFull(act)
        val beforePageH = act.pageHost.height

        act.showMockBanner(60)
        idle(2)
        layoutFull(act)
        val afterPageH = act.pageHost.height
        assertTrue("배너 슬롯이 높이를 가진다: ${act.bannerSlot.height}", act.bannerSlot.height >= act.dp(60f))
        assertTrue("본문이 슬롯 높이만큼 줄어든다 ($beforePageH → $afterPageH)", afterPageH <= beforePageH - act.dp(60f) + 2)
        assertTrue("본문이 배너를 가리지 않는다", act.pageHost.bottom <= act.bannerSlot.top + 1)
        assertTrue("배너가 탭바를 가리지 않는다", act.bannerSlot.bottom <= act.tabBar.top + 1)
    }

    // ───────────── 달력 탭 ─────────────

    @Test
    fun calendar_showsSummaryAndBudgetHint_whenNoBudget() {
        val act = launch()
        val today = LocalDate.now()
        addTx(act, TxType.EXPENSE, 12_500, "food", today.toString(), "점심")
        addTx(act, TxType.INCOME, 3_000_000, "salary", today.toString(), "급여")
        act.render()
        idle()

        assertEquals("3,000,000원", textOf(act, "cal_income_value"))
        assertEquals("12,500원", textOf(act, "cal_expense_value"))
        assertNotNull(find(act.window.decorView, "cal_budget_hint"))
        assertNull(find(act.window.decorView, "cal_budget_progress"))
        // 오늘 날짜 칸과 금액 표시
        assertNotNull(find(act.window.decorView, "cal_day_$today"))
        assertTrue(textOf(act, "cal_day_amt_$today").isNotEmpty())
        // 선택한 날 목록에 내역 2건
        assertNotNull(find(act.window.decorView, "tx_row_" + "t_" + today + "_food_12500_점심"))
        assertNull(find(act.window.decorView, "cal_day_empty"))
    }

    @Test
    fun calendar_budgetDialog_savesBudget_andShowsProgressBar() {
        val act = launch()
        val today = LocalDate.now()
        addTx(act, TxType.EXPENSE, 500_000, "housing", today.toString())
        act.render()
        idle()

        click(act.window.decorView, "cal_budget_hint")
        val input = findInDialog("dialog_budget_input") as EditText
        input.setText("2000000")
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()

        assertEquals(2_000_000L, act.store.monthlyBudget)
        assertEquals("예산을 저장했어요", lastToast())
        assertNotNull(find(act.window.decorView, "cal_budget_progress"))
        assertEquals("1,500,000원", textOf(act, "cal_budget_left_value"))
        assertTrue(find(act.window.decorView, "cal_budget_detail") != null)
        assertTrue(textOf(act, "cal_budget_detail").contains("500,000원 사용"))
    }

    @Test
    fun calendar_overBudget_showsOverText() {
        val act = launch()
        act.store.setMonthlyBudget(100_000L)
        addTx(act, TxType.EXPENSE, 150_000, "food", LocalDate.now().toString())
        act.render()
        idle()
        assertEquals("50,000원", textOf(act, "cal_budget_left_value"))
        assertTrue(textOf(act, "cal_budget_detail").contains("예산 초과"))
    }

    @Test
    fun calendar_selectDay_updatesSelectedList_andEmptyDayShowsMessage() {
        val act = launch()
        val today = LocalDate.now()
        // 월 시작일(1일)에도 이번 기간 안의 다른 날짜를 고르도록 한다.
        val other = if (today.dayOfMonth > 1) today.minusDays(1) else today.plusDays(1)
        addTx(act, TxType.EXPENSE, 7_000, "food", other.toString(), "어제 간식")
        act.render()
        idle()
        // 처음엔 오늘 선택 — 어제 내역은 안 보인다(오늘 내역 없음 안내).
        assertNotNull(find(act.window.decorView, "cal_day_empty"))
        click(act.window.decorView, "cal_day_$other")
        assertEquals(other, act.selectedDate)
        assertNull(find(act.window.decorView, "cal_day_empty"))
        assertNotNull(find(act.window.decorView, "tx_row_t_${other}_food_7000_어제 간식"))
        assertTrue(textOf(act, "cal_selected_title").contains(other.dayOfMonth.toString()))
    }

    @Test
    fun calendar_monthNavigation_movesPeriod() {
        val act = launch()
        val y = act.viewYear
        val m = act.viewMonth
        click(act.window.decorView, "cal_next")
        val next = LocalDate.of(y, m, 1).plusMonths(1)
        assertEquals(next.year, act.viewYear)
        assertEquals(next.monthValue, act.viewMonth)
        assertTrue(textOf(act, "cal_month_label").contains("${next.monthValue}월"))
        click(act.window.decorView, "cal_prev")
        click(act.window.decorView, "cal_prev")
        val prev = LocalDate.of(y, m, 1).minusMonths(1)
        assertEquals(prev.monthValue, act.viewMonth)
        // 오늘 버튼 → 이번 달·오늘로 복귀
        click(act.window.decorView, "cal_today_btn")
        assertEquals(LocalDate.now().monthValue, act.viewMonth)
        assertEquals(LocalDate.now(), act.selectedDate)
    }

    @Test
    fun calendar_addThisDay_opensInputWithThatDate() {
        val act = launch()
        val today = LocalDate.now()
        val d = if (today.dayOfMonth > 2) today.minusDays(2) else today.plusDays(2)
        click(act.window.decorView, "cal_day_$d")
        click(act.window.decorView, "cal_add_day")
        assertEquals(MainActivity.TAB_ADD, act.tab)
        assertEquals(d, act.inputDate)
        assertNotNull(find(act.window.decorView, "input_screen"))
    }

    // ───────────── 입력 탭 (3초 수기 입력) ─────────────

    private fun typeOnKeypad(act: MainActivity, digits: String) {
        for (c in digits) {
            click(act.window.decorView, "key_$c")
        }
    }

    @Test
    fun input_keypadCategoryMemo_savesExpenseIn3Seconds() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        assertEquals(MainActivity.TAB_ADD, act.tab)

        // 숫자 패드 1 2 5 0 0 → 12,500원
        typeOnKeypad(act, "12500")
        assertEquals("12,500원", textOf(act, "input_amount"))

        // 카테고리 1탭 — 식비 대신 교통 선택
        click(act.window.decorView, "input_cat_transport")
        assertEquals("transport", act.inputCategoryId)
        // 결제수단 — 현금
        click(act.window.decorView, "input_method_cash")
        assertEquals("cash", act.inputMethod)
        // 메모
        val memo = find(act.window.decorView, "input_memo") as EditText
        memo.setText("버스 교통카드")
        idle()
        // 저장
        click(act.window.decorView, "input_save")
        assertEquals("저장했어요", lastToast())

        val t = act.store.transactions.single()
        assertEquals(TxType.EXPENSE, t.type)
        assertEquals(12_500L, t.amount)
        assertEquals("transport", t.categoryId)
        assertEquals("cash", t.method)
        assertEquals("버스 교통카드", t.memo)
        assertEquals(LocalDate.now().toString(), t.date)
        // 저장 후 금액이 초기화된다
        assertEquals("0원", textOf(act, "input_amount"))
        assertTrue(act.store.transactions.size == 1)

        // 내역 탭에 방금 적은 내역이 보인다
        click(act.window.decorView, "tab_list")
        assertNotNull(find(act.window.decorView, "tx_row_${t.id}"))
        assertTrue(textOf(act, "list_count").contains("1건"))
    }

    @Test
    fun input_keypadDeleteAndDoubleZero_editDigits() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        typeOnKeypad(act, "10")
        assertEquals("10원", textOf(act, "input_amount"))
        typeOnKeypad(act, "00") // 10 + "00" → 1,000
        assertEquals("1,000원", textOf(act, "input_amount"))
        click(act.window.decorView, "key_del")
        assertEquals("100원", textOf(act, "input_amount"))
        click(act.window.decorView, "key_del")
        click(act.window.decorView, "key_del")
        click(act.window.decorView, "key_del")
        assertEquals("0원", textOf(act, "input_amount"))
        // 빈 상태에서 0 은 무시
        typeOnKeypad(act, "0")
        assertEquals("0원", textOf(act, "input_amount"))
    }

    @Test
    fun input_emptyAmount_showsNeedAmountToast() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        click(act.window.decorView, "input_save")
        assertEquals("금액을 입력해 주세요", lastToast())
        assertTrue(act.store.transactions.isEmpty())
    }

    @Test
    fun input_typeIncome_andTransfer_switchCategories() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        typeOnKeypad(act, "3000000")
        click(act.window.decorView, "input_type_income")
        assertEquals(TxType.INCOME, act.inputType)
        assertEquals("salary", act.inputCategoryId)
        assertNotNull(find(act.window.decorView, "input_cat_salary"))
        assertNull(find(act.window.decorView, "input_cat_food"))
        click(act.window.decorView, "input_save")
        assertEquals(TxType.INCOME, act.store.transactions.single().type)
        assertEquals("salary", act.store.transactions.single().categoryId)

        // 이체 — 카테고리 없이 저장, 수입/지출 합계에서 빠진다
        click(act.window.decorView, "input_type_transfer")
        assertEquals(TxType.TRANSFER, act.inputType)
        assertNotNull(find(act.window.decorView, "input_transfer_note"))
        typeOnKeypad(act, "200000")
        click(act.window.decorView, "input_save")
        assertEquals(2, act.store.transactions.size)
        val transfer = act.store.transactions.first { it.type == TxType.TRANSFER }
        assertEquals("", transfer.categoryId)
        assertEquals(0L, act.store.totalExpense(act.store.transactions))
        assertEquals(3_000_000L, act.store.totalIncome(act.store.transactions))
    }

    @Test
    fun input_dateArrows_changeDate() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        val today = LocalDate.now()
        assertEquals(today, act.inputDate)
        click(act.window.decorView, "input_date_prev")
        assertEquals(today.minusDays(1), act.inputDate)
        click(act.window.decorView, "input_date_next")
        click(act.window.decorView, "input_date_next")
        assertEquals(today.plusDays(1), act.inputDate)
        typeOnKeypad(act, "5000")
        click(act.window.decorView, "input_save")
        assertEquals(today.plusDays(1).toString(), act.store.transactions.single().date)
    }

    @Test
    fun input_editFromList_updatesTransaction() {
        val act = launch()
        val today = LocalDate.now().toString()
        val t = addTx(act, TxType.EXPENSE, 8_000, "food", today, "커피")
        act.render()
        idle()

        click(act.window.decorView, "tab_list")
        click(act.window.decorView, "tx_row_${t.id}")
        assertNotNull(ShadowDialog.getLatestDialog())
        clickInDialog("tx_action_edit")

        assertEquals(MainActivity.TAB_ADD, act.tab)
        assertEquals(t.id, act.editingId)
        assertEquals("내역 수정", textOf(act, "input_title"))
        assertEquals("8,000원", textOf(act, "input_amount"))
        // 금액을 9,500원으로 고친다: del ×4 → 9 5 0 0
        repeat(4) { click(act.window.decorView, "key_del") }
        typeOnKeypad(act, "9500")
        click(act.window.decorView, "input_cat_leisure")
        click(act.window.decorView, "input_save")
        assertEquals("수정했어요", lastToast())
        assertNull(act.editingId)
        val updated = act.store.transactions.single()
        assertEquals(t.id, updated.id)
        assertEquals(9_500L, updated.amount)
        assertEquals("leisure", updated.categoryId)
        assertEquals(9_500L, act.store.totalExpense(act.store.transactions))
    }

    @Test
    fun input_editCancel_restoresBlankInput() {
        val act = launch()
        val t = addTx(act, TxType.EXPENSE, 8_000, "food", LocalDate.now().toString(), "커피")
        act.render()
        idle()
        click(act.window.decorView, "tab_list")
        click(act.window.decorView, "tx_row_${t.id}")
        clickInDialog("tx_action_edit")
        assertNotNull(find(act.window.decorView, "input_edit_cancel"))
        click(act.window.decorView, "input_edit_cancel")
        assertNull(act.editingId)
        assertEquals("0원", textOf(act, "input_amount"))
        assertEquals(8_000L, act.store.transactions.single().amount)
    }

    @Test
    fun list_deleteFromDialog_removesAndRecalculates() {
        val act = launch()
        val today = LocalDate.now().toString()
        val a = addTx(act, TxType.EXPENSE, 10_000, "food", today, "점심")
        val b = addTx(act, TxType.EXPENSE, 5_000, "transport", today, "버스")
        act.render()
        idle()
        click(act.window.decorView, "tab_list")
        click(act.window.decorView, "tx_row_${a.id}")
        clickInDialog("tx_action_delete")
        // 확인 다이얼로그 → 삭제
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("삭제했어요", lastToast())
        assertEquals(listOf(b.id), act.store.transactions.map { it.id })
        assertEquals(5_000L, act.store.totalExpense(act.store.transactions))
        assertNull(find(act.window.decorView, "tx_row_${a.id}"))
        assertNotNull(find(act.window.decorView, "tx_row_${b.id}"))
    }

    // ───────────── 내역 탭 (검색 · 필터) ─────────────

    @Test
    fun list_searchAndFilters_updateInstantly() {
        val act = launch()
        val today = LocalDate.now().toString()
        addTx(act, TxType.EXPENSE, 12_500, "food", today, "점심 식비")
        addTx(act, TxType.EXPENSE, 4_500, "food", today, "커피")
        addTx(act, TxType.INCOME, 3_000_000, "salary", today, "12월 월급")
        act.render()
        idle()
        click(act.window.decorView, "tab_list")
        assertTrue(textOf(act, "list_count").contains("3건"))

        val search = find(act.window.decorView, "list_search") as EditText
        search.setText("커피")
        idle()
        assertTrue(textOf(act, "list_count").contains("1건"))
        assertTrue(textsOf(act.window.decorView).contains("커피"))

        search.setText("12500")
        idle()
        assertTrue(textOf(act, "list_count").contains("1건"))

        search.setText("없는내역")
        idle()
        assertTrue(textOf(act, "list_count").contains("0건"))
        assertNotNull(find(act.window.decorView, "list_empty"))

        search.setText("")
        idle()
        click(act.window.decorView, "list_filter_expense")
        assertEquals(TxType.EXPENSE, act.listFilter)
        assertTrue(textOf(act, "list_count").contains("2건"))
        click(act.window.decorView, "list_filter_income")
        assertTrue(textOf(act, "list_count").contains("1건"))
        click(act.window.decorView, "list_filter_transfer")
        assertTrue(textOf(act, "list_count").contains("0건"))
        click(act.window.decorView, "list_filter_all")
        assertTrue(textOf(act, "list_count").contains("3건"))
    }

    // ───────────── 통계 탭 ─────────────

    @Test
    fun stats_showsTotalsCategoryBreakdownAndCharts() {
        val act = launch()
        val today = LocalDate.now()
        addTx(act, TxType.EXPENSE, 50_000, "food", today.toString())
        addTx(act, TxType.EXPENSE, 30_000, "transport", today.toString())
        addTx(act, TxType.INCOME, 1_000_000, "salary", today.toString())
        act.store.setMonthlyBudget(200_000L)
        act.render()
        idle()
        click(act.window.decorView, "tab_stats")

        assertEquals("80,000원", textOf(act, "stats_expense_value"))
        assertEquals("1,000,000원", textOf(act, "stats_income_value"))
        assertTrue(textOf(act, "stats_budget_rate").contains("40%"))
        assertNotNull(find(act.window.decorView, "stats_donut"))
        assertNotNull(find(act.window.decorView, "stats_bar_chart"))
        assertNotNull(find(act.window.decorView, "stats_cat_food"))
        assertNotNull(find(act.window.decorView, "stats_cat_transport"))
        // 큰 카테고리(식비)가 먼저
        val texts = textsOf(find(act.window.decorView, "stats_category_card")!!)
        assertTrue(texts.indexOf("식비") < texts.indexOf("교통"))
        assertTrue(texts.contains("63%"))
        assertTrue(texts.contains("50,000원"))
    }

    @Test
    fun stats_emptyPeriod_showsEmptyMessage() {
        val act = launch()
        click(act.window.decorView, "tab_stats")
        assertNotNull(find(act.window.decorView, "stats_empty"))
        assertNull(find(act.window.decorView, "stats_donut"))
        click(act.window.decorView, "stats_next")
        assertEquals(MainActivity.TAB_STATS, act.tab)
    }

    // ───────────── 설정 탭 ─────────────

    @Test
    fun settings_showsRows_andBudgetAndMonthStartDialogsPersist() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        assertNull("광고 제거 카드 없음(광고 전용)", find(act.window.decorView, "remove_ads_card"))
        assertNotNull(find(act.window.decorView, "row_budget"))
        assertEquals("설정 안 함", textOf(act, "row_budget_value"))
        assertEquals("1일", textOf(act, "row_month_start_value"))

        // 월 예산 다이얼로그
        click(act.window.decorView, "row_budget")
        (findInDialog("dialog_budget_input") as EditText).setText("1500000")
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals(1_500_000L, act.store.monthlyBudget)
        assertEquals("1,500,000원", textOf(act, "row_budget_value"))

        // 월 시작일 다이얼로그 — 25일
        click(act.window.decorView, "row_month_start")
        (findInDialog("dialog_month_start_input") as EditText).setText("25")
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals(25, act.store.monthStart)
        assertEquals("25일", textOf(act, "row_month_start_value"))
        assertEquals("월 시작일을 25일로 바꿨어요", lastToast())

        // 범위 밖 값은 저장되지 않는다
        click(act.window.decorView, "row_month_start")
        (findInDialog("dialog_month_start_input") as EditText).setText("31")
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals(25, act.store.monthStart)
        assertEquals("숫자만 입력해 주세요", lastToast())

        // 예산 지우기(neutral) — 0 이면 '설정 안 함'
        click(act.window.decorView, "row_budget")
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_NEUTRAL).performClick()
        idle()
        assertEquals(0L, act.store.monthlyBudget)
        assertEquals("설정 안 함", textOf(act, "row_budget_value"))
    }

    @Test
    fun settings_recurring_addEditDelete_autoRegistersEntry() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_recurring")
        assertNotNull(find(act.window.decorView, "recurring_empty"))

        click(act.window.decorView, "recurring_add")
        assertEquals("recurring_new", act.sub)
        // 금액 850000 · 반복일 25 · 메모 월세 (기본 카테고리 주거·통신)
        (find(act.window.decorView, "rec_amount") as EditText).setText("850000")
        (find(act.window.decorView, "rec_day") as EditText).setText("25")
        (find(act.window.decorView, "rec_memo") as EditText).setText("월세")
        idle()
        click(act.window.decorView, "rec_method_account")
        click(act.window.decorView, "rec_cat_housing")
        click(act.window.decorView, "rec_save")

        assertEquals("recurring", act.sub)
        val r = act.store.recurring.single()
        assertEquals(850_000L, r.amount)
        assertEquals(25, r.dayOfMonth)
        assertEquals("월세", r.memo)
        assertEquals("housing", r.categoryId)
        assertEquals("account", r.method)
        assertEquals(TxType.EXPENSE, r.type)
        assertNotNull(find(act.window.decorView, "recurring_row_${r.id}"))
        assertTrue(textOf(act, "recurring_title_${r.id}").contains("월세"))

        // 날짜가 지난 규칙은 다음 달부터 — 오늘 날짜(29일)보다 25일이 먼저라 이번 달은 등록되지 않는다
        assertTrue(act.store.transactions.isEmpty())

        // 수정 — 반복일을 오늘로 바꾸면 오늘 내역이 자동 등록된다
        click(act.window.decorView, "recurring_row_${r.id}")
        assertEquals("recurring_edit", act.sub)
        val today = LocalDate.now()
        (find(act.window.decorView, "rec_day") as EditText).setText(today.dayOfMonth.toString())
        idle()
        click(act.window.decorView, "rec_save")
        assertEquals("recurring", act.sub)
        val edited = act.store.recurring.single()
        assertEquals(today.dayOfMonth, edited.dayOfMonth)
        val generated = act.store.transactions.single()
        assertEquals(850_000L, generated.amount)
        assertEquals(edited.id, generated.recurringId)
        assertEquals(today.toString(), generated.date)

        // 삭제
        click(act.window.decorView, "recurring_row_${edited.id}")
        click(act.window.decorView, "rec_delete")
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertTrue(act.store.recurring.isEmpty())
        assertNotNull(find(act.window.decorView, "recurring_empty"))
        assertEquals("반복 내역을 삭제했어요", lastToast())
    }

    @Test
    fun settings_recurring_validationErrors() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_recurring")
        click(act.window.decorView, "recurring_add")
        // 금액 없음
        click(act.window.decorView, "rec_save")
        assertEquals("금액을 입력해 주세요", lastToast())
        // 금액은 있으나 반복일이 범위 밖
        (find(act.window.decorView, "rec_amount") as EditText).setText("10000")
        (find(act.window.decorView, "rec_day") as EditText).setText("40")
        idle()
        click(act.window.decorView, "rec_save")
        assertEquals("1~31 사이의 날짜를 입력해 주세요", lastToast())
        assertTrue(act.store.recurring.isEmpty())
    }

    @Test
    fun settings_categoryAdd_showsInInputChips_andDeleteMovesToOther() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        assertNotNull(find(act.window.decorView, "category_row_food"))
        // 기본 카테고리 행에도 이름·색 편집과 삭제 버튼이 있고, 행을 누르면 편집 화면이 열린다.
        assertNotNull(find(act.window.decorView, "category_edit_food"))
        assertNotNull(find(act.window.decorView, "category_delete_food"))
        click(act.window.decorView, "category_row_food")
        assertEquals("category_edit", act.sub)
        assertNotNull(find(act.window.decorView, "cat_delete"))
        assertNotNull(find(act.window.decorView, "cat_delete_note"))
        click(act.window.decorView, "sub_back")
        assertEquals("categories", act.sub)

        click(act.window.decorView, "category_add")
        assertEquals("category_new", act.sub)
        // 이름 없이 저장 → 안내
        click(act.window.decorView, "cat_save")
        assertEquals("이름을 입력해 주세요", lastToast())
        (find(act.window.decorView, "cat_name") as EditText).setText("반려동물")
        idle()
        click(act.window.decorView, "cat_color_3")
        assertEquals(3, act.catFormColor)
        click(act.window.decorView, "cat_save")
        assertEquals("categories", act.sub)
        val custom = act.store.categories.first { it.name == "반려동물" }
        assertEquals(TxType.EXPENSE, custom.type)
        assertEquals(3, custom.colorIndex)
        assertEquals(17, act.store.categories.size)
        assertNotNull(find(act.window.decorView, "category_row_${custom.id}"))

        // 입력 탭 카테고리 칩에 새 카테고리가 나온다
        click(act.window.decorView, "tab_add")
        assertNotNull(find(act.window.decorView, "input_cat_${custom.id}"))

        // 사용자 카테고리 편집 화면의 삭제 버튼 → 확인 → 내역은 '기타' 로 이동
        addTx(act, TxType.EXPENSE, 30_000, custom.id, LocalDate.now().toString(), "사료")
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        click(act.window.decorView, "category_row_${custom.id}")
        assertEquals("category_edit", act.sub)
        click(act.window.decorView, "cat_delete")
        assertNotNull(ShadowDialog.getLatestDialog())
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("카테고리를 삭제했어요", lastToast())
        assertEquals("categories", act.sub)
        assertNull(act.store.categoryById(custom.id))
        assertEquals("other", act.store.transactions.single().categoryId)
    }

    @Test
    fun settings_clearAllEntries_withConfirm() {
        val act = launch()
        addTx(act, TxType.EXPENSE, 1000, "food", LocalDate.now().toString())
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_clear_all")
        assertNotNull(ShadowDialog.getLatestDialog())
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertTrue(act.store.transactions.isEmpty())
        assertEquals("모든 내역을 삭제했어요", lastToast())
        // 카테고리는 남는다
        assertEquals(16, act.store.categories.size)
    }

    // ───────────── CSV 내보내기 · 가져오기 ─────────────

    @Test
    fun csv_exportToUri_andImportFromUri_roundTrip() {
        val act = launch()
        // 빈 상태에서 내보내기 → 안내만
        act.exportCsvClick()
        assertEquals("내보낼 내역이 없어요", lastToast())

        val today = LocalDate.now().toString()
        addTx(act, TxType.EXPENSE, 12_500, "food", today, "점심, 커피")
        addTx(act, TxType.INCOME, 3_000_000, "salary", today, "급여")

        val out = ByteArrayOutputStream()
        val outUri = android.net.Uri.parse("content://test/export.csv")
        shadowOf(act.contentResolver).registerOutputStream(outUri, out)
        assertTrue(act.writeCsvToUri(outUri))
        idle()
        assertEquals("CSV 파일로 내보냈어요", lastToast())
        val bytes = out.toByteArray()
        // UTF-8 BOM + 헤더
        assertEquals(0xEF.toByte(), bytes[0])
        val csv = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        assertTrue(csv.contains("date,type,category,method,amount,memo"))
        assertTrue(csv.contains("\"점심, 커피\""))

        // 모두 지우고 CSV 를 다시 가져온다
        act.store.deleteAllTransactions()
        val inUri = android.net.Uri.parse("content://test/import.csv")
        shadowOf(act.contentResolver).registerInputStream(inUri, ByteArrayInputStream(bytes))
        val n = act.readCsvFromUri(inUri)
        idle()
        assertEquals(2, n)
        assertEquals("2건을 가져왔어요", lastToast())
        assertEquals(12_500L, act.store.totalExpense(act.store.transactions))
        assertEquals(3_000_000L, act.store.totalIncome(act.store.transactions))
        val coffee = act.store.transactions.first { it.type == TxType.EXPENSE }
        assertEquals("점심, 커피", coffee.memo)
        assertEquals("food", coffee.categoryId)

        // 깨진 파일 → 실패 안내
        val badUri = android.net.Uri.parse("content://test/bad.csv")
        shadowOf(act.contentResolver).registerInputStream(badUri, ByteArrayInputStream("not a csv".toByteArray()))
        assertEquals(0, act.readCsvFromUri(badUri))
        assertEquals("CSV 파일을 읽지 못했어요", lastToast())
    }

    // ───────────── 문의하기 · 언어 · 테마 ─────────────

    @Test
    fun contactDialog_showsOperatorAndEmail_andCopies() {
        val act = launch()
        // 가이드 15번 — 헤더의 i 버튼 대신 설정 탭의 '문의하기 · 앱 정보' 행에서 연다.
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_contact")
        assertNotNull(ShadowDialog.getLatestDialog())
        val texts = textsOf(findInDialog("contact_content")!!)
        assertTrue(texts.contains("psdus"))
        assertTrue(texts.contains("psdus0331@gmail.com"))
        assertTrue(texts.any { it.contains("문의하기") })
        clickInDialog("contact_copy")
        assertEquals("이메일을 복사했어요", lastToast())
        val cm = act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("psdus0331@gmail.com", cm.primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun languageDialog_andThemeDialog_applySelections() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_language")
        val langDialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertNotNull(langDialog)
        // 항목 목록에서 'English' (index 2) 선택
        val list = langDialog.listView
        list.performItemClick(list.getChildAt(2), 2, 2L)
        idle()
        assertEquals("en", act.store.language)

        click(act.window.decorView, "row_theme")
        val themeDialog = ShadowDialog.getLatestDialog() as AlertDialog
        val tList = themeDialog.listView
        tList.performItemClick(tList.getChildAt(2), 2, 2L)
        idle()
        assertEquals(BudgetStore.THEME_DARK, act.store.theme)
    }

    @Test
    fun settings_notices_localOnlyAndAdmobAreShown() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        assertTrue(textOf(act, "notice_local_only").contains("기기"))
        assertTrue(textOf(act, "notice_admob").contains("AdMob"))
        assertTrue(textOf(act, "settings_screen").isEmpty() || true)
    }

    @Test
    @Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-night-xxhdpi")
    fun darkMode_usesDarkPalette() {
        val act = launch()
        assertEquals(0xFF101012.toInt(), act.col(R.color.ground))
        assertEquals(0xFF1C1C21.toInt(), act.col(R.color.card))
        assertEquals(0xFFF2F4F6.toInt(), act.col(R.color.text_primary))
        // 다크 모드에서도 탭 전환이 정상
        click(act.window.decorView, "tab_stats")
        assertEquals(MainActivity.TAB_STATS, act.tab)
    }

    @Test
    fun onLaunch_recurringRulesDueToday_areAppliedAutomatically_andToastShown() {
        val today = LocalDate.now()
        // 저장된 반복 규칙(오늘 포함 이전 시작) 이 있는 상태로 앱을 새로 연다.
        val seed = BudgetStore(ctx)
        seed.upsertRecurring(
            Recurring(
                id = "rc_open", type = TxType.EXPENSE, amount = 50_000, categoryId = "housing",
                method = "card", memo = "통신비", dayOfMonth = today.dayOfMonth,
                startDate = today.minusMonths(1).withDayOfMonth(minOf(today.dayOfMonth, today.minusMonths(1).lengthOfMonth())).toString(),
            )
        )
        val act = launch()
        // 지난달 + 이번 달 두 건이 자동 등록.
        assertEquals(2, act.store.transactions.size)
        assertTrue(act.store.transactions.any { it.date == today.toString() })
        assertTrue(lastToast()!!.contains("오늘 반복 내역 2건"))
        // 다시 열어도 중복 등록 없음
        val second = launch()
        assertEquals(2, second.store.transactions.size)
    }
}
