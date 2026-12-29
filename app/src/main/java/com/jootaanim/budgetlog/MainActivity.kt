package com.jootaanim.budgetlog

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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import java.util.Locale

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

    // 인앱 결제: 광고 제거 (remove_ads, 1회성 영구)
    internal lateinit var billing: BillingManager
    internal var adsRemoved = false
    internal var removeAdsCard: LinearLayout? = null
    internal var removeAdsBadge: TextView? = null
    internal var removeAdsSub: TextView? = null
    internal var removeAdsPriceBtn: TextView? = null
    internal var removeAdsRestoreBtn: TextView? = null
    internal var removeAdsPlayNote: TextView? = null
    internal var removeAdsStatus: TextView? = null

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

    // ── 카테고리 추가 폼 상태
    internal var catFormType: TxType = TxType.EXPENSE
    internal var catFormColor: Int = 0
    internal var catFormName: String = ""

    private var recurringAddedOnOpen: Int = 0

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
        adsRemoved = AdFreeStore.isAdFree(this)
        billing = BillingManager(this, object : BillingManager.Listener {
            override fun onBillingStateChanged(state: BillingManager.State) {
                this@MainActivity.onBillingStateChanged(state)
            }
        })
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
        if (billingEnabled()) billing.start()
        if (recurringAddedOnOpen > 0) {
            toast(getString(R.string.settings_recurring_today_added, recurringAddedOnOpen))
        }
    }

    /** 스토어용 빌드는 true, 광고 없는 개인용 빌드는 false로 두어 결제 UI를 분리한다. */
    internal fun billingEnabled(): Boolean = resources.getBoolean(R.bool.billing_enabled)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
        outState.putString("sub", sub)
    }

    override fun onResume() {
        super.onResume()
        if (!adsRemoved && bannerLoaded) bannerAdView?.resume()
        if (::billing.isInitialized && billingEnabled()) billing.onResume()
    }

    override fun onPause() {
        bannerAdView?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        bannerAdView?.destroy()
        bannerAdView = null
        if (::billing.isInitialized) billing.destroy()
        super.onDestroy()
    }

    // ───────────────────────── 탭 · 하위 화면 ─────────────────────────

    internal fun selectTab(index: Int) {
        tab = index
        sub = null
        render()
    }

    internal fun openSub(name: String) {
        sub = name
        render()
    }

    internal fun closeSub() {
        sub = null
        render()
    }

    internal fun render() {
        if (!::pageHost.isInitialized) return
        pageHost.removeAllViews()
        removeAdsCard = null
        removeAdsBadge = null
        removeAdsSub = null
        removeAdsPriceBtn = null
        removeAdsRestoreBtn = null
        removeAdsPlayNote = null
        removeAdsStatus = null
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

        val info = TextView(this).apply {
            text = "i"
            gravity = Gravity.CENTER
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 17f)
            setTextColor(col(R.color.brand))
            typeface = boldTypeface()
            includeFontPadding = false
            contentDescription = getString(R.string.header_info_desc)
            background = rippleBg(col(R.color.brand_soft), 18f)
            isClickable = true
            isFocusable = true
            tag = "header_info"
            layoutParams = LinearLayout.LayoutParams(dp(36f), dp(36f))
            setOnClickListener { showContactDialog() }
        }
        row.addView(info)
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

    private fun setupBanner() {
        // 광고 제거를 구매했으면(오프라인 캐시 포함) 배너를 새로 불러오지 않고 슬롯을 접는다.
        if (adsRemoved || AdFreeStore.isAdFree(this)) {
            adsRemoved = true
            bannerSlot.visibility = View.GONE
            return
        }
        if (isTestEnvironment()) return
        try {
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
                        if (!adsRemoved) bannerSlot.visibility = View.GONE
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
        if (adsRemoved || AdFreeStore.isAdFree(this)) {
            bannerSlot.visibility = View.GONE
            return
        }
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

    // ───────────────────────── 인앱 결제: 광고 제거 (remove_ads) ─────────────────────────

    internal fun handleBannerLoaded() {
        if (adsRemoved || AdFreeStore.isAdFree(this)) {
            bannerSlot.visibility = View.GONE
            return
        }
        bannerLoaded = true
        bannerSlot.visibility = View.VISIBLE
    }

    internal fun onBillingStateChanged(state: BillingManager.State) {
        if (state.adFree && !adsRemoved) {
            hideBannerForAdFree()
        } else if (!state.adFree && adsRemoved) {
            adsRemoved = false
            if (bannerAdView == null) setupBanner()
        }
        renderRemoveAdsCard()
        if (state.status == BillingManager.Status.PURCHASED) {
            toast(getString(R.string.remove_ads_status_purchased))
        }
    }

    private fun hideBannerForAdFree() {
        adsRemoved = true
        bannerLoaded = false
        bannerSlot.visibility = View.GONE
        val ad = bannerAdView
        if (ad != null) {
            try {
                ad.destroy()
            } catch (_: Throwable) {
            }
        }
        bannerAdView = null
        try {
            bannerAdContainer.removeAllViews()
        } catch (_: Throwable) {
        }
    }

    internal fun onRemoveAdsBuyClick() {
        if (::billing.isInitialized) billing.buy(this)
    }

    internal fun onRemoveAdsRestoreClick() {
        if (::billing.isInitialized) billing.restore()
    }

    internal fun renderRemoveAdsCard() {
        val card = removeAdsCard ?: return
        if (!billingEnabled() || !::billing.isInitialized) {
            card.visibility = View.GONE
            return
        }
        val st = billing.state
        val price = st.priceText.ifBlank { AdFreeStore.DEFAULT_PRICE }
        removeAdsBadge?.visibility = if (st.adFree) View.VISIBLE else View.GONE
        removeAdsSub?.text = getString(if (st.adFree) R.string.remove_ads_done_sub else R.string.remove_ads_sub)
        removeAdsPriceBtn?.apply {
            visibility = if (st.adFree) View.GONE else View.VISIBLE
            text = getString(R.string.remove_ads_button, price)
            val enabled = st.status != BillingManager.Status.PURCHASING
            isEnabled = enabled
            alpha = if (enabled) 1f else 0.6f
        }
        removeAdsRestoreBtn?.apply {
            val enabled = st.status != BillingManager.Status.PURCHASING && st.status != BillingManager.Status.CONNECTING
            isEnabled = enabled
            alpha = if (enabled) 1f else 0.6f
        }
        val msg = removeAdsStatusMessage(st)
        removeAdsStatus?.apply {
            visibility = if (msg == null) View.GONE else View.VISIBLE
            text = msg ?: ""
            setTextColor(
                if (st.status == BillingManager.Status.PURCHASED ||
                    st.status == BillingManager.Status.RESTORED ||
                    st.status == BillingManager.Status.CONNECTED
                ) col(R.color.brand) else col(R.color.text_secondary)
            )
        }
    }

    private fun removeAdsStatusMessage(st: BillingManager.State): String? = when (st.status) {
        BillingManager.Status.IDLE -> null
        BillingManager.Status.CONNECTING -> getString(R.string.remove_ads_status_connecting)
        BillingManager.Status.CONNECTED -> getString(R.string.remove_ads_status_connected)
        BillingManager.Status.UNAVAILABLE -> getString(R.string.remove_ads_status_unavailable)
        BillingManager.Status.PRODUCT_UNAVAILABLE -> getString(R.string.remove_ads_status_product_unavailable)
        BillingManager.Status.PURCHASING -> getString(R.string.remove_ads_status_purchasing)
        BillingManager.Status.PENDING -> getString(R.string.remove_ads_status_pending)
        BillingManager.Status.PURCHASED -> getString(R.string.remove_ads_status_purchased)
        BillingManager.Status.RESTORED -> getString(R.string.remove_ads_status_restored)
        BillingManager.Status.RESTORE_EMPTY -> getString(R.string.remove_ads_status_restore_empty)
        BillingManager.Status.CANCELED -> getString(R.string.remove_ads_status_canceled)
        BillingManager.Status.FAILED -> getString(R.string.remove_ads_status_failed)
        BillingManager.Status.ALREADY_OWNED -> getString(R.string.remove_ads_status_already_owned)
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
