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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminTicketsPage
import com.example.data.model.AppNotification
import com.example.data.model.AuthAudience
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.PortalAuthSession
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TicketStatusCounts
import com.example.data.model.UserRole
import com.example.data.repository.BtmoCommunityRepository
import com.example.ui.components.ADMIN_DELETE_CONFIRM_MESSAGE
import com.example.ui.components.ADMIN_NOTIFICATION_DELETE_CONFIRM_MESSAGE
import com.example.ui.components.AdminEntityActionBar
import com.example.ui.components.AdminItemDeleteConfirmDialog
import com.example.ui.components.AdminNotificationDetailDialog
import com.example.ui.components.AdminTicketQuickDetailDialog
import com.example.ui.screens.AdminTicketWorkspaceDialog
import com.example.ui.screens.adminSupportAndNotifsSection
import com.example.ui.theme.BetmoTheme
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w840dp-h1200dp")
class AdminTicketAndNotificationDeleteTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun ownerSession(token: String = "owner-tok") = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        userId = "owner_primary_admin",
        username = "admin",
        role = UserRole.OWNER,
        isPrimaryOwner = true,
        permissions = listOf("ALL"),
        token = token
    )

    private fun scopedAdminSession(username: String, permissions: List<String>, token: String = "adm-tok") =
        PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "admin:$username",
            username = username,
            role = UserRole.ADMIN,
            isPrimaryOwner = false,
            permissions = permissions,
            token = token
        )

    private fun regularUserSession() = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.USER,
        userId = "usr_1",
        username = "09120001122",
        role = UserRole.USER,
        token = "usr-tok"
    )

    @Suppress("UNCHECKED_CAST")
    private fun <T> setRepoFlow(repo: BtmoCommunityRepository, fieldName: String, value: List<T>) {
        val field = BtmoCommunityRepository::class.java.getDeclaredField(fieldName)
        field.isAccessible = true
        (field.get(repo) as MutableStateFlow<List<T>>).value = value
    }

    @Test
    fun cardLists_showViewEditDelete_confirmExactText_andDeleteMultipleItemsSeparately() {
        var viewedTicketId = ""
        var editedTicketId = ""
        var viewedNotifId = ""
        var editedNotifId = ""

        composeRule.setContent {
            var tickets by remember {
                mutableStateOf(
                    listOf(
                        SupportTicket(id = "t1", ticketCode = "MOK-1", userName = "سارا", phone = "09121111111", subject = "تیکت اول"),
                        SupportTicket(id = "t2", ticketCode = "MOK-2", userName = "علی", phone = "09122222222", subject = "تیکت دوم"),
                        SupportTicket(id = "t3", ticketCode = "MOK-3", userName = "رضا", phone = "09123333333", subject = "تیکت سوم")
                    )
                )
            }
            var notifications by remember {
                mutableStateOf(
                    listOf(
                        AppNotification(id = "n1", title = "اعلان اول", body = "متن اول"),
                        AppNotification(id = "n2", title = "اعلان دوم", body = "متن دوم"),
                        AppNotification(id = "n3", title = "اعلان سوم", body = "متن سوم")
                    )
                )
            }
            var editingNotif by remember { mutableStateOf<AppNotification?>(null) }
            var pendingTicket by remember { mutableStateOf<SupportTicket?>(null) }
            var pendingNotif by remember { mutableStateOf<AppNotification?>(null) }

            BetmoTheme(reduceMotion = true) {
                LazyColumn(modifier = Modifier.testTag("support_notifs_lazy")) {
                    adminSupportAndNotifsSection(
                        tickets = tickets,
                        ticketMessages = emptyList(),
                        notifications = notifications,
                        onReplyTicket = { _, _ -> },
                        onUpdateTicketStatus = { _, _ -> },
                        onSendNotification = { _, _, _, _ -> },
                        onUpdateNotification = { _, _, _, _, _, _, _, _, _, _, _ -> },
                        editingNotification = editingNotif,
                        onSelectEditNotification = {
                            editingNotif = it
                            if (it != null) editedNotifId = it.id
                        },
                        canManageNotifications = true,
                        canManageTickets = true,
                        onDeleteTicket = { pendingTicket = it },
                        onDeleteNotification = { pendingNotif = it },
                        onViewTicketDetails = { viewedTicketId = it.id },
                        onEditTicket = { editedTicketId = it.id },
                        onViewNotificationDetails = { viewedNotifId = it.id }
                    )
                }
                pendingTicket?.let { t ->
                    AdminItemDeleteConfirmDialog(
                        title = "حذف تیکت",
                        itemLabel = t.subject,
                        onDismiss = { pendingTicket = null },
                        onConfirm = {
                            tickets = tickets.filterNot { it.id == t.id }
                            pendingTicket = null
                        }
                    )
                }
                pendingNotif?.let { n ->
                    AdminItemDeleteConfirmDialog(
                        title = "حذف اعلان",
                        itemLabel = n.title,
                        confirmMessage = ADMIN_NOTIFICATION_DELETE_CONFIRM_MESSAGE,
                        onDismiss = { pendingNotif = null },
                        onConfirm = {
                            notifications = notifications.filterNot { it.id == n.id }
                            if (editingNotif?.id == n.id) editingNotif = null
                            pendingNotif = null
                        }
                    )
                }
            }
        }

        // Scroll to t1, verify 3 action buttons & >= 48.dp touch target, cancel first
        composeRule.onNodeWithTag("support_notifs_lazy").performScrollToKey("adm_tkt_t1")
        composeRule.onNodeWithTag("admin_view_ticket_btn_t1").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("admin_edit_ticket_btn_t1").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("admin_delete_ticket_btn_t1").assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        composeRule.waitForIdle()

        // Exact required Persian confirmation prompt & buttons
        composeRule.onNodeWithText(ADMIN_DELETE_CONFIRM_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText("آیا از حذف این مورد اطمینان دارید؟ پس از تأیید، این عملیات قابل بازگشت نخواهد بود.").assertIsDisplayed()
        composeRule.onNodeWithText("انصراف").assertIsDisplayed()
        composeRule.onNodeWithText("تأیید حذف").assertIsDisplayed()

        // Cancel keeps t1
        composeRule.onNodeWithTag("confirm_delete_cancel_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ticket_card_t1").assertIsDisplayed()

        // Confirm deletes t1
        composeRule.onNodeWithTag("admin_delete_ticket_btn_t1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_delete_ok_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ticket_card_t1").assertDoesNotExist()

        // Delete second ticket t2 separately
        composeRule.onNodeWithTag("support_notifs_lazy").performScrollToKey("adm_tkt_t2")
        composeRule.onNodeWithTag("admin_delete_ticket_btn_t2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_delete_ok_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ticket_card_t2").assertDoesNotExist()

        // Remaining ticket t3 still supports view & edit
        composeRule.onNodeWithTag("support_notifs_lazy").performScrollToKey("adm_tkt_t3")
        composeRule.onNodeWithTag("admin_view_ticket_btn_t3").performClick()
        composeRule.onNodeWithTag("admin_edit_ticket_btn_t3").performClick()
        assertEquals("t3", viewedTicketId)
        assertEquals("t3", editedTicketId)

        // Delete notification n1 and n2 separately
        composeRule.onNodeWithTag("support_notifs_lazy").performScrollToKey("adm_notif_n1")
        composeRule.onNodeWithTag("admin_view_notif_btn_n1").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("admin_edit_notif_btn_n1").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("admin_delete_notif_btn_n1").assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ADMIN_NOTIFICATION_DELETE_CONFIRM_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_ok_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_row_n1").assertDoesNotExist()

        composeRule.onNodeWithTag("support_notifs_lazy").performScrollToKey("adm_notif_n2")
        composeRule.onNodeWithTag("admin_delete_notif_btn_n2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_delete_ok_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_row_n2").assertDoesNotExist()

        // Remaining notification n3 still supports view & edit
        composeRule.onNodeWithTag("support_notifs_lazy").performScrollToKey("adm_notif_n3")
        composeRule.onNodeWithTag("admin_view_notif_btn_n3").performClick()
        composeRule.onNodeWithTag("admin_edit_notif_btn_n3").performClick()
        assertEquals("n3", viewedNotifId)
        assertEquals("n3", editedNotifId)
    }

    @Test
    fun dashboardTable_deliveryHistory_andDialogs_supportDeleteAndEdit() {
        var deletedTicketId = ""
        var deletedNotifId = ""
        var savedSubject = ""
        var workspaceDeleteClicked = false
        var notifDetailEditClicked = false

        val ticket = SupportTicket(
            id = "t_tbl_1",
            ticketCode = "MOK-77",
            userName = "نیما",
            phone = "09128889900",
            subject = "موضوع اولیه",
            category = "TECH",
            status = "OPEN",
            priority = "NORMAL"
        )
        val notif = AppNotification(id = "n_hist_1", title = "اعلان تاریخچه", body = "متن کامل اعلان تاریخچه")
        val page = AdminTicketsPage(
            tickets = listOf(ticket),
            total = 1,
            page = 1,
            totalPages = 1,
            counts = TicketStatusCounts(all = 1, newCount = 1)
        )
        val logs = listOf(
            NotificationDeliveryLog(
                id = "log_1",
                notificationId = "n_hist_1",
                notificationTitle = "اعلان تاریخچه",
                audienceMode = "ALL",
                status = "SENT",
                dispatchedAt = "2026-12-15T10:00:00Z"
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                var showDialogMode by remember { mutableStateOf("NONE") }
                LazyColumn(modifier = Modifier.testTag("dash_list")) {
                    adminSupportAndNotifsSection(
                        tickets = listOf(ticket),
                        ticketMessages = emptyList(),
                        notifications = listOf(notif),
                        onReplyTicket = { _, _ -> },
                        onUpdateTicketStatus = { _, _ -> },
                        onSendNotification = { _, _, _, _ -> },
                        onUpdateNotification = { _, _, _, _, _, _, _, _, _, _, _ -> },
                        deliveryLogs = logs,
                        adminTicketsPage = page,
                        onDeleteTicket = { deletedTicketId = it.id },
                        onDeleteNotification = { deletedNotifId = it.id },
                        onEditTicket = { showDialogMode = "TICKET_EDIT" },
                        onViewNotificationDetails = { showDialogMode = "NOTIF_DETAIL" },
                        onOpenTicketWorkspace = { showDialogMode = "WORKSPACE" }
                    )
                }
                when (showDialogMode) {
                    "TICKET_EDIT" -> AdminTicketQuickDetailDialog(
                        ticket = ticket,
                        messages = emptyList(),
                        startInEditMode = true,
                        canEdit = true,
                        canDelete = true,
                        onDismiss = { showDialogMode = "NONE" },
                        onSaveEdit = { subj, _, _, _ -> savedSubject = subj },
                        onDelete = { deletedTicketId = ticket.id }
                    )
                    "NOTIF_DETAIL" -> AdminNotificationDetailDialog(
                        notification = notif,
                        canEdit = true,
                        canDelete = true,
                        onDismiss = { showDialogMode = "NONE" },
                        onEdit = { notifDetailEditClicked = true; showDialogMode = "NONE" },
                        onDelete = { deletedNotifId = notif.id; showDialogMode = "NONE" }
                    )
                    "WORKSPACE" -> AdminTicketWorkspaceDialog(
                        ticket = ticket,
                        detail = null,
                        fallbackMessages = emptyList(),
                        assignableAdmins = emptyList(),
                        isLoading = false,
                        isVoiceUploading = false,
                        authToken = "",
                        onDismiss = { showDialogMode = "NONE" },
                        onUpdateTicketMeta = { _, _, _, _ -> },
                        onReplyText = {},
                        onReplyVoice = { _, _, _ -> },
                        onAddInternalNote = {},
                        onDeleteTicket = { workspaceDeleteClicked = true }
                    )
                }
            }
        }

        // Spreadsheet table action buttons
        composeRule.onNodeWithTag("dash_list").performScrollToKey("admin_ticket_spreadsheet_table")
        composeRule.onNodeWithTag("admin_delete_ticket_btn_t_tbl_1").performScrollTo().performClick()
        assertEquals("t_tbl_1", deletedTicketId)

        // Edit dialog works
        composeRule.onNodeWithTag("admin_edit_ticket_btn_t_tbl_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ticket_edit_subject_input").performTextClearance()
        composeRule.onNodeWithTag("admin_ticket_edit_subject_input").performTextInput("موضوع ویرایش‌شده")
        composeRule.onNodeWithTag("admin_ticket_edit_save_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("موضوع ویرایش‌شده", savedSubject)
        composeRule.onNodeWithTag("admin_ticket_detail_close_btn").performClick()
        composeRule.waitForIdle()

        // Workspace dialog delete button
        composeRule.onNodeWithTag("admin_ticket_row_t_tbl_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ticket_workspace_delete_btn").performClick()
        assertTrue(workspaceDeleteClicked)
        composeRule.onNodeWithTag("admin_ticket_workspace_close_btn").performClick()
        composeRule.waitForIdle()

        // Notification history card detail + delete
        composeRule.onNodeWithTag("dash_list").performScrollToKey("adm_notif_card_n_hist_1")
        composeRule.onNodeWithTag("admin_view_notif_btn_n_hist_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_detail_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_detail_edit_btn").performClick()
        assertTrue(notifDetailEditClicked)

        composeRule.onNodeWithTag("admin_delete_notif_btn_n_hist_1").performClick()
        assertEquals("n_hist_1", deletedNotifId)
    }

    @Test
    fun repository_callsRealDeleteEndpoints_andNeverFakesLocalDeleteOnErrorOrUnauthorized() = runBlocking {
        val repo = BtmoCommunityRepository(null)
        val owner = ownerSession("valid-owner-tok")
        val pagesOnly = scopedAdminSession("pages_adm", listOf("PAGES"))
        val requestsOnly = scopedAdminSession("req_adm", listOf("REQUESTS"))
        val user = regularUserSession()

        setRepoFlow(
            repo,
            "localTickets",
            listOf(
                SupportTicket(id = "t_ok", subject = "حذف موفق", phone = "09120000001"),
                SupportTicket(id = "t_err", subject = "خطای سرور", phone = "09120000002")
            )
        )
        setRepoFlow(
            repo,
            "localTicketMessages",
            listOf(
                SupportTicketMessage(id = "m_1", ticketId = "t_ok", body = "پیام حساس محرمانه"),
                SupportTicketMessage(id = "m_2", ticketId = "t_err", body = "پیام محفوظ")
            )
        )
        setRepoFlow(
            repo,
            "localNotifications",
            listOf(
                AppNotification(id = "n_ok", title = "اعلان موفق", body = "متن حساس"),
                AppNotification(id = "n_err", title = "اعلان خطا", body = "متن خطا")
            )
        )

        var serverStatus = 200
        var lastMethod = ""
        var lastPath = ""
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { ex ->
            lastMethod = ex.requestMethod
            lastPath = ex.requestURI.path
            val body = when (serverStatus) {
                200 -> """{"deleted":true,"message":"حذف با موفقیت انجام شد."}"""
                403 -> """{"error":"FORBIDDEN","message":"شما مجوز حذف این مورد را ندارید."}"""
                else -> """{"error":"SERVER_ERROR","message":"خطای داخلی سرور رخ داد."}"""
            }
            val bytes = body.toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            ex.sendResponseHeaders(serverStatus, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()
        val baseUrl = "http://127.0.0.1:${server.address.port}"

        try {
            // Client-side RBAC guard blocks wrong permission / regular user before mutating
            assertTrue(repo.deleteSupportTicket(pagesOnly, "t_ok", baseUrl).isFailure)
            assertTrue(repo.deleteSupportTicket(user, "t_ok", baseUrl).isFailure)
            assertTrue(repo.deleteNotification(requestsOnly, "n_ok", baseUrl).isFailure)
            assertTrue(repo.deleteNotification(user, "n_ok", baseUrl).isFailure)
            assertEquals(2, repo.observeTickets(owner).first().size)
            assertEquals(2, repo.observeNotifications(owner).first().size)

            // 403 error never removes local ticket
            serverStatus = 403
            val tFail403 = repo.deleteSupportTicket(owner, "t_err", baseUrl)
            assertTrue(tFail403.isFailure)
            assertTrue(repo.observeTickets(owner).first().any { it.id == "t_err" })
            assertTrue(repo.observeTicketMessages(owner).first().any { it.id == "m_2" })

            // 500 error never removes local notification
            serverStatus = 500
            val nFail500 = repo.deleteNotification(owner, "n_err", baseUrl)
            assertTrue(nFail500.isFailure)
            assertTrue(repo.observeNotifications(owner).first().any { it.id == "n_err" })

            // 200 OK deletes ticket & its messages
            serverStatus = 200
            val tOk = repo.deleteSupportTicket(owner, "t_ok", baseUrl)
            assertTrue(tOk.isSuccess)
            assertEquals("DELETE", lastMethod)
            assertEquals("/api/admin/tickets/t_ok", lastPath)
            assertFalse(repo.observeTickets(owner).first().any { it.id == "t_ok" })
            assertFalse(repo.observeTicketMessages(owner).first().any { it.ticketId == "t_ok" })

            // 200 OK deletes notification
            val nOk = repo.deleteNotification(owner, "n_ok", baseUrl)
            assertTrue(nOk.isSuccess)
            assertEquals("DELETE", lastMethod)
            assertEquals("/api/admin/notifications/n_ok", lastPath)
            assertFalse(repo.observeNotifications(owner).first().any { it.id == "n_ok" })

            // Local audit log recorded actions without leaking phone or message body
            val audits = repo.observeAuditLogs(owner).first()
            val tAudit = audits.firstOrNull { it.actionType == "DELETE_SUPPORT_TICKET" && it.targetId == "t_ok" }
            val nAudit = audits.firstOrNull { it.actionType == "DELETE_NOTIFICATION" && it.targetId == "n_ok" }
            assertTrue(tAudit != null)
            assertTrue(nAudit != null)
            assertFalse((tAudit?.summary ?: "").contains("09120000001"))
            assertFalse((tAudit?.summary ?: "").contains("محرمانه"))
            assertFalse((nAudit?.summary ?: "").contains("متن حساس"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun actionBar_rendersResponsivelyAcrossMobileAndDesktopWidthsWithMinimumTouchTargets() {
        val widths = listOf(320, 360, 411, 600, 840)
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                Column {
                    widths.forEach { w ->
                        Box(modifier = Modifier.width(w.dp)) {
                            AdminEntityActionBar(
                                viewTag = "view_$w",
                                editTag = "edit_$w",
                                deleteTag = "del_$w",
                                deleteLabel = "حذف تیکت",
                                canEdit = true,
                                canDelete = true,
                                onView = {},
                                onEdit = {},
                                onDelete = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        widths.forEach { w ->
            composeRule.onNodeWithTag("view_$w").assertHeightIsAtLeast(48.dp)
            composeRule.onNodeWithTag("edit_$w").assertHeightIsAtLeast(48.dp)
            composeRule.onNodeWithTag("del_$w").assertHeightIsAtLeast(48.dp)
        }
    }
}
