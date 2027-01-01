package com.jootaanim.budgetlog

import android.content.Context
import android.content.DialogInterface
import android.net.Uri
import android.os.Looper
import android.view.View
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
 * v1.0.3 — 여러 장 영수증 일괄 OCR 결과의 검토 화면: 부분 실패 방어 · 체크/제외 · 개별 수정(금액·메모·날짜·카테고리·지출/수입)
 * · 삭제 · 합계 · 선택한 N건 일괄 등록.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReceiptBatchTest {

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

    private fun lastToast(): String? = ShadowToast.getTextOfLatestToast()

    private val starbucks = listOf(
        "신한카드",
        "가맹점명 : 스타벅스 강남대로점",
        "승인번호 12345678",
        "거래일시 : 2027-01-01 09:15:32",
        "공급가액 9,091원",
        "부가세 909원",
        "합계 10,000원",
    )
    private val gasStation = listOf(
        "롯데카드",
        "가맹점명 : GS칼텍스 강남주유소",
        "거래일자 2027-01-02",
        "결제금액 45,000원",
    )
    private val cinema = listOf(
        "현대카드",
        "가맹점명 : CGV 강남",
        "합계 12,000원",
        "2027/01/03",
    )

    // ───────────── 일괄 파싱 · 부분 실패 방어 ─────────────

    @Test
    fun startReceiptBatch_parsesEach_andMarksUnrecognizedUnchecked() {
        val act = launch()
        act.startReceiptBatch(listOf(starbucks, emptyList(), gasStation, null))
        idle()

        assertEquals(4, act.receiptDrafts.size)
        assertEquals(MainActivity.SUB_RECEIPT_BATCH, act.sub)
        val screen = find(act.window.decorView, "receipt_batch_screen")
        assertNotNull(screen)
        assertEquals("영수증 일괄 등록", textOf(act, "batch_title"))

        val d0 = act.receiptDrafts[0]
        assertEquals(10_000L, d0.amount)
        assertEquals("스타벅스 강남대로점", d0.merchant)
        assertEquals(LocalDate.of(2027, 1, 1), d0.date)
        assertEquals("food", d0.categoryId)
        assertEquals(TxType.EXPENSE, d0.type)
        assertTrue(d0.checked)
        assertFalse(d0.failed)

        val d1 = act.receiptDrafts[1]
        assertNull(d1.amount)
        assertTrue(d1.failed)
        assertFalse("인식 실패 항목은 기본 OFF", d1.checked)
        assertTrue(d1.merchant.isEmpty())

        val d2 = act.receiptDrafts[2]
        assertEquals(45_000L, d2.amount)
        assertEquals("transport", d2.categoryId)
        assertEquals(LocalDate.of(2027, 1, 2), d2.date)
        assertTrue(d2.checked)

        val d3 = act.receiptDrafts[3]
        assertTrue(d3.failed)
        assertFalse(d3.checked)

        // 카드 4장 · 실패 카드는 주의 문구
        assertNotNull(find(screen!!, "draft_card_${d0.id}"))
        assertNotNull(find(screen, "draft_card_${d1.id}"))
        assertNotNull(find(screen, "draft_warn_${d1.id}"))
        assertNotNull(find(screen, "draft_warn_${d3.id}"))
        assertNull(find(screen, "draft_warn_${d0.id}"))
        assertEquals("금액을 찾지 못했어요", textOf(act, "draft_amount_text_${d1.id}"))

        // 합계·버튼은 유효하게 체크된 2건(10,000 + 45,000)만 센다
        assertEquals("합계 55,000원", textOf(act, "batch_total"))
        assertEquals("선택한 2건 일괄 등록", textOf(act, "batch_register"))
    }

    @Test
    fun toggleCheckAndRemove_updateTotalAndButtonCount() {
        val act = launch()
        act.startReceiptBatch(listOf(starbucks, gasStation, cinema))
        idle()
        val idA = act.receiptDrafts[0].id
        val idB = act.receiptDrafts[1].id
        val idC = act.receiptDrafts[2].id

        // A 체크 해제 → 합계 57,000원 · 2건
        click(act.window.decorView, "draft_check_$idA")
        assertFalse(act.receiptDrafts[0].checked)
        assertEquals("합계 57,000원", textOf(act, "batch_total"))
        assertEquals("선택한 2건 일괄 등록", textOf(act, "batch_register"))

        // C 삭제 → 카드 2장 · 합계 45,000원 · 1건
        click(act.window.decorView, "draft_remove_$idC")
        assertEquals(2, act.receiptDrafts.size)
        assertNull(find(act.window.decorView, "draft_card_$idC"))
        assertEquals("합계 45,000원", textOf(act, "batch_total"))
        assertEquals("선택한 1건 일괄 등록", textOf(act, "batch_register"))

        // A 다시 체크 → 55,000원 · 2건
        click(act.window.decorView, "draft_check_$idA")
        assertTrue(act.receiptDrafts[0].checked)
        assertEquals("합계 55,000원", textOf(act, "batch_total"))
        assertEquals("선택한 2건 일괄 등록", textOf(act, "batch_register"))
        assertEquals(2, act.receiptDrafts.map { it.id }.count { it == idA || it == idB })
    }

    // ───────────── 개별 수정 다이얼로그 ─────────────

    @Test
    fun editDialog_fixesFailedDraft_withAmountMemoDateAndCategory() {
        val act = launch()
        act.startReceiptBatch(listOf(emptyList(), starbucks))
        idle()
        val id = act.receiptDrafts[0].id
        assertTrue(act.receiptDrafts[0].failed)

        click(act.window.decorView, "draft_edit_$id")
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        val root = dialog.window!!.decorView
        (findTagIn(root, "draft_amount") as EditText).setText("7500")
        (findTagIn(root, "draft_memo") as EditText).setText("동네 약국")
        (findTagIn(root, "draft_date") as EditText).setText("2027-01-04")
        findTagIn(root, "draft_cat_health")!!.performClick()
        idle()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()

        val d = act.receiptDrafts[0]
        assertEquals(7_500L, d.amount)
        assertEquals("동네 약국", d.merchant)
        assertEquals(LocalDate.of(2027, 1, 4), d.date)
        assertEquals("health", d.categoryId)
        assertEquals(TxType.EXPENSE, d.type)
        assertFalse(d.failed)
        assertTrue("수정해 금액을 채우면 체크된다", d.checked)

        // 목록·합계 갱신
        assertEquals("7,500원", textOf(act, "draft_amount_text_$id"))
        assertNull(find(act.window.decorView, "draft_warn_$id"))
        assertEquals("합계 17,500원", textOf(act, "batch_total"))
        assertEquals("선택한 2건 일괄 등록", textOf(act, "batch_register"))
    }

    @Test
    fun editDialog_invalidAmountOrDate_keepsDialogAndOriginalDraft() {
        val act = launch()
        act.startReceiptBatch(listOf(starbucks))
        idle()
        val id = act.receiptDrafts[0].id
        click(act.window.decorView, "draft_edit_$id")
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        val root = dialog.window!!.decorView

        (findTagIn(root, "draft_amount") as EditText).setText("0")
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("금액을 확인해 주세요", lastToast())
        assertTrue(dialog.isShowing)
        assertEquals(10_000L, act.receiptDrafts[0].amount)

        (findTagIn(root, "draft_amount") as EditText).setText("10000")
        (findTagIn(root, "draft_date") as EditText).setText("2027-13-40")
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("날짜 형식을 확인해 주세요 (예: 2027-01-01)", lastToast())
        assertTrue(dialog.isShowing)

        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).performClick()
        idle()
        assertEquals(10_000L, act.receiptDrafts[0].amount)
        assertEquals(LocalDate.of(2027, 1, 1), act.receiptDrafts[0].date)
    }

    @Test
    fun editDialog_canSwitchToIncome_andRegistersAsIncome() {
        val act = launch()
        act.startReceiptBatch(listOf(starbucks))
        idle()
        val id = act.receiptDrafts[0].id
        click(act.window.decorView, "draft_edit_$id")
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        val root = dialog.window!!.decorView
        findTagIn(root, "draft_type_income")!!.performClick()
        idle()
        findTagIn(root, "draft_cat_salary")!!.performClick()
        idle()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()

        val d = act.receiptDrafts[0]
        assertEquals(TxType.INCOME, d.type)
        assertEquals("salary", d.categoryId)

        click(act.window.decorView, "batch_register")
        val t = act.store.transactions.single()
        assertEquals(TxType.INCOME, t.type)
        assertEquals("salary", t.categoryId)
        assertEquals(10_000L, t.amount)
        assertEquals("스타벅스 강남대로점", t.memo)
    }

    // ───────────── 일괄 등록 ─────────────

    @Test
    fun register_savesOnlyCheckedValid_returnsToCalendar_andShowsToast() {
        val act = launch()
        act.startReceiptBatch(listOf(starbucks, emptyList(), gasStation, cinema))
        idle()
        val idB = act.receiptDrafts[2].id
        // 주유소 영수증 체크 해제 → 스타벅스 + CGV 2건만 등록
        click(act.window.decorView, "draft_check_$idB")
        assertEquals("합계 22,000원", textOf(act, "batch_total"))
        click(act.window.decorView, "batch_register")

        assertEquals(2, act.store.transactions.size)
        val byMemo = act.store.transactions.associateBy { it.memo }
        val sb = byMemo["스타벅스 강남대로점"]
        assertNotNull(sb)
        assertEquals(10_000L, sb!!.amount)
        assertEquals("2027-01-01", sb.date)
        assertEquals("food", sb.categoryId)
        assertEquals("card", sb.method)
        val cgv = byMemo["CGV 강남"]
        assertNotNull(cgv)
        assertEquals(12_000L, cgv!!.amount)
        assertEquals("2027-01-03", cgv.date)
        assertEquals("leisure", cgv.categoryId)
        assertEquals("2건 등록했어요!", lastToast())

        assertTrue(act.receiptDrafts.isEmpty())
        assertNull(act.sub)
        assertEquals(MainActivity.TAB_CALENDAR, act.tab)
        assertNotNull(find(act.window.decorView, "cal_day_2027-01-01"))
    }

    @Test
    fun register_withNothingChecked_showsGuide_andSavesNothing() {
        val act = launch()
        act.startReceiptBatch(listOf(emptyList(), null))
        idle()
        assertTrue(act.receiptDrafts.all { !it.checked && it.failed })
        assertEquals("합계 0원", textOf(act, "batch_total"))
        assertEquals("선택한 0건 일괄 등록", textOf(act, "batch_register"))

        click(act.window.decorView, "batch_register")
        assertTrue(act.store.transactions.isEmpty())
        assertEquals("등록할 영수증을 선택해 주세요", lastToast())
        assertEquals(MainActivity.SUB_RECEIPT_BATCH, act.sub)
    }

    @Test
    fun startReceiptBatchFromUris_runsSequentially_andContinuesAfterFailure() {
        val act = launch()
        assertEquals("2 / 5장 분석 중…", act.getString(R.string.receipt_batch_progress, 2, 5))
        val seen = ArrayList<Uri>()
        act.receiptBatchLoader = { uri ->
            seen.add(uri)
            when (uri.lastPathSegment) {
                "one" -> starbucks to ""
                "two" -> null to "" // 읽지 못한 사진이 있어도 나머지를 계속 처리한다
                "three" -> cinema to ""
                else -> null to ""
            }
        }
        val uris = listOf("one", "two", "three").map { Uri.parse("content://receipts/$it") }
        act.startReceiptBatchFromUris(uris)
        idle()

        assertEquals("사진을 고른 순서대로 한 장씩 처리", listOf("one", "two", "three"), seen.map { it.lastPathSegment })
        assertFalse("분석 루프가 끝나야 한다", act.receiptBatchRunning)
        assertEquals("", act.receiptBatchProgress)
        assertEquals(MainActivity.SUB_RECEIPT_BATCH, act.sub)
        assertEquals(3, act.receiptDrafts.size)
        assertEquals(10_000L, act.receiptDrafts[0].amount)
        assertTrue("실패 항목은 주의 표시·OFF", act.receiptDrafts[1].failed && !act.receiptDrafts[1].checked && act.receiptDrafts[1].amount == null)
        assertEquals(12_000L, act.receiptDrafts[2].amount)
        assertEquals("합계 22,000원", textOf(act, "batch_total"))
        assertEquals("선택한 2건 일괄 등록", textOf(act, "batch_register"))
        assertNotNull(find(act.window.decorView, "receipt_batch_screen"))
    }

    @Test
    fun batchBack_returnsToInputTab_andClearsDrafts() {
        val act = launch()
        act.startReceiptBatch(listOf(starbucks, gasStation))
        idle()
        click(act.window.decorView, "batch_back")
        assertNull(act.sub)
        assertEquals(MainActivity.TAB_ADD, act.tab)
        assertTrue(act.receiptDrafts.isEmpty())
        assertNotNull(find(act.window.decorView, "input_screen"))
    }

    @Test
    fun buildReceiptDraft_unknownCategory_fallsBackToDefaultExpenseCategory() {
        val act = launch()
        act.store.renameCategory("food", "밥값")
        val d = act.buildReceiptDraft(listOf("행복상회", "합계 5,000원", "2027-01-05"))
        assertEquals(5_000L, d.amount)
        assertEquals("행복상회", d.merchant)
        assertEquals("food", d.categoryId)
        assertEquals(LocalDate.of(2027, 1, 5), d.date)
        assertTrue(d.checked)
        assertFalse(d.failed)
    }
}
