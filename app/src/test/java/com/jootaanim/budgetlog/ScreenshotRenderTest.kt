package com.jootaanim.budgetlog

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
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
 * Robolectric API 35 · 360×640dp xxhdpi(1080×1920) 환경에서 핵심 화면 5장을 실제로 렌더해 PNG 로 저장한다.
 * 저장 위치: downloads/budget-store-v1.0.0/screenshots/ (광고 없음 — 테스트에서는 배너 슬롯 GONE)
 *  01_calendar.png · 02_input.png · 03_stats.png · 04_settings_remove_ads.png · 05_ad_removed.png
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
                File("/workspace/downloads/budget-store-v1.0.0/screenshots")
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
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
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

        // 04 설정 — 광고 제거 카드 (구매 전 · Play 연결 가격 ₩2,900)
        find(act.window.decorView, "tab_settings")!!.performClick()
        idle()
        layoutFull(act)
        act.billing.simulateConnectedForTest("₩2,900")
        idle()
        val settings = captureBase(act)
        save(settings, "04_settings_remove_ads.png")
        assertTrue(find(act.window.decorView, "remove_ads_card") != null)

        // 05 구매 완료 — '광고 제거 완료 ✓' 배지 + 가격 버튼 숨김 + 배너 슬롯 GONE
        val json = "{\"orderId\":\"GPA.0000-0000-0000-00000\",\"packageName\":\"com.jootaanim.budgetlog\"," +
            "\"productId\":\"remove_ads\",\"purchaseTime\":1767000000000,\"purchaseState\":0," +
            "\"purchaseToken\":\"tok-screenshot\",\"acknowledged\":false,\"quantity\":1}"
        val purchase = Purchase(json, "test-signature")
        val result = BillingResult.newBuilder().setResponseCode(BillingClient.BillingResponseCode.OK).build()
        act.billing.simulatePurchasesUpdatedForTest(result, listOf(purchase))
        idle()
        val removed = captureBase(act)
        save(removed, "05_ad_removed.png")
        assertEquals(View.GONE, act.bannerSlot.visibility)
        act.finish()
    }
}
