package com.example.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CentralMediaModuleSpec(
    val moduleId: String,
    val sectionId: String,
    val subsectionId: String,
    val labelFa: String
)

data class CentralMediaItem(
    val mediaId: String,
    val moduleId: String,
    val sectionId: String,
    val subsectionId: String,
    val uploaderId: String,
    val uploaderName: String,
    val title: String,
    val description: String,
    val tags: List<String>,
    val filePath: String,
    val thumbnailPath: String,
    val mediaType: String,
    val mimeType: String,
    val fileSize: Long,
    val status: String,
    val rejectionReason: String,
    val reviewedBy: String,
    val createdAt: String,
    val updatedAt: String,
    val publishedAt: String
)

data class CentralMediaAuditLog(
    val id: String,
    val mediaId: String,
    val actorUsername: String,
    val action: String,
    val previousStatus: String,
    val newStatus: String,
    val note: String,
    val createdAt: String
)

data class CentralMediaListResult(
    val items: List<CentralMediaItem>,
    val total: Int,
    val statusCounts: Map<String, Int>,
    val modules: List<CentralMediaModuleSpec>
)

object CentralMediaApiClient {
    private const val TIMEOUT_MS = 20_000

    private fun baseUrl(): String = (AdminAuthClient.baseUrlOrNull() ?: AdminAuthClient.DEFAULT_PRIMARY_BACKEND_URL).trimEnd('/')

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun parseItem(obj: JSONObject): CentralMediaItem {
        val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
        val tags = buildList {
            for (i in 0 until tagsArr.length()) {
                val t = tagsArr.optString(i).trim()
                if (t.isNotEmpty()) add(t)
            }
        }
        return CentralMediaItem(
            mediaId = obj.optString("media_id"),
            moduleId = obj.optString("module_id", "mok"),
            sectionId = obj.optString("section_id"),
            subsectionId = obj.optString("subsection_id", "general"),
            uploaderId = obj.optString("uploader_id"),
            uploaderName = obj.optString("uploader_name"),
            title = obj.optString("title"),
            description = obj.optString("description"),
            tags = tags,
            filePath = obj.optString("file_path"),
            thumbnailPath = obj.optString("thumbnail_path"),
            mediaType = obj.optString("media_type", "VIDEO"),
            mimeType = obj.optString("mime_type", "video/mp4"),
            fileSize = obj.optLong("file_size", 0L),
            status = obj.optString("status", "pending"),
            rejectionReason = obj.optString("rejection_reason"),
            reviewedBy = obj.optString("reviewed_by"),
            createdAt = obj.optString("created_at"),
            updatedAt = obj.optString("updated_at"),
            publishedAt = obj.optString("published_at")
        )
    }

    private fun readBody(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    suspend fun fetchAdminCatalog(
        token: String,
        sectionId: String = "",
        subsectionId: String = "",
        status: String = "ALL",
        query: String = ""
    ): Result<CentralMediaListResult> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildList {
                add("status=${enc(status)}")
                add("sort=newest")
                if (sectionId.isNotBlank()) add("section_id=${enc(sectionId)}")
                if (subsectionId.isNotBlank()) add("subsection_id=${enc(subsectionId)}")
                if (query.isNotBlank()) add("q=${enc(query)}")
            }.joinToString("&")
            val conn = (URL("${baseUrl()}/api/admin/media/catalog?$params").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val text = readBody(conn)
            conn.disconnect()
            val json = JSONObject(text.ifBlank { "{}" })
            if (code !in 200..299) {
                throw IllegalStateException(json.optString("message").ifBlank { "خطا در دریافت فهرست رسانه ($code)" })
            }
            val itemsArr = json.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until itemsArr.length()) {
                    itemsArr.optJSONObject(i)?.let { add(parseItem(it)) }
                }
            }
            val countsObj = json.optJSONObject("statusCounts") ?: JSONObject()
            val counts = mapOf(
                "pending" to countsObj.optInt("pending", 0),
                "approved" to countsObj.optInt("approved", 0),
                "published" to countsObj.optInt("published", 0),
                "rejected" to countsObj.optInt("rejected", 0),
                "archived" to countsObj.optInt("archived", 0)
            )
            val modsArr = json.optJSONArray("modules") ?: JSONArray()
            val mods = buildList {
                for (i in 0 until modsArr.length()) {
                    modsArr.optJSONObject(i)?.let { m ->
                        add(
                            CentralMediaModuleSpec(
                                moduleId = m.optString("module_id", "mok"),
                                sectionId = m.optString("section_id"),
                                subsectionId = m.optString("subsection_id", "general"),
                                labelFa = m.optString("label_fa")
                            )
                        )
                    }
                }
            }
            CentralMediaListResult(items, json.optInt("total", items.size), counts, mods)
        }
    }

    suspend fun performModerationAction(
        token: String,
        mediaId: String,
        action: String,
        reason: String = "",
        title: String? = null,
        description: String? = null,
        tags: List<String>? = null
    ): Result<CentralMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("action", action)
                if (reason.isNotBlank()) put("reason", reason)
                if (title != null) put("title", title)
                if (description != null) put("description", description)
                if (tags != null) put("tags", JSONArray(tags))
            }
            val conn = (URL("${baseUrl()}/api/admin/media/catalog/${enc(mediaId)}/action").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val text = readBody(conn)
            conn.disconnect()
            val json = JSONObject(text.ifBlank { "{}" })
            if (code !in 200..299) {
                throw IllegalStateException(json.optString("message").ifBlank { "عملیات ناموفق بود ($code)" })
            }
            parseItem(json.getJSONObject("item"))
        }
    }

    suspend fun fetchAuditHistory(token: String, mediaId: String): Result<List<CentralMediaAuditLog>> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("${baseUrl()}/api/admin/media/catalog/audit-logs?media_id=${enc(mediaId)}").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $token")
            }
            val code = conn.responseCode
            val text = readBody(conn)
            conn.disconnect()
            val json = JSONObject(text.ifBlank { "{}" })
            if (code !in 200..299) {
                throw IllegalStateException(json.optString("message").ifBlank { "خطا در دریافت تاریخچه ($code)" })
            }
            val arr = json.optJSONArray("logs") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { l ->
                        add(
                            CentralMediaAuditLog(
                                id = l.optString("id"),
                                mediaId = l.optString("media_id"),
                                actorUsername = l.optString("actor_username"),
                                action = l.optString("action"),
                                previousStatus = l.optString("previous_status"),
                                newStatus = l.optString("new_status"),
                                note = l.optString("note"),
                                createdAt = l.optString("created_at")
                            )
                        )
                    }
                }
            }
        }
    }
}
