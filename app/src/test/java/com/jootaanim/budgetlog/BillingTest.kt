package com.jootaanim.budgetlog

import android.content.Context
import android.content.res.Configuration
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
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
import org.robolectric.shadows.ShadowToast
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

/**
 * 인앱 결제(Billing 8.3.0) — 광고 제거(remove_ads, ₩2,900) 검증.
 * - AdFreeStore 캐시(SharedPreferences) 왕복
 * - BillingManager 상태 전이·실시간 가격·자동 복원·환불 시 광고 재표시
 * - Play 미연결(Robolectric) 환경에서 크래시 0건
 * - 설정 탭 '광고 제거' 카드·구매 즉시 배너 숨김·재로드 차단·`광고 제거 완료 ✓` 배지·재시작 유지
 * - 10개 언어 결제 문자열·금지 브랜드명 0건·Billing 8.3.0 API·DEX("8.3.0" 확인 / "7.1.1" 0건)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BillingTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val billingStrings = listOf(
        R.string.remove_ads_title, R.string.remove_ads_sub, R.string.remove_ads_button,
        R.string.remove_ads_done_badge, R.string.remove_ads_done_sub, R.string.remove_ads_restore,
        R.string.remove_ads_play_note, R.string.remove_ads_status_connecting,
        R.string.remove_ads_status_connected, R.string.remove_ads_status_unavailable,
        R.string.remove_ads_status_product_unavailable, R.string.remove_ads_status_purchasing,
        R.string.remove_ads_status_pending, R.string.remove_ads_status_purchased,
        R.string.remove_ads_status_restored, R.string.remove_ads_status_restore_empty,
        R.string.remove_ads_status_canceled, R.string.remove_ads_status_failed,
        R.string.remove_ads_status_already_owned,
    )
    private val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
    private val banned = listOf("토스", "toss", "피클", "pickle")

    @Before
    fun setUp() {
        BillingManager.latestForTest?.destroy()
        BillingManager.latestForTest = null
        clearPrefs()
    }

    @After
    fun tearDown() {
        BillingManager.latestForTest?.destroy()
        BillingManager.latestForTest = null
        clearPrefs()
        try {
            org.robolectric.shadows.ShadowDialog.getLatestDialog()?.dismiss()
        } catch (_: Throwable) {
        }
    }

    private fun clearPrefs() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun ok(): BillingResult =
        BillingResult.newBuilder().setResponseCode(BillingClient.BillingResponseCode.OK).build()

    private fun code(c: Int): BillingResult =
        BillingResult.newBuilder().setResponseCode(c).build()

    private fun purchase(
        productId: String = AdFreeStore.PRODUCT_ID,
        token: String = "tok-remove-ads-1",
        state: Int = 0,
        acknowledged: Boolean = false,
    ): Purchase {
        val json = buildString {
            append("{")
            append("\"orderId\":\"GPA.0000-0000-0000-00000\",")
            append("\"packageName\":\"com.jootaanim.budgetlog\",")
            append("\"productId\":\"").append(productId).append("\",")
            append("\"purchaseTime\":1767000000000,")
            append("\"purchaseState\":").append(state).append(",")
            append("\"purchaseToken\":\"").append(token).append("\",")
            append("\"acknowledged\":").append(acknowledged).append(",")
            append("\"quantity\":1")
            append("}")
        }
        return Purchase(json, "test-signature")
    }

    private fun projectRoot(): File {
        val cwd = File("").absoluteFile
        return if (File(cwd, "app/src/main").isDirectory) cwd else cwd.parentFile
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun findTag(root: View, tag: String): View? = findTagIn(root, tag)

    private fun requireTag(act: MainActivity, tag: String): View =
        findTag(act.window.decorView, tag) ?: error("뷰를 찾을 수 없음: $tag")

    private fun textOf(act: MainActivity, tag: String): String =
        (requireTag(act, tag) as TextView).text.toString()

    private fun launchMain(): MainActivity {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        return controller.get()
    }

    private fun layoutActivity(act: MainActivity) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 1080, 1920)
        idle(2)
    }

    private fun clickTag(root: View, tag: String) {
        val v = findTag(root, tag) ?: error("클릭할 뷰를 찾을 수 없음: $tag")
        v.performClick()
        idle()
    }

    private fun newManager(states: MutableList<BillingManager.State> = mutableListOf()): BillingManager =
        BillingManager(ctx, object : BillingManager.Listener {
            override fun onBillingStateChanged(state: BillingManager.State) {
                states.add(state)
            }
        })

    // ───────────── AdFreeStore · BillingManager 단위 ─────────────

    @Test
    fun productId_andDefaultPrice_matchPlayConsoleItem() {
        assertEquals("remove_ads", AdFreeStore.PRODUCT_ID)
        assertEquals("₩2,900", AdFreeStore.DEFAULT_PRICE)
    }

    @Test
    fun adFreeStore_roundTrip_persistsPurchaseToken_andNewManagerReadsCache() {
        assertFalse(AdFreeStore.isAdFree(ctx))
        assertNull(AdFreeStore.purchaseToken(ctx))

        AdFreeStore.setAdFree(ctx, true, "tok-persist-1")
        assertTrue(AdFreeStore.isAdFree(ctx))
        assertEquals("tok-persist-1", AdFreeStore.purchaseToken(ctx))

        val fresh = newManager()
        assertTrue("캐시된 광고 제거 상태로 시작", fresh.state.adFree)
        assertEquals(AdFreeStore.DEFAULT_PRICE, fresh.state.priceText)
        fresh.destroy()

        AdFreeStore.setAdFree(ctx, false)
        assertFalse(AdFreeStore.isAdFree(ctx))
        assertNull("환불·취소 시 구매 토큰 제거", AdFreeStore.purchaseToken(ctx))
    }

    @Test
    fun manager_robolectricEnv_startDoesNotCrash_andReportsUnavailable() {
        val states = ArrayList<BillingManager.State>()
        val m = newManager(states)
        assertEquals(BillingManager.Status.IDLE, m.state.status)
        assertEquals("₩2,900", m.state.priceText)

        m.start()
        assertEquals(BillingManager.Status.UNAVAILABLE, m.state.status)
        assertFalse(m.state.connected)
        assertFalse(m.state.adFree)
        assertTrue(states.isNotEmpty())

        m.onResume()
        m.restore()
        assertEquals(BillingManager.Status.UNAVAILABLE, m.state.status)
        m.destroy()
    }

    @Test
    fun manager_restore_usesCachedPurchase_whenPlayUnavailable() {
        AdFreeStore.setAdFree(ctx, true, "tok-cached")
        val m = newManager()
        assertTrue(m.state.adFree)
        m.start()
        m.restore()
        assertEquals(BillingManager.Status.RESTORED, m.state.status)
        assertTrue(m.state.adFree)
        m.destroy()
    }

    @Test
    fun manager_simulatedPurchase_setsAdFree_andCachesToken() {
        val states = ArrayList<BillingManager.State>()
        val m = newManager(states)
        m.start()
        m.simulatePurchasesUpdatedForTest(ok(), listOf(purchase(token = "tok-purchased")))
        assertEquals(BillingManager.Status.PURCHASED, m.state.status)
        assertTrue(m.state.adFree)
        assertTrue(AdFreeStore.isAdFree(ctx))
        assertEquals("tok-purchased", AdFreeStore.purchaseToken(ctx))
        assertTrue(states.any { it.status == BillingManager.Status.PURCHASED && it.adFree })
        m.destroy()
    }

    @Test
    fun manager_simulatedPending_doesNotRemoveAds() {
        val m = newManager()
        m.start()
        m.simulatePurchasesUpdatedForTest(ok(), listOf(purchase(state = 4, token = "tok-pending")))
        assertEquals(BillingManager.Status.PENDING, m.state.status)
        assertFalse(m.state.adFree)
        assertFalse(AdFreeStore.isAdFree(ctx))
        m.destroy()
    }

    @Test
    fun manager_canceledAndFailed_keepAds() {
        val m = newManager()
        m.start()
        m.simulatePurchasesUpdatedForTest(
            code(BillingClient.BillingResponseCode.USER_CANCELED), emptyList()
        )
        assertEquals(BillingManager.Status.CANCELED, m.state.status)
        assertFalse(m.state.adFree)
        m.simulatePurchasesUpdatedForTest(
            code(BillingClient.BillingResponseCode.BILLING_UNAVAILABLE), emptyList()
        )
        assertEquals(BillingManager.Status.FAILED, m.state.status)
        assertFalse(m.state.adFree)
        m.destroy()
    }

    @Test
    fun manager_queryPurchase_restoreAndRefundReenableAds() {
        val m = newManager()
        m.start()
        // 구매 내역이 있으면 복원
        m.simulatePurchaseQueryForTest(ok(), listOf(purchase(token = "tok-q")), manual = true)
        assertEquals(BillingManager.Status.RESTORED, m.state.status)
        assertTrue(m.state.adFree)
        assertTrue(AdFreeStore.isAdFree(ctx))

        // 환불·취소로 구매 내역이 사라지면 광고를 다시 보여 준다
        m.simulatePurchaseQueryForTest(ok(), emptyList(), manual = false)
        assertFalse(m.state.adFree)
        assertFalse(AdFreeStore.isAdFree(ctx))

        // 수동 복원인데 내역이 없으면 안내 상태
        m.simulatePurchaseQueryForTest(ok(), emptyList(), manual = true)
        assertEquals(BillingManager.Status.RESTORE_EMPTY, m.state.status)

        // 조회 실패(오프라인)는 캐시 유지
        AdFreeStore.setAdFree(ctx, true, "tok-keep")
        m.simulatePurchaseQueryForTest(
            code(BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE), emptyList(), manual = true
        )
        assertEquals(BillingManager.Status.UNAVAILABLE, m.state.status)
        assertTrue(AdFreeStore.isAdFree(ctx))
        m.destroy()
    }

    @Test
    fun manager_simulatePriceConnected_alreadyOwned() {
        val m = newManager()
        m.start()
        m.simulateConnectedForTest("₩3,000")
        assertTrue(m.state.connected)
        assertTrue(m.state.productReady)
        assertEquals("₩3,000", m.state.priceText)
        m.simulatePurchasesUpdatedForTest(
            code(BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED), emptyList()
        )
        assertEquals(BillingManager.Status.ALREADY_OWNED, m.state.status)
        assertNotNull(BillingManager.latestForTest)
        m.destroy()
        assertNull(BillingManager.latestForTest)
    }

    // ───────────── Billing 8.3.0 · 버전 검증 ─────────────

    @Test
    fun billingLibrary_is8_3_0_andExposes8xApi() {
        assertEquals("8.3.0", com.android.billingclient.BuildConfig.VERSION_NAME)
        val queryResult = Class.forName("com.android.billingclient.api.QueryProductDetailsResult")
        assertNotNull(queryResult.getMethod("getProductDetailsList"))
        val details = Class.forName("com.android.billingclient.api.ProductDetails")
        assertNotNull(details.getMethod("getOneTimePurchaseOfferDetailsList"))
        val offer = Class.forName("com.android.billingclient.api.ProductDetails\$OneTimePurchaseOfferDetails")
        assertNotNull(offer.getMethod("getOfferToken"))
        assertNotNull(offer.getMethod("getFormattedPrice"))
        val builder = Class.forName("com.android.billingclient.api.BillingClient\$Builder")
        assertNotNull(builder.getMethod("enableAutoServiceReconnection"))
        assertNotNull(Class.forName("com.android.billingclient.api.PendingPurchasesParams"))

        val manager = File(projectRoot(), "app/src/main/java/com/jootaanim/budgetlog/BillingManager.kt")
            .readText(Charsets.UTF_8)
        assertTrue(manager.contains("oneTimePurchaseOfferDetailsList"))
        assertTrue(manager.contains("enableAutoServiceReconnection()"))
        assertTrue(manager.contains("setOfferToken("))
        assertTrue(manager.contains("PendingPurchasesParams"))

        val gradle = File(projectRoot(), "app/build.gradle.kts").readText(Charsets.UTF_8)
        assertTrue(gradle.contains("com.android.billingclient:billing-ktx:8.3.0"))
        assertFalse("7.1.1 흔적 없음", gradle.contains("billing-ktx:7.1.1"))

        // 버전: v1.0.0 (versionCode 1)
        assertEquals("1.0.0", BuildConfig.VERSION_NAME)
        assertEquals(1, BuildConfig.VERSION_CODE)
    }

    /** DEX 문자열 검사 — 빌드된 APK/AAB/DEX 가 있으면 그 안에 "8.3.0"이 있고 "7.1.1"이 0건인지 확인한다. */
    @Test
    fun dexContainsBilling8_3_0_andNo7_1_1() {
        val root = projectRoot()
        val dexBlobs = ArrayList<Pair<String, ByteArray>>()

        fun scanFile(f: File) {
            if (!f.isFile || f.length() < 1000) return
            val lower = f.name.lowercase()
            try {
                if (lower.endsWith(".apk") || lower.endsWith(".aab") || lower.endsWith(".zip")) {
                    ZipFile(f).use { zip ->
                        val entries = zip.entries()
                        while (entries.hasMoreElements()) {
                            val e = entries.nextElement()
                            if (e.name.endsWith(".dex")) {
                                zip.getInputStream(e).use { ins ->
                                    val out = ByteArrayOutputStream()
                                    ins.copyTo(out)
                                    dexBlobs.add("${f.name}/${e.name}" to out.toByteArray())
                                }
                            }
                        }
                    }
                } else if (lower.endsWith(".dex")) {
                    dexBlobs.add(f.name to f.readBytes())
                }
            } catch (_: Throwable) {
                // 깨진 중간 산출물은 건너뛴다
            }
        }

        File(root, "app/build").walkTopDown().forEach { f ->
            if (!f.isFile) return@forEach
            val n = f.name.lowercase()
            val len = f.length()
            if (n.endsWith(".apk") || n.endsWith(".aab")) {
                scanFile(f)
            } else if (n.endsWith(".dex") && len > 200_000) {
                scanFile(f)
            }
        }
        val downloads = File("/workspace/downloads")
        if (downloads.isDirectory) {
            downloads.listFiles()
                ?.filter { it.name.startsWith("simple-budget-v1.0.0") && (it.name.endsWith(".apk") || it.name.endsWith(".aab")) }
                ?.forEach { scanFile(it) }
        }

        println("DEX_SCAN blobs=${dexBlobs.size} " + dexBlobs.joinToString { it.first })
        if (dexBlobs.isEmpty()) {
            assertEquals("8.3.0", com.android.billingclient.BuildConfig.VERSION_NAME)
            return
        }
        assertTrue("DEX 안에 Billing 8.3.0 문자열이 있다 (${dexBlobs.size} dex)", dexBlobs.any { (_, b) ->
            String(b, Charsets.ISO_8859_1).contains("8.3.0")
        })
        assertTrue("DEX 안에 billing@@8.3.0 마커가 있다", dexBlobs.any { (_, b) ->
            String(b, Charsets.ISO_8859_1).contains("billing@@8.3.0")
        })
        val hits711 = dexBlobs.filter { (_, b) ->
            val t = String(b, Charsets.ISO_8859_1)
            t.contains("7.1.1") || t.contains("billing@@7.1.1")
        }.map { it.first }
        assertTrue("DEX 안에 7.1.1 이 0건: $hits711", hits711.isEmpty())
    }

    // ───────────── 설정 탭 '광고 제거' 카드 ─────────────

    @Test
    fun settings_removeAdsCard_showsDefaultPriceRestoreAndFallback_noCrash() {
        val act = launchMain()
        assertTrue("스토어 빌드는 결제 사용", act.resources.getBoolean(R.bool.billing_enabled))
        // 달력 탭에는 결제 카드가 없다
        assertNull(findTag(act.window.decorView, "remove_ads_card"))

        clickTag(act.window.decorView, "tab_settings")
        val card = requireTag(act, "remove_ads_card")
        assertEquals(View.VISIBLE, card.visibility)
        assertEquals("광고 제거 · ₩2,900", textOf(act, "remove_ads_price_btn"))
        assertNotNull(requireTag(act, "remove_ads_restore_btn"))
        assertEquals(View.GONE, requireTag(act, "remove_ads_badge").visibility)
        assertTrue(textOf(act, "remove_ads_sub").contains("배너"))
        assertTrue(textOf(act, "remove_ads_play_note").contains("Google Play"))
        // Robolectric 에서는 Play 미연결 → '연결할 수 없어요' 안내 (크래시 없음)
        assertEquals(View.VISIBLE, requireTag(act, "remove_ads_status").visibility)
        assertTrue(textOf(act, "remove_ads_status").contains("연결"))

        // 복원 버튼도 크래시 없이 상태만 남긴다
        clickTag(act.window.decorView, "remove_ads_restore_btn")
        assertTrue(textOf(act, "remove_ads_status").isNotEmpty())
    }

    @Test
    fun settings_connectedPrice_showsLivePrice() {
        val act = launchMain()
        clickTag(act.window.decorView, "tab_settings")
        act.billing.simulateConnectedForTest("₩2,900")
        idle()
        assertEquals("광고 제거 · ₩2,900", textOf(act, "remove_ads_price_btn"))
        assertEquals("Play 결제 연결됨", textOf(act, "remove_ads_status"))
    }

    @Test
    fun purchase_hidesBannerImmediately_showsBadge_andPersistsAfterRestart() {
        val act = launchMain()
        layoutActivity(act)
        act.showMockBanner(60)
        idle()
        assertEquals(View.VISIBLE, act.bannerSlot.visibility)

        clickTag(act.window.decorView, "tab_settings")
        layoutActivity(act)
        act.billing.simulateConnectedForTest("₩2,900")
        idle()
        // 구매 완료
        act.billing.simulatePurchasesUpdatedForTest(ok(), listOf(purchase(token = "tok-ui")))
        idle()
        assertTrue(act.adsRemoved)
        assertEquals("광고를 제거했어요. 감사합니다!", ShadowToast.getTextOfLatestToast())
        assertEquals(View.GONE, act.bannerSlot.visibility)
        assertEquals(View.VISIBLE, requireTag(act, "remove_ads_badge").visibility)
        assertEquals("광고 제거 완료 ✓", textOf(act, "remove_ads_badge"))
        assertEquals(View.GONE, requireTag(act, "remove_ads_price_btn").visibility)
        assertTrue(textOf(act, "remove_ads_sub").contains("광고 없이"))

        // 광고 제거 상태에서는 배너를 다시 띄우지 않는다(재로드 차단)
        act.showMockBanner(60)
        assertEquals(View.GONE, act.bannerSlot.visibility)
        act.handleBannerLoaded()
        idle()
        assertEquals(View.GONE, act.bannerSlot.visibility)

        // 재시작해도 캐시 덕분에 광고 제거 상태가 유지된다
        val again = launchMain()
        assertTrue(again.adsRemoved)
        assertEquals(View.GONE, again.bannerSlot.visibility)
        clickTag(again.window.decorView, "tab_settings")
        assertEquals(View.VISIBLE, requireTag(again, "remove_ads_badge").visibility)
        assertTrue(AdFreeStore.isAdFree(ctx))
    }

    @Test
    fun refund_reEnablesAdsAfterSync() {
        AdFreeStore.setAdFree(ctx, true, "tok-refund")
        val act = launchMain()
        assertTrue(act.adsRemoved)
        act.billing.simulatePurchaseQueryForTest(ok(), emptyList(), manual = false)
        idle()
        assertFalse(act.adsRemoved)
        // 광고가 다시 보이도록 배너 슬롯이 다시 열린다(테스트 환경이라 광고 로드는 생략)
        act.showMockBanner(50)
        assertEquals(View.VISIBLE, act.bannerSlot.visibility)

        clickTag(act.window.decorView, "tab_settings")
        assertEquals(View.GONE, requireTag(act, "remove_ads_badge").visibility)
        assertEquals(View.VISIBLE, requireTag(act, "remove_ads_price_btn").visibility)
    }

    // ───────────── 결제 문자열 10개 언어 · 금지 브랜드명 0건 ─────────────

    @Test
    fun billingStrings_areLocalizedInAllTenLocales_andNoBannedBrand() {
        val base = ctx
        val ko = localized("ko")
        for (tag in locales) {
            val c = localized(tag)
            for (id in billingStrings) {
                val v = c.getString(id)
                assertTrue("$tag non-blank $id", v.isNotBlank())
                assertFalse("$tag banned in $id", banned.any { v.contains(it, ignoreCase = true) })
            }
            if (tag != "ko") {
                assertFalse("$tag remove_ads_button translated", c.getString(R.string.remove_ads_button) == ko.getString(R.string.remove_ads_button))
            }
        }
        assertEquals("₩2,900", base.getString(R.string.remove_ads_button, "₩2,900").substringAfter("· "))
    }

    private fun localized(tag: String): Context {
        val base = ctx
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(config)
    }
}
