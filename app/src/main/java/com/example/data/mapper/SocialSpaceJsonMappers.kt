package com.example.data.mapper

import com.example.auth.AdminAuthClient
import com.example.data.model.CommunityRole
import com.example.data.model.SocialSpaceActivityStatus
import com.example.data.model.SocialSpaceAnnouncement
import com.example.data.model.SocialSpaceBlockedMember
import com.example.data.model.SocialSpaceExclusiveItem
import com.example.data.model.SocialSpaceMediaBundle
import com.example.data.model.SocialSpaceMediaEntry
import com.example.data.model.SocialSpaceMember
import com.example.data.model.SocialSpaceMembersBundle
import com.example.data.model.SocialSpaceMyMembership
import com.example.data.model.SocialSpaceOverview
import com.example.data.model.SocialSpacePendingRequest
import com.example.data.model.SocialSpacePermissions
import com.example.data.model.SocialSpaceStaffSummary
import org.json.JSONArray
import org.json.JSONObject

object SocialSpaceJsonMappers {

    private val unsafeSchemeRegex = Regex("^(javascript|data|vbscript|file|content|intent):", RegexOption.IGNORE_CASE)

    fun resolveSafeMediaUrl(raw: String?, baseUrl: String? = AdminAuthClient.baseUrlOrNull()): String {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty() || clean.length > 1500) return ""
        if (clean.contains('\n') || clean.contains('\r') || clean.contains('\u0000')) return ""
        if (unsafeSchemeRegex.containsMatchIn(clean)) return ""
        if (clean.startsWith("/") && !clean.startsWith("//")) {
            val resolvedBase = baseUrl?.trim()?.trimEnd('/').orEmpty()
            return if (resolvedBase.isNotEmpty()) "$resolvedBase$clean" else clean
        }
        return if (clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)) {
            clean
        } else {
            ""
        }
    }

    private fun optStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "").trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    fun mapPermissions(json: JSONObject?): SocialSpacePermissions {
        if (json == null) return SocialSpacePermissions()
        val role = CommunityRole.fromRaw(json.optString("role", "NONE"))
        return SocialSpacePermissions(
            role = role,
            roleLabelFa = json.optString("roleLabelFa", role.labelFa).ifBlank { role.labelFa },
            canJoinOrRequest = json.optBoolean("canJoinOrRequest", false),
            canLeave = json.optBoolean("canLeave", false),
            canReadPublicChat = json.optBoolean("canReadPublicChat", false),
            canPostPublicChat = json.optBoolean("canPostPublicChat", false),
            canAccessManagerChat = json.optBoolean("canAccessManagerChat", false),
            canPostManagerChat = json.optBoolean("canPostManagerChat", false),
            canModerateMessages = json.optBoolean("canModerateMessages", false),
            canPinMessages = json.optBoolean("canPinMessages", false),
            canManageAnnouncements = json.optBoolean("canManageAnnouncements", false),
            canManageInfo = json.optBoolean("canManageInfo", false),
            canManageMembers = json.optBoolean("canManageMembers", false),
            canAssignCommunityManager = json.optBoolean("canAssignCommunityManager", false),
            canAssignChatModerator = json.optBoolean("canAssignChatModerator", false),
            canRemoveMembers = json.optBoolean("canRemoveMembers", false),
            canBlockMembers = json.optBoolean("canBlockMembers", false),
            canReviewRequests = json.optBoolean("canReviewRequests", false),
            canManageContent = json.optBoolean("canManageContent", false),
            canViewExclusiveContent = json.optBoolean("canViewExclusiveContent", false),
            canViewMembersList = json.optBoolean("canViewMembersList", true)
        )
    }

    fun mapOverview(json: JSONObject, baseUrl: String? = AdminAuthClient.baseUrlOrNull()): SocialSpaceOverview {
        val status = SocialSpaceActivityStatus.fromRaw(json.optString("activityStatus", "ACTIVE"))
        val managersArr = json.optJSONArray("managers")
        val managers = buildList {
            if (managersArr != null) {
                for (i in 0 until managersArr.length()) {
                    val o = managersArr.optJSONObject(i) ?: continue
                    val role = CommunityRole.fromRaw(o.optString("role", "COMMUNITY_MANAGER"))
                    add(
                        SocialSpaceStaffSummary(
                            actorId = o.optString("actorId", ""),
                            displayName = o.optString("displayName", ""),
                            publicUsername = o.optString("publicUsername", ""),
                            avatarUrl = resolveSafeMediaUrl(o.optString("avatarUrl", ""), baseUrl),
                            role = role,
                            roleLabelFa = o.optString("roleLabelFa", role.labelFa).ifBlank { role.labelFa },
                            customTitle = o.optString("customTitle", "")
                        )
                    )
                }
            }
        }
        val memObj = json.optJSONObject("myMembership")
        val myMembership = SocialSpaceMyMembership(
            status = memObj?.optString("status", "NONE")?.uppercase() ?: "NONE",
            recordId = memObj?.optString("recordId", "") ?: "",
            isActive = memObj?.optBoolean("isActive", false) ?: false,
            isBlocked = memObj?.optBoolean("isBlocked", false) ?: false,
            blockReason = memObj?.optString("blockReason", "") ?: "",
            startAt = memObj?.optString("startAt", "") ?: "",
            endAt = memObj?.optString("endAt", "") ?: "",
            daysRemaining = memObj?.optInt("daysRemaining", -1) ?: -1,
            allowResubmit = memObj?.optBoolean("allowResubmit", false) ?: false
        )
        return SocialSpaceOverview(
            spaceKey = json.optString("spaceKey", ""),
            sectionType = json.optString("sectionType", ""),
            sectionId = json.optString("sectionId", ""),
            rawId = json.optString("rawId", ""),
            categoryLabelFa = json.optString("categoryLabelFa", "مجموعه اجتماعی"),
            name = json.optString("name", ""),
            subtitle = json.optString("subtitle", ""),
            description = json.optString("description", ""),
            logoUrl = resolveSafeMediaUrl(json.optString("logoUrl", ""), baseUrl),
            bannerUrl = resolveSafeMediaUrl(json.optString("bannerUrl", ""), baseUrl),
            accentColorHex = json.optString("accentColorHex", ""),
            activityStatus = status,
            activityStatusLabelFa = json.optString("activityStatusLabelFa", status.labelFa).ifBlank { status.labelFa },
            rulesText = json.optString("rulesText", ""),
            aboutExtra = json.optString("aboutExtra", ""),
            address = json.optString("address", ""),
            activitiesSummary = json.optString("activitiesSummary", ""),
            capacityCount = json.optInt("capacityCount", 0),
            memberCount = json.optInt("memberCount", 0),
            pendingRequestsCount = json.optInt("pendingRequestsCount", 0),
            blockedCount = json.optInt("blockedCount", 0),
            announcementsCount = json.optInt("announcementsCount", 0),
            mediaCount = json.optInt("mediaCount", 0),
            filesCount = json.optInt("filesCount", 0),
            exclusiveCount = json.optInt("exclusiveCount", 0),
            publicRoomId = json.optString("publicRoomId", ""),
            managerRoomId = json.optString("managerRoomId", ""),
            pinnedPublicMessageIds = optStringList(json.optJSONArray("pinnedPublicMessageIds")),
            pinnedManagerMessageIds = optStringList(json.optJSONArray("pinnedManagerMessageIds")),
            managers = managers,
            myMembership = myMembership,
            permissions = mapPermissions(json.optJSONObject("permissions")),
            isServerSynced = true
        )
    }

    fun mapMembersBundle(json: JSONObject, baseUrl: String? = AdminAuthClient.baseUrlOrNull()): SocialSpaceMembersBundle {
        val membersArr = json.optJSONArray("members")
        val members = buildList {
            if (membersArr != null) {
                for (i in 0 until membersArr.length()) {
                    val o = membersArr.optJSONObject(i) ?: continue
                    val role = CommunityRole.fromRaw(o.optString("communityRole", "MEMBER"))
                    add(
                        SocialSpaceMember(
                            id = o.optString("id", ""),
                            publicUsername = o.optString("publicUsername", ""),
                            displayName = o.optString("displayName", "عضو MOK"),
                            avatarUrl = resolveSafeMediaUrl(o.optString("avatarUrl", ""), baseUrl),
                            primaryInstrument = o.optString("primaryInstrument", ""),
                            communityRole = role,
                            roleLabelFa = o.optString("roleLabelFa", role.labelFa).ifBlank { role.labelFa },
                            customTitle = o.optString("customTitle", ""),
                            membershipStatus = o.optString("membershipStatus", "ACTIVE"),
                            joinedAt = o.optString("joinedAt", ""),
                            endAt = o.optString("endAt", ""),
                            isBlocked = o.optBoolean("isBlocked", false),
                            isStaff = o.optBoolean("isStaff", role != CommunityRole.MEMBER)
                        )
                    )
                }
            }
        }
        val reqArr = json.optJSONArray("pendingRequests")
        val requests = buildList {
            if (reqArr != null) {
                for (i in 0 until reqArr.length()) {
                    val o = reqArr.optJSONObject(i) ?: continue
                    add(
                        SocialSpacePendingRequest(
                            membershipId = o.optString("membershipId", ""),
                            userId = o.optString("userId", ""),
                            displayName = o.optString("displayName", "کاربر"),
                            publicUsername = o.optString("publicUsername", ""),
                            avatarUrl = resolveSafeMediaUrl(o.optString("avatarUrl", ""), baseUrl),
                            maskedPhone = o.optString("maskedPhone", ""),
                            primaryInstrument = o.optString("primaryInstrument", ""),
                            status = o.optString("status", "PENDING"),
                            requestNote = o.optString("requestNote", ""),
                            createdAt = o.optString("createdAt", ""),
                            version = o.optInt("version", 1)
                        )
                    )
                }
            }
        }
        val blkArr = json.optJSONArray("blockedMembers")
        val blocked = buildList {
            if (blkArr != null) {
                for (i in 0 until blkArr.length()) {
                    val o = blkArr.optJSONObject(i) ?: continue
                    add(
                        SocialSpaceBlockedMember(
                            userId = o.optString("userId", ""),
                            displayName = o.optString("displayName", "کاربر مسدود"),
                            publicUsername = o.optString("publicUsername", ""),
                            avatarUrl = resolveSafeMediaUrl(o.optString("avatarUrl", ""), baseUrl),
                            reason = o.optString("reason", ""),
                            blockedBy = o.optString("blockedBy", ""),
                            blockedAt = o.optString("blockedAt", "")
                        )
                    )
                }
            }
        }
        return SocialSpaceMembersBundle(members = members, pendingRequests = requests, blockedMembers = blocked)
    }

    fun mapAnnouncements(json: JSONObject, baseUrl: String? = AdminAuthClient.baseUrlOrNull()): List<SocialSpaceAnnouncement> {
        val arr = json.optJSONArray("announcements") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(mapAnnouncementItem(o, baseUrl))
            }
        }
    }

    fun mapAnnouncementItem(o: JSONObject, baseUrl: String? = AdminAuthClient.baseUrlOrNull()): SocialSpaceAnnouncement {
        val role = CommunityRole.fromRaw(o.optString("authorRole", "COMMUNITY_MANAGER"))
        return SocialSpaceAnnouncement(
            id = o.optString("id", ""),
            spaceKey = o.optString("spaceKey", ""),
            title = o.optString("title", ""),
            body = o.optString("body", ""),
            attachmentUrl = resolveSafeMediaUrl(o.optString("attachmentUrl", ""), baseUrl),
            attachmentName = o.optString("attachmentName", ""),
            attachmentMime = o.optString("attachmentMime", ""),
            isPinned = o.optBoolean("isPinned", false),
            authorId = o.optString("authorId", ""),
            authorName = o.optString("authorName", "مدیریت"),
            authorRole = role,
            authorRoleLabelFa = o.optString("authorRoleLabelFa", role.labelFa).ifBlank { role.labelFa },
            authorAvatarUrl = resolveSafeMediaUrl(o.optString("authorAvatarUrl", ""), baseUrl),
            linkedMessageId = o.optString("linkedMessageId", ""),
            createdAt = o.optString("createdAt", ""),
            updatedAt = o.optString("updatedAt", ""),
            createdAtEpochMs = o.optLong("createdAtEpochMs", 0L)
        )
    }

    fun mapExclusiveContent(json: JSONObject, baseUrl: String? = AdminAuthClient.baseUrlOrNull()): Pair<List<SocialSpaceExclusiveItem>, Int> {
        val arr = json.optJSONArray("items")
        val items = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SocialSpaceExclusiveItem(
                            id = o.optString("id", ""),
                            spaceKey = o.optString("spaceKey", ""),
                            title = o.optString("title", ""),
                            body = o.optString("body", ""),
                            contentType = o.optString("contentType", "POST"),
                            mediaUrl = resolveSafeMediaUrl(o.optString("mediaUrl", ""), baseUrl),
                            fileName = o.optString("fileName", ""),
                            fileMime = o.optString("fileMime", ""),
                            membersOnly = o.optBoolean("membersOnly", true),
                            authorId = o.optString("authorId", ""),
                            authorName = o.optString("authorName", ""),
                            createdAt = o.optString("createdAt", ""),
                            createdAtEpochMs = o.optLong("createdAtEpochMs", 0L)
                        )
                    )
                }
            }
        }
        return items to json.optInt("lockedCount", 0)
    }

    fun mapMediaBundle(json: JSONObject, baseUrl: String? = AdminAuthClient.baseUrlOrNull()): SocialSpaceMediaBundle {
        fun parseList(arr: JSONArray?): List<SocialSpaceMediaEntry> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val safeUrl = resolveSafeMediaUrl(o.optString("url", ""), baseUrl)
                    if (safeUrl.isEmpty()) continue
                    add(
                        SocialSpaceMediaEntry(
                            id = o.optString("id", ""),
                            title = o.optString("title", "فایل مجموعه"),
                            fileName = o.optString("fileName", ""),
                            url = safeUrl,
                            thumbnailUrl = resolveSafeMediaUrl(o.optString("thumbnailUrl", ""), baseUrl),
                            mimeType = o.optString("mimeType", ""),
                            kind = o.optString("kind", "DOCUMENT"),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            source = o.optString("source", "CHAT"),
                            sourceMessageId = o.optString("sourceMessageId", ""),
                            uploaderName = o.optString("uploaderName", ""),
                            createdAt = o.optString("createdAt", ""),
                            createdAtEpochMs = o.optLong("createdAtEpochMs", 0L)
                        )
                    )
                }
            }
        }
        return SocialSpaceMediaBundle(
            media = parseList(json.optJSONArray("media")),
            files = parseList(json.optJSONArray("files"))
        )
    }
}
