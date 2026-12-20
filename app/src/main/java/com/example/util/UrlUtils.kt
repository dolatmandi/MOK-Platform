package com.example.util

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast

object UrlUtils {

    fun crispWebsiteIdOrNull(): String? {
        val raw = com.example.BuildConfig.CRISP_WEBSITE_ID.trim()
        if (raw.isBlank() || raw.equals("NOT_CONFIGURED", ignoreCase = true)) return null
        return raw
    }

    fun isSafeWebUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase()
        return trimmed.startsWith("https://") || trimmed.startsWith("http://")
    }

    fun isSafeUpdateDownloadUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return false
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") ||
            lower.startsWith("data:") ||
            lower.startsWith("vbscript:") ||
            lower.startsWith("file:") ||
            lower.startsWith("content:") ||
            lower.startsWith("intent:")
        ) {
            return false
        }
        if (Regex("^/api/app/releases/[A-Za-z0-9._-]+/download$").matches(trimmed)) {
            return true
        }
        if (lower.startsWith("https://")) return trimmed.length > "https://".length
        return Regex("^http://(5\\.160\\.203\\.192(:\\d+)?|localhost(:\\d+)?|127\\.0\\.0\\.1(:\\d+)?|10\\.0\\.2\\.2(:\\d+)?)(/.*)?$", RegexOption.IGNORE_CASE)
            .matches(trimmed)
    }

    /**
     * Converts standard Aparat URLs (e.g., https://www.aparat.com/v/abc123)
     * into valid Aparat iframe embed URLs.
     */
    fun toAparatEmbedUrl(sourceUrl: String): String {
        val trimmed = sourceUrl.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.contains("/video/video/embed/videohash/")) {
            return trimmed
        }
        val regex = Regex("aparat\\.com/(?:v|video/video/embed/videohash)/([A-Za-z0-9_\\-]+)")
        val match = regex.find(trimmed)
        val hash = match?.groupValues?.getOrNull(1)
        return if (!hash.isNullOrBlank()) {
            "https://www.aparat.com/video/video/embed/videohash/$hash/vt/frame"
        } else {
            trimmed
        }
    }

    fun dialPhone(context: Context, phoneNumber: String) {
        val cleaned = phoneNumber.trim()
        if (cleaned.isBlank()) return
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "امکان باز کردن شماره‌گیر گوشی وجود ندارد.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openExternalBrowser(context: Context, rawUrl: String) {
        val url = rawUrl.trim()
        if (!isSafeWebUrl(url)) {
            Toast.makeText(context, "نشانی لینک معتبر نیست.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "مرورگر مناسب برای باز کردن لینک یافت نشد.", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        if (text.isBlank()) return
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
            Toast.makeText(context, "متن با موفقیت کپی شد.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "امکان کپی متن وجود ندارد.", Toast.LENGTH_SHORT).show()
        }
    }

    private val SUPPORTED_DOWNLOAD_EXTS = setOf(
        "jpg", "jpeg", "png", "webp", "gif",
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "rtf", "txt",
        "mp3", "m4a", "aac", "wav", "ogg",
        "mp4", "mov", "3gp", "mkv", "webm"
    )

    fun downloadMediaUrl(context: Context, rawUrl: String, title: String) {
        downloadAuthenticatedMedia(context = context, rawUrl = rawUrl, title = title, authToken = "")
    }

    fun downloadAuthenticatedMedia(
        context: Context,
        rawUrl: String,
        title: String,
        authToken: String = ""
    ) {
        val url = rawUrl.trim()
        if (!isSafeWebUrl(url)) {
            Toast.makeText(context, "فایل قابل دانلودی برای این پیام ثبت نشده است.", Toast.LENGTH_SHORT).show()
            return
        }
        if (url.contains("aparat.com/v/", ignoreCase = true) || url.contains("aparat.com/video/", ignoreCase = true)) {
            Toast.makeText(context, "برای ویدئوهای آپارات، لینک در مرورگر باز می‌شود.", Toast.LENGTH_SHORT).show()
            openExternalBrowser(context, url)
            return
        }
        try {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            if (dm == null) {
                if (url.contains("/api/portal/media/") && authToken.isNotBlank()) {
                    Toast.makeText(context, "امکان دانلود فایل محافظت‌شده در این دستگاه وجود ندارد.", Toast.LENGTH_SHORT).show()
                } else {
                    openExternalBrowser(context, url)
                }
                return
            }
            val safeName = title.trim()
                .replace(Regex("[^\\p{L}\\p{N}_\\-.]"), "_")
                .take(40)
                .ifBlank { "mok_media" }
            val extFromTitle = title.substringAfterLast('.', "").lowercase().takeIf { it in SUPPORTED_DOWNLOAD_EXTS }
            val extFromUrl = url.substringBefore('?').substringAfterLast('.', "").lowercase().takeIf { it in SUPPORTED_DOWNLOAD_EXTS }
            val ext = extFromUrl ?: extFromTitle ?: "bin"
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(title.ifBlank { "فایل MOK" })
                setDescription("در حال دریافت فایل از سرور MOK")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                if (authToken.isNotBlank() && url.contains("/api/portal/media/")) {
                    addRequestHeader("Authorization", "Bearer $authToken")
                }
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MOK_${safeName}_${System.currentTimeMillis()}.$ext")
            }
            dm.enqueue(request)
            Toast.makeText(context, "دانلود فایل در پوشه Downloads دستگاه آغاز شد.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            if (url.contains("/api/portal/media/") && authToken.isNotBlank()) {
                Toast.makeText(context, "شروع دانلود با خطا مواجه شد. لطفاً مجدداً تلاش کنید.", Toast.LENGTH_SHORT).show()
            } else {
                openExternalBrowser(context, url)
            }
        }
    }

    fun downloadAppUpdate(
        context: Context,
        rawUrl: String,
        title: String,
        versionName: String = ""
    ) {
        val url = rawUrl.trim()
        if (!isSafeUpdateDownloadUrl(url)) {
            Toast.makeText(
                context,
                "نشانی دریافت نسخه جدید معتبر یا ایمن نیست.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        try {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            if (dm == null) {
                openExternalBrowser(context, url)
                return
            }
            val safeVer = versionName.trim()
                .replace(Regex("[^A-Za-z0-9._\\-]"), "_")
                .take(24)
                .ifBlank { "latest" }
            val ext = url.substringBefore('?').substringAfterLast('.', "")
                .lowercase()
                .takeIf { it in setOf("apk", "zip") }
                ?: "apk"
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(title.ifBlank { "به‌روزرسانی برنامه موک $safeVer" })
                setDescription("در حال دریافت نسخه جدید برنامه MOK")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    "MOK_${safeVer}_${System.currentTimeMillis()}.$ext"
                )
            }
            dm.enqueue(request)
            Toast.makeText(
                context,
                "دانلود نسخه جدید در پوشه Downloads آغاز شد. پس از تکمیل دانلود، فایل را از بخش دانلودها باز و نصب را تأیید کنید.",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            openExternalBrowser(context, url)
        }
    }

    fun shareContent(context: Context, title: String, description: String) {
        val shareText = buildString {
            append(title)
            if (description.isNotBlank()) {
                append("\n\n")
                append(description)
            }
            append("\n\nپلتفرم تشکل‌های موسیقی کرمانشاه | MOK")
        }
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            val chooser = Intent.createChooser(sendIntent, "اشتراک‌گذاری در MOK")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (_: Exception) {
            copyToClipboard(context, title, shareText)
        }
    }
}

