package com.example.data.model

import androidx.compose.runtime.Immutable

enum class SocialSpaceTab(val labelFa: String) {
    PUBLIC_CHAT("گفتگوی عمومی"),
    MANAGER_CHAT("گفتگوی مدیران"),
    ANNOUNCEMENTS("اطلاعیه‌ها"),
    MEMBERS("اعضا"),
    MEDIA("تصاویر و ویدئوها"),
    FILES("فایل‌ها و اسناد"),
    EVENTS("رویدادها و برنامه‌ها"),
    ABOUT("معرفی مجموعه"),
    EXCLUSIVE("محتوای اختصاصی");

    companion object {
        fun fromRaw(raw: String?): SocialSpaceTab {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.name == clean } ?: PUBLIC_CHAT
        }
    }
}

enum class CommunityRole(val wireValue: String, val labelFa: String, val rank: Int) {
    MAIN_ADMIN("MAIN_ADMIN", "مدیر اصلی", 100),
    COMMUNITY_MANAGER("COMMUNITY_MANAGER", "مدیر مجموعه", 70),
    CHAT_MODERATOR("CHAT_MODERATOR", "مدیر گفتگو", 40),
    MEMBER("MEMBER", "عضو عادی", 10),
    NONE("NONE", "بازدیدکننده", 0);

    companion object {
        fun fromRaw(raw: String?): CommunityRole {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.wireValue == clean } ?: NONE
        }
    }
}

enum class SocialSpaceActivityStatus(val wireValue: String, val labelFa: String) {
    ACTIVE("ACTIVE", "فعال"),
    QUIET("QUIET", "نیمه‌فعال"),
    ARCHIVED("ARCHIVED", "آرشیوشده");

    companion object {
        fun fromRaw(raw: String?): SocialSpaceActivityStatus {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.wireValue == clean } ?: ACTIVE
        }
    }
}

@Immutable
data class SocialSpacePermissions(
    val role: CommunityRole = CommunityRole.NONE,
    val roleLabelFa: String = CommunityRole.NONE.labelFa,
    val canJoinOrRequest: Boolean = false,
    val canLeave: Boolean = false,
    val canReadPublicChat: Boolean = false,
    val canPostPublicChat: Boolean = false,
    val canAccessManagerChat: Boolean = false,
    val canPostManagerChat: Boolean = false,
    val canModerateMessages: Boolean = false,
    val canPinMessages: Boolean = false,
    val canManageAnnouncements: Boolean = false,
    val canManageInfo: Boolean = false,
    val canManageMembers: Boolean = false,
    val canAssignCommunityManager: Boolean = false,
    val canAssignChatModerator: Boolean = false,
    val canRemoveMembers: Boolean = false,
    val canBlockMembers: Boolean = false,
    val canReviewRequests: Boolean = false,
    val canManageContent: Boolean = false,
    val canViewExclusiveContent: Boolean = false,
    val canViewMembersList: Boolean = true
) {
    fun canActOn(target: CommunityRole): Boolean {
        if (target == CommunityRole.MAIN_ADMIN) return false
        return role.rank > target.rank
    }
}

@Immutable
data class SocialSpaceStaffSummary(
    val actorId: String = "",
    val displayName: String = "",
    val publicUsername: String = "",
    val avatarUrl: String = "",
    val role: CommunityRole = CommunityRole.COMMUNITY_MANAGER,
    val roleLabelFa: String = role.labelFa,
    val customTitle: String = ""
)

@Immutable
data class SocialSpaceMyMembership(
    val status: String = "NONE",
    val recordId: String = "",
    val isActive: Boolean = false,
    val isBlocked: Boolean = false,
    val blockReason: String = "",
    val startAt: String = "",
    val endAt: String = "",
    val daysRemaining: Int = -1,
    val allowResubmit: Boolean = false
)

