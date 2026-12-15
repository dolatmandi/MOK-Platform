package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

data class ProcessedProfileImage(
    val fullBytes: ByteArray,
    val thumbBytes: ByteArray,
    val fullBase64: String,
    val thumbBase64: String,
    val mimeType: String = "image/jpeg",
    val thumbMimeType: String = "image/jpeg",
    val width: Int,
    val height: Int,
    val fullDataUri: String
)

object IdentityValidators {
    private val MOBILE_REGEX = Regex("^09\\d{9}$")
    private val TEN_DIGITS_REGEX = Regex("^\\d{10}$")

    fun normalizeDigits(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        for (ch in raw.trim()) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeIranianMobile(raw: String): String? {
        val compact = normalizeDigits(raw)
            .replace(Regex("[\\s\\-()]+"), "")
            .replace(Regex("^\\+98"), "0")
            .replace(Regex("^0098"), "0")
            .let { value ->
                if (value.startsWith("98") && value.length == 12) "0${value.drop(2)}" else value
            }
        return compact.takeIf { MOBILE_REGEX.matches(it) }
    }

    fun isValidIranianMobile(raw: String): Boolean = normalizeIranianMobile(raw) != null

    fun normalizeNationalId(raw: String): String {
        return normalizeDigits(raw).replace(Regex("[\\s\\-]+"), "")
    }

    fun isValidIranianNationalId(raw: String): Boolean {
        val digits = normalizeNationalId(raw)
        if (!TEN_DIGITS_REGEX.matches(digits)) return false
        if (digits.all { it == digits[0] }) return false
        var weightedSum = 0
        for (i in 0 until 9) {
            weightedSum += (digits[i] - '0') * (10 - i)
        }
        val remainder = weightedSum % 11
        val expectedCheckDigit = if (remainder < 2) remainder else 11 - remainder
        return (digits[9] - '0') == expectedCheckDigit
    }

    private val PUBLIC_USERNAME_REGEX = Regex("^[a-z][a-z0-9_]{2,23}$")
    private val RESERVED_PUBLIC_USERNAMES = setOf(
        "admin", "administrator", "owner", "root", "system", "support",
        "mok", "btmo", "official", "moderator", "mod", "staff", "manager",
        "me", "null", "undefined", "guest", "visitor"
    )

    fun normalizePublicUsername(raw: String): String {
        return raw.trim().removePrefix("@").lowercase()
    }

    fun validatePublicUsername(raw: String): Pair<String?, String?> {
        val clean = normalizePublicUsername(raw)
        if (clean.isBlank()) {
            return null to "نام کاربری عمومی نمی‌تواند خالی باشد."
        }
        if (clean.length < 3 || clean.length > 24) {
            return null to "نام کاربری باید بین ۳ تا ۲۴ کاراکتر باشد."
        }
        if (!PUBLIC_USERNAME_REGEX.matches(clean)) {
            return null to "نام کاربری باید با حرف انگلیسی شروع شود و فقط شامل حروف کوچک انگلیسی، عدد و زیرخط (_) باشد."
        }
        if (clean.contains("__")) {
            return null to "نام کاربری نمی‌تواند دارای دو زیرخط متوالی (__) باشد."
        }
        if (clean.endsWith("_")) {
            return null to "نام کاربری نمی‌تواند با زیرخط (_) تمام شود."
        }
        if (clean in RESERVED_PUBLIC_USERNAMES) {
            return null to "این نام کاربری رزرو شده است و قابل انتخاب نیست."
        }
        return clean to null
    }

    fun isValidPublicUsername(raw: String): Boolean = validatePublicUsername(raw).first != null

    fun maskNationalId(raw: String): String {
        val digits = normalizeNationalId(raw)
        return when {
            digits.isBlank() -> "ثبت‌نشده"
            digits.length >= 6 -> "${digits.take(3)}****${digits.takeLast(3)}"
            else -> "****"
        }
    }

    fun computeMissingIdentityFields(
        firstName: String,
        lastName: String,
        phone: String,
        nationalId: String,
        isAdminSession: Boolean = false
    ): List<String> {
        val missing = mutableListOf<String>()
        if (firstName.trim().length < 2) missing += "firstName"
        if (!isAdminSession && lastName.trim().length < 2) missing += "lastName"
        if (!isAdminSession && normalizeIranianMobile(phone) == null) missing += "phone"
        if (!isAdminSession && !isValidIranianNationalId(nationalId)) missing += "nationalId"
        return missing
    }
}

object ProfileImageProcessor {
    private const val MAX_RAW_INPUT_BYTES = 15 * 1024 * 1024
    private const val FULL_MAX_DIMENSION = 1080
    private const val THUMB_MAX_DIMENSION = 300

    fun processFromUri(context: Context, uri: Uri): Result<ProcessedProfileImage> {
        return runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_RAW_INPUT_BYTES) {
                        throw IllegalArgumentException("حجم فایل تصویر نباید بیشتر از ۱۵ مگابایت باشد.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: throw IllegalStateException("امکان خواندن تصویر انتخاب‌شده وجود ندارد.")
            processFromBytes(rawBytes).getOrThrow()
        }
    }

    fun processFromBytes(rawBytes: ByteArray): Result<ProcessedProfileImage> {
        return runCatching {
            if (rawBytes.isEmpty()) {
                throw IllegalArgumentException("فایل تصویر انتخاب‌شده خالی است.")
            }
            if (rawBytes.size > MAX_RAW_INPUT_BYTES) {
                throw IllegalArgumentException("حجم فایل تصویر نباید بیشتر از ۱۵ مگابایت باشد.")
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 2048, 2048)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: throw IllegalArgumentException("فرمت فایل انتخاب‌شده قابل پردازش به‌عنوان تصویر نیست.")

            val orientation = readExifOrientation(rawBytes)
            val oriented = applyExifOrientation(rawBitmap, orientation)
            if (oriented !== rawBitmap) {
                rawBitmap.recycle()
            }

            val fullBitmap = scaleBitmap(oriented, FULL_MAX_DIMENSION)
            if (fullBitmap !== oriented) {
                oriented.recycle()
            }
            val thumbBitmap = scaleBitmap(fullBitmap, THUMB_MAX_DIMENSION)

            val fullBytes = ByteArrayOutputStream().use { out ->
                fullBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                out.toByteArray()
            }
            val thumbBytes = ByteArrayOutputStream().use { out ->
                thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
                out.toByteArray()
            }
            val finalWidth = fullBitmap.width
            val finalHeight = fullBitmap.height
            if (thumbBitmap !== fullBitmap) {
                thumbBitmap.recycle()
            }
            fullBitmap.recycle()

            val fullBase64 = Base64.encodeToString(fullBytes, Base64.NO_WRAP)
            val thumbBase64 = Base64.encodeToString(thumbBytes, Base64.NO_WRAP)
            ProcessedProfileImage(
                fullBytes = fullBytes,
                thumbBytes = thumbBytes,
                fullBase64 = fullBase64,
                thumbBase64 = thumbBase64,
                mimeType = "image/jpeg",
                thumbMimeType = "image/jpeg",
                width = finalWidth,
                height = finalHeight,
                fullDataUri = "data:image/jpeg;base64,$fullBase64"
            )
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun readExifOrientation(rawBytes: ByteArray): Int {
        return runCatching {
            ByteArrayInputStream(rawBytes).use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun scaleBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val maxSide = maxOf(w, h)
        if (maxSide <= maxDimension) return source
        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
