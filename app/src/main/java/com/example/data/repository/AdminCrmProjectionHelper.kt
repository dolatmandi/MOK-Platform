package com.example.data.repository

import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminTicketsPage
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.AssignableAdminSummary
import com.example.data.model.BackendAdminAccount
import com.example.data.model.CrmFacetOption
import com.example.data.model.CrmFacets
import com.example.data.model.CrmMemberRecord
import com.example.data.model.CrmMembersPage
import com.example.data.model.CrmMembershipEntry
import com.example.data.model.CrmSummaryCounters
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.ManagedHallBanner
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.SupportTicket
import com.example.data.model.TicketFilterQuery
import com.example.data.model.TicketStatusCounts
import com.example.data.model.UserRequest
import com.example.data.model.Venue
import com.example.data.model.CrmFilterQuery
import com.example.util.JalaliCalendar
import com.example.util.ServerClock
import kotlin.math.ceil

/**
 * Local state projection fallback for offline preview and JVM Robolectric tests when no backend URL is configured.
 * Whenever AdminAuthClient is configured with a live session token, real server APIs are used directly.
 */
object AdminCrmProjectionHelper {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun buildMembersPageFromLocalState(
        query: CrmFilterQuery,
        users: List<AppUser>,
        sectionMemberships: List<SectionMembershipItem>,
        orgMemberships: List<OrganizationMembershipItem>,
        spaceMemberships: List<SpaceSubscriptionMember>,
        requests: List<UserRequest>,
        tickets: List<SupportTicket>,
        organizations: List<OrganizationItem>,
        houses: List<InstrumentHouse>,
        clubs: List<GenreClub>,
        venues: List<Venue>,
        managedHalls: List<ManagedHallBanner>,
        nowMs: Long = ServerClock.nowMs()
    ): CrmMembersPage {
        val unified = buildUnifiedMembers(
            users = users,
            sectionMemberships = sectionMemberships,
            orgMemberships = orgMemberships,
            spaceMemberships = spaceMemberships,
            requests = requests,
            tickets = tickets,
            organizations = organizations,
            nowMs = nowMs
        )

        val summary = CrmSummaryCounters(
            totalUsers = unified.size,
            activeAccounts = unified.count { it.accountActivityStatus == "ACTIVE" },
            inactiveAccounts = unified.count { it.accountActivityStatus == "INACTIVE" },
            suspendedAccounts = unified.count { it.accountActivityStatus == "SUSPENDED" },
            activeMemberships = unified.count { it.membershipStatusSummary == "ACTIVE" },
            pendingMemberships = unified.count { it.pendingMembershipCount > 0 || it.membershipStatusSummary == "PENDING" },
            expiringSoonMemberships = unified.sumOf { u -> u.memberships.count { it.isExpiringSoon } },
            expiredMemberships = unified.sumOf { u -> u.memberships.count { it.status == "EXPIRED" } }
        )

        val qLower = query.q.trim().lowercase()
        val inactiveMin = query.inactiveDaysMin.trim().toIntOrNull()

        val filtered = unified.filter { m ->
            val matchQ = qLower.isBlank() ||
                m.fullName.lowercase().contains(qLower) ||
                m.phone.lowercase().contains(qLower) ||
                m.destinationsSummary.lowercase().contains(qLower) ||
                m.userId.lowercase().contains(qLower)
            val matchSectionType = query.sectionType == "ALL" || query.sectionType.isBlank() ||
                m.memberships.any { it.sectionType.equals(query.sectionType, true) }
            val matchSectionId = query.sectionId.isBlank() ||
                m.memberships.any { it.sectionId == query.sectionId }
            val matchMembershipStatus = query.membershipStatus == "ALL" || query.membershipStatus.isBlank() ||
                m.membershipStatusSummary.equals(query.membershipStatus, true) ||
                m.memberships.any { it.status.equals(query.membershipStatus, true) }
            val matchAccountStatus = query.accountStatus == "ALL" || query.accountStatus.isBlank() ||
                m.accountActivityStatus.equals(query.accountStatus, true)
            val matchRole = query.role == "ALL" || query.role.isBlank() || m.role.equals(query.role, true)
            val matchInactive = inactiveMin == null || m.inactiveDays >= inactiveMin

            matchQ && matchSectionType && matchSectionId && matchMembershipStatus &&
                matchAccountStatus && matchRole && matchInactive
        }

        val sorted = when (query.sortBy) {
            "fullName" -> if (query.sortDir == "asc") filtered.sortedBy { it.fullName } else filtered.sortedByDescending { it.fullName }
            "phone" -> if (query.sortDir == "asc") filtered.sortedBy { it.phone } else filtered.sortedByDescending { it.phone }
            "membershipStatus" -> if (query.sortDir == "asc") filtered.sortedBy { it.membershipStatusSummary } else filtered.sortedByDescending { it.membershipStatusSummary }
            "accountStatus" -> if (query.sortDir == "asc") filtered.sortedBy { it.accountActivityStatus } else filtered.sortedByDescending { it.accountActivityStatus }
            else -> if (query.sortDir == "asc") filtered.sortedBy { it.registrationDate } else filtered.sortedByDescending { it.registrationDate }
        }

        val safePageSize = query.pageSize.coerceIn(5, 100)
        val total = sorted.size
        val totalPages = maxOf(1, ceil(total.toDouble() / safePageSize.toDouble()).toInt())
        val safePage = query.page.coerceIn(1, totalPages)
        val fromIdx = (safePage - 1) * safePageSize
        val pageItems = sorted.drop(fromIdx).take(safePageSize)

        val facets = CrmFacets(
            organizations = organizations.map { CrmFacetOption(it.id, it.name.ifBlank { it.id }) },
            houses = houses.map { CrmFacetOption(it.id, it.name.ifBlank { it.instrumentName }) },
            clubs = clubs.map { CrmFacetOption(it.id, it.name.ifBlank { it.genreName }) } +
                venues.filter { it.venueType.equals("CLUB", true) }.map { CrmFacetOption(it.id, it.name) },
            halls = venues.filter { it.venueType.equals("HALL", true) }.map { CrmFacetOption(it.id, it.name) } +
                managedHalls.map { CrmFacetOption(it.id, it.title) }
        )

        return CrmMembersPage(
            members = pageItems,
            total = total,
            page = safePage,
            pageSize = safePageSize,
            totalPages = totalPages,
            summary = summary,
            facets = facets
        )
    }

