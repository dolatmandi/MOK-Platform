package com.example.data.mapper

import com.example.data.model.AdminTicketDetail
import com.example.data.model.AdminTicketsPage
import com.example.data.model.AssignableAdminSummary
import com.example.data.model.CrmFacetOption
import com.example.data.model.CrmFacets
import com.example.data.model.CrmMemberDetail
import com.example.data.model.CrmMemberRecord
import com.example.data.model.CrmMembersPage
import com.example.data.model.CrmMembershipEntry
import com.example.data.model.CrmSummaryCounters
import com.example.data.model.DuplicatePhoneAccountItem
import com.example.data.model.DuplicatePhoneGroup
import com.example.data.model.DuplicatePhoneScanResult
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.TicketInternalNote
import com.example.data.model.TicketStatusCounts
import com.example.data.model.UserMergeResult
import org.json.JSONArray
import org.json.JSONObject

object AdminCrmJsonMappers {

    fun mapCrmMemberRecord(o: JSONObject): CrmMemberRecord {
        val memberships = buildList {
            o.optJSONArray("memberships")?.mapObjects { m ->
                add(
                    CrmMembershipEntry(
                        source = m.str("source", default = "SECTION"),
                        id = m.str("id"),
                        sectionType = m.str("sectionType"),
                        sectionTypeLabel = m.str("sectionTypeLabel", "categoryLabel"),
                        sectionId = m.str("sectionId"),
                        sectionTitle = m.str("sectionTitle"),
                        status = m.str("status", default = "PENDING"),
                        rawStatus = m.str("rawStatus", default = m.str("status", default = "PENDING")),
                        createdAt = m.str("createdAt"),
                        reviewedAt = m.str("reviewedAt"),
                        reviewedBy = m.str("reviewedBy", "approvedBy"),
                        adminNote = m.str("adminNote"),
                        subUnit = m.str("subUnit"),
                        trackKey = m.str("trackKey"),
                        startAt = m.str("startAt"),
                        endAt = m.str("endAt"),
                        startAtMs = m.optLong("startAtMs", 0L),
                        endAtMs = m.optLong("endAtMs", 0L),
                        daysRemaining = m.intVal("daysRemaining", default = 0),
                        isExpiringSoon = m.bool("isExpiringSoon", default = false),
                        rejectionReason = m.str("rejectionReason"),
                        cancellationReason = m.str("cancellationReason"),
                        renewalCount = m.intVal("renewalCount", default = 0),
                        requestNote = m.str("requestNote")
                    )
                )
            }
        }
        return CrmMemberRecord(
            userId = o.str("userId", "id"),
            publicUsername = o.str("publicUsername", "username"),
            adminUsername = o.str("adminUsername"),
            linkedAdminId = o.str("linkedAdminId"),
            fullName = o.str("fullName", "name"),
            firstName = o.str("firstName"),
            lastName = o.str("lastName"),
            phone = o.str("phone"),
            role = o.str("role", default = "USER"),
            roleLabel = o.str("roleLabel", default = "کاربر عادی"),
            isAdminAccount = o.bool("isAdminAccount"),
            isOrdinaryUser = o.bool("isOrdinaryUser"),
            isPrimaryOwner = o.bool("isPrimaryOwner"),
            adminPermissions = o.strList("adminPermissions"),
            hasDuplicatePhone = o.bool("hasDuplicatePhone"),
            organizationId = o.str("organizationId"),
            primaryInstrument = o.str("primaryInstrument"),
            avatarUrl = o.str("avatarUrl"),
            registrationDate = o.str("registrationDate", "createdAt"),
            firstMembershipDate = o.str("firstMembershipDate", "latestMembershipAt"),
            lastActiveAt = o.str("lastActiveAt"),
            inactiveDays = o.intVal("inactiveDays", "daysSinceActive"),
            accountActivityStatus = o.str("accountActivityStatus", default = "ACTIVE"),
            isRevoked = o.bool("isRevoked"),
            angelsStatus = o.str("angelsStatus", default = "NONE"),
            categoriesSummary = o.str("categoriesSummary", "membershipCategorySummary"),
            destinationsSummary = o.str("destinationsSummary", "membershipDestinationSummary"),
            categories = o.strList("categories"),
            membershipStatusSummary = o.str("membershipStatusSummary", default = "NONE"),
            membershipCount = o.intVal("membershipCount"),
            activeMembershipCount = o.intVal("activeMembershipCount"),
            pendingMembershipCount = o.intVal("pendingMembershipCount"),
            expiredMembershipCount = o.intVal("expiredMembershipCount"),
            revokedMembershipCount = o.intVal("revokedMembershipCount"),
            rejectedMembershipCount = o.intVal("rejectedMembershipCount"),
            ticketCount = o.intVal("ticketCount", "ticketsCount"),
            openTicketCount = o.intVal("openTicketCount", "openTicketsCount"),
            memberships = memberships,
            city = o.str("city"),
            specialty = o.str("specialty"),
            bio = o.str("bio"),
            isProfileCreated = o.bool("isProfileCreated"),
            isProfileComplete = o.bool("isProfileComplete"),
            profileCompletedBy = o.str("profileCompletedBy", default = "NONE"),
            profileCompletionPercent = o.intVal("profileCompletionPercent"),
            profileCreatedAt = o.str("profileCreatedAt"),
            profileUpdatedAt = o.str("profileUpdatedAt"),
            createdAt = o.str("createdAt", "registrationDate"),
            subscriptionStatus = o.str("subscriptionStatus", default = "NONE"),
            subscriptionTitle = o.str("subscriptionTitle"),
            subscriptionStartAt = o.str("subscriptionStartAt"),
            subscriptionEndAt = o.str("subscriptionEndAt"),
            subscriptionStartAtMs = o.optLong("subscriptionStartAtMs", 0L),
            subscriptionEndAtMs = o.optLong("subscriptionEndAtMs", 0L),
            subscriptionDaysRemaining = o.intVal("subscriptionDaysRemaining"),
            nearestExpiryAtMs = o.optLong("nearestExpiryAtMs", 0L),
            latestExpiredAtMs = o.optLong("latestExpiredAtMs", 0L),
            activeSubscriptionsCount = o.intVal("activeSubscriptionsCount"),
            expiredSubscriptionsCount = o.intVal("expiredSubscriptionsCount"),
            expiringSoon7Count = o.intVal("expiringSoon7Count"),
            expiringSoon15Count = o.intVal("expiringSoon15Count"),
            expiringSoon30Count = o.intVal("expiringSoon30Count")
        )
    }

