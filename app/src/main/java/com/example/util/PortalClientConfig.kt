package com.example.util

import com.example.BuildConfig

object PortalClientConfig {

    private const val MAX_CHAT_UPLOAD_BYTES = 52_428_800L // 50 MiB

    private val placeholderTokens = setOf(
        "",
        "null",
        "not_configured",
        "your_api_key_here",
        "changeme"
    )

    private val blockedChatExtensions = setOf(
        "apk", "sh", "bash", "zsh", "exe", "bat", "cmd", "msi", "dex", "jar",
        "so", "dll", "com", "scr", "vbs", "ps1", "js", "mjs", "cjs", "php", "py", "rb"
    )

    private fun cleanValue(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.lowercase() in placeholderTokens) return null
        return trimmed
    }

    fun crispWebsiteIdOrNull(): String? {
        return cleanValue(BuildConfig.CRISP_WEBSITE_ID)
    }

    fun validateChatUploadFile(
        fileName: String,
        sizeBytes: Long,
        mimeType: String
    ): Result<Unit> {
        val cleanName = fileName.trim()
        val cleanMime = mimeType.trim().lowercase()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("نام فایل پیوست معتبر نیست."))
        }
        if (sizeBytes <= 0L) {
            return Result.failure(IllegalArgumentException("فایل انتخاب‌شده خالی است."))
        }
        if (sizeBytes > MAX_CHAT_UPLOAD_BYTES) {
            return Result.failure(IllegalArgumentException("حجم فایل پیوست نباید بیشتر از ۵۰ مگابایت باشد."))
        }
        val ext = cleanName.substringAfterLast('.', "").lowercase()
        if (ext in blockedChatExtensions ||
            cleanMime.contains("android.package-archive") ||
            cleanMime.contains("x-sh") ||
            cleanMime.contains("x-msdownload") ||
            cleanMime.contains("x-executable")
        ) {
            return Result.failure(IllegalArgumentException("ارسال فایل‌های اجرایی یا اسکریپت در تالار گفتگو مجاز نیست."))
        }
        return Result.success(Unit)
    }
}
