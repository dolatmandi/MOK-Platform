package com.example.data.model

import androidx.compose.runtime.Immutable

/**
 * Navigation routes & hierarchy for the Unified MOK Administration Center
 * («مرکز مدیریت ساختارها و اعضای MOK», «مدیریت ظرفیت‌ها», «ابزارهای مدیریت», «تمامی کاربران MOK»).
 */
enum class AdminCenterCategoryKey(
    val key: String,
    val titleFa: String
) {
    USERS_MEMBERSHIPS("USERS_MEMBERSHIPS", "مدیریت کاربران و عضویت‌ها"),
    CAPACITY_MGMT("CAPACITY_MGMT", "مدیریت یکپارچه ظرفیت‌ها"),
    HOUSES("HOUSES", "مدیریت خانه‌ها"),
    CLUBS("CLUBS", "مدیریت باشگاه‌ها و کلوب‌ها"),
    HALLS("HALLS", "مدیریت تالارها"),
    ORGANIZATIONS("ORGANIZATIONS", "مدیریت تشکل‌ها"),
    ACTIVITIES_CONTENT("ACTIVITIES_CONTENT", "ابزارهای مدیریت"),
    REPORTS_STATS("REPORTS_STATS", "گزارش‌ها و آمار")
}

enum class XlsxExportDataset(
    val wireKey: String,
    val titleFa: String,
    val defaultFilenamePrefix: String
) {
    APPLICATIONS("APPLICATIONS", "درخواست‌های عضویت", "mok_applications"),
    ACTIVE_MEMBERS("ACTIVE_MEMBERS", "اعضای فعال", "mok_active_members"),
    STRUCTURES("STRUCTURES", "ساختارها", "mok_structures"),
    USERS("USERS", "تمامی کاربران", "mok_users"),
    ADMINS("ADMINS", "مدیران سیستم", "mok_admins"),
    CAPACITIES("CAPACITIES", "ظرفیت ساختارها", "mok_capacities")
}

@Immutable
data class AdminCenterNavDestination(
    val routeId: String,
    val category: AdminCenterCategoryKey,
    val title: String,
    val parentTitle: String = category.titleFa,
    val membershipFilterStatus: String = "ALL", // ALL, PENDING, ACTIVE, REJECTED, REVOKED_EXPIRED, EXPIRING_SOON
    val auditMode: Boolean = false,
    val sectionType: SectionType? = null,
    val sectionId: String = "",
    val subCategoryKey: String = "",
    val orgSectorKey: String = "",
    val activityTabKey: String = "EXEC_REQUESTS", // EXEC_REQUESTS, PIECE_PROPOSALS, ARCHIVE_COMMENTS, ARCHIVE, HALLS_INFRA
    val reportTabKey: String = "USERS_MEMBERS"
) {
    val breadcrumbs: List<String>
        get() = listOfNotNull(
            "مرکز مدیریت ساختارها و اعضای MOK",
            category.titleFa,
            title.takeIf { it.isNotBlank() && it != category.titleFa }
        )
}

@Immutable
data class UnifiedStructureItem(
    val id: String,
    val sectionType: SectionType,
    val title: String,
    val subCategoryKey: String = "",
    val subCategoryLabel: String = "",
    val sectorKey: String = "",
    val city: String = "",
    val address: String = "",
    val description: String = "",
    val infrastructure: String = "",
    val equipment: String = "",
    val facilities: List<String> = emptyList(),
    val capacity: Int = 0, // 0 = نامحدود
    val remainingCapacity: Int = -1, // -1 when isUnlimited
    val utilizationPercent: Double = 0.0,
    val isUnlimited: Boolean = capacity <= 0,
    val capacityStatus: String = if (capacity <= 0) "UNLIMITED" else "AVAILABLE", // UNLIMITED, AVAILABLE, NEAR_FULL, FULL, OVER_CAPACITY
    val version: Int = 1,
    val active: Boolean = true,
    val membershipEnabled: Boolean = true,
    val statusLabel: String = "فعال",
    val sourceKind: String = "CORE",
    val assignedManagers: List<String> = emptyList(),
    val activeMembersCount: Int = 0,
    val pendingRequestsCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val expiredCount: Int = 0,
    val rejectedCount: Int = 0,
    val revokedCount: Int = 0,
    val totalMembershipsCount: Int = 0
) {
    val capacityStatusLabelFa: String
        get() = when (capacityStatus.uppercase()) {
            "UNLIMITED" -> "نامحدود"
            "AVAILABLE" -> "دارای ظرفیت"
            "NEAR_FULL" -> "نزدیک به تکمیل"
            "FULL" -> "تکمیل"
            "OVER_CAPACITY" -> "بیش از ظرفیت"
            else -> if (isUnlimited) "نامحدود" else "دارای ظرفیت"
        }
}

