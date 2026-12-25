package com.example.data.model

/**
 * Data models for the unified "User Data at a Glance" (داده‌های کاربران در یک نگاه) hub.
 * Strictly zero financial, payment, invoice, transaction, or receipt fields anywhere in this layer.
 */

enum class UserDataHubTimeframe(val key: String, val labelFa: String) {
    DAYS_7("7d", "۷ روز اخیر"),
    DAYS_30("30d", "۳۰ روز اخیر"),
    DAYS_90("90d", "۹۰ روز اخیر"),
    DAYS_365("365d", "یک سال اخیر"),
    ALL("ALL", "کل زمان")
}

data class UserDataHubKpis(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val newUsersInRange: Int = 0,
    val activeSubscriptions: Int = 0,
    val expiredSubscriptions: Int = 0,
    val orgMembers: Int = 0,
    val clubMembers: Int = 0,
    val ambassadors: Int = 0,
    val goldenAngels: Int = 0,
    val atlasUsers: Int = 0,
    val onBaManRequests: Int = 0,
    val newUnreviewedRequests: Int = 0,
    val eventParticipations: Int = 0
)

data class UserDataHubModuleBreakdown(
    val key: String,
    val titleFa: String,
    val subtitleFa: String = "",
    val iconKey: String = "",
    val usersCount: Int = 0,
    val unreadCount: Int = 0
)

data class UserDataHubGrowthPoint(
    val label: String,
    val startMs: Long = 0L,
    val endMs: Long = 0L,
    val newUsers: Int = 0,
    val newRequests: Int = 0
)

data class UserDataHubDashboard(
    val timeframe: String = "30d",
    val generatedAtMs: Long = 0L,
    val kpis: UserDataHubKpis = UserDataHubKpis(),
    val sectionCounters: Map<String, Int> = emptyMap(),
    val moduleBreakdown: List<UserDataHubModuleBreakdown> = emptyList(),
    val growthTrend: List<UserDataHubGrowthPoint> = emptyList()
)

data class UserDataHubUserRow(
    val userId: String,
    val username: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    val primaryInstrument: String = "",
    val role: String = "USER",
    val roleLabel: String = "کاربر عادی",
    val accountStatus: String = "INACTIVE",
    val isRevoked: Boolean = false,
    val subscriptionStatus: String = "NONE",
    val subscriptionTitle: String = "",
    val subscriptionEndAt: String = "",
    val angelsStatus: String = "NONE",
    val organizationId: String = "",
    val organizationTitle: String = "",
    val orgSubCategories: List<String> = emptyList(),
    val sections: List<String> = emptyList(),
    val eventTypes: List<String> = emptyList(),
    val requestStatuses: List<String> = emptyList(),
    val membershipCount: Int = 0,
    val activeMembershipCount: Int = 0,
    val onBaManRequestsCount: Int = 0,
    val eventsCount: Int = 0,
    val openTicketsCount: Int = 0,
    val createdAt: String = "",
    val createdAtMs: Long = 0L,
    val lastActiveAt: String = "",
    val lastActiveAtMs: Long = 0L
) {
    val displayName: String
        get() = fullName.ifBlank { "$firstName $lastName".trim() }.ifBlank { username.ifBlank { phone.ifBlank { userId } } }
}

data class UserDataHubUsersQuery(
    val search: String = "",
    val sectionKey: String = "ALL",
    val orgSubCategory: String = "ALL",
    val accountStatus: String = "ALL",
    val subscriptionStatus: String = "ALL",
    val requestStatus: String = "ALL",
    val eventType: String = "ALL",
    val city: String = "",
    val sortBy: String = "newest",
    val page: Int = 1,
    val pageSize: Int = 25
)

data class UserDataHubUsersPage(
    val items: List<UserDataHubUserRow> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 25,
    val totalPages: Int = 1,
    val availableCities: List<String> = emptyList()
)

data class UserDataHubSectionItem(
    val id: String,
    val kind: String = "",
    val userId: String = "",
    val title: String = "",
    val userName: String = "",
    val phone: String = "",
    val city: String = "",
    val status: String = "",
    val createdAtMs: Long = 0L,
    val subtitle: String = "",
    val sourceType: String = "",
    val pillarId: String = "",
    val pillarTitle: String = "",
    val categoryId: String = "",
    val categoryTitle: String = "",
    val subCategoryId: String = "",
    val subCategoryTitle: String = "",
    val ageGroupKey: String = "",
    val ageGroupTitleFa: String = "",
    val ensemblePathId: String = "",
    val pathBreadcrumbFa: String = ""
)

data class UserDataHubEnsembleAgeCounts(
    val child: Int = 0,
    val teen: Int = 0,
    val adult: Int = 0
)

data class UserDataHubEnsembleSubCategorySummary(
    val id: String,
    val titleFa: String,
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val activeCount: Int = 0,
    val uniqueUsersCount: Int = 0,
    val ageCounts: UserDataHubEnsembleAgeCounts = UserDataHubEnsembleAgeCounts()
)

data class UserDataHubEnsembleCategorySummary(
    val id: String,
    val titleFa: String,
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val activeCount: Int = 0,
    val uniqueUsersCount: Int = 0,
    val ageCounts: UserDataHubEnsembleAgeCounts = UserDataHubEnsembleAgeCounts(),
    val subCategories: List<UserDataHubEnsembleSubCategorySummary> = emptyList()
)

