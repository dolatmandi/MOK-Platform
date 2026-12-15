package com.example.chat

import android.util.Base64
import com.example.auth.AdminAuthClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class ChatMediaUploadManager {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val activeCalls = ConcurrentHashMap<String, Call>()

    fun cancelUpload(taskId: String) {
        activeCalls.remove(taskId)?.cancel()
    }

    suspend fun uploadMediaWithProgress(
        taskId: String,
        token: String,
        folder: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        roomId: String = "",
        overrideBaseUrl: String? = null,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        if (bytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("فایل انتخاب‌شده خالی است."))
        }

        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val jsonPayload = JSONObject().apply {
            put("folder", folder.trim().ifBlank { "chat" })
            put("fileName", fileName.trim().ifBlank { "media.bin" })
            put("mimeType", mimeType.trim().ifBlank { "application/octet-stream" })
            put("base64Data", encoded)
            if (roomId.isNotBlank()) put("roomId", roomId.trim())
        }.toString().toByteArray(Charsets.UTF_8)

        val requestBody = object : RequestBody() {
            override fun contentType() = "application/json; charset=utf-8".toMediaType()
            override fun contentLength(): Long = jsonPayload.size.toLong()

            override fun writeTo(sink: BufferedSink) {
                val total = jsonPayload.size.toLong().coerceAtLeast(1L)
                var offset = 0
                val chunkSize = 16 * 1024
                while (offset < jsonPayload.size) {
                    val count = minOf(chunkSize, jsonPayload.size - offset)
                    sink.write(jsonPayload, offset, count)
                    offset += count
                    val ratio = (offset.toFloat() / total.toFloat()).coerceIn(0f, 0.96f)
                    onProgress(ratio)
                }
                sink.flush()
            }
        }

        val request = Request.Builder()
            .url("$baseUrl/api/portal/media/upload")
            .post(requestBody)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()

        val call = client.newCall(request)
        activeCalls[taskId] = call
        try {
            val response = call.execute()
            response.use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!resp.isSuccessful) {
                    val msg = json?.optString("message", "").orEmpty()
                        .ifBlank { "خطا در بارگذاری فایل (کد ${resp.code})" }
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val rawUrl = json?.optString("url", "").orEmpty()
                if (rawUrl.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("نشانی فایل از سرور دریافت نشد."))
                }
                onProgress(1f)
                Result.success(AdminAuthClient.resolveServerMediaUrl(rawUrl, baseUrl))
            }
        } catch (e: IOException) {
            if (call.isCanceled()) {
                Result.failure(UploadCancelledException())
            } else {
                Result.failure(IllegalStateException("خطای شبکه هنگام ارسال فایل: ${e.message ?: "اتصال برقرار نشد"}"))
            }
        } finally {
            activeCalls.remove(taskId)
        }
    }
}

class UploadCancelledException : IllegalStateException("بارگذاری فایل لغو شد.")
