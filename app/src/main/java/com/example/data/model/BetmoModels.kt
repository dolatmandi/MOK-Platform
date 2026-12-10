package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AuthAudience {
    VISITOR,
    USER,
    ADMIN
}

enum class UserRole(val persianLabel: String, val backendValue: String) {
    GUEST("بازدیدکننده مهمان", "GUEST"),
    USER("کاربر عضو", "USER"),
    STUDENT("دانش‌آموز MOK", "STUDENT"),
    AMBASSADOR("سفیر MOK", "AMBASSADOR"),
    ORG_MANAGER("مدیر تشکل", "Org Manager"),
    EDITOR("مدیر محتوا (Content Manager)", "Content Manager"),
    ADMIN("ادمین (Admin)", "Admin"),
    OWNER("مالک (Owner)", "Owner");

    val isManagementRole: Boolean
        get() = this == ORG_MANAGER || this == EDITOR || this == ADMIN || this == OWNER

    val isAmbassadorOrHigher: Boolean
        get() = this == AMBASSADOR || isManagementRole

    val isStudent: Boolean
        get() = this == STUDENT

    val isOrgManager: Boolean
        get() = this == ORG_MANAGER

    companion object {
        fun fromRaw(raw: String): UserRole = when {
            raw.equals("OWNER", ignoreCase = true) ||
                raw.equals("MASTER", ignoreCase = true) -> OWNER
            raw.equals("ADMIN", ignoreCase = true) -> ADMIN
            raw.equals("ORG_MANAGER", ignoreCase = true) ||
                raw.equals("Org Manager", ignoreCase = true) ||
                raw.contains("مدیر تشکل") -> ORG_MANAGER
            raw.equals("EDITOR", ignoreCase = true) ||
                raw.equals("CONTENT_MANAGER", ignoreCase = true) ||
                raw.equals("Content Manager", ignoreCase = true) -> EDITOR
            raw.equals("AMBASSADOR", ignoreCase = true) ||
                raw.contains("سفیر") -> AMBASSADOR
            raw.equals("STUDENT", ignoreCase = true) ||
                raw.contains("دانش‌آموز") ||
                raw.contains("دانشآموز") -> STUDENT
            raw.equals("USER", ignoreCase = true) -> USER
            else -> GUEST
        }
    }
}

enum class UserPosition(val key: String, val titleFa: String) {
    PUBLIC("PUBLIC", "جامعه عمومی"),
    SPECIALIZED("SPECIALIZED", "جامعه اختصاصی"),
    ATLAS("ATLAS", "اطلس هنرمندان"),
    ANGELS("ANGELS", "انجلسها (Angels)");

    val isSpecializedTrack: Boolean
        get() = this == SPECIALIZED || this == ATLAS || this == ANGELS

    companion object {
        fun fromRaw(raw: String): UserPosition =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: PUBLIC
    }
}

enum class AngelsStatus(val key: String, val titleFa: String) {
    NONE("NONE", "ثبت‌نشده"),
    PENDING("PENDING", "در انتظار تأیید مدیریت"),
    APPROVED("APPROVED", "تأییدشده (عضو انجلس)"),
    REJECTED("REJECTED", "نیازمند بررسی مجدد");

