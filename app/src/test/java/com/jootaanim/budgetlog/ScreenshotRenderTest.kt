package com.jootaanim.budgetlog

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Robolectric API 35 · 360×640dp xxhdpi(1080×1920) 환경에서 핵심 화면을 실제로 렌더해 PNG 로 저장한다.
 * 저장 위치: downloads/budget-store-v1.0.4/screenshots/ (광고 없음 — 테스트에서는 배너 슬롯 GONE)
 *  01_calendar.png · 02_input.png · 03_stats.png · 04_settings.png
 *  05_input_categories.png · 06_categories_list.png · 07_category_edit.png · 08_category_add.png
 *  09_calendar_today_selected.png · 10_calendar_with_amounts.png (v1.0.3 달력 가운데 정렬)
 *  11_receipt_scan_input.png · 12_receipt_result.png (v1.0.3 영수증 스캔 · OCR 자동 입력)
 *  13_receipt_batch_review.png · 14_receipt_batch_review_edited.png (v1.0.3 여러 장 일괄 검토 · 수정)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotRenderTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val outDir: File
        get() {
            val env = System.getenv("SCREENSHOT_OUT_DIR")
            val candidates = listOfNotNull(
                env?.takeIf { it.isNotBlank() }?.let { File(it) },
                File("/workspace/downloads/budget-store-v1.0.4/screenshots")
                    .takeIf { File("/workspace/downloads").isDirectory },
                File("build/screenshots"),
            )
            for (dir in candidates) {
                if (dir.isDirectory || dir.mkdirs()) return dir
            }
            return File("build/screenshots").apply { mkdirs() }
        }

    @Before
    fun setUp() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear()
            .putString(BudgetStore.KEY_LANGUAGE, "ko")
            .commit()
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun layoutFull(act: MainActivity) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 1080, 1920)
        idle(2)
    }

    private fun captureBase(act: MainActivity): Bitmap {
        layoutFull(act)
        val decor = act.window.decorView
        val bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(act.col(R.color.ground))
        decor.draw(canvas)
        return bmp
    }

    private fun save(bmp: Bitmap, name: String): File {
        val file = File(outDir, name)
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertEquals(1080, bmp.width)
        assertEquals(1920, bmp.height)
        assertTrue(file.length() > 10_000)
        println("SCREENSHOT ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
        return file
    }

    private fun find(root: View, tag: String): View? = findTagIn(root, tag)

    private fun textOf(act: MainActivity, tag: String): String =
        (find(act.window.decorView, tag) as? TextView)?.text?.toString() ?: ""

    private fun t(
        type: TxType, amount: Long, categoryId: String, method: String, memo: String, date: String,
    ) = Transaction(
        id = "seed_" + date + "_" + categoryId + "_" + amount, type = type, amount = amount,
        categoryId = categoryId, method = method, memo = memo, date = date,
        createdAt = 1766900000000L + amount,
    )

    private fun seed(act: MainActivity) {
        val s = act.store
        val list = listOf(
            t(TxType.INCOME, 3_250_000, "salary", "account", "12월 급여", "2026-12-01"),
            t(TxType.EXPENSE, 12_500, "food", "card", "점심 식비", "2026-12-03"),
            t(TxType.EXPENSE, 1_550, "transport", "card", "지하철", "2026-12-05"),
            t(TxType.EXPENSE, 54_000, "shopping", "card", "겨울 옷", "2026-12-08"),
            t(TxType.EXPENSE, 32_000, "food", "card", "외식", "2026-12-10"),
            t(TxType.EXPENSE, 15_000, "leisure", "card", "영화", "2026-12-12"),
            t(TxType.EXPENSE, 66_000, "housing", "card", "휴대폰 요금", "2026-12-15"),
            t(TxType.EXPENSE, 8_900, "food", "cash", "카페", "2026-12-18"),
            t(TxType.EXPENSE, 120_000, "education", "account", "온라인 강의", "2026-12-20"),
            t(TxType.EXPENSE, 25_000, "health", "card", "약국", "2026-12-22"),
            t(TxType.EXPENSE, 45_000, "food", "card", "크리스마스 저녁", "2026-12-24"),
            t(TxType.EXPENSE, 2_800, "transport", "card", "버스", "2026-12-26"),
            t(TxType.EXPENSE, 10_500, "food", "card", "마트", "2026-12-28"),
            t(TxType.EXPENSE, 9_000, "food", "card", "점심", "2026-12-29"),
        )
        for (x in list) s.addTransaction(x)
        // 반복 내역(월세) — 자동 등록이 12/2 내역을 만들어 준다.
        s.upsertRecurring(
            Recurring(
                id = "rc_rent", type = TxType.EXPENSE, amount = 850_000, categoryId = "housing",
                method = "account", memo = "월세", dayOfMonth = 2, startDate = "2026-12-02", active = true,
            )
        )
        s.applyRecurring(LocalDate.of(2026, 12, 29))
        s.setMonthlyBudget(2_000_000L)
    }

    @Test
    fun renderCoreScreens() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val act = controller.get()
        seed(act)
        act.viewYear = 2026
        act.viewMonth = 12
        act.selectedDate = LocalDate.of(2026, 12, 29)

        // 01 달력 — 월 요약 + 예산 진행 바 + 달력 격자 + 오늘 내역
        act.selectTab(MainActivity.TAB_CALENDAR)
        idle()
        val calendar = captureBase(act)
        save(calendar, "01_calendar.png")
        assertTrue(find(act.window.decorView, "cal_day_2026-12-24") != null)

        // 02 빠른 입력 — 금액 키패드 · 카테고리 1탭 · 메모
        find(act.window.decorView, "tab_add")!!.performClick()
        idle()
        for (k in listOf("1", "2", "5", "0", "0")) {
            find(act.window.decorView, "key_$k")!!.performClick()
            idle(1)
        }
        find(act.window.decorView, "input_cat_food")!!.performClick()
        idle()
        act.inputMemo = "점심 식비"
        act.render()
        idle()
        val input = captureBase(act)
        save(input, "02_input.png")
        val amountText = (find(act.window.decorView, "input_amount") as TextView).text.toString()
        assertTrue("금액 표시: $amountText", amountText.contains("12,500"))

        // 03 통계 — 도넛 + 카테고리 목록 + 최근 6개월 막대 차트
        find(act.window.decorView, "tab_stats")!!.performClick()
        idle()
        val stats = captureBase(act)
        save(stats, "03_stats.png")
        assertTrue(find(act.window.decorView, "stats_donut") != null)
        assertTrue(find(act.window.decorView, "stats_bar_chart") != null)

        // 04 설정 — 예산·반복 내역·카테고리·데이터·표시·앱 정보 (광고 전용, 광고 제거 카드 없음)
        find(act.window.decorView, "tab_settings")!!.performClick()
        idle()
        layoutFull(act)
        val settings = captureBase(act)
        save(settings, "04_settings.png")
        assertTrue(find(act.window.decorView, "row_budget") != null)
        assertTrue(find(act.window.decorView, "remove_ads_card") == null)
        assertEquals(View.GONE, act.bannerSlot.visibility)
        act.finish()
    }

    /** v1.0.2 — 입력 화면의 카테고리 추가·편집 진입점, 지출/수입 항목 관리, 이름 변경·추가 화면. */
    @Test
    fun renderCategoryEditScreens() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val act = controller.get()
        seed(act)
        act.viewYear = 2026
        act.viewMonth = 12
        act.selectedDate = LocalDate.of(2026, 12, 29)
        // 이름을 바꾼 지출·수입 항목과 사용자가 새로 추가한 수입 항목
        act.store.renameCategory("food", "밥값")
        act.store.renameCategory("salary", "월급")
        act.store.renameCategory("transport", "출퇴근")
        act.store.addCategory("로또당첨", TxType.INCOME, 5)
        act.store.setCategoryColor("leisure", 6)

        // 05 입력 — 카테고리 머리줄의 편집 · + 추가 와 바뀐 이름의 칩
        act.selectTab(MainActivity.TAB_ADD)
        idle()
        for (k in listOf("1", "2", "5", "0", "0")) {
            find(act.window.decorView, "key_$k")!!.performClick()
            idle(1)
        }
        find(act.window.decorView, "input_cat_food")!!.performClick()
        idle()
        act.inputMemo = "점심 식비"
        act.render()
        idle()
        val inputCats = captureBase(act)
        save(inputCats, "05_input_categories.png")
        val foodChip = find(act.window.decorView, "input_cat_food") as TextView
        assertTrue("바뀐 이름 칩: ${foodChip.text}", foodChip.text.toString() == "밥값")
        assertTrue(find(act.window.decorView, "input_category_add") != null)
        assertTrue(find(act.window.decorView, "input_category_manage") != null)

        // 06 설정 > 카테고리 목록 — 지출/수입 항목 관리
        find(act.window.decorView, "tab_settings")!!.performClick()
        idle()
        find(act.window.decorView, "row_categories")!!.performClick()
        idle()
        layoutFull(act)
        val list = captureBase(act)
        save(list, "06_categories_list.png")
        val salaryName = find(act.window.decorView, "category_name_salary") as TextView
        val foodName = find(act.window.decorView, "category_name_food") as TextView
        assertTrue(salaryName.text.toString() == "월급")
        assertTrue(foodName.text.toString() == "밥값")
        // v1.0.4 — 기본 카테고리 행에도 이름 수정·삭제 버튼이 보인다.
        assertTrue(find(act.window.decorView, "category_edit_food") != null)
        assertTrue(find(act.window.decorView, "category_delete_food") != null)
        assertTrue(find(act.window.decorView, "category_edit_salary") != null)
        assertTrue(find(act.window.decorView, "category_delete_salary") != null)

        // 07 항목 이름 변경 — 수입 '월급' 편집 화면
        find(act.window.decorView, "category_row_salary")!!.performClick()
        idle()
        layoutFull(act)
        val edit = captureBase(act)
        save(edit, "07_category_edit.png")
        assertTrue((find(act.window.decorView, "cat_name") as EditText).text.toString() == "월급")
        assertTrue(find(act.window.decorView, "cat_delete") != null)
        assertTrue(find(act.window.decorView, "cat_delete_note") != null)

        // 08 항목 추가 — 입력 화면의 + 추가 로 연 수입 카테고리 추가 화면
        find(act.window.decorView, "sub_back")!!.performClick()
        idle()
        find(act.window.decorView, "sub_back")!!.performClick()
        idle()
        find(act.window.decorView, "tab_add")!!.performClick()
        idle()
        find(act.window.decorView, "input_type_income")!!.performClick()
        idle()
        find(act.window.decorView, "input_category_add")!!.performClick()
        idle()
        act.catFormName = "이자수입"
        act.catFormColor = 3
        act.render()
        idle()
        layoutFull(act)
        val add = captureBase(act)
        save(add, "08_category_add.png")
        assertTrue((find(act.window.decorView, "cat_name") as EditText).text.toString() == "이자수입")
        assertTrue(find(act.window.decorView, "cat_save") != null)
        act.finish()
    }

    /** v1.0.3 — 달력 날짜 숫자 가운데 정렬: 오늘(1일) 선택 상태 + 수입·지출 내역이 있는 달력. */
    @Test
    fun renderCalendarAlignmentScreens() {
        val today = LocalDate.now()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val act = controller.get()
        act.viewYear = today.year
        act.viewMonth = today.monthValue
        act.selectedDate = today
        act.selectTab(MainActivity.TAB_CALENDAR)
        idle()
        val selected = captureBase(act)
        save(selected, "09_calendar_today_selected.png")
        assertTrue(find(act.window.decorView, "cal_day_$today") != null)

        val y = today.year
        val m = today.monthValue
        fun d(day: Int) = LocalDate.of(y, m, day).toString()
        val s = act.store
        s.addTransaction(t(TxType.EXPENSE, 12_500, "food", "card", "점심 식비", d(1)))
        s.addTransaction(t(TxType.EXPENSE, 54_000, "shopping", "card", "겨울 옷", d(3)))
        s.addTransaction(t(TxType.EXPENSE, 1_550, "transport", "card", "지하철", d(5)))
        s.addTransaction(t(TxType.INCOME, 3_250_000, "salary", "account", "월급", d(7)))
        s.addTransaction(t(TxType.EXPENSE, 8_900, "food", "cash", "카페", d(11)))
        s.addTransaction(t(TxType.EXPENSE, 120_000, "education", "account", "온라인 강의", d(15)))
        s.addTransaction(t(TxType.EXPENSE, 32_000, "food", "card", "외식", d(20)))
        s.addTransaction(t(TxType.INCOME, 50_000, "side", "account", "중고 판매", d(20)))
        s.addTransaction(t(TxType.EXPENSE, 25_000, "health", "card", "약국", d(24)))
        s.addTransaction(t(TxType.EXPENSE, 2_800, "transport", "card", "버스", d(28)))
        s.setMonthlyBudget(3_000_000L)
        act.selectedDate = today
        act.render()
        idle()
        val filled = captureBase(act)
        save(filled, "10_calendar_with_amounts.png")
        assertTrue(textOf(act, "cal_day_amt_${d(7)}").isNotEmpty())
        assertTrue(textOf(act, "cal_day_amt_${d(20)}").contains("3.2만"))
        act.finish()
    }

    /** v1.0.3 — 입력 탭의 영수증 스캔 버튼 + OCR 결과가 자동 입력된 확인 화면. */
    @Test
    fun renderReceiptScanScreens() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val act = controller.get()
        act.selectTab(MainActivity.TAB_ADD)
        idle()
        val scan = captureBase(act)
        save(scan, "11_receipt_scan_input.png")
        assertTrue(find(act.window.decorView, "receipt_camera") != null)
        assertTrue(find(act.window.decorView, "receipt_gallery") != null)

        val lines = listOf(
            "신한카드",
            "신용승인 매출전표 (고객용)",
            "가맹점명 : 스타벅스 강남대로점",
            "카드번호 : 5310-****-****-1234",
            "승인번호 : 12345678",
            "거래일시 : 2027-01-01 09:15:32",
            "공급가액 9,091원",
            "부가세 909원",
            "합계 10,000원",
        )
        val ok = act.applyReceiptOcr(lines)
        idle()
        assertTrue(ok)
        val result = captureBase(act)
        save(result, "12_receipt_result.png")
        assertEquals("10,000원", textOf(act, "input_amount"))
        assertTrue(find(act.window.decorView, "receipt_notice") != null)
        act.finish()
    }

    /** v1.0.3 — 여러 장 영수증 일괄 검토·수정 화면. */
    @Test
    fun renderReceiptBatchReviewScreen() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val act = controller.get()
        val thumbs = (1..3).map { i -> makeFakeReceiptThumb("thumb_$i.jpg", i) }
        val linesList = listOf(
            listOf(
                "신한카드", "가맹점명 : 스타벅스 강남대로점", "거래일시 : 2027-01-01 09:15:32",
                "공급가액 9,091원", "부가세 909원", "합계 10,000원",
            ),
            listOf("롯데카드", "가맹점명 : GS칼텍스 강남주유소", "거래일자 2027-01-02", "결제금액 45,000원"),
            emptyList(),
        )
        act.startReceiptBatch(linesList, thumbs)
        idle()
        val shot = captureBase(act)
        save(shot, "13_receipt_batch_review.png")
        assertEquals(3, act.receiptDrafts.size)
        assertTrue(find(act.window.decorView, "batch_register") != null)

        // 인식 실패 항목을 사용자가 직접 수정해 채운 뒤의 화면
        act.replaceReceiptDraft(
            act.receiptDrafts[2].copy(
                amount = 7_500L, merchant = "동네 약국", categoryId = "health",
                date = LocalDate.of(2027, 1, 3), failed = false, checked = true,
            )
        )
        act.render()
        idle()
        val edited = captureBase(act)
        save(edited, "14_receipt_batch_review_edited.png")
        assertEquals("합계 62,500원", textOf(act, "batch_total"))
        act.finish()
    }

    /** v1.0.4 — ① 설정 탭 맨 위(앱 공유·개발자의 다른 앱 보기 카드, 규칙 14·16) ② 기본 카테고리 수정·삭제 버튼이 보이는 관리 화면. */
    @Test
    fun renderV104SettingsTopAndCategoryDeleteScreens() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val act = controller.get()
        seed(act)
        act.selectTab(MainActivity.TAB_SETTINGS)
        idle()
        layoutFull(act)
        val settingsTop = captureBase(act)
        save(settingsTop, "15_settings_top_v104.png")
        assertTrue(find(act.window.decorView, "settings_share_more_card") != null)
        assertTrue(find(act.window.decorView, "btn_share_app") != null)
        assertTrue(find(act.window.decorView, "btn_dev_apps") != null)
        assertTrue(find(act.window.decorView, "header_info") == null)

        // 카테고리 관리 — 기본 카테고리 행마다 [수정] [삭제] 버튼이 보인다.
        find(act.window.decorView, "row_categories")!!.performClick()
        idle()
        layoutFull(act)
        val catList = captureBase(act)
        save(catList, "16_categories_default_edit_delete.png")
        assertTrue(find(act.window.decorView, "category_edit_food") != null)
        assertTrue(find(act.window.decorView, "category_delete_food") != null)

        // 기본 카테고리 편집 화면 — 삭제 버튼과 안내 문구.
        find(act.window.decorView, "category_row_food")!!.performClick()
        idle()
        layoutFull(act)
        val catEdit = captureBase(act)
        save(catEdit, "17_category_edit_default_delete.png")
        assertTrue(find(act.window.decorView, "cat_delete") != null)

        // 기본 카테고리 삭제 후 — 삭제한 카테고리가 목록에서 사라진 화면.
        act.store.deleteCategory("transport")
        act.openSub("categories")
        idle()
        layoutFull(act)
        val after = captureBase(act)
        save(after, "18_categories_after_delete.png")
        assertTrue(find(act.window.decorView, "category_row_transport") == null)
        act.finish()
    }

    /** 검토 화면 미리보기용 가짜 영수증 썸네일 JPEG 를 캐시 폴더에 만든다. */
    private fun makeFakeReceiptThumb(name: String, variant: Int): String {
        val dir = File(ctx.cacheDir, "receipt_thumbs").apply { mkdirs() }
        val file = File(dir, name)
        val bmp = Bitmap.createBitmap(240, 320, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(android.graphics.Color.WHITE)
        val paint = android.graphics.Paint().apply { color = android.graphics.Color.rgb(40, 44, 52) }
        paint.textSize = 16f
        c.drawText("RECEIPT " + variant, 18f, 36f, paint)
        paint.color = android.graphics.Color.rgb(150, 156, 166)
        for (i in 0 until 7) {
            val y = 64f + i * 28f
            c.drawRect(18f, y, 90f + ((i * 37 + variant * 23) % 110), y + 6f, paint)
        }
        paint.color = android.graphics.Color.rgb(49, 130, 246)
        c.drawRect(18f, 276f, 222f, 300f, paint)
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return file.absolutePath
    }
}
