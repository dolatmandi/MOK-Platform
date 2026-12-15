package com.example.chat

import android.util.Base64
import com.example.auth.AdminAuthClient
import com.example.util.ChatUploadValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class ChatMediaUploadManager {

    companion object {
        private const val CHUNKED_THRESHOLD_BYTES = 512 * 1024
        private const val CHUNK_SIZE_BYTES = 256 * 1024

        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString("") { "%02x".format(it) }
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val cancelledTasks = ConcurrentHashMap.newKeySet<String>()
    private val activeUploadSessions = ConcurrentHashMap<String, Pair<String, String>>() // taskId -> (baseUrl, uploadId)

    fun cancelUpload(taskId: String) {
        cancelledTasks.add(taskId)
        activeCalls.remove(taskId)?.cancel()
        val session = activeUploadSessions.remove(taskId)
        if (session != null) {
            val (baseUrl, uploadId) = session
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/api/portal/media/uploads/${URLEncoder.encode(uploadId, "UTF-8")}")
                    .delete()
                    .build()
                client.newCall(req).enqueue(object : okhttp3.Callback {
                    override fun onFailure(call: Call, e: IOException) = Unit
                    override fun onResponse(call: Call, response: okhttp3.Response) = response.close()
                })
            }
        }
    }

    suspend fun uploadMediaWithProgress(
        taskId: String,
        token: String,
        folder: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        roomId: String = "",
        ticketId: String = "",
        idempotencyKey: String = "",
        overrideBaseUrl: String? = null,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        cancelledTasks.remove(taskId)
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        if (bytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("فایل انتخاب‌شده خالی است."))
        }
        val cleanName = fileName.trim().ifBlank { "media.bin" }
        val normalizedMime = ChatUploadValidator.normalizeMimeType(mimeType, cleanName)
        val cleanFolder = folder.trim().ifBlank { "chat" }
        val sha256 = sha256Hex(bytes)
        val resolvedIdemKey = idempotencyKey.trim().ifBlank {
            "${sha256.take(24)}_${bytes.size}_${roomId.trim().ifBlank { ticketId.trim().ifBlank { cleanFolder } }}"
        }

        if (bytes.size > CHUNKED_THRESHOLD_BYTES) {
            val chunked = uploadChunked(
                taskId = taskId,
                baseUrl = baseUrl,
                token = token,
                folder = cleanFolder,
                fileName = cleanName,
                mimeType = normalizedMime,
                bytes = bytes,
                sha256 = sha256,
                roomId = roomId.trim(),
                ticketId = ticketId.trim(),
                idempotencyKey = resolvedIdemKey,
                onProgress = onProgress
            )
            if (chunked != null) {
                return@withContext chunked
            }
        }

        uploadSingleRequest(
            taskId = taskId,
            baseUrl = baseUrl,
            token = token,
            folder = cleanFolder,
            fileName = cleanName,
            mimeType = normalizedMime,
            bytes = bytes,
            sha256 = sha256,
            roomId = roomId.trim(),
            ticketId = ticketId.trim(),
            idempotencyKey = resolvedIdemKey,
            onProgress = onProgress
        )
    }

    /**
     * Returns null only when server does not support chunked endpoints (HTTP 404), allowing transparent fallback.
     */
    private fun uploadChunked(
        taskId: String,
        baseUrl: String,
        token: String,
        folder: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        sha256: String,
        roomId: String,
        ticketId: String,
        idempotencyKey: String,
        onProgress: (Float) -> Unit
    ): Result<String>? {
        val initJson = JSONObject().apply {
            put("folder", folder)
            put("fileName", fileName)
            put("mimeType", mimeType)
            put("totalBytes", bytes.size.toLong())
            put("expectedSha256", sha256)
            put("idempotencyKey", idempotencyKey)
            if (roomId.isNotBlank()) put("roomId", roomId)
            if (ticketId.isNotBlank()) put("ticketId", ticketId)
        }
        val initReq = Request.Builder()
            .url("$baseUrl/api/portal/media/uploads/init")
            .post(initJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()

        val initCall = client.newCall(initReq)
        activeCalls[taskId] = initCall
        var uploadId = ""
        try {
            initCall.execute().use { resp ->
                if (resp.code == 404) {
                    return null
                }
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful) {
                    val msg = json?.optString("message", "").orEmpty()
                        .ifBlank { "خطا در آغاز بارگذاری فایل (کد ${resp.code})" }
                    return Result.failure(IllegalStateException(msg))
                }
                if (json?.optBoolean("deduplicated", false) == true) {
                    val existingMedia = json.optJSONObject("media")
                    val existingUrl = existingMedia?.optString("url", "").orEmpty()
                    if (existingUrl.isNotBlank()) {
                        onProgress(1f)
                        return Result.success(AdminAuthClient.resolveServerMediaUrl(existingUrl, baseUrl))
                    }
                }
                uploadId = json?.optString("uploadId", "").orEmpty()
                if (uploadId.isBlank()) {
                    return Result.failure(IllegalStateException("شناسه بارگذاری از سرور دریافت نشد."))
                }
            }
            activeUploadSessions[taskId] = baseUrl to uploadId

            var offset = 0
            while (offset < bytes.size) {
                if (cancelledTasks.contains(taskId)) {
                    return Result.failure(UploadCancelledException())
                }
                val count = minOf(CHUNK_SIZE_BYTES, bytes.size - offset)
                val chunkBytes = bytes.copyOfRange(offset, offset + count)
                val chunkReq = Request.Builder()
                    .url("$baseUrl/api/portal/media/uploads/${URLEncoder.encode(uploadId, "UTF-8")}/chunk?offset=$offset")
                    .put(chunkBytes.toRequestBody("application/octet-stream".toMediaType()))
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .header("X-Chunk-Offset", offset.toString())
                    .build()
                val chunkCall = client.newCall(chunkReq)
                activeCalls[taskId] = chunkCall
                chunkCall.execute().use { chunkResp ->
                    val raw = chunkResp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (!chunkResp.isSuccessful) {
                        val msg = json?.optString("message", "").orEmpty()
                            .ifBlank { "خطا در ارسال قطعه فایل (کد ${chunkResp.code})" }
                        return Result.failure(IllegalStateException(msg))
                    }
                }
                offset += count
                onProgress((0.05f + 0.89f * (offset.toFloat() / bytes.size.toFloat())).coerceIn(0.05f, 0.94f))
            }

            if (cancelledTasks.contains(taskId)) {
                return Result.failure(UploadCancelledException())
            }

            val finBody = JSONObject().apply {
                put("expectedSha256", sha256)
                put("idempotencyKey", idempotencyKey)
                if (roomId.isNotBlank()) put("roomId", roomId)
                if (ticketId.isNotBlank()) put("ticketId", ticketId)
            }
            val finReq = Request.Builder()
                .url("$baseUrl/api/portal/media/uploads/${URLEncoder.encode(uploadId, "UTF-8")}/complete")
                .post(finBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .build()
            val finCall = client.newCall(finReq)
            activeCalls[taskId] = finCall
            finCall.execute().use { finResp ->
                val raw = finResp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!finResp.isSuccessful) {
                    val msg = json?.optString("message", "").orEmpty()
                        .ifBlank { "تأیید نهایی فایل روی سرور ناموفق بود (کد ${finResp.code})" }
                    return Result.failure(IllegalStateException(msg))
                }
                val rawUrl = json?.optString("url", "").orEmpty()
                if (rawUrl.isBlank()) {
                    return Result.failure(IllegalStateException("نشانی فایل ذخیره‌شده از سرور دریافت نشد."))
                }
                onProgress(1f)
                return Result.success(AdminAuthClient.resolveServerMediaUrl(rawUrl, baseUrl))
            }
        } catch (e: IOException) {
            return if (cancelledTasks.contains(taskId) || activeCalls[taskId]?.isCanceled() == true) {
                Result.failure(UploadCancelledException())
            } else {
                Result.failure(IllegalStateException("خطای شبکه هنگام ارسال فایل: ${e.message ?: "اتصال برقرار نشد"}"))
            }
        } finally {
            activeCalls.remove(taskId)
            activeUploadSessions.remove(taskId)
            cancelledTasks.remove(taskId)
        }
    }

    private fun uploadSingleRequest(
        taskId: String,
        baseUrl: String,
        token: String,
        folder: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        sha256: String,
        roomId: String,
        ticketId: String,
        idempotencyKey: String,
        onProgress: (Float) -> Unit
    ): Result<String> {
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val jsonPayload = JSONObject().apply {
            put("folder", folder)
            put("fileName", fileName)
            put("mimeType", mimeType)
            put("base64Data", encoded)
            put("expectedSha256", sha256)
            put("idempotencyKey", idempotencyKey)
            if (roomId.isNotBlank()) put("roomId", roomId)
            if (ticketId.isNotBlank()) put("ticketId", ticketId)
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
                    return Result.failure(IllegalStateException(msg))
                }
                val rawUrl = json?.optString("url", "").orEmpty()
                if (rawUrl.isBlank()) {
                    return Result.failure(IllegalStateException("نشانی فایل از سرور دریافت نشد."))
                }
                onProgress(1f)
                return Result.success(AdminAuthClient.resolveServerMediaUrl(rawUrl, baseUrl))
            }
        } catch (e: IOException) {
            return if (cancelledTasks.contains(taskId) || call.isCanceled()) {
                Result.failure(UploadCancelledException())
            } else {
                Result.failure(IllegalStateException("خطای شبکه هنگام ارسال فایل: ${e.message ?: "اتصال برقرار نشد"}"))
            }
        } finally {
            activeCalls.remove(taskId)
            cancelledTasks.remove(taskId)
        }
    }
}

class UploadCancelledException : IllegalStateException("بارگذاری فایل لغو شد.")
