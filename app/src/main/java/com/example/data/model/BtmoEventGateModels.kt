package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

enum class BtmoGateMembershipStatus(val wireValue: String, val titleFa: String) {
    NOT_REGISTERED("NOT_REGISTERED", "ثبت‌نام نشده"),
    PENDING("PENDING", "در انتظار بررسی"),
    APPROVED("APPROVED", "عضویت تأییدشده"),
    REJECTED("REJECTED", "تأیید نشده"),
    SUSPENDED("SUSPENDED", "تعلیق / منقضی");

    companion object {
        fun fromWire(raw: String): BtmoGateMembershipStatus {
            val upper = raw.trim().uppercase()
            return entries.firstOrNull { it.wireValue == upper } ?: NOT_REGISTERED
        }
    }
}

data class BtmoVerifiedProfileSummary(
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    val instrumentOrField: String = "",
    val roleTitle: String = "",
    val organizationName: String = ""
)

data class BtmoMembershipGateState(
    val status: BtmoGateMembershipStatus = BtmoGateMembershipStatus.NOT_REGISTERED,
    val isApproved: Boolean = false,
    val membershipId: String = "",
    val applicationId: String = "",
    val trackType: String = "",
    val membershipRole: String = "",
    val approvedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val rejectionReason: String = "",
    val deactivationReason: String = "",
    val syncStatus: String = "NONE",
    val lastSyncedAtMs: Long = 0L,
    val verifiedProfile: BtmoVerifiedProfileSummary = BtmoVerifiedProfileSummary(),
    val isLoading: Boolean = false,
    val errorMessage: String = "",
    val serverChecked: Boolean = false,
    val serverNowMs: Long = 0L
) {
    val canApplyForPerformance: Boolean
        get() = serverChecked && !isLoading && errorMessage.isBlank() && isApproved && status == BtmoGateMembershipStatus.APPROVED
}

enum class EventPerformerApplicationStatus(val wireValue: String, val titleFa: String) {
    DRAFT("DRAFT", "پیش‌نویس"),
    SUBMITTED("SUBMITTED", "ثبت‌شده"),
    UNDER_REVIEW("UNDER_REVIEW", "در حال بررسی"),
    APPROVED("APPROVED", "تأییدشده"),
    REJECTED("REJECTED", "ردشده"),
    NEEDS_CORRECTION("NEEDS_CORRECTION", "نیازمند اصلاح"),
    CANCELLED("CANCELLED", "لغوشده");

    companion object {
        fun fromWire(raw: String): EventPerformerApplicationStatus {
            val upper = raw.trim().uppercase()
            return entries.firstOrNull { it.wireValue == upper } ?: SUBMITTED
        }
    }
}

data class EventPerformerApplicationRecord(
    val id: String = "",
    val userId: String = "",
    val eventKey: String = "",
    val eventTitleFa: String = "",
    val status: EventPerformerApplicationStatus = EventPerformerApplicationStatus.SUBMITTED,
    val applicantFullName: String = "",
    val applicantPhone: String = "",
    val applicantCity: String = "",
    val membershipId: String = "",
    val membershipRole: String = "",
    val performanceTitle: String = "",
    val genreOrStyle: String = "",
    val instrumentOrSkill: String = "",
    val experience: String = "",
    val notes: String = "",
    val preferredSlot: String = "",
    val durationMinutes: Int = 0,
    val groupSize: Int = 1,
    val portfolioUrl: String = "",
    val reviewerName: String = "",
    val reviewerRole: String = "",
    val reviewerNotes: String = "",
    val rejectionReason: String = "",
    val reviewedAtMs: Long = 0L,
    val createdAtMs: Long = 0L
) {
    val isActive: Boolean
        get() = status == EventPerformerApplicationStatus.DRAFT ||
            status == EventPerformerApplicationStatus.SUBMITTED ||
            status == EventPerformerApplicationStatus.UNDER_REVIEW ||
            status == EventPerformerApplicationStatus.NEEDS_CORRECTION ||
            status == EventPerformerApplicationStatus.APPROVED
}

data class BtmoSyncLogRecord(
    val id: String = "",
    val userId: String = "",
    val sourceSystem: String = "BTMO",
    val targetSystem: String = "MOK",
    val operation: String = "",
    val referenceId: String = "",
    val membershipId: String = "",
    val membershipStatus: String = "",
    val status: String = "",
    val errorMessage: String = "",
    val retryCount: Int = 0,
    val createdAtMs: Long = 0L
)