    companion object {
        fun fromRaw(raw: String): AngelsStatus =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class AngelsColorGroup(val key: String, val titleFa: String, val hexColor: Long) {
    NONE("NONE", "تعیین‌نشده", 0xFF8C7A6B),
    GOLD("GOLD", "انجلس طلایی (Golden Angels)", 0xFFD4AF37),
    RED("RED", "انجلس قرمز (Red)", 0xFFB71C1C),
    BLUE("BLUE", "انجلس آبی (Blue)", 0xFF1565C0),
    GREEN("GREEN", "انجلس سبز (Green)", 0xFF2E7D32),
    DARK("DARK", "انجلس تیره (Dark)", 0xFF212121);

    companion object {
        fun fromRaw(raw: String): AngelsColorGroup =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class MainSection(val id: String, val titleFa: String) {
    HOME("home", "خانه"),
    COMMUNITY("community", "تشکل‌ها"),
    STORES("stores", "فروشگاه‌ها"),
    ARC_MUSIC("arc_music", "ARC MUSIC"),
    PERFORMANCES("performances", "اجراها و خانه‌ها"),
    PROGRAMS("programs", "برنامه‌ها"),
    BARG_RIZAN("barg_rizan", "برگ‌ریزان"),
    CAMPAIGNS("campaigns", "پویش‌ها")
}

data class BreadcrumbEntry(
    val routeKey: String,
    val label: String
)

data class PortalAuthSession(
    val authenticated: Boolean = false,
    val audience: AuthAudience = AuthAudience.VISITOR,
    val userId: String = "",
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val phoneVerified: Boolean = false,
    val username: String = "",
    val role: UserRole = UserRole.GUEST,
    val roleLabel: String = "بازدیدکننده مهمان",
    val angelsStatus: AngelsStatus = AngelsStatus.NONE,
    val angelsColorGroup: AngelsColorGroup = AngelsColorGroup.NONE,
    val studentVerified: Boolean = false,
    val membershipApplied: Boolean = false,
    val organizationId: String = "",
    val position: UserPosition = UserPosition.PUBLIC,
    val chatRulesAccepted: Boolean = false,
    val permissions: List<String> = emptyList(),
    val mustChangePassword: Boolean = false,
    val token: String = "",
    val tokenVersion: Long = 1L,
    val supabaseJwt: String = "",
    val ageGroup: String = "",
    val primaryInstrument: String = "",
    val goalSummary: String = "",
    val profileMeta: Map<String, String> = emptyMap(),
    val managedOrganizationId: String = "",
    val displayTitle: String = "",
    val isRevoked: Boolean = false
) {
    val isAdminSession: Boolean
        get() = authenticated && audience == AuthAudience.ADMIN && role.isManagementRole && !isRevoked

    val isAngelsApproved: Boolean
        get() = isAdminSession || (authenticated && angelsStatus == AngelsStatus.APPROVED)

    val isAmbassador: Boolean
        get() = authenticated && role.isAmbassadorOrHigher

    val isStudentUser: Boolean
        get() = authenticated && (role == UserRole.STUDENT || profileMeta["is_student"] == "true")

    fun hasPermission(perm: String): Boolean {
        if (!isAdminSession) return false
        if (role == UserRole.OWNER) return true
        if (permissions.any { it.equals("ALL", ignoreCase = true) }) return true
        if (permissions.isEmpty()) return false
        if (permissions.any { it.equals(perm, ignoreCase = true) }) return true
        val norm = perm.trim().uppercase()
        if (norm in setOf(
                "EVENTS_VIEW", "EVENTS_CREATE", "EVENTS_EDIT",
                "EVENTS_PUBLISH", "EVENTS_POSTERS", "EVENTS_DELETE", "TIMERS"
            ) && permissions.any { it.equals("EVENTS", ignoreCase = true) }
        ) {
            return true
        }
        if (norm == "EVENTS" && permissions.any {
                it.uppercase().startsWith("EVENTS_") || it.equals("TIMERS", ignoreCase = true)
            }
        ) {
            return true
        }
        return false
    }
}

data class BackendAdminAccount(
    val username: String,
    val role: String,
    val permissions: List<String>,
    val mustChangePassword: Boolean,
    val createdAt: String = "",
    val managedOrganizationId: String = "",
    val displayTitle: String = "",
    val isRevoked: Boolean = false
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class AppUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val role: String = "USER",
    val angelsStatus: String = "NONE",
    val angelsColorGroup: String = "NONE",
    val studentVerified: Boolean = false,
    val organizationId: String = "",
    val position: String = "PUBLIC",
    val permissions: String = "",
    val managedOrganizationId: String = "",
    val displayTitle: String = "",
    val isRevoked: Boolean = false,
    val sessionVersion: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedAngelsStatus: AngelsStatus get() = AngelsStatus.fromRaw(angelsStatus)
    val parsedAngelsColorGroup: AngelsColorGroup get() = AngelsColorGroup.fromRaw(angelsColorGroup)
    val parsedPosition: UserPosition get() = UserPosition.fromRaw(position)

    fun hasPermission(perm: String): Boolean {
        if (isRevoked) return false
        if (parsedRole == UserRole.OWNER) return true
        if (!parsedRole.isManagementRole) return false
        val tokens = permissions.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.any { it.equals("ALL", ignoreCase = true) }) return true
        if (tokens.any { it.equals(perm, ignoreCase = true) }) return true
        val norm = perm.trim().uppercase()
        if (norm in setOf(
                "EVENTS_VIEW", "EVENTS_CREATE", "EVENTS_EDIT",
                "EVENTS_PUBLISH", "EVENTS_POSTERS", "EVENTS_DELETE", "TIMERS"
            ) && tokens.any { it.equals("EVENTS", ignoreCase = true) }
        ) {
            return true
        }
        if (norm == "EVENTS" && tokens.any {
                it.uppercase().startsWith("EVENTS_") || it.equals("TIMERS", ignoreCase = true)
            }
        ) {
            return true
        }
        return false
    }
}

data class AdminSecuritySession(
    val backendConfigured: Boolean = false,
    val authenticated: Boolean = false,
    val username: String = "",
    val roleLabel: String = "Owner",
    val mustChangePassword: Boolean = false,
    val token: String = "",
    val tokenVersion: Long = 1L,
    val permissions: List<String> = emptyList(),
    val managedOrganizationId: String = "",
    val displayTitle: String = "",
    val isRevoked: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@Keep
@IgnoreExtraProperties
data class OrganizationItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortTitle: String = "",
    val categoryType: String = "انجمن",
    val description: String = "",
    val services: String = "",
    val activities: String = "",
    val contactInfo: String = "",
    val membershipLink: String = "",
    val imageUrl: String = "",
    val sectorKey: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedSectorKey(): String {
        val raw = sectorKey.trim().uppercase()
        if (raw in setOf("STUDENT_SCHOOL", "UNIVERSITY", "CIVIC", "MUSICIANS", "INDEPENDENT")) return raw
        return when {
            id == "org_musicians" || name.contains("نوازند") || name.contains("موزیسین") -> "MUSICIANS"
            id == "org_student_school" || name.contains("دانش‌آموز") || name.contains("دانشآموز") -> "STUDENT_SCHOOL"
            categoryType.contains("دانشگاه") || id.contains("university") || id.contains("azad") || id.contains("applied_science") || name.contains("دانشجو") || name.contains("دانشگاه") -> "UNIVERSITY"
            id == "org_civic" || name.contains("شهروند") -> "CIVIC"
            else -> "INDEPENDENT"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RequestStatusHistoryEntry(
    val fromStatus: String = "",
    val toStatus: String = "",
    val adminId: String = "",
    val adminRole: String = "",
    val timestamp: String = "",
    val codeGenerated: Boolean = false,
    val note: String = ""
)

@Keep
@IgnoreExtraProperties
data class OrganizationMembershipItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val organizationId: String = "",
    val trackKey: String = "PUBLIC",
    val subUnit: String = "",
    val status: String = "PENDING",
    val oneTimeCode: String = "",
    val codeGeneratedAt: String = "",
    val codeUsedAt: String = "",
    val reviewedByAdminId: String = "",
    val reviewedAt: String = "",
    val reviewNotes: String = "",
    val statusHistory: List<RequestStatusHistoryEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object OrganizationMembershipStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val SUSPENDED = "SUSPENDED"

    val allowedStatuses: Set<String> = setOf(PENDING, APPROVED, REJECTED, SUSPENDED)

    fun labelFa(raw: String): String = when (raw.trim().uppercase()) {
        PENDING -> "در انتظار بررسی"
        APPROVED -> "تأییدشده"
        REJECTED -> "ردشده"
        SUSPENDED -> "معلق"
        else -> raw
    }
}

@Keep
@IgnoreExtraProperties
data class ElevatorFloor(
    @DocumentId val id: String = "",
    val floorNumber: Long = 1L,
    val title: String = "",
    val sectionName: String = "",
    val intro: String = "",
    val services: String = "",
    val audience: String = "",
    val routeKey: String = "HOME",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PositionConfig(
    @DocumentId val id: String = "",
    val positionKey: String = "PUBLIC",
    val title: String = "",
    val subtitle: String = "",
    val intro: String = "",
    val conditions: String = "",
    val services: String = "",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialLinkItem(
    @DocumentId val id: String = "",
    val platform: String = "",
    val title: String = "",
    val url: String = "",
    val iconKey: String = "link",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstrumentHouse(
    @DocumentId val id: String = "",
    val name: String = "",
    val instrumentName: String = "",
    val description: String = "",
    val internalSpaceNote: String = "",
    val coordinatorInfo: String = "",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GenreClub(
    @DocumentId val id: String = "",
    val name: String = "",
    val genreName: String = "",
    val description: String = "",
    val internalSpaceNote: String = "",
    val coordinatorInfo: String = "",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryNode(
    @DocumentId val id: String = "",
    val parentId: String = "",
    val sectionType: String = "CUSTOM",
    val title: String = "",
    val slug: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CmsPage(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val title: String = "",
    val content: String = "",
    val coverImage: String = "",
    val status: String = "PUBLISHED",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val mediaType: String = "APARAT",
    val sourceUrl: String = "",
    val embedUrl: String = "",
    val thumbnailUrl: String = "",
    val duration: String = "",
    val categoryId: String = "",
    val sourceSection: String = "",
    val instrumentTag: String = "",
    val genreTag: String = "",
    val viewCount: Long = 0L,
    val approved: Boolean = true,
    val featured: Boolean = false,
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExternalLink(
    @DocumentId val id: String = "",
    val title: String = "",
    val url: String = "",
    val linkType: String = "WEBSITE",
    val description: String = "",
    val categoryId: String = "",
    val imageUrl: String = "",
    val openMode: String = "IN_APP",
    val publishDate: String = "",
    val expiresAt: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class EventLifecycleStatus(val key: String, val titleFa: String) {
    DRAFT("DRAFT", "پیش‌نویس"),
    SCHEDULED("SCHEDULED", "زمان‌بندی‌شده"),
    PUBLISHED("PUBLISHED", "منتشرشده"),
    ONGOING("ONGOING", "در حال برگزاری"),
    ENDED("ENDED", "پایان‌یافته"),
    CANCELLED("CANCELLED", "لغوشده"),
    ARCHIVED("ARCHIVED", "بایگانی‌شده");

    companion object {
        fun fromRaw(raw: String?): EventLifecycleStatus {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return when (clean) {
                "ACTIVE" -> PUBLISHED
                "INACTIVE" -> DRAFT
                else -> entries.firstOrNull { it.key == clean } ?: PUBLISHED
            }
        }
    }
}

enum class TimerDisplayPlacement(val key: String, val titleFa: String) {
    HOME_AND_EVENT("HOME_AND_EVENT", "صفحه اصلی و صفحه رویداد"),
    HOME_ONLY("HOME_ONLY", "فقط صفحه اصلی"),
    EVENT_ONLY("EVENT_ONLY", "فقط صفحه جزئیات رویداد");

    companion object {
        fun fromRaw(raw: String?): TimerDisplayPlacement {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: HOME_AND_EVENT
        }
    }
}

@Keep
@IgnoreExtraProperties
data class EventCategory(
    @DocumentId val id: String = "",
    val title: String = "",
    val slug: String = "",
    val description: String = "",
    val iconKey: String = "music_note",
    val sortOrder: Long = 0L,
    val active: Boolean = true
)

data class HomeEventsDisplayConfig(
    val showHomeWidget: Boolean = true,
    val primaryEventId: String = "",
    val showPoster: Boolean = true,
    val showShortDescription: Boolean = true,
    val showLocation: Boolean = true,
    val showTicketButton: Boolean = true,
    val showRegistrationButton: Boolean = true,
    val showDetailsButton: Boolean = true,
    val infoBlockOrder: List<String> = listOf("POSTER", "COUNTDOWN", "DESCRIPTION", "LOCATION", "ACTIONS")
)

@Keep
@IgnoreExtraProperties
data class MusicEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val dateText: String = "",
    val timeText: String = "",
    val artistsSummary: String = "",
    val imageUrl: String = "",
    val registrationLink: String = "",
    val videoLink: String = "",
    val participantFormHint: String = "",
    val spectatorFormHint: String = "",
    val status: String = EventLifecycleStatus.PUBLISHED.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val subtitle: String = "",
    val shortDescription: String = "",
    val categoryId: String = "cat_music_nights",
    val organizer: String = "",
    val organizationId: String = "",
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val publishAtEpochMs: Long = 0L,
    val timezoneId: String = "Asia/Tehran",
    val city: String = "کرمانشاه",
    val fullAddress: String = "",
    val venueNotes: String = "",
    val mapUrl: String = "",
    val organizerPhone: String = "",
    val supportPhone: String = "",
    val ticketUrl: String = "",
    val websiteUrl: String = "",
    val capacityText: String = "",
    val attendanceConditions: String = "",
    val registrationEnabled: Boolean = true,
    val galleryImages: List<String> = emptyList(),
    val priorityOrder: Long = 0L,
    val featuredOnHome: Boolean = false,
    val createdBy: String = "",
    val updatedBy: String = ""
) {
    fun effectiveLifecycleStatus(nowMs: Long = com.example.util.ServerClock.nowMs()): EventLifecycleStatus {
        val raw = EventLifecycleStatus.fromRaw(status)
        if (raw == EventLifecycleStatus.DRAFT ||
            raw == EventLifecycleStatus.CANCELLED ||
            raw == EventLifecycleStatus.ARCHIVED
        ) {
            return raw
        }
        if (publishAtEpochMs > 0L && nowMs < publishAtEpochMs) {
            return EventLifecycleStatus.SCHEDULED
        }
        if (raw == EventLifecycleStatus.ENDED || (endEpochMs > 0L && nowMs >= endEpochMs)) {
            return EventLifecycleStatus.ENDED
        }
        if (raw == EventLifecycleStatus.ONGOING ||
            (startEpochMs > 0L && nowMs >= startEpochMs && (endEpochMs <= 0L || nowMs < endEpochMs))
        ) {
            return EventLifecycleStatus.ONGOING
        }
        if (raw == EventLifecycleStatus.SCHEDULED && publishAtEpochMs <= 0L && startEpochMs > nowMs) {
            return EventLifecycleStatus.SCHEDULED
        }
        return EventLifecycleStatus.PUBLISHED
    }

    fun isVisibleToPublic(nowMs: Long = com.example.util.ServerClock.nowMs()): Boolean {
        return when (effectiveLifecycleStatus(nowMs)) {
            EventLifecycleStatus.PUBLISHED,
            EventLifecycleStatus.ONGOING,
            EventLifecycleStatus.ENDED,
            EventLifecycleStatus.CANCELLED -> true
            EventLifecycleStatus.DRAFT,
            EventLifecycleStatus.SCHEDULED,
            EventLifecycleStatus.ARCHIVED -> false
        }
    }

    fun resolvedShortSummary(): String =
        shortDescription.ifBlank { description }.trim()

    fun resolvedDateText(): String =
        dateText.ifBlank { com.example.util.JalaliCalendar.formatEpochJalaliDate(startEpochMs, timezoneId) }

    fun resolvedTimeText(): String =
        timeText.ifBlank { com.example.util.JalaliCalendar.formatEpochJalaliTime(startEpochMs, timezoneId) }
}

@Keep
@IgnoreExtraProperties
data class Workshop(
    @DocumentId val id: String = "",
    val title: String = "",
    val instructor: String = "",
    val free: Boolean = true,
    val priceText: String = "",
    val dateText: String = "",
    val timeText: String = "",
    val location: String = "",
    val conditions: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val registrationLink: String = "",
    val linkedEventId: String = "",
    val capacity: String = "",
    val categoryKey: String = "general",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Artist(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val name: String = "",
    val instrument: String = "",
    val biography: String = "",
    val resume: String = "",
    val imageUrl: String = "",
    val aparatLink: String = "",
    val socialLinks: String = "",
    val contactInfo: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Venue(
    @DocumentId val id: String = "",
    val venueType: String = "HALL",
    val genreKey: String = "intro",
    val name: String = "",
    val activityType: String = "",
    val address: String = "",
    val phone: String = "",
    val capacity: String = "",
    val styles: String = "",
    val upcomingPrograms: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val registrationLink: String = "",
    val reservationLink: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CampaignRequirement(
    val id: String = "",
    val instrument: String = "",
    val count: Int = 1,
    val parts: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val title: String = "",
    val colorCategory: String = "RED",
    val ounBaMan: Boolean = false,
    val summary: String = "",
    val description: String = "",
    val goals: String = "",
    val conditions: String = "",
    val imageUrl: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val registrationLink: String = "",
    val participationLink: String = "",
    val contactInfo: String = "",
    val status: String = "ACTIVE",
    val requirements: List<CampaignRequirement> = emptyList(),
    val linkedVenueNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isActiveCampaign: Boolean
        get() = !status.trim().equals("INACTIVE", ignoreCase = true)
}

object CampaignRequirementsCodec {
    private const val TAG_START = "[MOK_REQ]"
    private const val TAG_END = "[/MOK_REQ]"

    fun encodeIntoConditions(
        cleanConditions: String,
        requirements: List<CampaignRequirement>,
        linkedVenueNames: List<String>
    ): String {
        val base = stripEncodedBlock(cleanConditions).trim()
        val cleanReqs = requirements.filter { it.instrument.isNotBlank() }
        val cleanVenues = linkedVenueNames.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanReqs.isEmpty() && cleanVenues.isEmpty()) return base
        val root = org.json.JSONObject().apply {
            put("reqs", org.json.JSONArray().apply {
                cleanReqs.forEach { r ->
                    put(org.json.JSONObject().apply {
                        put("id", r.id.ifBlank { "req_${r.instrument.hashCode()}" })
                        put("instrument", r.instrument.trim())
                        put("count", r.count.coerceAtLeast(1))
                        put("parts", org.json.JSONArray(r.parts.map { it.trim() }.filter { it.isNotBlank() }))
                    })
                }
            })
            put("venues", org.json.JSONArray(cleanVenues))
        }.toString()
        return if (base.isBlank()) "$TAG_START$root$TAG_END" else "$base\n$TAG_START$root$TAG_END"
    }

    fun stripEncodedBlock(rawConditions: String): String {
        val start = rawConditions.indexOf(TAG_START)
        if (start < 0) return rawConditions
        val end = rawConditions.indexOf(TAG_END, start + TAG_START.length)
        if (end < 0) return rawConditions
        return (rawConditions.substring(0, start) + rawConditions.substring(end + TAG_END.length)).trim()
    }

    fun decodeFromConditions(
        rawConditions: String
    ): Triple<String, List<CampaignRequirement>, List<String>> {
        val start = rawConditions.indexOf(TAG_START)
        val end = if (start >= 0) rawConditions.indexOf(TAG_END, start + TAG_START.length) else -1
        if (start < 0 || end < 0) {
            return Triple(rawConditions.trim(), emptyList(), emptyList())
        }
        val jsonStr = rawConditions.substring(start + TAG_START.length, end).trim()
        val cleanCond = stripEncodedBlock(rawConditions)
        return runCatching {
            val obj = org.json.JSONObject(jsonStr)
            val reqArr = obj.optJSONArray("reqs") ?: org.json.JSONArray()
            val reqs = buildList {
                for (i in 0 until reqArr.length()) {
                    val item = reqArr.optJSONObject(i) ?: continue
                    val inst = item.optString("instrument").trim()
                    if (inst.isBlank()) continue
                    val partsArr = item.optJSONArray("parts") ?: org.json.JSONArray()
                    val parts = buildList {
                        for (p in 0 until partsArr.length()) {
                            val pt = partsArr.optString(p).trim()
                            if (pt.isNotBlank()) add(pt)
                        }
                    }
                    add(
                        CampaignRequirement(
                            id = item.optString("id").ifBlank { "req_$i" },
                            instrument = inst,
                            count = item.optInt("count", 1).coerceAtLeast(1),
                            parts = parts
                        )
                    )
                }
            }
            val venArr = obj.optJSONArray("venues") ?: org.json.JSONArray()
            val venues = buildList {
                for (i in 0 until venArr.length()) {
                    val v = venArr.optString(i).trim()
                    if (v.isNotBlank()) add(v)
                }
            }
            Triple(cleanCond, reqs, venues)
        }.getOrElse {
            Triple(cleanCond, emptyList(), emptyList())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val logoUrl: String = "",
    val imageUrl: String = "",
    val address: String = "",
    val phone: String = "",
    val products: String = "",
    val services: String = "",
    val website: String = "",
    val socialLinks: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactSettings(
    @DocumentId val id: String = "default",
    val academyName: String = "MOK | تشکل‌های موسیقی کرمانشاه",
    val teacherName: String = "",
    val primaryPhone: String = "+989183596901",
    val supportText: String = "هرجا سؤال یا مشکلی داشتید، با ما تماس بگیرید.",
    val aboutText: String = "MOK شبکه پیونددهنده و راهنمای تشکل‌های مستقل موسیقی کرمانشاه است.",
    val workingHours: String = "",
    val address: String = "کرمانشاه",
    val socialLinks: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val phone: String = "",
    val requestType: String = "CONTACT",
    val targetTitle: String = "",
    val description: String = "",
    val organizationId: String = "",
    val participantRole: String = "",
    val instrument: String = "",
    val ambassadorId: String = "",
    val ambassadorName: String = "",
    val status: String = "NEW",
    val assignedTo: String = "",
    val reviewNotes: String = "",
    val oneTimeCode: String = "",
    val codeGeneratedAt: String = "",
    val codeUsedAt: String = "",
    val reviewedByAdminId: String = "",
    val reviewedAt: String = "",
    val statusHistory: List<RequestStatusHistoryEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object UserRequestStatus {
    const val NEW = "NEW"
    const val REVIEWED = "REVIEWED"
    const val REVIEWING = "REVIEWING"
    const val NEEDS_INFO = "NEEDS_INFO"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val SUSPENDED = "SUSPENDED"
    const val RESOLVED = "RESOLVED"
    const val CLOSED = "CLOSED"

    val allowedStatuses: Set<String> = setOf(
        NEW, REVIEWED, REVIEWING, NEEDS_INFO, APPROVED, REJECTED, SUSPENDED, RESOLVED, CLOSED
    )

    val adminActionStatuses: List<String> = listOf(
        NEW, REVIEWING, NEEDS_INFO, APPROVED, SUSPENDED, REJECTED, CLOSED
    )

    val filterStatuses: List<Pair<String, String>> = listOf(
        "ALL" to "همه",
        NEW to "جدید",
        REVIEWING to "در حال بررسی",
        NEEDS_INFO to "نیاز به تکمیل",
        APPROVED to "تأییدشده",
        SUSPENDED to "معلق",
        REJECTED to "ردشده",
        CLOSED to "مختومه"
    )

    fun labelFa(raw: String): String = when (raw.trim().uppercase()) {
        NEW -> "جدید"
        REVIEWED -> "بررسی‌شده"
        REVIEWING -> "در حال بررسی"
        NEEDS_INFO -> "نیاز به تکمیل"
        APPROVED -> "تأییدشده"
        REJECTED -> "ردشده"
        SUSPENDED -> "معلق"
        RESOLVED -> "تکمیل‌شده"
        CLOSED -> "مختومه"
        else -> raw
    }
}

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val roomType: String = "HOUSE",
    val scopeKey: String = "",
    val description: String = "",
    val allowMedia: Boolean = true,
    val memberIds: List<String> = emptyList(),
    val createdBy: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "USER",
    val messageType: String = "TEXT",
    val text: String = "",
    val attachmentUrl: String = "",
    val sharedWorkTitle: String = "",
    val replyToId: String = "",
    val replyPreview: String = "",
    val attachmentName: String = "",
    val attachmentSizeBytes: Long = 0L,
    val attachmentMime: String = "",
    val readBy: List<String> = emptyList(),
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val roomId: String = "",
    val messageId: String = "",
    val reportedUserId: String = "",
    val reportedUserName: String = "",
    val reason: String = "",
    val status: String = "NEW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockerId: String = "",
    val blockedUserId: String = "",
    val blockedUserName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupProductionRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val membersSummary: String = "",
    val organizationId: String = "",
    val organizationTitle: String = "",
    val activityType: String = "",
    val genre: String = "",
    val neededInstruments: String = "",
    val projectDetails: String = "",
    val rehearsalVenue: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val ownerType: String = "STORE", // STORE, HOUSE, VENUE, ORG, PLATFORM
    val ownerId: String = "",
    val ownerTitle: String = "",
    val title: String = "",
    val description: String = "",
    val productType: String = "PHYSICAL", // PHYSICAL, DIGITAL, SERVICE, COURSE
    val categoryTitle: String = "",
    val priceText: String = "",
    val saleStatus: String = "AVAILABLE", // AVAILABLE, INQUIRY, SOLD_OUT, COMING_SOON
    val purchaseLink: String = "",
    val imageUrl: String = "",
    val mediaUrl: String = "",
    val relatedEventId: String = "",
    val published: Boolean = true,
    val featuredInBargRizan: Boolean = false,
    val showcaseCategory: String = "", // HALL, CLUB, HOUSE, SOCIETY
    val showcaseRank: Long = 0L,
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val phone: String = "",
    val subject: String = "",
    val category: String = "GENERAL",
    val status: String = "OPEN", // OPEN, IN_PROGRESS, ANSWERED, CLOSED
    val priority: String = "NORMAL", // LOW, NORMAL, HIGH
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicketMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val isAdmin: Boolean = false,
    val body: String = "",
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetRole: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "ANNOUNCEMENT",
    val routeKey: String = "HOME",
    val readBy: List<String> = emptyList(),
    val isRead: Boolean = false,
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class OunBaManBranchConfig(
    val key: String = "DARK",
    val title: String = "",
    val subtitle: String = "",
    val description: String = ""
)

data class OunBaManConfig(
    val heroTitle: String = "پویش اون با من",
    val heroSubtitle: String = "تجربه چندلایه پاییزی موسیقی کرمانشاه در چهار شاخه رنگی و سه لایه مفهومی",
    val mantleTitle: String = "لایه گوشته (Mantle)",
    val mantleDescription: String = "جریان درونی انگیزه، تمرین پیوسته و پیوند هنرجو با ریشه‌های موسیقایی.",
    val crustTitle: String = "لایه پوسته (Crust)",
    val crustDescription: String = "تجلی بیرونی اثر، اجراهای صحنه‌ای و همکاری میان‌تشکلی در کرمانشاه.",
    val waterTitle: String = "لایه آب (Water)",
    val waterDescription: String = "سیالیت، احساس، خلق مشترک و هم‌افزایی آزاد میان سبک‌ها و نسل‌ها.",
    val branches: List<OunBaManBranchConfig> = listOf(
        OunBaManBranchConfig("DARK", "شاخه تیره (DARK)", "۶ سبک تخصصی و ساختار رده‌بندی اجرا", "شامل سبک‌های سنتی، پاپ، راک، محلی، کلاسیک و تلفیقی."),
        OunBaManBranchConfig("RED", "شاخه قرمز (RED)", "انرژی، کنش و صحنه‌های پرشور", "برنامه‌ها و فراخوان‌های پرانرژی اجرایی و هم‌نوازی."),
        OunBaManBranchConfig("GREEN", "شاخه سبز (GREEN)", "رویش، آموزش و استعدادهای نو", "مسیر شکوفایی، کارگاه‌ها و هدایت استعدادهای تازه."),
        OunBaManBranchConfig("BLUE", "شاخه آبی (BLUE)", "آرامش، همبستگی و گفتگو", "شبکه ارتباطی، پویش‌های اجتماعی و حمایت فرهنگی.")
    )
)

fun <T> List<T>.distinctByNormalizedId(idSelector: (T) -> String): List<T> {
    if (size <= 1) return this
    val seen = HashSet<String>(size)
    return filter { item ->
        val normalizedId = idSelector(item).trim()
        normalizedId.isEmpty() || seen.add(normalizedId)
    }
}

fun normalizeOunBaManHeroTitle(rawTitle: String): String {
    val trimmed = rawTitle.trim()
    if (trimmed.isEmpty()) return "پویش اون با من"
    return trimmed
        .replace("پویش جهان آن با من", "پویش اون با من")
        .replace("پویش جهان اون با من", "پویش اون با من")
        .replace("آن با من", "اون با من")
}

data class RegistrationFormField(
    val id: String = "",
    val label: String = "",
    val placeholder: String = "",
    val fieldType: String = "TEXT", // TEXT, SELECT
    val step: Int = 2,
    val required: Boolean = false,
    val options: List<String> = emptyList(),
    val active: Boolean = true
)

data class RegistrationFormConfig(
    val enabled: Boolean = true,
    val fields: List<RegistrationFormField> = emptyList()
)

data class AdminDashboardStats(
    val usersCount: Int = 0,
    val organizationsCount: Int = 0,
    val productsCount: Int = 0,
    val eventsCount: Int = 0,
    val workshopsCount: Int = 0,
    val membershipsCount: Int = 0,
    val pendingMembershipsCount: Int = 0,
    val requestsCount: Int = 0,
    val newRequestsCount: Int = 0,
    val chatRoomsCount: Int = 0,
    val directOrGroupRoomsCount: Int = 0,
    val ticketsCount: Int = 0,
    val unansweredTicketsCount: Int = 0,
    val timersCount: Int = 0,
    val chairsCount: Int = 0
)

sealed interface ChatUploadState {
    data object Idle : ChatUploadState
    data class Uploading(val fileName: String, val sizeBytes: Long, val progress: Float) : ChatUploadState
    data class Ready(val url: String, val fileName: String, val sizeBytes: Long, val mimeType: String) : ChatUploadState
    data class Error(val message: String) : ChatUploadState
}

data class LiaisonContact(
    val fullName: String = "",
    val gradeLevel: String = "",
    val className: String = "",
    val responsibility: String = ""
)

data class InternalBanner(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val ctaLabel: String = "مشاهده",
    val placement: String = "ALL", // ALL, HOME, PERFORMANCES, PROGRAMS, CLUBS, CAMPAIGNS
    val targetRouteKey: String = "PROGRAMS",
    val accentColorHex: Long = 0xFF8C1D24,
    val active: Boolean = true,
    val sortOrder: Long = 0L
)

enum class BargRizanEmoji(val symbol: String, val labelFa: String) {
    CLAP("👏", "تشویق"),
    CELEBRATE("🎉", "آفرین"),
    HEART("❤️", "پسند ویژه"),
    FIRE("🔥", "درخشش")
}

data class BargRizanComment(
    val id: String = "",
    val entryId: String = "",
    val userId: String = "",
    val userName: String = "",
    val body: String = "",
    val createdAtText: String = "هم‌اکنون"
)

data class BargRizanMonthlyEntry(
    val id: String = "",
    val monthKey: String = "esfand_1404",
    val monthTitle: String = "اسفند ۱۴۰۴",
    val isCurrentMonth: Boolean = true,
    val performerOrGroupName: String = "",
    val title: String = "",
    val intro: String = "",
    val fullStory: String = "",
    val organizationTitle: String = "",
    val genreOrInstrument: String = "",
    val mediaId: String = "",
    val videoUrl: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val emojiCounts: Map<String, Int> = emptyMap(),
    val status: String = "APPROVED", // APPROVED, PENDING_CHALLENGER, REPLACED
    val challengerNote: String = ""
)

data class PartnerCenterInfo(
    val id: String = "",
    val name: String = "",
    val badge: String = "",
    val shortIntro: String = "",
    val servicesAndCertificates: String = "",
    val conditions: String = "",
    val routeKey: String = "ORG_TRACKS",
    val accentHex: Long = 0xFF1F4E5F
)

data class CertificateCenterInfo(
    val id: String = "",
    val centerName: String = "",
    val certificateTypes: String = "",
    val applicationsAndValue: String = "",
    val conditions: String = "",
    val applicationSteps: String = ""
)

sealed interface AccessCheckResult {
    data object Allowed : AccessCheckResult
    data class Denied(val message: String, val isAtlasUser: Boolean = false) : AccessCheckResult
}

/**
 * Centralized MOK membership & permission enforcement (independent of UI hiding).
 */
object MokAccessPolicy {

    fun isSpecializedOrHigher(session: PortalAuthSession): Boolean {
        if (!session.authenticated) return false
        return session.isAdminSession ||
            session.isAmbassador ||
            session.isAngelsApproved ||
            session.position.isSpecializedTrack
    }

    fun canAccessClubChat(session: PortalAuthSession, roomType: String): AccessCheckResult {
        if (!roomType.equals("CLUB", ignoreCase = true)) {
            return if (session.authenticated) AccessCheckResult.Allowed
            else AccessCheckResult.Denied("برای ورود به فضای گفتگو، ابتدا با حساب کاربری خود وارد شوید.")
        }
        if (session.isAngelsApproved) return AccessCheckResult.Allowed
        return when {
            !session.authenticated -> AccessCheckResult.Denied(
                "گفتگوی کلوب‌ها منحصراً ویژه اعضای تأییدشده جایگاه «انجلسها» است. لطفاً ابتدا وارد شوید."
            )
            session.position == UserPosition.ATLAS -> AccessCheckResult.Denied(
                "دسترسی «اطلس هنرمندان» شامل مشاهده کلوب‌ها و فضاها است؛ ورود به اتاق گفتگوی کلوب‌ها منحصراً برای اعضای تأییدشده «انجلسها» (Angels) فعال می‌باشد.",
                isAtlasUser = true
            )
            else -> AccessCheckResult.Denied(
                "ورود به گفتگوی کلوب‌ها منحصراً ویژه اعضای تأییدشده جایگاه «انجلسها» است."
            )
        }
    }

    fun canAccessSpaceChatRoom(
        session: PortalAuthSession,
        room: ChatRoom,
        spaceMemberships: List<SpaceSubscriptionMember>,
        nowMs: Long = com.example.util.ServerClock.nowMs()
    ): AccessCheckResult {
        if (!session.authenticated) {
            return AccessCheckResult.Denied("برای ورود به فضای گفتگو، ابتدا با حساب کاربری خود وارد شوید.")
        }
        if (session.isAdminSession && !session.isRevoked) {
            return AccessCheckResult.Allowed
        }
        val type = room.roomType.trim().uppercase()
        return when (type) {
            "HOUSE" -> {
                val scopeKey = room.scopeKey.trim()
                val hasActive = spaceMemberships.any { mem ->
                    mem.targetType.equals("HOUSE", ignoreCase = true) &&
                        (mem.targetId.equals(scopeKey, ignoreCase = true) ||
                            "room_${mem.targetId}".equals(room.id, ignoreCase = true)) &&
                        (mem.userId == session.userId ||
                            (session.phone.isNotBlank() && mem.phone == session.phone)) &&
                        mem.isSubscriptionActive(nowMs)
                }
                if (hasActive) AccessCheckResult.Allowed
                else AccessCheckResult.Denied(
                    "ورود به فضای گفت‌وگوی «${room.title}» نیازمند پرداخت و تأیید اشتراک ماهانه این خانه تخصصی است."
                )
            }
            "CLUB" -> {
                val rawScope = room.scopeKey.trim().removePrefix("venue_")
                val hasActiveClubSub = spaceMemberships.any { mem ->
                    val memScope = mem.targetId.trim().removePrefix("venue_")
                    mem.targetType.equals("CLUB", ignoreCase = true) &&
                        (memScope.equals(rawScope, ignoreCase = true) ||
                            mem.targetId.equals(room.scopeKey, ignoreCase = true)) &&
                        (mem.userId == session.userId ||
                            (session.phone.isNotBlank() && mem.phone == session.phone)) &&
                        mem.isSubscriptionActive(nowMs)
                }
                val isSubscriptionClub = rawScope in setOf(
                    "club_traditional",
                    "club_pop",
                    "club_rock",
                    "club_classic"
                )
                if (hasActiveClubSub) {
                    AccessCheckResult.Allowed
                } else if (isSubscriptionClub) {
                    AccessCheckResult.Denied(
                        "دسترسی به گفت‌وگوی اختصاصی «${room.title}» پس از پرداخت و تأیید اشتراک ماهانه این کلوب فعال می‌شود."
                    )
                } else {
                    canAccessClubChat(session, "CLUB")
                }
            }
            else -> AccessCheckResult.Allowed
        }
    }

    fun canJoinEventAsSpectator(session: PortalAuthSession): AccessCheckResult =
        if (session.authenticated) AccessCheckResult.Allowed
        else AccessCheckResult.Denied("برای ثبت‌نام تماشاگر، لطفاً ابتدا وارد حساب کاربری خود شوید.")

    fun canJoinEventAsParticipant(session: PortalAuthSession): AccessCheckResult {
        if (!session.authenticated) {
            return AccessCheckResult.Denied("برای ثبت‌نام اجراکننده / شرکت‌کننده، ابتدا وارد حساب کاربری خود شوید.")
        }
        if (isSpecializedOrHigher(session)) return AccessCheckResult.Allowed
        return AccessCheckResult.Denied(
            "کاربران جایگاه «جامعه عمومی» تنها مجاز به ثبت‌نام به‌عنوان تماشاگر هستند؛ ثبت‌نام شرکت‌کننده / اجراکننده ویژه جامعه اختصاصی، اطلس هنرمندان و انجلسها است."
        )
    }

    fun canJoinWorkshop(session: PortalAuthSession, workshop: Workshop): AccessCheckResult {
        if (!session.authenticated) {
            return AccessCheckResult.Denied("برای ثبت‌نام در کارگاه، لطفاً ابتدا وارد حساب کاربری خود شوید.")
        }
        val cond = workshop.conditions.trim()
        val requiresSpecialized = !workshop.free ||
            cond.contains("تخصصی") ||
            cond.contains("اختصاصی") ||
            cond.contains("انجلس") ||
            cond.contains("انجلز")
        if (!requiresSpecialized || isSpecializedOrHigher(session)) {
            return AccessCheckResult.Allowed
        }
        return AccessCheckResult.Denied(
            "ثبت‌نام در این کارگاه ویژه اعضای جامعه اختصاصی، اطلس هنرمندان و انجلسهای تأییدشده است."
        )
    }

    fun canJoinCampaign(session: PortalAuthSession, campaign: Campaign): AccessCheckResult {
        if (!session.authenticated) {
            return AccessCheckResult.Denied("برای مشارکت در پویش، لطفاً ابتدا وارد حساب کاربری خود شوید.")
        }
        val cond = campaign.conditions.trim()
        val requiresSpecialized = cond.contains("تخصصی") ||
            cond.contains("اختصاصی") ||
            cond.contains("انجلس") ||
            cond.contains("انجلز")
        if (!requiresSpecialized || isSpecializedOrHigher(session)) {
            return AccessCheckResult.Allowed
        }
        return AccessCheckResult.Denied(
            "این پویش ویژه اعضای جامعه اختصاصی، اطلس هنرمندان یا انجلسها است."
        )
    }
}

enum class NotableMemberSector(
    val key: String,
    val titleFa: String,
    val badgeLabel: String,
    val accentHex: Long
) {
    GOLDEN_ANGELS("GOLDEN_ANGELS", "Golden Angels", "گلدن انجلسها", 0xFFD9A83E),
    CLUB("CLUB", "Club", "کلوب‌های موسیقی", 0xFF125A6B),
    HALL("HALL", "گروه‌نوازی و اجرا", "گروه‌نوازی و اجراها", 0xFF0C2B54),
    ATLAS("ATLAS", "Atlas", "اطلس هنرمندان", 0xFF5E1B24);

    companion object {
        fun fromKey(raw: String?): NotableMemberSector {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: GOLDEN_ANGELS
        }
    }
}

data class NotableMember(
    val id: String = "",
    val fullName: String = "",
    val titleOrRole: String = "",
    val sector: String = NotableMemberSector.GOLDEN_ANGELS.key,
    val organizationOrGroup: String = "",
    val instrumentOrSpecialty: String = "",
    val achievementQuote: String = "",
    val story: String = "",
    val photoUrl: String = "",
    val editionTitle: String = "ویژه‌نامه افتخار MOK",
    val featured: Boolean = false,
    val published: Boolean = true,
    val sortOrder: Long = 0L,
    val createdAtText: String = ""
)

enum class SuggestionCategory(val key: String, val titleFa: String) {
    CRITICISM("CRITICISM", "انتقاد، شکایت و پیگیری"),
    PLATFORM_UX("PLATFORM_UX", "پیشنهاد بهبود برنامه و امکانات"),
    NEW_ORG_OR_EVENT("NEW_ORG_OR_EVENT", "تشکل، رویداد یا جشنواره جدید"),
    EDUCATION_WORKSHOP("EDUCATION_WORKSHOP", "آموزش و کارگاه تخصصی"),
    COMMUNITY_CLUBS("COMMUNITY_CLUBS", "کلوب‌ها و هم‌افزایی اعضا"),
    OTHER("OTHER", "سایر ایده‌ها");

    companion object {
        fun fromKey(raw: String?): SuggestionCategory {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: PLATFORM_UX
        }
    }
}

enum class SuggestionStatus(val key: String, val titleFa: String) {
    PENDING("PENDING", "در انتظار بررسی"),
    REVIEWED("REVIEWED", "بررسی‌شده"),
    ACCEPTED("ACCEPTED", "پذیرفته‌شده"),
    IMPLEMENTED("IMPLEMENTED", "اجرا شده"),
    ARCHIVED("ARCHIVED", "بایگانی");

    companion object {
        fun fromKey(raw: String?): SuggestionStatus {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: PENDING
        }
    }
}

data class SuggestionItem(
    val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorPhone: String = "",
    val title: String = "",
    val category: String = SuggestionCategory.PLATFORM_UX.key,
    val description: String = "",
    val status: String = SuggestionStatus.PENDING.key,
    val adminResponse: String = "",
    val isPublicFeatured: Boolean = false,
    val createdAtText: String = "",
    val createdAt: Timestamp? = null
)

enum class CountdownScope(val key: String, val titleFa: String) {
    ALL("ALL", "همه بخش‌ها (خانه و رویدادها)"),
    MUSIC_NIGHTS("MUSIC_NIGHTS", "شب‌های موسیقی کرمانشاه"),
    HALLS("HALLS", "تالارها و سالن‌های اجرا"),
    CLUBS("CLUBS", "کلوب‌ها و باشگاه‌ها"),
    BAND("BAND", "گروه‌نوازی (Band)"),
    CAMPAIGNS("CAMPAIGNS", "پویش‌های فعال");

    companion object {
        fun fromRaw(raw: String?): CountdownScope {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: ALL
        }
    }
}

data class CountdownRemaining(
    val totalMillis: Long,
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val isExpired: Boolean
)

data class ClubPublicProgram(
    val id: String = "",
    val title: String = "",
    val dateTimeText: String = "",
    val location: String = "",
    val description: String = "",
    val details: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L
)

data class MusicClinicProblemAxis(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val subgroups: List<String> = emptyList(),
    val active: Boolean = true,
    val sortOrder: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class EventCountdownTimer(
    @DocumentId val id: String = "",
    val title: String = "",
    val eventDateText: String = "",
    val eventTimeText: String = "",
    val targetEpochMs: Long = 0L,
    val description: String = "",
    val location: String = "",
    val contactPhone: String = "",
    val ticketUrl: String = "",
    val categoryScope: String = CountdownScope.ALL.key,
    val active: Boolean = true,
    val createdBy: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val eventId: String = "",
    val displayTitle: String = "",
    val subText: String = "",
    val posterUrl: String = "",
    val registrationUrl: String = "",
    val displayStartEpochMs: Long = 0L,
    val showDays: Boolean = true,
    val showHours: Boolean = true,
    val showMinutes: Boolean = true,
    val showSeconds: Boolean = true,
    val expiredMessage: String = "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است.",
    val cancelledMessage: String = "این رویداد توسط برگزارکننده لغو شده است.",
    val displayPlacement: String = TimerDisplayPlacement.HOME_AND_EVENT.key,
    val campaignId: String = ""
) {
    val effectivePlacement: TimerDisplayPlacement
        get() = TimerDisplayPlacement.fromRaw(displayPlacement)

    fun resolvedTitle(): String = displayTitle.ifBlank { title }

    fun resolvedSubText(): String = subText.ifBlank { description }

    fun resolvedCampaignId(): String =
        campaignId.trim().ifBlank {
            if (eventId.startsWith("campaign:", ignoreCase = true)) {
                eventId.substringAfter(":").trim()
            } else {
                ""
            }
        }

    fun remainingAt(nowMs: Long = com.example.util.ServerClock.nowMs()): CountdownRemaining {
        val diff = (targetEpochMs - nowMs).coerceAtLeast(0L)
        if (diff <= 0L) {
            return CountdownRemaining(0L, 0L, 0L, 0L, 0L, isExpired = true)
        }
        val totalSec = diff / 1000L
        val days = totalSec / 86_400L
        val hours = (totalSec % 86_400L) / 3_600L
        val minutes = (totalSec % 3_600L) / 60L
        val seconds = totalSec % 60L
        return CountdownRemaining(diff, days, hours, minutes, seconds, isExpired = false)
    }

    fun shouldDisplayAt(
        nowMs: Long = com.example.util.ServerClock.nowMs(),
        linkedEvent: MusicEvent? = null,
        forHome: Boolean = false
    ): Boolean {
        if (!active) return false
        if (displayStartEpochMs > 0L && nowMs < displayStartEpochMs) return false
        val placement = effectivePlacement
        if (forHome && placement == TimerDisplayPlacement.EVENT_ONLY) return false
        if (!forHome && placement == TimerDisplayPlacement.HOME_ONLY) return false
        if (linkedEvent != null) {
            val status = linkedEvent.effectiveLifecycleStatus(nowMs)
            if (status == EventLifecycleStatus.DRAFT ||
                status == EventLifecycleStatus.SCHEDULED ||
                status == EventLifecycleStatus.ARCHIVED
            ) {
                return false
            }
        }
        return true
    }

    fun matchesScope(scopeKey: String): Boolean {
        val normalized = categoryScope.trim().uppercase().ifBlank { CountdownScope.ALL.key }
        return normalized == CountdownScope.ALL.key || normalized == scopeKey.trim().uppercase()
    }
}

@Keep
@IgnoreExtraProperties
data class FreeThinkingChair(
    @DocumentId val id: String = "",
    val title: String = "",
    val topic: String = "",
    val description: String = "",
    val dateText: String = "",
    val timeText: String = "",
    val location: String = "",
    val moderatorName: String = "",
    val capacity: Int = 40,
    val status: String = "UPCOMING", // UPCOMING, OPEN, COMPLETED, CANCELLED
    val allowSpeakerProposal: Boolean = true,
    val organizationId: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChairRegistration(
    @DocumentId val id: String = "",
    val chairId: String = "",
    val chairTitle: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val registrationKind: String = "ATTENDEE", // ATTENDEE, SPEAKER, TOPIC_PROPOSAL
    val proposedTopic: String = "",
    val notes: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminNote: String = "",
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminAuditLog(
    val id: String = "",
    val actorUsername: String = "",
    val actorRole: String = "",
    val actionType: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    val createdAt: String = ""
)

data class StudentOnboardingData(
    val firstName: String = "",
    val lastName: String = "",
    val gradeLevel: String = "",
    val schoolName: String = "",
    val knowsMusic: Boolean? = null,
    val specialtyInstrument: String = "",
    val wantsToLearn: Boolean? = null,
    val phone: String = "",
    val wantsAmbassador: Boolean? = null,
    val completedAtText: String = ""
)

data class HouseSubscriptionConfig(
    val houseId: String = "",
    val monthlyFeeText: String = "",
    val cardNumber: String = "",
    val subscriptionEnabled: Boolean = true,
    val durationDays: Int = 30
)

data class ClubSubscriptionConfig(
    val clubId: String = "",
    val monthlyFeeText: String = "",
    val cardNumber: String = "",
    val accountHolderName: String = "",
    val contactMethod: String = "",
    val capacityCount: Int = 0,
    val active: Boolean = true,
    val durationDays: Int = 30
)

data class SpaceSubscriptionMember(
    val id: String = "",
    val targetType: String = "HOUSE", // HOUSE, CLUB
    val targetId: String = "",
    val targetTitle: String = "",
    val userId: String = "",
    val userName: String = "",
    val phone: String = "",
    val paymentReference: String = "",
    val notes: String = "",
    val status: String = "PENDING_APPROVAL", // PENDING_PAYMENT, PENDING_APPROVAL, ACTIVE, EXPIRED, CANCELLED
    val startedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val adminNote: String = "",
    val createdAtText: String = ""
) {
    fun effectiveStatus(nowMs: Long = com.example.util.ServerClock.nowMs()): String {
        val raw = status.trim().uppercase()
        return if (raw == "ACTIVE" && expiresAtEpochMs > 0L && nowMs > expiresAtEpochMs) {
            "EXPIRED"
        } else {
            raw.ifBlank { "NONE" }
        }
    }

    fun isSubscriptionActive(nowMs: Long = com.example.util.ServerClock.nowMs()): Boolean =
        effectiveStatus(nowMs) == "ACTIVE"

    fun remainingDays(nowMs: Long = com.example.util.ServerClock.nowMs()): Int {
        if (!isSubscriptionActive(nowMs) || expiresAtEpochMs <= nowMs) return 0
        return ((expiresAtEpochMs - nowMs) / 86_400_000L).toInt().coerceAtLeast(1)
    }

    fun statusTitleFa(nowMs: Long = com.example.util.ServerClock.nowMs()): String =
        when (effectiveStatus(nowMs)) {
            "ACTIVE" -> "عضویت فعال"
            "PENDING_PAYMENT" -> "در انتظار پرداخت"
            "PENDING_APPROVAL" -> "در انتظار تأیید"
            "EXPIRED" -> "منقضی‌شده"
            "CANCELLED" -> "لغوشده"
            else -> "بدون اشتراک"
        }
}

object ClubPerformanceWorkflow {
    data class StageSpec(
        val key: String,
        val stepNumber: Int,
        val labelFa: String
    )

    val nineStages: List<StageSpec> = listOf(
        StageSpec("NEW", 1, "۱. ثبت درخواست"),
        StageSpec("IN_REVIEW", 2, "۲. بررسی مدیریت"),
        StageSpec("APPROVED", 3, "۳. تأیید یا تکمیل اطلاعات"),
        StageSpec("TRAINING_PREP", 4, "۴. آموزش و آماده‌سازی"),
        StageSpec("EQUIPMENT_COORD", 5, "۵. هماهنگی تجهیزات"),
        StageSpec("SCHEDULED", 6, "۶. تعیین تالار و زمان اجرا"),
        StageSpec("PERFORMED", 7, "۷. برگزاری اجرا"),
        StageSpec("FILMED_PUBLISHED", 8, "۸. فیلم‌برداری و انتشار"),
        StageSpec("FEEDBACK_OPEN", 9, "۹. دریافت نظرات کاربران")
    )

    val allAllowedStatuses: Set<String> = setOf(
        "NEW",
        "IN_REVIEW",
        "NEEDS_INFO",
        "APPROVED",
        "TRAINING_PREP",
        "EQUIPMENT_COORD",
        "SCHEDULED",
        "PERFORMED",
        "FILMED_PUBLISHED",
        "FEEDBACK_OPEN",
        "REJECTED"
    )

    fun stageIndex(status: String): Int = when (status.trim().uppercase()) {
        "NEW" -> 1
        "IN_REVIEW" -> 2
        "NEEDS_INFO", "APPROVED" -> 3
        "TRAINING_PREP" -> 4
        "EQUIPMENT_COORD" -> 5
        "SCHEDULED" -> 6
        "PERFORMED" -> 7
        "FILMED_PUBLISHED" -> 8
        "FEEDBACK_OPEN" -> 9
        "REJECTED" -> 0
        else -> 1
    }

    fun labelFa(status: String): String = when (status.trim().uppercase()) {
        "IN_REVIEW" -> "در حال بررسی مدیریت"
        "NEEDS_INFO" -> "نیاز به تکمیل اطلاعات"
        "APPROVED" -> "تأییدشده"
        "TRAINING_PREP" -> "آموزش و آماده‌سازی MOK"
        "EQUIPMENT_COORD" -> "هماهنگی تجهیزات"
        "SCHEDULED" -> "تعیین تالار و زمان اجرا"
        "PERFORMED" -> "اجرا برگزار شد"
        "FILMED_PUBLISHED" -> "فیلم‌برداری و انتشار در کلوب"
        "FEEDBACK_OPEN" -> "دریافت نظرات کاربران"
        "REJECTED" -> "ردشده"
        else -> "ثبت درخواست"
    }
}

data class ClubExecutiveRequest(
    val id: String = "",
    val clubId: String = "",
    val clubTitle: String = "",
    val requestKind: String = "EXECUTION", // EXECUTION, MUSIC_IDEA, HOUSE_ENSEMBLE
    val userId: String = "",
    val userName: String = "",
    val phone: String = "",
    val title: String = "",
    val preferredVenueCity: String = "",
    val equipmentNeeds: String = "",
    val needsFilming: Boolean = false,
    val description: String = "",
    val status: String = "NEW", // 9-stage workflow + NEEDS_INFO / REJECTED
    val adminNote: String = "",
    val createdAtText: String = "",
    val spaceType: String = "CLUB", // CLUB or HOUSE
    val ensembleName: String = "",
    val groupMembersSummary: String = "",
    val neededInstruments: String = "",
    val trainingSupportNote: String = "",
    val hallAssignment: String = "",
    val scheduledDateTimeText: String = "",
    val publishedVideoMediaId: String = "",
    val publishedVideoUrl: String = ""
) {
    fun stageNumber(): Int = ClubPerformanceWorkflow.stageIndex(status)

    fun statusTitleFa(): String = ClubPerformanceWorkflow.labelFa(status)
}

data class SpacePieceProposal(
    val id: String = "",
    val spaceType: String = "CLUB", // CLUB or HOUSE
    val spaceId: String = "",
    val spaceTitle: String = "",
    val proposerUserId: String = "",
    val proposerName: String = "",
    val proposerInstrument: String = "",
    val pieceTitle: String = "",
    val composerOrStyle: String = "",
    val description: String = "",
    val neededInstruments: List<String> = emptyList(),
    val interestedUserIds: List<String> = emptyList(),
    val interestedMembersSummary: List<String> = emptyList(),
    val sheetMusicUrl: String = "",
    val status: String = "OPEN", // OPEN, GROUP_FORMED, SUBMITTED_FOR_PERFORMANCE
    val linkedRequestId: String = "",
    val active: Boolean = true,
    val createdAtText: String = ""
) {
    fun statusTitleFa(): String = when (status.trim().uppercase()) {
        "GROUP_FORMED" -> "گروه آماده تشکیل"
        "SUBMITTED_FOR_PERFORMANCE" -> "ارسال‌شده به MOK برای اجرا"
        else -> "در حال جذب هم‌نواز"
    }
}

data class SpaceArchiveComment(
    val id: String = "",
    val mediaId: String = "",
    val spaceType: String = "CLUB",
    val spaceId: String = "",
    val parentCommentId: String = "",
    val userId: String = "",
    val userName: String = "",
    val body: String = "",
    val likedByUserIds: List<String> = emptyList(),
    val active: Boolean = true,
    val createdAtText: String = ""
)

object MokSpaceMappings {
    private val instrumentToHouse: Map<String, String> = mapOf(
        "inst_violinists" to "house_violin",
        "violinists" to "house_violin",
        "inst_pianists" to "house_piano",
        "pianists" to "house_piano",
        "inst_guitarists" to "house_guitar",
        "guitarists" to "house_guitar",
        "inst_flutists" to "house_flute",
        "flutists" to "house_flute",
        "inst_singers" to "house_vocals",
        "singers" to "house_vocals",
        "inst_santoor" to "house_santoor",
        "santoor-players" to "house_santoor",
        "inst_tar_setar" to "house_tar_setar",
        "tar-setar-players" to "house_tar_setar",
        "inst_daf" to "house_daf",
        "daf-players" to "house_daf",
        "inst_percussion" to "house_percussion",
        "percussionists" to "house_percussion"
    )

    private val houseToInstrument: Map<String, String> = mapOf(
        "house_violin" to "inst_violinists",
        "house_piano" to "inst_pianists",
        "house_guitar" to "inst_guitarists",
        "house_flute" to "inst_flutists",
        "house_vocals" to "inst_singers",
        "house_santoor" to "inst_santoor",
        "house_tar_setar" to "inst_tar_setar",
        "house_daf" to "inst_daf",
        "house_percussion" to "inst_percussion"
    )

    fun resolveHouseId(idOrSlugOrKey: String): String {
        val raw = idOrSlugOrKey.trim()
        if (raw.startsWith("house_")) return raw
        instrumentToHouse[raw]?.let { return it }
        val low = raw.lowercase()
        return when {
            low.contains("violin") || raw.contains("ویولن") -> "house_violin"
            low.contains("piano") || raw.contains("پیانو") -> "house_piano"
            low.contains("guitar") || raw.contains("گیتار") -> "house_guitar"
            low.contains("flute") || low.contains("flutist") || raw.contains("فلوت") -> "house_flute"
            low.contains("vocal") || low.contains("singer") || raw.contains("آواز") || raw.contains("خوانند") -> "house_vocals"
            low.contains("santoor") || raw.contains("سنتور") -> "house_santoor"
            low.contains("tar") || raw.contains("تار") -> "house_tar_setar"
            low.contains("percussion") || raw.contains("کوبه") || raw.contains("تنبک") -> "house_percussion"
            low.contains("daf") || raw.contains("دف") -> "house_daf"
            else -> raw
        }
    }

    fun resolveInstrumentCategoryIdForHouse(houseId: String): String =
        houseToInstrument[resolveHouseId(houseId)] ?: ""

    fun resolveClubVenueId(clubOrVenueId: String): String {
        val raw = clubOrVenueId.trim()
        if (raw.startsWith("venue_club_")) return raw
        return when (raw) {
            "club_traditional" -> "venue_club_traditional"
            "club_pop" -> "venue_club_pop"
            "club_rock" -> "venue_club_rock"
            "club_classic" -> "venue_club_classic"
            else -> if (raw.startsWith("club_")) "venue_$raw" else raw
        }
    }

    fun resolveGenreClubId(clubOrVenueId: String): String {
        val raw = clubOrVenueId.trim()
        if (raw.startsWith("venue_club_")) return raw.removePrefix("venue_")
        return raw
    }

    fun matchesSameClub(a: String, b: String): Boolean {
        if (a.isBlank() || b.isBlank()) return false
        return resolveGenreClubId(a).equals(resolveGenreClubId(b), ignoreCase = true)
    }

    fun matchesSameHouse(a: String, b: String): Boolean {
        if (a.isBlank() || b.isBlank()) return false
        return resolveHouseId(a).equals(resolveHouseId(b), ignoreCase = true)
    }

    val coreFourClubIds: Set<String> = setOf(
        "club_traditional",
        "club_pop",
        "club_rock",
        "club_classic",
        "venue_club_traditional",
        "venue_club_pop",
        "venue_club_rock",
        "venue_club_classic"
    )
}

/**
 * Future-ready infrastructure model for "اجراها ← تالارها".
 * Supports banner, event details, ticketing, and future detail modules
 * (watch performance, ticket, gallery, videos, likes, comments, share, chat, voice).
 * Current user UI stays hidden until Management activates hall listings.
 */
data class ManagedHallBanner(
    val id: String = "",
    val title: String = "",
    val bannerImageUrl: String = "",
    val description: String = "",
    val eventDateTimeText: String = "",
    val ticketUrl: String = "",
    val address: String = "",
    val active: Boolean = false,
    val sortOrder: Long = 0L
)