@Immutable
data class SocialSpaceOverview(
    val spaceKey: String = "",
    val sectionType: String = "",
    val sectionId: String = "",
    val rawId: String = "",
    val categoryLabelFa: String = "مجموعه اجتماعی",
    val name: String = "",
    val subtitle: String = "",
    val description: String = "",
    val logoUrl: String = "",
    val bannerUrl: String = "",
    val accentColorHex: String = "",
    val activityStatus: SocialSpaceActivityStatus = SocialSpaceActivityStatus.ACTIVE,
    val activityStatusLabelFa: String = SocialSpaceActivityStatus.ACTIVE.labelFa,
    val rulesText: String = "",
    val aboutExtra: String = "",
    val address: String = "",
    val activitiesSummary: String = "",
    val capacityCount: Int = 0,
    val memberCount: Int = 0,
    val pendingRequestsCount: Int = 0,
    val blockedCount: Int = 0,
    val announcementsCount: Int = 0,
    val mediaCount: Int = 0,
    val filesCount: Int = 0,
    val exclusiveCount: Int = 0,
    val publicRoomId: String = "",
    val managerRoomId: String = "",
    val pinnedPublicMessageIds: List<String> = emptyList(),
    val pinnedManagerMessageIds: List<String> = emptyList(),
    val managers: List<SocialSpaceStaffSummary> = emptyList(),
    val myMembership: SocialSpaceMyMembership = SocialSpaceMyMembership(),
    val permissions: SocialSpacePermissions = SocialSpacePermissions(),
    val isServerSynced: Boolean = false
)

@Immutable
data class SocialSpaceMember(
    val id: String = "",
    val publicUsername: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val primaryInstrument: String = "",
    val communityRole: CommunityRole = CommunityRole.MEMBER,
    val roleLabelFa: String = CommunityRole.MEMBER.labelFa,
    val customTitle: String = "",
    val membershipStatus: String = "ACTIVE",
    val joinedAt: String = "",
    val endAt: String = "",
    val isBlocked: Boolean = false,
    val isStaff: Boolean = false
) {
    val actionTargetId: String
        get() = id.ifBlank { publicUsername }
}

@Immutable
data class SocialSpacePendingRequest(
    val membershipId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val publicUsername: String = "",
    val avatarUrl: String = "",
    val maskedPhone: String = "",
    val primaryInstrument: String = "",
    val status: String = "PENDING",
    val requestNote: String = "",
    val createdAt: String = "",
    val version: Int = 1
)

@Immutable
data class SocialSpaceBlockedMember(
    val userId: String = "",
    val displayName: String = "",
    val publicUsername: String = "",
    val avatarUrl: String = "",
    val reason: String = "",
    val blockedBy: String = "",
    val blockedAt: String = ""
)

@Immutable
data class SocialSpaceAnnouncement(
    val id: String = "",
    val spaceKey: String = "",
    val title: String = "",
    val body: String = "",
    val attachmentUrl: String = "",
    val attachmentName: String = "",
    val attachmentMime: String = "",
    val isPinned: Boolean = false,
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: CommunityRole = CommunityRole.COMMUNITY_MANAGER,
    val authorRoleLabelFa: String = "",
    val authorAvatarUrl: String = "",
    val linkedMessageId: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
    val createdAtEpochMs: Long = 0L
)

@Immutable
data class SocialSpaceExclusiveItem(
    val id: String = "",
    val spaceKey: String = "",
    val title: String = "",
    val body: String = "",
    val contentType: String = "POST",
    val mediaUrl: String = "",
    val fileName: String = "",
    val fileMime: String = "",
    val membersOnly: Boolean = true,
    val authorId: String = "",
    val authorName: String = "",
    val createdAt: String = "",
    val createdAtEpochMs: Long = 0L
)

@Immutable
data class SocialSpaceMediaEntry(
    val id: String = "",
    val title: String = "",
    val fileName: String = "",
    val url: String = "",
    val thumbnailUrl: String = "",
    val mimeType: String = "",
    val kind: String = "DOCUMENT",
    val sizeBytes: Long = 0L,
    val source: String = "CHAT",
    val sourceMessageId: String = "",
    val uploaderName: String = "",
    val createdAt: String = "",
    val createdAtEpochMs: Long = 0L
)

@Immutable
data class SocialSpaceMembersBundle(
    val members: List<SocialSpaceMember> = emptyList(),
    val pendingRequests: List<SocialSpacePendingRequest> = emptyList(),
    val blockedMembers: List<SocialSpaceBlockedMember> = emptyList()
)

@Immutable
data class SocialSpaceMediaBundle(
    val media: List<SocialSpaceMediaEntry> = emptyList(),
    val files: List<SocialSpaceMediaEntry> = emptyList()
)

