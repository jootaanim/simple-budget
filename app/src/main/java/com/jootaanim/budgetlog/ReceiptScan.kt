package com.jootaanim.budgetlog

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.gms.tasks.Tasks
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 온디바이스 영수증 OCR 엔진 경계 — 실제 구현은 ML Kit, 테스트에서는 가짜 엔진을 끼워 넣을 수 있다.
 */
interface ReceiptOcrEngine {
    @Throws(Exception::class)
    fun recognize(bitmap: Bitmap): List<String>
}

/**
 * Google ML Kit Text Recognition (한국어 + 라틴 문자) 번들 모델.
 * 같은 사진에 두 인식기를 돌려 줄을 모으고, 겹치는 줄은 한 번만 남긴다. 모든 처리는 기기 안에서 끝난다.
 */
class MlKitReceiptOcrEngine : ReceiptOcrEngine {
    override fun recognize(bitmap: Bitmap): List<String> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val korean = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        val latin = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val out = ArrayList<String>()
        val seen = HashSet<String>()
        try {
            val kResult = try {
                Tasks.await(korean.process(image), 25, TimeUnit.SECONDS)
            } catch (_: Throwable) {
                null
            }
            collectLines(kResult, out, seen)
            val lResult = try {
                Tasks.await(latin.process(image), 25, TimeUnit.SECONDS)
            } catch (_: Throwable) {
                null
            }
            collectLines(lResult, out, seen)
        } finally {
            try {
                korean.close()
            } catch (_: Throwable) {
            }
            try {
                latin.close()
            } catch (_: Throwable) {
            }
        }
        return out
    }

    private fun collectLines(result: Text?, out: MutableList<String>, seen: MutableSet<String>) {
        if (result == null) return
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val text = line.text.trim()
                if (text.isEmpty()) continue
                if (!seen.add(text.lowercase())) continue
                out.add(text)
            }
        }
    }
}

// ───────────────────────── 이미지 디코딩 (임시 파일 · 앨범 Uri → 축소 Bitmap) ─────────────────────────

private const val RECEIPT_MAX_DIM = 2000

internal fun decodeReceiptBitmap(file: File, maxDim: Int = RECEIPT_MAX_DIM): Bitmap? =
    decodeReceiptBitmap(maxDim) { runCatching { file.inputStream() }.getOrNull() }

internal fun decodeReceiptBitmap(context: Context, uri: Uri, maxDim: Int = RECEIPT_MAX_DIM): Bitmap? =
    decodeReceiptBitmap(maxDim) { runCatching { context.contentResolver.openInputStream(uri) }.getOrNull() }

private fun decodeReceiptBitmap(maxDim: Int, open: () -> InputStream?): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // inJustDecodeBounds 디코딩은 Bitmap 대신 bounds 에만 크기를 채우고 null 을 돌려준다.
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = open()?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val orientation = try {
            open()?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }
        rotateForExif(decoded, orientation)
    } catch (_: Throwable) {
        null
    }
}

private fun rotateForExif(src: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return src
    }
    return try {
        val out = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        if (out !== src) src.recycle()
        out
    } catch (_: Throwable) {
        src
    }
}

/** 일괄 검토 카드에 보여 줄 작은 썸네일을 캐시 폴더에 JPEG 로 저장하고 경로를 돌려준다. */
internal fun saveReceiptThumb(context: Context, bmp: Bitmap): String {
    return try {
        val dir = File(context.cacheDir, "receipt_thumbs").apply { mkdirs() }
        val file = File(dir, "thumb_${System.currentTimeMillis()}_${(100..999).random()}.jpg")
        val scale = 240f / maxOf(bmp.width, bmp.height).coerceAtLeast(1)
        val w = (bmp.width * scale).toInt().coerceAtLeast(1)
        val h = (bmp.height * scale).toInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(bmp, w, h, true)
        file.outputStream().use { out -> small.compress(Bitmap.CompressFormat.JPEG, 72, out) }
        if (small !== bmp) small.recycle()
        file.absolutePath
    } catch (_: Throwable) {
        ""
    }
}

// ───────────────────────── 카메라 · 앨범 · 권한 ─────────────────────────

internal fun MainActivity.onReceiptCameraClick() {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
        launchReceiptCamera()
    } else {
        receiptPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
}

internal fun MainActivity.onReceiptCameraPermissionResult(granted: Boolean) {
    if (granted) launchReceiptCamera() else showReceiptCameraPermissionDialog()
}

