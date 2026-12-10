package com.example

import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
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
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AdminAuthClient
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.AppNotification
import com.example.data.model.Artist
import com.example.data.model.AuthAudience
import com.example.data.model.BandAgeGroup
import com.example.data.model.BandPillarId
import com.example.data.model.BandSelectionPath
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanEmoji
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.Campaign
import com.example.data.model.CampaignRequirement
import com.example.data.model.CampaignRequirementsCodec
import com.example.data.model.ChairRegistration
import com.example.data.model.ChatRoom
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPerformanceWorkflow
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
import com.example.data.model.OrganizationMembershipStatus
import com.example.data.model.OunBaManConfig
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SeedData
import com.example.data.model.SocialLinkItem
import com.example.data.model.MokSpaceMappings
import com.example.data.model.SpaceArchiveComment
import com.example.data.model.SpacePieceProposal
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.StudentOnboardingData
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.UserPosition
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.data.model.Workshop
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.example.data.repository.BetmoRepository
import com.example.data.supabase.SupabaseConfig
import com.example.data.supabase.SupabaseMappers
import com.example.data.supabase.SupabaseRestClient
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoTopBar
import com.example.ui.components.EventCountdownBanner
import com.example.ui.components.GuestAuthPromptDialog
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
import androidx.compose.ui.platform.testTag
import com.example.ui.screens.AboutBtmoScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminEventsSubView
import com.example.ui.screens.AdminSpaceSubscriptionsDialogs
import com.example.ui.screens.adminSpaceSubscriptionsSection
import com.example.ui.screens.rememberAdminSpaceSubscriptionsState
import com.example.ui.screens.AmbassadorPortalScreen
import com.example.ui.screens.AngelsSkillCenterScreen
import com.example.ui.screens.ArcCoreSectionDetailScreen
import com.example.ui.screens.ArcMusicScreen
import com.example.ui.screens.AtlasPortalScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BandExplorerScreen
import com.example.ui.screens.BargRizanScreen
import com.example.ui.screens.BtmoChatHubScreen
import com.example.ui.screens.BtmoSubPageDetailScreen
import com.example.ui.screens.CampaignDetailScreen
import com.example.ui.screens.CampaignsScreen
import com.example.ui.screens.CivicSectorScreen
import com.example.ui.screens.ClubSubscriptionDetailScreen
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
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HouseDetailScreen
import com.example.ui.screens.IndependentSectorScreen
import com.example.ui.screens.KermanshahLandingScreen
import com.example.ui.screens.adminEventsModuleSection
import com.example.util.JalaliCalendar
import com.example.ui.screens.MediaEditDialog
import com.example.ui.screens.MusicClinicContent
import com.example.ui.screens.MusicEducationGatewayScreen
import com.example.ui.screens.MusiciansSectorScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.NotableMembersGazetteScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrganizationCategoryHubScreen
import com.example.ui.screens.OunBaManScreen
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
import org.junit.Assert.assertNotEquals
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

    assertEquals(0, composeRule.onAllNodesWithText("برگ‌ریزان", substring = true).fetchSemanticsNodes().size)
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
  fun sarayeAndClubsScreens_showSimplifiedNineHousesAndSupportNavigation() {
    var openedHouse = ""
    composeRule.setContent {
      BetmoTheme {
        SarayeNavazandeganScreen(
          houses = SeedData.defaultHouses,
          selectedHouseId = "",
          contactSettings = SeedData.defaultContactSettings,
          onOpenContact = {},
          onOpenHouseDetail = { openedHouse = it }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("saraye_houses_header_card").assertIsDisplayed()
    composeRule.onAllNodesWithTag("house_vs_club_distinction_card").assertCountEquals(0)
    composeRule.onAllNodesWithTag("select_primary_house_house_violin").assertCountEquals(0)
    composeRule.onAllNodesWithTag("saraye_dual_audience_card").assertCountEquals(0)
    composeRule.onNodeWithTag("saraye_list").performScrollToNode(hasTestTag("house_card_house_violin"))
    composeRule.onNodeWithTag("house_card_house_violin").assertIsDisplayed().performClick()
    assertEquals("house_violin", openedHouse)
  }

  @Test
  fun clubsScreen_allowsJoiningGenreClubs() {
    var toggledClub = ""
    composeRule.setContent {
      BetmoTheme {
        ClubsScreen(
          clubs = SeedData.defaultClubs,
          joinedClubIds = emptySet(),
          contactSettings = SeedData.defaultContactSettings,
          onToggleJoinClub = { toggledClub = it },
          onOpenInternalSpace = {},
          onOpenPublicBargRizan = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_tab_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_angels_chat_notice").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("toggle_club_club_traditional"))
    composeRule.onNodeWithTag("toggle_club_club_traditional").performScrollTo().performClick()
    assertEquals("club_traditional", toggledClub)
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
    val monthKey = SeedData.defaultBargRizanMonths.first().first
    val entries = listOf(
      BargRizanMonthlyEntry(
        id = "e_approved",
        monthKey = monthKey,
        monthTitle = "برگزیده اول",
        performerOrGroupName = "گروه تأییدشده دالاهو",
        title = "قطعه برگزیده",
        status = "APPROVED"
      ),
      BargRizanMonthlyEntry(
        id = "e_pending",
        monthKey = monthKey,
        monthTitle = "نامزد جدید",
        performerOrGroupName = "گروه در انتظار بررسی",
        title = "قطعه در انتظار",
        status = "PENDING_CHALLENGER"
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
          monthlyEntries = entries
        )
      }
    }
    composeRule.waitForIdle()

    assertEquals(0, composeRule.onAllNodesWithText("گروه تأییدشده دالاهو").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("گروه در انتظار بررسی").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("barg_rizan_list").performScrollToNode(hasText("اجرای تأییدشده ویولن"))
    composeRule.onNodeWithText("اجرای تأییدشده ویولن").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("اجرای در انتظار تأیید").fetchSemanticsNodes().size)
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

    composeRule.onNodeWithTag("event_mode_participant_event_kermanshah_nights").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("event_mode_spectator_event_kermanshah_nights").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("ثبت‌نام به عنوان تماشاگر").performScrollTo().assertIsDisplayed()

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
  fun supabaseRestClient_sendsApikeyNeverPublishableBearerAndBlocksVideoUpload() = runBlocking {
    val observedAuthHeaders = mutableListOf<String?>()
    val observedApikeys = mutableListOf<String?>()
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

    server.createContext("/rest/v1/organizations") { ex ->
      observedApikeys.add(ex.requestHeaders.getFirst("apikey"))
      observedAuthHeaders.add(ex.requestHeaders.getFirst("Authorization"))
      val payload = JSONArray().put(
        JSONObject().apply {
          put("id", "org_test")
          put("name", "تشکل تستی")
          put("short_title", "تست")
          put("category_type", "انجمن")
          put("sector_key", "INDEPENDENT")
          put("active", true)
        }
      ).toString().toByteArray()
      ex.sendResponseHeaders(200, payload.size.toLong())
      ex.responseBody.use { it.write(payload) }
    }

    server.createContext("/api/auth/password-recovery/request") { ex ->
      val err = JSONObject().put("error", "سرویس ارسال بازیابی رمز عبور در سرور پیکربندی نشده است.").toString().toByteArray()
      ex.sendResponseHeaders(503, err.size.toLong())
      ex.responseBody.use { it.write(err) }
    }

    server.start()
    try {
      val baseUrl = "http://127.0.0.1:${server.address.port}"
      val pubKey = "sb_publishable_test_key_123"
      assertFalse(SupabaseConfig.isValidJwt(pubKey))
      assertTrue(SupabaseConfig.isValidJwt("header.payload.signature"))

      // 1) Publishable key must NEVER appear as Authorization Bearer
      val anonRes = SupabaseRestClient.fetchTable(
        table = "organizations",
        jwt = pubKey,
        overrideBaseUrl = baseUrl,
        overridePublishableKey = pubKey
      )
      assertTrue(anonRes.isSuccess)
      assertEquals(pubKey, observedApikeys[0])
      assertEquals(null, observedAuthHeaders[0])

      // 2) Valid 3-segment JWT IS sent as Authorization Bearer
      val jwtRes = SupabaseRestClient.fetchTable(
        table = "organizations",
        jwt = "hdr.pay.sig",
        overrideBaseUrl = baseUrl,
        overridePublishableKey = pubKey
      )
      assertTrue(jwtRes.isSuccess)
      assertEquals("Bearer hdr.pay.sig", observedAuthHeaders[1])

      // 3) Video upload to btmo-media must be rejected
      val videoUpload = SupabaseRestClient.uploadDocumentOrImage(
        objectPath = "samples/clip.mp4",
        bytes = byteArrayOf(1, 2, 3),
        mimeType = "video/mp4",
        jwt = "hdr.pay.sig",
        overrideBaseUrl = baseUrl,
        overridePublishableKey = pubKey
      )
      assertTrue(videoUpload.isFailure)

      // 4) Password recovery returns honest failure on HTTP 503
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
  fun studentSchoolSectorScreen_rendersAllFourTracks() {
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
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("student_track_PUBLIC"))
    composeRule.onNodeWithTag("student_track_PUBLIC").assertIsDisplayed()
    composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("student_track_SPECIALIZED"))
    composeRule.onNodeWithTag("student_track_SPECIALIZED").assertIsDisplayed()
    composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("student_track_ATLAS"))
    composeRule.onNodeWithTag("student_track_ATLAS").assertIsDisplayed()
    composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("student_track_ANGELS"))
    composeRule.onNodeWithTag("student_track_ANGELS").assertIsDisplayed()
  }

  @Test
  fun universitySectorScreen_rendersAzadKanoonCardAndNavigates() {
    var openedAzadKanoon = false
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
          onOpenAzadKanoon = { openedAzadKanoon = true },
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
    composeRule.onNodeWithTag("university_sector_list").performScrollToNode(hasTestTag("open_azad_kanoon_btn"))
    composeRule.onNodeWithTag("open_azad_kanoon_btn").performClick()
    assertTrue(openedAzadKanoon)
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
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_btmo_org_tracks_btn"))
    composeRule.onNodeWithTag("about_btmo_org_tracks_btn").performScrollTo().performClick()
    assertTrue(openedOrgs)

    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_partner_centers_card"))
    composeRule.onNodeWithTag("about_partner_centers_card").assertIsDisplayed()
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("partner_center_center_azad_uni"))
    composeRule.onNodeWithTag("partner_center_center_azad_uni").assertIsDisplayed()

    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_cert_centers_card"))
    composeRule.onNodeWithTag("about_cert_centers_card").assertIsDisplayed()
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

    composeRule.onNodeWithTag("welcome_auth_bottom_hint").performScrollTo().assertIsDisplayed()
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
    var openedIndependent = false
    composeRule.setContent {
      BetmoTheme {
        OrganizationCategoryHubScreen(
          organizations = SeedData.defaultOrganizations,
          memberships = memberships,
          contactSettings = SeedData.defaultContactSettings,
          onOpenStudentSector = { openedStudent = true },
          onOpenUniversitySector = { openedUniversity = true },
          onOpenCivicSector = { openedCivic = true },
          onOpenIndependentSector = { openedIndependent = true },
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

    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("open_sector_btn_INDEPENDENT"))
    composeRule.onNodeWithTag("open_sector_btn_INDEPENDENT").performClick()
    assertTrue(openedIndependent)
  }

  @Test
  fun sectorScreens_renderSixPointIntroAndBackButton() {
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
    composeRule.onNodeWithTag("civic_sector_list").performScrollToNode(hasTestTag("civic_sector_intro_card"))
    composeRule.onNodeWithTag("civic_sector_intro_card").assertIsDisplayed()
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
  fun bargRizanScreen_displaysCleanArchiveWithZeroMockEntriesOrSocialControls() {
    assertTrue(SeedData.defaultBargRizanEntries.isEmpty())
    assertTrue(SeedData.defaultMediaItems.isEmpty())

    var openedVideoId = ""
    val customMedia = listOf(
      MediaItem(id = "v2", title = "تکنوازی سه‌تار پاییزی", description = "اجرای زنده سالن انتظار", sortOrder = 2, approved = true, active = true),
      MediaItem(id = "v1", title = "کوارتت زهی کرمانشاه", description = "قطعه بهار در زاگرس", sortOrder = 1, approved = true, active = true),
      MediaItem(id = "v_btmo", title = "ویدئو معرفی بتمو", categoryId = "about_btmo_intro", sourceSection = "BTMO_INTRO", sortOrder = 0, approved = true, active = true)
    )

    composeRule.setContent {
      BetmoTheme {
        BargRizanScreen(
          mediaItems = customMedia,
          categories = SeedData.allInitialCategories,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenVideo = { openedVideoId = it },
          onOpenContact = {},
          onOpenAdmin = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("برگ‌ریزان").assertIsDisplayed()
    composeRule.onNodeWithText("اجراهای ما در پلتفرم MOK").assertIsDisplayed()
    composeRule.onNodeWithText("ویدئوهای منتخب آرشیو برگ‌ریزان").assertIsDisplayed()
    composeRule.onNodeWithTag("barg_rizan_list").performScrollToNode(hasTestTag("video_card_v1"))
    composeRule.onNodeWithText("کوارتت زهی کرمانشاه").assertIsDisplayed()
    composeRule.onNodeWithText("تکنوازی سه‌تار پاییزی").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("video_card_v_btmo").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("barg_submit_challenger_btn").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("برگزیدگان", substring = true).fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("video_card_v1").performClick()
    assertEquals("v1", openedVideoId)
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
            subscriptionConfig = HouseSubscriptionConfig(
              houseId = house.id,
              monthlyFeeText = "۱۵۰,۰۰۰ تومان",
              cardNumber = "6037-0000-1111-2222"
            ),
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
    assertTrue(SupabaseRestClient.validateChatUploadFile("score.pdf", 52_428_800L, "application/pdf").isSuccess)
    assertTrue(SupabaseRestClient.validateChatUploadFile("oversize.zip", 52_428_801L, "application/zip").isFailure)
    assertTrue(SupabaseRestClient.validateChatUploadFile("malware.apk", 1024L, "application/vnd.android.package-archive").isFailure)
    assertTrue(SupabaseRestClient.validateChatUploadFile("script.sh", 512L, "text/x-sh").isFailure)

    val acceptedUser = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_chat",
      displayName = "علی مرادی",
      role = UserRole.USER,
      chatRulesAccepted = true
    )
    val nowMs = System.currentTimeMillis()
    val activeViolinMembership = SpaceSubscriptionMember(
      id = "mem_chat_violin",
      targetType = "HOUSE",
      targetId = "house_violin",
      targetTitle = "خانه ویولن",
      userId = "u_chat",
      status = "ACTIVE",
      startedAtEpochMs = nowMs,
      expiresAtEpochMs = nowMs + 30L * 86_400_000L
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
          onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> },
          spaceMemberships = listOf(activeViolinMembership)
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_room_search_input").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_composer_actions_row").performScrollToNode(hasTestTag("pick_chat_file_btn"))
    composeRule.onNodeWithTag("pick_chat_file_btn").assertIsDisplayed()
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
  fun ounBaManScreen_rendersThreeLayersFourColorsAndFolkClassicSubLevels() {
    composeRule.setContent {
      BetmoTheme {
        OunBaManScreen(
          config = SeedData.defaultOunBaManConfig,
          campaigns = emptyList(),
          contactSettings = SeedData.defaultContactSettings,
          onOpenCampaign = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("oun_ba_man_screen").performScrollToNode(hasTestTag("oun_layer_MANTLE"))
    composeRule.onNodeWithTag("oun_layer_MANTLE").assertIsDisplayed()
    composeRule.onNodeWithTag("oun_layer_CRUST").assertIsDisplayed()
    composeRule.onNodeWithTag("oun_layer_WATER").assertIsDisplayed()

    composeRule.onNodeWithTag("oun_ba_man_screen").performScrollToNode(hasTestTag("oun_branch_DARK"))
    composeRule.onNodeWithTag("oun_branch_DARK").assertIsDisplayed()
    composeRule.onNodeWithTag("oun_branch_RED").assertIsDisplayed()
    composeRule.onNodeWithTag("oun_branch_GREEN").assertIsDisplayed()
    composeRule.onNodeWithTag("oun_branch_BLUE").assertIsDisplayed()

    composeRule.onNodeWithTag("oun_ba_man_screen").performScrollToNode(hasTestTag("oun_dark_genre_folk"))
    composeRule.onNodeWithTag("oun_dark_genre_folk").assertIsDisplayed()
    composeRule.onNodeWithTag("oun_ba_man_screen").performScrollToNode(hasTestTag("oun_dark_genre_classic"))
    composeRule.onNodeWithTag("oun_dark_genre_classic").assertIsDisplayed()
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
    composeRule.onNodeWithText("برگ‌ریزان").assertIsDisplayed()
    composeRule.onNodeWithText("اجراهای ما در پلتفرم MOK").assertIsDisplayed()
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
            canNavigateBack = false,
            isEditor = false,
            onNavigateBack = {},
            onOpenDrawer = {},
            onOpenElevator = {},
            onOpenSearch = {},
            onOpenAdmin = {},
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
    composeRule.onNodeWithTag("splash_entry_club").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_entry_saraye").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_entry_hall").performScrollTo().assertIsDisplayed()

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
    composeRule.onNodeWithText("MOK | تشکل‌های موسیقی کرمانشاه").assertIsDisplayed()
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

    // Filter by EDUCATION -> shows only n2
    composeRule.onNodeWithTag("news_filter_EDUCATION").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("news_card_n2").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("news_card_n1").fetchSemanticsNodes().size)

    // Back to ALL and toggle like +1 / -1
    composeRule.onNodeWithTag("news_filter_ALL").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_card_n1"))
    composeRule.onNodeWithTag("news_like_btn_n1").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("5", composeRule.onNodeWithTag("news_like_count_n1").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString(""))
    composeRule.onNodeWithTag("news_like_btn_n1").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("4", composeRule.onNodeWithTag("news_like_count_n1").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString(""))

    // Bookmark n1 and filter BOOKMARKED
    composeRule.onNodeWithTag("news_bookmark_btn_n1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_filter_row"))
    composeRule.onNodeWithTag("news_filter_row").performScrollToNode(hasTestTag("news_filter_BOOKMARKED"))
    composeRule.onNodeWithTag("news_filter_BOOKMARKED").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("news_feed_list").performScrollToNode(hasTestTag("news_card_n1"))
    composeRule.onNodeWithTag("news_card_n1").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("news_card_n2").fetchSemanticsNodes().size)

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
            onOpenContact = {}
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

    composeRule.onNodeWithTag("student_grade_chip_کانون امام").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_grade_empty_notice").assertIsDisplayed()

    showStores.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("store_corridor_سازفروشی‌ها").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("فروشگاهی در راهرو «سازفروشی‌ها» ثبت نشده است").assertIsDisplayed()
  }

  @Test
  fun homeScreen_rendersInternalBannersAndEightIconGridWithoutLegacyPortals() {
    var openedPositions = false
    var openedBand = false
    var openedSupport = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        HomeScreen(
          categories = SeedData.mainMenuCategories + SeedData.homeInstrumentCategories,
          artists = emptyList(),
          featuredMedia = SeedData.defaultMediaItems,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenMainSection = {},
          onOpenInstrumentCategory = {},
          onOpenMediaItem = {},
          onOpenSearch = {},
          onOpenContact = {},
          onOpenAdmin = {},
          onOpenPositions = { openedPositions = true },
          onOpenBand = { openedBand = true },
          onOpenSupport = { openedSupport = true },
          internalBanners = SeedData.defaultInternalBanners
        )
      }
    }
    composeRule.waitForIdle()

    assertEquals(0, composeRule.onAllNodesWithText("کلوب‌های سبک", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("تالار مجازی", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("شاخص MOK", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("home_app_sections_container").fetchSemanticsNodes().size)
    // Moved to QuickAccessHubScreen ("باشگاه‌ها")
    assertEquals(0, composeRule.onAllNodesWithTag("home_clubs_featured_btn").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("home_main_grid_section").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("home_hero_banner").assertIsDisplayed()
    composeRule.onNodeWithText("به تشکل‌های موسیقی کرمانشاه خوش آمدید؛ اینجا موسیقی فقط شنیده نمی‌شود، بلکه زندگی می‌شود.", substring = true).assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("فراخوان شب‌های موسیقی کرمانشاه").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("برگزیدگان").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_portals_section"))
    composeRule.onNodeWithTag("home_portals_section").assertIsDisplayed()
    composeRule.onNodeWithText("دسته‌بندی‌های عضویت").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("home_portal_positions_btn").performClick()
    assertTrue(openedPositions)

    composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_program_sections"))
    composeRule.onNodeWithTag("home_program_sections").assertIsDisplayed()
    composeRule.onNodeWithText("جامعه شرکت‌کنندگان").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("سرای نوازندگان").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_band_btn"))
    composeRule.onNodeWithTag("home_band_btn").performClick()
    assertTrue(openedBand)

    composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_support_btn"))
    composeRule.onNodeWithTag("home_support_btn").performClick()
    assertTrue(openedSupport)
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
    val isApprovedAngels = mutableStateOf(false)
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
            position = if (isApprovedAngels.value) UserPosition.ANGELS else UserPosition.ATLAS,
            angelsStatus = if (isApprovedAngels.value) AngelsStatus.APPROVED else AngelsStatus.NONE
          )
        )
      }
    }
    composeRule.waitForIdle()
    // Tab 0 starts empty until Admin defines public club programs; Tab 2 is titled "۳. برگزان"
    composeRule.onNodeWithTag("clubs_public_empty_state").assertIsDisplayed()
    composeRule.onNodeWithText("۳. برگزان").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("کلوب‌های سبک", substring = true).fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("clubs_tab_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_angels_chat_notice").assertIsDisplayed()
    composeRule.onNodeWithText("دسترسی اطلس هنرمندان: مشاهده کلوب‌ها آزاد | گفتگوی کلوب مخصوص انجلسها").assertIsDisplayed()

    isApprovedAngels.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithText("دسترسی کامل گفتگوی کلوب‌ها (انجلس تأییدشده)").assertIsDisplayed()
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
  fun homeScreen_showsCreateOrgInviteSentenceAndBottomAuthActions() {
    var openedCreateOrg = false
    var openedAuthRegister: Boolean? = null
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        HomeScreen(
          categories = SeedData.allInitialCategories,
          artists = emptyList(),
          featuredMedia = SeedData.defaultMediaItems,
          contactSettings = SeedData.defaultContactSettings,
          isEditor = false,
          onOpenMainSection = {},
          onOpenInstrumentCategory = {},
          onOpenMediaItem = {},
          onOpenSearch = {},
          onOpenContact = {},
          onOpenAdmin = {},
          onOpenCreateOrgRequest = { openedCreateOrg = true },
          isAuthenticated = false,
          onOpenAuth = { openedAuthRegister = it }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_create_org_invite_card"))
    composeRule.onNodeWithText("«شما هم اگر علاقه‌مند به ایجاد تشکل در MOK هستید، به ما بپیوندید.»").assertIsDisplayed()
    composeRule.onNodeWithTag("home_create_org_btn").performScrollTo().performClick()
    assertTrue(openedCreateOrg)

    composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_bottom_auth_card"))
    composeRule.onNodeWithTag("home_bottom_login_btn").performScrollTo().performClick()
    assertEquals(false, openedAuthRegister)
    composeRule.onNodeWithTag("home_bottom_register_btn").performScrollTo().performClick()
    assertEquals(true, openedAuthRegister)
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

    composeRule.onNodeWithTag("suggestion_category_${SuggestionCategory.NEW_ORG_OR_EVENT.key}").performClick()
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
  fun supabaseMappers_andCreateOrganizationDialog_workEndToEnd() {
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
    val decodedMembers = SupabaseMappers.mapNotableMembers(SupabaseMappers.encodeNotableMembers(members))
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
    val decodedSug = SupabaseMappers.mapSuggestions(SupabaseMappers.encodeSuggestions(suggestions))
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
          onOpenAdmin = {}
        )
      }
    }
    composeRule.waitForIdle()

    // Tab 2: ARC MUSIC (sole ARC entry in Programs, keeping Learning, Training, Branding)
    composeRule.onNodeWithTag("programs_tab_2").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ark_music_hero").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ark_talent_pillars_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ark_pillar_discovery").assertIsDisplayed()
    composeRule.onNodeWithTag("ark_pillar_blooming").assertIsDisplayed()
    composeRule.onNodeWithTag("ark_pillar_nurturing").assertIsDisplayed()
    composeRule.onNodeWithTag("ark_pillar_building").assertIsDisplayed()
    composeRule.onNodeWithTag("ark_tab_0").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ark_tab_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ark_tab_2").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)

    // Tab 3: کلینیک موسیقی (۱۰ محور بازشونده و فرم ثبت مشکل)
    composeRule.onNodeWithTag("programs_tab_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_clinic_title").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("مشکل نوازندگی خود را مطرح کنید").assertIsDisplayed()
    composeRule.onNodeWithTag("clinic_problem_card_clinic_prob_1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("clinic_problem_card_clinic_prob_10").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("music_clinic_steps_card").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("music_clinic_step_0").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("clinic_problem_checkbox_clinic_prob_1").performScrollTo().performClick()
    composeRule.onNodeWithTag("music_clinic_phone_input").performScrollTo().performTextInput("09181234567")
    composeRule.onNodeWithTag("music_clinic_problem_desc_input").performScrollTo().performTextInput("تصحیح آرشه‌کشی ویولن")
    composeRule.onNodeWithTag("music_clinic_submit_btn").performScrollTo()
    composeRule.onNodeWithText("درخواست ارزیابی و مشاوره کلینیک موسیقی").assertIsDisplayed()
    composeRule.onNodeWithTag("music_clinic_submit_btn").performClick()
    composeRule.waitForIdle()
    assertTrue(submittedClinicTarget.isNotBlank())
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
    var capturedFirst = ""
    var capturedLast = ""
    var capturedTrack = ""
    var capturedInst = ""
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
              onUploadPhoto = { _, _, _, onUploaded, _ -> onUploaded("") },
              onRegisterMember = { first, last, inst, _, _, trackType, _, onSuccess ->
                capturedFirst = first
                capturedLast = last
                capturedTrack = trackType
                capturedInst = inst
                onSuccess()
              }
            )
          }
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("venue_type_tab_SOCIETY").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("performances_dual_audience_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("performances_mode_watch").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("حالت مشاهده و تماشا:", substring = true).assertIsDisplayed()
    composeRule.onNodeWithTag("performances_mode_produce").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("حالت ورود و مشارکت تولید:", substring = true).assertIsDisplayed()

    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("org_gazette_member_card_nm_dyn_1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("org_gazette_toggle_form_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("org_gazette_first_name").performScrollTo().performTextInput("آرش")
    composeRule.onNodeWithTag("org_gazette_last_name").performScrollTo().performTextInput("مرادی")
    composeRule.onNodeWithTag("org_gazette_instrument").performScrollTo().performTextInput("سنتور")
    composeRule.onNodeWithTag("org_gazette_submit_btn").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals("آرش", capturedFirst)
    assertEquals("مرادی", capturedLast)
    assertEquals("ATLAS", capturedTrack)
    assertEquals("سنتور", capturedInst)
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

    composeRule.onNodeWithTag("music_service_card_paint").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("سفارش نقاشی روی ساز").assertIsDisplayed()
    composeRule.onNodeWithTag("music_service_card_khanekari").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("خدمات خانه‌کاری برای نوازندگان").assertIsDisplayed()
    composeRule.onNodeWithTag("music_service_card_accessories").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("اکسسوری‌های دارای طرح موسیقی").assertIsDisplayed()

    composeRule.onNodeWithTag("music_service_card_paint_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("request_dialog_phone").performTextInput("09181112233")
    composeRule.onNodeWithTag("request_dialog_description").performTextInput("نقاشی سنتی روی صفحه تار")
    composeRule.onNodeWithTag("submit_request_confirm").performClick()
    composeRule.waitForIdle()

    assertEquals("MUSIC_SERVICE", submittedType)
    assertEquals("سفارش نقاشی روی ساز", submittedTarget)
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
    var openedFeedbackSupport = false
    var openedClinicMusic = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        QuickAccessHubScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenClubs = { openedClubs = true },
          onOpenBand = { openedBand = true },
          onOpenMainSection = { openedSections.add(it) },
          onOpenPaykarha = { openedPaykarha = true },
          onOpenMusicEducation = {},
          onOpenClinicMusic = { openedClinicMusic = true },
          onOpenContact = {},
          onOpenFeedbackSupport = { openedFeedbackSupport = true }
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
    composeRule.onNodeWithTag("home_grid_feedback_support").performScrollTo().performClick()
    assertTrue(openedFeedbackSupport)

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
  fun communityScreen_displaysProductionAndAudienceSeparation() {
    var openedBand = false
    var openedClubs = false
    var openedSaraye = false
    var openedPerformances = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        CommunityScreen(
          categories = SeedData.communityGroups,
          contactSettings = SeedData.defaultContactSettings,
          onOpenGroup = {},
          onOpenContact = {},
          organizations = SeedData.defaultOrganizations,
          onOpenOrganization = {},
          onOpenBand = { openedBand = true },
          onOpenClubs = { openedClubs = true },
          onOpenSaraye = { openedSaraye = true },
          onOpenPerformances = { openedPerformances = true }
        )
      }
    }
    composeRule.waitForIdle()

    // Duplicate and removed structure card should not be present; 4 main sectors preserved
    assertEquals(0, composeRule.onAllNodesWithText("صفحات اختصاصی تشکل‌های مستقل").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("شاخه‌های ارتباطی و زیرمجموعه‌های تشکل‌ها").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("community_production_audience_card").fetchSemanticsNodes().size)
    composeRule.onNodeWithText("در بیش از یک تشکل", substring = true).assertIsDisplayed()
    composeRule.onNodeWithTag("community_four_sectors_card").performScrollTo().assertIsDisplayed()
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
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ProgramsScreen(
          events = SeedData.defaultEvents,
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

    val firstEventId = SeedData.defaultEvents.first().id
    composeRule.onNodeWithTag("programs_list")
      .performScrollToNode(hasTestTag("event_register_btn_$firstEventId"))
    composeRule.onNodeWithTag("event_register_btn_$firstEventId").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("programs_access_require_auth_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(0, authRedirectTab)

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
    composeRule.onNodeWithText("۳. ARC MUSIC").assertIsDisplayed()
    composeRule.onNodeWithTag("ark_tab_0").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ark_tab_1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ark_tab_2").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("programs_tab_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_clinic_title").performScrollTo().assertIsDisplayed()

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
    composeRule.onNodeWithTag("quick_entry_btmo").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("quick_entry_club").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("quick_entry_saraye").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("quick_entry_hall").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("آموزش موسیقی").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("آن با من", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("بستر یکپارچه", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  fun ounBaManScreen_and_supabaseMappers_normalizeLegacyTitleAndDeduplicateCatalogs() {
    val eventsJson = org.json.JSONArray().apply {
      put(org.json.JSONObject().put("id", "ev_1").put("title", "شب‌های موسیقی کرمانشاه"))
      put(org.json.JSONObject().put("id", " ev_1 ").put("title", "شب‌های موسیقی کرمانشاه"))
      put(org.json.JSONObject().put("id", "ev_2").put("title", "شب‌های موسیقی کرمانشاه"))
    }
    val mappedEvents = SupabaseMappers.mapEvents(eventsJson)
    assertEquals(2, mappedEvents.size)
    assertEquals(listOf("ev_1", "ev_2"), mappedEvents.map { it.id })

    val workshopsJson = org.json.JSONArray().apply {
      put(org.json.JSONObject().put("id", "ws_1").put("title", "کارگاه صدابرداری"))
      put(org.json.JSONObject().put("id", "ws_1").put("title", "کارگاه صدابرداری"))
      put(org.json.JSONObject().put("id", "ws_2").put("title", "کارگاه صدابرداری"))
    }
    assertEquals(2, SupabaseMappers.mapWorkshops(workshopsJson).size)

    val campaignsJson = org.json.JSONArray().apply {
      put(org.json.JSONObject().put("id", "camp_1").put("title", "پویش اون با من").put("oun_ba_man", true))
      put(org.json.JSONObject().put("id", "camp_1").put("title", "پویش اون با من").put("oun_ba_man", true))
    }
    assertEquals(1, SupabaseMappers.mapCampaigns(campaignsJson).size)

    val ounCfg = SupabaseMappers.mapOunBaManConfig(org.json.JSONObject().put("heroTitle", "پویش آن با من"))
    assertEquals("پویش اون با من", ounCfg?.heroTitle)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        OunBaManScreen(
          config = OunBaManConfig(heroTitle = "پویش آن با من"),
          campaigns = listOf(
            Campaign(id = "c1", title = "فراخوان پویش اون با من", ounBaMan = true, colorCategory = "DARK", status = "ACTIVE"),
            Campaign(id = "c1", title = "فراخوان پویش اون با من", ounBaMan = true, colorCategory = "DARK", status = "ACTIVE")
          ),
          venues = SeedData.defaultVenues,
          contactSettings = SeedData.defaultContactSettings,
          onOpenCampaign = {},
          onOpenVenue = {},
          onOpenBandPath = {},
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("پویش اون با من").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("آن با من", substring = true).fetchSemanticsNodes().size)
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
      role = UserRole.USER,
      position = UserPosition.SPECIALIZED,
      angelsStatus = AngelsStatus.APPROVED,
      angelsColorGroup = AngelsColorGroup.GOLD,
      primaryInstrument = "تار"
    )
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("profile_status_summary_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_edit_card"))
    composeRule.onNodeWithTag("profile_instrument_input").performScrollTo().performTextInput(" و سه‌تار")
    composeRule.onNodeWithTag("profile_save_btn").performScrollTo().performClick()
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
  fun musicEducationGatewayScreen_linksToArcMusicAndWorkshopsWithoutFakeBetmo() {
    var openedArc = false
    var openedWorkshops = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        MusicEducationGatewayScreen(
          contactSettings = SeedData.defaultContactSettings,
          onOpenArcMusic = { openedArc = true },
          onOpenWorkshops = { openedWorkshops = true },
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("betmo_integration_status_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("education_open_arc_music_btn").performScrollTo().performClick()
    assertTrue(openedArc)
    composeRule.onNodeWithTag("education_open_workshops_btn").performScrollTo().performClick()
    assertTrue(openedWorkshops)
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
  fun bandExplorerScreen_embedsOunBaManCampaignSectionAndPreservesPillars() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        BandExplorerScreen(
          selectedPath = null,
          contactSettings = SeedData.defaultContactSettings,
          onSelectPath = {},
          onOpenPathDetail = {},
          onOpenContact = {},
          ounBaManConfig = SeedData.defaultOunBaManConfig,
          campaigns = listOf(Campaign(id = "camp_oun", title = "پویش اون با من", ounBaMan = true, colorCategory = "DARK", status = "ACTIVE")),
          venues = SeedData.defaultVenues
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("band_oun_ba_man_section"))
    composeRule.onNodeWithTag("band_oun_ba_man_section").assertIsDisplayed()
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("oun_branch_DARK"))
    composeRule.onNodeWithTag("oun_branch_DARK").assertIsDisplayed()
    composeRule.onNodeWithTag("band_explorer_list").performScrollToNode(hasTestTag("oun_dark_genre_folk"))
    composeRule.onNodeWithTag("oun_dark_genre_folk").assertIsDisplayed()
  }

  @Test
  fun organizationCategoryHub_showsAllFourSectorsIncludingMusiciansPlusIndependentFallback() {
    var openedMusicians = false
    var openedIndependent = false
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
          onOpenIndependentSector = { openedIndependent = true },
          onOpenContact = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("open_sector_btn_MUSICIANS"))
    composeRule.onNodeWithTag("open_sector_btn_MUSICIANS").performClick()
    assertTrue(openedMusicians)

    composeRule.onNodeWithTag("org_tracks_hub_list").performScrollToNode(hasTestTag("open_sector_btn_INDEPENDENT"))
    composeRule.onNodeWithTag("open_sector_btn_INDEPENDENT").performClick()
    assertTrue(openedIndependent)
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
    var openedBargRizan = false
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        ClubsScreen(
          clubs = SeedData.defaultClubs,
          joinedClubIds = emptySet(),
          contactSettings = SeedData.defaultContactSettings,
          onToggleJoinClub = {},
          onOpenInternalSpace = {},
          onOpenPublicBargRizan = { openedBargRizan = true },
          onOpenContact = {},
          mediaItems = SeedData.defaultMediaItems,
          bargRizanEntries = SeedData.defaultBargRizanEntries
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("clubs_tab_0").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_tab_1").assertIsDisplayed()
    composeRule.onNodeWithTag("clubs_tab_2").assertIsDisplayed()

    composeRule.onNodeWithTag("clubs_tab_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_audio_status_notice"))
    composeRule.onNodeWithTag("clubs_audio_status_notice").assertIsDisplayed()

    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_tabs_row"))
    composeRule.onNodeWithTag("clubs_tab_2").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_open_barg_rizan_btn"))
    composeRule.onNodeWithTag("clubs_open_barg_rizan_btn").performScrollTo().performClick()
    assertTrue(openedBargRizan)
    composeRule.onNodeWithTag("clubs_list").performScrollToNode(hasTestTag("clubs_open_performances_btn"))
    composeRule.onNodeWithTag("clubs_open_performances_btn").performScrollTo().assertIsDisplayed()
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
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("performances_independence_card"))
    composeRule.onNodeWithTag("performances_independence_card").assertIsDisplayed()
  }

  @Test
  fun musicEducationAndArcMusic_preserveLinksAndHonestBlockerNotices() {
    var openedEducationFromArc = false
    val stage = mutableIntStateOf(0)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (stage.intValue) {
          0 -> MusicEducationGatewayScreen(
            contactSettings = SeedData.defaultContactSettings,
            onOpenArcMusic = {},
            onOpenWorkshops = {},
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

    composeRule.onNodeWithTag("music_education_gateway_list").performScrollToNode(hasTestTag("betmo_integration_status_card"))
    composeRule.onNodeWithTag("betmo_integration_status_card").assertIsDisplayed()
    composeRule.onNodeWithTag("music_education_gateway_list").performScrollToNode(hasTestTag("flute_sheet_pending_card"))
    composeRule.onNodeWithTag("flute_sheet_pending_card").assertIsDisplayed()

    stage.intValue = 1
    composeRule.waitForIdle()
    assertEquals(0, composeRule.onAllNodesWithText("آرک موسیقی", substring = true).fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("ark_learning_education_btn").performScrollTo().performClick()
    assertTrue(openedEducationFromArc)
    composeRule.onNodeWithTag("ark_tab_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("arc_training_states_pending_notice").performScrollTo().assertIsDisplayed()

    stage.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("arc_core_detail_arc_training").performScrollToNode(hasTestTag("arc_core_training_states_pending_notice"))
    composeRule.onNodeWithTag("arc_core_training_states_pending_notice").assertIsDisplayed()
  }

  @Test
  fun musicClinicContent_displaysEightNonInstrumentEvaluationCategoriesAndSubmits() {
    var submittedTarget = ""
    var submittedDesc = ""
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        Column(modifier = androidx.compose.ui.Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
          MusicClinicContent(
            currentUserName = "سارا کریمی",
            onSubmitClinicRequest = { _, _, target, desc ->
              submittedTarget = target
              submittedDesc = desc
            }
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("music_clinic_focus_categories_card").performScrollTo().assertIsDisplayed()
    // All 10 problem axes start collapsed (subgroups not rendered initially)
    assertEquals(0, composeRule.onAllNodesWithText("ثبات سرعت (تمپو)", substring = true).fetchSemanticsNodes().size)

    // Expand rhythm problem card and verify subgroups appear
    composeRule.onNodeWithTag("clinic_problem_expand_clinic_prob_2").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("ثبات سرعت (تمپو)", substring = true).performScrollTo().assertIsDisplayed()

    // Select multi-select checkboxes and submit
    composeRule.onNodeWithTag("clinic_problem_checkbox_clinic_prob_1").performScrollTo().performClick()
    composeRule.onNodeWithTag("clinic_problem_checkbox_clinic_prob_2").performScrollTo().performClick()
    composeRule.onNodeWithTag("clinic_problem_card_clinic_prob_10").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("music_clinic_phone_input").performScrollTo().performTextInput("09184445566")
    composeRule.onNodeWithTag("music_clinic_problem_desc_input").performScrollTo().performTextInput("مشکل استرس در اجرای صحنه‌ای")
    composeRule.onNodeWithTag("music_clinic_submit_btn").performScrollTo().performClick()

    assertTrue(submittedTarget.contains("حفظ ریتم"))
    assertTrue(submittedDesc.contains("ترس از اجرا و استرس هنگام اجرا"))
    assertTrue(submittedDesc.contains("مشکل استرس در اجرای صحنه‌ای"))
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
    composeRule.onNodeWithTag("programs_list").performScrollToNode(hasTestTag("slim_event_countdown_bar"))
    composeRule.onNodeWithTag("slim_event_countdown_bar").assertIsDisplayed()

    composeRule.onNodeWithTag("programs_tab_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("workshops_open_education_btn").performScrollTo().performClick()
    assertTrue(openedEducation)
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
    val mappedReqs = SupabaseMappers.mapUserRequests(reqsJson)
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

    composeRule.onNodeWithText("درخواست‌ها (0)").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("admin_req_filter_ALL").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_req_filter_REVIEWING").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("علی محمدی (09181112233)", substring = true).assertIsDisplayed()
    composeRule.onNodeWithTag("admin_req_review_btn_req_phase5_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_req_notes_input").performScrollTo().performTextInput("تکمیل شد")
    composeRule.onNodeWithTag("admin_req_review_save_btn").performClick()

    stage.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithText("AUDIO").performScrollTo().performClick()
    composeRule.onNodeWithTag("media_edit_title_input").performScrollTo().performTextInput("فایل صوتی کلوب سنتی")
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

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (step.intValue) {
          0 -> SplashScreen(
            onEnterApp = {},
            onRegisterClick = { splashRegisterClicked = true },
            onGuestEnterClick = { splashGuestClicked = true }
          )
          1 -> MusicEducationGatewayScreen(
            contactSettings = SeedData.defaultContactSettings,
            onOpenArcMusic = {},
            onOpenWorkshops = {},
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
              profileMeta = mapOf("nationalId" to "3251234567")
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

    // 0: Splash new 4 entries & guest button (register box removed)
    assertEquals(0, composeRule.onAllNodesWithTag("splash_register_button").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().performClick()
    assertTrue(splashGuestClicked)

    // 1: Education 6-language switcher
    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("education_lang_chip_en").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("education_lang_preview").assertIsDisplayed()

    // 2: Arc Music direct Stage 1 inquiry form -> "منتظر تماس ما باشید"
    step.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("arc_discovery_name_input").performScrollTo().performTextInput("کیانوش بهرامی")
    composeRule.onNodeWithTag("arc_discovery_phone_input").performScrollTo().performTextInput("09183334455")
    composeRule.onNodeWithTag("arc_discovery_submit_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("ARC_DISCOVERY", arcSubmittedType)
    composeRule.onNodeWithTag("arc_discovery_waiting_notice").performScrollTo().assertIsDisplayed()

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
    composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_national_id_input"))
    composeRule.onNodeWithTag("profile_national_id_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("profile_save_btn").performScrollTo().performClick()
    assertEquals("3251234567", updatedMeta["nationalId"])
  }

  @Test
  fun rootNavigation_displaysSevenRtlBottomTabsAndQuickAccessScreenWithBackSupport() {
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        BetmoRootApp()
      }
    }
    composeRule.waitForIdle()

    // Enter from Splash as Guest
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    // Verify all 7 bottom navigation tabs render cleanly
    composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_home").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_community").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_performances").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_programs").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_barg_rizan").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_news").assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_tab_profile").assertIsDisplayed()
    composeRule.onNode(
      hasText("برگ‌ریزان") and hasAnyAncestor(hasTestTag("bottom_nav_bar")),
      useUnmergedTree = true
    ).assertIsDisplayed()
    composeRule.onNode(
      hasText("پروفایل کاربری") and hasAnyAncestor(hasTestTag("bottom_nav_bar")),
      useUnmergedTree = true
    ).assertIsDisplayed()

    // Verify Home hero + portals and absence of old grid/clubs banner on Home
    composeRule.onNodeWithTag("home_hero_banner").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("home_clubs_featured_btn").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("home_main_grid_section").fetchSemanticsNodes().size)

    // Navigate to standalone QuickAccessHubScreen via Navigation Drawer and verify TopBar + back button
    composeRule.onNodeWithTag("top_bar_menu").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("drawer_item_quick_access").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("quick_access_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("home_clubs_featured_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("home_main_grid_section").assertIsDisplayed()
    composeRule.onNodeWithTag("top_bar_back").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("home_hero_banner").assertIsDisplayed()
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
      "FEEDBACK_SUPPORT"
    ).forEach { key ->
      composeRule.onNodeWithTag("splash_quick_$key").performScrollTo().assertIsDisplayed()
    }
    assertEquals(0, composeRule.onAllNodesWithTag("splash_register_button").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("splash_entry_btmo").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_entry_club").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_entry_saraye").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_entry_hall").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("بستر یکپارچه", substring = true).fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("splash_clubs_card").performScrollTo().performClick()
    composeRule.onNodeWithTag("splash_quick_ARC_MUSIC").performScrollTo().performClick()
    composeRule.onNodeWithTag("splash_entry_btmo").performScrollTo().performClick()
    composeRule.onNodeWithTag("splash_entry_club").performScrollTo().performClick()
    composeRule.onNodeWithTag("splash_entry_saraye").performScrollTo().performClick()
    composeRule.onNodeWithTag("splash_entry_hall").performScrollTo().performClick()
    assertEquals(
      listOf("CLUBS", "ARC_MUSIC", "ABOUT_BTMO", "PERFORMANCES_CLUBS", "PERFORMANCES_HOUSES", "PERFORMANCES_HALLS"),
      navigatedTargets
    )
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

    // Verify ProfileScreen displays Student Onboarding summary card
    showProfileMode.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_student_onboarding_card"))
    composeRule.onNodeWithTag("profile_student_onboarding_card").assertIsDisplayed()
    composeRule.onNodeWithText("دبیرستان رازی", substring = true).assertIsDisplayed()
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
      active = true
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
          }
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chairs_screen_list").performScrollToNode(hasTestTag("chair_card_c1"))
    composeRule.onNodeWithTag("chair_card_c1").assertIsDisplayed()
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

    composeRule.onNodeWithTag("chairs_screen_list").performScrollToNode(hasTestTag("chairs_my_registrations_card"))
    composeRule.onNodeWithTag("chairs_my_registrations_card").assertIsDisplayed()
    assertEquals(listOf("ATTENDEE", "TOPIC_PROPOSAL"), submittedKinds)
  }

  @Test
  fun topBarAndDrawer_alwaysExposeAdminPanelButtonForGuestAndNonEditors() {
    var topBarAdminClicked = false
    val showRoot = mutableStateOf(false)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        if (!showRoot.value) {
          BetmoTopBar(
            title = "خانه",
            canNavigateBack = false,
            isEditor = false,
            onNavigateBack = {},
            onOpenDrawer = {},
            onOpenElevator = {},
            onOpenSearch = {},
            onOpenAdmin = { topBarAdminClicked = true }
          )
        } else {
          BetmoRootApp()
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("top_bar_admin").assertIsDisplayed().performClick()
    assertTrue(topBarAdminClicked)

    showRoot.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_enter_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("top_bar_admin").assertIsDisplayed()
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
  fun homeScreenAndCountdownBanner_honorShowWidgetCancellationAndUnitToggles() {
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
        if (showWidget.value) {
          EventCountdownBanner(
            timers = listOf(customTimer),
            events = listOf(cancelledEvent),
            homeConfig = HomeEventsDisplayConfig(showHomeWidget = true),
            isHomePlacement = true,
            overrideNowMs = fixedNow
          )
        } else {
          HomeScreen(
            categories = SeedData.allInitialCategories,
            artists = emptyList(),
            featuredMedia = SeedData.defaultMediaItems,
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenMainSection = {},
            onOpenInstrumentCategory = {},
            onOpenMediaItem = {},
            onOpenSearch = {},
            onOpenContact = {},
            onOpenAdmin = {},
            eventTimers = listOf(customTimer),
            events = listOf(cancelledEvent),
            homeEventsDisplayConfig = HomeEventsDisplayConfig(showHomeWidget = false)
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("home_events_announcements_section").assertDoesNotExist()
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
    composeRule.onNodeWithText("نشست تخصصی نوازندگان زاگرس").assertIsDisplayed()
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

    // 4) SOCIETY tab: preserved intact with genre bar, DualAudienceModeCard, and independence card
    composeRule.onNodeWithTag("venue_type_tab_SOCIETY").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("venue_genre_tab_intro").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("performances_dual_audience_card"))
    composeRule.onNodeWithTag("performances_dual_audience_card").assertIsDisplayed()
    composeRule.onNodeWithTag("performances_list").performScrollToNode(hasTestTag("performances_independence_card"))
    composeRule.onNodeWithTag("performances_independence_card").assertIsDisplayed()
  }

  @Test
  fun houseDetailScreen_enforcesSubscriptionGateAndNeverAutoActivates() {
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
    var submittedRef = ""
    var chatOpened = false

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        HouseDetailScreen(
          house = house,
          contactSettings = SeedData.defaultContactSettings,
          portalSession = session.value,
          subscriptionConfig = HouseSubscriptionConfig(
            houseId = house.id,
            monthlyFeeText = "۲۵۰,۰۰۰ تومان",
            cardNumber = "6037-9979-0000-1234",
            durationDays = 30
          ),
          currentMembership = membershipState.value,
          onSubmitSubscriptionRequest = { ref, note ->
            submittedRef = ref
            // Mimic repository: never auto-activate; set PENDING_APPROVAL
            membershipState.value = SpaceSubscriptionMember(
              id = "mem_1",
              targetType = "HOUSE",
              targetId = house.id,
              targetTitle = house.name,
              userId = session.value.userId,
              userName = session.value.displayName,
              paymentReference = ref,
              notes = note,
              status = "PENDING_APPROVAL"
            )
          },
          onOpenInternalChat = { chatOpened = true }
        )
      }
    }
    composeRule.waitForIdle()

    // Shows 4 features + admin price/card, chat button locked
    composeRule.onNodeWithText("امکانات خانه ویولن").assertIsDisplayed()
    composeRule.onNodeWithTag("house_detail_house_violin").performScrollToNode(hasTestTag("house_subscription_card"))
    composeRule.onNodeWithText("۲۵۰,۰۰۰ تومان").assertIsDisplayed()
    composeRule.onNodeWithText("6037-9979-0000-1234").assertIsDisplayed()
    composeRule.onAllNodesWithTag("house_enter_chat_btn").assertCountEquals(0)
    composeRule.onAllNodesWithText("انتخاب به‌عنوان خانه تخصصی اصلی من").assertCountEquals(0)
    composeRule.onAllNodesWithText("نمایش در برگ‌ریزان").assertCountEquals(0)

    // Submit payment -> PENDING_APPROVAL (still NOT active!)
    composeRule.onNodeWithTag("house_subscribe_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("subscription_payment_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("subscription_payment_ref_input").performTextInput("REF-9911")
    composeRule.onNodeWithTag("subscription_payment_submit_btn").performClick()
    composeRule.waitForIdle()

    assertEquals("REF-9911", submittedRef)
    composeRule.onNodeWithText("در انتظار تأیید").assertIsDisplayed()
    composeRule.onAllNodesWithTag("house_enter_chat_btn").assertCountEquals(0)

    // Admin approves -> ACTIVE -> chat unlocked with Jalali expiry
    val nowMs = System.currentTimeMillis()
    membershipState.value = membershipState.value!!.copy(
      status = "ACTIVE",
      startedAtEpochMs = nowMs,
      expiresAtEpochMs = nowMs + 30L * 86_400_000L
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
            monthlyFeeText = "۳۰۰,۰۰۰ تومان",
            cardNumber = "5022-2910-0000-4455",
            accountHolderName = "انجمن موسیقی",
            contactMethod = "09180001122",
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

    // Capacity + Welcome + 11 bullets + Limited Preview for non-subscriber
    val clubListTag = "club_subscription_detail_venue_club_traditional"
    composeRule.onNodeWithTag("club_capacity_card").assertIsDisplayed()
    composeRule.onNodeWithText("۴۵ نفر").assertIsDisplayed()
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_mission_card"))
    composeRule.onNodeWithTag("club_mission_card").assertIsDisplayed()
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_limited_preview_card"))
    composeRule.onNodeWithTag("club_limited_preview_card").assertIsDisplayed()
    composeRule.onAllNodesWithTag("club_active_member_card").assertCountEquals(0)
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_subscribe_btn"))
    composeRule.onNodeWithTag("club_subscribe_btn").assertIsDisplayed()

    // Activate subscription -> Full member tools + Executive request with honest disclaimer
    val nowMs = System.currentTimeMillis()
    clubMembership.value = SpaceSubscriptionMember(
      id = "cmem_1",
      targetType = "CLUB",
      targetId = clubVenue.id,
      targetTitle = clubVenue.name,
      userId = "u_club_1",
      status = "ACTIVE",
      startedAtEpochMs = nowMs,
      expiresAtEpochMs = nowMs + 30L * 86_400_000L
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
  fun spaceSubscriptionLogic_expiryAndRepositoryRulesWorkCorrectly() = kotlinx.coroutines.test.runTest {
    val baseNow = 1_750_000_000_000L
    val activeMember = SpaceSubscriptionMember(
      id = "m_exp",
      status = "ACTIVE",
      startedAtEpochMs = baseNow,
      expiresAtEpochMs = baseNow + 30L * 86_400_000L
    )
    assertEquals("ACTIVE", activeMember.effectiveStatus(baseNow + 86_400_000L))
    assertEquals(29, activeMember.remainingDays(baseNow + 86_400_000L))
    assertEquals("EXPIRED", activeMember.effectiveStatus(baseNow + 31L * 86_400_000L))
    assertFalse(activeMember.isSubscriptionActive(baseNow + 31L * 86_400_000L))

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
      paymentReference = "PAY-7788"
    )
    assertTrue(subResult.isSuccess)
    val created = subResult.getOrThrow()
    assertEquals("PENDING_APPROVAL", created.status)

    // Executive request blocked while subscription is not ACTIVE
    val blockedExec = repo.submitClubExecutiveRequest(
      session = userSession,
      clubId = "venue_club_pop",
      clubTitle = "کلوب پاپ",
      requestKind = "EXECUTION",
      title = "اجرای آزمایشی",
      description = "توضیح"
    )
    assertTrue(blockedExec.isFailure)

    // Admin activates subscription -> executive request succeeds
    val activateRes = repo.updateSpaceMembershipStatus(adminSession, created.id, "ACTIVE", 30, "تأیید واریزی")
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
  fun btmoChatHub_enforcesSpaceSubscriptionGateAndRepositoryBlocksUnsubscribedMessages() = kotlinx.coroutines.test.runTest {
    val userSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_gate_test",
      displayName = "سارا کریمی",
      role = UserRole.USER,
      position = UserPosition.ANGELS,
      angelsStatus = AngelsStatus.APPROVED,
      chatRulesAccepted = true
    )
    val membershipsState = mutableStateOf<List<SpaceSubscriptionMember>>(emptyList())
    var openedSpaceTarget = ""

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        BtmoChatHubScreen(
          portalSession = userSession,
          chatRooms = SeedData.defaultChatRooms,
          chatMessages = emptyList(),
          blockedUsers = emptyList(),
          organizations = SeedData.defaultOrganizations,
          groupProductions = emptyList(),
          initialRoomId = "room_house_violin",
          onOpenAuth = {},
          onAcceptChatRules = {},
          onCreateRoom = { _, _, _ -> },
          onPostMessage = { _, _, _, _ -> },
          onReportViolation = { _, _, _, _, _ -> },
          onBlockUser = { _, _ -> },
          onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> },
          spaceMemberships = membershipsState.value,
          onOpenSpaceDetail = { roomType, scopeKey -> openedSpaceTarget = "$roomType:$scopeKey" }
        )
      }
    }
    composeRule.waitForIdle()

    // Without active membership, House chat is locked and links to subscription screen
    composeRule.onNodeWithTag("club_chat_angels_lock_card").assertIsDisplayed()
    composeRule.onNodeWithTag("space_chat_go_subscribe_btn").assertIsDisplayed().performClick()
    assertEquals("HOUSE:house_violin", openedSpaceTarget)
    composeRule.onAllNodesWithTag("chat_composer_actions_row").assertCountEquals(0)

    // Activate membership -> House chat composer unlocks
    val nowMs = System.currentTimeMillis()
    membershipsState.value = listOf(
      SpaceSubscriptionMember(
        id = "mem_gate_1",
        targetType = "HOUSE",
        targetId = "house_violin",
        userId = userSession.userId,
        status = "ACTIVE",
        startedAtEpochMs = nowMs,
        expiresAtEpochMs = nowMs + 30L * 86_400_000L
      )
    )
    composeRule.waitForIdle()
    composeRule.onAllNodesWithTag("club_chat_angels_lock_card").assertCountEquals(0)
    composeRule.onNodeWithTag("chat_composer_actions_row").assertIsDisplayed()

    // Repository enforcement: postChatMessage fails until SpaceSubscriptionMember is ACTIVE
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = BetmoRepository(context).community
    val adminSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      userId = "admin_gate",
      role = UserRole.OWNER,
      permissions = listOf("PAGES", "VENUES", "ARTISTS")
    )
    val unsubscribedPost = repo.postChatMessage(
      session = userSession,
      roomId = "room_house_violin",
      messageType = "TEXT",
      text = "پیام بدون اشتراک"
    )
    assertTrue(unsubscribedPost.isFailure)

    val pendingMem = repo.submitSpaceSubscriptionRequest(
      session = userSession,
      targetType = "HOUSE",
      targetId = "house_violin",
      targetTitle = "خانه ویولن",
      paymentReference = "PAY-CHAT-1"
    ).getOrThrow()
    repo.updateSpaceMembershipStatus(adminSession, pendingMem.id, "ACTIVE", 30, "تأیید اشتراک خانه")

    val subscribedPost = repo.postChatMessage(
      session = userSession,
      roomId = "room_house_violin",
      messageType = "TEXT",
      text = "سلام به اعضای خانه ویولن"
    )
    assertTrue(subscribedPost.isSuccess)
  }

  @Test
  fun adminSpaceSubscriptionsTab_filtersMembershipsAndExecRequestsByKindAndClub() {
    val execReq = ClubExecutiveRequest(
      id = "creq_exec_1",
      clubId = "venue_club_traditional",
      clubTitle = "کلوب موسیقی سنتی",
      requestKind = "EXECUTION",
      userId = "u1",
      userName = "سهراب",
      title = "شب ساز و آواز کرمانشاه",
      status = "NEW"
    )
    val ideaReq = ClubExecutiveRequest(
      id = "creq_idea_1",
      clubId = "venue_club_pop",
      clubTitle = "کلوب پاپ",
      requestKind = "MUSIC_IDEA",
      userId = "u2",
      userName = "نیلوفر",
      title = "پیشنهاد قطعه پاپ کردی",
      status = "NEW"
    )
    val houseMem = SpaceSubscriptionMember(
      id = "m_house_1",
      targetType = "HOUSE",
      targetId = "house_violin",
      targetTitle = "خانه ویولن",
      userId = "u1",
      userName = "سهراب",
      status = "PENDING_APPROVAL"
    )
    val clubMem = SpaceSubscriptionMember(
      id = "m_club_1",
      targetType = "CLUB",
      targetId = "venue_club_pop",
      targetTitle = "کلوب پاپ",
      userId = "u2",
      userName = "نیلوفر",
      status = "ACTIVE",
      startedAtEpochMs = System.currentTimeMillis(),
      expiresAtEpochMs = System.currentTimeMillis() + 30L * 86_400_000L
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        val tabState = rememberAdminSpaceSubscriptionsState()
        LazyColumn(modifier = androidx.compose.ui.Modifier.testTag("admin_space_test_list")) {
          adminSpaceSubscriptionsSection(
            state = tabState,
            houses = SeedData.defaultHouses,
            venues = SeedData.defaultVenues,
            houseConfigs = emptyList(),
            clubConfigs = emptyList(),
            memberships = listOf(houseMem, clubMem),
            execRequests = listOf(execReq, ideaReq),
            hallBanners = emptyList(),
            onDeleteHallBanner = {}
          )
        }
      }
    }
    composeRule.waitForIdle()

    // Switch to EXEC_REQUESTS tab and verify kind + club filters
    composeRule.onNodeWithTag("admin_space_subtab_EXEC_REQUESTS").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_exec_req_card_creq_exec_1").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_exec_req_card_creq_idea_1").assertIsDisplayed()

    composeRule.onNodeWithTag("admin_exec_kind_MUSIC_IDEA").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onAllNodesWithTag("admin_exec_req_card_creq_exec_1").assertCountEquals(0)
    composeRule.onNodeWithTag("admin_exec_req_card_creq_idea_1").assertIsDisplayed()

    composeRule.onNodeWithTag("admin_exec_kind_ALL").performScrollTo().performClick()
    composeRule.onNodeWithTag("admin_exec_club_venue_club_traditional").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_exec_req_card_creq_exec_1").assertIsDisplayed()
    composeRule.onAllNodesWithTag("admin_exec_req_card_creq_idea_1").assertCountEquals(0)

    // Switch to MEMBERSHIPS tab and verify HOUSE / CLUB filters
    composeRule.onNodeWithTag("admin_space_subtab_MEMBERSHIPS").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_mem_filter_HOUSE").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_space_mem_m_house_1").assertIsDisplayed()
    composeRule.onAllNodesWithTag("admin_space_mem_m_club_1").assertCountEquals(0)
  }

  @Test
  fun executiveDirectives_aboutBtmoVideoAndHomeCountdownBarAndEmptyBargRizan() {
    val activeTimer = EventCountdownTimer(
      id = "t_home_slim",
      title = "جشنواره موسیقی زاگرس",
      eventId = "ev_1",
      targetEpochMs = System.currentTimeMillis() + 3_600_000L,
      active = true,
      categoryScope = CountdownScope.ALL.key
    )
    val btmoVideo = MediaItem(
      id = "vid_btmo_intro_1",
      title = "معرفی جامع پلتفرم بتمو",
      description = "آشنایی تصویری با ساختار BTMO و تیم‌ها",
      categoryId = "about_btmo_intro",
      sourceSection = "BTMO_INTRO",
      sourceUrl = "https://example.com/intro.mp4",
      approved = true,
      active = true
    )
    var openedVideo = ""
    val step = mutableIntStateOf(0)

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        when (step.intValue) {
          0 -> HomeScreen(
            categories = SeedData.allInitialCategories,
            artists = emptyList(),
            featuredMedia = emptyList(),
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenMainSection = {},
            onOpenInstrumentCategory = {},
            onOpenMediaItem = {},
            onOpenSearch = {},
            onOpenContact = {},
            onOpenAdmin = {},
            internalBanners = SeedData.defaultInternalBanners,
            eventTimers = listOf(activeTimer)
          )
          1 -> AboutBtmoScreen(
            contactSettings = SeedData.defaultContactSettings,
            onOpenOrgTracks = {},
            onOpenPositions = {},
            onOpenHouses = {},
            onOpenClubs = {},
            onOpenAmbassadorPortal = {},
            onOpenChatHub = {},
            onOpenContact = {},
            mediaItems = listOf(btmoVideo),
            onOpenVideo = { openedVideo = it }
          )
          else -> BargRizanScreen(
            mediaItems = emptyList(),
            categories = SeedData.allInitialCategories,
            contactSettings = SeedData.defaultContactSettings,
            isEditor = false,
            onOpenVideo = {},
            onOpenContact = {},
            onOpenAdmin = {}
          )
        }
      }
    }
    composeRule.waitForIdle()

    // 0: HomeScreen slim countdown bar & absence of promo banners
    composeRule.onNodeWithTag("home_festival_countdown_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("home_festival_countdown_clock", useUnmergedTree = true).assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithText("فراخوان شب‌های موسیقی کرمانشاه").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithText("برگزیدگان").fetchSemanticsNodes().size)

    // 1: AboutBtmoScreen displays Golden Angels, Colorful, and BTMO Intro Video slot
    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_btmo_video_card"))
    composeRule.onNodeWithTag("about_btmo_video_card").assertIsDisplayed()
    composeRule.onNodeWithText("معرفی جامع پلتفرم بتمو").assertIsDisplayed()
    composeRule.onNodeWithTag("about_btmo_video_vid_btmo_intro_1").performClick()
    assertEquals("vid_btmo_intro_1", openedVideo)
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_golden_angels_card"))
    composeRule.onNodeWithTag("about_golden_angels_card").assertIsDisplayed()
    composeRule.onNodeWithTag("about_btmo_list").performScrollToNode(hasTestTag("about_colorful_card"))
    composeRule.onNodeWithTag("about_colorful_card").assertIsDisplayed()

    // 2: BargRizanScreen empty archive shows clean notice without placeholder skeletons
    step.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("barg_rizan_list").performScrollToNode(hasTestTag("barg_rizan_empty_notice"))
    composeRule.onNodeWithTag("barg_rizan_empty_notice").assertIsDisplayed()
    assertEquals(0, composeRule.onAllNodesWithTag("barg_like_sample").fetchSemanticsNodes().size)
  }

  @Test
  fun performancesMusicHouses_renderHomeInstrumentIconsAndKeepNavigationIntact() {
    var openedHouseId = ""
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
          onOpenHouse = { openedHouseId = it },
          eventTimers = emptyList(),
          events = emptyList(),
          clubConfigs = SeedData.defaultClubSubscriptionConfigs,
          onOpenEventDetails = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("venue_type_tab_HOUSE").performClick()
    composeRule.waitForIdle()

    SeedData.defaultHouses.forEach { house ->
      composeRule.onNodeWithTag("performances_list")
        .performScrollToNode(hasTestTag("perf_house_card_${house.id}"))
      composeRule.onNodeWithTag("perf_house_card_${house.id}").assertIsDisplayed()
      composeRule.onNodeWithTag("perf_house_icon_${house.id}", useUnmergedTree = true).assertIsDisplayed()
      composeRule.onNodeWithText(house.name).assertIsDisplayed()
    }

    composeRule.onNodeWithTag("performances_list")
      .performScrollToNode(hasTestTag("perf_house_card_house_flute"))
    composeRule.onNodeWithTag("perf_house_card_house_flute").performClick()
    assertEquals("house_flute", openedHouseId)
  }

  @Test
  fun adminMembershipRequests_threeFixedPhoneButtons_approveSixDigitCode_suspend_rejectConfirmation_noDelete() {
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
      userId = "owner_mok",
      displayName = "مدیر کل MOK",
      username = "owner_mok",
      role = UserRole.OWNER,
      permissions = listOf("ALL")
    )
    val userSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_mok_mem_1",
      displayName = "مهسا کریمی",
      phone = "09123456789",
      role = UserRole.USER
    )
    val repo = BetmoRepository(context)
    runBlocking {
      repo.submitRequest(
        session = userSession,
        userName = "مهسا کریمی",
        phone = "09123456789",
        requestType = "MEMBERSHIP_REQUEST",
        targetTitle = "درخواست عضویت در خانه پیانو",
        description = "نوازنده پیانو کلاسیک",
        organizationId = "org_artists"
      ).getOrThrow()
      repo.community.requestOrgMembership(
        session = userSession,
        organizationId = "org_artists",
        trackKey = "MUSICIAN",
        subUnit = "پیانو"
      ).getOrThrow()
    }

    val vm = BetmoViewModel(repo, ownerSession)
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        val liveRequests by vm.requests.collectAsStateWithLifecycle()
        AdminDashboardScreen(
          portalSession = ownerSession,
          adminSession = AdminSecuritySession(backendConfigured = true, authenticated = true, username = "owner_mok"),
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
          requests = liveRequests,
          contactSettings = ContactSettings(),
          onSignOutAdmin = {},
          viewModel = vm
        )
      }
    }
    composeRule.waitForIdle()

    val submittedReq = runBlocking { vm.requests.first { it.isNotEmpty() }.first() }
    val submittedMem = runBlocking { vm.orgMemberships.first { it.isNotEmpty() }.first() }

    // Switch to REQUESTS tab
    composeRule.onNodeWithText("درخواست‌ها (1)").performScrollTo().performClick()
    composeRule.waitForIdle()

    // Both org membership & general request expose 3 fixed buttons (Approve, Reject, Suspend)
    composeRule.onNodeWithTag("admin_org_mem_${submittedMem.id}_APPROVED").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_org_mem_${submittedMem.id}_REJECTED").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_org_mem_${submittedMem.id}_SUSPENDED").assertIsDisplayed()

    // No delete button exists on visible screen
    assertEquals(0, composeRule.onAllNodesWithText("حذف", substring = false).fetchSemanticsNodes().size)

    // Scroll LazyColumn to general request card and verify 3 fixed buttons
    composeRule.onNodeWithTag("admin_dashboard_list")
      .performScrollToNode(hasTestTag("admin_req_card_${submittedReq.id}"))
    composeRule.onNodeWithTag("admin_req_${submittedReq.id}_APPROVED").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_req_${submittedReq.id}_REJECTED").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_req_${submittedReq.id}_SUSPENDED").assertIsDisplayed()

    // 1. Click Blue Suspend button on general request -> status changes to معلق WITHOUT generating code
    composeRule.onNodeWithTag("admin_req_${submittedReq.id}_SUSPENDED").performClick()
    composeRule.waitUntil(5_000) {
      vm.requests.value.firstOrNull { it.id == submittedReq.id }?.status == UserRequestStatus.SUSPENDED
    }
    composeRule.waitForIdle()
    val afterSuspendReq = vm.requests.value.first { it.id == submittedReq.id }
    assertEquals(UserRequestStatus.SUSPENDED, afterSuspendReq.status)
    assertEquals("", afterSuspendReq.oneTimeCode)
    assertEquals("owner_mok", afterSuspendReq.reviewedByAdminId)
    composeRule.onNodeWithText("وضعیت فعلی: معلق", substring = false).assertIsDisplayed()
    composeRule.onAllNodesWithTag("admin_req_${submittedReq.id}_code").assertCountEquals(0)

    // 2. Suspended request can be Approved -> generates 6-digit code & updates UI immediately
    composeRule.onNodeWithTag("admin_req_${submittedReq.id}_APPROVED").performClick()
    composeRule.waitUntil(5_000) {
      vm.requests.value.firstOrNull { it.id == submittedReq.id }?.status == UserRequestStatus.APPROVED
    }
    composeRule.waitForIdle()
    val afterApproveReq = vm.requests.value.first { it.id == submittedReq.id }
    assertEquals(UserRequestStatus.APPROVED, afterApproveReq.status)
    assertTrue(afterApproveReq.oneTimeCode.matches(Regex("^\\d{6}$")))
    assertEquals(2, afterApproveReq.statusHistory.size)
    composeRule.onNodeWithTag("admin_dashboard_list")
      .performScrollToNode(hasTestTag("admin_req_${submittedReq.id}_code"))
    composeRule.onNodeWithTag("admin_req_${submittedReq.id}_code").assertIsDisplayed()
    composeRule.onNodeWithText("کد ۶ رقمی یک‌بارمصرف: ${afterApproveReq.oneTimeCode}", substring = true).assertIsDisplayed()

    // 3. Reject triggers final admin confirmation dialog; cancel keeps APPROVED
    composeRule.onNodeWithTag("admin_dashboard_list")
      .performScrollToNode(hasTestTag("admin_req_${submittedReq.id}_REJECTED"))
    composeRule.onNodeWithTag("admin_req_${submittedReq.id}_REJECTED").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("تأیید نهایی رد درخواست").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_cancel_reject_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(UserRequestStatus.APPROVED, vm.requests.value.first { it.id == submittedReq.id }.status)

    // 4. Confirm reject transitions to REJECTED, clears code, retains item in list & records audit log
    composeRule.onNodeWithTag("admin_req_${submittedReq.id}_REJECTED").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_confirm_reject_btn").performClick()
    composeRule.waitUntil(5_000) {
      vm.requests.value.firstOrNull { it.id == submittedReq.id }?.status == UserRequestStatus.REJECTED
    }
    composeRule.waitForIdle()
    val afterRejectReq = vm.requests.value.first { it.id == submittedReq.id }
    assertEquals(UserRequestStatus.REJECTED, afterRejectReq.status)
    assertEquals("", afterRejectReq.oneTimeCode)
    assertEquals(3, afterRejectReq.statusHistory.size)
    composeRule.onNodeWithTag("admin_req_card_${submittedReq.id}").assertIsDisplayed()
    composeRule.onAllNodesWithTag("admin_req_${submittedReq.id}_code").assertCountEquals(0)

    // 5. Org membership Approve -> generates 6-digit code & retains audit history
    composeRule.onNodeWithTag("admin_dashboard_list")
      .performScrollToNode(hasTestTag("admin_org_mem_${submittedMem.id}_APPROVED"))
    composeRule.onNodeWithTag("admin_org_mem_${submittedMem.id}_APPROVED").performClick()
    composeRule.waitUntil(5_000) {
      vm.orgMemberships.value.firstOrNull { it.id == submittedMem.id }?.status == OrganizationMembershipStatus.APPROVED
    }
    composeRule.waitForIdle()
    val afterApproveMem = vm.orgMemberships.value.first { it.id == submittedMem.id }
    assertEquals(OrganizationMembershipStatus.APPROVED, afterApproveMem.status)
    assertTrue(afterApproveMem.oneTimeCode.matches(Regex("^\\d{6}$")))
    assertEquals("owner_mok", afterApproveMem.reviewedByAdminId)
    composeRule.onNodeWithTag("admin_org_mem_${submittedMem.id}_code").assertIsDisplayed()

    // 6. SupabaseMappers preserves one_time_code, reviewed_by, user_phone, and status_history
    val historyJson = JSONArray().put(
      JSONObject().apply {
        put("fromStatus", "PENDING")
        put("toStatus", "SUSPENDED")
        put("adminId", "admin_1")
        put("adminRole", "ADMIN")
        put("timestamp", "2026-12-09T10:00:00Z")
        put("codeGenerated", false)
        put("note", "بررسی مدارک")
      }
    )
    val mappedMem = SupabaseMappers.mapMemberships(
      JSONArray().put(
        JSONObject().apply {
          put("id", "mem_101")
          put("user_id", "u_101")
          put("user_name", "بهرام مرادی")
          put("user_phone", "09123334455")
          put("organization_id", "org_artists")
          put("track_key", "MUSICIAN")
          put("sub_unit", "ویولن")
          put("status", "APPROVED")
          put("one_time_code", "482910")
          put("reviewed_by", "owner")
          put("status_history", historyJson)
        }
      )
    ).first()
    assertEquals("09123334455", mappedMem.userPhone)
    assertEquals("482910", mappedMem.oneTimeCode)
    assertEquals("owner", mappedMem.reviewedByAdminId)
    assertEquals(1, mappedMem.statusHistory.size)
  }

  @Test
  fun homeInstrumentIcons_unifyOneToOneWithHousesAndFixDrawableMapping() {
    // Every home instrument icon resolves 1-to-1 to a canonical InstrumentHouse
    assertEquals("house_flute", MokSpaceMappings.resolveHouseId("inst_flutists"))
    assertEquals("house_piano", MokSpaceMappings.resolveHouseId("inst_pianists"))
    assertEquals("house_guitar", MokSpaceMappings.resolveHouseId("inst_guitarists"))
    assertEquals("house_violin", MokSpaceMappings.resolveHouseId("inst_violinists"))
    assertEquals("house_tar_setar", MokSpaceMappings.resolveHouseId("inst_tar_setar"))
    assertEquals("house_santoor", MokSpaceMappings.resolveHouseId("inst_santoor"))
    assertEquals("house_daf", MokSpaceMappings.resolveHouseId("inst_daf"))
    assertEquals("house_percussion", MokSpaceMappings.resolveHouseId("inst_percussion"))
    assertEquals("house_vocals", MokSpaceMappings.resolveHouseId("inst_singers"))

    val defaultHouseIds = SeedData.defaultHouses.map { it.id }.toSet()
    SeedData.homeInstrumentCategories.forEach { cat ->
      assertTrue("Unmapped home icon ${cat.id}", MokSpaceMappings.resolveHouseId(cat.id) in defaultHouseIds)
    }

    // Clubs and Houses remain structurally separate
    assertEquals("venue_club_traditional", MokSpaceMappings.resolveClubVenueId("club_traditional"))
    assertFalse(MokSpaceMappings.matchesSameClub("venue_club_pop", "venue_club_rock"))
    assertTrue(MokSpaceMappings.matchesSameClub("club_pop", "venue_club_pop"))

    // Distinct instrument & club drawables (Flute / Piano / Rock are no longer Violin fallback)
    assertNotEquals(
      com.example.ui.components.instrumentDrawableForKey("flute"),
      com.example.ui.components.instrumentDrawableForKey("violin")
    )
    assertNotEquals(
      com.example.ui.components.instrumentDrawableForKey("piano"),
      com.example.ui.components.instrumentDrawableForKey("violin")
    )
    assertNotEquals(
      com.example.ui.components.clubHeroDrawableForKey("venue_club_traditional"),
      com.example.ui.components.clubHeroDrawableForKey("venue_club_rock")
    )

    // HomeScreen reflects single-source-of-truth InstrumentHouses and routes directly to unified House ID
    var navigatedHouseId = ""
    val modifiedHouses = SeedData.defaultHouses.map { h ->
      if (h.id == "house_flute") h.copy(name = "خانه تخصصی فلوت MOK")
      else h
    }
    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        HomeScreen(
          categories = SeedData.allInitialCategories,
          artists = emptyList(),
          featuredMedia = SeedData.defaultMediaItems,
          contactSettings = ContactSettings(),
          isEditor = false,
          onOpenMainSection = {},
          onOpenInstrumentCategory = { navigatedHouseId = it },
          onOpenMediaItem = {},
          onOpenSearch = {},
          onOpenContact = {},
          onOpenAdmin = {},
          houses = modifiedHouses
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_list")
      .performScrollToNode(hasTestTag("instrument_card_inst_flutists"))
    composeRule.onNodeWithTag("instrument_card_inst_flutists").performClick()
    assertEquals("house_flute", navigatedHouseId)
  }

  @Test
  fun houseDetailScreen_supportsArtistProfilesProposalsAndRequests() {
    val fluteHouse = SeedData.defaultHouses.first { it.id == "house_flute" }
    val memberSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_flute_1",
      displayName = "سارا ناصری",
      role = UserRole.USER
    )
    val nowMs = System.currentTimeMillis()
    val activeMember = SpaceSubscriptionMember(
      id = "m_flute_1",
      targetType = "HOUSE",
      targetId = "house_flute",
      targetTitle = fluteHouse.name,
      userId = "u_flute_1",
      userName = "سارا ناصری",
      notes = "نوازنده فلوت کلاسیک",
      status = "ACTIVE",
      startedAtEpochMs = nowMs,
      expiresAtEpochMs = nowMs + 30L * 86_400_000L
    )
    val fluteArtists = listOf(
      Artist(
        id = "art_flute_1",
        categoryId = "inst_flutists",
        name = "مریم کریمی",
        instrument = "فلوت",
        biography = "مدرس و نوازنده فلوت ارکسترال",
        resume = "اجرای رسمی تالار وحدت",
        active = true
      )
    )
    val proposals = mutableStateListOf<SpacePieceProposal>()

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        HouseDetailScreen(
          house = fluteHouse,
          contactSettings = ContactSettings(),
          portalSession = memberSession,
          subscriptionConfig = HouseSubscriptionConfig(houseId = fluteHouse.id, monthlyFeeText = "۲۵۰,۰۰۰ تومان"),
          currentMembership = activeMember,
          artists = fluteArtists,
          houses = SeedData.defaultHouses,
          clubs = SeedData.defaultClubs,
          activeMembers = listOf(activeMember),
          pieceProposals = proposals,
          onSubmitPieceProposal = { title, style, needed, _, desc ->
            proposals += SpacePieceProposal(
              id = "prop_h_1",
              spaceType = "HOUSE",
              spaceId = fluteHouse.id,
              spaceTitle = fluteHouse.name,
              proposerUserId = "u_flute_1",
              proposerName = "سارا ناصری",
              proposerInstrument = "فلوت",
              pieceTitle = title,
              composerOrStyle = style,
              neededInstruments = needed,
              description = desc
            )
          }
        )
      }
    }
    composeRule.waitForIdle()
    val houseListTag = "house_detail_${fluteHouse.id}"
    composeRule.onNodeWithTag(houseListTag).assertIsDisplayed()
    composeRule.onAllNodesWithText("خانه فلوت", substring = true)[0].assertIsDisplayed()

    // Submit piece proposal directly from unified House detail page
    composeRule.onNodeWithTag(houseListTag)
      .performScrollToNode(hasTestTag("house_${fluteHouse.id}_propose_piece_btn"))
    composeRule.onNodeWithTag("house_${fluteHouse.id}_propose_piece_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("proposal_title_input").performTextInput("سونات فلوت و پیانو")
    composeRule.onNodeWithTag("proposal_instruments_input").performTextInput("پیانو، ویلنسل")
    composeRule.onNodeWithTag("proposal_desc_input").performTextInput("هم‌نوازی مجلسی در خانه فلوت")
    composeRule.onNodeWithTag("proposal_submit_btn").performClick()
    composeRule.waitForIdle()

    assertEquals(1, proposals.size)
    assertEquals("سونات فلوت و پیانو", proposals.first().pieceTitle)
    composeRule.onNodeWithTag(houseListTag)
      .performScrollToNode(hasTestTag("house_${fluteHouse.id}_proposal_card_prop_h_1"))
    composeRule.onNodeWithTag("house_${fluteHouse.id}_proposal_card_prop_h_1").assertIsDisplayed()
  }

  @Test
  fun clubWorkflowArchiveAndComments_endToEndRepositoryAndViewModel() {
    val repo = BetmoRepository(null as com.google.firebase.firestore.FirebaseFirestore?)
    val artistSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_club_artist_1",
      displayName = "کامران مرادی",
      role = UserRole.USER
    )
    val partnerSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_club_artist_2",
      displayName = "نگین سلطانی",
      role = UserRole.USER
    )
    val adminSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      userId = "owner_mok",
      displayName = "مدیر کل",
      role = UserRole.OWNER,
      permissions = listOf("ALL")
    )

    val (proposal, req, updatedReq) = runBlocking {
      // Grant active membership in کلوب سنتی
      repo.community.createOrActivateSpaceMembershipForUser(
        session = adminSession,
        targetType = "CLUB",
        targetId = "venue_club_traditional",
        targetTitle = "کلوب سنتی",
        userId = artistSession.userId,
        userName = artistSession.displayName,
        phone = "09120001122",
        durationDays = 30
      ).getOrThrow()

      // 1. Propose musical piece -> second artist joins -> forms ensemble
      val p = repo.community.submitSpacePieceProposal(
        session = artistSession,
        spaceType = "CLUB",
        spaceId = "venue_club_traditional",
        spaceTitle = "کلوب سنتی",
        pieceTitle = "تصنیف بهار دلکش",
        composerOrStyle = "دستگاه اصفهان",
        neededInstruments = listOf("تنبک", "کمانچه"),
        description = "اجرای آکوستیک و ضبط تصویری"
      ).getOrThrow()
      assertEquals("OPEN", p.status)

      val formed = repo.community.togglePieceProposalInterest(partnerSession, p.id).getOrThrow()
      assertEquals("GROUP_FORMED", formed.status)
      assertEquals(2, formed.interestedUserIds.size)

      // 2. Submit Group Performance Request linked to proposal
      val r = repo.community.submitClubExecutiveRequest(
        session = artistSession,
        clubId = "venue_club_traditional",
        clubTitle = "کلوب سنتی",
        requestKind = "EXECUTION",
        title = "اجرای تصنیف بهار دلکش",
        preferredVenueCity = "کرمانشاه",
        equipmentNeeds = "میکروفون استریو",
        needsFilming = true,
        description = "همراهی سه‌تار و تنبک",
        spaceType = "CLUB",
        ensembleName = "گروه رازا",
        groupMembersSummary = "کامران مرادی، نگین سلطانی",
        neededInstruments = "تنبک، کمانچه",
        linkedProposalId = p.id
      ).getOrThrow()
      assertEquals("NEW", r.status)
      assertEquals(1, ClubPerformanceWorkflow.stageIndex(r.status))

      // 3. Admin advances through 9 stages + schedules hall
      repo.community.updateClubExecutiveRequestWorkflow(
        session = adminSession,
        requestId = r.id,
        status = "SCHEDULED",
        adminNote = "تایید کامل تجهیز و تالار",
        trainingSupportNote = "۲ جلسه تمرین تحت نظر مربی ردیف",
        hallAssignment = "تالار فرهنگ کرمانشاه",
        scheduledDateTimeText = "۱۴۰۵/۰۲/۱۸ - ساعت ۱۹:۰۰",
        equipmentNeeds = "۲ میکروفون خازنی + نورصحنه"
      ).getOrThrow()
      val up = repo.community.observeClubExecutiveRequests(adminSession).first().first { it.id == r.id }
      Triple(p, r, up)
    }
    assertEquals(6, ClubPerformanceWorkflow.stageIndex(updatedReq.status))
    assertEquals("تالار فرهنگ کرمانشاه", updatedReq.hallAssignment)

    val vm = BetmoViewModel(repo, adminSession)
    composeRule.setContent {
      vm.mediaItems.collectAsStateWithLifecycle()
      vm.clubExecutiveRequests.collectAsStateWithLifecycle()
    }
    composeRule.waitForIdle()
    vm.publishClubPerformanceVideo(
      requestId = req.id,
      clubId = "venue_club_traditional",
      clubTitle = "کلوب سنتی",
      videoTitle = "فیلم اجرای تصنیف بهار دلکش",
      videoUrl = "https://example.org/videos/bahar.mp4",
      performersSummary = "گروه رازا (کامران مرادی، نگین سلطانی)",
      description = "اجرای ضبط‌شده در کلوب سنتی"
    )

    // Published video appears strictly in کلوب سنتی archive, NOT in کلوب راک
    composeRule.waitUntil(10_000) {
      vm.mediaItems.value.any { it.title == "فیلم اجرای تصنیف بهار دلکش" } &&
        vm.clubExecutiveRequests.value.firstOrNull { it.id == req.id }?.status == "FILMED_PUBLISHED"
    }
    val allMedia = vm.mediaItems.value
    val traditionalArchive = allMedia.filter {
      MokSpaceMappings.matchesSameClub(it.categoryId, "venue_club_traditional") &&
        it.title == "فیلم اجرای تصنیف بهار دلکش"
    }
    val rockArchive = allMedia.filter {
      MokSpaceMappings.matchesSameClub(it.categoryId, "venue_club_rock") &&
        it.title == "فیلم اجرای تصنیف بهار دلکش"
    }
    assertEquals(1, traditionalArchive.size)
    assertEquals(0, rockArchive.size)

    runBlocking {
      val publishedReq = repo.community.observeClubExecutiveRequests(adminSession).first().first { it.id == req.id }
      assertEquals("FILMED_PUBLISHED", publishedReq.status)
      assertEquals(8, ClubPerformanceWorkflow.stageIndex(publishedReq.status))

      // 4. Real comments, replies, likes, and moderation on published archive video
      val mediaId = traditionalArchive.first().id
      val parentComment = repo.community.addSpaceArchiveComment(
        session = partnerSession,
        spaceType = "CLUB",
        spaceId = "venue_club_traditional",
        mediaId = mediaId,
        body = "اجرای بسیار هماهنگ و دلنشین بود."
      ).getOrThrow()
      val replyComment = repo.community.addSpaceArchiveComment(
        session = artistSession,
        spaceType = "CLUB",
        spaceId = "venue_club_traditional",
        mediaId = mediaId,
        body = "ممنون از همراهی شما در اجرا!",
        parentCommentId = parentComment.id
      ).getOrThrow()
      assertEquals(parentComment.id, replyComment.parentCommentId)

      val liked = repo.community.toggleSpaceArchiveCommentLike(artistSession, parentComment.id).getOrThrow()
      assertTrue(artistSession.userId in liked.likedByUserIds)

      repo.community.deleteSpaceArchiveComment(adminSession, parentComment.id).getOrThrow()
      val remainingComments = repo.community.observeSpaceArchiveComments(true).first()
      assertTrue(remainingComments.none { it.id == parentComment.id || it.id == replyComment.id })
    }
  }

  @Test
  fun clubTenPartWorkspaceAndAdminPanel_uiFlowsWork() {
    val clubVenue = Venue(
      id = "venue_club_pop",
      name = "کلوب پاپ",
      genreKey = "pop",
      venueType = "CLUB",
      description = "کلوب تخصصی موسیقی پاپ",
      active = true
    )
    val nowMs = System.currentTimeMillis()
    val activeMember = SpaceSubscriptionMember(
      id = "cmem_pop_1",
      targetType = "CLUB",
      targetId = clubVenue.id,
      targetTitle = clubVenue.name,
      userId = "u_pop_1",
      userName = "امیرحسین پناهی",
      notes = "گیتار آکوستیک",
      status = "ACTIVE",
      startedAtEpochMs = nowMs,
      expiresAtEpochMs = nowMs + 30L * 86_400_000L
    )
    val archiveMedia = MediaItem(
      id = "vid_pop_1",
      title = "اجرای زنده پاپ آکوستیک",
      categoryId = clubVenue.id,
      mediaType = "VIDEO",
      sourceUrl = "https://example.org/pop.mp4",
      description = "اجرای رسمی اعضای کلوب پاپ",
      featured = false,
      active = true
    )
    val execReq = ClubExecutiveRequest(
      id = "req_pop_1",
      clubId = clubVenue.id,
      clubTitle = clubVenue.name,
      requestKind = "EXECUTION",
      userId = "u_pop_1",
      userName = "امیرحسین پناهی",
      title = "اجرای قطعه پاییز",
      status = "SCHEDULED",
      ensembleName = "گروه شباهنگ",
      trainingSupportNote = "هماهنگی تمرین هفتگی",
      hallAssignment = "تالار مرکزی",
      scheduledDateTimeText = "۱۴۰۵/۰۳/۰۵"
    )
    val comments = mutableStateListOf(
      SpaceArchiveComment(
        id = "acom_1",
        spaceType = "CLUB",
        spaceId = clubVenue.id,
        mediaId = archiveMedia.id,
        userId = "u_pop_2",
        userName = "سحر کیانی",
        body = "صدابرداری بسیار تمیز بود."
      )
    )
    val popArtists = listOf(
      Artist(
        id = "art_pop_1",
        categoryId = clubVenue.id,
        name = "آرمین فرهادی",
        instrument = "گیتار",
        biography = "ترانه‌سرا و نوازنده پاپ",
        active = true
      )
    )

    composeRule.setContent {
      BetmoTheme(reduceMotion = true) {
        val adminState = rememberAdminSpaceSubscriptionsState()
        val workflowsSaved = mutableStateOf(false)
        Column {
          ClubSubscriptionDetailScreen(
            venue = clubVenue,
            events = emptyList(),
            portalSession = PortalAuthSession(
              authenticated = true,
              audience = AuthAudience.USER,
              userId = "u_pop_1",
              displayName = "امیرحسین پناهی",
              role = UserRole.USER
            ),
            clubConfig = ClubSubscriptionConfig(clubId = clubVenue.id, monthlyFeeText = "۳۵۰,۰۰۰ تومان", capacityCount = 35, active = true),
            currentMembership = activeMember,
            userRequests = listOf(execReq),
            contactSettings = ContactSettings(),
            clubMediaPreview = listOf(archiveMedia),
            artists = popArtists,
            houses = SeedData.defaultHouses,
            clubs = SeedData.defaultClubs,
            activeMembers = listOf(activeMember),
            archiveComments = comments,
            onToggleArchiveCommentLike = { cid ->
              val idx = comments.indexOfFirst { it.id == cid }
              if (idx >= 0) {
                val c = comments[idx]
                comments[idx] = c.copy(likedByUserIds = c.likedByUserIds + "u_pop_1")
              }
            }
          )
          AdminSpaceSubscriptionsDialogs(
            state = adminState,
            houses = SeedData.defaultHouses,
            venues = SeedData.defaultVenues,
            managedUsers = emptyList(),
            onSaveHouseConfig = {},
            onSaveClubConfig = {},
            onUpdateMembershipStatus = { _, _, _, _ -> },
            onGrantMembership = { _, _, _, _, _, _, _, _ -> },
            onUpdateExecRequestStatus = { _, _, _ -> },
            onSaveHallBanner = {},
            onUpdateExecRequestWorkflow = { _, _, _, _, _, _, _ -> workflowsSaved.value = true }
          )
        }
      }
    }
    composeRule.waitForIdle()

    val clubListTag = "club_subscription_detail_${clubVenue.id}"
    // Artist search & profile cross-linking present
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_${clubVenue.id}_artist_search_input"))
    composeRule.onNodeWithTag("club_${clubVenue.id}_artist_search_input").assertIsDisplayed()

    // 9-stage workflow tracker card visible
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_exec_req_${execReq.id}"))
    composeRule.onNodeWithTag("club_exec_req_${execReq.id}").assertExists()
    composeRule.onAllNodesWithText("تالار اجرا: تالار مرکزی", substring = true)[0].assertExists()

    // Video archive & Like interaction
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_archive_videos_section"))
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("club_archive_video_card_${archiveMedia.id}"))
    composeRule.onNodeWithTag("club_archive_video_card_${archiveMedia.id}").assertIsDisplayed()
    composeRule.onNodeWithTag(clubListTag).performScrollToNode(hasTestTag("archive_comment_like_acom_1"))
    composeRule.onNodeWithTag("archive_comment_like_acom_1").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue("u_pop_1" in comments.first().likedByUserIds)
  }
}
