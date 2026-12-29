package com.jootaanim.budgetlog

import android.content.Context
import android.content.res.Configuration
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.Locale

/**
 * 10개 언어 리소스 · 앱 이름 · 브랜드 표기 0건 · locales_config 검증.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BrandingAndLocaleTest {

    private val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")

    // 브랜드·내부명 금지 목록(대소문자 무시)
    private val banned = listOf("토스", "toss", "피클", "pickle")

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle(rounds: Int = 2) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun localized(tag: String): Context {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(config)
    }

    private fun resDir(): File {
        val candidates = listOf(File("src/main/res"), File("app/src/main/res"))
        return candidates.firstOrNull { it.isDirectory } ?: error("res dir not found")
    }

    private fun sourceRoot(): File {
        val candidates = listOf(File("../.."), File("."))
        return candidates.firstOrNull { File(it, "app/src/main").isDirectory }
            ?: candidates.firstOrNull { File(it, "src/main").isDirectory }
            ?: File(".")
    }

    private fun collectTexts(v: View, out: MutableList<String>) {
        if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
        if (v is ViewGroup) for (i in 0 until v.childCount) collectTexts(v.getChildAt(i), out)
    }

    private fun containsBanned(text: String): Boolean = banned.any { text.contains(it, ignoreCase = true) }

    // ───────────── 브랜드 표기 0건 ─────────────

    @Test
    fun noBannedBranding_inAnyLocaleStringResource() {
        val stringFields = R.string::class.java.declaredFields.map { it.getInt(null) as Int }
        assertTrue("문자열 리소스가 충분히 많다", stringFields.size > 150)
        val hits = ArrayList<String>()
        for (tag in locales) {
            val c = localized(tag)
            for (id in stringFields) {
                val value = runCatching { c.getString(id) }.getOrNull() ?: continue
                if (containsBanned(value)) hits.add("$tag: $value")
            }
        }
        assertTrue("브랜드명 흔적: $hits", hits.isEmpty())
    }

    @Test
    fun noBannedBranding_inAppSourceDocsAndStoreTexts() {
        val hits = ArrayList<String>()
        val res = resDir()
        res.walkTopDown().filter { it.isFile && it.extension == "xml" }.forEach { f ->
            if (containsBanned(f.readText(Charsets.UTF_8))) hits.add(f.path)
        }
        val srcRoot = sourceRoot()
        val mainSrc = File(srcRoot, "app/src/main").takeIf { it.isDirectory } ?: File(srcRoot, "src/main")
        mainSrc.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }.forEach { f ->
            if (containsBanned(f.readText(Charsets.UTF_8))) hits.add(f.path)
        }
        val docsDir = File(srcRoot, "docs")
        if (docsDir.isDirectory) {
            docsDir.walkTopDown().filter { it.isFile && it.extension == "html" }.forEach { f ->
                if (containsBanned(f.readText(Charsets.UTF_8))) hits.add(f.path)
            }
        }
        val extras = listOf(
            File(srcRoot, "README.md"),
            File("/workspace/downloads/budget-store-v1.0.0/playstore_listings_10lang.json"),
            File("/workspace/downloads/budget-store-v1.0.0/playstore_listings_10lang.md"),
            File("/workspace/downloads/budget-store-v1.0.0/NOTES.md"),
        )
        for (f in extras) {
            if (f.isFile && containsBanned(f.readText(Charsets.UTF_8))) hits.add(f.path)
        }
        assertTrue("브랜드명 흔적: $hits", hits.isEmpty())
    }

    // ───────────── 10개 언어 ─────────────

    @Test
    fun allTenLocales_haveExactAppNameAndTranslatedUi() {
        val expectedNames = mapOf(
            "en" to "Simple Budget Book",
            "ko" to "초간단가계부",
            "ja" to "シンプル家計簿",
            "zh-TW" to "簡易記帳本",
            "es" to "Libro de Gastos Simple",
            "pt-BR" to "Caderno de Gastos Simples",
            "de" to "Einfaches Haushaltsbuch",
            "fr" to "Carnet de Budget Simple",
            "id" to "Buku Anggaran Sederhana",
            "vi" to "Sổ Chi Tiêu Đơn Giản",
        )
        val ko = localized("ko")
        for ((tag, expected) in expectedNames) {
            val c = localized(tag)
            assertEquals("app_name $tag", expected, c.getString(R.string.app_name))
            assertTrue("app_name <= 30자 $tag", c.getString(R.string.app_name).length <= 30)
            for (id in listOf(
                R.string.tab_calendar, R.string.tab_list, R.string.tab_add, R.string.tab_stats, R.string.tab_settings,
                R.string.header_tagline, R.string.cal_income, R.string.cal_expense, R.string.cal_budget_left,
                R.string.cal_budget_hint, R.string.cal_no_tx, R.string.cal_budget_used, R.string.cal_budget_over,
                R.string.wd_sun, R.string.wd_sat,
                R.string.list_search_hint, R.string.filter_all, R.string.filter_expense, R.string.filter_income,
                R.string.filter_transfer, R.string.list_empty, R.string.list_empty_sub, R.string.list_search_empty,
                R.string.input_type_expense, R.string.input_type_income, R.string.input_type_transfer,
                R.string.input_amount, R.string.input_category, R.string.input_method, R.string.method_card,
                R.string.method_cash, R.string.method_account, R.string.input_memo_hint, R.string.input_save,
                R.string.input_saved, R.string.input_need_amount, R.string.input_need_category,
                R.string.stats_by_category, R.string.stats_trend, R.string.stats_empty, R.string.stats_budget_rate,
                R.string.settings_budget, R.string.settings_budget_unset, R.string.settings_month_start,
                R.string.settings_recurring_desc, R.string.settings_recurring_add, R.string.settings_recurring_day,
                R.string.settings_category_add, R.string.settings_export_csv, R.string.settings_import_csv,
                R.string.settings_clear_all, R.string.settings_language, R.string.settings_theme,
                R.string.settings_contact, R.string.settings_privacy, R.string.settings_local_only,
                R.string.settings_admob_notice, R.string.contact_title, R.string.contact_copy_email,
                R.string.remove_ads_title, R.string.remove_ads_sub, R.string.remove_ads_button,
                R.string.remove_ads_done_badge, R.string.remove_ads_done_sub, R.string.remove_ads_restore,
                R.string.remove_ads_play_note, R.string.remove_ads_status_connecting,
                R.string.remove_ads_status_connected, R.string.remove_ads_status_unavailable,
                R.string.remove_ads_status_product_unavailable, R.string.remove_ads_status_purchasing,
                R.string.remove_ads_status_pending, R.string.remove_ads_status_purchased,
                R.string.remove_ads_status_restored, R.string.remove_ads_status_restore_empty,
                R.string.remove_ads_status_canceled, R.string.remove_ads_status_failed,
                R.string.remove_ads_status_already_owned,
                R.string.cat_food, R.string.cat_salary, R.string.cat_other, R.string.cat_income_other,
            )) {
                assertTrue("non-blank $tag $id", c.getString(id).isNotBlank())
            }
            assertEquals("v1.0.0", c.getString(R.string.app_version_label))
            if (tag != "en" && tag != "fr") { // 프랑스어 Calendrier 등은 영어와 철자가 다르지만 some 탭은 비슷할 수 있어 핵심만 확인
                assertFalse("tab_calendar translated $tag", c.getString(R.string.tab_calendar) == "Calendar")
                assertFalse("tab_add translated $tag", c.getString(R.string.tab_add) == "Add")
                assertFalse("tab_settings translated $tag", c.getString(R.string.tab_settings) == "Settings")
            }
            assertFalse("app_name differs from ko $tag", c.getString(R.string.app_name) == ko.getString(R.string.app_name) && tag != "ko")
        }
        // 한국어 앱 이름은 반드시 "가계부"
        assertTrue(ko.getString(R.string.app_name).contains("가계부"))
        assertEquals("달력", ko.getString(R.string.tab_calendar))
        assertEquals("내역", ko.getString(R.string.tab_list))
        assertEquals("입력", ko.getString(R.string.tab_add))
        assertEquals("통계", ko.getString(R.string.tab_stats))
        assertEquals("설정", ko.getString(R.string.tab_settings))
    }

    @Test
    fun localeXmlFiles_coverSameKeysAsDefault() {
        val res = resDir()
        val untranslated = setOf("privacy_policy_url", "contact_url", "admob_banner_unit_id")
        val defaultKeys = stringKeys(File(res, "values/strings.xml")) - untranslated
        assertTrue("default keys > 150", defaultKeys.size > 150)
        val dirs = listOf("values-ko", "values-ja", "values-zh-rTW", "values-es", "values-pt-rBR", "values-de", "values-fr", "values-in", "values-vi")
        for (d in dirs) {
            val f = File(res, "$d/strings.xml")
            assertTrue("$d exists", f.isFile)
            val keys = stringKeys(f)
            assertEquals("$d has same keys", defaultKeys, keys)
        }
        val base = File(res, "values/strings.xml").readText(Charsets.UTF_8)
        assertTrue(base.contains("https://jootaanim.github.io/simple-budget/privacy-policy.html"))
        assertTrue(base.contains("https://jootaanim.github.io/simple-budget/contact.html"))
    }

    private fun stringKeys(file: File): Set<String> {
        val out = HashSet<String>()
        val p = android.util.Xml.newPullParser()
        file.inputStream().use { input ->
            p.setInput(input, "utf-8")
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && p.name == "string") {
                    p.getAttributeValue(null, "name")?.let { out.add(it) }
                }
                ev = p.next()
            }
        }
        return out
    }

    @Test
    fun localesConfig_listsAllTenSupportedLanguages() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val parser = ctx.resources.getXml(R.xml.locales_config)
        val tags = ArrayList<String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "locale") {
                parser.getAttributeValue("http://schemas.android.com/apk/res/android", "name")?.let { tags.add(it) }
            }
            event = parser.next()
        }
        assertEquals(10, tags.size)
        assertTrue(tags.containsAll(locales))
    }

    // ───────────── 기기/앱 언어별 화면 ─────────────

    private fun launchWith(tag: String): MainActivity {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        if (tag.isEmpty()) ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().remove(BudgetStore.KEY_LANGUAGE).commit()
        else ctx.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE).edit().putString(BudgetStore.KEY_LANGUAGE, tag).commit()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        return controller.get()
    }

    @Test
    @Config(sdk = [35], qualifiers = "ko")
    fun inAppLanguage_japanese_showsJapaneseUi() {
        val act = launchWith("ja")
        val texts = ArrayList<String>()
        collectTexts(act.window.decorView, texts)
        assertTrue(texts.contains("シンプル家計簿"))
        assertTrue(texts.contains("カレンダー"))
        assertTrue(texts.contains("明細"))
        assertTrue(texts.contains("入力"))
        assertTrue(texts.contains("統計"))
        assertTrue(texts.contains("設定"))
    }

    @Test
    @Config(sdk = [35], qualifiers = "ko")
    fun inAppLanguage_vietnameseAndTraditionalChinese() {
        val vi = launchWith("vi")
        val viTexts = ArrayList<String>()
        collectTexts(vi.window.decorView, viTexts)
        assertTrue(viTexts.contains("Sổ Chi Tiêu Đơn Giản"))
        assertTrue(viTexts.contains("Lịch"))
        assertTrue(viTexts.contains("Danh sách"))
        assertTrue(viTexts.contains("Nhập"))

        val zh = launchWith("zh-TW")
        val zhTexts = ArrayList<String>()
        collectTexts(zh.window.decorView, zhTexts)
        assertTrue(zhTexts.contains("簡易記帳本"))
        assertTrue(zhTexts.contains("行事曆"))
        assertTrue(zhTexts.contains("明細"))
        assertTrue(zhTexts.contains("新增"))
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-rUS")
    fun deviceEnglish_showsEnglishByDefault() {
        val act = launchWith("")
        val texts = ArrayList<String>()
        collectTexts(act.window.decorView, texts)
        assertTrue(texts.contains("Simple Budget Book"))
        assertTrue(texts.contains("Calendar"))
        assertTrue(texts.contains("Records"))
        assertTrue(texts.contains("Add"))
        assertTrue(texts.contains("Stats"))
        assertTrue(texts.contains("Settings"))
        assertTrue(texts.contains("Jot down spending in 3 seconds"))
    }
}
