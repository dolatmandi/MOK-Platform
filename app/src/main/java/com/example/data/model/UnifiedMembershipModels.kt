package com.example.data.model

import androidx.compose.runtime.Immutable
import com.example.util.JalaliCalendar

const val SUBSCRIPTION_EXPIRY_WARNING_TEXT =
    "اعتبار اشتراک شما در حال پایان است. برای تمدید اشتراک خود با کارشناس تماس بگیرید یا تیکت پشتیبانی ثبت کنید."

const val UNIFIED_THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
const val UNIFIED_FIVE_DAYS_MS = 5L * 24L * 60L * 60L * 1000L
const val UNIFIED_DAY_MS = 24L * 60L * 60L * 1000L

enum class MembershipAccessTier(val wireValue: String, val labelFa: String) {
    OPEN_FREE("OPEN_FREE", "آزاد بدون عضویت"),
    PERMANENT("PERMANENT", "عضویت دائمی"),
    SUBSCRIPTION_30D("SUBSCRIPTION_30D", "اشتراک ۳۰ روزه"),
    SUB_AND_APPROVAL("SUB_AND_APPROVAL", "اشتراک + تأیید کارشناس");

    companion object {
        fun fromWire(raw: String): MembershipAccessTier =
            entries.firstOrNull { it.wireValue.equals(raw.trim(), ignoreCase = true) } ?: PERMANENT
    }
}

@Immutable
data class MembershipCatalogItem(
    val key: String,
    val titleFa: String,
    val tier: MembershipAccessTier,
    val categoryFa: String = "",
    val requiresApproval: Boolean = false,
    val requiresSubscription: Boolean = false,
    val btmoEligibleSection: Boolean = false,
    val isClinicRequest: Boolean = false,
    val clinicLabelFa: String = "",
    val allowed: Boolean = false,
    val accessStatus: String = "NONE",
    val effectiveUiStatus: String = "NONE",
    val accessReason: String = "",
    val latestRejectionReason: String = "",
    val hasPendingRenewal: Boolean = false,
    val btmoEligible: Boolean = false,
    val btmoStatusLabelFa: String = "",
    val startAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val daysRemaining: Int = 0,
    val hoursRemaining: Int = 0,
    val isExpiringSoon: Boolean = false
)

@Immutable
data class UnifiedMembershipRecord(
    val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val entitlementKey: String = "",
    val entitlementTitleFa: String = "",
    val tier: MembershipAccessTier = MembershipAccessTier.PERMANENT,
    val categoryFa: String = "",
    val requiresApproval: Boolean = false,
    val requiresSubscription: Boolean = false,
    val requestKind: String = "MEMBERSHIP",
    val requestKindLabelFa: String = "درخواست عضویت",
    val parentRecordId: String = "",
    val appliedToRecordId: String = "",
    val source: String = "APP",
    val isClinicRequest: Boolean = false,
    val targetRef: String = "",
    val ensemblePathId: String = "",
    val pillarId: String = "",
    val pillarTitle: String = "",
    val categoryId: String = "",
    val categoryTitle: String = "",
    val subCategoryId: String = "",
    val subCategoryTitle: String = "",
    val ageGroupKey: String = "",
    val ageGroupTitleFa: String = "",
    val pathBreadcrumbFa: String = "",
    val isDuplicate: Boolean = false,
    val duplicateCount: Int = 1,
    val requestNote: String = "",
    val adminNote: String = "",
    val rejectionReason: String = "",
    val status: String = "PENDING",
    val effectiveUiStatus: String = "PENDING",
    val hasAccess: Boolean = false,
    val btmoEligible: Boolean = false,
    val btmoStatusLabelFa: String = "",
    val hasIdentityConflict: Boolean = false,
    val startAt: String = "",
    val startAtMs: Long = 0L,
    val endAt: String = "",
    val endAtMs: Long = 0L,
    val remainingMs: Long = 0L,
    val daysRemaining: Int = 0,
    val hoursRemaining: Int = 0,
    val isExpiringSoon: Boolean = false,
    val isExpired: Boolean = false,
    val countdownLabelFa: String = "",
    val renewalCount: Int = 0,
    val approvedBy: String = "",
    val reviewedBy: String = "",
    val createdAt: String = "",
    val updatedAt: String = ""
)

