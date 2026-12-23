package com.example.auth

import com.example.ui.cms.MokCmsAuditLogEntry
import com.example.ui.cms.MokCmsConfig
import com.example.ui.cms.MokCmsEditableTarget
import com.example.ui.cms.MokCmsKeyNormalizer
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

data class MokCmsPatchResult(
    val cmsConfig: MokCmsConfig?,
    val visibilityStatus: String,
    val updatedBy: String,
    val updatedAt: String,
    val auditEntries: List<MokCmsAuditLogEntry>,
    val saved: Boolean = true
)

data class MokCmsPublicTextsResponse(
    val locale: String,
    val texts: Map<String, String>,
    val count: Int,
    val updatedAtEpochMs: Long,
    val updatedBy: String
)

data class MokCmsRollbackResult(
    val cmsConfig: MokCmsConfig?,
    val contentKey: String,
    val locale: String,
    val previousValue: String?,
    val restoredValue: String?,
    val updatedBy: String,
    val updatedAt: String
)

/**
 * Unified server API client for direct in-app CMS editing & audit logs.
 * Always writes to the single central server config: state.portalConfig.mok_cms_config.
 */
object MokCmsApiClient {

    private fun baseUrl(): String =
        (AdminAuthClient.baseUrlOrNull() ?: AdminAuthClient.DEFAULT_PRIMARY_BACKEND_URL)
            .trimEnd('/')

