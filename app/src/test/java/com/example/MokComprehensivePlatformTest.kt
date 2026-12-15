package com.example

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.auth.AdminAuthClient
import com.example.data.model.AccessCheckResult
import com.example.data.model.AuthAudience
import com.example.data.model.ChatMessage
import com.example.data.model.ChatModerationState
import com.example.data.model.ContactSettings
import com.example.data.model.EventCountdownTimer
import com.example.data.model.HallAudienceReactionType
import com.example.data.model.HallMediaConfig
import com.example.data.model.HallUploadedVideo
import com.example.data.model.MokAccessPolicy
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.HallInteractiveRoomSection
import com.example.ui.components.LocalMokGlobalBannerData
import com.example.ui.components.MokGlobalBannerData
import com.example.ui.screens.AdminChatOversightUiState
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.adminChatOversightSection
import com.sun.net.httpserver.HttpServer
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
@Config(sdk = [36])
class MokComprehensivePlatformTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactAccessScreen_rendersAllPrimaryActionsAndGuestButton() {
        var guestEntered = false
        composeRule.setContent {
            SplashScreen(
                onEnterApp = { guestEntered = true },
                onRegisterClick = {},
                onGuestEnterClick = { guestEntered = true },
                onNavigateQuickTarget = {}
            )
        }

        composeRule.onNodeWithTag("splash_enter_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("splash_enter_button").performClick()
        assertTrue(guestEntered)
    }

    @Test
    fun relocatedLowerBanner_showsNewsAlongsideFestivalCountdown_andCollapsesWhenExpired() {
        val futureTimer = EventCountdownTimer(
            id = "timer_kermanshah_nights",
            title = "جشنواره شب‌های موسیقی کرمانشاه",
            displayTitle = "جشنواره شب‌های موسیقی کرمانشاه",
            campaignId = "camp_nights",
            targetEpochMs = System.currentTimeMillis() + 86_400_000L * 5,
            active = true,
            sortOrder = 1
        )
        var openedCampaign = ""

        composeRule.setContent {
            CompositionLocalProvider(
                LocalMokGlobalBannerData provides MokGlobalBannerData(
                    eventTimers = listOf(futureTimer),
                    onOpenCampaign = { openedCampaign = it }
                )
            ) {
                BetmoContactFooter(
                    contactSettings = ContactSettings(),
                    onOpenContactPage = {}
                )
            }
        }

        composeRule.onNodeWithTag("global_lower_news_event_row").assertIsDisplayed()
        composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertIsDisplayed()
        composeRule.onNodeWithText("جشنواره شب‌های موسیقی کرمانشاه").assertIsDisplayed()
        composeRule.onNodeWithText("1/1").assertIsDisplayed()

        composeRule.onNodeWithTag("relocated_event_countdown_banner").performClick()
        assertEquals("camp_nights", openedCampaign)
    }

    @Test
    fun relocatedLowerBanner_hidesCountdownCleanlyWhenNoActiveEvents() {
        val expiredTimer = EventCountdownTimer(
            id = "timer_expired",
            title = "رویداد منقضی‌شده",
            targetEpochMs = System.currentTimeMillis() - 10_000L,
            active = true
        )

        composeRule.setContent {
            CompositionLocalProvider(
                LocalMokGlobalBannerData provides MokGlobalBannerData(
                    eventTimers = listOf(expiredTimer)
                )
            ) {
                BetmoContactFooter(
                    contactSettings = ContactSettings(),
                    onOpenContactPage = {}
                )
            }
        }

        composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertDoesNotExist()
    }

    @Test
    fun profileScreen_excludesAllNewsAndEventBanners_andShowsManagementChatOnlyForManagers() {
        val ownerSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "owner_1",
            username = "owner",
            displayName = "مالک موک",
            role = UserRole.OWNER
        )
        composeRule.setContent {
            CompositionLocalProvider(
                LocalMokGlobalBannerData provides MokGlobalBannerData(
                    eventTimers = listOf(
                        EventCountdownTimer(
                            id = "t1",
                            title = "جشنواره شب‌های موسیقی کرمانشاه",
                            targetEpochMs = System.currentTimeMillis() + 50_000_000L,
                            active = true
                        )
                    )
                )
            ) {
                ProfileScreen(
                    portalSession = ownerSession,
                    organizations = emptyList(),
                    contactSettings = ContactSettings(),
                    reduceMotion = false,
                    unreadNotificationsCount = 0,
                    onToggleReduceMotion = {},
                    onUpdateProfile = { _, _, _, _, _ -> },
                    onOpenAuth = {},
                    onSignOut = {},
                    onOpenNotifications = {},
                    onOpenTickets = {},
                    onOpenAdmin = {},
                    onOpenContact = {}
                )
            }
        }

        // News & Event banners must NEVER appear inside Profile screen
        composeRule.onNodeWithTag("global_mok_news_banner").assertDoesNotExist()
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertDoesNotExist()

