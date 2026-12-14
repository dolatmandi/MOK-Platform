package com.example

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.example.data.model.BackendSyncState
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.EventCountdownTimer
import com.example.data.model.OrgIntroVideoCategory
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.SyncConnectionStatus
import com.example.data.mapper.PortalJsonMappers
import com.example.ui.components.BetmoTopBar
import com.example.ui.components.resolveVisibleCountdownTimers
import com.example.ui.screens.BandExplorerScreen
import com.example.ui.screens.CivicSectorScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.IndependentSectorScreen
import com.example.ui.screens.MusiciansSectorScreen
import com.example.ui.screens.ProgramsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudentSchoolSectorScreen
import com.example.ui.screens.UniversitySectorScreen
import com.example.ui.screens.adminOrganizationsFloorsPositionsSocialSection
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MokUnifiedRequirementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun part1_groupPerformance_preservesKermanshahNightsAndRemovesAutumnEventAndOunBaMan() {
        val nowMs = System.currentTimeMillis()
        val combinedTimers = listOf(
            EventCountdownTimer(
                id = "timer_kermanshah_nights",
                title = "جشنواره شب‌های موسیقی کرمانشاه",
                subText = "مرکز رویداد جشنواره شب‌های موسیقی کرمانشاه",
                categoryScope = CountdownScope.BAND.key,
                targetEpochMs = nowMs + 86_400_000L * 10,
                active = true
            ),
            EventCountdownTimer(
                id = "timer_band_showcase",
                title = "همایش گروه‌نوازی پاییزه و باشگاهی",
                subText = "رویداد قدیمی",
                categoryScope = CountdownScope.BAND.key,
                targetEpochMs = nowMs + 86_400_000L * 5,
                active = true
            )
        )

        val visibleTimers = resolveVisibleCountdownTimers(
            timers = combinedTimers,
            events = emptyList(),
            scopeKey = CountdownScope.BAND.key,
            nowMs = nowMs,
            homeConfig = null,
            isHomePlacement = false
        )
        assertEquals(1, visibleTimers.size)
        assertEquals("timer_kermanshah_nights", visibleTimers.first().id)

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BandExplorerScreen(
                    selectedPath = null,
                    contactSettings = ContactSettings(),
                    onSelectPath = {},
                    onOpenPathDetail = {},
                    onOpenContact = {},
                    eventTimers = combinedTimers
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("band_header_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("event_countdown_card_timer_kermanshah_nights"))
        composeRule.onNodeWithTag("event_countdown_card_timer_kermanshah_nights").assertIsDisplayed()
        composeRule.onNodeWithText("مرکز رویداد جشنواره شب‌های موسیقی کرمانشاه", substring = true).assertIsDisplayed()

        assertEquals(0, composeRule.onAllNodesWithText("همایش گروه‌نوازی پاییزه و باشگاهی", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("event_countdown_card_timer_band_showcase").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("پویش اون با من", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("ساختار یکپارچه زیست‌بوم موسیقی", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("oun_branch_DARK").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("oun_branch_GREEN").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("oun_branch_RED").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("oun_branch_BLUE").fetchSemanticsNodes().size)
    }

    @Test
    fun part2_allFiveOrgSectors_cleanRemovedSectionsAndShowIndependentIntroVideoCards() {
        val activeSector = mutableStateOf(0)

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                when (activeSector.value) {
                    0 -> StudentSchoolSectorScreen(
                        session = PortalAuthSession(),
                        organizations = SeedData.defaultOrganizations,
                        memberships = emptyList(),
                        contactSettings = ContactSettings(),
                        onRequestMembership = { _, _, _ -> },
                        onRequireAuth = {},
                        onOpenPosition = {},
                        onOpenOrganization = {},
                        onOpenPrograms = {},
                        onOpenBargRizan = {},
                        onOpenContact = {},
                        onOpenSmartMembership = {}
                    )
                    1 -> UniversitySectorScreen(
                        session = PortalAuthSession(),
                        organizations = SeedData.defaultOrganizations,
                        memberships = emptyList(),
                        events = SeedData.defaultEvents,
                        stores = emptyList(),
                        venues = emptyList(),
                        mediaItems = emptyList(),
                        contactSettings = ContactSettings(),
                        onOpenAzadKanoon = {},
                        onOpenOrganization = {},
                        onRequestMembership = { _, _, _ -> },
                        onRequireAuth = {},
                        onOpenPrograms = {},
                        onOpenStores = {},
                        onOpenPerformances = {},
                        onOpenVideo = {},
                        onOpenContact = {}
                    )
                    2 -> CivicSectorScreen(
                        session = PortalAuthSession(),
                        organizations = SeedData.defaultOrganizations,
                        memberships = emptyList(),
                        events = SeedData.defaultEvents,
                        campaigns = emptyList(),
                        stores = emptyList(),
                        venues = emptyList(),
                        contactSettings = ContactSettings(),
                        onRequestMembership = { _, _, _ -> },
                        onRequireAuth = {},
                        onOpenPerformances = {},
                        onOpenStores = {},
                        onOpenPrograms = {},
                        onOpenCampaigns = {},
                        onOpenBargRizan = {},
                        onOpenContact = {}
                    )
                    3 -> MusiciansSectorScreen(
                        session = PortalAuthSession(),
                        organizations = SeedData.defaultOrganizations,
                        memberships = emptyList(),
                        events = SeedData.defaultEvents,
                        workshops = SeedData.defaultWorkshops,
                        stores = emptyList(),
                        venues = emptyList(),
                        mediaItems = emptyList(),
                        contactSettings = ContactSettings(),
                        hasVerifiedSpecializedAccess = false,
                        onRequestMembership = { _, _, _ -> },
                        onRequireAuth = {},
                        onOpenBand = {},
                        onOpenClubs = {},
                        onOpenSaraye = {},
                        onOpenPrograms = {},
                        onOpenPerformances = {},
                        onOpenStores = {},
                        onOpenVideo = {},
                        onOpenPosition = {},
                        onBackToOrgTracks = {},
                        onOpenContact = {}
                    )
                    4 -> IndependentSectorScreen(
                        organizations = SeedData.defaultOrganizations,
                        memberships = emptyList(),
                        contactSettings = ContactSettings(),
                        onOpenOrganization = {},
                        onOpenContact = {}
                    )
                    else -> CommunityScreen(
                        categories = emptyList(),
                        contactSettings = ContactSettings(),
                        onOpenGroup = {},
                        onOpenContact = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 2.1 Student Organizations
        composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("student_sector_smart_profile_btn"))
        composeRule.onNodeWithTag("student_sector_smart_profile_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("org_intro_video_card_student_school"))
        composeRule.onNodeWithTag("org_intro_video_card_student_school").assertIsDisplayed()
        composeRule.onNodeWithTag("org_intro_video_empty_student_school").assertIsDisplayed()
        composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("student_track_PUBLIC"))
        composeRule.onNodeWithTag("student_track_PUBLIC").assertIsDisplayed()
        composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("student_track_ANGELS"))
        composeRule.onNodeWithTag("student_track_ANGELS").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("student_sector_wizard_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("student_sector_intro_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("student_spec_verify_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("cross_sector_links_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("انجمن موسیقی دانش‌آموزی", substring = true).fetchSemanticsNodes().size)

        // 2.2 University Organizations
        activeSector.value = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("university_sector_list").performScrollToNode(hasTestTag("org_intro_video_card_university"))
        composeRule.onNodeWithTag("org_intro_video_card_university").assertIsDisplayed()
        composeRule.onNodeWithTag("org_intro_video_empty_university").assertIsDisplayed()
        composeRule.onNodeWithTag("university_sector_list").performScrollToNode(hasTestTag("uni_spec_verify_btn"))
        composeRule.onNodeWithTag("uni_spec_verify_btn").assertIsDisplayed()
        composeRule.onNodeWithText("عضویت تخصصی دانشجویی و احراز کانون‌ها", substring = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("university_sector_intro_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("uni_tab_AZAD").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("open_azad_kanoon_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("cross_sector_links_card").fetchSemanticsNodes().size)

        // 2.3 Citizen Organizations
        activeSector.value = 2
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("civic_sector_list").performScrollToNode(hasTestTag("org_intro_video_card_civic"))
        composeRule.onNodeWithTag("org_intro_video_card_civic").assertIsDisplayed()
        composeRule.onNodeWithTag("org_intro_video_empty_civic").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("civic_sector_intro_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("مسیرهای سریع شهروندی", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("cross_sector_links_card").fetchSemanticsNodes().size)

        // 2.4 Musicians' Organizations
        activeSector.value = 3
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("musicians_sector_list").performScrollToNode(hasTestTag("org_intro_video_card_musicians"))
        composeRule.onNodeWithTag("org_intro_video_card_musicians").assertIsDisplayed()
        composeRule.onNodeWithTag("org_intro_video_empty_musicians").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("musicians_sector_intro_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("specialized_verification_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("cross_sector_links_card").fetchSemanticsNodes().size)

        // 2.4 Consolidated Musicians & External Musicians Organization (replaces separate Independent category)
        activeSector.value = 4
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("independent_sector_list").performScrollToNode(hasTestTag("org_intro_video_card_musicians"))
        composeRule.onNodeWithTag("org_intro_video_card_musicians").assertIsDisplayed()
        composeRule.onNodeWithTag("org_intro_video_empty_musicians").assertIsDisplayed()

        // Community Hub shows exactly 4 categories (no separate independent button)
        activeSector.value = 5
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("community_list").performScrollToNode(hasTestTag("community_sector_musicians_btn"))
        composeRule.onNodeWithTag("community_sector_musicians_btn").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("community_sector_independent_btn").fetchSemanticsNodes().size)
    }

    @Test
    fun part2_5_fourConsolidatedOrgIntroVideos_persistIndependentlyAndSupportAdminDelete() {
        var config = BtmoShowcaseConfig()
        config = config.withOrgVideo(OrgIntroVideoCategory.STUDENT_SCHOOL, "https://cdn.mok.ir/student.mp4", "https://cdn.mok.ir/student.jpg")
        config = config.withOrgVideo(OrgIntroVideoCategory.UNIVERSITY, "https://cdn.mok.ir/uni.mp4", "")
        config = config.withOrgVideo(OrgIntroVideoCategory.CIVIC, "https://cdn.mok.ir/civic.mp4", "")
        config = config.withOrgVideo(OrgIntroVideoCategory.MUSICIANS, "https://cdn.mok.ir/musicians.mp4", "https://cdn.mok.ir/musicians.jpg")

        // Round-trip through PortalJsonMappers
        val encoded = PortalJsonMappers.encodeBtmoShowcaseConfig(config)
        val decoded = PortalJsonMappers.mapBtmoShowcaseConfig(encoded)!!
        assertEquals(4, OrgIntroVideoCategory.entries.size)
        OrgIntroVideoCategory.entries.forEach { cat ->
            assertEquals(config.orgVideoUrl(cat), decoded.orgVideoUrl(cat))
            assertEquals(config.orgCoverUrl(cat), decoded.orgCoverUrl(cat))
        }

        // Deleting University video must NOT affect any other category
        var savedFromAdmin: BtmoShowcaseConfig? = null
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                LazyColumn(modifier = Modifier.testTag("admin_org_videos_test_list")) {
                    adminOrganizationsFloorsPositionsSocialSection(
                        organizations = emptyList(),
                        floors = emptyList(),
                        positions = emptyList(),
                        socialLinks = emptyList(),
                        onAddOrg = {},
                        onEditOrg = {},
                        onDeleteOrg = {},
                        onAddFloor = {},
                        onEditFloor = {},
                        onEditPosition = {},
                        onAddSocial = {},
                        onEditSocial = {},
                        onDeleteSocial = {},
                        showcaseConfig = decoded,
                        onSaveShowcase = { savedFromAdmin = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_org_videos_test_list").performScrollToNode(hasTestTag("admin_org_intro_videos_card"))
        composeRule.onNodeWithTag("admin_org_video_university_delete_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("", savedFromAdmin?.orgVideoUrl(OrgIntroVideoCategory.UNIVERSITY))
        assertEquals("https://cdn.mok.ir/student.mp4", savedFromAdmin?.orgVideoUrl(OrgIntroVideoCategory.STUDENT_SCHOOL))
        assertEquals("https://cdn.mok.ir/civic.mp4", savedFromAdmin?.orgVideoUrl(OrgIntroVideoCategory.CIVIC))
        assertEquals("https://cdn.mok.ir/musicians.mp4", savedFromAdmin?.orgVideoUrl(OrgIntroVideoCategory.MUSICIANS))
    }

    @Test
    fun part3_workshopsRemovesEducationBackButtonAndAccessRoutesDirectlyToAboutBtmo() {
        var splashQuickTarget = ""
        val showSplash = mutableStateOf(false)

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                if (!showSplash.value) {
                    ProgramsScreen(
                        events = SeedData.defaultEvents,
                        workshops = SeedData.defaultWorkshops,
                        campaigns = emptyList(),
                        pages = emptyList(),
                        contactSettings = ContactSettings(),
                        currentUserName = "کاربر",
                        isEditor = false,
                        onOpenCampaign = {},
                        onOpenInAppUrl = { _, _ -> },
                        onSubmitRequest = { _, _, _, _, _ -> },
                        onOpenContact = {},
                        onOpenAdmin = {},
                        initialTabIndex = 1
                    )
                } else {
                    SplashScreen(
                        onNavigateQuickTarget = { splashQuickTarget = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("کارگاه‌های موسیقی (رایگان و غیررایگان)").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("workshops_open_education_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("بازگشت به درگاه آموزش موسیقی", substring = true).fetchSemanticsNodes().size)

        showSplash.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("splash_quick_ABOUT_BTMO").performScrollTo().performClick()
        assertEquals("ABOUT_BTMO", splashQuickTarget)
    }

    @Test
    fun part4_topBarRendersSingleCompactOnlineOfflineButtonWithNoExtraWhiteBar() {
        val statusState = mutableStateOf(SyncConnectionStatus.ONLINE)
        var retryCount = 0

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BetmoTopBar(
                    title = "تشکل‌های موسیقی کرمانشاه",
                    onOpenDrawer = {},
                    onOpenElevator = {},
                    onOpenSearch = {},
                    onOpenNotifications = {},
                    syncState = BackendSyncState(
                        status = statusState.value,
                        isNetworkAvailable = statusState.value == SyncConnectionStatus.ONLINE,
                        lastSyncedEpochMs = if (statusState.value == SyncConnectionStatus.ONLINE) 1000L else 0L
                    ),
                    onRetrySync = { retryCount++ }
                )
            }
        }
        composeRule.waitForIdle()

        val statusNodes = composeRule.onAllNodesWithTag("backend_sync_status_bar").fetchSemanticsNodes()
        assertEquals(1, statusNodes.size)
        composeRule.onNodeWithText("آنلاین").assertIsDisplayed()
        composeRule.onNodeWithText("آسانسور طبقات").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_search").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_notifications").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("top_bar_admin").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("top_bar_share").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("top_bar_back").fetchSemanticsNodes().size)
        val bounds = composeRule.onNodeWithTag("backend_sync_status_bar").getBoundsInRoot()
        assertTrue(bounds.height <= 52.dp)

        statusState.value = SyncConnectionStatus.OFFLINE
        composeRule.waitForIdle()
        composeRule.onNodeWithText("آفلاین").assertIsDisplayed()

        composeRule.onNodeWithTag("backend_sync_status_bar").performClick()
        assertEquals(1, retryCount)
    }
}
