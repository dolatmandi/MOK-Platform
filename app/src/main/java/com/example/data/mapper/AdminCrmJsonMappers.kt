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
import com.example.data.model.CrmSubscriptionEntry
import com.example.data.model.CrmSummaryCounters
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.TicketInternalNote
import com.example.data.model.TicketStatusCounts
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
                        sectionTypeLabel = m.str("sectionTypeLabel"),
                        sectionId = m.str("sectionId"),
                        sectionTitle = m.str("sectionTitle"),
                        status = m.str("status", default = "PENDING"),
                        rawStatus = m.str("rawStatus", default = m.str("status", default = "PENDING")),
                        createdAt = m.str("createdAt"),
                        reviewedAt = m.str("reviewedAt"),
                        reviewedBy = m.str("reviewedBy"),
                        adminNote = m.str("adminNote"),
                        subUnit = m.str("subUnit"),
                        trackKey = m.str("trackKey")
                    )
                )
            }
        }
        val subscriptions = buildList {
            o.optJSONArray("subscriptions")?.mapObjects { s ->
                add(
                    CrmSubscriptionEntry(
                        id = s.str("id"),
                        targetType = s.str("targetType"),
                        targetId = s.str("targetId"),
                        targetTitle = s.str("targetTitle"),
                        status = s.str("status", default = "NONE"),
                        purchaseDate = s.str("purchaseDate"),
                        startedAtEpochMs = s.lng("startedAtEpochMs"),
                        expiresAtEpochMs = s.lng("expiresAtEpochMs"),
                        expiresAt = s.str("expiresAt"),
                        remainingDays = s.intVal("remainingDays")
                    )
                )
            }
        }
        val remainingDaysValue = if (o.has("remainingSubscriptionDays") && !o.isNull("remainingSubscriptionDays")) {
            o.optInt("remainingSubscriptionDays")
        } else {
            null
        }
        return CrmMemberRecord(
            userId = o.str("userId", "id"),
            fullName = o.str("fullName", "name"),
            firstName = o.str("firstName"),
            lastName = o.str("lastName"),
            phone = o.str("phone"),
            role = o.str("role", default = "USER"),
            roleLabel = o.str("roleLabel", default = "کاربر عادی"),
            organizationId = o.str("organizationId"),
            primaryInstrument = o.str("primaryInstrument"),
            avatarUrl = o.str("avatarUrl"),
            nationalIdMasked = o.str("nationalIdMasked"),
            hasNationalId = o.bool("hasNationalId"),
            registrationDate = o.str("registrationDate", "createdAt"),
            firstMembershipDate = o.str("firstMembershipDate"),
            lastActiveAt = o.str("lastActiveAt"),
            inactiveDays = o.intVal("inactiveDays"),
            accountActivityStatus = o.str("accountActivityStatus", default = "ACTIVE"),
            isRevoked = o.bool("isRevoked"),
            angelsStatus = o.str("angelsStatus", default = "NONE"),
            categoriesSummary = o.str("categoriesSummary"),
            destinationsSummary = o.str("destinationsSummary"),
            categories = o.strList("categories"),
            membershipStatusSummary = o.str("membershipStatusSummary", default = "NONE"),
            membershipCount = o.intVal("membershipCount"),
            activeMembershipCount = o.intVal("activeMembershipCount"),
            pendingMembershipCount = o.intVal("pendingMembershipCount"),
            subscriptionStatus = o.str("subscriptionStatus", default = "NONE"),
            subscriptionPurchaseDate = o.str("subscriptionPurchaseDate"),
            subscriptionExpiresAt = o.str("subscriptionExpiresAt"),
            remainingSubscriptionDays = remainingDaysValue,
            ticketCount = o.intVal("ticketCount"),
            openTicketCount = o.intVal("openTicketCount"),
            memberships = memberships,
            subscriptions = subscriptions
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
                totalUsers = sumObj.intVal("totalUsers", default = members.size),
                activeAccounts = sumObj.intVal("activeAccounts"),
                inactiveAccounts = sumObj.intVal("inactiveAccounts"),
                suspendedAccounts = sumObj.intVal("suspendedAccounts"),
                activeMemberships = sumObj.intVal("activeMemberships"),
                pendingMemberships = sumObj.intVal("pendingMemberships"),
                expiringSoonSubscriptions = sumObj.intVal("expiringSoonSubscriptions"),
                expiredSubscriptions = sumObj.intVal("expiredSubscriptions")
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