    private fun openJsonConnection(
        path: String,
        method: String,
        bearerToken: String
    ): HttpURLConnection {
        val conn = URL("${baseUrl()}$path").openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 12_000
        conn.readTimeout = 20_000
        conn.useCaches = false
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
        conn.setRequestProperty("Pragma", "no-cache")
        if (bearerToken.isNotBlank()) {
            conn.setRequestProperty("Authorization", "Bearer $bearerToken")
        }
        if (method == "POST" || method == "PATCH" || method == "PUT") {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        return conn
    }

    private fun readBody(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    suspend fun patchElement(
        token: String,
        target: MokCmsEditableTarget,
        fieldValues: Map<String, String>,
        isHidden: Boolean?,
        restoreAllForComponent: Boolean = false,
        explicitRestoreKeys: Set<String> = emptySet(),
        locale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
    ): Result<MokCmsPatchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedLocale = MokCmsKeyNormalizer.normalizeLocale(locale)
            val normalizedRestoreKeys = explicitRestoreKeys.mapNotNullTo(mutableSetOf()) {
                MokCmsKeyNormalizer.normalizeKey(it)
            }
            val payload = JSONObject().apply {
                put("element_id", target.componentId)
                put("componentId", target.componentId)
                put("module_id", target.scope.moduleId)
                put("section_id", target.scope.sectionId)
                put("subsection_id", target.scope.subsectionId)
                put("screen_id", target.scope.screenId)
                put("element_type", target.scope.elementType)
                if (restoreAllForComponent) {
                    put("restoreAllForComponent", true)
                    put("textKeys", JSONArray().apply {
                        target.fields.forEach { put(it.textKey) }
                    })
                } else {
                    val fieldsArr = JSONArray()
                    target.fields.forEach { spec ->
                        if (fieldValues.containsKey(spec.textKey)) {
                            val value = fieldValues[spec.textKey].orEmpty()
                            val normalizedKey = MokCmsKeyNormalizer.normalizeKey(spec.textKey)
                            val explicitRestore = normalizedKey != null && normalizedKey in normalizedRestoreKeys
                            val matchesDefault = spec.defaultText.isNotEmpty() &&
                                value.trimEnd() == spec.defaultText.trimEnd()
                            fieldsArr.put(
                                JSONObject().apply {
                                    put("textKey", spec.textKey)
                                    put("value", value)
                                    put("defaultValue", spec.defaultText)
                                    put("restoreDefault", explicitRestore || matchesDefault)
                                    put("elementType", spec.role.name)
                                    if (normalizedLocale != MokCmsKeyNormalizer.DEFAULT_LOCALE) {
                                        put("locale", normalizedLocale)
                                    }
                                }
                            )
                        }
                    }
                    if (fieldsArr.length() > 0) {
                        put("fields", fieldsArr)
                    }
                }
                if (isHidden != null && !target.isProtected) {
                    put("isHidden", isHidden)
                    put("visibility_status", if (isHidden) "HIDDEN" else "VISIBLE")
                }
            }

            // Use POST for maximum compatibility with older HttpURLConnection implementations
            // (server explicitly supports both PATCH and POST on /api/admin/cms/element).
            val conn = openJsonConnection("/api/admin/cms/element", "POST", token)
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }
            val code = conn.responseCode
            val raw = readBody(conn)
            val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            if (code !in 200..299) {
                val msg = json.optString("message").ifBlank { "خطا در ذخیره تنظیمات محتوا (کد $code)" }
                throw IllegalStateException(msg)
            }
            val elementObj = json.optJSONObject("element") ?: JSONObject()
            val cmsConfig = MokCmsConfig.fromJson(json.optJSONObject("cmsConfig"))?.let { parsed ->
                if (parsed.locale.isBlank()) parsed.copy(locale = normalizedLocale) else parsed
            }
            val auditArr = json.optJSONArray("auditEntries") ?: JSONArray()
            val audits = (0 until auditArr.length()).mapNotNull { i ->
                parseAuditEntry(auditArr.optJSONObject(i))
            }
            val savedFlag = when {
                json.has("saved") -> json.optBoolean("saved", true)
                json.has("ok") -> json.optBoolean("ok", true)
                else -> true
            }
            MokCmsPatchResult(
                cmsConfig = cmsConfig,
                visibilityStatus = elementObj.optString("visibility_status", "VISIBLE"),
                updatedBy = elementObj.optString("updated_by", ""),
                updatedAt = elementObj.optString("updated_at", ""),
                auditEntries = audits,
                saved = savedFlag
            )
        }
    }

    suspend fun fetchAuditLogs(
        token: String,
        elementId: String = "",
        sectionId: String = "",
        limit: Int = 80
    ): Result<List<MokCmsAuditLogEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildList {
                if (elementId.isNotBlank()) add("element_id=${URLEncoder.encode(elementId, "UTF-8")}")
                if (sectionId.isNotBlank()) add("section_id=${URLEncoder.encode(sectionId, "UTF-8")}")
                add("limit=$limit")
            }.joinToString("&")
            val conn = openJsonConnection("/api/admin/cms/audit-logs?$params", "GET", token)
            val code = conn.responseCode
            val raw = readBody(conn)
            val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            if (code !in 200..299) {
                val msg = json.optString("message").ifBlank { "خطا در دریافت تاریخچه تغییرات (کد $code)" }
                throw IllegalStateException(msg)
            }
            val arr = json.optJSONArray("logs") ?: JSONArray()
            (0 until arr.length()).mapNotNull { parseAuditEntry(arr.optJSONObject(it)) }
        }
    }

    internal fun parsePublicTextsResponse(
        json: JSONObject,
        fallbackLocale: String
    ): MokCmsPublicTextsResponse {
        val respLocale = MokCmsKeyNormalizer.normalizeLocale(
            json.optString("locale", fallbackLocale).ifBlank { fallbackLocale }
        )
        val textsObj = json.optJSONObject("texts") ?: JSONObject()
        val out = LinkedHashMap<String, String>()
        val keys = textsObj.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val cleanKey = MokCmsKeyNormalizer.normalizeKey(rawKey)
            if (cleanKey.isNullOrBlank() || textsObj.isNull(rawKey)) continue
            out[cleanKey] = textsObj.optString(rawKey, "")
        }
        val count = when {
            json.has("count") -> json.optInt("count", out.size)
            json.has("total") -> json.optInt("total", out.size)
            else -> out.size
        }
        return MokCmsPublicTextsResponse(
            locale = respLocale,
            texts = out,
            count = count,
            updatedAtEpochMs = json.optLong("updatedAtEpochMs", 0L),
            updatedBy = json.optString("updatedBy", "")
        )
    }

    suspend fun fetchPublicTextsDetailed(
        locale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
    ): Result<MokCmsPublicTextsResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedLocale = MokCmsKeyNormalizer.normalizeLocale(locale)
            val loc = URLEncoder.encode(normalizedLocale, "UTF-8")
            val conn = openJsonConnection("/api/public/cms/texts?locale=$loc", "GET", "")
            val code = conn.responseCode
            val raw = readBody(conn)
            val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            if (code !in 200..299) {
                val msg = json.optString("message").ifBlank { "خطا در دریافت متون برنامه (کد $code)" }
                throw IllegalStateException(msg)
            }
            parsePublicTextsResponse(json, normalizedLocale)
        }
    }

    suspend fun fetchPublicTexts(
        locale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
    ): Result<Map<String, String>> =
        fetchPublicTextsDetailed(locale).map { it.texts }

    suspend fun upsertTexts(
        token: String,
        items: List<JSONObject>,
        locale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
    ): Result<MokCmsConfig?> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedLocale = MokCmsKeyNormalizer.normalizeLocale(locale)
            val payload = JSONObject().apply {
                put("locale", normalizedLocale)
                put("items", JSONArray().apply { items.forEach { put(it) } })
            }
            val conn = openJsonConnection("/api/admin/cms/texts", "POST", token)
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val raw = readBody(conn)
            val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            if (code !in 200..299) {
                val msg = json.optString("message").ifBlank { "خطا در ذخیره متون (کد $code)" }
                throw IllegalStateException(msg)
            }
            MokCmsConfig.fromJson(json.optJSONObject("cmsConfig"))?.copy(locale = normalizedLocale)
        }
    }

    suspend fun rollbackTextDetailed(
        token: String,
        contentKey: String,
        locale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
    ): Result<MokCmsRollbackResult> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedKey = MokCmsKeyNormalizer.normalizeKey(contentKey)
                ?: throw IllegalArgumentException("کلید متن نامعتبر است.")
            val normalizedLocale = MokCmsKeyNormalizer.normalizeLocale(locale)
            val encodedKey = URLEncoder.encode(normalizedKey, "UTF-8").replace("+", "%20")
            val payload = JSONObject().apply {
                put("locale", normalizedLocale)
            }
            val conn = openJsonConnection("/api/admin/cms/texts/$encodedKey/rollback", "POST", token)
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val raw = readBody(conn)
            val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            if (code !in 200..299) {
                val msg = json.optString("message").ifBlank { "خطا در بازگردانی نسخه قبلی متن (کد $code)" }
                throw IllegalStateException(msg)
            }
            val parsedCfg = MokCmsConfig.fromJson(json.optJSONObject("cmsConfig"))?.copy(locale = normalizedLocale)
            val itemObj = json.optJSONObject("item") ?: json.optJSONObject("text")
            val previousVal = when {
                json.has("previousValue") && !json.isNull("previousValue") -> json.optString("previousValue")
                itemObj != null && itemObj.has("previous_value") && !itemObj.isNull("previous_value") -> itemObj.optString("previous_value")
                else -> null
            }
            val restoredVal = when {
                json.has("restoredValue") && !json.isNull("restoredValue") -> json.optString("restoredValue")
                json.has("value") && !json.isNull("value") -> json.optString("value")
                itemObj != null && itemObj.has("value") && !itemObj.isNull("value") -> itemObj.optString("value")
                itemObj != null && itemObj.has("current_value") && !itemObj.isNull("current_value") -> itemObj.optString("current_value")
                else -> null
            }
            MokCmsRollbackResult(
                cmsConfig = parsedCfg,
                contentKey = normalizedKey,
                locale = normalizedLocale,
                previousValue = previousVal,
                restoredValue = restoredVal,
                updatedBy = json.optString("updatedBy", itemObj?.optString("updated_by", "").orEmpty()),
                updatedAt = json.optString("updatedAt", itemObj?.optString("updated_at", "").orEmpty())
            )
        }
    }

    suspend fun rollbackText(
        token: String,
        contentKey: String,
        locale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
    ): Result<MokCmsConfig?> =
        rollbackTextDetailed(token, contentKey, locale).map { it.cmsConfig }

    private fun parseAuditEntry(obj: JSONObject?): MokCmsAuditLogEntry? {
        if (obj == null) return null
        val id = obj.optString("id").ifBlank { return null }
        return MokCmsAuditLogEntry(
            id = id,
            actorUsername = obj.optString("actor_username"),
            actorRole = obj.optString("actor_role"),
            actorDisplayName = obj.optString("actor_display_name"),
            action = obj.optString("action"),
            moduleId = obj.optString("module_id", "mok"),
            sectionId = obj.optString("section_id", "general"),
            subsectionId = obj.optString("subsection_id", "general"),
            screenId = obj.optString("screen_id", "global"),
            elementId = obj.optString("element_id"),
            textKey = obj.optString("text_key"),
            previousValue = if (obj.isNull("previous_value")) null else obj.optString("previous_value"),
            newValue = if (obj.isNull("new_value")) null else obj.optString("new_value"),
            previousVisibility = if (obj.isNull("previous_visibility")) null else obj.optString("previous_visibility"),
            newVisibility = if (obj.isNull("new_visibility")) null else obj.optString("new_visibility"),
            createdAt = obj.optString("created_at")
        )
    }
}
