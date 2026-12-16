package com.example.data.model

import androidx.compose.runtime.Immutable
import com.example.util.ServerClock
import kotlin.math.ceil

const val MEMBERSHIP_VALIDITY_DAYS = 30
const val MEMBERSHIP_VALIDITY_MS = 30L * 24L * 60L * 60L * 1000L
const val MEMBERSHIP_EXPIRING_SOON_WINDOW_MS = 5L * 24L * 60L * 60L * 1000L

enum class SectionType(val wireValue: String, val persianLabel: String, val pluralLabel: String) {
    HALL("HALL", "تالار", "تالارها"),
    CLUB("CLUB", "باشگاه / کلوب", "باشگاه‌ها و کلوب‌ها"),
    HOUSE("HOUSE", "خانه", "خانه‌ها"),
    ORGANIZATION("ORGANIZATION", "تشکل", "تشکل‌ها");

    companion object {
        fun fromRaw(raw: String): SectionType {
            return when (raw.trim().uppercase()) {
                "HALL", "HALLS", "VENUE_HALL" -> HALL
                "CLUB", "CLUBS", "GROUP", "CLUB_GROUP" -> CLUB
                "HOUSE", "HOUSES" -> HOUSE
                "ORGANIZATION", "ORG", "ORGANIZATIONS", "SOCIETY" -> ORGANIZATION
                else -> ORGANIZATION
            }
        }
    }
}

enum class SectionMembershipStatus(val wireValue: String, val persianLabel: String) {
    PENDING("PENDING", "در انتظار بررسی"),
    UNDER_REVIEW("UNDER_REVIEW", "در حال بررسی تکمیلی"),
    ACTIVE("ACTIVE", "عضو فعال"),
    SUSPENDED("SUSPENDED", "معلق‌شده"),
    REJECTED("REJECTED", "ردشده"),
    REVOKED("REVOKED", "لغوشده"),
    EXPIRED("EXPIRED", "منقضی‌شده");

    val isPendingBucket: Boolean get() = this == PENDING || this == UNDER_REVIEW
    val grantsAccess: Boolean get() = this == ACTIVE

    companion object {
        fun fromRaw(raw: String): SectionMembershipStatus {
            return when (raw.trim().uppercase()) {
                "ACTIVE", "APPROVED" -> ACTIVE
                "UNDER_REVIEW", "REVIEW", "REVIEWING" -> UNDER_REVIEW
                "SUSPENDED" -> SUSPENDED
                "REJECTED" -> REJECTED
                "REVOKED", "CANCELLED" -> REVOKED
                "EXPIRED" -> EXPIRED
                else -> PENDING
            }
        }
    }
}

enum class SectionManagementAction(val wireValue: String, val buttonLabel: String) {
    APPROVE("APPROVE", "تأیید عضویت"),
    REJECT("REJECT", "رد درخواست"),
    REVOKE("REVOKE", "لغو عضویت"),
    REVIEW("REVIEW", "بررسی تکمیلی"),
    SUSPEND("SUSPEND", "تعلیق موقت"),
    RENEW("RENEW", "تمدید عضویت (۳۰ روز)")
}

@Immutable
data class RenewalHistoryEntry(
    val id: String = "",
    val renewedBy: String = "",
    val actorRole: String = "",
    val renewedAt: String = "",
    val durationDays: Int = MEMBERSHIP_VALIDITY_DAYS,
    val previousStatus: String = "",
    val previousEndAt: String = "",
    val newStartAt: String = "",
    val newEndAt: String = "",
    val preservedRemainingDays: Int = 0,
    val reason: String = ""
)