    private fun mapFacetList(arr: JSONArray?): List<CrmFacetOption> = buildList {
        arr?.mapObjects { o ->
            add(CrmFacetOption(id = o.str("id"), title = o.str("title", "name", default = o.str("id"))))
        }
    }

    fun mapCrmMembersPage(obj: JSONObject): CrmMembersPage {
        val members = buildList {
            obj.optJSONArray("members")?.mapObjects { m -> add(mapCrmMemberRecord(m)) }
        }
        val sumObj = obj.optJSONObject("summary") ?: JSONObject()
        val facetsObj = obj.optJSONObject("facets") ?: JSONObject()
        return CrmMembersPage(
            members = members,
            total = obj.intVal("total", default = members.size),
            page = obj.intVal("page", default = 1),
            pageSize = obj.intVal("pageSize", default = 20),
            totalPages = obj.intVal("totalPages", default = 1),
            summary = CrmSummaryCounters(
                totalUsers = sumObj.intVal("totalUsers", "totalMembers", default = members.size),
                matchedCount = sumObj.intVal("matchedCount", default = obj.intVal("total", default = members.size)),
                activeAccounts = sumObj.intVal("activeAccounts", "activeMembers"),
                inactiveAccounts = sumObj.intVal("inactiveAccounts", "inactiveMembers"),
                suspendedAccounts = sumObj.intVal("suspendedAccounts", "suspendedMembers"),
                ordinaryUsers = sumObj.intVal("ordinaryUsers"),
                adminsCount = sumObj.intVal("adminsCount"),
                activeMemberships = sumObj.intVal("activeMemberships"),
                pendingMemberships = sumObj.intVal("pendingMemberships"),
                expiringSoonMemberships = sumObj.intVal("expiringSoonMemberships"),
                expiredMemberships = sumObj.intVal("expiredMemberships"),
                revokedMemberships = sumObj.intVal("revokedMemberships"),
                duplicatePhoneGroupsCount = sumObj.intVal("duplicatePhoneGroupsCount"),
                activeSubscriptionCount = sumObj.intVal("activeSubscriptionCount"),
                expiring7Count = sumObj.intVal("expiring7Count"),
                expiring15Count = sumObj.intVal("expiring15Count"),
                expiring30Count = sumObj.intVal("expiring30Count"),
                expiredSubscriptionCount = sumObj.intVal("expiredSubscriptionCount"),
                noSubscriptionCount = sumObj.intVal("noSubscriptionCount"),
                profileCreatedCount = sumObj.intVal("profileCreatedCount"),
                profileMissingCount = sumObj.intVal("profileMissingCount")
            ),
            facets = CrmFacets(
                organizations = mapFacetList(facetsObj.optJSONArray("organizations")),
                houses = mapFacetList(facetsObj.optJSONArray("houses")),
                clubs = mapFacetList(facetsObj.optJSONArray("clubs")),
                halls = mapFacetList(facetsObj.optJSONArray("halls"))
            )
        )
    }