internal fun MainActivity.launchReceiptCamera() {
    try {
        val dir = File(cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        pendingReceiptFile = file
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        receiptCameraLauncher.launch(uri)
    } catch (_: Throwable) {
        pendingReceiptFile = null
        toast(getString(R.string.receipt_camera_unavailable))
    }
}

internal fun MainActivity.onReceiptCameraResult(ok: Boolean) {
    val file = pendingReceiptFile
    pendingReceiptFile = null
    if (!ok || file == null || !file.exists() || file.length() == 0L) {
        runCatching { file?.delete() }
        if (!ok) toast(getString(R.string.receipt_not_found))
        return
    }
    scanSingleReceiptFromFile(file)
}

internal fun MainActivity.onReceiptGalleryClick() {
    try {
        receiptGalleryLauncher.launch("image/*")
    } catch (_: Throwable) {
        toast(getString(R.string.receipt_ocr_failed))
    }
}

/** 앨범에서 고른 사진 — 1장이면 바로 입력 폼에, 2장 이상이면 일괄 검토 화면으로. */
internal fun MainActivity.onReceiptGalleryPicked(uris: List<Uri>) {
    when {
        uris.isEmpty() -> return
        uris.size == 1 -> scanSingleReceiptFromUri(uris[0])
        else -> startReceiptBatchFromUris(uris)
    }
}

internal fun MainActivity.showReceiptCameraPermissionDialog() {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.receipt_camera_permission_title)
        .setMessage(R.string.receipt_camera_permission_msg)
        .setPositiveButton(R.string.receipt_gallery) { _, _ -> onReceiptGalleryClick() }
        .setNeutralButton(R.string.receipt_permission_open_settings) { _, _ -> openAppSettings() }
        .setNegativeButton(R.string.action_close, null)
        .show()
}

internal fun MainActivity.openAppSettings() {
    try {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (_: Throwable) {
        toast(getString(R.string.receipt_camera_unavailable))
    }
}

// ───────────────────────── 단건: OCR → 입력 폼 자동 채움 ─────────────────────────

internal fun MainActivity.scanSingleReceiptFromFile(file: File) {
    val app = this
    toast(getString(R.string.receipt_scanning))
    receiptScope.launch {
        val lines = try {
            withContext(Dispatchers.Default) {
                val bmp = decodeReceiptBitmap(file)
                try {
                    bmp?.let { receiptOcrEngine.recognize(it) }
                } finally {
                    bmp?.recycle()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { file.delete() }
        }
        if (lines == null) toast(app.getString(R.string.receipt_ocr_failed)) else app.applyReceiptOcr(lines)
    }
}

internal fun MainActivity.scanSingleReceiptFromUri(uri: Uri) {
    val app = this
    toast(getString(R.string.receipt_scanning))
    receiptScope.launch {
        val lines = try {
            withContext(Dispatchers.Default) {
                val bmp = decodeReceiptBitmap(app, uri)
                try {
                    bmp?.let { receiptOcrEngine.recognize(it) }
                } finally {
                    bmp?.recycle()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        if (lines == null) toast(app.getString(R.string.receipt_ocr_failed)) else app.applyReceiptOcr(lines)
    }
}

/**
 * OCR 줄 목록을 해석해 입력 폼(금액·날짜·메모·카테고리·결제수단)에 채운다.
 * 금액을 못 찾거나 글자가 비면 폼을 건드리지 않고 재촬영/직접 입력 안내만 띄운다.
 * @return 채웠으면 true
 */
internal fun MainActivity.applyReceiptOcr(lines: List<String>): Boolean {
    lastReceiptText = lines.joinToString("\n")
    if (lines.none { it.isNotBlank() }) {
        toast(getString(R.string.receipt_not_found))
        return false
    }
    val data = ReceiptParser.parse(lines)
    val amount = data.amount?.takeIf { it in 1..MAX_RECEIPT_INPUT_AMOUNT }
    if (amount == null) {
        toast(getString(R.string.receipt_not_found))
        return false
    }
    val pool = store.categoriesOf(TxType.EXPENSE)
    val suggested = ReceiptParser.suggestCategoryId(
        data.merchant, lastReceiptText, pool.map { it.id to categoryName(it) },
    )
    inputType = TxType.EXPENSE
    inputDigits = amount.toString()
    inputMethod = "card"
    data.date?.let { inputDate = it }
    data.merchant?.takeIf { it.isNotBlank() }?.let { inputMemo = it.take(60) }
    inputCategoryId = suggested?.takeIf { id -> pool.any { it.id == id } }
        ?: inputCategoryId.takeIf { id -> pool.any { it.id == id } }
        ?: (pool.firstOrNull { it.id == "food" } ?: pool.firstOrNull())?.id
        ?: ""
    receiptNotice = true
    tab = MainActivity.TAB_ADD
    sub = null
    render()
    toast(getString(R.string.receipt_loaded))
    return true
}

internal const val MAX_RECEIPT_INPUT_AMOUNT = 999_999_999L