@Immutable
data class UnifiedUserSubscriptionCountdown(
    val recordId: String = "",
    val entitlementKey: String = "",
    val entitlementTitleFa: String = "",
    val status: String = "NONE",
    val effectiveUiStatus: String = "NONE",
    val startAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val daysRemaining: Int = 0,
    val hoursRemaining: Int = 0,
    val isExpiringSoon: Boolean = false,
    val isExpired: Boolean = false,
    val countdownLabelFa: String = ""
)

@Immutable
data class UnifiedMembershipAuditEntry(
    val id: String = "",
    val recordId: String = "",
    val userId: String = "",
    val entitlementKey: String = "",
    val requestKind: String = "MEMBERSHIP",
    val action: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val actorUsername: String = "",
    val actorRole: String = "",
    val note: String = "",
    val createdAt: String = ""
)

@Immutable
data class UnifiedEnsembleHierarchyCounts(
    val total: Int = 0,
    val pending: Int = 0,
    val renewalPending: Int = 0,
    val membershipRequests: Int = 0,
    val renewalRequests: Int = 0,
    val duplicates: Int = 0,
    val byPillar: Map<String, Int> = emptyMap(),
    val byCategory: Map<String, Int> = emptyMap(),
    val byAgeGroup: Map<String, Int> = emptyMap(),
    val bySubCategory: Map<String, Int> = emptyMap()
)

@Immutable
data class UnifiedMembershipAdminCounts(
    val total: Int = 0,
    val pending: Int = 0,
    val renewalPending: Int = 0,
    val clinicPending: Int = 0,
    val clinicTotal: Int = 0,
    val activePermanent: Int = 0,
    val activeSubscription: Int = 0,
    val eventRolesPending: Int = 0,
    val atlasPending: Int = 0,
    val ensemblesTotal: Int = 0,
    val ensemblesPending: Int = 0,
    val expiringSoon: Int = 0,
    val expired: Int = 0,
    val rejected: Int = 0,
    val deactivated: Int = 0
)

@Immutable
data class UnifiedMembershipUserOverview(
    val records: List<UnifiedMembershipRecord> = emptyList(),
    val activeSubscriptions: List<UnifiedMembershipRecord> = emptyList(),
    val expiringSoon: List<UnifiedMembershipRecord> = emptyList(),
    val primarySubscription: UnifiedMembershipRecord? = null,
    val catalog: List<MembershipCatalogItem> = emptyList(),
    val warningText: String = "",
    val serverTimeMs: Long = 0L
)

@Immutable
data class UnifiedMembershipAdminOverview(
    val records: List<UnifiedMembershipRecord> = emptyList(),
    val counts: UnifiedMembershipAdminCounts = UnifiedMembershipAdminCounts(),
    val ensembleCounts: UnifiedEnsembleHierarchyCounts = UnifiedEnsembleHierarchyCounts(),
    val byUserCountdown: Map<String, UnifiedUserSubscriptionCountdown> = emptyMap(),
    val auditLogs: List<UnifiedMembershipAuditEntry> = emptyList(),
    val serverTimeMs: Long = 0L
)

@Immutable
data class CountdownDisplaySnapshot(
    val remainingMs: Long,
    val fullDays: Int,
    val hours: Int,
    val ceilDays: Int,
    val isExpiringSoon: Boolean,
    val isExpired: Boolean,
    val labelFa: String,
    val progressFraction: Float
)

