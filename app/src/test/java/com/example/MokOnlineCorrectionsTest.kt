package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.runtime.mutableStateOf
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AngelsStatus
import com.example.data.model.AuthAudience
import com.example.data.model.BackendSyncState
import com.example.data.model.BreadcrumbEntry
import com.example.data.model.Campaign
import com.example.data.model.ContactSettings
import com.example.data.model.FreeThinkingChair
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.MediaItem
import com.example.data.model.NewsCategory
import com.example.data.model.NewsPost
import com.example.data.model.NotableMember
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Store
import com.example.data.model.SyncConnectionStatus
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.data.repository.BetmoRepository
import com.example.data.repository.PreferencesRepository
import com.example.ui.components.BackendConnectionStatusBar
import com.example.ui.components.BtmoBreadcrumbBar
import com.example.ui.components.GlobalAdminStatusPill
import com.example.ui.components.PersistentSupportFab
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.BargRizanScreen
import com.example.ui.screens.CampaignsScreen
import com.example.ui.screens.ClubsScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.FreeThinkingChairsScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.NotableMembersGazetteScreen
import com.example.ui.screens.PerformancesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgramsScreen
import com.example.ui.screens.SarayeNavazandeganScreen
import com.example.ui.screens.StoresScreen
import com.example.ui.theme.BetmoTheme
import com.example.ui.viewmodel.BetmoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MokOnlineCorrectionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun chromeComponents_compactStatusPillHiddenBreadcrumbsAndIconOnlySupportFab() {
        val online = mutableStateOf(true)
        var supportClicked = 0
        var adminPillClicked = 0

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                androidx.compose.foundation.layout.Column {
                    BackendConnectionStatusBar(
                        syncState = BackendSyncState(
                            status = if (online.value) SyncConnectionStatus.ONLINE else SyncConnectionStatus.OFFLINE,
                            isNetworkAvailable = online.value,
                            lastSyncedEpochMs = if (online.value) 1000L else 0L
                        ),
                        onRetry = {}
                    )
                    BtmoBreadcrumbBar(
                        breadcrumbs = listOf(BreadcrumbEntry("access", "دسترسی"), BreadcrumbEntry("programs", "برنامه‌ها")),
                        onNavigateBreadcrumb = {}
                    )
                    PersistentSupportFab(onClick = { supportClicked++ })
                    GlobalAdminStatusPill(
                        roleLabel = "مالک پلتفرم",
                        onOpenAdminPanel = { adminPillClicked++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Req 1: Compact online/offline status pill without large "متصل" banner text
        composeRule.onNodeWithTag("backend_sync_status_bar").assertIsDisplayed()
        composeRule.onNodeWithText("آنلاین").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("متصل", substring = false).fetchSemanticsNodes().size)
        val statusBounds = composeRule.onNodeWithTag("backend_sync_status_bar").getBoundsInRoot()
        assertTrue(statusBounds.height <= 52.dp)

        online.value = false
        composeRule.waitForIdle()
        composeRule.onNodeWithText("آفلاین").assertIsDisplayed()

        // Req 2: Breadcrumbs hidden with zero visible nodes
        assertEquals(0, composeRule.onAllNodesWithText("مسیر صفحه", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("برنامه‌ها", substring = true).fetchSemanticsNodes().size)

        // Req 3: Icon-only circular support FAB (48dp touch target, no text label)
        val fabNode = composeRule.onNodeWithTag("persistent_support_fab")
        fabNode.assertIsDisplayed()
        val fabBounds = fabNode.getBoundsInRoot()
        assertTrue(fabBounds.width >= 48.dp)
        assertTrue(fabBounds.height >= 48.dp)
        assertEquals(0, composeRule.onAllNodesWithText("پشتیبانی و راهنمایی").fetchSemanticsNodes().size)
        fabNode.performClick()
        assertEquals(1, supportClicked)

        // Req 13: Global admin pill clickable
        composeRule.onNodeWithTag("global_admin_status_pill").assertIsDisplayed().performClick()
        assertEquals(1, adminPillClicked)
    }

    @Test
    fun newsScreen_unifiedFeedRemovesCategoryToolbarAndGatesAdminControls() {
        val adminMode = mutableStateOf(false)
        val sampleNews = listOf(
            NewsPost(id = "n1", title = "فراخوان جدید", body = "متن فراخوان", category = NewsCategory.EVENTS.key, published = true),
            NewsPost(id = "n2", title = "کارگاه تخصصی", body = "متن کارگاه", category = NewsCategory.EDUCATION.key, published = true),
            NewsPost(id = "n_draft", title = "پیش‌نویس", body = "مخفی برای کاربر", category = NewsCategory.PROGRAMS.key, published = false)
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                val session = if (adminMode.value) {
                    PortalAuthSession(
                        authenticated = true,
                        audience = AuthAudience.ADMIN,
                        role = UserRole.ADMIN,
                        phoneVerified = true,
                        permissions = listOf("NEWS")
                    )
                } else {
                    PortalAuthSession(authenticated = true, audience = AuthAudience.USER, role = UserRole.USER)
                }
                NewsScreen(
                    newsPosts = sampleNews,
                    comments = emptyList(),
                    likedNewsIds = emptySet(),
                    bookmarkedNewsIds = setOf("n2"),
                    session = session,
                    isEditor = adminMode.value,
                    contactSettings = ContactSettings(),
                    onToggleLike = {},
                    onToggleBookmark = {},
                    onAddComment = { _, _ -> },
                    onRequireAuth = {},
                    onOpenInAppUrl = { _, _ -> },
                    onOpenAdminNews = {},
                    onOpenContact = {},
                    onSaveNewsPost = {},
                    onDeleteNewsPost = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Req 4: No filter row, unified feed shows published posts, draft hidden for public
        assertEquals(0, composeRule.onAllNodesWithTag("news_filter_row").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_card_n1"))
        composeRule.onNodeWithTag("news_card_n1").assertIsDisplayed()
        composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_card_n2"))
        composeRule.onNodeWithTag("news_card_n2").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("news_card_n_draft").fetchSemanticsNodes().size)

        // Req 13: Regular user sees zero admin news controls
        assertEquals(0, composeRule.onAllNodesWithTag("news_admin_add_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("news_admin_edit_n1").fetchSemanticsNodes().size)

        // Permitted NEWS admin sees inline Add, Edit, Delete controls
        adminMode.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_admin_add_btn"))
        composeRule.onNodeWithTag("news_admin_add_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_admin_edit_n1"))
        composeRule.onNodeWithTag("news_admin_edit_n1").assertIsDisplayed()
        composeRule.onNodeWithTag("news_admin_delete_n1").assertIsDisplayed()
    }

    @Test
    fun profileScreen_removesTwoPromoCardsDisplays7FieldModalWithAdminLocksAndAccurateMemberships() {
        val isAdminState = mutableStateOf(false)
        val hasMembershipsState = mutableStateOf(true)
        var capturedNationalId = ""
        var capturedFirst = ""

        val sampleOrgs = listOf(
            OrganizationItem(id = "org_civic", name = "تشکل شهروندی", description = "", active = true)
        )
        val sampleHouses = listOf(
            InstrumentHouse(id = "house_tar", name = "خانه تار و سه‌تار", instrumentName = "تار")
        )
        val sampleClubs = listOf(
            GenreClub(id = "club_sonati", name = "کلوب سنتی", genreName = "سنتی")
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                val session = if (isAdminState.value) {
                    PortalAuthSession(
                        authenticated = true,
                        audience = AuthAudience.ADMIN,
                        userId = "u_admin_1",
                        firstName = "سارا",
                        lastName = "اکبری",
                        displayName = "سارا اکبری",
                        phone = "09181112233",
                        phoneVerified = true,
                        role = UserRole.ADMIN,
                        position = UserPosition.ANGELS,
                        angelsStatus = AngelsStatus.APPROVED,
                        organizationId = "org_civic",
                        nationalId = "1234567891",
                        profileMeta = mapOf("nationalId" to "1234567891")
                    )
                } else {
                    PortalAuthSession(
                        authenticated = true,
                        audience = AuthAudience.USER,
                        userId = "u_user_1",
                        firstName = "سارا",
                        lastName = "اکبری",
                        displayName = "سارا اکبری",
                        phone = "09181112233",
                        phoneVerified = true,
                        role = UserRole.USER,
                        position = UserPosition.ATLAS,
                        angelsStatus = AngelsStatus.PENDING,
                        organizationId = "org_civic",
                        nationalId = "1234567891",
                        profileMeta = mapOf("nationalId" to "1234567891")
                    )
                }
                val emptyOrPopulatedOrgMemberships = if (hasMembershipsState.value) {
                    listOf(
                        OrganizationMembershipItem(
                            id = "om_1",
                            userId = session.userId,
                            organizationId = "org_civic",
                            status = "APPROVED"
                        )
                    )
                } else emptyList()
                val emptyOrPopulatedSpaceMemberships = if (hasMembershipsState.value) {
                    listOf(
                        SpaceSubscriptionMember(
                            id = "sm_1",
                            userId = session.userId,
                            targetType = "CLUB",
                            targetId = "club_sonati",
                            targetTitle = "کلوب سنتی",
                            status = "ACTIVE"
                        )
                    )
                } else emptyList()

                ProfileScreen(
                    portalSession = session.copy(
                        organizationId = if (hasMembershipsState.value) "org_civic" else ""
                    ),
                    organizations = sampleOrgs,
                    contactSettings = ContactSettings(),
                    reduceMotion = true,
                    unreadNotificationsCount = 0,
                    onToggleReduceMotion = {},
                    onUpdateProfile = { _, _, _, _, _ -> },
                    onOpenAuth = {},
                    onSignOut = {},
                    onOpenNotifications = {},
                    onOpenTickets = {},
                    onOpenAdmin = {},
                    onOpenContact = {},
                    joinedClubIds = if (hasMembershipsState.value) setOf("club_sonati") else emptySet(),
                    clubs = sampleClubs,
                    houses = sampleHouses,
                    selectedHouseId = if (hasMembershipsState.value) "house_tar" else null,
                    orgMemberships = emptyOrPopulatedOrgMemberships,
                    spaceMemberships = emptyOrPopulatedSpaceMemberships,
                    onUpdateFullProfile = { payload, onDone ->
                        capturedFirst = payload.firstName
                        capturedNationalId = payload.nationalId
                        onDone(true)
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Req 5: SmartMembership & StudentOnboarding promo cards completely absent
        assertEquals(0, composeRule.onAllNodesWithTag("smart_membership_entry_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("profile_student_onboarding_card").fetchSemanticsNodes().size)

        // Req 8: Accurate memberships shown when present, empty state hidden
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_memberships_card"))
        composeRule.onNodeWithTag("profile_memberships_card").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("profile_memberships_empty").fetchSemanticsNodes().size)
        assertTrue(composeRule.onAllNodesWithText("تشکل شهروندی", substring = true).fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("خانه تار و سه‌تار", substring = true).assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("کلوب سنتی", substring = true).fetchSemanticsNodes().isNotEmpty())

        // Empty state shown only when zero memberships exist
        hasMembershipsState.value = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_memberships_empty").assertIsDisplayed()

        // Req 7: Edit modal shows all fields & locks admin-only fields for regular user
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_edit_open_btn"))
        composeRule.onNodeWithTag("profile_edit_open_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_edit_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_role_readonly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_angels_readonly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_first_name_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("profile_first_name_input").performTextInput("مهسا")
        composeRule.onNodeWithTag("profile_national_id_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("profile_national_id_input").performTextInput("3259876545")
        composeRule.onNodeWithTag("profile_save_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("مهسا", capturedFirst)
        assertEquals("3259876545", capturedNationalId)

        // Switch to Admin session -> role & membership status chips are editable
        isAdminState.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_edit_open_btn"))
        composeRule.onNodeWithTag("profile_edit_open_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("profile_role_readonly").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("profile_angels_readonly").fetchSemanticsNodes().size)
    }

    @Test
    fun profileScreen_hidesMembershipsAndRequestsCardsForManagementRolesAndKeepsForRegularUsers() {
        val roleState = mutableStateOf(UserRole.OWNER)
        val audienceState = mutableStateOf(AuthAudience.ADMIN)
        var adminPanelClicks = 0

        val sampleOrgs = listOf(
            OrganizationItem(id = "org_civic", name = "تشکل شهروندی", description = "", active = true)
        )
        val sampleHouses = listOf(
            InstrumentHouse(id = "house_tar", name = "خانه تار و سه‌تار", instrumentName = "تار")
        )
        val sampleClubs = listOf(
            GenreClub(id = "club_sonati", name = "کلوب سنتی", genreName = "سنتی")
        )
        val sampleRequests = listOf(
            com.example.data.model.UserRequest(
                id = "req_1",
                targetTitle = "کلوب سنتی",
                status = com.example.data.model.UserRequestStatus.REVIEWING
            )
        )
        val sampleOrgMemberships = listOf(
            OrganizationMembershipItem(
                id = "om_1",
                userId = "u_mgr_1",
                organizationId = "org_civic",
                status = "APPROVED"
            )
        )
        val sampleSpaceMemberships = listOf(
            SpaceSubscriptionMember(
                id = "sm_1",
                userId = "u_mgr_1",
                targetType = "CLUB",
                targetId = "club_sonati",
                targetTitle = "کلوب سنتی",
                status = "ACTIVE"
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                val role = roleState.value
                val audience = audienceState.value
                ProfileScreen(
                    portalSession = PortalAuthSession(
                        authenticated = true,
                        audience = audience,
                        userId = "u_mgr_1",
                        firstName = "سارا",
                        lastName = "اکبری",
                        displayName = "سارا اکبری",
                        phone = "09181112233",
                        phoneVerified = true,
                        role = role,
                        roleLabel = role.persianLabel,
                        position = UserPosition.ANGELS,
                        angelsStatus = AngelsStatus.APPROVED,
                        organizationId = "org_civic",
                        nationalId = "1234567891",
                        profileMeta = mapOf("nationalId" to "1234567891")
                    ),
                    organizations = sampleOrgs,
                    contactSettings = ContactSettings(),
                    reduceMotion = true,
                    unreadNotificationsCount = 1,
                    onToggleReduceMotion = {},
                    onUpdateProfile = { _, _, _, _, _ -> },
                    onOpenAuth = {},
                    onSignOut = {},
                    onOpenNotifications = {},
                    onOpenTickets = {},
                    onOpenAdmin = { adminPanelClicks++ },
                    onOpenContact = {},
                    requests = sampleRequests,
                    joinedClubIds = setOf("club_sonati"),
                    clubs = sampleClubs,
                    houses = sampleHouses,
                    selectedHouseId = "house_tar",
                    orgMemberships = sampleOrgMemberships,
                    spaceMemberships = sampleSpaceMemberships
                )
            }
        }

        // All management roles hide both non-interactive cards while keeping profile & admin panel intact
        for (mgrRole in listOf(UserRole.OWNER, UserRole.ADMIN, UserRole.EDITOR, UserRole.ORG_MANAGER)) {
            composeRule.runOnIdle {
                audienceState.value = AuthAudience.ADMIN
                roleState.value = mgrRole
            }
            composeRule.waitForIdle()
            assertTrue(
                "Expected memberships card absent for $mgrRole",
                runCatching {
                    composeRule.onNodeWithTag("profile_screen_list")
                        .performScrollToNode(hasTestTag("profile_memberships_card"))
                }.isFailure
            )
            assertTrue(
                "Expected requests history card absent for $mgrRole",
                runCatching {
                    composeRule.onNodeWithTag("profile_screen_list")
                        .performScrollToNode(hasTestTag("profile_requests_history_card"))
                }.isFailure
            )
            composeRule.onAllNodesWithText("عضویت‌ها و گروه‌های فعال", substring = true).assertCountEquals(0)
            composeRule.onAllNodesWithText("پیگیری درخواست‌ها و سوابق", substring = true).assertCountEquals(0)
            composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_avatar_box"))
            composeRule.onNodeWithTag("profile_avatar_box").assertIsDisplayed()
            composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_status_summary_card"))
            composeRule.onNodeWithTag("profile_status_summary_card").assertIsDisplayed()
            composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_open_admin_btn"))
            composeRule.onNodeWithTag("profile_open_admin_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_signout_btn"))
            composeRule.onNodeWithTag("profile_signout_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_about_us_card"))
            composeRule.onNodeWithTag("profile_about_us_card").assertIsDisplayed()
        }

        // Admin panel button remains active
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_open_admin_btn"))
        composeRule.onNodeWithTag("profile_open_admin_btn").performClick()
        assertEquals(1, adminPanelClicks)

        // Regular non-management roles keep both cards unchanged
        for (userRole in listOf(UserRole.USER, UserRole.STUDENT, UserRole.AMBASSADOR)) {
            composeRule.runOnIdle {
                audienceState.value = AuthAudience.USER
                roleState.value = userRole
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_memberships_card"))
            composeRule.onNodeWithTag("profile_memberships_card").assertIsDisplayed()
            composeRule.onNodeWithText("عضویت‌ها و گروه‌های فعال").assertIsDisplayed()
            composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_requests_history_card"))
            composeRule.onNodeWithTag("profile_requests_history_card").assertIsDisplayed()
            composeRule.onNodeWithText("پیگیری درخواست‌ها و سوابق (1)").assertIsDisplayed()
        }
    }

    @Test
    fun persistentAdminSession_serializesSecurelyWithoutPasswordsAndFailClosesUnverifiedAdmin() {
        val adminSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "adm_1",
            displayName = "مدیر کل",
            username = "admin",
            phone = "09180001122",
            phoneVerified = true,
            role = UserRole.OWNER,
            permissions = listOf("OVERVIEW", "EVENTS", "NEWS"),
            token = "jwt_secure_token_abc",
            tokenVersion = 2L
        )
        val encoded = PreferencesRepository.encodePortalSession(adminSession)
        assertFalse(encoded.contains("password"))
        val decoded = PreferencesRepository.decodePortalSession(encoded)
        assertNotNull(decoded)
        assertEquals(AuthAudience.ADMIN, decoded!!.audience)
        assertEquals(UserRole.OWNER, decoded.role)
        assertEquals("jwt_secure_token_abc", decoded.token)
        assertTrue(decoded.permissions.contains("EVENTS"))

        // Revoked or unverified management session must fail closed (null)
        val unverified = adminSession.copy(phoneVerified = false)
        assertNull(PreferencesRepository.decodePortalSession(PreferencesRepository.encodePortalSession(unverified)))
        val revoked = adminSession.copy(isRevoked = true)
        assertNull(PreferencesRepository.decodePortalSession(PreferencesRepository.encodePortalSession(revoked)))
    }

    @Test
    fun adminDashboard_uses2ColumnGridNoManualSyncButtonsAndExecutiveStats() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = BetmoRepository(context)
        val vm = BetmoViewModel(repository = repo, appContext = context)

        val ownerSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "owner_1",
            username = "admin",
            phone = "09183596901",
            phoneVerified = true,
            role = UserRole.OWNER,
            permissions = emptyList(),
            token = "tok_owner"
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AdminDashboardScreen(
                    portalSession = ownerSession,
                    adminSession = AdminSecuritySession(backendConfigured = true, authenticated = true, username = "admin"),
                    backendAdmins = emptyList(),
                    categories = SeedData.allInitialCategories,
                    pages = emptyList(),
                    mediaItems = emptyList(),
                    events = SeedData.defaultEvents,
                    workshops = SeedData.defaultWorkshops,
                    artists = emptyList(),
                    venues = emptyList(),
                    stores = emptyList(),
                    campaigns = emptyList(),
                    externalLinks = emptyList(),
                    requests = emptyList(),
                    contactSettings = ContactSettings(),
                    onSignOutAdmin = {},
                    viewModel = vm
                )
            }
        }
        composeRule.waitForIdle()

        // Req 9 & 10: 2-column grid home menu, no manual sync buttons
        composeRule.onNodeWithTag("admin_menu_grid").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("همگام‌سازی منوها", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("به‌روزرسانی آمار", substring = true).fetchSemanticsNodes().size)

        // Open Overview tile -> Req 11: Executive stat cards + passive auto-sync badge + back-to-grid button
        composeRule.onNodeWithTag("admin_grid_tile_ADMIN_OVERVIEW").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_back_to_grid_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_overview_auto_sync_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_section_list").performScrollToNode(hasTestTag("admin_overview_card_EVENTS"))
        composeRule.onNodeWithTag("admin_overview_card_EVENTS").assertExists()
        composeRule.onNodeWithTag("admin_section_list").performScrollToNode(hasTestTag("admin_overview_card_HOUSES_USERS"))
        composeRule.onNodeWithTag("admin_overview_card_HOUSES_USERS").assertExists()

        // Return to grid cleanly
        composeRule.onNodeWithTag("admin_back_to_grid_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_menu_grid").assertIsDisplayed()
    }

    @Test
    fun globalAdminTools_acrossPublicScreensRespectPermissionsAndOrgManagerScope() {
        val sessionState = mutableStateOf(
            PortalAuthSession(authenticated = true, audience = AuthAudience.USER, role = UserRole.USER)
        )
        val screenKey = mutableStateOf("PROGRAMS")

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                val session = sessionState.value
                when (screenKey.value) {
                    "PROGRAMS" -> ProgramsScreen(
                        events = listOf(
                            SeedData.defaultEvents.first().copy(id = "ev_civic", title = "رویداد شهروندی", organizationId = "org_civic"),
                            SeedData.defaultEvents.first().copy(id = "ev_student", title = "رویداد دانش‌آموزی", organizationId = "org_student")
                        ),
                        workshops = listOf(
                            com.example.data.model.Workshop(
                                id = "test_ws_1",
                                title = "کارگاه آزمایشی",
                                instructor = "مدرس آزمایشی",
                                free = true,
                                active = true
                            )
                        ),
                        campaigns = emptyList(),
                        pages = emptyList(),
                        contactSettings = ContactSettings(),
                        currentUserName = "کاربر",
                        isEditor = session.isAdminSession,
                        onOpenCampaign = {},
                        onOpenInAppUrl = { _, _ -> },
                        onSubmitRequest = { _, _, _, _, _ -> },
                        onOpenContact = {},
                        onOpenAdmin = {},
                        portalSession = session,
                        onSaveEvent = {},
                        onDeleteEvent = {},
                        onSaveWorkshop = {},
                        onDeleteWorkshop = {}
                    )
                    "CAMPAIGNS" -> CampaignsScreen(
                        campaigns = listOf(Campaign(id = "camp_1", title = "پویش تست", status = "ACTIVE")),
                        contactSettings = ContactSettings(),
                        isEditor = session.isAdminSession,
                        onOpenCampaign = {},
                        onOpenContact = {},
                        onOpenAdmin = {},
                        portalSession = session,
                        onSaveCampaign = {},
                        onDeleteCampaign = {}
                    )
                    "CHAIRS" -> FreeThinkingChairsScreen(
                        chairs = listOf(
                            FreeThinkingChair(id = "ch_civic", title = "کرسی شهروندی", organizationId = "org_civic", active = true),
                            FreeThinkingChair(id = "ch_other", title = "کرسی دیگر", organizationId = "org_student", active = true)
                        ),
                        registrations = emptyList(),
                        portalSession = session,
                        contactSettings = ContactSettings(),
                        onSubmitRegistration = { _, _, _, _, _, _, _, _ -> },
                        onSaveChair = {},
                        onDeleteChair = {}
                    )
                    "COMMUNITY" -> CommunityScreen(
                        categories = emptyList(),
                        contactSettings = ContactSettings(),
                        onOpenGroup = {},
                        onOpenContact = {},
                        organizations = listOf(OrganizationItem(id = "org_civic", name = "تشکل شهروندی", active = true)),
                        portalSession = session,
                        onSaveOrganization = {},
                        onDeleteOrganization = {}
                    )
                    "STORES" -> StoresScreen(
                        stores = listOf(Store(id = "st_1", name = "فروشگاه ساز", active = true)),
                        contactSettings = ContactSettings(),
                        isEditor = session.isAdminSession,
                        onOpenStore = {},
                        onOpenContact = {},
                        onOpenAdmin = {},
                        portalSession = session,
                        onSaveStore = {},
                        onDeleteStore = {}
                    )
                    "PERFORMANCES" -> PerformancesScreen(
                        venues = listOf(Venue(id = "vn_1", name = "تالار حافظ", venueType = "HALL", active = true)),
                        contactSettings = ContactSettings(),
                        isEditor = session.isAdminSession,
                        onOpenVenue = {},
                        onOpenContact = {},
                        onOpenAdmin = {},
                        portalSession = session,
                        onSaveVenue = {},
                        onDeleteVenue = {}
                    )
                    "SARAYE" -> SarayeNavazandeganScreen(
                        houses = listOf(InstrumentHouse(id = "hs_1", name = "خانه سنتور", instrumentName = "سنتور", active = true)),
                        selectedHouseId = "",
                        contactSettings = ContactSettings(),
                        onSelectPrimaryHouse = {},
                        onOpenInternalSpace = {},
                        onOpenPublicBargRizan = {},
                        onOpenContact = {},
                        portalSession = session,
                        onSaveHouse = {}
                    )
                    "CLUBS" -> ClubsScreen(
                        clubs = listOf(GenreClub(id = "cl_1", name = "کلوب تلفیقی", genreName = "تلفیقی", active = true)),
                        joinedClubIds = emptySet(),
                        contactSettings = ContactSettings(),
                        onToggleJoinClub = {},
                        onOpenInternalSpace = {},
                        onOpenPublicBargRizan = {},
                        onOpenContact = {},
                        portalSession = session,
                        onSaveClub = {}
                    )
                    "BARG" -> BargRizanScreen(
                        mediaItems = listOf(MediaItem(id = "md_1", title = "قطعه نمونه", approved = true)),
                        categories = emptyList(),
                        contactSettings = ContactSettings(),
                        isEditor = session.isAdminSession,
                        onOpenVideo = {},
                        onOpenContact = {},
                        onOpenAdmin = {},
                        portalSession = session,
                        onSaveMedia = {},
                        onDeleteMedia = {}
                    )
                    else -> NotableMembersGazetteScreen(
                        members = listOf(NotableMember(id = "nm_1", fullName = "استاد نمونه", featured = true)),
                        isEditor = session.isAdminSession,
                        contactSettings = ContactSettings(),
                        onOpenAdminHonorRoll = {},
                        onOpenContact = {},
                        portalSession = session,
                        onSaveNotableMember = {},
                        onDeleteNotableMember = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Regular user sees zero inline admin controls
        assertEquals(0, composeRule.onAllNodesWithTag("programs_admin_add_event_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("programs_admin_edit_event_ev_civic").fetchSemanticsNodes().size)

        // 2. Org Manager scoped to org_civic with EVENTS + CHAIRS + PAGES sees only civic items' actions
        sessionState.value = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            role = UserRole.ORG_MANAGER,
            phoneVerified = true,
            managedOrganizationId = "org_civic",
            permissions = listOf("EVENTS", "CHAIRS", "PAGES")
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("programs_admin_add_event_btn"))
        composeRule.onNodeWithTag("programs_admin_add_event_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("programs_admin_edit_event_ev_civic"))
        composeRule.onNodeWithTag("programs_admin_edit_event_ev_civic").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("programs_admin_edit_event_ev_student").fetchSemanticsNodes().size)

        screenKey.value = "CHAIRS"
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chairs_admin_add_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("chairs_screen_list").performScrollToNode(hasTestTag("chairs_admin_edit_ch_civic"))
        composeRule.onNodeWithTag("chairs_admin_edit_ch_civic").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("chairs_admin_edit_ch_other").fetchSemanticsNodes().size)

        // Org manager lacks VENUES permission -> Stores & Performances admin buttons stay hidden
        screenKey.value = "STORES"
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("stores_admin_add_btn").fetchSemanticsNodes().size)

        // 3. Full OWNER sees inline controls on all remaining public sections
        sessionState.value = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            role = UserRole.OWNER,
            phoneVerified = true
        )
        listOf(
            Triple("STORES", "stores_screen", "stores_admin_add_btn"),
            Triple("CAMPAIGNS", "campaigns_list", "campaigns_admin_add_btn"),
            Triple("COMMUNITY", "community_list", "community_admin_add_org_btn"),
            Triple("PERFORMANCES", "performances_list", "performances_admin_add_hall_btn"),
            Triple("SARAYE", "saraye_list", "saraye_admin_edit_house_hs_1"),
            Triple("CLUBS", "clubs_list", "clubs_admin_add_btn"),
            Triple("BARG", "barg_rizan_list", "barg_admin_add_media_btn"),
            Triple("HONOR", "notable_members_list", "gazette_admin_add_btn")
        ).forEach { (key, listTag, expectedTag) ->
            screenKey.value = key
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithTag(expectedTag).fetchSemanticsNodes().isEmpty()) {
                composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag(expectedTag))
            }
            composeRule.onNodeWithTag(expectedTag).assertExists()
        }
    }
}
