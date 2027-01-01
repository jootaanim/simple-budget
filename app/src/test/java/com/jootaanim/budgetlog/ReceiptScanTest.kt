package com.jootaanim.budgetlog

import android.app.Application
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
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
import java.io.File
import java.time.LocalDate

/**
 * v1.0.3 — 입력 탭 영수증 스캔 버튼 · 권한/다중 선택 · 온디바이스 OCR 결과의 입력 폼 반영 · 개인정보/매니페스트 설정.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReceiptScanTest {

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

    private fun layoutFull(act: MainActivity, w: Int = 1080, h: Int = 1920) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, w, h)
        idle(2)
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

    private fun collectTexts(v: View, out: MutableList<String>) {
        if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
        if (v is ViewGroup) for (i in 0 until v.childCount) collectTexts(v.getChildAt(i), out)
    }

    private fun projectRoot(): File {
        val cwd = File("").absoluteFile
        return if (File(cwd, "app/src/main").isDirectory) cwd else cwd.parentFile
    }

    private val starbucksReceipt = listOf(
        "신한카드",
        "신용승인 매출전표 (고객용)",
        "가맹점명 : 스타벅스 강남대로점",
        "대표자 : 김철수   사업자번호 : 123-45-67890",
        "전화 : 02-1234-5678",
        "카드번호 : 5310-****-****-1234",
        "승인번호 : 12345678",
        "거래일시 : 2027-01-01 09:15:32",
        "공급가액 9,091원",
        "부가세 909원",
        "합계 10,000원",
    )

    // ───────────── 영수증 스캔 버튼 ─────────────

    @Test
    fun inputTab_showsReceiptScanButtons_forExpenseAndIncome_butNotTransfer() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        assertNotNull(find(act.window.decorView, "receipt_scan_card"))
        assertEquals("영수증 스캔", textOf(act, "receipt_scan_title"))
        assertEquals("카메라로 찍기", textOf(act, "receipt_camera"))
        assertEquals("앨범에서 선택", textOf(act, "receipt_gallery"))
        layoutFull(act)
        assertTrue(find(act.window.decorView, "receipt_scan_card")!!.width > 0)

        // 수입 모드에서도 표시
        click(act.window.decorView, "input_type_income")
        assertNotNull(find(act.window.decorView, "receipt_scan_card"))

        // 이체에는 영수증 스캔이 없다
        click(act.window.decorView, "input_type_transfer")
        assertNull(find(act.window.decorView, "receipt_scan_card"))
        assertNull(find(act.window.decorView, "receipt_camera"))
    }

    @Test
    fun galleryButton_requestsMultipleImagePick() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        click(act.window.decorView, "receipt_gallery")
        val req = shadowOf(act).nextStartedActivityForResult
        assertNotNull("앨범 선택창이 열려야 한다", req)
        assertEquals(Intent.ACTION_GET_CONTENT, req.intent.action)
        assertEquals("image/*", req.intent.type)
        assertTrue("여러 장 선택 허용", req.intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false))
    }

    @Test
    fun cameraPermissionDenied_showsDialog_withSettingsAndAlbum() {
        val act = launch()
        act.showReceiptCameraPermissionDialog()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(dialog.isShowing)
        val texts = ArrayList<String>()
        collectTexts(dialog.window!!.decorView, texts)
        assertTrue(texts.toString(), texts.any { it.contains("카메라 권한이 필요해요") })
        assertTrue(texts.toString(), texts.any { it.contains("기기 밖으로 전송되지 않아요") })
        assertEquals("설정으로 이동", dialog.getButton(DialogInterface.BUTTON_NEUTRAL).text.toString())
        assertEquals("앨범에서 선택", dialog.getButton(DialogInterface.BUTTON_POSITIVE).text.toString())
        // '앨범에서 선택' 을 누르면 다중 선택창이 열린다
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        val req = shadowOf(act).nextStartedActivityForResult
        assertNotNull(req)
        assertEquals("image/*", req.intent.type)
        assertTrue(req.intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false))
    }

    @Test
    fun permissionResultDenied_showsCameraPermissionDialog() {
        val act = launch()
        act.onReceiptCameraPermissionResult(false)
        idle()
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull(dialog)
        assertTrue(dialog.isShowing)
    }

    // ───────────── 단건: OCR 결과 → 입력 폼 자동 채움 ─────────────

    @Test
    fun applyReceiptOcr_fillsForm_andSavesTransaction() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        val ok = act.applyReceiptOcr(starbucksReceipt)
        idle()
        assertTrue(ok)
        assertEquals("10000", act.inputDigits)
        assertEquals(LocalDate.of(2027, 1, 1), act.inputDate)
        assertEquals("스타벅스 강남대로점", act.inputMemo)
        assertEquals("food", act.inputCategoryId)
        assertEquals("card", act.inputMethod)
        assertEquals(TxType.EXPENSE, act.inputType)
        assertEquals("10,000원", textOf(act, "input_amount"))
        assertEquals("스타벅스 강남대로점", (find(act.window.decorView, "input_memo") as EditText).text.toString())
        assertEquals("2027-01-01", act.inputDate.toString())
        assertNotNull(find(act.window.decorView, "receipt_notice"))
        assertEquals("영수증에서 불러왔어요. 확인 후 저장해 주세요", lastToast())

        // 사용자가 확인 후 저장 → 내역에 반영
        click(act.window.decorView, "input_save")
        val t = act.store.transactions.single()
        assertEquals(TxType.EXPENSE, t.type)
        assertEquals(10_000L, t.amount)
        assertEquals("2027-01-01", t.date)
        assertEquals("스타벅스 강남대로점", t.memo)
        assertEquals("food", t.categoryId)
        assertEquals("card", t.method)
        assertNull("저장 후에는 확인 안내가 사라진다", find(act.window.decorView, "receipt_notice"))
    }

    @Test
    fun applyReceiptOcr_fromIncomeMode_switchesToExpense_andSuggestsCategory() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        click(act.window.decorView, "input_type_income")
        val ok = act.applyReceiptOcr(
            listOf("GS칼텍스 강남주유소", "결제금액 45,000원", "2027-01-02 08:10")
        )
        idle()
        assertTrue(ok)
        assertEquals(TxType.EXPENSE, act.inputType)
        assertEquals("transport", act.inputCategoryId)
        assertEquals("45000", act.inputDigits)
        assertEquals(LocalDate.of(2027, 1, 2), act.inputDate)
        assertEquals("GS칼텍스 강남주유소", act.inputMemo)
        assertEquals("45,000원", textOf(act, "input_amount"))
        // 지출 카테고리 칩이 선택된 채로 렌더된다
        assertNotNull(find(act.window.decorView, "input_cat_transport"))
    }

    @Test
    fun applyReceiptOcr_emptyOrNoAmount_showsGuide_keepsForm_andNeverCrashes() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        act.inputDigits = "5000"
        act.inputMemo = "기존 메모"
        act.render()
        idle()

        assertFalse(act.applyReceiptOcr(emptyList()))
        idle()
        assertEquals("금액을 찾지 못했어요. 다시 찍거나 직접 입력해 주세요", lastToast())
        assertEquals("5000", act.inputDigits)
        assertEquals("기존 메모", act.inputMemo)
        assertNull(find(act.window.decorView, "receipt_notice"))

        assertFalse(act.applyReceiptOcr(listOf("   ", "")))
        idle()
        assertEquals("금액을 찾지 못했어요. 다시 찍거나 직접 입력해 주세요", lastToast())

        assertFalse(act.applyReceiptOcr(listOf("카드영수증", "승인번호 12345678", "부가세 1,000")))
        idle()
        assertEquals("금액을 찾지 못했어요. 다시 찍거나 직접 입력해 주세요", lastToast())
        assertEquals("5000", act.inputDigits)

        assertFalse(act.applyReceiptOcr(listOf("???", "---", "1")))
        idle()
        assertEquals("5000", act.inputDigits)
        assertNull(find(act.window.decorView, "receipt_notice"))
    }

    @Test
    fun receiptNotice_clearsWhenSwitchingTabs() {
        val act = launch()
        click(act.window.decorView, "tab_add")
        assertTrue(act.applyReceiptOcr(starbucksReceipt))
        idle()
        assertNotNull(find(act.window.decorView, "receipt_notice"))
        click(act.window.decorView, "tab_calendar")
        click(act.window.decorView, "tab_add")
        assertNull(find(act.window.decorView, "receipt_notice"))
    }

    // ───────────── 이미지 디코딩 · 썸네일 · 테스트용 OCR 엔진 경계 ─────────────

    @Test
    fun decodeReceiptImage_andThumbnail_fromJpegFile() {
        val bmp = Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        val f = File(ctx.cacheDir, "test_receipt.jpg")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val decoded = decodeReceiptBitmap(f)
        assertNotNull("앱이 저장한 JPEG 사진을 읽을 수 있어야 한다", decoded)
        assertTrue(decoded!!.width > 0 && decoded.height > 0)
        assertTrue("가로·세로 비율 유지", abs(decoded.width.toFloat() / decoded.height - 400f / 600f) < 0.05f)
        val thumbPath = saveReceiptThumb(ctx, decoded)
        assertTrue("썸네일 파일 생성", File(thumbPath).isFile)
        assertTrue(File(thumbPath).length() > 100)
        assertNull(decodeReceiptBitmap(File(ctx.cacheDir, "missing_receipt.jpg")))
    }

    @Test
    fun fakeOcrEngine_isUsedForRecognitionBoundary() {
        var called = false
        val engine = object : ReceiptOcrEngine {
            override fun recognize(bitmap: Bitmap): List<String> {
                called = true
                return starbucksReceipt
            }
        }
        val act = launch()
        act.receiptOcrEngine = engine
        val bmp = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
        val lines = act.receiptOcrEngine.recognize(bmp)
        assertTrue(called)
        assertTrue(act.applyReceiptOcr(lines))
        assertEquals("10000", act.inputDigits)
    }

    // ───────────── 매니페스트 · 개인정보처리방침 · 의존성 ─────────────

    @Test
    fun receiptScan_declaresCameraPermissionFileProviderAndPrivacyNotice() {
        val root = projectRoot()
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue("CAMERA 권한 선언", manifest.contains("android.permission.CAMERA"))
        assertTrue("카메라 없는 기기도 설치 가능", manifest.contains("android.hardware.camera\" android:required=\"false\""))
        assertTrue("FileProvider 선언", manifest.contains("androidx.core.content.FileProvider"))
        assertTrue(manifest.contains("\${applicationId}.fileprovider"))
        assertTrue(manifest.contains("android.support.FILE_PROVIDER_PATHS"))

        val paths = File(root, "app/src/main/res/xml/file_paths.xml").readText(Charsets.UTF_8)
        assertTrue("카메라 영수증 캐시 경로", paths.contains("path=\"receipts/\""))
        assertTrue("썸네일 캐시 경로", paths.contains("path=\"receipt_thumbs/\""))

        val privacy = File(root, "docs/privacy-policy.html").readText(Charsets.UTF_8)
        assertTrue("개인정보처리방침 CAMERA 명시", privacy.contains("CAMERA"))
        assertTrue("온디바이스 · 기기 밖 전송 없음 명시", privacy.contains("기기 밖으로 전송되지 않"))
        assertTrue("시행일·버전 갱신", privacy.contains("버전 1.0.3"))

        val gradle = File(root, "app/build.gradle.kts").readText(Charsets.UTF_8)
        assertTrue(gradle.contains("com.google.mlkit:text-recognition-korean:16.0.1"))
        assertTrue(gradle.contains("com.google.mlkit:text-recognition:16.0.1"))
        assertFalse("인앱 결제 의존성 없음", gradle.contains("billingclient", ignoreCase = true))
    }

    private fun abs(v: Float): Float = if (v < 0) -v else v
}
