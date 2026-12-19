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
import com.example.data.model.DuplicatePhoneAccountItem
import com.example.data.model.DuplicatePhoneGroup
import com.example.data.model.DuplicatePhoneScanResult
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

    private val persianCollator: java.text.Collator by lazy {
        java.text.Collator.getInstance(java.util.Locale("fa", "IR")).apply {
            strength = java.text.Collator.PRIMARY
        }
    }

    private fun normalizePersianSearchText(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw.trim().lowercase()) {
            when (ch) {
                'ي', 'ئ' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ة', 'ۀ' -> sb.append('ه')
                'أ', 'إ', 'آ' -> sb.append('ا')
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                '\u200c' -> sb.append(' ')
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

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
        admins: List<BackendAdminAccount> = emptyList(),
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
            admins = admins,
            includeAdmins = query.includeAdmins || query.accountCategory.equals("ADMINS", true),
            nowMs = nowMs
        )

        val dupGroups = buildDuplicateGroups(unified, admins)

        val qNorm = normalizePersianSearchText(query.q)
        val inactiveMin = query.inactiveDaysMin.trim().toIntOrNull()

        val filtered = unified.filter { m ->
            val matchQ = qNorm.isBlank() ||
                normalizePersianSearchText(m.fullName).contains(qNorm) ||
                normalizePersianSearchText(m.firstName).contains(qNorm) ||
                normalizePersianSearchText(m.lastName).contains(qNorm) ||
                normalizePersianSearchText(m.phone).contains(qNorm) ||
                normalizePersianSearchText(m.publicUsername).contains(qNorm) ||
                normalizePersianSearchText(m.adminUsername).contains(qNorm) ||
                normalizePersianSearchText(m.city).contains(qNorm) ||
                normalizePersianSearchText(m.specialty).contains(qNorm) ||
                normalizePersianSearchText(m.primaryInstrument).contains(qNorm) ||
                normalizePersianSearchText(m.destinationsSummary).contains(qNorm) ||
                normalizePersianSearchText(m.userId).contains(qNorm)
            val matchCategory = when (query.accountCategory.trim().uppercase()) {
                "", "ALL" -> true
                "ACTIVE_MEMBERS" -> m.activeMembershipCount > 0
                "ORDINARY_USERS" -> m.isOrdinaryUser
                "ADMINS" -> m.isAdminAccount
                "PENDING_EXPIRED_REVOKED", "PENDING_OR_EXPIRED" -> m.pendingMembershipCount > 0 || m.expiredMembershipCount > 0 || m.revokedMembershipCount > 0
                "DUPLICATE_PHONE" -> m.hasDuplicatePhone
                else -> true
            }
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
            val matchSubscription = when (query.subscriptionFilter.trim().uppercase()) {
                "", "ALL" -> true
                "ACTIVE" -> m.subscriptionStatus == "ACTIVE" || m.activeSubscriptionsCount > 0
                "EXPIRING_7" -> m.expiringSoon7Count > 0
                "EXPIRING_15" -> m.expiringSoon15Count > 0
                "EXPIRING_30" -> m.expiringSoon30Count > 0
                "EXPIRED" -> m.subscriptionStatus == "EXPIRED" || m.expiredSubscriptionsCount > 0
                "NO_SUBSCRIPTION", "NONE" -> m.subscriptionStatus == "NONE" && m.activeSubscriptionsCount == 0 && m.expiredSubscriptionsCount == 0
                else -> true
            }
            val matchProfileStatus = when (query.profileStatusFilter.trim().uppercase()) {
                "", "ALL" -> true
                "CREATED", "HAS_PROFILE" -> m.isProfileCreated
                "NOT_CREATED", "NO_PROFILE", "MISSING" -> !m.isProfileCreated
                else -> true
            }

            matchQ && matchCategory && matchSectionType && matchSectionId && matchMembershipStatus &&
                matchAccountStatus && matchRole && matchInactive && matchSubscription && matchProfileStatus
        }

        val sorted = when (query.sortBy.trim()) {
            "ALPHABETICAL_ASC", "fullName" -> {
                val isDesc = query.sortBy == "fullName" && query.sortDir.equals("desc", true)
                val cmp = Comparator<CrmMemberRecord> { a, b ->
                    val ha = a.fullName.isNotBlank()
                    val hb = b.fullName.isNotBlank()
                    if (ha != hb) return@Comparator if (ha) -1 else 1
                    val nameA = a.fullName.ifBlank { a.phone.ifBlank { a.userId } }
                    val nameB = b.fullName.ifBlank { b.phone.ifBlank { b.userId } }
                    val base = persianCollator.compare(nameA, nameB)
                    if (isDesc) -base else base
                }
                filtered.sortedWith(cmp)
            }
            "ALPHABETICAL_DESC" -> {
                val cmp = Comparator<CrmMemberRecord> { a, b ->
                    val ha = a.fullName.isNotBlank()
                    val hb = b.fullName.isNotBlank()
                    if (ha != hb) return@Comparator if (ha) -1 else 1
                    val nameA = a.fullName.ifBlank { a.phone.ifBlank { a.userId } }
                    val nameB = b.fullName.ifBlank { b.phone.ifBlank { b.userId } }
                    persianCollator.compare(nameB, nameA)
                }
                filtered.sortedWith(cmp)
            }
            "JOIN_OLDEST" -> filtered.sortedBy { it.createdAt.ifBlank { it.registrationDate } }
            "JOIN_NEWEST" -> filtered.sortedByDescending { it.createdAt.ifBlank { it.registrationDate } }
            "EXPIRY_NEAREST" -> filtered.sortedWith(
                compareBy<CrmMemberRecord> { if (it.nearestExpiryAtMs > 0L) 0 else 1 }
                    .thenBy { if (it.nearestExpiryAtMs > 0L) it.nearestExpiryAtMs else Long.MAX_VALUE }
                    .thenByDescending { it.createdAt.ifBlank { it.registrationDate } }
            )
            "EXPIRY_RECENTLY_EXPIRED" -> filtered.sortedWith(
                compareBy<CrmMemberRecord> { if (it.latestExpiredAtMs > 0L) 0 else 1 }
                    .thenByDescending { it.latestExpiredAtMs }
                    .thenByDescending { it.createdAt.ifBlank { it.registrationDate } }
            )
            "LAST_ACTIVITY_DESC" -> filtered.sortedByDescending { it.lastActiveAt }
            "PENDING_FIRST" -> filtered.sortedWith(
                compareByDescending<CrmMemberRecord> { it.pendingMembershipCount }
                    .thenByDescending { it.createdAt.ifBlank { it.registrationDate } }
            )
            "phone" -> if (query.sortDir == "asc") filtered.sortedBy { it.phone } else filtered.sortedByDescending { it.phone }
            "membershipStatus" -> if (query.sortDir == "asc") filtered.sortedBy { it.membershipStatusSummary } else filtered.sortedByDescending { it.membershipStatusSummary }
            "accountStatus" -> if (query.sortDir == "asc") filtered.sortedBy { it.accountActivityStatus } else filtered.sortedByDescending { it.accountActivityStatus }
            else -> if (query.sortDir == "asc") filtered.sortedBy { it.registrationDate } else filtered.sortedByDescending { it.registrationDate }
        }

        val summary = CrmSummaryCounters(
            totalUsers = unified.size,
            matchedCount = sorted.size,
            activeAccounts = unified.count { it.accountActivityStatus == "ACTIVE" },
            inactiveAccounts = unified.count { it.accountActivityStatus == "INACTIVE" },
            suspendedAccounts = unified.count { it.accountActivityStatus == "SUSPENDED" },
            ordinaryUsers = unified.count { it.isOrdinaryUser },
            adminsCount = unified.count { it.isAdminAccount },
            activeMemberships = unified.count { it.membershipStatusSummary == "ACTIVE" },
            pendingMemberships = unified.count { it.pendingMembershipCount > 0 || it.membershipStatusSummary == "PENDING" },
            expiringSoonMemberships = unified.sumOf { u -> u.memberships.count { it.isExpiringSoon } },
            expiredMemberships = unified.sumOf { u -> u.memberships.count { it.status == "EXPIRED" } },
            revokedMemberships = unified.sumOf { u -> u.memberships.count { it.status == "REVOKED" } },
            duplicatePhoneGroupsCount = dupGroups.totalDuplicatePhones,
            activeSubscriptionCount = unified.count { it.subscriptionStatus == "ACTIVE" },
            expiring7Count = unified.count { it.expiringSoon7Count > 0 },
            expiring15Count = unified.count { it.expiringSoon15Count > 0 },
            expiring30Count = unified.count { it.expiringSoon30Count > 0 },
            expiredSubscriptionCount = unified.count { it.subscriptionStatus == "EXPIRED" },
            noSubscriptionCount = unified.count { it.subscriptionStatus == "NONE" },
            profileCreatedCount = unified.count { it.isProfileCreated },
            profileMissingCount = unified.count { !it.isProfileCreated }
        )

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
        admins: List<BackendAdminAccount> = emptyList(),
        includeAdmins: Boolean = true,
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

        val adminByPhone = admins.filter { it.phone.isNotBlank() }.associateBy { normalizePhone(it.phone) }
        val matchedAdminUsernames = mutableSetOf<String>()

        val rows = userMap.values.map { u ->
            val uid = u.userId.ifBlank { u.id }
            val normP = normalizePhone(u.phone)
            val linkedAdmin = if (normP.isNotBlank()) adminByPhone[normP] else null
            if (linkedAdmin != null) matchedAdminUsernames.add(linkedAdmin.username.lowercase())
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
            val activeCnt = mList.count { it.status == "ACTIVE" }
            val effRole = linkedAdmin?.role ?: u.role
            val isAdm = linkedAdmin != null || effRole in setOf("Owner", "Admin", "Org Manager", "Content Manager")
            val activeSubs = mList.filter { it.status == "ACTIVE" && it.endAtMs > nowMs }
            val expiredSubs = mList.filter { it.status == "EXPIRED" || (it.endAtMs in 1..nowMs) }
            val nearestSub = activeSubs.minByOrNull { it.endAtMs }
            val latestExpiredSub = expiredSubs.maxByOrNull { it.endAtMs }
            val subStatus = when {
                activeSubs.isNotEmpty() || activeCnt > 0 -> "ACTIVE"
                expiredSubs.isNotEmpty() -> "EXPIRED"
                else -> "NONE"
            }
            val repSub = nearestSub ?: mList.firstOrNull { it.status == "ACTIVE" } ?: latestExpiredSub
            val nearestRemDays = nearestSub?.let {
                ceil((it.endAtMs - nowMs).toDouble() / DAY_MS.toDouble()).toInt().coerceAtLeast(0)
            } ?: 0
            val exp7 = activeSubs.count { it.endAtMs - nowMs in 1..(7L * DAY_MS) }
            val exp15 = activeSubs.count { it.endAtMs - nowMs in 1..(15L * DAY_MS) }
            val exp30 = activeSubs.count { it.endAtMs - nowMs in 1..(30L * DAY_MS) }
            val isCreated = u.name.isNotBlank() && !u.name.equals("کاربر MOK", ignoreCase = true)

            CrmMemberRecord(
                userId = uid,
                publicUsername = u.publicUsername.orEmpty(),
                adminUsername = linkedAdmin?.username.orEmpty(),
                linkedAdminId = linkedAdmin?.id.orEmpty(),
                fullName = u.name.ifBlank { u.phone.ifBlank { uid } },
                phone = u.phone,
                role = effRole,
                roleLabel = linkedAdmin?.roleLabelFa ?: u.parsedRole.persianLabel,
                isAdminAccount = isAdm,
                isOrdinaryUser = !isAdm && activeCnt == 0,
                isPrimaryOwner = linkedAdmin?.isPrimaryOwner == true || u.phone == "09182297475",
                adminPermissions = linkedAdmin?.permissions.orEmpty(),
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
                activeMembershipCount = activeCnt,
                pendingMembershipCount = mList.count { it.status == "PENDING" },
                expiredMembershipCount = mList.count { it.status == "EXPIRED" },
                revokedMembershipCount = mList.count { it.status == "REVOKED" },
                rejectedMembershipCount = mList.count { it.status == "REJECTED" },
                ticketCount = uTickets.size,
                openTicketCount = uTickets.count { !it.status.equals("CLOSED", true) },
                memberships = mList,
                isProfileCreated = isCreated,
                isProfileComplete = isCreated,
                profileCompletedBy = if (isCreated) "USER" else "NONE",
                profileCompletionPercent = if (isCreated) 60 else 0,
                createdAt = u.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty(),
                subscriptionStatus = subStatus,
                subscriptionTitle = repSub?.sectionTitle.orEmpty(),
                subscriptionStartAt = repSub?.startAt.orEmpty(),
                subscriptionEndAt = repSub?.endAt.orEmpty(),
                subscriptionStartAtMs = repSub?.startAtMs ?: 0L,
                subscriptionEndAtMs = repSub?.endAtMs ?: 0L,
                subscriptionDaysRemaining = nearestRemDays,
                nearestExpiryAtMs = nearestSub?.endAtMs ?: 0L,
                latestExpiredAtMs = latestExpiredSub?.endAtMs ?: 0L,
                activeSubscriptionsCount = activeSubs.size,
                expiredSubscriptionsCount = expiredSubs.size,
                expiringSoon7Count = exp7,
                expiringSoon15Count = exp15,
                expiringSoon30Count = exp30
            )
        }.toMutableList()

        if (includeAdmins) {
            admins.forEach { a ->
                if (a.username.isNotBlank() && a.username.lowercase() !in matchedAdminUsernames) {
                    rows.add(
                        CrmMemberRecord(
                            userId = "admin:${a.username}",
                            publicUsername = a.username,
                            adminUsername = a.username,
                            linkedAdminId = a.id,
                            fullName = a.fullName.ifBlank { a.username },
                            phone = a.phone,
                            role = a.role,
                            roleLabel = a.roleLabelFa,
                            isAdminAccount = true,
                            isOrdinaryUser = false,
                            isPrimaryOwner = a.isPrimaryOwner,
                            adminPermissions = a.permissions,
                            organizationId = a.managedOrganizationId,
                            registrationDate = a.createdAt.let { raw -> if (raw.isBlank()) "" else JalaliCalendar.formatIsoDateTimeJalali(raw, raw) },
                            lastActiveAt = a.createdAt.let { raw -> if (raw.isBlank()) "" else JalaliCalendar.formatIsoDateTimeJalali(raw, raw) },
                            accountActivityStatus = if (a.isRevoked) "SUSPENDED" else "ACTIVE",
                            isRevoked = a.isRevoked,
                            categoriesSummary = "مدیر سیستم",
                            destinationsSummary = "مرکز مدیریت MOK",
                            membershipStatusSummary = "NONE"
                        )
                    )
                }
            }
        }

        val phoneCounts = rows
            .map { normalizePhone(it.phone) }
            .filter { it.length >= 7 }
            .groupingBy { it }
            .eachCount()

        return rows.map { r ->
            val np = normalizePhone(r.phone)
            r.copy(hasDuplicatePhone = np.length >= 7 && (phoneCounts[np] ?: 0) > 1)
        }
    }

    private fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("98") && digits.length >= 12 -> "0${digits.substring(2)}"
            digits.length == 10 && digits.startsWith("9") -> "0$digits"
            else -> digits
        }
    }

    fun findDuplicatePhoneGroupsFromLocalState(
        users: List<AppUser>,
        admins: List<BackendAdminAccount>,
        sectionMemberships: List<SectionMembershipItem> = emptyList(),
        orgMemberships: List<OrganizationMembershipItem> = emptyList(),
        spaceMemberships: List<SpaceSubscriptionMember> = emptyList(),
        requests: List<UserRequest> = emptyList(),
        tickets: List<SupportTicket> = emptyList(),
        organizations: List<OrganizationItem> = emptyList()
    ): DuplicatePhoneScanResult {
        val unified = buildUnifiedMembers(
            users = users,
            sectionMemberships = sectionMemberships,
            orgMemberships = orgMemberships,
            spaceMemberships = spaceMemberships,
            requests = requests,
            tickets = tickets,
            organizations = organizations,
            admins = admins,
            includeAdmins = true
        )
        return buildDuplicateGroups(unified, admins)
    }

    private fun buildDuplicateGroups(
        unified: List<CrmMemberRecord>,
        @Suppress("UNUSED_PARAMETER") admins: List<BackendAdminAccount>
    ): DuplicatePhoneScanResult {
        val byPhone = unified
            .mapNotNull { m ->
                val norm = normalizePhone(m.phone)
                if (norm.length < 7) null else norm to m
            }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size > 1 }

        val groups = byPhone.entries.map { (phone, list) ->
            DuplicatePhoneGroup(
                normalizedPhone = phone,
                duplicateCount = list.size,
                accounts = list.map { m ->
                    DuplicatePhoneAccountItem(
                        accountKind = if (m.isAdminAccount) "ADMIN" else "USER",
                        userId = m.userId,
                        fullName = m.fullName,
                        phone = m.phone,
                        normalizedPhone = phone,
                        role = m.role,
                        roleLabel = m.roleLabel,
                        createdAt = m.registrationDate,
                        membershipCount = m.membershipCount,
                        activeMembershipCount = m.activeMembershipCount,
                        isRevoked = m.isRevoked
                    )
                }
            )
        }.sortedByDescending { it.duplicateCount }

        return DuplicatePhoneScanResult(
            totalDuplicatePhones = groups.size,
            totalAffectedAccounts = groups.sumOf { it.duplicateCount },
            groups = groups
        )
    }
}
