package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessCheckResult
import com.example.data.model.AuthAudience
import com.example.data.model.ChatMessage
import com.example.data.model.ChatModerationState
import com.example.data.model.MokAccessPolicy
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.TeamForumAccessStatus
import com.example.data.model.TeamForumMemberRecord
import com.example.data.model.TeamForumMemberStatus
import com.example.data.model.TeamForumUserLookupResult
import com.example.data.model.UserRole
import com.example.data.repository.BtmoCommunityRepository
import com.example.ui.components.ManagementForumEntryCard
import com.example.ui.screens.BtmoChatHubScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.OrganizationCategoryHubScreen
import com.example.ui.screens.adminChatOversightSection
import com.example.ui.screens.rememberAdminChatOversightUiState
import com.example.ui.theme.BetmoTheme
import com.sun.net.httpserver.HttpServer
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
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class TeamForumPublicCardAndAccessTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun publicCard_visibleToGuestWithExactCopyBlueShieldAndDisabledEntry_inCommunityScreen() {
        var opened = false
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CommunityScreen(
                    categories = emptyList(),
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenGroup = {},
                    onOpenContact = {},
                    organizations = SeedData.defaultOrganizations,
                    isAuthenticated = false,
                    canAccessTeamForum = false,
                    teamForumAccessStatus = TeamForumAccessStatus.NONE,
                    onOpenTeamForum = { opened = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("community_list").performScrollToNode(hasTestTag("organizations_team_forum_card"))
        composeRule.onNodeWithTag("organizations_team_forum_card").assertIsDisplayed()
        composeRule.onNodeWithText("تالار هم‌اندیشی و مدیریت MOK").assertIsDisplayed()
        composeRule.onNodeWithText("فضای اختصاصی تعامل، هم‌اندیشی و هماهنگی مالک و اعضای مجاز مدیریت MOK").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("آیکون سپر آبی تالار هم‌اندیشی و مدیریت MOK").assertIsDisplayed()
        composeRule.onNodeWithText("مخصوص اعضای مجاز مدیریت MOK").assertIsDisplayed()
        composeRule.onNodeWithText("ورود فعلاً غیرفعال است").assertIsDisplayed()
        composeRule.onNodeWithTag("open_team_forum_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("organizations_team_forum_card").performClick()
        assertFalse(opened)
    }

    @Test
    fun publicCard_visibleToGuestInOrgTracksHubAndDisabled() {
        var opened = false
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                OrganizationCategoryHubScreen(
                    organizations = SeedData.defaultOrganizations,
                    memberships = emptyList(),
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenStudentSector = {},
                    onOpenUniversitySector = {},
                    onOpenCivicSector = {},
                    onOpenMusiciansSector = {},
                    onOpenContact = {},
                    canAccessTeamForum = false,
                    teamForumAccessStatus = TeamForumAccessStatus.NONE,
                    onOpenTeamForum = { opened = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("org_hub_team_forum_card"))
        composeRule.onNodeWithTag("org_hub_team_forum_card").assertIsDisplayed()
        composeRule.onNodeWithTag("org_hub_open_team_forum_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("org_hub_team_forum_card").performClick()
        assertFalse(opened)
    }

    @Test
    fun publicCard_updatesReactivelyWithoutRelogin_acrossNoneGrantedDisabledRevoked() {
        var canAccess by mutableStateOf(false)
        var status by mutableStateOf(TeamForumAccessStatus.NONE)
        var openCount = 0

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                ManagementForumEntryCard(
                    canAccessTeamForum = canAccess,
                    accessStatus = status,
                    onOpenTeamForum = { openCount++ }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_team_forum_btn").assertIsNotEnabled()

        // Granted dynamically (e.g., via WS or foreground refresh)
        composeRule.runOnIdle {
            canAccess = true
            status = TeamForumAccessStatus.GRANTED
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("دسترسی مجاز").assertIsDisplayed()
        composeRule.onNodeWithText("ورود به تالار").assertIsDisplayed()
        composeRule.onNodeWithTag("open_team_forum_btn").assertIsEnabled().performClick()
        assertEquals(1, openCount)

        // Temporarily disabled -> card remains visible, button disabled, note displayed
        composeRule.runOnIdle {
            canAccess = false
            status = TeamForumAccessStatus.DISABLED
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("organizations_team_forum_card").assertIsDisplayed()
        composeRule.onNodeWithText("دسترسی موقتاً غیرفعال شده است").assertIsDisplayed()
        composeRule.onNodeWithTag("open_team_forum_btn").assertIsNotEnabled()

        // Revoked -> card remains visible, button disabled, click ignored
        composeRule.runOnIdle {
            canAccess = false
            status = TeamForumAccessStatus.REVOKED
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("organizations_team_forum_card").assertIsDisplayed()
        composeRule.onNodeWithText("مخصوص اعضای مجاز مدیریت MOK").assertIsDisplayed()
        composeRule.onNodeWithTag("open_team_forum_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("organizations_team_forum_card").performClick()
        assertEquals(1, openCount)
    }

    @Test
    fun chatHub_deepLinkGuardsUnauthorizedEvenBeforeChatRules_refreshes_andReactsToGrantAndRevoke() {
        val user = PortalAuthSession(
            authenticated = true,
            userId = "usr_member_5",
            displayName = "رضا محمدی",
            role = UserRole.USER,
            chatRulesAccepted = false
        )
        var status by mutableStateOf<TeamForumAccessStatus?>(TeamForumAccessStatus.NONE)
        var authIds by mutableStateOf(emptySet<String>())
        var refreshCount = 0

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BtmoChatHubScreen(
                    portalSession = user,
                    chatRooms = SeedData.defaultChatRooms,
                    chatMessages = listOf(
                        ChatMessage(
                            id = "m_secret",
                            roomId = SeedData.TEAM_FORUM_ROOM_ID,
                            senderId = "admin:admin",
                            senderName = "مالک",
                            text = "محتوای داخلی تالار"
                        )
                    ),
                    blockedUsers = emptyList(),
                    organizations = emptyList(),
                    groupProductions = emptyList(),
                    initialRoomId = SeedData.TEAM_FORUM_ROOM_ID,
                    onOpenAuth = {},
                    onAcceptChatRules = {},
                    onCreateRoom = { _, _, _ -> },
                    onPostMessage = { _, _, _, _ -> },
                    onReportViolation = { _, _, _, _, _ -> },
                    onBlockUser = { _, _ -> },
                    onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> },
                    teamForumAuthorizedUserIds = authIds,
                    teamForumAccessStatus = status,
                    onRefreshTeamForumAccess = { refreshCount++ }
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(refreshCount >= 1)
        composeRule.onNodeWithTag("management_hall_access_denied_card").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("chat_messages_list").fetchSemanticsNodes().size)

        // Grant via live update -> unlocks focused management hall automatically
        composeRule.runOnIdle {
            status = TeamForumAccessStatus.GRANTED
            authIds = setOf("usr_member_5")
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("management_hall_access_denied_card").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("chat_active_room_title").assertIsDisplayed()

        // Revoke via live update -> immediately returns to denied screen with revoked notice
        composeRule.runOnIdle {
            status = TeamForumAccessStatus.REVOKED
            authIds = emptySet()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("management_hall_access_denied_card").assertIsDisplayed()
        composeRule.onNodeWithText("دسترسی شما به تالار لغو شده است").assertIsDisplayed()
    }

    @Test
    fun accessPolicy_serverDisabledRevokedOverridesImplicitRole_exceptPrimaryOwner() {
        val admin = PortalAuthSession(authenticated = true, audience = AuthAudience.ADMIN, userId = "admin:editor", role = UserRole.ADMIN, isPrimaryOwner = false)
        val orgMgr = PortalAuthSession(authenticated = true, userId = "usr_org_1", role = UserRole.ORG_MANAGER, isPrimaryOwner = false)
        val primaryOwner = PortalAuthSession(authenticated = true, audience = AuthAudience.ADMIN, userId = "admin:admin", username = "admin", role = UserRole.OWNER, isPrimaryOwner = true)
        val spoofedUserOwner = PortalAuthSession(authenticated = true, audience = AuthAudience.USER, userId = "admin:admin", role = UserRole.OWNER, isPrimaryOwner = true)

        assertTrue(MokAccessPolicy.canAccessTeamForum(admin, emptySet(), TeamForumAccessStatus.DISABLED) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canAccessTeamForum(admin, emptySet(), TeamForumAccessStatus.REVOKED) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canAccessTeamForum(orgMgr, emptySet(), TeamForumAccessStatus.REVOKED) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canAccessTeamForum(primaryOwner, emptySet(), TeamForumAccessStatus.REVOKED) is AccessCheckResult.Allowed)
        assertFalse(spoofedUserOwner.canManageTeamForum)
        assertTrue(MokAccessPolicy.canAccessTeamForum(spoofedUserOwner, emptySet(), TeamForumAccessStatus.REVOKED) is AccessCheckResult.Denied)
    }

    @Test
    fun adminOversight_hiddenWithoutPermission_andSupportsLookupVerifyAndLifecycleActionsWhenAuthorized() {
        var canManage by mutableStateOf(false)
        var lookupResults by mutableStateOf<List<TeamForumUserLookupResult>>(emptyList())
        val actions = mutableListOf<Pair<String, String>>()
        val members = listOf(
            TeamForumMemberRecord(
                userId = "usr_active",
                fullName = "سارا احمدی",
                username = "sara_v",
                phone = "09120001111",
                status = TeamForumMemberStatus.ACTIVE,
                grantedAtMs = 1_760_000_000_000L
            ),
            TeamForumMemberRecord(
                userId = "usr_disabled",
                fullName = "علی کریمی",
                username = "ali_t",
                phone = "09120002222",
                status = TeamForumMemberStatus.DISABLED,
                grantedAtMs = 1_760_000_000_000L
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                val state = rememberAdminChatOversightUiState()
                LazyColumn(modifier = Modifier.testTag("oversight_list")) {
                    adminChatOversightSection(
                        state = state,
                        chatRooms = SeedData.defaultChatRooms,
                        chatMessages = emptyList(),
                        chatReports = emptyList(),
                        venues = emptyList(),
                        managedUsers = emptyList(),
                        moderationState = ChatModerationState(),
                        onlinePresenceUsers = emptyList(),
                        onRefreshPresence = {},
                        onSetRoomActive = { _, _ -> },
                        onDeleteMessage = { _, _ -> },
                        onSetUserBan = { _, _, _, _, _ -> },
                        onManageMembers = { _, _, _ -> },
                        onUpdateReportStatus = { _, _ -> },
                        isOwner = false,
                        canManageTeamForum = canManage,
                        teamForumMembers = members,
                        teamForumLookupResults = lookupResults,
                        onLookupTeamForumUsers = {
                            lookupResults = listOf(
                                TeamForumUserLookupResult(
                                    userId = "usr_verified_42",
                                    fullName = "رضا محمدی",
                                    username = "reza_k",
                                    phone = "09123334455",
                                    role = "USER",
                                    currentForumStatus = "NONE"
                                )
                            )
                        },
                        onChangeTeamForumMemberAccess = { uid, act -> actions.add(uid to act) }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("admin_team_forum_access_card").fetchSemanticsNodes().size)

        // Delegated admin with TEAM_FORUM permission sees the card and verifies user before confirming
        composeRule.runOnIdle { canManage = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("oversight_list").performScrollToNode(hasTestTag("admin_team_forum_access_card"))
        composeRule.onNodeWithTag("admin_team_forum_uid_input").performTextInput("09123334455")
        composeRule.onNodeWithTag("admin_team_forum_search_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("team_forum_verified_candidate_card").assertIsDisplayed()
        composeRule.onNodeWithText("نام و نام خانوادگی: رضا محمدی").assertIsDisplayed()
        composeRule.onNodeWithText("تأیید و فعال‌سازی دسترسی تالار").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_grant_team_forum_btn").performClick()
        assertEquals("usr_verified_42" to "GRANT", actions.last())

        composeRule.onNodeWithTag("admin_disable_team_forum_usr_active").performClick()
        assertEquals("usr_active" to "DISABLE", actions.last())

        composeRule.onNodeWithTag("admin_enable_team_forum_usr_disabled").performClick()
        assertEquals("usr_disabled" to "ENABLE", actions.last())
    }

    @Test
    fun repository_neverFakesSuccessOnBackendFailure_andRefreshesLiveWithoutRelogin() = runBlocking {
        val accessResponseRef = AtomicReference("""{"canAccess":false,"canManage":false,"accessStatus":"NONE","authorizedUserIds":[],"members":[]}""")
        val mutateStatusRef = AtomicReference(500)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/portal/team-forum/access") { ex ->
            val bytes = accessResponseRef.get().toByteArray(StandardCharsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.createContext("/api/admin/team-forum/access") { ex ->
            val code = mutateStatusRef.get()
            val body = """{"error":"SERVER_ERROR","message":"خطای شبیه‌سازی‌شده سرور"}""".toByteArray(StandardCharsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(code, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.createContext("/api/admin/team-forum/users/lookup") { ex ->
            val body = """{"query":"reza","users":[{"userId":"usr_99","fullName":"رضا","username":"reza_k","phone":"09120009999","role":"USER","currentForumStatus":"NONE"}],"total":1}"""
                .toByteArray(StandardCharsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.start()
        val baseUrl = "http://127.0.0.1:${server.address.port}"
        try {
            val repo = BtmoCommunityRepository(db = null)
            val ownerSession = PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.ADMIN,
                userId = "admin:admin",
                username = "admin",
                role = UserRole.OWNER,
                isPrimaryOwner = true,
                token = "owner-tok"
            )
            // Backend 500 must fail and NOT locally grant
            val fail500 = repo.changeTeamForumMemberAccess(ownerSession, "usr_99", "GRANT", overrideBaseUrl = baseUrl)
            assertTrue(fail500.isFailure)
            assertFalse(repo.observeTeamForumAuthorizedUserIds().first().contains("usr_99"))

            // Backend 404 must fail and NOT locally grant
            mutateStatusRef.set(404)
            val fail404 = repo.changeTeamForumMemberAccess(ownerSession, "usr_missing", "GRANT", overrideBaseUrl = baseUrl)
            assertTrue(fail404.isFailure)
            assertFalse(repo.observeTeamForumAuthorizedUserIds().first().contains("usr_missing"))

            // Lookup parses verified candidate from backend
            val lookup = repo.lookupTeamForumUsers(ownerSession, "reza", overrideBaseUrl = baseUrl).getOrThrow()
            assertEquals(1, lookup.size)
            assertEquals("usr_99", lookup.first().userId)

            // Same user token transitions NONE -> GRANTED -> REVOKED without re-login
            val userSession = PortalAuthSession(
                authenticated = true,
                userId = "usr_99",
                role = UserRole.USER,
                token = "same-user-token",
                chatRulesAccepted = true
            )
            repo.refreshTeamForumAccess(userSession, overrideBaseUrl = baseUrl)
            assertEquals(TeamForumAccessStatus.NONE, repo.observeTeamForumAccessStatus().first())

            accessResponseRef.set("""{"canAccess":true,"canManage":false,"accessStatus":"GRANTED","authorizedUserIds":[],"members":[]}""")
            repo.refreshTeamForumAccess(userSession, overrideBaseUrl = baseUrl)
            assertEquals(TeamForumAccessStatus.GRANTED, repo.observeTeamForumAccessStatus().first())
            assertTrue(repo.observeTeamForumAuthorizedUserIds().first().contains("usr_99"))

            accessResponseRef.set("""{"canAccess":false,"canManage":false,"accessStatus":"REVOKED","authorizedUserIds":[],"members":[]}""")
            repo.refreshTeamForumAccess(userSession, overrideBaseUrl = baseUrl)
            assertEquals(TeamForumAccessStatus.REVOKED, repo.observeTeamForumAccessStatus().first())
            assertFalse(repo.observeTeamForumAuthorizedUserIds().first().contains("usr_99"))
            assertTrue(
                repo.observeChatMessages(ownerSession).first()
                    .none { it.roomId == SeedData.TEAM_FORUM_ROOM_ID }
            )
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun publicCard_responsiveAcrossWidthsWithAccessibleTouchTarget() {
        var cardWidth by mutableStateOf(320.dp)
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                Box(modifier = Modifier.width(cardWidth)) {
                    ManagementForumEntryCard(
                        canAccessTeamForum = true,
                        accessStatus = TeamForumAccessStatus.GRANTED,
                        onOpenTeamForum = {}
                    )
                }
            }
        }
        listOf(320.dp, 360.dp, 411.dp, 600.dp, 840.dp).forEach { w ->
            composeRule.runOnIdle { cardWidth = w }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("organizations_team_forum_card").assertIsDisplayed()
            composeRule.onNodeWithTag("open_team_forum_btn")
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }
}
