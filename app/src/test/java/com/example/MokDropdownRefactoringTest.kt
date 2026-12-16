package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.AuthAudience
import com.example.data.model.CrmFacetOption
import com.example.data.model.CrmFacets
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipCounts
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SupportTicket
import com.example.data.model.UserRequest
import com.example.data.model.UserRole
import com.example.data.repository.BetmoRepository
import com.example.data.repository.BtmoCommunityRepository
import com.example.ui.components.MokDropdownOption
import com.example.ui.components.MokStandardDropdown
import com.example.ui.components.sectionMembershipManagementSection
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.TargetedAudiencePayload
import com.example.ui.screens.adminSupportAndNotifsSection
import com.example.ui.theme.BetmoTheme
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h1000dp")
class MokDropdownRefactoringTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Suppress("UNCHECKED_CAST")
    private fun <T> setRepoFlow(target: Any, fieldName: String, value: T) {
        val field = target::class.java.getDeclaredField(fieldName)
        field.isAccessible = true
        val flow = field.get(target) as MutableStateFlow<T>
        flow.value = value
    }

    @Test
    fun mokStandardDropdown_handlesOpenSelectDisabledAndResponsiveWidths() {
        val widths = listOf(320, 360, 411, 600, 840)
        var selectedCount = 0

        composeRule.setContent {
            var current by remember { mutableStateOf("ALL") }
            BetmoTheme(reduceMotion = true) {
                Column {
                    MokStandardDropdown(
                        label = "فیلتر استاندارد",
                        options = listOf(
                            MokDropdownOption("ALL", "همه بخش‌ها", count = 5, testTag = "std_opt_ALL"),
                            MokDropdownOption("CLUB", "باشگاه‌ها و کلوب‌ها", count = 3, testTag = "std_opt_CLUB"),
                            MokDropdownOption("LOCKED", "بخش غیرفعال", enabled = false, testTag = "std_opt_LOCKED")
                        ),
                        selectedValue = current,
                        onSelect = {
                            current = it
                            selectedCount += 1
                        },
                        testTag = "std_dropdown"
                    )
                    widths.forEach { w ->
                        Box(modifier = Modifier.width(w.dp)) {
                            MokStandardDropdown(
                                label = "عرض $w",
                                options = listOf(
                                    MokDropdownOption("A", "گزینه اول"),
                                    MokDropdownOption("B", "گزینه دوم")
                                ),
                                selectedValue = "A",
                                onSelect = {},
                                testTag = "std_w_$w"
                            )
                        }
                    }
                }
            }
        }

        // Default selection visible, menu closed
        composeRule.onNodeWithTag("std_dropdown").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("std_opt_CLUB").assertDoesNotExist()

        // Responsive >= 48dp touch targets across mobile and tablet widths
        widths.forEach { w ->
            composeRule.onNodeWithTag("std_w_$w").assertHeightIsAtLeast(48.dp)
        }

        // Open menu
        composeRule.onNodeWithTag("std_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("std_opt_CLUB").assertIsDisplayed()
        composeRule.onNodeWithTag("std_opt_LOCKED").assertIsDisplayed()

        // Disabled option does not trigger selection
        composeRule.onNodeWithTag("std_opt_LOCKED").performClick()
        composeRule.waitForIdle()
        assertEquals(0, selectedCount)

        // Ensure menu is closed or reopen and click enabled option
        if (composeRule.onAllNodes(hasTestTag("std_opt_CLUB")).fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("std_dropdown").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("std_opt_CLUB").performClick()
        composeRule.waitForIdle()
        assertEquals(1, selectedCount)
        composeRule.onNodeWithTag("std_opt_CLUB").assertDoesNotExist()
        composeRule.onNodeWithTag("std_dropdown").assertTextContains("باشگاه‌ها و کلوب‌ها", substring = true)
    }

    @Test
    fun sectionMembershipPanel_filtersListsAndAuditLogsViaDropdownAndResetsToAll() {
        val hallItem = SectionMembershipItem(
            id = "sm_hall",
            userId = "u1",
            userName = "علی رضایی",
            userPhone = "09120001111",
            sectionType = SectionType.HALL,
            sectionId = "hall_1",
            sectionTitle = "تالار اصلی",
            status = SectionMembershipStatus.PENDING
        )
        val clubItem = SectionMembershipItem(
            id = "sm_club",
            userId = "u2",
            userName = "سارا کریمی",
            userPhone = "09120002222",
            sectionType = SectionType.CLUB,
            sectionId = "club_1",
            sectionTitle = "کلوب ویولن",
            status = SectionMembershipStatus.PENDING
        )
        val houseAudit = SectionMembershipAuditLog(
            id = "aud_house",
            membershipId = "sm_house",
            userId = "u_house_member",
            sectionType = SectionType.HOUSE,
            sectionId = "house_daf",
            actorUsername = "owner_root",
            action = "APPROVE"
        )
        val orgAudit = SectionMembershipAuditLog(
            id = "aud_org",
            membershipId = "sm_org",
            userId = "u_org_member",
            sectionType = SectionType.ORGANIZATION,
            sectionId = "org_student",
            actorUsername = "owner_root",
            action = "APPROVE"
        )

        composeRule.setContent {
            var selectedSection by remember { mutableStateOf<SectionType?>(null) }
            var subTab by remember { mutableStateOf("LISTS") }
            var showSuspended by remember { mutableStateOf(false) }
            BetmoTheme(reduceMotion = true) {
                LazyColumn(modifier = Modifier.testTag("section_panel_list")) {
                    sectionMembershipManagementSection(
                        memberships = listOf(hallItem, clubItem),
                        counts = SectionMembershipCounts(pending = 2),
                        auditLogs = listOf(houseAudit, orgAudit),
                        selectedSectionFilter = selectedSection,
                        onSelectSectionFilter = { selectedSection = it },
                        searchQuery = "",
                        onSearchQueryChange = {},
                        activeSubTab = subTab,
                        onSelectSubTab = { subTab = it },
                        showSuspendedList = showSuspended,
                        onToggleSuspendedList = { showSuspended = !showSuspended },
                        onRefresh = {},
                        onPerformAction = { _, _, _ -> }
                    )
                }
            }
        }

        // Default shows "همه بخش‌ها" and both cards
        composeRule.onNodeWithTag("section_filter_dropdown").assertIsDisplayed().assertTextContains("همه بخش‌ها", substring = true)
        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_pending_item_sm_hall"))
        composeRule.onNodeWithTag("section_pending_item_sm_hall").assertIsDisplayed()
        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_pending_item_sm_club"))
        composeRule.onNodeWithTag("section_pending_item_sm_club").assertIsDisplayed()

        // Filter to CLUB
        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_filter_dropdown"))
        composeRule.onNodeWithTag("section_filter_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("section_filter_CLUB").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_pending_item_sm_club"))
        composeRule.onNodeWithTag("section_pending_item_sm_club").assertIsDisplayed()
        composeRule.onNodeWithTag("section_pending_item_sm_hall").assertDoesNotExist()

        // Reset to ALL
        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_filter_dropdown"))
        composeRule.onNodeWithTag("section_filter_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("section_filter_all").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_pending_item_sm_hall"))
        composeRule.onNodeWithTag("section_pending_item_sm_hall").assertIsDisplayed()
        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_pending_item_sm_club"))
        composeRule.onNodeWithTag("section_pending_item_sm_club").assertIsDisplayed()

        // Switch to AUDIT tab and verify section dropdown filters audit logs too
        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_subtab_audit"))
        composeRule.onNodeWithTag("section_subtab_audit").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("house_daf", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("org_student", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("section_panel_list").performScrollToNode(hasTestTag("section_filter_dropdown"))
        composeRule.onNodeWithTag("section_filter_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("section_filter_HOUSE").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("house_daf", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("org_student", substring = true).assertDoesNotExist()
    }

    @Test
    fun notificationCenter_filtersCategoriesViaDropdownAndResetsToAll() {
        val session = PortalAuthSession(
            authenticated = true,
            userId = "u_user",
            role = UserRole.USER,
            audience = AuthAudience.USER
        )
        val nNews = AppNotification(id = "n_news", title = "خبر جدید جشنواره", body = "متن خبر", category = "NEWS")
        val nEvent = AppNotification(id = "n_event", title = "فراخوان رویداد تالار", body = "متن رویداد", category = "EVENT")
        val nCall = AppNotification(id = "n_call", title = "فراخوان نوازندگی", body = "متن فراخوان", category = "CALL")

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                NotificationsScreen(
                    portalSession = session,
                    notifications = listOf(nNews, nEvent, nCall),
                    onMarkRead = {},
                    onOpenRoute = {}
                )
            }
        }

        composeRule.onNodeWithTag("notif_filter_dropdown").assertIsDisplayed().assertTextContains("همه", substring = true)
        composeRule.onNodeWithTag("notification_card_n_news").assertIsDisplayed()
        composeRule.onNodeWithTag("notification_card_n_event").assertIsDisplayed()
        composeRule.onNodeWithTag("notification_card_n_call").assertIsDisplayed()

        composeRule.onNodeWithTag("notif_filter_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notif_filter_EVENT").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("notification_card_n_event").assertIsDisplayed()
        composeRule.onNodeWithTag("notification_card_n_news").assertDoesNotExist()
        composeRule.onNodeWithTag("notification_card_n_call").assertDoesNotExist()

        composeRule.onNodeWithTag("notif_filter_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notif_filter_ALL").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notification_card_n_news").assertIsDisplayed()
        composeRule.onNodeWithTag("notification_card_n_call").assertIsDisplayed()
    }

    @Test
    fun announcementComposer_clearsStaleAudienceAndScheduledFieldsAcrossModeSwitches() {
        var submittedAudience: TargetedAudiencePayload? = null
        var submittedStatus = ""
        var submittedScheduledAt = "stale"
        var clearedPreviewCount = 0

        composeRule.setContent {
            var preview by remember {
                mutableStateOf<NotificationAudiencePreview?>(
                    NotificationAudiencePreview(matchedCount = 7, pushReadyTokensCount = 4)
                )
            }
            BetmoTheme(reduceMotion = true) {
                LazyColumn(modifier = Modifier.testTag("composer_test_list")) {
                    adminSupportAndNotifsSection(
                        tickets = emptyList(),
                        ticketMessages = emptyList(),
                        notifications = emptyList(),
                        organizations = listOf(OrganizationItem(id = "org_1", name = "انجمن اول", shortTitle = "انجمن اول")),
                        crmFacets = CrmFacets(houses = listOf(CrmFacetOption("house_tar", "خانه تار"))),
                        audiencePreview = preview,
                        onRequestAudiencePreview = {},
                        onClearAudiencePreview = {
                            clearedPreviewCount += 1
                            preview = null
                        },
                        onReplyTicket = { _, _ -> },
                        onUpdateTicketStatus = { _, _ -> },
                        onSendNotification = { _, _, _, _ -> },
                        onSendTargetedNotification = { _, _, _, _, aud, _, status, schedAt, _, _, _, _ ->
                            submittedAudience = aud
                            submittedStatus = status
                            submittedScheduledAt = schedAt
                        }
                    )
                }
            }
        }

        // Fill title & body
        composeRule.onNodeWithTag("admin_notif_title_input").performTextInput("اطلاعیه تست")
        composeRule.onNodeWithTag("admin_notif_body_input").performTextInput("متن تست اطلاعیه")

        // Switch audience mode to SECTION -> pick HOUSE -> pick house_tar
        composeRule.onNodeWithTag("admin_notif_audience_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_audience_SECTION").performClick()
        composeRule.waitForIdle()
        assertTrue(clearedPreviewCount >= 1)

        composeRule.onNodeWithTag("admin_notif_sec_type_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_sec_type_HOUSE").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_notif_sec_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_sec_opt_house_tar").performClick()
        composeRule.waitForIdle()

        // Switch audience mode to ALL -> conditional section dropdown must disappear
        composeRule.onNodeWithTag("admin_notif_audience_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_audience_ALL").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_sec_type_dropdown").assertDoesNotExist()
        composeRule.onNodeWithTag("admin_notif_role_dropdown").assertDoesNotExist()

        // Switch status to SCHEDULED -> input appears; enter value -> switch to DRAFT -> input disappears
        composeRule.onNodeWithTag("admin_notif_status_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_status_SCHEDULED").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_scheduled_at_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_scheduled_at_input").performTextInput("2026-12-28T12:00:00Z")

        composeRule.onNodeWithTag("admin_notif_status_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_status_DRAFT").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_scheduled_at_input").assertDoesNotExist()

        // Submit and verify stale fields were cleared
        composeRule.onNodeWithTag("admin_send_notification_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("ALL", submittedAudience?.audienceMode)
        assertEquals("", submittedAudience?.targetSectionType)
        assertEquals("", submittedAudience?.targetSectionId)
        assertEquals("DRAFT", submittedStatus)
        assertEquals("", submittedScheduledAt)
    }

    @Test
    fun repository_requestAndTicketStatusUpdates_preserveStateOnServerFailureAndPersistOnSuccess() = runBlocking {
        val betmoRepo = BetmoRepository(null)
        val communityRepo = BtmoCommunityRepository(null)
        val owner = PortalAuthSession(
            authenticated = true,
            userId = "owner_primary_admin",
            username = "admin",
            token = "tok_owner",
            role = UserRole.OWNER,
            audience = AuthAudience.ADMIN,
            isPrimaryOwner = true,
            permissions = listOf("REQUESTS", "PAGES")
        )
        setRepoFlow(
            betmoRepo,
            "localRequests",
            listOf(UserRequest(id = "req_1", userId = "u1", userName = "رضا", status = "NEW", reviewNotes = ""))
        )
        setRepoFlow(
            communityRepo,
            "localTickets",
            listOf(SupportTicket(id = "tkt_1", userId = "u1", userName = "رضا", subject = "کمک", status = "OPEN"))
        )

        var httpCode = 500
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { ex ->
            val path = ex.requestURI.path
            val body = when {
                httpCode == 500 -> """{"error":"SERVER_ERROR","message":"خطای ارتباط با سرور"}"""
                path.contains("/tickets/") -> """{"id":"tkt_1","status":"CLOSED","statusHistory":[{"fromStatus":"OPEN","toStatus":"CLOSED","actorId":"owner_1","actorRole":"Owner","timestamp":"2026-12-16T10:00:00Z"}]}"""
                else -> """{"id":"req_1","status":"APPROVED","reviewNotes":"تایید شد"}"""
            }
            val bytes = body.toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            ex.sendResponseHeaders(httpCode, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()
        val baseUrl = "http://127.0.0.1:${server.address.port}"

        try {
            // Failure preserves previous status on both requests & tickets
            val reqFail = betmoRepo.updateRequestStatus(owner, "req_1", "APPROVED", "تایید شد", "", baseUrl)
            assertTrue(reqFail.isFailure)
            assertEquals("NEW", betmoRepo.observeRequests(owner).first().first().status)

            val tktFail = communityRepo.updateTicketStatus(owner, "tkt_1", "CLOSED", baseUrl)
            assertTrue(tktFail.isFailure)
            assertEquals("OPEN", communityRepo.observeTickets(owner).first().first().status)

            // Success commits status, syncs statusHistory, and writes audit entry
            httpCode = 200
            val reqOk = betmoRepo.updateRequestStatus(owner, "req_1", "APPROVED", "تایید شد", "", baseUrl)
            assertTrue(reqOk.isSuccess)
            assertEquals("APPROVED", betmoRepo.observeRequests(owner).first().first().status)

            val tktOk = communityRepo.updateTicketStatus(owner, "tkt_1", "CLOSED", baseUrl)
            assertTrue(tktOk.isSuccess)
            val updatedTicket = communityRepo.observeTickets(owner).first().first()
            assertEquals("CLOSED", updatedTicket.status)
            assertEquals(1, updatedTicket.statusHistory.size)

            val audits = betmoRepo.community.observeAuditLogs(owner).first()
            assertTrue(audits.any { it.actionType == "REQUEST_STATUS_CHANGE" && it.targetId == "req_1" })
        } finally {
            server.stop(0)
        }
    }
}
