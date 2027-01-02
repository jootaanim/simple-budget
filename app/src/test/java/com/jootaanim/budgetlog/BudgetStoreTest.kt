package com.jootaanim.budgetlog

import android.content.Context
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * 가계부 데이터 저장소 — 합계 자체 검증(삭제 항목 합산 버그 방지) · 월 시작일 기간 · 반복 내역 · 검색 · CSV.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko")
class BudgetStoreTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var store: BudgetStore

    private fun nameOf(c: Category?): String = when {
        c == null -> ""
        c.builtInKey != null -> ctx.getString(Defaults.builtInRes(c.builtInKey))
        else -> c.name
    }

    private fun tx(
        type: TxType, amount: Long, categoryId: String, date: String,
        memo: String = "", method: String = "card", createdAt: Long = 0L,
    ) = Transaction(
        id = "id_" + date + "_" + categoryId + "_" + amount + "_" + memo.take(4),
        type = type, amount = amount, categoryId = categoryId, method = method,
        memo = memo, date = date, createdAt = createdAt,
    )

    @Before
    fun setUp() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        store = BudgetStore(ctx)
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    // ───────────── 기본 카테고리 · 설정 ─────────────

    @Test
    fun defaultCategories_seededOnceWithBuiltInKeys() {
        assertEquals(16, store.categories.size)
        assertEquals(11, store.categoriesOf(TxType.EXPENSE).size)
        assertEquals(5, store.categoriesOf(TxType.INCOME).size)
        assertNotNull(store.categoryById("food"))
        assertNotNull(store.categoryById("salary"))
        assertTrue(store.categories.all { it.builtInKey != null })
        // 다시 불러와도 중복 생성되지 않는다.
        val again = BudgetStore(ctx)
        assertEquals(16, again.categories.size)
        // 내장 카테고리 이름은 리소스로 10개 언어 현지화된다.
        assertEquals("식비", nameOf(store.categoryById("food")))
        assertEquals("급여", nameOf(store.categoryById("salary")))
    }

    @Test
    fun settings_monthStartClamped_budgetPersisted() {
        assertEquals(1, store.monthStart)
        assertEquals(0L, store.monthlyBudget)
        store.setMonthStart(25)
        store.setMonthlyBudget(2_000_000L)
        val again = BudgetStore(ctx)
        assertEquals(25, again.monthStart)
        assertEquals(2_000_000L, again.monthlyBudget)
        again.setMonthStart(99)
        assertEquals(28, again.monthStart)
        again.setMonthStart(0)
        assertEquals(1, again.monthStart)
        again.setMonthlyBudget(-5L)
        assertEquals(0L, again.monthlyBudget)
    }

    // ───────────── 내역 CRUD · 합계 재계산 ─────────────

    @Test
    fun totals_areRecomputedFromRemainingTransactions_afterDelete() {
        store.addTransaction(tx(TxType.EXPENSE, 10_000, "food", "2026-12-03", "점심"))
        store.addTransaction(tx(TxType.EXPENSE, 5_000, "transport", "2026-12-04", "버스"))
        store.addTransaction(tx(TxType.INCOME, 3_000_000, "salary", "2026-12-01", "급여"))
        store.addTransaction(tx(TxType.TRANSFER, 200_000, "", "2026-12-05", "저축 이동"))

        val all = store.sortedTransactions()
        assertEquals(15_000L, store.totalExpense(all))
        assertEquals(3_000_000L, store.totalIncome(all))

        // 지출 10,000원을 지운 뒤 합계는 남은 5,000원만 — 삭제한 항목이 합산되면 안 된다.
        val removed = store.deleteTransaction(all.first { it.amount == 10_000L }.id)
        assertTrue(removed)
        val after = store.sortedTransactions()
        assertEquals(5_000L, store.totalExpense(after))
        assertEquals(3_000_000L, store.totalIncome(after))
        assertEquals(3, after.size)

        // 삭제한 id 를 다시 지워도 false.
        assertFalse(store.deleteTransaction("nope"))
    }

    @Test
    fun updateTransaction_replacesInPlace() {
        val t = store.addTransaction(tx(TxType.EXPENSE, 10_000, "food", "2026-12-03", "점심"))
        val ok = store.updateTransaction(t.copy(amount = 12_500, memo = "점심 식비", categoryId = "leisure"))
        assertTrue(ok)
        val all = store.sortedTransactions()
        assertEquals(1, all.size)
        assertEquals(12_500L, all[0].amount)
        assertEquals("점심 식비", all[0].memo)
        assertEquals(12_500L, store.totalExpense(all))
        // 다시 불러와도 유지.
        assertEquals(12_500L, BudgetStore(ctx).transactions.first().amount)
        assertFalse(store.updateTransaction(t.copy(id = "missing")))
    }

    @Test
    fun transfer_isExcludedFromTotalsAndDailySums() {
        store.addTransaction(tx(TxType.TRANSFER, 300_000, "", "2026-12-05", "이체"))
        store.addTransaction(tx(TxType.EXPENSE, 1_000, "food", "2026-12-05"))
        val list = store.txInPeriod(store.periodOf(2026, 12))
        assertEquals(2, list.size)
        assertEquals(1_000L, store.totalExpense(list))
        assertEquals(0L, store.totalIncome(list))
        val day = store.dailySums(list)[LocalDate.of(2026, 12, 5)]!!
        assertEquals(1_000L, day.expense)
        assertEquals(0L, day.income)
    }

    @Test
    fun sortedTransactions_orderByDateDescThenCreatedAtDesc() {
        store.addTransaction(tx(TxType.EXPENSE, 100, "food", "2026-12-03", createdAt = 1))
        store.addTransaction(tx(TxType.EXPENSE, 200, "food", "2026-12-05", createdAt = 1))
        store.addTransaction(tx(TxType.EXPENSE, 300, "food", "2026-12-05", createdAt = 2))
        val sorted = store.sortedTransactions()
        assertEquals(listOf(300L, 200L, 100L), sorted.map { it.amount })
    }

    // ───────────── 월 시작일 · 기간 ─────────────

    @Test
    fun period_monthStart1_isCalendarMonth() {
        val p = store.periodOf(2026, 12)
        assertEquals(LocalDate.of(2026, 12, 1), p.start)
        assertEquals(LocalDate.of(2026, 12, 31), p.end)
        assertEquals("2026-12", p.label())
        assertEquals(2026, store.periodForDate(LocalDate.of(2026, 12, 31)).year)
        assertEquals(12, store.periodForDate(LocalDate.of(2026, 12, 31)).month)
        assertEquals(LocalDate.of(2027, 1, 1), store.periodForDate(LocalDate.of(2027, 1, 1)).start)
    }

    @Test
    fun period_monthStart25_runsFrom25thTo24th() {
        store.setMonthStart(25)
        val p = store.periodOf(2026, 12)
        assertEquals(LocalDate.of(2026, 12, 25), p.start)
        assertEquals(LocalDate.of(2027, 1, 24), p.end)

        // 12월 10일은 11월 25일~12월 24일 기간, 12월 25일은 12월 기간.
        val dec10 = store.periodForDate(LocalDate.of(2026, 12, 10))
        assertEquals(11, dec10.month)
        assertEquals(LocalDate.of(2026, 11, 25), dec10.start)
        assertEquals(LocalDate.of(2026, 12, 24), dec10.end)
        val dec25 = store.periodForDate(LocalDate.of(2026, 12, 25))
        assertEquals(12, dec25.month)
        assertEquals(LocalDate.of(2026, 12, 25), dec25.start)

        val prev = store.prevPeriod(p)
        assertEquals(11, prev.month)
        assertEquals(LocalDate.of(2026, 11, 25), prev.start)
        val next = store.nextPeriod(p)
        assertEquals(2027, next.year)
        assertEquals(1, next.month)
        assertEquals(LocalDate.of(2027, 1, 25), next.start)
        assertEquals(LocalDate.of(2027, 2, 24), next.end)

        // 기간 경계: 12/24 는 이전 기간, 12/25 와 1/24 는 12월 기간, 1/25 는 다음 기간.
        store.addTransaction(tx(TxType.EXPENSE, 1000, "food", "2026-12-24"))
        store.addTransaction(tx(TxType.EXPENSE, 2000, "food", "2026-12-25"))
        store.addTransaction(tx(TxType.EXPENSE, 3000, "food", "2027-01-24"))
        store.addTransaction(tx(TxType.EXPENSE, 4000, "food", "2027-01-25"))
        val dec = store.txInPeriod(store.periodOf(2026, 12))
        assertEquals(listOf(2000L, 3000L), dec.map { it.amount }.sorted())
    }

    @Test
    fun period_monthStart28_inShortMonthClampsToMonthEnd() {
        val p = store.periodOf(2026, 2, 28)
        assertEquals(LocalDate.of(2026, 2, 28), p.start)
        assertEquals(LocalDate.of(2026, 3, 27), p.end)
    }

    // ───────────── 일별 합계 · 카테고리 통계 ─────────────

    @Test
    fun dailySums_andCategoryBreakdown() {
        store.addTransaction(tx(TxType.EXPENSE, 1000, "food", "2026-12-03"))
        store.addTransaction(tx(TxType.EXPENSE, 2000, "food", "2026-12-03"))
        store.addTransaction(tx(TxType.EXPENSE, 5000, "transport", "2026-12-04"))
        store.addTransaction(tx(TxType.INCOME, 500, "allowance", "2026-12-03"))
        store.addTransaction(tx(TxType.TRANSFER, 9000, "", "2026-12-03"))

        val list = store.txInPeriod(store.periodOf(2026, 12))
        val sums = store.dailySums(list)
        assertEquals(DaySum(expense = 3000, income = 500), sums[LocalDate.of(2026, 12, 3)])
        assertEquals(DaySum(expense = 5000), sums[LocalDate.of(2026, 12, 4)])

        val breakdown = store.categoryBreakdown(list)
        assertEquals(2, breakdown.size)
        assertEquals("transport", breakdown[0].first.id)
        assertEquals(5000L, breakdown[0].second)
        assertEquals("food", breakdown[1].first.id)
        assertEquals(3000L, breakdown[1].second)

        // 없는 카테고리 id 의 지출은 '기타' 로 묶인다.
        store.addTransaction(tx(TxType.EXPENSE, 700, "ghost", "2026-12-06"))
        val again = store.categoryBreakdown(store.txInPeriod(store.periodOf(2026, 12)))
        assertTrue(again.any { it.first.id == "other" && it.second == 700L })
    }

    // ───────────── 반복 내역 ─────────────

    @Test
    fun recurring_unlimitedRules_allApplied_andNoDuplicates() {
        // 경쟁 앱은 3개까지만 무료 — 여기서는 6개를 한 번에 등록해 전부 자동 등록되는지 본다.
        for (i in 1..6) {
            store.upsertRecurring(
                Recurring(
                    id = "rc_$i", type = TxType.EXPENSE, amount = 1000L * i, categoryId = "housing",
                    method = "card", memo = "고정비 $i", dayOfMonth = 15, startDate = "2026-01-15",
                )
            )
        }
        val today = LocalDate.of(2026, 12, 29)
        val added = store.applyRecurring(today)
        assertEquals(6 * 12, added)
        assertEquals(72, store.transactions.size)

        // 두 번째 실행에서는 중복 등록 0건.
        assertEquals(0, store.applyRecurring(today))
        assertEquals(72, store.transactions.size)

        // 각 반복의 12월 내역은 12/15 에 하나씩.
        val dec15 = store.txOnDate(LocalDate.of(2026, 12, 15))
        assertEquals(6, dec15.size)
        assertTrue(dec15.all { it.recurringId != null && it.date == "2026-12-15" })

        // 합계도 6개 반복 × 12달 = 252,000원.
        val total = store.totalExpense(store.transactions)
        assertEquals((1..6).sumOf { it * 1000L } * 12, total)
    }

    @Test
    fun recurring_day31_clampsToShortMonthLastDay() {
        store.upsertRecurring(
            Recurring(
                id = "rc_end", type = TxType.INCOME, amount = 500_000, categoryId = "salary",
                method = "account", memo = "월급", dayOfMonth = 31, startDate = "2026-01-31",
            )
        )
        store.applyRecurring(LocalDate.of(2026, 5, 1))
        val dates = store.sortedTransactions().map { it.date }.sorted()
        assertEquals(
            listOf("2026-01-31", "2026-02-28", "2026-03-31", "2026-04-30"),
            dates,
        )
        assertTrue(store.transactions.all { it.type == TxType.INCOME && it.amount == 500_000L })
    }

    @Test
    fun recurring_respectsStartDateTodayAndActiveFlag() {
        store.upsertRecurring(
            Recurring(
                id = "rc_mid", type = TxType.EXPENSE, amount = 30_000, categoryId = "housing",
                method = "card", memo = "인터넷", dayOfMonth = 25, startDate = "2026-12-20",
            )
        )
        store.upsertRecurring(
            Recurring(
                id = "rc_future", type = TxType.EXPENSE, amount = 10_000, categoryId = "housing",
                method = "card", memo = "미래", dayOfMonth = 1, startDate = "2027-01-01",
            )
        )
        store.upsertRecurring(
            Recurring(
                id = "rc_off", type = TxType.EXPENSE, amount = 20_000, categoryId = "housing",
                method = "card", memo = "꺼짐", dayOfMonth = 25, startDate = "2026-01-25", active = false,
            )
        )
        val added = store.applyRecurring(LocalDate.of(2026, 12, 29))
        // 시작일(12/20) 이전 달(11/25)은 넣지 않고 12/25 만, 미래·꺼짐 규칙은 건너뛴다.
        assertEquals(1, added)
        val only = store.transactions.single()
        assertEquals("2026-12-25", only.date)
        assertEquals("rc_mid", only.recurringId)
        assertEquals(30_000L, only.amount)

        // 날짜 당일 규칙 시작도 오늘 날짜로 들어간다.
        store.upsertRecurring(
            Recurring(
                id = "rc_today", type = TxType.EXPENSE, amount = 4_000, categoryId = "food",
                method = "cash", memo = "오늘", dayOfMonth = 29, startDate = "2026-12-29",
            )
        )
        assertEquals(1, store.applyRecurring(LocalDate.of(2026, 12, 29)))
        assertEquals(2, store.transactions.size)

        // 규칙 삭제 후에는 더 이상 생기지 않는다 — 남은 rc_future(1/1)·rc_today(1/29) 두 건만 추가된다.
        store.deleteRecurring("rc_mid")
        assertEquals(3, store.recurring.size) // rc_future · rc_off · rc_today
        assertEquals(2, store.applyRecurring(LocalDate.of(2027, 1, 29)))
        val jan = store.txInPeriod(store.periodOf(2027, 1))
        assertEquals(listOf("rc_future", "rc_today"), jan.mapNotNull { it.recurringId }.sorted())
    }

    @Test
    fun recurring_upsertEditsExisting() {
        val r = Recurring(
            id = "rc_edit", type = TxType.EXPENSE, amount = 10_000, categoryId = "housing",
            method = "card", memo = "구독", dayOfMonth = 5, startDate = "2026-12-05",
        )
        store.upsertRecurring(r)
        store.upsertRecurring(r.copy(amount = 12_000, memo = "구독 변경", method = "account"))
        assertEquals(1, store.recurring.size)
        store.applyRecurring(LocalDate.of(2026, 12, 29))
        val t = store.transactions.single()
        assertEquals(12_000L, t.amount)
        assertEquals("구독 변경", t.memo)
        assertEquals("account", t.method)
    }

    // ───────────── 검색 ─────────────

    @Test
    fun search_matchesMemoCategoryAmountDateAndType() {
        store.addTransaction(tx(TxType.EXPENSE, 12_500, "food", "2026-12-03", "점심 식비"))
        store.addTransaction(tx(TxType.EXPENSE, 4_500, "food", "2026-12-04", "커피"))
        store.addTransaction(tx(TxType.INCOME, 3_000_000, "salary", "2026-12-01", "12월 월급"))
        store.addTransaction(tx(TxType.TRANSFER, 200_000, "", "2026-12-05", "적금 이체"))

        assertEquals(1, store.search("점심", null, ::nameOf).size)
        // 카테고리 이름 '식비' 로 food 내역 2건이 잡힌다.
        assertEquals(2, store.search("식비", null, ::nameOf).size)
        // 금액 — 쉼표 포함·미포함 모두.
        assertEquals(1, store.search("12,500", null, ::nameOf).size)
        assertEquals(1, store.search("12500", null, ::nameOf).size)
        assertEquals(1, store.search("4500", null, ::nameOf).size)
        // 날짜
        assertEquals(1, store.search("2026-12-01", null, ::nameOf).size)
        // 유형 필터
        assertEquals(2, store.search("", TxType.EXPENSE, ::nameOf).size)
        assertEquals(1, store.search("", TxType.INCOME, ::nameOf).size)
        assertEquals(1, store.search("", TxType.TRANSFER, ::nameOf).size)
        assertEquals(0, store.search("없는단어", null, ::nameOf).size)
        // 대소문자 무시
        store.addTransaction(tx(TxType.EXPENSE, 1_000, "food", "2026-12-06", "Starbucks Latte"))
        assertEquals(1, store.search("starbucks", null, ::nameOf).size)
    }

    // ───────────── CSV ─────────────

    @Test
    fun csv_exportImport_roundTrip_preservesEverything() {
        val tricky = "커피, 케이크 \"특\" \n두 번째 줄"
        store.addTransaction(tx(TxType.EXPENSE, 12_500, "food", "2026-12-03", "점심 식비", "card"))
        store.addTransaction(tx(TxType.EXPENSE, 4_500, "food", "2026-12-04", tricky, "cash"))
        store.addTransaction(tx(TxType.INCOME, 3_000_000, "salary", "2026-12-01", "급여", "account"))
        store.addTransaction(tx(TxType.TRANSFER, 200_000, "", "2026-12-05", "적금", "account"))
        val csv = store.exportCsv(::nameOf)
        assertTrue(csv.startsWith("date,type,category,method,amount,memo\n"))
        // 메모에 줄바꿈이 있어도 CSV 파서 기준으로는 헤더 + 내역 4건 = 5줄이다.
        assertEquals(5, BudgetStore.parseCsv(csv).size)

        // 빈 저장소에 다시 가져오기
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val fresh = BudgetStore(ctx)
        val imported = fresh.importCsv(csv, ::nameOf)
        assertEquals(4, imported)
        assertEquals(4, fresh.transactions.size)
        assertEquals(17_000L, fresh.totalExpense(fresh.transactions))
        assertEquals(3_000_000L, fresh.totalIncome(fresh.transactions))
        val coffee = fresh.transactions.first { it.memo == tricky }
        assertEquals(4_500L, coffee.amount)
        assertEquals("cash", coffee.method)
        assertEquals("food", coffee.categoryId)
        assertEquals(TxType.TRANSFER, fresh.transactions.first { it.memo == "적금" }.type)
        assertEquals("", fresh.transactions.first { it.memo == "적금" }.categoryId)
        assertEquals("salary", fresh.transactions.first { it.memo == "급여" }.categoryId)
    }

    @Test
    fun csv_import_createsUnknownCategoryOnce_andSkipsInvalidRows() {
        val csv = buildString {
            append("date,type,category,method,amount,memo\n")
            append("2026-12-01,expense,반려동물,card,30000,사료\n")
            append("2026-12-02,expense,반려동물,cash,12000,간식\n")
            append("2026-13-99,expense,식비,card,1000,날짜 오류\n")
            append("2026-12-03,expense,식비,card,abc,금액 오류\n")
            append("2026-12-04,expense,식비\n")
            append("2026-12-05,income,급여,account,\"3,000,000\",월급\n")
        }
        val n = store.importCsv(csv, ::nameOf)
        assertEquals(3, n)
        assertEquals(3, store.transactions.size)
        val created = store.categories.filter { it.name == "반려동물" }
        assertEquals(1, created.size)
        assertEquals(TxType.EXPENSE, created[0].type)
        val petTx = store.transactions.filter { it.categoryId == created[0].id }
        assertEquals(2, petTx.size)
        val salary = store.transactions.first { it.type == TxType.INCOME }
        assertEquals(3_000_000L, salary.amount)
        assertEquals("salary", salary.categoryId)
    }

    @Test
    fun csv_import_withoutHeader_stillParses() {
        val csv = "2026-12-01,expense,식비,card,1000,점심\n2026-12-02,income,부수입,account,5000,중고판매\n"
        assertEquals(2, store.importCsv(csv, ::nameOf))
        assertEquals(2, store.transactions.size)
    }

    @Test
    fun parseCsv_handlesQuotesNewlinesAndBom() {
        val rows = BudgetStore.parseCsv("\uFEFFa,b\n\"x, y\",\"say \"\"hi\"\"\"\n\"line1\nline2\",z\n")
        assertEquals(3, rows.size)
        assertEquals(listOf("a", "b"), rows[0])
        assertEquals(listOf("x, y", "say \"hi\""), rows[1])
        assertEquals(listOf("line1\nline2", "z"), rows[2])
        assertTrue(BudgetStore.parseCsv("").isEmpty())
    }

    // ───────────── 카테고리 관리 ─────────────

    @Test
    fun deleteCategory_movesTransactionsAndRecurringToOther_andDeletesBuiltIns() {
        // v1.0.4 — 기본 카테고리도 삭제할 수 있다(같은 유형에 다른 카테고리가 남아 있을 때).
        assertTrue("기본 카테고리 삭제 가능", store.canDeleteCategory("food"))
        val custom = store.addCategory("반려동물", TxType.EXPENSE, 3)
        assertEquals("반려동물", custom.name)
        assertNull(custom.builtInKey)
        store.addTransaction(tx(TxType.EXPENSE, 30_000, custom.id, "2026-12-10", "사료"))
        store.upsertRecurring(
            Recurring(
                id = "rc_pet", type = TxType.EXPENSE, amount = 30_000, categoryId = custom.id,
                method = "card", memo = "사료", dayOfMonth = 10, startDate = "2026-12-10",
            )
        )
        assertTrue(store.deleteCategory(custom.id))
        assertNull(store.categoryById(custom.id))
        assertEquals("other", store.transactions.single().categoryId)
        assertEquals("other", store.recurring.single().categoryId)
        // 다시 불러와도 유지
        val again = BudgetStore(ctx)
        assertNull(again.categoryById(custom.id))
        assertEquals("other", again.transactions.single().categoryId)

        // 수입 카테고리는 '기타 수입' 으로 간다.
        val inc = again.addCategory("중고판매", TxType.INCOME, 1)
        again.addTransaction(tx(TxType.INCOME, 5_000, inc.id, "2026-12-11"))
        assertTrue(again.deleteCategory(inc.id))
        assertEquals("income_other", again.transactions.first { it.type == TxType.INCOME }.categoryId)
        assertFalse(again.deleteCategory("not-a-category"))
        // 기본 카테고리 삭제도 저장돼 다시 열어도 되살아나지 않는다.
        assertTrue(again.deleteCategory("food"))
        assertNull(again.categoryById("food"))
        assertNull(BudgetStore(ctx).categoryById("food"))
    }

    @Test
    fun addCategory_custom_isEditableData_andPersisted() {
        val c = store.addCategory("  경조사비  ", TxType.EXPENSE, 12)
        assertEquals("경조사비", c.name)
        assertEquals(2, c.colorIndex) // 색상 10개 순환
        val again = BudgetStore(ctx)
        assertTrue(again.categories.any { it.id == c.id && it.name == "경조사비" && it.builtInKey == null })
        assertEquals(17, again.categories.size)
    }

    @Test
    fun deleteAllTransactions_clearsButKeepsCategoriesAndRecurring() {
        store.addTransaction(tx(TxType.EXPENSE, 1000, "food", "2026-12-03"))
        store.upsertRecurring(
            Recurring(
                id = "rc1", type = TxType.EXPENSE, amount = 1000, categoryId = "housing",
                method = "card", memo = "", dayOfMonth = 3, startDate = "2026-12-03",
            )
        )
        store.deleteAllTransactions()
        assertTrue(store.transactions.isEmpty())
        assertEquals(0L, store.totalExpense(store.transactions))
        assertEquals(1, store.recurring.size)
        assertEquals(16, store.categories.size)
        assertTrue(BudgetStore(ctx).transactions.isEmpty())
    }

    @Test
    fun money_parseAndNumberFormat() {
        assertEquals(12500L, Money.parse("12,500"))
        assertEquals(12500L, Money.parse("12500원"))
        assertEquals(12500L, Money.parse("₩12,500"))
        assertNull(Money.parse(""))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("-100"))
        assertNull(Money.parse("1234567890123")) // 자리수 제한
        assertEquals("1,234,567", Money.number(1_234_567))
        assertEquals("1,234,567원", Money.format(ctx, 1_234_567))
    }
}
