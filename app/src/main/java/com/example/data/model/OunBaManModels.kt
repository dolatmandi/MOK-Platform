package com.example.data.model

import androidx.compose.runtime.Immutable

/**
 * Campaign publication and participation status shared by Oon Ba Man needs/opportunities
 * and campaign videos. Preserves content visibility even when FULL or CLOSED.
 */
enum class OunBaManCampaignStatus(
    val key: String,
    val labelFa: String,
    val isAcceptingParticipation: Boolean
) {
    ACTIVE("ACTIVE", "فعال • پذیرش مشارکت", true),
    FULL("FULL", "ظرفیت تکمیل است", false),
    PAUSED("PAUSED", "متوقف‌شده موقت", false),
    HIDDEN("HIDDEN", "مخفی (فقط مدیر)", false),
    CLOSED("CLOSED", "پایان پذیرش مشارکت", false);

    companion object {
        fun fromKey(raw: String?): OunBaManCampaignStatus = when (raw?.trim()?.uppercase()) {
            "ACTIVE", "OPEN", "ACCEPTED", "IN_PROGRESS" -> ACTIVE
            "FULL" -> FULL
            "PAUSED" -> PAUSED
            "HIDDEN" -> HIDDEN
            "CLOSED", "COMPLETED" -> CLOSED
            else -> ACTIVE
        }
    }
}

enum class OunBaManContentType(
    val key: String,
    val labelFa: String
) {
    IMAGE("IMAGE", "تصویری"),
    VIDEO("VIDEO", "ویدیویی"),
    TEXT("TEXT", "متنی"),
    GALLERY("GALLERY", "گالری تصاویر");

    companion object {
        fun fromKey(raw: String?): OunBaManContentType =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: TEXT
    }
}

enum class OunBaManUrgencyLevel(
    val key: String,
    val labelFa: String
) {
    LOW("LOW", "عادی"),
    NORMAL("NORMAL", "متوسط"),
    HIGH("HIGH", "مهم"),
    URGENT("URGENT", "فوری");

    companion object {
        fun fromKey(raw: String?): OunBaManUrgencyLevel = when (raw?.trim()?.uppercase()) {
            "LOW" -> LOW
            "NORMAL", "MEDIUM" -> NORMAL
            "HIGH" -> HIGH
            "URGENT", "CRITICAL", "IMMEDIATE" -> URGENT
            else -> NORMAL
        }
    }
}

enum class OunBaManPublicationStatus(
    val key: String,
    val labelFa: String
) {
    DRAFT("DRAFT", "پیش‌نویس"),
    PUBLISHED("PUBLISHED", "منتشرشده"),
    PAUSED("PAUSED", "متوقف"),
    COMPLETED("COMPLETED", "تکمیل‌شده");

    companion object {
        fun fromKey(raw: String?): OunBaManPublicationStatus = when (raw?.trim()?.uppercase()) {
            "DRAFT", "HIDDEN" -> DRAFT
            "PUBLISHED", "ACTIVE", "FULL", "OPEN" -> PUBLISHED
            "PAUSED" -> PAUSED
            "COMPLETED", "CLOSED" -> COMPLETED
            else -> PUBLISHED
        }
    }
}

@Immutable
data class OunBaManMediaItem(
    val url: String = "",
    val caption: String = "",
    val order: Int = 0,
    val isFeatured: Boolean = false
)

@Immutable
data class OunBaManCallOutcome(
    val outcome: String = "",
    val note: String = "",
    val actorName: String = "",
    val atMs: Long = 0L
)

@Immutable
data class OunBaManParticipationStatusEvent(
    val statusKey: String = "",
    val note: String = "",
    val actorName: String = "",
    val atMs: Long = 0L
)

enum class OunBaManParticipationStatus(
    val key: String,
    val labelFa: String
) {
    NEW("NEW", "جدید"),
    PENDING("PENDING", "در انتظار بررسی"),
    PENDING_REVIEW("PENDING_REVIEW", "در حال بررسی کارشناس"),
    CONTACTED("CONTACTED", "تماس گرفته شده"),
    APPROVED("APPROVED", "تأیید شده"),
    IN_PROGRESS("IN_PROGRESS", "در حال انجام"),
    COMPLETED("COMPLETED", "انجام شده"),
    REJECTED("REJECTED", "رد شده"),
    CANCELLED("CANCELLED", "لغو شده");

    companion object {
        fun fromKey(raw: String?): OunBaManParticipationStatus = when (raw?.trim()?.uppercase()) {
            "NEW" -> NEW
            "PENDING", "REVIEWING" -> PENDING_REVIEW
            "PENDING_REVIEW" -> PENDING_REVIEW
            "CONTACTED" -> CONTACTED
            "APPROVED" -> APPROVED
            "IN_PROGRESS" -> IN_PROGRESS
            "COMPLETED" -> COMPLETED
            "REJECTED" -> REJECTED
            "CANCELLED" -> CANCELLED
            else -> NEW
        }
    }
}