    fun mapCrmMemberDetail(obj: JSONObject): CrmMemberDetail {
        val member = obj.optJSONObject("member")?.let { mapCrmMemberRecord(it) } ?: CrmMemberRecord()
        val tickets = PortalJsonMappers.mapTickets(obj.optJSONArray("tickets") ?: JSONArray())
        val auditLogs = PortalJsonMappers.mapAuditLogs(obj.optJSONArray("auditLogs") ?: JSONArray())
        return CrmMemberDetail(
            member = member,
            tickets = tickets,
            auditLogs = auditLogs,
            canEditProfile = obj.bool("canEditProfile")
        )
    }

    fun mapDuplicatePhoneScanResult(obj: JSONObject): DuplicatePhoneScanResult {
        val groups = buildList {
            obj.optJSONArray("groups")?.mapObjects { g ->
                val accts = buildList {
                    g.optJSONArray("accounts")?.mapObjects { a ->
                        add(
                            DuplicatePhoneAccountItem(
                                accountKind = a.str("accountKind", default = "USER"),
                                userId = a.str("userId"),
                                fullName = a.str("fullName"),
                                phone = a.str("phone"),
                                normalizedPhone = a.str("normalizedPhone"),
                                role = a.str("role", default = "USER"),
                                roleLabel = a.str("roleLabel", default = "کاربر عادی"),
                                createdAt = a.str("createdAt"),
                                membershipCount = a.intVal("membershipCount"),
                                activeMembershipCount = a.intVal("activeMembershipCount"),
                                isRevoked = a.bool("isRevoked")
                            )
                        )
                    }
                }
                add(
                    DuplicatePhoneGroup(
                        normalizedPhone = g.str("normalizedPhone"),
                        duplicateCount = g.intVal("duplicateCount", default = accts.size),
                        accounts = accts
                    )
                )
            }
        }
        return DuplicatePhoneScanResult(
            totalDuplicatePhones = obj.intVal("totalDuplicatePhones", default = groups.size),
            totalAffectedAccounts = obj.intVal("totalAffectedAccounts", default = groups.sumOf { it.duplicateCount }),
            groups = groups
        )
    }

    fun mapUserMergeResult(obj: JSONObject): UserMergeResult = UserMergeResult(
        primaryUserId = obj.str("primaryUserId"),
        secondaryUserId = obj.str("secondaryUserId"),
        migratedSectionCount = obj.intVal("migratedSectionCount"),
        resolvedPhone = obj.str("resolvedPhone"),
        mergedAt = obj.str("mergedAt")
    )

