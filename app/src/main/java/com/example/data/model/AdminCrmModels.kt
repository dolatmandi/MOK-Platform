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
    val trackKey: String = "",
    val startAt: String = "",
    val endAt: String = "",
    val startAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val daysRemaining: Int = 0,
    val isExpiringSoon: Boolean = false,
    val rejectionReason: String = "",
    val cancellationReason: String = "",
    val renewalCount: Int = 0,
    val requestNote: String = ""
)

data class CrmMemberRecord(
    val userId: String = "",
    val publicUsername: String = "",
    val adminUsername: String = "",
    val linkedAdminId: String = "",
    val fullName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val role: String = "USER",
    val roleLabel: String = "کاربر عادی",
    val isAdminAccount: Boolean = false,
    val isOrdinaryUser: Boolean = false,
    val isPrimaryOwner: Boolean = false,
    val adminPermissions: List<String> = emptyList(),
    val hasDuplicatePhone: Boolean = false,
    val organizationId: String = "",
    val primaryInstrument: String = "",
    val avatarUrl: String = "",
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
    val membershipStatusSummary: String = "NONE", // ACTIVE, PENDING, EXPIRED, SUSPENDED, REJECTED, REVOKED, NONE
    val membershipCount: Int = 0,
    val activeMembershipCount: Int = 0,
    val pendingMembershipCount: Int = 0,
    val expiredMembershipCount: Int = 0,
    val revokedMembershipCount: Int = 0,
    val rejectedMembershipCount: Int = 0,
    val ticketCount: Int = 0,
    val openTicketCount: Int = 0,
    val memberships: List<CrmMembershipEntry> = emptyList(),
    val city: String = "",
    val specialty: String = "",
    val bio: String = "",
    val isProfileCreated: Boolean = false,
    val isProfileComplete: Boolean = false,
    val profileCompletedBy: String = "NONE",
    val profileCompletionPercent: Int = 0,
    val profileCreatedAt: String = "",
    val profileUpdatedAt: String = "",
    val createdAt: String = "",
    val subscriptionStatus: String = "NONE",
    val subscriptionTitle: String = "",
    val subscriptionStartAt: String = "",
    val subscriptionEndAt: String = "",
    val subscriptionStartAtMs: Long = 0L,
    val subscriptionEndAtMs: Long = 0L,
    val subscriptionDaysRemaining: Int = 0,
    val nearestExpiryAtMs: Long = 0L,
    val latestExpiredAtMs: Long = 0L,
    val activeSubscriptionsCount: Int = 0,
    val expiredSubscriptionsCount: Int = 0,
    val expiringSoon7Count: Int = 0,
    val expiringSoon15Count: Int = 0,
    val expiringSoon30Count: Int = 0
)

data class CrmSummaryCounters(
    val totalUsers: Int = 0,
    val matchedCount: Int = 0,
    val activeAccounts: Int = 0,
    val inactiveAccounts: Int = 0,
    val suspendedAccounts: Int = 0,
    val ordinaryUsers: Int = 0,
    val adminsCount: Int = 0,
    val activeMemberships: Int = 0,
    val pendingMemberships: Int = 0,
    val expiringSoonMemberships: Int = 0,
    val expiredMemberships: Int = 0,
    val revokedMemberships: Int = 0,
    val duplicatePhoneGroupsCount: Int = 0,
    val activeSubscriptionCount: Int = 0,
    val expiring7Count: Int = 0,
    val expiring15Count: Int = 0,
    val expiring30Count: Int = 0,
    val expiredSubscriptionCount: Int = 0,
    val noSubscriptionCount: Int = 0,
    val profileCreatedCount: Int = 0,
    val profileMissingCount: Int = 0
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
    val accountCategory: String = "ALL", // ALL, ACTIVE_MEMBERS, ORDINARY_USERS, ADMINS, PENDING_EXPIRED_REVOKED, DUPLICATE_PHONE
    val includeAdmins: Boolean = true,
    val sectionType: String = "ALL",
    val sectionId: String = "",
    val membershipStatus: String = "ALL",
    val accountStatus: String = "ALL",
    val role: String = "ALL",
    val subscriptionFilter: String = "ALL", // ALL, ACTIVE, EXPIRING_7, EXPIRING_15, EXPIRING_30, EXPIRED, NO_SUBSCRIPTION
    val profileStatusFilter: String = "ALL", // ALL, CREATED, NOT_CREATED
    val registeredFrom: String = "",
    val registeredTo: String = "",
    val lastActiveFrom: String = "",
    val lastActiveTo: String = "",
    val inactiveDaysMin: String = "",
    val sortBy: String = "JOIN_NEWEST",
    val sortDir: String = "desc",
    val page: Int = 1,
    val pageSize: Int = 20
)

data class DuplicatePhoneAccountItem(
    val accountKind: String = "USER",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val normalizedPhone: String = "",
    val role: String = "USER",
    val roleLabel: String = "کاربر عادی",
    val createdAt: String = "",
    val membershipCount: Int = 0,
    val activeMembershipCount: Int = 0,
    val isRevoked: Boolean = false
)

data class DuplicatePhoneGroup(
    val normalizedPhone: String = "",
    val duplicateCount: Int = 0,
    val accounts: List<DuplicatePhoneAccountItem> = emptyList()
)

data class DuplicatePhoneScanResult(
    val totalDuplicatePhones: Int = 0,
    val totalAffectedAccounts: Int = 0,
    val groups: List<DuplicatePhoneGroup> = emptyList()
)

data class UserMergeResult(
    val primaryUserId: String = "",
    val secondaryUserId: String = "",
    val migratedSectionCount: Int = 0,
    val resolvedPhone: String = "",
    val mergedAt: String = ""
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