    fun previewAudienceFromLocalState(
        users: List<AppUser>,
        sectionMemberships: List<SectionMembershipItem>,
        orgMemberships: List<OrganizationMembershipItem>,
        spaceMemberships: List<SpaceSubscriptionMember>,
        requests: List<UserRequest>,
        tickets: List<SupportTicket>,
        organizations: List<OrganizationItem>,
        targetUserId: String,
        targetUserIds: List<String>,
        targetRole: String,
        targetOrganizationId: String,
        targetSectionType: String,
        targetSectionId: String,
        targetMembershipStatus: String
    ): NotificationAudiencePreview {
        val all = buildUnifiedMembers(users, sectionMemberships, orgMemberships, spaceMemberships, requests, tickets, organizations)
        val idSet = targetUserIds.filter { it.isNotBlank() }.toSet()
        val matched = all.filter { m ->
            if (idSet.isNotEmpty() && m.userId !in idSet) return@filter false
            if (targetUserId.isNotBlank() && m.userId != targetUserId) return@filter false
            if (targetRole.isNotBlank() && !m.role.equals(targetRole, true)) return@filter false
            if (targetOrganizationId.isNotBlank() && m.organizationId != targetOrganizationId) return@filter false
            if (targetSectionType.isNotBlank() || targetSectionId.isNotBlank()) {
                val hasSec = m.memberships.any { ms ->
                    (targetSectionType.isBlank() || ms.sectionType.equals(targetSectionType, true)) &&
                        (targetSectionId.isBlank() || ms.sectionId == targetSectionId) &&
                        (targetMembershipStatus.isBlank() || ms.status.equals(targetMembershipStatus, true))
                }
                if (!hasSec) return@filter false
            } else if (targetMembershipStatus.isNotBlank() && !m.membershipStatusSummary.equals(targetMembershipStatus, true)) {
                return@filter false
            }
            true
        }
        return NotificationAudiencePreview(
            matchedCount = matched.size,
            pushReadyTokensCount = matched.size,
            sampleRecipients = matched.take(10)
        )
    }