object UnifiedMembershipCountdown {
    fun compute(
        status: String,
        requiresSubscription: Boolean,
        startAtMs: Long,
        endAtMs: Long,
        nowMs: Long
    ): CountdownDisplaySnapshot {
        val cleanStatus = status.trim().uppercase()
        if (!requiresSubscription) {
            return CountdownDisplaySnapshot(
                remainingMs = 0L,
                fullDays = 0,
                hours = 0,
                ceilDays = 0,
                isExpiringSoon = false,
                isExpired = false,
                labelFa = if (cleanStatus == "ACTIVE") "دائمی فعال" else statusLabelFa(cleanStatus),
                progressFraction = if (cleanStatus == "ACTIVE") 1f else 0f
            )
        }
        val expired = cleanStatus == "EXPIRED" || (endAtMs > 0L && nowMs >= endAtMs)
        val remaining = if (!expired && endAtMs > nowMs) endAtMs - nowMs else 0L
        val fullDays = if (remaining > 0L) (remaining / UNIFIED_DAY_MS).toInt() else 0
        val hours = if (remaining > 0L) ((remaining % UNIFIED_DAY_MS) / (60L * 60L * 1000L)).toInt() else 0
        val ceilDays = if (remaining > 0L) ((remaining + UNIFIED_DAY_MS - 1L) / UNIFIED_DAY_MS).toInt() else 0
        val expiringSoon = cleanStatus == "ACTIVE" && remaining in 1L..UNIFIED_FIVE_DAYS_MS
        val totalSpan = if (endAtMs > startAtMs && startAtMs > 0L) (endAtMs - startAtMs).toFloat() else UNIFIED_THIRTY_DAYS_MS.toFloat()
        val progress = if (expired || remaining <= 0L) 0f else (remaining.toFloat() / totalSpan).coerceIn(0f, 1f)
        val labelFa = when {
            expired -> "منقضی‌شده"
            cleanStatus != "ACTIVE" -> statusLabelFa(cleanStatus)
            fullDays > 0 -> "${JalaliCalendar.toPersianDigits(fullDays.toString())} روز و ${JalaliCalendar.toPersianDigits(hours.toString())} ساعت مانده"
            else -> "${JalaliCalendar.toPersianDigits(hours.coerceAtLeast(1).toString())} ساعت مانده"
        }
        return CountdownDisplaySnapshot(
            remainingMs = remaining,
            fullDays = fullDays,
            hours = hours,
            ceilDays = ceilDays,
            isExpiringSoon = expiringSoon,
            isExpired = expired,
            labelFa = labelFa,
            progressFraction = progress
        )
    }

    fun statusLabelFa(status: String): String = when (status.trim().uppercase()) {
        "ACTIVE" -> "اشتراک فعال"
        "APPROVED" -> "تأییدشده"
        "PENDING", "UNDER_REVIEW" -> "در انتظار بررسی کارشناس"
        "RENEWAL_PENDING" -> "درخواست تمدید در انتظار تأیید کارشناس"
        "REJECTED" -> "ردشده"
        "EXPIRED" -> "اشتراک منقضی‌شده"
        "DEACTIVATED", "SUSPENDED", "REVOKED" -> "غیرفعال"
        "BTMO_REQUIRED" -> "نیازمند عضویت BTMO"
        "NONE" -> "بدون درخواست"
        "GUEST" -> "مهمان"
        else -> "نامشخص"
    }

    fun requestKindLabelFa(requestKind: String): String =
        if (requestKind.trim().equals("RENEWAL", ignoreCase = true)) "تمدید عضویت" else "درخواست عضویت"

    fun actionLabelFa(action: String): String = when (action.trim().uppercase()) {
        "REQUEST_CREATED" -> "ثبت درخواست عضویت"
        "RENEWAL_REQUEST_CREATED" -> "ثبت درخواست تمدید عضویت"
        "AUTO_ACTIVATE_PERMANENT" -> "فعال‌سازی دائمی خودکار"
        "APPROVE" -> "تأیید کارشناس"
        "REJECT" -> "رد درخواست"
        "ACTIVATE_PERMANENT" -> "فعال‌سازی دائمی"
        "ACTIVATE_30D" -> "فعال‌سازی اشتراک ۳۰ روزه"
        "RENEW_30D" -> "تمدید ۳۰ روزه"
        "DEACTIVATE" -> "غیرفعال‌سازی"
        "AUTO_EXPIRE" -> "انقضای خودکار"
        else -> action
    }

