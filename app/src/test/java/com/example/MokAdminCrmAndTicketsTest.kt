package com.example

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import com.example.data.mapper.AdminCrmJsonMappers
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminTicketDetail
import com.example.data.model.AdminTicketsPage
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.AssignableAdminSummary
import com.example.data.model.CrmFacetOption
import com.example.data.model.CrmFacets
import com.example.data.model.CrmFilterQuery
import com.example.data.model.CrmMemberDetail
import com.example.data.model.CrmMemberRecord
import com.example.data.model.CrmMembersPage
import com.example.data.model.CrmMembershipEntry
import com.example.data.model.CrmSubscriptionEntry
import com.example.data.model.CrmSummaryCounters
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TicketFilterQuery
import com.example.data.model.TicketInternalNote
import com.example.data.model.TicketStatusCounts
import com.example.data.repository.AdminCrmProjectionHelper
import com.example.ui.screens.AdminTicketWorkspaceDialog
import com.example.ui.screens.CrmMemberDetailDialog
import com.example.ui.screens.TargetedAudiencePayload
import com.example.ui.screens.adminMemberCrmSection
import com.example.ui.screens.adminSupportAndNotifsSection
import com.example.ui.theme.BetmoTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h1000dp")
class MokAdminCrmAndTicketsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun crmProjectionHelper_unifiesMultiCommunityMembersWithoutDuplicateUsersAndFiltersCorrectly() {
        val nowMs = 1_780_000_000_000L
        val users = listOf(
            AppUser(id = "u_1", userId = "u_1", name = "سارا کریمی", phone = "09121112233", role = "USER"),
            AppUser(id = "u_2", userId = "u_2", name = "رضا محمدی", phone = "09123334455", role = "USER", isRevoked = true)
        )
        val sectionMemberships = listOf(
            SectionMembershipItem(
                id = "sm_1",
                userId = "u_1",
                sectionType = SectionType.HOUSE,
                sectionId = "house_tar",
                sectionTitle = "خانه تار و سه تار",
                status = SectionMembershipStatus.ACTIVE
            ),
            SectionMembershipItem(
                id = "sm_2",
                userId = "u_1",
                sectionType = SectionType.CLUB,
                sectionId = "club_classical",
                sectionTitle = "کلوب موسیقی کلاسیک",
                status = SectionMembershipStatus.PENDING
            )
        )
        val orgMemberships = listOf(
            OrganizationMembershipItem(
                id = "om_1",
                userId = "u_1",
                organizationId = "org_k",
                status = "APPROVED"
            )
        )
        val spaceMemberships = listOf(
            SpaceSubscriptionMember(
                id = "sub_1",
                userId = "u_1",
                targetType = "CLUB",
                targetId = "club_classical",
                targetTitle = "کلوب موسیقی کلاسیک",
                status = "ACTIVE",
                expiresAtEpochMs = nowMs + 4L * 24L * 60L * 60L * 1000L
            )
        )

        val pageAll = AdminCrmProjectionHelper.buildMembersPageFromLocalState(
            query = CrmFilterQuery(),
            users = users,
            sectionMemberships = sectionMemberships,
            orgMemberships = orgMemberships,
            spaceMemberships = spaceMemberships,
            requests = emptyList(),
            tickets = emptyList(),
            organizations = listOf(OrganizationItem(id = "org_k", name = "انجمن موسیقی کرمانشاه")),
            houses = emptyList(),
            clubs = emptyList(),
            venues = emptyList(),
            managedHalls = emptyList(),
            nowMs = nowMs
        )
        assertEquals(2, pageAll.members.size)
        val sara = pageAll.members.first { it.userId == "u_1" }
        assertEquals(3, sara.membershipCount)
        assertEquals("EXPIRING_SOON", sara.subscriptionStatus)
        assertEquals(4, sara.remainingSubscriptionDays)