    fun buildDeliveryLogsFromNotifications(notifs: List<AppNotification>): List<NotificationDeliveryLog> =
        notifs.map { n ->
            NotificationDeliveryLog(
                id = "log_${n.id}",
                notificationId = n.id,
                notificationTitle = n.title,
                audienceMode = n.audienceMode.ifBlank { "ALL" },
                targetSummary = n.targetSummary.ifBlank { "عمومی" },
                targetedRecipientsCount = n.targetedRecipientsCount,
                targetedTokensCount = n.targetedTokensCount,
                status = n.deliveryStatus,
                deliveredCount = n.deliveredCount,
                failedCount = n.failedCount,
                dispatchedAt = n.publishedAtText.ifBlank { n.createdAtText }
            )
        }

    fun buildAdminTicketsPageFromLocalState(
        query: TicketFilterQuery,
        tickets: List<SupportTicket>,
        admins: List<BackendAdminAccount>
    ): AdminTicketsPage {
        fun bucket(st: String): String = when (st.trim().uppercase()) {
            "", "OPEN", "NEW" -> "NEW"
            "PENDING", "WAITING" -> "PENDING"
            "IN_PROGRESS", "INPROGRESS", "REVIEWING" -> "IN_PROGRESS"
            "ANSWERED", "REPLIED" -> "ANSWERED"
            "CLOSED", "RESOLVED" -> "CLOSED"
            else -> st.trim().uppercase()
        }

        val counts = TicketStatusCounts(
            all = tickets.size,
            newCount = tickets.count { bucket(it.status) == "NEW" },
            pending = tickets.count { bucket(it.status) == "PENDING" },
            inProgress = tickets.count { bucket(it.status) == "IN_PROGRESS" },
            answered = tickets.count { bucket(it.status) == "ANSWERED" },
            closed = tickets.count { bucket(it.status) == "CLOSED" }
        )

        val qLower = query.q.trim().lowercase()
        val filtered = tickets.filter { t ->
            val matchQ = qLower.isBlank() ||
                t.ticketCode.lowercase().contains(qLower) ||
                t.id.lowercase().contains(qLower) ||
                t.userName.lowercase().contains(qLower) ||
                t.phone.lowercase().contains(qLower) ||
                t.subject.lowercase().contains(qLower)
            val matchStatus = query.status == "ALL" || query.status.isBlank() || bucket(t.status) == bucket(query.status)
            val matchCategory = query.category == "ALL" || query.category.isBlank() || t.category.equals(query.category, true)
            val matchPriority = query.priority == "ALL" || query.priority.isBlank() || t.priority.equals(query.priority, true)
            val matchAdmin = query.assignedAdmin == "ALL" || query.assignedAdmin.isBlank() ||
                (query.assignedAdmin == "UNASSIGNED" && t.assignedAdminUsername.isBlank()) ||
                t.assignedAdminUsername.equals(query.assignedAdmin, true)
            matchQ && matchStatus && matchCategory && matchPriority && matchAdmin
        }

        val sorted = when (query.sortBy) {
            "ticketCode" -> if (query.sortDir == "asc") filtered.sortedBy { it.ticketCode.ifBlank { it.id } } else filtered.sortedByDescending { it.ticketCode.ifBlank { it.id } }
            "userName" -> if (query.sortDir == "asc") filtered.sortedBy { it.userName } else filtered.sortedByDescending { it.userName }
            "priority" -> if (query.sortDir == "asc") filtered.sortedBy { it.priority } else filtered.sortedByDescending { it.priority }
            "status" -> if (query.sortDir == "asc") filtered.sortedBy { it.status } else filtered.sortedByDescending { it.status }
            else -> if (query.sortDir == "asc") filtered.sortedBy { it.createdAtText } else filtered.sortedByDescending { it.createdAtText }
        }

        val safePageSize = query.pageSize.coerceIn(5, 100)
        val total = sorted.size
        val totalPages = maxOf(1, ceil(total.toDouble() / safePageSize.toDouble()).toInt())
        val safePage = query.page.coerceIn(1, totalPages)
        val pageItems = sorted.drop((safePage - 1) * safePageSize).take(safePageSize)

        return AdminTicketsPage(
            tickets = pageItems,
            total = total,
            page = safePage,
            pageSize = safePageSize,
            totalPages = totalPages,
            counts = counts,
            assignableAdmins = admins.filter { !it.isRevoked }.map {
                AssignableAdminSummary(username = it.username, displayTitle = it.fullName, role = it.role)
            }
        )
    }