    val defaultClinicRequests: List<Triple<String, String, String>> = listOf(
        Triple(
            "CLINIC_BTMO_REGISTRATION",
            "درخواست و ثبت‌نام در BTMO",
            "اشتراک ۳۰ روزه • بررسی و فعال‌سازی در پنل مدیریت"
        ),
        Triple(
            "CLINIC_CHAIR_SPEAKER",
            "درخواست سخنران و محقق کرسی آزاداندیشی",
            "نیازمند اشتراک ۳۰ روزه و تأیید کارشناس"
        ),
        Triple(
            "CLINIC_MUSIC_NIGHTS_PERFORMER",
            "درخواست اجراکننده شب‌های موسیقی",
            "عضویت دائمی • نیازمند تأیید کارشناس"
        )
    )
}

enum class EventRoleAccessStatus(val labelFa: String) {
    OPEN_DIRECT("دسترسی آزاد"),
    REQUIRES_LOGIN("نیازمند ورود"),
    NOT_REQUESTED("نیازمند تأیید کارشناس"),
    PENDING("در انتظار بررسی"),
    APPROVED("تأیید شده"),
    REJECTED("رد شده"),
    EXPIRED_OR_INACTIVE("منقضی / غیرفعال");
}

@Immutable
data class EventRoleAccessState(
    val entitlementKey: String,
    val titleFa: String,
    val isOpenRole: Boolean,
    val requiresApproval: Boolean,
    val allowed: Boolean,
    val status: EventRoleAccessStatus,
    val messageFa: String,
    val adminNote: String = ""
)

object EventRoleAccessRules {
    val GUEST_OPEN_SECTION_KEYS: Set<String> = setOf(
        "GENERAL_CLUB",
        "STORE",
        "HALL",
        "EVENTS_OPEN"
    )

    val OPEN_EVENT_ROLE_KEYS: Set<String> = setOf(
        "WORKSHOP_VIEWER",
        "CHAIR_VOTER",
        "BIBARANDEH_VIEWER",
        "PANJEREH_VIEWER",
        "MUSIC_NIGHTS_VIEWER",
        "PANJEREH_BUILDER"
    )

    val APPROVAL_REQUIRED_EVENT_ROLE_KEYS: Set<String> = setOf(
        "CHAIR_AMBASSADOR",
        "CHAIR_RESEARCHER",
        "MUSIC_NIGHTS_PERFORMER",
        "BIBARANDEH_PERFORMER",
        "PANJEREH_PERFORMER"
    )

    val EVENT_ROLE_TITLES_FA: Map<String, String> = mapOf(
        "WORKSHOP_VIEWER" to "تماشاگر کارگاه عمومی",
        "CHAIR_VOTER" to "تماشاگر کرسی آزاداندیشی",
        "BIBARANDEH_VIEWER" to "تماشاگر مسابقه بی‌برنده",
        "PANJEREH_VIEWER" to "تماشاگر رویداد پنجره",
        "MUSIC_NIGHTS_VIEWER" to "تماشاگر شب‌های موسیقی",
        "PANJEREH_BUILDER" to "سازنده رویداد پنجره",
        "CHAIR_AMBASSADOR" to "سفیر کرسی آزاداندیشی",
        "CHAIR_RESEARCHER" to "محقق کرسی آزاداندیشی",
        "MUSIC_NIGHTS_PERFORMER" to "اجراکننده شب‌های موسیقی",
        "BIBARANDEH_PERFORMER" to "اجراکننده مسابقه بی‌برنده",
        "PANJEREH_PERFORMER" to "اجراکننده رویداد پنجره"
    )

    fun isOpenRole(entitlementKey: String): Boolean =
        entitlementKey.trim().uppercase() in OPEN_EVENT_ROLE_KEYS

    fun requiresExpertApproval(entitlementKey: String): Boolean =
        entitlementKey.trim().uppercase() in APPROVAL_REQUIRED_EVENT_ROLE_KEYS