@Immutable
data class OunBaManAdminReply(
    val text: String = "",
    val adminName: String = "مدیریت پویش اون با من",
    val adminUsername: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Immutable
data class OunBaManVideoItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val explanatoryText: String = "",
    val promoText: String = "",
    val externalLink: String = "",
    val contactPhone: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val mediaType: String = "DIRECT_VIDEO", // DIRECT_VIDEO | APARAT
    val linkedNeedId: String = "",
    val linkedNeedTitle: String = "",
    val totalCapacity: Int = 0,
    val registeredCount: Int = 0,
    val effectiveTotalCapacity: Int = 0,
    val effectiveRegisteredCount: Int = 0,
    val statusKey: String = OunBaManCampaignStatus.ACTIVE.key,
    val effectiveStatusKey: String = OunBaManCampaignStatus.ACTIVE.key,
    val authorName: String = "",
    val publishedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val parsedStatus: OunBaManCampaignStatus
        get() = OunBaManCampaignStatus.fromKey(statusKey)

    val parsedEffectiveStatus: OunBaManCampaignStatus
        get() = OunBaManCampaignStatus.fromKey(effectiveStatusKey.ifBlank { statusKey })

    val resolvedCapacity: Int
        get() = if (effectiveTotalCapacity > 0) effectiveTotalCapacity else totalCapacity

    val resolvedRegistered: Int
        get() = if (effectiveTotalCapacity > 0) effectiveRegisteredCount else registeredCount

    val remainingCapacity: Int
        get() = if (resolvedCapacity > 0) (resolvedCapacity - resolvedRegistered).coerceAtLeast(0) else -1

    val isFull: Boolean
        get() = parsedEffectiveStatus == OunBaManCampaignStatus.FULL ||
            (resolvedCapacity > 0 && resolvedRegistered >= resolvedCapacity)

    val isParticipationOpen: Boolean
        get() = parsedEffectiveStatus == OunBaManCampaignStatus.ACTIVE && !isFull
}

@Immutable
data class OunBaManParticipationRequest(
    val id: String = "",
    val targetType: String = "CAMPAIGN", // NEED | VIDEO | CAMPAIGN
    val needId: String = "",
    val needTitle: String = "",
    val videoId: String = "",
    val videoTitle: String = "",
    val applicantUserId: String = "",
    val isGuest: Boolean = false,
    val linkingStatus: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val applicantName: String = "",
    val phone: String = "",
    val city: String = "کرمانشاه",
    val skillOrPlan: String = "",
    val message: String = "",
    val statusKey: String = OunBaManParticipationStatus.NEW.key,
    val assignedSpecialistId: String = "",
    val assignedSpecialistName: String = "",
    val internalNotes: String = "",
    val adminNotes: String = "",
    val publicResponse: String = "",
    val callOutcomes: List<OunBaManCallOutcome> = emptyList(),
    val statusHistory: List<OunBaManParticipationStatusEvent> = emptyList(),
    val createdAtMs: Long = 0L,
    val createdAtText: String = "",
    val updatedAtMs: Long = 0L
) {
    val parsedStatus: OunBaManParticipationStatus
        get() = OunBaManParticipationStatus.fromKey(statusKey)
}

enum class OunBaManCityNeedStatus(
    val key: String,
    val labelFa: String
) {
    NEW("NEW", "جدید"),
    REVIEWING("REVIEWING", "در حال بررسی"),
    REVIEWED("REVIEWED", "بررسی‌شده"),
    FOLLOW_UP("FOLLOW_UP", "در حال پیگیری"),
    RESOLVED("RESOLVED", "انجام‌شده"),
    ARCHIVED("ARCHIVED", "بایگانی");

    companion object {
        fun fromKey(raw: String?): OunBaManCityNeedStatus =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: NEW
    }
}

@Immutable
data class OunBaManCityNeedHistoryItem(
    val id: String = "",
    val type: String = "",
    val title: String = "",
    val status: String = "",
    val createdAt: String = ""
)

@Immutable
data class OunBaManApplicantContext(
    val hasAccount: Boolean = false,
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    val primaryInstrument: String = "",
    val registeredAt: String = "",
    val memberships: List<OunBaManCityNeedHistoryItem> = emptyList(),
    val participations: List<OunBaManCityNeedHistoryItem> = emptyList(),
    val previousRequests: List<OunBaManCityNeedHistoryItem> = emptyList()
) {
    val hasAnyHistory: Boolean
        get() = memberships.isNotEmpty() || participations.isNotEmpty() || previousRequests.isNotEmpty()
}

@Immutable
data class OunBaManCityNeedStatusEvent(
    val statusKey: String = OunBaManCityNeedStatus.NEW.key,
    val note: String = "",
    val actorName: String = "",
    val atMs: Long = 0L,
    val atIso: String = ""
)

@Immutable
data class OunBaManSubmittedNeedItem(
    val id: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val phone: String = "",
    val title: String = "",
    val description: String = "",
    val proposedSolution: String = "",
    val userId: String = "",
    val isGuest: Boolean = true,
    val statusKey: String = OunBaManCityNeedStatus.NEW.key,
    val adminNotes: String = "",
    val reviewedByAdminId: String = "",
    val reviewedAtMs: Long = 0L,
    val reviewedAtIso: String = "",
    val statusHistory: List<OunBaManCityNeedStatusEvent> = emptyList(),
    val applicantContext: OunBaManApplicantContext = OunBaManApplicantContext(),
    val createdAtMs: Long = 0L,
    val createdAtIso: String = "",
    val createdAtText: String = "",
    val updatedAtMs: Long = 0L
) {
    val parsedStatus: OunBaManCityNeedStatus
        get() = OunBaManCityNeedStatus.fromKey(statusKey)

    val displayFullName: String
        get() = fullName.ifBlank { "$firstName $lastName".trim() }.ifBlank { "ثبت‌کننده" }
}

@Immutable
data class OunBaManDashboardSnapshot(
    val comments: List<OunBaManViewpoint> = emptyList(),
    val needs: List<OunBaManNeedItem> = emptyList(),
    val videos: List<OunBaManVideoItem> = emptyList(),
    val participations: List<OunBaManParticipationRequest> = emptyList(),
    val submittedNeeds: List<OunBaManSubmittedNeedItem> = emptyList(),
    val totalSubmittedNeedsCount: Int = 0,
    val newSubmittedNeedsCount: Int = 0,
    val totalCommentsCount: Int = 0,
    val hiddenCommentsCount: Int = 0,
    val updatedAtMs: Long = 0L
)
