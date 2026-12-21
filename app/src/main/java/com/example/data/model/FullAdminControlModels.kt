package com.example.data.model

data class FullAdminSubBranch(
    val key: String,
    val groupFa: String,
    val titleFa: String,
    val legacyTileKey: String = "",
    val sectionKey: String = "",
    val subFilter: String = "",
    val sharedFrom: String = ""
) {
    val isShared: Boolean get() = sharedFrom.isNotBlank()
}

data class FullAdminCategory(
    val key: String,
    val titleFa: String,
    val iconKey: String = "GROUPS",
    val requiredPermission: String = "",
    val subBranches: List<FullAdminSubBranch> = emptyList()
)

data class FullAdminLiveStats(
    val totalMembers: Int = 0,
    val newRequests: Int = 0,
    val reviewingRequests: Int = 0,
    val approvedRequests: Int = 0,
    val rejectedRequests: Int = 0,
    val completedRequests: Int = 0,
    val duplicateRequests: Int = 0,
    val publishedContentCount: Int = 0,
    val activeActivitiesCount: Int = 0,
    val totalRequests: Int = 0,
    val bySection: Map<String, Int> = emptyMap()
)

data class PageCmsContentCard(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val imageUrl: String = "",
    val actionLabel: String = "",
    val actionUrl: String = "",
    val order: Int = 0,
    val active: Boolean = true
)

data class PageCmsFormField(
    val key: String = "",
    val label: String = "",
    val fieldType: String = "TEXT",
    val placeholder: String = "",
    val required: Boolean = false,
    val enabled: Boolean = true,
    val options: List<String> = emptyList(),
    val order: Int = 0
)

data class PageCmsConfig(
    val pageKey: String = "",
    val sectionKey: String = "",
    val pageTitle: String = "",
    val subtitle: String = "",
    val description: String = "",
    val announcementText: String = "",
    val imageUrl: String = "",
    val mediaUrls: List<String> = emptyList(),
    val buttonLabels: Map<String, String> = emptyMap(),
    val sectionOrder: List<String> = emptyList(),
    val disabledSections: List<String> = emptyList(),
    val cards: List<PageCmsContentCard> = emptyList(),
    val formFields: List<PageCmsFormField> = emptyList(),
    val extraMeta: Map<String, String> = emptyMap(),
    val published: Boolean = true,
    val active: Boolean = true,
    val updatedAt: String = "",
    val updatedBy: String = ""
)

data class CentralRequestSectionFilter(
    val key: String,
    val titleFa: String
)

data class FullAdminOverviewPayload(
    val sections: List<FullAdminCategory> = emptyList(),
    val allSectionsCount: Int = 0,
    val stats: FullAdminLiveStats = FullAdminLiveStats(),
    val pageCmsConfigs: Map<String, PageCmsConfig> = emptyMap(),
    val requestSections: List<CentralRequestSectionFilter> = emptyList(),
    val canEditPages: Boolean = false,
    val canEditEvents: Boolean = false,
    val canManageRequests: Boolean = false,
    val serverNowMs: Long = 0L
)

data class CentralRequestAuditEntry(
    val id: String = "",
    val sourceType: String = "",
    val sourceId: String = "",
    val action: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val note: String = "",
    val assignedTo: String = "",
    val actor: String = "",
    val createdAt: String = "",
    val createdAtMs: Long = 0L
)

data class CentralRequestItem(
    val uid: String = "",
    val sourceType: String = "",
    val sourceId: String = "",
    val sectionKey: String = "",
    val subBranchKey: String = "",
    val requestKind: String = "",
    val title: String = "",
    val description: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val phone: String = "",
    val status: String = "NEW",
    val rawStatus: String = "",
    val assignedTo: String = "",
    val adminNote: String = "",
    val createdAtMs: Long = 0L,
    val createdAt: String = "",
    val isDuplicate: Boolean = false,
    val duplicateCount: Int = 1,
    val history: List<CentralRequestAuditEntry> = emptyList()
)

data class CentralRequestsSummary(
    val total: Int = 0,
    val newCount: Int = 0,
    val reviewingCount: Int = 0,
    val approvedCount: Int = 0,
    val rejectedCount: Int = 0,
    val completedCount: Int = 0,
    val archivedCount: Int = 0,
    val duplicateCount: Int = 0,
    val bySection: Map<String, Int> = emptyMap()
)

data class CentralRequestsPayload(
    val records: List<CentralRequestItem> = emptyList(),
    val totalMatched: Int = 0,
    val summary: CentralRequestsSummary = CentralRequestsSummary(),
    val sections: List<CentralRequestSectionFilter> = emptyList(),
    val auditLogs: List<CentralRequestAuditEntry> = emptyList(),
    val serverNowMs: Long = 0L
)

object FullAdminStatusLabels {
    fun toPersian(status: String): String = when (status.trim().uppercase()) {
        "NEW", "PENDING", "OPEN", "SUBMITTED" -> "جدید"
        "REVIEWING", "IN_REVIEW", "REVIEWED", "NEEDS_INFO" -> "در حال بررسی"
        "APPROVED", "ACTIVE", "ACCEPTED" -> "تأییدشده"
        "REJECTED", "DECLINED", "DENIED" -> "ردشده"
        "COMPLETED", "RESOLVED", "CLOSED", "DONE" -> "تکمیل‌شده"
        "ARCHIVED", "SUSPENDED", "EXPIRED", "REVOKED" -> "بایگانی‌شده"
        else -> status.ifBlank { "نامشخص" }
    }

    fun sourceLabel(sourceType: String): String = when (sourceType.trim().uppercase()) {
        "PORTAL_REQUEST" -> "درخواست پورتال"
        "UNIFIED_MEMBERSHIP" -> "عضویت یکپارچه"
        "SECTION_MEMBERSHIP" -> "عضویت ۴ بخش"
        "SUGGESTION" -> "انتقاد / پیشنهاد"
        "EVENT_REGISTRATION" -> "ثبت‌نام رویداد"
        else -> sourceType
    }

    fun sectionLabel(sectionKey: String): String = when (sectionKey.trim().uppercase()) {
        "ENSEMBLES" -> "گروه‌نوازی"
        "EVENTS" -> "رویدادها"
        "WORKSHOPS" -> "کارگاه‌ها"
        "ART_MUSIC" -> "آرت موزیک"
        "EXHIBITIONS" -> "نمایشگاه‌های موسیقی"
        "ORGANIZATIONS" -> "تشکل‌ها"
        "BASES" -> "پایگاه‌ها"
        "MUSIC_CLINIC" -> "کلینیک موسیقی"
        "HOUSES" -> "خانه‌های تخصصی"
        "HALLS" -> "تالار"
        "CLUBS" -> "کلوب‌ها"
        "SPECIALIZED_CLUBS" -> "باشگاه‌های تخصصی"
        "FEEDBACK" -> "انتقادات و پیشنهادات"
        "GENERAL" -> "عمومی / همکاری"
        else -> sectionKey
    }
}