data class UserDataHubEnsemblePillarSummary(
    val id: String,
    val title: String,
    val subtitleFa: String = "",
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val activeCount: Int = 0,
    val uniqueUsersCount: Int = 0,
    val categories: List<UserDataHubEnsembleCategorySummary> = emptyList()
)

data class UserDataHubEnsembleStats(
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val activeCount: Int = 0,
    val uniqueUsersCount: Int = 0,
    val unassignedCount: Int = 0,
    val unassignedPendingCount: Int = 0,
    val unassignedActiveCount: Int = 0,
    val unassignedUniqueUsersCount: Int = 0,
    val pillars: List<UserDataHubEnsemblePillarSummary> = emptyList()
)

data class UserDataHubSectionPage(
    val sectionKey: String,
    val items: List<UserDataHubSectionItem> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 25,
    val totalPages: Int = 1,
    val ensembleHierarchy: UserDataHubEnsembleStats? = null
)

data class UserDataHubDossierSummary(
    val userId: String,
    val username: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    val primaryInstrument: String = "",
    val specialty: String = "",
    val roleLabel: String = "کاربر عادی",
    val accountStatus: String = "INACTIVE",
    val subscriptionStatus: String = "NONE",
    val angelsStatus: String = "NONE",
    val organizationTitle: String = "",
    val createdAt: String = "",
    val lastActiveAt: String = "",
    val profileCompletionPercent: Int = 0
)

data class UserDataHubDossierRecord(
    val title: String,
    val status: String = "",
    val detail: String = "",
    val dateText: String = ""
)

data class UserDataHubDossierSubscription(
    val id: String,
    val title: String,
    val categoryLabel: String = "",
    val status: String = "",
    val startAt: String = "",
    val endAt: String = "",
    val daysRemaining: Int = -1,
    val renewalCount: Int = 0
)

data class UserDataHubDossier(
    val summary: UserDataHubDossierSummary,
    val subscriptions: List<UserDataHubDossierSubscription> = emptyList(),
    val onBaManParticipations: List<UserDataHubDossierRecord> = emptyList(),
    val onBaManCityNeeds: List<UserDataHubDossierRecord> = emptyList(),
    val atlasCity: String = "",
    val atlasInstrument: String = "",
    val atlasRestrictedCount: Int = 0,
    val goldenAngelsStatus: String = "NONE",
    val goldenAngelsRecords: List<UserDataHubDossierRecord> = emptyList(),
    val ambassadors: List<UserDataHubDossierRecord> = emptyList(),
    val organizations: List<UserDataHubDossierRecord> = emptyList(),
    val ensemble: List<UserDataHubDossierRecord> = emptyList(),
    val clubs: List<UserDataHubDossierRecord> = emptyList(),
    val events: List<UserDataHubDossierRecord> = emptyList(),
    val followedHallsCount: Int = 0,
    val guestHallsCount: Int = 0,
    val hallCommentsCount: Int = 0,
    val requests: List<UserDataHubDossierRecord> = emptyList(),
    val tickets: List<UserDataHubDossierRecord> = emptyList(),
    val suggestions: List<UserDataHubDossierRecord> = emptyList(),
    val audioRoomVisits: Int = 0,
    val liveVideoVisits: Int = 0,
    val chatMessagesCount: Int = 0
)

data class UserDataHubPdfDataset(
    val title: String,
    val sheetName: String = "",
    val filename: String = "mok_report.pdf",
    val filterSummary: String = "",
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val count: Int = 0,
    val generatedAtIso: String = ""
)

data class UserDataHubXlsxBinary(
    val filename: String,
    val sheetName: String,
    val count: Int,
    val bytes: ByteArray
)

data class UserDataHubAuditItem(
    val id: String,
    val action: String,
    val actorName: String = "",
    val actorRole: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    val createdAtIso: String = ""
)

fun isStrictUserDataHubRole(role: String, isAdminSession: Boolean): Boolean {
    if (!isAdminSession) return false
    return role.equals("Owner", ignoreCase = true) || role.equals("Admin", ignoreCase = true)
}

fun userDataHubStatusLabelFa(raw: String): String = when (raw.trim().uppercase()) {
    "ACTIVE" -> "فعال"
    "INACTIVE" -> "غیرفعال"
    "SUSPENDED", "REVOKED" -> "محدود / مسدود"
    "EXPIRED" -> "منقضی‌شده"
    "NONE", "" -> "ندارد"
    "NEW" -> "جدید"
    "PENDING", "PENDING_REVIEW" -> "در حال بررسی"
    "CONTACTED" -> "تماس گرفته شده"
    "APPROVED" -> "تأیید شده"
    "IN_PROGRESS" -> "در حال اجرا"
    "COMPLETED" -> "تکمیل‌شده"
    "REJECTED" -> "رد شده"
    "CANCELLED" -> "لغو شده"
    "OPEN" -> "باز"
    "CLOSED" -> "بسته شده"
    else -> raw
}

fun userDataHubActionLabelFa(action: String): String = when (action.trim().uppercase()) {
    "ENTER_HUB_DASHBOARD" -> "ورود به داشبورد داده‌های کاربران"
    "SEARCH_USERS" -> "جستجو در کاربران"
    "VIEW_USER_DOSSIER" -> "مشاهده پرونده جامع کاربر"
    "EXPORT_XLSX" -> "خروجی اکسل (XLSX)"
    "EXPORT_PDF" -> "خروجی PDF"
    else -> action
}
