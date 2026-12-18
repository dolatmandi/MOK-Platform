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
    val isClinicRequest: Boolean = false,
    val clinicLabelFa: String = "",
    val allowed: Boolean = false,
    val accessStatus: String = "NONE",
    val accessReason: String = "",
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
    val userName: String = "",
    val userPhone: String = "",
    val entitlementKey: String = "",
    val entitlementTitleFa: String = "",
    val tier: MembershipAccessTier = MembershipAccessTier.PERMANENT,
    val categoryFa: String = "",
    val requiresApproval: Boolean = false,
    val requiresSubscription: Boolean = false,
    val source: String = "APP",
    val isClinicRequest: Boolean = false,
    val targetRef: String = "",
    val requestNote: String = "",
    val adminNote: String = "",
    val status: String = "PENDING",
    val hasAccess: Boolean = false,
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
    val action: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val actorUsername: String = "",
    val actorRole: String = "",
    val note: String = "",
    val createdAt: String = ""
)

@Immutable
data class UnifiedMembershipAdminCounts(
    val total: Int = 0,
    val pending: Int = 0,
    val clinicPending: Int = 0,
    val clinicTotal: Int = 0,
    val activePermanent: Int = 0,
    val activeSubscription: Int = 0,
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
        "ACTIVE", "APPROVED" -> "فعال"
        "PENDING", "UNDER_REVIEW" -> "در انتظار بررسی کارشناس"
        "REJECTED" -> "ردشده"
        "EXPIRED" -> "منقضی‌شده"
        "DEACTIVATED", "SUSPENDED", "REVOKED" -> "غیرفعال"
        "GUEST" -> "مهمان"
        else -> "نامشخص"
    }

    fun actionLabelFa(action: String): String = when (action.trim().uppercase()) {
        "REQUEST_CREATED" -> "ثبت درخواست"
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
