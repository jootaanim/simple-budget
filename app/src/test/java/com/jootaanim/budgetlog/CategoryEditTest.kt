package com.jootaanim.budgetlog

import android.app.Application
import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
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
import java.time.LocalDate

/**
 * v1.0.2 — 수입·지출 항목(카테고리) 이름 바꾸기 · 새로 추가 · 사용자 항목 삭제 · 영속화 · 내역 연동.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CategoryEditTest {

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

    private fun find(root: View, tag: String): View? = findTagIn(root, tag)

    private fun click(root: View, tag: String) {
        val v = find(root, tag) ?: error("tag not found: $tag")
        v.performClick()
        idle()
    }

    private fun textOf(act: MainActivity, tag: String): String =
        (find(act.window.decorView, tag) as? TextView)?.text?.toString() ?: ""

    private fun textsOf(root: View): List<String> {
        val out = ArrayList<String>()
        fun walk(v: View) {
            if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out
    }

    private fun lastToast(): String? = ShadowToast.getTextOfLatestToast()

    private fun addTx(
        act: MainActivity, type: TxType, amount: Long, cat: String, date: String, memo: String = "",
    ): Transaction = act.store.addTransaction(
        Transaction(
            id = "t_${date}_${cat}_${amount}_$memo", type = type, amount = amount, categoryId = cat,
            method = "card", memo = memo, date = date, createdAt = amount,
        )
    )

    // ───────────── 저장소: 이름 변경 ─────────────

    @Test
    fun renameBuiltIn_expenseAndIncome_persists_andTransactionsFollowId() {
        val store = BudgetStore(ctx)
        store.addTransaction(
            Transaction(
                id = "t1", type = TxType.EXPENSE, amount = 12_500, categoryId = "food",
                method = "card", memo = "점심", date = "2026-12-31", createdAt = 1L,
            )
        )
        store.addTransaction(
            Transaction(
                id = "t2", type = TxType.INCOME, amount = 3_000_000, categoryId = "salary",
                method = "account", memo = "급여", date = "2026-12-31", createdAt = 2L,
            )
        )

        assertTrue(store.renameCategory("food", "  밥값  "))
        assertTrue(store.renameCategory("salary", "월급"))

        val again = BudgetStore(ctx)
        assertEquals("밥값", again.displayName(again.categoryById("food")))
        assertEquals("월급", again.displayName(again.categoryById("salary")))
        // ID·유형·내장 키 유지 — 기존 내역이 같은 ID 로 바뀐 이름을 따라간다.
        val food = again.categoryById("food")!!
        assertEquals(TxType.EXPENSE, food.type)
        assertEquals("cat_food", food.builtInKey)
        assertEquals("밥값", again.displayName(again.categoryById(again.transactions.first { it.id == "t1" }.categoryId)))
        assertEquals("월급", again.displayName(again.categoryById(again.transactions.first { it.id == "t2" }.categoryId)))
        // 카테고리별 지출 합계에도 바뀐 이름으로 나온다.
        val breakdown = again.categoryBreakdown(again.transactions)
        assertEquals("밥값", again.displayName(breakdown.first { it.first.id == "food" }.first))
        // 기본 카테고리도 다른 카테고리가 남아 있으면 삭제할 수 있다(최소 1개 보호).
        assertTrue(again.canDeleteCategory("food"))
        assertTrue(again.deleteCategory("food"))
        assertNull(again.categoryById("food"))
        // 삭제한 카테고리의 내역은 '기타'로 옮겨져 금액이 그대로 남는다.
        assertEquals("other", again.transactions.first { it.id == "t1" }.categoryId)
        assertEquals(12_500L, again.totalExpense(again.transactions))
        // 다른 기본 카테고리는 그대로.
        assertEquals("교통", again.displayName(again.categoryById("transport")))
    }

    @Test
    fun renameCustom_works_updatesSearch_andCsvUsesNewName() {
        val store = BudgetStore(ctx)
        val custom = store.addCategory("반려동물", TxType.EXPENSE, 3)
        store.addTransaction(
            Transaction(
                id = "t1", type = TxType.EXPENSE, amount = 30_000, categoryId = custom.id,
                method = "card", memo = "사료", date = "2026-12-31", createdAt = 1L,
            )
        )
        assertTrue(store.renameCategory(custom.id, "강아지"))
        assertEquals("강아지", BudgetStore(ctx).displayName(store.categoryById(custom.id)))
        assertEquals(1, store.search("강아지", null) { store.displayName(it) }.size)
        assertEquals(0, store.search("반려동물", null) { store.displayName(it) }.size)

        val csv = store.exportCsv { store.displayName(it) }
        assertTrue(csv.contains(",강아지,"))
        // 같은 이름으로 다시 가져오면 원래 ID 로 붙는다(새 카테고리가 생기지 않는다).
        val csv2 = "date,type,category,method,amount,memo\n2026-12-30,expense,강아지,card,5000,간식\n"
        assertEquals(1, store.importCsv(csv2) { store.displayName(it) })
        assertEquals(custom.id, store.transactions.last().categoryId)
        assertEquals(17, store.categories.size)
    }

    @Test
    fun rename_rejectsEmptyAndDuplicate_allowsSameNameInOtherType() {
        val store = BudgetStore(ctx)
        assertFalse(store.renameCategory("food", "   "))
        assertFalse(store.renameCategory("food", ""))
        // 같은 유형의 다른 기본 카테고리와 겹치면 거절(대소문자·공백 무시).
        assertFalse(store.renameCategory("food", "교통"))
        assertFalse(store.renameCategory("food", " 교통 "))
        assertFalse(store.renameCategory("food", "  식비  ").not()) // 자기 자신과 같은 이름은 허용
        val custom = store.addCategory("카페", TxType.EXPENSE, 2)
        assertFalse(store.renameCategory("food", "카페"))
        // 자기 이름은 그대로 저장 가능
        assertTrue(store.renameCategory(custom.id, "CAFE"))
        // 반대쪽 유형에는 같은 이름이 있어도 된다.
        assertEquals("식비", store.displayName(store.categoryById("food")))
        assertTrue(store.renameCategory("food", "밥값"))
        val income = store.addCategory("용돈2", TxType.INCOME, 1)
        assertTrue(store.renameCategory(income.id, "밥값"))
        assertEquals("밥값", store.displayName(store.categoryById("food")))
        assertEquals("밥값", store.displayName(store.categoryById(income.id)))
        // 없는 id 는 false
        assertFalse(store.renameCategory("ghost", "없음"))
    }

    @Test
    fun renameBuiltIn_backToDefault_resetsOverride_andKeepsLocalizedName() {
        val store = BudgetStore(ctx)
        assertTrue(store.renameCategory("food", "밥값"))
        assertEquals("밥값", store.categoryById("food")!!.name)
        assertTrue(store.renameCategory("food", "식비"))
        // 기본 현지화 이름으로 되돌리면 덮어쓰기를 비운다 — 다른 언어로 바꿔도 현지화 이름이 나온다.
        assertEquals("", store.categoryById("food")!!.name)
        assertEquals("식비", BudgetStore(ctx).displayName(store.categoryById("food")))
    }

    // ───────────── 저장소: 추가 · 색 · 삭제 ─────────────

    @Test
    fun addCategoryChecked_rejectsEmptyAndDuplicate_andPersists() {
        val store = BudgetStore(ctx)
        assertNull(store.addCategoryChecked("", TxType.EXPENSE, 1))
        assertNull(store.addCategoryChecked("   ", TxType.EXPENSE, 1))
        assertNull(store.addCategoryChecked("식비", TxType.EXPENSE, 1)) // 기본 이름과 중복
        assertNull(store.addCategoryChecked(" 식비 ", TxType.EXPENSE, 1))
        val pet = store.addCategoryChecked("반려동물", TxType.EXPENSE, 12)
        assertNotNull(pet)
        assertEquals("반려동물", pet!!.name)
        assertEquals(2, pet.colorIndex)
        assertNull(store.addCategoryChecked("반려동물", TxType.EXPENSE, 4)) // 사용자 항목 중복
        // 반대 유형(수입)에는 같은 이름 허용
        val petIncome = store.addCategoryChecked("반려동물", TxType.INCOME, 5)
        assertNotNull(petIncome)
        assertEquals(TxType.INCOME, petIncome!!.type)

        val again = BudgetStore(ctx)
        assertEquals(18, again.categories.size)
        assertEquals(12, again.categoriesOf(TxType.EXPENSE).size)
        assertEquals(6, again.categoriesOf(TxType.INCOME).size)
        assertTrue(again.categoriesOf(TxType.INCOME).any { it.name == "반려동물" })
    }

    @Test
    fun setCategoryColor_persists_forBuiltInAndCustom() {
        val store = BudgetStore(ctx)
        assertTrue(store.setCategoryColor("food", 4))
        val custom = store.addCategory("카페", TxType.EXPENSE, 1)
        assertTrue(store.setCategoryColor(custom.id, 15)) // 10개 순환 → 5
        val again = BudgetStore(ctx)
        assertEquals(4, again.categoryById("food")!!.colorIndex)
        assertEquals(5, again.categoryById(custom.id)!!.colorIndex)
        assertFalse(store.setCategoryColor("ghost", 1))
    }

    // ───────────── UI: 입력 화면의 + 추가 / 편집 ─────────────

    @Test
    fun inputScreen_hasAddAndManageButtons_andAddsIncomeCategoryReturningToInput() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        assertNotNull(find(act.window.decorView, "input_category_add"))
        assertNotNull(find(act.window.decorView, "input_category_manage"))
        assertEquals("+ 추가", textOf(act, "input_category_add"))
        assertEquals("편집", textOf(act, "input_category_manage"))

        // 수입으로 바꾼 뒤 + 추가 → 수입 유형이 미리 선택된 추가 폼
        click(act.window.decorView, "input_type_income")
        assertEquals(TxType.INCOME, act.inputType)
        click(act.window.decorView, "input_category_add")
        assertEquals("category_new", act.sub)
        assertEquals(TxType.INCOME, act.catFormType)

        (find(act.window.decorView, "cat_name") as EditText).setText("로또당첨")
        idle()
        click(act.window.decorView, "cat_color_5")
        click(act.window.decorView, "cat_save")

        // 저장 후 입력 화면으로 돌아와 새 카테고리가 선택된 칩이 된다.
        assertNull(act.sub)
        assertEquals(MainActivity.TAB_ADD, act.tab)
        val created = act.store.categories.first { it.name == "로또당첨" }
        assertEquals(TxType.INCOME, created.type)
        assertEquals(5, created.colorIndex)
        assertEquals(created.id, act.inputCategoryId)
        assertNotNull(find(act.window.decorView, "input_cat_${created.id}"))
        assertEquals("로또당첨", (find(act.window.decorView, "input_cat_${created.id}") as TextView).text.toString())
        // 지출 쪽에는 들어가지 않는다.
        click(act.window.decorView, "input_type_expense")
        assertNull(find(act.window.decorView, "input_cat_${created.id}"))
        // 영속화
        assertEquals("로또당첨", BudgetStore(ctx).displayName(BudgetStore(ctx).categoryById(created.id)))
    }

    @Test
    fun inputScreen_manageButton_opensCategoryList_andBackReturnsToInput() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        for (k in listOf("5", "0", "0", "0")) {
            click(act.window.decorView, "key_$k")
        }
        click(act.window.decorView, "input_category_manage")
        assertEquals("categories", act.sub)
        assertNotNull(find(act.window.decorView, "category_row_food"))
        assertNotNull(find(act.window.decorView, "category_row_salary"))
        click(act.window.decorView, "sub_back")
        assertNull(act.sub)
        assertEquals(MainActivity.TAB_ADD, act.tab)
        // 입력 중이던 금액이 그대로 남아 있다.
        assertEquals("5000", act.inputDigits)
    }

    // ───────────── UI: 설정 > 카테고리 — 이름 바꾸기 ─────────────

    @Test
    fun categories_renameExpenseBuiltIn_updatesListChipsAndTransactions() {
        val act = launch()
        addTx(act, TxType.EXPENSE, 12_500, "food", LocalDate.now().toString(), "점심")
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        assertEquals("식비", textOf(act, "category_name_food"))

        click(act.window.decorView, "category_row_food")
        assertEquals("category_edit", act.sub)
        assertEquals("식비", (find(act.window.decorView, "cat_name") as EditText).text.toString())
        // 편집 화면에는 유형 선택이 없고, 기본 카테고리도 삭제 버튼이 있다.
        assertNull(find(act.window.decorView, "cat_type_income"))
        assertNotNull(find(act.window.decorView, "cat_delete"))
        assertNotNull(find(act.window.decorView, "cat_delete_note"))
        assertNull(find(act.window.decorView, "cat_builtin_note"))

        (find(act.window.decorView, "cat_name") as EditText).setText("밥값")
        idle()
        click(act.window.decorView, "cat_save")
        assertEquals("categories", act.sub)
        assertEquals("카테고리를 수정했어요", lastToast())
        assertEquals("밥값", textOf(act, "category_name_food"))
        assertEquals("밥값", BudgetStore(ctx).displayName(BudgetStore(ctx).categoryById("food")))

        // 입력 탭 지출 칩에 바뀐 이름
        click(act.window.decorView, "tab_add")
        assertEquals("밥값", (find(act.window.decorView, "input_cat_food") as TextView).text.toString())
        // 내역 탭 목록에도 바뀐 이름(기존 내역은 ID 로 이어져 있다)
        click(act.window.decorView, "tab_list")
        assertTrue(textsOf(act.window.decorView).contains("밥값"))
        assertFalse(textsOf(act.window.decorView).contains("식비"))
    }

    @Test
    fun categories_renameIncomeBuiltIn_validatesEmptyAndDuplicate_thenSaves() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        assertEquals("급여", textOf(act, "category_name_salary"))
        click(act.window.decorView, "category_row_salary")
        assertEquals("category_edit", act.sub)
        val nameEdit = find(act.window.decorView, "cat_name") as EditText
        assertEquals("급여", nameEdit.text.toString())

        // 빈 이름 거절
        nameEdit.setText("   ")
        idle()
        click(act.window.decorView, "cat_save")
        assertEquals("이름을 입력해 주세요", lastToast())
        assertEquals("category_edit", act.sub)

        // 같은 유형(수입)의 다른 항목 '부수입' 과 겹치면 거절
        nameEdit.setText("부수입")
        idle()
        click(act.window.decorView, "cat_save")
        assertEquals("같은 이름의 카테고리가 이미 있어요", lastToast())
        assertEquals("category_edit", act.sub)
        assertEquals("급여", act.store.displayName(act.store.categoryById("salary")))

        // 정상 변경 → 목록·수입 칩·내역에 반영
        nameEdit.setText("월급")
        idle()
        click(act.window.decorView, "cat_save")
        assertEquals("categories", act.sub)
        assertEquals("월급", textOf(act, "category_name_salary"))
        // 지출 쪽은 그대로
        assertEquals("식비", textOf(act, "category_name_food"))
        click(act.window.decorView, "tab_add")
        click(act.window.decorView, "input_type_income")
        assertEquals("월급", (find(act.window.decorView, "input_cat_salary") as TextView).text.toString())
    }

    @Test
    fun categories_editBuiltIn_changeColor_persistsWithoutRenaming() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        click(act.window.decorView, "category_row_transport")
        assertEquals("category_edit", act.sub)
        // 색만 바꿔 저장(이름 그대로)
        click(act.window.decorView, "cat_color_7")
        assertEquals(7, act.catFormColor)
        click(act.window.decorView, "cat_save")
        assertEquals("categories", act.sub)
        assertEquals("카테고리를 수정했어요", lastToast())
        val again = BudgetStore(ctx)
        assertEquals(7, again.categoryById("transport")!!.colorIndex)
        assertEquals("교통", again.categoryById("transport")!!.name.ifEmpty { again.displayName(again.categoryById("transport")) })
        assertEquals("교통", again.displayName(again.categoryById("transport")))
    }

    @Test
    fun categories_addForm_rejectsEmptyAndDuplicateName() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        click(act.window.decorView, "category_add")
        assertEquals("category_new", act.sub)
        click(act.window.decorView, "cat_save")
        assertEquals("이름을 입력해 주세요", lastToast())

        val nameEdit = find(act.window.decorView, "cat_name") as EditText
        nameEdit.setText("식비") // 기본 지출 항목과 중복
        idle()
        click(act.window.decorView, "cat_save")
        assertEquals("같은 이름의 카테고리가 이미 있어요", lastToast())
        assertEquals("category_new", act.sub)
        assertEquals(16, act.store.categories.size)

        // 유형을 수입으로 바꾸면 '식비' 이름도 허용된다.
        click(act.window.decorView, "cat_type_income")
        click(act.window.decorView, "cat_save")
        assertEquals("categories", act.sub)
        assertEquals("카테고리를 추가했어요", lastToast())
        assertEquals(17, act.store.categories.size)
        val added = act.store.categories.first { it.type == TxType.INCOME && it.name == "식비" }
        assertNotNull(added)
    }

    @Test
    fun categories_deleteCustomFromEditScreen_movesEntriesToOther() {
        val act = launch()
        val custom = act.store.addCategory("반려동물", TxType.EXPENSE, 3)
        addTx(act, TxType.EXPENSE, 30_000, custom.id, LocalDate.now().toString(), "사료")
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        click(act.window.decorView, "category_row_${custom.id}")
        assertEquals("category_edit", act.sub)
        // 사용자 항목은 삭제 버튼이 있고, 이름이 미리 채워진다.
        assertEquals("반려동물", (find(act.window.decorView, "cat_name") as EditText).text.toString())
        val del = find(act.window.decorView, "cat_delete")
        assertNotNull(del)
        del!!.performClick()
        idle()
        assertNotNull(ShadowDialog.getLatestDialog())
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("카테고리를 삭제했어요", lastToast())
        assertEquals("categories", act.sub)
        assertNull(act.store.categoryById(custom.id))
        assertEquals("other", act.store.transactions.single().categoryId)
        assertNull(find(act.window.decorView, "category_row_${custom.id}"))
        assertEquals("기타", textOf(act, "category_name_other"))
    }

    @Test
    fun renamedCategory_persistsAcrossRestart_andShowsInNewActivity() {
        val first = launch()
        click(first.window.decorView, "tab_settings")
        click(first.window.decorView, "row_categories")
        click(first.window.decorView, "category_row_allowance")
        (find(first.window.decorView, "cat_name") as EditText).setText("세뱃돈")
        idle()
        click(first.window.decorView, "cat_save")
        assertEquals("세뱃돈", first.store.displayName(first.store.categoryById("allowance")))
        first.finish()

        // 앱을 새로 열어도 바뀐 이름이 유지되고 수입 칩에 나온다.
        val second = launch()
        click(second.window.decorView, "tab_add")
        click(second.window.decorView, "input_type_income")
        assertEquals("세뱃돈", (find(second.window.decorView, "input_cat_allowance") as TextView).text.toString())
        click(second.window.decorView, "tab_settings")
        click(second.window.decorView, "row_categories")
        assertEquals("세뱃돈", textOf(second, "category_name_allowance"))
    }

    // ───────────── v1.0.4: 기본 카테고리 삭제 ─────────────

    @Test
    fun deleteBuiltIn_expenseAndIncome_persists_andMovesEntriesToFallback() {
        val store = BudgetStore(ctx)
        store.addTransaction(
            Transaction(
                id = "t1", type = TxType.EXPENSE, amount = 12_500, categoryId = "food",
                method = "card", memo = "점심", date = "2026-12-31", createdAt = 1L,
            )
        )
        store.addTransaction(
            Transaction(
                id = "t2", type = TxType.INCOME, amount = 3_000_000, categoryId = "salary",
                method = "account", memo = "급여", date = "2026-12-31", createdAt = 2L,
            )
        )
        store.upsertRecurring(
            Recurring(
                id = "rc1", type = TxType.EXPENSE, amount = 50_000, categoryId = "transport",
                method = "card", memo = "버스 정기권", dayOfMonth = 5, startDate = "2026-12-01",
            )
        )

        assertTrue(store.deleteCategory("food"))
        assertTrue(store.deleteCategory("salary"))
        assertTrue(store.deleteCategory("transport"))
        assertEquals(13, store.categories.size)
        // 삭제한 카테고리를 쓰던 내역·반복은 같은 유형의 '기타'로 옮겨져 금액이 그대로 남는다.
        assertEquals("other", store.transactions.first { it.id == "t1" }.categoryId)
        assertEquals("income_other", store.transactions.first { it.id == "t2" }.categoryId)
        assertEquals("other", store.recurring.single().categoryId)
        assertEquals(12_500L, store.totalExpense(store.transactions))
        assertEquals(3_000_000L, store.totalIncome(store.transactions))

        // 저장돼서 앱을 다시 열어도 삭제한 기본 카테고리가 되살아나지 않는다.
        val again = BudgetStore(ctx)
        assertNull(again.categoryById("food"))
        assertNull(again.categoryById("salary"))
        assertNull(again.categoryById("transport"))
        assertEquals(13, again.categories.size)
        assertEquals(9, again.categoriesOf(TxType.EXPENSE).size)
        assertEquals(4, again.categoriesOf(TxType.INCOME).size)
        // 남은 카테고리의 이름·다른 기본 카테고리는 그대로다.
        assertEquals("주거·통신", again.displayName(again.categoryById("housing")))
        assertTrue(again.renameCategory("side", "급여2"))
        assertEquals("급여2", again.displayName(again.categoryById("side")))
    }

    @Test
    fun deleteCategory_protectsMinimumOnePerType() {
        val store = BudgetStore(ctx)
        // 지출 카테고리를 '기타'(other) 하나만 남을 때까지 모두 지운다.
        for (c in store.categoriesOf(TxType.EXPENSE).filter { it.id != "other" }) {
            assertTrue("삭제 가능: ${c.id}", store.deleteCategory(c.id))
        }
        assertEquals(listOf("other"), store.categoriesOf(TxType.EXPENSE).map { it.id })
        // 마지막 지출 카테고리는 삭제할 수 없다 — 최소 1개 보호.
        assertFalse(store.canDeleteCategory("other"))
        assertFalse(store.deleteCategory("other"))
        assertEquals(1, store.categoriesOf(TxType.EXPENSE).size)
        // 수입 카테고리는 그대로 남아 있고 여전히 삭제할 수 있다(유형별 최소 1개).
        assertEquals(5, store.categoriesOf(TxType.INCOME).size)
        assertTrue(store.canDeleteCategory("salary"))
        assertTrue(store.deleteCategory("salary"))
        assertTrue(store.deleteCategory("side"))
        assertTrue(store.deleteCategory("allowance"))
        assertTrue(store.deleteCategory("interest"))
        assertEquals(listOf("income_other"), store.categoriesOf(TxType.INCOME).map { it.id })
        assertFalse(store.canDeleteCategory("income_other"))
        assertFalse(store.deleteCategory("income_other"))
        // 삭제 불가 상태에서도 저장소는 그대로다.
        val again = BudgetStore(ctx)
        assertEquals(listOf("other"), again.categoriesOf(TxType.EXPENSE).map { it.id })
        assertEquals(listOf("income_other"), again.categoriesOf(TxType.INCOME).map { it.id })
    }

    @Test
    fun deleteBuiltInOther_movesEntriesToRemainingCategory_andNeverLosesAmounts() {
        val store = BudgetStore(ctx)
        store.addTransaction(
            Transaction(
                id = "t1", type = TxType.EXPENSE, amount = 7_000, categoryId = "other",
                method = "card", memo = "기타 지출", date = "2026-12-31", createdAt = 1L,
            )
        )
        store.addTransaction(
            Transaction(
                id = "t2", type = TxType.EXPENSE, amount = 3_000, categoryId = "other",
                method = "cash", memo = "기타 현금", date = "2026-12-31", createdAt = 2L,
            )
        )
        assertTrue(store.deleteCategory("other"))
        assertNull(store.categoryById("other"))
        // '기타'가 사라지면 남은 같은 유형의 첫 카테고리로 옮겨진다.
        val remaining = store.categoriesOf(TxType.EXPENSE).map { it.id }
        assertEquals("food", remaining.first())
        assertTrue(remaining.contains(store.transactions.first { it.id == "t1" }.categoryId))
        assertEquals(10_000L, store.totalExpense(store.transactions))
        // 이제 'food'를 지워도 남은 카테고리(교통)로 옮겨져 금액이 그대로다.
        assertTrue(store.deleteCategory("food"))
        assertEquals("transport", store.transactions.first { it.id == "t1" }.categoryId)
        assertEquals(10_000L, store.totalExpense(store.transactions))
        // 통계(카테고리별 합계)에도 두 건이 합쳐져 빠짐없이 나온다.
        val breakdown = store.categoryBreakdown(store.transactions)
        assertEquals(10_000L, breakdown.sumOf { it.second })
        assertEquals("transport", breakdown.single().first.id)
    }

    @Test
    fun categoryBreakdown_orphanTransactions_staySafelyVisible() {
        val store = BudgetStore(ctx)
        store.addTransaction(
            Transaction(
                id = "orphan", type = TxType.EXPENSE, amount = 4_000, categoryId = "ghost",
                method = "card", memo = "지워진 카테고리", date = "2026-12-31", createdAt = 1L,
            )
        )
        // 존재하지 않는 카테고리를 가리켜도 금액이 사라지지 않고 '기타'로 묶인다.
        val first = store.categoryBreakdown(store.transactions)
        assertEquals("other", first.single().first.id)
        assertEquals(4_000L, first.single().second)
        // '기타'까지 지워진 상태여도 남은 지출 카테고리로 안전하게 묶인다.
        assertTrue(store.deleteCategory("other"))
        val second = store.categoryBreakdown(store.transactions)
        assertEquals(1, second.size)
        assertEquals(4_000L, second.single().second)
        assertTrue(second.single().first.id in store.categoriesOf(TxType.EXPENSE).map { it.id })
        // 내역 이름을 찾을 때도 크래시하지 않고 안전한 이름을 돌려준다.
        assertEquals("", store.displayName(store.categoryById("ghost")))
    }

    @Test
    fun categoryList_showsEditAndDeleteButtonsOnDefaultRows_andDeletesWithConfirm() {
        val act = launch()
        addTx(act, TxType.EXPENSE, 12_500, "food", LocalDate.now().toString(), "점심")
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        assertEquals("categories", act.sub)

        // 기본 카테고리 행에도 이름 수정·삭제 버튼이 눈에 보이게 있다.
        for (id in listOf("food", "transport", "housing", "salary", "income_other")) {
            val editBtn = find(act.window.decorView, "category_edit_$id")
            val delBtn = find(act.window.decorView, "category_delete_$id")
            assertNotNull("수정 버튼 $id", editBtn)
            assertNotNull("삭제 버튼 $id", delBtn)
            assertEquals("수정", (editBtn as TextView).text.toString())
            assertEquals("삭제", (delBtn as TextView).text.toString())
            assertTrue(delBtn.isClickable)
        }

        // 기본 카테고리 '식비' 삭제 — 확인 다이얼로그 후 목록·저장소에서 사라지고 내역은 '기타'로 이동한다.
        click(act.window.decorView, "category_delete_food")
        assertNotNull(ShadowDialog.getLatestDialog())
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("카테고리를 삭제했어요", lastToast())
        assertEquals("categories", act.sub)
        assertNull(act.store.categoryById("food"))
        assertNull(find(act.window.decorView, "category_row_food"))
        assertEquals("other", act.store.transactions.single().categoryId)
        assertEquals(12_500L, act.store.totalExpense(act.store.transactions))
        assertEquals(15, act.store.categories.size)
        // 다시 열어도 삭제한 기본 카테고리가 되살아나지 않는다.
        assertNull(BudgetStore(ctx).categoryById("food"))

        // 수정 버튼을 누르면 편집 화면이 열린다(행 전체를 눌러도 열린다).
        click(act.window.decorView, "category_edit_transport")
        assertEquals("category_edit", act.sub)
        assertNotNull(find(act.window.decorView, "cat_delete"))
        assertNotNull(find(act.window.decorView, "cat_delete_note"))
    }

    @Test
    fun defaultCategoryEditScreen_hasDeleteButton_andDeleteShowsMinOneToastOnLast() {
        val act = launch()
        click(act.window.decorView, "tab_settings")
        click(act.window.decorView, "row_categories")
        click(act.window.decorView, "category_row_salary")
        assertEquals("category_edit", act.sub)
        assertEquals("급여", (find(act.window.decorView, "cat_name") as EditText).text.toString())
        val del = find(act.window.decorView, "cat_delete")
        assertNotNull("기본 카테고리 편집 화면에 삭제 버튼", del)
        del!!.performClick()
        idle()
        assertNotNull(ShadowDialog.getLatestDialog())
        (ShadowDialog.getLatestDialog() as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("카테고리를 삭제했어요", lastToast())
        assertNull(act.store.categoryById("salary"))
        assertEquals(15, act.store.categories.size)
        assertNull(find(act.window.decorView, "category_row_salary"))

        // 지출 카테고리를 '기타' 하나만 남긴 뒤에는 삭제 버튼이 잠기고 안내만 띄운다.
        for (c in act.store.categoriesOf(TxType.EXPENSE).filter { it.id != "other" }) {
            act.store.deleteCategory(c.id)
        }
        act.openSub("categories")
        idle()
        click(act.window.decorView, "category_delete_other")
        assertEquals("카테고리는 최소 1개 남아야 해요", lastToast())
        assertNotNull(act.store.categoryById("other"))
        click(act.window.decorView, "category_row_other")
        assertEquals("category_edit", act.sub)
        click(act.window.decorView, "cat_delete")
        assertEquals("카테고리는 최소 1개 남아야 해요", lastToast())
        assertNotNull(act.store.categoryById("other"))
        assertEquals(1, act.store.categoriesOf(TxType.EXPENSE).size)
    }
}