    private fun buildUnifiedMembers(
        users: List<AppUser>,
        sectionMemberships: List<SectionMembershipItem>,
        orgMemberships: List<OrganizationMembershipItem>,
        spaceMemberships: List<SpaceSubscriptionMember>,
        requests: List<UserRequest>,
        tickets: List<SupportTicket>,
        organizations: List<OrganizationItem>,
        nowMs: Long = ServerClock.nowMs()
    ): List<CrmMemberRecord> {
        val orgTitles = organizations.associate { it.id to it.name }
        val byUserId = linkedMapOf<String, MutableList<CrmMembershipEntry>>()
        fun bucketFor(uid: String) = byUserId.getOrPut(uid) { mutableListOf() }

        sectionMemberships.forEach { sm ->
            val eff = sm.effectiveStatus(nowMs)
            val st = when (eff.wireValue.uppercase()) {
                "ACTIVE" -> "ACTIVE"
                "EXPIRED" -> "EXPIRED"
                "SUSPENDED" -> "SUSPENDED"
                "REJECTED" -> "REJECTED"
                "REVOKED" -> "REVOKED"
                else -> "PENDING"
            }
            bucketFor(sm.userId).add(
                CrmMembershipEntry(
                    source = "SECTION",
                    id = sm.id,
                    sectionType = sm.sectionType.wireValue,
                    sectionTypeLabel = sm.sectionType.pluralLabel,
                    sectionId = sm.sectionId,
                    sectionTitle = sm.sectionTitle.ifBlank { sm.sectionId },
                    status = st,
                    rawStatus = sm.status.wireValue,
                    createdAt = sm.createdAt,
                    reviewedAt = sm.reviewedAt,
                    reviewedBy = sm.reviewedBy,
                    adminNote = sm.adminNote,
                    subUnit = sm.subUnit,
                    trackKey = sm.trackKey,
                    startAt = sm.startAt,
                    endAt = sm.endAt,
                    startAtMs = sm.startAtMs,
                    endAtMs = sm.endAtMs,
                    daysRemaining = sm.remainingDaysAt(nowMs),
                    isExpiringSoon = sm.isExpiringSoonAt(nowMs),
                    rejectionReason = sm.rejectionReason,
                    cancellationReason = sm.cancellationReason,
                    renewalCount = sm.renewalCount,
                    requestNote = sm.requestNote
                )
            )
        }

        orgMemberships.forEach { om ->
            val st = when (om.status.uppercase()) {
                "APPROVED", "ACTIVE" -> "ACTIVE"
                "SUSPENDED" -> "SUSPENDED"
                "REJECTED" -> "REJECTED"
                else -> "PENDING"
            }
            bucketFor(om.userId).add(
                CrmMembershipEntry(
                    source = "ORG",
                    id = om.id,
                    sectionType = "ORGANIZATION",
                    sectionTypeLabel = "تشکل‌ها",
                    sectionId = om.organizationId,
                    sectionTitle = orgTitles[om.organizationId] ?: om.organizationId,
                    status = st,
                    rawStatus = om.status,
                    reviewedAt = om.reviewedAt,
                    reviewedBy = om.reviewedByAdminId,
                    adminNote = om.reviewNotes,
                    subUnit = om.subUnit,
                    trackKey = om.trackKey
                )
            )
        }

        requests.filter { it.requestType.equals("SMART_MEMBERSHIP", true) }.forEach { r ->
            if (r.userId.isNotBlank()) {
                val st = when (r.status.uppercase()) {
                    "APPROVED", "ACTIVE" -> "ACTIVE"
                    "SUSPENDED" -> "SUSPENDED"
                    "REJECTED" -> "REJECTED"
                    else -> "PENDING"
                }
                bucketFor(r.userId).add(
                    CrmMembershipEntry(
                        source = "SMART_REQUEST",
                        id = r.id,
                        sectionType = "SMART_MEMBERSHIP",
                        sectionTypeLabel = "عضویت هوشمند",
                        sectionId = r.organizationId.ifBlank { r.id },
                        sectionTitle = r.targetTitle.ifBlank { "عضویت هوشمند" },
                        status = st,
                        rawStatus = r.status,
                        reviewedAt = r.reviewedAt,
                        reviewedBy = r.reviewedByAdminId,
                        adminNote = r.reviewNotes
                    )
                )
            }
        }

        spaceMemberships.forEach { sp ->
            if (sp.userId.isNotBlank()) {
                val sType = sp.targetType.trim().uppercase()
                val alreadyInSection = byUserId[sp.userId]?.any {
                    it.sectionType.equals(sType, true) &&
                        (it.sectionId == sp.targetId || it.sectionId == "venue_${sp.targetId}" || sp.targetId == "venue_${it.sectionId}")
                } == true
                if (!alreadyInSection) {
                    val eff = sp.effectiveStatus(nowMs)
                    val normSt = when (eff) {
                        "ACTIVE" -> "ACTIVE"
                        "EXPIRED" -> "EXPIRED"
                        "PENDING_APPROVAL" -> "PENDING"
                        "REJECTED" -> "REJECTED"
                        "REVOKED", "CANCELLED" -> "REVOKED"
                        else -> eff
                    }
                    bucketFor(sp.userId).add(
                        CrmMembershipEntry(
                            source = "SPACE_MEMBERSHIP",
                            id = sp.id,
                            sectionType = sType,
                            sectionTypeLabel = if (sType == "HOUSE") "خانه‌ها" else "کلوب‌ها / باشگاه‌ها",
                            sectionId = sp.targetId,
                            sectionTitle = sp.targetTitle.ifBlank { sp.targetId },
                            status = normSt,
                            rawStatus = sp.status,
                            createdAt = sp.createdAtText,
                            adminNote = sp.adminNote,
                            trackKey = "MEMBERSHIP",
                            startAtMs = sp.startedAtEpochMs,
                            endAtMs = sp.expiresAtEpochMs,
                            daysRemaining = sp.daysRemaining(nowMs),
                            isExpiringSoon = sp.daysRemaining(nowMs) in 1..5,
                            rejectionReason = sp.rejectionReason,
                            cancellationReason = sp.cancellationReason,
                            renewalCount = sp.renewalCount
                        )
                    )
                }
            }
        }

        val userMap = linkedMapOf<String, AppUser>()
        users.forEach { u ->
            val uid = u.userId.ifBlank { u.id }
            if (uid.isNotBlank()) userMap[uid] = u
        }

        return userMap.values.map { u ->
            val uid = u.userId.ifBlank { u.id }
            val mList = byUserId[uid].orEmpty()
            val membershipStatusSummary = when {
                mList.any { it.status == "ACTIVE" } -> "ACTIVE"
                mList.any { it.status == "PENDING" } -> "PENDING"
                mList.any { it.status == "EXPIRED" } -> "EXPIRED"
                mList.any { it.status == "SUSPENDED" } -> "SUSPENDED"
                mList.any { it.status == "REJECTED" } -> "REJECTED"
                mList.any { it.status == "REVOKED" } -> "REVOKED"
                else -> "NONE"
            }
            val uTickets = tickets.filter { it.userId == uid || (u.phone.isNotBlank() && it.phone == u.phone) }
            CrmMemberRecord(
                userId = uid,
                fullName = u.name.ifBlank { u.phone.ifBlank { uid } },
                phone = u.phone,
                role = u.role,
                roleLabel = u.parsedRole.persianLabel,
                organizationId = u.organizationId,
                registrationDate = u.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty(),
                lastActiveAt = u.updatedAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty(),
                accountActivityStatus = if (u.isRevoked) "SUSPENDED" else "ACTIVE",
                isRevoked = u.isRevoked,
                angelsStatus = u.angelsStatus,
                categories = mList.map { it.sectionTypeLabel }.distinct(),
                categoriesSummary = mList.map { it.sectionTypeLabel }.distinct().joinToString("، "),
                destinationsSummary = mList.map { it.sectionTitle }.distinct().joinToString("، "),
                membershipStatusSummary = membershipStatusSummary,
                membershipCount = mList.size,
                activeMembershipCount = mList.count { it.status == "ACTIVE" },
                pendingMembershipCount = mList.count { it.status == "PENDING" },
                ticketCount = uTickets.size,
                openTicketCount = uTickets.count { !it.status.equals("CLOSED", true) },
                memberships = mList
            )
        }
    }
}
