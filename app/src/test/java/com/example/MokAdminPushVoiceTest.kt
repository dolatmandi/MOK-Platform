package com.example

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AppNotification
import com.example.data.model.AuthAudience
import com.example.data.model.BackendAdminAccount
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.UserRole
import com.example.data.mapper.PortalJsonMappers
import com.example.notifications.MokPushNotificationManager
import com.example.ui.components.BetmoTopBar
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.SupportTicketsScreen
import com.example.ui.screens.adminSecurityAndUsersSection
import com.example.ui.screens.adminSupportAndNotifsSection
import com.example.ui.theme.BetmoTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MokAdminPushVoiceTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun adminSecurityTab_showsFullProfileAndRemovalButtonOnlyForNonOwners() {
        val ownerSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "owner_1",
            username = "owner",
            displayName = "مالک سیستم",
            role = UserRole.OWNER,
            permissions = listOf("ALL")
        )
        val ownerAccount = BackendAdminAccount(
            username = "owner",
            role = "Owner",
            permissions = listOf("ALL"),
            mustChangePassword = false,
            firstName = "مدیر",
            lastName = "اصلی",
            phone = "09180000001"
        )
        val staffAdmin = BackendAdminAccount(
            username = "ali_mgr",
            role = "Org Manager",
            permissions = listOf("PAGES", "EVENTS"),
            mustChangePassword = false,
            firstName = "علی",
            lastName = "کرمی",
            phone = "09181112233",
            nationalCode = "3250112233",
            membershipCategory = "نوازنده",
            userLevel = "مدیر تشکل",
            managedOrganizationId = "org_1",
            membershipStatus = "ACTIVE"
        )
        var requestedRemoveUsername = ""

        composeRule.setContent {
            BetmoTheme {
                LazyColumn {
                    adminSecurityAndUsersSection(
                        portalSession = ownerSession,
                        adminSession = AdminSecuritySession(authenticated = true, username = "owner"),
                        backendAdmins = listOf(ownerAccount, staffAdmin),
                        organizations = listOf(OrganizationItem(id = "org_1", name = "انجمن موسیقی", shortTitle = "انجمن")),
                        onLogoutAllSessions = {},
                        onSignOutAdmin = {},
                        onRefreshAdmins = {},
                        onOpenAddAdminDialog = {},
                        onRemoveBackendAdmin = { requestedRemoveUsername = it.username },
                        onUpdateBackendAdminRole = { _, _, _, _, _ -> }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("edit_own_admin_profile_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("remove_admin_btn_ali_mgr").assertIsDisplayed()
        composeRule.onNodeWithTag("remove_admin_btn_owner").assertDoesNotExist()
        composeRule.onNodeWithTag("remove_admin_btn_ali_mgr").performClick()
        assertEquals("ali_mgr", requestedRemoveUsername)
    }

    @Test
    fun topBarNotificationBell_showsRedBadgeAndCapsAt99Plus() {
        composeRule.setContent {
            BetmoTheme {
                BetmoTopBar(
                    title = "MOK",
                    onOpenDrawer = {},
                    onOpenElevator = {},
                    onOpenSearch = {},
                    unreadNotificationsCount = 128,
                    onOpenNotifications = {}
                )
            }
        }

        composeRule.onNodeWithTag("top_bar_notifications").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_notifications_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("99+", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun notificationCenter_rendersCategoriesMarkAllReadAndPagination() {
        val session = PortalAuthSession(
            authenticated = true,
            userId = "user_99",
            displayName = "کاربر نمونه",
            role = UserRole.USER
        )
        val notifs = (1..16).map { idx ->
            AppNotification(
                id = "n_$idx",
                title = "اطلاعیه شماره $idx",
                body = "متن اطلاعیه مهم شماره $idx",
                category = if (idx == 1) "MANAGEMENT" else "NEWS",
                routeKey = "PROGRAMS",
                isRead = idx > 2,
                createdAtText = "2026-12-13T10:00:00Z"
            )
        }
        var markedAll = false

        composeRule.setContent {
            BetmoTheme {
                NotificationsScreen(
                    portalSession = session,
                    notifications = notifs,
                    onMarkRead = {},
                    onOpenRoute = {},
                    onMarkAllRead = { markedAll = true },
                    hasMore = true,
                    onLoadMore = {}
                )
            }
        }

        composeRule.onNodeWithTag("mark_all_notifications_read_btn").assertIsDisplayed().performClick()
        assertTrue(markedAll)
        composeRule.onNodeWithTag("notification_card_n_1").assertIsDisplayed()
        assertEquals("پیام مهم مدیریتی", MokPushNotificationManager.notificationCategoryPersian("MANAGEMENT"))
        assertEquals("فراخوان", MokPushNotificationManager.notificationCategoryPersian("CALL"))
    }

    @Test
    fun supportTickets_rendersTextAndVoiceMessagesAndRecordersInUserAndAdminViews() {
        val userSession = PortalAuthSession(
            authenticated = true,
            userId = "u_1",
            displayName = "سارا محمدی",
            role = UserRole.USER
        )
        val ticket = SupportTicket(
            id = "tkt_1",
            userId = "u_1",
            userName = "سارا محمدی",
            phone = "09180001122",
            subject = "پیگیری ثبت‌نام",
            category = "ORG",
            priority = "HIGH",
            status = "OPEN"
        )
        val textMsg = SupportTicketMessage(
            id = "m_1",
            ticketId = "tkt_1",
            senderName = "سارا محمدی",
            isAdmin = false,
            body = "سلام، لطفاً وضعیت عضویت من را بررسی کنید.",
            messageType = "TEXT"
        )
        val voiceMsg = SupportTicketMessage(
            id = "m_2",
            ticketId = "tkt_1",
            senderName = "پشتیبانی MOK",
            isAdmin = true,
            body = "پیام صوتی",
            messageType = "VOICE",
            audioUrl = "https://example.com/voice_reply.m4a",
            durationSec = 14
        )

        composeRule.setContent {
            BetmoTheme {
                SupportTicketsScreen(
                    portalSession = userSession,
                    tickets = listOf(ticket),
                    ticketMessages = listOf(textMsg, voiceMsg),
                    onRequireAuth = {},
                    onCreateTicket = { _, _, _, _ -> },
                    onReplyTicket = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("ticket_msg_m_1").assertIsDisplayed()
        composeRule.onNodeWithTag("ticket_voice_player_m_2").assertIsDisplayed()
        composeRule.onNodeWithTag("user_ticket_voice_recorder").assertIsDisplayed()
    }

    @Test
    fun adminSupportAndNotifsSection_rendersSixCategoriesAndVoiceReplyControls() {
        val ticket = SupportTicket(
            id = "tkt_adm",
            userId = "u_2",
            userName = "امیر حسینی",
            phone = "09181234567",
            subject = "سؤال درباره جشنواره",
            category = "GENERAL",
            priority = "NORMAL",
            status = "OPEN"
        )
        val voiceMsg = SupportTicketMessage(
            id = "m_voice",
            ticketId = "tkt_adm",
            senderName = "امیر حسینی",
            isAdmin = false,
            body = "پیام صوتی",
            messageType = "VOICE",
            audioUrl = "https://example.com/user_voice.m4a",
            durationSec = 9
        )

        composeRule.setContent {
            BetmoTheme {
                LazyColumn {
                    adminSupportAndNotifsSection(
                        tickets = listOf(ticket),
                        ticketMessages = listOf(voiceMsg),
                        notifications = emptyList(),
                        organizations = listOf(OrganizationItem(id = "org_k", name = "انجمن کرمانشاه", shortTitle = "کرمانشاه")),
                        onReplyTicket = { _, _ -> },
                        onUpdateTicketStatus = { _, _ -> },
                        onSendNotification = { _, _, _, _ -> }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("admin_notification_composer_card").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_cat_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_cat_NEWS").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_cat_ANNOUNCEMENT").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_cat_EVENT").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_cat_PROGRAM").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_cat_CALL").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_cat_MANAGEMENT").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notif_cat_NEWS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_audience_dropdown").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_audience_ORG").assertIsDisplayed()
    }

    @Test
    fun portalJsonMappers_decodesEmbeddedVoiceTicketPayloadAndAdminFullName() {
        val raw = JSONArray().put(
            JSONObject().apply {
                put("id", "m_encoded")
                put("ticket_id", "tkt_1")
                put("sender_name", "کاربر")
                put("is_admin", false)
                put(
                    "body",
                    "[[MOK_VOICE:{\"messageType\":\"VOICE\",\"audioUrl\":\"https://cdn.example.com/v1.m4a\",\"audioFileName\":\"v1.m4a\",\"audioMime\":\"audio/mp4\",\"audioSizeBytes\":4096,\"durationSec\":12,\"caption\":\"توضیح صوتی\"}]]"
                )
            }
        )
        val parsed = PortalJsonMappers.mapTicketMessages(raw)
        assertEquals(1, parsed.size)
        assertTrue(parsed[0].isVoiceMessage)
        assertEquals("https://cdn.example.com/v1.m4a", parsed[0].audioUrl)
        assertEquals(12, parsed[0].durationSec)
        assertEquals("توضیح صوتی", parsed[0].body)

        val admin = BackendAdminAccount(
            username = "test_admin",
            role = "Admin",
            permissions = listOf("ALL"),
            mustChangePassword = false,
            firstName = "مریم",
            lastName = "نوری"
        )
        assertEquals("مریم نوری", admin.fullName)
        assertFalse(admin.isRevoked)
    }
}
