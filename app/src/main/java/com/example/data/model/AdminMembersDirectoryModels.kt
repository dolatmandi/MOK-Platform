package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class DirectoryMemberEntry(
    val recordId: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    val primaryInstrument: String = "",
    val membershipStatus: String = "",
    val btmoStatus: String = "NOT_REGISTERED",
    val btmoApproved: Boolean = false,
    val joinedAtMs: Long = 0L
)

data class DirectorySpaceGroup(
    val id: String = "",
    val titleFa: String = "",
    val subtitle: String = "",
    val totalMembers: Int = 0,
    val activeMembers: Int = 0,
    val members: List<DirectoryMemberEntry> = emptyList()
)

data class DirectoryPerformerAppRow(
    val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val eventKey: String = "",
    val eventTitleFa: String = "",
    val status: String = "",
    val statusLabelFa: String = "",
    val performanceTitle: String = "",
    val instrumentOrSkill: String = "",
    val btmoStatus: String = "NOT_REGISTERED",
    val createdAtMs: Long = 0L
)

data class DirectoryBtmoMemberRow(
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    val primaryInstrument: String = "",
    val btmoStatus: String = "NOT_REGISTERED",
    val btmoMembershipId: String = "",
    val btmoRole: String = "",
    val btmoApprovedAtMs: Long = 0L,
    val btmoExpiresAtMs: Long = 0L,
    val btmoRejectionReason: String = "",
    val btmoDeactivationReason: String = "",
    val joinedClubsCount: Int = 0,
    val joinedHousesCount: Int = 0,
    val performerApplicationsCount: Int = 0
)

data class AdminMembersDirectorySummary(
    val totalClubs: Int = 6,
    val totalClubMemberships: Int = 0,
    val totalHouses: Int = 9,
    val totalHouseMemberships: Int = 0,
    val noWinnerContestApps: Int = 0,
    val panjerehApps: Int = 0,
    val btmoApproved: Int = 0,
    val btmoPending: Int = 0,
    val btmoRejected: Int = 0,
    val btmoSuspended: Int = 0
)

data class AdminMembersDirectoryState(
    val clubs: List<DirectorySpaceGroup> = emptyList(),
    val houses: List<DirectorySpaceGroup> = emptyList(),
    val noWinnerContestApps: List<DirectoryPerformerAppRow> = emptyList(),
    val panjerehApps: List<DirectoryPerformerAppRow> = emptyList(),
    val btmoApproved: List<DirectoryBtmoMemberRow> = emptyList(),
    val btmoPending: List<DirectoryBtmoMemberRow> = emptyList(),
    val btmoRejected: List<DirectoryBtmoMemberRow> = emptyList(),
    val btmoSuspended: List<DirectoryBtmoMemberRow> = emptyList(),
    val summary: AdminMembersDirectorySummary = AdminMembersDirectorySummary(),
    val isLoading: Boolean = false,
    val errorMessage: String = "",
    val loaded: Boolean = false
)

data class MemberDossierMembership(
    val recordId: String = "",
    val sectionType: String = "",
    val sectionId: String = "",
    val sectionTitle: String = "",
    val status: String = "",
    val approvedAtMs: Long = 0L
)

data class MemberDossierPerformerApp(
    val id: String = "",
    val eventKey: String = "",
    val eventTitleFa: String = "",
    val status: String = "",
    val statusLabelFa: String = "",
    val performanceTitle: String = "",
    val instrumentOrSkill: String = "",
    val reviewerNotes: String = "",
    val rejectionReason: String = "",
    val createdAtMs: Long = 0L,
    val reviewedAtMs: Long = 0L
)

data class MemberDossierAuditRow(
    val id: String = "",
    val category: String = "",
    val action: String = "",
    val statusSummary: String = "",
    val note: String = "",
    val timestampMs: Long = 0L
)

