package com.example.data.model

data class CrmMembershipEntry(
    val source: String = "SECTION",
    val id: String = "",
    val sectionType: String = "",
    val sectionTypeLabel: String = "",
    val sectionId: String = "",
    val sectionTitle: String = "",
    val status: String = "PENDING",
    val rawStatus: String = "PENDING",
    val createdAt: String = "",
    val reviewedAt: String = "",
    val reviewedBy: String = "",
    val adminNote: String = "",
    val subUnit: String = "",
    val trackKey: String = ""
)

data class CrmSubscriptionEntry(
    val id: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val targetTitle: String = "",
    val status: String = "NONE",
    val purchaseDate: String = "",
    val startedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val expiresAt: String = "",
    val remainingDays: Int = 0
)

data class CrmMemberRecord(
    val userId: String = "",
    val fullName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val role: String = "USER",
    val roleLabel: String = "کاربر عادی",
    val organizationId: String = "",
    val primaryInstrument: String = "",
    val avatarUrl: String = "",
    val nationalIdMasked: String = "",
    val hasNationalId: Boolean = false,
    val registrationDate: String = "",
    val firstMembershipDate: String = "",
    val lastActiveAt: String = "",
    val inactiveDays: Int = 0,
    val accountActivityStatus: String = "ACTIVE", // ACTIVE, INACTIVE, SUSPENDED
    val isRevoked: Boolean = false,
    val angelsStatus: String = "NONE",
    val categoriesSummary: String = "",
    val destinationsSummary: String = "",
    val categories: List<String> = emptyList(),
    val membershipStatusSummary: String = "NONE", // ACTIVE, PENDING, SUSPENDED, REJECTED, REVOKED, NONE
    val membershipCount: Int = 0,
    val activeMembershipCount: Int = 0,
    val pendingMembershipCount: Int = 0,
    val subscriptionStatus: String = "NONE", // ACTIVE, EXPIRING_SOON, EXPIRED, PENDING, SUSPENDED, NONE
    val subscriptionPurchaseDate: String = "",
    val subscriptionExpiresAt: String = "",
    val remainingSubscriptionDays: Int? = null,
    val ticketCount: Int = 0,
    val openTicketCount: Int = 0,
    val memberships: List<CrmMembershipEntry> = emptyList(),
    val subscriptions: List<CrmSubscriptionEntry> = emptyList()
)

data class CrmSummaryCounters(
    val totalUsers: Int = 0,
    val activeAccounts: Int = 0,
    val inactiveAccounts: Int = 0,
    val suspendedAccounts: Int = 0,
    val activeMemberships: Int = 0,
    val pendingMemberships: Int = 0,
    val expiringSoonSubscriptions: Int = 0,
    val expiredSubscriptions: Int = 0
)

data class CrmFacetOption(
    val id: String = "",
    val title: String = ""
)

data class CrmFacets(
    val organizations: List<CrmFacetOption> = emptyList(),
    val houses: List<CrmFacetOption> = emptyList(),
    val clubs: List<CrmFacetOption> = emptyList(),
    val halls: List<CrmFacetOption> = emptyList()
)

data class CrmMembersPage(
    val members: List<CrmMemberRecord> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 20,
    val totalPages: Int = 1,
    val summary: CrmSummaryCounters = CrmSummaryCounters(),
    val facets: CrmFacets = CrmFacets()
)

data class CrmMemberDetail(
    val member: CrmMemberRecord = CrmMemberRecord(),
    val tickets: List<SupportTicket> = emptyList(),
    val auditLogs: List<AdminAuditLog> = emptyList(),
    val canEditProfile: Boolean = false
)

data class CrmFilterQuery(
    val q: String = "",
    val sectionType: String = "ALL",
    val sectionId: String = "",
    val membershipStatus: String = "ALL",
    val accountStatus: String = "ALL",
    val subscriptionStatus: String = "ALL",
    val expiringWithinDays: String = "",
    val role: String = "ALL",
    val registeredFrom: String = "",
    val registeredTo: String = "",
    val lastActiveFrom: String = "",
    val lastActiveTo: String = "",
    val inactiveDaysMin: String = "",
    val sortBy: String = "createdAt",
    val sortDir: String = "desc",
    val page: Int = 1,
    val pageSize: Int = 15
)

data class NotificationAudiencePreview(
    val matchedCount: Int = 0,
    val pushReadyTokensCount: Int = 0,
    val sampleRecipients: List<CrmMemberRecord> = emptyList()
)

data class NotificationDeliveryLog(
    val id: String = "",
    val notificationId: String = "",
    val notificationTitle: String = "",
    val audienceMode: String = "ALL",
    val targetSummary: String = "",
    val targetedRecipientsCount: Int = 0,
    val targetedTokensCount: Int = 0,
    val status: String = "DISPATCHED_PULL_READY",
    val deliveredCount: Int = 0,
    val failedCount: Int = 0,
    val dispatchedAt: String = ""
)

data class TicketInternalNote(
    val id: String = "",
    val authorUsername: String = "",
    val authorTitle: String = "",
    val authorRole: String = "",
    val note: String = "",
    val createdAt: String = ""
)

data class TicketStatusCounts(
    val all: Int = 0,
    val newCount: Int = 0,
    val pending: Int = 0,
    val inProgress: Int = 0,
    val answered: Int = 0,
    val closed: Int = 0
)

data class AssignableAdminSummary(
    val username: String = "",
    val displayTitle: String = "",
    val role: String = ""
)

data class AdminTicketsPage(
    val tickets: List<SupportTicket> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 15,
    val totalPages: Int = 1,
    val counts: TicketStatusCounts = TicketStatusCounts(),
    val assignableAdmins: List<AssignableAdminSummary> = emptyList()
)

data class AdminTicketDetail(
    val ticket: SupportTicket = SupportTicket(),
    val messages: List<SupportTicketMessage> = emptyList(),
    val assignableAdmins: List<AssignableAdminSummary> = emptyList()
)

data class TicketFilterQuery(
    val q: String = "",
    val status: String = "ALL",
    val category: String = "ALL",
    val priority: String = "ALL",
    val assignedAdmin: String = "ALL",
    val dateFrom: String = "",
    val dateTo: String = "",
    val sortBy: String = "createdAt",
    val sortDir: String = "desc",
    val page: Int = 1,
    val pageSize: Int = 15
)
