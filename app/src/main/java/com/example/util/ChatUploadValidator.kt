package com.example.util

/**
 * Validates chat attachment uploads against maximum allowed file size and unsafe executable formats.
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
        val cleanMime = mimeType.trim().lowercase().substringBefore(';')
        if (cleanMime in BLOCKED_MIME_PREFIXES_OR_TYPES) {
            return Result.failure(IllegalArgumentException("نوع فایل انتخاب‌شده از نظر امنیتی مجاز نیست."))
        }
        return Result.success(Unit)
    }
}
