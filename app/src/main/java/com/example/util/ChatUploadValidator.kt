package com.example.util

/**
 * Validates chat attachment uploads against maximum allowed file size and unsafe executable formats,
 * and normalizes MIME types for standard Office/PDF/audio/video/image documents.
 */
object ChatUploadValidator {

    const val MAX_UPLOAD_BYTES: Long = 52_428_800L // 50 MB

    private val BLOCKED_EXTENSIONS: Set<String> = setOf(
        "apk", "sh", "exe", "bat", "cmd", "com", "msi",
        "dex", "jar", "so", "elf", "ps1", "vbs", "js", "mjs", "php", "py"
    )

    private val BLOCKED_MIME_PREFIXES_OR_TYPES: Set<String> = setOf(
        "application/vnd.android.package-archive",
        "application/x-msdownload",
        "application/x-executable",
        "application/x-dosexec",
        "application/x-sh",
        "text/x-sh",
        "application/java-archive",
        "application/x-elf",
        "application/x-sharedlib"
    )

    private val EXT_TO_MIME: Map<String, String> = mapOf(
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "png" to "image/png",
        "webp" to "image/webp",
        "gif" to "image/gif",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "mp3" to "audio/mpeg",
        "ogg" to "audio/ogg",
        "wav" to "audio/wav",
        "mp4" to "video/mp4",
        "mov" to "video/quicktime",
        "3gp" to "video/3gpp",
        "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "pdf" to "application/pdf",
        "doc" to "application/msword",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xls" to "application/vnd.ms-excel",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "ppt" to "application/vnd.ms-powerpoint",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "csv" to "text/csv",
        "rtf" to "application/rtf",
        "txt" to "text/plain"
    )

    fun normalizeMimeType(mimeType: String, fileName: String): String {
        val cleanMime = mimeType.trim().lowercase().substringBefore(';')
        if (cleanMime.isNotBlank() && cleanMime != "application/octet-stream" && cleanMime != "binary/octet-stream") {
            return cleanMime
        }
        val ext = fileName.trim().substringAfterLast('.', "").lowercase()
        return EXT_TO_MIME[ext] ?: cleanMime.ifBlank { "application/octet-stream" }
    }

    fun isEphemeralLocalUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("content:") ||
            lower.startsWith("file:") ||
            lower.startsWith("data:") ||
            lower.startsWith("blob:")
    }

    fun validateChatUploadFile(
        fileName: String,
        sizeBytes: Long,
        mimeType: String,
        maxAllowedBytes: Long = MAX_UPLOAD_BYTES
    ): Result<Unit> {
        val cleanName = fileName.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("نام فایل معتبر نیست."))
        }
        if (sizeBytes <= 0L) {
            return Result.failure(IllegalArgumentException("فایل انتخاب‌شده خالی است."))
        }
        val effectiveMax = maxAllowedBytes.coerceAtLeast(1024L)
        if (sizeBytes > effectiveMax) {
            val maxMb = (effectiveMax / (1024L * 1024L)).coerceAtLeast(1L)
            return Result.failure(IllegalArgumentException("حداکثر حجم مجاز این نوع فایل $maxMb مگابایت است."))
        }
        val ext = cleanName.substringAfterLast('.', "").lowercase()
        if (ext in BLOCKED_EXTENSIONS) {
            return Result.failure(IllegalArgumentException("ارسال فایل‌های اجرایی یا اسکریپتی مجاز نیست."))
        }
        val cleanMime = normalizeMimeType(mimeType, cleanName)
        if (cleanMime in BLOCKED_MIME_PREFIXES_OR_TYPES) {
            return Result.failure(IllegalArgumentException("نوع فایل انتخاب‌شده از نظر امنیتی مجاز نیست."))
        }
        return Result.success(Unit)
    }
}
