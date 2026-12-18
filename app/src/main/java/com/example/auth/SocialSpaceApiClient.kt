package com.example.auth

import com.example.data.mapper.SocialSpaceJsonMappers
import com.example.data.model.SocialSpaceAnnouncement
import com.example.data.model.SocialSpaceExclusiveItem
import com.example.data.model.SocialSpaceMediaBundle
import com.example.data.model.SocialSpaceMembersBundle
import com.example.data.model.SocialSpaceOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object SocialSpaceApiClient {

    private fun enc(segment: String): String =
        URLEncoder.encode(segment.trim(), StandardCharsets.UTF_8.name()).replace("+", "%20")

    private fun baseEndpoint(sectionType: String, sectionId: String, overrideBaseUrl: String? = null): Pair<String, String>? {
        val base = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)?.trimEnd('/') ?: return null
        return base to "$base/api/social-spaces/${enc(sectionType)}/${enc(sectionId)}"
    }

    private fun notConfigured(): Result<Nothing> =
        Result.failure(IllegalStateException("نشانی سرور مدیریت تنظیم نشده است."))

    suspend fun getOverview(
        token: String?,
        sectionType: String,
        sectionId: String,
        overrideBaseUrl: String? = null
    ): Result<SocialSpaceOverview> = withContext(Dispatchers.IO) {
        val (base, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("GET", "$root/overview", null, token).map {
            SocialSpaceJsonMappers.mapOverview(it, base)
        }
    }

    suspend fun updateInfo(
        token: String,
        sectionType: String,
        sectionId: String,
        patch: JSONObject,
        overrideBaseUrl: String? = null
    ): Result<SocialSpaceOverview> = withContext(Dispatchers.IO) {
        val (base, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("PATCH", "$root/info", patch, token).map {
            SocialSpaceJsonMappers.mapOverview(it, base)
        }
    }

    suspend fun joinOrRequest(
        token: String,
        sectionType: String,
        sectionId: String,
        sectionTitle: String = "",
        note: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            if (sectionTitle.isNotBlank()) put("sectionTitle", sectionTitle)
            if (note.isNotBlank()) put("note", note)
        }
        AdminAuthClient.requestJson("POST", "$root/join", body, token)
    }

    suspend fun leave(
        token: String,
        sectionType: String,
        sectionId: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            if (reason.isNotBlank()) put("reason", reason)
        }
        AdminAuthClient.requestJson("POST", "$root/leave", body, token)
    }

    suspend fun listMembers(
        token: String?,
        sectionType: String,
        sectionId: String,
        query: String = "",
        filter: String = "ALL",
        overrideBaseUrl: String? = null
    ): Result<SocialSpaceMembersBundle> = withContext(Dispatchers.IO) {
        val (base, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val qs = buildList {
            if (query.isNotBlank()) add("q=${enc(query)}")
            if (filter.isNotBlank() && filter != "ALL") add("filter=${enc(filter)}")
        }.joinToString("&")
        val url = if (qs.isNotEmpty()) "$root/members?$qs" else "$root/members"
        AdminAuthClient.requestJson("GET", url, null, token).map {
            SocialSpaceJsonMappers.mapMembersBundle(it, base)
        }
    }

    suspend fun updateMemberRole(
        token: String,
        sectionType: String,
        sectionId: String,
        targetUserId: String,
        roleWireValue: String,
        customTitle: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            put("role", roleWireValue)
            put("customTitle", customTitle)
        }
        AdminAuthClient.requestJson("PATCH", "$root/members/${enc(targetUserId)}/role", body, token)
    }

    suspend fun removeMember(
        token: String,
        sectionType: String,
        sectionId: String,
        targetUserId: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            if (reason.isNotBlank()) put("reason", reason)
        }
        AdminAuthClient.requestJson("POST", "$root/members/${enc(targetUserId)}/remove", body, token)
    }

    suspend fun setMemberBlock(
        token: String,
        sectionType: String,
        sectionId: String,
        targetUserId: String,
        blocked: Boolean,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            put("blocked", blocked)
            if (reason.isNotBlank()) put("reason", reason)
        }
        AdminAuthClient.requestJson("POST", "$root/members/${enc(targetUserId)}/block", body, token)
    }

    suspend fun reviewMembershipRequest(
        token: String,
        sectionType: String,
        sectionId: String,
        membershipId: String,
        action: String,
        note: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            put("action", action)
            if (note.isNotBlank()) put("note", note)
        }
        AdminAuthClient.requestJson("POST", "$root/memberships/${enc(membershipId)}/review", body, token)
    }

    suspend fun listAnnouncements(
        token: String?,
        sectionType: String,
        sectionId: String,
        overrideBaseUrl: String? = null
    ): Result<List<SocialSpaceAnnouncement>> = withContext(Dispatchers.IO) {
        val (base, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("GET", "$root/announcements", null, token).map {
            SocialSpaceJsonMappers.mapAnnouncements(it, base)
        }
    }

    suspend fun createAnnouncement(
        token: String,
        sectionType: String,
        sectionId: String,
        title: String,
        body: String,
        attachmentUrl: String = "",
        attachmentName: String = "",
        attachmentMime: String = "",
        isPinned: Boolean = false,
        alsoPostToChat: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<SocialSpaceAnnouncement> = withContext(Dispatchers.IO) {
        val (base, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val payload = JSONObject().apply {
            put("title", title)
            put("body", body)
            if (attachmentUrl.isNotBlank()) put("attachmentUrl", attachmentUrl)
            if (attachmentName.isNotBlank()) put("attachmentName", attachmentName)
            if (attachmentMime.isNotBlank()) put("attachmentMime", attachmentMime)
            put("isPinned", isPinned)
            put("alsoPostToChat", alsoPostToChat)
        }
        AdminAuthClient.requestJson("POST", "$root/announcements", payload, token).map {
            SocialSpaceJsonMappers.mapAnnouncementItem(it.optJSONObject("announcement") ?: it, base)
        }
    }

    suspend fun updateAnnouncement(
        token: String,
        sectionType: String,
        sectionId: String,
        announcementId: String,
        patch: JSONObject,
        overrideBaseUrl: String? = null
    ): Result<SocialSpaceAnnouncement> = withContext(Dispatchers.IO) {
        val (base, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("PATCH", "$root/announcements/${enc(announcementId)}", patch, token).map {
            SocialSpaceJsonMappers.mapAnnouncementItem(it.optJSONObject("announcement") ?: it, base)
        }
    }

    suspend fun deleteAnnouncement(
        token: String,
        sectionType: String,
        sectionId: String,
        announcementId: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("DELETE", "$root/announcements/${enc(announcementId)}", null, token)
    }

    suspend fun listContent(
        token: String?,
        sectionType: String,
        sectionId: String,
        overrideBaseUrl: String? = null
    ): Result<Pair<List<SocialSpaceExclusiveItem>, Int>> = withContext(Dispatchers.IO) {
        val (base, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("GET", "$root/content", null, token).map {
            SocialSpaceJsonMappers.mapExclusiveContent(it, base)
        }
    }

    suspend fun createContent(
        token: String,
        sectionType: String,
        sectionId: String,
        title: String,
        body: String = "",
        contentType: String = "POST",
        mediaUrl: String = "",
        fileName: String = "",
        fileMime: String = "",
        membersOnly: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val payload = JSONObject().apply {
            put("title", title)
            put("body", body)
            put("contentType", contentType)
            if (mediaUrl.isNotBlank()) put("mediaUrl", mediaUrl)
            if (fileName.isNotBlank()) put("fileName", fileName)
            if (fileMime.isNotBlank()) put("fileMime", fileMime)
            put("membersOnly", membersOnly)
        }
        AdminAuthClient.requestJson("POST", "$root/content", payload, token)
    }

    suspend fun deleteContent(
        token: String,
        sectionType: String,
        sectionId: String,
        contentId: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val (_, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("DELETE", "$root/content/${enc(contentId)}", null, token)
    }

    suspend fun listMediaAndFiles(
        token: String?,
        sectionType: String,
        sectionId: String,
        kind: String = "ALL",
        overrideBaseUrl: String? = null
    ): Result<SocialSpaceMediaBundle> = withContext(Dispatchers.IO) {
        val (base, root) = baseEndpoint(sectionType, sectionId, overrideBaseUrl) ?: return@withContext notConfigured()
        val url = if (kind != "ALL") "$root/media?kind=${enc(kind)}" else "$root/media"
        AdminAuthClient.requestJson("GET", url, null, token).map {
            SocialSpaceJsonMappers.mapMediaBundle(it, base)
        }
    }

    suspend fun togglePinChatMessage(
        token: String,
        messageId: String,
        roomId: String = "",
        overrideBaseUrl: String? = null
    ): Result<Pair<Boolean, List<String>>> = withContext(Dispatchers.IO) {
        val base = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)?.trimEnd('/') ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            if (roomId.isNotBlank()) put("roomId", roomId)
        }
        AdminAuthClient.requestJson("POST", "$base/api/portal/chat/messages/${enc(messageId)}/pin", body, token).map { obj ->
            val pinned = obj.optBoolean("pinned", false)
            val arr = obj.optJSONArray("pinnedMessageIds")
            val ids = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }
            pinned to ids
        }
    }
}
