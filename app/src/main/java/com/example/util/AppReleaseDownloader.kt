package com.example.util

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.example.BuildConfig
import com.example.data.model.ReleaseDownloadPhase
import com.example.data.model.ReleaseDownloadProgressState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Play-Policy & Creator-Program compliant release downloader:
 * - Downloads strictly over safe HTTPS or official MOK server URL.
 * - Streams to a temp .part file with real byte-level progress.
 * - Verifies exact byte size and SHA-256 digest before moving to Downloads.
 * - Never requests REQUEST_INSTALL_PACKAGES or executes dynamic code.
 * - Hands control to the system Downloads screen for explicit user confirmation.
 */
object AppReleaseDownloader {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun resolveSafeReleaseUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return ""
        if (clean.startsWith("/api/app/releases/")) {
            val base = com.example.auth.AdminAuthClient.baseUrlOrNull()
            return if (!base.isNullOrBlank()) "$base$clean" else ""
        }
        return if (UrlUtils.isSafeUpdateDownloadUrl(clean)) clean else ""
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun downloadAndVerify(
        context: Context,
        rawUrl: String,
        fileName: String,
        expectedSizeBytes: Long,
        expectedSha256: String,
        onProgress: (ReleaseDownloadProgressState) -> Unit
    ): Result<ReleaseDownloadProgressState> = withContext(Dispatchers.IO) {
        val resolvedUrl = resolveSafeReleaseUrl(rawUrl)
        if (resolvedUrl.isBlank()) {
            val msg = "نشانی دریافت نسخه جدید از سرور ایمن یا معتبر نیست."
            onProgress(ReleaseDownloadProgressState(phase = ReleaseDownloadPhase.FAILED, errorMessage = msg))
            return@withContext Result.failure(IllegalArgumentException(msg))
        }

        val safeName = fileName.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80)
            .ifBlank { "mok-release.apk" }
        val tempFile = File(context.cacheDir, "mok_update_${System.currentTimeMillis()}.part")

        try {
            onProgress(
                ReleaseDownloadProgressState(
                    phase = ReleaseDownloadPhase.DOWNLOADING,
                    bytesDownloaded = 0L,
                    totalBytes = expectedSizeBytes.coerceAtLeast(0L)
                )
            )
            val request = Request.Builder().url(resolvedUrl).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val msg = "خطای سرور هنگام دریافت نسخه جدید (کد ${response.code})."
                    onProgress(ReleaseDownloadProgressState(phase = ReleaseDownloadPhase.FAILED, errorMessage = msg))
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("پاسخ سرور فاقد فایل نسخه است."))
                val headerTotal = body.contentLength().takeIf { it > 0L } ?: expectedSizeBytes.coerceAtLeast(0L)
                val headerSha = response.header("X-Content-SHA256").orEmpty().trim().lowercase()
                val shaToVerify = expectedSha256.trim().lowercase().ifBlank { headerSha }

                var downloaded = 0L
                var lastEmitMs = 0L
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 120L || (headerTotal > 0L && downloaded >= headerTotal)) {
                                lastEmitMs = now
                                onProgress(
                                    ReleaseDownloadProgressState(
                                        phase = ReleaseDownloadPhase.DOWNLOADING,
                                        bytesDownloaded = downloaded,
                                        totalBytes = headerTotal
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                // 1. Verify exact byte count when known
                onProgress(
                    ReleaseDownloadProgressState(
                        phase = ReleaseDownloadPhase.VERIFYING,
                        bytesDownloaded = downloaded,
                        totalBytes = headerTotal
                    )
                )
                if (expectedSizeBytes > 0L && downloaded != expectedSizeBytes) {
                    tempFile.delete()
                    val msg = "دریافت فایل ناقص است (حجم فایل با مشخصات سرور مطابقت ندارد)."
                    onProgress(ReleaseDownloadProgressState(phase = ReleaseDownloadPhase.FAILED, errorMessage = msg))
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                // 2. Verify SHA-256 integrity
                val computedSha = computeFileSha256(tempFile)
                if (shaToVerify.isNotBlank() && computedSha != shaToVerify) {
                    tempFile.delete()
                    val msg = "عدم تطابق امضای امنیتی SHA-256. فایل ناقص یا تغییریافته حذف شد."
                    onProgress(ReleaseDownloadProgressState(phase = ReleaseDownloadPhase.FAILED, errorMessage = msg))
                    return@withContext Result.failure(SecurityException(msg))
                }

                // 3. Save verified file atomically into user Downloads (zero storage permission on API 29+)
                val savedLabel = saveVerifiedFileToDownloads(context, tempFile, safeName)
                tempFile.delete()

                val finalState = ReleaseDownloadProgressState(
                    phase = ReleaseDownloadPhase.VERIFIED_READY,
                    bytesDownloaded = downloaded,
                    totalBytes = downloaded,
                    verifiedSha256 = computedSha,
                    savedFileLabel = savedLabel
                )
                onProgress(finalState)
                Result.success(finalState)
            }
        } catch (err: Exception) {
            tempFile.delete()
            val msg = err.localizedMessage?.take(160) ?: "خطا در دریافت یا بررسی فایل نسخه جدید."
            onProgress(ReleaseDownloadProgressState(phase = ReleaseDownloadPhase.FAILED, errorMessage = msg))
            Result.failure(err)
        }
    }

    private fun saveVerifiedFileToDownloads(context: Context, source: File, fileName: String): String {
        val mime = if (fileName.endsWith(".apk", ignoreCase = true)) {
            "application/vnd.android.package-archive"
        } else {
            "application/octet-stream"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(source).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                return "Downloads/$fileName"
            }
        }
        // Fallback: app-specific external Downloads (zero permission required on API 24–28)
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val dest = File(dir, fileName)
        FileInputStream(source).use { input ->
            FileOutputStream(dest).use { out -> input.copyTo(out) }
        }
        return dest.name
    }

    /**
     * Opens the system Downloads view using a zero-permission standard Android Intent
     * so the user can review and confirm installation using OS controls.
     */
    fun openSystemDownloads(context: Context) {
        try {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "فایل تأیید‌شده در پوشه Downloads دستگاه ذخیره شده است.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
