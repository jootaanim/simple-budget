package com.jootaanim.budgetlog

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class MainActivity : AppCompatActivity() {

    internal lateinit var store: BudgetStore
    internal var tab: Int = TAB_CALENDAR
    internal var sub: String? = null

    internal lateinit var root: LinearLayout
    internal lateinit var pageHost: FrameLayout
    internal lateinit var bannerSlot: FrameLayout
    internal lateinit var bannerAdContainer: FrameLayout
    internal lateinit var tabBar: LinearLayout
    internal val tabViews = ArrayList<TextView>()
    internal var bannerAdView: AdView? = null
    internal var bannerLoaded: Boolean = false

    // ── 달력·통계 기간 상태
    internal var viewYear: Int = LocalDate.now().year
    internal var viewMonth: Int = LocalDate.now().monthValue
    internal var selectedDate: LocalDate = LocalDate.now()

    // ── 내역 탭 상태
    internal var listQuery: String = ""
    internal var listFilter: TxType? = null
    internal var listContainer: LinearLayout? = null
    internal var listCountView: TextView? = null
    internal var searchEdit: EditText? = null

    // ── 입력 탭 상태
    internal var inputType: TxType = TxType.EXPENSE
    internal var inputDigits: String = ""
    internal var inputCategoryId: String = "food"
    internal var inputMethod: String = "card"
    internal var inputMemo: String = ""
    internal var inputDate: LocalDate = LocalDate.now()
    internal var editingId: String? = null
    internal var inputAmountView: TextView? = null
    internal var inputMemoView: EditText? = null
    internal var inputCategoryHost: LinearLayout? = null

    // ── 반복 내역 폼 상태
    internal var recEditId: String? = null
    internal var recType: TxType = TxType.EXPENSE
    internal var recCategoryId: String = "housing"
    internal var recMethod: String = "card"
    internal var recDay: String = "25"
    internal var recAmount: String = ""
    internal var recMemo: String = ""

    // ── 카테고리 추가/편집 폼 상태
    internal var catFormType: TxType = TxType.EXPENSE
    internal var catFormColor: Int = 0
    internal var catFormName: String = ""
    /** 편집 중인 카테고리 id — null 이면 새 카테고리 추가. */
    internal var catEditId: String? = null
    /** 카테고리 폼을 연 곳 — "input" 이면 저장 후 입력 화면으로 돌아가 새 카테고리를 선택한다. */
    internal var catFormReturn: String? = null

    private var recurringAddedOnOpen: Int = 0

    // ── 영수증 스캔 (온디바이스 OCR) 상태
    /** OCR 엔진 — 기본은 ML Kit, 테스트에서는 가짜 엔진으로 바꿔 끼울 수 있다. */
    internal var receiptOcrEngine: ReceiptOcrEngine = MlKitReceiptOcrEngine()
    /** 단건 스캔으로 입력 폼을 채웠을 때 상단에 띄우는 확인 안내. */
    internal var receiptNotice: Boolean = false
    internal var lastReceiptText: String = ""
    internal val receiptDrafts = ArrayList<ReceiptDraft>()
    internal var receiptBatchProgress: String = ""
    internal var receiptBatchRunning: Boolean = false
    internal var receiptDraftSeq: Int = 0
    /** 여러 장 일괄 스캔 때 사진 Uri 하나를 (OCR 줄 목록, 썸네일 경로) 로 바꾸는 로더 — 기본은 실제 디코딩+OCR, 테스트에서 갈아 끼운다. */
    internal var receiptBatchLoader: ((Uri) -> Pair<List<String>?, String>)? = null
    internal var pendingReceiptFile: File? = null
    internal val receiptScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // ── 영수증: 카메라 촬영(1장) · 앨범 다중 선택 · 카메라 권한
    internal val receiptCameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { ok -> onReceiptCameraResult(ok) }
    internal val receiptGalleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> onReceiptGalleryPicked(uris) }
    internal val receiptPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> onReceiptCameraPermissionResult(granted) }

    // ── CSV 내보내기 / 가져오기 (기기 저장소 선택창 — 권한 없이 SAF 로 연다)
    private val createCsvLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) writeCsvToUri(uri)
        }
    private val openCsvLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) readCsvFromUri(uri)
        }

    override fun attachBaseContext(newBase: Context) {
        val wrapped = wrapLanguage(newBase)
        AppCompatDelegate.setDefaultNightMode(themeMode(BudgetStore(newBase).theme))
        super.attachBaseContext(wrapped)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = BudgetStore(this)
        selectedDate = LocalDate.now()
        inputDate = LocalDate.now()
        viewYear = selectedDate.year
        viewMonth = selectedDate.monthValue
        savedInstanceState?.let { st ->
            tab = st.getInt("tab", TAB_CALENDAR).coerceIn(0, TAB_SETTINGS)
            sub = st.getString("sub")
        }
        // 반복 내역을 오늘까지 빠진 달만큼 자동 등록한다.
        recurringAddedOnOpen = store.applyRecurring()

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(buildRoot())
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            root.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNight()
            isAppearanceLightNavigationBars = !isNight()
        }
        render()
        setupBanner()
        if (recurringAddedOnOpen > 0) {
            toast(getString(R.string.settings_recurring_today_added, recurringAddedOnOpen))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
        outState.putString("sub", sub)
    }

    override fun onResume() {
        super.onResume()
        if (bannerLoaded) bannerAdView?.resume()
    }

    override fun onPause() {
        bannerAdView?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        try {
            receiptScope.cancel()
        } catch (_: Throwable) {
        }
        bannerAdView?.destroy()
        bannerAdView = null
        super.onDestroy()
    }

    // ───────────────────────── 탭 · 하위 화면 ─────────────────────────

    internal fun selectTab(index: Int) {
        tab = index
        sub = null
        catEditId = null
        catFormReturn = null
        receiptNotice = false
        render()
    }

    internal fun openSub(name: String) {
        sub = name
        render()
    }

    internal fun closeSub() {
        sub = null
        catEditId = null
        catFormReturn = null
        render()
    }

    internal fun render() {
        if (!::pageHost.isInitialized) return
        pageHost.removeAllViews()
        listContainer = null
        listCountView = null
        searchEdit = null
        inputAmountView = null
        inputMemoView = null
        inputCategoryHost = null

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = "page_column"
        }
        page.addView(buildHeader(), LinearLayout.LayoutParams(MATCH, WRAP))
        val body: View = if (sub != null) {
            buildSubScreen(sub!!)
        } else {
            when (tab) {
                TAB_CALENDAR -> buildCalendarScreen()
                TAB_LIST -> buildListScreen()
                TAB_ADD -> buildInputScreen()
                TAB_STATS -> buildStatsScreen()
                else -> buildSettingsScreen()
            }
        }
        page.addView(body, LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f })
        pageHost.addView(page, FrameLayout.LayoutParams(MATCH, MATCH))
        updateTabBar()
        if (tab == TAB_LIST && sub == null) refreshList()
    }

    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22f), dp(14f), dp(18f), dp(8f))
            tag = "header_row"
        }
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(
            styledText(getString(R.string.app_name), 22f, col(R.color.text_primary), bold = true).apply {
                tag = "header_title"
            }
        )
        titles.addView(
            styledText(getString(R.string.header_tagline), 13f, col(R.color.text_secondary)).apply {
                tag = "header_tagline"
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4f) }
        )
        row.addView(titles, LinearLayout.LayoutParams(0, WRAP, 1f))
        // 가이드 15번 — 헤더 오른쪽 위의 i(정보)·문의 버튼은 두지 않는다.
        // 앱 정보·문의는 설정 탭의 '문의하기 · 앱 정보' 행에서 연다.
        return row
    }

    private fun updateTabBar() {
        for ((i, v) in tabViews.withIndex()) {
            val selected = (i == tab) && sub == null
            v.setTextColor(col(if (selected) R.color.brand else R.color.text_secondary))
            v.background = rounded(col(if (selected) R.color.brand_soft else R.color.card), 15f)
        }
    }

    // ───────────────────────── 공통 도우미 ─────────────────────────

    internal fun money(amount: Long): String = Money.format(this, amount)

    internal fun categoryName(c: Category?): String = when {
        c == null -> ""
        c.name.isNotBlank() -> c.name
        c.builtInKey != null -> getString(Defaults.builtInRes(c.builtInKey))
        else -> c.name
    }

    internal fun categoryNameById(id: String, type: TxType): String {
        if (type == TxType.TRANSFER) return getString(R.string.input_transfer_category)
        return categoryName(store.categoryById(id)).ifEmpty { getString(R.string.cat_other) }
    }

    internal fun typeLabel(type: TxType): String = when (type) {
        TxType.EXPENSE -> getString(R.string.input_type_expense)
        TxType.INCOME -> getString(R.string.input_type_income)
        TxType.TRANSFER -> getString(R.string.input_type_transfer)
    }

    internal fun currentPeriod(): Period = store.periodOf(viewYear, viewMonth)

    internal fun shiftPeriod(delta: Int) {
        val p = currentPeriod()
        val np = if (delta < 0) store.prevPeriod(p) else store.nextPeriod(p)
        viewYear = np.year
        viewMonth = np.month
        val today = LocalDate.now()
        selectedDate = if (today >= np.start && today <= np.end) today else np.start
    }

    // ───────────────────────── 언어 · 테마 ─────────────────────────

    internal fun showLanguageDialog() {
        val tags = LANGUAGE_TAGS
        val labels = arrayOf(
            getString(R.string.settings_language_system),
            "한국어", "English", "日本語", "繁體中文", "Español",
            "Português (Brasil)", "Deutsch", "Français", "Bahasa Indonesia", "Tiếng Việt",
        )
        val current = store.language
        val checked = tags.indexOf(current).let { if (it < 0) 0 else it }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_language_title)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                dialog.dismiss()
                if (tags[which] != current) applyLanguage(tags[which])
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    internal fun applyLanguage(tag: String) {
        store.language = tag
        try {
            recreate()
        } catch (_: Throwable) {
            // 테스트 환경 등에서 recreate 가 지원되지 않아도 저장은 끝났다.
        }
    }

    internal fun showThemeDialog() {
        val values = arrayOf(BudgetStore.THEME_SYSTEM, BudgetStore.THEME_LIGHT, BudgetStore.THEME_DARK)
        val labels = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark),
        )
        val checked = values.indexOf(store.theme).let { if (it < 0) 0 else it }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_theme_title)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                dialog.dismiss()
                applyTheme(values[which])
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    internal fun applyTheme(value: String) {
        store.theme = value
        try {
            AppCompatDelegate.setDefaultNightMode(themeMode(value))
            recreate()
        } catch (_: Throwable) {
        }
    }

    internal fun currentLanguageLabel(): String {
        val tag = store.language
        if (tag.isEmpty()) return getString(R.string.settings_language_system)
        return LANGUAGE_LABELS[tag] ?: tag
    }

    // ───────────────────────── 앱 공유 · 개발자의 다른 앱 보기 (가이드 14번) ─────────────────────────

    /** '앱 공유하기' — 앱 이름·간단 소개·Play 스토어 링크를 담은 공유 인텐트. */
    internal fun buildShareAppIntent(): Intent {
        val text = getString(
            R.string.share_app_message,
            getString(R.string.app_name),
            getString(R.string.share_app_tagline),
            getString(R.string.play_store_url),
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    /** '앱 공유하기' — 시스템 공유 시트를 연다. 공유할 앱이 없으면 안내만 띄운다. */
    internal fun shareApp() {
        try {
            startActivity(Intent.createChooser(buildShareAppIntent(), getString(R.string.share_app_chooser_title)))
        } catch (_: ActivityNotFoundException) {
            toast(getString(R.string.toast_share_app_failed))
        } catch (_: Throwable) {
            toast(getString(R.string.toast_share_app_failed))
        }
    }

    /** '개발자의 다른 앱 보기' — 개발자 페이지를 여는 인텐트. */
    internal fun buildMoreAppsIntent(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.dev_page_url)))

    /** '개발자의 다른 앱 보기' — 브라우저가 없으면 안내만 띄운다. */
    internal fun openMoreApps() {
        try {
            startActivity(buildMoreAppsIntent())
        } catch (_: ActivityNotFoundException) {
            toast(getString(R.string.toast_cant_open_browser))
        } catch (_: Throwable) {
            toast(getString(R.string.toast_cant_open_browser))
        }
    }

    // ───────────────────────── 문의하기 · 링크 ─────────────────────────

    internal fun openUrl(url: String) {
        val uri = Uri.parse(url)
        try {
            CustomTabsIntent.Builder().build().launchUrl(this, uri)
        } catch (_: Throwable) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Throwable) {
                toast(getString(R.string.settings_contact))
            }
        }
    }

    internal fun openPrivacyPolicy() = openUrl(getString(R.string.privacy_policy_url))

    internal fun openContactPage() = openUrl(getString(R.string.contact_url))

    internal fun showContactDialog() {
        val content = buildContactDialogView()
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(content)
            .setNegativeButton(R.string.action_close, null)
            .create()
        dialog.show()
    }

    internal fun copyEmail() {
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("email", CONTACT_EMAIL))
        } catch (_: Throwable) {
        }
        toast(getString(R.string.contact_copied))
    }

    internal fun sendEmail() {
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + CONTACT_EMAIL)).apply {
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
            }
            startActivity(intent)
        } catch (_: Throwable) {
            toast(getString(R.string.contact_open_email))
        }
    }

    internal fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    // ───────────────────────── CSV 백업 · 복원 ─────────────────────────

    /** 'CSV 내보내기' — 저장할 위치를 고르는 시스템 저장창을 연다. */
    internal fun exportCsvClick() {
        if (store.transactions.isEmpty()) {
            toast(getString(R.string.settings_export_empty))
            return
        }
        val name = "budget-" + LocalDate.now().toString().replace("-", "") + ".csv"
        try {
            createCsvLauncher.launch(name)
        } catch (_: Throwable) {
            toast(getString(R.string.settings_export_failed))
        }
    }

    /** 'CSV 가져오기' — CSV 파일을 고르는 시스템 선택창을 연다. */
    internal fun importCsvClick() {
        try {
            openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/csv", "*/*"))
        } catch (_: Throwable) {
            toast(getString(R.string.settings_import_failed))
        }
    }

    internal fun buildCsvText(): String = store.exportCsv { categoryName(it) }

    internal fun writeCsvToUri(uri: Uri): Boolean {
        return try {
            val bytes = buildCsvText().toByteArray(Charsets.UTF_8)
            contentResolver.openOutputStream(uri)?.use { out ->
                // 엑셀에서 한글이 깨지지 않도록 UTF-8 BOM 을 붙인다.
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                out.write(bytes)
            } ?: throw IllegalStateException("no stream")
            toast(getString(R.string.settings_export_done))
            true
        } catch (_: Throwable) {
            toast(getString(R.string.settings_export_failed))
            false
        }
    }

    internal fun readCsvFromUri(uri: Uri): Int {
        return try {
            val text = contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: throw IllegalStateException("no stream")
            val n = store.importCsv(text) { categoryName(it) }
            if (n > 0) {
                toast(getString(R.string.settings_import_done, n))
            } else {
                toast(getString(R.string.settings_import_failed))
            }
            render()
            n
        } catch (_: Throwable) {
            toast(getString(R.string.settings_import_failed))
            0
        }
    }

    // ───────────────────────── 하단 광고 (Google AdMob) ─────────────────────────

    /**
     * 가이드 13번 — 18세 이상 성인 광고 제외.
     * 모든 광고 요청의 최대 광고 콘텐츠 등급을 전체이용가(MAX_AD_CONTENT_RATING_G)로 잠근다.
     * 반드시 MobileAds.initialize(...) 호출 '직전'에 전역으로 설정한다.
     */
    internal fun adRequestConfiguration(): RequestConfiguration =
        RequestConfiguration.Builder()
            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            .build()

    private fun setupBanner() {
        if (isTestEnvironment()) return
        try {
            // 가이드 13번 — initialize 직전에 전역 RequestConfiguration(G 등급 상한)을 적용한다.
            MobileAds.setRequestConfiguration(adRequestConfiguration())
            MobileAds.initialize(this) {}
            val widthDp = resources.configuration.screenWidthDp
            val adView = AdView(this).apply {
                adUnitId = getString(R.string.admob_banner_unit_id)
                setAdSize(
                    if (widthDp > 0) AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this@MainActivity, widthDp)
                    else AdSize.BANNER
                )
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        handleBannerLoaded()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        // 로드 실패·광고 없음 상태에서는 슬롯을 접어(높이 0) 빈 공간을 남기지 않는다.
                        bannerLoaded = false
                        bannerSlot.visibility = View.GONE
                    }
                }
            }
            bannerAdContainer.addView(
                adView,
                FrameLayout.LayoutParams(WRAP, WRAP).apply { gravity = Gravity.CENTER }
            )
            bannerAdView = adView
            adView.loadAd(AdRequest.Builder().build())
        } catch (_: Throwable) {
            bannerSlot.visibility = View.GONE
        }
    }

    /** 테스트용 — 실제 AdView 없이 배너 슬롯을 모의 높이로 펼쳐 비겹침 레이아웃을 검증한다. */
    internal fun showMockBanner(heightDp: Int) {
        bannerLoaded = true
        bannerAdContainer.removeAllViews()
        val mock = View(this).apply {
            setBackgroundColor(col(R.color.fill))
            tag = "mock_banner"
        }
        bannerAdContainer.addView(
            mock,
            FrameLayout.LayoutParams(MATCH, dp(heightDp.toFloat())).apply { gravity = Gravity.CENTER }
        )
        bannerSlot.visibility = View.VISIBLE
    }

    /** 배너 로드 성공 시 슬롯을 펼쳐 본문 위가 아닌 전용 줄에 표시한다. */
    internal fun handleBannerLoaded() {
        bannerLoaded = true
        bannerSlot.visibility = View.VISIBLE
    }

    /** Robolectric 같은 테스트 환경인지 — 테스트에서는 광고 SDK를 초기화하지 않는다. */
    internal fun isTestEnvironment(): Boolean =
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)

    // ───────────────────────── 기본 레이아웃 ─────────────────────────

    private fun buildRoot(): View {
        // 세로 3단 구조 — [본문(weight 1)] / [배너 슬롯] / [하단 탭바]
        // 각자 전용 줄을 차지하므로 배너가 떠 있거나 닫혀도(GONE) 본문·버튼을 가리지 않는다.
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(col(R.color.ground))
            tag = "root_column"
        }

        pageHost = FrameLayout(this).apply { tag = "page_host" }
        root.addView(pageHost, LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f })

        bannerSlot = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(col(R.color.card))
            tag = "banner_slot"
        }
        root.addView(bannerSlot, LinearLayout.LayoutParams(MATCH, WRAP))

        val topLine = View(this).apply {
            setBackgroundColor(col(R.color.divider))
            tag = "banner_top_line"
        }
        bannerSlot.addView(topLine, FrameLayout.LayoutParams(MATCH, dp(1f)).apply { gravity = Gravity.TOP })

        bannerAdContainer = FrameLayout(this).apply {
            setPadding(0, dp(4f), 0, dp(2f))
            tag = "banner_ad_container"
        }
        bannerSlot.addView(
            bannerAdContainer,
            FrameLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(1f) }
        )

        tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(col(R.color.card), 21f)
            elevation = dp(10f).toFloat()
            clipToOutline = true
            setPadding(dp(4f), 0, dp(4f), 0)
            tag = "tab_bar"
        }
        root.addView(
            tabBar,
            LinearLayout.LayoutParams(MATCH, dp(56f)).apply {
                setMargins(dp(12f), dp(6f), dp(12f), dp(10f))
            }
        )

        val entries = listOf(
            R.string.tab_calendar to "tab_calendar",
            R.string.tab_list to "tab_list",
            R.string.tab_add to "tab_add",
            R.string.tab_stats to "tab_stats",
            R.string.tab_settings to "tab_settings",
        )
        for ((i, entry) in entries.withIndex()) {
            val tv = TextView(this).apply {
                text = getString(entry.first)
                gravity = Gravity.CENTER
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = boldTypeface()
                includeFontPadding = false
                isClickable = true
                isFocusable = true
                maxLines = 1
                tag = entry.second
                layoutParams = LinearLayout.LayoutParams(0, dp(42f), 1f).apply {
                    topMargin = dp(7f)
                    bottomMargin = dp(7f)
                }
                setOnClickListener { selectTab(i) }
            }
            tabViews.add(tv)
            tabBar.addView(tv)
        }
        return root
    }

    companion object {
        const val TAB_CALENDAR = 0
        const val TAB_LIST = 1
        const val TAB_ADD = 2
        const val TAB_STATS = 3
        const val TAB_SETTINGS = 4

        /** 영수증 여러 장 일괄 검토 화면(sub 이름). */
        const val SUB_RECEIPT_BATCH = "receipt_batch"

        /** 언어 선택지 — "" 은 시스템 기본. */
        val LANGUAGE_TAGS = listOf("", "ko", "en", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
        val LANGUAGE_LABELS = mapOf(
            "ko" to "한국어", "en" to "English", "ja" to "日本語", "zh-TW" to "繁體中文", "es" to "Español",
            "pt-BR" to "Português (Brasil)", "de" to "Deutsch", "fr" to "Français", "id" to "Bahasa Indonesia", "vi" to "Tiếng Việt",
        )

        fun themeMode(value: String): Int = when (value) {
            BudgetStore.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            BudgetStore.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }

        /** 저장된 앱 언어 설정이 있으면 그 로케일로 리소스를 감싼다. */
        fun wrapLanguage(base: Context): Context {
            val tag = base.getSharedPreferences(BudgetStore.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(BudgetStore.KEY_LANGUAGE, "") ?: ""
            if (tag.isEmpty()) return base
            val locale = Locale.forLanguageTag(tag)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            return base.createConfigurationContext(config)
        }
    }
}
