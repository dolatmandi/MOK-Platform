package com.example.auth

import android.net.Uri
import android.util.Log
import com.example.data.model.OunBaManAdminReply
import com.example.data.model.OunBaManApplicantContext
import com.example.data.model.OunBaManCallOutcome
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManCityNeedHistoryItem
import com.example.data.model.OunBaManCityNeedStatus
import com.example.data.model.OunBaManCityNeedStatusEvent
import com.example.data.model.OunBaManContentType
import com.example.data.model.OunBaManDashboardSnapshot
import com.example.data.model.OunBaManMediaItem
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
import com.example.data.model.OunBaManParticipationRequest
import com.example.data.model.OunBaManParticipationStatus
import com.example.data.model.OunBaManParticipationStatusEvent
import com.example.data.model.OunBaManPublicationStatus
import com.example.data.model.OunBaManSubmittedNeedItem
import com.example.data.model.OunBaManUrgencyLevel
import com.example.data.model.OunBaManVideoItem
import com.example.data.model.OunBaManViewpoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object OunBaManApiClient {
    private const val TAG = "OunBaManApiClient"

    suspend fun fetchState(
        token: String? = null,
        overrideBaseUrl: String? = null
    ): Result<OunBaManDashboardSnapshot> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "$baseUrl/api/portal/oun-ba-man/state",
            payload = null,
            token = token?.takeIf { it.isNotBlank() }
        ).map { parseSnapshot(it) }
    }

    suspend fun submitComment(
        token: String?,
        authorName: String,
        authorPhone: String,
        title: String,
        statement: String,
        createdAtText: String,
        idempotencyKey: String,
        overrideBaseUrl: String? = null
    ): Result<OunBaManViewpoint> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val payload = JSONObject().apply {
            put("authorName", authorName.trim())
            put("authorPhone", authorPhone.trim())
            put("title", title.trim())
            put("statement", statement.trim())
            put("createdAtText", createdAtText.trim())
            put("idempotencyKey", idempotencyKey.trim())
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/portal/oun-ba-man/comments",
            payload = payload,
            token = token?.takeIf { it.isNotBlank() }
        ).map { obj -> parseComment(obj.optJSONObject("comment") ?: obj) }
    }

    suspend fun moderateComment(
        token: String,
        commentId: String,
        action: String,
        replyText: String = "",
        overrideBaseUrl: String? = null
    ): Result<OunBaManViewpoint> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val payload = JSONObject().apply {
            put("action", action.trim())
            if (replyText.isNotBlank()) put("replyText", replyText.trim())
        }
        AdminAuthClient.requestJson(
            method = "PATCH",
            endpoint = "$baseUrl/api/admin/oun-ba-man/comments/${Uri.encode(commentId.trim())}",
            payload = payload,
            token = token
        ).map { obj -> parseComment(obj.optJSONObject("comment") ?: obj) }
    }

    suspend fun deleteComment(
        token: String,
        commentId: String,
        overrideBaseUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        AdminAuthClient.requestJson(
            method = "DELETE",
            endpoint = "$baseUrl/api/admin/oun-ba-man/comments/${Uri.encode(commentId.trim())}",
            payload = null,
            token = token
        ).map { Unit }
    }

    suspend fun upsertNeed(
        token: String,
        need: OunBaManNeedItem,
        overrideBaseUrl: String? = null
    ): Result<OunBaManNeedItem> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val payload = encodeNeedPayload(need)
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/admin/oun-ba-man/needs",
            payload = payload,
            token = token
        ).map { obj -> parseNeed(obj.optJSONObject("need") ?: obj) }
    }

    suspend fun patchNeed(
        token: String,
        needId: String,
        patch: JSONObject,
        overrideBaseUrl: String? = null
    ): Result<OunBaManNeedItem> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        AdminAuthClient.requestJson(
            method = "PATCH",
            endpoint = "$baseUrl/api/admin/oun-ba-man/needs/${Uri.encode(needId.trim())}",
            payload = patch,
            token = token
        ).map { obj -> parseNeed(obj.optJSONObject("need") ?: obj) }
    }

    data class NeedsPageResult(
        val items: List<OunBaManNeedItem>,
        val total: Int,
        val page: Int,
        val pageSize: Int,
        val totalPages: Int,
        val categories: List<String>,
        val cities: List<String>
    )

    suspend fun fetchNeedsPage(
        token: String? = null,
        query: String = "",
        category: String = "",
        status: String = "ALL",
        urgency: String = "ALL",
        contentType: String = "ALL",
        sort: String = "newest",
        page: Int = 1,
        pageSize: Int = 20,
        overrideBaseUrl: String? = null
    ): Result<NeedsPageResult> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val qs = buildList {
            if (query.isNotBlank()) add("q=${Uri.encode(query.trim())}")
            if (category.isNotBlank() && category != "ALL") add("category=${Uri.encode(category.trim())}")
            if (status.isNotBlank() && status != "ALL") add("status=${Uri.encode(status.trim())}")
            if (urgency.isNotBlank() && urgency != "ALL") add("urgency=${Uri.encode(urgency.trim())}")
            if (contentType.isNotBlank() && contentType != "ALL") add("contentType=${Uri.encode(contentType.trim())}")
            add("sort=${Uri.encode(sort.trim().ifBlank { "newest" })}")
            add("page=$page")
            add("pageSize=$pageSize")
        }.joinToString("&")
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "$baseUrl/api/portal/oun-ba-man/needs?$qs",
            payload = null,
            token = token?.takeIf { it.isNotBlank() }
        ).map { obj ->
            val cats = mutableListOf<String>()
            obj.optJSONArray("categories")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(cats::add)
            }
            val cities = mutableListOf<String>()
            obj.optJSONArray("cities")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(cities::add)
            }
            NeedsPageResult(
                items = parseListSafe(obj.optJSONArray("items"), "items", ::parseNeed),
                total = obj.optInt("total", 0),
                page = obj.optInt("page", 1),
                pageSize = obj.optInt("pageSize", pageSize),
                totalPages = obj.optInt("totalPages", 1),
                categories = cats,
                cities = cities
            )
        }
    }

    suspend fun fetchNeedDetail(
        token: String? = null,
        needId: String,
        trackView: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<OunBaManNeedItem> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "$baseUrl/api/portal/oun-ba-man/needs/${Uri.encode(needId.trim())}?trackView=$trackView",
            payload = null,
            token = token?.takeIf { it.isNotBlank() }
        ).map { obj -> parseNeed(obj.optJSONObject("need") ?: obj) }
    }

    suspend fun deleteNeed(
        token: String,
        needId: String,
        archiveOnly: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val suffix = if (archiveOnly) "?archive=true" else ""
        AdminAuthClient.requestJson(
            method = "DELETE",
            endpoint = "$baseUrl/api/admin/oun-ba-man/needs/${Uri.encode(needId.trim())}$suffix",
            payload = null,
            token = token
        ).map { Unit }
    }

    suspend fun upsertVideo(
        token: String,
        video: OunBaManVideoItem,
        overrideBaseUrl: String? = null
    ): Result<OunBaManVideoItem> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val payload = encodeVideoPayload(video)
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/admin/oun-ba-man/videos",
            payload = payload,
            token = token
        ).map { obj -> parseVideo(obj.optJSONObject("video") ?: obj) }
    }

    suspend fun patchVideo(
        token: String,
        videoId: String,
        patch: JSONObject,
        overrideBaseUrl: String? = null
    ): Result<OunBaManVideoItem> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        AdminAuthClient.requestJson(
            method = "PATCH",
            endpoint = "$baseUrl/api/admin/oun-ba-man/videos/${Uri.encode(videoId.trim())}",
            payload = patch,
            token = token
        ).map { obj -> parseVideo(obj.optJSONObject("video") ?: obj) }
    }

    suspend fun deleteVideo(
        token: String,
        videoId: String,
        overrideBaseUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        AdminAuthClient.requestJson(
            method = "DELETE",
            endpoint = "$baseUrl/api/admin/oun-ba-man/videos/${Uri.encode(videoId.trim())}",
            payload = null,
            token = token
        ).map { Unit }
    }

    suspend fun submitParticipation(
        token: String?,
        needId: String = "",
        videoId: String = "",
        applicantName: String,
        phone: String,
        city: String = "کرمانشاه",
        skillOrPlan: String = "",
        message: String = "",
        createdAtText: String = "",
        idempotencyKey: String,
        overrideBaseUrl: String? = null
    ): Result<OunBaManParticipationRequest> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val payload = JSONObject().apply {
            if (needId.isNotBlank()) put("needId", needId.trim())
            if (videoId.isNotBlank()) put("videoId", videoId.trim())
            put("applicantName", applicantName.trim())
            put("phone", phone.trim())
            put("city", city.trim().ifBlank { "کرمانشاه" })
            put("skillOrPlan", skillOrPlan.trim())
            put("message", message.trim())
            put("createdAtText", createdAtText.trim())
            put("idempotencyKey", idempotencyKey.trim())
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/portal/oun-ba-man/participations",
            payload = payload,
            token = token?.takeIf { it.isNotBlank() }
        ).map { obj -> parseParticipation(obj.optJSONObject("participation") ?: obj) }
    }

    suspend fun updateParticipation(
        token: String,
        participationId: String,
        statusKey: String,
        adminNotes: String,
        assignedSpecialistName: String? = null,
        publicResponse: String? = null,
        callOutcome: String? = null,
        callOutcomeNote: String? = null,
        followUpNote: String? = null,
        overrideBaseUrl: String? = null
    ): Result<OunBaManParticipationRequest> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val payload = JSONObject().apply {
            put("statusKey", statusKey)
            put("internalNotes", adminNotes.trim())
            put("adminNotes", adminNotes.trim())
            if (assignedSpecialistName != null) put("assignedSpecialistName", assignedSpecialistName.trim())
            if (publicResponse != null) put("publicResponse", publicResponse.trim())
            if (!callOutcome.isNullOrBlank()) {
                put("callOutcome", callOutcome.trim())
                if (!callOutcomeNote.isNullOrBlank()) put("callOutcomeNote", callOutcomeNote.trim())
            }
            if (!followUpNote.isNullOrBlank()) put("followUpNote", followUpNote.trim())
        }
        AdminAuthClient.requestJson(
            method = "PATCH",
            endpoint = "$baseUrl/api/admin/oun-ba-man/participations/${Uri.encode(participationId.trim())}",
            payload = payload,
            token = token
        ).map { obj -> parseParticipation(obj.optJSONObject("participation") ?: obj) }
    }

    suspend fun deleteParticipation(
        token: String,
        participationId: String,
        overrideBaseUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        AdminAuthClient.requestJson(
            method = "DELETE",
            endpoint = "$baseUrl/api/admin/oun-ba-man/participations/${Uri.encode(participationId.trim())}",
            payload = null,
            token = token
        ).map { Unit }
    }

    suspend fun submitCityNeed(
        token: String?,
        firstName: String,
        lastName: String,
        phone: String,
        title: String,
        description: String,
        proposedSolution: String,
        createdAtText: String,
        idempotencyKey: String,
        overrideBaseUrl: String? = null
    ): Result<OunBaManSubmittedNeedItem> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val payload = JSONObject().apply {
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            put("phone", phone.trim())
            put("title", title.trim())
            put("description", description.trim())
            put("proposedSolution", proposedSolution.trim())
            put("createdAtText", createdAtText.trim())
            put("idempotencyKey", idempotencyKey.trim())
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/portal/oun-ba-man/city-needs",
            payload = payload,
            token = token?.takeIf { it.isNotBlank() }
        ).map { obj -> parseSubmittedNeed(obj.optJSONObject("need") ?: obj) }
    }

    suspend fun listAdminCityNeeds(
        token: String,
        status: String = "",
        sort: String = "desc",
        overrideBaseUrl: String? = null
    ): Result<List<OunBaManSubmittedNeedItem>> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val query = buildList {
            if (status.isNotBlank()) add("status=${Uri.encode(status.trim())}")
            if (sort.isNotBlank()) add("sort=${Uri.encode(sort.trim())}")
        }.joinToString("&").let { if (it.isNotBlank()) "?$it" else "" }
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "$baseUrl/api/admin/oun-ba-man/city-needs$query",
            payload = null,
            token = token
        ).map { obj -> parseListSafe(obj.optJSONArray("items"), "items", ::parseSubmittedNeed) }
    }

    suspend fun updateAdminCityNeed(
        token: String,
        needId: String,
        statusKey: String,
        adminNotes: String,
        overrideBaseUrl: String? = null
    ): Result<OunBaManSubmittedNeedItem> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val payload = JSONObject().apply {
            put("statusKey", statusKey.trim().uppercase())
            put("adminNotes", adminNotes.trim())
        }
        AdminAuthClient.requestJson(
            method = "PATCH",
            endpoint = "$baseUrl/api/admin/oun-ba-man/city-needs/${Uri.encode(needId.trim())}",
            payload = payload,
            token = token
        ).map { obj -> parseSubmittedNeed(obj.optJSONObject("need") ?: obj) }
    }

    fun encodeSnapshot(snapshot: OunBaManDashboardSnapshot): JSONObject = JSONObject().apply {
        put("comments", JSONArray().apply { snapshot.comments.forEach { put(encodeComment(it)) } })
        put("needs", JSONArray().apply { snapshot.needs.forEach { put(encodeNeedPayload(it)) } })
        put("videos", JSONArray().apply { snapshot.videos.forEach { put(encodeVideoPayload(it)) } })
        put("participations", JSONArray().apply { snapshot.participations.forEach { put(encodeParticipation(it)) } })
        put("submittedNeeds", JSONArray().apply { snapshot.submittedNeeds.forEach { put(encodeSubmittedNeed(it)) } })
        put("totalSubmittedNeedsCount", snapshot.totalSubmittedNeedsCount)
        put("newSubmittedNeedsCount", snapshot.newSubmittedNeedsCount)
        put("totalCommentsCount", snapshot.totalCommentsCount)
        put("hiddenCommentsCount", snapshot.hiddenCommentsCount)
        put("updatedAtMs", snapshot.updatedAtMs)
    }

    fun parseSnapshot(obj: JSONObject): OunBaManDashboardSnapshot {
        val comments = parseListSafe(obj.optJSONArray("comments"), "comments", ::parseComment)
        val needs = parseListSafe(obj.optJSONArray("needs"), "needs", ::parseNeed)
        val videos = parseListSafe(obj.optJSONArray("videos"), "videos", ::parseVideo)
        val participations = parseListSafe(obj.optJSONArray("participations"), "participations", ::parseParticipation)
        val submittedNeeds = parseListSafe(obj.optJSONArray("submittedNeeds"), "submittedNeeds", ::parseSubmittedNeed)
        return OunBaManDashboardSnapshot(
            comments = comments,
            needs = needs,
            videos = videos,
            participations = participations,
            submittedNeeds = submittedNeeds,
            totalSubmittedNeedsCount = obj.optInt("totalSubmittedNeedsCount", submittedNeeds.size),
            newSubmittedNeedsCount = obj.optInt(
                "newSubmittedNeedsCount",
                submittedNeeds.count { it.parsedStatus == OunBaManCityNeedStatus.NEW }
            ),
            totalCommentsCount = obj.optInt("totalCommentsCount", comments.size),
            hiddenCommentsCount = obj.optInt("hiddenCommentsCount", comments.count { it.isHidden }),
            updatedAtMs = obj.optLong("updatedAtMs", 0L)
        )
    }

    private fun <T> parseListSafe(arr: JSONArray?, field: String, parser: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val itemObj = arr.optJSONObject(i) ?: continue
                runCatching { add(parser(itemObj)) }.onFailure { err ->
                    Log.w(TAG, "Skipped malformed optional item in $field[$i]: ${err.message}")
                }
            }
        }
    }

    fun encodeComment(c: OunBaManViewpoint): JSONObject = JSONObject().apply {
        put("id", c.id)
        put("authorUserId", c.authorUserId)
        put("authorName", c.authorName)
        put("authorPhone", c.authorPhone)
        put("title", c.title)
        put("statement", c.statement)
        put("approved", !c.isHidden)
        put("visibility", if (c.isHidden) "HIDDEN" else "VISIBLE")
        put("createdAtText", c.createdAtText)
        put("createdAtMs", c.createdAtMs)
        put("updatedAtMs", c.updatedAtMs)
        c.adminReply?.let { r ->
            put("adminReply", JSONObject().apply {
                put("text", r.text)
                put("adminName", r.adminName)
                put("adminUsername", r.adminUsername)
                put("createdAtMs", r.createdAtMs)
                put("updatedAtMs", r.updatedAtMs)
            })
        }
    }

    fun parseComment(o: JSONObject): OunBaManViewpoint {
        val rawVis = o.optString("visibility", "").trim().uppercase()
        val approved = o.optBoolean("approved", rawVis != "HIDDEN")
        val visibility = if (rawVis == "HIDDEN" || !approved) "HIDDEN" else "VISIBLE"
        val replyObj = o.optJSONObject("adminReply")
        val reply = if (replyObj != null && replyObj.optString("text", "").isNotBlank()) {
            OunBaManAdminReply(
                text = replyObj.optString("text", ""),
                adminName = replyObj.optString("adminName", "مدیریت پویش اون با من"),
                adminUsername = replyObj.optString("adminUsername", ""),
                createdAtMs = replyObj.optLong("createdAtMs", 0L),
                updatedAtMs = replyObj.optLong("updatedAtMs", 0L)
            )
        } else null
        return OunBaManViewpoint(
            id = o.optString("id", "").trim(),
            authorUserId = o.optString("authorUserId", o.optString("author_user_id", "")),
            authorName = o.optString("authorName", o.optString("author_name", "مشارکت‌کننده")),
            authorPhone = o.optString("authorPhone", o.optString("author_phone", "")),
            title = o.optString("title", ""),
            statement = o.optString("statement", ""),
            approved = visibility == "VISIBLE",
            visibility = visibility,
            createdAtText = o.optString("createdAtText", o.optString("created_at_text", "")),
            createdAtMs = o.optLong("createdAtMs", 0L),
            updatedAtMs = o.optLong("updatedAtMs", 0L),
            adminReply = reply
        )
    }

    fun encodeNeedPayload(n: OunBaManNeedItem): JSONObject = JSONObject().apply {
        if (n.id.isNotBlank()) put("id", n.id)
        put("title", n.title)
        put("shortDescription", n.shortDescription)
        put("city", n.city)
        put("category", n.category)
        put("contentType", n.parsedContentType.key)
        put("urgencyLevel", n.parsedUrgencyLevel.key)
        put("publicationStatus", n.parsedPublicationStatus.key)
        put("description", n.description)
        put("requiredSkills", n.requiredSkills)
        put("requiredEquipment", n.requiredEquipment)
        put("opportunities", n.opportunities)
        put("additionalInfo", n.additionalInfo)
        put("participationRequirements", n.participationRequirements)
        put("contactPhone", n.contactPhone)
        put("externalLink", n.externalLink)
        put("coverImageUrl", n.resolvedCoverUrl)
        put("imageUrls", JSONArray().apply { n.imageUrls.forEach { put(it) } })
        if (n.mediaItems.isNotEmpty()) {
            put("mediaItems", JSONArray().apply {
                n.mediaItems.forEachIndexed { idx, m ->
                    put(JSONObject().apply {
                        put("url", m.url)
                        put("caption", m.caption)
                        put("order", idx)
                        put("isFeatured", m.isFeatured)
                    })
                }
            })
        }
        put("videoUrl", n.videoUrl)
        put("videoTitle", n.videoTitle)
        put("videoDescription", n.videoDescription)
        put("videoCoverUrl", n.videoCoverUrl)
        put("promoText", n.promoText)
        put("invitationText", n.invitationText)
        put("linkedNeedId", n.linkedNeedId)
        put("linkedNeedTitle", n.linkedNeedTitle)
        put("isBandRequirement", n.isBandRequirement)
        put("totalCapacity", n.totalCapacity.coerceAtLeast(0))
        put("registeredCount", n.registeredCount.coerceAtLeast(0))
        put("statusKey", n.parsedCampaignStatus.key)
        put("isArchived", n.isArchived)
        put("adminNotes", n.adminNotes)
        put("sortOrder", n.sortOrder)
    }

    fun parseNeed(o: JSONObject): OunBaManNeedItem {
        val rawImages = o.optJSONArray("imageUrls")
        val imageUrls = buildList {
            if (rawImages != null) {
                for (i in 0 until rawImages.length()) {
                    val u = rawImages.optString(i, "").trim()
                    if (u.isNotBlank()) add(u)
                }
            }
        }
        val mediaItems = parseListSafe(o.optJSONArray("mediaItems"), "mediaItems") { m ->
            OunBaManMediaItem(
                url = m.optString("url", "").trim(),
                caption = m.optString("caption", ""),
                order = m.optInt("order", 0),
                isFeatured = m.optBoolean("isFeatured", false)
            )
        }.filter { it.url.isNotBlank() }
        val rawStatus = o.optString("campaignStatusKey", o.optString("statusKey", o.optString("status_key", "ACTIVE")))
        val parsedStatus = OunBaManCampaignStatus.fromKey(rawStatus)
        val active = o.optBoolean("active", parsedStatus != OunBaManCampaignStatus.HIDDEN)
        val cover = o.optString("coverImageUrl", "").ifBlank {
            mediaItems.firstOrNull { it.isFeatured }?.url ?: imageUrls.firstOrNull().orEmpty()
        }
        val rawPubStatus = o.optString("publicationStatus", rawStatus)
        return OunBaManNeedItem(
            id = o.optString("id", "").trim(),
            title = o.optString("title", ""),
            shortDescription = o.optString("shortDescription", ""),
            city = o.optString("city", "کرمانشاه").ifBlank { "کرمانشاه" },
            category = o.optString("category", "نیازمندی موسیقی"),
            contentType = OunBaManContentType.fromKey(o.optString("contentType", "")).key.let { parsedType ->
                if (o.has("contentType")) parsedType
                else when {
                    o.optString("videoUrl", "").isNotBlank() -> OunBaManContentType.VIDEO.key
                    imageUrls.size > 1 || mediaItems.size > 1 -> OunBaManContentType.GALLERY.key
                    cover.isNotBlank() -> OunBaManContentType.IMAGE.key
                    else -> OunBaManContentType.TEXT.key
                }
            },
            urgencyLevel = OunBaManUrgencyLevel.fromKey(o.optString("urgencyLevel", "NORMAL")).key,
            publicationStatus = OunBaManPublicationStatus.fromKey(rawPubStatus).key,
            description = o.optString("description", ""),
            requiredSkills = o.optString("requiredSkills", o.optString("required_skills", "")),
            requiredEquipment = o.optString("requiredEquipment", o.optString("required_equipment", "")),
            opportunities = o.optString("opportunities", ""),
            additionalInfo = o.optString("additionalInfo", o.optString("additional_info", "")),
            participationRequirements = o.optString("participationRequirements", o.optString("participation_requirements", "")),
            contactPhone = o.optString("contactPhone", o.optString("contact_phone", "")),
            externalLink = o.optString("externalLink", o.optString("external_link", "")),
            coverImageUrl = cover,
            mediaItems = mediaItems,
            imageUrls = imageUrls.ifEmpty { mediaItems.map { it.url } },
            videoUrl = o.optString("videoUrl", o.optString("video_url", "")),
            videoTitle = o.optString("videoTitle", o.optString("video_title", "")),
            videoDescription = o.optString("videoDescription", o.optString("video_description", "")),
            videoCoverUrl = o.optString("videoCoverUrl", o.optString("video_cover_url", "")),
            promoText = o.optString("promoText", o.optString("promo_text", "")),
            invitationText = o.optString("invitationText", o.optString("invitation_text", "")),
            linkedNeedId = o.optString("linkedNeedId", o.optString("linked_need_id", "")),
            linkedNeedTitle = o.optString("linkedNeedTitle", o.optString("linked_need_title", "")),
            isBandRequirement = o.optBoolean("isBandRequirement", o.optBoolean("is_band_requirement", false)),
            totalCapacity = o.optInt("totalCapacity", o.optInt("total_capacity", 0)).coerceAtLeast(0),
            registeredCount = o.optInt("registeredCount", o.optInt("registered_count", 0)).coerceAtLeast(0),
            viewCount = o.optLong("viewCount", 0L).coerceAtLeast(0L),
            isArchived = o.optBoolean("isArchived", false),
            campaignStatusKey = if (!active) OunBaManCampaignStatus.HIDDEN.key else parsedStatus.key,
            statusKey = OunBaManNeedStatus.fromKey(o.optString("legacyStatusKey", o.optString("statusKey", "OPEN"))).key,
            responsibleUserId = o.optString("responsibleUserId", ""),
            responsibleName = o.optString("responsibleName", ""),
            responsiblePhone = o.optString("responsiblePhone", ""),
            acceptanceNote = o.optString("acceptanceNote", ""),
            adminNotes = o.optString("adminNotes", ""),
            createdByAdminName = o.optString("createdByAdminName", ""),
            updatedByAdminName = o.optString("updatedByAdminName", ""),
            publishedAtMs = o.optLong("publishedAtMs", 0L),
            sortOrder = o.optLong("sortOrder", 1L),
            active = active && parsedStatus != OunBaManCampaignStatus.HIDDEN,
            createdAtMs = o.optLong("createdAtMs", 0L),
            updatedAtMs = o.optLong("updatedAtMs", 0L)
        )
    }

    fun encodeVideoPayload(v: OunBaManVideoItem): JSONObject = JSONObject().apply {
        if (v.id.isNotBlank()) put("id", v.id)
        put("title", v.title)
        put("description", v.description)
        put("explanatoryText", v.explanatoryText)
        put("promoText", v.promoText)
        put("externalLink", v.externalLink)
        put("contactPhone", v.contactPhone)
        put("videoUrl", v.videoUrl)
        put("thumbnailUrl", v.thumbnailUrl)
        put("mediaType", v.mediaType)
        put("linkedNeedId", v.linkedNeedId)
        put("linkedNeedTitle", v.linkedNeedTitle)
        put("totalCapacity", v.totalCapacity.coerceAtLeast(0))
        put("registeredCount", v.registeredCount.coerceAtLeast(0))
        put("effectiveTotalCapacity", v.effectiveTotalCapacity.coerceAtLeast(0))
        put("effectiveRegisteredCount", v.effectiveRegisteredCount.coerceAtLeast(0))
        put("statusKey", v.parsedStatus.key)
        put("effectiveStatusKey", v.parsedEffectiveStatus.key)
        put("authorName", v.authorName)
        put("publishedAtMs", v.publishedAtMs)
        put("updatedAtMs", v.updatedAtMs)
    }

    fun parseVideo(o: JSONObject): OunBaManVideoItem {
        val status = OunBaManCampaignStatus.fromKey(o.optString("statusKey", "ACTIVE"))
        val effectiveStatus = OunBaManCampaignStatus.fromKey(o.optString("effectiveStatusKey", status.key))
        return OunBaManVideoItem(
            id = o.optString("id", "").trim(),
            title = o.optString("title", ""),
            description = o.optString("description", ""),
            explanatoryText = o.optString("explanatoryText", ""),
            promoText = o.optString("promoText", ""),
            externalLink = o.optString("externalLink", ""),
            contactPhone = o.optString("contactPhone", ""),
            videoUrl = o.optString("videoUrl", ""),
            thumbnailUrl = o.optString("thumbnailUrl", ""),
            mediaType = o.optString("mediaType", "DIRECT_VIDEO").ifBlank { "DIRECT_VIDEO" },
            linkedNeedId = o.optString("linkedNeedId", ""),
            linkedNeedTitle = o.optString("linkedNeedTitle", ""),
            totalCapacity = o.optInt("totalCapacity", 0).coerceAtLeast(0),
            registeredCount = o.optInt("registeredCount", 0).coerceAtLeast(0),
            effectiveTotalCapacity = o.optInt("effectiveTotalCapacity", o.optInt("totalCapacity", 0)).coerceAtLeast(0),
            effectiveRegisteredCount = o.optInt("effectiveRegisteredCount", o.optInt("registeredCount", 0)).coerceAtLeast(0),
            statusKey = status.key,
            effectiveStatusKey = effectiveStatus.key,
            authorName = o.optString("authorName", ""),
            publishedAtMs = o.optLong("publishedAtMs", 0L),
            updatedAtMs = o.optLong("updatedAtMs", 0L)
        )
    }

    fun encodeParticipation(p: OunBaManParticipationRequest): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("targetType", p.targetType)
        put("needId", p.needId)
        put("needTitle", p.needTitle)
        put("videoId", p.videoId)
        put("videoTitle", p.videoTitle)
        put("applicantUserId", p.applicantUserId)
        put("applicantName", p.applicantName)
        put("phone", p.phone)
        put("city", p.city)
        put("skillOrPlan", p.skillOrPlan)
        put("message", p.message)
        put("statusKey", p.parsedStatus.key)
        put("adminNotes", p.adminNotes)
        put("createdAtMs", p.createdAtMs)
        put("createdAtText", p.createdAtText)
        put("updatedAtMs", p.updatedAtMs)
    }

    fun parseParticipation(o: JSONObject): OunBaManParticipationRequest {
        val calls = parseListSafe(o.optJSONArray("callOutcomes"), "callOutcomes") { c ->
            OunBaManCallOutcome(
                outcome = c.optString("outcome", ""),
                note = c.optString("note", ""),
                actorName = c.optString("actorName", ""),
                atMs = c.optLong("atMs", 0L)
            )
        }
        val history = parseListSafe(o.optJSONArray("statusHistory"), "statusHistory") { h ->
            OunBaManParticipationStatusEvent(
                statusKey = h.optString("statusKey", ""),
                note = h.optString("note", ""),
                actorName = h.optString("actorName", ""),
                atMs = h.optLong("atMs", 0L)
            )
        }
        return OunBaManParticipationRequest(
            id = o.optString("id", "").trim(),
            targetType = o.optString("targetType", "CAMPAIGN"),
            needId = o.optString("needId", ""),
            needTitle = o.optString("needTitle", ""),
            videoId = o.optString("videoId", ""),
            videoTitle = o.optString("videoTitle", ""),
            applicantUserId = o.optString("applicantUserId", ""),
            isGuest = o.optBoolean("isGuest", o.optString("applicantUserId", "").isBlank()),
            linkingStatus = o.optString("linkingStatus", ""),
            firstName = o.optString("firstName", ""),
            lastName = o.optString("lastName", ""),
            applicantName = o.optString("applicantName", ""),
            phone = o.optString("phone", ""),
            city = o.optString("city", "کرمانشاه"),
            skillOrPlan = o.optString("skillOrPlan", ""),
            message = o.optString("message", ""),
            statusKey = OunBaManParticipationStatus.fromKey(o.optString("statusKey", "NEW")).key,
            assignedSpecialistId = o.optString("assignedSpecialistId", ""),
            assignedSpecialistName = o.optString("assignedSpecialistName", ""),
            internalNotes = o.optString("internalNotes", ""),
            adminNotes = o.optString("adminNotes", o.optString("internalNotes", "")),
            publicResponse = o.optString("publicResponse", ""),
            callOutcomes = calls,
            statusHistory = history,
            createdAtMs = o.optLong("createdAtMs", 0L),
            createdAtText = o.optString("createdAtText", ""),
            updatedAtMs = o.optLong("updatedAtMs", 0L)
        )
    }

    private fun encodeHistoryList(list: List<OunBaManCityNeedHistoryItem>): JSONArray = JSONArray().apply {
        list.forEach { h ->
            put(JSONObject().apply {
                put("id", h.id)
                put("type", h.type)
                put("title", h.title)
                put("status", h.status)
                put("createdAt", h.createdAt)
            })
        }
    }

    private fun parseHistoryItem(o: JSONObject): OunBaManCityNeedHistoryItem = OunBaManCityNeedHistoryItem(
        id = o.optString("id", ""),
        type = o.optString("type", ""),
        title = o.optString("title", ""),
        status = o.optString("status", ""),
        createdAt = o.optString("createdAt", "")
    )

    fun encodeSubmittedNeed(n: OunBaManSubmittedNeedItem): JSONObject = JSONObject().apply {
        put("id", n.id)
        put("firstName", n.firstName)
        put("lastName", n.lastName)
        put("fullName", n.fullName)
        put("phone", n.phone)
        put("title", n.title)
        put("description", n.description)
        put("proposedSolution", n.proposedSolution)
        put("userId", n.userId)
        put("isGuest", n.isGuest)
        put("statusKey", n.parsedStatus.key)
        put("adminNotes", n.adminNotes)
        put("reviewedByAdminId", n.reviewedByAdminId)
        put("reviewedAtMs", n.reviewedAtMs)
        put("reviewedAtIso", n.reviewedAtIso)
        put("createdAtMs", n.createdAtMs)
        put("createdAtIso", n.createdAtIso)
        put("createdAtText", n.createdAtText)
        put("updatedAtMs", n.updatedAtMs)
        put("statusHistory", JSONArray().apply {
            n.statusHistory.forEach { ev ->
                put(JSONObject().apply {
                    put("statusKey", ev.statusKey)
                    put("note", ev.note)
                    put("actorName", ev.actorName)
                    put("atMs", ev.atMs)
                    put("atIso", ev.atIso)
                })
            }
        })
        put("applicantContext", JSONObject().apply {
            val ctx = n.applicantContext
            put("hasAccount", ctx.hasAccount)
            put("userId", ctx.userId)
            put("fullName", ctx.fullName)
            put("phone", ctx.phone)
            put("city", ctx.city)
            put("primaryInstrument", ctx.primaryInstrument)
            put("registeredAt", ctx.registeredAt)
            put("memberships", encodeHistoryList(ctx.memberships))
            put("participations", encodeHistoryList(ctx.participations))
            put("previousRequests", encodeHistoryList(ctx.previousRequests))
        })
    }

    fun parseSubmittedNeed(o: JSONObject): OunBaManSubmittedNeedItem {
        val ctxObj = o.optJSONObject("applicantContext")
        val applicantContext = if (ctxObj != null) {
            OunBaManApplicantContext(
                hasAccount = ctxObj.optBoolean("hasAccount", false),
                userId = ctxObj.optString("userId", ""),
                fullName = ctxObj.optString("fullName", ""),
                phone = ctxObj.optString("phone", ""),
                city = ctxObj.optString("city", ""),
                primaryInstrument = ctxObj.optString("primaryInstrument", ""),
                registeredAt = ctxObj.optString("registeredAt", ""),
                memberships = parseListSafe(ctxObj.optJSONArray("memberships"), "memberships", ::parseHistoryItem),
                participations = parseListSafe(ctxObj.optJSONArray("participations"), "participations", ::parseHistoryItem),
                previousRequests = parseListSafe(ctxObj.optJSONArray("previousRequests"), "previousRequests", ::parseHistoryItem)
            )
        } else {
            OunBaManApplicantContext()
        }
        val historyEvents = parseListSafe(o.optJSONArray("statusHistory"), "statusHistory") { ev ->
            OunBaManCityNeedStatusEvent(
                statusKey = OunBaManCityNeedStatus.fromKey(ev.optString("statusKey", "NEW")).key,
                note = ev.optString("note", ""),
                actorName = ev.optString("actorName", ""),
                atMs = ev.optLong("atMs", 0L),
                atIso = ev.optString("atIso", "")
            )
        }
        return OunBaManSubmittedNeedItem(
            id = o.optString("id", "").trim(),
            firstName = o.optString("firstName", ""),
            lastName = o.optString("lastName", ""),
            fullName = o.optString("fullName", ""),
            phone = o.optString("phone", ""),
            title = o.optString("title", ""),
            description = o.optString("description", ""),
            proposedSolution = o.optString("proposedSolution", ""),
            userId = o.optString("userId", ""),
            isGuest = o.optBoolean("isGuest", o.optString("userId", "").isBlank()),
            statusKey = OunBaManCityNeedStatus.fromKey(o.optString("statusKey", "NEW")).key,
            adminNotes = o.optString("adminNotes", ""),
            reviewedByAdminId = o.optString("reviewedByAdminId", ""),
            reviewedAtMs = o.optLong("reviewedAtMs", 0L),
            reviewedAtIso = o.optString("reviewedAtIso", ""),
            statusHistory = historyEvents,
            applicantContext = applicantContext,
            createdAtMs = o.optLong("createdAtMs", 0L),
            createdAtIso = o.optString("createdAtIso", ""),
            createdAtText = o.optString("createdAtText", ""),
            updatedAtMs = o.optLong("updatedAtMs", 0L)
        )
    }
}