    fun resolve(
        entitlementKey: String,
        session: PortalAuthSession,
        overview: UnifiedMembershipUserOverview,
        nowMs: Long = System.currentTimeMillis()
    ): EventRoleAccessState {
        val key = entitlementKey.trim().uppercase()
        val title = EVENT_ROLE_TITLES_FA[key] ?: key
        if (key in OPEN_EVENT_ROLE_KEYS || key in GUEST_OPEN_SECTION_KEYS) {
            return EventRoleAccessState(
                entitlementKey = key,
                titleFa = title,
                isOpenRole = true,
                requiresApproval = false,
                allowed = true,
                status = EventRoleAccessStatus.OPEN_DIRECT,
                messageFa = "دسترسی آزاد بدون نیاز به ثبت‌نام، درخواست عضویت یا تأیید کارشناس."
            )
        }
        if (session.isAdminSession && !session.isRevoked) {
            return EventRoleAccessState(
                entitlementKey = key,
                titleFa = title,
                isOpenRole = false,
                requiresApproval = true,
                allowed = true,
                status = EventRoleAccessStatus.APPROVED,
                messageFa = "دسترسی کامل مدیر و کارشناس فعال است."
            )
        }
        if (!session.authenticated) {
            return EventRoleAccessState(
                entitlementKey = key,
                titleFa = title,
                isOpenRole = false,
                requiresApproval = true,
                allowed = false,
                status = EventRoleAccessStatus.REQUIRES_LOGIN,
                messageFa = "برای ارسال درخواست «$title» ابتدا وارد حساب کاربری خود شوید."
            )
        }
        val latest = overview.records
            .filter { it.entitlementKey.equals(key, ignoreCase = true) }
            .maxByOrNull { it.updatedAt.ifBlank { it.createdAt } }
        val catalogEntry = overview.catalog.firstOrNull { it.key.equals(key, ignoreCase = true) }
        val resolvedStatus = (latest?.status ?: catalogEntry?.accessStatus ?: "NONE").trim().uppercase()
        val isExpiredSub = latest != null && latest.requiresSubscription && latest.endAtMs in 1..nowMs
        return when {
            (resolvedStatus == "ACTIVE" || resolvedStatus == "APPROVED") && !isExpiredSub -> EventRoleAccessState(
                entitlementKey = key,
                titleFa = title,
                isOpenRole = false,
                requiresApproval = true,
                allowed = true,
                status = EventRoleAccessStatus.APPROVED,
                messageFa = "نقش «$title» پس از تأیید کارشناس برای شما فعال شده است.",
                adminNote = latest?.adminNote.orEmpty()
            )
            resolvedStatus == "PENDING" || resolvedStatus == "UNDER_REVIEW" -> EventRoleAccessState(
                entitlementKey = key,
                titleFa = title,
                isOpenRole = false,
                requiresApproval = true,
                allowed = false,
                status = EventRoleAccessStatus.PENDING,
                messageFa = "درخواست «$title» در انتظار بررسی کارشناس است. تا زمان تأیید، امکانات اختصاصی قفل می‌ماند.",
                adminNote = latest?.adminNote.orEmpty()
            )
            resolvedStatus == "REJECTED" -> EventRoleAccessState(
                entitlementKey = key,
                titleFa = title,
                isOpenRole = false,
                requiresApproval = true,
                allowed = false,
                status = EventRoleAccessStatus.REJECTED,
                messageFa = "درخواست «$title» توسط کارشناس رد شده است.",
                adminNote = latest?.adminNote.orEmpty()
            )
            resolvedStatus == "EXPIRED" || resolvedStatus == "DEACTIVATED" || isExpiredSub -> EventRoleAccessState(
                entitlementKey = key,
                titleFa = title,
                isOpenRole = false,
                requiresApproval = true,
                allowed = false,
                status = EventRoleAccessStatus.EXPIRED_OR_INACTIVE,
                messageFa = "اعتبار نقش «$title» به پایان رسیده یا غیرفعال شده است. برای فعال‌سازی مجدد درخواست ثبت کنید.",
                adminNote = latest?.adminNote.orEmpty()
            )
            else -> EventRoleAccessState(
                entitlementKey = key,
                titleFa = title,
                isOpenRole = false,
                requiresApproval = true,
                allowed = false,
                status = EventRoleAccessStatus.NOT_REQUESTED,
                messageFa = "این نقش نیازمند ثبت درخواست و تأیید کارشناس است."
            )
        }
    }
}