object BtmoEventGateJsonMapper {
    fun parseGateState(json: JSONObject?): BtmoMembershipGateState {
        if (json == null) return BtmoMembershipGateState()
        val vp = json.optJSONObject("verifiedProfile")
        val status = BtmoGateMembershipStatus.fromWire(json.optString("status", "NOT_REGISTERED"))
        val isApproved = json.optBoolean("isApproved", false) && status == BtmoGateMembershipStatus.APPROVED
        return BtmoMembershipGateState(
            status = status,
            isApproved = isApproved,
            membershipId = json.optString("membershipId", ""),
            applicationId = json.optString("applicationId", ""),
            trackType = json.optString("trackType", ""),
            membershipRole = json.optString("membershipRole", ""),
            approvedAtMs = json.optLong("approvedAtMs", 0L),
            expiresAtMs = json.optLong("expiresAtMs", 0L),
            rejectionReason = json.optString("rejectionReason", ""),
            deactivationReason = json.optString("deactivationReason", ""),
            syncStatus = json.optString("syncStatus", "NONE"),
            lastSyncedAtMs = json.optLong("lastSyncedAtMs", 0L),
            verifiedProfile = BtmoVerifiedProfileSummary(
                userId = vp?.optString("userId", "") ?: "",
                firstName = vp?.optString("firstName", "") ?: "",
                lastName = vp?.optString("lastName", "") ?: "",
                fullName = vp?.optString("fullName", "") ?: "",
                phone = vp?.optString("phone", "") ?: "",
                city = vp?.optString("city", "") ?: "",
                instrumentOrField = vp?.optString("instrumentOrField", "") ?: "",
                roleTitle = vp?.optString("roleTitle", "") ?: "",
                organizationName = vp?.optString("organizationName", "") ?: ""
            ),
            isLoading = false,
            errorMessage = "",
            serverChecked = true,
            serverNowMs = json.optLong("serverNowMs", 0L)
        )
    }

    fun parsePerformerApplication(json: JSONObject?): EventPerformerApplicationRecord? {
        if (json == null) return null
        val id = json.optString("id", "").trim()
        if (id.isEmpty()) return null
        val snap = json.optJSONObject("applicantSnapshot")
        val mem = json.optJSONObject("btmoMembershipSnapshot")
        val form = json.optJSONObject("formData")
        return EventPerformerApplicationRecord(
            id = id,
            userId = json.optString("userId", ""),
            eventKey = json.optString("eventKey", ""),
            eventTitleFa = json.optString("eventTitleFa", ""),
            status = EventPerformerApplicationStatus.fromWire(json.optString("status", "SUBMITTED")),
            applicantFullName = snap?.optString("fullName", "") ?: "",
            applicantPhone = snap?.optString("phone", "") ?: "",
            applicantCity = form?.optString("city", "").orEmpty().ifBlank { snap?.optString("city", "") ?: "" },
            membershipId = mem?.optString("membershipId", "") ?: "",
            membershipRole = mem?.optString("membershipRole", "").orEmpty().ifBlank { snap?.optString("membershipRole", "") ?: "" },
            performanceTitle = form?.optString("performanceTitle", "") ?: "",
            genreOrStyle = form?.optString("genreOrStyle", "") ?: "",
            instrumentOrSkill = form?.optString("instrumentOrSkill", "") ?: "",
            experience = form?.optString("experience", "") ?: "",
            notes = form?.optString("notes", "") ?: "",
            preferredSlot = form?.optString("preferredSlot", "") ?: "",
            durationMinutes = form?.optInt("durationMinutes", 0) ?: 0,
            groupSize = form?.optInt("groupSize", 1) ?: 1,
            portfolioUrl = form?.optString("portfolioUrl", "") ?: "",
            reviewerName = json.optString("reviewerName", ""),
            reviewerRole = json.optString("reviewerRole", ""),
            reviewerNotes = json.optString("reviewerNotes", ""),
            rejectionReason = json.optString("rejectionReason", ""),
            reviewedAtMs = json.optLong("reviewedAtMs", 0L),
            createdAtMs = json.optLong("createdAtMs", 0L)
        )
    }

    fun parsePerformerApplicationList(arr: JSONArray?): List<EventPerformerApplicationRecord> {
        if (arr == null) return emptyList()
        val out = ArrayList<EventPerformerApplicationRecord>(arr.length())
        for (i in 0 until arr.length()) {
            parsePerformerApplication(arr.optJSONObject(i))?.let { out.add(it) }
        }
        return out
    }

    fun parseSyncLog(json: JSONObject?): BtmoSyncLogRecord? {
        if (json == null) return null
        val id = json.optString("id", "").trim()
        if (id.isEmpty()) return null
        return BtmoSyncLogRecord(
            id = id,
            userId = json.optString("userId", ""),
            sourceSystem = json.optString("sourceSystem", "BTMO"),
            targetSystem = json.optString("targetSystem", "MOK"),
            operation = json.optString("operation", ""),
            referenceId = json.optString("referenceId", ""),
            membershipId = json.optString("membershipId", ""),
            membershipStatus = json.optString("membershipStatus", ""),
            status = json.optString("status", ""),
            errorMessage = json.optString("errorMessage", ""),
            retryCount = json.optInt("retryCount", 0),
            createdAtMs = json.optLong("createdAtMs", 0L)
        )
    }

    fun parseSyncLogList(arr: JSONArray?): List<BtmoSyncLogRecord> {
        if (arr == null) return emptyList()
        val out = ArrayList<BtmoSyncLogRecord>(arr.length())
        for (i in 0 until arr.length()) {
            parseSyncLog(arr.optJSONObject(i))?.let { out.add(it) }
        }
        return out
    }
}
