package com.example

import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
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
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AdminAuthClient
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.AppNotification
import com.example.data.model.AuthAudience
import com.example.data.model.AccessCheckResult
import com.example.data.model.BandAgeGroup
import com.example.data.model.BandPillarId
import com.example.data.model.BandSelectionPath
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanEmoji
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.Campaign
import com.example.data.model.CampaignRequirement
import com.example.data.model.CampaignRequirementsCodec
import com.example.data.model.ChairRegistration
import com.example.data.model.ChairSpeaker
import com.example.data.model.ChatRoom
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.FreeThinkingChair
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.InternalBanner
import com.example.data.model.ManagedHallBanner
import com.example.data.model.MediaItem
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.MusicEvent
import com.example.data.model.NewsCategory
import com.example.data.model.NewsComment
import com.example.data.model.NewsPost
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OunBaManConfig
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SeedData
import com.example.data.model.SocialLinkItem
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.StudentOnboardingData
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.UserPosition
import com.example.data.model.UserRequest
import com.example.data.model.UserRole
import com.example.data.model.Workshop
import com.example.data.repository.BetmoRepository
import com.example.data.mapper.PortalJsonMappers
import com.example.util.ChatUploadValidator
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoTopBar
import com.example.ui.components.EventCountdownBanner
import com.example.ui.components.GuestAuthPromptDialog
import com.example.ui.components.LocalMokGlobalBannerData
import com.example.ui.components.LocalOpenNewsAction
import com.example.ui.components.MokGlobalBannerData
import com.example.ui.components.OrganizationAtlasAngelsSection
import com.example.ui.components.PersianDateTimePickerDialog
import com.example.ui.components.PublicSpecializedRedirectDialog
import com.example.ui.components.QuickAccessFloatingButton
import com.example.ui.components.SlimCampaignCountdownStrip
import com.example.ui.components.SupportHelpDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.ui.screens.AboutBtmoScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminEventsSubView
import com.example.ui.screens.AmbassadorPortalScreen
import com.example.ui.screens.AngelsSkillCenterScreen
import com.example.ui.screens.ArcCoreSectionDetailScreen
import com.example.ui.screens.ArcMusicScreen
import com.example.ui.screens.ArcSubsectionDetailScreen
import com.example.ui.screens.AtlasPortalScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BandExplorerScreen
import com.example.ui.screens.BargRizanScreen
import com.example.ui.screens.BtmoChatHubScreen
import com.example.ui.screens.BtmoSubPageDetailScreen
import com.example.ui.screens.CampaignDetailScreen
import com.example.ui.screens.CampaignsScreen
import com.example.ui.screens.CivicSectorScreen
import com.example.ui.screens.ClubsScreen
import com.example.ui.screens.ColorfulAssociationsPortalScreen
import com.example.ui.screens.CommunityOnboardingScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.ContactUsScreen
import com.example.ui.screens.CreateOrganizationDialog
import com.example.ui.screens.EventDetailScreen
import com.example.ui.screens.ForceChangePasswordScreen
import com.example.ui.screens.FreeThinkingChairsScreen
import com.example.ui.screens.GoldenAngelsPortalScreen
import com.example.ui.screens.GoldenElevatorModal
import com.example.ui.screens.HouseDetailScreen
import com.example.ui.screens.IndependentSectorScreen
import com.example.ui.screens.KermanshahLandingScreen
import com.example.ui.screens.adminEventsModuleSection
import com.example.util.JalaliCalendar
import com.example.ui.screens.MediaEditDialog
import com.example.ui.screens.MusicClinicContent
import com.example.ui.screens.MusiciansSectorScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.NotableMembersGazetteScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrganizationCategoryHubScreen
import com.example.ui.screens.PaykarhaHubScreen
import com.example.ui.screens.PerformancesScreen
import com.example.ui.screens.PositionDetailScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.navigation.BetmoRootApp
import com.example.ui.screens.ProgramsScreen
import com.example.ui.screens.ProposalsPortalScreen
import com.example.ui.screens.QuickAccessHubScreen
import com.example.ui.screens.SarayeNavazandeganScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StoresScreen
import com.example.ui.screens.StudentOnboardingScreen
import com.example.ui.screens.StudentSchoolSectorScreen
import com.example.ui.screens.SupportTicketsScreen
import com.example.ui.screens.TalentPlanScreen
import com.example.ui.screens.UniversitySectorScreen
import com.example.ui.screens.VenueDetailScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.BetmoTheme
import com.example.ui.viewmodel.BetmoViewModel
import com.example.util.CampaignPdfExporter
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun readAppNameString_isMokAndZeroBetmoOrBtmoBranding() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    val persianTitle = context.getString(R.string.btmo_persian_title)
    val englishTitle = context.getString(R.string.btmo_english_title)
    assertEquals("MOK", appName)
    assertEquals("MOK PLATFORM", englishTitle)
    assertTrue(persianTitle.contains("کرمانشاه"))
    assertFalse(persianTitle.contains("بهتما"))
    assertFalse(persianTitle.contains("BTMO", ignoreCase = true))
    assertFalse(englishTitle.contains("BETMO", ignoreCase = true))
    assertFalse(englishTitle.contains("BTMO", ignoreCase = true))
  }

  @Test
  fun kermanshahLandingScreen_hasThreeCtasAndZeroArtistsOrBargRizan() {
    composeRule.setContent {
      BetmoTheme {
        KermanshahLandingScreen(
          contactSettings = SeedData.defaultContactSettings,
          onEnterCommunity = {},
          onOpenWhereIsMyGuide = {},
          onOpenSupport = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("landing_title").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("به تشکلهای موسیقی کرمانشاه خوش آمدید").assertIsDisplayed()
    composeRule.onNodeWithTag("landing_living_quote").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("landing_go_home_btn").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("landing_contact_support_btn").performScrollTo().assertIsDisplayed()

    assertEquals(0, composeRule.onAllNodesWithText("برگریزان", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("برگ\u200Cریزان", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("BETMO", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  fun communityOnboardingScreen_displaysDynamicOrgsAndNotMemberOption() {
    val customOrg = OrganizationItem(
      id = "org_custom_test",
      name = "کانون آزمایشی موسیقی کرماشان",
      shortTitle = "کرماشان",
      categoryType = "انجمن",
      active = true
    )
    composeRule.setContent {
      BetmoTheme {
        CommunityOnboardingScreen(
          organizations = SeedData.defaultOrganizations + customOrg,
          selectedOrganizationId = "",
          onSelectOrganization = {},
          onContinueWithoutOrg = {},
          onOpenPositions = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("onboarding_org_dropdown").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("onboarding_org_option_org_custom_test").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("onboarding_no_org_option").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun goldenElevatorModal_listsFloorsAndHighlightsCurrentFloorWithReduceMotion() {
    var enteredRouteKey = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        GoldenElevatorModal(
          floors = SeedData.defaultFloors,
          currentRouteKey = "PERFORMANCES",
          onDismiss = {},
          onEnterFloorRoute = { enteredRouteKey = it.routeKey }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("elevator_floor_floor_1").assertIsDisplayed()
    composeRule.onNodeWithTag("golden_elevator_list").performScrollToNode(hasTestTag("elevator_enter_PERFORMANCES"))
    composeRule.onNodeWithText("طبقه فعلی").assertIsDisplayed()
    composeRule.onNodeWithTag("elevator_enter_PERFORMANCES").performClick()
    composeRule.waitForIdle()
    assertEquals("PERFORMANCES", enteredRouteKey)
  }

  @Test
  fun angelsSkillCenterScreen_locksUnapprovedUsersAndUnlocksWhenApproved() {
    val unapproved = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u1",
      role = UserRole.USER,
      angelsStatus = AngelsStatus.PENDING
    )
    composeRule.setContent {
      BetmoTheme {
        AngelsSkillCenterScreen(
          portalSession = unapproved,
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onSubmitRequest = { _, _, _, _, _ -> },
          onBackToAngels = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("angels_skill_locked_screen").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("angels_skill_unlocked_screen").fetchSemanticsNodes().size)
  }

  @Test
  fun angelsSkillCenterScreen_unlocksForApprovedAngelsMember() {
    val approved = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u2",
      role = UserRole.USER,
      angelsStatus = AngelsStatus.APPROVED
    )
    composeRule.setContent {
      BetmoTheme {
        AngelsSkillCenterScreen(
          portalSession = approved,
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onSubmitRequest = { _, _, _, _, _ -> },
          onBackToAngels = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("angels_skill_unlocked_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("skill_center_request_btn").assertIsDisplayed()
  }

  @Test
  fun sarayeAndClubsScreens_showDistinctionCardAndSupportSelection() {
    var selectedHouse = ""
    composeRule.setContent {
      BetmoTheme {
        SarayeNavazandeganScreen(
          houses = SeedData.defaultHouses,
          selectedHouseId = "",
          contactSettings = SeedData.defaultContactSettings,
          onSelectPrimaryHouse = { selectedHouse = it },
          onOpenInternalSpace = {},
          onOpenPublicBargRizan = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("house_vs_club_distinction_card").assertIsDisplayed()
    composeRule.onNodeWithTag("saraye_list").performScrollToNode(hasTestTag("select_primary_house_house_violin"))
    composeRule.onNodeWithTag("select_primary_house_house_violin").performClick()
    assertEquals("house_violin", selectedHouse)
  }

  @Test
  fun clubsScreen_allowsJoiningGenreClubs() {
    var openedBtmo = false
    var openedGeneral = false
    var openedSpecialized = false
    var openedBargRizan = false
    var openedEvents = false
    composeRule.setContent {
      BetmoTheme {
        ClubsScreen(
          clubs = SeedData.defaultClubs,
          joinedClubIds = emptySet(),
          contactSettings = SeedData.defaultContactSettings,
          onToggleJoinClub = {},
          onOpenInternalSpace = {},
          onOpenPublicBargRizan = { openedBargRizan = true },
          onOpenContact = {},
          onOpenBtmo = { openedBtmo = true },
          onOpenGeneralClub = { openedGeneral = true },
          onOpenSpecializedClubs = { openedSpecialized = true },
          onOpenEvents = { openedEvents = true }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_banner_text").assertIsDisplayed()

    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_public"))
    composeRule.onNodeWithTag("clubs_bar_public").performClick()
    composeRule.waitForIdle()
    assertTrue(openedGeneral)
    assertEquals(0, composeRule.onAllNodesWithTag("request_dialog_name").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_specialized"))
    composeRule.onNodeWithTag("clubs_bar_specialized").performClick()
    composeRule.waitForIdle()
    assertTrue(openedSpecialized)
    assertEquals(0, composeRule.onAllNodesWithTag("request_dialog_name").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_barg_rizan"))
    composeRule.onNodeWithText("برگزیدگان").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_bar_barg_rizan").performClick()
    composeRule.waitForIdle()
    assertTrue(openedBargRizan)

    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_events"))
    composeRule.onNodeWithTag("clubs_bar_events").performClick()
    composeRule.waitForIdle()
    assertTrue(openedEvents)

    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_enter_btmo_btn"))
    composeRule.onNodeWithTag("clubs_enter_btmo_btn").performClick()
    composeRule.waitForIdle()
    assertTrue(openedBtmo)
  }

  @Test
  fun btmoChatHubScreen_enforcesSevenRulesGateUntilAccepted() {
    val unacceptedUser = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u1",
      displayName = "نوازنده تستی",
      role = UserRole.USER,
      chatRulesAccepted = false
    )
    var acceptedCalled = false
    composeRule.setContent {
      BetmoTheme {
        BtmoChatHubScreen(
          portalSession = unacceptedUser,
          chatRooms = SeedData.defaultChatRooms,
          chatMessages = emptyList(),
          blockedUsers = emptyList(),
          organizations = SeedData.defaultOrganizations,
          groupProductions = emptyList(),
          onOpenAuth = {},
          onAcceptChatRules = { acceptedCalled = true },
          onCreateRoom = { _, _, _ -> },
          onPostMessage = { _, _, _, _ -> },
          onReportViolation = { _, _, _, _, _ -> },
          onBlockUser = { _, _ -> },
          onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chat_rules_gate_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("accept_chat_rules_btn").performScrollTo().assertIsNotEnabled()
    composeRule.onNodeWithTag("chat_rules_checkbox").performScrollTo().performClick()
    composeRule.onNodeWithTag("accept_chat_rules_btn").performScrollTo().assertIsEnabled().performClick()
    assertTrue(acceptedCalled)
  }

  @Test
  fun bargRizanScreen_hidesUnapprovedMediaForNonAdminUsers() {
    val items = listOf(
      MediaItem(id = "m_approved", title = "اجرای تأییدشده ویولن", approved = true, active = true),
      MediaItem(id = "m_pending", title = "اجرای در انتظار تأیید", approved = false, active = true)
    )
    val archiveVideos = listOf(
      BargRizanArchiveVideo(
        id = "brv_pub",
        title = "اجرای منتشرشده دف و تار",
        description = "ویدئوی منتخب آرشیو",
        videoUrl = "https://www.aparat.com/v/mok1",
        published = true
      ),
      BargRizanArchiveVideo(
        id = "brv_hidden",
        title = "ویدئوی پیش‌نویس مخفی",
        description = "نباید برای مهمان دیده شود",
        videoUrl = "https://www.aparat.com/v/mok2",
        published = false
      )
    )
    composeRule.setContent {
      BetmoTheme {
        BargRizanScreen(
          mediaItems = items,
          categories = SeedData.allInitialCategories,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVideo = {},
          onOpenContact = {},
          onOpenAdmin = {},
          archiveVideos = archiveVideos
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("barg_rizan_hero_title").assertIsDisplayed()
    composeRule.onNodeWithText("برگ\u200Cریزان").assertIsDisplayed()
    composeRule.onNodeWithText("اجراهای ما در پلتفرم MOK").assertIsDisplayed()

    composeRule.onNodeWithTag("barg_rizan_list").performScrollToNode(hasTestTag("barg_archive_video_brv_pub"))
    composeRule.onNodeWithText("اجرای منتشرشده دف و تار").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("barg_archive_video_brv_hidden").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("barg_rizan_list").performScrollToNode(hasText("اجرای تأییدشده ویولن"))
    composeRule.onNodeWithText("اجرای تأییدشده ویولن").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("اجرای در انتظار تأیید").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("رقیب", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("barg_submit_challenger_btn").fetchSemanticsNodes().size)
  }

  @Test
  fun programsScreen_hasFourCategoriesAndParticipantVsSpectatorToggle() {
    composeRule.setContent {
      BetmoTheme {
        ProgramsScreen(
          events = SeedData.defaultEvents,
          workshops = SeedData.defaultWorkshops,
          campaigns = listOf(com.example.data.model.Campaign(id = "camp_oun_ba_man", title = "پویش اون با من")),
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          currentUserName = "کاربر ماک",
          isEditor = false,
          onOpenCampaign = {},
          onOpenInAppUrl = { _, _ -> },
          onSubmitRequest = { _, _, _, _, _ -> },
          onOpenContact = {},
          onOpenAdmin = {},
          portalSession = PortalAuthSession(authenticated = true, position = UserPosition.ATLAS)
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("programs_tab_0").assertIsDisplayed()
    composeRule.onNodeWithTag("programs_tab_1").assertIsDisplayed()
    composeRule.onNodeWithTag("programs_tab_2").assertIsDisplayed()
    composeRule.onNodeWithTag("programs_tab_3").assertIsDisplayed()

    assertEquals(0, composeRule.onAllNodesWithTag("programs_events_subsection_icons").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("programs_chairs_entry_card").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("تهیه بلیت").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("event_register_btn_event_kermanshah_nights").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("جشنواره شب‌های موسیقی کرمانشاه").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("programs_tab_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ws_filter_free").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ws_filter_paid").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("programs_tab_2").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ark_music_hero").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  fun contactUsScreen_showsEmptyFollowUsNoticeUntilAdminAddsLinks() {
    composeRule.setContent {
      BetmoTheme {
        ContactUsScreen(
          contactSettings = SeedData.defaultContactSettings,
          socialLinks = emptyList(),
          defaultUserName = "کاربر",
          onSubmitContactMessage = { _, _, _, _, _ -> }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("contact_us_list").performScrollToNode(hasTestTag("follow_us_empty_notice"))
    composeRule.onNodeWithTag("follow_us_empty_notice").assertIsDisplayed()
  }

  @Test
  fun contactUsScreen_displaysDynamicAdminSocialLinks() {
    val links = listOf(
      SocialLinkItem(
        id = "s1",
        platform = "اینستاگرام",
        title = "صفحه رسمی تشکل‌ها",
        url = "https://instagram.com/btmo_kermanshah_official",
        active = true
      )
    )
    composeRule.setContent {
      BetmoTheme {
        ContactUsScreen(
          contactSettings = SeedData.defaultContactSettings,
          socialLinks = links,
          defaultUserName = "کاربر",
          onSubmitContactMessage = { _, _, _, _, _ -> }
        )
      }
    }
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithTag("follow_us_empty_notice").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("contact_us_list").performScrollToNode(hasTestTag("social_link_s1"))
    composeRule.onNodeWithTag("social_link_s1").assertIsDisplayed()
  }

  @Test
  fun publicSpecializedRedirectDialog_offersNavigationAndPositionSwitch() {
    var switched = false
    composeRule.setContent {
      BetmoTheme {
        PublicSpecializedRedirectDialog(
          onDismiss = {},
          onGoPerformances = {},
          onGoEvents = {},
          onGoBargRizan = {},
          onGoContact = {},
          onChangePosition = { switched = true }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("redirect_performances_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("redirect_events_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("redirect_barg_rizan_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("redirect_contact_btn").assertIsDisplayed()
    composeRule.onNodeWithText("تغییر جایگاه به تخصصی").performClick()
    assertTrue(switched)
  }

  @Test
  fun authScreen_separatesUserAndAdminCardsAndRemovesGoogleSignIn() {
    composeRule.setContent {
      BetmoTheme {
        AuthScreen(
          organizations = SeedData.defaultOrganizations,
          onAuthenticated = {},
          onContinueAsVisitor = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("user_auth_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("admin_auth_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("continue_as_visitor_button").performScrollTo().assertIsDisplayed()

    assertEquals(0, composeRule.onAllNodesWithText("گوگل", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("Google", substring = true, ignoreCase = true).fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("user_register_tab").performScrollTo().performClick()
    composeRule.onNodeWithTag("register_first_name_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("register_last_name_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("user_phone_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("user_password_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("register_confirm_password_input").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun forceChangePasswordScreen_requiresMinTwelveCharsAndMatchingConfirmation() {
    composeRule.setContent {
      BetmoTheme {
        ForceChangePasswordScreen(
          username = "admin",
          isLoading = false,
          errorMessage = null,
          onSubmitNewPassword = { _, _ -> }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("به امنیت حساب مدیریت خود خوش آمدید").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("force_change_password_submit").performScrollTo().assertIsNotEnabled()

    composeRule.onNodeWithTag("force_new_password_input").performScrollTo().performTextInput("short123")
    composeRule.onNodeWithTag("force_confirm_password_input").performScrollTo().performTextInput("short123")
    composeRule.onNodeWithTag("force_change_password_submit").performScrollTo().assertIsNotEnabled()

    composeRule.onNodeWithTag("force_new_password_input").performScrollTo().performTextInput("ExtraChars99!")
    composeRule.onNodeWithTag("force_confirm_password_input").performScrollTo().performTextInput("ExtraChars99!")
    composeRule.onNodeWithTag("force_change_password_submit").performScrollTo().assertIsEnabled()
  }

  @Test
  fun adminDashboardScreen_blocksRegularUserSession() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(
        context,
        FirebaseOptions.Builder()
          .setProjectId("test-btmo-project")
          .setApplicationId("1:123456:android:abcdef")
          .setApiKey("test-api-key")
          .build()
      )
    }

    val regularUser = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u1",
      displayName = "کاربر عادی",
      phone = "09123456789",
      role = UserRole.USER
    )
    val vm = BetmoViewModel(BetmoRepository(context), regularUser)

    composeRule.setContent {
      BetmoTheme {
        AdminDashboardScreen(
          portalSession = regularUser,
          adminSession = AdminSecuritySession(),
          backendAdmins = emptyList(),
          categories = SeedData.allInitialCategories,
          pages = emptyList(),
          mediaItems = emptyList(),
          events = emptyList(),
          workshops = emptyList(),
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

    composeRule.onNodeWithText("دسترسی به پنل مدیریت", substring = true).assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("پنل مدیریت MOK").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("پنل مدیریت BTMO").fetchSemanticsNodes().size)
  }

  @Test
  fun adminAuthClient_handlesRegistrationDuplicatePhoneLoginEscalationBlockAndPasswordRotation() = runBlocking {
    val registeredPhones = mutableSetOf<String>()
    var adminRotated = false
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

    server.createContext("/api/auth/register") { ex ->
      val body = JSONObject(ex.requestBody.bufferedReader().readText())
      val phone = body.optString("phone")
      if (!registeredPhones.add(phone)) {
        val err = JSONObject().put("error", "این شماره موبایل قبلاً ثبت‌نام شده است.").toString().toByteArray()
        ex.sendResponseHeaders(409, err.size.toLong())
        ex.responseBody.use { it.write(err) }
      } else {
        val resp = JSONObject().apply {
          put("token", "user-jwt-1")
          put("user", JSONObject().apply {
            put("id", "usr-1")
            put("firstName", body.optString("firstName"))
            put("lastName", body.optString("lastName"))
            put("phone", phone)
            put("phoneVerified", false)
            put("role", "USER")
            put("organizationId", body.optString("organizationId"))
            put("position", body.optString("position", "PUBLIC"))
            put("angelsStatus", "NONE")
          })
        }.toString().toByteArray()
        ex.sendResponseHeaders(201, resp.size.toLong())
        ex.responseBody.use { it.write(resp) }
      }
    }

    server.createContext("/api/auth/login") { ex ->
      val body = JSONObject(ex.requestBody.bufferedReader().readText())
      val phone = body.optString("phone")
      if (phone !in registeredPhones) {
        val err = JSONObject().put("error", "کاربر یافت نشد.").toString().toByteArray()
        ex.sendResponseHeaders(401, err.size.toLong())
        ex.responseBody.use { it.write(err) }
      } else {
        val resp = JSONObject().apply {
          put("token", "user-jwt-2")
          put("user", JSONObject().apply {
            put("id", "usr-1")
            put("firstName", "سارا")
            put("lastName", "احمدی")
            put("phone", phone)
            put("phoneVerified", false)
            put("role", "USER")
          })
        }.toString().toByteArray()
        ex.sendResponseHeaders(200, resp.size.toLong())
        ex.responseBody.use { it.write(resp) }
      }
    }

    server.createContext("/api/users/me/role") { ex ->
      val err = JSONObject().put("error", "ارتقای نقش از مسیر کاربر عادی غیرمجاز است.").toString().toByteArray()
      ex.sendResponseHeaders(403, err.size.toLong())
      ex.responseBody.use { it.write(err) }
    }

    server.createContext("/api/admin/login") { ex ->
      val body = JSONObject(ex.requestBody.bufferedReader().readText())
      val pass = body.optString("password")
      if (adminRotated && pass == "initial-pass-test") {
        val err = JSONObject().put("error", "رمز اولیه نامعتبر شده است.").toString().toByteArray()
        ex.sendResponseHeaders(401, err.size.toLong())
        ex.responseBody.use { it.write(err) }
      } else {
        val resp = JSONObject().apply {
          put("token", "admin-jwt-1")
          put("username", body.optString("username"))
          put("role", "Owner")
          put("mustChangePassword", !adminRotated)
          put("tokenVersion", 1)
          put("permissions", JSONArray(listOf("ALL")))
        }.toString().toByteArray()
        ex.sendResponseHeaders(200, resp.size.toLong())
        ex.responseBody.use { it.write(resp) }
      }
    }

    server.createContext("/api/admin/change-password") { ex ->
      val body = JSONObject(ex.requestBody.bufferedReader().readText())
      val newPass = body.optString("newPassword")
      if (newPass.length < 12) {
        val err = JSONObject().put("error", "رمز جدید باید حداقل ۱۲ کاراکتر باشد.").toString().toByteArray()
        ex.sendResponseHeaders(400, err.size.toLong())
        ex.responseBody.use { it.write(err) }
      } else {
        adminRotated = true
        val resp = JSONObject().apply {
          put("token", "admin-jwt-rotated")
          put("username", "admin")
          put("role", "Owner")
          put("mustChangePassword", false)
          put("tokenVersion", 2)
          put("permissions", JSONArray(listOf("ALL")))
        }.toString().toByteArray()
        ex.sendResponseHeaders(200, resp.size.toLong())
        ex.responseBody.use { it.write(resp) }
      }
    }

    server.start()
    try {
      val baseUrl = "http://127.0.0.1:${server.address.port}"

      val reg = AdminAuthClient.registerUser(
        firstName = "سارا",
        lastName = "احمدی",
        phone = "09123456789",
        password = "StrongPass#2026",
        confirmPassword = "StrongPass#2026",
        organizationId = "org_civic",
        position = "SPECIALIZED",
        overrideBaseUrl = baseUrl
      )
      assertTrue(reg.isSuccess)
      val userSession = reg.getOrThrow()
      assertEquals(UserRole.USER, userSession.role)
      assertEquals(AuthAudience.USER, userSession.audience)
      assertFalse(userSession.phoneVerified)
      assertEquals("org_civic", userSession.organizationId)
      assertEquals(UserPosition.SPECIALIZED, userSession.position)

      val dup = AdminAuthClient.registerUser(
        firstName = "سارا",
        lastName = "احمدی",
        phone = "09123456789",
        password = "StrongPass#2026",
        confirmPassword = "StrongPass#2026",
        overrideBaseUrl = baseUrl
      )
      assertTrue(dup.isFailure)

      val login = AdminAuthClient.loginUser("09123456789", "StrongPass#2026", baseUrl)
      assertTrue(login.isSuccess)
      assertEquals("user-jwt-2", login.getOrThrow().token)

      val escalation = AdminAuthClient.attemptUnauthorizedRoleEscalation(userSession.token, "Owner", baseUrl)
      assertTrue(escalation.isFailure)

      val adminInit = AdminAuthClient.loginAdmin("admin", "initial-pass-test", baseUrl)
      assertTrue(adminInit.isSuccess)
      assertTrue(adminInit.getOrThrow().mustChangePassword)

      val rotated = AdminAuthClient.changePassword(adminInit.getOrThrow().token, "VeryStrongBtmoPass2026!", "VeryStrongBtmoPass2026!", baseUrl)
      assertTrue(rotated.isSuccess)
      assertFalse(rotated.getOrThrow().mustChangePassword)
      assertEquals(2L, rotated.getOrThrow().tokenVersion)

      val oldLoginBlocked = AdminAuthClient.loginAdmin("admin", "initial-pass-test", baseUrl)
      assertTrue(oldLoginBlocked.isFailure)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun adminAuthClient_passwordRecoveryReturnsHonestFailureOn503() = runBlocking {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

    server.createContext("/api/auth/password-recovery/request") { ex ->
      val err = JSONObject().put("error", "سرویس ارسال بازیابی رمز عبور در سرور پیکربندی نشده است.").toString().toByteArray()
      ex.sendResponseHeaders(503, err.size.toLong())
      ex.responseBody.use { it.write(err) }
    }

    server.start()
    try {
      val baseUrl = "http://127.0.0.1:${server.address.port}"
      val recovery = AdminAuthClient.requestPasswordRecovery("09123456789", baseUrl)
      assertTrue(recovery.isFailure)
      assertTrue(recovery.exceptionOrNull()?.message.orEmpty().contains("پیکربندی نشده"))
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun guestAuthPromptDialog_showsExactMessageAndTriggersRegisterOrLogin() {
    var registered = false
    var loggedIn = false
    composeRule.setContent {
      BetmoTheme {
        GuestAuthPromptDialog(
          onDismiss = {},
          onGoRegister = { registered = true },
          onGoLogin = { loggedIn = true }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("guest_auth_prompt_dialog").assertIsDisplayed()
    composeRule.onNodeWithText("برای استفاده از این امکان، لطفاً حساب کاربری خود را ایجاد کنید.").assertIsDisplayed()
    composeRule.onNodeWithTag("guest_prompt_register_btn").performClick()
    assertTrue(registered)
    composeRule.onNodeWithTag("guest_prompt_login_btn").performClick()
    assertTrue(loggedIn)
  }

  @Test
  fun studentSchoolSectorScreen_hidesFourTrackBanners() {
    composeRule.setContent {
      BetmoTheme {
        StudentSchoolSectorScreen(
          session = PortalAuthSession(),
          organizations = SeedData.defaultOrganizations,
          memberships = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onRequestMembership = { _, _, _ -> },
          onRequireAuth = {},
          onOpenPosition = {},
          onOpenOrganization = {},
          onOpenPrograms = {},
          onOpenBargRizan = {},
          onOpenContact = {},
          onOpenSmartMembership = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_sector_smart_profile_btn").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("student_track_PUBLIC").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("student_track_SPECIALIZED").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("student_track_ATLAS").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("student_track_ANGELS").fetchSemanticsNodes().size)
  }

  @Test
  fun universitySectorScreen_preservesSpecializedVerificationAndIntroVideoWithoutRemovedCards() {
    composeRule.setContent {
      BetmoTheme {
        UniversitySectorScreen(
          session = PortalAuthSession(),
          organizations = SeedData.defaultOrganizations,
          memberships = emptyList(),
          events = SeedData.defaultEvents,
          stores = emptyList(),
          venues = emptyList(),
          mediaItems = SeedData.defaultMediaItems,
          contactSettings = SeedData.defaultContactSettings,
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
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("university_sector_list").performScrollToNode(hasTestTag("org_intro_video_card_university"))
    composeRule.onNodeWithTag("org_intro_video_card_university").assertIsDisplayed()
    composeRule.onNodeWithTag("university_sector_list").performScrollToNode(hasTestTag("uni_spec_verify_btn"))
    composeRule.onNodeWithTag("uni_spec_verify_btn").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("open_azad_kanoon_btn").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("uni_tab_AZAD").fetchSemanticsNodes().size)
  }

  @Test
  fun aboutBtmoScreen_rendersDedicatedIntroAndActionPathways() {
    var openedOrgs = false
    var openedPartnerKey = ""
    composeRule.setContent {
      BetmoTheme {
        AboutBtmoScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenOrgTracks = { openedOrgs = true },
          onOpenPositions = {},
          onOpenHouses = {},
          onOpenClubs = {},
          onOpenAmbassadorPortal = {},
          onOpenChatHub = {},
          onOpenContact = {},
          onOpenBtmoSubPage = { openedPartnerKey = it }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("about_btmo_title").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("about_btmo_org_tracks_btn").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("btmo_video_card_intro"))
    composeRule.onNodeWithTag("btmo_video_card_intro").assertIsDisplayed()
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("btmo_video_card_hybrid_education"))
    composeRule.onNodeWithTag("btmo_video_card_hybrid_education").assertIsDisplayed()
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("btmo_video_card_colorful_angels"))
    composeRule.onNodeWithTag("btmo_video_card_colorful_angels").assertIsDisplayed()
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("btmo_video_card_departure"))
    composeRule.onNodeWithTag("btmo_video_card_departure").assertIsDisplayed()

    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_partner_centers_card"))
    composeRule.onNodeWithTag("about_partner_centers_card").assertIsDisplayed()
    composeRule.onNodeWithTag("btmo_covered_center_azad_uni").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("join_btmo_cta_btn").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("btmo_membership_tracks_card"))
    composeRule.onNodeWithTag("btmo_track_academy_card").assertIsDisplayed()
    composeRule.onNodeWithTag("btmo_track_individual_card").assertIsDisplayed()
    composeRule.onNodeWithText("درخواست عضویت آموزشگاه و مرکز آموزشی").assertIsDisplayed()
    composeRule.onNodeWithText("درخواست عضویت هنرجو و متقاضی").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_join_btn").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_renew_btn").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_consult_btn").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_cert_centers_card"))
    composeRule.onNodeWithTag("about_cert_centers_card").assertIsDisplayed()
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_btmo_ensemble_card"))
    composeRule.onNodeWithTag("about_btmo_ensemble_card").assertIsDisplayed()
  }

  @Test
  fun welcomeScreen_leadsWithKermanshahCommunityTitleWithoutBtmoPlatformBanner() {
    var visitedFree = false
    var openedRegister = false
    var openedLogin = false
    composeRule.setContent {
      BetmoTheme {
        WelcomeScreen(
          onContinue = { visitedFree = true },
          onOpenRegister = { openedRegister = true },
          onOpenLogin = { openedLogin = true }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("به تشکلهای موسیقی کرمانشاه خوش آمدید").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("MOK").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("BTMO", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("MOK PLATFORM", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("بستر یکپارچه", substring = true).fetchSemanticsNodes().size)

    assertEquals(0, composeRule.onAllNodesWithTag("welcome_auth_bottom_hint").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("برای ثبت‌نام یا ورود به سایت", substring = true).fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("welcome_start_button").performScrollTo().assertIsDisplayed().performClick()
    assertTrue(visitedFree)
    composeRule.onNodeWithTag("welcome_register_button").performScrollTo().assertIsDisplayed().performClick()
    assertTrue(openedRegister)
    composeRule.onNodeWithTag("welcome_login_button").performScrollTo().assertIsDisplayed().performClick()
    assertTrue(openedLogin)
  }

  @Test
  fun organizationCategoryHubScreen_showsFourSectorsAndMultiMembershipBadge() {
    val memberships = listOf(
      OrganizationMembershipItem(
        id = "m1",
        userId = "u1",
        organizationId = "org_student_school",
        trackKey = "PUBLIC",
        status = "APPROVED"
      ),
      OrganizationMembershipItem(
        id = "m2",
        userId = "u1",
        organizationId = "org_civic",
        trackKey = "SPECIALIZED",
        status = "PENDING"
      )
    )
    var openedStudent = false
    var openedUniversity = false
    var openedCivic = false
    var openedMusicians = false
    composeRule.setContent {
      BetmoTheme {
        OrganizationCategoryHubScreen(
          organizations = SeedData.defaultOrganizations,
          memberships = memberships,
          contactSettings = SeedData.defaultContactSettings,
          onOpenStudentSector = { openedStudent = true },
          onOpenUniversitySector = { openedUniversity = true },
          onOpenCivicSector = { openedCivic = true },
          onOpenMusiciansSector = { openedMusicians = true },
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("تشکل مناسب خود را انتخاب کنید").assertIsDisplayed()
    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("multi_membership_count_badge"))
    composeRule.onNodeWithTag("multi_membership_count_badge").assertIsDisplayed()

    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("open_sector_btn_STUDENT_SCHOOL"))
    composeRule.onNodeWithTag("open_sector_btn_STUDENT_SCHOOL").performClick()
    assertTrue(openedStudent)

    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("open_sector_btn_UNIVERSITY"))
    composeRule.onNodeWithTag("open_sector_btn_UNIVERSITY").performClick()
    assertTrue(openedUniversity)

    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("open_sector_btn_CIVIC"))
    composeRule.onNodeWithTag("open_sector_btn_CIVIC").performClick()
    assertTrue(openedCivic)

    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("open_sector_btn_MUSICIANS"))
    composeRule.onNodeWithTag("open_sector_btn_MUSICIANS").performClick()
    assertTrue(openedMusicians)
    assertEquals(0, composeRule.onAllNodesWithTag("open_sector_btn_INDEPENDENT").fetchSemanticsNodes().size)
  }

  @Test
  fun sectorScreens_renderIntroVideoAndBackButtonWithoutRemovedIntroGuide() {
    var backCount = 0
    composeRule.setContent {
      BetmoTheme {
        CivicSectorScreen(
          session = PortalAuthSession(),
          organizations = SeedData.defaultOrganizations,
          memberships = emptyList(),
          events = SeedData.defaultEvents,
          campaigns = emptyList(),
          stores = emptyList(),
          venues = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onRequestMembership = { _, _, _ -> },
          onRequireAuth = {},
          onOpenPerformances = {},
          onOpenStores = {},
          onOpenPrograms = {},
          onOpenCampaigns = {},
          onOpenBargRizan = {},
          onOpenContact = {},
          onBackToOrgTracks = { backCount++ }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("civic_sector_list").performScrollToNode(hasTestTag("org_intro_video_card_civic"))
    composeRule.onNodeWithTag("org_intro_video_card_civic").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("civic_sector_intro_card").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("civic_sector_list").performScrollToNode(hasTestTag("back_to_org_tracks_btn"))
    composeRule.onNodeWithTag("back_to_org_tracks_btn").performClick()
    assertEquals(1, backCount)
  }

  @Test
  fun independentSectorScreen_rendersSixPointIntroAndBackButton() {
    var backClicked = false
    composeRule.setContent {
      BetmoTheme {
        IndependentSectorScreen(
          organizations = SeedData.defaultOrganizations,
          memberships = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onOpenOrganization = {},
          onOpenContact = {},
          onBackToOrgTracks = { backClicked = true }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("independent_sector_list").performScrollToNode(hasTestTag("independent_sector_intro_card"))
    composeRule.onNodeWithTag("independent_sector_intro_card").assertIsDisplayed()
    composeRule.onNodeWithTag("independent_sector_list").performScrollToNode(hasTestTag("back_to_org_tracks_btn"))
    composeRule.onNodeWithTag("back_to_org_tracks_btn").performClick()
    assertTrue(backClicked)
  }

  @Test
  fun communityRepository_allowsSimultaneousMultiTrackAndMultiOrgMemberships() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(
        context,
        FirebaseOptions.Builder()
          .setProjectId("test-btmo-project")
          .setApplicationId("1:123456:android:abcdef")
          .setApiKey("test-api-key")
          .build()
      )
    }
    val repo = BetmoRepository(context).community
    val session = PortalAuthSession(
      authenticated = true,
      userId = "user_multi_1",
      displayName = "سارا کریمی",
      phone = "09180001122",
      role = UserRole.USER
    )

    val m1 = repo.requestOrgMembership(session, "org_student_school", "PUBLIC").getOrThrow()
    val m2 = repo.requestOrgMembership(session, "org_student_school", "SPECIALIZED").getOrThrow()
    val m3 = repo.requestOrgMembership(session, "org_civic", "PUBLIC").getOrThrow()

    assertEquals("PUBLIC", m1.trackKey)
    assertEquals("SPECIALIZED", m2.trackKey)
    assertEquals("org_civic", m3.organizationId)

    val stored = repo.observeOrgMemberships(session).first()
    assertEquals(3, stored.size)
    assertTrue(stored.any { it.organizationId == "org_student_school" && it.trackKey == "PUBLIC" })
    assertTrue(stored.any { it.organizationId == "org_student_school" && it.trackKey == "SPECIALIZED" })
    assertTrue(stored.any { it.organizationId == "org_civic" && it.trackKey == "PUBLIC" })
  }

  @Test
  fun bargRizanScreen_rendersCleanArchiveGalleryAndHonestEmptyStateWithoutCompetitionUi() {
    var openedVideoUrl = ""
    val showEmpty = mutableStateOf(true)
    val archiveVideos = listOf(
      BargRizanArchiveVideo(
        id = "br_arc_1",
        title = "هم‌نوازی تنبور زاگرس",
        description = "ضبط صحنه‌ای کرمانشاه",
        videoUrl = "https://www.aparat.com/v/zagros",
        published = true,
        sortOrder = 1L
      )
    )

    composeRule.setContent {
      BetmoTheme {
        BargRizanScreen(
          mediaItems = emptyList(),
          categories = SeedData.allInitialCategories,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVideo = {},
          onOpenContact = {},
          onOpenAdmin = {},
          archiveVideos = if (showEmpty.value) emptyList() else archiveVideos,
          onOpenInAppUrl = { _, url -> openedVideoUrl = url }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("هنوز ویدئویی در آرشیو برگ\u200Cریزان منتشر نشده است.").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("barg_submit_challenger_btn").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("برگزیدگان", substring = true).fetchSemanticsNodes().size)

    showEmpty.value = false
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("barg_rizan_list").performScrollToNode(hasTestTag("barg_archive_video_br_arc_1"))
    composeRule.onNodeWithTag("barg_archive_video_br_arc_1").assertIsDisplayed().performClick()
    assertEquals("https://www.aparat.com/v/zagros", openedVideoUrl)
  }

  @Test
  fun productAndHouseDetailScreens_showUnifiedProductsAndOwnerInfo() {
    val prod = ProductItem(
      id = "prod_test_1",
      ownerType = "HOUSE",
      ownerId = "house_violin",
      ownerTitle = "خانه ویولن",
      title = "کتاب متد نوین ویولن",
      description = "جلد اول متد آموزشی خانه ویولن کرمانشاه",
      productType = "DIGITAL",
      priceText = "۲۵۰,۰۰۰ تومان",
      saleStatus = "AVAILABLE",
      published = true
    )
    val house = SeedData.defaultHouses.first { it.id == "house_violin" }
    val showProduct = mutableStateOf(true)
    composeRule.setContent {
      BetmoTheme {
        if (showProduct.value) {
          ProductDetailScreen(
            product = prod,
            stores = emptyList(),
            venues = SeedData.defaultVenues,
            houses = SeedData.defaultHouses,
            organizations = SeedData.defaultOrganizations,
            events = SeedData.defaultEvents,
            contactSettings = SeedData.defaultContactSettings,
            onOpenInAppUrl = { _, _ -> },
            onOpenStore = {},
            onOpenVenue = {},
            onOpenHouse = {},
            onOpenOrganization = {},
            onOpenEvent = {},
            onOpenContact = {}
          )
        } else {
          HouseDetailScreen(
            house = house,
            contactSettings = SeedData.defaultContactSettings,
            portalSession = PortalAuthSession(),
            subscriptionConfig = HouseSubscriptionConfig(houseId = house.id),
            currentMembership = null
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("کتاب متد نوین ویولن").assertIsDisplayed()
    composeRule.onNodeWithText("هزینه / تعرفه: ۲۵۰,۰۰۰ تومان", substring = true).assertIsDisplayed()

    showProduct.value = false
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("house_detail_house_violin").assertIsDisplayed()
    composeRule.onNodeWithTag("house_features_card").assertIsDisplayed()
    composeRule.onNodeWithTag("house_detail_house_violin").performScrollToNode(hasTestTag("house_subscription_card"))
    composeRule.onNodeWithTag("house_subscription_card").assertIsDisplayed()
    composeRule.onAllNodesWithTag("product_card_prod_test_1").assertCountEquals(0)
  }

  @Test
  fun chatUploadValidation_enforces50MbLimitAndBlocksExecutables_andChatHubRendersNewControls() {
    assertTrue(ChatUploadValidator.validateChatUploadFile("score.pdf", 52_428_800L, "application/pdf").isSuccess)
    assertTrue(ChatUploadValidator.validateChatUploadFile("oversize.zip", 52_428_801L, "application/zip").isFailure)
    assertTrue(ChatUploadValidator.validateChatUploadFile("malware.apk", 1024L, "application/vnd.android.package-archive").isFailure)
    assertTrue(ChatUploadValidator.validateChatUploadFile("script.sh", 512L, "text/x-sh").isFailure)

    val acceptedUser = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_chat",
      displayName = "علی مرادی",
      role = UserRole.USER,
      chatRulesAccepted = true
    )
    composeRule.setContent {
      BetmoTheme {
        BtmoChatHubScreen(
          portalSession = acceptedUser,
          chatRooms = SeedData.defaultChatRooms,
          chatMessages = emptyList(),
          blockedUsers = emptyList(),
          organizations = SeedData.defaultOrganizations,
          groupProductions = emptyList(),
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
    composeRule.onNodeWithTag("chat_room_search_input").assertIsDisplayed()
    val firstRoomId = SeedData.defaultChatRooms.firstOrNull {
      !it.roomType.equals("MANAGEMENT", ignoreCase = true) &&
        !it.roomType.equals("TEAM_FORUM", ignoreCase = true) &&
        it.id != SeedData.TEAM_FORUM_ROOM_ID
    }?.id.orEmpty()
    composeRule.onNodeWithTag("chat_conversations_list").performScrollToNode(hasTestTag("chat_room_chip_$firstRoomId"))
    composeRule.onNodeWithTag("chat_room_chip_$firstRoomId").performClick()
    composeRule.waitForIdle()
    // Redundant 3-button attachment toolbar above composer must be removed
    composeRule.onAllNodesWithTag("chat_composer_actions_row").assertCountEquals(0)
    composeRule.onAllNodesWithTag("pick_chat_image_btn").assertCountEquals(0)
    composeRule.onAllNodesWithTag("pick_chat_video_btn").assertCountEquals(0)
    composeRule.onAllNodesWithTag("pick_chat_file_btn").assertCountEquals(0)
    // Core composer controls (emoji, input, voice mic, send, and paperclip) remain intact
    composeRule.onNodeWithTag("chat_emoji_picker_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_message_input").assertIsDisplayed()
    composeRule.onNodeWithTag("record_voice_message_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_open_attachment_sheet_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_message_input").performTextInput("سلام")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_send_btn").assertIsDisplayed()
    // Paperclip opens the full attachment bottom sheet with all options
    composeRule.onNodeWithTag("chat_open_attachment_sheet_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_attachment_picker_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("sheet_pick_image_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("sheet_pick_multi_images_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("sheet_pick_video_btn").assertIsDisplayed()
    composeRule.onAllNodesWithTag("sheet_pick_file_btn").assertCountEquals(1)
    composeRule.onNodeWithTag("sheet_pick_file_btn").assertIsEnabled().assert(hasClickAction())
    composeRule.onAllNodesWithTag("sheet_pick_link_btn").assertCountEquals(1)
    composeRule.onNodeWithTag("sheet_pick_link_btn").assertIsEnabled().assert(hasClickAction())
  }

  @Test
  fun talentPlanAndOunBaManScreens_displayFourPathsThreeLayersFourBranchesAndSixGenres() {
    composeRule.setContent {
      BetmoTheme {
        TalentPlanScreen(
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          currentUserName = "مهمان BTMO",
          onSubmitTalentRequest = { _, _, _, _, _ -> },
          onOpenOunBaMan = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("talent_plan_screen").performScrollToNode(hasText("کشف استعداد"))
    composeRule.onNodeWithText("کشف استعداد").assertIsDisplayed()
    composeRule.onNodeWithTag("talent_plan_screen").performScrollToNode(hasText("ساخت استعداد"))
    composeRule.onNodeWithText("ساخت استعداد").assertIsDisplayed()
    composeRule.onNodeWithTag("talent_plan_screen").performScrollToNode(hasTestTag("talent_plan_screen_apply_btn"))
    composeRule.onNodeWithTag("talent_plan_screen_apply_btn").assertIsDisplayed()
  }

  @Test
  fun bandExplorerScreen_removesOunBaManBranchesAndPreservesKermanshahMusicNightsBanner() {
    composeRule.setContent {
      BetmoTheme {
        CompositionLocalProvider(
          LocalMokGlobalBannerData provides MokGlobalBannerData(
            eventTimers = SeedData.defaultEventCountdownTimers
          )
        ) {
          BandExplorerScreen(
            selectedPath = null,
            contactSettings = SeedData.defaultContactSettings,
            onSelectPath = {},
            onOpenPathDetail = {},
            onOpenContact = {},
            eventTimers = SeedData.defaultEventCountdownTimers
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("band_header_banner").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("event_countdown_card_timer_kermanshah_nights").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("event_countdown_card_timer_band_showcase").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("band_oun_ba_man_section").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("oun_branch_DARK").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("oun_dark_genre_folk").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("global_lower_news_event_row"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("relocated_event_countdown_banner").assertIsDisplayed()
  }

  @Test
  fun btmoSubPageAndArcCoreScreens_renderSoonNoticeUntilPublishedByAdmin() {
    composeRule.setContent {
      BetmoTheme {
        BtmoSubPageDetailScreen(
          subPageKey = "btmo_soto_music",
          pages = emptyList(),
          externalLinks = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenLink = {},
          onOpenAngelsCenter = {},
          onOpenPerformances = {},
          onOpenPrograms = {},
          onOpenAdmin = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btmo_subpage_empty_state").assertIsDisplayed()
    composeRule.onNodeWithText("اطلاعات این بخش به‌زودی منتشر می‌شود.", substring = true).assertIsDisplayed()
  }

  @Test
  fun arcCoreScreen_rendersAdminPublishedContentWithoutEmptyState() {
    val publishedPage = CmsPage(
      id = "page_arc_brand",
      categoryId = "arc_branding",
      title = "هویت بصری هنرمندان کرمانشاه",
      content = "شرح خدمات برندینگ و مستندسازی",
      status = "PUBLISHED"
    )
    composeRule.setContent {
      BetmoTheme {
        ArcCoreSectionDetailScreen(
          sectionId = "arc_branding",
          pages = listOf(publishedPage),
          externalLinks = emptyList(),
          workshops = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenLink = {},
          onOpenWorkshopDetail = {},
          onOpenProgramsWorkshops = {},
          onOpenAdmin = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithTag("arc_core_empty_state").fetchSemanticsNodes().size)
    composeRule.onNodeWithText("هویت بصری هنرمندان کرمانشاه").assertIsDisplayed()
  }

  @Test
  fun supportTicketsNotificationsAndAuthThreeStepIndicator_workAsExpected() {
    val user = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_ticket",
      displayName = "نیما رفیعی",
      role = UserRole.USER
    )
    val ticket = SupportTicket(
      id = "t1",
      userId = "u_ticket",
      userName = "نیما رفیعی",
      subject = "پیگیری عضویت کانون دانشگاه آزاد",
      category = "MEMBERSHIP",
      status = "OPEN",
      priority = "NORMAL"
    )
    val notif = AppNotification(
      id = "n1",
      title = "فراخوان جدید کارگاه تار",
      body = "ثبت‌نام کارگاه آغاز شد",
      routeKey = "PROGRAMS",
      isRead = false
    )
    composeRule.setContent {
      BetmoTheme {
        SupportTicketsScreen(
          portalSession = user,
          tickets = listOf(ticket),
          ticketMessages = listOf(
            SupportTicketMessage(
              id = "tm1",
              ticketId = "t1",
              senderName = "پشتیبان BTMO",
              isAdmin = true,
              body = "درخواست شما در حال بررسی است."
            )
          ),
          onRequireAuth = {},
          onCreateTicket = { _, _, _, _ -> },
          onReplyTicket = { _, _ -> }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("support_tickets_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("create_ticket_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("ticket_card_t1").assertIsDisplayed()
  }

  @Test
  fun notificationsScreenAndAuthThreeStepIndicator_displayCorrectly() {
    val user = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_n",
      role = UserRole.USER
    )
    val notif = AppNotification(
      id = "n_22",
      title = "اطلاعیه تالار وحدت",
      body = "زمان اجرای شب‌های موسیقی اعلام شد",
      routeKey = "PERFORMANCES",
      isRead = false
    )
    var markedId = ""
    composeRule.setContent {
      BetmoTheme {
        NotificationsScreen(
          portalSession = user,
          notifications = listOf(notif),
          onMarkRead = { markedId = it },
          onOpenRoute = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("notifications_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("notification_card_n_22").performClick()
    assertEquals("n_22", markedId)
  }

  @Test
  fun authScreen_registerModeShowsThreeStepIndicator() {
    composeRule.setContent {
      BetmoTheme {
        AuthScreen(
          organizations = SeedData.defaultOrganizations,
          initialRegisterMode = true,
          registrationFormConfig = SeedData.defaultRegistrationFormConfig,
          onAuthenticated = {},
          onContinueAsVisitor = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("register_step_indicator").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun bargRizanScreen_rendersForestVideoBackgroundAndReadableTabs() {
    val items = listOf(
      MediaItem(id = "m_autumn", title = "تکنوازی سنتور پاییز", approved = true, active = true)
    )
    composeRule.setContent {
      BetmoTheme {
        BargRizanScreen(
          mediaItems = items,
          categories = SeedData.allInitialCategories,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVideo = {},
          onOpenContact = {},
          onOpenAdmin = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("barg_rizan_forest_video_bg").assertIsDisplayed()
    composeRule.onNodeWithTag("barg_rizan_hero_title").assertIsDisplayed()
    composeRule.onNodeWithText("برگ\u200Cریزان").assertIsDisplayed()
    composeRule.onNodeWithText("اجراهای ما در پلتفرم MOK").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("ویدئوهای منتخب آرشیو برگ\u200Cریزان").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("barg_rizan_filter_button").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("barg_submit_challenger_btn").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("barg_rizan_list").performScrollToNode(hasText("تکنوازی سنتور پاییز"))
    composeRule.onNodeWithText("تکنوازی سنتور پاییز").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("BTMO", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  @Config(qualifiers = "w800dp-h1280dp")
  fun bargRizanScreen_wideScreenSupportsMultiColumnShowcaseLayout() {
    val items = listOf(
      MediaItem(id = "m1", title = "اجرای ویولن ۱", approved = true, active = true),
      MediaItem(id = "m2", title = "اجرای پیانو ۲", approved = true, active = true),
      MediaItem(id = "m3", title = "اجرای تار ۳", approved = true, active = true)
    )
    composeRule.setContent {
      BetmoTheme {
        BargRizanScreen(
          mediaItems = items,
          categories = SeedData.allInitialCategories,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVideo = {},
          onOpenContact = {},
          onOpenAdmin = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("barg_rizan_forest_video_bg").assertIsDisplayed()
    composeRule.onNodeWithTag("barg_rizan_list").performScrollToNode(hasText("اجرای تار ۳"))
    composeRule.onNodeWithText("اجرای تار ۳").assertIsDisplayed()
  }

  @Test
  fun mokVisualIdentityScreens_renderMokLogoPianoVideoAndZeroBtmoDisplayText() {
    val screenStep = mutableIntStateOf(0)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (screenStep.intValue) {
          0 -> SplashScreen(onEnterApp = {})
          1 -> KermanshahLandingScreen(
            contactSettings = SeedData.defaultContactSettings,
            onEnterCommunity = {},
            onOpenWhereIsMyGuide = {},
            onOpenSupport = {}
          )
          2 -> AboutBtmoScreen(
            contactSettings = SeedData.defaultContactSettings,
            onOpenOrgTracks = {},
            onOpenPositions = {},
            onOpenHouses = {},
            onOpenClubs = {},
            onOpenAmbassadorPortal = {},
            onOpenChatHub = {},
            onOpenContact = {}
          )
          3 -> AuthScreen(
            organizations = SeedData.defaultOrganizations,
            onAuthenticated = {},
            onContinueAsVisitor = {}
          )
          4 -> BetmoTopBar(
            title = "خانه MOK",
            onOpenDrawer = {},
            onOpenElevator = {},
            onOpenSearch = {},
            showBtmoAccent = true
          )
          else -> BetmoContactFooter(
            contactSettings = SeedData.defaultContactSettings,
            onOpenContactPage = {}
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_piano_video_bg").assertIsDisplayed()
    composeRule.onNodeWithText("MOK").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("splash_register_button").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().assertIsDisplayed()

    screenStep.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("landing_piano_video_bg").assertIsDisplayed()
    composeRule.onNodeWithText("MOK").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("BTMO", substring = true).fetchSemanticsNodes().size)

    screenStep.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("about_btmo_title").assertIsDisplayed()
    composeRule.onNodeWithText("آشنایی با BTMO", substring = true).assertIsDisplayed()

    screenStep.intValue = 3
    composeRule.waitForIdle()
    composeRule.onNodeWithText("ورود مدیریت MOK").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("BTMO", substring = true).fetchSemanticsNodes().size)

    screenStep.intValue = 4
    composeRule.waitForIdle()
    composeRule.onNodeWithText("مرکز تخصصی MOK").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("BTMO", substring = true).fetchSemanticsNodes().size)

    screenStep.intValue = 5
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
    composeRule.onNodeWithText("اخبار MOK").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("تشکل‌های موسیقی کرمانشاه", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("BTMO", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  fun bandExplorerScreen_compactAccordionSingleOpenAndClassicSubcategories() {
    var selectedPath: BandSelectionPath? = null
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        BandExplorerScreen(
          selectedPath = null,
          contactSettings = SeedData.defaultContactSettings,
          onSelectPath = { selectedPath = it },
          onOpenPathDetail = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("band_main_title").assertIsDisplayed()
    composeRule.onNodeWithText("گروه‌نوازی").assertIsDisplayed()
    // All 4 pillars start collapsed initially
    assertEquals(0, composeRule.onAllNodesWithTag("band_cat_header_water_classic").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("band_cat_header_crust_classic").fetchSemanticsNodes().size)

    // Click Water to open it
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_pillar_header_water"))
    composeRule.onNodeWithTag("band_pillar_header_water").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_cat_header_water_classic"))
    composeRule.onNodeWithTag("band_cat_header_water_classic").assertIsDisplayed()

    // Clicking Crust closes Water (single-open accordion) and opens Crust
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_pillar_header_crust"))
    composeRule.onNodeWithTag("band_pillar_header_crust").performClick()
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithTag("band_cat_header_water_classic").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_cat_header_crust_classic"))
    composeRule.onNodeWithTag("band_cat_header_crust_classic").performClick()
    composeRule.waitForIdle()

    // Classic must show its 9 exact subcategories; click "کوارتت" -> Adult
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_sub_header_crust_classic_choral"))
    composeRule.onNodeWithTag("band_sub_header_crust_classic_choral").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("کرال (آواز گروهی)").assertIsDisplayed()
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_sub_header_crust_classic_quartet"))
    composeRule.onNodeWithTag("band_sub_header_crust_classic_quartet").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_age_crust_classic_quartet_adult"))
    composeRule.onNodeWithTag("band_age_crust_classic_quartet_adult").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals(BandPillarId.CRUST, selectedPath?.pillarId)
    assertEquals("classic", selectedPath?.categoryId)
    assertEquals("quartet", selectedPath?.subCategoryId)
    assertEquals(BandAgeGroup.ADULT, selectedPath?.ageGroup)

    // Switch to Core (closes Crust) and verify Fusion subcategories including سرود + گروه‌نوازی -> بزرگسال
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_pillar_header_core"))
    composeRule.onNodeWithTag("band_pillar_header_core").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithTag("band_cat_header_crust_classic").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_cat_header_core_fusion"))
    composeRule.onNodeWithTag("band_cat_header_core_fusion").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_sub_header_core_fusion_chorus_anthem"))
    composeRule.onNodeWithTag("band_sub_header_core_fusion_chorus_anthem").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_sub_header_core_fusion_group_performance"))
    composeRule.onNodeWithTag("band_sub_header_core_fusion_group_performance").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("گروه‌نوازی").assertIsDisplayed()
    composeRule.onNodeWithTag("band_sub_header_core_fusion_group_performance").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_age_core_fusion_group_performance_adult"))
    composeRule.onNodeWithTag("band_age_core_fusion_group_performance_adult").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("گروه‌نوازی / Core / تلفیقی / گروه‌نوازی / بزرگسال", selectedPath?.rtlBreadcrumb)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w900dp-h1280dp")
  fun bandExplorerScreen_wideLayoutDisplaysFourColumnsSideBySide() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        BandExplorerScreen(
          selectedPath = null,
          contactSettings = SeedData.defaultContactSettings,
          onSelectPath = {},
          onOpenPathDetail = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("band_four_column_grid").assertIsDisplayed()
    composeRule.onNodeWithTag("band_pillar_header_water").assertIsDisplayed()
    composeRule.onNodeWithTag("band_pillar_header_crust").assertIsDisplayed()
    composeRule.onNodeWithTag("band_pillar_header_mantle").assertIsDisplayed()
    composeRule.onNodeWithTag("band_pillar_header_core").assertIsDisplayed()
  }

  @Test
  fun kermanshahLandingScreen_conversionFunnelAndCollapsibleIntro() {
    var clickedEnter = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        KermanshahLandingScreen(
          contactSettings = SeedData.defaultContactSettings,
          onEnterCommunity = { clickedEnter = true },
          onOpenWhereIsMyGuide = {},
          onOpenSupport = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("landing_go_home_btn").performScrollTo().performClick()
    assertTrue(clickedEnter)

    // Intro details collapsed initially, then revealed when clicking "بیشتر / مطالعه کامل"
    assertEquals(0, composeRule.onAllNodesWithText("در MOK هر تشکل", substring = true).fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("landing_intro_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("در MOK هر تشکل", substring = true).assertIsDisplayed()
    composeRule.onNodeWithTag("landing_scroll_cue").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun goldenElevatorModal_fiveFloorsExpandCorridors() {
    var navigatedRouteKey = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        GoldenElevatorModal(
          floors = SeedData.defaultFloors,
          currentRouteKey = "COMMUNITY",
          onDismiss = {},
          onEnterFloorRoute = {},
          onEnterRouteKey = { navigatedRouteKey = it }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("elevator_floor_floor_1").assertIsDisplayed()
    composeRule.onNodeWithTag("golden_elevator_list").performScrollToNode(hasTestTag("elevator_floor_floor_3"))
    composeRule.onNodeWithTag("elevator_expand_floor_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("golden_elevator_list").performScrollToNode(hasTestTag("elevator_corridor_NEWS"))
    composeRule.onNodeWithTag("elevator_corridor_NEWS").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("NEWS", navigatedRouteKey)
  }

  @Test
  fun newsScreen_filtersLikesSingleToggleBookmarkAndGuestCommentGuard() {
    val likedIds = mutableStateOf(emptySet<String>())
    val bookmarkedIds = mutableStateOf(emptySet<String>())
    val posts = mutableStateListOf(
      NewsPost(
        id = "n1",
        title = "کنسرت پاییزی کرمانشاه",
        summary = "اطلاعیه اجرای ویژه",
        category = NewsCategory.PERFORMANCES.key,
        likesCount = 4
      ),
      NewsPost(
        id = "n2",
        title = "کارگاه آواز جمعی",
        summary = "دوره تخصصی آموزشی",
        category = NewsCategory.EDUCATION.key,
        likesCount = 1
      )
    )
    val comments = mutableStateListOf<NewsComment>()
    var authRequiredCount = 0
    val authed = mutableStateOf(false)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        NewsScreen(
          newsPosts = posts,
          comments = comments,
          likedNewsIds = likedIds.value,
          bookmarkedNewsIds = bookmarkedIds.value,
          session = PortalAuthSession(authenticated = authed.value, userId = "u1", displayName = "کاربر"),
          isEditor = false,
          contactSettings = SeedData.defaultContactSettings,
          onToggleLike = { id ->
            val idx = posts.indexOfFirst { it.id == id }
            if (idx >= 0) {
              val wasLiked = id in likedIds.value
              likedIds.value = if (wasLiked) likedIds.value - id else likedIds.value + id
              posts[idx] = posts[idx].copy(likesCount = if (wasLiked) posts[idx].likesCount - 1 else posts[idx].likesCount + 1)
            }
          },
          onToggleBookmark = { id ->
            bookmarkedIds.value = if (id in bookmarkedIds.value) bookmarkedIds.value - id else bookmarkedIds.value + id
          },
          onAddComment = { newsId, body ->
            comments.add(NewsComment(id = "c_${comments.size}", newsId = newsId, userId = "u1", userName = "کاربر", body = body))
          },
          onRequireAuth = { authRequiredCount++ },
          onOpenInAppUrl = { _, _ -> },
          onOpenAdminNews = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    // Requirement 4: Horizontal category toolbar is removed; all published news items display in one unified feed
    assertEquals(0, composeRule.onAllNodesWithTag("news_filter_row").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_card_n2"))
    composeRule.onNodeWithTag("news_card_n2").assertIsDisplayed()

    // Toggle like +1 / -1 on n1 in the unified feed
    composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_card_n1"))
    composeRule.onNodeWithTag("news_card_n1").assertIsDisplayed()
    composeRule.onNodeWithTag("news_like_btn_n1").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("5", composeRule.onNodeWithTag("news_like_count_n1").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString(""))
    composeRule.onNodeWithTag("news_like_btn_n1").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("4", composeRule.onNodeWithTag("news_like_count_n1").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString(""))

    // Bookmark toggle works cleanly without category toolbar
    composeRule.onNodeWithTag("news_bookmark_btn_n1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("news_bookmark_btn_n1").assertIsDisplayed()

    // Guest comment prompts auth
    composeRule.onNodeWithTag("news_comment_btn_n1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("news_comment_auth_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(1, authRequiredCount)

    // Authenticated user submits comment
    authed.value = true
    composeRule.onNodeWithTag("news_comment_btn_n1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("news_comment_input").performTextInput("بسیار عالی بود")
    composeRule.onNodeWithTag("news_comment_submit_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(1, comments.size)
  }

  @Test
  fun studentSectorAndStoresScreen_showHonestCategoryTracksAndCorridors() {
    val showStores = mutableStateOf(false)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (!showStores.value) {
          StudentSchoolSectorScreen(
            session = PortalAuthSession(),
            organizations = SeedData.defaultOrganizations,
            memberships = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            onRequestMembership = { _, _, _ -> },
            onRequireAuth = {},
            onOpenPosition = {},
            onOpenOrganization = {},
            onOpenPrograms = {},
            onOpenBargRizan = {},
            onOpenContact = {},
            onOpenSmartMembership = {}
          )
        } else {
          StoresScreen(
            stores = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenStore = {},
            onOpenContact = {},
            onOpenAdmin = {}
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("student_sector_smart_profile_btn"))
    composeRule.onNodeWithTag("student_sector_smart_profile_btn").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("student_grade_chip_کانون امام").fetchSemanticsNodes().size)

    showStores.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasTestTag("store_corridor_سازفروشی‌ها"))
    composeRule.onNodeWithTag("store_corridor_سازفروشی‌ها").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasText("فروشگاهی در راهرو «سازفروشی‌ها» ثبت نشده است"))
    composeRule.onNodeWithText("فروشگاهی در راهرو «سازفروشی‌ها» ثبت نشده است").assertIsDisplayed()
  }

  @Test
  fun specialPortals_atlasColorfulGoldenAndAmbassadorRenderAndGateProperly() {
    val step = mutableIntStateOf(0)
    var liaisonSubmitted = 0
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (step.intValue) {
          0 -> AtlasPortalScreen(
            portalSession = PortalAuthSession(authenticated = true),
            organizations = SeedData.defaultOrganizations,
            contactSettings = SeedData.defaultContactSettings,
            onSubmitRequest = { _, _, _, _, _ -> },
            onOpenAboutBtmo = {},
            onOpenClubs = {},
            onOpenContact = {}
          )
          1 -> ColorfulAssociationsPortalScreen(
            portalSession = PortalAuthSession(authenticated = true),
            organizations = SeedData.defaultOrganizations,
            contactSettings = SeedData.defaultContactSettings,
            onRequestOrgMembership = { _, _, _ -> },
            onSubmitRequest = { _, _, _, _, _ -> },
            onOpenAboutBtmo = {},
            onOpenContact = {}
          )
          2 -> GoldenAngelsPortalScreen(
            portalSession = PortalAuthSession(authenticated = true, angelsStatus = AngelsStatus.PENDING),
            organizations = SeedData.defaultOrganizations,
            contactSettings = SeedData.defaultContactSettings,
            onSubmitRequest = { _, _, _, _, _ -> },
            onOpenAboutBtmo = {},
            onOpenAngelsSkillCenter = {},
            onOpenContact = {}
          )
          else -> AmbassadorPortalScreen(
            portalSession = PortalAuthSession(authenticated = true),
            organizations = SeedData.defaultOrganizations,
            requests = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            onSubmitAmbassadorReferral = { _, _, _, _, _, _ -> },
            onSubmitRequest = { _, _, _, _, _ -> },
            onOpenContact = {},
            onSubmitAmbassadorWithLiaisons = { _, _, _, _, _, liaisons, _ ->
              liaisonSubmitted = liaisons.size
            }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("atlas_portal_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("atlas_gate_no").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("atlas_portal_screen").performScrollToNode(hasTestTag("atlas_portal_intro_section"))
    composeRule.onNodeWithTag("atlas_portal_intro_section").assertIsDisplayed()

    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("colorful_portal_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("colorful_portal_screen").performScrollToNode(hasTestTag("colorful_track_${AngelsColorGroup.BLUE.key}"))
    composeRule.onNodeWithTag("colorful_track_${AngelsColorGroup.BLUE.key}").assertIsDisplayed()

    step.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("golden_angels_portal_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("golden_angels_open_form_btn").performScrollTo().assertIsDisplayed()

    step.intValue = 3
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ambassador_portal_screen").performScrollToNode(hasTestTag("ambassador_apply_btn"))
    composeRule.onNodeWithTag("ambassador_apply_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ambassador_portal_screen").performScrollToNode(hasTestTag("ambassador_form_name"))
    composeRule.onNodeWithTag("ambassador_form_name").performScrollTo().performTextInput("کیانوش مرادی")
    composeRule.onNodeWithTag("ambassador_form_phone").performScrollTo().performTextInput("09181112233")
    composeRule.onNodeWithTag("ambassador_form_org_name").performScrollTo().performTextInput("کانون موسیقی مدرسه نمونه")
    composeRule.onNodeWithTag("ambassador_form_school").performScrollTo().performTextInput("دبیرستان شهید بهشتی")
    composeRule.onNodeWithTag("ambassador_add_liaison_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("liaison_name_1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ambassador_liaison_submit_btn").performScrollTo().performClick()
    assertEquals(2, liaisonSubmitted)
  }

  @Test
  fun clubsAndChatHub_enforceAngelsOnlyChatGuard() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ClubsScreen(
          clubs = SeedData.defaultClubs,
          joinedClubIds = emptySet(),
          contactSettings = SeedData.defaultContactSettings,
          onToggleJoinClub = {},
          onOpenInternalSpace = {},
          onOpenPublicBargRizan = {},
          onOpenContact = {},
          portalSession = PortalAuthSession(
            authenticated = true,
            position = UserPosition.ATLAS,
            angelsStatus = AngelsStatus.NONE
          )
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_banner_text").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_public"))
    composeRule.onNodeWithTag("clubs_bar_public").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_specialized"))
    composeRule.onNodeWithTag("clubs_bar_specialized").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_barg_rizan"))
    composeRule.onNodeWithTag("clubs_bar_barg_rizan").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_events"))
    composeRule.onNodeWithTag("clubs_bar_events").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("ورود به رویدادها").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("دسترسی سریع بخش‌های MOK").fetchSemanticsNodes().size)
  }

  @Test
  fun publicPositionDetail_showsUnifiedNoticeAndAssociationActivitiesAccordion() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PositionDetailScreen(
          positionConfig = SeedData.defaultPositions.first { it.positionKey == "PUBLIC" },
          portalSession = PortalAuthSession(authenticated = true, position = UserPosition.PUBLIC),
          contactSettings = SeedData.defaultContactSettings,
          onOpenPerformances = {},
          onOpenEvents = {},
          onOpenBargRizan = {},
          onOpenContact = {},
          onOpenHouses = {},
          onOpenClubs = {},
          onOpenChatHub = {},
          onOpenAngelsSkillCenter = {},
          onSubmitRequest = { _, _, _, _, _ -> }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("position_detail_screen_PUBLIC").performScrollToNode(hasTestTag("public_activities_toggle_btn"))
    composeRule.onNodeWithTag("public_activities_toggle_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("position_detail_screen_PUBLIC").performScrollToNode(hasTestTag("public_activities_list"))
    composeRule.onNodeWithTag("public_activities_list").assertIsDisplayed()
  }

  @Test
  fun programsScreen_hidesKermanshahNightsCalloutAndPreservesAllFourTabs() {
    val injectedCallout = InternalBanner(
      id = "banner_kermanshah_nights",
      title = "فراخوان شب‌های موسیقی کرمانشاه",
      subtitle = "کوتاه‌مدت یا بلندمدت؛ اجرای شما در خانه اختصاصی تشکل",
      placement = "PROGRAMS",
      targetRouteKey = "PROGRAMS",
      active = true
    )
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProgramsScreen(
          events = emptyList(),
          workshops = SeedData.defaultWorkshops,
          campaigns = emptyList(),
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          currentUserName = "کاربر ماک",
          isEditor = false,
          onOpenCampaign = {},
          onOpenInAppUrl = { _, _ -> },
          onSubmitRequest = { _, _, _, _, _ -> },
          onOpenContact = {},
          onOpenAdmin = {},
          internalBanners = listOf(injectedCallout)
        )
      }
    }
    composeRule.waitForIdle()

    listOf("programs_tab_0", "programs_tab_1", "programs_tab_2", "programs_tab_3").forEach { tabTag ->
      composeRule.onNodeWithTag(tabTag).assertIsDisplayed()
    }
    composeRule.onNodeWithText("۱. رویدادها").assertIsDisplayed()
    composeRule.onNodeWithText("۲. کارگاه‌ها").assertIsDisplayed()
    composeRule.onNodeWithText("۳. ART MUSIC").assertIsDisplayed()
    composeRule.onNodeWithText("۴. کلینیک موزیک").assertIsDisplayed()

    assertEquals(0, composeRule.onAllNodesWithText("فراخوان شب‌های موسیقی کرمانشاه", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("banner_kermanshah_nights").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("programs_music_nights_callout").fetchSemanticsNodes().size)
  }

  @Test
  fun proposalsPortalScreen_submitsRealSuggestionAndDisplaysAdminReply() {
    var capturedTitle = ""
    var capturedCategory = ""
    var capturedDesc = ""
    val sampleSuggestion = SuggestionItem(
      id = "sug_1",
      userId = "u_99",
      authorName = "آرمان رضایی",
      title = "کارگاه بداهه‌نوازی تار",
      category = SuggestionCategory.EDUCATION_WORKSHOP.key,
      description = "برگزاری مسترکلاس ماهانه بداهه‌نوازی ویژه هنرجویان",
      status = SuggestionStatus.ACCEPTED.key,
      adminResponse = "در برنامه فصل بهار قرار گرفت.",
      isPublicFeatured = true,
      createdAtText = "۱۴۰۴/۱۲/۰۱"
    )
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProposalsPortalScreen(
          portalSession = PortalAuthSession(authenticated = true, userId = "u_99", displayName = "آرمان رضایی"),
          suggestions = listOf(sampleSuggestion),
          contactSettings = SeedData.defaultContactSettings,
          onSubmitSuggestion = { t, c, d ->
            capturedTitle = t
            capturedCategory = c
            capturedDesc = d
          },
          onRequireAuth = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("proposals_portal_list").performScrollToNode(hasTestTag("suggestion_form_card"))
    composeRule.onNodeWithTag("suggestion_category_${SuggestionCategory.NEW_ORG_OR_EVENT.key}")
      .performScrollTo()
      .performClick()
    composeRule.onNodeWithTag("suggestion_title_input").performScrollTo().performTextInput("شب موسیقی فولکلور")
    composeRule.onNodeWithTag("suggestion_desc_input").performScrollTo().performTextInput("دعوت از گروه‌های بومی استان کرمانشاه")
    composeRule.onNodeWithTag("suggestion_submit_btn").performScrollTo().performClick()

    assertEquals("شب موسیقی فولکلور", capturedTitle)
    assertEquals(SuggestionCategory.NEW_ORG_OR_EVENT.key, capturedCategory)
    assertEquals("دعوت از گروه‌های بومی استان کرمانشاه", capturedDesc)

    composeRule.onNodeWithTag("proposals_portal_list").performScrollToNode(hasTestTag("suggestion_card_sug_1"))
    composeRule.onNodeWithText("در برنامه فصل بهار قرار گرفت.").assertIsDisplayed()
  }

  @Test
  fun notableMembersGazetteScreen_honestEmptyAndFourSectorFilterVerification() {
    val showMembers = mutableStateOf(false)
    val serverMembers = listOf(
      NotableMember(
        id = "nm_1",
        fullName = "ستاره مرادی",
        titleOrRole = "نوازنده برگزیده تار در گلدن انجلس",
        sector = NotableMemberSector.GOLDEN_ANGELS.key,
        organizationOrGroup = "گلدن انجلسها",
        instrumentOrSpecialty = "تار",
        achievementQuote = "اجرای برتر ماه",
        featured = true,
        published = true
      ),
      NotableMember(
        id = "nm_2",
        fullName = "پویا سلیمانی",
        titleOrRole = "سرپرست کلوب پاپ و تلفیقی",
        sector = NotableMemberSector.CLUB.key,
        organizationOrGroup = "کلوب موسیقی مدرن",
        instrumentOrSpecialty = "گیتار الکتریک",
        published = true
      ),
      NotableMember(
        id = "nm_3",
        fullName = "زهرا حیدری",
        titleOrRole = "عضو فعال تالار ساز کمانچه",
        sector = NotableMemberSector.HALL.key,
        instrumentOrSpecialty = "کمانچه",
        published = true
      ),
      NotableMember(
        id = "nm_4",
        fullName = "رامین خسروی",
        titleOrRole = "هنرمند ثبت‌شده اطلس MOK",
        sector = NotableMemberSector.ATLAS.key,
        instrumentOrSpecialty = "عود",
        published = true
      )
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        NotableMembersGazetteScreen(
          members = if (showMembers.value) serverMembers else emptyList(),
          isEditor = true,
          contactSettings = SeedData.defaultContactSettings,
          onOpenAdminHonorRoll = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    // Verify zero fake members when server list is empty
    composeRule.onNodeWithTag("notable_members_list").performScrollToNode(hasTestTag("notable_members_empty_notice"))
    composeRule.onNodeWithTag("notable_members_empty_notice").assertIsDisplayed()

    // Populate real server members and verify 4-sector filtering
    showMembers.value = true
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("notable_members_list").performScrollToNode(hasTestTag("gazette_member_card_nm_1"))
    composeRule.onNodeWithTag("gazette_member_card_nm_1").assertIsDisplayed()

    composeRule.onNodeWithTag("notable_members_list").performScrollToNode(hasTestTag("gazette_sector_ALL"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("gazette_sector_ATLAS").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("notable_members_list").performScrollToNode(hasTestTag("gazette_member_card_nm_4"))
    composeRule.onNodeWithTag("gazette_member_card_nm_4").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("gazette_member_card_nm_1").fetchSemanticsNodes().size)
  }

  @Test
  fun portalJsonMappers_andCreateOrganizationDialog_workEndToEnd() {
    val members = listOf(
      NotableMember(
        id = "nm_map_1",
        fullName = "مهرداد شریفی",
        titleOrRole = "نوازنده تنبور",
        sector = NotableMemberSector.HALL.key,
        featured = true,
        published = true
      )
    )
    val decodedMembers = PortalJsonMappers.mapNotableMembers(PortalJsonMappers.encodeNotableMembers(members))
    assertEquals(1, decodedMembers.size)
    assertEquals("مهرداد شریفی", decodedMembers.first().fullName)
    assertEquals(NotableMemberSector.HALL.key, decodedMembers.first().sector)

    val suggestions = listOf(
      SuggestionItem(
        id = "sug_map_1",
        userId = "u1",
        authorName = "نگین فرهادی",
        title = "نشست تخصصی صدابرداری",
        category = SuggestionCategory.EDUCATION_WORKSHOP.key,
        description = "برگزاری نشست مهندسی صدا برای گروه‌های جوان",
        status = SuggestionStatus.REVIEWED.key,
        adminResponse = "بررسی شد",
        isPublicFeatured = true
      )
    )
    val decodedSug = PortalJsonMappers.mapSuggestions(PortalJsonMappers.encodeSuggestions(suggestions))
    assertEquals(1, decodedSug.size)
    assertEquals("نشست تخصصی صدابرداری", decodedSug.first().title)
    assertEquals(SuggestionStatus.REVIEWED.key, decodedSug.first().status)

    var submittedOrg = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        CreateOrganizationDialog(
          initialName = "سینا الماسی",
          initialPhone = "09185554433",
          onDismiss = {},
          onSubmit = { _, _, orgName, _, _, _ -> submittedOrg = orgName }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("create_org_title_input").performScrollTo().performTextInput("کانون سازهای کوبه‌ای بیستون")
    composeRule.onNodeWithTag("create_org_desc_input").performScrollTo().performTextInput("گردهمایی نوازندگان دف و تنبک")
    composeRule.onNodeWithTag("create_org_submit_btn").performClick()
    assertEquals("کانون سازهای کوبه‌ای بیستون", submittedOrg)
  }

  @Test
  fun mokLuxuryElevator_cinematicRideAndSkipWorkCleanly() {
    var enteredRouteKey = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = false) {
        GoldenElevatorModal(
          floors = SeedData.defaultFloors,
          currentRouteKey = "COMMUNITY",
          onDismiss = {},
          onEnterFloorRoute = { enteredRouteKey = it.routeKey }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("elevator_digital_indicator").assertIsDisplayed()
    composeRule.onNodeWithTag("elevator_cabin_viewport").assertIsDisplayed()
    composeRule.onNodeWithTag("golden_elevator_list").performScrollToNode(hasTestTag("elevator_enter_PERFORMANCES"))

    composeRule.mainClock.autoAdvance = false
    composeRule.onNodeWithTag("elevator_enter_PERFORMANCES").performClick()

    composeRule.mainClock.advanceTimeBy(180)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("elevator_doors_overlay").assertExists()
    composeRule.onNodeWithTag("elevator_skip_ride_btn").assertIsDisplayed().performClick()
    composeRule.mainClock.autoAdvance = true
    composeRule.mainClock.advanceTimeBy(100)
    composeRule.waitForIdle()

    assertEquals("PERFORMANCES", enteredRouteKey)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w900dp-h1280dp")
  fun mokLuxuryElevator_wideScreenAndFullRideSequence_completeCorridorReveal() {
    var enteredRouteKey = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = false) {
        GoldenElevatorModal(
          floors = SeedData.defaultFloors,
          currentRouteKey = "COMMUNITY",
          onDismiss = {},
          onEnterFloorRoute = { enteredRouteKey = it.routeKey }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("elevator_cabin_viewport").assertIsDisplayed()
    composeRule.onNodeWithTag("golden_elevator_list").performScrollToNode(hasTestTag("elevator_floor_floor_5"))
    composeRule.onNodeWithTag("elevator_floor_floor_5").assertIsDisplayed()
    composeRule.onNodeWithTag("golden_elevator_list").performScrollToNode(hasTestTag("elevator_enter_BARG_RIZAN"))

    composeRule.mainClock.autoAdvance = false
    composeRule.onNodeWithTag("elevator_enter_BARG_RIZAN").performClick()

    // Doors close (220ms) + move (420ms) + enter arrival corridor reveal (~740ms)
    composeRule.mainClock.advanceTimeBy(740)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("elevator_corridor_reveal").assertExists()

    composeRule.mainClock.autoAdvance = true
    composeRule.mainClock.advanceTimeBy(600)
    composeRule.waitForIdle()
    assertEquals("BARG_RIZAN", enteredRouteKey)
  }

  @Test
  fun supportHelpDialog_hidesCrispChatWhenDisabledAndShowsWhenEnabled() {
    val showCrisp = mutableStateOf(false)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        SupportHelpDialog(
          contactSettings = SeedData.defaultContactSettings,
          onDismiss = {},
          onOpenContactPage = {},
          onOpenCrispChat = if (showCrisp.value) { {} } else null,
          onOpenSupportTickets = {}
        )
      }
    }
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithTag("support_dialog_crisp_btn").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("support_dialog_tickets_btn").assertIsDisplayed()
    composeRule.onNodeWithText("ارسال و پیگیری تیکت پشتیبانی").assertIsDisplayed()

    showCrisp.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("support_dialog_crisp_btn").assertIsDisplayed()
  }

  @Test
  fun programsScreen_rendersArkMusicWithFourPillarsAndMusicClinicThreeSteps() {
    var submittedClinicTarget = ""
    var artEducationClicks = 0
    var artNightsClicked = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProgramsScreen(
          events = SeedData.defaultEvents,
          workshops = SeedData.defaultWorkshops,
          campaigns = emptyList(),
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          currentUserName = "سارا کریمی",
          isEditor = false,
          onOpenCampaign = {},
          onOpenInAppUrl = { _, _ -> },
          onSubmitRequest = { _, _, reqType, target, _ ->
            if (reqType == "MUSIC_CLINIC") submittedClinicTarget = target
          },
          onOpenContact = {},
          onOpenAdmin = {},
          onOpenMusicEducation = { artEducationClicks++ },
          onOpenSixEvent = { key ->
            if (key == com.example.data.model.MokEventKey.MUSIC_NIGHTS) artNightsClicked = true
          }
        )
      }
    }
    composeRule.waitForIdle()

    // Tab 2: ART MUSIC (4 branches + BRANDING/TRYNG/LEARNING cards)
    composeRule.onNodeWithTag("programs_tab_2").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ark_music_hero").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("art_music_main_title").assertIsDisplayed()
    composeRule.onNodeWithText("ART MUSIC | طرح بزرگ استعدادیابی موسیقی").assertIsDisplayed()
    composeRule.onNodeWithTag("ark_talent_pillars_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ark_pillar_discovery").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("art_card_branding").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("art_card_tryng").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("ark_pillar_blooming").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("art_card_learning_blooming").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("ark_pillar_nurturing").performScrollTo().assertIsDisplayed().assert(hasClickAction().not())
    composeRule.onNodeWithTag("ark_pillar_building").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("art_card_learning_building").performScrollTo().assertIsDisplayed().performClick()
    assertEquals(3, artEducationClicks)
    assertTrue(artNightsClicked)
    assertEquals(0, composeRule.onAllNodesWithTag("ark_tab_0").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("arc_discovery_inquiry_card").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("BETMO", substring = true).fetchSemanticsNodes().size)

    // Tab 3: کلینیک موسیقی (توضیح اصلی، ۳ کارت ایستا هم‌سطح افقی، ۹ موضوع مشاوره و فرم واحد درخواست)
    composeRule.onNodeWithTag("programs_tab_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_clinic_main_description").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText(SeedData.musicClinicMainDescription).assertIsDisplayed()
    val card1Bounds = composeRule.onNodeWithTag("music_clinic_category_card_freelancing").performScrollTo().assertIsDisplayed().assert(hasClickAction().not()).fetchSemanticsNode().boundsInRoot
    val card2Bounds = composeRule.onNodeWithTag("music_clinic_category_card_mental_exercises").performScrollTo().assertIsDisplayed().assert(hasClickAction().not()).fetchSemanticsNode().boundsInRoot
    val card3Bounds = composeRule.onNodeWithTag("music_clinic_category_card_learn_to_learn").performScrollTo().assertIsDisplayed().assert(hasClickAction().not()).fetchSemanticsNode().boundsInRoot
    assertEquals(card1Bounds.top, card2Bounds.top, 2f)
    assertEquals(card1Bounds.top, card3Bounds.top, 2f)
    assertEquals(card1Bounds.height, card2Bounds.height, 2f)
    assertEquals(card1Bounds.height, card3Bounds.height, 2f)
    assertEquals(card1Bounds.width, card2Bounds.width, 4f)
    assertEquals(card1Bounds.width, card3Bounds.width, 4f)
    composeRule.onNodeWithText("فریلنسری").assertIsDisplayed()
    composeRule.onNodeWithText("Freelancing").assertIsDisplayed()
    composeRule.onNodeWithText("بهبود نوازندگی").assertIsDisplayed()
    composeRule.onNodeWithText("تمرین‌های ذهنی").assertIsDisplayed()
    composeRule.onNodeWithText("Mental Exercises").assertIsDisplayed()
    composeRule.onNodeWithText("ترمیم نوازندگی").assertIsDisplayed()
    composeRule.onNodeWithText("یادگیری").assertIsDisplayed()
    composeRule.onNodeWithText("Learn to Learn").assertIsDisplayed()
    composeRule.onNodeWithText("درمان نوازندگی").assertIsDisplayed()
    composeRule.onNodeWithTag("music_clinic_focus_categories_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("clinic_problem_card_clinic_prob_1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("clinic_problem_card_clinic_prob_9").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("clinic_problem_card_clinic_prob_10").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("clinic_problem_checkbox_clinic_prob_1").performScrollTo().performClick()
    composeRule.onNodeWithTag("music_clinic_problem_desc_input").performScrollTo().performTextInput("تصحیح آرشه‌کشی ویولن")
    composeRule.onNodeWithTag("music_clinic_phone_input").performScrollTo().performTextInput("09181234567")
    composeRule.onNodeWithTag("music_clinic_instrument_input").performScrollTo().performTextInput("ویولن")
    composeRule.onNodeWithTag("music_clinic_submit_btn").performScrollTo()
    composeRule.onNodeWithText("ارسال درخواست مشاوره").assertIsDisplayed()
    composeRule.onNodeWithTag("music_clinic_submit_btn").performClick()
    composeRule.waitForIdle()
    assertTrue(submittedClinicTarget.contains("ترس از اجرا و استرس هنگام اجرا"))
  }

  @Test
  fun campaignsAndPdfExporter_handleActiveInactiveStatesRequirementsAndPdfGeneration() {
    val activeCamp = Campaign(
      id = "camp_active",
      title = "پویش ارکستر زهی کرمانشاه",
      colorCategory = "BLUE",
      status = "ACTIVE",
      requirements = listOf(
        CampaignRequirement(instrument = "ویولن", count = 4, parts = listOf("ویولن اول", "ویولن دوم")),
        CampaignRequirement(instrument = "ویولنسل", count = 2, parts = listOf("پارت باس"))
      ),
      linkedVenueNames = listOf("تالار انتظار")
    )
    val inactiveCamp = Campaign(
      id = "camp_inactive",
      title = "پویش فصل گذشته",
      colorCategory = "RED",
      status = "INACTIVE"
    )

    val encoded = CampaignRequirementsCodec.encodeIntoConditions("شرایط عمومی پویش", activeCamp.requirements, activeCamp.linkedVenueNames)
    val (cleanCond, decodedReqs, decodedVenues) = CampaignRequirementsCodec.decodeFromConditions(encoded)
    assertEquals("شرایط عمومی پویش", cleanCond)
    assertEquals(2, decodedReqs.size)
    assertEquals("ویولن", decodedReqs[0].instrument)
    assertEquals(listOf("تالار انتظار"), decodedVenues)

    val reportLines = CampaignPdfExporter.buildCampaignReportLines(activeCamp)
    assertTrue(reportLines.any { it.contains("پویش ارکستر زهی کرمانشاه") })
    assertTrue(reportLines.any { it.contains("ACTIVE") })
    assertTrue(reportLines.any { it.contains("ویولن") && it.contains("4") })
    assertTrue(reportLines.any { it.contains("تالار انتظار") })

    var submittedInst = ""
    var submittedPart = ""
    val selectedCamp = mutableStateOf<Campaign?>(null)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (selectedCamp.value == null) {
          CampaignsScreen(
            campaigns = listOf(activeCamp, inactiveCamp),
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenCampaign = {},
            onOpenOunBaMan = {},
            onOpenContact = {},
            onOpenAdmin = {}
          )
        } else {
          CampaignDetailScreen(
            campaign = selectedCamp.value,
            contactSettings = SeedData.defaultContactSettings,
            onOpenInAppUrl = { _, _ -> },
            onOpenContact = {},
            portalSession = PortalAuthSession(authenticated = true, displayName = "کیانوش احمدی", role = UserRole.USER),
            currentUserName = "کیانوش احمدی",
            onSubmitCampaignParticipation = { _, _, _, _, inst, part ->
              submittedInst = inst
              submittedPart = part
            }
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("campaigns_list").performScrollToNode(hasTestTag("campaign_card_camp_active"))
    composeRule.onNodeWithTag("campaign_status_badge_camp_active", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("campaigns_list").performScrollToNode(hasTestTag("campaigns_join_btn_camp_active"))
    composeRule.onNodeWithTag("campaigns_join_btn_camp_active").assertIsEnabled()
    composeRule.onNodeWithTag("campaigns_list").performScrollToNode(hasTestTag("campaign_card_camp_inactive"))
    composeRule.onNodeWithTag("campaign_status_badge_camp_inactive", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("campaigns_list").performScrollToNode(hasTestTag("campaigns_join_btn_camp_inactive"))
    composeRule.onNodeWithTag("campaigns_join_btn_camp_inactive").assertIsNotEnabled()

    selectedCamp.value = activeCamp
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("campaign_detail_list").performScrollToNode(hasTestTag("campaign_requirements_section"))
    composeRule.onNodeWithTag("campaign_requirements_section").assertIsDisplayed()
    composeRule.onNodeWithTag("campaign_detail_list").performScrollToNode(hasTestTag("campaign_detail_join_btn"))
    composeRule.onNodeWithTag("campaign_detail_join_btn").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("campaign_dialog_phone").performScrollTo().performTextInput("09187654321")
    composeRule.onNodeWithTag("campaign_dialog_req_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("campaign_dialog_part_0").performScrollTo().performClick()
    composeRule.onNodeWithTag("campaign_dialog_submit").performClick()
    composeRule.waitForIdle()
    assertEquals("ویولنسل", submittedInst)
    assertEquals("پارت باس", submittedPart)
  }

  @Test
  fun performancesAndOrganizationAtlasAngelsSection_supportDualModeAndDynamicGazetteSubmission() {
    var capturedSavedMember: NotableMember? = null
    val isAdminState = mutableStateOf(false)
    val step = mutableIntStateOf(0)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (step.intValue == 0) {
          PerformancesScreen(
            venues = SeedData.defaultVenues,
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenVenue = {},
            onOpenBargRizan = {},
            onOpenContact = {},
            onOpenAdmin = {}
          )
        } else {
          androidx.compose.foundation.layout.Column(
            modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
          ) {
            OrganizationAtlasAngelsSection(
              organizationName = "کانون موسیقی دانشگاه آزاد",
              notableMembers = listOf(
                NotableMember(
                  id = "nm_dyn_1",
                  fullName = "مهشید کریمی",
                  sector = NotableMemberSector.ATLAS.key,
                  organizationOrGroup = "کانون موسیقی دانشگاه آزاد",
                  instrumentOrSpecialty = "تار",
                  published = true
                )
              ),
              currentUserName = "",
              canManageCards = isAdminState.value,
              onUploadPhoto = { _, _, _, onUploaded, _ -> onUploaded("") },
              onSaveMember = { member -> capturedSavedMember = member }
            )
          }
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("venue_type_tab_SOCIETY").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("society_section_header").assertIsDisplayed()
    composeRule.onNodeWithTag("club_main_card_general").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_specialized"))
    composeRule.onNodeWithTag("club_main_card_specialized").assertIsDisplayed()
    composeRule.onAllNodesWithTag("performances_dual_audience_card").assertCountEquals(0)

    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("org_gazette_member_card_nm_dyn_1").performScrollTo().assertIsDisplayed()
    // Regular user cannot see management button
    composeRule.onAllNodesWithTag("org_gazette_toggle_form_btn").assertCountEquals(0)

    // Switch to authenticated admin: add-card button and form appear
    isAdminState.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("org_gazette_toggle_form_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("org_gazette_first_name").performScrollTo().performTextInput("آرش")
    composeRule.onNodeWithTag("org_gazette_last_name").performScrollTo().performTextInput("مرادی")
    composeRule.onNodeWithTag("org_gazette_instrument").performScrollTo().performTextInput("سنتور")
    composeRule.onNodeWithTag("org_gazette_submit_btn").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals("آرش مرادی", capturedSavedMember?.fullName)
    assertEquals(NotableMemberSector.ATLAS.key, capturedSavedMember?.sector)
    assertEquals("سنتور", capturedSavedMember?.instrumentOrSpecialty)
  }

  @Test
  fun musicServicesScreen_rendersThreeCoreServicesAndSubmitsRequest() {
    var submittedType = ""
    var submittedTarget = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        StoresScreen(
          stores = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenStore = {},
          onOpenContact = {},
          onOpenAdmin = {},
          servicesOnlyMode = true,
          currentUserName = "مبینا رشیدی",
          onSubmitServiceRequest = { _, _, reqType, target, _ ->
            submittedType = reqType
            submittedTarget = target
          }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("music_services_screen").performScrollToNode(hasTestTag("music_service_card_nails"))
    composeRule.onNodeWithTag("music_service_card_nails").assertIsDisplayed()
    composeRule.onNodeWithTag("music_services_screen").performScrollToNode(hasTestTag("music_service_card_accessories"))
    composeRule.onNodeWithTag("music_service_card_accessories").assertIsDisplayed()
    composeRule.onNodeWithTag("music_services_screen").performScrollToNode(hasTestTag("music_service_card_paint"))
    composeRule.onNodeWithTag("music_service_card_paint").assertIsDisplayed()

    composeRule.onNodeWithTag("music_service_card_paint_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("request_dialog_phone").performTextInput("09181112233")
    composeRule.onNodeWithTag("request_dialog_description").performTextInput("نقاشی سنتی روی صفحه تار")
    composeRule.onNodeWithTag("submit_request_confirm").performClick()
    composeRule.waitForIdle()

    assertEquals("MUSIC_SERVICE", submittedType)
    assertEquals("نقاشی روی سازها", submittedTarget)
  }

  @Test
  fun performancesScreen_rendersFourExecutionSpacesIncludingHouses() {
    var openedHouseId = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PerformancesScreen(
          venues = SeedData.defaultVenues,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVenue = {},
          onOpenBargRizan = {},
          onOpenContact = {},
          onOpenAdmin = {},
          houses = SeedData.defaultHouses,
          onOpenHouse = { openedHouseId = it }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("venue_type_tab_HALL").assertIsDisplayed()
    composeRule.onNodeWithTag("venue_type_tab_CLUB").assertIsDisplayed()
    composeRule.onNodeWithTag("venue_type_tab_SOCIETY").assertIsDisplayed()
    composeRule.onNodeWithTag("venue_type_tab_HOUSE").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    val firstHouse = SeedData.defaultHouses.first()
    composeRule.onNodeWithTag("performances_list")
      .performScrollToNode(hasTestTag("perf_house_card_${firstHouse.id}"))
    composeRule.onNodeWithTag("perf_house_card_${firstHouse.id}").performClick()
    assertEquals(firstHouse.id, openedHouseId)
  }

  @Test
  fun atlasPortalScreen_embedsNotableMembersGazetteSection() {
    val sampleMember = NotableMember(
      id = "nm_atlas_merged_1",
      fullName = "سینا نادری",
      sector = NotableMemberSector.ATLAS.key,
      organizationOrGroup = "اطلس موسیقی MOK",
      instrumentOrSpecialty = "کمانچه",
      published = true
    )
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        AtlasPortalScreen(
          portalSession = PortalAuthSession(authenticated = true, displayName = "سینا نادری"),
          organizations = SeedData.defaultOrganizations,
          contactSettings = SeedData.defaultContactSettings,
          onSubmitRequest = { _, _, _, _, _ -> },
          onOpenAboutBtmo = {},
          onOpenClubs = {},
          onOpenContact = {},
          notableMembers = listOf(sampleMember)
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("atlas_portal_screen").performScrollToNode(hasTestTag("atlas_notable_members_section"))
    composeRule.onNodeWithTag("atlas_notable_members_section").assertIsDisplayed()
    composeRule.onNodeWithTag("atlas_portal_screen").performScrollToNode(hasTestTag("org_gazette_member_card_nm_atlas_merged_1"))
    composeRule.onNodeWithTag("org_gazette_member_card_nm_atlas_merged_1").assertIsDisplayed()
  }

  @Test
  fun landingAndOnboarding_offerDirectGuestHomeAccessWithoutForcingOrg() {
    var landingWentHome = false
    var onboardingWentHome = false
    val showOnboarding = mutableStateOf(false)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (!showOnboarding.value) {
          KermanshahLandingScreen(
            contactSettings = SeedData.defaultContactSettings,
            onEnterCommunity = {},
            onOpenWhereIsMyGuide = {},
            onOpenSupport = {},
            onOpenHomeGuest = { landingWentHome = true }
          )
        } else {
          CommunityOnboardingScreen(
            organizations = SeedData.defaultOrganizations,
            selectedOrganizationId = "",
            onSelectOrganization = {},
            onContinueWithoutOrg = {},
            onOpenPositions = {},
            onGoHome = { onboardingWentHome = true }
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("landing_go_home_btn").performScrollTo().performClick()
    assertTrue(landingWentHome)

    showOnboarding.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("onboarding_go_home_btn").performScrollTo().performClick()
    assertTrue(onboardingWentHome)
  }

  @Test
  fun homeScreen_displaysExactEightIconGridAndCallbacks() {
    val openedSections = mutableListOf<String>()
    var openedClubs = false
    var openedBand = false
    var openedPaykarha = false
    var openedClinicMusic = false
    var openedSuggestions = false
    var openedAboutBtmo = false
    var openedPerfTab = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        QuickAccessHubScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenClubs = { openedClubs = true },
          onOpenBand = { openedBand = true },
          onOpenMainSection = { openedSections.add(it) },
          onOpenPaykarha = { openedPaykarha = true },
          onOpenClinicMusic = { openedClinicMusic = true },
          onOpenContact = {},
          onOpenSuggestions = { openedSuggestions = true },
          onOpenAboutBtmo = { openedAboutBtmo = true },
          onOpenPerformancesTab = { openedPerfTab = it }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("quick_access_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("home_clubs_featured_btn").performScrollTo().performClick()
    assertTrue(openedClubs)
    composeRule.onNodeWithText("به تولیدات موسیقی کرمانشاه گوش بسپارید.").assertIsDisplayed()

    composeRule.onNodeWithTag("quick_access_screen").performScrollToNode(hasTestTag("home_main_grid_section"))
    composeRule.onNodeWithTag("home_grid_row_1").assertIsDisplayed()
    composeRule.onNodeWithTag("home_grid_row_2").assertIsDisplayed()
    composeRule.onNodeWithTag("home_grid_extra_row").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("home_grid_band").performScrollTo().performClick()
    assertTrue(openedBand)
    composeRule.onNodeWithTag("home_grid_stores").performScrollTo().performClick()
    composeRule.onNodeWithTag("home_grid_community").performScrollTo().performClick()
    composeRule.onNodeWithTag("home_grid_paykarha").performScrollTo().performClick()
    assertTrue(openedPaykarha)

    composeRule.onNodeWithTag("home_grid_programs").performScrollTo().performClick()
    composeRule.onNodeWithTag("home_grid_clinic_music").performScrollTo().performClick()
    assertTrue(openedClinicMusic)
    composeRule.onNodeWithTag("home_grid_arc_music").performScrollTo().performClick()
    composeRule.onNodeWithTag("home_grid_suggestions").performScrollTo().performClick()
    assertTrue(openedSuggestions)

    composeRule.onNodeWithTag("home_grid_about_btmo").performScrollTo().performClick()
    assertTrue(openedAboutBtmo)
    composeRule.onNodeWithTag("home_grid_club_space").performScrollTo().performClick()
    assertEquals("CLUB", openedPerfTab)
    composeRule.onNodeWithTag("home_grid_saraye_space").performScrollTo().performClick()
    assertEquals("HOUSE", openedPerfTab)
    composeRule.onNodeWithTag("home_grid_hall_space").performScrollTo().performClick()
    assertEquals("HALL", openedPerfTab)

    assertEquals(listOf("stores", "community", "programs", "arc-music"), openedSections)
  }

  @Test
  fun arcCoreSections_learningAndBranding_renderHelpfulContentWithoutEmptyState() {
    val sectionState = mutableStateOf("arc_learning")
    var openedBtmo = false
    var openedTalent = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ArcCoreSectionDetailScreen(
          sectionId = sectionState.value,
          pages = emptyList(),
          externalLinks = emptyList(),
          workshops = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenLink = {},
          onOpenWorkshopDetail = {},
          onOpenProgramsWorkshops = {},
          onOpenAdmin = {},
          onOpenContact = {},
          onOpenAboutBtmo = { openedBtmo = true },
          onOpenTalentPlan = { openedTalent = true }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("arc_learning_guide_card").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("arc_core_empty_state").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("arc_core_learning_btmo_btn").performScrollTo().performClick()
    assertTrue(openedBtmo)

    sectionState.value = "arc_branding"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("arc_branding_guide_card").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("arc_core_empty_state").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("arc_core_branding_talent_btn").performScrollTo().performClick()
    assertTrue(openedTalent)
  }

  @Test
  fun communityScreen_omitsLegacyProductionAudienceCardAndPreservesOrgs() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        CommunityScreen(
          categories = SeedData.communityGroups,
          contactSettings = SeedData.defaultContactSettings,
          onOpenGroup = {},
          onOpenContact = {},
          organizations = SeedData.defaultOrganizations,
          onOpenOrganization = {}
        )
      }
    }
    composeRule.waitForIdle()

    // Duplicate lower section and production/audience separation card removed; multi-org membership note preserved
    assertEquals(0, composeRule.onAllNodesWithText("صفحات اختصاصی تشکل‌های مستقل").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("شاخه‌های ارتباطی و زیرمجموعه‌های تشکل‌ها").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("community_production_audience_card").fetchSemanticsNodes().size)
    composeRule.onNodeWithText("در بیش از یک تشکل", substring = true).assertIsDisplayed()
  }

  @Test
  fun programsScreen_guestAuthRedirectPreservesTabAndMusicClinicDraftPersists() {
    var authRedirectTab = -1
    var latestDraft = com.example.data.repository.MusicClinicDraft(
      service = "د. ریتم و زمان‌بندی",
      name = "مریم بهرامی",
      phone = "09185554433",
      notes = "تمرین مترونوم"
    )
    val visibleGuestEvent = MusicEvent(
      id = "ev_guest_redirect_sample",
      title = "هم‌نوازی تخصصی مهمان",
      status = EventLifecycleStatus.PUBLISHED.key
    )
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProgramsScreen(
          events = listOf(visibleGuestEvent) + SeedData.defaultEvents,
          workshops = SeedData.defaultWorkshops,
          campaigns = emptyList(),
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          currentUserName = "مهمان MOK",
          isEditor = false,
          onOpenCampaign = {},
          onOpenInAppUrl = { _, _ -> },
          onSubmitRequest = { _, _, _, _, _ -> },
          onOpenContact = {},
          onOpenAdmin = {},
          portalSession = PortalAuthSession(authenticated = false),
          musicClinicDraft = latestDraft,
          onMusicClinicDraftChange = { latestDraft = it },
          onRequireAuth = { authRedirectTab = it }
        )
      }
    }
    composeRule.waitForIdle()

    val firstEventId = visibleGuestEvent.id
    composeRule.onNodeWithTag("programs_list")
      .performScrollToNode(hasTestTag("event_register_btn_$firstEventId"))
    composeRule.onNodeWithTag("event_register_btn_$firstEventId").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("event_reg_name_input").performTextInput("مریم بهرامی")
    composeRule.onNodeWithTag("event_reg_phone_input").performTextInput("09185554433")
    composeRule.onNodeWithTag("event_reg_submit_btn").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("programs_tab_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_clinic_problem_desc_input").performScrollTo().performTextInput(" و پیوستگی ریتم")
    composeRule.waitForIdle()
    assertTrue(latestDraft.notes.contains("تمرین مترونوم"))
    assertTrue(latestDraft.problemDescription.contains("پیوستگی ریتم"))
  }

  @Test
  fun programsScreen_deduplicatesByIdWhilePreservingDistinctProgramsAndTabSwitching() {
    val duplicateEvents = listOf(
      MusicEvent(id = "ev_dup", title = "رویداد تکراری شناسه", status = "ACTIVE"),
      MusicEvent(id = " ev_dup ", title = "رویداد تکراری شناسه", status = "ACTIVE"),
      MusicEvent(id = "ev_distinct_1", title = "شب هم‌نوازی پاییزی", status = "ACTIVE"),
      MusicEvent(id = "ev_distinct_2", title = "شب هم‌نوازی پاییزی", status = "ACTIVE")
    )
    val duplicateWorkshops = listOf(
      Workshop(id = "ws_dup", title = "کارگاه تکراری شناسه", free = true, active = true),
      Workshop(id = "ws_dup", title = "کارگاه تکراری شناسه", free = true, active = true),
      Workshop(id = "ws_other", title = "کارگاه مستقل صدابرداری", free = false, active = true)
    )
    val duplicateCampaigns = listOf(
      Campaign(id = "camp_dup", title = "پویش اون با من", ounBaMan = true, status = "ACTIVE"),
      Campaign(id = "camp_dup", title = "پویش اون با من", ounBaMan = true, status = "ACTIVE")
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProgramsScreen(
          events = duplicateEvents,
          workshops = duplicateWorkshops,
          campaigns = duplicateCampaigns,
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          currentUserName = "کاربر تست",
          isEditor = false,
          onOpenCampaign = {},
          onOpenInAppUrl = { _, _ -> },
          onSubmitRequest = { _, _, _, _, _ -> },
          onOpenContact = {},
          onOpenAdmin = {}
        )
      }
    }
    composeRule.waitForIdle()

    // Duplicate ID collapses to 1 card, distinct IDs with identical title stay 2 cards
    composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("event_register_btn_ev_dup"))
    assertEquals(1, composeRule.onAllNodesWithTag("event_register_btn_ev_dup").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("event_register_btn_ev_distinct_1"))
    assertEquals(1, composeRule.onAllNodesWithTag("event_register_btn_ev_distinct_1").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("event_register_btn_ev_distinct_2"))
    assertEquals(1, composeRule.onAllNodesWithTag("event_register_btn_ev_distinct_2").fetchSemanticsNodes().size)

    // Verify there are 4 tabs (Events, Workshops, ARC MUSIC, Music Clinic) and switching works cleanly
    assertEquals(0, composeRule.onAllNodesWithTag("programs_tab_4").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("۳. ارک موسیقی", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)

    // Switch through Workshops, ARC MUSIC, Music Clinic, and back to Events
    composeRule.onNodeWithTag("programs_tab_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("workshop_card_ws_dup"))
    assertEquals(1, composeRule.onAllNodesWithTag("workshop_card_ws_dup").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("workshop_card_ws_other"))
    assertEquals(1, composeRule.onAllNodesWithTag("workshop_card_ws_other").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("programs_tab_2").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("۳. ART MUSIC").assertIsDisplayed()
    composeRule.onNodeWithTag("ark_talent_pillars_card").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("ark_tab_0").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("programs_tab_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_clinic_main_description").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("programs_tab_0").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("event_register_btn_ev_dup"))
    assertEquals(1, composeRule.onAllNodesWithTag("event_register_btn_ev_dup").fetchSemanticsNodes().size)
  }

  @Test
  fun homeScreen_showsCanonicalArcMusicAndGridLabelsWithoutLegacyTitles() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        QuickAccessHubScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenClubs = {},
          onOpenBand = {},
          onOpenMainSection = {},
          onOpenPaykarha = {},
          onOpenMusicEducation = {},
          onOpenClinicMusic = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("quick_access_screen").performScrollToNode(hasTestTag("home_main_grid_section"))
    composeRule.onNodeWithText("ARC MUSIC").assertIsDisplayed()
    composeRule.onNodeWithText("CLINIC MUSIC").assertIsDisplayed()
    composeRule.onNodeWithText("گروه‌نوازی").assertIsDisplayed()
    composeRule.onNodeWithText("پای‌کارها").assertIsDisplayed()
    composeRule.onNodeWithText("انتقادات، پیشنهادات و پشتیبانی").assertIsDisplayed()
    composeRule.onNodeWithTag("home_grid_about_btmo").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("home_grid_saraye_space").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("آن با من", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("بستر یکپارچه", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  fun ounBaManScreen_and_portalJsonMappers_normalizeLegacyTitleAndDeduplicateCatalogs() {
    val eventsJson = org.json.JSONArray().apply {
      put(org.json.JSONObject().put("id", "ev_1").put("title", "شب‌های موسیقی کرمانشاه"))
      put(org.json.JSONObject().put("id", " ev_1 ").put("title", "شب‌های موسیقی کرمانشاه"))
      put(org.json.JSONObject().put("id", "ev_2").put("title", "شب‌های موسیقی کرمانشاه"))
    }
    val mappedEvents = PortalJsonMappers.mapEvents(eventsJson)
    assertEquals(2, mappedEvents.size)
    assertEquals(listOf("ev_1", "ev_2"), mappedEvents.map { it.id })

    val workshopsJson = org.json.JSONArray().apply {
      put(org.json.JSONObject().put("id", "ws_1").put("title", "کارگاه صدابرداری"))
      put(org.json.JSONObject().put("id", "ws_1").put("title", "کارگاه صدابرداری"))
      put(org.json.JSONObject().put("id", "ws_2").put("title", "کارگاه صدابرداری"))
    }
    assertEquals(2, PortalJsonMappers.mapWorkshops(workshopsJson).size)

    val campaignsJson = org.json.JSONArray().apply {
      put(org.json.JSONObject().put("id", "camp_1").put("title", "پویش اون با من").put("oun_ba_man", true))
      put(org.json.JSONObject().put("id", "camp_1").put("title", "پویش اون با من").put("oun_ba_man", true))
    }
    assertEquals(1, PortalJsonMappers.mapCampaigns(campaignsJson).size)

    val ounCfg = PortalJsonMappers.mapOunBaManConfig(org.json.JSONObject().put("heroTitle", "پویش آن با من"))
    assertEquals("پویش اون با من", ounCfg?.heroTitle)
  }

  @Test
  fun splashScreen_doesNotDisplayLegacyBastarYekparchehSlogan() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        SplashScreen(onEnterApp = {})
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("MOK").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("بستر یکپارچه", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  fun profileScreen_guestAndAuthenticatedEditFlowsWork() {
    val sessionState = mutableStateOf(PortalAuthSession(authenticated = false))
    var openedAuthRegister: Boolean? = null
    var savedProfileArgs: List<String> = emptyList()
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProfileScreen(
          portalSession = sessionState.value,
          organizations = SeedData.defaultOrganizations,
          contactSettings = SeedData.defaultContactSettings,
          reduceMotion = true,
          unreadNotificationsCount = 2,
          onToggleReduceMotion = {},
          onUpdateProfile = { f, l, age, inst, goal ->
            savedProfileArgs = listOf(f, l, age, inst, goal)
          },
          onOpenAuth = { openedAuthRegister = it },
          onSignOut = {},
          onOpenNotifications = {},
          onOpenTickets = {},
          onOpenAdmin = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("profile_guest_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("profile_login_btn").performScrollTo().performClick()
    assertEquals(false, openedAuthRegister)
    composeRule.onNodeWithTag("profile_register_btn").performScrollTo().performClick()
    assertEquals(true, openedAuthRegister)

    sessionState.value = PortalAuthSession(
      authenticated = true,
      userId = "u_prof",
      firstName = "آرش",
      lastName = "مرادی",
      displayName = "آرش مرادی",
      phone = "09123456789",
      nationalId = "1234567891",
      role = UserRole.USER,
      position = UserPosition.SPECIALIZED,
      angelsStatus = AngelsStatus.APPROVED,
      angelsColorGroup = AngelsColorGroup.GOLD,
      primaryInstrument = "تار"
    )
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("profile_status_summary_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_edit_open_btn"))
    composeRule.onNodeWithTag("profile_edit_open_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_edit_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_instrument_input").performScrollTo().performTextInput(" و سه‌تار")
    composeRule.onNodeWithTag("profile_save_btn").performClick()
    assertEquals(5, savedProfileArgs.size)
    assertEquals("آرش", savedProfileArgs[0])
    assertTrue(savedProfileArgs[3].contains("تار"))
  }

  @Test
  fun paykarhaHubScreen_rendersThreeIndependentPathsAndRoutes() {
    var openedAmb = false
    var openedColorful = false
    var openedAtlas = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PaykarhaHubScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenAmbassadorPortal = { openedAmb = true },
          onOpenColorfulAngels = { openedColorful = true },
          onOpenAtlasPortal = { openedAtlas = true },
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("paykarha_hub_list").performScrollToNode(hasTestTag("paykarha_ambassador_card"))
    composeRule.onNodeWithTag("paykarha_ambassador_card").performClick()
    assertTrue(openedAmb)
    composeRule.onNodeWithTag("paykarha_hub_list").performScrollToNode(hasTestTag("paykarha_colorful_card"))
    composeRule.onNodeWithTag("paykarha_colorful_card").performClick()
    assertTrue(openedColorful)
    composeRule.onNodeWithTag("paykarha_hub_list").performScrollToNode(hasTestTag("paykarha_atlas_card"))
    composeRule.onNodeWithTag("paykarha_atlas_card").performClick()
    assertTrue(openedAtlas)
  }

  @Test
  fun aboutBtmoScreen_servesAsCentralizedMusicEducationDestination() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        AboutBtmoScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenOrgTracks = {},
          onOpenPositions = {},
          onOpenHouses = {},
          onOpenClubs = {},
          onOpenAmbassadorPortal = {},
          onOpenChatHub = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("about_btmo_list").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("education_language_selector").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("flute_sheet_pending_card").fetchSemanticsNodes().size)
  }

  @Test
  fun organizationItem_resolvedSectorKeyRecognizesMusiciansAndAllFourSectors() {
    val orgMusicians = OrganizationItem(id = "org_musicians", name = "تشکل نوازندگان و موزیسین‌ها")
    val orgStudent = OrganizationItem(id = "org_student_school", name = "تشکل‌های دانش‌آموزی")
    val orgUni = OrganizationItem(id = "org_azad_kanoon_honari", name = "کانون هنری دانشگاه آزاد")
    val orgCivic = OrganizationItem(id = "org_civic", name = "تشکل‌های شهروندی")
    assertEquals("MUSICIANS", orgMusicians.resolvedSectorKey())
    assertEquals("STUDENT_SCHOOL", orgStudent.resolvedSectorKey())
    assertEquals("UNIVERSITY", orgUni.resolvedSectorKey())
    assertEquals("CIVIC", orgCivic.resolvedSectorKey())
  }

  @Test
  fun bandExplorerScreen_preservesPillarsAndRemovesOunBaManSection() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        BandExplorerScreen(
          selectedPath = null,
          contactSettings = SeedData.defaultContactSettings,
          onSelectPath = {},
          onOpenPathDetail = {},
          onOpenContact = {},
          eventTimers = SeedData.defaultEventCountdownTimers
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("band_header_banner").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("band_oun_ba_man_section").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("oun_branch_DARK").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("oun_dark_genre_folk").fetchSemanticsNodes().size)
  }

  @Test
  fun organizationCategoryHub_showsAllFourSectorsIncludingMusiciansPlusIndependentFallback() {
    var openedMusicians = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        OrganizationCategoryHubScreen(
          organizations = SeedData.defaultOrganizations,
          memberships = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onOpenStudentSector = {},
          onOpenUniversitySector = {},
          onOpenCivicSector = {},
          onOpenMusiciansSector = { openedMusicians = true },
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("open_sector_btn_MUSICIANS"))
    composeRule.onNodeWithTag("open_sector_btn_MUSICIANS").performClick()
    assertTrue(openedMusicians)

    assertEquals(0, composeRule.onAllNodesWithTag("open_sector_btn_INDEPENDENT").fetchSemanticsNodes().size)
  }

  @Test
  fun musiciansSectorScreen_connectsDirectlyToBandClubsAndSaraye() {
    var openedBand = false
    var openedClubs = false
    var openedSaraye = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        MusiciansSectorScreen(
          session = PortalAuthSession(authenticated = false),
          organizations = SeedData.defaultOrganizations,
          memberships = emptyList(),
          events = SeedData.defaultEvents,
          workshops = SeedData.defaultWorkshops,
          stores = emptyList(),
          venues = SeedData.defaultVenues,
          mediaItems = SeedData.defaultMediaItems,
          contactSettings = SeedData.defaultContactSettings,
          hasVerifiedSpecializedAccess = false,
          onRequestMembership = { _, _, _ -> },
          onRequireAuth = {},
          onOpenBand = { openedBand = true },
          onOpenClubs = { openedClubs = true },
          onOpenSaraye = { openedSaraye = true },
          onOpenPrograms = {},
          onOpenPerformances = {},
          onOpenStores = {},
          onOpenVideo = {},
          onOpenPosition = {},
          onBackToOrgTracks = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("musicians_sector_list").performScrollToNode(hasTestTag("musicians_connections_card"))
    composeRule.onNodeWithTag("musicians_open_band_btn").performScrollTo().performClick()
    assertTrue(openedBand)
    composeRule.onNodeWithTag("musicians_open_clubs_btn").performScrollTo().performClick()
    assertTrue(openedClubs)
    composeRule.onNodeWithTag("musicians_open_saraye_btn").performScrollTo().performClick()
    assertTrue(openedSaraye)
  }

  @Test
  fun clubsScreen_exposesFourFacetsAndHonestAudioNotice() {
    var openedBtmo = false
    var openedSpecialized = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ClubsScreen(
          clubs = SeedData.defaultClubs,
          joinedClubIds = emptySet(),
          contactSettings = SeedData.defaultContactSettings,
          onToggleJoinClub = {},
          onOpenInternalSpace = {},
          onOpenPublicBargRizan = {},
          onOpenContact = {},
          mediaItems = SeedData.defaultMediaItems,
          bargRizanEntries = SeedData.defaultBargRizanEntries,
          onOpenBtmo = { openedBtmo = true },
          onOpenSpecializedClubs = { openedSpecialized = true }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("clubs_banner_text").assertIsDisplayed()
    composeRule.onNodeWithText("باشگاه‌ها؛ به تولیدات موسیقی کرمانشاه گوش بسپارید").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("ورود به رویدادها").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("دسترسی سریع بخش‌های MOK").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("clubs_enter_btmo_btn").performScrollTo().performClick()
    assertTrue(openedBtmo)

    listOf("clubs_bar_public", "clubs_bar_specialized", "clubs_bar_barg_rizan", "clubs_bar_events").forEach { tag ->
      composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag(tag))
      composeRule.onNodeWithTag(tag).assertIsDisplayed()
    }
    composeRule.onNodeWithTag("clubs_bar_specialized").performScrollTo().performClick()
    assertTrue(openedSpecialized)
  }

  @Test
  fun ambassadorPortal_supportsDualRoleCityAndHistoryFields() {
    var submittedNotes = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        AmbassadorPortalScreen(
          portalSession = PortalAuthSession(authenticated = true),
          organizations = SeedData.defaultOrganizations,
          requests = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onSubmitAmbassadorReferral = { _, _, _, _, _, _ -> },
          onSubmitRequest = { _, _, _, _, _ -> },
          onOpenContact = {},
          onSubmitAmbassadorWithLiaisons = { _, _, _, _, _, _, notes ->
            submittedNotes = notes
          }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("ambassador_criteria_notice").assertIsDisplayed()
    composeRule.onNodeWithTag("ambassador_portal_screen").performScrollToNode(hasTestTag("ambassador_apply_btn"))
    composeRule.onNodeWithTag("ambassador_apply_btn").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("ambassador_portal_screen").performScrollToNode(hasTestTag("ambassador_role_liaison"))
    composeRule.onNodeWithTag("ambassador_role_liaison").performScrollTo().performClick()
    composeRule.onNodeWithTag("ambassador_form_name").performScrollTo().performTextInput("مهرداد کریمی")
    composeRule.onNodeWithTag("ambassador_form_phone").performScrollTo().performTextInput("09182223344")
    composeRule.onNodeWithTag("ambassador_form_city").performScrollTo().performTextInput("کرمانشاه")
    composeRule.onNodeWithTag("ambassador_form_history").performScrollTo().performTextInput("۳ سال فعالیت دانشجویی")
    composeRule.onNodeWithTag("ambassador_form_org_name").performScrollTo().performTextInput("کانون موسیقی")
    composeRule.onNodeWithTag("ambassador_form_school").performScrollTo().performTextInput("دانشگاه رازی")
    composeRule.onNodeWithTag("ambassador_liaison_submit_btn").performScrollTo().performClick()

    assertTrue(submittedNotes.contains("رابط"))
    assertTrue(submittedNotes.contains("کرمانشاه"))
    assertTrue(submittedNotes.contains("۳ سال فعالیت دانشجویی"))
  }

  @Test
  fun atlasAndPerformances_preserveIndependenceNotices() {
    val showPerformances = mutableStateOf(false)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (!showPerformances.value) {
          AtlasPortalScreen(
            portalSession = PortalAuthSession(authenticated = true),
            organizations = SeedData.defaultOrganizations,
            contactSettings = SeedData.defaultContactSettings,
            onSubmitRequest = { _, _, _, _, _ -> },
            onOpenAboutBtmo = {},
            onOpenClubs = {},
            onOpenContact = {}
          )
        } else {
          PerformancesScreen(
            venues = SeedData.defaultVenues,
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenVenue = {},
            onOpenContact = {},
            onOpenAdmin = {}
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("atlas_independence_notice").assertIsDisplayed()

    showPerformances.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("venue_type_tab_SOCIETY").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("society_section_header").assertIsDisplayed()
    composeRule.onNodeWithTag("club_main_card_general").assertIsDisplayed()
    composeRule.onAllNodesWithTag("performances_independence_card").assertCountEquals(0)
  }

  @Test
  fun musicEducationAndArcMusic_preserveLinksAndHonestBlockerNotices() {
    var openedEducationFromArc = false
    val stage = mutableIntStateOf(0)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (stage.intValue) {
          0 -> AboutBtmoScreen(
            contactSettings = SeedData.defaultContactSettings,
            onOpenOrgTracks = {},
            onOpenPositions = {},
            onOpenHouses = {},
            onOpenClubs = {},
            onOpenAmbassadorPortal = {},
            onOpenChatHub = {},
            onOpenContact = {}
          )
          1 -> ArcMusicScreen(
            categories = SeedData.allInitialCategories,
            contactSettings = SeedData.defaultContactSettings,
            onOpenSubsection = {},
            onOpenContact = {},
            events = SeedData.defaultEvents,
            onOpenMusicEducation = { openedEducationFromArc = true }
          )
          else -> ArcCoreSectionDetailScreen(
            sectionId = "arc_training",
            pages = emptyList(),
            externalLinks = emptyList(),
            workshops = SeedData.defaultWorkshops,
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenLink = {},
            onOpenWorkshopDetail = {},
            onOpenProgramsWorkshops = {},
            onOpenAdmin = {},
            onOpenContact = {}
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("about_btmo_list").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("BETMO", substring = true).fetchSemanticsNodes().size)

    stage.intValue = 1
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("BETMO", substring = true).fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("art_card_learning_blooming").performScrollTo().performClick()
    assertTrue(openedEducationFromArc)

    stage.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("arc_core_detail_arc_training").performScrollToNode(hasTestTag("arc_core_training_states_pending_notice"))
    composeRule.onNodeWithTag("arc_core_training_states_pending_notice").assertIsDisplayed()
  }

  @Test
  fun musicClinicContent_displaysThreeCategoriesNineExactTopicsWithoutExtraTextAndSubmits() {
    var submittedTarget = ""
    var submittedDesc = ""
    var submittedInstrument = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        Column(modifier = androidx.compose.ui.Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
          MusicClinicContent(
            currentUserName = "مهمان MOK",
            onSubmitClinicRequestStructured = { _, _, target, desc, inst, onComplete ->
              submittedTarget = target
              submittedDesc = desc
              submittedInstrument = inst
              onComplete(Result.success(Unit))
            }
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("music_clinic_main_description").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("music_clinic_category_card_freelancing").performScrollTo().assert(hasClickAction().not())
    composeRule.onNodeWithTag("music_clinic_category_card_mental_exercises").performScrollTo().assert(hasClickAction().not())
    composeRule.onNodeWithTag("music_clinic_category_card_learn_to_learn").performScrollTo().assert(hasClickAction().not())
    assertEquals(0, composeRule.onAllNodesWithTag("music_clinic_category_btn_mental_exercises").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("music_clinic_focus_categories_card").performScrollTo().assertIsDisplayed()
    // Ensure all legacy extra descriptions/subgroups and expand arrows are absent
    assertEquals(0, composeRule.onAllNodesWithText("ثبات سرعت (تمپو)", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("clinic_problem_expand_clinic_prob_2").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("clinic_problem_card_clinic_prob_10").fetchSemanticsNodes().size)

    // Select shared topics and fill unified form
    composeRule.onNodeWithTag("clinic_problem_checkbox_clinic_prob_1").performScrollTo().performClick()
    composeRule.onNodeWithTag("clinic_problem_checkbox_clinic_prob_2").performScrollTo().performClick()
    composeRule.onNodeWithTag("clinic_problem_card_clinic_prob_9").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("music_clinic_problem_desc_input").performScrollTo().performTextInput("مشکل استرس در اجرای صحنه‌ای")
    composeRule.onNodeWithTag("music_clinic_first_name_input").performScrollTo().performTextInput("سارا")
    composeRule.onNodeWithTag("music_clinic_last_name_input").performScrollTo().performTextInput("کریمی")
    composeRule.onNodeWithTag("music_clinic_phone_input").performScrollTo().performTextInput("09184445566")
    composeRule.onNodeWithTag("music_clinic_instrument_input").performScrollTo().performTextInput("تار")
    composeRule.onNodeWithTag("music_clinic_submit_btn").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertTrue(submittedTarget.contains("ترس از اجرا و استرس هنگام اجرا"))
    assertTrue(submittedTarget.contains("حفظ ریتم"))
    assertEquals("تار", submittedInstrument)
    assertTrue(submittedDesc.contains("ترس از اجرا و استرس هنگام اجرا"))
    assertTrue(submittedDesc.contains("مشکل استرس در اجرای صحنه‌ای"))
    composeRule.onNodeWithTag("music_clinic_success_banner").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun programsScreen_showsSlimEventCountdownAndEducationBackLink() {
    var openedEducation = false
    val futureMs = System.currentTimeMillis() + 86_400_000L
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProgramsScreen(
          events = SeedData.defaultEvents,
          workshops = SeedData.defaultWorkshops,
          campaigns = emptyList(),
          pages = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          currentUserName = "کاربر تست",
          isEditor = false,
          onOpenCampaign = {},
          onOpenInAppUrl = { _, _ -> },
          onSubmitRequest = { _, _, _, _, _ -> },
          onOpenContact = {},
          onOpenAdmin = {},
          onOpenMusicEducation = { openedEducation = true },
          eventTimers = listOf(
            EventCountdownTimer(
              id = "t_prog_1",
              title = "شمارش شب موسیقی کرمانشاه",
              categoryScope = CountdownScope.MUSIC_NIGHTS.key,
              targetEpochMs = futureMs,
              active = true
            )
          )
        )
      }
    }
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithTag("programs_flute_resource_notice").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("slim_event_countdown_bar").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("programs_tab_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("کارگاه‌های موسیقی (رایگان و غیررایگان)").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("workshops_open_education_btn").fetchSemanticsNodes().size)
    assertFalse(openedEducation)
  }

  @Test
  fun adminDashboardScreen_supportsExtendedRequestWorkflowAndMediaAudioType() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(
        context,
        FirebaseOptions.Builder()
          .setProjectId("test-btmo-project")
          .setApplicationId("1:123456:android:abcdef")
          .setApiKey("test-api-key")
          .build()
      )
    }

    val ownerSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      userId = "owner_1",
      displayName = "مدیر کل MOK",
      username = "admin",
      role = UserRole.OWNER,
      permissions = listOf("ALL")
    )
    val vm = BetmoViewModel(BetmoRepository(context), ownerSession)

    val reqsJson = org.json.JSONArray().put(
      org.json.JSONObject().apply {
        put("id", "req_phase5_1")
        put("user_id", "u_1")
        put("user_name", "علی محمدی")
        put("phone", "09181112233")
        put("request_type", "AMBASSADOR_APPLICATION")
        put("target_title", "درخواست سفیر کرمانشاه")
        put("description", "نقش: سفیر | شهر: کرمانشاه")
        put("status", "REVIEWING")
        put("assigned_to", "دبیرخانه مرکزی")
        put("review_notes", "در حال بررسی سوابق است")
      }
    )
    val mappedReqs = PortalJsonMappers.mapUserRequests(reqsJson)
    assertEquals(1, mappedReqs.size)
    assertEquals("AMBASSADOR_APPLICATION", mappedReqs.first().requestType)
    assertEquals("REVIEWING", mappedReqs.first().status)
    assertEquals("دبیرخانه مرکزی", mappedReqs.first().assignedTo)
    assertEquals("در حال بررسی سوابق است", mappedReqs.first().reviewNotes)

    val stage = mutableIntStateOf(0)
    var savedMediaType = ""

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (stage.intValue == 0) {
          AdminDashboardScreen(
            portalSession = ownerSession,
            adminSession = AdminSecuritySession(backendConfigured = true, authenticated = true, username = "admin"),
            backendAdmins = emptyList(),
            categories = SeedData.allInitialCategories,
            pages = emptyList(),
            mediaItems = emptyList(),
            events = emptyList(),
            workshops = emptyList(),
            artists = emptyList(),
            venues = emptyList(),
            stores = emptyList(),
            campaigns = emptyList(),
            externalLinks = emptyList(),
            requests = mappedReqs,
            contactSettings = ContactSettings(),
            onSignOutAdmin = {},
            viewModel = vm
          )
        } else {
          MediaEditDialog(
            initial = null,
            onDismiss = {},
            onSave = { savedMediaType = it.mediaType }
          )
        }
      }
    }
    composeRule.waitForIdle()

    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("آن با من", substring = true).fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("admin_menu_grid").performScrollToNode(hasTestTag("admin_grid_tile_REQUESTS"))
    composeRule.onNodeWithTag("admin_grid_tile_REQUESTS").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("admin_section_list").performScrollToNode(hasTestTag("admin_req_filter_dropdown"))
    composeRule.onNodeWithTag("admin_req_filter_dropdown").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_req_filter_REVIEWING").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_section_list").performScrollToNode(hasTestTag("admin_req_review_btn_req_phase5_1"))
    composeRule.onNodeWithText("علی محمدی (09181112233)", substring = true).assertExists()
    composeRule.onNodeWithTag("admin_req_review_btn_req_phase5_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_req_notes_input").performScrollTo().performTextInput("تکمیل شد")
    composeRule.onNodeWithTag("admin_req_review_save_btn").performClick()

    stage.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithText("صوت").performScrollTo().performClick()
    composeRule.onNodeWithText("عنوان اثر / ویدئو / صوت").performScrollTo().performTextInput("فایل صوتی کلوب سنتی")
    composeRule.onNodeWithText("ذخیره").performClick()
    assertEquals("AUDIO", savedMediaType)
  }

  @Test
  fun userRevisionFeatures_splashEducationArcAmbassadorAndProfileWork() {
    var splashRegisterClicked = false
    var splashGuestClicked = false
    var arcSubmittedType = ""
    var submittedNotes = ""
    var updatedMeta: Map<String, String> = emptyMap()
    val step = mutableIntStateOf(0)

    var splashBtmoTarget = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (step.intValue) {
          0 -> SplashScreen(
            onEnterApp = {},
            onRegisterClick = { splashRegisterClicked = true },
            onGuestEnterClick = { splashGuestClicked = true },
            onNavigateQuickTarget = { splashBtmoTarget = it }
          )
          1 -> AboutBtmoScreen(
            contactSettings = SeedData.defaultContactSettings,
            onOpenOrgTracks = {},
            onOpenPositions = {},
            onOpenHouses = {},
            onOpenClubs = {},
            onOpenAmbassadorPortal = {},
            onOpenChatHub = {},
            onOpenContact = {}
          )
          2 -> ArcMusicScreen(
            categories = SeedData.allInitialCategories,
            contactSettings = SeedData.defaultContactSettings,
            onOpenSubsection = {},
            onOpenContact = {},
            onSubmitRequest = { _, _, reqType, _, _ ->
              arcSubmittedType = reqType
            }
          )
          3 -> AmbassadorPortalScreen(
            portalSession = PortalAuthSession(authenticated = true),
            organizations = SeedData.defaultOrganizations,
            requests = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            onSubmitAmbassadorReferral = { _, _, _, _, _, _ -> },
            onSubmitRequest = { _, _, _, _, _ -> },
            onOpenContact = {},
            onSubmitAmbassadorWithLiaisons = { _, _, _, _, _, _, notes ->
              submittedNotes = notes
            }
          )
          else -> ProfileScreen(
            portalSession = PortalAuthSession(
              authenticated = true,
              userId = "u_rev",
              firstName = "نگار",
              lastName = "کرمی",
              displayName = "نگار کرمی",
              phone = "09187776655",
              nationalId = "3251234560",
              profileMeta = mapOf("nationalId" to "3251234560")
            ),
            organizations = SeedData.defaultOrganizations,
            contactSettings = SeedData.defaultContactSettings,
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
            requests = listOf(
              UserRequest(id = "r1", targetTitle = "کلینیک موسیقی", status = com.example.data.model.UserRequestStatus.REVIEWING)
            ),
            joinedClubIds = setOf(SeedData.defaultClubs.first().id),
            clubs = SeedData.defaultClubs,
            onUpdateProfileWithMeta = { _, _, _, _, _, meta ->
              updatedMeta = meta
            }
          )
        }
      }
    }
    composeRule.waitForIdle()

    // 0: Splash omits register button, preserves guest entry, and routes BTMO directly to ABOUT_BTMO
    assertEquals(0, composeRule.onAllNodesWithTag("splash_register_button").fetchSemanticsNodes().size)
    assertFalse(splashRegisterClicked)
    composeRule.onNodeWithTag("splash_quick_ABOUT_BTMO").performScrollTo().performClick()
    assertEquals("ABOUT_BTMO", splashBtmoTarget)
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().performClick()
    assertTrue(splashGuestClicked)

    // 1: Centralized BTMO Music Education screen renders without removed 6-language selector
    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("about_btmo_list").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("education_language_selector").fetchSemanticsNodes().size)

    // 2: Arc Music renders talent pillars cleanly without removed discovery form
    step.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ark_talent_pillars_card").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("arc_discovery_inquiry_card").fetchSemanticsNodes().size)

    // 3: Ambassador dual intent ("درخواست همکاری با تیم")
    step.intValue = 3
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ambassador_portal_screen").performScrollToNode(hasTestTag("ambassador_apply_btn"))
    composeRule.onNodeWithTag("ambassador_apply_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ambassador_portal_screen").performScrollToNode(hasTestTag("ambassador_intent_team"))
    composeRule.onNodeWithTag("ambassador_intent_team").performScrollTo().performClick()
    composeRule.onNodeWithTag("ambassador_form_name").performScrollTo().performTextInput("سهراب رضایی")
    composeRule.onNodeWithTag("ambassador_form_phone").performScrollTo().performTextInput("09185551122")
    composeRule.onNodeWithTag("ambassador_form_org_name").performScrollTo().performTextInput("هم‌آوا")
    composeRule.onNodeWithTag("ambassador_form_school").performScrollTo().performTextInput("کرمـانشاه")
    composeRule.onNodeWithTag("ambassador_liaison_submit_btn").performScrollTo().performClick()
    assertTrue(submittedNotes.contains("همکاری با تیم"))

    // 4: Profile DigiKala-style cards + National ID save
    step.intValue = 4
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_memberships_card"))
    composeRule.onNodeWithTag("profile_memberships_card").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_requests_history_card"))
    composeRule.onNodeWithTag("profile_requests_history_card").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_edit_open_btn"))
    composeRule.onNodeWithTag("profile_edit_open_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_national_id_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("profile_save_btn").performClick()
    assertEquals("3251234560", updatedMeta["nationalId"])
  }

  @Test
  fun rootNavigation_displaysAccessPageAsHomeAndSupportsGuestAndBackNavigation() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        BetmoRootApp()
      }
    }
    composeRule.waitForIdle()

    // App launches directly onto Access page (SplashScreen) without old Home screen
    composeRule.onNodeWithTag("splash_clubs_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_quick_BAND").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_quick_ABOUT_BTMO").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("آموزش موسیقی").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("home_hero_banner").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("bottom_tab_home").fetchSemanticsNodes().size)

    // Navigate directly from an Access tile into ARC MUSIC and back to Access
    composeRule.onNodeWithTag("splash_quick_ARC_MUSIC").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_access").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("bottom_tab_home").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("top_bar_back").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("bottom_tab_access").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_clubs_card").performScrollTo().assertIsDisplayed()

    // Enter as Guest from the bottom button of Access page
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    // Verify all 7 bottom navigation tabs render cleanly with Access replacing Home
    composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_access").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_community").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_performances").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_programs").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_barg_rizan").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_news").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_profile").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("bottom_tab_home").fetchSemanticsNodes().size)
    composeRule.onNode(
      hasText("برگ\u200Cریزان") and hasAnyAncestor(hasTestTag("bottom_nav_bar")),
      useUnmergedTree = true
    ).assertIsDisplayed()
    composeRule.onNode(
      hasText("پروفایل کاربری") and hasAnyAncestor(hasTestTag("bottom_nav_bar")),
      useUnmergedTree = true
    ).assertIsDisplayed()

    // Return to Access page via Drawer item ("صفحه اصلی (دسترسی‌ها)")
    composeRule.onNodeWithTag("top_bar_menu").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("drawer_item_quick_access").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_clubs_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun splashScreen_displaysFeaturedClubsCardAndEightRtlQuickAccessTiles() {
    val navigatedTargets = mutableListOf<String>()
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        SplashScreen(
          onNavigateQuickTarget = { target -> navigatedTargets.add(target) }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("splash_logo").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("MOK").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("تشکل‌های موسیقی کرمانشاه").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_clubs_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_quick_access_title").performScrollTo().assertIsDisplayed()

    listOf(
      "BAND",
      "STORES",
      "COMMUNITY",
      "PAYKARHA",
      "PROGRAMS",
      "CLINIC_MUSIC",
      "ARC_MUSIC",
      "SUGGESTIONS",
      "ABOUT_BTMO",
      "PERFORMANCES_CLUB",
      "PERFORMANCES_HOUSE",
      "PERFORMANCES_HALL"
    ).forEach { key ->
      composeRule.onNodeWithTag("splash_quick_$key").performScrollTo().assertIsDisplayed()
    }
    composeRule.onNodeWithText("BTMO").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("آموزش موسیقی").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("splash_register_button").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("بستر یکپارچه", substring = true).fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("splash_clubs_card").performScrollTo().performClick()
    composeRule.onNodeWithTag("splash_quick_ARC_MUSIC").performScrollTo().performClick()
    composeRule.onNodeWithTag("splash_quick_ABOUT_BTMO").performScrollTo().performClick()
    composeRule.onNodeWithTag("splash_quick_PERFORMANCES_HOUSE").performScrollTo().performClick()
    assertEquals(listOf("CLUBS", "ARC_MUSIC", "ABOUT_BTMO", "PERFORMANCES_HOUSE"), navigatedTargets)
  }

  @Test
  fun studentOnboardingScreen_supportsConditionalBranchesBackEditAndProfileSummary() {
    var submittedData: StudentOnboardingData? = null
    var submittedPartial: Boolean? = null
    var openedClubs = false
    var showProfileMode = mutableStateOf(false)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (!showProfileMode.value) {
          StudentOnboardingScreen(
            portalSession = PortalAuthSession(),
            onSubmitOnboarding = { data, partial, onDone ->
              submittedData = data
              submittedPartial = partial
              onDone()
            },
            onOpenClubs = { openedClubs = true }
          )
        } else {
          ProfileScreen(
            portalSession = PortalAuthSession(
              authenticated = true,
              userId = "u_stu",
              displayName = "آرمین کریمی",
              firstName = "آرمین",
              lastName = "کریمی",
              phone = "09181234567",
              role = UserRole.STUDENT,
              roleLabel = UserRole.STUDENT.persianLabel,
              profileMeta = mapOf(
                "student_onboarding_status" to "COMPLETED",
                "student_grade" to "نهم",
                "student_school" to "دبیرستان رازی",
                "student_instrument" to "پیانو",
                "student_ambassador_interest" to "YES"
              )
            ),
            organizations = SeedData.defaultOrganizations,
            contactSettings = SeedData.defaultContactSettings,
            reduceMotion = true,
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
    }
    composeRule.waitForIdle()

    // Step 1 -> Identity
    composeRule.onNodeWithTag("student_wiz_start_btn").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_first_name").performScrollTo().performTextInput("آرمین")
    composeRule.onNodeWithTag("student_wiz_last_name").performScrollTo().performTextInput("کریمی")
    composeRule.onNodeWithTag("student_wiz_next_identity").performScrollTo().performClick()

    // Grade -> School -> Music Familiarity
    composeRule.onNodeWithTag("student_wiz_grade_نهم").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_next_grade").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_school_input").performScrollTo().performTextInput("دبیرستان رازی")
    composeRule.onNodeWithTag("student_wiz_next_school").performScrollTo().performClick()

    // First choose No -> verify Back button returns cleanly -> then choose Yes
    composeRule.onNodeWithTag("student_wiz_knows_no").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_wiz_partial_clubs_btn").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("student_wiz_back_btn").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("student_wiz_knows_yes").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_wiz_band_arc_suggestion").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("student_wiz_inst_پیانو").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_next_specialty").performScrollTo().performClick()

    // Contact & Ambassador
    composeRule.onNodeWithTag("student_wiz_phone_input").performScrollTo().performTextInput("09181234567")
    composeRule.onNodeWithTag("student_wiz_ambassador_yes").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_submit_btn").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals(false, submittedPartial)
    assertEquals("آرمین", submittedData?.firstName)
    assertEquals("پیانو", submittedData?.specialtyInstrument)
    assertEquals(true, submittedData?.wantsAmbassador)
    composeRule.onNodeWithTag("student_wiz_summary_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("student_wiz_summary_band_btn").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("student_wiz_summary_arc_btn").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("student_wiz_summary_ambassador_btn").performScrollTo().assertIsDisplayed()

    // Go back twice to test No -> No (partial save + Clubs direct redirect)
    composeRule.onNodeWithTag("student_wiz_back_btn").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_back_btn").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_back_btn").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_knows_no").performScrollTo().performClick()
    composeRule.onNodeWithTag("student_wiz_partial_clubs_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(true, submittedPartial)
    assertTrue(openedClubs)

    // Requirement 5: ProfileScreen removes SmartMembership & StudentOnboarding promo cards while standalone modules remain intact
    showProfileMode.value = true
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithTag("profile_student_onboarding_card").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("smart_membership_entry_card").fetchSemanticsNodes().size)
  }

  @Test
  fun eventCountdownBanner_displaysActiveCountdownAndExpiredBadgeDeterministically() {
    val fixedNow = 1_700_000_000_000L
    val activeTarget = fixedNow + (2L * 86_400_000L) + (3L * 3_600_000L) + (15L * 60_000L) + 20_000L
    val showExpired = mutableStateOf(false)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        val timer = if (!showExpired.value) {
          EventCountdownTimer(
            id = "t_live",
            title = "شب موسیقی کرمانشاه",
            eventDateText = "۱۵ اردیبهشت",
            eventTimeText = "۱۹:۰۰",
            targetEpochMs = activeTarget,
            location = "تالار بزرگ فرهنگ و هنر",
            description = "اجرای گروه‌های منتخب استانی",
            contactPhone = "09183596901",
            categoryScope = CountdownScope.ALL.key,
            active = true
          )
        } else {
          EventCountdownTimer(
            id = "t_exp",
            title = "رویداد پایان‌یافته",
            targetEpochMs = fixedNow - 5_000L,
            categoryScope = CountdownScope.ALL.key,
            active = true
          )
        }
        EventCountdownBanner(
          timers = listOf(timer),
          scopeKey = CountdownScope.ALL.key,
          overrideNowMs = fixedNow
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("event_countdown_banner").assertIsDisplayed()
    composeRule.onNodeWithText("02").assertIsDisplayed()
    composeRule.onNodeWithText("03").assertIsDisplayed()
    composeRule.onNodeWithText("15").assertIsDisplayed()
    composeRule.onNodeWithTag("countdown_details_toggle").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("countdown_details_panel").assertIsDisplayed()
    composeRule.onNodeWithText("تالار بزرگ فرهنگ و هنر", substring = true).assertIsDisplayed()

    showExpired.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("countdown_expired_badge").assertIsDisplayed()
  }

  @Test
  fun freeThinkingChairsScreen_submitsAttendeeAndTopicProposalRegistrations() {
    val submittedKinds = mutableListOf<String>()
    val pollVoteState = mutableStateOf<Map<String, String>>(emptyMap())
    val sampleChair = FreeThinkingChair(
      id = "c1",
      title = "کرسی جایگاه موسیقی بومی کرمانشاه",
      topic = "موسیقی مقامی و نسل جوان",
      dateText = "چهارشنبه ۲۰ اردیبهشت",
      timeText = "۱۷:۰۰",
      location = "فرهنگسرای هنر",
      moderatorName = "استاد کیانی",
      capacity = 50,
      status = "OPEN",
      allowSpeakerProposal = true,
      active = true,
      speakers = listOf(
        ChairSpeaker(id = "sp1", name = "دکتر رامین بهرامی", info = "پژوهشگر موسیقی"),
        ChairSpeaker(id = "sp2", name = "مریم شریفی", info = "نوازنده و مدرس تار")
      ),
      agreeCount = 3,
      disagreeCount = 1
    )
    val existingReg = ChairRegistration(
      id = "cr1",
      chairId = "c1",
      chairTitle = "کرسی جایگاه موسیقی بومی کرمانشاه",
      userId = "guest",
      fullName = "نیما فرهادی",
      phone = "09180001122",
      registrationKind = "ATTENDEE",
      status = "APPROVED",
      adminNote = "حضور شما تأیید شد."
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        FreeThinkingChairsScreen(
          chairs = listOf(sampleChair),
          registrations = listOf(existingReg),
          portalSession = PortalAuthSession(),
          contactSettings = SeedData.defaultContactSettings,
          onSubmitRegistration = { _, _, _, _, kind, _, _, onDone ->
            submittedKinds.add(kind)
            onDone()
          },
          userPollVotes = pollVoteState.value,
          onVoteChair = { cid, agree ->
            pollVoteState.value = pollVoteState.value + (cid to if (agree) "AGREE" else "DISAGREE")
          }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chairs_screen_list").performScrollToNode(hasTestTag("chair_card_c1"))
    composeRule.onNodeWithTag("chair_card_c1").assertIsDisplayed()
    composeRule.onNodeWithTag("chair_speakers_row_c1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("chair_poll_chart_c1").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("chair_poll_disagree_btn_c1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chair_disagree_roles_c1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("chair_disagree_supporter_btn_c1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chair_form_name").performScrollTo().performTextInput("بهروز نادری")
    composeRule.onNodeWithTag("chair_form_phone").performScrollTo().performTextInput("09182223344")
    composeRule.onNodeWithTag("chair_form_submit").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chairs_screen_list").performScrollToNode(hasTestTag("chair_attendee_btn_c1"))
    composeRule.onNodeWithTag("chair_attendee_btn_c1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chair_form_name").performScrollTo().performTextInput("سهراب رضایی")
    composeRule.onNodeWithTag("chair_form_phone").performScrollTo().performTextInput("09185554433")
    composeRule.onNodeWithTag("chair_form_submit").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chairs_screen_list").performScrollToNode(hasTestTag("chairs_propose_topic_btn"))
    composeRule.onNodeWithTag("chairs_propose_topic_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chair_form_name").performScrollTo().performTextInput("سهراب رضایی")
    composeRule.onNodeWithTag("chair_form_phone").performScrollTo().performTextInput("09185554433")
    composeRule.onNodeWithTag("chair_form_topic").performScrollTo().performTextInput("نوازندگی گروهی دانش‌آموزان")
    composeRule.onNodeWithTag("chair_form_submit").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chairs_screen_list").performScrollToNode(hasTestTag("chairs_bottom_recording_notice"))
    composeRule.onNodeWithTag("chairs_bottom_recording_notice").assertIsDisplayed()
    composeRule.onNodeWithText("این مناظره با حضور داوران و متخصصان این حوزه ضبط شده و ویدیوی آن برای تماشاچیان بارگذاری خواهد شد.").assertIsDisplayed()
    assertEquals(listOf("SUPPORTER", "ATTENDEE", "TOPIC_PROPOSAL"), submittedKinds)
  }

  @Test
  fun topBarAndDrawer_removesThreeHeaderIconsShowsElevatorLabelAndKeepsDrawerAdminEntry() {
    var elevatorClicked = false
    var searchClicked = false
    var notificationsClicked = false
    var drawerClicked = false
    val showRoot = mutableStateOf(false)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (!showRoot.value) {
          BetmoTopBar(
            title = "خانه",
            onOpenDrawer = { drawerClicked = true },
            onOpenElevator = { elevatorClicked = true },
            onOpenSearch = { searchClicked = true },
            onOpenNotifications = { notificationsClicked = true },
            unreadNotificationsCount = 2
          )
        } else {
          BetmoRootApp()
        }
      }
    }
    composeRule.waitForIdle()

    // Removed icons MUST NOT exist in the top toolbar
    assertEquals(0, composeRule.onAllNodesWithTag("top_bar_admin").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("top_bar_share").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("top_bar_back").fetchSemanticsNodes().size)

    // Unified Building icon + "آسانسور طبقات" label works as a single clickable item
    composeRule.onNodeWithTag("top_bar_elevator").assertIsDisplayed().performClick()
    assertTrue(elevatorClicked)
    composeRule.onNodeWithText("آسانسور طبقات").assertIsDisplayed()

    // Preserved toolbar elements: logo, menu, search, notifications
    composeRule.onNodeWithTag("top_bar_logo").assertIsDisplayed()
    composeRule.onNodeWithTag("top_bar_menu").assertIsDisplayed().performClick()
    assertTrue(drawerClicked)
    composeRule.onNodeWithTag("top_bar_search").assertIsDisplayed().performClick()
    assertTrue(searchClicked)
    composeRule.onNodeWithTag("top_bar_notifications").assertIsDisplayed().performClick()
    assertTrue(notificationsClicked)

    showRoot.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals(0, composeRule.onAllNodesWithTag("top_bar_admin").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("top_bar_share").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("top_bar_back").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("top_bar_elevator").assertIsDisplayed()
    composeRule.onNodeWithText("آسانسور طبقات").assertIsDisplayed()
    composeRule.onNodeWithTag("top_bar_menu").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("drawer_item_student_onboarding").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("drawer_item_chairs").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("drawer_item_admin").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun adminEventsModuleSection_exposesCreateButtonAndEnforcesOwnerVsScopedEditorViews() {
    val isOwnerState = mutableStateOf(true)
    val activeSubViewState = mutableStateOf(AdminEventsSubView.ALL_EVENTS)
    val ownerSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      username = "owner",
      role = UserRole.OWNER
    )
    val viewerSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      username = "viewer1",
      role = UserRole.EDITOR,
      permissions = listOf("EVENTS_VIEW")
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        LazyColumn {
          adminEventsModuleSection(
            portalSession = if (isOwnerState.value) ownerSession else viewerSession,
            activeSubView = activeSubViewState.value,
            onSelectSubView = { activeSubViewState.value = it },
            events = SeedData.defaultEvents,
            workshops = SeedData.defaultWorkshops,
            timers = SeedData.defaultEventCountdownTimers,
            eventCategories = SeedData.defaultEventCategories,
            organizations = SeedData.defaultOrganizations,
            homeConfig = SeedData.defaultHomeEventsDisplayConfig,
            auditLogs = emptyList(),
            searchQuery = "",
            onSearchQueryChange = {},
            selectedCategoryFilter = "ALL",
            onCategoryFilterChange = {},
            selectedTimeFilter = "ALL",
            onTimeFilterChange = {},
            selectedStatusFilter = "ALL",
            onStatusFilterChange = {},
            onOpenCreateEvent = {},
            onEditEvent = {},
            onCloneEvent = {},
            onUpdateEventStatus = { _, _ -> },
            onReorderEvents = {},
            onDeleteEvent = {},
            onOpenCreateWorkshop = {},
            onEditWorkshop = {},
            onDeleteWorkshop = {},
            onOpenCreateTimer = {},
            onEditTimer = {},
            onSaveTimer = {},
            onDeleteTimer = {},
            onUpdateEventPoster = { _, _ -> },
            onUploadEventPosterBytes = { _, _, _, _, _, _ -> },
            onSaveEvent = {},
            onSaveHomeConfig = {},
            onSaveCategory = {},
            onToggleCategoryActive = { _, _ -> },
            onRefreshAuditLogs = {}
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("admin_create_event_btn").assertIsDisplayed()
    AdminEventsSubView.entries.forEach { sub ->
      composeRule.onNodeWithTag("admin_events_subview_${sub.key}").assertExists()
    }

    isOwnerState.value = false
    activeSubViewState.value = AdminEventsSubView.HOME_DISPLAY
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_create_event_btn").assertDoesNotExist()
    composeRule.onNodeWithText("فقط توسط مالک سامانه", substring = true).assertIsDisplayed()
  }

  @Test
  fun persianDateTimePickerDialog_selectsMonthDayAndConfirmsJalaliEpoch() {
    val initialEpoch = JalaliCalendar.jalaliDateTimeToEpochMs(1404, 1, 10, 18, 0, "Asia/Tehran")
    var confirmedEpoch = 0L
    var confirmedDate = ""

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PersianDateTimePickerDialog(
          initialEpochMs = initialEpoch,
          onDismiss = {},
          onConfirm = { ep, dt, _, _ ->
            confirmedEpoch = ep
            confirmedDate = dt
          }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("jalali_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("jalali_picker_month_2").performScrollTo().performClick()
    composeRule.onNodeWithTag("jalali_picker_day_15").performScrollTo().performClick()
    composeRule.onNodeWithTag("jalali_picker_confirm_btn").performClick()
    composeRule.waitForIdle()

    assertTrue(confirmedEpoch > 0L)
    val parts = JalaliCalendar.epochMsToJalaliParts(confirmedEpoch, "Asia/Tehran")
    assertEquals(1404, parts.year)
    assertEquals(2, parts.month)
    assertEquals(15, parts.day)
    assertTrue(confirmedDate.contains("اردیبهشت"))
  }

  @Test
  fun countdownBanner_honorsShowWidgetCancellationAndUnitToggles() {
    val fixedNow = 1_750_000_000_000L
    val showWidget = mutableStateOf(false)
    val cancelledEvent = MusicEvent(
      id = "ev_can",
      title = "شب موسیقی لغوشده",
      location = "تالار انتظار",
      startEpochMs = fixedNow + 86_400_000L,
      status = EventLifecycleStatus.CANCELLED.key
    )
    val customTimer = EventCountdownTimer(
      id = "t_custom",
      eventId = cancelledEvent.id,
      title = cancelledEvent.title,
      targetEpochMs = cancelledEvent.startEpochMs,
      showDays = false,
      showHours = true,
      showMinutes = true,
      showSeconds = false,
      cancelledMessage = "رویداد به دلیل تعمیرات سالن لغو شد.",
      active = true
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        EventCountdownBanner(
          timers = listOf(customTimer),
          events = listOf(cancelledEvent),
          homeConfig = HomeEventsDisplayConfig(showHomeWidget = showWidget.value),
          isHomePlacement = true,
          overrideNowMs = fixedNow
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("event_countdown_banner").assertDoesNotExist()

    showWidget.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("event_countdown_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("countdown_cancelled_badge").assertIsDisplayed()
    composeRule.onNodeWithText("رویداد به دلیل تعمیرات سالن لغو شد.").assertIsDisplayed()
    composeRule.onNodeWithTag("countdown_days").assertDoesNotExist()
    composeRule.onNodeWithTag("countdown_seconds").assertDoesNotExist()
  }

  @Test
  fun eventDetailScreen_displaysAddendumFieldsAndLinkedCountdown() {
    val fixedNow = 1_750_000_000_000L
    val event = MusicEvent(
      id = "ev_rich_1",
      title = "کنسرت بزرگ مقامی زاگرس",
      subtitle = "با حضور استادان دف و تنبور",
      categoryId = "cat_music_nights",
      organizer = "شورای تشکل‌های کرمانشاه",
      location = "تالار فرهنگ و هنر",
      city = "کرمانشاه",
      fullAddress = "بلوار شهید بهشتی",
      venueNotes = "ورود ۳۰ دقیقه قبل از اجرا",
      capacityText = "۴۰۰ نفر",
      ticketUrl = "https://mok.ir/tickets/zagros",
      mapUrl = "https://maps.google.com/?q=kermanshah",
      startEpochMs = fixedNow + 172_800_000L,
      status = EventLifecycleStatus.PUBLISHED.key
    )
    val timer = EventCountdownTimer(
      id = "tm_rich_1",
      eventId = event.id,
      title = event.title,
      targetEpochMs = event.startEpochMs,
      active = true
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        EventDetailScreen(
          event = event,
          workshops = emptyList(),
          products = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          currentUserName = "مهمان MOK",
          onOpenInAppUrl = { _, _ -> },
          onOpenWorkshop = {},
          onOpenProduct = {},
          onSubmitRegistration = { _, _, _, _, _, _, _ -> },
          onOpenContact = {},
          eventCategories = SeedData.defaultEventCategories,
          eventTimers = listOf(timer)
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("event_detail_ev_rich_1").assertIsDisplayed()
    composeRule.onNodeWithTag("event_countdown_banner").assertIsDisplayed()
    composeRule.onAllNodesWithText("کنسرت بزرگ مقامی زاگرس", substring = true)[0].assertIsDisplayed()
    composeRule.onNodeWithText("با حضور استادان دف و تنبور", substring = true).assertIsDisplayed()
  }

  @Test
  fun slimCampaignCountdownStrip_hidesWhenEmptyAndOpensLinkedCampaignWhenActive() {
    val showTimer = mutableStateOf(false)
    var openedCampaignId = ""
    val nowMs = 1_750_000_000_000L
    val campTimer = EventCountdownTimer(
      id = "camp_timer_1",
      title = "پویش اون با من",
      categoryScope = CountdownScope.CAMPAIGNS.key,
      campaignId = "camp_oun_ba_man",
      targetEpochMs = nowMs + 7_200_000L,
      active = true
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        SlimCampaignCountdownStrip(
          timers = if (showTimer.value) listOf(campTimer) else emptyList(),
          onOpenCampaign = { openedCampaignId = it },
          onOpenAllCampaigns = {},
          overrideNowMs = nowMs
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("global_campaign_countdown_strip").assertDoesNotExist()

    showTimer.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("global_campaign_countdown_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("campaign_countdown_clock", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("global_campaign_countdown_strip").performClick()
    assertEquals("camp_oun_ba_man", openedCampaignId)
  }

  @Test
  fun quickAccessFloatingButton_andClubsPublicProgramRenderCorrectly() {
    var quickAccessClicked = false
    val programs = listOf(
      ClubPublicProgram(
        id = "cp_1",
        title = "نشست تخصصی نوازندگان زاگرس",
        dateTimeText = "پنجشنبه ساعت ۱۷",
        location = "کرمانشاه",
        description = "اجرای عمومی و معرفی آثار",
        active = true
      )
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        Column {
          QuickAccessFloatingButton(onClick = { quickAccessClicked = true })
          ClubsScreen(
            clubs = SeedData.defaultClubs,
            joinedClubIds = emptySet(),
            contactSettings = SeedData.defaultContactSettings,
            onToggleJoinClub = {},
            onOpenInternalSpace = {},
            onOpenPublicBargRizan = {},
            onOpenContact = {},
            clubPublicPrograms = programs
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("quick_access_floating_button").assertIsDisplayed().performClick()
    assertTrue(quickAccessClicked)
    composeRule.onNodeWithTag("clubs_banner_text").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_bar_public").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun performancesScreen_streamlinedTabsAndPreservedSocietyTab() {
    var openedVenueId = ""
    var openedHouseId = ""
    var openedEventId = ""
    val nowMs = System.currentTimeMillis()
    val kermanshahTimer = EventCountdownTimer(
      id = "timer_kermanshah_nights",
      title = "جشنواره شب‌های موسیقی کرمانشاه",
      categoryScope = CountdownScope.ALL.key,
      eventId = "event_kermanshah_nights",
      targetEpochMs = nowMs + 86_400_000L,
      active = true
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PerformancesScreen(
          venues = SeedData.defaultVenues,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVenue = { openedVenueId = it },
          onOpenContact = {},
          onOpenAdmin = {},
          houses = SeedData.defaultHouses,
          onOpenHouse = { openedHouseId = it },
          eventTimers = listOf(kermanshahTimer),
          events = SeedData.defaultEvents,
          clubConfigs = SeedData.defaultClubSubscriptionConfigs,
          onOpenEventDetails = { openedEventId = it }
        )
      }
    }
    composeRule.waitForIdle()

    // 1) HALL tab: shows intro card + clickable slim countdown bar, hides genre bar & legacy cards & default halls
    composeRule.onNodeWithTag("performances_halls_intro_card").assertIsDisplayed()
    composeRule.onNodeWithText("تالارها و مکان‌های برگزاری اجرا").assertIsDisplayed()
    composeRule.onNodeWithTag("slim_event_countdown_bar").assertIsDisplayed().performClick()
    assertEquals("event_kermanshah_nights", openedEventId)
    composeRule.onAllNodesWithTag("venue_genre_tab_intro").assertCountEquals(0)
    composeRule.onAllNodesWithTag("performances_dual_audience_card").assertCountEquals(0)
    composeRule.onAllNodesWithTag("performances_independence_card").assertCountEquals(0)
    composeRule.onAllNodesWithTag("venue_card_venue_hall_farhang").assertCountEquals(0)

    // 2) CLUB tab: shows 4 main clubs + slim countdown bar, hides genre bar & legacy cards
    composeRule.onNodeWithTag("venue_type_tab_CLUB").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("venue_card_venue_club_traditional").assertIsDisplayed()
    composeRule.onNodeWithTag("venue_card_venue_club_pop").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("venue_card_venue_club_rock"))
    composeRule.onNodeWithTag("venue_card_venue_club_rock").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("venue_card_venue_club_classic"))
    composeRule.onNodeWithTag("venue_card_venue_club_classic").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("slim_event_countdown_bar"))
    composeRule.onNodeWithTag("slim_event_countdown_bar").assertIsDisplayed()
    composeRule.onAllNodesWithTag("venue_genre_tab_intro").assertCountEquals(0)
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("venue_card_venue_club_traditional"))
    composeRule.onNodeWithTag("venue_card_venue_club_traditional").performClick()
    assertEquals("venue_club_traditional", openedVenueId)

    // 3) HOUSE tab: shows ONLY the 9 houses, hides genre bar, countdown banner & legacy cards
    composeRule.onNodeWithTag("venue_type_tab_HOUSE").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("perf_house_card_house_violin").assertIsDisplayed().performClick()
    assertEquals("house_violin", openedHouseId)
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("perf_house_card_house_percussion"))
    composeRule.onNodeWithTag("perf_house_card_house_percussion").assertIsDisplayed()
    composeRule.onAllNodesWithTag("slim_event_countdown_bar").assertCountEquals(0)
    composeRule.onAllNodesWithTag("performances_dual_audience_card").assertCountEquals(0)

    // 4) SOCIETY tab: 4 main club categories (باشگاه عمومی، باشگاه تخصصی، برگزیدگان، شرکت در رویداد)
    composeRule.onNodeWithTag("venue_type_tab_SOCIETY").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("society_section_header").assertIsDisplayed()
    composeRule.onNodeWithTag("club_main_card_general").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_specialized"))
    composeRule.onNodeWithTag("club_main_card_specialized").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_selected"))
    composeRule.onNodeWithTag("club_main_card_selected").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_events"))
    composeRule.onNodeWithTag("club_main_card_events").assertIsDisplayed()
    composeRule.onAllNodesWithTag("venue_genre_tab_intro").assertCountEquals(0)
    composeRule.onAllNodesWithTag("performances_dual_audience_card").assertCountEquals(0)
    composeRule.onAllNodesWithTag("performances_independence_card").assertCountEquals(0)
  }

  @Test
  fun houseDetailScreen_enforcesMembershipGateAndNeverAutoActivates() {
    val house = SeedData.defaultHouses.first { it.id == "house_violin" }
    val session = mutableStateOf(
      PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.USER,
        userId = "u_violin_1",
        displayName = "سهراب نوری",
        role = UserRole.USER
      )
    )
    val membershipState = mutableStateOf<SpaceSubscriptionMember?>(null)
    var submittedNote = ""
    var chatOpened = false

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        HouseDetailScreen(
          house = house,
          contactSettings = SeedData.defaultContactSettings,
          portalSession = session.value,
          subscriptionConfig = HouseSubscriptionConfig(houseId = house.id),
          currentMembership = membershipState.value,
          onSubmitSubscriptionRequest = { note ->
            submittedNote = note
            // Mimic repository: never auto-activate; set PENDING_APPROVAL
            membershipState.value = SpaceSubscriptionMember(
              id = "mem_1",
              targetType = "HOUSE",
              targetId = house.id,
              targetTitle = house.name,
              userId = session.value.userId,
              userName = session.value.displayName,
              notes = note,
              status = "PENDING_APPROVAL"
            )
          },
          onOpenInternalChat = { chatOpened = true }
        )
      }
    }
    composeRule.waitForIdle()

    // Shows 4 features + membership request button, no fees/cards, chat button locked
    composeRule.onNodeWithText("امکانات خانه ویولن").assertIsDisplayed()
    composeRule.onNodeWithTag("house_detail_house_violin").performScrollToNode(hasTestTag("house_subscription_card"))
    composeRule.onNodeWithText("درخواست عضویت").assertIsDisplayed()
    composeRule.onAllNodesWithText("…… تومان").assertCountEquals(0)
    composeRule.onAllNodesWithText("شماره کارت توسط مدیریت تنظیم می‌شود").assertCountEquals(0)
    composeRule.onAllNodesWithTag("house_enter_chat_btn").assertCountEquals(0)
    composeRule.onAllNodesWithText("انتخاب به‌عنوان خانه تخصصی اصلی من").assertCountEquals(0)
    composeRule.onAllNodesWithText("نمایش در برگریزان").assertCountEquals(0)
    composeRule.onAllNodesWithText("نمایش در برگ\u200Cریزان").assertCountEquals(0)

    // Submit membership request -> PENDING_APPROVAL (still NOT active!)
    composeRule.onNodeWithTag("house_subscribe_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("space_membership_request_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("membership_request_notes_input").performTextInput("نوازنده ویولن ایرانی")
    composeRule.onNodeWithTag("membership_request_submit_btn").performClick()
    composeRule.waitForIdle()

    assertEquals("نوازنده ویولن ایرانی", submittedNote)
    composeRule.onNodeWithText("در انتظار تأیید").assertIsDisplayed()
    composeRule.onAllNodesWithTag("house_enter_chat_btn").assertCountEquals(0)

    // Admin approves -> ACTIVE -> chat unlocked without expiry
    val nowMs = System.currentTimeMillis()
    membershipState.value = membershipState.value!!.copy(
      status = "ACTIVE",
      startedAtEpochMs = nowMs
    )
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("house_detail_house_violin").performScrollToNode(hasTestTag("house_enter_chat_btn"))
    composeRule.onNodeWithText("عضویت فعال").assertIsDisplayed()
    composeRule.onNodeWithTag("house_enter_chat_btn").assertIsDisplayed().performClick()
    assertTrue(chatOpened)
  }

  @Test
  fun clubSubscriptionDetailScreen_enforcesCapacityPreviewAndActiveExecutiveRequests() {
    val clubVenue = SeedData.defaultVenues.first { it.id == "venue_club_traditional" }
    val clubMembership = mutableStateOf<SpaceSubscriptionMember?>(null)
    val userRequests = mutableStateListOf<ClubExecutiveRequest>()
    var chatOpened = false

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        VenueDetailScreen(
          venue = clubVenue,
          contactSettings = SeedData.defaultContactSettings,
          onOpenInAppUrl = { _, _ -> },
          onOpenContact = {},
          events = SeedData.defaultEvents,
          portalSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "u_club_1",
            displayName = "نیما فرهادی",
            role = UserRole.USER
          ),
          clubConfig = ClubSubscriptionConfig(
            clubId = clubVenue.id,
            capacityCount = 45,
            active = true
          ),
          clubMembership = clubMembership.value,
          clubExecutiveRequests = userRequests,
          onOpenClubChat = { chatOpened = true },
          onSubmitClubExecutiveRequest = { kind, title, city, equip, filming, desc ->
            userRequests += ClubExecutiveRequest(
              id = "creq_1",
              clubId = clubVenue.id,
              clubTitle = clubVenue.name,
              requestKind = kind,
              userId = "u_club_1",
              title = title,
              preferredVenueCity = city,
              equipmentNeeds = equip,
              needsFilming = filming,
              description = desc,
              status = "NEW"
            )
          }
        )
      }
    }
    composeRule.waitForIdle()

    // Clean club structure: no capacity card, no welcome boilerplate/1-11 mission card, no transparency box
    val clubListTag = "club_subscription_detail_venue_club_traditional"
    composeRule.onAllNodesWithTag("club_capacity_card").assertCountEquals(0)
    composeRule.onAllNodesWithTag("club_mission_card").assertCountEquals(0)
    composeRule.onAllNodesWithText("۴۵ نفر").assertCountEquals(0)
    composeRule.onAllNodesWithText("نکته شفافیت اجرایی", substring = true).assertCountEquals(0)
    composeRule.onAllNodesWithTag("club_active_member_card").assertCountEquals(0)
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_subscribe_btn"))
    composeRule.onNodeWithTag("club_subscribe_btn").assertIsDisplayed()
    composeRule.onNodeWithText("درخواست عضویت").assertIsDisplayed()

    // Approve membership -> Full member tools + Executive request with honest disclaimer
    val nowMs = System.currentTimeMillis()
    clubMembership.value = SpaceSubscriptionMember(
      id = "cmem_1",
      targetType = "CLUB",
      targetId = clubVenue.id,
      targetTitle = clubVenue.name,
      userId = "u_club_1",
      status = "ACTIVE",
      startedAtEpochMs = nowMs
    )
    composeRule.waitForIdle()

    composeRule.onAllNodesWithTag("club_limited_preview_card").assertCountEquals(0)
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_active_member_card"))
    composeRule.onNodeWithTag("club_active_member_card").assertIsDisplayed()
    composeRule.onNodeWithTag("club_submit_exec_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_exec_request_dialog").assertIsDisplayed()
    composeRule.onNodeWithText("به‌معنای اجرای رایگان قطعی نیست", substring = true).assertIsDisplayed()
    composeRule.onNodeWithTag("club_exec_title_input").performTextInput("شب موسیقی زاگرس")
    composeRule.onNodeWithTag("club_exec_desc_input").performTextInput("اجرای گروه سه‌تار و تنبک")
    composeRule.onNodeWithTag("club_exec_submit_confirm").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_exec_req_creq_1"))
    composeRule.onNodeWithTag("club_exec_req_creq_1").assertIsDisplayed()
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_enter_chat_btn"))
    composeRule.onNodeWithTag("club_enter_chat_btn").performClick()
    assertTrue(chatOpened)
  }

  @Test
  fun spaceMembershipLogic_approvalAndRepositoryRulesWorkCorrectly() = kotlinx.coroutines.test.runTest {
    val activeMember = SpaceSubscriptionMember(
      id = "m_act",
      status = "ACTIVE",
      startedAtEpochMs = 1_750_000_000_000L
    )
    assertEquals("ACTIVE", activeMember.effectiveStatus())
    assertTrue(activeMember.isMembershipActive())
    val rejectedMember = activeMember.copy(status = "REJECTED")
    assertEquals("REJECTED", rejectedMember.effectiveStatus())
    assertFalse(rejectedMember.isMembershipActive())

    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = BetmoRepository(context).community
    val userSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_repo_sub",
      displayName = "آرمان رضایی",
      phone = "09180002233",
      role = UserRole.USER
    )
    val adminSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      userId = "admin_1",
      displayName = "مدیر",
      role = UserRole.OWNER,
      permissions = listOf("PAGES", "VENUES", "ARTISTS")
    )

    // User submission never auto-activates
    val subResult = repo.submitSpaceSubscriptionRequest(
      session = userSession,
      targetType = "CLUB",
      targetId = "venue_club_pop",
      targetTitle = "کلوب پاپ",
      notes = "درخواست عضویت در کلوب پاپ"
    )
    assertTrue(subResult.isSuccess)
    val created = subResult.getOrThrow()
    assertEquals("PENDING_APPROVAL", created.status)

    // Executive request blocked while membership is not ACTIVE
    val blockedExec = repo.submitClubExecutiveRequest(
      session = userSession,
      clubId = "venue_club_pop",
      clubTitle = "کلوب پاپ",
      requestKind = "EXECUTION",
      title = "اجرای آزمایشی",
      description = "توضیح"
    )
    assertTrue(blockedExec.isFailure)

    // Admin rejects -> still blocked; Admin approves -> executive request succeeds
    val rejectRes = repo.updateSpaceMembershipStatus(adminSession, created.id, "REJECTED", "نیاز به تکمیل اطلاعات")
    assertTrue(rejectRes.isSuccess)
    assertTrue(
      repo.submitClubExecutiveRequest(
        session = userSession,
        clubId = "venue_club_pop",
        clubTitle = "کلوب پاپ",
        requestKind = "EXECUTION",
        title = "اجرای آزمایشی",
        description = "توضیح"
      ).isFailure
    )

    val activateRes = repo.updateSpaceMembershipStatus(adminSession, created.id, "ACTIVE", "تأیید عضویت")
    assertTrue(activateRes.isSuccess)

    val allowedExec = repo.submitClubExecutiveRequest(
      session = userSession,
      clubId = "venue_club_pop",
      clubTitle = "کلوب پاپ",
      requestKind = "EXECUTION",
      title = "اجرای گروه پاپ",
      description = "درخواست هماهنگی صحنه"
    )
    assertTrue(allowedExec.isSuccess)
  }

  @Test
  fun aboutBtmoScreen_rendersAngelsColorfulCardsAndVideoFallbackNotice() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        AboutBtmoScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenOrgTracks = {},
          onOpenContact = {},
          showcaseConfig = BtmoShowcaseConfig(
            conceptText = "متن آزمایشی مفهوم BTMO",
            goldenAngelsText = "توضیح Golden Angels تست",
            colorfulText = "توضیح Colorful تست",
            goalsAndStructureText = "اهداف و ساختار آزمایشی BTMO",
            introVideoTitle = "ویدئوی رسمی تست",
            introVideoUrl = ""
          )
        )
      }
    }
    composeRule.waitForIdle()

    assertEquals(0, composeRule.onAllNodesWithTag("about_btmo_angels_colorful_card").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_btmo_video_card"))
    composeRule.onNodeWithText("در انتظار انتشار ویدئو توسط مدیریت").assertIsDisplayed()
    composeRule.onNodeWithText("اهداف و ساختار آزمایشی BTMO").assertIsDisplayed()
  }

  @Test
  fun proposalsPortalScreen_displaysSupportHeaderAndTicketCta() {
    var ticketsOpened = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProposalsPortalScreen(
          portalSession = PortalAuthSession(),
          suggestions = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onSubmitSuggestion = { _, _, _ -> },
          onRequireAuth = {},
          onOpenContact = {},
          onOpenSupportTickets = { ticketsOpened = true }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("انتقادات، پیشنهادات و پشتیبانی MOK").assertIsDisplayed()
    composeRule.onNodeWithTag("suggestions_support_tickets_btn").performScrollTo().performClick()
    assertTrue(ticketsOpened)
  }

  @Test
  fun houseDetailScreen_displaysCleanFourBulletsAndPaymentFreeMembershipRequest() {
    val house = SeedData.defaultHouses.first { it.id == "house_violin" }
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        HouseDetailScreen(
          house = house,
          contactSettings = SeedData.defaultContactSettings,
          portalSession = PortalAuthSession(),
          subscriptionConfig = HouseSubscriptionConfig(houseId = house.id),
          currentMembership = null
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("فضای گفت‌وگوی تخصصی نوازندگان ویولن").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("فضای چت و تعامل اعضای خانه").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("house_detail_house_violin").performScrollToNode(hasTestTag("house_subscription_card"))
    composeRule.onNodeWithText("درخواست عضویت").assertIsDisplayed()
    composeRule.onAllNodesWithText("…… تومان").assertCountEquals(0)
    composeRule.onAllNodesWithText("شماره کارت توسط مدیریت تنظیم می‌شود").assertCountEquals(0)
  }

  @Test
  fun btmoChatHubScreen_locksHouseRoomWithoutMembershipAndUnlocksWhenAllowed() {
    val houseRoom = ChatRoom(
      id = "room_house_violin",
      title = "خانه ویولن",
      roomType = "HOUSE",
      scopeKey = "house_violin"
    )
    val acceptedUser = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_house_test",
      displayName = "نوازنده ویولن",
      role = UserRole.USER,
      chatRulesAccepted = true
    )
    val allowChat = mutableStateOf(false)
    var subscribeRoom: ChatRoom? = null

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        BtmoChatHubScreen(
          portalSession = acceptedUser,
          chatRooms = listOf(houseRoom),
          chatMessages = emptyList(),
          blockedUsers = emptyList(),
          organizations = SeedData.defaultOrganizations,
          groupProductions = emptyList(),
          onOpenAuth = {},
          onAcceptChatRules = {},
          onCreateRoom = { _, _, _ -> },
          onPostMessage = { _, _, _, _ -> },
          onReportViolation = { _, _, _, _, _ -> },
          onBlockUser = { _, _ -> },
          onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> },
          onCheckSubscribedChatAccess = { _ ->
            if (allowChat.value) AccessCheckResult.Allowed
            else AccessCheckResult.Denied("ورود به گفتگوی خانه ویولن نیازمند تأیید درخواست عضویت است.")
          },
          onOpenSubscriptionSpace = { subscribeRoom = it }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_room_chip_room_house_violin").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("club_chat_angels_lock_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("chat_subscribe_space_btn").performScrollTo().performClick()
    assertEquals("room_house_violin", subscribeRoom?.id)
    assertEquals(0, composeRule.onAllNodesWithTag("chat_message_input").fetchSemanticsNodes().size)

    allowChat.value = true
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithTag("club_chat_angels_lock_card").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("chat_message_input").assertIsDisplayed()
  }

  @Test
  fun adminDashboard_exposesBtmoShowcaseAndBargRizanArchiveCmsCards() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(
        context,
        FirebaseOptions.Builder()
          .setProjectId("test-btmo-project")
          .setApplicationId("1:123456:android:abcdef")
          .setApiKey("test-api-key")
          .build()
      )
    }
    val ownerSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      userId = "owner_1",
      displayName = "مدیر کل MOK",
      username = "admin",
      role = UserRole.OWNER,
      permissions = listOf("ALL")
    )
    val vm = BetmoViewModel(BetmoRepository(context), ownerSession)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        AdminDashboardScreen(
          portalSession = ownerSession,
          adminSession = AdminSecuritySession(backendConfigured = true, authenticated = true, username = "admin"),
          backendAdmins = emptyList(),
          categories = SeedData.allInitialCategories,
          pages = emptyList(),
          mediaItems = emptyList(),
          events = emptyList(),
          workshops = emptyList(),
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

    composeRule.onNodeWithTag("admin_menu_grid").performScrollToNode(hasTestTag("admin_grid_tile_BTMO_STRUCTURE"))
    composeRule.onNodeWithTag("admin_grid_tile_BTMO_STRUCTURE").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_btmo_showcase_card").assertExists()

    composeRule.onNodeWithTag("admin_back_to_grid_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_menu_grid").performScrollToNode(hasTestTag("admin_grid_tile_MEDIA"))
    composeRule.onNodeWithTag("admin_grid_tile_MEDIA").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_barg_rizan_archive_card").assertExists()
  }

  @Test
  fun portalJsonMappers_roundTripBtmoShowcaseAndBargRizanArchiveVideos() {
    val cfg = BtmoShowcaseConfig(
      conceptText = "مفهوم BTMO",
      goldenAngelsText = "توضیح Golden Angels",
      colorfulText = "توضیح Colorful",
      goalsAndStructureText = "اهداف و ساختار",
      introVideoTitle = "معرفی رسمی",
      introVideoUrl = "https://mok.ir/intro.mp4",
      introVideoCoverUrl = "https://mok.ir/cover.jpg",
      introCardVideoUrl = "https://mok.ir/intro-card.mp4",
      introCardCoverUrl = "https://mok.ir/intro-card.jpg",
      hybridEducationVideoUrl = "https://mok.ir/hybrid.mp4",
      hybridEducationCoverUrl = "https://mok.ir/hybrid.jpg",
      colorfulAngelsVideoUrl = "https://mok.ir/colorful-angels.mp4",
      colorfulAngelsCoverUrl = "https://mok.ir/colorful-angels.jpg",
      departureVideoUrl = "https://mok.ir/departure.mp4",
      departureCoverUrl = "https://mok.ir/departure.jpg",
      updatedAtText = "1405-01-10"
    )
    val decodedCfg = PortalJsonMappers.mapBtmoShowcaseConfig(
      PortalJsonMappers.encodeBtmoShowcaseConfig(cfg)
    )
    assertEquals(cfg, decodedCfg)

    val videos = listOf(
      BargRizanArchiveVideo(
        id = "brv_1",
        title = "اجرای دف‌نوازان",
        description = "آرشیو برگ\u200Cریزان",
        videoUrl = "https://mok.ir/v1.mp4",
        coverUrl = "https://mok.ir/c1.jpg",
        published = true,
        sortOrder = 1L,
        createdAtText = "1405-01-11"
      ),
      BargRizanArchiveVideo(
        id = "brv_2",
        title = "پیش‌نویس منتشرنشده",
        published = false,
        sortOrder = 2L
      )
    )
    val decodedVideos = PortalJsonMappers.mapBargRizanArchiveVideos(
      PortalJsonMappers.encodeBargRizanArchiveVideos(videos)
    )
    assertEquals(2, decodedVideos.size)
    assertEquals("اجرای دف‌نوازان", decodedVideos[0].title)
    assertTrue(decodedVideos[0].published)
    assertFalse(decodedVideos[1].published)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
  fun splashScreen_bottomFourCardsMatchUpperEightCardsInDimensionsAndSpacing() {
    val navigated = mutableListOf<String>()
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        SplashScreen(
          onNavigateQuickTarget = { navigated.add(it) }
        )
      }
    }
    composeRule.waitForIdle()

    val row1Tags = listOf("BAND", "STORES", "COMMUNITY", "PAYKARHA").map { "splash_quick_$it" }
    val row2Tags = listOf("PROGRAMS", "CLINIC_MUSIC", "ARC_MUSIC", "SUGGESTIONS").map { "splash_quick_$it" }
    val row3Tags = listOf("ABOUT_BTMO", "PERFORMANCES_CLUB", "PERFORMANCES_HOUSE", "PERFORMANCES_HALL").map { "splash_quick_$it" }

    val row1Bounds = row1Tags.map { composeRule.onNodeWithTag(it).performScrollTo().getBoundsInRoot() }
    val row2Bounds = row2Tags.map { composeRule.onNodeWithTag(it).performScrollTo().getBoundsInRoot() }
    val row3Bounds = row3Tags.map { composeRule.onNodeWithTag(it).performScrollTo().getBoundsInRoot() }

    val referenceWidth = row1Bounds.first().width.value
    val referenceHeight = row1Bounds.first().height.value

    // Every card in Row 1, Row 2, and Row 3 matches exact width & height (within 1dp rounding)
    (row1Bounds + row2Bounds + row3Bounds).forEach { b ->
      assertTrue("Width mismatch: ${b.width.value} vs $referenceWidth", kotlin.math.abs(b.width.value - referenceWidth) <= 1.5f)
      assertTrue("Height mismatch: ${b.height.value} vs $referenceHeight", kotlin.math.abs(b.height.value - referenceHeight) <= 1.5f)
    }

    // All 4 cards within each row sit on the same horizontal row baseline
    assertTrue(row3Bounds.all { kotlin.math.abs(it.top.value - row3Bounds.first().top.value) <= 1.5f })

    // Vertical spacing between Row 2 and Row 3 matches spacing between Row 1 and Row 2
    val gap12 = row2Bounds.first().top.value - row1Bounds.first().bottom.value
    val gap23 = row3Bounds.first().top.value - row2Bounds.first().bottom.value
    assertTrue("Row spacing mismatch: gap12=$gap12 vs gap23=$gap23", kotlin.math.abs(gap12 - gap23) <= 1.5f)

    // Clicking the bottom 4 cards still triggers exact routes
    row3Tags.forEach { tag -> composeRule.onNodeWithTag(tag).performScrollTo().performClick() }
    assertEquals(listOf("ABOUT_BTMO", "PERFORMANCES_CLUB", "PERFORMANCES_HOUSE", "PERFORMANCES_HALL"), navigated)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
  fun quickAccessHubScreen_bottomFourCardsMatchUpperEightCardsInDimensionsAndSpacing() {
    var openedBtmo = false
    val openedPerfTabs = mutableListOf<String>()
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        QuickAccessHubScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenClubs = {},
          onOpenBand = {},
          onOpenMainSection = {},
          onOpenPaykarha = {},
          onOpenClinicMusic = {},
          onOpenContact = {},
          onOpenAboutBtmo = { openedBtmo = true },
          onOpenPerformancesTab = { openedPerfTabs.add(it) }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("quick_access_screen").performScrollToNode(hasTestTag("home_main_grid_section"))
    val row1Tags = listOf("home_grid_band", "home_grid_stores", "home_grid_community", "home_grid_paykarha")
    val row2Tags = listOf("home_grid_programs", "home_grid_clinic_music", "home_grid_arc_music", "home_grid_suggestions")
    val row3Tags = listOf("home_grid_about_btmo", "home_grid_club_space", "home_grid_saraye_space", "home_grid_hall_space")

    val row1Bounds = row1Tags.map { composeRule.onNodeWithTag(it).performScrollTo().getBoundsInRoot() }
    val row2Bounds = row2Tags.map { composeRule.onNodeWithTag(it).performScrollTo().getBoundsInRoot() }
    val row3Bounds = row3Tags.map { composeRule.onNodeWithTag(it).performScrollTo().getBoundsInRoot() }

    val refWidth = row1Bounds.first().width.value
    val refHeight = row1Bounds.first().height.value

    (row1Bounds + row2Bounds + row3Bounds).forEach { b ->
      assertTrue("Width mismatch: ${b.width.value} vs $refWidth", kotlin.math.abs(b.width.value - refWidth) <= 1.5f)
      assertTrue("Height mismatch: ${b.height.value} vs $refHeight", kotlin.math.abs(b.height.value - refHeight) <= 1.5f)
    }

    assertTrue(row3Bounds.all { kotlin.math.abs(it.top.value - row3Bounds.first().top.value) <= 1.5f })
    val gap12 = row2Bounds.first().top.value - row1Bounds.first().bottom.value
    val gap23 = row3Bounds.first().top.value - row2Bounds.first().bottom.value
    assertTrue("Row spacing mismatch: gap12=$gap12 vs gap23=$gap23", kotlin.math.abs(gap12 - gap23) <= 1.5f)

    row3Tags.forEach { composeRule.onNodeWithTag(it).performScrollTo().performClick() }
    assertTrue(openedBtmo)
    assertEquals(listOf("CLUB", "HOUSE", "HALL"), openedPerfTabs)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
  fun performancesHouseTab_rendersTwoColumnFullBleedPhotoCardsWithBadgeAndRoutes() {
    val openedHouses = mutableListOf<String>()
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PerformancesScreen(
          venues = SeedData.defaultVenues,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVenue = {},
          onOpenContact = {},
          onOpenAdmin = {},
          houses = SeedData.defaultHouses,
          onOpenHouse = { openedHouses.add(it) }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("venue_type_tab_HOUSE").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    val card1Bounds = composeRule.onNodeWithTag("perf_house_card_house_violin").assertIsDisplayed().getBoundsInRoot()
    val card2Bounds = composeRule.onNodeWithTag("perf_house_card_house_piano").assertIsDisplayed().getBoundsInRoot()
    val card3Bounds = composeRule.onNodeWithTag("perf_house_card_house_guitar").assertIsDisplayed().getBoundsInRoot()

    // 2-column mobile grid: card1 and card2 side-by-side on Row 1, card3 on Row 2 below
    assertTrue("Row 1 cards not aligned: ${card1Bounds.top} vs ${card2Bounds.top}", kotlin.math.abs(card1Bounds.top.value - card2Bounds.top.value) <= 1.5f)
    assertTrue("Row 1 card widths differ: ${card1Bounds.width} vs ${card2Bounds.width}", kotlin.math.abs(card1Bounds.width.value - card2Bounds.width.value) <= 1.5f)
    assertTrue("Row 1 cards should not overlap horizontally", card1Bounds.left.value >= card2Bounds.right.value || card2Bounds.left.value >= card1Bounds.right.value)
    assertTrue("Card height should be full-bleed photographic (>= 190dp), was ${card1Bounds.height.value}", card1Bounds.height.value >= 190f)
    assertTrue("Card 3 must sit in Row 2 below Card 1", card3Bounds.top.value > card1Bounds.bottom.value)

    // Badge "شاخه تخصصی" & branch titles visible over image
    assertTrue(composeRule.onAllNodesWithText("شاخه تخصصی").fetchSemanticsNodes().isNotEmpty())
    composeRule.onNodeWithText("خانه ویولن").assertIsDisplayed()
    composeRule.onNodeWithText("خانه پیانو").assertIsDisplayed()

    // Click navigation preserved across rows
    composeRule.onNodeWithTag("perf_house_card_house_violin").performClick()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("perf_house_card_house_percussion"))
    val card9Bounds = composeRule.onNodeWithTag("perf_house_card_house_percussion").assertIsDisplayed().getBoundsInRoot()
    assertTrue("9th odd card keeps half-column width: ${card9Bounds.width} vs ${card1Bounds.width}", kotlin.math.abs(card9Bounds.width.value - card1Bounds.width.value) <= 1.5f)
    composeRule.onNodeWithTag("perf_house_card_house_percussion").performClick()

    assertEquals(listOf("house_violin", "house_percussion"), openedHouses)
  }

  @Test
  fun performancesSocietyTab_showsFourMainCategoriesAndConnectsSelectedAndEventsRoutes() {
    var selectedMusicOpened = false
    var eventsOpened = false
    val submissions = mutableListOf<Triple<String, String, String>>()
    var failNext = false

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PerformancesScreen(
          venues = SeedData.defaultVenues,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVenue = {},
          onOpenContact = {},
          onOpenAdmin = {},
          onOpenBargRizan = { selectedMusicOpened = true },
          onOpenEvents = { eventsOpened = true },
          initialTabCode = "SOCIETY",
          onSubmitClubMembershipRequest = { first, last, phone, clubTitle, clubCategory, onResult ->
            submissions.add(Triple("$first $last", phone, "$clubTitle|$clubCategory"))
            if (failNext) {
              onResult(Result.failure(IllegalStateException("network")))
            } else {
              onResult(Result.success(Unit))
            }
          }
        )
      }
    }
    composeRule.waitForIdle()

    // 1. Verify all 4 main categories + exact Persian descriptions
    composeRule.onNodeWithTag("society_section_header").assertIsDisplayed()
    composeRule.onNodeWithTag("club_main_card_general").assertIsDisplayed()
    composeRule.onNodeWithText("باشگاه عمومی").assertIsDisplayed()
    composeRule.onNodeWithText("اگر به موسیقی علاقه‌مند هستید، در این باشگاه عضو شوید.").assertIsDisplayed()

    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_specialized"))
    composeRule.onNodeWithText("باشگاه تخصصی").assertIsDisplayed()
    composeRule.onNodeWithText("اگر سبک خاصی از موسیقی را دنبال می‌کنید، در این باشگاه عضو شوید.").assertIsDisplayed()

    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_selected"))
    composeRule.onNodeWithText("برگزیدگان").assertIsDisplayed()
    composeRule.onNodeWithTag("club_main_action_selected").performClick()
    assertTrue(selectedMusicOpened)

    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_events"))
    composeRule.onNodeWithText("شرکت در رویداد").assertIsDisplayed()
    composeRule.onNodeWithText("اگر می‌خواهید در رویدادها به‌عنوان تماشاگر شرکت کنید، در اینجا عضو شوید.").assertIsDisplayed()
    composeRule.onNodeWithTag("club_main_action_events").performClick()
    assertTrue(eventsOpened)

    // 2. General Club form validation, error state, and success state
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_general"))
    composeRule.onNodeWithTag("club_main_action_general").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("club_membership_dialog_club_general").assertIsDisplayed()
    // Empty submit fails client validation without calling backend
    composeRule.onNodeWithTag("club_membership_submit_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(0, submissions.size)

    // Fill invalid mobile -> still blocked
    composeRule.onNodeWithTag("club_membership_first_name_input").performTextInput("آرش")
    composeRule.onNodeWithTag("club_membership_last_name_input").performTextInput("کریمی")
    composeRule.onNodeWithTag("club_membership_phone_input").performTextInput("12345")
    composeRule.onNodeWithTag("club_membership_submit_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(0, submissions.size)

    // Valid Persian mobile + simulated backend failure -> exact Persian error message
    failNext = true
    composeRule.onNodeWithTag("club_membership_phone_input").performTextClearance()
    composeRule.onNodeWithTag("club_membership_phone_input").performTextInput("۰۹۱۲۳۴۵۶۷۸۹")
    composeRule.onNodeWithTag("club_membership_submit_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_membership_error_banner").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("ارسال درخواست با مشکل مواجه شد. لطفاً دوباره تلاش کنید.").assertIsDisplayed()

    // Retry with success -> exact Persian success message + initial status label
    failNext = false
    composeRule.onNodeWithTag("club_membership_submit_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_membership_success_banner").assertIsDisplayed()
    composeRule.onNodeWithText("درخواست عضویت شما با موفقیت برای تیم مدیریت MOK ارسال شد.").assertIsDisplayed()
    composeRule.onNodeWithText("وضعیت درخواست: در انتظار بررسی").assertIsDisplayed()
    assertEquals(Triple("آرش کریمی", "09123456789", "باشگاه عمومی|باشگاه عمومی"), submissions.last())
    composeRule.onNodeWithTag("club_membership_close_btn").performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun performancesSocietyTab_specializedClubsShowsSixGenresWithIndependentMembershipForms() {
    val capturedClubs = mutableListOf<Pair<String, String>>()
    var pendingCallback: ((Result<Unit>) -> Unit)? = null

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PerformancesScreen(
          venues = SeedData.defaultVenues,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVenue = {},
          onOpenContact = {},
          onOpenAdmin = {},
          initialTabCode = "SOCIETY",
          onSubmitClubMembershipRequest = { first, last, phone, clubTitle, clubCategory, onResult ->
            capturedClubs.add(clubTitle to "$first|$last|$phone|$clubCategory")
            pendingCallback = onResult
          }
        )
      }
    }
    composeRule.waitForIdle()

    // Enter Specialized Clubs
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("club_main_card_specialized"))
    composeRule.onNodeWithTag("club_main_action_specialized").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("specialized_clubs_section_header").assertIsDisplayed()

    // Verify all 6 specialized music clubs exist
    val expectedSix = listOf(
      "specialized_club_card_pop" to "باشگاه پاپ",
      "specialized_club_card_rock" to "باشگاه راک",
      "specialized_club_card_classic" to "باشگاه کلاسیک",
      "specialized_club_card_traditional" to "باشگاه سنتی",
      "specialized_club_card_folk" to "باشگاه محلی",
      "specialized_club_card_fusion" to "باشگاه تلفیقی"
    )
    expectedSix.forEach { (tag, title) ->
      composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag(tag))
      composeRule.onNodeWithTag(tag).assertIsDisplayed()
      composeRule.onNodeWithText(title).assertIsDisplayed()
    }

    // Open باشگاه راک membership form & verify duplicate-click protection while submitting
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("specialized_club_card_rock"))
    composeRule.onNodeWithTag("specialized_club_join_rock").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_membership_dialog_specialized_rock").assertIsDisplayed()
    composeRule.onNodeWithTag("club_membership_first_name_input").performTextInput("سارا")
    composeRule.onNodeWithTag("club_membership_last_name_input").performTextInput("احمدی")
    composeRule.onNodeWithTag("club_membership_phone_input").performTextInput("09181112233")
    composeRule.onNodeWithTag("club_membership_submit_btn").performClick()
    composeRule.waitForIdle()
    // Second rapid click while in-flight must NOT create a duplicate submission
    composeRule.onNodeWithTag("club_membership_submit_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(1, capturedClubs.size)
    assertEquals("باشگاه راک", capturedClubs.first().first)
    assertEquals("سارا|احمدی|09181112233|باشگاه تخصصی — راک", capturedClubs.first().second)
    pendingCallback?.invoke(Result.success(Unit))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_membership_success_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("club_membership_close_btn").performClick()
    composeRule.waitForIdle()

    // Open باشگاه محلی membership form -> verify completely independent form state & exact club identity
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("specialized_club_card_folk"))
    composeRule.onNodeWithTag("specialized_club_join_folk").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_membership_dialog_specialized_folk").assertIsDisplayed()
    composeRule.onNodeWithTag("club_membership_first_name_input").performTextInput("کیوان")
    composeRule.onNodeWithTag("club_membership_last_name_input").performTextInput("مرادی")
    composeRule.onNodeWithTag("club_membership_phone_input").performTextInput("09183334455")
    composeRule.onNodeWithTag("club_membership_submit_btn").performClick()
    composeRule.waitForIdle()
    pendingCallback?.invoke(Result.success(Unit))
    composeRule.waitForIdle()
    assertEquals(2, capturedClubs.size)
    assertEquals("باشگاه محلی", capturedClubs[1].first)
    assertEquals("کیوان|مرادی|09183334455|باشگاه تخصصی — محلی", capturedClubs[1].second)
    composeRule.onNodeWithTag("club_membership_close_btn").performClick()
    composeRule.waitForIdle()

    // Navigate back to the 4 main club categories
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("specialized_clubs_back_btn"))
    composeRule.onNodeWithTag("specialized_clubs_back_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_main_card_general").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
  fun visualPhotographyUpgrades_clubsBandStoresAndWorkshopsRenderCleanly() {
    val tabState = mutableIntStateOf(0)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (tabState.intValue) {
          0 -> ClubsScreen(
            clubs = SeedData.defaultClubs,
            joinedClubIds = emptySet(),
            portalSession = PortalAuthSession(),
            contactSettings = SeedData.defaultContactSettings,
            onToggleJoinClub = {},
            onOpenInternalSpace = {},
            onOpenPublicBargRizan = {},
            onOpenContact = {}
          )
          1 -> BandExplorerScreen(
            selectedPath = null,
            contactSettings = SeedData.defaultContactSettings,
            onSelectPath = {},
            onOpenPathDetail = {},
            onOpenContact = {}
          )
          2 -> StoresScreen(
            stores = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            servicesOnlyMode = true,
            onOpenStore = {},
            onOpenContact = {},
            onOpenAdmin = {}
          )
          else -> ProgramsScreen(
            events = SeedData.defaultEvents,
            workshops = SeedData.defaultWorkshops,
            campaigns = listOf(com.example.data.model.Campaign(id = "camp_oun_ba_man", title = "پویش اون با من")),
            pages = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            currentUserName = "کاربر ماک",
            isEditor = false,
            onOpenCampaign = {},
            onOpenInAppUrl = { _, _ -> },
            onSubmitRequest = { _, _, _, _, _ -> },
            onOpenContact = {},
            onOpenAdmin = {},
            initialTabIndex = 1
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_bar_specialized"))
    composeRule.onNodeWithTag("clubs_bar_specialized").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_enter_btmo_btn"))
    composeRule.onNodeWithTag("clubs_enter_btmo_btn").assertIsDisplayed()

    tabState.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("band_header_banner").assertIsDisplayed()

    tabState.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_services_featured_cards").assertIsDisplayed()

    tabState.intValue = 3
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("workshop_card_ws_ensemble_kermanshah").assertIsDisplayed()
  }

  @Test
  fun communityStoresContestAndDefaultChairs_matchRequestedMokUpdates() {
    val sectionState = mutableIntStateOf(0)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (sectionState.intValue) {
          0 -> CommunityScreen(
            categories = SeedData.communityGroups,
            contactSettings = SeedData.defaultContactSettings,
            onOpenGroup = {},
            onOpenContact = {},
            organizations = SeedData.defaultOrganizations,
            onOpenOrganization = {}
          )
          1 -> StoresScreen(
            stores = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            servicesOnlyMode = false,
            onOpenStore = {},
            onOpenContact = {},
            onOpenAdmin = {}
          )
          2 -> ArcSubsectionDetailScreen(
            subsection = SeedData.arcMusicSubsections.first { it.id == "arc_contest" },
            pages = emptyList(),
            links = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            currentUserName = "کاربر",
            isEditor = false,
            onOpenLink = {},
            onSubmitRequest = { _, _, _, _, _ -> },
            onOpenContact = {},
            onOpenAdmin = {}
          )
          else -> FreeThinkingChairsScreen(
            chairs = SeedData.defaultFreeThinkingChairs,
            registrations = emptyList(),
            portalSession = PortalAuthSession(),
            contactSettings = SeedData.defaultContactSettings,
            onSubmitRegistration = { _, _, _, _, _, _, _, _ -> }
          )
        }
      }
    }
    composeRule.waitForIdle()

    // Community: only multi-org text + 4 vertical list bars, no login/signup boxes
    composeRule.onNodeWithTag("community_banner_text").assertIsDisplayed()
    composeRule.onNodeWithText("شما می‌توانید به‌صورت هم‌زمان در بیش از یک تشکل عضو باشید و در فعالیت‌ها مشارکت کنید.").assertIsDisplayed()
    composeRule.onNodeWithTag("community_list").performScrollToNode(hasTestTag("community_sector_student_btn"))
    composeRule.onNodeWithTag("community_sector_student_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("community_list").performScrollToNode(hasTestTag("community_sector_university_btn"))
    composeRule.onNodeWithTag("community_sector_university_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("community_list").performScrollToNode(hasTestTag("community_sector_civic_btn"))
    composeRule.onNodeWithTag("community_sector_civic_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("community_list").performScrollToNode(hasTestTag("community_sector_musicians_btn"))
    composeRule.onNodeWithTag("community_sector_musicians_btn").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("برای ثبت‌نام یا ورود به سایت", substring = true).fetchSemanticsNodes().size)

    // Stores: 2 main icons
    sectionState.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_store_two_main_icons").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("music_store_main_stores_icon").assertIsDisplayed()
    composeRule.onNodeWithTag("music_store_main_services_icon").assertIsDisplayed()
    composeRule.onNodeWithTag("music_store_sub_سازفروشی").assertIsDisplayed()
    composeRule.onNodeWithTag("music_store_sub_کتاب‌فروشی").assertIsDisplayed()
    composeRule.onNodeWithTag("music_store_sub_اکسسوری‌های مرتبط با موسیقی").assertIsDisplayed()
    composeRule.onNodeWithTag("music_service_sub_ناخن‌کاری برای نوازندگان").assertIsDisplayed()
    composeRule.onNodeWithTag("music_service_sub_سفارش اکسسوری‌های مرتبط").assertIsDisplayed()
    composeRule.onNodeWithTag("music_service_sub_نقاشی روی سازها").assertIsDisplayed()

    // Contest: empty until MOK management uploads media/content
    sectionState.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("contest_empty_screen").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("مسابقه").fetchSemanticsNodes().size)

    // Default Free Thinking Chairs: empty topics, old titles removed, bottom notice shown
    sectionState.intValue = 3
    composeRule.waitForIdle()
    assertEquals(0, SeedData.defaultFreeThinkingChairs.size)
    composeRule.onNodeWithTag("chairs_empty_state").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("آینده موسیقی در مدارس کشور", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("هویت موسیقی مقامی و تلفیقی معاصر", substring = true).fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("chairs_screen_list").performScrollToNode(hasTestTag("chairs_bottom_recording_notice"))
    composeRule.onNodeWithTag("chairs_bottom_recording_notice").assertIsDisplayed()
  }

  @Test
  fun globalNewsBanner_replacesOldTitleAndRedirectsToNewsViaCompositionLocal() {
    var newsOpenedCount = 0
    var contactOpenedCount = 0
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        CompositionLocalProvider(LocalOpenNewsAction provides { newsOpenedCount++ }) {
          BetmoContactFooter(
            contactSettings = SeedData.defaultContactSettings,
            onOpenContactPage = { contactOpenedCount++ }
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("global_mok_news_banner_title", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("اخبار MOK").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("تشکل‌های موسیقی کرمانشاه", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("ارتباط با ما", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("footer_direct_call_button").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("footer_contact_page_button").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("global_mok_news_banner").performClick()
    composeRule.waitForIdle()
    assertEquals(1, newsOpenedCount)
    assertEquals(0, contactOpenedCount)
  }

  @Test
  fun performancesScreen_directClubTargetOpensGeneralAndSpecializedTargetsDirectly() {
    val targetMode = mutableStateOf("GENERAL")
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        PerformancesScreen(
          venues = SeedData.defaultVenues,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVenue = {},
          onOpenContact = {},
          onOpenAdmin = {},
          initialTabCode = "SOCIETY",
          initialClubTarget = targetMode.value
        )
      }
    }
    composeRule.waitForIdle()

    // Direct entry to عمومی opens the actual باشگاه عمومی membership dialog on اجراها ← باشگاه‌ها
    composeRule.onNodeWithTag("club_membership_dialog_club_general").assertIsDisplayed()
    composeRule.onNodeWithTag("club_membership_cancel_btn").performClick()
    composeRule.waitForIdle()

    // Direct entry to تخصصی opens the actual باشگاه تخصصی 6-genre view on اجراها ← باشگاه‌ها
    targetMode.value = "SPECIALIZED"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("specialized_clubs_section_header").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("specialized_club_card_pop"))
    composeRule.onNodeWithText("باشگاه پاپ").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("specialized_club_card_fusion"))
    composeRule.onNodeWithText("باشگاه تلفیقی").assertIsDisplayed()
  }

  @Test
  fun bottomAuthBanner_removedGloballyAcrossClubsStoresBargRizanAndProfile() {
    val activeScreen = mutableStateOf("CLUBS")
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (activeScreen.value) {
          "CLUBS" -> ClubsScreen(
            clubs = SeedData.defaultClubs,
            joinedClubIds = emptySet(),
            contactSettings = SeedData.defaultContactSettings,
            onToggleJoinClub = {},
            onOpenInternalSpace = {},
            onOpenPublicBargRizan = {},
            onOpenContact = {},
            isAuthenticated = false,
            onOpenAuth = {},
            onOpenProfile = {}
          )
          "STORES" -> StoresScreen(
            stores = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenStore = {},
            onOpenContact = {},
            onOpenAdmin = {},
            isAuthenticated = false,
            onOpenAuth = {},
            onOpenProfile = {}
          )
          "BARG" -> BargRizanScreen(
            mediaItems = SeedData.defaultMediaItems,
            categories = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenVideo = {},
            onOpenContact = {},
            onOpenAdmin = {},
            isAuthenticated = false,
            onOpenAuth = {},
            onOpenProfile = {}
          )
          else -> ProfileScreen(
            portalSession = PortalAuthSession(),
            organizations = SeedData.defaultOrganizations,
            contactSettings = SeedData.defaultContactSettings,
            reduceMotion = true,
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
    }

    listOf("CLUBS" to "clubs", "STORES" to "stores", "BARG" to "barg", "PROFILE" to "profile").forEach { (screen, prefix) ->
      activeScreen.value = screen
      composeRule.waitForIdle()
      assertEquals(0, composeRule.onAllNodesWithText("برای ثبت‌نام یا ورود به سایت", substring = true).fetchSemanticsNodes().size)
      assertEquals(0, composeRule.onAllNodesWithText("پایین صفحه", substring = true).fetchSemanticsNodes().size)
      assertEquals(0, composeRule.onAllNodesWithTag("${prefix}_bottom_auth_card").fetchSemanticsNodes().size)
      assertEquals(0, composeRule.onAllNodesWithTag("${prefix}_bottom_auth_hint").fetchSemanticsNodes().size)
      assertEquals(0, composeRule.onAllNodesWithTag("${prefix}_bottom_login_btn").fetchSemanticsNodes().size)
      assertEquals(0, composeRule.onAllNodesWithTag("${prefix}_bottom_register_btn").fetchSemanticsNodes().size)
    }
  }
}