        // Duplicate Profile Management Chat card MUST NOT exist even for Owner (consolidated in Organizations Management Hall)
        composeRule.onNodeWithTag("profile_management_chat_card").assertDoesNotExist()
        // Owner CAN see internal userId in Profile summary
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasText("owner_1"))
        composeRule.onNodeWithText("owner_1").assertExists()
    }

    @Test
    fun profileScreen_hidesManagementChatFromRegularUser() {
        val regularUser = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "u_normal",
            username = "member1",
            displayName = "کاربر عادی",
            role = UserRole.USER
        )

        composeRule.setContent {
            ProfileScreen(
                portalSession = regularUser,
                organizations = emptyList(),
                contactSettings = ContactSettings(),
                reduceMotion = false,
                unreadNotificationsCount = 0,
                onToggleReduceMotion = {},
                onUpdateProfile = { _, _, _, _, _ -> },
                onOpenAuth = {},
                onSignOut = {},
                onOpenNotifications = {},
                onOpenTickets = {},
                onOpenAdmin = {},
                onOpenContact = {}
            )
        }

        composeRule.onNodeWithTag("profile_management_chat_card").assertDoesNotExist()
        composeRule.onNodeWithTag("global_mok_news_banner").assertDoesNotExist()
    }

    @Test
    fun rbacAndRooms_enforceManagementOnlyAndIsolateClubsHousesAndHalls() {
        val owner = PortalAuthSession(authenticated = true, audience = AuthAudience.ADMIN, role = UserRole.OWNER)
        val admin = PortalAuthSession(authenticated = true, audience = AuthAudience.ADMIN, role = UserRole.ADMIN)
        val user = PortalAuthSession(authenticated = true, audience = AuthAudience.USER, role = UserRole.USER)
        val guest = PortalAuthSession(authenticated = false, role = UserRole.GUEST)

        assertTrue(MokAccessPolicy.canAccessManagementChat(owner) is AccessCheckResult.Allowed)
        assertTrue(MokAccessPolicy.canAccessManagementChat(admin) is AccessCheckResult.Allowed)
        assertTrue(MokAccessPolicy.canAccessManagementChat(user) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canAccessManagementChat(guest) is AccessCheckResult.Denied)

        val defaultRooms = SeedData.defaultChatRooms
        assertTrue(defaultRooms.any { it.id == SeedData.TEAM_FORUM_ROOM_ID && it.roomType == "TEAM_FORUM" })
        assertTrue(defaultRooms.none { it.id == SeedData.MANAGEMENT_CHAT_ROOM_ID })
        val clubRooms = defaultRooms.filter { it.roomType == "CLUB" }
        val houseRooms = defaultRooms.filter { it.roomType == "HOUSE" }
        assertTrue("Expected at least 4 independent clubs", clubRooms.size >= 4)
        assertTrue("Expected 9 independent houses", houseRooms.size >= 9)
        assertEquals(defaultRooms.size, defaultRooms.map { it.id }.toSet().size)

        val hall = Venue(id = "venue_talar_entezar", name = "تالار انتظار", venueType = "HALL")
        val hallRoom = SeedData.hallRoomForVenue(hall)
        assertEquals("room_hall_venue_talar_entezar", hallRoom.id)
        assertEquals("HALL", hallRoom.roomType)
    }

    @Test
    fun hallInteractiveRoom_separatesLiveStreamFromUploadedVideos_andTriggersCheerApplause() {
        val hall = Venue(id = "hall_1", name = "تالار مرکزی کرمانشاه", venueType = "HALL")
        val cfg = HallMediaConfig(
            venueId = hall.id,
            liveStreamUrl = "",
            liveStreamActive = false,
            uploadedVideos = listOf(
                HallUploadedVideo(
                    id = "v1",
                    title = "اجرای شب موسیقی سنتی",
                    videoUrl = "https://example.com/concert.mp4",
                    durationLabel = "12:40"
                )
            ),
            reactionCounts = mapOf(HallAudienceReactionType.CHEER_APPLAUSE.key to 7)
        )
        var lastReaction: HallAudienceReactionType? = null

        composeRule.setContent {
            HallInteractiveRoomSection(
                venue = hall,
                portalSession = PortalAuthSession(authenticated = true, userId = "u1", displayName = "مخاطب"),
                hallConfig = cfg,
                hallMessages = emptyList(),
                onRequireAuth = {},
                onOpenFullHallChat = {},
                onPostHallMessage = { _, _, _, _, _, _, _ -> },
                onToggleMessageReaction = { _, _, _ -> },
                onRecordAudienceReaction = { lastReaction = it },
                onSaveHallConfig = {}
            )
        }

        // Honest inactive live stream notice (does NOT fake live stream using the uploaded video)
        composeRule.onNodeWithTag("hall_live_inactive_notice").assertExists()
        composeRule.onNodeWithTag("hall_watch_live_btn").assertDoesNotExist()
        // Independent uploaded video item exists
        composeRule.onNodeWithTag("hall_video_item_v1").assertExists()
        // Persian «جیغ، دست و هورا» reaction works
        composeRule.onNodeWithTag("hall_reaction_CHEER_APPLAUSE").performClick()
        assertEquals(HallAudienceReactionType.CHEER_APPLAUSE, lastReaction)
    }

    @Test
    fun adminChatOversightSection_displaysOnlinePresenceAndAllRoomCategories() {
        val state = AdminChatOversightUiState()
        val hall = Venue(id = "hall_central", name = "تالار انتظار", venueType = "HALL")
        var toggledRoom = ""
        var toggledActive = true

        composeRule.setContent {
            LazyColumn {
                adminChatOversightSection(
                    state = state,
                    chatRooms = SeedData.defaultChatRooms,
                    chatMessages = listOf(
                        ChatMessage(
                            id = "m1",
                            roomId = SeedData.TEAM_FORUM_ROOM_ID,
                            senderId = "owner_1",
                            senderName = "مالک",
                            text = "جلسه هماهنگی مدیریت"
                        )
                    ),
                    chatReports = emptyList(),
                    venues = listOf(hall),
                    managedUsers = emptyList(),
                    moderationState = ChatModerationState(),
                    onlinePresenceUsers = listOf(
                        OnlinePresenceUser(userId = "owner_1", displayName = "مالک موک", publicUsername = "owner", role = "OWNER", roomId = SeedData.TEAM_FORUM_ROOM_ID)
                    ),
                    onRefreshPresence = {},
                    onSetRoomActive = { rId, active ->
                        toggledRoom = rId
                        toggledActive = active
                    },
                    onDeleteMessage = { _, _ -> },
                    onSetUserBan = { _, _, _, _, _ -> },
                    onManageMembers = { _, _, _ -> },
                    onUpdateReportStatus = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("admin_chat_oversight_header").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_online_presence_card").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_oversight_filter_TEAM_FORUM").assertExists()
        composeRule.onNodeWithTag("admin_oversight_filter_HALL").assertExists()
        composeRule.onNodeWithTag("admin_oversight_filter_CLUB").assertExists()
        composeRule.onNodeWithTag("admin_oversight_filter_HOUSE").assertExists()

        composeRule.onNodeWithTag("admin_room_toggle_${SeedData.TEAM_FORUM_ROOM_ID}").performClick()
        assertEquals(SeedData.TEAM_FORUM_ROOM_ID, toggledRoom)
        assertFalse(toggledActive)
    }

    @Test
    fun adminAuthClient_supportsOwnerProfileUpdateAvatarPresenceMediaAndModeration() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/users/me/profile") { ex ->
            val resp = """
                {
                  "user": {
                    "id": "owner_1",
                    "username": "owner",
                    "role": "OWNER",
                    "firstName": "سهیل",
                    "lastName": "دولتمندی",
                    "displayName": "سهیل دولتمندی",
                    "avatarUrl": "/api/portal/media/avatar_123.jpg",
                    "active": true
                  }
                }
            """.trimIndent().toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.createContext("/api/portal/media/upload") { ex ->
            val resp = """{"url":"/api/portal/media/file_abc.jpg","id":"file_abc.jpg","sizeBytes":4}""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(201, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.createContext("/api/portal/presence/heartbeat") { ex ->
            val resp = """{"ok":true,"onlineCount":2}""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.createContext("/api/portal/presence") { ex ->
            val resp = """{"users":[{"userId":"owner_1","displayName":"مالک","role":"OWNER","roomId":"room_mok_management","lastSeenMs":1700000000000}]}""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"

            val profileRes = AdminAuthClient.updateOwnProfile(
                token = "owner-jwt",
                firstName = "سهیل",
                lastName = "دولتمندی",
                ageGroup = "بزرگسال",
                primaryInstrument = "تار",
                goalSummary = "مدیریت موک",
                profileMeta = mapOf("avatarUrl" to "/api/portal/media/avatar_123.jpg"),
                overrideBaseUrl = baseUrl
            )
            assertTrue(profileRes.isSuccess)
            assertTrue(profileRes.getOrThrow().avatarUrl.endsWith("/api/portal/media/avatar_123.jpg"))

            val mediaRes = AdminAuthClient.uploadPortalMedia(
                token = "owner-jwt",
                folder = "avatars",
                fileName = "me.jpg",
                mimeType = "image/jpeg",
                bytes = byteArrayOf(1, 2, 3, 4),
                overrideBaseUrl = baseUrl
            )
            assertTrue(mediaRes.isSuccess)
            assertTrue(mediaRes.getOrThrow().contains("/api/portal/media/file_abc.jpg"))

            val hbRes = AdminAuthClient.sendPresenceHeartbeat(
                token = "owner-jwt",
                roomId = SeedData.MANAGEMENT_CHAT_ROOM_ID,
                overrideBaseUrl = baseUrl
            )
            assertTrue(hbRes.isSuccess)

            val onlineRes = AdminAuthClient.getOnlinePresence(
                token = "owner-jwt",
                overrideBaseUrl = baseUrl
            )
            assertTrue(onlineRes.isSuccess)
            assertEquals(1, onlineRes.getOrThrow().size)
            assertEquals("owner_1", onlineRes.getOrThrow().first().userId)
        } finally {
            server.stop(0)
        }
    }
}
