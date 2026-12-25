package com.example.ui.navigation

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.AccessCheckResult
import com.example.data.model.AppNotification
import com.example.data.model.ApplicantProfileSnapshot
import com.example.data.model.Artist
import com.example.data.model.AuthAudience
import com.example.data.model.BargRizanEmoji
import com.example.data.model.Campaign
import com.example.data.model.CategoryNode
import com.example.data.model.CountdownScope
import com.example.data.model.ExternalLink
import com.example.data.model.GenreClub
import com.example.data.model.HallMediaConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.MediaItem
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MokEventKey
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.PositionConfig
import com.example.data.model.ProductItem
import com.example.data.model.RecoveryVerificationBundle
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.data.model.OrgIntroVideoCategory
import com.example.data.model.SocialSpaceIdUtils
import com.example.data.model.SocialSpaceTab
import com.example.data.model.Store
import com.example.data.model.TeamForumAccessStatus
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.repository.BetmoRepository
import com.example.data.repository.PreferencesRepository
import com.example.ui.cms.mokCmsText
import com.example.ui.halls.MusicHallDetailScreen
import com.example.ui.halls.MusicHallLiveScreen
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoTopBar
import com.example.ui.components.ForcedAppUpdateBlockingDialog
import com.example.ui.components.GuestAuthPromptDialog
import com.example.ui.components.HallInteractiveRoomSection
import com.example.ui.components.InAppBrowserDialog
import com.example.ui.components.LiveAudioRoomsSection
import com.example.ui.components.LocalMokGlobalBannerData
import com.example.ui.components.LocalOpenNewsAction
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MokGlobalBannerData
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.OptionalAppUpdateDialog
import com.example.ui.components.OrganizationAtlasAngelsSection
import com.example.ui.components.PersistentSupportFab
import com.example.ui.components.PublicMemberProfileDialog
import com.example.ui.components.PublicSpecializedRedirectDialog
import com.example.data.model.TrebleClefDestination
import com.example.ui.components.QuickAccessFloatingButton
import com.example.ui.components.SectionMembershipUserCard
import com.example.ui.components.SmartTrebleClefButton
import com.example.ui.components.SmartTrebleClefControlDialog
import com.example.ui.components.SmartTrebleClefNoticeDialog
import com.example.ui.components.SupportHelpDialog
import com.example.ui.components.UnifiedTwoIconMembershipCard
import com.example.ui.components.clubDrawableForGenre
import com.example.ui.components.instrumentDrawableForKey
import com.example.ui.screens.AboutBtmoScreen
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AmbassadorPortalScreen
import com.example.ui.screens.AngelsSkillCenterScreen
import com.example.ui.screens.ArcCoreSectionDetailScreen
import com.example.ui.screens.ArcMusicScreen
import com.example.ui.screens.ArcSubsectionDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.AtlasPortalScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AzadKanoonScreen
import com.example.ui.screens.BandExplorerScreen
import com.example.ui.screens.BandPathDetailScreen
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
import com.example.ui.screens.LiveAudioRoomScreen
import com.example.ui.screens.FreeThinkingChairsScreen
import com.example.ui.screens.FreeThinkingDebateEventScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.GoldenAngelsPortalScreen
import com.example.ui.screens.GoldenElevatorModal
import com.example.ui.screens.IndependentSectorScreen
import com.example.ui.screens.InstrumentCategoryScreen
import com.example.ui.screens.KermanshahLandingScreen
import com.example.ui.screens.MusicClinicContent
import com.example.ui.screens.MusicNightsEventScreen
import com.example.ui.screens.MusiciansSectorScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.NoWinnerContestScreen
import com.example.ui.screens.NotableMembersGazetteScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ActiveEnsemblesScreen
import com.example.ui.screens.AppUpdateDetailsDialog
import com.example.ui.screens.OrgMusicEventsScreen
import com.example.ui.screens.OrganizationCategoryHubScreen
import com.example.ui.screens.OunBaManEventScreen
import com.example.ui.screens.PanjerehEventScreen
import com.example.ui.screens.PaykarhaHubScreen
import com.example.ui.screens.PerformancesScreen
import com.example.ui.screens.PositionDetailScreen
import com.example.ui.screens.PositionsHubScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgramsScreen
import com.example.ui.screens.ProposalsPortalScreen
import com.example.ui.screens.SarayeNavazandeganScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StoreDetailScreen
import com.example.data.model.SmartAccessSection
import com.example.data.model.SmartMembershipCategory
import com.example.ui.screens.SmartMembershipScreen
import com.example.ui.screens.StoresScreen
import com.example.ui.screens.StudentOnboardingScreen
import com.example.ui.screens.StudentSchoolSectorScreen
import com.example.notifications.MokPushNotificationManager
import com.example.notifications.NotificationLaunchPayload
import com.example.ui.screens.SupportTicketsScreen
import com.example.ui.screens.TalentPlanScreen
import com.example.ui.screens.UniversitySectorScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.WorkshopDetailScreen
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalMokCardThemeConfig
import com.example.ui.theme.LocalMokSectionId
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.cms.LocalMokCmsAdminEditor
import com.example.ui.cms.LocalMokCmsConfig
import com.example.ui.cms.MokCmsAdminEditorController
import com.example.ui.cms.MokCmsConfig
import com.example.ui.cms.MokCmsEditableTarget
import com.example.ui.cms.MokUniversalTextEditorDialog
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokAppColorRegistry
import com.example.ui.theme.MokCardThemeConfig
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.MokThemedScreenContainer
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.mokScreenBackgroundFallback
import com.example.ui.theme.rememberMokResolvedColors
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.BetmoViewModel
import com.example.util.UrlUtils
import kotlinx.coroutines.launch

private object BetmoRoutes {
    const val LANDING = "landing"
    const val COMMUNITY_ONBOARDING = "community_onboarding"
    const val ORG_TRACKS = "org_tracks"
    const val SECTOR_STUDENT = "sector_student"
    const val SECTOR_UNIVERSITY = "sector_university"
    const val AZAD_KANOON = "azad_kanoon"
    const val SECTOR_CIVIC = "sector_civic"
    const val SECTOR_MUSICIANS = "sector_musicians"
    const val SECTOR_INDEPENDENT = "sector_independent"
    const val ACCESS = "access"
    const val COMMUNITY = "community"
    const val STORES = "stores"
    const val MUSIC_SERVICES = "music_services"
    const val ARC_MUSIC = "arc_music"
    const val PERFORMANCES = "performances"
    const val PERFORMANCES_PATTERN = "performances?tab={tab}&openMembership={openMembership}&clubTarget={clubTarget}"
    const val PROGRAMS = "programs"
    const val PROGRAMS_PATTERN = "programs?tab={tab}"
    const val BARG_RIZAN = "barg_rizan"
    const val CAMPAIGNS = "campaigns"
    const val POSITIONS = "positions"
    const val ABOUT_BTMO = "about_btmo"
    const val ANGELS_SKILL_CENTER = "angels_skill_center"
    const val SARAYE_NAVAZANDEGAN = "saraye_navazandegan"
    const val CLUBS = "clubs"
    const val CHAT_HUB = "chat_hub?roomId={roomId}"
    const val AMBASSADOR_PORTAL = "ambassador_portal"
    const val ATLAS_PORTAL = "atlas_portal"
    const val COLORFUL_PORTALS = "colorful_portals"
    const val GOLDEN_ANGELS_PORTAL = "golden_angels_portal"
    const val SEARCH = "search"
    const val CONTACT = "contact"
    const val ADMIN = "admin"
    const val USER_DATA_HUB = "user_data_hub"
    const val OUN_BA_MAN = "oun_ba_man"
    const val TALENT_PLAN = "talent_plan"
    const val SUPPORT_TICKETS = "support_tickets"
    const val NOTIFICATIONS = "notifications"
    const val NEWS = "news"
    const val BAND = "band"
    const val ACTIVE_ENSEMBLES = "active_ensembles"
    const val SUGGESTIONS = "suggestions"
    const val NOTABLE_MEMBERS = "notable_members"
    const val PROFILE = "profile"
    const val ABOUT_US = "about_us"
    const val PAYKARHA = "paykarha"
    const val CLINIC_MUSIC = "clinic_music"
    const val STUDENT_ONBOARDING = "student_onboarding"
    const val SMART_MEMBERSHIP = "smart_membership"
    const val SMART_MEMBERSHIP_PATTERN = "smart_membership?category={category}&showResults={showResults}"
    const val CHAIRS = "chairs"

    const val BAND_DETAIL = "band_detail/{pathId}"
    const val ORG_DETAIL = "org/{orgId}"
    const val POSITION_DETAIL = "position/{posKey}"
    const val INSTRUMENT = "instrument/{catId}"
    const val ARTIST = "artist/{artistId}"
    const val COMMUNITY_GROUP = "community_group/{groupId}"
    const val STORE_DETAIL = "store/{storeId}"
    const val ARC_SUB = "arc_sub/{subId}"
    const val ARC_CORE = "arc_core/{sectionId}"
    const val BTMO_SUBPAGE = "btmo_subpage/{subPageKey}"
    const val VENUE_DETAIL = "venue/{venueId}"
    const val MUSIC_HALL_DETAIL = "music_hall/{hallId}"
    const val MUSIC_HALL_LIVE = "music_hall/{hallId}/live/{liveId}?isHost={isHost}&skipEntry={skipEntry}"
    const val LIVE_VIDEO_ROOMS_HUB = "live_video_rooms"
    const val LIVE_VIDEO_ROOM = "live_video_room/{roomId}"
    const val VIDEO_PLAYER = "video/{mediaId}"
    const val CAMPAIGN_DETAIL = "campaign/{campaignId}"
    const val CUSTOM_CATEGORY = "custom_category/{catId}"
    const val PRODUCT_DETAIL = "product/{productId}"
    const val HOUSE_DETAIL = "house/{houseId}"
    const val EVENT_DETAIL = "event/{eventId}"
    const val EVENT_HUB = "event_hub/{eventKey}"
    const val WORKSHOP_DETAIL = "workshop/{workshopId}"
    const val SOCIAL_SPACE = "social_space/{sectionType}/{sectionId}?tab={tab}"

    fun bandDetail(pathId: String) = "band_detail/${Uri.encode(pathId)}"
    fun orgDetail(orgId: String) = "org/${Uri.encode(orgId)}"
    fun positionDetail(posKey: String) = "position/${Uri.encode(posKey)}"
    fun chatHub(roomId: String = "") =
        if (roomId.isBlank()) "chat_hub?roomId=" else "chat_hub?roomId=${Uri.encode(roomId)}"
    fun instrument(catId: String) = "instrument/${Uri.encode(catId)}"
    fun artist(artistId: String) = "artist/${Uri.encode(artistId)}"
    fun communityGroup(groupId: String) = "community_group/${Uri.encode(groupId)}"
    fun store(storeId: String) = "store/${Uri.encode(storeId)}"
    fun arcSub(subId: String) = "arc_sub/${Uri.encode(subId)}"
    fun arcCore(sectionId: String) = "arc_core/${Uri.encode(sectionId)}"
    fun btmoSubPage(subPageKey: String) = "btmo_subpage/${Uri.encode(subPageKey)}"
    fun venue(venueId: String) = "venue/${Uri.encode(venueId)}"
    fun musicHall(hallId: String) = "music_hall/${Uri.encode(hallId)}"
    fun musicHallLive(
        hallId: String,
        liveId: String,
        isHost: Boolean = false,
        skipEntry: Boolean = false
    ) = "music_hall/${Uri.encode(hallId)}/live/${Uri.encode(liveId)}?isHost=$isHost&skipEntry=$skipEntry"
    fun liveVideoRoom(roomId: String) = "live_video_room/${Uri.encode(roomId)}"
    fun video(mediaId: String) = "video/${Uri.encode(mediaId)}"
    fun campaign(campaignId: String) = "campaign/${Uri.encode(campaignId)}"
    fun customCategory(catId: String) = "custom_category/${Uri.encode(catId)}"
    fun product(productId: String) = "product/${Uri.encode(productId)}"
    fun house(houseId: String) = "house/${Uri.encode(houseId)}"
    fun event(eventId: String) = "event/${Uri.encode(eventId)}"
    fun eventHub(eventKey: String) = "event_hub/${Uri.encode(eventKey)}"
    fun performances(
        tab: String = "HALL",
        openMembership: Boolean = false,
        clubTarget: String = ""
    ): String {
        val cleanTab = tab.ifBlank { "HALL" }.uppercase()
        val cleanClubTarget = clubTarget.trim().uppercase()
        return if (!openMembership && cleanClubTarget.isEmpty() && cleanTab == "HALL") {
            PERFORMANCES
        } else {
            "performances?tab=${Uri.encode(cleanTab)}&openMembership=$openMembership&clubTarget=${Uri.encode(cleanClubTarget)}"
        }
    }
    fun programs(tab: Int = 0) = if (tab <= 0) PROGRAMS else "programs?tab=$tab"
    fun smartMembership(category: String = "", showResults: Boolean = false): String {
        val cleanCat = category.trim().uppercase()
        return "smart_membership?category=${Uri.encode(cleanCat)}&showResults=$showResults"
    }
    fun workshop(workshopId: String) = "workshop/${Uri.encode(workshopId)}"
    fun socialSpace(sectionType: String, sectionId: String, tab: String = "PUBLIC_CHAT"): String {
        val cleanType = sectionType.trim().uppercase().ifBlank { "CLUB" }
        val cleanTab = tab.trim().uppercase().ifBlank { "PUBLIC_CHAT" }
        return "social_space/${Uri.encode(cleanType)}/${Uri.encode(sectionId.trim())}?tab=${Uri.encode(cleanTab)}"
    }
}

private fun defaultVisitorSession(): PortalAuthSession = PortalAuthSession(
    authenticated = false,
    audience = AuthAudience.VISITOR,
    userId = "visitor",
    displayName = "",
    role = UserRole.GUEST,
    roleLabel = UserRole.GUEST.persianLabel,
    position = UserPosition.PUBLIC
)

