package com.example.auth

import com.example.data.model.MembershipAccessTier
import com.example.data.model.MembershipCatalogItem
import com.example.data.model.UnifiedMembershipAdminCounts
import com.example.data.model.UnifiedMembershipAdminOverview
import com.example.data.model.UnifiedMembershipAuditEntry
import com.example.data.model.UnifiedMembershipRecord
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.UnifiedUserSubscriptionCountdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

object UnifiedMembershipApiClient {
    suspend fun fetchMyMemberships(
        baseUrl: String,
        token: String
    ): Result<UnifiedMembershipUserOverview> = withContext(Dispatchers.IO) {
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "${baseUrl.trimEnd('/')}/api/portal/membership/me",
            payload = null,
            token = token
        ).map { obj -> parseUserOverview(obj) }
    }

    suspend fun submitRequest(
        baseUrl: String,
        token: String,
        entitlementKey: String,
        source: String = "APP",
        note: String = "",
        targetRef: String = "",
        requestKind: String = "MEMBERSHIP",
        nationalId: String = "",
        confirmProfileOverwrite: Boolean = false,
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null
    ): Result<UnifiedMembershipRecord> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("entitlementKey", entitlementKey.trim())
            put("source", source.trim())
            put("note", note.trim())
            put("targetRef", targetRef.trim())
            put("requestKind", requestKind.trim().uppercase().ifBlank { "MEMBERSHIP" })
            if (nationalId.isNotBlank()) put("nationalId", nationalId.trim())
            if (confirmProfileOverwrite) put("confirmProfileOverwrite", true)
            if (applicantProfileSnapshot != null) {
                put("applicantProfileSnapshot", applicantProfileSnapshot.toJsonObject())
                if (applicantProfileSnapshot.firstName.isNotBlank()) put("firstName", applicantProfileSnapshot.firstName)
                if (applicantProfileSnapshot.lastName.isNotBlank()) put("lastName", applicantProfileSnapshot.lastName)
                if (applicantProfileSnapshot.fullName.isNotBlank()) put("userName", applicantProfileSnapshot.fullName)
                if (applicantProfileSnapshot.phone.isNotBlank()) put("phone", applicantProfileSnapshot.phone)
                if (applicantProfileSnapshot.city.isNotBlank()) put("city", applicantProfileSnapshot.city)
                if (applicantProfileSnapshot.specialty.isNotBlank()) put("specialty", applicantProfileSnapshot.specialty)
            }
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "${baseUrl.trimEnd('/')}/api/portal/membership/requests",
            payload = body,
            token = token
        ).map { obj -> parseRecord(obj) }
    }

    suspend fun submitRenewal(
        baseUrl: String,
        token: String,
        entitlementKey: String,
        source: String = "APP",
        note: String = "",
        targetRef: String = "",
        confirmProfileOverwrite: Boolean = false,
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null
    ): Result<UnifiedMembershipRecord> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("entitlementKey", entitlementKey.trim())
            put("source", source.trim())
            put("note", note.trim())
            put("targetRef", targetRef.trim())
            put("requestKind", "RENEWAL")
            if (confirmProfileOverwrite) put("confirmProfileOverwrite", true)
            if (applicantProfileSnapshot != null) {
                put("applicantProfileSnapshot", applicantProfileSnapshot.toJsonObject())
                if (applicantProfileSnapshot.firstName.isNotBlank()) put("firstName", applicantProfileSnapshot.firstName)
                if (applicantProfileSnapshot.lastName.isNotBlank()) put("lastName", applicantProfileSnapshot.lastName)
                if (applicantProfileSnapshot.fullName.isNotBlank()) put("userName", applicantProfileSnapshot.fullName)
                if (applicantProfileSnapshot.phone.isNotBlank()) put("phone", applicantProfileSnapshot.phone)
            }
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "${baseUrl.trimEnd('/')}/api/portal/membership/renew",
            payload = body,
            token = token
        ).map { obj -> parseRecord(obj) }
    }

    suspend fun fetchAdminMemberships(
        baseUrl: String,
        token: String,
        category: String = "ALL",
        status: String = "ALL",
        query: String = ""
    ): Result<UnifiedMembershipAdminOverview> = withContext(Dispatchers.IO) {
        val catEnc = URLEncoder.encode(category.trim(), "UTF-8")
        val stEnc = URLEncoder.encode(status.trim(), "UTF-8")
        val qEnc = URLEncoder.encode(query.trim(), "UTF-8")
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "${baseUrl.trimEnd('/')}/api/admin/unified-memberships?category=$catEnc&status=$stEnc&q=$qEnc",
            payload = null,
            token = token
        ).map { obj -> parseAdminOverview(obj) }
    }

    suspend fun performAdminAction(
        baseUrl: String,
        token: String,
        recordId: String,
        action: String,
        note: String = "",
        durationDays: Int = 30
    ): Result<UnifiedMembershipRecord> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("recordId", recordId.trim())
            put("action", action.trim().uppercase())
            put("note", note.trim())
            put("durationDays", durationDays.coerceIn(1, 365))
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "${baseUrl.trimEnd('/')}/api/admin/unified-memberships/action",
            payload = body,
            token = token
        ).map { obj -> parseRecord(obj.optJSONObject("record") ?: obj) }
    }

    suspend fun triggerLifecycleSweep(
        baseUrl: String,
        token: String
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "${baseUrl.trimEnd('/')}/api/admin/unified-memberships/sweep",
            payload = JSONObject(),
            token = token
        )
    }

    suspend fun checkEventRoleAccess(
        baseUrl: String,
        token: String,
        entitlementKey: String
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val keyEnc = URLEncoder.encode(entitlementKey.trim(), "UTF-8")
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "${baseUrl.trimEnd('/')}/api/portal/events/role-access?key=$keyEnc",
            payload = null,
            token = token
        )
    }

    private fun parseUserOverview(obj: JSONObject): UnifiedMembershipUserOverview {
        val records = parseRecordList(obj.optJSONArray("records"))
        val activeSubs = parseRecordList(obj.optJSONArray("activeSubscriptions"))
        val expiring = parseRecordList(obj.optJSONArray("expiringSoon"))
        val primary = obj.optJSONObject("primarySubscription")?.let { parseRecord(it) }
        val catalogArr = obj.optJSONArray("catalog") ?: JSONArray()
        val catalog = buildList {
            for (i in 0 until catalogArr.length()) {
                val item = catalogArr.optJSONObject(i) ?: continue
                val access = item.optJSONObject("access")
                add(
                    MembershipCatalogItem(
                        key = item.optString("key"),
                        titleFa = item.optString("titleFa"),
                        tier = MembershipAccessTier.fromWire(item.optString("tier")),
                        categoryFa = item.optString("categoryFa"),
                        requiresApproval = item.optBoolean("requiresApproval", false),
                        requiresSubscription = item.optBoolean("requiresSubscription", false),
                        requiresNationalId = item.optBoolean("requiresNationalId", false),
                        btmoEligibleSection = item.optBoolean("btmoEligibleSection", false),
                        isClinicRequest = item.optBoolean("clinicRequest", false),
                        clinicLabelFa = item.optString("clinicLabelFa"),
                        allowed = access?.optBoolean("allowed", false) ?: false,
                        accessStatus = access?.optString("status", "NONE") ?: "NONE",
                        effectiveUiStatus = access?.optString("effectiveUiStatus", access.optString("status", "NONE")) ?: "NONE",
                        accessReason = access?.optString("reason", "") ?: "",
                        latestRejectionReason = access?.optString("latestRejectionReason", "") ?: "",
                        hasPendingRenewal = access?.optBoolean("hasPendingRenewal", false) ?: false,
                        btmoEligible = access?.optBoolean("btmoEligible", false) ?: false,
                        btmoStatusLabelFa = access?.optString("btmoStatusLabelFa", "") ?: "",
                        startAtMs = access?.optLong("startAtMs", 0L) ?: 0L,
                        endAtMs = access?.optLong("endAtMs", 0L) ?: 0L,
                        daysRemaining = access?.optInt("daysRemaining", 0) ?: 0,
                        hoursRemaining = access?.optInt("hoursRemaining", 0) ?: 0,
                        isExpiringSoon = access?.optBoolean("isExpiringSoon", false) ?: false
                    )
                )
            }
        }
        return UnifiedMembershipUserOverview(
            records = records,
            activeSubscriptions = activeSubs,
            expiringSoon = expiring,
            primarySubscription = primary,
            catalog = catalog,
            warningText = obj.optString("warningText"),
            serverTimeMs = obj.optLong("serverTimeMs", System.currentTimeMillis())
        )
    }

    private fun parseAdminOverview(obj: JSONObject): UnifiedMembershipAdminOverview {
        val records = parseRecordList(obj.optJSONArray("records"))
        val cObj = obj.optJSONObject("counts") ?: JSONObject()
        val counts = UnifiedMembershipAdminCounts(
            total = cObj.optInt("total", records.size),
            pending = cObj.optInt("pending", 0),
            renewalPending = cObj.optInt("renewalPending", 0),
            clinicPending = cObj.optInt("clinicPending", 0),
            clinicTotal = cObj.optInt("clinicTotal", 0),
            activePermanent = cObj.optInt("activePermanent", 0),
            activeSubscription = cObj.optInt("activeSubscription", 0),
            eventRolesPending = cObj.optInt("eventRolesPending", 0),
            atlasPending = cObj.optInt("atlasPending", 0),
            expiringSoon = cObj.optInt("expiringSoon", 0),
            expired = cObj.optInt("expired", 0),
            rejected = cObj.optInt("rejected", 0),
            deactivated = cObj.optInt("deactivated", 0)
        )
        val mapObj = obj.optJSONObject("byUserCountdown") ?: JSONObject()
        val byUser = mutableMapOf<String, UnifiedUserSubscriptionCountdown>()
        val keys = mapObj.keys()
        while (keys.hasNext()) {
            val uid = keys.next()
            val v = mapObj.optJSONObject(uid) ?: continue
            byUser[uid] = UnifiedUserSubscriptionCountdown(
                recordId = v.optString("recordId"),
                entitlementKey = v.optString("entitlementKey"),
                entitlementTitleFa = v.optString("entitlementTitleFa"),
                status = v.optString("status", "NONE"),
                effectiveUiStatus = v.optString("effectiveUiStatus", v.optString("status", "NONE")),
                startAtMs = v.optLong("startAtMs", 0L),
                endAtMs = v.optLong("endAtMs", 0L),
                daysRemaining = v.optInt("daysRemaining", 0),
                hoursRemaining = v.optInt("hoursRemaining", 0),
                isExpiringSoon = v.optBoolean("isExpiringSoon", false),
                isExpired = v.optBoolean("isExpired", false),
                countdownLabelFa = v.optString("countdownLabelFa")
            )
        }
        val auditArr = obj.optJSONArray("auditLogs") ?: JSONArray()
        val audits = buildList {
            for (i in 0 until auditArr.length()) {
                val a = auditArr.optJSONObject(i) ?: continue
                add(
                    UnifiedMembershipAuditEntry(
                        id = a.optString("id"),
                        recordId = a.optString("recordId"),
                        userId = a.optString("userId"),
                        entitlementKey = a.optString("entitlementKey"),
                        requestKind = a.optString("requestKind", "MEMBERSHIP"),
                        action = a.optString("action"),
                        previousStatus = a.optString("previousStatus"),
                        newStatus = a.optString("newStatus"),
                        actorUsername = a.optString("actorUsername"),
                        actorRole = a.optString("actorRole"),
                        note = a.optString("note"),
                        createdAt = a.optString("createdAt")
                    )
                )
            }
        }
        return UnifiedMembershipAdminOverview(
            records = records,
            counts = counts,
            byUserCountdown = byUser,
            auditLogs = audits,
            serverTimeMs = obj.optLong("serverTimeMs", System.currentTimeMillis())
        )
    }

    private fun parseRecordList(arr: JSONArray?): List<UnifiedMembershipRecord> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(parseRecord(o))
            }
        }
    }

    internal fun parseRecord(o: JSONObject): UnifiedMembershipRecord {
        val status = o.optString("status", "PENDING")
        val reqKind = o.optString("requestKind", "MEMBERSHIP")
        val conflictObj = o.optJSONObject("identityConflict") ?: o.optJSONObject("profileSync")
        val hasConflict = conflictObj?.optBoolean("hasConflict", false) ?: false
        return UnifiedMembershipRecord(
            id = o.optString("id"),
            userId = o.optString("userId"),
            firstName = o.optString("firstName"),
            lastName = o.optString("lastName"),
            userName = o.optString("userName"),
            userPhone = o.optString("userPhone"),
            entitlementKey = o.optString("entitlementKey"),
            entitlementTitleFa = o.optString("entitlementTitleFa"),
            tier = MembershipAccessTier.fromWire(o.optString("tier")),
            categoryFa = o.optString("categoryFa"),
            requiresApproval = o.optBoolean("requiresApproval", false),
            requiresSubscription = o.optBoolean("requiresSubscription", false),
            requestKind = reqKind,
            requestKindLabelFa = o.optString("requestKindLabelFa").ifBlank {
                if (reqKind.equals("RENEWAL", ignoreCase = true)) "تمدید عضویت" else "درخواست عضویت"
            },
            parentRecordId = o.optString("parentRecordId"),
            appliedToRecordId = o.optString("appliedToRecordId"),
            source = o.optString("source", "APP"),
            isClinicRequest = o.optBoolean("isClinicRequest", false),
            targetRef = o.optString("targetRef"),
            requestNote = o.optString("requestNote"),
            adminNote = o.optString("adminNote"),
            rejectionReason = o.optString("rejectionReason"),
            status = status,
            effectiveUiStatus = o.optString("effectiveUiStatus", status).ifBlank { status },
            hasAccess = o.optBoolean("hasAccess", false),
            btmoEligible = o.optBoolean("btmoEligible", false),
            btmoStatusLabelFa = o.optString("btmoStatusLabelFa"),
            maskedNationalId = o.optString("maskedNationalId"),
            restrictedNationalId = o.optString("restrictedNationalId"),
            hasIdentityConflict = hasConflict,
            startAt = o.optString("startAt"),
            startAtMs = o.optLong("startAtMs", 0L),
            endAt = o.optString("endAt"),
            endAtMs = o.optLong("endAtMs", 0L),
            remainingMs = o.optLong("remainingMs", 0L),
            daysRemaining = o.optInt("daysRemaining", 0),
            hoursRemaining = o.optInt("hoursRemaining", 0),
            isExpiringSoon = o.optBoolean("isExpiringSoon", false),
            isExpired = o.optBoolean("isExpired", false),
            countdownLabelFa = o.optString("countdownLabelFa"),
            renewalCount = o.optInt("renewalCount", 0),
            approvedBy = o.optString("approvedBy"),
            reviewedBy = o.optString("reviewedBy"),
            createdAt = o.optString("createdAt"),
            updatedAt = o.optString("updatedAt")
        )
    }
}
