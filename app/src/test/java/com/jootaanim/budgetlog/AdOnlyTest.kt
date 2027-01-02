package com.jootaanim.budgetlog

import android.content.Context
import android.content.res.Configuration
import android.os.Looper
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

/**
 * 광고 전용 빌드(v1.0.4, versionCode 5) 검증 — 인앱 결제 흔적 0건 · AdMob 실제 ID 유지 · 10개 언어 · 배너 비겹침.
 * - BillingClient / BillingManager / AdFreeStore 클래스와 빌드 의존성 없음
 * - remove_ads 문자열·billing_enabled 리소스·광고 제거 UI 0건
 * - 실제 AdMob 앱/배너 ID 유지(릴리스 소스·리소스)
 * - 배너 슬롯 로드/비겹침 3단 레이아웃 정상 동작
 * - 릴리스 APK/AAB가 있으면 DEX·리소스에 billingclient·BILLING·remove_ads 0건 + AdMob ID 존재 검증
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdOnlyTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
    private val banned = listOf("토스", "toss", "피클", "pickle")
    private val removeAdsUiTexts = listOf(
        "광고 제거", "Remove ads", "広告を削除", "移除廣告", "Quitar anuncios",
        "Remover anúncios", "Werbung entfernen", "Supprimer les publicités",
        "Hapus iklan", "Xóa quảng cáo", "remove_ads", "₩2,900", "Restore purchase", "구매 복원",
    )

    @Before
    fun setUp() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun localized(tag: String): Context {
        val base = ctx
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(config)
    }

    private fun projectRoot(): File {
        val cwd = File("").absoluteFile
        return if (File(cwd, "app/src/main").isDirectory) cwd else cwd.parentFile
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun findTag(root: View, tag: String): View? = findTagIn(root, tag)

    private fun layoutFull(act: MainActivity) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 1080, 1920)
        idle(2)
    }

    private fun launchMain(): MainActivity {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        return controller.get()
    }

    // ───────────── 버전 · 인앱 결제 흔적 0건 ─────────────

    @Test
    fun version_is1_0_4_code5_andGradleHasNoBillingDependency() {
        assertEquals("1.0.4", BuildConfig.VERSION_NAME)
        assertEquals(5, BuildConfig.VERSION_CODE)

        val gradle = File(projectRoot(), "app/build.gradle.kts").readText(Charsets.UTF_8)
        assertFalse("build.gradle 에 billingclient 없음", gradle.contains("billingclient", ignoreCase = true))
        assertFalse("build.gradle 에 billing-ktx 없음", gradle.contains("billing-ktx", ignoreCase = true))
        assertTrue("AdMob 의존성 유지", gradle.contains("com.google.android.gms:play-services-ads:24.9.0"))
        assertTrue(
            "릴리스 AdMob 앱 ID 유지",
            gradle.contains("manifestPlaceholders[\"admobAppId\"] = \"ca-app-pub-4656291081553950~4496835398\""),
        )
    }

    @Test
    fun billingClasses_areNotOnClasspath() {
        for (name in listOf(
            "com.android.billingclient.api.BillingClient",
            "com.android.billingclient.api.BillingFlowParams",
            "com.android.billingclient.api.Purchase",
            "com.jootaanim.budgetlog.BillingManager",
            "com.jootaanim.budgetlog.AdFreeStore",
        )) {
            var found = false
            try {
                Class.forName(name)
                found = true
            } catch (_: ClassNotFoundException) {
            }
            assertFalse("클래스패스에 없어야 함: $name", found)
        }
        val root = projectRoot()
        assertFalse(File(root, "app/src/main/java/com/jootaanim/budgetlog/BillingManager.kt").exists())
        assertFalse(File(root, "app/src/main/java/com/jootaanim/budgetlog/AdFreeStore.kt").exists())
        assertFalse(File(root, "app/src/main/res/values/bools.xml").exists())
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertFalse("매니페스트에 BILLING 권한 없음", manifest.contains("com.android.vending.BILLING"))
        assertTrue("AdMob APPLICATION_ID 메타데이터 유지", manifest.contains("com.google.android.gms.ads.APPLICATION_ID"))
    }

    @Test
    fun noRemoveAdsOrBillingResources_inAnyLocale() {
        val stringFields = R.string::class.java.declaredFields.map { it.name }
        val hits = stringFields.filter {
            val l = it.lowercase()
            l.contains("remove_ads") || l.contains("removeads") || l.contains("billing") ||
                l.contains("ad_free") || l.contains("adfree") || l.contains("ad_removed")
        }
        assertTrue("remove_ads·billing 문자열 리소스 0건: $hits", hits.isEmpty())

        val ids = R.string::class.java.declaredFields.map { it.getInt(null) as Int }
        for (tag in locales) {
            val c = localized(tag)
            assertEquals("app_version_label $tag", "v1.0.4", c.getString(R.string.app_version_label))
            for (id in ids) {
                val value = runCatching { c.getString(id) }.getOrNull() ?: continue
                assertFalse("$tag 금지 브랜드: $value", banned.any { value.contains(it, ignoreCase = true) })
                assertFalse("$tag 광고 제거 UI 문구 잔존: $value", removeAdsUiTexts.any { value.contains(it, ignoreCase = true) })
            }
        }
    }

    @Test
    fun admobRealIds_areIntact_inReleaseSources() {
        // 단위 테스트는 debug 변형으로 실행되므로 테스트 배너 ID가 잡힐 수 있다. 실제 릴리스 ID는 아래 소스 검사로 단언한다.
        val banner = ctx.getString(R.string.admob_banner_unit_id)
        assertTrue(
            "배너 ID는 실제 릴리스 ID 또는 디버그 테스트 ID: $banner",
            banner == "ca-app-pub-4656291081553950/1749942078" ||
                banner == "ca-app-pub-3940256099942544/6300978111",
        )
        assertEquals("v1.0.4", ctx.getString(R.string.app_version_label))
        val root = projectRoot()
        val resBase = File(root, "app/src/main/res/values/strings.xml").readText(Charsets.UTF_8)
        assertTrue(resBase.contains("ca-app-pub-4656291081553950/1749942078"))
        // 디버그 빌드는 Google 공식 테스트 배너 ID 유지
        val resDebug = File(root, "app/src/debug/res/values/strings.xml").readText(Charsets.UTF_8)
        assertTrue(resDebug.contains("ca-app-pub-3940256099942544/6300978111"))
        // 릴리스 소스 어디에도 인앱 결제 흔적 0건 (테스트·README 등 제외한 앱 소스)
        val mainSrc = File(root, "app/src/main")
        val leaks = ArrayList<String>()
        mainSrc.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }.forEach { f ->
            val t = f.readText(Charsets.UTF_8)
            if (t.contains("billing", ignoreCase = true) || t.contains("remove_ads") || t.contains("removeAds")) {
                leaks.add(f.path)
            }
        }
        assertTrue("app/src/main 에 billing·remove_ads 흔적 0건: $leaks", leaks.isEmpty())
    }

    // ───────────── 설정 화면 · 배너 ─────────────

    @Test
    fun settings_hasNoRemoveAdsCard_andNormalRowsRemain() {
        val act = launchMain()
        val tab = findTag(act.window.decorView, "tab_settings")!!
        tab.performClick()
        idle()
        assertNull("광고 제거 카드 없음", findTag(act.window.decorView, "remove_ads_card"))
        assertNull("광고 제거 배지 없음", findTag(act.window.decorView, "remove_ads_badge"))
        assertNull("광고 제거 버튼 없음", findTag(act.window.decorView, "remove_ads_price_btn"))
        assertNotNull(findTag(act.window.decorView, "row_budget"))
        assertNotNull(findTag(act.window.decorView, "row_recurring"))
        assertNotNull(findTag(act.window.decorView, "row_categories"))
        assertNotNull(findTag(act.window.decorView, "row_export_csv"))
        assertNotNull(findTag(act.window.decorView, "row_language"))
        assertNotNull(findTag(act.window.decorView, "row_privacy"))
        assertNotNull(findTag(act.window.decorView, "notice_admob"))
    }

    @Test
    fun bannerSlot_showsOnLoad_andNeverCoversContent() {
        val act = launchMain()
        layoutFull(act)
        assertEquals(View.GONE, act.bannerSlot.visibility)
        val beforePageH = act.pageHost.height

        act.handleBannerLoaded()
        idle()
        assertEquals(View.VISIBLE, act.bannerSlot.visibility)

        act.showMockBanner(60)
        idle(2)
        layoutFull(act)
        assertTrue("배너 슬롯 높이", act.bannerSlot.height >= act.dp(60f))
        assertTrue("본문 높이 감소 ($beforePageH → ${act.pageHost.height})", act.pageHost.height <= beforePageH - act.dp(60f) + 2)
        assertTrue("본문이 배너를 가리지 않음", act.pageHost.bottom <= act.bannerSlot.top + 1)
        assertTrue("배너가 탭바를 가리지 않음", act.bannerSlot.bottom <= act.tabBar.top + 1)
        assertEquals(3, act.root.childCount)
        assertTrue((act.root.getChildAt(0).layoutParams as LinearLayout.LayoutParams).weight > 0f)
    }

    // ───────────── 릴리스 산출물 DEX·리소스 검증 ─────────────

    @Test
    fun releaseArtifacts_haveZeroBilling_andKeepAdMobIds() {
        val root = projectRoot()
        val artifacts = ArrayList<File>()
        for (dir in listOf(
            File(root, "app/build/outputs/apk/release"),
            File(root, "app/build/outputs/bundle/release"),
        )) {
            if (dir.isDirectory) dir.listFiles()?.filter { it.isFile && (it.extension == "apk" || it.extension == "aab") }?.forEach { artifacts.add(it) }
        }
        val downloads = File("/workspace/downloads")
        if (downloads.isDirectory) {
            downloads.listFiles()
                ?.filter {
                    it.isFile && it.name.startsWith("simple-budget-v1.0.4-adonly") &&
                        (it.name.endsWith(".apk") || it.name.endsWith(".aab")) && !it.name.contains("drive-verify")
                }
                ?.forEach { artifacts.add(it) }
        }

        val forbidden = listOf(
            "com.android.billingclient", "com.android.vending.BILLING", "billing@@",
            "remove_ads", "BillingManager", "AdFreeStore", "billing_prefs",
        )
        var blobs = 0
        val hits = ArrayList<String>()
        val missing = ArrayList<String>()
        val foundAds = ArrayList<String>()
        for (f in artifacts) {
            try {
                ZipFile(f).use { zip ->
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val e = entries.nextElement()
                        if (e.isDirectory) continue
                        val bytes = zip.getInputStream(e).use { ins ->
                            val out = ByteArrayOutputStream()
                            ins.copyTo(out)
                            out.toByteArray()
                        }
                        blobs++
                        val latin = String(bytes, Charsets.ISO_8859_1)
                        val utf16 = String(bytes, Charsets.UTF_16LE)
                        for (bad in forbidden) {
                            if (latin.contains(bad, ignoreCase = true) || utf16.contains(bad, ignoreCase = true)) {
                                hits.add("${f.name}/${e.name}: $bad")
                            }
                        }
                        if (latin.contains("ca-app-pub-4656291081553950/1749942078")) foundAds.add("banner:${f.name}")
                        if (latin.contains("ca-app-pub-4656291081553950~4496835398")) foundAds.add("app:${f.name}")
                        if (f.name.endsWith(".apk") && e.name == "AndroidManifest.xml") {
                            // 바이너리 매니페스트의 권한 문자열(UTF-16) 확인
                            if (utf16.contains("com.android.vending.BILLING")) hits.add("${f.name}: manifest BILLING")
                        }
                    }
                }
            } catch (_: Throwable) {
                // 깨진 중간 산출물은 건너뛴다
            }
        }
        println("ADONLY_SCAN artifacts=${artifacts.map { it.name }} blobs=$blobs hits=$hits ads=$foundAds")
        assertTrue("산출물에 인앱 결제 흔적 0건: $hits", hits.isEmpty())
        if (artifacts.isNotEmpty()) {
            assertTrue("산출물에 AdMob 배너 ID 존재", foundAds.any { it.startsWith("banner:") })
            assertTrue("릴리스 산출물에 AdMob 앱 ID 존재", foundAds.any { it.startsWith("app:") })
        } else {
            // CI 테스트 단계에서는 릴리스 산출물이 아직 없다 — 소스 기준 확인
            assertTrue(File(root, "app/build.gradle.kts").readText(Charsets.UTF_8).contains("4496835398"))
        }
    }
}