        val expiringPage = AdminCrmProjectionHelper.buildMembersPageFromLocalState(
            query = CrmFilterQuery(subscriptionStatus = "EXPIRING_SOON", expiringWithinDays = "7"),
            users = users,
            sectionMemberships = sectionMemberships,
            orgMemberships = orgMemberships,
            spaceMemberships = spaceMemberships,
            requests = emptyList(),
            tickets = emptyList(),
            organizations = emptyList(),
            houses = emptyList(),
            clubs = emptyList(),
            venues = emptyList(),
            managedHalls = emptyList(),
            nowMs = nowMs
        )
        assertEquals(1, expiringPage.total)
        assertEquals("u_1", expiringPage.members.first().userId)
    }

    @Test
    fun adminMemberCrmSection_rendersSpreadsheetTableAndBulkConfirmationDialog() {
        var executedBulkAction = ""
        val sampleMember = CrmMemberRecord(
            userId = "u_100",
            fullName = "نیما فرهادی",
            phone = "09120001122",
            role = "USER",
            roleLabel = "عضو عادی",
            registrationDate = "2026-10-01T10:00:00Z",
            firstMembershipDate = "2026-10-02T10:00:00Z",
            lastActiveAt = "2026-12-10T10:00:00Z",
            inactiveDays = 4,
            accountActivityStatus = "ACTIVE",
            categoriesSummary = "خانه‌ها، کلوب‌ها",
            destinationsSummary = "خانه دف، کلوب ردیف",
            membershipStatusSummary = "ACTIVE",
            membershipCount = 2,
            subscriptionStatus = "EXPIRING_SOON",
            subscriptionPurchaseDate = "2026-11-15T10:00:00Z",
            remainingSubscriptionDays = 5
        )
        val samplePage = CrmMembersPage(
            members = listOf(sampleMember),
            total = 1,
            page = 1,
            pageSize = 15,
            totalPages = 1,
            summary = CrmSummaryCounters(totalUsers = 1, activeAccounts = 1, expiringSoonSubscriptions = 1),
            facets = CrmFacets(
                organizations = listOf(CrmFacetOption("org_1", "انجمن کرمانشاه"))
            )
        )

        composeRule.setContent {
            BetmoTheme {
                var selectedIds by remember { mutableStateOf(setOf<String>()) }
                LazyColumn {
                    adminMemberCrmSection(
                        page = samplePage,
                        query = CrmFilterQuery(),
                        isLoading = false,
                        selectedUserIds = selectedIds,
                        canManageUsers = true,
                        canManageMemberships = true,
                        canSendNotifications = true,
                        onQueryChange = {},
                        onRefresh = {},
                        onToggleSelectUser = { uid ->
                            selectedIds = if (uid in selectedIds) selectedIds - uid else selectedIds + uid
                        },
                        onSelectAllVisible = {},
                        onClearSelection = { selectedIds = emptySet() },
                        onOpenMemberDetail = {},
                        onExecuteBulkAction = { _, action, _, _ -> executedBulkAction = action },
                        onSendTargetedNotifToSelected = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("crm_section_title").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_spreadsheet_table").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_member_row_u_100").assertIsDisplayed()

        // Multi-select triggers bulk bar and confirmation dialog
        composeRule.onNodeWithTag("crm_row_checkbox_u_100").performClick()
        composeRule.onNodeWithTag("crm_bulk_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_bulk_extend_30d_btn").performClick()
        composeRule.onNodeWithTag("crm_bulk_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_bulk_confirm_execute_btn").performClick()
        assertEquals("EXTEND_SUBSCRIPTION_30D", executedBulkAction)
    }

    @Test
    fun crmMemberDetailDialog_displaysMembershipsSubscriptionsAndContactActions() {
        var reviewCalled = false
        val member = CrmMemberRecord(
            userId = "u_detail",
            fullName = "مهتاب شریفی",
            phone = "09128889900",
            roleLabel = "عضو عادی",
            registrationDate = "2026-09-01T10:00:00Z",
            lastActiveAt = "2026-12-12T10:00:00Z",
            accountActivityStatus = "ACTIVE",
            subscriptionStatus = "ACTIVE",
            remainingSubscriptionDays = 25,
            memberships = listOf(
                CrmMembershipEntry(
                    source = "SECTION",
                    id = "mem_77",
                    sectionType = "HOUSE",
                    sectionTypeLabel = "خانه‌ها",
                    sectionId = "h_1",
                    sectionTitle = "خانه سنتور",
                    status = "PENDING",
                    createdAt = "2026-12-10T10:00:00Z"
                )
            ),
            subscriptions = listOf(
                CrmSubscriptionEntry(
                    id = "sub_77",
                    targetType = "CLUB",
                    targetId = "c_1",
                    targetTitle = "کلوب سنتی",
                    status = "ACTIVE",
                    purchaseDate = "2026-11-18T10:00:00Z",
                    expiresAt = "2027-01-10T10:00:00Z",
                    remainingDays = 25
                )
            )
        )
        val detail = CrmMemberDetail(
            member = member,
            tickets = listOf(SupportTicket(id = "t_1", ticketCode = "TKT-101", subject = "پرسش عضویت", status = "OPEN")),
            auditLogs = listOf(AdminAuditLog(id = "log_1", actionType = "USER_REGISTER", actorUsername = "system", summary = "ثبت نام"))
        )

        composeRule.setContent {
            BetmoTheme {
                CrmMemberDetailDialog(
                    member = member,
                    detail = detail,
                    isLoading = false,
                    canManageUsers = true,
                    canManageMemberships = true,
                    canSendNotifications = true,
                    onDismiss = {},
                    onReviewMembership = { _, _, _, _, _ -> reviewCalled = true },
                    onBulkUserAction = { _, _, _, _ -> },
                    onSendNotificationToMember = {}
                )
            }
        }

        composeRule.onNodeWithTag("crm_member_detail_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_detail_call_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_detail_sms_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_detail_notify_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_membership_approve_mem_77").performScrollTo().performClick()
        composeRule.onNodeWithTag("crm_detail_confirm_action_btn").performClick()
        assertTrue(reviewCalled)
    }

    @Test
    fun adminSupportAndNotifsSection_targetsSpecificSectionAndDisplaysTicketSpreadsheetAndHistory() {
        var sentAudience: TargetedAudiencePayload? = null
        val ticketsPage = AdminTicketsPage(
            tickets = listOf(
                SupportTicket(
                    id = "tkt_50",
                    ticketCode = "TKT-1050",
                    userName = "سهراب سپهری",
                    phone = "09127776655",
                    subject = "تأخیر در تأیید عضویت",
                    category = "MEMBERSHIP",
                    priority = "HIGH",
                    status = "PENDING",
                    assignedAdminUsername = "support_ali",
                    assignedAdminTitle = "علی راد"
                )
            ),
            total = 1,
            page = 1,
            totalPages = 1,
            counts = TicketStatusCounts(all = 1, pending = 1),
            assignableAdmins = listOf(AssignableAdminSummary("support_ali", "علی راد", "Admin"))
        )
        val deliveryLogs = listOf(
            NotificationDeliveryLog(
                id = "log_9",
                notificationId = "n_9",
                notificationTitle = "فراخوان کنسرت",
                audienceMode = "SECTION",
                targetSummary = "خانه دف",
                targetedRecipientsCount = 12,
                targetedTokensCount = 9,
                status = "SENT",
                deliveredCount = 9,
                dispatchedAt = "2026-12-13T10:00:00Z"
            )
        )

        composeRule.setContent {
            BetmoTheme {
                LazyColumn(modifier = Modifier.testTag("test_support_notifs_list")) {
                    adminSupportAndNotifsSection(
                        tickets = ticketsPage.tickets,
                        ticketMessages = emptyList(),
                        notifications = listOf(
                            AppNotification(id = "n_9", title = "فراخوان کنسرت", body = "ثبت نام باز شد")
                        ),
                        organizations = listOf(OrganizationItem(id = "org_1", name = "انجمن کرمانشاه")),
                        onReplyTicket = { _, _ -> },
                        onUpdateTicketStatus = { _, _ -> },
                        onSendNotification = { _, _, _, _ -> },
                        crmFacets = CrmFacets(houses = listOf(CrmFacetOption("house_daf", "خانه دف"))),
                        audiencePreview = NotificationAudiencePreview(matchedCount = 12, pushReadyTokensCount = 9),
                        onSendTargetedNotification = { _, _, _, _, aud, _, _, _, _, _, _, _ ->
                            sentAudience = aud
                        },
                        deliveryLogs = deliveryLogs,
                        adminTicketsPage = ticketsPage
                    )
                }
            }
        }

        // Targeted Notification audience controls
        composeRule.onNodeWithTag("admin_notif_title_input").performTextInput("اطلاعیه تخصصی")
        composeRule.onNodeWithTag("admin_notif_body_input").performTextInput("ویژه اعضای در انتظار")
        composeRule.onNodeWithTag("admin_notif_audience_MEMBERSHIP").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_notif_mem_status_PENDING").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_notif_preview_audience_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_send_notification_btn").performScrollTo().performClick()
        assertEquals("MEMBERSHIP", sentAudience?.audienceMode)
        assertEquals("PENDING", sentAudience?.targetMembershipStatus)

        // Ticket spreadsheet & tabs + Delivery history table
        composeRule.onNodeWithTag("test_support_notifs_list").performScrollToKey("admin_ticket_header_tabs")
        composeRule.onNodeWithTag("admin_ticket_tab_PENDING").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("test_support_notifs_list").performScrollToKey("admin_ticket_spreadsheet_table")
        composeRule.onNodeWithTag("admin_ticket_table").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_ticket_row_tkt_50").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("test_support_notifs_list").performScrollToKey("admin_notif_delivery_table_card")
        composeRule.onNodeWithTag("admin_notif_delivery_table").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun adminTicketWorkspaceDialog_supportsInternalNotesAndAssignment() {
        var addedNote = ""
        var assignedAdmin = ""
        val ticket = SupportTicket(
            id = "tkt_99",
            ticketCode = "TKT-1099",
            userName = "کاوه آهنگر",
            phone = "09124445566",
            subject = "خطای تمدید اشتراک",
            category = "BILLING",
            priority = "URGENT",
            status = "IN_PROGRESS",
            internalNotes = listOf(
                TicketInternalNote(
                    id = "note_1",
                    authorUsername = "owner",
                    authorTitle = "مالک پلتفرم",
                    authorRole = "Owner",
                    note = "پیگیری مالی انجام شد"
                )
            )
        )
        val detail = AdminTicketDetail(
            ticket = ticket,
            messages = listOf(
                SupportTicketMessage(id = "m_1", ticketId = "tkt_99", senderName = "کاوه آهنگر", body = "لطفاً بررسی کنید")
            ),
            assignableAdmins = listOf(AssignableAdminSummary("support_2", "سارا پشتیبانی", "Admin"))
        )

        composeRule.setContent {
            BetmoTheme {
                AdminTicketWorkspaceDialog(
                    ticket = ticket,
                    detail = detail,
                    fallbackMessages = detail.messages,
                    assignableAdmins = detail.assignableAdmins,
                    isLoading = false,
                    isVoiceUploading = false,
                    authToken = "",
                    onDismiss = {},
                    onUpdateTicketMeta = { _, _, assignee, _ -> if (assignee != null) assignedAdmin = assignee },
                    onReplyText = {},
                    onReplyVoice = { _, _, _ -> },
                    onAddInternalNote = { addedNote = it }
                )
            }
        }

        composeRule.onNodeWithTag("admin_ticket_workspace_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_ticket_internal_notes_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("پیگیری مالی انجام شد").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_ticket_internal_note_input").performTextInput("یادداشت محرمانه تست")
        composeRule.onNodeWithTag("admin_ticket_add_note_btn").performClick()
        assertEquals("یادداشت محرمانه تست", addedNote)
        assertEquals("", assignedAdmin)
    }

    @Test
    fun adminCrmJsonMappers_parsesCrmMembersAndTicketsWithInternalNotes() {
        val crmJson = JSONObject().apply {
            put("total", 1)
            put("page", 1)
            put("pageSize", 15)
            put("totalPages", 1)
            put("summary", JSONObject().put("totalUsers", 1).put("expiringSoonSubscriptions", 1))
            put("members", JSONArray().put(JSONObject().apply {
                put("userId", "u_json_1")
                put("fullName", "دارا شمس")
                put("phone", "09129990011")
                put("subscriptionStatus", "EXPIRING_SOON")
                put("remainingSubscriptionDays", 3)
                put("membershipCount", 2)
            }))
        }
        val parsedPage = AdminCrmJsonMappers.mapCrmMembersPage(crmJson)
        assertEquals(1, parsedPage.total)
        assertEquals(3, parsedPage.members.first().remainingSubscriptionDays)

        val ticketObj = JSONObject().apply {
            put("id", "t_j_1")
            put("ticketCode", "TKT-2001")
            put("subject", "موضوع تست")
            put("status", "NEW")
            put("internalNotesCount", 1)
            put("internalNotes", JSONArray().put(JSONObject().apply {
                put("id", "in_1")
                put("authorUsername", "admin1")
                put("note", "محرمانه")
            }))
        }
        val ticketsJson = JSONObject().apply {
            put("tickets", JSONArray().put(ticketObj))
            put("counts", JSONObject().put("all", 1).put("new", 1))
        }
        val parsedTickets = AdminCrmJsonMappers.mapAdminTicketsPage(ticketsJson)
        assertEquals("TKT-2001", parsedTickets.tickets.first().ticketCode)
        assertEquals(1, parsedTickets.counts.newCount)
        assertEquals("محرمانه", parsedTickets.tickets.first().internalNotes.first().note)
    }
}