@Immutable
data class SectionMembershipItem(
    val id: String,
    val userId: String,
    val userName: String = "",
    val userPhone: String = "",
    val userAvatarUrl: String = "",
    val sectionType: SectionType,
    val sectionId: String,
    val sectionTitle: String = "",
    val trackKey: String = "PUBLIC",
    val subUnit: String = "",
    val structureCategory: String = "",
    val structureSubCategory: String = "",
    val status: SectionMembershipStatus = SectionMembershipStatus.PENDING,
    val requestNote: String = "",
    val adminNote: String = "",
    val rejectionReason: String = "",
    val cancellationReason: String = "",
    val reviewedBy: String = "",
    val reviewedAt: String = "",
    val approvedBy: String = "",
    val approvedAt: String = "",
    val startAt: String = "",
    val startAtMs: Long = 0L,
    val endAt: String = "",
    val endAtMs: Long = 0L,
    val expiredAt: String = "",
    val daysRemaining: Int = 0,
    val isExpiringSoon: Boolean = false,
    val renewalCount: Int = 0,
    val renewalHistory: List<RenewalHistoryEntry> = emptyList(),
    val version: Int = 1,
    val createdAt: String = "",
    val updatedAt: String = ""
) {
    fun effectiveStatus(nowMs: Long = ServerClock.nowMs()): SectionMembershipStatus {
        if (status == SectionMembershipStatus.ACTIVE && endAtMs > 0L && nowMs >= endAtMs) {
            return SectionMembershipStatus.EXPIRED
        }
        return status
    }

    fun remainingDaysAt(nowMs: Long = ServerClock.nowMs()): Int {
        val eff = effectiveStatus(nowMs)
        if (eff != SectionMembershipStatus.ACTIVE) return 0
        if (endAtMs <= 0L) return daysRemaining.coerceAtLeast(0)
        val diff = endAtMs - nowMs
        if (diff <= 0L) return 0
        return ceil(diff.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(0)
    }

    fun isExpiringSoonAt(nowMs: Long = ServerClock.nowMs()): Boolean {
        val eff = effectiveStatus(nowMs)
        if (eff != SectionMembershipStatus.ACTIVE) return false
        if (endAtMs <= 0L) return isExpiringSoon
        val diff = endAtMs - nowMs
        return diff in 1L..MEMBERSHIP_EXPIRING_SOON_WINDOW_MS
    }

    fun hasValidAccess(nowMs: Long = ServerClock.nowMs()): Boolean =
        effectiveStatus(nowMs) == SectionMembershipStatus.ACTIVE

    val hasAccess: Boolean get() = hasValidAccess()
    val isPendingGroup: Boolean get() = effectiveStatus().isPendingBucket
}

@Immutable
data class SectionMembershipCounts(
    val total: Int = 0,
    val pending: Int = 0,
    val pendingOnly: Int = 0,
    val underReview: Int = 0,
    val active: Int = 0,
    val expiringSoon: Int = 0,
    val expired: Int = 0,
    val suspended: Int = 0,
    val rejected: Int = 0,
    val revoked: Int = 0
)

@Immutable
data class SectionMembershipAuditLog(
    val id: String,
    val membershipId: String,
    val userId: String,
    val sectionType: SectionType,
    val sectionId: String,
    val actorUsername: String,
    val actorRole: String = "",
    val action: String,
    val previousStatus: String = "",
    val newStatus: String = "",
    val note: String = "",
    val createdAt: String = ""
)

@Immutable
data class SectionMembershipBundle(
    val memberships: List<SectionMembershipItem> = emptyList(),
    val pendingRequests: List<SectionMembershipItem> = emptyList(),
    val activeMembers: List<SectionMembershipItem> = emptyList(),
    val suspendedMembers: List<SectionMembershipItem> = emptyList(),
    val revokedOrRejected: List<SectionMembershipItem> = emptyList(),
    val counts: SectionMembershipCounts = SectionMembershipCounts()
)

@Immutable
data class IdentityChangeRequestItem(
    val id: String,
    val userId: String = "",
    val oldPhone: String = "",
    val newPhone: String = "",
    val requestedFirstName: String = "",
    val requestedLastName: String = "",
    val claimedFullName: String = "",
    val reason: String = "",
    val evidenceNote: String = "",
    val status: String = "PENDING",
    val reviewedBy: String = "",
    val adminNote: String = "",
    val reviewedAt: String = "",
    val createdAt: String = ""
)

@Immutable
data class RecoveryAuditLogItem(
    val id: String,
    val userId: String = "",
    val phone: String = "",
    val eventType: String = "",
    val clientIp: String = "",
    val deviceHint: String = "",
    val createdAt: String = ""
)

@Immutable
data class RecoveryVerificationBundle(
    val session: PortalAuthSession,
    val restoredMemberships: List<OrganizationMembershipItem> = emptyList(),
    val restoredSectionMemberships: List<SectionMembershipItem> = emptyList(),
    val restoredSpaceMemberships: List<SpaceSubscriptionMember> = emptyList(),
    val restoredRequests: List<UserRequest> = emptyList(),
    val passwordUpdated: Boolean = false
)
