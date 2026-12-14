package com.example.data.model

import androidx.compose.runtime.Immutable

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
    PENDING("PENDING", "در انتظار تأیید"),
    UNDER_REVIEW("UNDER_REVIEW", "در حال بررسی تکمیلی"),
    ACTIVE("ACTIVE", "عضو فعال"),
    SUSPENDED("SUSPENDED", "معلق‌شده"),
    REJECTED("REJECTED", "ردشده"),
    REVOKED("REVOKED", "لغو عضویت");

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
    SUSPEND("SUSPEND", "تعلیق موقت")
}

@Immutable
data class SectionMembershipItem(
    val id: String,
    val userId: String,
    val userName: String = "",
    val userPhone: String = "",
    val sectionType: SectionType,
    val sectionId: String,
    val sectionTitle: String = "",
    val trackKey: String = "PUBLIC",
    val subUnit: String = "",
    val status: SectionMembershipStatus = SectionMembershipStatus.PENDING,
    val requestNote: String = "",
    val adminNote: String = "",
    val allowResubmit: Boolean = false,
    val reviewedBy: String = "",
    val reviewedAt: String = "",
    val createdAt: String = "",
    val updatedAt: String = ""
) {
    val hasAccess: Boolean get() = status == SectionMembershipStatus.ACTIVE
    val isPendingGroup: Boolean get() = status.isPendingBucket
}

@Immutable
data class SectionMembershipCounts(
    val total: Int = 0,
    val pending: Int = 0,
    val pendingOnly: Int = 0,
    val underReview: Int = 0,
    val active: Int = 0,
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
