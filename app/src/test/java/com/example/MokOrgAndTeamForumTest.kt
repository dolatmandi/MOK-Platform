package com.example

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AccessCheckResult
import com.example.data.model.AppUser
import com.example.data.model.AuthAudience
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.ChatMessage
import com.example.data.model.ChatModerationState
import com.example.data.model.MokAccessPolicy
import com.example.data.model.OrgIntroVideoCategory
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.data.repository.BtmoCommunityRepository
import com.example.ui.screens.BtmoChatHubScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.OrganizationCategoryHubScreen
import com.example.ui.screens.adminChatOversightSection
import com.example.ui.screens.rememberAdminChatOversightUiState
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MokOrgAndTeamForumTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun organizationsConsolidation_showsExactlyFourExactCategoriesAndLegacyMigrationWorks() {
        // 1. Model & enum consolidation guarantees exactly 4 primary categories
        assertEquals(4, OrgIntroVideoCategory.entries.size)
        assertEquals("تشکل دانش‌آموزی", OrgIntroVideoCategory.STUDENT_SCHOOL.titleFa)
        assertEquals("تشکل‌های دانشجویی", OrgIntroVideoCategory.UNIVERSITY.titleFa)
        assertEquals("تشکل شهروندان آزاد", OrgIntroVideoCategory.CIVIC.titleFa)
        assertEquals("تشکل نوازندگان و موزیسین‌های خارج از مجموعه", OrgIntroVideoCategory.MUSICIANS.titleFa)

        // Legacy INDEPENDENT organization and org_independent membership migrate cleanly without duplicates
        val repo = BtmoCommunityRepository(db = null)
        val legacyIndepOrg = OrganizationItem(
            id = "org_independent",
            name = "تشکل موزیسین‌های خارج از مجموعه",
            sectorKey = "INDEPENDENT"
        )
        assertEquals("MUSICIANS", legacyIndepOrg.resolvedSectorKey())
        assertEquals("org_musicians", repo.normalizeOrganizationId("org_independent"))
        assertEquals("org_musicians", repo.normalizeOrganizationId("org_external_musicians"))

        val deduplicated = repo.deduplicateOrgMemberships(
            listOf(
                OrganizationMembershipItem(id = "m1", userId = "u1", organizationId = "org_independent", trackKey = "MUSICIANS", status = "PENDING"),
                OrganizationMembershipItem(id = "m2", userId = "u1", organizationId = "org_musicians", trackKey = "MUSICIANS", status = "APPROVED"),
                OrganizationMembershipItem(id = "m3", userId = "u2", organizationId = "org_independent", trackKey = "MUSICIANS", status = "APPROVED")
            )
        )
        assertEquals(2, deduplicated.size)
        val u1 = deduplicated.first { it.userId == "u1" }
        val u2 = deduplicated.first { it.userId == "u2" }
        assertEquals("org_musicians", u1.organizationId)
        assertEquals("APPROVED", u1.status)
        assertEquals("org_musicians", u2.organizationId)
        assertEquals("APPROVED", u2.status)

        // Legacy orgIndependentVideoUrl is preserved automatically when orgMusiciansVideoUrl is empty
        val legacyShowcase = BtmoShowcaseConfig(
            orgMusiciansVideoUrl = "",
            orgIndependentVideoUrl = "https://cdn.mok.ir/legacy-external.mp4"
        )
        assertEquals("https://cdn.mok.ir/legacy-external.mp4", legacyShowcase.orgVideoUrl(OrgIntroVideoCategory.MUSICIANS))

        // 2. UI in OrganizationCategoryHubScreen shows exactly 4 categories and exact Persian titles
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
                    canAccessTeamForum = false
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("sector_card_STUDENT_SCHOOL"))
        composeRule.onNodeWithText("تشکل دانش‌آموزی").assertIsDisplayed()

        composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("sector_card_UNIVERSITY"))
        composeRule.onNodeWithText("تشکل‌های دانشجویی").assertIsDisplayed()

        composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("sector_card_CIVIC"))
        composeRule.onNodeWithText("تشکل شهروندان آزاد").assertIsDisplayed()

        composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("sector_card_MUSICIANS"))
        composeRule.onNodeWithText("تشکل نوازندگان و موزیسین‌های خارج از مجموعه").assertIsDisplayed()

        // Obsolete 5th INDEPENDENT card MUST NOT exist; Team Forum card IS publicly visible but disabled for unauthorized users
        assertEquals(0, composeRule.onAllNodesWithTag("sector_card_INDEPENDENT").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("org_hub_team_forum_card"))
        composeRule.onNodeWithTag("org_hub_team_forum_card").assertIsDisplayed()
        composeRule.onNodeWithTag("org_hub_open_team_forum_btn").assertIsNotEnabled()
        composeRule.onNodeWithText("مخصوص اعضای مجاز مدیریت MOK").assertIsDisplayed()
    }

    @Test
    fun teamForumPolicy_enforcesStrictAccessForRolesAndExplicitOwnerGrants() {
        val guest = PortalAuthSession(authenticated = false, role = UserRole.USER)
        val regularUser = PortalAuthSession(authenticated = true, userId = "user_regular", role = UserRole.USER, chatRulesAccepted = true)
        val owner = PortalAuthSession(authenticated = true, userId = "owner_1", role = UserRole.OWNER)
        val admin = PortalAuthSession(authenticated = true, userId = "admin_1", role = UserRole.ADMIN)
        val orgManager = PortalAuthSession(authenticated = true, userId = "org_mgr_1", role = UserRole.ORG_MANAGER)
        val ambassador = PortalAuthSession(authenticated = true, userId = "amb_1", role = UserRole.AMBASSADOR)
        val explicitTeamMember = PortalAuthSession(authenticated = true, userId = "ops_user_9", role = UserRole.USER)

        assertTrue(MokAccessPolicy.canAccessTeamForum(guest) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canAccessTeamForum(regularUser) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canAccessTeamForum(owner) is AccessCheckResult.Allowed)
        assertTrue(MokAccessPolicy.canAccessTeamForum(admin) is AccessCheckResult.Allowed)
        assertTrue(MokAccessPolicy.canAccessTeamForum(orgManager) is AccessCheckResult.Allowed)
        assertTrue(MokAccessPolicy.canAccessTeamForum(ambassador) is AccessCheckResult.Denied)

        // Regular user and ambassador denied unless explicitly authorized by Owner
        assertTrue(MokAccessPolicy.canAccessTeamForum(explicitTeamMember, emptySet()) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canAccessTeamForum(explicitTeamMember, setOf("ops_user_9")) is AccessCheckResult.Allowed)
        assertTrue(MokAccessPolicy.canAccessTeamForum(ambassador, setOf("amb_1")) is AccessCheckResult.Allowed)

        // Room-level send check also enforces TEAM_FORUM
        val teamForumRoom = SeedData.defaultChatRooms.first { it.id == SeedData.TEAM_FORUM_ROOM_ID }
        assertTrue(MokAccessPolicy.canSendInRoom(regularUser, teamForumRoom, emptyList()) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canSendInRoom(ambassador, teamForumRoom, emptyList()) is AccessCheckResult.Denied)
        assertTrue(
            MokAccessPolicy.canSendInRoom(
                session = explicitTeamMember,
                room = teamForumRoom,
                spaceMemberships = emptyList(),
                teamForumAuthorizedUserIds = setOf("ops_user_9")
            ) is AccessCheckResult.Allowed
        )
    }

    @Test
    fun communityOrganizationsScreen_hidesTeamForumFromOrdinaryUsersAndShowsForAuthorizedTeam() {
        var openedTeamForum = false
        // Case 1: Unauthorized user MUST see the publicly visible Team Forum card, with entry disabled
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CommunityScreen(
                    categories = emptyList(),
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenGroup = {},
                    onOpenContact = {},
                    organizations = SeedData.defaultOrganizations,
                    canAccessTeamForum = false,
                    onOpenTeamForum = { openedTeamForum = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("community_list").performScrollToNode(hasTestTag("organizations_team_forum_card"))
        composeRule.onNodeWithTag("organizations_team_forum_card").assertIsDisplayed()
        composeRule.onNodeWithTag("open_team_forum_btn").assertIsNotEnabled()
        composeRule.onNodeWithText("ورود فعلاً غیرفعال است").assertIsDisplayed()
        composeRule.onNodeWithText("مخصوص اعضای مجاز مدیریت MOK").assertIsDisplayed()
        composeRule.onNodeWithTag("organizations_team_forum_card").performClick()
        assertEquals(false, openedTeamForum)
        assertEquals(0, composeRule.onAllNodesWithTag("community_sector_independent_btn").fetchSemanticsNodes().size)
    }

    @Test
    fun communityOrganizationsScreen_showsPrivateTeamForumCardForAuthorizedTeamWithSingleButton() {
        var openedTeamForum = false
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CommunityScreen(
                    categories = emptyList(),
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenGroup = {},
                    onOpenContact = {},
                    organizations = SeedData.defaultOrganizations,
                    canAccessTeamForum = true,
                    onOpenTeamForum = { openedTeamForum = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("community_list").performScrollToNode(hasTestTag("organizations_team_forum_card"))
        composeRule.onNodeWithTag("organizations_team_forum_card").assertIsDisplayed()
        composeRule.onNodeWithText("تالار هم‌اندیشی و مدیریت MOK").assertIsDisplayed()
        composeRule.onNodeWithText("دسترسی مجاز").assertIsDisplayed()
        composeRule.onNodeWithText("ورود به تالار").assertIsDisplayed()
        composeRule.onNodeWithTag("open_team_forum_btn").assertIsEnabled().performClick()
        assertTrue(openedTeamForum)
    }

    @Test
    fun chatHub_hidesTeamForumFromRegularUserEvenWhenDeepLinked() {
        val regularUser = PortalAuthSession(
            authenticated = true,
            userId = "user_regular",
            role = UserRole.USER,
            chatRulesAccepted = true
        )
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BtmoChatHubScreen(
                    portalSession = regularUser,
                    chatRooms = SeedData.defaultChatRooms,
                    chatMessages = emptyList(),
                    blockedUsers = emptyList(),
                    organizations = SeedData.defaultOrganizations,
                    groupProductions = emptyList(),
                    initialRoomId = SeedData.TEAM_FORUM_ROOM_ID,
                    onOpenAuth = {},
                    onAcceptChatRules = {},
                    onCreateRoom = { _, _, _ -> },
                    onPostMessage = { _, _, _, _ -> },
                    onReportViolation = { _, _, _, _, _ -> },
                    onBlockUser = { _, _ -> },
                    onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("management_hall_access_denied_card").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("chat_cat_chip_TEAM_FORUM").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("chat_room_chip_${SeedData.TEAM_FORUM_ROOM_ID}").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("chat_messages_list").fetchSemanticsNodes().size)
    }

    @Test
    fun chatHub_ownerSeesFocusedManagementHallWithoutExtraChrome() {
        val owner = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "owner_1",
            displayName = "مالک MOK",
            publicUsername = "soheil_mok",
            role = UserRole.OWNER,
            chatRulesAccepted = true
        )
        var loadedOlderRoomId = ""
        val sampleMessages = listOf(
            ChatMessage(
                id = "msg_tf_1",
                roomId = SeedData.TEAM_FORUM_ROOM_ID,
                senderId = "mgr_1",
                senderName = "مدیر هماهنگی",
                senderUsername = "mgr_kermanshah",
                senderRole = "ADMIN",
                messageType = "TEXT",
                text = "گزارش هماهنگی برنامه هفته آینده آماده شد.",
                createdAtText = "10:15"
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BtmoChatHubScreen(
                    portalSession = owner,
                    chatRooms = SeedData.defaultChatRooms,
                    chatMessages = sampleMessages,
                    blockedUsers = emptyList(),
                    organizations = SeedData.defaultOrganizations,
                    groupProductions = emptyList(),
                    initialRoomId = SeedData.TEAM_FORUM_ROOM_ID,
                    onOpenAuth = {},
                    onAcceptChatRules = {},
                    onCreateRoom = { _, _, _ -> },
                    onPostMessage = { _, _, _, _ -> },
                    onReportViolation = { _, _, _, _, _ -> },
                    onBlockUser = { _, _ -> },
                    onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> },
                    managedUsers = listOf(AppUser(id = "ops_member_2", name = "عضو اجرایی دوم")),
                    teamForumAuthorizedUserIds = setOf("ops_member_1"),
                    chatRoomHasMore = mapOf(SeedData.TEAM_FORUM_ROOM_ID to true),
                    onUpdateTeamForumAccess = { _, _ -> },
                    onLoadOlderMessages = { rid, _ -> loadedOlderRoomId = rid }
                )
            }
        }
        composeRule.waitForIdle()

        // Focused Management Hall keeps clean header + online count + messages, removes search/tabs/category chips/subtitle
        composeRule.onNodeWithTag("chat_active_room_title").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_online_members_count").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("chat_room_search_input").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("chat_room_category_row").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("chat_hub_tab_rooms").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("team_forum_room_subtitle").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("chat_load_older_messages_btn").assertIsDisplayed().performClick()
        assertEquals(SeedData.TEAM_FORUM_ROOM_ID, loadedOlderRoomId)
        composeRule.onNodeWithTag("chat_messages_list").performScrollToNode(hasText("@mgr_kermanshah"))
        composeRule.onNodeWithText("@mgr_kermanshah").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_msg_avatar_msg_tf_1").assertIsDisplayed()

        // Owner sees the dedicated Team Forum access management action button
        composeRule.onNodeWithTag("team_forum_access_manage_btn").assertIsDisplayed()
    }

    @Test
    fun adminChatOversight_ownerCanGrantAndRevokeTeamForumAccess() {
        val granted = mutableListOf<Pair<String, Boolean>>()
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                val state = rememberAdminChatOversightUiState()
                LazyColumn(modifier = Modifier.testTag("oversight_test_list")) {
                    adminChatOversightSection(
                        state = state,
                        chatRooms = SeedData.defaultChatRooms,
                        chatMessages = emptyList(),
                        chatReports = emptyList(),
                        venues = emptyList(),
                        managedUsers = listOf(
                            AppUser(id = "ops_existing", userId = "ops_existing", name = "عضو فعلی", publicUsername = "ops_old", phone = "09120000001"),
                            AppUser(id = "ops_new_7", userId = "ops_new_7", name = "عضو جدید", publicUsername = "ops_new", phone = "09120000007")
                        ),
                        moderationState = ChatModerationState(),
                        onlinePresenceUsers = emptyList(),
                        onRefreshPresence = {},
                        onSetRoomActive = { _, _ -> },
                        onDeleteMessage = { _, _ -> },
                        onSetUserBan = { _, _, _, _, _ -> },
                        onManageMembers = { _, _, _ -> },
                        onUpdateReportStatus = { _, _ -> },
                        isOwner = true,
                        teamForumAuthorizedUserIds = setOf("ops_existing"),
                        onUpdateTeamForumAccess = { uid, grant -> granted.add(uid to grant) }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("oversight_test_list").performScrollToNode(hasTestTag("admin_team_forum_access_card"))
        composeRule.onNodeWithTag("oversight_test_list").performScrollToNode(hasTestTag("admin_revoke_team_forum_ops_existing"))
        composeRule.onNodeWithTag("admin_revoke_team_forum_ops_existing").performClick()
        assertEquals("ops_existing" to false, granted.last())

        composeRule.onNodeWithTag("oversight_test_list").performScrollToNode(hasTestTag("admin_team_forum_uid_input"))
        composeRule.onNodeWithTag("admin_team_forum_uid_input").performTextInput("ops_new_7")
        composeRule.onNodeWithTag("admin_team_forum_search_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("team_forum_verified_candidate_card").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_grant_team_forum_btn").performClick()
        assertEquals("ops_new_7" to true, granted.last())
    }
}