data class AdminMemberDossier(
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    val primaryInstrument: String = "",
    val publicUsername: String = "",
    val btmoStatus: String = "NOT_REGISTERED",
    val btmoApproved: Boolean = false,
    val btmoMembershipId: String = "",
    val btmoRole: String = "",
    val btmoApprovedAtMs: Long = 0L,
    val btmoExpiresAtMs: Long = 0L,
    val btmoRejectionReason: String = "",
    val btmoDeactivationReason: String = "",
    val btmoSyncStatus: String = "NONE",
    val joinedClubs: List<MemberDossierMembership> = emptyList(),
    val joinedHouses: List<MemberDossierMembership> = emptyList(),
    val performerApplications: List<MemberDossierPerformerApp> = emptyList(),
    val auditHistory: List<MemberDossierAuditRow> = emptyList()
)

object AdminMembersDirectoryJsonMapper {
    private fun parseMemberList(arr: JSONArray?): List<DirectoryMemberEntry> {
        if (arr == null) return emptyList()
        val out = ArrayList<DirectoryMemberEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                DirectoryMemberEntry(
                    recordId = o.optString("recordId", ""),
                    userId = o.optString("userId", ""),
                    fullName = o.optString("fullName", ""),
                    phone = o.optString("phone", ""),
                    city = o.optString("city", ""),
                    primaryInstrument = o.optString("primaryInstrument", ""),
                    membershipStatus = o.optString("membershipStatus", ""),
                    btmoStatus = o.optString("btmoStatus", "NOT_REGISTERED"),
                    btmoApproved = o.optBoolean("btmoApproved", false),
                    joinedAtMs = o.optLong("joinedAtMs", 0L)
                )
            )
        }
        return out
    }

    private fun parseSpaceGroups(arr: JSONArray?, subtitleKey: String): List<DirectorySpaceGroup> {
        if (arr == null) return emptyList()
        val out = ArrayList<DirectorySpaceGroup>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                DirectorySpaceGroup(
                    id = o.optString("id", ""),
                    titleFa = o.optString("titleFa", ""),
                    subtitle = o.optString(subtitleKey, ""),
                    totalMembers = o.optInt("totalMembers", 0),
                    activeMembers = o.optInt("activeMembers", 0),
                    members = parseMemberList(o.optJSONArray("members"))
                )
            )
        }
        return out
    }

    private fun parsePerformerRows(arr: JSONArray?): List<DirectoryPerformerAppRow> {
        if (arr == null) return emptyList()
        val out = ArrayList<DirectoryPerformerAppRow>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                DirectoryPerformerAppRow(
                    id = o.optString("id", ""),
                    userId = o.optString("userId", ""),
                    fullName = o.optString("fullName", ""),
                    phone = o.optString("phone", ""),
                    eventKey = o.optString("eventKey", ""),
                    eventTitleFa = o.optString("eventTitleFa", ""),
                    status = o.optString("status", ""),
                    statusLabelFa = o.optString("statusLabelFa", ""),
                    performanceTitle = o.optString("performanceTitle", ""),
                    instrumentOrSkill = o.optString("instrumentOrSkill", ""),
                    btmoStatus = o.optString("btmoStatus", "NOT_REGISTERED"),
                    createdAtMs = o.optLong("createdAtMs", 0L)
                )
            )
        }
        return out
    }

    private fun parseBtmoRows(arr: JSONArray?): List<DirectoryBtmoMemberRow> {
        if (arr == null) return emptyList()
        val out = ArrayList<DirectoryBtmoMemberRow>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                DirectoryBtmoMemberRow(
                    userId = o.optString("userId", ""),
                    fullName = o.optString("fullName", ""),
                    phone = o.optString("phone", ""),
                    city = o.optString("city", ""),
                    primaryInstrument = o.optString("primaryInstrument", ""),
                    btmoStatus = o.optString("btmoStatus", "NOT_REGISTERED"),
                    btmoMembershipId = o.optString("btmoMembershipId", ""),
                    btmoRole = o.optString("btmoRole", ""),
                    btmoApprovedAtMs = o.optLong("btmoApprovedAtMs", 0L),
                    btmoExpiresAtMs = o.optLong("btmoExpiresAtMs", 0L),
                    btmoRejectionReason = o.optString("btmoRejectionReason", ""),
                    btmoDeactivationReason = o.optString("btmoDeactivationReason", ""),
                    joinedClubsCount = o.optInt("joinedClubsCount", 0),
                    joinedHousesCount = o.optInt("joinedHousesCount", 0),
                    performerApplicationsCount = o.optInt("performerApplicationsCount", 0)
                )
            )
        }
        return out
    }

    fun parseDirectory(json: JSONObject): AdminMembersDirectoryState {
        val eventsObj = json.optJSONObject("events")
        val btmoObj = json.optJSONObject("btmoMembers")
        val sum = json.optJSONObject("summary")
        return AdminMembersDirectoryState(
            clubs = parseSpaceGroups(json.optJSONArray("clubs"), "genreKey"),
            houses = parseSpaceGroups(json.optJSONArray("houses"), "instrument"),
            noWinnerContestApps = parsePerformerRows(eventsObj?.optJSONArray("noWinnerContest")),
            panjerehApps = parsePerformerRows(eventsObj?.optJSONArray("panjereh")),
            btmoApproved = parseBtmoRows(btmoObj?.optJSONArray("approved")),
            btmoPending = parseBtmoRows(btmoObj?.optJSONArray("pending")),
            btmoRejected = parseBtmoRows(btmoObj?.optJSONArray("rejected")),
            btmoSuspended = parseBtmoRows(btmoObj?.optJSONArray("suspended")),
            summary = AdminMembersDirectorySummary(
                totalClubs = sum?.optInt("totalClubs", 6) ?: 6,
                totalClubMemberships = sum?.optInt("totalClubMemberships", 0) ?: 0,
                totalHouses = sum?.optInt("totalHouses", 9) ?: 9,
                totalHouseMemberships = sum?.optInt("totalHouseMemberships", 0) ?: 0,
                noWinnerContestApps = sum?.optInt("noWinnerContestApps", 0) ?: 0,
                panjerehApps = sum?.optInt("panjerehApps", 0) ?: 0,
                btmoApproved = sum?.optInt("btmoApproved", 0) ?: 0,
                btmoPending = sum?.optInt("btmoPending", 0) ?: 0,
                btmoRejected = sum?.optInt("btmoRejected", 0) ?: 0,
                btmoSuspended = sum?.optInt("btmoSuspended", 0) ?: 0
            ),
            isLoading = false,
            errorMessage = "",
            loaded = true
        )
    }

    private fun parseDossierMemberships(arr: JSONArray?): List<MemberDossierMembership> {
        if (arr == null) return emptyList()
        val out = ArrayList<MemberDossierMembership>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                MemberDossierMembership(
                    recordId = o.optString("recordId", ""),
                    sectionType = o.optString("sectionType", ""),
                    sectionId = o.optString("sectionId", ""),
                    sectionTitle = o.optString("sectionTitle", ""),
                    status = o.optString("status", ""),
                    approvedAtMs = o.optLong("approvedAtMs", 0L)
                )
            )
        }
        return out
    }

    fun parseDossier(json: JSONObject): AdminMemberDossier {
        val prof = json.optJSONObject("profile")
        val btmo = json.optJSONObject("btmoMembership")
        val appsArr = json.optJSONArray("performerApplications")
        val apps = ArrayList<MemberDossierPerformerApp>()
        if (appsArr != null) {
            for (i in 0 until appsArr.length()) {
                val o = appsArr.optJSONObject(i) ?: continue
                apps.add(
                    MemberDossierPerformerApp(
                        id = o.optString("id", ""),
                        eventKey = o.optString("eventKey", ""),
                        eventTitleFa = o.optString("eventTitleFa", ""),
                        status = o.optString("status", ""),
                        statusLabelFa = o.optString("statusLabelFa", ""),
                        performanceTitle = o.optString("performanceTitle", ""),
                        instrumentOrSkill = o.optString("instrumentOrSkill", ""),
                        reviewerNotes = o.optString("reviewerNotes", ""),
                        rejectionReason = o.optString("rejectionReason", ""),
                        createdAtMs = o.optLong("createdAtMs", 0L),
                        reviewedAtMs = o.optLong("reviewedAtMs", 0L)
                    )
                )
            }
        }
        val auditObj = json.optJSONObject("auditHistory")
        val auditRows = ArrayList<MemberDossierAuditRow>()
        auditObj?.optJSONArray("btmoAudit")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                auditRows.add(
                    MemberDossierAuditRow(
                        id = o.optString("id", ""),
                        category = "BTMO",
                        action = o.optString("action", ""),
                        statusSummary = listOf(o.optString("previousStatus", ""), o.optString("newStatus", ""))
                            .filter { it.isNotBlank() }.joinToString(" ← "),
                        note = o.optString("note", ""),
                        timestampMs = o.optLong("timestampMs", 0L)
                    )
                )
            }
        }
        auditObj?.optJSONArray("sectionAudit")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                auditRows.add(
                    MemberDossierAuditRow(
                        id = o.optString("id", ""),
                        category = if (o.optString("sectionType", "") == "HOUSE") "خانه موسیقی" else "کلوب",
                        action = o.optString("action", ""),
                        statusSummary = listOf(o.optString("previousStatus", ""), o.optString("newStatus", ""))
                            .filter { it.isNotBlank() }.joinToString(" ← "),
                        note = o.optString("note", ""),
                        timestampMs = o.optLong("timestampMs", 0L)
                    )
                )
            }
        }
        auditObj?.optJSONArray("syncHistory")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                auditRows.add(
                    MemberDossierAuditRow(
                        id = o.optString("id", ""),
                        category = "همگام‌سازی",
                        action = o.optString("operation", ""),
                        statusSummary = o.optString("status", ""),
                        note = o.optString("errorMessage", ""),
                        timestampMs = o.optLong("timestampMs", 0L)
                    )
                )
            }
        }
        auditRows.sortByDescending { it.timestampMs }

        return AdminMemberDossier(
            userId = prof?.optString("userId", "") ?: "",
            fullName = prof?.optString("fullName", "") ?: "",
            phone = prof?.optString("phone", "") ?: "",
            city = prof?.optString("city", "") ?: "",
            primaryInstrument = prof?.optString("primaryInstrument", "") ?: "",
            publicUsername = prof?.optString("publicUsername", "") ?: "",
            btmoStatus = btmo?.optString("status", "NOT_REGISTERED") ?: "NOT_REGISTERED",
            btmoApproved = btmo?.optBoolean("isApproved", false) ?: false,
            btmoMembershipId = btmo?.optString("membershipId", "") ?: "",
            btmoRole = btmo?.optString("membershipRole", "") ?: "",
            btmoApprovedAtMs = btmo?.optLong("approvedAtMs", 0L) ?: 0L,
            btmoExpiresAtMs = btmo?.optLong("expiresAtMs", 0L) ?: 0L,
            btmoRejectionReason = btmo?.optString("rejectionReason", "") ?: "",
            btmoDeactivationReason = btmo?.optString("deactivationReason", "") ?: "",
            btmoSyncStatus = btmo?.optString("syncStatus", "NONE") ?: "NONE",
            joinedClubs = parseDossierMemberships(json.optJSONArray("joinedClubs")),
            joinedHouses = parseDossierMemberships(json.optJSONArray("joinedHouses")),
            performerApplications = apps,
            auditHistory = auditRows
        )
    }
}
