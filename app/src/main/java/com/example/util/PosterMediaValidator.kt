package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

sealed interface PosterValidationResult {
    data class Valid(
        val storedUrlOrPath: String,
        val sizeBytes: Long,
        val mimeType: String
    ) : PosterValidationResult

    data class Invalid(val message: String) : PosterValidationResult
}

object PosterMediaValidator {
    private const val MAX_POSTER_BYTES = 5L * 1024L * 1024L // 5 MB
    private val allowedExtensions = setOf("jpg", "jpeg", "png", "webp")
    private val blockedExtensions = setOf("svg", "html", "htm", "js", "php", "exe", "apk", "sh")
    private val allowedMimes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

    fun isSafePosterUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return true
        val lower = clean.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("vbscript:")) {
            return false
        }
        val pathPart = lower.substringBefore('?').substringBefore('#')
        val ext = pathPart.substringAfterLast('.', "")
        if (ext in blockedExtensions) return false
        if (lower.startsWith("http://") || lower.startsWith("https://")) return true
        if (lower.startsWith("file://") && lower.contains("/event_posters/")) {
            return ext in allowedExtensions || ext.isEmpty()
        }
        if (clean.startsWith("/") && clean.contains("/event_posters/")) {
            return ext in allowedExtensions || ext.isEmpty()
        }
        return false
    }

    fun isSafeOptionalWebUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        return clean.isEmpty() || UrlUtils.isSafeWebUrl(clean)
    }

    fun validateAndSaveLocalPoster(
        context: Context,
        uri: Uri,
        eventIdHint: String = "event"
    ): PosterValidationResult {
        val resolver = context.contentResolver
        val reportedMime = resolver.getType(uri)?.trim()?.lowercase().orEmpty()
        if (reportedMime.isNotEmpty() && reportedMime !in allowedMimes) {
            return PosterValidationResult.Invalid("فقط فرمت‌های تصویری JPG، PNG و WEBP برای پوستر مجاز هستند.")
        }

        val bytes = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_POSTER_BYTES) {
                        return PosterValidationResult.Invalid("حجم تصویر پوستر نباید بیش از ۵ مگابایت باشد.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull() ?: return PosterValidationResult.Invalid("خواندن فایل تصویر انتخاب‌شده ممکن نشد.")

        if (bytes.size < 16) {
            return PosterValidationResult.Invalid("فایل تصویر معتبر نیست.")
        }

        val detectedMime = detectImageMimeFromMagic(bytes)
            ?: return PosterValidationResult.Invalid("محتوای فایل با تصویر استاندارد (JPG/PNG/WEBP) مطابقت ندارد.")

        val decoded = runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull() ?: return PosterValidationResult.Invalid("رمزگشایی تصویر پوستر ناموفق بود.")

        val scaled = scaleBitmapIfNeeded(decoded, maxDimension = 1440)
        val safeHint = eventIdHint.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(32).ifBlank { "ev" }
        val postersDir = File(context.filesDir, "event_posters").apply { mkdirs() }
        val outFile = File(postersDir, "poster_${safeHint}_${System.currentTimeMillis()}.jpg")

        val savedOk = runCatching {
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            true
        }.getOrDefault(false)

        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()

        if (!savedOk) {
            return PosterValidationResult.Invalid("ذخیره فایل پوستر در حافظه برنامه ناموفق بود.")
        }

        return PosterValidationResult.Valid(
            storedUrlOrPath = outFile.toURI().toString(),
            sizeBytes = outFile.length(),
            mimeType = detectedMime
        )
    }

    private fun detectImageMimeFromMagic(bytes: ByteArray): String? {
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return "image/jpeg"
        }
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) {
            return "image/png"
        }
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return "image/webp"
        }
        return null
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDimension && h <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / maxOf(w, h).toFloat()
        val newW = (w * scale).toInt().coerceAtLeast(1)
        val newH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