@Immutable
data class SocialSpaceUiState(
    val activeSpaceKey: String = "",
    val isLoading: Boolean = false,
    val isMutating: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val errorMessage: String = "",
    val overview: SocialSpaceOverview? = null,
    val members: List<SocialSpaceMember> = emptyList(),
    val pendingRequests: List<SocialSpacePendingRequest> = emptyList(),
    val blockedMembers: List<SocialSpaceBlockedMember> = emptyList(),
    val announcements: List<SocialSpaceAnnouncement> = emptyList(),
    val exclusiveItems: List<SocialSpaceExclusiveItem> = emptyList(),
    val lockedExclusiveCount: Int = 0,
    val mediaItems: List<SocialSpaceMediaEntry> = emptyList(),
    val fileItems: List<SocialSpaceMediaEntry> = emptyList()
)

object SocialSpaceIdUtils {
    fun normalizeSectionType(raw: String): String {
        return when (raw.trim().uppercase()) {
            "SOCIETY", "CLUB", "CLUBS" -> "CLUB"
            "HOUSE", "HOUSES" -> "HOUSE"
            "HALL", "HALLS" -> "HALL"
            "ORG", "ORGANIZATION", "ORGANIZATIONS" -> "ORGANIZATION"
            "COMMUNITY", "COMMUNITIES", "COMMUNITY_GROUP" -> "COMMUNITY"
            else -> raw.trim().uppercase()
        }
    }

    fun canonicalClubId(rawId: String): String {
        val clean = rawId.trim().removePrefix("room_").removePrefix("venue_")
        return when (clean) {
            "club_general", "general" -> "club_public"
            else -> if (clean.startsWith("club_")) clean else "club_$clean"
        }
    }

    fun canonicalSectionId(sectionType: String, rawId: String): String {
        val type = normalizeSectionType(sectionType)
        val clean = rawId.trim()
        return when (type) {
            "CLUB" -> canonicalClubId(clean)
            "HOUSE" -> clean.removePrefix("room_")
            "HALL" -> clean.removePrefix("room_hall_")
            "ORGANIZATION" -> clean
            "COMMUNITY" -> clean
            else -> clean
        }
    }

    fun spaceKey(sectionType: String, rawId: String): String {
        val type = normalizeSectionType(sectionType)
        return "$type:${canonicalSectionId(type, rawId)}"
    }

    fun categoryLabelFa(sectionType: String): String {
        return when (normalizeSectionType(sectionType)) {
            "CLUB" -> "باشگاه و کلوب"
            "HOUSE" -> "خانه ساز"
            "ORGANIZATION" -> "تشکل و انجمن"
            "HALL" -> "تالار و فضای اجرا"
            "COMMUNITY" -> "گروه اجتماعی"
            else -> "مجموعه اجتماعی"
        }
    }

    fun publicRoomIdForSpace(sectionType: String, rawId: String): String {
        val type = normalizeSectionType(sectionType)
        val cid = canonicalSectionId(type, rawId)
        val rid = rawId.trim().ifBlank { cid }
        if (cid.isBlank()) return ""
        return when (type) {
            "HOUSE" -> if (cid.startsWith("room_")) cid else "room_$cid"
            "CLUB" -> if (cid.startsWith("room_")) cid else "room_${cid.removePrefix("venue_")}"
            "HALL" -> if (rid.startsWith("room_hall_")) rid else "room_hall_${rid.removePrefix("room_hall_")}"
            "ORGANIZATION" -> if (cid.startsWith("room_org_")) cid else "room_org_${cid.removePrefix("org_")}"
            "COMMUNITY" -> if (cid.startsWith("room_community_")) cid else "room_community_${cid.removePrefix("community_")}"
            else -> "room_space_$cid"
        }
    }

    fun managerRoomIdForSpace(sectionType: String, rawId: String): String {
        val type = normalizeSectionType(sectionType)
        val cid = canonicalSectionId(type, rawId)
        if (type.isBlank() || cid.isBlank()) return ""
        return "room_space_mgmt_${type.lowercase()}_$cid"
    }

    fun aliases(sectionType: String, rawId: String): Set<String> {
        val type = normalizeSectionType(sectionType)
        val cid = canonicalSectionId(type, rawId)
        val set = linkedSetOf(rawId.trim(), cid)
        if (type == "CLUB") {
            set.add("venue_$cid")
            set.add(cid.removePrefix("club_"))
            if (cid == "club_public") {
                set.add("club_general")
                set.add("venue_club_general")
                set.add("venue_club_public")
            }
        }
        return set.filter { it.isNotBlank() }.toSet()
    }
}
