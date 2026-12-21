package com.example.auth

import com.example.data.model.CentralRequestAuditEntry
import com.example.data.model.CentralRequestItem
import com.example.data.model.CentralRequestSectionFilter
import com.example.data.model.CentralRequestsPayload
import com.example.data.model.CentralRequestsSummary
import com.example.data.model.FullAdminCategory
import com.example.data.model.FullAdminLiveStats
import com.example.data.model.FullAdminOverviewPayload
import com.example.data.model.FullAdminSubBranch
import com.example.data.model.PageCmsConfig
import com.example.data.model.PageCmsContentCard
import com.example.data.model.PageCmsFormField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

object FullAdminControlApiClient {

    suspend fun fetchCatalog(
        baseUrl: String,
        token: String
    ): Result<FullAdminOverviewPayload> = withContext(Dispatchers.IO) {
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "${baseUrl.trimEnd('/')}/api/admin/full-control/catalog",
            payload = null,
            token = token
        ).map { obj -> parseOverview(obj) }
    }

    suspend fun savePageCms(
        baseUrl: String,
        token: String,
        pageKey: String,
        config: PageCmsConfig
    ): Result<Pair<PageCmsConfig, FullAdminLiveStats>> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("pageKey", pageKey.trim())
            put("config", config.toJson())
        }
        AdminAuthClient.requestJson(
            method = "PUT",
            endpoint = "${baseUrl.trimEnd('/')}/api/admin/full-control/page-cms",
            payload = body,
            token = token
        ).map { obj ->
            val savedCfg = obj.optJSONObject("config")?.let { parsePageCms(it) } ?: config.copy(pageKey = pageKey)
            val stats = obj.optJSONObject("stats")?.let { parseStats(it) } ?: FullAdminLiveStats()
            savedCfg to stats
        }
    }

    suspend fun fetchAllRequests(
        baseUrl: String,
        token: String,
        sectionKey: String = "ALL",
        subBranchKey: String = "",
        requestKind: String = "ALL",
        status: String = "ALL",
        search: String = "",
        sortBy: String = "newest"
    ): Result<CentralRequestsPayload> = withContext(Dispatchers.IO) {
        val qs = buildString {
            append("sectionKey=").append(enc(sectionKey))
            append("&subBranchKey=").append(enc(subBranchKey))
            append("&requestKind=").append(enc(requestKind))
            append("&status=").append(enc(status))
            append("&search=").append(enc(search))
            append("&sortBy=").append(enc(sortBy))
        }
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "${baseUrl.trimEnd('/')}/api/admin/full-control/all-requests?$qs",
            payload = null,
            token = token
        ).map { obj -> parseCentralRequests(obj) }
    }

    suspend fun actOnRequest(
        baseUrl: String,
        token: String,
        sourceType: String,
        sourceId: String,
        action: String,
        status: String = "",
        note: String = "",
        assignedTo: String? = null
    ): Result<CentralRequestAuditEntry> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("sourceType", sourceType.trim())
            put("sourceId", sourceId.trim())
            put("action", action.trim())
            if (status.isNotBlank()) put("status", status.trim())
            put("note", note.trim())
            if (assignedTo != null) put("assignedTo", assignedTo.trim())
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "${baseUrl.trimEnd('/')}/api/admin/full-control/all-requests/action",
            payload = body,
            token = token
        ).map { obj ->
            obj.optJSONObject("auditEntry")?.let { parseAuditEntry(it) } ?: CentralRequestAuditEntry()
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value.trim(), "UTF-8")

    private fun parseOverview(obj: JSONObject): FullAdminOverviewPayload {
        val sections = mutableListOf<FullAdminCategory>()
        val sArr = obj.optJSONArray("sections") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val s = sArr.optJSONObject(i) ?: continue
            val subs = mutableListOf<FullAdminSubBranch>()
            val subArr = s.optJSONArray("subBranches") ?: JSONArray()
            for (j in 0 until subArr.length()) {
                val sb = subArr.optJSONObject(j) ?: continue
                subs.add(
                    FullAdminSubBranch(
                        key = sb.optString("key"),
                        groupFa = sb.optString("groupFa"),
                        titleFa = sb.optString("titleFa"),
                        legacyTileKey = sb.optString("legacyTileKey"),
                        sectionKey = sb.optString("sectionKey"),
                        subFilter = sb.optString("subFilter"),
                        sharedFrom = sb.optString("sharedFrom")
                    )
                )
            }
            sections.add(
                FullAdminCategory(
                    key = s.optString("key"),
                    titleFa = s.optString("titleFa"),
                    iconKey = s.optString("iconKey", "GROUPS"),
                    requiredPermission = s.optString("requiredPermission"),
                    subBranches = subs
                )
            )
        }
        val cmsMap = mutableMapOf<String, PageCmsConfig>()
        val cmsObj = obj.optJSONObject("pageCmsConfigs")
        if (cmsObj != null) {
            val keys = cmsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                cmsObj.optJSONObject(k)?.let { cmsMap[k] = parsePageCms(it) }
            }
        }
        val reqSections = parseSectionFilters(obj.optJSONArray("requestSections"))
        return FullAdminOverviewPayload(
            sections = sections,
            allSectionsCount = obj.optInt("allSectionsCount", sections.size),
            stats = obj.optJSONObject("stats")?.let { parseStats(it) } ?: FullAdminLiveStats(),
            pageCmsConfigs = cmsMap,
            requestSections = reqSections,
            canEditPages = obj.optBoolean("canEditPages", false),
            canEditEvents = obj.optBoolean("canEditEvents", false),
            canManageRequests = obj.optBoolean("canManageRequests", false),
            serverNowMs = obj.optLong("serverNowMs", 0L)
        )
    }

    private fun parseStats(obj: JSONObject): FullAdminLiveStats {
        val bySec = mutableMapOf<String, Int>()
        val bySecObj = obj.optJSONObject("bySection")
        if (bySecObj != null) {
            val keys = bySecObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                bySec[k] = bySecObj.optInt(k, 0)
            }
        }
        return FullAdminLiveStats(
            totalMembers = obj.optInt("totalMembers", 0),
            newRequests = obj.optInt("newRequests", 0),
            reviewingRequests = obj.optInt("reviewingRequests", 0),
            approvedRequests = obj.optInt("approvedRequests", 0),
            rejectedRequests = obj.optInt("rejectedRequests", 0),
            completedRequests = obj.optInt("completedRequests", 0),
            duplicateRequests = obj.optInt("duplicateRequests", 0),
            publishedContentCount = obj.optInt("publishedContentCount", 0),
            activeActivitiesCount = obj.optInt("activeActivitiesCount", 0),
            totalRequests = obj.optInt("totalRequests", 0),
            bySection = bySec
        )
    }

    private fun parsePageCms(obj: JSONObject): PageCmsConfig {
        val btnMap = mutableMapOf<String, String>()
        obj.optJSONObject("buttonLabels")?.let { b ->
            val keys = b.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                btnMap[k] = b.optString(k)
            }
        }
        val metaMap = mutableMapOf<String, String>()
        obj.optJSONObject("extraMeta")?.let { m ->
            val keys = m.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                metaMap[k] = m.optString(k)
            }
        }
        val cards = mutableListOf<PageCmsContentCard>()
        val cArr = obj.optJSONArray("cards") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            val c = cArr.optJSONObject(i) ?: continue
            cards.add(
                PageCmsContentCard(
                    id = c.optString("id"),
                    title = c.optString("title"),
                    subtitle = c.optString("subtitle"),
                    body = c.optString("body"),
                    imageUrl = c.optString("imageUrl"),
                    actionLabel = c.optString("actionLabel"),
                    actionUrl = c.optString("actionUrl"),
                    order = c.optInt("order", i),
                    active = c.optBoolean("active", true)
                )
            )
        }
        val fields = mutableListOf<PageCmsFormField>()
        val fArr = obj.optJSONArray("formFields") ?: JSONArray()
        for (i in 0 until fArr.length()) {
            val f = fArr.optJSONObject(i) ?: continue
            fields.add(
                PageCmsFormField(
                    key = f.optString("key"),
                    label = f.optString("label"),
                    fieldType = f.optString("fieldType", "TEXT"),
                    placeholder = f.optString("placeholder"),
                    required = f.optBoolean("required", false),
                    enabled = f.optBoolean("enabled", true),
                    options = jsonStringList(f.optJSONArray("options")),
                    order = f.optInt("order", i)
                )
            )
        }
        return PageCmsConfig(
            pageKey = obj.optString("pageKey"),
            sectionKey = obj.optString("sectionKey"),
            pageTitle = obj.optString("pageTitle"),
            subtitle = obj.optString("subtitle"),
            description = obj.optString("description"),
            announcementText = obj.optString("announcementText"),
            imageUrl = obj.optString("imageUrl"),
            mediaUrls = jsonStringList(obj.optJSONArray("mediaUrls")),
            buttonLabels = btnMap,
            sectionOrder = jsonStringList(obj.optJSONArray("sectionOrder")),
            disabledSections = jsonStringList(obj.optJSONArray("disabledSections")),
            cards = cards,
            formFields = fields,
            extraMeta = metaMap,
            published = obj.optBoolean("published", true),
            active = obj.optBoolean("active", true),
            updatedAt = obj.optString("updatedAt"),
            updatedBy = obj.optString("updatedBy")
        )
    }

    private fun PageCmsConfig.toJson(): JSONObject = JSONObject().apply {
        put("pageKey", pageKey)
        put("sectionKey", sectionKey)
        put("pageTitle", pageTitle)
        put("subtitle", subtitle)
        put("description", description)
        put("announcementText", announcementText)
        put("imageUrl", imageUrl)
        put("mediaUrls", JSONArray(mediaUrls))
        put("buttonLabels", JSONObject(buttonLabels))
        put("sectionOrder", JSONArray(sectionOrder))
        put("disabledSections", JSONArray(disabledSections))
        put("cards", JSONArray().apply {
            cards.forEachIndexed { idx, c ->
                put(JSONObject().apply {
                    put("id", c.id.ifBlank { "card_${idx + 1}" })
                    put("title", c.title)
                    put("subtitle", c.subtitle)
                    put("body", c.body)
                    put("imageUrl", c.imageUrl)
                    put("actionLabel", c.actionLabel)
                    put("actionUrl", c.actionUrl)
                    put("order", idx)
                    put("active", c.active)
                })
            }
        })
        put("formFields", JSONArray().apply {
            formFields.forEachIndexed { idx, f ->
                put(JSONObject().apply {
                    put("key", f.key.ifBlank { "field_${idx + 1}" })
                    put("label", f.label)
                    put("fieldType", f.fieldType)
                    put("placeholder", f.placeholder)
                    put("required", f.required)
                    put("enabled", f.enabled)
                    put("options", JSONArray(f.options))
                    put("order", idx)
                })
            }
        })
        put("extraMeta", JSONObject(extraMeta))
        put("published", published)
        put("active", active)
    }

    private fun parseCentralRequests(obj: JSONObject): CentralRequestsPayload {
        val records = mutableListOf<CentralRequestItem>()
        val rArr = obj.optJSONArray("records") ?: JSONArray()
        for (i in 0 until rArr.length()) {
            val r = rArr.optJSONObject(i) ?: continue
            val history = mutableListOf<CentralRequestAuditEntry>()
            val hArr = r.optJSONArray("history") ?: JSONArray()
            for (j in 0 until hArr.length()) {
                hArr.optJSONObject(j)?.let { history.add(parseAuditEntry(it)) }
            }
            records.add(
                CentralRequestItem(
                    uid = r.optString("uid"),
                    sourceType = r.optString("sourceType"),
                    sourceId = r.optString("sourceId"),
                    sectionKey = r.optString("sectionKey"),
                    subBranchKey = r.optString("subBranchKey"),
                    requestKind = r.optString("requestKind"),
                    title = r.optString("title"),
                    description = r.optString("description"),
                    firstName = r.optString("firstName"),
                    lastName = r.optString("lastName"),
                    fullName = r.optString("fullName"),
                    phone = r.optString("phone"),
                    status = r.optString("status", "NEW"),
                    rawStatus = r.optString("rawStatus"),
                    assignedTo = r.optString("assignedTo"),
                    adminNote = r.optString("adminNote"),
                    createdAtMs = r.optLong("createdAtMs", 0L),
                    createdAt = r.optString("createdAt"),
                    isDuplicate = r.optBoolean("isDuplicate", false),
                    duplicateCount = r.optInt("duplicateCount", 1),
                    history = history
                )
            )
        }
        val sObj = obj.optJSONObject("summary")
        val bySec = mutableMapOf<String, Int>()
        sObj?.optJSONObject("bySection")?.let { b ->
            val keys = b.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                bySec[k] = b.optInt(k, 0)
            }
        }
        val summary = CentralRequestsSummary(
            total = sObj?.optInt("total", records.size) ?: records.size,
            newCount = sObj?.optInt("newCount", 0) ?: 0,
            reviewingCount = sObj?.optInt("reviewingCount", 0) ?: 0,
            approvedCount = sObj?.optInt("approvedCount", 0) ?: 0,
            rejectedCount = sObj?.optInt("rejectedCount", 0) ?: 0,
            completedCount = sObj?.optInt("completedCount", 0) ?: 0,
            archivedCount = sObj?.optInt("archivedCount", 0) ?: 0,
            duplicateCount = sObj?.optInt("duplicateCount", 0) ?: 0,
            bySection = bySec
        )
        val audits = mutableListOf<CentralRequestAuditEntry>()
        val aArr = obj.optJSONArray("auditLogs") ?: JSONArray()
        for (i in 0 until aArr.length()) {
            aArr.optJSONObject(i)?.let { audits.add(parseAuditEntry(it)) }
        }
        return CentralRequestsPayload(
            records = records,
            totalMatched = obj.optInt("totalMatched", records.size),
            summary = summary,
            sections = parseSectionFilters(obj.optJSONArray("sections")),
            auditLogs = audits,
            serverNowMs = obj.optLong("serverNowMs", 0L)
        )
    }

    private fun parseSectionFilters(arr: JSONArray?): List<CentralRequestSectionFilter> {
        if (arr == null) return emptyList()
        val list = mutableListOf<CentralRequestSectionFilter>()
        for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            list.add(CentralRequestSectionFilter(s.optString("key"), s.optString("titleFa")))
        }
        return list
    }

    private fun parseAuditEntry(obj: JSONObject): CentralRequestAuditEntry = CentralRequestAuditEntry(
        id = obj.optString("id"),
        sourceType = obj.optString("sourceType"),
        sourceId = obj.optString("sourceId"),
        action = obj.optString("action"),
        previousStatus = obj.optString("previousStatus"),
        newStatus = obj.optString("newStatus"),
        note = obj.optString("note"),
        assignedTo = obj.optString("assignedTo"),
        actor = obj.optString("actor"),
        createdAt = obj.optString("createdAt"),
        createdAtMs = obj.optLong("createdAtMs", 0L)
    )

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotBlank()) list.add(s)
        }
        return list
    }
}