    fun mapNotificationAudiencePreview(obj: JSONObject): NotificationAudiencePreview {
        val sample = buildList {
            obj.optJSONArray("sampleRecipients")?.mapObjects { r -> add(mapCrmMemberRecord(r)) }
        }
        return NotificationAudiencePreview(
            matchedCount = obj.intVal("matchedCount"),
            pushReadyTokensCount = obj.intVal("pushReadyTokensCount"),
            sampleRecipients = sample
        )
    }

    fun mapNotificationDeliveryLogs(arr: JSONArray): List<NotificationDeliveryLog> = buildList {
        arr.mapObjects { o ->
            add(
                NotificationDeliveryLog(
                    id = o.str("id"),
                    notificationId = o.str("notificationId"),
                    notificationTitle = o.str("notificationTitle"),
                    audienceMode = o.str("audienceMode", default = "ALL"),
                    targetSummary = o.str("targetSummary"),
                    targetedRecipientsCount = o.intVal("targetedRecipientsCount"),
                    targetedTokensCount = o.intVal("targetedTokensCount"),
                    status = o.str("status", default = "DISPATCHED_PULL_READY"),
                    deliveredCount = o.intVal("deliveredCount"),
                    failedCount = o.intVal("failedCount"),
                    dispatchedAt = o.str("dispatchedAt")
                )
            )
        }
    }

    fun mapInternalNotes(arr: JSONArray?): List<TicketInternalNote> = buildList {
        arr?.mapObjects { n ->
            add(
                TicketInternalNote(
                    id = n.str("id"),
                    authorUsername = n.str("authorUsername"),
                    authorTitle = n.str("authorTitle"),
                    authorRole = n.str("authorRole"),
                    note = n.str("note"),
                    createdAt = n.str("createdAt")
                )
            )
        }
    }

    private fun mapAssignableAdmins(arr: JSONArray?): List<AssignableAdminSummary> = buildList {
        arr?.mapObjects { a ->
            add(
                AssignableAdminSummary(
                    username = a.str("username"),
                    displayTitle = a.str("displayTitle", default = a.str("username")),
                    role = a.str("role")
                )
            )
        }
    }

    fun mapAdminTicketsPage(obj: JSONObject): AdminTicketsPage {
        val tickets = PortalJsonMappers.mapTickets(obj.optJSONArray("tickets") ?: JSONArray())
        val countsObj = obj.optJSONObject("counts") ?: JSONObject()
        return AdminTicketsPage(
            tickets = tickets,
            total = obj.intVal("total", default = tickets.size),
            page = obj.intVal("page", default = 1),
            pageSize = obj.intVal("pageSize", default = 15),
            totalPages = obj.intVal("totalPages", default = 1),
            counts = TicketStatusCounts(
                all = countsObj.intVal("ALL", default = countsObj.intVal("all", default = tickets.size)),
                newCount = countsObj.intVal("NEW", default = countsObj.intVal("new")),
                pending = countsObj.intVal("PENDING", default = countsObj.intVal("pending")),
                inProgress = countsObj.intVal("IN_PROGRESS", default = countsObj.intVal("inProgress")),
                answered = countsObj.intVal("ANSWERED", default = countsObj.intVal("answered")),
                closed = countsObj.intVal("CLOSED", default = countsObj.intVal("closed"))
            ),
            assignableAdmins = mapAssignableAdmins(obj.optJSONArray("assignableAdmins"))
        )
    }

    fun mapAdminTicketDetail(obj: JSONObject): AdminTicketDetail {
        val ticketObj = obj.optJSONObject("ticket") ?: JSONObject()
        val ticket = PortalJsonMappers.mapTickets(JSONArray().put(ticketObj)).firstOrNull()
            ?: com.example.data.model.SupportTicket()
        val messages = PortalJsonMappers.mapTicketMessages(
            obj.optJSONArray("messages") ?: ticketObj.optJSONArray("messages") ?: JSONArray()
        )
        return AdminTicketDetail(
            ticket = ticket,
            messages = messages,
            assignableAdmins = mapAssignableAdmins(obj.optJSONArray("assignableAdmins"))
        )
    }
}