@Immutable
data class HierarchicalFilterNode(
    val key: String,
    val label: String,
    val nodeType: String = "ROOT", // ROOT, SECTION_TYPE, SUBGROUP, UNIT
    val sectionType: SectionType? = null,
    val subCategoryKey: String = "",
    val sectionId: String = "",
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val activeCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val children: List<HierarchicalFilterNode> = emptyList()
)

@Immutable
data class UnifiedMembershipKpis(
    val total: Int = 0,
    val pending: Int = 0,
    val pendingOnly: Int = 0,
    val underReview: Int = 0,
    val active: Int = 0,
    val expiringSoon: Int = 0,
    val expired: Int = 0,
    val rejected: Int = 0,
    val revoked: Int = 0,
    val suspended: Int = 0,
    val newToday: Int = 0
)

@Immutable
data class UnifiedMembershipRow(
    val id: String,
    val userId: String,
    val userName: String,
    val userPhone: String = "",
    val userAvatarUrl: String = "",
    val userRole: String = "USER",
    val sectionType: SectionType,
    val sectionTypeLabel: String,
    val sectionId: String,
    val sectionTitle: String,
    val mainCategoryLabel: String,
    val subCategoryLabel: String = "",
    val subUnit: String = "",
    val trackKey: String = "PUBLIC",
    val status: SectionMembershipStatus = SectionMembershipStatus.PENDING,
    val rawStatus: String = "PENDING",
    val requestNote: String = "",
    val adminNote: String = "",
    val rejectionReason: String = "",
    val cancellationReason: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
    val reviewedAt: String = "",
    val reviewedBy: String = "",
    val approvedAt: String = "",
    val approvedBy: String = "",
    val startAt: String = "",
    val startAtMs: Long = 0L,
    val endAt: String = "",
    val endAtMs: Long = 0L,
    val expiredAt: String = "",
    val daysRemaining: Int = 0,
    val isExpiringSoon: Boolean = false,
    val elapsedTimeLabel: String = "—",
    val renewalCount: Int = 0,
    val renewalHistory: List<RenewalHistoryEntry> = emptyList(),
    val version: Int = 1,
    val piiMasked: Boolean = false
) {
    fun toSectionMembershipItem(): SectionMembershipItem = SectionMembershipItem(
        id = id,
        userId = userId,
        userName = userName,
        userPhone = userPhone,
        userAvatarUrl = userAvatarUrl,
        sectionType = sectionType,
        sectionId = sectionId,
        sectionTitle = sectionTitle,
        trackKey = trackKey,
        subUnit = subUnit,
        structureCategory = mainCategoryLabel,
        structureSubCategory = subCategoryLabel,
        status = status,
        requestNote = requestNote,
        adminNote = adminNote,
        rejectionReason = rejectionReason,
        cancellationReason = cancellationReason,
        reviewedBy = reviewedBy,
        reviewedAt = reviewedAt,
        approvedBy = approvedBy,
        approvedAt = approvedAt,
        startAt = startAt,
        startAtMs = startAtMs,
        endAt = endAt,
        endAtMs = endAtMs,
        expiredAt = expiredAt,
        daysRemaining = daysRemaining,
        isExpiringSoon = isExpiringSoon,
        renewalCount = renewalCount,
        renewalHistory = renewalHistory,
        version = version,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Immutable
data class UnifiedMembershipsQuery(
    val filterKey: String = "ALL",
    val statusBucket: String = "ALL", // ALL, PENDING, ACTIVE, EXPIRING_SOON, EXPIRED, REJECTED, REVOKED, REVOKED_EXPIRED, SUSPENDED
    val searchQuery: String = "",
    val sortBy: String = "createdAt", // createdAt, endAt, userName, sectionTitle, status, daysRemaining
    val sortDir: String = "desc", // asc, desc
    val page: Int = 1,
    val pageSize: Int = 20
)

@Immutable
data class UnifiedMembershipsPage(
    val rows: List<UnifiedMembershipRow> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 20,
    val totalPages: Int = 1,
    val kpis: UnifiedMembershipKpis = UnifiedMembershipKpis()
)

@Immutable
data class MembershipDossierUserSummary(
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val avatarUrl: String = "",
    val role: String = "USER",
    val accountStatus: String = "ACTIVE",
    val registrationDate: String = ""
)

@Immutable
data class MembershipDetailDossier(
    val membership: UnifiedMembershipRow? = null,
    val userProfile: MembershipDossierUserSummary? = null,
    val priorMemberships: List<UnifiedMembershipRow> = emptyList(),
    val auditLogs: List<SectionMembershipAuditLog> = emptyList(),
    val structure: UnifiedStructureItem? = null
)

@Immutable
data class UnifiedStructureDetail(
    val structure: UnifiedStructureItem,
    val activeMembers: List<UnifiedMembershipRow> = emptyList(),
    val pendingRequests: List<UnifiedMembershipRow> = emptyList(),
    val expiredOrRevokedMembers: List<UnifiedMembershipRow> = emptyList(),
    val auditLogs: List<SectionMembershipAuditLog> = emptyList(),
    val recentActivities: List<ClubExecutiveRequest> = emptyList()
)

@Immutable
data class StructureSettingsUpdate(
    val sectionType: SectionType,
    val sectionId: String,
    val title: String = "",
    val city: String = "",
    val address: String = "",
    val description: String = "",
    val infrastructure: String = "",
    val equipment: String = "",
    val facilities: List<String> = emptyList(),
    val capacity: Int = 0,
    val active: Boolean = true,
    val membershipEnabled: Boolean = true,
    val expectedVersion: Int? = null
)

@Immutable
data class StructureCategoryStat(
    val categoryKey: String,
    val categoryLabel: String,
    val structuresCount: Int = 0,
    val totalCapacity: Int = 0,
    val activeMembers: Int = 0,
    val pendingRequests: Int = 0,
    val expiringSoon: Int = 0,
    val expiredMembers: Int = 0,
    val rejectedCount: Int = 0,
    val revokedCount: Int = 0
)

@Immutable
data class ManagerPerformanceStat(
    val username: String,
    val role: String = "",
    val approvedCount: Int = 0,
    val rejectedCount: Int = 0,
    val revokedCount: Int = 0,
    val renewedCount: Int = 0,
    val totalActions: Int = 0,
    val lastActionAt: String = ""
)

@Immutable
data class AnalyticsRegistrationTrendPoint(
    val date: String,
    val count: Int
)

@Immutable
data class AnalyticsMembershipTrendPoint(
    val date: String,
    val total: Int,
    val active: Int,
    val pending: Int,
    val expired: Int
)

@Immutable
data class AdminAnalyticsReport(
    val totalUsers: Int = 0,
    val totalUnifiedAccounts: Int = 0,
    val totalAdmins: Int = 0,
    val activeAdminsCount: Int = 0,
    val ordinaryUsersCount: Int = 0,
    val activeUserAccounts: Int = 0,
    val suspendedUserAccounts: Int = 0,
    val totalMemberships: Int = 0,
    val pendingMemberships: Int = 0,
    val activeMemberships: Int = 0,
    val expiringSoonMemberships: Int = 0,
    val expiredMemberships: Int = 0,
    val rejectedMemberships: Int = 0,
    val revokedMemberships: Int = 0,
    val renewalTotalCount: Int = 0,
    val totalStructures: Int = 0,
    val housesCount: Int = 0,
    val clubsCount: Int = 0,
    val hallsCount: Int = 0,
    val organizationsCount: Int = 0,
    val totalCapacityAllStructures: Int = 0,
    val totalOccupiedSlots: Int = 0,
    val overallUtilizationPercent: Double = 0.0,
    val approvalRatePercent: Int = 0,
    val categoryStats: List<StructureCategoryStat> = emptyList(),
    val managerPerformance: List<ManagerPerformanceStat> = emptyList(),
    val registrationTrend: List<AnalyticsRegistrationTrendPoint> = emptyList(),
    val membershipTrend: List<AnalyticsMembershipTrendPoint> = emptyList(),
    val expiringSoonMembers: List<UnifiedMembershipRow> = emptyList(),
    val topStructuresByOccupancy: List<UnifiedStructureItem> = emptyList()
)
