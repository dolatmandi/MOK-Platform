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

enum class OunBaManParticipationStatus(
    val key: String,
    val labelFa: String
) {
    PENDING("PENDING", "در انتظار بررسی"),
    APPROVED("APPROVED", "تأیید شده"),
    REJECTED("REJECTED", "رد شده"),
    CANCELLED("CANCELLED", "لغو شده");

    companion object {
        fun fromKey(raw: String?): OunBaManParticipationStatus =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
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
    val applicantName: String = "",
    val phone: String = "",
    val city: String = "کرمانشاه",
    val skillOrPlan: String = "",
    val message: String = "",
    val statusKey: String = OunBaManParticipationStatus.PENDING.key,
    val adminNotes: String = "",
    val createdAtMs: Long = 0L,
    val createdAtText: String = "",
    val updatedAtMs: Long = 0L
) {
    val parsedStatus: OunBaManParticipationStatus
        get() = OunBaManParticipationStatus.fromKey(statusKey)
}

@Immutable
data class OunBaManDashboardSnapshot(
    val comments: List<OunBaManViewpoint> = emptyList(),
    val needs: List<OunBaManNeedItem> = emptyList(),
    val videos: List<OunBaManVideoItem> = emptyList(),
    val participations: List<OunBaManParticipationRequest> = emptyList(),
    val totalCommentsCount: Int = 0,
    val hiddenCommentsCount: Int = 0,
    val updatedAtMs: Long = 0L
)