@Composable
fun BetmoRootApp(
    initialNotificationRouteKey: String? = null,
    onConsumeNotificationRouteKey: () -> Unit = {},
    initialNotificationPayload: NotificationLaunchPayload? = null,
    onConsumeNotificationPayload: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferencesRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    val reduceMotion by preferencesRepo.reduceMotion.collectAsStateWithLifecycle(initialValue = false)
    val savedThemeJson by preferencesRepo.savedCardThemeConfigJson.collectAsStateWithLifecycle(initialValue = "")
    val rootCardThemeConfig by androidx.compose.runtime.produceState(
        initialValue = MokCardThemeConfig(),
        key1 = savedThemeJson
    ) {
        value = if (savedThemeJson.isBlank()) {
            MokCardThemeConfig()
        } else {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                MokCardThemeConfig.fromRawJson(savedThemeJson) ?: MokCardThemeConfig()
            }
        }
    }
    val savedCmsJson by preferencesRepo.savedCmsConfigJson.collectAsStateWithLifecycle(initialValue = "")
    var liveCmsConfig by remember { mutableStateOf<MokCmsConfig?>(null) }
    val cachedCmsConfig by androidx.compose.runtime.produceState(
        initialValue = MokCmsConfig(),
        key1 = savedCmsJson
    ) {
        value = if (savedCmsJson.isBlank()) {
            MokCmsConfig()
        } else {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                MokCmsConfig.fromRawJson(savedCmsJson) ?: MokCmsConfig()
            }
        }
    }
    val rootCmsConfig = liveCmsConfig ?: cachedCmsConfig

    var showAuthScreen by rememberSaveable { mutableStateOf(false) }
    var authInitialRegisterMode by rememberSaveable { mutableStateOf(false) }
    var pendingRouteAfterAuth by rememberSaveable { mutableStateOf<String?>(null) }
    var portalSession by remember { mutableStateOf(defaultVisitorSession()) }
    var explicitSessionNonce by remember { mutableIntStateOf(0) }
    var pendingExplicitSession by remember { mutableStateOf<PortalAuthSession?>(null) }
    var pendingRecoveryBundle by remember { mutableStateOf<RecoveryVerificationBundle?>(null) }
    var cachedRegFormConfig by remember { mutableStateOf(SeedData.defaultRegistrationFormConfig) }

    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalMokCardThemeConfig provides rootCardThemeConfig,
        LocalMokCmsConfig provides rootCmsConfig
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BetmoMainPortal(
                initialExternalSession = portalSession,
                explicitSessionNonce = explicitSessionNonce,
                pendingExplicitSession = pendingExplicitSession,
                pendingRecoveryBundle = pendingRecoveryBundle,
                onConsumeExplicitSession = { pendingExplicitSession = null },
                onConsumeRecoveryBundle = { pendingRecoveryBundle = null },
                preferencesRepository = preferencesRepo,
                reduceMotion = reduceMotion,
                initialPendingRoute = pendingRouteAfterAuth,
                onConsumePendingRoute = { pendingRouteAfterAuth = null },
                initialNotificationRouteKey = initialNotificationRouteKey,
                onConsumeNotificationRouteKey = onConsumeNotificationRouteKey,
                initialNotificationPayload = initialNotificationPayload,
                onConsumeNotificationPayload = onConsumeNotificationPayload,
                onToggleReduceMotion = { enabled ->
                    scope.launch { preferencesRepo.setReduceMotion(enabled) }
                },
                onSessionUpdated = { portalSession = it },
                onCmsConfigUpdated = { liveCmsConfig = it },
                onRegistrationFormConfigLoaded = { cachedRegFormConfig = it },
                onOpenAuth = { registerMode, pendingRoute ->
                    authInitialRegisterMode = registerMode
                    pendingRouteAfterAuth = pendingRoute
                    showAuthScreen = true
                },
                onSignOut = {
                    val prevSession = portalSession
                    val guest = defaultVisitorSession()
                    portalSession = guest
                    pendingExplicitSession = guest
                    explicitSessionNonce++
                    scope.launch {
                        MokPushNotificationManager.unregisterDeviceForSession(
                            context = context.applicationContext,
                            session = prevSession,
                            prefs = preferencesRepo
                        )
                        preferencesRepo.clearSessionJson()
                    }
                    pendingRouteAfterAuth = null
                    authInitialRegisterMode = false
                    showAuthScreen = true
                }
            )

            if (showAuthScreen) {
                BackHandler {
                    pendingRouteAfterAuth = null
                    showAuthScreen = false
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = WarmWhite
                ) {
                    MokThemedScreenContainer(
                        componentId = "screen_auth",
                        sectionId = MokThemeSections.ACCESS,
                        defaultBackgroundColor = WarmWhite
                    ) {
                        AuthScreen(
                            organizations = SeedData.defaultOrganizations,
                            initialRegisterMode = authInitialRegisterMode,
                            registrationFormConfig = cachedRegFormConfig,
                            onAuthenticated = { session ->
                                portalSession = session
                                pendingExplicitSession = session
                                explicitSessionNonce++
                                showAuthScreen = false
                            },
                            onRecoveredBundle = { bundle ->
                                val sanitized = bundle.session
                                portalSession = sanitized
                                pendingRecoveryBundle = bundle
                                pendingExplicitSession = sanitized
                                explicitSessionNonce++
                                showAuthScreen = false
                            },
                            onContinueAsVisitor = {
                                if (!portalSession.authenticated) {
                                    portalSession = defaultVisitorSession()
                                }
                                pendingRouteAfterAuth = null
                                showAuthScreen = false
                            },
                            focusAdminSection = pendingRouteAfterAuth == BetmoRoutes.ADMIN,
                            onOpenStudentOnboarding = {
                                showAuthScreen = false
                                pendingRouteAfterAuth = BetmoRoutes.STUDENT_ONBOARDING
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BetmoMainPortal(
    initialExternalSession: PortalAuthSession,
    explicitSessionNonce: Int = 0,
    pendingExplicitSession: PortalAuthSession? = null,
    pendingRecoveryBundle: RecoveryVerificationBundle? = null,
    onConsumeExplicitSession: () -> Unit = {},
    onConsumeRecoveryBundle: () -> Unit = {},
    preferencesRepository: PreferencesRepository? = null,
    reduceMotion: Boolean = false,
    initialPendingRoute: String? = null,
    onConsumePendingRoute: () -> Unit = {},
    initialNotificationRouteKey: String? = null,
    onConsumeNotificationRouteKey: () -> Unit = {},
    initialNotificationPayload: NotificationLaunchPayload? = null,
    onConsumeNotificationPayload: () -> Unit = {},
    onToggleReduceMotion: (Boolean) -> Unit = {},
    onSessionUpdated: (PortalAuthSession) -> Unit,
    onCmsConfigUpdated: (MokCmsConfig) -> Unit = {},
    onRegistrationFormConfigLoaded: (RegistrationFormConfig) -> Unit = {},
    onOpenAuth: (registerMode: Boolean, pendingRoute: String?) -> Unit = { _, _ -> },
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: BetmoViewModel = viewModel(
        key = "mok_main_portal_vm",
        factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    ?: error("Application instance required")
                BetmoViewModel(
                    repository = BetmoRepository(app),
                    initialSession = initialExternalSession,
                    preferencesRepository = preferencesRepository,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshGlobalCmsTexts(force = false)
                    viewModel.refreshTeamForumAccess()
                    viewModel.checkAppUpdateFromServer(silent = true)
                }
                Lifecycle.Event.ON_STOP -> viewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.onAppForegroundChanged(true)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onAppForegroundChanged(false)
        }
    }

    LaunchedEffect(explicitSessionNonce) {
        if (explicitSessionNonce > 0) {
            val recoveryBundle = pendingRecoveryBundle
            if (recoveryBundle != null) {
                viewModel.applyRecoveredBundle(recoveryBundle)
                onConsumeRecoveryBundle()
                onConsumeExplicitSession()
            } else if (pendingExplicitSession != null) {
                viewModel.updateSession(pendingExplicitSession)
                onConsumeExplicitSession()
            }
        }
    }

    val portalSession by viewModel.portalSession.collectAsStateWithLifecycle()
    val activeAccountMode by viewModel.activeAccountMode.collectAsStateWithLifecycle()
    val savedMainAccountSession by viewModel.savedMainAccountSession.collectAsStateWithLifecycle()
    val isAccountSwitching by viewModel.isAccountSwitching.collectAsStateWithLifecycle()
    val accountSwitchError by viewModel.accountSwitchError.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val adminSession by viewModel.adminSession.collectAsStateWithLifecycle()
    val backendAdmins by viewModel.backendAdmins.collectAsStateWithLifecycle()
    val organizations by viewModel.organizations.collectAsStateWithLifecycle()
    val orgMemberships by viewModel.orgMemberships.collectAsStateWithLifecycle()
    val floors by viewModel.floors.collectAsStateWithLifecycle()
    val positionsConfig by viewModel.positionsConfig.collectAsStateWithLifecycle()
    val socialLinks by viewModel.socialLinks.collectAsStateWithLifecycle()
    val houses by viewModel.houses.collectAsStateWithLifecycle()
    val clubs by viewModel.clubs.collectAsStateWithLifecycle()
    val chatRooms by viewModel.chatRooms.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val groupProductions by viewModel.groupProductions.collectAsStateWithLifecycle()
    val activePosition by viewModel.activePosition.collectAsStateWithLifecycle()
    val activeOrganizationId by viewModel.activeOrganizationId.collectAsStateWithLifecycle()
    val selectedHouseId by viewModel.selectedHouseId.collectAsStateWithLifecycle()
    val joinedClubIds by viewModel.joinedClubIds.collectAsStateWithLifecycle()
    val breadcrumbs by viewModel.breadcrumbs.collectAsStateWithLifecycle()
    val showPublicRedirectDialog by viewModel.showPublicRedirectDialog.collectAsStateWithLifecycle()
    val hasVerifiedSpecializedAccess by viewModel.hasVerifiedSpecializedAccess.collectAsStateWithLifecycle()
    val selectedBandPath by viewModel.selectedBandPath.collectAsStateWithLifecycle()
    val musicClinicDraft by viewModel.musicClinicDraft.collectAsStateWithLifecycle()

    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    val mediaItems by viewModel.mediaItems.collectAsStateWithLifecycle()
    val externalLinks by viewModel.externalLinks.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val workshops by viewModel.workshops.collectAsStateWithLifecycle()
    val appStructure by viewModel.appStructure.collectAsStateWithLifecycle()
    var dynamicNodeStack by remember { mutableStateOf<List<com.example.data.model.AppStructureNode>>(emptyList()) }
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val venues by viewModel.venues.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val stores by viewModel.stores.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val supportTickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val ticketMessages by viewModel.ticketMessages.collectAsStateWithLifecycle()
    val ticketVoiceUploading by viewModel.ticketVoiceUploading.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val hasMoreNotifications by viewModel.hasMoreNotifications.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    var selectedUpdateNotification by remember { mutableStateOf<AppNotification?>(null) }
    var pendingLaunchNotificationId by remember { mutableStateOf<String?>(null) }
    val newsPosts by viewModel.newsPosts.collectAsStateWithLifecycle()
    val newsComments by viewModel.newsComments.collectAsStateWithLifecycle()
    val likedNewsIds by viewModel.likedNewsIds.collectAsStateWithLifecycle()
    val bookmarkedNewsIds by viewModel.bookmarkedNewsIds.collectAsStateWithLifecycle()
    val ounBaManConfig by viewModel.ounBaManConfig.collectAsStateWithLifecycle()
    val registrationFormConfig by viewModel.registrationFormConfig.collectAsStateWithLifecycle()
    val internalBanners by viewModel.internalBanners.collectAsStateWithLifecycle()
    val bargRizanEntries by viewModel.bargRizanEntries.collectAsStateWithLifecycle()
    val bargRizanComments by viewModel.bargRizanComments.collectAsStateWithLifecycle()
    val likedBargRizanIds by viewModel.likedBargRizanIds.collectAsStateWithLifecycle()
    val bargRizanUserReactions by viewModel.bargRizanUserReactions.collectAsStateWithLifecycle()
    val notableMembers by viewModel.notableMembers.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val chatUploadState by viewModel.chatUploadState.collectAsStateWithLifecycle()
    val managedUsers by viewModel.managedUsers.collectAsStateWithLifecycle()
    val contactSettings by viewModel.contactSettings.collectAsStateWithLifecycle()
    val requests by viewModel.requests.collectAsStateWithLifecycle()
    val myServerRequests by viewModel.myServerRequests.collectAsStateWithLifecycle()
    val myServerRequestsLoading by viewModel.myServerRequestsLoading.collectAsStateWithLifecycle()
    val personalPinState by viewModel.personalPinState.collectAsStateWithLifecycle()
    val myServerRequestsError by viewModel.myServerRequestsError.collectAsStateWithLifecycle()
    val eventTimers by viewModel.eventTimers.collectAsStateWithLifecycle()
    val eventCategories by viewModel.eventCategories.collectAsStateWithLifecycle()
    val homeEventsDisplayConfig by viewModel.homeEventsDisplayConfig.collectAsStateWithLifecycle()
    val freeThinkingChairs by viewModel.freeThinkingChairs.collectAsStateWithLifecycle()
    val chairRegistrations by viewModel.chairRegistrations.collectAsStateWithLifecycle()
    val chairPollVotes by viewModel.chairPollVotes.collectAsStateWithLifecycle()
    val chairMetaConfigs by viewModel.chairMetaConfigs.collectAsStateWithLifecycle()
    val clubPublicPrograms by viewModel.clubPublicPrograms.collectAsStateWithLifecycle()
    val clinicProblems by viewModel.clinicProblems.collectAsStateWithLifecycle()
    val houseSubscriptionConfigs by viewModel.houseSubscriptionConfigs.collectAsStateWithLifecycle()
    val clubSubscriptionConfigs by viewModel.clubSubscriptionConfigs.collectAsStateWithLifecycle()
    val spaceMemberships by viewModel.spaceMemberships.collectAsStateWithLifecycle()
    val clubExecutiveRequests by viewModel.clubExecutiveRequests.collectAsStateWithLifecycle()
    val btmoShowcaseConfig by viewModel.btmoShowcaseConfig.collectAsStateWithLifecycle()
    val bargRizanVideos by viewModel.bargRizanVideos.collectAsStateWithLifecycle()
    val eventBannerConfigs by viewModel.eventBannerConfigs.collectAsStateWithLifecycle()
    val eventCalendarEntries by viewModel.eventCalendarEntries.collectAsStateWithLifecycle()
    val debateTopicConfig by viewModel.debateTopicConfig.collectAsStateWithLifecycle()
    val debateParticipants by viewModel.debateParticipants.collectAsStateWithLifecycle()
    val ounBaManViewpoints by viewModel.ounBaManViewpoints.collectAsStateWithLifecycle()
    val ounBaManNeeds by viewModel.ounBaManNeeds.collectAsStateWithLifecycle()
    val ounBaManSnapshot by viewModel.ounBaManSnapshot.collectAsStateWithLifecycle()
    val ounBaManLoading by viewModel.ounBaManLoading.collectAsStateWithLifecycle()
    val ounBaManSubmitting by viewModel.ounBaManSubmitting.collectAsStateWithLifecycle()
    val ounBaManError by viewModel.ounBaManError.collectAsStateWithLifecycle()
    val eventRegistrations by viewModel.eventRegistrations.collectAsStateWithLifecycle()
    val smartMembershipProfile by viewModel.smartMembershipProfile.collectAsStateWithLifecycle()
    val cardThemeConfig by viewModel.cardThemeConfig.collectAsStateWithLifecycle()
    val cmsConfig by viewModel.cmsConfig.collectAsStateWithLifecycle()
    val cmsSyncState by viewModel.cmsSyncState.collectAsStateWithLifecycle()
    LaunchedEffect(cmsConfig) {
        onCmsConfigUpdated(cmsConfig)
    }
    val smartTrebleClefConfig by viewModel.smartTrebleClefConfig.collectAsStateWithLifecycle()
    val activeEnsemblesConfig by viewModel.activeEnsemblesConfig.collectAsStateWithLifecycle()
    val appUpdateEvaluation by viewModel.appUpdateEvaluation.collectAsStateWithLifecycle()
    val appUpdateChecking by viewModel.appUpdateChecking.collectAsStateWithLifecycle()
    val latestReleaseManifest by viewModel.latestReleaseManifest.collectAsStateWithLifecycle()
    val releaseDownloadProgress by viewModel.releaseDownloadProgress.collectAsStateWithLifecycle()
    val btmoPublicOverview by viewModel.btmoPublicOverview.collectAsStateWithLifecycle()
    val btmoUserStatus by viewModel.btmoUserStatus.collectAsStateWithLifecycle()
    val btmoSubmitting by viewModel.btmoSubmitting.collectAsStateWithLifecycle()
    val btmoMembershipGate by viewModel.btmoMembershipGate.collectAsStateWithLifecycle()
    val myPerformerApplications by viewModel.myPerformerApplications.collectAsStateWithLifecycle()
    val pendingBtmoReturnRoute by viewModel.pendingBtmoReturnRoute.collectAsStateWithLifecycle()
    val pendingBtmoReturnLabel by viewModel.pendingBtmoReturnLabel.collectAsStateWithLifecycle()
    var inlineCmsEditMode by rememberSaveable { mutableStateOf(false) }
    var activeCmsEditTarget by remember { mutableStateOf<MokCmsEditableTarget?>(null) }
    var showCmsScreenInspector by remember { mutableStateOf(false) }
    var pendingCmsEdits by remember {
        mutableStateOf<Map<String, Triple<MokCmsEditableTarget, Map<String, String>, Boolean?>>>(emptyMap())
    }
    var isSavingGlobalCms by remember { mutableStateOf(false) }
    var showUnsavedCmsExitDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.refreshGlobalCmsTexts()
    }
    val flushPendingCmsEdits: (Boolean) -> Unit = { exitAfterSave ->
        val entries = pendingCmsEdits.entries.toList()
        if (entries.isEmpty()) {
            if (exitAfterSave) inlineCmsEditMode = false
        } else {
            isSavingGlobalCms = true
            var remaining = entries.size
            var failureCount = 0
            val succeededIds = mutableSetOf<String>()
            entries.forEach { (componentId, triple) ->
                val (t, vals, hiddenFlag) = triple
                viewModel.saveCmsElementServer(
                    target = t,
                    fieldValues = vals,
                    isHidden = hiddenFlag,
                    restoreAll = false,
                    onDone = { res ->
                        if (res.isSuccess) {
                            succeededIds.add(componentId)
                        } else {
                            failureCount += 1
                        }
                        remaining -= 1
                        if (remaining == 0) {
                            isSavingGlobalCms = false
                            if (succeededIds.isNotEmpty()) {
                                pendingCmsEdits = pendingCmsEdits.filterKeys { it !in succeededIds }
                            }
                            if (failureCount == 0) {
                                pendingCmsEdits = emptyMap()
                                android.widget.Toast.makeText(
                                    context,
                                    "تمام تغییرات با موفقیت در سرور ذخیره شد.",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                                if (exitAfterSave) inlineCmsEditMode = false
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "$failureCount تغییر در سرور ذخیره نشد و در صف باقی ماند؛ لطفاً اتصال را بررسی کنید.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                )
            }
        }
    }
    val chatModerationState by viewModel.chatModerationState.collectAsStateWithLifecycle()
    val onlinePresenceUsers by viewModel.onlinePresenceUsers.collectAsStateWithLifecycle()
    val teamForumAuthorizedUserIds by viewModel.teamForumAuthorizedUserIds.collectAsStateWithLifecycle()
    val teamForumAccessStatus by viewModel.teamForumAccessStatus.collectAsStateWithLifecycle()
    val teamForumCanManage by viewModel.teamForumCanManage.collectAsStateWithLifecycle()
    val teamForumMembers by viewModel.teamForumMembers.collectAsStateWithLifecycle()
    val teamForumLookupResults by viewModel.teamForumLookupResults.collectAsStateWithLifecycle()
    val teamForumLookupLoading by viewModel.teamForumLookupLoading.collectAsStateWithLifecycle()
    val teamForumLookupError by viewModel.teamForumLookupError.collectAsStateWithLifecycle()
    val chatRoomHasMore by viewModel.chatRoomHasMore.collectAsStateWithLifecycle()
    val hallMediaConfigs by viewModel.hallMediaConfigs.collectAsStateWithLifecycle()
    val profilePhotoUploadState by viewModel.profilePhotoUploadState.collectAsStateWithLifecycle()
    val myUnifiedMemberships by viewModel.myUnifiedMemberships.collectAsStateWithLifecycle()
    val unifiedMembershipLoading by viewModel.unifiedMembershipLoading.collectAsStateWithLifecycle()
    val unifiedMembershipSubmitting by viewModel.unifiedMembershipSubmitting.collectAsStateWithLifecycle()
    val publicMemberProfileState by viewModel.publicMemberProfileState.collectAsStateWithLifecycle()
    val chatConnectionStatus by viewModel.chatConnectionStatus.collectAsStateWithLifecycle()
    val chatOnlineCountByRoom by viewModel.chatOnlineCountByRoom.collectAsStateWithLifecycle()
    val typingIndicatorsByRoom by viewModel.typingIndicatorsByRoom.collectAsStateWithLifecycle()
    val chatAppearancePreferences by viewModel.chatAppearancePreferences.collectAsStateWithLifecycle()
    val pinnedChatRoomIds by viewModel.pinnedChatRoomIds.collectAsStateWithLifecycle()
    val pinnedChatMessageByRoom by viewModel.pinnedChatMessageByRoom.collectAsStateWithLifecycle()
    val stagedCustomChatBackgroundUrl by viewModel.stagedCustomChatBackgroundUrl.collectAsStateWithLifecycle()
    val chatUploadConfig by viewModel.chatUploadConfig.collectAsStateWithLifecycle()
    val pendingChatUploads by viewModel.pendingChatUploads.collectAsStateWithLifecycle()
    val stagedChatAttachments by viewModel.stagedChatAttachments.collectAsStateWithLifecycle()
    val composerLinkPreview by viewModel.composerLinkPreview.collectAsStateWithLifecycle()
    val sectionMemberships by viewModel.sectionMemberships.collectAsStateWithLifecycle()
    val audioRooms by viewModel.audioRooms.collectAsStateWithLifecycle()
    val activeAudioRoom by viewModel.activeAudioRoom.collectAsStateWithLifecycle()
    val audioConnectionState by viewModel.audioRoomConnectionState.collectAsStateWithLifecycle()
    val audioSpeakerphoneOn by viewModel.audioSpeakerphoneOn.collectAsStateWithLifecycle()
    val audioServerWarning by viewModel.audioServerWarning.collectAsStateWithLifecycle()
    val bargRizanVideoSort by viewModel.bargRizanVideoSort.collectAsStateWithLifecycle()
    val bargRizanHasMoreVideos by viewModel.bargRizanHasMoreVideos.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    LaunchedEffect(portalSession) {
        onSessionUpdated(portalSession)
    }

    LaunchedEffect(
        portalSession.authenticated,
        portalSession.userId,
        portalSession.token,
        portalSession.role,
        portalSession.isRevoked
    ) {
        viewModel.refreshTeamForumAccess()
    }

    LaunchedEffect(registrationFormConfig) {
        onRegistrationFormConfigLoaded(registrationFormConfig)
    }

    // Immediate non-skippable password rotation lock for Bootstrap Admin (`admin/admin`)
    if (portalSession.isAdminSession && portalSession.mustChangePassword) {
        CompositionLocalProvider(
            LocalMokCardThemeConfig provides cardThemeConfig,
            LocalMokCmsConfig provides cmsConfig,
            LocalMokSectionId provides MokThemeSections.ADMIN
        ) {
            MokThemedScreenContainer(
                componentId = "screen_force_change_password",
                sectionId = MokThemeSections.ADMIN,
                defaultBackgroundColor = LuxuryBlack
            ) {
                ForceChangePasswordScreen(
                    username = portalSession.username,
                    isLoading = adminSession.isLoading,
                    errorMessage = adminSession.errorMessage,
                    onSubmitNewPassword = { newPass, confirmPass ->
                        viewModel.changeAdminPassword(newPass, confirmPass)
                    }
                )
            }
        }
        return
    }

    val currentRole = portalSession.role
    val currentUserName = if (portalSession.authenticated) {
        portalSession.displayName
            .takeIf { it.isNotBlank() && it != "مهمان MOK" }
            ?: portalSession.username.takeIf { it.isNotBlank() && it != "مهمان MOK" }.orEmpty()
    } else {
        ""
    }
    val isEditor = portalSession.isAdminSession && !portalSession.mustChangePassword
    val canAccessTeamForum = MokAccessPolicy.canAccessTeamForum(
        session = portalSession,
        authorizedUserIds = teamForumAuthorizedUserIds,
        serverAccessStatus = teamForumAccessStatus
    ) is AccessCheckResult.Allowed
    val snackbarHostState = remember { SnackbarHostState() }
    var inAppBrowserTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showElevatorModal by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showGuestAuthDialog by remember { mutableStateOf(false) }
    var pendingAuthRoute by remember { mutableStateOf<String?>(null) }
    var clubChatBlockedNotice by remember { mutableStateOf<String?>(null) }
    var showCreateOrgDialog by remember { mutableStateOf(false) }
    var showTrebleClefControlDialog by remember { mutableStateOf(false) }
    var showTrebleClefNoticeDialog by remember { mutableStateOf(false) }
    var trebleClefSaveError by remember { mutableStateOf<String?>(null) }
    val canManageSmartTrebleClef = viewModel.canManageSmartTrebleClef(portalSession)

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(errorMessage) {
        val msg = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearError()
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val rawCurrentRoute = backStackEntry?.destination?.route ?: BetmoRoutes.ACCESS
    val currentRoute = when (rawCurrentRoute) {
        BetmoRoutes.PROGRAMS_PATTERN -> BetmoRoutes.PROGRAMS
        BetmoRoutes.PERFORMANCES_PATTERN -> BetmoRoutes.PERFORMANCES
        BetmoRoutes.SMART_MEMBERSHIP_PATTERN -> BetmoRoutes.SMART_MEMBERSHIP
        else -> rawCurrentRoute
    }
    val isAccessHome = currentRoute == BetmoRoutes.ACCESS
    val isMusicHallLive = currentRoute == BetmoRoutes.MUSIC_HALL_LIVE
    var isLiveFullscreen by remember { mutableStateOf(false) }
    val hideAppChrome = isAccessHome || isMusicHallLive || isLiveFullscreen
    LaunchedEffect(isMusicHallLive) {
        if (!isMusicHallLive) isLiveFullscreen = false
    }
    LaunchedEffect(portalSession.authenticated, portalSession.userId, currentRoute) {
        if (portalSession.authenticated && currentRoute in setOf(
                BetmoRoutes.COMMUNITY,
                BetmoRoutes.ORG_TRACKS,
                BetmoRoutes.CHAT_HUB,
                BetmoRoutes.ADMIN
            )
        ) {
            viewModel.refreshTeamForumAccess()
        }
    }
    LaunchedEffect(portalSession.authenticated, portalSession.userId, currentRoute) {
        if (!portalSession.authenticated) return@LaunchedEffect
        while (true) {
            val activeRoomId = if (currentRoute == BetmoRoutes.CHAT_HUB) {
                Uri.decode(backStackEntry?.arguments?.getString("roomId").orEmpty())
            } else {
                ""
            }
            viewModel.sendPresenceHeartbeat(activeRoomId)
            viewModel.refreshOnlinePresence()
            kotlinx.coroutines.delay(45_000L)
        }
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    if (drawerState.isOpen) {
        BackHandler {
            scope.launch { drawerState.close() }
        }
    }

    val navigateToAccess: () -> Unit = {
        val popped = navController.popBackStack(BetmoRoutes.ACCESS, inclusive = false)
        if (!popped && currentRoute != BetmoRoutes.ACCESS) {
            navController.navigate(BetmoRoutes.ACCESS) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                    saveState = false
                }
                launchSingleTop = true
                restoreState = false
            }
        }
    }

    val navigateToMainTab: (String) -> Unit = { targetRoute ->
        if (targetRoute == BetmoRoutes.ACCESS) {
            navigateToAccess()
        } else {
            val targetPattern = when (targetRoute) {
                BetmoRoutes.PROGRAMS -> BetmoRoutes.PROGRAMS_PATTERN
                BetmoRoutes.PERFORMANCES -> BetmoRoutes.PERFORMANCES_PATTERN
                BetmoRoutes.SMART_MEMBERSHIP -> BetmoRoutes.SMART_MEMBERSHIP_PATTERN
                else -> targetRoute
            }
            val poppedToExisting = navController.popBackStack(targetPattern, inclusive = false)
            if (!poppedToExisting && currentRoute != targetRoute) {
                navController.navigate(targetRoute) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        inclusive = false
                        saveState = false
                    }
                    launchSingleTop = true
                    restoreState = false
                }
            }
        }
    }

    val openAdminPanelOrAuth: () -> Unit = {
        if (isEditor) {
            navController.navigate(BetmoRoutes.ADMIN) { launchSingleTop = true }
        } else if (portalSession.authenticated) {
            scope.launch {
                snackbarHostState.showSnackbar("شما مجوز دسترسی به این بخش را ندارید.")
            }
        } else {
            onOpenAuth(false, BetmoRoutes.ADMIN)
        }
    }

    val mainMenuItems = remember(categories) {
        val fromRepo = categories.filter {
            it.sectionType == "MAIN_MENU" &&
                it.active &&
                it.slug != "arc-music" &&
                it.id != "menu_arc_music" &&
                it.slug != "music-services" &&
                it.id != "menu_music_services" &&
                !it.title.contains("آرک موسیقی") &&
                !it.title.contains("مراکز خدمات")
        }
        val bySlug = fromRepo.associateBy { it.slug }
        SeedData.mainMenuCategories.map { seed ->
            val raw = bySlug[seed.slug] ?: seed
            if (raw.slug == "stores" || raw.id == "menu_stores") {
                if (raw.title.contains("فروشگاه") || raw.title.isBlank()) {
                    raw.copy(
                        title = "نمایشگاه موسیقی",
                        description = "معرفی نمایشگاه‌های ساز، کتاب، اکسسوری مرتبط با موسیقی و نقاشی روی سازها"
                    )
                } else raw
            } else {
                raw
            }
        }
    }

    val navigateWithSpecializedCheck: (String) -> Unit = { route ->
        if (!viewModel.checkSpecializedAccessAndPromptIfPublic()) {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    var isSavingTrebleClef by remember { mutableStateOf(false) }
    val navigateToTrebleClefDestination: (TrebleClefDestination) -> Unit = { dest ->
        when (dest) {
            TrebleClefDestination.FREE_THINKING_CHAIRS ->
                navController.navigate(BetmoRoutes.eventHub(MokEventKey.FREE_THINKING_CHAIRS.key)) { launchSingleTop = true }
            TrebleClefDestination.OUN_BA_MAN ->
                navController.navigate(BetmoRoutes.eventHub(MokEventKey.OUN_BA_MAN.key)) { launchSingleTop = true }
            TrebleClefDestination.NO_WINNER_CONTEST ->
                navController.navigate(BetmoRoutes.eventHub(MokEventKey.NO_WINNER_CONTEST.key)) { launchSingleTop = true }
            TrebleClefDestination.MUSIC_NIGHTS ->
                navController.navigate(BetmoRoutes.eventHub(MokEventKey.MUSIC_NIGHTS.key)) { launchSingleTop = true }
            TrebleClefDestination.EVENTS ->
                navController.navigate(BetmoRoutes.programs(0)) { launchSingleTop = true }
            TrebleClefDestination.PANJEREH ->
                navController.navigate(BetmoRoutes.eventHub(MokEventKey.PANJEREH.key)) { launchSingleTop = true }
            TrebleClefDestination.WORKSHOPS ->
                navController.navigate(BetmoRoutes.programs(1)) { launchSingleTop = true }
            TrebleClefDestination.BARG_RIZAN ->
                navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
            TrebleClefDestination.HALL ->
                navController.navigate(BetmoRoutes.performances("HALL")) { launchSingleTop = true }
        }
    }

    val navigateToElevatorFloorKey: (String) -> Unit = { rawKey ->
        val trimmedKey = rawKey.trim()
        if (trimmedKey.startsWith("HALL_DETAIL:", ignoreCase = true)) {
            val targetHallId = trimmedKey.substringAfter(":").trim()
            if (targetHallId.isNotBlank()) {
                navController.navigate(BetmoRoutes.musicHall(targetHallId)) { launchSingleTop = true }
            } else {
                navController.navigate(BetmoRoutes.performances("HALL")) { launchSingleTop = true }
            }
        } else when (trimmedKey.uppercase()) {
            "ACCESS", "HOME", "QUICK_ACCESS" -> navigateToAccess()
            "LANDING" -> navController.navigate(BetmoRoutes.LANDING) { launchSingleTop = true }
            "PERFORMANCES", "PERFORMANCES_HALL" -> navController.navigate(BetmoRoutes.performances("HALL")) { launchSingleTop = true }
            "PERFORMANCES_CLUB" -> navController.navigate(BetmoRoutes.performances("CLUB")) { launchSingleTop = true }
            "PERFORMANCES_HOUSE" -> navController.navigate(BetmoRoutes.performances("HOUSE")) { launchSingleTop = true }
            "SARAYE_NAVAZANDEGAN" -> navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
            "CLUBS" -> navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
            "COMMUNITY" -> navController.navigate(BetmoRoutes.COMMUNITY) { launchSingleTop = true }
            "ORG_TRACKS" -> navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
            "SECTOR_STUDENT" -> navController.navigate(BetmoRoutes.SECTOR_STUDENT) { launchSingleTop = true }
            "SECTOR_UNIVERSITY" -> navController.navigate(BetmoRoutes.SECTOR_UNIVERSITY) { launchSingleTop = true }
            "AZAD_KANOON" -> navController.navigate(BetmoRoutes.AZAD_KANOON) { launchSingleTop = true }
            "SECTOR_CIVIC" -> navController.navigate(BetmoRoutes.SECTOR_CIVIC) { launchSingleTop = true }
            "SECTOR_MUSICIANS" -> navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
            "SECTOR_INDEPENDENT" -> navController.navigate(BetmoRoutes.SECTOR_INDEPENDENT) { launchSingleTop = true }
            "POSITIONS" -> navController.navigate(BetmoRoutes.POSITIONS) { launchSingleTop = true }
            "ABOUT_BTMO" -> navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
            "ANGELS_SKILL_CENTER" -> navController.navigate(BetmoRoutes.ANGELS_SKILL_CENTER) { launchSingleTop = true }
            "BARG_RIZAN" -> navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
            "PROGRAMS" -> navigateToMainTab(BetmoRoutes.PROGRAMS)
            "CAMPAIGNS" -> navController.navigate(BetmoRoutes.CAMPAIGNS) { launchSingleTop = true }
            "STORES", "MUSIC_SERVICES" -> navController.navigate(BetmoRoutes.STORES) { launchSingleTop = true }
            "ARC_MUSIC" -> navController.navigate(BetmoRoutes.ARC_MUSIC) { launchSingleTop = true }
            "CHAT_HUB" -> navigateWithSpecializedCheck(BetmoRoutes.chatHub())
            "AMBASSADOR_PORTAL" -> navController.navigate(BetmoRoutes.AMBASSADOR_PORTAL) { launchSingleTop = true }
            "ATLAS_PORTAL" -> navController.navigate(BetmoRoutes.ATLAS_PORTAL) { launchSingleTop = true }
            "COLORFUL_PORTALS" -> navController.navigate(BetmoRoutes.COLORFUL_PORTALS) { launchSingleTop = true }
            "GOLDEN_ANGELS_PORTAL" -> navController.navigate(BetmoRoutes.GOLDEN_ANGELS_PORTAL) { launchSingleTop = true }
            "OUN_BA_MAN" -> navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
            "TALENT_PLAN" -> navController.navigate(BetmoRoutes.TALENT_PLAN) { launchSingleTop = true }
            "SUPPORT_TICKETS" -> navController.navigate(BetmoRoutes.SUPPORT_TICKETS) { launchSingleTop = true }
            "NOTIFICATIONS" -> navController.navigate(BetmoRoutes.NOTIFICATIONS) { launchSingleTop = true }
            "NEWS" -> navController.navigate(BetmoRoutes.NEWS) { launchSingleTop = true }
            "BAND" -> navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
            "ACTIVE_ENSEMBLES" -> navController.navigate(BetmoRoutes.ACTIVE_ENSEMBLES) { launchSingleTop = true }
            "SUGGESTIONS" -> navController.navigate(BetmoRoutes.SUGGESTIONS) { launchSingleTop = true }
            "NOTABLE_MEMBERS" -> navController.navigate(BetmoRoutes.NOTABLE_MEMBERS) { launchSingleTop = true }
            "CONTACT" -> navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
            "PROFILE" -> navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
            "PAYKARHA" -> navController.navigate(BetmoRoutes.PAYKARHA) { launchSingleTop = true }
            "MUSIC_EDUCATION" -> navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
            "CLINIC_MUSIC" -> navController.navigate(BetmoRoutes.CLINIC_MUSIC) { launchSingleTop = true }
            "STUDENT_ONBOARDING" -> navController.navigate(BetmoRoutes.STUDENT_ONBOARDING) { launchSingleTop = true }
            "CHAIRS" -> navController.navigate(BetmoRoutes.CHAIRS) { launchSingleTop = true }
            "ADMIN" -> openAdminPanelOrAuth()
            else -> navigateToAccess()
        }
    }

    LaunchedEffect(initialPendingRoute, isEditor, portalSession.authenticated) {
        val target = initialPendingRoute
        if (!target.isNullOrBlank()) {
            if (target == BetmoRoutes.ADMIN || target.equals("ADMIN", ignoreCase = true)) {
                if (isEditor) {
                    navController.navigate(BetmoRoutes.ADMIN) { launchSingleTop = true }
                    onConsumePendingRoute()
                } else if (portalSession.authenticated) {
                    onConsumePendingRoute()
                    snackbarHostState.showSnackbar("شما مجوز دسترسی به این بخش را ندارید.")
                }
            } else {
                when (target) {
                    BetmoRoutes.ACCESS -> navigateToAccess()
                    BetmoRoutes.PROFILE,
                    BetmoRoutes.CLUBS,
                    BetmoRoutes.PROGRAMS,
                    BetmoRoutes.PERFORMANCES,
                    BetmoRoutes.BAND,
                    BetmoRoutes.ACTIVE_ENSEMBLES,
                    BetmoRoutes.COMMUNITY,
                    BetmoRoutes.STORES,
                    BetmoRoutes.PAYKARHA,
                    BetmoRoutes.ABOUT_BTMO,
                    BetmoRoutes.ARC_MUSIC,
                    BetmoRoutes.CLINIC_MUSIC,
                    BetmoRoutes.STUDENT_ONBOARDING,
                    BetmoRoutes.CHAIRS,
                    BetmoRoutes.SECTOR_STUDENT -> {
                        if (target != currentRoute) {
                            navController.navigate(target) { launchSingleTop = true }
                        }
                    }
                    else -> navigateToElevatorFloorKey(target)
                }
                onConsumePendingRoute()
            }
        }
    }

    LaunchedEffect(initialNotificationPayload, initialNotificationRouteKey) {
        val payload = initialNotificationPayload ?: initialNotificationRouteKey?.takeIf { it.isNotBlank() }?.let {
            NotificationLaunchPayload(routeKey = it)
        }
        if (payload != null) {
            if (payload.notificationId.isNotBlank()) {
                viewModel.markNotificationRead(payload.notificationId)
                pendingLaunchNotificationId = payload.notificationId
            }
            val matched = notifications.firstOrNull { it.id == payload.notificationId }
                ?: payload.fallbackNotification
            if (matched?.isAppUpdate == true || payload.routeKey.equals("APP_UPDATE", ignoreCase = true)) {
                navigateToElevatorFloorKey("NOTIFICATIONS")
                if (matched != null) {
                    selectedUpdateNotification = matched
                }
            } else {
                navigateToElevatorFloorKey(payload.routeKey)
            }
            if (initialNotificationPayload != null) onConsumeNotificationPayload()
            if (initialNotificationRouteKey != null) onConsumeNotificationRouteKey()
        }
    }

    LaunchedEffect(notifications, pendingLaunchNotificationId) {
        val targetId = pendingLaunchNotificationId
        if (!targetId.isNullOrBlank()) {
            val matched = notifications.firstOrNull { it.id == targetId }
            if (matched != null) {
                if (matched.isAppUpdate) {
                    selectedUpdateNotification = matched
                }
                pendingLaunchNotificationId = null
            }
        }
    }

    LaunchedEffect(portalSession.authenticated, portalSession.token) {
        val prefs = preferencesRepository ?: return@LaunchedEffect
        if (portalSession.authenticated && portalSession.token.isNotBlank()) {
            MokPushNotificationManager.registerDeviceForSession(
                context = context.applicationContext,
                session = portalSession,
                prefs = prefs
            )
        }
    }

    LaunchedEffect(notifications, portalSession.userId) {
        val prefs = preferencesRepository ?: return@LaunchedEffect
        if (notifications.isNotEmpty()) {
            MokPushNotificationManager.showNotificationsIfNew(
                context = context.applicationContext,
                notifications = notifications,
                prefs = prefs,
                userId = portalSession.userId
            )
        }
    }

    val openMainSlug: (String) -> Unit = { slug ->
        val route = routeForMenuSlug(slug)
        if (route != null) {
            navigateToMainTab(route)
        } else {
            val cat = mainMenuItems.firstOrNull { it.slug == slug }
            if (cat != null) {
                navController.navigate(BetmoRoutes.customCategory(cat.id)) {
                    launchSingleTop = true
                }
            }
        }
    }

    val openExternalLink: (ExternalLink) -> Unit = { link ->
        if (!UrlUtils.isSafeWebUrl(link.url)) {
            scope.launch { snackbarHostState.showSnackbar("نشانی لینک معتبر نیست.") }
        } else if (link.openMode == "EXTERNAL") {
            UrlUtils.openExternalBrowser(context, link.url)
        } else {
            inAppBrowserTarget = link.title to link.url
        }
    }

    val openInAppUrl: (String, String) -> Unit = { title, url ->
        if (UrlUtils.isSafeWebUrl(url)) {
            inAppBrowserTarget = title to url
        } else {
            scope.launch { snackbarHostState.showSnackbar("نشانی لینک معتبر نیست.") }
        }
    }

    val screenTitle = remember(
        currentRoute,
        backStackEntry,
        categories,
        organizations,
        positionsConfig,
        artists,
        stores,
        venues,
        mediaItems,
        campaigns,
        products,
        events,
        workshops,
        houses,
        clubs
    ) {
        resolveScreenTitle(
            route = currentRoute,
            args = backStackEntry?.arguments,
            categories = categories,
            organizations = organizations,
            positions = positionsConfig,
            artists = artists,
            stores = stores,
            venues = venues,
            mediaItems = mediaItems,
            campaigns = campaigns,
            products = products,
            events = events,
            workshops = workshops,
            houses = houses,
            clubs = clubs
        )
    }

    val actualRoute = remember(currentRoute, backStackEntry) {
        resolveActualRoute(currentRoute, backStackEntry?.arguments)
    }

    LaunchedEffect(actualRoute, screenTitle) {
        val bcKey = if (currentRoute == BetmoRoutes.LANDING) "LANDING" else actualRoute
        viewModel.pushBreadcrumb(bcKey, screenTitle)
    }

    val activeSectionId = remember(currentRoute) {
        MokThemeSections.sectionIdForRoute(currentRoute)
    }
    val activeCmsScreenScope = remember(currentRoute) {
        com.example.ui.cms.resolveCmsScreenScope(currentRoute)
    }
    LaunchedEffect(activeCmsScreenScope) {
        com.example.ui.cms.MokCmsActiveTextRegistry.setScreen(activeCmsScreenScope)
    }
    val effectiveCmsConfig = remember(cmsConfig, pendingCmsEdits) {
        if (pendingCmsEdits.isEmpty()) {
            cmsConfig
        } else {
            var mergedTexts = cmsConfig.textOverrides
            var mergedVisibility = cmsConfig.visibilityOverrides
            pendingCmsEdits.values.forEach { (t, vals, hiddenFlag) ->
                vals.forEach { (k, v) ->
                    mergedTexts = mergedTexts + (k to v)
                }
                if (hiddenFlag != null) {
                    mergedVisibility = mergedVisibility + (
                        t.componentId to com.example.ui.cms.MokComponentVisibility(
                            isHidden = hiddenFlag
                        )
                    )
                }
            }
            cmsConfig.copy(textOverrides = mergedTexts, visibilityOverrides = mergedVisibility)
        }
    }

    CompositionLocalProvider(
        LocalOpenNewsAction provides {
            navController.navigate(BetmoRoutes.NEWS) { launchSingleTop = true }
        },
        LocalMokGlobalBannerData provides MokGlobalBannerData(
            eventTimers = eventTimers,
            onOpenCampaign = { cid ->
                navController.navigate(BetmoRoutes.campaign(cid)) { launchSingleTop = true }
            },
            onOpenAllCampaigns = {
                navController.navigate(BetmoRoutes.CAMPAIGNS) { launchSingleTop = true }
            }
        ),
        LocalMokCardThemeConfig provides cardThemeConfig,
        LocalMokCmsConfig provides effectiveCmsConfig,
        com.example.ui.components.LocalMokVideoPlaybackController provides viewModel.videoPlaybackController,
        com.example.ui.cms.LocalMokScreenScope provides activeCmsScreenScope,
        LocalMokCmsAdminEditor provides MokCmsAdminEditorController(
            canEditCms = viewModel.canManageCms(),
            inlineEditMode = inlineCmsEditMode && viewModel.canManageCms(),
            pendingCount = pendingCmsEdits.size,
            isSavingBatch = isSavingGlobalCms,
            onToggleInlineEditMode = {
                if (viewModel.canManageCms()) {
                    if (inlineCmsEditMode && pendingCmsEdits.isNotEmpty()) {
                        showUnsavedCmsExitDialog = true
                    } else {
                        inlineCmsEditMode = !inlineCmsEditMode
                    }
                }
            },
            onOpenTextEditor = { target ->
                if (viewModel.canManageCms()) {
                    activeCmsEditTarget = target
                }
            },
            onToggleVisibility = { componentId, titleFa ->
                if (viewModel.canManageCms()) {
                    val existing = pendingCmsEdits[componentId]
                    val currentlyHidden = existing?.third ?: (cmsConfig.visibilityOverrides[componentId]?.isHidden == true)
                    val nextHidden = !currentlyHidden
                    val target = existing?.first ?: com.example.ui.cms.MokCmsEditableTarget(
                        componentId = componentId,
                        titleFa = titleFa,
                        fields = emptyList(),
                        supportsVisibility = true
                    )
                    pendingCmsEdits = pendingCmsEdits + (componentId to Triple(target, existing?.second.orEmpty(), nextHidden))
                }
            },
            onSaveAllPending = { flushPendingCmsEdits(false) },
            onCancelPending = {
                if (pendingCmsEdits.isNotEmpty()) {
                    showUnsavedCmsExitDialog = true
                } else {
                    inlineCmsEditMode = false
                }
            },
            onOpenScreenInspector = {
                if (viewModel.canManageCms()) {
                    showCmsScreenInspector = true
                }
            },
            onRollbackText = { contentKey, onDone ->
                viewModel.rollbackCmsTextServer(contentKey = contentKey, onDone = onDone)
            }
        ),
        LocalMokSectionId provides activeSectionId,
        com.example.ui.components.LocalPortalSession provides portalSession
    ) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            val drawerSheetColors = rememberMokResolvedColors(
                componentId = "chrome_drawer_sheet",
                sectionId = MokThemeSections.ACCESS,
                defaultContainerColor = WarmWhite,
                defaultBackgroundColor = WarmWhite,
                defaultTitleColor = TextPrimary,
                defaultTextColor = TextPrimary,
                defaultIconColor = DarkBrown.copy(alpha = 0.72f),
                defaultSelectedColor = GoldLight.copy(alpha = 0.30f),
                defaultUnselectedColor = DarkBrown.copy(alpha = 0.72f)
            )
            val drawerContainerBg = if (drawerSheetColors.hasSurfaceOverride || drawerSheetColors.hasBackgroundOverride) {
                drawerSheetColors.containerColor
            } else {
                WarmWhite
            }
            val drawerGrad = drawerSheetColors.surfaceGradientBrush()
            val drawerItemColors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = if (drawerSheetColors.hasSelectedOverride) drawerSheetColors.selectedColor else GoldLight.copy(alpha = 0.30f),
                selectedIconColor = if (drawerSheetColors.hasTitleOverride || drawerSheetColors.hasTextOverride || drawerSheetColors.hasSurfaceOverride) drawerSheetColors.titleColor else DarkBrown,
                selectedTextColor = if (drawerSheetColors.hasTitleOverride || drawerSheetColors.hasTextOverride || drawerSheetColors.hasSurfaceOverride) drawerSheetColors.titleColor else DarkBrown,
                unselectedIconColor = if (drawerSheetColors.hasUnselectedOverride) drawerSheetColors.unselectedColor else if (drawerSheetColors.hasIconOverride || drawerSheetColors.hasSurfaceOverride) drawerSheetColors.iconTintColor else DarkBrown.copy(alpha = 0.72f),
                unselectedTextColor = if (drawerSheetColors.hasUnselectedOverride) drawerSheetColors.unselectedColor else if (drawerSheetColors.hasTextOverride || drawerSheetColors.hasSurfaceOverride) drawerSheetColors.primaryTextColor else DarkBrown
            )
            val drawerHeaderColors = rememberMokResolvedColors(
                componentId = "chrome_drawer_header",
                sectionId = MokThemeSections.ACCESS,
                defaultContainerColor = LuxuryBlack,
                defaultTitleColor = WarmWhite,
                defaultSubtitleColor = GoldLight,
                defaultBorderColor = GoldAccent,
                defaultIconColor = GoldLight
            )
            val drawerHeaderBg = if (drawerHeaderColors.hasSurfaceOverride || drawerHeaderColors.hasBackgroundOverride) drawerHeaderColors.containerColor else LuxuryBlack
            val drawerHeaderTitle = if (drawerHeaderColors.hasTitleOverride || drawerHeaderColors.hasSurfaceOverride) drawerHeaderColors.titleColor else WarmWhite
            val drawerHeaderSubtitle = if (drawerHeaderColors.hasSubtitleOverride || drawerHeaderColors.hasSurfaceOverride) drawerHeaderColors.subtitleColor else GoldLight
            val drawerHeaderBorder = if (drawerHeaderColors.hasBorderOverride) SolidColor(drawerHeaderColors.borderColor) else MetallicGoldBrush
            val drawerHeaderGrad = drawerHeaderColors.surfaceGradientBrush()

            ModalDrawerSheet(
                drawerContainerColor = drawerContainerBg,
                modifier = Modifier.width(304.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .then(if (drawerGrad != null) Modifier.background(drawerGrad) else Modifier)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    // Drawer Luxury Brand Header
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = drawerHeaderBg,
                        border = BorderStroke(1.2.dp, drawerHeaderBorder),
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .then(if (drawerHeaderGrad != null) Modifier.background(drawerHeaderGrad) else Modifier)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, if (drawerHeaderColors.hasBorderOverride) drawerHeaderColors.borderColor else GoldAccent),
                                color = drawerHeaderBg
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.mok_logo),
                                    contentDescription = "MOK",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .padding(2.dp)
                                        .size(48.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                com.example.ui.cms.MokText(
                                    text = stringResource(R.string.btmo_persian_title),
                                    contentKey = "chrome.drawer.header_title",
                                    cmsRole = com.example.ui.cms.MokCmsTextRole.TITLE,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = drawerHeaderTitle,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$currentUserName • ${currentRole.persianLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = drawerHeaderSubtitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    NavigationDrawerItem(
                        label = {
                            com.example.ui.cms.MokText(
                                text = "پروفایل کاربری",
                                contentKey = "chrome.drawer.item_profile",
                                cmsRole = com.example.ui.cms.MokCmsTextRole.MENU_LABEL,
                                fontWeight = FontWeight.Normal
                            )
                        },
                        selected = currentRoute == BetmoRoutes.PROFILE,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_profile")
                    )

                    NavigationDrawerItem(
                        label = {
                            com.example.ui.cms.MokText(
                                text = "پای‌کارها (سفیران، Angels، اطلس‌ها)",
                                contentKey = "chrome.drawer.item_paykarha",
                                cmsRole = com.example.ui.cms.MokCmsTextRole.MENU_LABEL
                            )
                        },
                        selected = currentRoute == BetmoRoutes.PAYKARHA,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.PAYKARHA) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.VerifiedUser, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_paykarha")
                    )

                    NavigationDrawerItem(
                        label = {
                            com.example.ui.cms.MokText(
                                text = "آموزش موسیقی BTMO",
                                contentKey = "chrome.drawer.item_music_education",
                                cmsRole = com.example.ui.cms.MokCmsTextRole.MENU_LABEL
                            )
                        },
                        selected = currentRoute == BetmoRoutes.ABOUT_BTMO,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.School, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_music_education")
                    )

                    NavigationDrawerItem(
                        label = {
                            com.example.ui.cms.MokText(
                                text = "CLINIC MUSIC (کلینیک موزیک)",
                                contentKey = "chrome.drawer.item_clinic_music",
                                cmsRole = com.example.ui.cms.MokCmsTextRole.MENU_LABEL
                            )
                        },
                        selected = currentRoute == BetmoRoutes.CLINIC_MUSIC,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.CLINIC_MUSIC) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Healing, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_clinic_music")
                    )

                    NavigationDrawerItem(
                        label = {
                            com.example.ui.cms.MokText(
                                text = "ورودی لابی MOK",
                                contentKey = "chrome.drawer.item_landing",
                                cmsRole = com.example.ui.cms.MokCmsTextRole.MENU_LABEL,
                                fontWeight = FontWeight.Normal
                            )
                        },
                        selected = currentRoute == BetmoRoutes.LANDING,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.LANDING) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Apartment, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_landing")
                    )

                    val canManageCmsMenus = viewModel.canManageCms()
                    mainMenuItems.forEach { menu ->
                        val menuVisId = "drawer_item_${menu.slug.replace('-', '_')}"
                        val isMenuHidden = cmsConfig.isHidden(menuVisId) || cmsConfig.isHidden("drawer_item_${menu.slug}")
                        if (isMenuHidden && !canManageCmsMenus) return@forEach
                        val targetRoute = routeForMenuSlug(menu.slug) ?: BetmoRoutes.customCategory(menu.id)
                        val selected = currentRoute == targetRoute
                        val menuKey = "chrome.drawer.item_${menu.slug.replace('-', '_')}"
                        NavigationDrawerItem(
                            label = {
                                com.example.ui.cms.MokText(
                                    text = if (isMenuHidden) "${menu.title} (مخفی)" else menu.title,
                                    contentKey = menuKey,
                                    cmsRole = com.example.ui.cms.MokCmsTextRole.MENU_LABEL,
                                    fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal
                                )
                            },
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                openMainSlug(menu.slug)
                            },
                            icon = { Icon(iconForMenuSlug(menu.slug), contentDescription = null) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = GoldLight.copy(alpha = 0.30f),
                                selectedIconColor = DarkBrown,
                                selectedTextColor = DarkBrown,
                                unselectedIconColor = DarkBrown.copy(alpha = 0.72f),
                                unselectedTextColor = DarkBrown
                            ),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .alpha(if (isMenuHidden) 0.45f else 1f)
                                .testTag("drawer_item_${menu.slug}")
                        )
                    }

                    HorizontalDivider(
                        color = GoldHairline,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("تشکل مناسب خود را انتخاب کنید", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.ORG_TRACKS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Groups, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_org_tracks")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("۴ دسته‌بندی و بخش Angels", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.POSITIONS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.POSITIONS) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_positions")
                    )

                    val btmoAboutHidden = cmsConfig.isHidden("drawer_item_btmo_about")
                    if (!btmoAboutHidden || canManageCmsMenus) {
                        val btmoAboutLabel = mokCmsText("chrome.drawer.item_btmo_about", "آشنایی با BTMO")
                        NavigationDrawerItem(
                            label = { com.example.ui.cms.MokText(if (btmoAboutHidden) "$btmoAboutLabel (مخفی)" else btmoAboutLabel, cmsEditable = false) },
                            selected = currentRoute == BetmoRoutes.ABOUT_BTMO,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                            },
                            icon = { Icon(Icons.Default.Hub, contentDescription = null) },
                            colors = drawerItemColors,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .alpha(if (btmoAboutHidden) 0.45f else 1f)
                                .testTag("drawer_item_about_btmo")
                        )
                    }

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("سرای نوازندگان (خانه‌های ساز)", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.SARAYE_NAVAZANDEGAN,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                        },
                        icon = { Icon(Icons.Default.MusicNote, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_houses")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("کلوب‌ها و باشگاه‌های موسیقی", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.CLUBS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Groups, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_clubs")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("صفحه اصلی (دسترسی‌ها)", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.ACCESS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateToAccess()
                        },
                        icon = { Icon(Icons.Default.GridView, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_quick_access")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("فضای گفتگو و تولید اثر", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.CHAT_HUB,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateWithSpecializedCheck(BetmoRoutes.chatHub())
                        },
                        icon = { Icon(Icons.Default.Forum, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_chat_hub")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("پورتال سفیران MOK", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.AMBASSADOR_PORTAL,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.AMBASSADOR_PORTAL) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.VerifiedUser, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_ambassador")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("گروه‌نوازی", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.BAND,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Layers, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_band")
                    )

                    val newsDrawerHidden = cmsConfig.isHidden("drawer_item_news")
                    if (!newsDrawerHidden || canManageCmsMenus) {
                        val newsDrawerLabel = mokCmsText("chrome.drawer.item_news", "اخبار و اطلاعیه‌های MOK")
                        NavigationDrawerItem(
                            label = { com.example.ui.cms.MokText(if (newsDrawerHidden) "$newsDrawerLabel (مخفی)" else newsDrawerLabel, cmsEditable = false) },
                            selected = currentRoute == BetmoRoutes.NEWS,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(BetmoRoutes.NEWS) { launchSingleTop = true }
                            },
                            icon = { Icon(Icons.Default.Newspaper, contentDescription = null) },
                            colors = drawerItemColors,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .alpha(if (newsDrawerHidden) 0.45f else 1f)
                                .testTag("drawer_item_news")
                        )
                    }

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("پورتال پیشنهادات MOK", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.SUGGESTIONS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.SUGGESTIONS) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Lightbulb, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_suggestions")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("ارک موسیقی — ۴ مرحله استعدادیابی", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.TALENT_PLAN,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.TALENT_PLAN) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Stars, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_talent_plan")
                    )

                    NavigationDrawerItem(
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                com.example.ui.cms.MokText(
                                    "اعلان‌ها و اطلاعیه‌ها",
                                    cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                                )
                                if (unreadNotificationCount > 0) {
                                    com.example.ui.cms.MokText(
                                        "($unreadNotificationCount جدید)",
                                        cmsEditable = false
                                    )
                                }
                            }
                        },
                        selected = currentRoute == BetmoRoutes.NOTIFICATIONS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.NOTIFICATIONS) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_notifications")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("تیکت‌ها و پیگیری پشتیبانی", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.SUPPORT_TICKETS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.SUPPORT_TICKETS) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.SupportAgent, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_tickets")
                    )

                    HorizontalDivider(
                        color = GoldHairline,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("جستجوی سراسری", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.SEARCH,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.SEARCH) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Search, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("ارتباط با ما", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.CONTACT,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.ContactPhone, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_contact")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("ثبت‌نام هوشمند دانش‌آموزی", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.STUDENT_ONBOARDING,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.STUDENT_ONBOARDING) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.School, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_student_onboarding")
                    )

                    NavigationDrawerItem(
                        label = { com.example.ui.cms.MokText("کرسی‌های آزاداندیشی", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                        selected = currentRoute == BetmoRoutes.CHAIRS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(BetmoRoutes.CHAIRS) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Default.Forum, contentDescription = null) },
                        colors = drawerItemColors,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_chairs")
                    )

                    if (!portalSession.authenticated || isEditor) {
                        NavigationDrawerItem(
                            label = { com.example.ui.cms.MokText("پنل مدیریت", cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                            selected = currentRoute == BetmoRoutes.ADMIN,
                            onClick = {
                                scope.launch { drawerState.close() }
                                openAdminPanelOrAuth()
                            },
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = DeepGold) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = GoldLight.copy(alpha = 0.35f),
                                selectedIconColor = DarkBrown,
                                selectedTextColor = DarkBrown
                            ),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_item_admin")
                        )
                    }

                    MusicalRhythmDivider(
                        accentColor = DeepGold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .clickable { onToggleReduceMotion(!reduceMotion) }
                            .testTag("drawer_reduce_motion_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessibilityNew,
                                contentDescription = null,
                                tint = DeepGold
                            )
                            com.example.ui.cms.MokText(
                                text = "کاهش انیمیشن‌ها (دسترسی‌پذیری)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = reduceMotion,
                                onCheckedChange = onToggleReduceMotion,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = WarmWhite,
                                    checkedTrackColor = DeepGold
                                )
                            )
                        }
                    }

                    HorizontalDivider(
                        color = GoldHairline,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)
                    )

                    NavigationDrawerItem(
                        label = {
                            com.example.ui.cms.MokText(
                                text = if (portalSession.authenticated) {
                                    mokCmsText("chrome.drawer.item_logout", "خروج از حساب")
                                } else {
                                    mokCmsText("chrome.drawer.item_login", "ورود / ثبت‌نام یا ورود مدیریت")
                                },
                                cmsEditable = false
                            )
                        },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                        icon = {
                            Icon(
                                imageVector = if (portalSession.authenticated) Icons.AutoMirrored.Filled.Logout else Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                tint = if (portalSession.authenticated) MaterialTheme.colorScheme.error else DeepGold
                            )
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_item_signout")
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp

            val homeLabel = mokCmsText("chrome.nav.home", "دسترسی‌ها")
            val orgsLabel = mokCmsText("chrome.nav.orgs", "تشکل‌ها")
            val perfLabel = mokCmsText("chrome.nav.performances", "اجراها")
            val progLabel = mokCmsText("chrome.nav.programs", "برنامه‌ها")
            val profLabel = mokCmsText("chrome.nav.profile", "پروفایل کاربری")
            val bottomTabs = remember(homeLabel, orgsLabel, perfLabel, progLabel, profLabel) {
                listOf(
                    Triple(BetmoRoutes.ACCESS, homeLabel, Icons.Default.GridView),
                    Triple(BetmoRoutes.COMMUNITY, orgsLabel, Icons.Default.Groups),
                    Triple(BetmoRoutes.PERFORMANCES, perfLabel, Icons.Default.Stadium),
                    Triple(BetmoRoutes.PROGRAMS, progLabel, Icons.Default.Event),
                    Triple(BetmoRoutes.BARG_RIZAN, "برگ\u200Cریزان", Icons.Default.EmojiEvents),
                    Triple(BetmoRoutes.NEWS, "اخبار", Icons.Default.Newspaper),
                    Triple(BetmoRoutes.PROFILE, profLabel, Icons.Default.Person)
                )
            }

            Scaffold(
                contentWindowInsets = if (hideAppChrome) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (!hideAppChrome && currentRoute != BetmoRoutes.ADMIN && currentRoute != BetmoRoutes.CHAT_HUB) {
                        PersistentSupportFab(onClick = { showSupportDialog = true })
                    }
                },
                topBar = {
                    if (!hideAppChrome) {
                        Column {
                            BetmoTopBar(
                                title = screenTitle,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenElevator = { showElevatorModal = true },
                                onOpenSearch = {
                                    navController.navigate(BetmoRoutes.SEARCH) { launchSingleTop = true }
                                },
                                showBtmoAccent = currentRoute in setOf(
                                    BetmoRoutes.ABOUT_BTMO,
                                    BetmoRoutes.BTMO_SUBPAGE,
                                    BetmoRoutes.POSITIONS,
                                    BetmoRoutes.POSITION_DETAIL,
                                    BetmoRoutes.ANGELS_SKILL_CENTER,
                                    BetmoRoutes.AMBASSADOR_PORTAL,
                                    BetmoRoutes.ADMIN
                                ),
                                unreadNotificationsCount = unreadNotificationCount,
                                onOpenNotifications = {
                                    navController.navigate(BetmoRoutes.NOTIFICATIONS) { launchSingleTop = true }
                                },
                                syncState = syncState,
                                onRetrySync = { viewModel.retryBackendSync() }
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!hideAppChrome && !isWide && currentRoute != BetmoRoutes.CHAT_HUB) {
                        val bottomBarColors = rememberMokResolvedColors(
                            componentId = "chrome_bottom_bar",
                            sectionId = MokThemeSections.ACCESS,
                            defaultContainerColor = WarmWhite,
                            defaultBackgroundColor = WarmWhite,
                            defaultBorderColor = GoldHairline,
                            defaultTextColor = TextPrimary,
                            defaultIconColor = DarkBrown,
                            defaultSelectedColor = DeepGold,
                            defaultUnselectedColor = DarkBrown.copy(alpha = 0.72f)
                        )
                        val barBg = if (bottomBarColors.hasSurfaceOverride || bottomBarColors.hasBackgroundOverride) {
                            bottomBarColors.containerColor
                        } else {
                            WarmWhite
                        }
                        val barGrad = bottomBarColors.surfaceGradientBrush()
                        val barDivider = if (bottomBarColors.hasBorderOverride) bottomBarColors.borderColor else GoldHairline
                        val selectedPillBg = if (bottomBarColors.hasSelectedOverride) {
                            bottomBarColors.selectedColor.copy(alpha = 0.20f)
                        } else {
                            GoldLight.copy(alpha = 0.42f)
                        }
                        val selectedIconTint = when {
                            bottomBarColors.hasSelectedOverride -> bottomBarColors.selectedColor
                            bottomBarColors.hasIconOverride -> bottomBarColors.iconTintColor
                            bottomBarColors.hasSurfaceOverride -> bottomBarColors.primaryTextColor
                            else -> DarkBrown
                        }
                        val selectedLabelColor = when {
                            bottomBarColors.hasSelectedOverride -> bottomBarColors.selectedColor
                            bottomBarColors.hasSurfaceOverride -> bottomBarColors.primaryTextColor
                            else -> DeepGold
                        }
                        val unselectedIconTint = when {
                            bottomBarColors.hasUnselectedOverride -> bottomBarColors.unselectedColor
                            bottomBarColors.hasSurfaceOverride -> bottomBarColors.primaryTextColor.copy(alpha = 0.65f)
                            else -> DarkBrown.copy(alpha = 0.65f)
                        }
                        val unselectedLabelColor = when {
                            bottomBarColors.hasUnselectedOverride -> bottomBarColors.unselectedColor
                            bottomBarColors.hasTextOverride || bottomBarColors.hasSurfaceOverride -> bottomBarColors.primaryTextColor.copy(alpha = 0.78f)
                            else -> DarkBrown.copy(alpha = 0.78f)
                        }

                        Surface(
                            color = barBg,
                            shadowElevation = 4.dp
                        ) {
                            Column(
                                modifier = if (barGrad != null) Modifier.background(barGrad) else Modifier
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(barDivider)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .heightIn(min = 74.dp)
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("bottom_nav_bar"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    bottomTabs.forEach { (route, label, icon) ->
                                        val selected = currentRoute == route
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 64.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = ripple(bounded = true)
                                                ) {
                                                    navigateToMainTab(route)
                                                }
                                                .padding(horizontal = 2.dp, vertical = 4.dp)
                                                .testTag("bottom_tab_$route"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (selected) selectedPillBg else Color.Transparent
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = label,
                                                    tint = if (selected) selectedIconTint else unselectedIconTint,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            com.example.ui.cms.MokText(
                                                text = label,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal,
                                                color = if (selected) selectedLabelColor else unselectedLabelColor,
                                                style = com.example.ui.theme.MokTypography.navLabel,
                                                cmsEditable = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CreamBg)
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (!hideAppChrome && isWide) {
                        val railColors = rememberMokResolvedColors(
                            componentId = "chrome_nav_rail",
                            sectionId = MokThemeSections.ACCESS,
                            defaultContainerColor = WarmWhite,
                            defaultTextColor = TextPrimary,
                            defaultIconColor = DarkBrown,
                            defaultSelectedColor = DeepGold,
                            defaultUnselectedColor = DarkBrown.copy(alpha = 0.72f)
                        )
                        val railBg = if (railColors.hasSurfaceOverride || railColors.hasBackgroundOverride) railColors.containerColor else WarmWhite
                        val railFg = if (railColors.hasTextOverride || railColors.hasSurfaceOverride) railColors.primaryTextColor else DarkBrown
                        val railItemColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = if (railColors.hasSelectedOverride) railColors.selectedColor else railFg,
                            selectedTextColor = if (railColors.hasSelectedOverride) railColors.selectedColor else DeepGold,
                            unselectedIconColor = if (railColors.hasUnselectedOverride) railColors.unselectedColor else railFg.copy(alpha = 0.72f),
                            unselectedTextColor = if (railColors.hasUnselectedOverride) railColors.unselectedColor else railFg.copy(alpha = 0.78f),
                            indicatorColor = if (railColors.hasSelectedOverride) railColors.selectedColor.copy(alpha = 0.22f) else GoldLight.copy(alpha = 0.40f)
                        )
                        NavigationRail(
                            containerColor = railBg,
                            contentColor = railFg
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val isAccessSelected = currentRoute == BetmoRoutes.ACCESS
                                NavigationRailItem(
                                    selected = isAccessSelected,
                                    onClick = navigateToAccess,
                                    icon = { Icon(Icons.Default.GridView, contentDescription = "دسترسی‌ها") },
                                    label = { com.example.ui.cms.MokText("دسترسی‌ها", maxLines = 1, overflow = TextOverflow.Ellipsis, cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                                    colors = railItemColors,
                                    modifier = Modifier.testTag("rail_item_access")
                                )
                                mainMenuItems.forEach { menu ->
                                    val route = routeForMenuSlug(menu.slug) ?: BetmoRoutes.customCategory(menu.id)
                                    val selected = currentRoute == route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { openMainSlug(menu.slug) },
                                        icon = { Icon(iconForMenuSlug(menu.slug), contentDescription = menu.title) },
                                        label = { com.example.ui.cms.MokText(menu.title, maxLines = 1, overflow = TextOverflow.Ellipsis, cmsEditable = false) },
                                        colors = railItemColors
                                    )
                                }
                                NavigationRailItem(
                                    selected = currentRoute == BetmoRoutes.NEWS,
                                    onClick = { navController.navigate(BetmoRoutes.NEWS) { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.Newspaper, contentDescription = "اخبار") },
                                    label = { com.example.ui.cms.MokText("اخبار", maxLines = 1, cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                                    colors = railItemColors
                                )
                                NavigationRailItem(
                                    selected = currentRoute == BetmoRoutes.BAND,
                                    onClick = { navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.Layers, contentDescription = "گروه‌نوازی") },
                                    label = { com.example.ui.cms.MokText("گروه‌نوازی", maxLines = 1, cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                                    colors = railItemColors
                                )
                                NavigationRailItem(
                                    selected = currentRoute == BetmoRoutes.POSITIONS,
                                    onClick = { navController.navigate(BetmoRoutes.POSITIONS) { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.Explore, contentDescription = "۴ دسته‌بندی") },
                                    label = { com.example.ui.cms.MokText("دسته‌بندی‌ها", maxLines = 1, cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                                    colors = railItemColors
                                )
                                NavigationRailItem(
                                    selected = currentRoute == BetmoRoutes.CLUBS,
                                    onClick = { navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.VideoLibrary, contentDescription = "باشگاه‌ها") },
                                    label = { com.example.ui.cms.MokText("باشگاه‌ها", maxLines = 1, cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                                    colors = railItemColors
                                )
                                NavigationRailItem(
                                    selected = currentRoute == BetmoRoutes.CONTACT,
                                    onClick = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.ContactPhone, contentDescription = "ارتباط با ما") },
                                    label = { com.example.ui.cms.MokText("ارتباط با ما", maxLines = 1, cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                                    colors = railItemColors
                                )
                                NavigationRailItem(
                                    selected = currentRoute == BetmoRoutes.PROFILE,
                                    onClick = { navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true } },
                                    icon = { Icon(Icons.Default.Person, contentDescription = "پروفایل کاربری") },
                                    label = { com.example.ui.cms.MokText("پروفایل کاربری", maxLines = 1, cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL) },
                                    colors = railItemColors
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val requireAuthOr: (String?, () -> Unit) -> Unit = { targetRoute, action ->
                            when {
                                !portalSession.authenticated -> {
                                    pendingAuthRoute = targetRoute ?: actualRoute
                                    showGuestAuthDialog = true
                                }
                                else -> action()
                            }
                        }
                        fun submitUnifiedAction(
                            entitlementKey: String,
                            source: String,
                            requestKind: String,
                            firstName: String,
                            lastName: String,
                            phone: String,
                            note: String,
                            confirmOverwrite: Boolean,
                            ensemblePath: com.example.data.model.BandSelectionPath? = null,
                            onResult: (Result<com.example.data.model.UnifiedMembershipRecord>) -> Unit = {}
                        ) {
                            val snapshot = ApplicantProfileSnapshot(
                                userId = portalSession.userId,
                                fullName = "$firstName $lastName".trim().ifBlank { portalSession.displayName },
                                firstName = firstName.trim(),
                                lastName = lastName.trim(),
                                phone = phone.trim().ifBlank { portalSession.phone },
                                publicUsername = portalSession.publicUsername,
                                primaryInstrument = portalSession.primaryInstrument,
                                ageGroup = portalSession.ageGroup,
                                bio = portalSession.goalSummary,
                                position = portalSession.position.key
                            )
                            if (requestKind.equals("RENEWAL", ignoreCase = true)) {
                                viewModel.submitUnifiedRenewalRequest(
                                    entitlementKey = entitlementKey,
                                    source = source,
                                    note = note,
                                    targetRef = ensemblePath?.pathId.orEmpty(),
                                    confirmProfileOverwrite = confirmOverwrite,
                                    applicantProfileSnapshot = snapshot,
                                    ensemblePath = ensemblePath,
                                    onResult = onResult
                                )
                            } else {
                                viewModel.submitUnifiedMembershipRequest(
                                    entitlementKey = entitlementKey,
                                    source = source,
                                    note = note,
                                    targetRef = ensemblePath?.pathId.orEmpty(),
                                    confirmProfileOverwrite = confirmOverwrite,
                                    applicantProfileSnapshot = snapshot,
                                    ensemblePath = ensemblePath,
                                    onResult = onResult
                                )
                            }
                        }
                        val submitRequestWithIdentityAction: (
                            firstName: String,
                            lastName: String,
                            userName: String,
                            phone: String,
                            requestType: String,
                            targetTitle: String,
                            description: String,
                            confirmOverwrite: Boolean
                        ) -> Unit = { fName, lName, uName, ph, reqType, target, desc, overwrite ->
                            viewModel.submitRequest(
                                userName = uName,
                                phone = ph,
                                requestType = reqType,
                                targetTitle = target,
                                description = desc,
                                firstName = fName,
                                lastName = lName,
                                confirmProfileOverwrite = overwrite
                            )
                        }

                        MokThemedScreenContainer(
                            componentId = MokAppColorRegistry.screenComponentIdForRoute(currentRoute),
                            sectionId = activeSectionId,
                            defaultBackgroundColor = CreamBg
                        ) {
                        NavHost(
                            navController = navController,
                            startDestination = BetmoRoutes.ACCESS,
                            enterTransition = {
                                if (reduceMotion) EnterTransition.None
                                else fadeIn(tween(260)) + slideInHorizontally(tween(260)) { it / 12 }
                            },
                            exitTransition = {
                                if (reduceMotion) ExitTransition.None else fadeOut(tween(200))
                            },
                            popEnterTransition = {
                                if (reduceMotion) EnterTransition.None
                                else fadeIn(tween(240)) + slideInHorizontally(tween(240)) { -it / 12 }
                            },
                            popExitTransition = {
                                if (reduceMotion) ExitTransition.None else fadeOut(tween(200))
                            }
                        ) {
                            composable(BetmoRoutes.ACCESS) {
                                SplashScreen(
                                    onEnterApp = {
                                        navController.navigate(BetmoRoutes.COMMUNITY) { launchSingleTop = true }
                                    },
                                    onRegisterClick = {
                                        onOpenAuth(true, null)
                                    },
                                    onGuestEnterClick = {
                                        navController.navigate(BetmoRoutes.COMMUNITY) { launchSingleTop = true }
                                    },
                                    onNavigateQuickTarget = { targetKey ->
                                        navigateToElevatorFloorKey(targetKey)
                                    },
                                    appStructure = appStructure,
                                    onOpenDynamicNode = { node ->
                                        when {
                                            node.targetType.equals("SUBMENU", ignoreCase = true) ||
                                                node.targetType.equals("DYNAMIC_PAGE", ignoreCase = true) -> {
                                                dynamicNodeStack = listOf(node)
                                            }
                                            node.targetType.equals("EXTERNAL_URL", ignoreCase = true) && node.targetRoute.isNotBlank() -> {
                                                inAppBrowserTarget = node.title to node.targetRoute
                                            }
                                            node.targetRoute.isNotBlank() -> {
                                                navigateToElevatorFloorKey(node.targetRoute.uppercase())
                                            }
                                        }
                                    },
                                    portalSession = portalSession,
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    onRequireAuthForMembership = {
                                        onOpenAuth(false, BetmoRoutes.ACCESS)
                                    },
                                    onSubmitEnsembleMembership = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.ACCESS) {
                                            submitUnifiedAction("ENSEMBLE_SUBSCRIPTION", "SPLASH", kind, f, l, p, note, ow)
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.LANDING) {
                                KermanshahLandingScreen(
                                    contactSettings = contactSettings,
                                    onEnterCommunity = {
                                        navController.navigate(BetmoRoutes.COMMUNITY_ONBOARDING) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenWhereIsMyGuide = { showElevatorModal = true },
                                    onOpenSupport = { showSupportDialog = true },
                                    session = portalSession,
                                    onOpenRegister = { onOpenAuth(true, BetmoRoutes.ORG_TRACKS) },
                                    onOpenLogin = { onOpenAuth(false, BetmoRoutes.LANDING) },
                                    onOpenOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                    onOpenAboutBtmo = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenBand = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    },
                                    onOpenHomeGuest = navigateToAccess
                                )
                            }

                            composable(BetmoRoutes.COMMUNITY_ONBOARDING) {
                                CommunityOnboardingScreen(
                                    organizations = organizations,
                                    selectedOrganizationId = activeOrganizationId,
                                    onSelectOrganization = { org ->
                                        viewModel.selectOrganization(org.id)
                                        navController.navigate(BetmoRoutes.orgDetail(org.id)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onContinueWithoutOrg = navigateToAccess,
                                    onOpenPositions = {
                                        navController.navigate(BetmoRoutes.POSITIONS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                     onSelectSectorTrack = { sectorKey ->
                                         val sectorRoute = when (sectorKey) {
                                             "STUDENT_SCHOOL" -> BetmoRoutes.SECTOR_STUDENT
                                             "UNIVERSITY" -> BetmoRoutes.SECTOR_UNIVERSITY
                                             "CIVIC" -> BetmoRoutes.SECTOR_CIVIC
                                             "MUSICIANS", "INDEPENDENT" -> BetmoRoutes.SECTOR_MUSICIANS
                                             else -> BetmoRoutes.SECTOR_MUSICIANS
                                         }
                                         navController.navigate(sectorRoute) { launchSingleTop = true }
                                     },
                                     onOpenBand = {
                                         navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                     },
                                    onGoHome = navigateToAccess
                                 )
                             }

                             composable(BetmoRoutes.ORG_TRACKS) {
                                 OrganizationCategoryHubScreen(
                                     organizations = organizations,
                                     memberships = orgMemberships,
                                     contactSettings = contactSettings,
                                     onOpenStudentSector = {
                                         navController.navigate(BetmoRoutes.SECTOR_STUDENT) { launchSingleTop = true }
                                     },
                                     onOpenUniversitySector = {
                                         navController.navigate(BetmoRoutes.SECTOR_UNIVERSITY) { launchSingleTop = true }
                                     },
                                     onOpenCivicSector = {
                                         navController.navigate(BetmoRoutes.SECTOR_CIVIC) { launchSingleTop = true }
                                     },
                                     onOpenMusiciansSector = {
                                         navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                     },
                                     onOpenIndependentSector = {
                                         navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                     },
                                     onOpenContact = {
                                         navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                     },
                                     canAccessTeamForum = canAccessTeamForum,
                                     teamForumAccessStatus = teamForumAccessStatus ?: TeamForumAccessStatus.NONE,
                                     onOpenTeamForum = {
                                         if (canAccessTeamForum) {
                                             navController.navigate(BetmoRoutes.chatHub(SeedData.TEAM_FORUM_ROOM_ID)) {
                                                 launchSingleTop = true
                                             }
                                         }
                                     }
                                 )
                             }

                             composable(BetmoRoutes.ABOUT_BTMO) {
                                 AboutBtmoScreen(
                                     contactSettings = contactSettings,
                                     onOpenOrgTracks = {
                                         navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                     },
                                     onOpenPositions = {
                                         navController.navigate(BetmoRoutes.POSITIONS) { launchSingleTop = true }
                                     },
                                     onOpenHouses = {
                                         navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                     },
                                     onOpenClubs = {
                                         navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                     },
                                     onOpenAmbassadorPortal = {
                                         navController.navigate(BetmoRoutes.AMBASSADOR_PORTAL) { launchSingleTop = true }
                                     },
                                     onOpenChatHub = {
                                         navigateWithSpecializedCheck(BetmoRoutes.chatHub())
                                     },
                                     onOpenContact = {
                                         navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                     },
                                     onOpenBtmoSubPage = { subKey ->
                                         when (subKey.trim().uppercase()) {
                                             "AZAD_KANOON", "SECTOR_STUDENT", "ANGELS_SKILL_CENTER" ->
                                                 navigateToElevatorFloorKey(subKey)
                                             else -> navController.navigate(BetmoRoutes.btmoSubPage(subKey)) { launchSingleTop = true }
                                         }
                                     },
                                     onOpenOunBaMan = {
                                         navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                     },
                                     showcaseConfig = btmoShowcaseConfig,
                                     onOpenInAppUrl = openInAppUrl,
                                     isEditor = isEditor,
                                     isAuthenticated = portalSession.authenticated,
                                     currentUserName = currentUserName,
                                     defaultPhone = portalSession.phone,
                                     onSaveShowcase = { updated -> viewModel.saveBtmoShowcaseConfig(updated) },
                                     onUploadMediaFile = { folder, fname, bytes, mime, onUploaded ->
                                         viewModel.uploadSpaceMediaFile(folder, fname, bytes, mime, onUploaded)
                                     },
                                     onSubmitJoinBtmoRequest = { centerName, applicantName, phone, cityOrAddress, details ->
                                         requireAuthOr(BetmoRoutes.ABOUT_BTMO) {
                                             viewModel.submitBtmoNetworkRequest(
                                                 trackType = com.example.data.model.BtmoTrackType.ACADEMY,
                                                 serviceType = com.example.data.model.BtmoServiceType.JOIN,
                                                 centerName = centerName,
                                                 applicantName = applicantName,
                                                 phone = phone,
                                                 city = cityOrAddress,
                                                 address = cityOrAddress,
                                                 details = details
                                             )
                                         }
                                     },
                                     btmoPublicOverview = btmoPublicOverview,
                                     btmoUserStatus = btmoUserStatus,
                                     btmoSubmitting = btmoSubmitting,
                                     currentFirstName = portalSession.firstName,
                                     currentLastName = portalSession.lastName,
                                     onRefreshBtmo = { viewModel.refreshBtmoPublicAndMyStatus() },
                                     onSubmitBtmoRequest = { trackType, serviceType, centerName, applicantName, firstName, lastName, phone, centerId, city, address, roleTitle, instrumentOrField, details ->
                                         requireAuthOr(BetmoRoutes.ABOUT_BTMO) {
                                             viewModel.submitBtmoNetworkRequest(
                                                 trackType = trackType,
                                                 serviceType = serviceType,
                                                 centerName = centerName,
                                                 applicantName = applicantName,
                                                 firstName = firstName,
                                                 lastName = lastName,
                                                 phone = phone,
                                                 centerId = centerId,
                                                 city = city,
                                                 address = address,
                                                 roleTitle = roleTitle,
                                                 instrumentOrField = instrumentOrField,
                                                 details = details
                                             )
                                         }
                                     },
                                     onRequestBtmoIndividualDelete = { indId, reason ->
                                         requireAuthOr(BetmoRoutes.ABOUT_BTMO) {
                                             viewModel.requestBtmoIndividualDeletion(indId, reason)
                                         }
                                     },
                                     onOpenNews = {
                                         navController.navigate(BetmoRoutes.NEWS) { launchSingleTop = true }
                                     },
                                     returnEventTitle = pendingBtmoReturnLabel?.takeIf { it.isNotBlank() } ?: when (pendingBtmoReturnRoute) {
                                         BetmoRoutes.eventHub(MokEventKey.NO_WINNER_CONTEST.key) -> MokEventKey.NO_WINNER_CONTEST.titleFa
                                         BetmoRoutes.eventHub(MokEventKey.PANJEREH.key) -> MokEventKey.PANJEREH.titleFa
                                         else -> null
                                     },
                                     onReturnToEvent = pendingBtmoReturnRoute?.let { returnRoute ->
                                         {
                                             viewModel.consumePendingBtmoReturnRoute()
                                             viewModel.refreshBtmoMembershipGate()
                                             navController.navigate(returnRoute) { launchSingleTop = true }
                                         }
                                     }
                                 )
                             }

                            composable(BetmoRoutes.SECTOR_STUDENT) {
                                StudentSchoolSectorScreen(
                                    session = portalSession,
                                    organizations = organizations,
                                    memberships = orgMemberships,
                                    contactSettings = contactSettings,
                                    onRequestMembership = { orgId, trackKey, subUnit ->
                                        requireAuthOr(BetmoRoutes.SECTOR_STUDENT) {
                                            viewModel.requestOrgMembership(orgId, trackKey, subUnit)
                                        }
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.SECTOR_STUDENT
                                        showGuestAuthDialog = true
                                    },
                                    onOpenPosition = { pos ->
                                        viewModel.selectPosition(pos)
                                        navController.navigate(BetmoRoutes.positionDetail(pos.key)) { launchSingleTop = true }
                                    },
                                    onOpenOrganization = { orgId ->
                                        navController.navigate(BetmoRoutes.orgDetail(orgId)) { launchSingleTop = true }
                                    },
                                    onOpenPrograms = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenBargRizan = {
                                        navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenStores = {
                                        navController.navigate(BetmoRoutes.STORES) { launchSingleTop = true }
                                    },
                                    onBackToOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                    onOpenMusiciansSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                    },
                                    notableMembers = notableMembers,
                                    onUploadMemberPhoto = { fileName, bytes, mime, onUploaded, _ ->
                                        viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
                                    },
                                    onSaveNotableMember = viewModel::saveNotableMember,
                                    onDeleteNotableMember = viewModel::deleteNotableMember,
                                    onOpenSmartMembership = {
                                        navController.navigate(
                                            BetmoRoutes.smartMembership(SmartMembershipCategory.STUDENT.key)
                                        ) { launchSingleTop = true }
                                    },
                                    introVideoUrl = btmoShowcaseConfig.orgVideoUrl(OrgIntroVideoCategory.STUDENT_SCHOOL),
                                    introVideoCoverUrl = btmoShowcaseConfig.orgCoverUrl(OrgIntroVideoCategory.STUDENT_SCHOOL),
                                    isEditor = isEditor,
                                    onOpenInAppUrl = openInAppUrl,
                                    onUploadIntroMedia = viewModel::uploadSpaceMediaFile,
                                    onSaveIntroVideo = { videoUrl, coverUrl ->
                                        viewModel.saveBtmoShowcaseConfig(
                                            btmoShowcaseConfig.withOrgVideo(OrgIntroVideoCategory.STUDENT_SCHOOL, videoUrl, coverUrl)
                                        )
                                    }
                                )
                            }

                            composable(BetmoRoutes.SECTOR_UNIVERSITY) {
                                UniversitySectorScreen(
                                    session = portalSession,
                                    organizations = organizations,
                                    memberships = orgMemberships,
                                    events = events,
                                    stores = stores,
                                    venues = venues,
                                    mediaItems = mediaItems,
                                    contactSettings = contactSettings,
                                    onOpenAzadKanoon = {
                                        navController.navigate(BetmoRoutes.AZAD_KANOON) { launchSingleTop = true }
                                    },
                                    onOpenOrganization = { orgId ->
                                        navController.navigate(BetmoRoutes.orgDetail(orgId)) { launchSingleTop = true }
                                    },
                                    onRequestMembership = { orgId, trackKey, subUnit ->
                                        requireAuthOr(BetmoRoutes.SECTOR_UNIVERSITY) {
                                            viewModel.requestOrgMembership(orgId, trackKey, subUnit)
                                        }
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.SECTOR_UNIVERSITY
                                        showGuestAuthDialog = true
                                    },
                                    onOpenPrograms = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenStores = {
                                        navController.navigate(BetmoRoutes.STORES) { launchSingleTop = true }
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenVideo = { mediaId ->
                                        navController.navigate(BetmoRoutes.video(mediaId)) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenPosition = { pos ->
                                        viewModel.selectPosition(pos)
                                        navController.navigate(BetmoRoutes.positionDetail(pos.key)) { launchSingleTop = true }
                                    },
                                    onBackToOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                    onOpenMusiciansSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                    },
                                    notableMembers = notableMembers,
                                    onUploadMemberPhoto = { fileName, bytes, mime, onUploaded, _ ->
                                        viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
                                    },
                                    onSaveNotableMember = viewModel::saveNotableMember,
                                    onDeleteNotableMember = viewModel::deleteNotableMember,
                                    onOpenSmartMembership = {
                                        navController.navigate(
                                            BetmoRoutes.smartMembership(SmartMembershipCategory.UNIVERSITY.key)
                                        ) { launchSingleTop = true }
                                    },
                                    introVideoUrl = btmoShowcaseConfig.orgVideoUrl(OrgIntroVideoCategory.UNIVERSITY),
                                    introVideoCoverUrl = btmoShowcaseConfig.orgCoverUrl(OrgIntroVideoCategory.UNIVERSITY),
                                    isEditor = isEditor,
                                    onOpenInAppUrl = openInAppUrl,
                                    onUploadIntroMedia = viewModel::uploadSpaceMediaFile,
                                    onSaveIntroVideo = { videoUrl, coverUrl ->
                                        viewModel.saveBtmoShowcaseConfig(
                                            btmoShowcaseConfig.withOrgVideo(OrgIntroVideoCategory.UNIVERSITY, videoUrl, coverUrl)
                                        )
                                    }
                                )
                            }

                            composable(BetmoRoutes.AZAD_KANOON) {
                                val azadOrg = organizations.firstOrNull { it.id == "org_azad_kanoon_honari" }
                                    ?: SeedData.defaultOrganizations.firstOrNull { it.id == "org_azad_kanoon_honari" }
                                AzadKanoonScreen(
                                    session = portalSession,
                                    organization = azadOrg,
                                    memberships = orgMemberships,
                                    events = events,
                                    mediaItems = mediaItems,
                                    contactSettings = contactSettings,
                                    onRequestMembership = { trackKey, subUnit ->
                                        requireAuthOr(BetmoRoutes.AZAD_KANOON) {
                                            viewModel.requestOrgMembership(
                                                azadOrg?.id ?: "org_azad_kanoon_honari",
                                                trackKey,
                                                subUnit
                                            )
                                        }
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.AZAD_KANOON
                                        showGuestAuthDialog = true
                                    },
                                    onOpenVideo = { mediaId ->
                                        navController.navigate(BetmoRoutes.video(mediaId)) { launchSingleTop = true }
                                    },
                                    onOpenPrograms = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onBackToOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                    notableMembers = notableMembers,
                                    onUploadMemberPhoto = { fileName, bytes, mime, onUploaded, _ ->
                                        viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
                                    },
                                    onSaveNotableMember = viewModel::saveNotableMember,
                                    onDeleteNotableMember = viewModel::deleteNotableMember
                                )
                            }

                            composable(BetmoRoutes.SECTOR_CIVIC) {
                                CivicSectorScreen(
                                    session = portalSession,
                                    organizations = organizations,
                                    memberships = orgMemberships,
                                    events = events,
                                    campaigns = campaigns,
                                    stores = stores,
                                    venues = venues,
                                    contactSettings = contactSettings,
                                    onRequestMembership = { orgId, trackKey, subUnit ->
                                        requireAuthOr(BetmoRoutes.SECTOR_CIVIC) {
                                            viewModel.requestOrgMembership(orgId, trackKey, subUnit)
                                        }
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.SECTOR_CIVIC
                                        showGuestAuthDialog = true
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenStores = {
                                        navController.navigate(BetmoRoutes.STORES) { launchSingleTop = true }
                                    },
                                    onOpenPrograms = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenCampaigns = {
                                        navController.navigate(BetmoRoutes.CAMPAIGNS) { launchSingleTop = true }
                                    },
                                    onOpenBargRizan = {
                                        navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenPosition = { pos ->
                                        viewModel.selectPosition(pos)
                                        navController.navigate(BetmoRoutes.positionDetail(pos.key)) { launchSingleTop = true }
                                    },
                                    onBackToOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                    onOpenMusiciansSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                    },
                                    notableMembers = notableMembers,
                                    onUploadMemberPhoto = { fileName, bytes, mime, onUploaded, _ ->
                                        viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
                                    },
                                    onSaveNotableMember = viewModel::saveNotableMember,
                                    onDeleteNotableMember = viewModel::deleteNotableMember,
                                    onOpenSmartMembership = {
                                        navController.navigate(
                                            BetmoRoutes.smartMembership(SmartMembershipCategory.FREE_CITIZEN.key)
                                        ) { launchSingleTop = true }
                                    },
                                    introVideoUrl = btmoShowcaseConfig.orgVideoUrl(OrgIntroVideoCategory.CIVIC),
                                    introVideoCoverUrl = btmoShowcaseConfig.orgCoverUrl(OrgIntroVideoCategory.CIVIC),
                                    isEditor = isEditor,
                                    onOpenInAppUrl = openInAppUrl,
                                    onUploadIntroMedia = viewModel::uploadSpaceMediaFile,
                                    onSaveIntroVideo = { videoUrl, coverUrl ->
                                        viewModel.saveBtmoShowcaseConfig(
                                            btmoShowcaseConfig.withOrgVideo(OrgIntroVideoCategory.CIVIC, videoUrl, coverUrl)
                                        )
                                    }
                                )
                            }

                            composable(BetmoRoutes.SECTOR_MUSICIANS) {
                                MusiciansSectorScreen(
                                    session = portalSession,
                                    organizations = organizations,
                                    memberships = orgMemberships,
                                    events = events,
                                    workshops = workshops,
                                    stores = stores,
                                    venues = venues,
                                    mediaItems = mediaItems,
                                    contactSettings = contactSettings,
                                    hasVerifiedSpecializedAccess = hasVerifiedSpecializedAccess,
                                    onRequestMembership = { orgId, trackKey, subUnit ->
                                        requireAuthOr(BetmoRoutes.SECTOR_MUSICIANS) {
                                            viewModel.requestOrgMembership(orgId, trackKey, subUnit)
                                        }
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.SECTOR_MUSICIANS
                                        showGuestAuthDialog = true
                                    },
                                    onOpenBand = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    },
                                    onOpenClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    onOpenSaraye = {
                                        navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                    },
                                    onOpenPrograms = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenStores = {
                                        navController.navigate(BetmoRoutes.STORES) { launchSingleTop = true }
                                    },
                                    onOpenVideo = { mediaId ->
                                        navController.navigate(BetmoRoutes.video(mediaId)) { launchSingleTop = true }
                                    },
                                    onOpenPosition = { pos ->
                                        viewModel.selectPosition(pos)
                                        navController.navigate(BetmoRoutes.positionDetail(pos.key)) { launchSingleTop = true }
                                    },
                                    onBackToOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenStudentSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_STUDENT) { launchSingleTop = true }
                                    },
                                    onOpenUniversitySector = {
                                        navController.navigate(BetmoRoutes.SECTOR_UNIVERSITY) { launchSingleTop = true }
                                    },
                                    onOpenCivicSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_CIVIC) { launchSingleTop = true }
                                    },
                                    onOpenIndependentSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                    },
                                    onOpenOrganization = { orgId ->
                                        navController.navigate(BetmoRoutes.orgDetail(orgId)) { launchSingleTop = true }
                                    },
                                    notableMembers = notableMembers,
                                    onUploadMemberPhoto = { fileName, bytes, mime, onUploaded, _ ->
                                        viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
                                    },
                                    onSaveNotableMember = viewModel::saveNotableMember,
                                    onDeleteNotableMember = viewModel::deleteNotableMember,
                                    isAuthenticated = portalSession.authenticated,
                                    onOpenAuth = { registerMode ->
                                        onOpenAuth(registerMode, BetmoRoutes.SECTOR_MUSICIANS)
                                    },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    onOpenSmartMembership = {
                                        navController.navigate(
                                            BetmoRoutes.smartMembership(SmartMembershipCategory.EXTERNAL_MUSICIAN.key)
                                        ) { launchSingleTop = true }
                                    },
                                    introVideoUrl = btmoShowcaseConfig.orgVideoUrl(OrgIntroVideoCategory.MUSICIANS),
                                    introVideoCoverUrl = btmoShowcaseConfig.orgCoverUrl(OrgIntroVideoCategory.MUSICIANS),
                                    isEditor = isEditor,
                                    onOpenInAppUrl = openInAppUrl,
                                    onUploadIntroMedia = viewModel::uploadSpaceMediaFile,
                                    onSaveIntroVideo = { videoUrl, coverUrl ->
                                        viewModel.saveBtmoShowcaseConfig(
                                            btmoShowcaseConfig.withOrgVideo(OrgIntroVideoCategory.MUSICIANS, videoUrl, coverUrl)
                                        )
                                    }
                                )
                            }

                            composable(BetmoRoutes.SECTOR_INDEPENDENT) {
                                // Legacy route unified into the consolidated Musicians & External Musicians category
                                MusiciansSectorScreen(
                                    session = portalSession,
                                    organizations = organizations,
                                    memberships = orgMemberships,
                                    events = events,
                                    workshops = workshops,
                                    stores = stores,
                                    venues = venues,
                                    mediaItems = mediaItems,
                                    contactSettings = contactSettings,
                                    hasVerifiedSpecializedAccess = hasVerifiedSpecializedAccess,
                                    onRequestMembership = { orgId, trackKey, subUnit ->
                                        requireAuthOr(BetmoRoutes.SECTOR_MUSICIANS) {
                                            viewModel.requestOrgMembership(orgId, trackKey, subUnit)
                                        }
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.SECTOR_MUSICIANS
                                        showGuestAuthDialog = true
                                    },
                                    onOpenBand = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    },
                                    onOpenClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    onOpenSaraye = {
                                        navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                    },
                                    onOpenPrograms = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenStores = {
                                        navController.navigate(BetmoRoutes.STORES) { launchSingleTop = true }
                                    },
                                    onOpenVideo = { mediaId ->
                                        navController.navigate(BetmoRoutes.video(mediaId)) { launchSingleTop = true }
                                    },
                                    onOpenPosition = { pos ->
                                        viewModel.selectPosition(pos)
                                        navController.navigate(BetmoRoutes.positionDetail(pos.key)) { launchSingleTop = true }
                                    },
                                    onBackToOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenStudentSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_STUDENT) { launchSingleTop = true }
                                    },
                                    onOpenUniversitySector = {
                                        navController.navigate(BetmoRoutes.SECTOR_UNIVERSITY) { launchSingleTop = true }
                                    },
                                    onOpenCivicSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_CIVIC) { launchSingleTop = true }
                                    },
                                    onOpenIndependentSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                    },
                                    onOpenOrganization = { orgId ->
                                        navController.navigate(BetmoRoutes.orgDetail(orgId)) { launchSingleTop = true }
                                    },
                                    notableMembers = notableMembers,
                                    onUploadMemberPhoto = { fileName, bytes, mime, onUploaded, _ ->
                                        viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
                                    },
                                    onSaveNotableMember = viewModel::saveNotableMember,
                                    onDeleteNotableMember = viewModel::deleteNotableMember,
                                    isAuthenticated = portalSession.authenticated,
                                    onOpenAuth = { registerMode ->
                                        onOpenAuth(registerMode, BetmoRoutes.SECTOR_MUSICIANS)
                                    },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    onOpenSmartMembership = {
                                        navController.navigate(
                                            BetmoRoutes.smartMembership(SmartMembershipCategory.EXTERNAL_MUSICIAN.key)
                                        ) { launchSingleTop = true }
                                    },
                                    introVideoUrl = btmoShowcaseConfig.orgVideoUrl(OrgIntroVideoCategory.MUSICIANS),
                                    introVideoCoverUrl = btmoShowcaseConfig.orgCoverUrl(OrgIntroVideoCategory.MUSICIANS),
                                    isEditor = isEditor,
                                    onOpenInAppUrl = openInAppUrl,
                                    onUploadIntroMedia = viewModel::uploadSpaceMediaFile,
                                    onSaveIntroVideo = { videoUrl, coverUrl ->
                                        viewModel.saveBtmoShowcaseConfig(
                                            btmoShowcaseConfig.withOrgVideo(OrgIntroVideoCategory.MUSICIANS, videoUrl, coverUrl)
                                        )
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.ORG_DETAIL,
                                arguments = listOf(navArgument("orgId") { type = NavType.StringType })
                            ) { entry ->
                                val orgId = Uri.decode(entry.arguments?.getString("orgId").orEmpty())
                                val org = organizations.firstOrNull { it.id == orgId }
                                    ?: SeedData.defaultOrganizations.firstOrNull { it.id == orgId }
                                val secMembership = sectionMemberships.firstOrNull {
                                    it.userId == portalSession.userId &&
                                        it.sectionType == SectionType.ORGANIZATION &&
                                        it.sectionId == orgId
                                }
                                val legacyOrgActive = orgMemberships.any {
                                    it.userId == portalSession.userId &&
                                        it.organizationId == orgId &&
                                        it.status.equals("APPROVED", true)
                                }
                                ConnectedSocialSpaceHost(
                                    viewModel = viewModel,
                                    sectionType = "ORGANIZATION",
                                    sectionId = orgId,
                                    fallbackTitle = org?.name.orEmpty().ifBlank { "تشکل موسیقی" },
                                    fallbackSubtitle = org?.categoryType.orEmpty(),
                                    fallbackDescription = org?.description.orEmpty(),
                                    fallbackImageUrl = org?.imageUrl.orEmpty(),
                                    fallbackBackdropRes = R.drawable.img_hero_music_world,
                                    bannerPlacement = "ALL",
                                    currentRouteForAuth = BetmoRoutes.orgDetail(orgId),
                                    requireAuthOr = requireAuthOr,
                                    onOpenAuth = {
                                        pendingAuthRoute = BetmoRoutes.orgDetail(orgId)
                                        showGuestAuthDialog = true
                                    },
                                    onBack = { navController.popBackStack() },
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    onOpenChatHub = { rId ->
                                        navController.navigate(BetmoRoutes.chatHub(rId)) { launchSingleTop = true }
                                    },
                                    onOpenEvent = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    onOpenWorkshop = { wid ->
                                        navController.navigate(BetmoRoutes.workshop(wid)) { launchSingleTop = true }
                                    },
                                    onOpenSupport = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    extraExclusiveContent = {
                                        LiveAudioRoomsSection(
                                            sectionType = SectionType.ORGANIZATION,
                                            sectionId = orgId,
                                            sectionTitle = org?.name.orEmpty(),
                                            portalSession = portalSession,
                                            rooms = audioRooms,
                                            currentSectionStatus = secMembership?.effectiveStatus(),
                                            legacySectionActive = legacyOrgActive,
                                            onRequireAuth = {
                                                pendingAuthRoute = BetmoRoutes.orgDetail(orgId)
                                                showGuestAuthDialog = true
                                            },
                                            onJoinRoom = { roomId ->
                                                requireAuthOr(BetmoRoutes.orgDetail(orgId)) {
                                                    viewModel.joinAudioRoom(roomId)
                                                }
                                            },
                                            onCreateRoom = { title, desc, access ->
                                                requireAuthOr(BetmoRoutes.orgDetail(orgId)) {
                                                    viewModel.createAudioRoom(
                                                        title = title,
                                                        description = desc,
                                                        sectionType = SectionType.ORGANIZATION,
                                                        sectionId = orgId,
                                                        sectionTitle = org?.name.orEmpty(),
                                                        accessLevel = access
                                                    )
                                                }
                                            }
                                        )
                                    },
                                    extraAboutContent = {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            if (org != null) {
                                                SpaceLegacyInfoCard("خدمات تشکل", org.services)
                                                SpaceLegacyInfoCard("راه‌های ارتباطی", org.contactInfo)
                                                OrganizationAtlasAngelsSection(
                                                    organizationName = org.name,
                                                    notableMembers = notableMembers,
                                                    currentUserName = portalSession.displayName,
                                                    canManageCards = portalSession.canManageNotableMemberCards,
                                                    onUploadPhoto = { fileName, bytes, mime, onUploaded, _ ->
                                                        viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
                                                    },
                                                    onSaveMember = viewModel::saveNotableMember,
                                                    onDeleteMember = viewModel::deleteNotableMember
                                                )
                                            }
                                            SectionMembershipUserCard(
                                                sectionType = SectionType.ORGANIZATION,
                                                sectionId = orgId,
                                                sectionTitle = org?.name.orEmpty(),
                                                portalSession = portalSession,
                                                membership = secMembership,
                                                onRequireAuth = {
                                                    pendingAuthRoute = BetmoRoutes.orgDetail(orgId)
                                                    showGuestAuthDialog = true
                                                },
                                                onRequestMembership = { note ->
                                                    requireAuthOr(BetmoRoutes.orgDetail(orgId)) {
                                                        viewModel.requestSectionMembership(
                                                            sectionType = SectionType.ORGANIZATION,
                                                            sectionId = orgId,
                                                            sectionTitle = org?.name.orEmpty(),
                                                            requestNote = note
                                                        )
                                                    }
                                                }
                                            )
                                            BetmoContactFooter(
                                                contactSettings = contactSettings,
                                                onOpenContactPage = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } }
                                            )
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.POSITIONS) {
                                PositionsHubScreen(
                                    positions = positionsConfig,
                                    activePosition = activePosition,
                                    portalSession = portalSession,
                                    onSelectAndOpenPosition = { posConfig ->
                                        viewModel.selectPosition(UserPosition.fromRaw(posConfig.positionKey))
                                        navController.navigate(BetmoRoutes.positionDetail(posConfig.positionKey)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenElevator = { showElevatorModal = true },
                                    onOpenBand = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.POSITION_DETAIL,
                                arguments = listOf(navArgument("posKey") { type = NavType.StringType })
                            ) { entry ->
                                val posKey = Uri.decode(entry.arguments?.getString("posKey").orEmpty())
                                val config = positionsConfig.firstOrNull { it.positionKey.equals(posKey, true) }
                                    ?: SeedData.defaultPositions.firstOrNull { it.positionKey.equals(posKey, true) }
                                PositionDetailScreen(
                                    positionConfig = config,
                                    portalSession = portalSession,
                                    contactSettings = contactSettings,
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenEvents = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenBargRizan = {
                                        navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenHouses = {
                                        navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                    },
                                    onOpenClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    onOpenChatHub = {
                                        navigateWithSpecializedCheck(BetmoRoutes.chatHub())
                                    },
                                    onOpenAngelsSkillCenter = {
                                        navController.navigate(BetmoRoutes.ANGELS_SKILL_CENTER) { launchSingleTop = true }
                                    },
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        requireAuthOr(BetmoRoutes.positionDetail(posKey)) {
                                            viewModel.submitRequest(name, phone, type, target, desc)
                                        }
                                    },
                                    onSubmitRequestWithIdentity = { f, l, u, p, rt, tt, d, ow ->
                                        requireAuthOr(BetmoRoutes.positionDetail(posKey)) {
                                            submitRequestWithIdentityAction(f, l, u, p, rt, tt, d, ow)
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.ANGELS_SKILL_CENTER) {
                                AngelsSkillCenterScreen(
                                    portalSession = portalSession,
                                    pages = pages,
                                    contactSettings = contactSettings,
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        requireAuthOr(BetmoRoutes.ANGELS_SKILL_CENTER) {
                                            viewModel.submitRequest(name, phone, type, target, desc)
                                        }
                                    },
                                    onBackToAngels = {
                                        navController.navigate(BetmoRoutes.positionDetail(UserPosition.ANGELS.key)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(BetmoRoutes.SARAYE_NAVAZANDEGAN) {
                                SarayeNavazandeganScreen(
                                    houses = houses,
                                    selectedHouseId = selectedHouseId,
                                    contactSettings = contactSettings,
                                    onSelectPrimaryHouse = { houseId ->
                                        requireAuthOr(BetmoRoutes.SARAYE_NAVAZANDEGAN) {
                                            viewModel.selectPrimaryHouse(houseId)
                                        }
                                    },
                                    onOpenInternalSpace = { house ->
                                        navController.navigate(BetmoRoutes.house(house.id)) { launchSingleTop = true }
                                    },
                                    onOpenPublicBargRizan = {
                                        navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenHouseDetail = { houseId ->
                                        navController.navigate(BetmoRoutes.house(houseId)) { launchSingleTop = true }
                                    },
                                    portalSession = portalSession,
                                    onSaveHouse = viewModel::saveHouse,
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.SARAYE_NAVAZANDEGAN
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitHouseMembership = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.SARAYE_NAVAZANDEGAN) {
                                            submitUnifiedAction("HOUSE_MEMBER", "SARAYE", kind, f, l, p, note, ow)
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.CLUBS) {
                                ClubsScreen(
                                    clubs = clubs,
                                    joinedClubIds = joinedClubIds,
                                    contactSettings = contactSettings,
                                    onToggleJoinClub = { clubId ->
                                        requireAuthOr(BetmoRoutes.CLUBS) {
                                            viewModel.toggleClubMembership(clubId)
                                        }
                                    },
                                    onOpenInternalSpace = { club ->
                                        navController.navigate(BetmoRoutes.socialSpace("CLUB", club.id)) { launchSingleTop = true }
                                    },
                                    onOpenPublicBargRizan = {
                                        navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    portalSession = portalSession,
                                    internalBanners = internalBanners,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    mediaItems = mediaItems,
                                    bargRizanEntries = bargRizanEntries,
                                    onOpenVideo = { mediaId ->
                                        navController.navigate(BetmoRoutes.video(mediaId)) { launchSingleTop = true }
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    isAuthenticated = portalSession.authenticated,
                                    onOpenAuth = { registerMode ->
                                        onOpenAuth(registerMode, BetmoRoutes.CLUBS)
                                    },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    onOpenQuickAccess = navigateToAccess,
                                    eventTimers = eventTimers,
                                    onOpenInAppUrl = openInAppUrl,
                                    clubPublicPrograms = clubPublicPrograms,
                                    currentUserName = currentUserName,
                                    onOpenBtmo = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenGeneralClub = {
                                        navController.navigate(
                                            BetmoRoutes.performances(tab = "SOCIETY", clubTarget = "GENERAL")
                                        ) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenSpecializedClubs = {
                                        navController.navigate(
                                            BetmoRoutes.performances(tab = "SOCIETY", clubTarget = "SPECIALIZED")
                                        ) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenEvents = {
                                        navController.navigate(BetmoRoutes.programs(0)) { launchSingleTop = true }
                                    },
                                    onSaveClub = viewModel::saveClub,
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.CLUBS
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitClubMembershipUnified = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.CLUBS) {
                                            submitUnifiedAction("CLUB_MEMBER", "CLUBS", kind, f, l, p, note, ow)
                                        }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.CHAT_HUB,
                                arguments = listOf(
                                    navArgument("roomId") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { entry ->
                                val roomId = Uri.decode(entry.arguments?.getString("roomId").orEmpty())
                                BtmoChatHubScreen(
                                    portalSession = portalSession,
                                    chatRooms = chatRooms,
                                    chatMessages = chatMessages,
                                    blockedUsers = blockedUsers,
                                    organizations = organizations,
                                    groupProductions = groupProductions,
                                    initialRoomId = roomId,
                                    onOpenAuth = {
                                        pendingAuthRoute = BetmoRoutes.chatHub(roomId)
                                        showGuestAuthDialog = true
                                    },
                                    onAcceptChatRules = { viewModel.acceptChatRules() },
                                    onCreateRoom = { title, rType, scopeKey ->
                                        viewModel.createChatRoom(title, rType, scopeKey)
                                    },
                                    onPostMessage = { rId, mType, text, attach ->
                                        viewModel.postChatMessage(rId, mType, text, attach)
                                    },
                                    onReportViolation = { rId, mId, uId, uName, reason ->
                                        viewModel.reportChatViolation(rId, mId, uId, uName, reason)
                                    },
                                    onBlockUser = { uId, uName ->
                                        viewModel.blockChatUser(uId, uName)
                                    },
                                    onSubmitGroupProduction = { title, membersSummary, orgId, orgTitle, actType, genre, inst, details, venue ->
                                        viewModel.submitGroupProduction(
                                            title = title,
                                            membersSummary = membersSummary,
                                            organizationId = orgId,
                                            organizationTitle = orgTitle,
                                            activityType = actType,
                                            genre = genre,
                                            neededInstruments = inst,
                                            projectDetails = details,
                                            rehearsalVenue = venue
                                        )
                                    },
                                    chatUploadState = chatUploadState,
                                    managedUsers = managedUsers,
                                    onCreateRoomExtended = { title, rType, scopeKey, memberIds, description ->
                                        viewModel.createChatRoom(title, rType, scopeKey, memberIds, description)
                                    },
                                    onPostMessageExtended = { rId, mType, text, attach, replyId, replyPrev, aName, aSize, aMime ->
                                        viewModel.postChatMessage(rId, mType, text, attach, replyId, replyPrev, aName, aSize, aMime)
                                    },
                                    onManageMembers = { rId, addUId, removeUId ->
                                        viewModel.manageChatRoomMembers(rId, addUId, removeUId)
                                    },
                                    onUploadFile = { rId, fName, fSize, fMime, openStream ->
                                        viewModel.uploadAndPrepareChatAttachment(rId, fName, fSize, fMime, openStream)
                                    },
                                    onCancelUpload = { viewModel.cancelChatUpload() },
                                    onClearUpload = { viewModel.clearChatUploadState() },
                                    onMarkRoomRead = { rId -> viewModel.markChatMessagesRead(rId) },
                                    onCheckSubscribedChatAccess = { r -> viewModel.checkSubscribedChatAccess(r) },
                                    onOpenSubscriptionSpace = { r ->
                                        val cleanType = r.roomType.trim().uppercase()
                                        val cleanScope = r.scopeKey.trim().removePrefix("venue_").removePrefix("room_")
                                        if (cleanType == "HOUSE") {
                                            val matchedHouse = houses.firstOrNull {
                                                it.id == r.scopeKey.trim() || it.id == cleanScope
                                            }
                                            if (matchedHouse != null) {
                                                navController.navigate(BetmoRoutes.house(matchedHouse.id)) { launchSingleTop = true }
                                            } else {
                                                navController.navigate(BetmoRoutes.performances("HOUSE")) { launchSingleTop = true }
                                            }
                                        } else if (cleanType == "CLUB") {
                                            val matchedClub = venues.firstOrNull {
                                                it.venueType == "CLUB" &&
                                                    (it.id == r.scopeKey.trim() || it.id == "venue_$cleanScope" || it.id.removePrefix("venue_") == cleanScope)
                                            }
                                            if (matchedClub != null) {
                                                navController.navigate(BetmoRoutes.venue(matchedClub.id)) { launchSingleTop = true }
                                            } else {
                                                navController.navigate(BetmoRoutes.performances("CLUB")) { launchSingleTop = true }
                                            }
                                        }
                                    },
                                    chatModerationState = chatModerationState,
                                    onlinePresenceUsers = onlinePresenceUsers,
                                    onToggleReaction = { _, mId, emoji ->
                                        viewModel.toggleChatMessageReaction(mId, emoji)
                                    },
                                    onAdminDeleteMessage = { _, mId ->
                                        viewModel.adminDeleteChatMessage(mId)
                                    },
                                    onUploadMediaBytes = { folder, fName, bytes, mime, fallback, cb ->
                                        viewModel.uploadPortalMediaBytes(folder, fName, bytes, mime, fallback, cb)
                                    },
                                    onPostVoiceMessage = { rId, audioUrl, fName, sizeBytes, durationSec ->
                                        viewModel.postChatMessage(
                                            roomId = rId,
                                            messageType = "VOICE",
                                            text = "پیام صوتی (${durationSec} ثانیه)",
                                            attachmentUrl = audioUrl,
                                            attachmentName = fName,
                                            attachmentSizeBytes = sizeBytes,
                                            attachmentMime = "audio/mp4",
                                            durationSec = durationSec
                                        )
                                    },
                                    teamForumAuthorizedUserIds = teamForumAuthorizedUserIds,
                                    teamForumAccessStatus = teamForumAccessStatus,
                                    teamForumCanManage = teamForumCanManage,
                                    teamForumMembers = teamForumMembers,
                                    teamForumLookupResults = teamForumLookupResults,
                                    teamForumLookupLoading = teamForumLookupLoading,
                                    teamForumLookupError = teamForumLookupError,
                                    onLookupTeamForumUsers = viewModel::lookupTeamForumUsers,
                                    onClearTeamForumLookup = viewModel::clearTeamForumLookup,
                                    onChangeTeamForumMemberAccess = viewModel::changeTeamForumMemberAccess,
                                    onRefreshTeamForumAccess = viewModel::refreshTeamForumAccess,
                                    chatRoomHasMore = chatRoomHasMore,
                                    onUpdateTeamForumAccess = viewModel::updateTeamForumMemberAccess,
                                    onRefreshRoomMessages = { rId ->
                                        viewModel.refreshChatRoomMessages(rId)
                                    },
                                    onLoadOlderMessages = { rId, beforeId ->
                                        viewModel.loadOlderChatMessages(rId, beforeId)
                                    },
                                    onOpenMemberProfile = { identifier, displayName, username, avatarUrl, roleLabel ->
                                        viewModel.openPublicMemberProfile(
                                            identifier = identifier,
                                            fallbackDisplayName = displayName,
                                            fallbackUsername = username,
                                            fallbackAvatarUrl = avatarUrl,
                                            fallbackRoleLabel = roleLabel
                                        )
                                    },
                                    chatAppearancePreferences = chatAppearancePreferences,
                                    onUpdateChatAppearance = { prefs -> viewModel.updateChatAppearancePreferences(prefs) },
                                    onUploadCustomChatBackground = { fName, fSize, fMime, openStream ->
                                        viewModel.uploadCustomChatBackground(fName, fSize, fMime, openStream)
                                    },
                                    stagedCustomChatBackgroundUrl = stagedCustomChatBackgroundUrl,
                                    onClearStagedCustomChatBackground = { viewModel.clearStagedCustomChatBackground() },
                                    chatConnectionStatus = chatConnectionStatus,
                                    chatOnlineCountByRoom = chatOnlineCountByRoom,
                                    typingIndicatorsByRoom = typingIndicatorsByRoom,
                                    chatUploadConfig = chatUploadConfig,
                                    pendingChatUploads = pendingChatUploads,
                                    stagedChatAttachments = stagedChatAttachments,
                                    composerLinkPreview = composerLinkPreview,
                                    onUploadMultipleImages = { rId, items ->
                                        viewModel.uploadMultipleChatImages(rId, items)
                                    },
                                    onCancelPendingUpload = { taskId -> viewModel.cancelPendingChatUpload(taskId) },
                                    onRetryPendingUpload = { taskId -> viewModel.retryPendingChatUpload(taskId) },
                                    onRemoveStagedAttachment = { url -> viewModel.removeStagedChatAttachment(url) },
                                    onPostMessageWithAttachments = { rId, mType, text, attachments, replyId, replyPrev, replySenderName ->
                                        viewModel.postChatMessage(
                                            roomId = rId,
                                            messageType = mType,
                                            text = text,
                                            attachmentUrl = attachments.firstOrNull()?.url.orEmpty(),
                                            replyToId = replyId,
                                            replyPreview = replyPrev,
                                            attachmentName = attachments.firstOrNull()?.name.orEmpty(),
                                            attachmentSizeBytes = attachments.sumOf { it.sizeBytes },
                                            attachmentMime = attachments.firstOrNull()?.mimeType.orEmpty(),
                                            replyToSenderName = replySenderName,
                                            attachments = attachments
                                        )
                                    },
                                    onEditMessage = { mId, newText -> viewModel.editChatMessage(mId, newText) },
                                    onDeleteMessage = { _, mId -> viewModel.deleteChatMessage(mId) },
                                    onForwardMessages = { msgs, targetRoomId -> viewModel.forwardChatMessages(msgs, targetRoomId) },
                                    onRetryFailedMessage = { failed -> viewModel.retryFailedChatMessage(failed) },
                                    onConnectRoomRealtime = { rId -> viewModel.connectToChatRoomRealtime(rId) },
                                    onDisconnectRealtime = { viewModel.disconnectChatRealtime() },
                                    onSendTyping = { rId, isTyping -> viewModel.sendChatTyping(rId, isTyping) },
                                    onComposerTextChangedForLinkPreview = { txt -> viewModel.onComposerTextChangedForLinkPreview(txt) },
                                    onDismissLinkPreview = { viewModel.dismissComposerLinkPreview() },
                                    pinnedRoomIds = pinnedChatRoomIds,
                                    onTogglePinRoom = { rId -> viewModel.togglePinChatRoom(rId) },
                                    pinnedMessageByRoom = pinnedChatMessageByRoom,
                                    onTogglePinMessage = { rId, mId -> viewModel.togglePinChatMessage(rId, mId) },
                                    canSupportRoomCall = { targetRoom -> viewModel.canSupportRoomAudioCall(targetRoom) },
                                    onStartOrJoinRoomCall = { targetRoom -> viewModel.startOrJoinRoomAudioCall(targetRoom) }
                                )
                            }

                            composable(BetmoRoutes.AMBASSADOR_PORTAL) {
                                AmbassadorPortalScreen(
                                    portalSession = portalSession,
                                    organizations = organizations,
                                    requests = requests,
                                    contactSettings = contactSettings,
                                    onSubmitAmbassadorReferral = { candidateName, candidatePhone, orgId, targetTitle, instrument, notes ->
                                        requireAuthOr(BetmoRoutes.AMBASSADOR_PORTAL) {
                                            viewModel.submitRequest(
                                                userName = candidateName,
                                                phone = candidatePhone,
                                                requestType = "AMBASSADOR_REFERRAL",
                                                targetTitle = targetTitle,
                                                description = notes,
                                                organizationId = orgId,
                                                instrument = instrument
                                            )
                                        }
                                    },
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        viewModel.submitRequest(name, phone, type, target, desc)
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onSubmitAmbassadorWithLiaisons = { fullName, phone, orgName, orgType, schoolOrOrgName, liaisons, notes, onResult ->
                                        viewModel.submitAmbassadorApplicationWithLiaisons(
                                            fullName = fullName,
                                            phone = phone,
                                            orgName = orgName,
                                            orgType = orgType,
                                            schoolOrOrgName = schoolOrOrgName,
                                            liaisons = liaisons,
                                            notes = notes,
                                            onResult = onResult
                                        )
                                    },
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.AMBASSADOR_PORTAL
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitUnifiedMembership = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.AMBASSADOR_PORTAL) {
                                            submitUnifiedAction("AMBASSADOR_PORTAL", "AMBASSADOR_PORTAL", kind, f, l, p, note, ow)
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.ATLAS_PORTAL) {
                                AtlasPortalScreen(
                                    portalSession = portalSession,
                                    organizations = organizations,
                                    contactSettings = contactSettings,
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        viewModel.submitRequest(name, phone, type, target, desc)
                                    },
                                    onOpenAboutBtmo = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    notableMembers = notableMembers,
                                    onUploadMemberPhoto = { fileName, bytes, mime, onUploaded, _ ->
                                        viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
                                    },
                                    onSaveNotableMember = viewModel::saveNotableMember,
                                    onDeleteNotableMember = viewModel::deleteNotableMember,
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.ATLAS_PORTAL
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitUnifiedMembership = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.ATLAS_PORTAL) {
                                            submitUnifiedAction("ATLAS_PORTAL", "ATLAS_PORTAL", kind, f, l, p, note, ow)
                                        }
                                    },
                                    onSubmitRequestWithIdentity = { f, l, u, p, rt, tt, d, ow ->
                                        submitRequestWithIdentityAction(f, l, u, p, rt, tt, d, ow)
                                    }
                                )
                            }

                            composable(BetmoRoutes.COLORFUL_PORTALS) {
                                ColorfulAssociationsPortalScreen(
                                    portalSession = portalSession,
                                    organizations = organizations,
                                    contactSettings = contactSettings,
                                    onRequestOrgMembership = { orgId, trackKey, subUnit ->
                                        requireAuthOr(BetmoRoutes.COLORFUL_PORTALS) {
                                            viewModel.requestOrgMembership(orgId, trackKey, subUnit)
                                        }
                                    },
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        requireAuthOr(BetmoRoutes.COLORFUL_PORTALS) {
                                            viewModel.submitRequest(name, phone, type, target, desc)
                                        }
                                    },
                                    onOpenAboutBtmo = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(BetmoRoutes.GOLDEN_ANGELS_PORTAL) {
                                GoldenAngelsPortalScreen(
                                    portalSession = portalSession,
                                    organizations = organizations,
                                    contactSettings = contactSettings,
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        viewModel.submitRequest(name, phone, type, target, desc)
                                    },
                                    onOpenAboutBtmo = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenAngelsSkillCenter = {
                                        navController.navigate(BetmoRoutes.ANGELS_SKILL_CENTER) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.GOLDEN_ANGELS_PORTAL
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitUnifiedMembership = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.GOLDEN_ANGELS_PORTAL) {
                                            submitUnifiedAction("GOLDEN_ANGELS_PORTAL", "GOLDEN_ANGELS_PORTAL", kind, f, l, p, note, ow)
                                        }
                                    },
                                    onSubmitRequestWithIdentity = { f, l, u, p, rt, tt, d, ow ->
                                        submitRequestWithIdentityAction(f, l, u, p, rt, tt, d, ow)
                                    }
                                )
                            }

                            composable(BetmoRoutes.PROFILE) {
                                LaunchedEffect(portalSession.authenticated, portalSession.userId, portalSession.isAdminSession) {
                                    if (portalSession.authenticated && !portalSession.isAdminSession) {
                                        viewModel.refreshMyServerRequests(showErrorToast = false)
                                    }
                                }
                                ProfileScreen(
                                    portalSession = portalSession,
                                    organizations = organizations,
                                    contactSettings = contactSettings,
                                    reduceMotion = reduceMotion,
                                    unreadNotificationsCount = unreadNotificationCount,
                                    onToggleReduceMotion = onToggleReduceMotion,
                                    onUpdateProfile = { fName, lName, age, inst, goal ->
                                        viewModel.updateOwnProfile(
                                            firstName = fName,
                                            lastName = lName,
                                            ageGroup = age,
                                            primaryInstrument = inst,
                                            goalSummary = goal
                                        )
                                    },
                                    onOpenAuth = { registerMode ->
                                        onOpenAuth(registerMode, BetmoRoutes.PROFILE)
                                    },
                                    onSignOut = onSignOut,
                                    onOpenNotifications = {
                                        navController.navigate(BetmoRoutes.NOTIFICATIONS) { launchSingleTop = true }
                                    },
                                    onOpenTickets = {
                                        navController.navigate(BetmoRoutes.SUPPORT_TICKETS) { launchSingleTop = true }
                                    },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    onOpenUserDataHub = if (
                                        com.example.data.model.isStrictUserDataHubRole(
                                            portalSession.role.backendValue,
                                            portalSession.isAdminSession
                                        )
                                    ) {
                                        {
                                            navController.navigate(BetmoRoutes.USER_DATA_HUB) {
                                                launchSingleTop = true
                                            }
                                        }
                                    } else null,
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    requests = if (portalSession.authenticated) {
                                        if (myServerRequests.isNotEmpty()) myServerRequests else requests
                                    } else emptyList(),
                                    joinedClubIds = if (portalSession.authenticated) joinedClubIds else emptySet(),
                                    clubs = clubs,
                                    houses = houses,
                                    selectedHouseId = if (portalSession.authenticated) selectedHouseId else null,
                                    orgMemberships = if (portalSession.authenticated) orgMemberships else emptyList(),
                                    spaceMemberships = if (portalSession.authenticated) spaceMemberships else emptyList(),
                                    onUpdateProfileWithMeta = { fName, lName, age, inst, goal, meta ->
                                        viewModel.updateOwnProfile(
                                            firstName = fName,
                                            lastName = lName,
                                            ageGroup = age,
                                            primaryInstrument = inst,
                                            goalSummary = goal,
                                            profileMeta = meta
                                        )
                                    },
                                    onUpdateFullProfile = { payload, done ->
                                        viewModel.updateOwnProfile(
                                            firstName = payload.firstName,
                                            lastName = payload.lastName,
                                            ageGroup = payload.ageGroup,
                                            primaryInstrument = payload.primaryInstrument,
                                            goalSummary = payload.goalSummary,
                                            profileMeta = emptyMap(),
                                            phone = payload.phone,
                                            position = payload.position,
                                            organizationId = payload.organizationId,
                                            role = payload.role,
                                            angelsStatus = payload.angelsStatus,
                                            avatarUrl = payload.avatarUrl,
                                            city = payload.city,
                                            specialty = payload.specialty,
                                            bio = payload.bio,
                                            onComplete = done
                                        )
                                    },
                                    onUploadAvatarBytes = { fileName, bytes, mimeType, fallbackUri, done ->
                                        viewModel.uploadPortalMediaBytes(
                                            folder = "avatars",
                                            fileName = fileName,
                                            bytes = bytes,
                                            mimeType = mimeType,
                                            fallbackLocalRef = fallbackUri,
                                            onResult = done
                                        )
                                    },
                                    profilePhotoUploadState = profilePhotoUploadState,
                                    onSetSingleAvatarUri = { uri -> viewModel.setSingleProfileAvatarFromUri(uri) },
                                    onDeleteSingleAvatar = { viewModel.deleteSingleProfileAvatar() },
                                    onUpdatePublicUsername = { newUsername, onDone ->
                                        viewModel.updateOwnPublicUsername(newUsername, onDone)
                                    },
                                    onShowFeedbackMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onRetryProfilePhotoUpload = {
                                        viewModel.retryLastProfilePhotoAction()
                                    },
                                    onDismissProfilePhotoError = {
                                        viewModel.clearProfilePhotoUploadError()
                                    },
                                    onOpenStudentOnboarding = {
                                        navController.navigate(BetmoRoutes.STUDENT_ONBOARDING) { launchSingleTop = true }
                                    },
                                    smartMembershipProfile = smartMembershipProfile,
                                    onOpenSmartMembership = { showResults ->
                                        navController.navigate(
                                            BetmoRoutes.smartMembership(
                                                category = smartMembershipProfile?.category?.key.orEmpty(),
                                                showResults = showResults
                                            )
                                        ) { launchSingleTop = true }
                                    },
                                    onOpenAboutUs = {
                                        navController.navigate(BetmoRoutes.ABOUT_US) { launchSingleTop = true }
                                    },
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isUnifiedMembershipLoading = unifiedMembershipLoading,
                                    onRefreshUnifiedMemberships = {
                                        viewModel.refreshMyUnifiedMemberships()
                                    },
                                    onSubmitUnifiedMembershipRequest = { key, note ->
                                        viewModel.submitUnifiedMembershipRequest(
                                            entitlementKey = key,
                                            source = "PROFILE",
                                            note = note
                                        )
                                    },
                                    activeAccountMode = activeAccountMode,
                                    hasSavedMainAccount = savedMainAccountSession != null,
                                    isAccountSwitching = isAccountSwitching,
                                    accountSwitchError = accountSwitchError,
                                    onSwitchAccountMode = { targetMode ->
                                        viewModel.switchAccountMode(
                                            target = targetMode,
                                            onRequireAuth = { onOpenAuth(false, BetmoRoutes.PROFILE) }
                                        )
                                    },
                                    onClearAccountSwitchError = {
                                        viewModel.clearAccountSwitchError()
                                    },
                                    isMyRequestsLoading = myServerRequestsLoading,
                                    myRequestsError = myServerRequestsError,
                                    onRefreshMyRequests = { viewModel.refreshMyServerRequests(showErrorToast = true) },
                                    onUpdateMyRequest = { reqId, action, desc, cb ->
                                        viewModel.updateMyServerRequest(
                                            requestId = reqId,
                                            action = action,
                                            description = desc,
                                            onResult = cb
                                        )
                                    },
                                    onTrackGuestRequest = { code, phone, cb ->
                                        viewModel.trackGuestRequestByCode(code, phone, cb)
                                    },
                                    personalPinState = personalPinState,
                                    onRefreshPersonalPin = { viewModel.refreshOwnPinStatus() },
                                    onVerifyPersonalPin = { pin, cb -> viewModel.verifyOwnPin(pin, cb) },
                                    onSetOrChangePersonalPin = { newPin, curPin, curPwd, cb ->
                                        viewModel.setOrChangeOwnPin(newPin, curPin, curPwd, cb)
                                    },
                                    onDisablePersonalPin = { curPin, curPwd, cb ->
                                        viewModel.disableOwnPin(curPin, curPwd, cb)
                                    }
                                )
                            }

                            composable(BetmoRoutes.USER_DATA_HUB) {
                                com.example.ui.datahub.UserDataHubScreen(
                                    authToken = portalSession.token.takeIf { portalSession.authenticated && it.isNotBlank() },
                                    role = portalSession.role.backendValue,
                                    isAdminSession = portalSession.isAdminSession,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(BetmoRoutes.ABOUT_US) {
                                AboutUsScreen(
                                    onBack = {
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(BetmoRoutes.PAYKARHA) {
                                PaykarhaHubScreen(
                                    contactSettings = contactSettings,
                                    onOpenAmbassadorPortal = {
                                        navController.navigate(BetmoRoutes.AMBASSADOR_PORTAL) { launchSingleTop = true }
                                    },
                                    onOpenColorfulAngels = {
                                        navController.navigate(BetmoRoutes.GOLDEN_ANGELS_PORTAL) { launchSingleTop = true }
                                    },
                                    onOpenAtlasPortal = {
                                        navController.navigate(BetmoRoutes.ATLAS_PORTAL) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(BetmoRoutes.CLINIC_MUSIC) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(mokScreenBackgroundFallback())
                                        .verticalScroll(rememberScrollState())
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MusicClinicContent(
                                        currentUserName = currentUserName,
                                        clinicDraft = musicClinicDraft,
                                        onClinicDraftChange = viewModel::updateMusicClinicDraft,
                                        onSubmitClinicRequestStructured = { name, phone, target, desc, instrument, onComplete ->
                                            viewModel.submitRequest(
                                                userName = name,
                                                phone = phone,
                                                requestType = "MUSIC_CLINIC",
                                                targetTitle = target,
                                                description = desc,
                                                instrument = instrument,
                                                onResult = onComplete
                                            )
                                        },
                                        clinicProblems = clinicProblems,
                                        unifiedMembershipOverview = myUnifiedMemberships,
                                        isAuthenticated = portalSession.authenticated,
                                        isSubmittingClinicMembership = unifiedMembershipSubmitting,
                                        onRequireAuthForClinicRequest = {
                                            onOpenAuth(false, BetmoRoutes.CLINIC_MUSIC)
                                        },
                                        onSubmitClinicMembershipRequest = { key, note ->
                                            requireAuthOr(BetmoRoutes.CLINIC_MUSIC) {
                                                viewModel.submitUnifiedMembershipRequest(
                                                    entitlementKey = key,
                                                    source = "MUSIC_CLINIC",
                                                    note = note
                                                )
                                            }
                                        }
                                    )
                                }
                            }

                            composable(
                                route = BetmoRoutes.INSTRUMENT,
                                arguments = listOf(navArgument("catId") { type = NavType.StringType })
                            ) { entry ->
                                val catId = Uri.decode(entry.arguments?.getString("catId").orEmpty())
                                val category = categories.firstOrNull { it.id == catId }
                                    ?: SeedData.homeInstrumentCategories.firstOrNull { it.id == catId }
                                    ?: SeedData.homeInstrumentCategories.first()
                                InstrumentCategoryScreen(
                                    category = category,
                                    artists = artists,
                                    pages = pages,
                                    mediaItems = mediaItems,
                                    links = externalLinks,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenArtist = { id -> navController.navigate(BetmoRoutes.artist(id)) },
                                    onOpenMedia = { id -> navController.navigate(BetmoRoutes.video(id)) },
                                    onOpenLink = openExternalLink,
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    portalSession = portalSession,
                                    instrumentCategories = categories.filter { it.sectionType == "HOME_INSTRUMENT" }.ifEmpty { SeedData.homeInstrumentCategories },
                                    onSaveArtist = viewModel::saveArtist,
                                    onDeleteArtist = viewModel::deleteArtist
                                )
                            }

                            composable(
                                route = BetmoRoutes.CUSTOM_CATEGORY,
                                arguments = listOf(navArgument("catId") { type = NavType.StringType })
                            ) { entry ->
                                val catId = Uri.decode(entry.arguments?.getString("catId").orEmpty())
                                val category = categories.firstOrNull { it.id == catId }
                                    ?: CategoryNode(id = catId, title = "بخش سفارشی")
                                InstrumentCategoryScreen(
                                    category = category,
                                    artists = artists,
                                    pages = pages,
                                    mediaItems = mediaItems,
                                    links = externalLinks,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenArtist = { id -> navController.navigate(BetmoRoutes.artist(id)) },
                                    onOpenMedia = { id -> navController.navigate(BetmoRoutes.video(id)) },
                                    onOpenLink = openExternalLink,
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    portalSession = portalSession,
                                    instrumentCategories = categories.filter { it.sectionType == "HOME_INSTRUMENT" }.ifEmpty { SeedData.homeInstrumentCategories },
                                    onSaveArtist = viewModel::saveArtist,
                                    onDeleteArtist = viewModel::deleteArtist
                                )
                            }

                            composable(
                                route = BetmoRoutes.ARTIST,
                                arguments = listOf(navArgument("artistId") { type = NavType.StringType })
                            ) { entry ->
                                val artistId = Uri.decode(entry.arguments?.getString("artistId").orEmpty())
                                val artist = artists.firstOrNull { it.id == artistId }
                                ArtistDetailScreen(
                                    artist = artist,
                                    contactSettings = contactSettings,
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) }
                                )
                            }

                            composable(BetmoRoutes.COMMUNITY) {
                                CommunityScreen(
                                    categories = categories,
                                    contactSettings = contactSettings,
                                    onOpenGroup = { groupId ->
                                        navController.navigate(BetmoRoutes.communityGroup(groupId))
                                    },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    organizations = organizations,
                                    onOpenOrganization = { orgId ->
                                        navController.navigate(BetmoRoutes.orgDetail(orgId)) { launchSingleTop = true }
                                    },
                                    onOpenAmbassadorPortal = {
                                        navController.navigate(BetmoRoutes.AMBASSADOR_PORTAL) { launchSingleTop = true }
                                    },
                                    onOpenSkillCenterRedirect = {
                                        navController.navigate(BetmoRoutes.positionDetail(UserPosition.ANGELS.key)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenOrgTracks = {
                                        navController.navigate(BetmoRoutes.ORG_TRACKS) { launchSingleTop = true }
                                    },
                                    onOpenBand = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    },
                                    onOpenClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    onOpenSaraye = {
                                        navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenStudentSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_STUDENT) { launchSingleTop = true }
                                    },
                                    onOpenUniversitySector = {
                                        navController.navigate(BetmoRoutes.SECTOR_UNIVERSITY) { launchSingleTop = true }
                                    },
                                    onOpenCivicSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_CIVIC) { launchSingleTop = true }
                                    },
                                    onOpenMusiciansSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                    },
                                    onOpenIndependentSector = {
                                        navController.navigate(BetmoRoutes.SECTOR_MUSICIANS) { launchSingleTop = true }
                                    },
                                    isAuthenticated = portalSession.authenticated,
                                    onOpenAuth = { registerMode ->
                                        onOpenAuth(registerMode, BetmoRoutes.COMMUNITY)
                                    },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    smartMembershipProfile = smartMembershipProfile,
                                    onOpenSmartMembership = { categoryKey, showResults ->
                                        navController.navigate(
                                            BetmoRoutes.smartMembership(
                                                category = categoryKey.orEmpty(),
                                                showResults = showResults
                                            )
                                        ) { launchSingleTop = true }
                                    },
                                    portalSession = portalSession,
                                    onSaveOrganization = viewModel::saveOrganization,
                                    onDeleteOrganization = viewModel::deleteOrganization,
                                    canAccessTeamForum = canAccessTeamForum,
                                    teamForumAccessStatus = teamForumAccessStatus ?: TeamForumAccessStatus.NONE,
                                    onOpenTeamForum = {
                                        if (canAccessTeamForum) {
                                            navController.navigate(BetmoRoutes.chatHub(SeedData.TEAM_FORUM_ROOM_ID)) {
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.COMMUNITY_GROUP,
                                arguments = listOf(navArgument("groupId") { type = NavType.StringType })
                            ) { entry ->
                                val groupId = Uri.decode(entry.arguments?.getString("groupId").orEmpty())
                                val group = categories.firstOrNull { it.id == groupId }
                                    ?: SeedData.communityGroups.firstOrNull { it.id == groupId }
                                    ?: SeedData.communityGroups.first()
                                val groupPages = remember(pages, group.id, isEditor) {
                                    pages.filter { it.categoryId == group.id && (it.status.equals("PUBLISHED", true) || isEditor) }
                                }
                                val groupLinks = remember(externalLinks, group.id) {
                                    externalLinks.filter { it.categoryId == group.id && it.active }
                                }
                                val groupMedia = remember(mediaItems, group.id, isEditor) {
                                    mediaItems.filter { it.categoryId == group.id && ((it.approved && it.active) || isEditor) }
                                }
                                ConnectedSocialSpaceHost(
                                    viewModel = viewModel,
                                    sectionType = "COMMUNITY",
                                    sectionId = group.id,
                                    fallbackTitle = group.title.ifBlank { "گروه اجتماعی" },
                                    fallbackDescription = group.description,
                                    fallbackImageUrl = group.imageUrl,
                                    fallbackBackdropRes = R.drawable.img_hero_music_world,
                                    bannerPlacement = "ALL",
                                    currentRouteForAuth = BetmoRoutes.communityGroup(group.id),
                                    requireAuthOr = requireAuthOr,
                                    onOpenAuth = {
                                        pendingAuthRoute = BetmoRoutes.communityGroup(group.id)
                                        showGuestAuthDialog = true
                                    },
                                    onBack = { navController.popBackStack() },
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    onOpenChatHub = { rId ->
                                        navController.navigate(BetmoRoutes.chatHub(rId)) { launchSingleTop = true }
                                    },
                                    onOpenEvent = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    onOpenWorkshop = { wid ->
                                        navController.navigate(BetmoRoutes.workshop(wid)) { launchSingleTop = true }
                                    },
                                    onOpenSupport = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    extraAboutContent = {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            SpaceLegacyPagesAndLinksSection(
                                                pages = groupPages,
                                                links = groupLinks,
                                                mediaItems = groupMedia,
                                                onOpenLink = openExternalLink,
                                                onOpenMedia = { id -> navController.navigate(BetmoRoutes.video(id)) { launchSingleTop = true } }
                                            )
                                            BetmoContactFooter(
                                                contactSettings = contactSettings,
                                                onOpenContactPage = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } }
                                            )
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.STORES) {
                                StoresScreen(
                                    stores = stores,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenStore = { id -> navController.navigate(BetmoRoutes.store(id)) },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    servicesOnlyMode = false,
                                    currentUserName = currentUserName,
                                    onSubmitServiceRequest = { name, phone, type, target, desc ->
                                        requireAuthOr(BetmoRoutes.STORES) {
                                            viewModel.submitRequest(name, phone, type, target, desc)
                                        }
                                    },
                                    onOpenArcMusic = {
                                        navController.navigate(BetmoRoutes.programs(2)) { launchSingleTop = true }
                                    },
                                    onOpenClinicMusic = {
                                        navController.navigate(BetmoRoutes.CLINIC_MUSIC) { launchSingleTop = true }
                                    },
                                    isAuthenticated = portalSession.authenticated,
                                    onOpenAuth = { registerMode ->
                                        onOpenAuth(registerMode, BetmoRoutes.STORES)
                                    },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    portalSession = portalSession,
                                    onSaveStore = viewModel::saveStore,
                                    onDeleteStore = viewModel::deleteStore
                                )
                            }

                            composable(BetmoRoutes.MUSIC_SERVICES) {
                                StoresScreen(
                                    stores = stores,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenStore = { id -> navController.navigate(BetmoRoutes.store(id)) },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    servicesOnlyMode = false,
                                    currentUserName = currentUserName,
                                    onOpenArcMusic = {
                                        navController.navigate(BetmoRoutes.programs(2)) { launchSingleTop = true }
                                    },
                                    onOpenClinicMusic = {
                                        navController.navigate(BetmoRoutes.CLINIC_MUSIC) { launchSingleTop = true }
                                    },
                                    isAuthenticated = portalSession.authenticated,
                                    onOpenAuth = { registerMode ->
                                        onOpenAuth(registerMode, BetmoRoutes.STORES)
                                    },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    portalSession = portalSession,
                                    onSaveStore = viewModel::saveStore,
                                    onDeleteStore = viewModel::deleteStore
                                )
                            }

                            composable(
                                route = BetmoRoutes.STORE_DETAIL,
                                arguments = listOf(navArgument("storeId") { type = NavType.StringType })
                            ) { entry ->
                                val storeId = Uri.decode(entry.arguments?.getString("storeId").orEmpty())
                                val store = stores.firstOrNull { it.id == storeId }
                                StoreDetailScreen(
                                    store = store,
                                    contactSettings = contactSettings,
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    products = products,
                                    onOpenProduct = { pid ->
                                        navController.navigate(BetmoRoutes.product(pid)) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(BetmoRoutes.ARC_MUSIC) {
                                ArcMusicScreen(
                                    categories = categories,
                                    contactSettings = contactSettings,
                                    onOpenSubsection = { subId -> navController.navigate(BetmoRoutes.arcSub(subId)) },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenCoreSection = { secId ->
                                        navController.navigate(BetmoRoutes.arcCore(secId)) { launchSingleTop = true }
                                    },
                                    onOpenTalentPlan = {
                                        navController.navigate(BetmoRoutes.TALENT_PLAN) { launchSingleTop = true }
                                    },
                                    onOpenWorkshops = {
                                        navController.navigate(BetmoRoutes.programs(1)) { launchSingleTop = true }
                                    },
                                    onOpenAboutBtmo = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    onOpenHouses = {
                                        navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                    },
                                    events = events,
                                    onOpenMusicEducation = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenMusicNights = {
                                        navController.navigate(BetmoRoutes.eventHub(MokEventKey.MUSIC_NIGHTS.key)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    currentUserName = currentUserName,
                                    defaultPhone = portalSession.phone,
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        viewModel.submitRequest(name, phone, type, target, desc)
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.ARC_SUB,
                                arguments = listOf(navArgument("subId") { type = NavType.StringType })
                            ) { entry ->
                                val subId = Uri.decode(entry.arguments?.getString("subId").orEmpty())
                                val sub = categories.firstOrNull { it.id == subId }
                                    ?: SeedData.arcMusicSubsections.firstOrNull { it.id == subId }
                                    ?: SeedData.arcMusicSubsections.first()
                                ArcSubsectionDetailScreen(
                                    subsection = sub,
                                    pages = pages,
                                    links = externalLinks,
                                    contactSettings = contactSettings,
                                    currentUserName = currentUserName,
                                    isEditor = isEditor,
                                    onOpenLink = openExternalLink,
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        viewModel.submitRequest(name, phone, type, target, desc)
                                    },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth
                                )
                            }

                            composable(
                                route = BetmoRoutes.ARC_CORE,
                                arguments = listOf(navArgument("sectionId") { type = NavType.StringType })
                            ) { entry ->
                                val sectionId = Uri.decode(entry.arguments?.getString("sectionId").orEmpty())
                                ArcCoreSectionDetailScreen(
                                    sectionId = sectionId,
                                    pages = pages,
                                    externalLinks = externalLinks,
                                    workshops = workshops,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenLink = openExternalLink,
                                    onOpenWorkshopDetail = { wid ->
                                        navController.navigate(BetmoRoutes.workshop(wid)) { launchSingleTop = true }
                                    },
                                    onOpenProgramsWorkshops = {
                                        navController.navigate(BetmoRoutes.programs(1)) { launchSingleTop = true }
                                    },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } },
                                    onOpenAboutBtmo = { navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true } },
                                    onOpenTalentPlan = { navController.navigate(BetmoRoutes.TALENT_PLAN) { launchSingleTop = true } },
                                    onOpenAtlasOrBargRizan = { navController.navigate(BetmoRoutes.ATLAS_PORTAL) { launchSingleTop = true } }
                                )
                            }

                            composable(
                                route = BetmoRoutes.BTMO_SUBPAGE,
                                arguments = listOf(navArgument("subPageKey") { type = NavType.StringType })
                            ) { entry ->
                                val subPageKey = Uri.decode(entry.arguments?.getString("subPageKey").orEmpty())
                                BtmoSubPageDetailScreen(
                                    subPageKey = subPageKey,
                                    pages = pages,
                                    externalLinks = externalLinks,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenLink = openExternalLink,
                                    onOpenAngelsCenter = {
                                        navController.navigate(BetmoRoutes.ANGELS_SKILL_CENTER) { launchSingleTop = true }
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenPrograms = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } }
                                )
                            }

                            composable(BetmoRoutes.PERFORMANCES) {
                                PerformancesScreen(
                                    venues = venues,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenVenue = { id -> navController.navigate(BetmoRoutes.venue(id)) },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    onOpenSarayeNavazandegan = {
                                        navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                    },
                                    onOpenGenreClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    internalBanners = internalBanners,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    onOpenBargRizan = {
                                        navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
                                    },
                                    houses = houses,
                                    onOpenHouse = { houseId ->
                                        navController.navigate(BetmoRoutes.house(houseId)) { launchSingleTop = true }
                                    },
                                    eventTimers = eventTimers,
                                    onOpenInAppUrl = openInAppUrl,
                                    events = events,
                                    clubConfigs = clubSubscriptionConfigs,
                                    onOpenEventDetails = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    initialTabCode = "HALL",
                                    currentUserName = currentUserName,
                                    onSubmitClubMembership = { name, phone, target, desc ->
                                        viewModel.submitRequest(name, phone, "MEMBERSHIP", target, desc)
                                    },
                                    onOpenEvents = {
                                        navController.navigate(BetmoRoutes.programs(0)) { launchSingleTop = true }
                                    },
                                    defaultPhone = portalSession.phone.takeIf { portalSession.authenticated }.orEmpty(),
                                    onSubmitClubMembershipRequest = { firstName, lastName, phone, clubTitle, clubCategory, onResult ->
                                        viewModel.submitClubMembershipRequest(
                                            firstName = firstName,
                                            lastName = lastName,
                                            phone = phone,
                                            clubTitle = clubTitle,
                                            clubCategory = clubCategory,
                                            onResult = onResult
                                        )
                                    },
                                    portalSession = portalSession,
                                    onSaveVenue = viewModel::saveVenue,
                                    onDeleteVenue = viewModel::deleteVenue,
                                    onSaveHouse = viewModel::saveHouse,
                                    onOpenMusicHall = { hallId ->
                                        navController.navigate(BetmoRoutes.musicHall(hallId)) { launchSingleTop = true }
                                    },
                                    onOpenMusicHallLive = { hallId, liveId, isHost ->
                                        navController.navigate(BetmoRoutes.musicHallLive(hallId, liveId, isHost)) { launchSingleTop = true }
                                    },
                                    onOpenLiveVideoRooms = {
                                        navController.navigate(BetmoRoutes.LIVE_VIDEO_ROOMS_HUB) { launchSingleTop = true }
                                    },
                                    onUploadMediaFile = { folder, fname, bytes, mime, onUploaded ->
                                        viewModel.uploadSpaceMediaFile(folder, fname, bytes, mime, onUploaded)
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.PERFORMANCES_PATTERN,
                                arguments = listOf(
                                    navArgument("tab") {
                                        type = NavType.StringType
                                        defaultValue = "HALL"
                                    },
                                    navArgument("openMembership") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    },
                                    navArgument("clubTarget") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { entry ->
                                val tabCode = entry.arguments?.getString("tab").orEmpty().ifBlank { "HALL" }
                                val openMembership = entry.arguments?.getBoolean("openMembership") ?: false
                                val clubTarget = entry.arguments?.getString("clubTarget").orEmpty()
                                PerformancesScreen(
                                    venues = venues,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenVenue = { id -> navController.navigate(BetmoRoutes.venue(id)) },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    onOpenSarayeNavazandegan = {
                                        navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                    },
                                    onOpenGenreClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    internalBanners = internalBanners,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    onOpenBargRizan = {
                                        navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
                                    },
                                    houses = houses,
                                    onOpenHouse = { houseId ->
                                        navController.navigate(BetmoRoutes.house(houseId)) { launchSingleTop = true }
                                    },
                                    eventTimers = eventTimers,
                                    onOpenInAppUrl = openInAppUrl,
                                    events = events,
                                    clubConfigs = clubSubscriptionConfigs,
                                    onOpenEventDetails = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    initialTabCode = tabCode,
                                    initialOpenClubMembership = openMembership,
                                    initialClubTarget = clubTarget,
                                    currentUserName = currentUserName,
                                    onSubmitClubMembership = { name, phone, target, desc ->
                                        viewModel.submitRequest(name, phone, "MEMBERSHIP", target, desc)
                                    },
                                    onOpenEvents = {
                                        navController.navigate(BetmoRoutes.programs(0)) { launchSingleTop = true }
                                    },
                                    defaultPhone = portalSession.phone.takeIf { portalSession.authenticated }.orEmpty(),
                                    onSubmitClubMembershipRequest = { firstName, lastName, phone, clubTitle, clubCategory, onResult ->
                                        viewModel.submitClubMembershipRequest(
                                            firstName = firstName,
                                            lastName = lastName,
                                            phone = phone,
                                            clubTitle = clubTitle,
                                            clubCategory = clubCategory,
                                            onResult = onResult
                                        )
                                    },
                                    portalSession = portalSession,
                                    onSaveVenue = viewModel::saveVenue,
                                    onDeleteVenue = viewModel::deleteVenue,
                                    onSaveHouse = viewModel::saveHouse,
                                    onOpenMusicHall = { hallId ->
                                        navController.navigate(BetmoRoutes.musicHall(hallId)) { launchSingleTop = true }
                                    },
                                    onOpenMusicHallLive = { hallId, liveId, isHost ->
                                        navController.navigate(BetmoRoutes.musicHallLive(hallId, liveId, isHost)) { launchSingleTop = true }
                                    },
                                    onOpenLiveVideoRooms = {
                                        navController.navigate(BetmoRoutes.LIVE_VIDEO_ROOMS_HUB) { launchSingleTop = true }
                                    },
                                    onUploadMediaFile = { folder, fname, bytes, mime, onUploaded ->
                                        viewModel.uploadSpaceMediaFile(folder, fname, bytes, mime, onUploaded)
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.MUSIC_HALL_DETAIL,
                                arguments = listOf(navArgument("hallId") { type = NavType.StringType })
                            ) { entry ->
                                val hallId = Uri.decode(entry.arguments?.getString("hallId").orEmpty())
                                MusicHallDetailScreen(
                                    hallId = hallId,
                                    portalSession = portalSession,
                                    onBack = { navController.popBackStack() },
                                    onOpenLive = { hid, lid, isHost, skipEntry ->
                                        navController.navigate(
                                            BetmoRoutes.musicHallLive(hid, lid, isHost, skipEntry)
                                        ) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.MUSIC_HALL_LIVE,
                                arguments = listOf(
                                    navArgument("hallId") { type = NavType.StringType },
                                    navArgument("liveId") { type = NavType.StringType },
                                    navArgument("isHost") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    },
                                    navArgument("skipEntry") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    }
                                )
                            ) { entry ->
                                val hallId = Uri.decode(entry.arguments?.getString("hallId").orEmpty())
                                val liveId = Uri.decode(entry.arguments?.getString("liveId").orEmpty())
                                val isHost = entry.arguments?.getBoolean("isHost") ?: false
                                val skipEntry = entry.arguments?.getBoolean("skipEntry") ?: false
                                MusicHallLiveScreen(
                                    hallId = hallId,
                                    liveId = liveId,
                                    isHost = isHost,
                                    portalSession = portalSession,
                                    skipEntryAnimation = skipEntry,
                                    onFullscreenChanged = { fs -> isLiveFullscreen = fs },
                                    onBack = {
                                        isLiveFullscreen = false
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(route = BetmoRoutes.LIVE_VIDEO_ROOMS_HUB) {
                                com.example.ui.screens.LiveVideoRoomsHubScreen(
                                    portalSession = portalSession,
                                    onBack = { navController.popBackStack() },
                                    onOpenRoom = { roomId ->
                                        navController.navigate(BetmoRoutes.liveVideoRoom(roomId)) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.LIVE_VIDEO_ROOM,
                                arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                            ) { entry ->
                                val roomId = Uri.decode(entry.arguments?.getString("roomId").orEmpty())
                                com.example.ui.screens.LiveVideoRoomScreen(
                                    roomId = roomId,
                                    portalSession = portalSession,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = BetmoRoutes.VENUE_DETAIL,
                                arguments = listOf(navArgument("venueId") { type = NavType.StringType })
                            ) { entry ->
                                val venueId = Uri.decode(entry.arguments?.getString("venueId").orEmpty())
                                val venue = venues.firstOrNull { it.id == venueId }
                                val isClub = venue?.venueType.equals("CLUB", true) || venue?.venueType.equals("SOCIETY", true)
                                val sectionTypeStr = if (isClub) "CLUB" else "HALL"
                                val sectionTypeEnum = if (isClub) SectionType.CLUB else SectionType.HALL
                                val spaceAliases = remember(sectionTypeStr, venueId) {
                                    SocialSpaceIdUtils.aliases(sectionTypeStr, venueId)
                                }
                                val clubMembership = spaceMemberships.firstOrNull {
                                    it.targetType.equals("CLUB", true) &&
                                        it.targetId in spaceAliases &&
                                        (it.userId == portalSession.userId ||
                                            (portalSession.phone.isNotBlank() && it.phone == portalSession.phone))
                                }
                                val secMembership = sectionMemberships.firstOrNull {
                                    it.userId == portalSession.userId &&
                                        it.sectionType == sectionTypeEnum &&
                                        it.sectionId in spaceAliases
                                }
                                val userClubRequests = clubExecutiveRequests.filter {
                                    it.clubId in spaceAliases &&
                                        (portalSession.isAdminSession || it.userId == portalSession.userId)
                                }
                                val hallRoomId = SeedData.hallRoomIdForVenue(venueId)
                                LaunchedEffect(venue?.id, venue?.venueType) {
                                    if (venue != null && venue.venueType.equals("HALL", ignoreCase = true)) {
                                        viewModel.ensureHallRoom(venue)
                                    }
                                }
                                val hallConfig = hallMediaConfigs[venueId] ?: HallMediaConfig(venueId = venueId)
                                val hallRoomMessages = remember(chatMessages, hallRoomId) {
                                    chatMessages.filter { it.roomId == hallRoomId }
                                }
                                ConnectedSocialSpaceHost(
                                    viewModel = viewModel,
                                    sectionType = sectionTypeStr,
                                    sectionId = venueId,
                                    fallbackTitle = venue?.name.orEmpty().ifBlank { if (isClub) "باشگاه و کلوب" else "تالار و فضای اجرا" },
                                    fallbackSubtitle = venue?.activityType.orEmpty().ifBlank { venue?.styles.orEmpty() },
                                    fallbackDescription = venue?.description.orEmpty(),
                                    fallbackImageUrl = venue?.imageUrl.orEmpty(),
                                    fallbackBackdropRes = if (isClub) clubDrawableForGenre(venue?.genreKey.orEmpty().ifBlank { venueId }) else R.drawable.img_hero_music_world,
                                    bannerPlacement = if (isClub) "CLUBS" else "PERFORMANCES",
                                    currentRouteForAuth = BetmoRoutes.venue(venueId),
                                    requireAuthOr = requireAuthOr,
                                    onOpenAuth = {
                                        pendingAuthRoute = BetmoRoutes.venue(venueId)
                                        showGuestAuthDialog = true
                                    },
                                    onBack = { navController.popBackStack() },
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    onOpenChatHub = { rId ->
                                        if (venue != null && !isClub) viewModel.ensureHallRoom(venue)
                                        navController.navigate(BetmoRoutes.chatHub(rId)) { launchSingleTop = true }
                                    },
                                    onOpenEvent = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    onOpenWorkshop = { wid ->
                                        navController.navigate(BetmoRoutes.workshop(wid)) { launchSingleTop = true }
                                    },
                                    onOpenSupport = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenBtmoMembership = { retRoute, retLabel ->
                                        viewModel.setPendingBtmoReturnRoute(retRoute, retLabel)
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    extraExclusiveContent = {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            if (!isClub && venue != null) {
                                                HallInteractiveRoomSection(
                                                    venue = venue,
                                                    portalSession = portalSession,
                                                    hallConfig = hallConfig,
                                                    hallMessages = hallRoomMessages,
                                                    onRequireAuth = {
                                                        pendingAuthRoute = BetmoRoutes.venue(venueId)
                                                        showGuestAuthDialog = true
                                                    },
                                                    onOpenFullHallChat = { targetRoomId ->
                                                        viewModel.ensureHallRoom(venue)
                                                        navController.navigate(BetmoRoutes.chatHub(targetRoomId)) { launchSingleTop = true }
                                                    },
                                                    onPostHallMessage = { rId, mType, text, attachUrl, fName, sizeBytes, durationSec ->
                                                        viewModel.ensureHallRoom(venue)
                                                        viewModel.postChatMessage(
                                                            roomId = rId,
                                                            messageType = mType,
                                                            text = text,
                                                            attachmentUrl = attachUrl,
                                                            attachmentName = fName,
                                                            attachmentSizeBytes = sizeBytes,
                                                            durationSec = durationSec
                                                        )
                                                    },
                                                    onToggleMessageReaction = { _, mId, emoji ->
                                                        viewModel.toggleChatMessageReaction(mId, emoji)
                                                    },
                                                    onRecordAudienceReaction = { reaction ->
                                                        viewModel.recordHallAudienceReaction(venue.id, reaction)
                                                    },
                                                    onSaveHallConfig = { cfg -> viewModel.saveHallMediaConfig(cfg) },
                                                    onUploadMediaBytes = { folder, fName, bytes, mime, fallback, cb ->
                                                        viewModel.uploadPortalMediaBytes(folder, fName, bytes, mime, fallback, cb)
                                                    }
                                                )
                                            }
                                            LiveAudioRoomsSection(
                                                sectionType = sectionTypeEnum,
                                                sectionId = venueId,
                                                sectionTitle = venue?.name.orEmpty(),
                                                portalSession = portalSession,
                                                rooms = audioRooms,
                                                currentSectionStatus = secMembership?.effectiveStatus(),
                                                legacySectionActive = clubMembership?.status.equals("ACTIVE", true),
                                                onRequireAuth = {
                                                    pendingAuthRoute = BetmoRoutes.venue(venueId)
                                                    showGuestAuthDialog = true
                                                },
                                                onJoinRoom = { roomId ->
                                                    requireAuthOr(BetmoRoutes.venue(venueId)) {
                                                        viewModel.joinAudioRoom(roomId)
                                                    }
                                                },
                                                onCreateRoom = { title, desc, access ->
                                                    requireAuthOr(BetmoRoutes.venue(venueId)) {
                                                        viewModel.createAudioRoom(
                                                            title = title,
                                                            description = desc,
                                                            sectionType = sectionTypeEnum,
                                                            sectionId = venueId,
                                                            sectionTitle = venue?.name.orEmpty(),
                                                            accessLevel = access
                                                        )
                                                    }
                                                }
                                            )
                                            if (isClub) {
                                                ClubExecutiveRequestsExtraSection(
                                                    clubId = venueId,
                                                    clubTitle = venue?.name.orEmpty(),
                                                    genreKey = venue?.genreKey.orEmpty(),
                                                    requests = userClubRequests,
                                                    onSubmitExecutiveRequest = { kind, title, city, equip, filming, desc ->
                                                        requireAuthOr(BetmoRoutes.venue(venueId)) {
                                                            viewModel.submitClubExecutiveRequest(
                                                                clubId = venueId,
                                                                clubTitle = venue?.name.orEmpty(),
                                                                requestKind = kind,
                                                                title = title,
                                                                preferredVenueCity = city,
                                                                equipmentNeeds = equip,
                                                                needsFilming = filming,
                                                                description = desc
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    },
                                    extraAboutContent = {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            if (venue != null) {
                                                SpaceLegacyInfoCard("سبک‌ها و گرایش‌ها", venue.styles)
                                                SpaceLegacyInfoCard("برنامه‌های پیش‌رو", venue.upcomingPrograms)
                                                SpaceLegacyInfoCard("تلفن تماس", venue.phone)
                                            }
                                            if (isClub) {
                                                UnifiedTwoIconMembershipCard(
                                                    entitlementKey = "CLUB_MEMBER",
                                                    sectionTitleFa = "عضویت و تمدید ۳۰ روزه کلوب",
                                                    sectionSubtitleFa = "تمدید یا درخواست عضویت ۳۰ روزه کلوب‌ها با تأیید کارشناس فعال می‌شود.",
                                                    overview = myUnifiedMemberships,
                                                    portalSession = portalSession,
                                                    isBusy = unifiedMembershipSubmitting,
                                                    showBtmoBadge = true,
                                                    onRequireAuth = {
                                                        pendingAuthRoute = BetmoRoutes.venue(venueId)
                                                        showGuestAuthDialog = true
                                                    },
                                                    onSubmitRequest = { kind, f, l, p, note, ow ->
                                                        requireAuthOr(BetmoRoutes.venue(venueId)) {
                                                            submitUnifiedAction("CLUB_MEMBER", "CLUB_DETAIL", kind, f, l, p, note, ow)
                                                        }
                                                    },
                                                    tagPrefix = "venue_club_${venueId}"
                                                )
                                            }
                                            SectionMembershipUserCard(
                                                sectionType = sectionTypeEnum,
                                                sectionId = venueId,
                                                sectionTitle = venue?.name.orEmpty(),
                                                portalSession = portalSession,
                                                membership = secMembership,
                                                onRequireAuth = {
                                                    pendingAuthRoute = BetmoRoutes.venue(venueId)
                                                    showGuestAuthDialog = true
                                                },
                                                onRequestMembership = { note ->
                                                    requireAuthOr(BetmoRoutes.venue(venueId)) {
                                                        viewModel.requestSectionMembership(
                                                            sectionType = sectionTypeEnum,
                                                            sectionId = venueId,
                                                            sectionTitle = venue?.name.orEmpty(),
                                                            requestNote = note
                                                        )
                                                    }
                                                }
                                            )
                                            BetmoContactFooter(
                                                contactSettings = contactSettings,
                                                onOpenContactPage = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } }
                                            )
                                        }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.PROGRAMS_PATTERN,
                                arguments = listOf(
                                    navArgument("tab") {
                                        type = NavType.IntType
                                        defaultValue = 0
                                    }
                                )
                            ) { entry ->
                                val initialProgramsTab = entry.arguments?.getInt("tab") ?: 0
                                ProgramsScreen(
                                    events = events,
                                    workshops = workshops,
                                    campaigns = campaigns,
                                    pages = pages,
                                    contactSettings = contactSettings,
                                    currentUserName = currentUserName,
                                    isEditor = isEditor,
                                    onOpenCampaign = { id -> navController.navigate(BetmoRoutes.campaign(id)) },
                                    onOpenInAppUrl = openInAppUrl,
                                    onSubmitRequest = { name, phone, type, target, desc ->
                                        val tabRoute = when {
                                            type == "MUSIC_CLINIC" -> BetmoRoutes.programs(3)
                                            type.startsWith("ARC_") -> BetmoRoutes.programs(2)
                                            else -> BetmoRoutes.TALENT_PLAN
                                        }
                                        requireAuthOr(tabRoute) {
                                            viewModel.submitRequest(name, phone, type, target, desc)
                                        }
                                    },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    onOpenCampaignsSection = {
                                        navController.navigate(BetmoRoutes.CAMPAIGNS) { launchSingleTop = true }
                                    },
                                    onOpenEventDetail = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    onOpenWorkshopDetail = { wid ->
                                        navController.navigate(BetmoRoutes.workshop(wid)) { launchSingleTop = true }
                                    },
                                    onOpenTalentPlan = {
                                        navController.navigate(BetmoRoutes.TALENT_PLAN) { launchSingleTop = true }
                                    },
                                    onSubmitEventRegistration = { name, phone, type, title, desc, role, inst ->
                                        requireAuthOr(BetmoRoutes.programs(0)) {
                                            viewModel.submitRequest(
                                                userName = name,
                                                phone = phone,
                                                requestType = type,
                                                targetTitle = title,
                                                description = desc,
                                                participantRole = role,
                                                instrument = inst
                                            )
                                        }
                                    },
                                    portalSession = portalSession,
                                    internalBanners = internalBanners,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    onOpenOunBaMan = {
                                        navController.navigate(BetmoRoutes.eventHub(MokEventKey.OUN_BA_MAN.key)) { launchSingleTop = true }
                                    },
                                    onSubmitWorkshopRegistration = { ws, name, phone, details ->
                                        viewModel.submitWorkshopRegistration(ws, name, phone, details)
                                    },
                                    onSubmitCampaignRegistration = { camp, name, phone, details ->
                                        viewModel.submitCampaignRegistration(camp, name, phone, details)
                                    },
                                    categories = categories,
                                    venues = venues,
                                    onOpenClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    onOpenHouses = {
                                        navigateWithSpecializedCheck(BetmoRoutes.SARAYE_NAVAZANDEGAN)
                                    },
                                    onOpenPerformances = {
                                        navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
                                    },
                                    onOpenAboutBtmo = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenArcCoreSection = { secId ->
                                        navController.navigate(BetmoRoutes.arcCore(secId)) { launchSingleTop = true }
                                    },
                                    onOpenArcSubsection = { subId ->
                                        navController.navigate(BetmoRoutes.arcSub(subId)) { launchSingleTop = true }
                                    },
                                    onSubmitCampaignParticipation = { camp, name, phone, details, inst, role ->
                                        viewModel.submitCampaignRegistration(camp, name, phone, details, inst, role)
                                    },
                                    initialTabIndex = initialProgramsTab,
                                    musicClinicDraft = musicClinicDraft,
                                    onMusicClinicDraftChange = viewModel::updateMusicClinicDraft,
                                    onRequireAuth = { tab ->
                                        pendingAuthRoute = BetmoRoutes.programs(tab)
                                        showGuestAuthDialog = true
                                    },
                                    onOpenMusicEducation = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    eventTimers = eventTimers,
                                    onOpenChairs = {
                                        navController.navigate(BetmoRoutes.CHAIRS) { launchSingleTop = true }
                                    },
                                    eventCategories = eventCategories,
                                    clinicProblems = clinicProblems,
                                    eventBannerConfigs = eventBannerConfigs,
                                    eventCalendarEntries = eventCalendarEntries,
                                    ounBaManNeeds = ounBaManNeeds,
                                    eventRegistrations = eventRegistrations,
                                    onOpenSixEvent = { key ->
                                        navController.navigate(BetmoRoutes.eventHub(key.key)) { launchSingleTop = true }
                                    },
                                    onSubmitClinicRequestStructured = { name, phone, target, desc, instrument, onComplete ->
                                        viewModel.submitRequest(
                                            userName = name,
                                            phone = phone,
                                            requestType = "MUSIC_CLINIC",
                                            targetTitle = target,
                                            description = desc,
                                            instrument = instrument,
                                            onResult = onComplete
                                        )
                                    },
                                    organizations = organizations,
                                    onUploadEventPosterBytes = viewModel::uploadEventPosterBytes,
                                    onSaveEventWithCountdown = viewModel::saveEventWithOptionalCountdown,
                                    onSaveEvent = viewModel::saveEvent,
                                    onDeleteEvent = viewModel::deleteEvent,
                                    onSaveWorkshop = viewModel::saveWorkshop,
                                    onDeleteWorkshop = viewModel::deleteWorkshop
                                )
                            }

                            composable(
                                route = BetmoRoutes.EVENT_HUB,
                                arguments = listOf(navArgument("eventKey") { type = NavType.StringType })
                            ) { entry ->
                                val rawKey = Uri.decode(entry.arguments?.getString("eventKey").orEmpty())
                                val resolvedEventKey = MokEventKey.fromKey(rawKey) ?: MokEventKey.FREE_THINKING_CHAIRS
                                val eventBanner = eventBannerConfigs.firstOrNull { it.eventKey == resolvedEventKey.key }
                                val openContactPage = {
                                    navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                }
                                when (resolvedEventKey) {
                                    MokEventKey.ORG_MUSIC_EVENTS -> OrgMusicEventsScreen(
                                        banner = eventBanner,
                                        applications = eventRegistrations,
                                        session = portalSession,
                                        contactSettings = contactSettings,
                                        onSubmitApplication = { app, onDone ->
                                            viewModel.submitSixEventRegistration(app, onDone)
                                        },
                                        onOpenContact = openContactPage
                                    )
                                    MokEventKey.FREE_THINKING_CHAIRS -> {
                                         val debateChairMeta = chairMetaConfigs.firstOrNull { it.chairId == debateTopicConfig.chairId }
                                         FreeThinkingDebateEventScreen(
                                             banner = eventBanner,
                                             topicConfig = debateTopicConfig,
                                             participants = debateParticipants,
                                             applications = eventRegistrations,
                                             session = portalSession,
                                             contactSettings = contactSettings,
                                             currentPollVote = chairPollVotes[debateTopicConfig.chairId],
                                             pollAgreeCount = debateChairMeta?.agreeCount ?: 0,
                                             pollDisagreeCount = debateChairMeta?.disagreeCount ?: 0,
                                             onVotePoll = { voteAgree ->
                                                 viewModel.voteOnFreeThinkingChair(debateTopicConfig.chairId, voteAgree)
                                             },
                                             onSubmitDebateParticipation = { chairId, fullName, phone, side, participationKind, debaterSubRole, statement, onDone ->
                                                 viewModel.submitDebateParticipation(
                                                     chairId = chairId,
                                                     fullName = fullName,
                                                     phone = phone,
                                                     side = side,
                                                     participationKind = participationKind,
                                                     debaterSubRole = debaterSubRole,
                                                     statement = statement,
                                                     onSuccessSubmitted = onDone
                                                 )
                                             },
                                             onOpenLegacyChairs = {
                                                 navController.navigate(BetmoRoutes.CHAIRS) { launchSingleTop = true }
                                             },
                                             onOpenContact = openContactPage,
                                             unifiedMembershipOverview = myUnifiedMemberships,
                                             onRequireAuth = {
                                                 pendingAuthRoute = BetmoRoutes.eventHub(MokEventKey.FREE_THINKING_CHAIRS.key)
                                                 showGuestAuthDialog = true
                                             },
                                             onSubmitRoleApprovalRequest = { key, note ->
                                                 viewModel.submitUnifiedMembershipRequest(
                                                     entitlementKey = key,
                                                     source = "EVENT_HUB",
                                                     note = note,
                                                     targetRef = MokEventKey.FREE_THINKING_CHAIRS.key
                                                 )
                                             },
                                             onSubmitChairResearcherRequest = { firstName, lastName, phone, specialty, desc, resumeText, attachments, onResult ->
                                                 viewModel.submitChairResearcherRequest(
                                                     firstName = firstName,
                                                     lastName = lastName,
                                                     phone = phone,
                                                     specialty = specialty,
                                                     description = desc,
                                                     resumeText = resumeText,
                                                     attachments = attachments,
                                                     onResult = onResult
                                                 )
                                             },
                                             onUploadRequestAttachment = { fileName, mimeType, bytes, kind, onResult ->
                                                 viewModel.uploadRequestAttachment(
                                                     fileName = fileName,
                                                     mimeType = mimeType,
                                                     bytes = bytes,
                                                     kind = kind,
                                                     onResult = onResult
                                                 )
                                             },
                                             mediaItems = mediaItems,
                                             onOpenVideo = { id -> navController.navigate(BetmoRoutes.video(id)) },
                                             onSaveMedia = viewModel::saveMedia,
                                             onUploadMedia = { folder, fName, bytes, mime, cb ->
                                                 viewModel.uploadPortalMediaBytes(folder, fName, bytes, mime, "") { uploadedUrl ->
                                                     if (uploadedUrl.isNotBlank()) cb(Result.success(uploadedUrl))
                                                     else cb(Result.failure(IllegalStateException("بارگذاری فایل انجام نشد.")))
                                                 }
                                             }
                                         )
                                     }
                                    MokEventKey.OUN_BA_MAN -> {
                                        val isOunBaManAdmin = portalSession.canManageOunBaMan
                                        OunBaManEventScreen(
                                            banner = eventBanner,
                                            viewpoints = ounBaManViewpoints,
                                            needs = ounBaManNeeds,
                                            applications = eventRegistrations,
                                            session = portalSession,
                                            contactSettings = contactSettings,
                                            snapshot = ounBaManSnapshot,
                                            isLoading = ounBaManLoading,
                                            isSubmitting = ounBaManSubmitting,
                                            errorMessage = ounBaManError,
                                            isAdmin = isOunBaManAdmin,
                                            onRefresh = { viewModel.refreshOunBaManState() },
                                            onClearError = { viewModel.clearOunBaManError() },
                                            onSubmitComment = { authorName, authorPhone, title, statement, onResult ->
                                                viewModel.submitOunBaManComment(
                                                    authorName = authorName,
                                                    authorPhone = authorPhone,
                                                    title = title,
                                                    statement = statement,
                                                    onResult = onResult
                                                )
                                            },
                                            onModerateComment = { commentId, action, replyText ->
                                                viewModel.moderateOunBaManComment(commentId, action, replyText)
                                            },
                                            onDeleteComment = { commentId ->
                                                viewModel.deleteOunBaManComment(commentId)
                                            },
                                            onSaveOpportunity = { item, onResult ->
                                                viewModel.saveOunBaManOpportunity(item, onResult)
                                            },
                                            onPatchNeed = { needId, statusKey, totalCapacity ->
                                                viewModel.patchOunBaManNeedStatusOrCapacity(
                                                    needId = needId,
                                                    statusKey = statusKey,
                                                    totalCapacity = totalCapacity
                                                )
                                            },
                                            onDeleteOpportunity = { needId ->
                                                viewModel.deleteOunBaManNeed(needId)
                                            },
                                            onSaveVideo = { video, onResult ->
                                                viewModel.saveOunBaManVideo(video, onResult)
                                            },
                                            onPatchVideo = { videoId, statusKey, totalCapacity ->
                                                viewModel.patchOunBaManVideoStatusOrCapacity(
                                                    videoId = videoId,
                                                    statusKey = statusKey,
                                                    totalCapacity = totalCapacity
                                                )
                                            },
                                            onDeleteVideo = { videoId ->
                                                viewModel.deleteOunBaManVideo(videoId)
                                            },
                                            onSubmitParticipation = { needId, videoId, applicantName, phone, city, skillOrPlan, message, onResult ->
                                                viewModel.submitOunBaManParticipation(
                                                    needId = needId,
                                                    videoId = videoId,
                                                    applicantName = applicantName,
                                                    phone = phone,
                                                    city = city,
                                                    skillOrPlan = skillOrPlan,
                                                    message = message,
                                                    onResult = onResult
                                                )
                                            },
                                            onUpdateParticipation = { participationId, statusKey, adminNotes ->
                                                viewModel.updateOunBaManParticipationStatus(participationId, statusKey, adminNotes)
                                            },
                                            onDeleteParticipation = { participationId ->
                                                viewModel.deleteOunBaManParticipation(participationId)
                                            },
                                            onSubmitCityNeed = { firstName, lastName, phone, title, description, proposedSolution, onResult ->
                                                viewModel.submitOunBaManCityNeed(
                                                    firstName = firstName,
                                                    lastName = lastName,
                                                    phone = phone,
                                                    title = title,
                                                    description = description,
                                                    proposedSolution = proposedSolution,
                                                    onResult = onResult
                                                )
                                            },
                                            onRefreshCityNeeds = {
                                                viewModel.refreshOunBaManCityNeeds()
                                            },
                                            onUpdateCityNeed = { needId, statusKey, adminNotes, onResult ->
                                                viewModel.updateOunBaManCityNeedStatus(
                                                    needId = needId,
                                                    statusKey = statusKey,
                                                    adminNotes = adminNotes,
                                                    onResult = onResult
                                                )
                                            },
                                            onUploadMediaBytes = { folder, fName, bytes, mime, cb ->
                                                viewModel.uploadPortalMediaBytes(folder, fName, bytes, mime, "") { uploadedUrl ->
                                                    if (uploadedUrl.isNotBlank()) cb(Result.success(uploadedUrl))
                                                    else cb(Result.failure(IllegalStateException("بارگذاری فایل ویدیو انجام نشد.")))
                                                }
                                            },
                                            onAcceptResponsibility = { needId, fullName, phone, skillOrPlan, note, onDone ->
                                                viewModel.acceptOunBaManNeedResponsibility(
                                                    needId = needId,
                                                    fullName = fullName,
                                                    phone = phone,
                                                    skillOrPlan = skillOrPlan,
                                                    note = note,
                                                    onSuccessSubmitted = onDone
                                                )
                                            },
                                            onNavigateToBand = {
                                                navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                            },
                                            onOpenContact = openContactPage
                                        )
                                    }
                                    MokEventKey.NO_WINNER_CONTEST -> NoWinnerContestScreen(
                                        banner = eventBanner,
                                        calendarEntries = eventCalendarEntries,
                                        applications = eventRegistrations,
                                        session = portalSession,
                                        contactSettings = contactSettings,
                                        onSubmitApplication = { app, onDone ->
                                            viewModel.submitSixEventRegistration(app, onDone)
                                        },
                                        onOpenContact = openContactPage,
                                        unifiedMembershipOverview = myUnifiedMemberships,
                                        onRequireAuth = {
                                            pendingAuthRoute = BetmoRoutes.eventHub(MokEventKey.NO_WINNER_CONTEST.key)
                                            showGuestAuthDialog = true
                                        },
                                        onSubmitRoleApprovalRequest = { key, note ->
                                            viewModel.submitUnifiedMembershipRequest(
                                                entitlementKey = key,
                                                source = "EVENT_HUB",
                                                note = note,
                                                targetRef = MokEventKey.NO_WINNER_CONTEST.key
                                            )
                                        },
                                        mediaItems = mediaItems,
                                        onOpenVideo = { id -> navController.navigate(BetmoRoutes.video(id)) },
                                        onSaveMedia = viewModel::saveMedia,
                                        onUploadMedia = { folder, fName, bytes, mime, cb ->
                                            viewModel.uploadPortalMediaBytes(folder, fName, bytes, mime, "") { uploadedUrl ->
                                                if (uploadedUrl.isNotBlank()) cb(Result.success(uploadedUrl))
                                                else cb(Result.failure(IllegalStateException("بارگذاری فایل انجام نشد.")))
                                            }
                                        },
                                        btmoMembershipGate = btmoMembershipGate,
                                        myPerformerApplications = myPerformerApplications,
                                        onRefreshBtmoGate = {
                                            viewModel.refreshBtmoMembershipGate()
                                            viewModel.refreshMyPerformerApplications(eventKey = MokEventKey.NO_WINNER_CONTEST.key)
                                        },
                                        onOpenBtmoMembership = {
                                            viewModel.setPendingBtmoReturnRoute(BetmoRoutes.eventHub(MokEventKey.NO_WINNER_CONTEST.key))
                                            navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                        },
                                        onSubmitGatedPerformerApplication = { app, onDone ->
                                            viewModel.submitGatedPerformerApplication(
                                                eventKey = MokEventKey.NO_WINNER_CONTEST.key,
                                                performanceTitle = "اجرا در مسابقه بی‌برنده",
                                                instrumentOrSkill = app.instrumentOrSkill,
                                                notes = app.notes,
                                                preferredSlot = app.selectedDateLabel,
                                                city = app.city
                                            ) { res ->
                                                if (res.isSuccess) onDone()
                                            }
                                        },
                                        onSubmitGuestRegistration = { f, l, p, cb ->
                                            viewModel.submitNoWinnerGuestRegistration(f, l, p, cb)
                                        }
                                    )
                                    MokEventKey.PANJEREH -> PanjerehEventScreen(
                                        banner = eventBanner,
                                        calendarEntries = eventCalendarEntries,
                                        applications = eventRegistrations,
                                        session = portalSession,
                                        contactSettings = contactSettings,
                                        onSubmitApplication = { app, onDone ->
                                            viewModel.submitSixEventRegistration(app, onDone)
                                        },
                                        onOpenContact = openContactPage,
                                        unifiedMembershipOverview = myUnifiedMemberships,
                                        onRequireAuth = {
                                            pendingAuthRoute = BetmoRoutes.eventHub(MokEventKey.PANJEREH.key)
                                            showGuestAuthDialog = true
                                        },
                                        onSubmitRoleApprovalRequest = { key, note ->
                                            viewModel.submitUnifiedMembershipRequest(
                                                entitlementKey = key,
                                                source = "EVENT_HUB",
                                                note = note,
                                                targetRef = MokEventKey.PANJEREH.key
                                            )
                                        },
                                        mediaItems = mediaItems,
                                        onOpenVideo = { id -> navController.navigate(BetmoRoutes.video(id)) },
                                        onSaveMedia = viewModel::saveMedia,
                                        onUploadMedia = { folder, fName, bytes, mime, cb ->
                                            viewModel.uploadPortalMediaBytes(folder, fName, bytes, mime, "") { uploadedUrl ->
                                                if (uploadedUrl.isNotBlank()) cb(Result.success(uploadedUrl))
                                                else cb(Result.failure(IllegalStateException("بارگذاری فایل انجام نشد.")))
                                            }
                                        },
                                        btmoMembershipGate = btmoMembershipGate,
                                        myPerformerApplications = myPerformerApplications,
                                        onRefreshBtmoGate = {
                                            viewModel.refreshBtmoMembershipGate()
                                            viewModel.refreshMyPerformerApplications(eventKey = MokEventKey.PANJEREH.key)
                                        },
                                        onOpenBtmoMembership = {
                                            viewModel.setPendingBtmoReturnRoute(BetmoRoutes.eventHub(MokEventKey.PANJEREH.key))
                                            navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                        },
                                        onSubmitPerformerRequest = { submission, dateLabel, onDone ->
                                            viewModel.submitGatedPerformerApplication(
                                                eventKey = MokEventKey.PANJEREH.key,
                                                performanceTitle = "اجرا در رویداد پنجره",
                                                experience = submission.experience,
                                                notes = submission.experience,
                                                preferredSlot = dateLabel,
                                                city = submission.city
                                            ) { res ->
                                                if (res.isSuccess) onDone()
                                            }
                                        }
                                    )
                                    MokEventKey.MUSIC_NIGHTS -> {
                                        val linkedKermanshah = events.firstOrNull { it.id == "event_kermanshah_nights" }
                                            ?: events.firstOrNull { it.title.contains("شب‌های موسیقی") }
                                        MusicNightsEventScreen(
                                            banner = eventBanner,
                                            calendarEntries = eventCalendarEntries,
                                            linkedKermanshahEvent = linkedKermanshah,
                                            eventTimers = eventTimers,
                                            applications = eventRegistrations,
                                            session = portalSession,
                                            contactSettings = contactSettings,
                                            onSubmitApplication = { app, onDone ->
                                                viewModel.submitSixEventRegistration(app, onDone)
                                            },
                                            onOpenInAppUrl = openInAppUrl,
                                            onOpenContact = openContactPage,
                                            unifiedMembershipOverview = myUnifiedMemberships,
                                            onRequireAuth = {
                                                pendingAuthRoute = BetmoRoutes.eventHub(MokEventKey.MUSIC_NIGHTS.key)
                                                showGuestAuthDialog = true
                                            },
                                            onSubmitRoleApprovalRequest = { key, note ->
                                                viewModel.submitUnifiedMembershipRequest(
                                                    entitlementKey = key,
                                                    source = "EVENT_HUB",
                                                    note = note,
                                                    targetRef = MokEventKey.MUSIC_NIGHTS.key
                                                )
                                            },
                                            mediaItems = mediaItems,
                                            onOpenVideo = { id -> navController.navigate(BetmoRoutes.video(id)) },
                                            onSaveMedia = viewModel::saveMedia,
                                            onUploadMedia = { folder, fName, bytes, mime, cb ->
                                                viewModel.uploadPortalMediaBytes(folder, fName, bytes, mime, "") { uploadedUrl ->
                                                    if (uploadedUrl.isNotBlank()) cb(Result.success(uploadedUrl))
                                                    else cb(Result.failure(IllegalStateException("بارگذاری فایل انجام نشد.")))
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            composable(
                                route = BetmoRoutes.EVENT_DETAIL,
                                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
                            ) { entry ->
                                val eventId = Uri.decode(entry.arguments?.getString("eventId").orEmpty())
                                val event = events.firstOrNull { it.id == eventId }
                                val socialEventDetailsById by viewModel.socialEventDetailsById.collectAsStateWithLifecycle()
                                val socialEventAttendees by viewModel.socialEventAttendees.collectAsStateWithLifecycle()
                                val socialEventsBusy by viewModel.socialEventsBusy.collectAsStateWithLifecycle()
                                androidx.compose.runtime.LaunchedEffect(eventId) {
                                    viewModel.loadSocialEventDetail(eventId)
                                }
                                EventDetailScreen(
                                    event = event,
                                    workshops = workshops,
                                    products = products,
                                    contactSettings = contactSettings,
                                    currentUserName = currentUserName,
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenWorkshop = { wid ->
                                        navController.navigate(BetmoRoutes.workshop(wid)) { launchSingleTop = true }
                                    },
                                    onOpenProduct = { pid ->
                                        navController.navigate(BetmoRoutes.product(pid)) { launchSingleTop = true }
                                    },
                                    onSubmitRegistration = { name, phone, type, title, desc, role, inst ->
                                        requireAuthOr(BetmoRoutes.event(eventId)) {
                                            viewModel.submitRequest(
                                                userName = name,
                                                phone = phone,
                                                requestType = type,
                                                targetTitle = title,
                                                description = desc,
                                                participantRole = role,
                                                instrument = inst
                                            )
                                        }
                                    },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } },
                                    portalSession = portalSession,
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.event(eventId)
                                        showGuestAuthDialog = true
                                    },
                                    eventCategories = eventCategories,
                                    eventTimers = eventTimers,
                                    socialEventDetail = socialEventDetailsById[eventId],
                                    socialEventAttendees = socialEventAttendees,
                                    socialEventsBusy = socialEventsBusy,
                                    onRsvpSocialEvent = { st ->
                                        requireAuthOr(BetmoRoutes.event(eventId)) {
                                            viewModel.rsvpToSocialEvent(eventId, st)
                                        }
                                    },
                                    onUpdateSocialEvent = { req ->
                                        viewModel.updateSocialEvent(eventId, req)
                                    },
                                    onCancelSocialEvent = { reason, notify ->
                                        viewModel.cancelSocialEvent(eventId, reason, notify)
                                    },
                                    onLoadSocialEventAttendees = {
                                        viewModel.loadSocialEventAttendees(eventId)
                                    },
                                    onManageSocialEventAttendee = { uid, action ->
                                        viewModel.manageSocialEventAttendee(eventId, uid, action)
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.WORKSHOP_DETAIL,
                                arguments = listOf(navArgument("workshopId") { type = NavType.StringType })
                            ) { entry ->
                                val workshopId = Uri.decode(entry.arguments?.getString("workshopId").orEmpty())
                                val workshop = workshops.firstOrNull { it.id == workshopId }
                                WorkshopDetailScreen(
                                    workshop = workshop,
                                    events = events,
                                    contactSettings = contactSettings,
                                    currentUserName = currentUserName,
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenEvent = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    onSubmitWorkshopRegistration = { name, phone, _, _, desc ->
                                        if (workshop != null) {
                                            viewModel.submitWorkshopRegistration(workshop, name, phone, desc)
                                        }
                                    },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } },
                                    portalSession = portalSession,
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.workshop(workshopId)
                                        showGuestAuthDialog = true
                                    }
                                )
                            }

                            composable(BetmoRoutes.TALENT_PLAN) {
                                TalentPlanScreen(
                                    pages = pages,
                                    contactSettings = contactSettings,
                                    currentUserName = currentUserName,
                                    onSubmitTalentRequest = { name, phone, type, title, desc ->
                                        requireAuthOr(BetmoRoutes.TALENT_PLAN) {
                                            viewModel.submitRequest(name, phone, type, title, desc)
                                        }
                                    },
                                    onOpenOunBaMan = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } }
                                )
                            }

                            composable(BetmoRoutes.BARG_RIZAN) {
                                LaunchedEffect(portalSession.authenticated, portalSession.userId) {
                                    viewModel.refreshBargRizanVideos(sort = bargRizanVideoSort, page = 1)
                                }
                                BargRizanScreen(
                                    mediaItems = mediaItems,
                                    categories = categories,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenVideo = { id -> navController.navigate(BetmoRoutes.video(id)) },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    products = products,
                                    onOpenProduct = { pid ->
                                        navController.navigate(BetmoRoutes.product(pid)) { launchSingleTop = true }
                                    },
                                    monthlyEntries = bargRizanEntries,
                                    comments = bargRizanComments,
                                    likedEntryIds = likedBargRizanIds,
                                    userReactions = bargRizanUserReactions,
                                    currentUserName = currentUserName,
                                    onToggleLike = { entryId -> viewModel.toggleBargRizanLike(entryId) },
                                    onToggleEmoji = { entryId, emoji ->
                                        viewModel.toggleBargRizanEmoji(entryId, emoji.symbol)
                                    },
                                    onAddComment = { entryId, body ->
                                        requireAuthOr(BetmoRoutes.BARG_RIZAN) {
                                            viewModel.addBargRizanComment(entryId, body)
                                        }
                                    },
                                    onSubmitChallenger = { performer, title, orgTitle, genre, videoUrl, note ->
                                        requireAuthOr(BetmoRoutes.BARG_RIZAN) {
                                            viewModel.submitBargRizanChallenger(
                                                performerName = performer,
                                                title = title,
                                                intro = note.ifBlank { "اثر ارسالی کاربر برای برگ\u200Cریزان" },
                                                organizationTitle = orgTitle,
                                                genreOrInstrument = genre,
                                                videoUrl = videoUrl,
                                                challengerNote = note
                                            )
                                        }
                                    },
                                    isAuthenticated = portalSession.authenticated,
                                    isProfileComplete = com.example.data.model.BargRizanVideoSorter.isProfileCompleteForComment(portalSession),
                                    onOpenAuth = { registerMode ->
                                        onOpenAuth(registerMode, BetmoRoutes.BARG_RIZAN)
                                    },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    archiveVideos = bargRizanVideos,
                                    onOpenInAppUrl = openInAppUrl,
                                    portalSession = portalSession,
                                    onSaveMedia = viewModel::saveMedia,
                                    onDeleteMedia = viewModel::deleteMedia,
                                    onUploadMedia = viewModel::uploadMediaWithResult,
                                    onDeleteUploadedMedia = viewModel::deleteUploadedMediaFile,
                                    selectedSort = bargRizanVideoSort,
                                    hasMoreVideos = bargRizanHasMoreVideos,
                                    onSelectSort = viewModel::setBargRizanVideoSort,
                                    onLoadMoreVideos = viewModel::loadMoreBargRizanVideos,
                                    onRecordVideoView = viewModel::recordBargRizanVideoView,
                                    onToggleVideoLike = { vid, vType ->
                                        viewModel.toggleBargRizanVideoLike(
                                            videoId = vid,
                                            videoType = vType
                                        )
                                    },
                                    onToggleVideoSave = viewModel::toggleBargRizanVideoSave,
                                    onRecordVideoShare = viewModel::recordBargRizanVideoShare,
                                    onLoadVideoComments = viewModel::fetchBargRizanVideoComments,
                                    onAddVideoComment = viewModel::addBargRizanVideoComment,
                                    onDeleteVideoComment = viewModel::deleteBargRizanVideoComment
                                )
                            }

                            composable(
                                route = BetmoRoutes.VIDEO_PLAYER,
                                arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
                            ) { entry ->
                                val mediaId = Uri.decode(entry.arguments?.getString("mediaId").orEmpty())
                                val media = mediaItems.firstOrNull { it.id == mediaId }
                                VideoPlayerScreen(
                                    media = media,
                                    contactSettings = contactSettings,
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    isAuthenticated = portalSession.authenticated,
                                    isProfileComplete = com.example.data.model.BargRizanVideoSorter.isProfileCompleteForComment(portalSession),
                                    onRequireAuth = { onOpenAuth(false, BetmoRoutes.video(mediaId)) },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    onRecordView = viewModel::recordBargRizanVideoView,
                                    onToggleLike = { vid, vType ->
                                        viewModel.toggleBargRizanVideoLike(
                                            videoId = vid,
                                            videoType = vType
                                        )
                                    },
                                    onToggleSave = viewModel::toggleBargRizanVideoSave,
                                    onRecordShare = viewModel::recordBargRizanVideoShare,
                                    onLoadComments = viewModel::fetchBargRizanVideoComments,
                                    onAddComment = viewModel::addBargRizanVideoComment,
                                    onDeleteComment = viewModel::deleteBargRizanVideoComment
                                )
                            }

                            composable(BetmoRoutes.CAMPAIGNS) {
                                CampaignsScreen(
                                    campaigns = campaigns,
                                    contactSettings = contactSettings,
                                    isEditor = isEditor,
                                    onOpenCampaign = { id -> navController.navigate(BetmoRoutes.campaign(id)) },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    onOpenAdmin = openAdminPanelOrAuth,
                                    onOpenOunBaMan = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    },
                                    portalSession = portalSession,
                                    internalBanners = internalBanners,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    currentUserName = currentUserName,
                                    onSubmitCampaignRegistration = { camp, name, phone, details ->
                                        viewModel.submitCampaignRegistration(camp, name, phone, details)
                                    },
                                    onSubmitCampaignParticipation = { camp, name, phone, details, inst, role ->
                                        viewModel.submitCampaignRegistration(camp, name, phone, details, inst, role)
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.CAMPAIGNS
                                        showGuestAuthDialog = true
                                    },
                                    onSaveCampaign = viewModel::saveCampaign,
                                    onDeleteCampaign = viewModel::deleteCampaign
                                )
                            }

                            composable(BetmoRoutes.OUN_BA_MAN) {
                                BandExplorerScreen(
                                    selectedPath = selectedBandPath,
                                    contactSettings = contactSettings,
                                    onSelectPath = { path ->
                                        viewModel.selectBandPath(path)
                                    },
                                    onOpenPathDetail = { path ->
                                        viewModel.selectBandPath(path)
                                        navController.navigate(BetmoRoutes.bandDetail(path.pathId)) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    eventTimers = eventTimers,
                                    onOpenInAppUrl = openInAppUrl,
                                    portalSession = portalSession,
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.OUN_BA_MAN
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitEnsembleMembership = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.OUN_BA_MAN) {
                                            submitUnifiedAction("ENSEMBLE_SUBSCRIPTION", "OUN_BA_MAN", kind, f, l, p, note, ow)
                                        }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.CAMPAIGN_DETAIL,
                                arguments = listOf(navArgument("campaignId") { type = NavType.StringType })
                            ) { entry ->
                                val campaignId = Uri.decode(entry.arguments?.getString("campaignId").orEmpty())
                                val campaign = campaigns.firstOrNull { it.id == campaignId }
                                CampaignDetailScreen(
                                    campaign = campaign,
                                    contactSettings = contactSettings,
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) },
                                    portalSession = portalSession,
                                    currentUserName = currentUserName,
                                    onSubmitCampaignRegistration = { camp, name, phone, details ->
                                        viewModel.submitCampaignRegistration(camp, name, phone, details)
                                    },
                                    onSubmitCampaignParticipation = { camp, name, phone, details, inst, role ->
                                        viewModel.submitCampaignRegistration(camp, name, phone, details, inst, role)
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.campaign(campaignId)
                                        showGuestAuthDialog = true
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.PRODUCT_DETAIL,
                                arguments = listOf(navArgument("productId") { type = NavType.StringType })
                            ) { entry ->
                                val productId = Uri.decode(entry.arguments?.getString("productId").orEmpty())
                                val product = products.firstOrNull { it.id == productId }
                                ProductDetailScreen(
                                    product = product,
                                    events = events,
                                    organizations = organizations,
                                    stores = stores,
                                    venues = venues,
                                    houses = houses,
                                    contactSettings = contactSettings,
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenEvent = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    onOpenStore = { sid ->
                                        navController.navigate(BetmoRoutes.store(sid)) { launchSingleTop = true }
                                    },
                                    onOpenVenue = { vid ->
                                        navController.navigate(BetmoRoutes.venue(vid)) { launchSingleTop = true }
                                    },
                                    onOpenHouse = { hid ->
                                        navController.navigate(BetmoRoutes.house(hid)) { launchSingleTop = true }
                                    },
                                    onOpenOrganization = { oid ->
                                        navController.navigate(BetmoRoutes.orgDetail(oid)) { launchSingleTop = true }
                                    },
                                    onOpenContact = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } }
                                )
                            }

                            composable(
                                route = BetmoRoutes.HOUSE_DETAIL,
                                arguments = listOf(navArgument("houseId") { type = NavType.StringType })
                            ) { entry ->
                                val houseId = Uri.decode(entry.arguments?.getString("houseId").orEmpty())
                                val house = houses.firstOrNull { it.id == houseId }
                                val houseMembership = spaceMemberships.firstOrNull {
                                    it.targetType.equals("HOUSE", true) &&
                                        it.targetId == houseId &&
                                        (it.userId == portalSession.userId ||
                                            (portalSession.phone.isNotBlank() && it.phone == portalSession.phone))
                                }
                                val secMembership = sectionMemberships.firstOrNull {
                                    it.userId == portalSession.userId &&
                                        it.sectionType == SectionType.HOUSE &&
                                        it.sectionId == houseId
                                }
                                ConnectedSocialSpaceHost(
                                    viewModel = viewModel,
                                    sectionType = "HOUSE",
                                    sectionId = houseId,
                                    fallbackTitle = house?.name.orEmpty().ifBlank { "خانه ساز" },
                                    fallbackSubtitle = house?.instrumentName.orEmpty(),
                                    fallbackDescription = house?.description.orEmpty(),
                                    fallbackImageUrl = house?.imageUrl.orEmpty(),
                                    fallbackBackdropRes = instrumentDrawableForKey(house?.instrumentName.orEmpty().ifBlank { houseId }),
                                    bannerPlacement = "ALL",
                                    currentRouteForAuth = BetmoRoutes.house(houseId),
                                    requireAuthOr = requireAuthOr,
                                    onOpenAuth = {
                                        pendingAuthRoute = BetmoRoutes.house(houseId)
                                        showGuestAuthDialog = true
                                    },
                                    onBack = { navController.popBackStack() },
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    onOpenChatHub = { rId ->
                                        navController.navigate(BetmoRoutes.chatHub(rId)) { launchSingleTop = true }
                                    },
                                    onOpenEvent = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    onOpenWorkshop = { wid ->
                                        navController.navigate(BetmoRoutes.workshop(wid)) { launchSingleTop = true }
                                    },
                                    onOpenSupport = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenBtmoMembership = { retRoute, retLabel ->
                                        viewModel.setPendingBtmoReturnRoute(retRoute, retLabel)
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    extraExclusiveContent = {
                                        LiveAudioRoomsSection(
                                            sectionType = SectionType.HOUSE,
                                            sectionId = houseId,
                                            sectionTitle = house?.name.orEmpty(),
                                            portalSession = portalSession,
                                            rooms = audioRooms,
                                            currentSectionStatus = secMembership?.effectiveStatus(),
                                            legacySectionActive = houseMembership?.status.equals("ACTIVE", true),
                                            onRequireAuth = {
                                                pendingAuthRoute = BetmoRoutes.house(houseId)
                                                showGuestAuthDialog = true
                                            },
                                            onJoinRoom = { roomId ->
                                                requireAuthOr(BetmoRoutes.house(houseId)) {
                                                    viewModel.joinAudioRoom(roomId)
                                                }
                                            },
                                            onCreateRoom = { title, desc, access ->
                                                requireAuthOr(BetmoRoutes.house(houseId)) {
                                                    viewModel.createAudioRoom(
                                                        title = title,
                                                        description = desc,
                                                        sectionType = SectionType.HOUSE,
                                                        sectionId = houseId,
                                                        sectionTitle = house?.name.orEmpty(),
                                                        accessLevel = access
                                                    )
                                                }
                                            }
                                        )
                                    },
                                    extraAboutContent = {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            if (house != null) {
                                                SpaceLegacyInfoCard("درباره فضای داخلی خانه", house.internalSpaceNote)
                                                SpaceLegacyInfoCard("هماهنگی و مسئول خانه", house.coordinatorInfo)
                                            }
                                            UnifiedTwoIconMembershipCard(
                                                entitlementKey = "HOUSE_MEMBER",
                                                sectionTitleFa = "عضویت و تمدید ۳۰ روزه سرای نوازنده‌ها",
                                                sectionSubtitleFa = "تمدید یا درخواست عضویت ۳۰ روزه خانه ساز با تأیید کارشناس فعال می‌شود.",
                                                overview = myUnifiedMemberships,
                                                portalSession = portalSession,
                                                isBusy = unifiedMembershipSubmitting,
                                                showBtmoBadge = true,
                                                onRequireAuth = {
                                                    pendingAuthRoute = BetmoRoutes.house(houseId)
                                                    showGuestAuthDialog = true
                                                },
                                                onSubmitRequest = { kind, f, l, p, note, ow ->
                                                    requireAuthOr(BetmoRoutes.house(houseId)) {
                                                        submitUnifiedAction("HOUSE_MEMBER", "HOUSE_DETAIL", kind, f, l, p, note, ow)
                                                    }
                                                },
                                                tagPrefix = "house_space_${houseId}"
                                            )
                                            SectionMembershipUserCard(
                                                sectionType = SectionType.HOUSE,
                                                sectionId = houseId,
                                                sectionTitle = house?.name.orEmpty(),
                                                portalSession = portalSession,
                                                membership = secMembership,
                                                onRequireAuth = {
                                                    pendingAuthRoute = BetmoRoutes.house(houseId)
                                                    showGuestAuthDialog = true
                                                },
                                                onRequestMembership = { note ->
                                                    requireAuthOr(BetmoRoutes.house(houseId)) {
                                                        viewModel.requestSectionMembership(
                                                            sectionType = SectionType.HOUSE,
                                                            sectionId = houseId,
                                                            sectionTitle = house?.name.orEmpty(),
                                                            requestNote = note
                                                        )
                                                    }
                                                }
                                            )
                                            BetmoContactFooter(
                                                contactSettings = contactSettings,
                                                onOpenContactPage = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } }
                                            )
                                        }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.SOCIAL_SPACE,
                                arguments = listOf(
                                    navArgument("sectionType") { type = NavType.StringType },
                                    navArgument("sectionId") { type = NavType.StringType },
                                    navArgument("tab") {
                                        type = NavType.StringType
                                        defaultValue = "PUBLIC_CHAT"
                                    }
                                )
                            ) { entry ->
                                val rawType = Uri.decode(entry.arguments?.getString("sectionType").orEmpty())
                                val rawId = Uri.decode(entry.arguments?.getString("sectionId").orEmpty())
                                val rawTab = Uri.decode(entry.arguments?.getString("tab").orEmpty())
                                val normType = SocialSpaceIdUtils.normalizeSectionType(rawType)
                                val aliases = remember(normType, rawId) { SocialSpaceIdUtils.aliases(normType, rawId) }
                                val matchedClub = clubs.firstOrNull { it.id in aliases }
                                val matchedVenue = venues.firstOrNull { it.id in aliases }
                                val matchedHouse = houses.firstOrNull { it.id in aliases }
                                val matchedOrg = organizations.firstOrNull { it.id in aliases }
                                    ?: SeedData.defaultOrganizations.firstOrNull { it.id in aliases }
                                val matchedCat = categories.firstOrNull { it.id in aliases }
                                val title = when (normType) {
                                    "CLUB" -> matchedClub?.name ?: matchedVenue?.name ?: "باشگاه و کلوب"
                                    "HOUSE" -> matchedHouse?.name ?: "خانه ساز"
                                    "ORGANIZATION" -> matchedOrg?.name ?: "تشکل موسیقی"
                                    "HALL" -> matchedVenue?.name ?: "تالار و فضای اجرا"
                                    "COMMUNITY" -> matchedCat?.title ?: "گروه اجتماعی"
                                    else -> "مجموعه اجتماعی"
                                }
                                val subtitle = when (normType) {
                                    "CLUB" -> matchedClub?.genreName ?: matchedVenue?.styles.orEmpty()
                                    "HOUSE" -> matchedHouse?.instrumentName.orEmpty()
                                    "ORGANIZATION" -> matchedOrg?.categoryType.orEmpty()
                                    "HALL" -> matchedVenue?.activityType.orEmpty()
                                    else -> ""
                                }
                                val description = when (normType) {
                                    "CLUB" -> matchedClub?.description ?: matchedVenue?.description.orEmpty()
                                    "HOUSE" -> matchedHouse?.description.orEmpty()
                                    "ORGANIZATION" -> matchedOrg?.description.orEmpty()
                                    "HALL" -> matchedVenue?.description.orEmpty()
                                    "COMMUNITY" -> matchedCat?.description.orEmpty()
                                    else -> ""
                                }
                                val imageUrl = when (normType) {
                                    "CLUB" -> matchedClub?.imageUrl?.ifBlank { matchedVenue?.imageUrl.orEmpty() } ?: matchedVenue?.imageUrl.orEmpty()
                                    "HOUSE" -> matchedHouse?.imageUrl.orEmpty()
                                    "ORGANIZATION" -> matchedOrg?.imageUrl.orEmpty()
                                    "HALL" -> matchedVenue?.imageUrl.orEmpty()
                                    "COMMUNITY" -> matchedCat?.imageUrl.orEmpty()
                                    else -> ""
                                }
                                val backdrop = when (normType) {
                                    "CLUB" -> clubDrawableForGenre(matchedVenue?.genreKey.orEmpty().ifBlank { rawId })
                                    "HOUSE" -> instrumentDrawableForKey(matchedHouse?.instrumentName.orEmpty().ifBlank { rawId })
                                    else -> R.drawable.img_hero_music_world
                                }
                                val selfRoute = BetmoRoutes.socialSpace(normType, rawId, rawTab)
                                val secTypeEnum = when (normType) {
                                    "HOUSE" -> SectionType.HOUSE
                                    "CLUB" -> SectionType.CLUB
                                    "HALL" -> SectionType.HALL
                                    "ORGANIZATION" -> SectionType.ORGANIZATION
                                    else -> null
                                }
                                val secMembership = secTypeEnum?.let { st ->
                                    sectionMemberships.firstOrNull {
                                        it.userId == portalSession.userId && it.sectionType == st && it.sectionId in aliases
                                    }
                                }
                                val clubReqs = if (normType == "CLUB") {
                                    clubExecutiveRequests.filter {
                                        it.clubId in aliases && (portalSession.isAdminSession || it.userId == portalSession.userId)
                                    }
                                } else emptyList()
                                ConnectedSocialSpaceHost(
                                    viewModel = viewModel,
                                    sectionType = normType,
                                    sectionId = rawId,
                                    fallbackTitle = title,
                                    fallbackSubtitle = subtitle,
                                    fallbackDescription = description,
                                    fallbackImageUrl = imageUrl,
                                    fallbackBackdropRes = backdrop,
                                    bannerPlacement = if (normType == "CLUB") "CLUBS" else "ALL",
                                    initialTab = SocialSpaceTab.fromRaw(rawTab),
                                    currentRouteForAuth = selfRoute,
                                    requireAuthOr = requireAuthOr,
                                    onOpenAuth = {
                                        pendingAuthRoute = selfRoute
                                        showGuestAuthDialog = true
                                    },
                                    onBack = { navController.popBackStack() },
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenBannerRoute = navigateToElevatorFloorKey,
                                    onOpenChatHub = { rId ->
                                        navController.navigate(BetmoRoutes.chatHub(rId)) { launchSingleTop = true }
                                    },
                                    onOpenBtmoMembership = { retRoute, retLabel ->
                                        viewModel.setPendingBtmoReturnRoute(retRoute, retLabel)
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenEvent = { eid ->
                                        navController.navigate(BetmoRoutes.event(eid)) { launchSingleTop = true }
                                    },
                                    onOpenWorkshop = { wid ->
                                        navController.navigate(BetmoRoutes.workshop(wid)) { launchSingleTop = true }
                                    },
                                    onOpenSupport = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    extraExclusiveContent = if (secTypeEnum != null) {
                                        {
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                LiveAudioRoomsSection(
                                                    sectionType = secTypeEnum,
                                                    sectionId = rawId,
                                                    sectionTitle = title,
                                                    portalSession = portalSession,
                                                    rooms = audioRooms,
                                                    currentSectionStatus = secMembership?.effectiveStatus(),
                                                    onRequireAuth = {
                                                        pendingAuthRoute = selfRoute
                                                        showGuestAuthDialog = true
                                                    },
                                                    onJoinRoom = { roomId ->
                                                        requireAuthOr(selfRoute) { viewModel.joinAudioRoom(roomId) }
                                                    },
                                                    onCreateRoom = { rTitle, desc, access ->
                                                        requireAuthOr(selfRoute) {
                                                            viewModel.createAudioRoom(
                                                                title = rTitle,
                                                                description = desc,
                                                                sectionType = secTypeEnum,
                                                                sectionId = rawId,
                                                                sectionTitle = title,
                                                                accessLevel = access
                                                            )
                                                        }
                                                    }
                                                )
                                                if (normType == "CLUB") {
                                                    ClubExecutiveRequestsExtraSection(
                                                        clubId = matchedVenue?.id ?: rawId,
                                                        clubTitle = title,
                                                        genreKey = matchedVenue?.genreKey.orEmpty(),
                                                        requests = clubReqs,
                                                        onSubmitExecutiveRequest = { kind, rTitle, city, equip, filming, desc ->
                                                            requireAuthOr(selfRoute) {
                                                                viewModel.submitClubExecutiveRequest(
                                                                    clubId = matchedVenue?.id ?: rawId,
                                                                    clubTitle = title,
                                                                    requestKind = kind,
                                                                    title = rTitle,
                                                                    preferredVenueCity = city,
                                                                    equipmentNeeds = equip,
                                                                    needsFilming = filming,
                                                                    description = desc
                                                                )
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    } else null,
                                    extraAboutContent = {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            if (matchedClub != null) {
                                                SpaceLegacyInfoCard("درباره فضای داخلی کلوب", matchedClub.internalSpaceNote)
                                                SpaceLegacyInfoCard("هماهنگی و مسئول کلوب", matchedClub.coordinatorInfo)
                                            }
                                            if (normType == "CLUB" || normType == "HOUSE") {
                                                UnifiedTwoIconMembershipCard(
                                                    entitlementKey = if (normType == "CLUB") "CLUB_MEMBER" else "HOUSE_MEMBER",
                                                    sectionTitleFa = if (normType == "CLUB") "عضویت و تمدید ۳۰ روزه کلوب" else "عضویت و تمدید ۳۰ روزه خانه ساز",
                                                    sectionSubtitleFa = "تمدید یا درخواست عضویت ۳۰ روزه با تأیید کارشناس فعال شده و دسترسی BTMO فعال می‌شود.",
                                                    overview = myUnifiedMemberships,
                                                    portalSession = portalSession,
                                                    isBusy = unifiedMembershipSubmitting,
                                                    showBtmoBadge = true,
                                                    onRequireAuth = {
                                                        pendingAuthRoute = selfRoute
                                                        showGuestAuthDialog = true
                                                    },
                                                    onSubmitRequest = { kind, f, l, p, note, ow ->
                                                        requireAuthOr(selfRoute) {
                                                            submitUnifiedAction(
                                                                if (normType == "CLUB") "CLUB_MEMBER" else "HOUSE_MEMBER",
                                                                "SOCIAL_SPACE",
                                                                kind, f, l, p, note, ow
                                                            )
                                                        }
                                                    },
                                                    tagPrefix = "social_${normType.lowercase()}_${rawId}"
                                                )
                                            }
                                            if (secTypeEnum != null) {
                                                SectionMembershipUserCard(
                                                    sectionType = secTypeEnum,
                                                    sectionId = rawId,
                                                    sectionTitle = title,
                                                    portalSession = portalSession,
                                                    membership = secMembership,
                                                    onRequireAuth = {
                                                        pendingAuthRoute = selfRoute
                                                        showGuestAuthDialog = true
                                                    },
                                                    onRequestMembership = { note ->
                                                        requireAuthOr(selfRoute) {
                                                            viewModel.requestSectionMembership(
                                                                sectionType = secTypeEnum,
                                                                sectionId = rawId,
                                                                sectionTitle = title,
                                                                requestNote = note
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                            BetmoContactFooter(
                                                contactSettings = contactSettings,
                                                onOpenContactPage = { navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true } }
                                            )
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.SUPPORT_TICKETS) {
                                SupportTicketsScreen(
                                    portalSession = portalSession,
                                    tickets = supportTickets,
                                    ticketMessages = ticketMessages,
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.SUPPORT_TICKETS
                                        showGuestAuthDialog = true
                                    },
                                    onCreateTicket = { subj, cat, prio, msg ->
                                        viewModel.createSupportTicket(subj, cat, prio, msg)
                                    },
                                    onReplyTicket = { tid, body ->
                                        viewModel.replySupportTicket(tid, body)
                                    },
                                    isVoiceUploading = ticketVoiceUploading,
                                    onReplyTicketVoice = { tid, bytes, dur, fname ->
                                        viewModel.replySupportTicketVoice(tid, bytes, dur, fname)
                                    },
                                    onCreateVoiceTicket = { subj, cat, prio, msg, bytes, fname, dur ->
                                        viewModel.createSupportTicket(
                                            subject = subj,
                                            category = cat,
                                            priority = prio,
                                            initialMessage = msg,
                                            voiceBytes = bytes,
                                            voiceFileName = fname,
                                            voiceDurationSec = dur
                                        )
                                    }
                                )
                            }

                            composable(BetmoRoutes.NOTIFICATIONS) {
                                NotificationsScreen(
                                    portalSession = portalSession,
                                    notifications = notifications,
                                    onMarkRead = { nid -> viewModel.markNotificationRead(nid) },
                                    onOpenRoute = { rKey -> navigateToElevatorFloorKey(rKey) },
                                    onMarkAllRead = { viewModel.markAllNotificationsRead() },
                                    hasMore = hasMoreNotifications,
                                    onLoadMore = { viewModel.loadMoreNotifications() },
                                    notificationsEnabled = notificationsEnabled,
                                    onToggleNotificationsEnabled = { enabled -> viewModel.setNotificationsEnabled(enabled) },
                                    onOpenUpdateDetails = { notif -> selectedUpdateNotification = notif }
                                )
                            }

                            composable(BetmoRoutes.SEARCH) {
                                GlobalSearchScreen(
                                    categories = categories,
                                    artists = artists,
                                    events = events,
                                    workshops = workshops,
                                    mediaItems = mediaItems,
                                    stores = stores,
                                    venues = venues,
                                    campaigns = campaigns,
                                    pages = pages,
                                    onOpenArtist = { id -> navController.navigate(BetmoRoutes.artist(id)) },
                                    onOpenCategory = { cat ->
                                        when (cat.sectionType) {
                                            "MAIN_MENU" -> openMainSlug(cat.slug)
                                            "HOME_INSTRUMENT" -> navController.navigate(BetmoRoutes.instrument(cat.id))
                                            "COMMUNITY_GROUP" -> navController.navigate(BetmoRoutes.communityGroup(cat.id))
                                            "ARC_MUSIC" -> navController.navigate(BetmoRoutes.arcSub(cat.id))
                                            else -> navController.navigate(BetmoRoutes.customCategory(cat.id))
                                        }
                                    },
                                    onOpenVideo = { id -> navController.navigate(BetmoRoutes.video(id)) },
                                    onOpenStore = { id -> navController.navigate(BetmoRoutes.store(id)) },
                                    onOpenVenue = { id -> navController.navigate(BetmoRoutes.venue(id)) },
                                    onOpenCampaign = { id -> navController.navigate(BetmoRoutes.campaign(id)) },
                                    onOpenPrograms = { openMainSlug("programs") },
                                    products = products,
                                    onOpenProduct = { pid ->
                                        navController.navigate(BetmoRoutes.product(pid)) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(BetmoRoutes.CONTACT) {
                                ContactUsScreen(
                                    contactSettings = contactSettings,
                                    socialLinks = socialLinks,
                                    defaultUserName = currentUserName,
                                    onSubmitContactMessage = { name, phone, type, target, desc ->
                                        requireAuthOr(BetmoRoutes.CONTACT) {
                                            viewModel.submitRequest(name, phone, type, target, desc)
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.BAND) {
                                BandExplorerScreen(
                                    selectedPath = selectedBandPath,
                                    contactSettings = contactSettings,
                                    onSelectPath = { path ->
                                        viewModel.selectBandPath(path)
                                    },
                                    onOpenPathDetail = { path ->
                                        viewModel.selectBandPath(path)
                                        navController.navigate(BetmoRoutes.bandDetail(path.pathId)) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    eventTimers = eventTimers,
                                    onOpenInAppUrl = openInAppUrl,
                                    portalSession = portalSession,
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.BAND
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitEnsembleMembership = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.BAND) {
                                            submitUnifiedAction("ENSEMBLE_SUBSCRIPTION", "BAND_EXPLORER", kind, f, l, p, note, ow)
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.ACTIVE_ENSEMBLES) {
                                ActiveEnsemblesScreen(
                                    config = activeEnsemblesConfig,
                                    canManage = viewModel.canManageActiveEnsembles(portalSession),
                                    contactSettings = contactSettings,
                                    onOpenBandPath = { path ->
                                        viewModel.selectBandPath(path)
                                        navController.navigate(BetmoRoutes.bandDetail(path.pathId)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenBandExplorer = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    },
                                    onUpsertItem = { item ->
                                        viewModel.upsertActiveEnsemble(item)
                                    },
                                    onDeleteItem = { itemId ->
                                        viewModel.deleteActiveEnsemble(itemId)
                                    },
                                    onToggleEnabled = { itemId ->
                                        viewModel.toggleActiveEnsembleEnabled(itemId)
                                    },
                                    onToggleAgeGroup = { itemId, ageGroup ->
                                        viewModel.toggleActiveEnsembleAgeGroup(itemId, ageGroup)
                                    },
                                    onMoveOrder = { itemId, delta ->
                                        viewModel.moveActiveEnsembleOrder(itemId, delta)
                                    },
                                    onResetToDefault = {
                                        viewModel.resetActiveEnsemblesToDefault()
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    portalSession = portalSession,
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.ACTIVE_ENSEMBLES
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitEnsembleMembership = { kind, f, l, p, note, ow ->
                                        requireAuthOr(BetmoRoutes.ACTIVE_ENSEMBLES) {
                                            submitUnifiedAction("ENSEMBLE_SUBSCRIPTION", "ACTIVE_ENSEMBLES", kind, f, l, p, note, ow)
                                        }
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.BAND_DETAIL,
                                arguments = listOf(navArgument("pathId") { type = NavType.StringType })
                            ) { entry ->
                                val pathId = Uri.decode(entry.arguments?.getString("pathId").orEmpty())
                                val resolvedPath = com.example.data.model.BandCatalog.findByPathId(pathId)
                                    ?: selectedBandPath
                                    ?: com.example.data.model.BandCatalog.allPaths.first()
                                BandPathDetailScreen(
                                    path = resolvedPath,
                                    contactSettings = contactSettings,
                                    organizations = organizations,
                                    clubs = clubs,
                                    events = events,
                                    workshops = workshops,
                                    mediaItems = mediaItems,
                                    session = portalSession,
                                    onSubmitRequest = { name, phone, type, title, desc ->
                                        viewModel.submitRequest(name, phone, type, title, desc)
                                    },
                                    onOpenOrganization = { orgId ->
                                        navController.navigate(BetmoRoutes.orgDetail(orgId)) { launchSingleTop = true }
                                    },
                                    onOpenPrograms = {
                                        navigateToMainTab(BetmoRoutes.PROGRAMS)
                                    },
                                    onOpenVideo = { id ->
                                        navController.navigate(BetmoRoutes.video(id)) { launchSingleTop = true }
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    unifiedMembershipOverview = myUnifiedMemberships,
                                    isMembershipBusy = unifiedMembershipSubmitting,
                                    onRequireAuthForMembership = {
                                        pendingAuthRoute = BetmoRoutes.bandDetail(resolvedPath.pathId)
                                        showGuestAuthDialog = true
                                    },
                                    onSubmitEnsembleMembership = { kind, f, l, p, note, ow, onResult ->
                                        if (!portalSession.authenticated) {
                                            pendingAuthRoute = BetmoRoutes.bandDetail(resolvedPath.pathId)
                                            showGuestAuthDialog = true
                                            onResult(Result.failure(IllegalStateException("برای ثبت درخواست ابتدا وارد حساب کاربری خود شوید.")))
                                        } else {
                                            submitUnifiedAction(
                                                entitlementKey = "ENSEMBLE_SUBSCRIPTION",
                                                source = "BAND_DETAIL",
                                                requestKind = kind,
                                                firstName = f,
                                                lastName = l,
                                                phone = p,
                                                note = note,
                                                confirmOverwrite = ow,
                                                ensemblePath = resolvedPath,
                                                onResult = onResult
                                            )
                                        }
                                    }
                                )
                            }

                            composable(BetmoRoutes.NEWS) {
                                NewsScreen(
                                    newsPosts = newsPosts,
                                    comments = newsComments,
                                    likedNewsIds = likedNewsIds,
                                    bookmarkedNewsIds = bookmarkedNewsIds,
                                    session = portalSession,
                                    isEditor = isEditor,
                                    contactSettings = contactSettings,
                                    onToggleLike = { postId -> viewModel.toggleNewsLike(postId) },
                                    onToggleBookmark = { postId -> viewModel.toggleNewsBookmark(postId) },
                                    onAddComment = { postId, body ->
                                        if (portalSession.authenticated) {
                                            viewModel.addNewsComment(postId, body)
                                        } else {
                                            pendingAuthRoute = BetmoRoutes.NEWS
                                            showGuestAuthDialog = true
                                        }
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.NEWS
                                        showGuestAuthDialog = true
                                    },
                                    onOpenInAppUrl = openInAppUrl,
                                    onOpenAdminNews = openAdminPanelOrAuth,
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onSaveNewsPost = { post -> viewModel.saveNewsPost(post) },
                                    onDeleteNewsPost = { id -> viewModel.deleteNewsPost(id) },
                                    onUploadMedia = viewModel::uploadMediaWithResult
                                )
                            }

                            composable(BetmoRoutes.SUGGESTIONS) {
                                ProposalsPortalScreen(
                                    portalSession = portalSession,
                                    suggestions = suggestions,
                                    contactSettings = contactSettings,
                                    onSubmitSuggestion = { title, category, description ->
                                        requireAuthOr(BetmoRoutes.SUGGESTIONS) {
                                            viewModel.submitSuggestion(title, category, description)
                                        }
                                    },
                                    onRequireAuth = {
                                        pendingAuthRoute = BetmoRoutes.SUGGESTIONS
                                        showGuestAuthDialog = true
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    onOpenSupportTickets = {
                                        navController.navigate(BetmoRoutes.SUPPORT_TICKETS) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(BetmoRoutes.NOTABLE_MEMBERS) {
                                NotableMembersGazetteScreen(
                                    members = notableMembers,
                                    isEditor = isEditor,
                                    contactSettings = contactSettings,
                                    onOpenAdminHonorRoll = openAdminPanelOrAuth,
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    portalSession = portalSession,
                                    onUploadMemberPhoto = viewModel::uploadNotableMemberPhoto,
                                    onSaveNotableMember = viewModel::saveNotableMember,
                                    onDeleteNotableMember = viewModel::deleteNotableMember
                                )
                            }

                            composable(BetmoRoutes.STUDENT_ONBOARDING) {
                                StudentOnboardingScreen(
                                    portalSession = portalSession,
                                    onSubmitOnboarding = { data, isPartial, onComplete ->
                                        viewModel.submitStudentOnboarding(data, isPartial, onComplete)
                                    },
                                    onOpenBand = {
                                        navController.navigate(BetmoRoutes.BAND) { launchSingleTop = true }
                                    },
                                    onOpenArcMusic = {
                                        navController.navigate(BetmoRoutes.ARC_MUSIC) { launchSingleTop = true }
                                    },
                                    onOpenClubs = {
                                        navController.navigate(BetmoRoutes.CLUBS) { launchSingleTop = true }
                                    },
                                    onOpenMusicEducation = {
                                        navController.navigate(BetmoRoutes.ABOUT_BTMO) { launchSingleTop = true }
                                    },
                                    onOpenAmbassadorPortal = {
                                        navController.navigate(BetmoRoutes.AMBASSADOR_PORTAL) { launchSingleTop = true }
                                    },
                                    onOpenProfile = {
                                        navController.navigate(BetmoRoutes.PROFILE) { launchSingleTop = true }
                                    },
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(
                                route = BetmoRoutes.SMART_MEMBERSHIP_PATTERN,
                                arguments = listOf(
                                    navArgument("category") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    },
                                    navArgument("showResults") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    }
                                )
                            ) { entry ->
                                val initialCategoryArg = Uri.decode(entry.arguments?.getString("category").orEmpty())
                                val showResultsArg = entry.arguments?.getBoolean("showResults") ?: false
                                SmartMembershipScreen(
                                    portalSession = portalSession,
                                    savedSubmission = smartMembershipProfile,
                                    initialCategoryKey = initialCategoryArg.ifBlank { null },
                                    startOnResults = showResultsArg,
                                    onSubmitSmartMembership = { submission, onSaved ->
                                        viewModel.submitSmartMembership(submission, onSaved)
                                    },
                                    onOpenSection = { section ->
                                        val targetRoute = when (section) {
                                            SmartAccessSection.ATLAS_MEMBERSHIP -> BetmoRoutes.ATLAS_PORTAL
                                            SmartAccessSection.GENERAL_CLUB -> BetmoRoutes.BARG_RIZAN
                                            SmartAccessSection.SPECIALIZED_CLUB -> BetmoRoutes.performances(tab = "SOCIETY", clubTarget = "SPECIALIZED")
                                            SmartAccessSection.WORKSHOPS -> BetmoRoutes.programs(1)
                                            SmartAccessSection.BTMO_INTRO -> BetmoRoutes.ABOUT_BTMO
                                            SmartAccessSection.EVENT_WINDOW -> BetmoRoutes.programs(0)
                                            SmartAccessSection.AMBASSADOR_PORTAL -> BetmoRoutes.AMBASSADOR_PORTAL
                                            SmartAccessSection.GOLDEN_ANGELS_PORTAL -> BetmoRoutes.GOLDEN_ANGELS_PORTAL
                                            SmartAccessSection.SUGGESTIONS -> BetmoRoutes.SUGGESTIONS
                                            SmartAccessSection.GROUP_PLAYING -> BetmoRoutes.BAND
                                            SmartAccessSection.CONTEST -> BetmoRoutes.arcSub("arc_contest")
                                            SmartAccessSection.FREE_THINKING_CHAIRS -> BetmoRoutes.CHAIRS
                                            SmartAccessSection.MUSIC_CLINIC -> BetmoRoutes.CLINIC_MUSIC
                                            SmartAccessSection.ART_MUSIC -> BetmoRoutes.ARC_MUSIC
                                            SmartAccessSection.KERMANSHAH_MUSIC_NIGHTS -> {
                                                val nightsEvent = events.firstOrNull {
                                                    it.id == "event_kermanshah_nights" || it.title.contains("شب‌های موسیقی")
                                                }
                                                if (nightsEvent != null) BetmoRoutes.event(nightsEvent.id) else BetmoRoutes.programs(0)
                                            }
                                            SmartAccessSection.NEWS -> BetmoRoutes.NEWS
                                            SmartAccessSection.HALL -> BetmoRoutes.performances(tab = "HALL")
                                            SmartAccessSection.CLUBS -> BetmoRoutes.performances(tab = "CLUB")
                                            SmartAccessSection.SARAYE_NAVAZANDEGAN -> BetmoRoutes.SARAYE_NAVAZANDEGAN
                                        }
                                        navController.navigate(targetRoute) { launchSingleTop = true }
                                    },
                                    onOpenLegacyStudentQuestionnaire = {
                                        navController.navigate(BetmoRoutes.STUDENT_ONBOARDING) { launchSingleTop = true }
                                    },
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(BetmoRoutes.CHAIRS) {
                                FreeThinkingChairsScreen(
                                    chairs = freeThinkingChairs,
                                    registrations = chairRegistrations,
                                    portalSession = portalSession,
                                    contactSettings = contactSettings,
                                    onSubmitRegistration = { chairId, chairTitle, fullName, phone, kind, topic, notes, onDone ->
                                        viewModel.submitChairRegistration(
                                            chairId = chairId,
                                            chairTitle = chairTitle,
                                            fullName = fullName,
                                            phone = phone,
                                            registrationKind = kind,
                                            proposedTopic = topic,
                                            notes = notes,
                                            onSuccessSubmitted = onDone
                                        )
                                    },
                                    onOpenContact = {
                                        navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
                                    },
                                    userPollVotes = chairPollVotes,
                                    onVoteChair = { cid, agree ->
                                        viewModel.voteOnFreeThinkingChair(cid, agree)
                                    },
                                    organizations = organizations,
                                    onUploadSpeakerPhoto = { fname, bytes, mime, fallback, cb ->
                                        viewModel.uploadEventPosterBytes("chair_sp", fname, bytes, mime, fallback, cb)
                                    },
                                    onSaveChair = viewModel::saveFreeThinkingChair,
                                    onDeleteChair = viewModel::deleteFreeThinkingChair
                                )
                            }

                            composable(BetmoRoutes.ADMIN) {
                                if (isEditor) {
                                    AdminDashboardScreen(
                                        portalSession = portalSession,
                                        adminSession = adminSession,
                                        backendAdmins = backendAdmins,
                                        categories = categories,
                                        pages = pages,
                                        mediaItems = mediaItems,
                                        events = events,
                                        workshops = workshops,
                                        artists = artists,
                                        venues = venues,
                                        stores = stores,
                                        campaigns = campaigns,
                                        externalLinks = externalLinks,
                                        requests = requests,
                                        contactSettings = contactSettings,
                                        onSignOutAdmin = onSignOut,
                                        viewModel = viewModel,
                                        onOpenChatRoom = { targetRoomId ->
                                            navController.navigate(BetmoRoutes.chatHub(targetRoomId)) { launchSingleTop = true }
                                        }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            com.example.ui.cms.MokText(
                                                text = if (portalSession.authenticated) {
                                                    "شما مجوز دسترسی به این بخش را ندارید."
                                                } else {
                                                    "شما مجوز دسترسی به این بخش را ندارید.\nبرای ورود به پنل مدیریت با حساب مدیر وارد شوید."
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.testTag("admin_access_denied_text")
                                            )
                                            if (!portalSession.authenticated) {
                                                Button(
                                                    onClick = { onOpenAuth(false, BetmoRoutes.ADMIN) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = DarkBrown,
                                                        contentColor = GoldLight
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("admin_gate_login_btn")
                                                ) {
                                                    com.example.ui.cms.MokText(
                                                        "ورود به پنل مدیریت",
                                                        fontWeight = FontWeight.Normal,
                                                        cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                                                    )
                                                }
                                            } else {
                                                Button(
                                                    onClick = { navController.popBackStack() },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = DarkBrown,
                                                        contentColor = GoldLight
                                                    ),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    com.example.ui.cms.MokText(
                                                        "بازگشت",
                                                        fontWeight = FontWeight.Normal,
                                                        cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }

                        if (!hideAppChrome && currentRoute != BetmoRoutes.ADMIN && currentRoute != BetmoRoutes.CHAT_HUB) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 16.dp, bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SmartTrebleClefButton(
                                    config = smartTrebleClefConfig,
                                    canManage = canManageSmartTrebleClef,
                                    reduceMotion = reduceMotion,
                                    onClick = {
                                        if (canManageSmartTrebleClef) {
                                            trebleClefSaveError = null
                                            showTrebleClefControlDialog = true
                                        } else if (smartTrebleClefConfig.enabled) {
                                            val target = smartTrebleClefConfig.resolvedDestination()
                                            if (target != null) {
                                                navigateToTrebleClefDestination(target)
                                            } else {
                                                showTrebleClefNoticeDialog = true
                                            }
                                        }
                                    }
                                )
                                QuickAccessFloatingButton(
                                    onClick = navigateToAccess
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showElevatorModal) {
        GoldenElevatorModal(
            floors = floors,
            currentRouteKey = routeToElevatorKey(currentRoute),
            onDismiss = { showElevatorModal = false },
            onEnterFloorRoute = { floor ->
                navigateToElevatorFloorKey(floor.routeKey)
            },
            onEnterRouteKey = { key ->
                navigateToElevatorFloorKey(key)
            }
        )
    }

    if (showTrebleClefControlDialog && canManageSmartTrebleClef) {
        SmartTrebleClefControlDialog(
            config = smartTrebleClefConfig,
            isSaving = isSavingTrebleClef,
            errorMessage = trebleClefSaveError,
            onDismiss = {
                if (!isSavingTrebleClef) {
                    trebleClefSaveError = null
                    showTrebleClefControlDialog = false
                }
            },
            onSave = { nextEnabled, nextTargetKey, nextNote ->
                trebleClefSaveError = null
                isSavingTrebleClef = true
                viewModel.saveSmartTrebleClefConfig(
                    enabled = nextEnabled,
                    targetKey = nextTargetKey,
                    announcementText = nextNote,
                    onResult = { result ->
                        isSavingTrebleClef = false
                        if (result.isSuccess) {
                            trebleClefSaveError = null
                            showTrebleClefControlDialog = false
                        } else {
                            trebleClefSaveError = result.exceptionOrNull()?.localizedMessage
                                ?.takeIf { it.isNotBlank() }
                                ?: "خطا در ذخیره وضعیت کلید سل هوشمند"
                        }
                    }
                )
            },
            onOpenDestination = { dest ->
                trebleClefSaveError = null
                showTrebleClefControlDialog = false
                navigateToTrebleClefDestination(dest)
            }
        )
    }

    if (showTrebleClefNoticeDialog) {
        SmartTrebleClefNoticeDialog(
            announcementText = smartTrebleClefConfig.announcementText,
            onDismiss = { showTrebleClefNoticeDialog = false }
        )
    }

    if (showSupportDialog) {
        SupportHelpDialog(
            contactSettings = contactSettings,
            onDismiss = { showSupportDialog = false },
            onOpenContactPage = {
                navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
            },
            onOpenSupportTickets = {
                navController.navigate(BetmoRoutes.SUPPORT_TICKETS) { launchSingleTop = true }
            }
        )
    }

    if (showGuestAuthDialog) {
        GuestAuthPromptDialog(
            onDismiss = {
                showGuestAuthDialog = false
                pendingAuthRoute = null
            },
            onGoRegister = {
                val target = pendingAuthRoute
                showGuestAuthDialog = false
                pendingAuthRoute = null
                onOpenAuth(true, target)
            },
            onGoLogin = {
                val target = pendingAuthRoute
                showGuestAuthDialog = false
                pendingAuthRoute = null
                onOpenAuth(false, target)
            }
        )
    }

    publicMemberProfileState?.let { memberState ->
        val prof = memberState.profile
        val isSelf = prof != null && (
            (prof.internalUserId.isNotBlank() && prof.internalUserId == portalSession.userId) ||
                (prof.publicUsername.isNotBlank() && prof.publicUsername.equals(portalSession.publicUsername, ignoreCase = true))
            )
        val canDm = portalSession.authenticated &&
            prof != null &&
            !isSelf &&
            (prof.publicUsername.isNotBlank() || prof.internalUserId.isNotBlank() || prof.identifier.isNotBlank())
        PublicMemberProfileDialog(
            state = memberState,
            viewerIsAdminOrOwner = portalSession.isAdminOrOwner,
            canStartDirectChat = canDm,
            onStartDirectChat = if (canDm && prof != null) {
                {
                    viewModel.startDirectChatWithMember(
                        targetUsername = prof.publicUsername,
                        targetDisplayName = prof.displayName,
                        targetUserId = prof.internalUserId.ifBlank { prof.identifier }
                    ) { room ->
                        navController.navigate(BetmoRoutes.chatHub(room.id)) {
                            launchSingleTop = true
                        }
                    }
                }
            } else null,
            onDismiss = { viewModel.dismissPublicMemberProfile() }
        )
    }

    if (showPublicRedirectDialog) {
        PublicSpecializedRedirectDialog(
            onDismiss = { viewModel.dismissPublicRedirectDialog() },
            onGoPerformances = {
                navController.navigate(BetmoRoutes.PERFORMANCES) { launchSingleTop = true }
            },
            onGoEvents = {
                navigateToMainTab(BetmoRoutes.PROGRAMS)
            },
            onGoBargRizan = {
                navController.navigate(BetmoRoutes.BARG_RIZAN) { launchSingleTop = true }
            },
            onGoContact = {
                navController.navigate(BetmoRoutes.CONTACT) { launchSingleTop = true }
            },
            onChangePosition = {
                viewModel.selectPosition(UserPosition.SPECIALIZED)
                navController.navigate(BetmoRoutes.positionDetail(UserPosition.SPECIALIZED.key)) {
                    launchSingleTop = true
                }
            }
        )
    }

    clubChatBlockedNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { clubChatBlockedNotice = null },
            containerColor = WarmWhite,
            title = {
                com.example.ui.cms.MokText(
                    text = "دسترسی به گفتگوی کلوب",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    cmsRole = com.example.ui.cms.MokCmsTextRole.TITLE
                )
            },
            text = {
                com.example.ui.cms.MokText(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    cmsEditable = false
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        clubChatBlockedNotice = null
                        navController.navigate(BetmoRoutes.GOLDEN_ANGELS_PORTAL) { launchSingleTop = true }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                ) {
                    com.example.ui.cms.MokText(
                        "مشاهده پورتال Golden Angels",
                        cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                    )
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { clubChatBlockedNotice = null }) {
                    com.example.ui.cms.MokText(
                        "متوجه شدم",
                        color = TextPrimary,
                        cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                    )
                }
            }
        )
    }

    inAppBrowserTarget?.let { (title, url) ->
        InAppBrowserDialog(
            title = title,
            url = url,
            onDismiss = { inAppBrowserTarget = null }
        )
    }

    if (dynamicNodeStack.isNotEmpty()) {
        val currentNode = dynamicNodeStack.last()
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {
                dynamicNodeStack = if (dynamicNodeStack.size > 1) dynamicNodeStack.dropLast(1) else emptyList()
            },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            com.example.ui.components.MokSafeDialogInsetsFrame(scrimAlpha = 0f, backdropColor = androidx.compose.material3.MaterialTheme.colorScheme.background) {
            com.example.ui.screens.DynamicStructureScreen(
                node = currentNode,
                structure = appStructure,
                onBack = {
                    dynamicNodeStack = if (dynamicNodeStack.size > 1) dynamicNodeStack.dropLast(1) else emptyList()
                },
                onOpenChildNode = { child ->
                    when {
                        child.targetType.equals("SUBMENU", ignoreCase = true) ||
                            child.targetType.equals("DYNAMIC_PAGE", ignoreCase = true) -> {
                            dynamicNodeStack = dynamicNodeStack + child
                        }
                        child.targetType.equals("EXTERNAL_URL", ignoreCase = true) && child.targetRoute.isNotBlank() -> {
                            inAppBrowserTarget = child.title to child.targetRoute
                        }
                        child.targetRoute.isNotBlank() -> {
                            dynamicNodeStack = emptyList()
                            navigateToElevatorFloorKey(child.targetRoute.uppercase())
                        }
                    }
                },
                onOpenExternalUrl = { title, url ->
                    inAppBrowserTarget = title to url
                },
                onOpenInternalRoute = { route ->
                    dynamicNodeStack = emptyList()
                    navigateToElevatorFloorKey(route.uppercase())
                }
            )
            }
        }
    }

    if (showUnsavedCmsExitDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSavingGlobalCms) showUnsavedCmsExitDialog = false },
            containerColor = WarmWhite,
            title = {
                com.example.ui.cms.MokText(
                    "تغییرات ذخیره‌نشده",
                    color = TextPrimary,
                    cmsRole = com.example.ui.cms.MokCmsTextRole.TITLE
                )
            },
            text = {
                com.example.ui.cms.MokText(
                    "شما ${pendingCmsEdits.size} تغییر ذخیره‌نشده در حالت ویرایش سراسری دارید. مایل به ذخیره آن‌ها روی سرور هستید؟",
                    color = com.example.ui.theme.TextSecondary,
                    cmsEditable = false
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedCmsExitDialog = false
                        flushPendingCmsEdits(true)
                    },
                    enabled = !isSavingGlobalCms,
                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier.testTag("cms_unsaved_save_exit_btn")
                ) {
                    com.example.ui.cms.MokText(
                        "ذخیره و خروج",
                        cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                    )
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            pendingCmsEdits = emptyMap()
                            showUnsavedCmsExitDialog = false
                            inlineCmsEditMode = false
                        },
                        enabled = !isSavingGlobalCms,
                        modifier = Modifier.testTag("cms_unsaved_discard_btn")
                    ) {
                        com.example.ui.cms.MokText(
                            "لغو تغییرات",
                            color = com.example.ui.theme.ErrorRed,
                            cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                        )
                    }
                    androidx.compose.material3.TextButton(
                        onClick = { showUnsavedCmsExitDialog = false },
                        enabled = !isSavingGlobalCms,
                        modifier = Modifier.testTag("cms_unsaved_keep_editing_btn")
                    ) {
                        com.example.ui.cms.MokText(
                            "ادامه ویرایش",
                            cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                        )
                    }
                }
            }
        )
    }

    if (showCmsScreenInspector && viewModel.canManageCms()) {
        com.example.ui.cms.MokCmsScreenInspectorSheet(
            screenId = activeCmsScreenScope,
            cmsConfig = effectiveCmsConfig,
            onSelectTarget = { target ->
                activeCmsEditTarget = target
            },
            onDismiss = { showCmsScreenInspector = false },
            syncState = cmsSyncState,
            onRetrySync = { viewModel.retryCmsSync() }
        )
    }

    activeCmsEditTarget?.let { target ->
        MokUniversalTextEditorDialog(
            target = target,
            currentConfig = effectiveCmsConfig,
            onSave = { updated ->
                viewModel.saveCmsConfig(updated)
                pendingCmsEdits = pendingCmsEdits - target.componentId
                activeCmsEditTarget = null
            },
            onDismiss = { activeCmsEditTarget = null },
            onSaveElementServer = { t, values, hidden, restoreAll, onDone ->
                viewModel.saveCmsElementServer(
                    target = t,
                    fieldValues = values,
                    isHidden = hidden,
                    restoreAll = restoreAll,
                    onDone = { res ->
                        if (res.isSuccess) {
                            pendingCmsEdits = pendingCmsEdits - t.componentId
                        }
                        onDone(res)
                    }
                )
            },
            onSaveElementServerWithRestore = { t, values, hidden, restoreAll, explicitRestoreKeys, onDone ->
                viewModel.saveCmsElementServer(
                    target = t,
                    fieldValues = values,
                    isHidden = hidden,
                    restoreAll = restoreAll,
                    explicitRestoreKeys = explicitRestoreKeys,
                    onDone = { res ->
                        if (res.isSuccess) {
                            pendingCmsEdits = pendingCmsEdits - t.componentId
                        }
                        onDone(res)
                    }
                )
            },
            onLoadAuditLogs = { elId, secId, onRes ->
                viewModel.fetchCmsAuditLogs(
                    elementId = elId,
                    sectionId = secId,
                    limit = 50,
                    onResult = onRes
                )
            },
            onRollbackText = { contentKey, onDone ->
                viewModel.rollbackCmsTextServer(
                    contentKey = contentKey,
                    onDone = { res ->
                        if (res.isSuccess) {
                            pendingCmsEdits = pendingCmsEdits - target.componentId
                        }
                        onDone(res)
                    }
                )
            }
        )
    }

    if (showCreateOrgDialog) {
        CreateOrganizationDialog(
            initialName = portalSession.displayName.takeIf { it != "مهمان MOK" }.orEmpty(),
            initialPhone = portalSession.phone,
            onDismiss = { showCreateOrgDialog = false },
                onSubmit = { userName, phone, orgName, orgCategory, targetAudience, description ->
                    viewModel.submitCreateOrganizationRequest(
                        userName = userName,
                        phone = phone,
                        orgName = orgName,
                        orgCategory = orgCategory,
                        targetAudience = targetAudience,
                        description = description
                    )
                }
            )
        }

    activeAudioRoom?.let { activeRoom ->
        LiveAudioRoomScreen(
            room = activeRoom,
            portalSession = portalSession,
            connectionState = audioConnectionState,
            speakerphoneOn = audioSpeakerphoneOn,
            serverWarning = audioServerWarning,
            onDismissWarning = { viewModel.clearAudioServerWarning() },
            onToggleHandRaise = { viewModel.toggleAudioHandRaise() },
            onToggleMic = { viewModel.toggleAudioMic() },
            onToggleSpeakerphone = { viewModel.toggleAudioSpeakerphone() },
            onModerateParticipant = { targetUid, action ->
                viewModel.moderateAudioParticipant(targetUserId = targetUid, action = action)
            },
            onLeaveRoom = { viewModel.leaveAudioRoom() }
        )
    }

    selectedUpdateNotification?.let { updateNotif ->
        AppUpdateDetailsDialog(
            notification = updateNotif,
            onDismiss = { selectedUpdateNotification = null },
            onOpenRoute = { rKey ->
                selectedUpdateNotification = null
                navigateToElevatorFloorKey(rKey)
            }
        )
    }

    val isInsideAdminRoute = currentRoute == BetmoRoutes.ADMIN
    LaunchedEffect(
        appUpdateEvaluation.status,
        appUpdateEvaluation.config.latestVersionCode,
        appUpdateEvaluation.config.latestVersionName
    ) {
        if (appUpdateEvaluation.isServerVerified && appUpdateEvaluation.status != com.example.data.model.AppUpdateRequirementStatus.UP_TO_DATE) {
            viewModel.reportAppUpdateTelemetry(
                eventType = "NOTIFIED",
                targetVersionCode = appUpdateEvaluation.config.latestVersionCode,
                targetVersionName = appUpdateEvaluation.config.latestVersionName
            )
        }
    }
    if (appUpdateEvaluation.shouldForceBlock && !isInsideAdminRoute) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {},
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false, decorFitsSystemWindows = false)
        ) {
            com.example.ui.components.MokSafeDialogInsetsFrame(scrimAlpha = 0f, backdropColor = androidx.compose.ui.graphics.Color(0xFF0A0D12)) {
            com.example.ui.components.MokUpdateScreenContent(
                video = appUpdateEvaluation.config.video,
                audio = appUpdateEvaluation.config.audio,
                copy = appUpdateEvaluation.config.copy,
                versionLabel = appUpdateEvaluation.config.latestVersionName.ifBlank {
                    appUpdateEvaluation.config.latestVersionCode.takeIf { it > 0 }?.toString().orEmpty()
                },
                downloadUrl = appUpdateEvaluation.config.downloadUrl,
                isMandatory = true,
                isPreviewMode = false,
                phase = com.example.ui.components.MokUpdateScreenPhase.IDLE,
                onStartDownload = {
                    viewModel.reportAppUpdateTelemetry(
                        eventType = "DOWNLOAD_STARTED",
                        targetVersionCode = appUpdateEvaluation.config.latestVersionCode,
                        targetVersionName = appUpdateEvaluation.config.latestVersionName
                    )
                },
                onRetry = { viewModel.checkAppUpdateFromServer(silent = false) },
                onOpenAdminSettings = if (viewModel.canManageAppUpdates(portalSession)) {
                    { navController.navigate(BetmoRoutes.ADMIN) { launchSingleTop = true } }
                } else null,
                manifest = latestReleaseManifest,
                downloadState = releaseDownloadProgress,
                onDownloadVerifiedRelease = {
                    viewModel.downloadAndVerifyReleaseUpdate(
                        context = context,
                        downloadUrl = appUpdateEvaluation.config.downloadUrl,
                        versionCode = appUpdateEvaluation.config.latestVersionCode,
                        versionName = appUpdateEvaluation.config.latestVersionName
                    )
                },
                onOpenDownloads = {
                    com.example.util.AppReleaseDownloader.openSystemDownloads(context)
                }
            )
            }
        }
    } else if (
        appUpdateEvaluation.shouldShowOptionalPrompt &&
        !appUpdateEvaluation.shouldForceBlock &&
        selectedUpdateNotification == null &&
        !isInsideAdminRoute
    ) {
        OptionalAppUpdateDialog(
            evaluation = appUpdateEvaluation,
            onDismissLater = { viewModel.dismissOptionalAppUpdate() }
        )
    }
}

private fun routeForMenuSlug(slug: String): String? = when (slug) {
    "home", "access" -> BetmoRoutes.ACCESS
    "community" -> BetmoRoutes.COMMUNITY
    "stores" -> BetmoRoutes.STORES
    "music-services" -> BetmoRoutes.MUSIC_SERVICES
    "houses" -> BetmoRoutes.SARAYE_NAVAZANDEGAN
    "clubs" -> BetmoRoutes.CLUBS
    "arc-music" -> BetmoRoutes.ARC_MUSIC
    "performances" -> BetmoRoutes.PERFORMANCES
    "programs" -> BetmoRoutes.PROGRAMS
    "barg-rizan" -> BetmoRoutes.BARG_RIZAN
    "campaigns" -> BetmoRoutes.CAMPAIGNS
    "active-ensembles", "active_ensembles" -> BetmoRoutes.ACTIVE_ENSEMBLES
    else -> null
}

private fun iconForMenuSlug(slug: String): ImageVector = when (slug) {
    "home", "access" -> Icons.Default.GridView
    "community" -> Icons.Default.Groups
    "stores" -> Icons.Default.Storefront
    "music-services" -> Icons.Default.MusicNote
    "houses" -> Icons.Default.MusicNote
    "clubs" -> Icons.Default.Groups
    "arc-music" -> Icons.Default.GraphicEq
    "performances" -> Icons.Default.Stadium
    "programs" -> Icons.Default.Event
    "barg-rizan" -> Icons.Default.VideoLibrary
    "campaigns" -> Icons.Default.Campaign
    else -> Icons.Default.LibraryMusic
}

private fun resolveActualRoute(route: String, args: Bundle?): String = when (route) {
    BetmoRoutes.ORG_DETAIL -> BetmoRoutes.orgDetail(Uri.decode(args?.getString("orgId").orEmpty()))
    BetmoRoutes.POSITION_DETAIL -> BetmoRoutes.positionDetail(Uri.decode(args?.getString("posKey").orEmpty()))
    BetmoRoutes.CHAT_HUB -> BetmoRoutes.chatHub(Uri.decode(args?.getString("roomId").orEmpty()))
    BetmoRoutes.INSTRUMENT -> BetmoRoutes.instrument(Uri.decode(args?.getString("catId").orEmpty()))
    BetmoRoutes.CUSTOM_CATEGORY -> BetmoRoutes.customCategory(Uri.decode(args?.getString("catId").orEmpty()))
    BetmoRoutes.ARTIST -> BetmoRoutes.artist(Uri.decode(args?.getString("artistId").orEmpty()))
    BetmoRoutes.COMMUNITY_GROUP -> BetmoRoutes.communityGroup(Uri.decode(args?.getString("groupId").orEmpty()))
    BetmoRoutes.STORE_DETAIL -> BetmoRoutes.store(Uri.decode(args?.getString("storeId").orEmpty()))
    BetmoRoutes.ARC_SUB -> BetmoRoutes.arcSub(Uri.decode(args?.getString("subId").orEmpty()))
    BetmoRoutes.ARC_CORE -> BetmoRoutes.arcCore(Uri.decode(args?.getString("sectionId").orEmpty()))
    BetmoRoutes.BTMO_SUBPAGE -> BetmoRoutes.btmoSubPage(Uri.decode(args?.getString("subPageKey").orEmpty()))
    BetmoRoutes.VENUE_DETAIL -> BetmoRoutes.venue(Uri.decode(args?.getString("venueId").orEmpty()))
    BetmoRoutes.VIDEO_PLAYER -> BetmoRoutes.video(Uri.decode(args?.getString("mediaId").orEmpty()))
    BetmoRoutes.CAMPAIGN_DETAIL -> BetmoRoutes.campaign(Uri.decode(args?.getString("campaignId").orEmpty()))
    BetmoRoutes.PRODUCT_DETAIL -> BetmoRoutes.product(Uri.decode(args?.getString("productId").orEmpty()))
    BetmoRoutes.HOUSE_DETAIL -> BetmoRoutes.house(Uri.decode(args?.getString("houseId").orEmpty()))
    BetmoRoutes.EVENT_DETAIL -> BetmoRoutes.event(Uri.decode(args?.getString("eventId").orEmpty()))
    BetmoRoutes.EVENT_HUB -> BetmoRoutes.eventHub(Uri.decode(args?.getString("eventKey").orEmpty()))
    BetmoRoutes.WORKSHOP_DETAIL -> BetmoRoutes.workshop(Uri.decode(args?.getString("workshopId").orEmpty()))
    BetmoRoutes.SOCIAL_SPACE -> BetmoRoutes.socialSpace(
        sectionType = Uri.decode(args?.getString("sectionType").orEmpty()),
        sectionId = Uri.decode(args?.getString("sectionId").orEmpty()),
        tab = Uri.decode(args?.getString("tab").orEmpty())
    )
    BetmoRoutes.BAND_DETAIL -> BetmoRoutes.bandDetail(Uri.decode(args?.getString("pathId").orEmpty()))
    BetmoRoutes.PERFORMANCES_PATTERN -> BetmoRoutes.performances(
        tab = args?.getString("tab").orEmpty().ifBlank { "HALL" },
        openMembership = args?.getBoolean("openMembership") ?: false,
        clubTarget = args?.getString("clubTarget").orEmpty()
    )
    BetmoRoutes.PROGRAMS_PATTERN -> BetmoRoutes.programs(args?.getInt("tab") ?: 0)
    else -> route
}

private fun resolveScreenTitle(
    route: String,
    args: Bundle?,
    categories: List<CategoryNode>,
    organizations: List<OrganizationItem>,
    positions: List<PositionConfig>,
    artists: List<Artist>,
    stores: List<Store>,
    venues: List<Venue>,
    mediaItems: List<MediaItem>,
    campaigns: List<Campaign>,
    products: List<ProductItem>,
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    houses: List<InstrumentHouse>,
    clubs: List<GenreClub> = emptyList()
): String {
    return when (route) {
        BetmoRoutes.LANDING -> "ورودی جامعه موسیقی"
        BetmoRoutes.COMMUNITY_ONBOARDING -> "مسیر تشکل‌ها"
        BetmoRoutes.ORG_TRACKS -> "انتخاب تشکل مناسب"
        BetmoRoutes.SECTOR_STUDENT -> "تشکل دانش‌آموزی"
        BetmoRoutes.SECTOR_UNIVERSITY -> "تشکل‌های دانشجویی"
        BetmoRoutes.AZAD_KANOON -> "کانون هنری دانشگاه آزاد"
        BetmoRoutes.SECTOR_CIVIC -> "تشکل شهروندی"
        BetmoRoutes.SECTOR_MUSICIANS -> "تشکل نوازندگان و موزیسین‌های خارج از مجموعه"
        BetmoRoutes.SECTOR_INDEPENDENT -> "تشکل نوازندگان و موزیسین‌های خارج از مجموعه"
        BetmoRoutes.ACCESS -> "صفحه دسترسی‌ها"
        BetmoRoutes.COMMUNITY -> "تشکل‌های موسیقی کرمانشاه"
        BetmoRoutes.STORES -> "نمایشگاه موسیقی"
        BetmoRoutes.MUSIC_SERVICES -> "نمایشگاه موسیقی"
        BetmoRoutes.ARC_MUSIC -> "آرک موزیک"
        BetmoRoutes.PERFORMANCES, BetmoRoutes.PERFORMANCES_PATTERN -> "اجراها و فضاها"
        BetmoRoutes.PROGRAMS -> "برنامه‌ها و کارگاه‌ها"
        BetmoRoutes.BARG_RIZAN -> "برگ\u200Cریزان"
        BetmoRoutes.NEWS -> "اخبار MOK"
        BetmoRoutes.SUGGESTIONS -> "انتقادات، پیشنهادات و پشتیبانی"
        BetmoRoutes.NOTABLE_MEMBERS -> "اعضای شاخص MOK"
        BetmoRoutes.BAND, BetmoRoutes.OUN_BA_MAN -> "گروه‌نوازی"
        BetmoRoutes.ACTIVE_ENSEMBLES -> "گروه‌نوازی‌های فعال"
        BetmoRoutes.PROFILE -> "پروفایل کاربری"
        BetmoRoutes.ABOUT_US -> "درباره ما"
        BetmoRoutes.PAYKARHA -> "پای‌کارها"
        BetmoRoutes.CLINIC_MUSIC -> "CLINIC MUSIC"
        BetmoRoutes.STUDENT_ONBOARDING -> "ثبت‌نام هوشمند دانش‌آموزی"
        BetmoRoutes.SMART_MEMBERSHIP, BetmoRoutes.SMART_MEMBERSHIP_PATTERN -> "پروفایل هوشمند عضویت در تشکل‌های MOK"
        BetmoRoutes.CHAIRS -> "کرسی‌های آزاداندیشی"
        BetmoRoutes.BAND_DETAIL -> {
            val pathId = Uri.decode(args?.getString("pathId").orEmpty())
            com.example.data.model.BandCatalog.findByPathId(pathId)?.rtlBreadcrumb ?: "جزئیات مسیر گروه‌نوازی"
        }
        BetmoRoutes.CAMPAIGNS -> "پویش‌ها"
        BetmoRoutes.TALENT_PLAN -> "ارک موسیقی"
        BetmoRoutes.SUPPORT_TICKETS -> "تیکت‌ها و پیگیری پشتیبانی"
        BetmoRoutes.NOTIFICATIONS -> "اعلان‌ها و اطلاعیه‌ها"
        BetmoRoutes.POSITIONS -> "۴ دسته‌بندی و Angels"
        BetmoRoutes.ABOUT_BTMO -> "آموزش موسیقی BTMO"
        BetmoRoutes.ANGELS_SKILL_CENTER -> "مرکز مهارت‌آموزی Angels"
        BetmoRoutes.SARAYE_NAVAZANDEGAN -> "سرای نوازندگان"
        BetmoRoutes.CLUBS -> "کلوب‌ها و باشگاه‌های موسیقی"
        BetmoRoutes.CHAT_HUB -> "فضای گفتگو و تولید اثر"
        BetmoRoutes.AMBASSADOR_PORTAL -> "پورتال سفیران"
        BetmoRoutes.ATLAS_PORTAL -> "پورتال اطلس هنرمندان"
        BetmoRoutes.COLORFUL_PORTALS -> "پورتال Golden Angels"
        BetmoRoutes.GOLDEN_ANGELS_PORTAL -> "پورتال Golden Angels"
        BetmoRoutes.SEARCH -> "جستجوی سراسری"
        BetmoRoutes.CONTACT -> "ارتباط با ما"
        BetmoRoutes.ADMIN -> "پنل مدیریت"
        BetmoRoutes.ORG_DETAIL -> {
            val id = Uri.decode(args?.getString("orgId").orEmpty())
            organizations.firstOrNull { it.id == id }?.name
                ?: SeedData.defaultOrganizations.firstOrNull { it.id == id }?.name
                ?: "تشکل موسیقی"
        }
        BetmoRoutes.POSITION_DETAIL -> {
            val key = Uri.decode(args?.getString("posKey").orEmpty())
            positions.firstOrNull { it.positionKey.equals(key, true) }?.title
                ?: SeedData.defaultPositions.firstOrNull { it.positionKey.equals(key, true) }?.title
                ?: "دسته‌بندی"
        }
        BetmoRoutes.INSTRUMENT, BetmoRoutes.CUSTOM_CATEGORY -> {
            val id = Uri.decode(args?.getString("catId").orEmpty())
            categories.firstOrNull { it.id == id }?.title
                ?: SeedData.homeInstrumentCategories.firstOrNull { it.id == id }?.title
                ?: "دسته‌بندی موسیقی"
        }
        BetmoRoutes.ARTIST -> {
            val id = Uri.decode(args?.getString("artistId").orEmpty())
            artists.firstOrNull { it.id == id }?.name ?: "پروفایل هنرمند"
        }
        BetmoRoutes.COMMUNITY_GROUP -> {
            val id = Uri.decode(args?.getString("groupId").orEmpty())
            categories.firstOrNull { it.id == id }?.title
                ?: SeedData.communityGroups.firstOrNull { it.id == id }?.title
                ?: "تشکل‌های موسیقی"
        }
        BetmoRoutes.STORE_DETAIL -> {
            val id = Uri.decode(args?.getString("storeId").orEmpty())
            stores.firstOrNull { it.id == id }?.name ?: "جزئیات نمایشگاه"
        }
        BetmoRoutes.ARC_SUB -> {
            val id = Uri.decode(args?.getString("subId").orEmpty())
            categories.firstOrNull { it.id == id }?.title
                ?: SeedData.arcMusicSubsections.firstOrNull { it.id == id }?.title
                ?: "ARC MUSIC"
        }
        BetmoRoutes.ARC_CORE -> {
            val id = Uri.decode(args?.getString("sectionId").orEmpty())
            SeedData.arcCoreSections.firstOrNull { it.first == id }?.second ?: "بخش تخصصی ARC MUSIC"
        }
        BetmoRoutes.BTMO_SUBPAGE -> {
            val key = Uri.decode(args?.getString("subPageKey").orEmpty())
            SeedData.btmoWorldSubPages.firstOrNull { it.first == key }?.second ?: "بخش اختصاصی MOK"
        }
        BetmoRoutes.VENUE_DETAIL -> {
            val id = Uri.decode(args?.getString("venueId").orEmpty())
            venues.firstOrNull { it.id == id }?.name ?: "جزئیات مکان اجرا"
        }
        BetmoRoutes.VIDEO_PLAYER -> {
            val id = Uri.decode(args?.getString("mediaId").orEmpty())
            mediaItems.firstOrNull { it.id == id }?.title ?: "پخش ویدئو"
        }
        BetmoRoutes.CAMPAIGN_DETAIL -> {
            val id = Uri.decode(args?.getString("campaignId").orEmpty())
            campaigns.firstOrNull { it.id == id }?.title ?: "جزئیات پویش"
        }
        BetmoRoutes.PRODUCT_DETAIL -> {
            val id = Uri.decode(args?.getString("productId").orEmpty())
            products.firstOrNull { it.id == id }?.title ?: "جزئیات محصول و خدمت"
        }
        BetmoRoutes.HOUSE_DETAIL -> {
            val id = Uri.decode(args?.getString("houseId").orEmpty())
            houses.firstOrNull { it.id == id }?.name ?: "جزئیات خانه ساز"
        }
        BetmoRoutes.EVENT_DETAIL -> {
            val id = Uri.decode(args?.getString("eventId").orEmpty())
            events.firstOrNull { it.id == id }?.title ?: "جزئیات رویداد"
        }
        BetmoRoutes.EVENT_HUB -> {
            val eventKey = Uri.decode(args?.getString("eventKey").orEmpty())
            MokEventKey.fromKey(eventKey)?.titleFa ?: "رویدادهای MOK"
        }
        BetmoRoutes.WORKSHOP_DETAIL -> {
            val id = Uri.decode(args?.getString("workshopId").orEmpty())
            workshops.firstOrNull { it.id == id }?.title ?: "جزئیات کارگاه آموزشی"
        }
        BetmoRoutes.SOCIAL_SPACE -> {
            val type = SocialSpaceIdUtils.normalizeSectionType(Uri.decode(args?.getString("sectionType").orEmpty()))
            val id = Uri.decode(args?.getString("sectionId").orEmpty())
            val aliases = SocialSpaceIdUtils.aliases(type, id)
            when (type) {
                "CLUB" -> clubs.firstOrNull { it.id in aliases }?.name ?: venues.firstOrNull { it.id in aliases }?.name ?: "باشگاه و کلوب"
                "HOUSE" -> houses.firstOrNull { it.id in aliases }?.name ?: "خانه ساز"
                "ORGANIZATION" -> organizations.firstOrNull { it.id in aliases }?.name ?: "تشکل موسیقی"
                "HALL" -> venues.firstOrNull { it.id in aliases }?.name ?: "تالار و فضای اجرا"
                "COMMUNITY" -> categories.firstOrNull { it.id in aliases }?.title ?: "گروه اجتماعی"
                else -> "مجموعه اجتماعی"
            }
        }
        else -> "MOK"
    }
}

private fun routeToElevatorKey(route: String): String = when (route) {
    BetmoRoutes.ACCESS -> "ACCESS"
    BetmoRoutes.LANDING -> "LANDING"
    BetmoRoutes.PERFORMANCES, BetmoRoutes.PERFORMANCES_PATTERN, BetmoRoutes.VENUE_DETAIL -> "PERFORMANCES"
    BetmoRoutes.SARAYE_NAVAZANDEGAN, BetmoRoutes.HOUSE_DETAIL -> "SARAYE_NAVAZANDEGAN"
    BetmoRoutes.CLUBS, BetmoRoutes.SOCIAL_SPACE -> "CLUBS"
    BetmoRoutes.COMMUNITY,
    BetmoRoutes.COMMUNITY_GROUP,
    BetmoRoutes.ORG_DETAIL,
    BetmoRoutes.ORG_TRACKS,
    BetmoRoutes.SECTOR_STUDENT,
    BetmoRoutes.SECTOR_UNIVERSITY,
    BetmoRoutes.AZAD_KANOON,
    BetmoRoutes.SECTOR_CIVIC,
    BetmoRoutes.SECTOR_MUSICIANS,
    BetmoRoutes.SECTOR_INDEPENDENT,
    BetmoRoutes.SMART_MEMBERSHIP,
    BetmoRoutes.SMART_MEMBERSHIP_PATTERN -> "COMMUNITY"
    BetmoRoutes.POSITIONS, BetmoRoutes.POSITION_DETAIL, BetmoRoutes.ABOUT_BTMO, BetmoRoutes.BTMO_SUBPAGE -> "POSITIONS"
    BetmoRoutes.ANGELS_SKILL_CENTER -> "ANGELS_SKILL_CENTER"
    BetmoRoutes.BARG_RIZAN, BetmoRoutes.VIDEO_PLAYER -> "BARG_RIZAN"
    BetmoRoutes.PROGRAMS, BetmoRoutes.EVENT_HUB, BetmoRoutes.EVENT_DETAIL, BetmoRoutes.WORKSHOP_DETAIL, BetmoRoutes.TALENT_PLAN -> "PROGRAMS"
    BetmoRoutes.NEWS -> "NEWS"
    BetmoRoutes.SUGGESTIONS -> "SUGGESTIONS"
    BetmoRoutes.NOTABLE_MEMBERS -> "NOTABLE_MEMBERS"
    BetmoRoutes.BAND, BetmoRoutes.BAND_DETAIL, BetmoRoutes.OUN_BA_MAN -> "BAND"
    BetmoRoutes.ACTIVE_ENSEMBLES -> "ACTIVE_ENSEMBLES"
    BetmoRoutes.CAMPAIGNS, BetmoRoutes.CAMPAIGN_DETAIL -> "CAMPAIGNS"
    BetmoRoutes.STORES, BetmoRoutes.STORE_DETAIL, BetmoRoutes.PRODUCT_DETAIL, BetmoRoutes.MUSIC_SERVICES -> "STORES"
    BetmoRoutes.ARC_MUSIC, BetmoRoutes.ARC_SUB, BetmoRoutes.ARC_CORE -> "ARC_MUSIC"
    BetmoRoutes.CHAT_HUB -> "CHAT_HUB"
    BetmoRoutes.AMBASSADOR_PORTAL -> "AMBASSADOR_PORTAL"
    BetmoRoutes.ATLAS_PORTAL -> "ATLAS_PORTAL"
    BetmoRoutes.COLORFUL_PORTALS -> "COLORFUL_PORTALS"
    BetmoRoutes.GOLDEN_ANGELS_PORTAL -> "GOLDEN_ANGELS_PORTAL"
    BetmoRoutes.SUPPORT_TICKETS -> "SUPPORT_TICKETS"
    BetmoRoutes.NOTIFICATIONS -> "NOTIFICATIONS"
    BetmoRoutes.CONTACT -> "CONTACT"
    BetmoRoutes.PROFILE, BetmoRoutes.ABOUT_US -> "PROFILE"
    BetmoRoutes.PAYKARHA -> "PAYKARHA"
    BetmoRoutes.CLINIC_MUSIC -> "CLINIC_MUSIC"
    BetmoRoutes.STUDENT_ONBOARDING -> "STUDENT_ONBOARDING"
    BetmoRoutes.CHAIRS -> "CHAIRS"
    else -> ""
}
