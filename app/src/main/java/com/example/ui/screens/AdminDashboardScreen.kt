package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AppNotification
import com.example.data.model.Artist
import com.example.data.model.BackendAdminAccount
import com.example.data.model.Campaign
import com.example.data.model.CategoryNode
import com.example.data.model.ClubPublicProgram
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.ElevatorFloor
import com.example.data.model.EventCountdownTimer
import com.example.data.model.ExternalLink
import com.example.data.model.FreeThinkingChair
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.NewsCategory
import com.example.data.model.NewsPost
import com.example.data.model.NotableMember
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OrganizationMembershipStatus
import com.example.data.model.PortalAuthSession
import com.example.data.model.PositionConfig
import com.example.data.model.ProductItem
import com.example.data.model.CrmFacetOption
import com.example.data.model.CrmFacets
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.data.model.distinctByNormalizedId
import com.example.data.model.SocialLinkItem
import com.example.data.model.Store
import com.example.data.model.SuggestionStatus
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.data.model.AdminCenterCategoryKey
import com.example.data.model.AdminCenterNavDestination
import com.example.data.model.SupportTicket
import com.example.data.model.Workshop
import com.example.ui.components.ADMIN_NOTIFICATION_DELETE_CONFIRM_MESSAGE
import com.example.ui.components.AdminItemDeleteConfirmDialog
import com.example.ui.components.AdminNotificationDetailDialog
import com.example.ui.components.AdminOrgMembershipDetailDialog
import com.example.ui.components.AdminRequestDetailDialog
import com.example.ui.components.AdminTicketQuickDetailDialog
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.CompactAdminRequestRow
import com.example.ui.components.CompactRequestsListHeader
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MokAdminAccordionSection
import com.example.ui.components.MokAdminKpiTile
import com.example.ui.components.MokDropdownOption
import com.example.ui.components.MokStandardDropdown
import com.example.ui.components.sectionMembershipManagementSection
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokAdminTheme
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.BetmoViewModel
import com.example.util.CampaignPdfExporter
import com.example.util.JalaliCalendar
import com.example.util.MembershipCsvExporter
import com.example.util.UrlUtils

@Composable
fun AdminDashboardScreen(
    portalSession: PortalAuthSession,
    adminSession: AdminSecuritySession,
    backendAdmins: List<BackendAdminAccount>,
    categories: List<CategoryNode>,
    pages: List<CmsPage>,
    mediaItems: List<MediaItem>,
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    artists: List<Artist>,
    venues: List<Venue>,
    stores: List<Store>,
    campaigns: List<Campaign>,
    externalLinks: List<ExternalLink>,
    requests: List<UserRequest>,
    contactSettings: ContactSettings,
    onSignOutAdmin: () -> Unit,
    viewModel: BetmoViewModel,
    onOpenChatRoom: ((String) -> Unit)? = null
) {
    if (!portalSession.isAdminSession) {
        MokAdminTheme {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MokAdminPalette.Canvas)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokAdminPalette.Surface,
                    border = BorderStroke(1.dp, MokAdminPalette.BorderStrong)
                ) {
                    Text(
                        text = "شما مجوز دسترسی به این بخش را ندارید.\nدسترسی به پنل مدیریت فقط برای مالک و مدیران مجاز است.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MokAdminPalette.Navy900,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }
        return
    }

    if (portalSession.mustChangePassword || adminSession.mustChangePassword) {
        ForceChangePasswordScreen(
            username = portalSession.username,
            isLoading = adminSession.isLoading,
            errorMessage = adminSession.errorMessage,
            onSubmitNewPassword = { newPass, confirmPass ->
                viewModel.changeAdminPassword(newPass, confirmPass)
            }
        )
        return
    }

    val organizations by viewModel.organizations.collectAsStateWithLifecycle()
    val floors by viewModel.floors.collectAsStateWithLifecycle()
    val positionsConfig by viewModel.positionsConfig.collectAsStateWithLifecycle()
    val socialLinks by viewModel.socialLinks.collectAsStateWithLifecycle()
    val houses by viewModel.houses.collectAsStateWithLifecycle()
    val clubs by viewModel.clubs.collectAsStateWithLifecycle()
    val chatReports by viewModel.chatReports.collectAsStateWithLifecycle()
    val groupProductions by viewModel.groupProductions.collectAsStateWithLifecycle()
    val managedUsers by viewModel.managedUsers.collectAsStateWithLifecycle()
    val orgMemberships by viewModel.orgMemberships.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val ounBaManConfig by viewModel.ounBaManConfig.collectAsStateWithLifecycle()
    val registrationFormConfig by viewModel.registrationFormConfig.collectAsStateWithLifecycle()
    val supportTickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val ticketMessages by viewModel.ticketMessages.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val newsPosts by viewModel.newsPosts.collectAsStateWithLifecycle()
    val internalBanners by viewModel.internalBanners.collectAsStateWithLifecycle()
    val bargRizanEntries by viewModel.bargRizanEntries.collectAsStateWithLifecycle()
    val notableMembers by viewModel.notableMembers.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val eventTimers by viewModel.eventTimers.collectAsStateWithLifecycle()
    val eventCategories by viewModel.eventCategories.collectAsStateWithLifecycle()
    val homeEventsDisplayConfig by viewModel.homeEventsDisplayConfig.collectAsStateWithLifecycle()
    val freeThinkingChairs by viewModel.freeThinkingChairs.collectAsStateWithLifecycle()
    val chairRegistrations by viewModel.chairRegistrations.collectAsStateWithLifecycle()
    val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
    val adminStats by viewModel.adminStats.collectAsStateWithLifecycle()
    val clubPublicPrograms by viewModel.clubPublicPrograms.collectAsStateWithLifecycle()
    val clinicProblems by viewModel.clinicProblems.collectAsStateWithLifecycle()
    val houseSubscriptionConfigs by viewModel.houseSubscriptionConfigs.collectAsStateWithLifecycle()
    val clubSubscriptionConfigs by viewModel.clubSubscriptionConfigs.collectAsStateWithLifecycle()
    val spaceMemberships by viewModel.spaceMemberships.collectAsStateWithLifecycle()
    val clubExecutiveRequests by viewModel.clubExecutiveRequests.collectAsStateWithLifecycle()
    val managedHallBanners by viewModel.managedHallBanners.collectAsStateWithLifecycle()
    val btmoShowcaseConfig by viewModel.btmoShowcaseConfig.collectAsStateWithLifecycle()
    val bargRizanVideos by viewModel.bargRizanVideos.collectAsStateWithLifecycle()
    val eventBannerConfigs by viewModel.eventBannerConfigs.collectAsStateWithLifecycle()
    val eventCalendarEntries by viewModel.eventCalendarEntries.collectAsStateWithLifecycle()
    val debateTopicConfig by viewModel.debateTopicConfig.collectAsStateWithLifecycle()
    val debateParticipants by viewModel.debateParticipants.collectAsStateWithLifecycle()
    val ounBaManViewpoints by viewModel.ounBaManViewpoints.collectAsStateWithLifecycle()
    val ounBaManNeeds by viewModel.ounBaManNeeds.collectAsStateWithLifecycle()
    val eventRegistrations by viewModel.eventRegistrations.collectAsStateWithLifecycle()
    val cardThemeConfig by viewModel.cardThemeConfig.collectAsStateWithLifecycle()
    val cmsConfig by viewModel.cmsConfig.collectAsStateWithLifecycle()
    val appUpdateConfig by viewModel.appUpdateConfig.collectAsStateWithLifecycle()
    val appUpdateEvaluation by viewModel.appUpdateEvaluation.collectAsStateWithLifecycle()
    val appUpdateChecking by viewModel.appUpdateChecking.collectAsStateWithLifecycle()
    val appUpdateCenterState by viewModel.appUpdateCenterState.collectAsStateWithLifecycle()
    val appUpdateCenterBusy by viewModel.appUpdateCenterBusy.collectAsStateWithLifecycle()
    val releaseRepositoryState by viewModel.releaseRepositoryState.collectAsStateWithLifecycle()
    val releaseUploadProgress by viewModel.releaseUploadProgress.collectAsStateWithLifecycle()
    val btmoAdminWorkspace by viewModel.btmoAdminWorkspace.collectAsStateWithLifecycle()
    val btmoLoading by viewModel.btmoLoading.collectAsStateWithLifecycle()
    val btmoSubmitting by viewModel.btmoSubmitting.collectAsStateWithLifecycle()
    val chatRooms by viewModel.chatRooms.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatModerationState by viewModel.chatModerationState.collectAsStateWithLifecycle()
    val onlinePresenceUsers by viewModel.onlinePresenceUsers.collectAsStateWithLifecycle()
    val teamForumAuthorizedUserIds by viewModel.teamForumAuthorizedUserIds.collectAsStateWithLifecycle()
    val teamForumAccessStatus by viewModel.teamForumAccessStatus.collectAsStateWithLifecycle()
    val teamForumCanManage by viewModel.teamForumCanManage.collectAsStateWithLifecycle()
    val teamForumMembers by viewModel.teamForumMembers.collectAsStateWithLifecycle()
    val teamForumLookupResults by viewModel.teamForumLookupResults.collectAsStateWithLifecycle()
    val teamForumLookupLoading by viewModel.teamForumLookupLoading.collectAsStateWithLifecycle()
    val teamForumLookupError by viewModel.teamForumLookupError.collectAsStateWithLifecycle()
    val ticketVoiceUploading by viewModel.ticketVoiceUploading.collectAsStateWithLifecycle()
    val identityChangeRequests by viewModel.identityChangeRequests.collectAsStateWithLifecycle()
    val recoveryAuditLogs by viewModel.recoveryAuditLogs.collectAsStateWithLifecycle()
    val sectionMemberships by viewModel.sectionMemberships.collectAsStateWithLifecycle()
    val sectionMembershipCounts by viewModel.sectionMembershipCounts.collectAsStateWithLifecycle()
    val sectionMembershipAuditLogs by viewModel.sectionMembershipAuditLogs.collectAsStateWithLifecycle()
    val unifiedStructures by viewModel.unifiedStructures.collectAsStateWithLifecycle()
    val hierarchicalFilterTree by viewModel.hierarchicalFilterTree.collectAsStateWithLifecycle()
    val unifiedMembershipRows by viewModel.unifiedMembershipRows.collectAsStateWithLifecycle()
    val unifiedMembershipsQuery by viewModel.unifiedMembershipsQuery.collectAsStateWithLifecycle()
    val selectedMembershipDossier by viewModel.selectedMembershipDossier.collectAsStateWithLifecycle()
    val dossierLoading by viewModel.dossierLoading.collectAsStateWithLifecycle()
    val pieceProposals by viewModel.pieceProposals.collectAsStateWithLifecycle()
    val archiveComments by viewModel.archiveComments.collectAsStateWithLifecycle()
    val isAdminMutationInProgress by viewModel.adminMutationInProgress.collectAsStateWithLifecycle()
    val deletingTicketIds by viewModel.deletingTicketIds.collectAsStateWithLifecycle()
    val deletingNotificationIds by viewModel.deletingNotificationIds.collectAsStateWithLifecycle()
    val selectedAdminDetails by viewModel.selectedAdminDetails.collectAsStateWithLifecycle()
    val adminDetailsLoading by viewModel.adminDetailsLoading.collectAsStateWithLifecycle()
    val notificationAudiencePreview by viewModel.notificationAudiencePreview.collectAsStateWithLifecycle()
    val notificationDeliveryLogs by viewModel.notificationDeliveryLogs.collectAsStateWithLifecycle()
    val cardColorThemeState = rememberCardColorThemeEditorState(cardThemeConfig)
    val cmsStudioState = rememberAdminCmsStudioState()
    val appStructureUiState = rememberAdminAppStructureUiState()
    val adminAppStructure by viewModel.adminAppStructure.collectAsStateWithLifecycle()
    val adminAppStructureBusy by viewModel.adminAppStructureBusy.collectAsStateWithLifecycle()
    val spaceSubsState = rememberAdminSpaceSubscriptionsState()
    val chatOversightState = rememberAdminChatOversightUiState()

    val context = LocalContext.current
    val isOwner = portalSession.role == UserRole.OWNER
    val isOwnerOrAdmin = isOwner || portalSession.role == UserRole.ADMIN
    val canManageTeamForum = teamForumCanManage || portalSession.canManageTeamForum
    val scopedOrgId = if (portalSession.role.isOrgManager) portalSession.managedOrganizationId else ""
    val scopedOrganizations = if (scopedOrgId.isNotBlank()) organizations.filter { it.id == scopedOrgId } else organizations
    val scopedOrgMemberships = if (scopedOrgId.isNotBlank()) orgMemberships.filter { it.organizationId == scopedOrgId } else orgMemberships
    val scopedGroupProductions = if (scopedOrgId.isNotBlank()) groupProductions.filter { it.organizationId == scopedOrgId } else groupProductions
    val scopedRequests = if (scopedOrgId.isNotBlank()) requests.filter { it.organizationId == scopedOrgId || it.organizationId.isBlank() } else requests
    val scopedChairs = if (scopedOrgId.isNotBlank()) freeThinkingChairs.filter { it.organizationId == scopedOrgId || it.organizationId.isBlank() } else freeThinkingChairs
    val scopedChairIds = scopedChairs.map { it.id }.toSet()
    val scopedChairRegistrations = if (scopedOrgId.isNotBlank()) {
        chairRegistrations.filter { it.chairId.isBlank() || it.chairId in scopedChairIds }
    } else {
        chairRegistrations
    }

    fun hasPerm(perm: String): Boolean = portalSession.hasPermission(perm)

    val visibleTiles = buildList {
        add(
            AdminGridTileSpec(
                key = "UNIFIED_ADMIN_CENTER",
                title = "مرکز مدیریت ساختارها و اعضای MOK",
                icon = Icons.Default.AccountTree,
                accentColor = DeepGold,
                badgeCount = sectionMembershipCounts.pending + sectionMembershipCounts.expiringSoon
            )
        )
        if (isOwnerOrAdmin || hasPerm("USERS")) {
            add(
                AdminGridTileSpec(
                    key = "MEMBERS_CRM",
                    title = "مدیریت شماره‌ها و عضویت‌ها",
                    icon = Icons.Default.People,
                    accentColor = ClassicalNavy
                )
            )
        }
        if (isOwnerOrAdmin) {
            add(AdminGridTileSpec("ADMIN_OVERVIEW", "نمای کلی", Icons.Default.BarChart, ClassicalNavy))
        }
        if (viewModel.canAccessBtmoAdmin()) {
            val pendingBtmoCount = btmoAdminWorkspace.requests.count {
                it.status == com.example.data.model.BtmoRequestStatus.NEW ||
                    it.status == com.example.data.model.BtmoRequestStatus.IN_REVIEW
            }
            add(
                AdminGridTileSpec(
                    key = "BTMO_MANAGEMENT",
                    title = "مدیریت BTMO",
                    icon = Icons.Default.Hub,
                    accentColor = DeepGold,
                    badgeCount = pendingBtmoCount
                )
            )
        }
        if (hasPerm("PAGES")) {
            add(AdminGridTileSpec("SPACE_SUBSCRIPTIONS", "مدیریت خانه‌ها، کلوب‌ها و تالارها", Icons.Default.Apartment, TraditionalJade))
            add(AdminGridTileSpec("BTMO_STRUCTURE", "تشکل‌ها، طبقات و لینک‌ها", Icons.Default.AccountTree, ClassicalNavy))
            add(AdminGridTileSpec("EXPANSION_CMS", "اون با من و بنرها", Icons.Default.Campaign, StageBurgundy))
            add(AdminGridTileSpec("PAGES", "صفحات", Icons.Default.Article, DeepGold))
            add(AdminGridTileSpec("MENUS", "منوها", Icons.Default.Menu, ContemporaryTeal))
        }
        if (hasPerm("ARTISTS")) {
            add(AdminGridTileSpec("HOUSES_USERS", "سراها، کلوب‌ها و اعضا", Icons.Default.Groups, TraditionalJade))
            add(AdminGridTileSpec("ARTISTS", "هنرمندان", Icons.Default.People, FestivalAmber))
        }
        if (hasPerm("PAGES") || hasPerm("ARTISTS")) {
            add(AdminGridTileSpec("HONOR_ROLL", "اعضای شاخص", Icons.Default.Stars, DeepGold))
        }
        if (hasPerm("TIMERS")) {
            add(AdminGridTileSpec("TIMERS", "تایمر رویدادها", Icons.Default.Timer, ContemporaryTeal))
        }
        if (hasPerm("CHAIRS")) {
            add(AdminGridTileSpec("CHAIRS", "کرسی‌های آزاداندیشی", Icons.Default.RecordVoiceOver, ClassicalNavy))
        }
        if (hasPerm("MEDIA")) {
            add(AdminGridTileSpec("MEDIA", "برگ‌ریزان و رسانه", Icons.Default.VideoLibrary, StageBurgundy))
        }
        if (hasPerm("MEDIA") || hasPerm("PAGES")) {
            add(AdminGridTileSpec("NEWS", "اخبار و اطلاعیه‌ها", Icons.Default.Newspaper, TraditionalJade))
        }
        if (hasPerm("VENUES") || hasPerm("MEDIA")) {
            add(AdminGridTileSpec("PRODUCTS", "محصولات و برگ‌ریزان", Icons.Default.ShoppingBag, FestivalAmber))
        }
        if (hasPerm("EVENTS") || hasPerm("EVENTS_VIEW") || hasPerm("EVENTS_CREATE") || hasPerm("EVENTS_EDIT") || hasPerm("EVENTS_PUBLISH") || hasPerm("EVENTS_POSTERS") || hasPerm("EVENTS_DELETE")) {
            val pendingSixEventsCount = eventRegistrations.count { it.statusKey == "PENDING" }
            add(AdminGridTileSpec("EVENTS", "رویدادها و شمارش معکوس", Icons.Default.Event, StageBurgundy, pendingSixEventsCount))
        }
        if (hasPerm("VENUES")) {
            add(AdminGridTileSpec("VENUES", "مکان‌ها و نمایشگاه موسیقی", Icons.Default.Storefront, DeepGold))
        }
        if (hasPerm("CAMPAIGNS")) {
            add(AdminGridTileSpec("CAMPAIGNS", "پویش‌ها و لینک‌ها", Icons.Default.Campaign, ContemporaryTeal))
        }
        if (hasPerm("REQUESTS")) {
            val pendingSugCount = suggestions.count { it.status == SuggestionStatus.PENDING.key }
            val newReqCount = scopedRequests.count { it.status == "NEW" }
            add(AdminGridTileSpec("SUGGESTIONS", "پیشنهادات", Icons.Default.Lightbulb, FestivalAmber, pendingSugCount))
            add(AdminGridTileSpec("MODERATION", "گزارش‌ها و تولید گروهی", Icons.Default.ReportProblem, StageBurgundy))
            add(AdminGridTileSpec("REQUESTS", "درخواست‌ها ($newReqCount)", Icons.AutoMirrored.Filled.ListAlt, TraditionalJade, newReqCount))
        }
        if (hasPerm("REQUESTS") || hasPerm("PAGES")) {
            val openTickets = if (hasPerm("REQUESTS")) {
                supportTickets.count { it.status != "CLOSED" && it.status != "RESOLVED" }
            } else {
                0
            }
            val tileTitle = when {
                hasPerm("REQUESTS") && hasPerm("PAGES") -> "تیکت‌ها و اعلان‌ها"
                hasPerm("PAGES") -> "اعلان‌ها و به‌روزرسانی"
                else -> "تیکت‌های پشتیبانی"
            }
            add(AdminGridTileSpec("SUPPORT_NOTIFS", tileTitle, Icons.Default.SupportAgent, ClassicalNavy, openTickets))
        }
        if (isOwnerOrAdmin || hasPerm("REQUESTS") || hasPerm("TEAM_FORUM")) {
            val openReportsCount = chatReports.count { it.status.equals("OPEN", true) || it.status.equals("PENDING", true) }
            add(AdminGridTileSpec("CHAT_OVERSIGHT", "اتاق‌های گفتگو و نظارت", Icons.Default.Forum, StageBurgundy, openReportsCount))
        }
        if (isOwnerOrAdmin || hasPerm("REQUESTS") || hasPerm("PAGES")) {
            add(
                AdminGridTileSpec(
                    key = "SECTION_MEMBERSHIPS",
                    title = "تأیید عضویت ۴ بخش",
                    icon = Icons.Default.VerifiedUser,
                    accentColor = TraditionalJade,
                    badgeCount = sectionMembershipCounts.pending
                )
            )
        }
        if (isOwnerOrAdmin || hasPerm("PAGES")) {
            add(
                AdminGridTileSpec(
                    key = "CMS_TEXT_VISIBILITY",
                    title = cmsConfig.resolveText("admin.tile.cms_text_visibility", "ویرایش متن‌ها و نمایش اجزا"),
                    icon = Icons.Default.Edit,
                    accentColor = ClassicalNavy,
                    badgeCount = cmsConfig.customizedTextCount + cmsConfig.hiddenComponentCount
                )
            )
            add(
                AdminGridTileSpec(
                    key = "APP_STRUCTURE_MANAGER",
                    title = "مدیریت ساختار برنامه",
                    icon = Icons.Default.AccountTree,
                    accentColor = com.example.ui.theme.MokDeepNavy,
                    badgeCount = if (adminAppStructure?.hasUnpublishedChanges == true) 1 else 0
                )
            )
            add(
                AdminGridTileSpec(
                    key = "APP_UPDATE_MANAGEMENT",
                    title = "مدیریت به‌روزرسانی برنامه",
                    icon = Icons.Default.SystemUpdate,
                    accentColor = TraditionalJade,
                    badgeCount = if (appUpdateConfig.enabled && appUpdateEvaluation.status != com.example.data.model.AppUpdateRequirementStatus.UP_TO_DATE) 1 else 0
                )
            )
        }
        if (isOwnerOrAdmin) {
            add(
                AdminGridTileSpec(
                    key = "CARD_COLOR_THEME",
                    title = cmsConfig.resolveText("admin.tile.card_color_theme", "رنگ کادرها و پالت‌ها"),
                    icon = Icons.Default.Palette,
                    accentColor = DeepGold
                )
            )
            add(AdminGridTileSpec("CONTACT", "تنظیمات تماس", Icons.Default.ContactPhone, DeepGold))
        }
        if (isOwnerOrAdmin || hasPerm("USERS")) {
            val pendingIdChangeCount = identityChangeRequests.count { it.status.equals("PENDING", true) }
            add(
                AdminGridTileSpec(
                    key = "SECURITY_USERS",
                    title = cmsConfig.resolveText("admin.tile.security_users", "امنیت و مدیران"),
                    icon = Icons.Default.Security,
                    accentColor = LuxuryBlack,
                    badgeCount = pendingIdChangeCount
                )
            )
        }
    }
    var selectedSectionKey by rememberSaveable { mutableStateOf<String?>(null) }
    var sectionFilter by remember { mutableStateOf<SectionType?>(null) }
    var sectionSearchQuery by rememberSaveable { mutableStateOf("") }
    var sectionSubTab by rememberSaveable { mutableStateOf("LISTS") }
    var showSuspendedSections by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(selectedSectionKey) {
        when (selectedSectionKey) {
            "SECTION_MEMBERSHIPS", "UNIFIED_ADMIN_CENTER", "MEMBERS_CRM" -> {
                viewModel.refreshSectionMemberships()
                viewModel.refreshSectionMembershipAuditLogs()
                viewModel.refreshUnifiedAdminCenter()
                viewModel.refreshCrmMembers()
            }
            "CHAT_OVERSIGHT" -> {
                viewModel.refreshTeamForumAccess()
            }
            "SECURITY_USERS" -> {
                viewModel.refreshBackendAdmins()
                viewModel.refreshRecoveryAdminData()
                if (portalSession.resolvedIsPrimaryOwner) {
                    viewModel.refreshAdminAuditLogs()
                }
            }
            "SUPPORT_NOTIFS" -> {
                if (isOwner || hasPerm("PAGES")) {
                    viewModel.refreshNotificationDeliveryHistory()
                }
            }
            "APP_UPDATE_MANAGEMENT" -> {
                viewModel.checkAppUpdateFromServer(silent = true)
                viewModel.refreshAppUpdateCenter(silent = true)
                viewModel.refreshReleaseRepository(silent = true)
            }
            "APP_STRUCTURE_MANAGER" -> {
                viewModel.refreshAdminAppStructure()
            }
        }
    }
    val activeTile = remember(visibleTiles, selectedSectionKey) {
        val key = selectedSectionKey
        if (key.isNullOrBlank()) null else visibleTiles.firstOrNull { it.key == key }
    }
    var eventsSubView by remember { mutableStateOf(AdminEventsSubView.ALL_EVENTS) }
    var eventsSearchQuery by remember { mutableStateOf("") }
    var eventsCategoryFilter by remember { mutableStateOf("ALL") }
    var eventsTimeFilter by remember { mutableStateOf("ALL") }
    var eventsStatusFilter by remember { mutableStateOf("ALL") }
    var adminAppEventFilter by remember { mutableStateOf("ALL") }
    var adminAppStatusFilter by remember { mutableStateOf("ALL") }
    var showAddAdminDialog by remember { mutableStateOf(false) }
    var editingAdminAccount by remember { mutableStateOf<BackendAdminAccount?>(null) }
    var removingAdminAccount by remember { mutableStateOf<BackendAdminAccount?>(null) }
    var viewingDetailsAdmin by remember { mutableStateOf<BackendAdminAccount?>(null) }
    var resetPasswordAdmin by remember { mutableStateOf<BackendAdminAccount?>(null) }
    var suspendActionState by remember { mutableStateOf<Pair<BackendAdminAccount, Boolean>?>(null) }
    var showOwnAdminProfileDialog by remember { mutableStateOf(false) }
    var editingNotification by remember { mutableStateOf<AppNotification?>(null) }
    var pendingDeleteTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var pendingDeleteNotification by remember { mutableStateOf<AppNotification?>(null) }
    var viewingTicketState by remember { mutableStateOf<Pair<SupportTicket, Boolean>?>(null) }
    var viewingNotification by remember { mutableStateOf<AppNotification?>(null) }

    LaunchedEffect(supportTickets) {
        viewingTicketState?.let { (target, _) ->
            if (supportTickets.none { it.id == target.id }) {
                viewingTicketState = null
            }
        }
    }
    LaunchedEffect(notifications) {
        editingNotification?.let { target ->
            if (notifications.none { it.id == target.id }) {
                editingNotification = null
            }
        }
        viewingNotification?.let { target ->
            if (notifications.none { it.id == target.id }) {
                viewingNotification = null
            }
        }
    }

    LaunchedEffect(backendAdmins) {
        editingAdminAccount?.let { target ->
            if (backendAdmins.none { it.matchesIdentifier(target.targetIdentifier) }) {
                editingAdminAccount = null
            }
        }
        removingAdminAccount?.let { target ->
            if (backendAdmins.none { it.matchesIdentifier(target.targetIdentifier) }) {
                removingAdminAccount = null
            }
        }
        viewingDetailsAdmin?.let { target ->
            if (backendAdmins.none { it.matchesIdentifier(target.targetIdentifier) }) {
                viewingDetailsAdmin = null
                viewModel.clearSelectedAdminDetails()
            }
        }
        resetPasswordAdmin?.let { target ->
            if (backendAdmins.none { it.matchesIdentifier(target.targetIdentifier) }) {
                resetPasswordAdmin = null
            }
        }
        suspendActionState?.let { (target, _) ->
            if (backendAdmins.none { it.matchesIdentifier(target.targetIdentifier) }) {
                suspendActionState = null
            }
        }
    }

    var editingTimer by remember { mutableStateOf<EventCountdownTimer?>(null) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var editingChair by remember { mutableStateOf<FreeThinkingChair?>(null) }
    var showChairDialog by remember { mutableStateOf(false) }

    var editingPage by remember { mutableStateOf<CmsPage?>(null) }
    var showPageDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryNode?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingMedia by remember { mutableStateOf<MediaItem?>(null) }
    var showMediaDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<MusicEvent?>(null) }
    var showEventDialog by remember { mutableStateOf(false) }
    var editingWorkshop by remember { mutableStateOf<Workshop?>(null) }
    var showWorkshopDialog by remember { mutableStateOf(false) }
    var editingArtist by remember { mutableStateOf<Artist?>(null) }
    var showArtistDialog by remember { mutableStateOf(false) }
    var editingVenue by remember { mutableStateOf<Venue?>(null) }
    var showVenueDialog by remember { mutableStateOf(false) }
    var editingStore by remember { mutableStateOf<Store?>(null) }
    var showStoreDialog by remember { mutableStateOf(false) }
    var editingCampaign by remember { mutableStateOf<Campaign?>(null) }
    var showCampaignDialog by remember { mutableStateOf(false) }
    var editingLink by remember { mutableStateOf<ExternalLink?>(null) }
    var showLinkDialog by remember { mutableStateOf(false) }

    var editingOrg by remember { mutableStateOf<OrganizationItem?>(null) }
    var showOrgDialog by remember { mutableStateOf(false) }
    var editingFloor by remember { mutableStateOf<ElevatorFloor?>(null) }
    var showFloorDialog by remember { mutableStateOf(false) }
    var editingPos by remember { mutableStateOf<PositionConfig?>(null) }
    var editingSocial by remember { mutableStateOf<SocialLinkItem?>(null) }
    var showSocialDialog by remember { mutableStateOf(false) }
    var editingHouse by remember { mutableStateOf<InstrumentHouse?>(null) }
    var editingClub by remember { mutableStateOf<GenreClub?>(null) }
    var houseClubDialogMode by remember { mutableStateOf<String?>(null) }
    var editingClubProgram by remember { mutableStateOf<ClubPublicProgram?>(null) }
    var showClubProgramDialog by remember { mutableStateOf(false) }
    var editingNews by remember { mutableStateOf<NewsPost?>(null) }
    var showNewsDialog by remember { mutableStateOf(false) }
    var editingNotableMember by remember { mutableStateOf<NotableMember?>(null) }
    var showNotableMemberDialog by remember { mutableStateOf(false) }
    var selectedRequestStatusFilter by remember { mutableStateOf("ALL") }
    var reviewingRequest by remember { mutableStateOf<UserRequest?>(null) }
    var reviewingOrgMembership by remember { mutableStateOf<OrganizationMembershipItem?>(null) }
    var expandedMenuCategories by rememberSaveable { mutableStateOf(listOf<String>()) }

    MokAdminTheme {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MokAdminPalette.Canvas)
    ) {
        Surface(
            color = MokAdminPalette.Navy900,
            border = BorderStroke(0.8.dp, MokAdminPalette.Navy700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cmsConfig.resolveText("admin.header.title", "پنل مدیریت MOK"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MokAdminPalette.TextOnNavy,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${portalSession.username} • ${portalSession.role.persianLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MokAdminPalette.TextOnNavyMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { selectedSectionKey = "UNIFIED_ADMIN_CENTER" },
                        border = BorderStroke(1.dp, MokAdminPalette.Navy100.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_tools_center_btn")
                    ) {
                        Text(
                            text = cmsConfig.resolveText("admin.tools.btn_center", "ابزارهای مدیریت"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MokAdminPalette.TextOnNavy,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    IconButton(onClick = {
                        UrlUtils.shareContent(context, "پشتیبان داده‌های MOK", viewModel.exportBackupJson())
                    }) {
                        Icon(
                            Icons.Default.Backup,
                            contentDescription = "خروجی پشتیبان JSON",
                            tint = MokAdminPalette.TextOnNavy
                        )
                    }
                }
            }
        }

        if (visibleTiles.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "هیچ دسترسی مدیریتی فعالی برای حساب شما تعریف نشده است.",
                    color = MokAdminPalette.TextSecondary
                )
            }
            return@MokAdminTheme
        }

        if (activeTile == null) {
            val menuCategories = remember(visibleTiles) {
                val defs = listOf(
                    Triple(
                        "USERS_CORE",
                        "مدیریت ساختارها، کاربران و عضویت‌ها",
                        setOf("UNIFIED_ADMIN_CENTER", "MEMBERS_CRM", "SECTION_MEMBERSHIPS", "ADMIN_OVERVIEW")
                    ),
                    Triple(
                        "REQUESTS_SUPPORT",
                        "درخواست‌ها، پشتیبانی و گفتگو",
                        setOf("REQUESTS", "SUPPORT_NOTIFS", "CHAT_OVERSIGHT", "SUGGESTIONS", "MODERATION")
                    ),
                    Triple(
                        "STRUCTURES_EVENTS",
                        "ساختارها، رویدادها و برنامه‌ها",
                        setOf(
                            "BTMO_MANAGEMENT", "SPACE_SUBSCRIPTIONS", "BTMO_STRUCTURE", "HOUSES_USERS", "EVENTS",
                            "TIMERS", "CHAIRS", "ARTISTS", "HONOR_ROLL", "VENUES", "CAMPAIGNS"
                        )
                    ),
                    Triple(
                        "CONTENT_MEDIA",
                        "محتوا، صفحات و رسانه",
                        setOf("EXPANSION_CMS", "PAGES", "MENUS", "MEDIA", "NEWS", "PRODUCTS")
                    ),
                    Triple(
                        "SETTINGS_SECURITY",
                        "تنظیمات، ظاهر و امنیت",
                        setOf(
                            "APP_STRUCTURE_MANAGER",
                            "APP_UPDATE_MANAGEMENT",
                            "CMS_TEXT_VISIBILITY",
                            "CARD_COLOR_THEME",
                            "CONTACT",
                            "SECURITY_USERS"
                        )
                    )
                )
                val usedKeys = mutableSetOf<String>()
                val grouped = defs.mapNotNull { (catKey, catTitle, keys) ->
                    val tilesInCat = visibleTiles.filter { it.key in keys }
                    if (tilesInCat.isEmpty()) null else {
                        usedKeys.addAll(tilesInCat.map { it.key })
                        Triple(catKey, catTitle, tilesInCat)
                    }
                }.toMutableList()
                val leftover = visibleTiles.filter { it.key !in usedKeys }
                if (leftover.isNotEmpty()) {
                    grouped.add(Triple("OTHER", "سایر ابزارهای مدیریت", leftover))
                }
                grouped
            }
            val newReqTotal = scopedRequests.count { it.status.equals("NEW", ignoreCase = true) }
            val openTicketsTotal = supportTickets.count { it.status != "CLOSED" && it.status != "RESOLVED" }
            val pendingMembershipsTotal = sectionMembershipCounts.pending

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_menu_grid"),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokAdminKpiTile(
                            label = "کاربران و اعضا",
                            count = managedUsers.size.coerceAtLeast(unifiedMembershipRows.size),
                            accent = MokAdminPalette.Navy800,
                            tag = "admin_home_kpi_users",
                            onClick = {
                                if (visibleTiles.any { it.key == "MEMBERS_CRM" }) {
                                    selectedSectionKey = "MEMBERS_CRM"
                                } else {
                                    selectedSectionKey = "UNIFIED_ADMIN_CENTER"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MokAdminKpiTile(
                            label = "درخواست جدید",
                            count = newReqTotal,
                            accent = if (newReqTotal > 0) MokAdminPalette.Danger else MokAdminPalette.Navy700,
                            tag = "admin_home_kpi_requests",
                            onClick = {
                                if (visibleTiles.any { it.key == "REQUESTS" }) {
                                    selectedSectionKey = "REQUESTS"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MokAdminKpiTile(
                            label = "تیکت باز",
                            count = openTicketsTotal,
                            accent = if (openTicketsTotal > 0) MokAdminPalette.Warning else MokAdminPalette.Navy700,
                            tag = "admin_home_kpi_tickets",
                            onClick = {
                                if (visibleTiles.any { it.key == "SUPPORT_NOTIFS" }) {
                                    selectedSectionKey = "SUPPORT_NOTIFS"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MokAdminKpiTile(
                            label = "تأیید ۴ بخش",
                            count = pendingMembershipsTotal,
                            accent = if (pendingMembershipsTotal > 0) MokAdminPalette.Info else MokAdminPalette.Navy700,
                            tag = "admin_home_kpi_memberships",
                            onClick = {
                                if (visibleTiles.any { it.key == "SECTION_MEMBERSHIPS" }) {
                                    selectedSectionKey = "SECTION_MEMBERSHIPS"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cmsConfig.resolveText("admin.menu.section_title", "منوی اصلی پنل مدیریت"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MokAdminPalette.Navy900,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "${JalaliCalendar.toPersianDigits(visibleTiles.size.toString())} بخش مجاز",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.TextMuted,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                items(menuCategories, key = { it.first }) { (catKey, catTitle, tilesInCat) ->
                    val isCatExpanded = catKey in expandedMenuCategories
                    val catIcon = when (catKey) {
                        "USERS_CORE" -> Icons.Default.AccountTree
                        "REQUESTS_SUPPORT" -> Icons.Default.Inbox
                        "STRUCTURES_EVENTS" -> Icons.Default.Apartment
                        "CONTENT_MEDIA" -> Icons.Default.Article
                        "SETTINGS_SECURITY" -> Icons.Default.Settings
                        else -> Icons.Default.Tune
                    }
                    val alertSum = tilesInCat.sumOf { it.badgeCount }
                    MokAdminAccordionSection(
                        title = catTitle,
                        expanded = isCatExpanded,
                        onToggle = {
                            expandedMenuCategories = if (isCatExpanded) {
                                expandedMenuCategories - catKey
                            } else {
                                expandedMenuCategories + catKey
                            }
                        },
                        icon = catIcon,
                        countBadge = tilesInCat.size,
                        alertBadgeCount = alertSum,
                        headerTag = "admin_menu_cat_$catKey",
                        contentPaddingDp = 10
                    ) {
                        tilesInCat.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { tile ->
                                    AdminMenuGridTile(
                                        tile = tile,
                                        onClick = { selectedSectionKey = tile.key },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else if (activeTile.key == "UNIFIED_ADMIN_CENTER" || activeTile.key == "MEMBERS_CRM") {
            val initialDest = if (activeTile.key == "MEMBERS_CRM") {
                AdminCenterNavDestination(
                    routeId = "CRM_USERS",
                    category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                    title = "تمامی کاربران MOK"
                )
            } else {
                null
            }
            UnifiedAdminCenterWorkspace(
                portalSession = portalSession,
                viewModel = viewModel,
                initialDestination = initialDest,
                onExitCenter = { selectedSectionKey = null },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            BackHandler { selectedSectionKey = null }

            Surface(
                color = MokAdminPalette.Surface,
                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { selectedSectionKey = null },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_back_to_grid_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "بازگشت به منوی مدیریت",
                            tint = MokAdminPalette.Navy800,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = cmsConfig.resolveText("admin.back_to_grid.label", "بازگشت به منوی مدیریت"),
                            color = MokAdminPalette.Navy900,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MokAdminPalette.Navy50,
                        border = BorderStroke(0.6.dp, MokAdminPalette.Navy100)
                    ) {
                        Text(
                            text = activeTile.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.Navy800,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_section_list"),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (activeTile.key) {
                    "ADMIN_OVERVIEW" -> adminOverviewSection(
                        stats = adminStats,
                        onJumpToTabKey = { key ->
                            if (visibleTiles.any { it.key == key }) {
                                selectedSectionKey = key
                            }
                        },
                        onRefreshStats = { viewModel.refreshAdminStats() }
                    )
                    "APP_STRUCTURE_MANAGER" -> adminAppStructureSection(
                        uiState = appStructureUiState,
                        state = adminAppStructure,
                        isBusy = adminAppStructureBusy,
                        onRefresh = { viewModel.refreshAdminAppStructure() },
                        onSaveDraft = { nodes, flags -> viewModel.saveAppStructureDraft(nodes, flags) },
                        onDeleteNode = { nodeId -> viewModel.deleteAppStructureNode(nodeId) },
                        onOpenCreate = { parentId ->
                            appStructureUiState.isCreatingNew = true
                            appStructureUiState.editingNode = com.example.data.model.AppStructureNode(
                                id = "",
                                parentId = parentId,
                                title = "",
                                placement = if (parentId.isBlank()) "HOME_FEATURED" else "SUBMENU",
                                targetType = if (parentId.isBlank()) "SUBMENU" else "DYNAMIC_PAGE"
                            )
                        }
                    )
                    "CMS_TEXT_VISIBILITY" -> adminCmsTextAndVisibilitySection(
                        state = cmsStudioState,
                        config = cmsConfig,
                        onSaveConfig = { updated -> viewModel.saveCmsConfig(updated) },
                        onToggleVisibility = { componentId, titleFa ->
                            viewModel.toggleCmsComponentVisibility(componentId, titleFa)
                        },
                        onResetAll = { viewModel.resetCmsConfig() }
                    )
                    "APP_UPDATE_MANAGEMENT" -> adminAppUpdateManagementSection(
                        config = appUpdateConfig,
                        evaluation = appUpdateEvaluation,
                        isChecking = appUpdateChecking,
                        onCheckServerNow = { viewModel.checkAppUpdateFromServer(silent = false) },
                        onSaveConfig = { updated, confirmRollback, sendNotif, onComplete ->
                            viewModel.saveAppUpdateConfig(
                                config = updated,
                                confirmRollback = confirmRollback,
                                sendReleaseNotification = sendNotif,
                                onResult = onComplete
                            )
                        },
                        centerState = appUpdateCenterState,
                        isCenterBusy = appUpdateCenterBusy,
                        onRefreshCenter = { viewModel.refreshAppUpdateCenter(silent = false) },
                        onSaveDraft = { draft, cb -> viewModel.saveAppUpdateDraft(draft, cb) },
                        onPublishCenterConfig = { draft, confirmRollback, cb ->
                            viewModel.publishAppUpdateConfig(draft, confirmRollback, cb)
                        },
                        onStartRollout = { confirmStart, confirmRollback, scheduleMode, schedMs, draft, cb ->
                            viewModel.startAppUpdateRollout(
                                confirmStart = confirmStart,
                                confirmRollback = confirmRollback,
                                scheduleMode = scheduleMode,
                                scheduledAtEpochMs = schedMs,
                                draftBeforeStart = draft,
                                onResult = cb
                            )
                        },
                        onPauseRollout = { cb -> viewModel.pauseAppUpdateRollout(cb) },
                        onCancelRollout = { restoreNormal, cb -> viewModel.cancelAppUpdateRollout(restoreNormal, cb) },
                        onRollbackVersion = { code, name, confirm, cb ->
                            viewModel.rollbackAppUpdateVersion(code, name, confirm, cb)
                        },
                        onUploadMedia = viewModel::uploadMediaWithResult,
                        releaseRepository = releaseRepositoryState,
                        releaseUploadProgress = releaseUploadProgress,
                        onRefreshReleaseRepository = { viewModel.refreshReleaseRepository(silent = false) },
                        onUploadReleasePackage = { fileName, bytes, vCode, vName, minCode, mode, notes, sha ->
                            viewModel.uploadReleasePackage(
                                fileName = fileName,
                                bytes = bytes,
                                versionCode = vCode,
                                versionName = vName,
                                minSupportedVersionCode = minCode,
                                updateMode = mode,
                                releaseNotes = notes,
                                expectedSha256 = sha
                            )
                        },
                        onVerifyStagedRelease = { releaseId -> viewModel.verifyStagedRelease(releaseId) },
                        onPromoteCentralRelease = { releaseId, confirmPublish, confirmRollback, mode, minCode, notes ->
                            viewModel.promoteCentralRelease(
                                releaseId = releaseId,
                                confirmPublish = confirmPublish,
                                confirmRollback = confirmRollback,
                                updateMode = mode,
                                minSupportedVersionCode = minCode,
                                releaseNotes = notes
                            )
                        },
                        onRollbackCentralRelease = { releaseId, confirmRollback ->
                            viewModel.rollbackCentralRelease(releaseId, confirmRollback)
                        },
                        onDeleteStagedRelease = { releaseId -> viewModel.deleteStagedRelease(releaseId) }
                    )
                    "CARD_COLOR_THEME" -> adminCardColorThemeSection(
                        state = cardColorThemeState,
                        onSaveConfig = { updated -> viewModel.saveCardThemeConfig(updated) },
                        onResetAll = { viewModel.resetCardThemeConfig() }
                    )
                "SPACE_SUBSCRIPTIONS" -> adminSpaceSubscriptionsSection(
                    state = spaceSubsState,
                    houses = houses,
                    venues = venues,
                    houseConfigs = houseSubscriptionConfigs,
                    clubConfigs = clubSubscriptionConfigs,
                    memberships = spaceMemberships,
                    execRequests = clubExecutiveRequests,
                    hallBanners = managedHallBanners,
                    onDeleteHallBanner = { viewModel.deleteManagedHallBanner(it) },
                    pieceProposals = pieceProposals,
                    archiveComments = archiveComments,
                    onDeleteSpaceMembership = { viewModel.deleteSpaceMembership(it) },
                    onDeletePieceProposal = { viewModel.deletePieceProposal(it) },
                    onDeleteArchiveComment = { viewModel.deleteArchiveComment(it) }
                )
                "PRODUCTS" -> adminProductsSection(
                    products = products,
                    onAddProduct = { editingProduct = null; showProductDialog = true },
                    onEditProduct = { editingProduct = it; showProductDialog = true },
                    onDeleteProduct = { viewModel.deleteProduct(it) }
                )
                "EXPANSION_CMS" -> adminExpansionCmsSection(
                    ounBaManConfig = ounBaManConfig,
                    regFormConfig = registrationFormConfig,
                    onSaveOunBaMan = { viewModel.saveOunBaManConfig(it) },
                    onSaveRegForm = { viewModel.saveRegistrationFormConfig(it) },
                    onSaveSubPageContent = { viewModel.savePage(it) },
                    internalBanners = internalBanners,
                    onSaveInternalBanner = { viewModel.saveInternalBanner(it) },
                    onDeleteInternalBanner = { viewModel.deleteInternalBanner(it) },
                    clinicProblems = clinicProblems,
                    onSaveClinicProblem = { viewModel.saveMusicClinicProblem(it) },
                    onDeleteClinicProblem = { viewModel.deleteMusicClinicProblem(it) }
                )
                "SUPPORT_NOTIFS" -> {
                    val adminCrmFacets = CrmFacets(
                        organizations = scopedOrganizations.map { CrmFacetOption(it.id, it.name.ifBlank { it.shortTitle }) },
                        houses = houses.map { CrmFacetOption(it.id, it.name) },
                        clubs = clubs.map { CrmFacetOption(it.id, it.name) },
                        halls = managedHallBanners.map { CrmFacetOption(it.id, it.title) }
                    )
                    adminSupportAndNotifsSection(
                        tickets = supportTickets,
                        ticketMessages = ticketMessages,
                        notifications = notifications,
                        onReplyTicket = { tid, body -> viewModel.replySupportTicket(tid, body) },
                        onUpdateTicketStatus = { tid, st -> viewModel.updateSupportTicketStatus(tid, st) },
                        onSendNotification = { title, body, category, routeKey ->
                            viewModel.sendNotification(title, body, category, routeKey)
                        },
                        organizations = scopedOrganizations,
                        isVoiceUploading = ticketVoiceUploading,
                        onReplyTicketVoice = { tid, bytes, dur, fname ->
                            viewModel.replySupportTicketVoice(tid, bytes, dur, fname)
                        },
                        onSendNotificationFull = { title, body, category, routeKey, targetUserId, targetRole, targetOrganizationId, imageUrl, status, scheduledAt ->
                            viewModel.sendNotification(
                                title = title,
                                body = body,
                                category = category,
                                routeKey = routeKey,
                                targetUserId = targetUserId,
                                targetRole = targetRole,
                                targetOrganizationId = targetOrganizationId,
                                imageUrl = imageUrl,
                                status = status,
                                scheduledAt = scheduledAt
                            )
                        },
                        onUpdateNotification = { nid, title, body, category, routeKey, targetUserId, targetRole, targetOrganizationId, imageUrl, status, scheduledAt ->
                            viewModel.updateNotification(
                                notificationId = nid,
                                title = title,
                                body = body,
                                category = category,
                                routeKey = routeKey,
                                targetUserId = targetUserId,
                                targetRole = targetRole,
                                targetOrganizationId = targetOrganizationId,
                                imageUrl = imageUrl,
                                status = status,
                                scheduledAt = scheduledAt
                            )
                        },
                        onUploadMediaFile = { folder, fname, bytes, mime, onUploaded ->
                            viewModel.uploadSpaceMediaFile(folder, fname, bytes, mime, onUploaded)
                        },
                        authToken = portalSession.token,
                        editingNotification = editingNotification,
                        onSelectEditNotification = { editingNotification = it },
                        canManageNotifications = isOwner || hasPerm("PAGES"),
                        canManageTickets = isOwner || hasPerm("REQUESTS"),
                        onSendNotificationWithUpdate = { title, body, category, routeKey, targetUserId, targetRole, targetOrganizationId, imageUrl, status, scheduledAt, targetVersionCode, targetVersionName, downloadUrl, actionLabel ->
                            viewModel.sendNotification(
                                title = title,
                                body = body,
                                category = category,
                                routeKey = routeKey,
                                targetUserId = targetUserId,
                                targetRole = targetRole,
                                targetOrganizationId = targetOrganizationId,
                                imageUrl = imageUrl,
                                status = status,
                                scheduledAt = scheduledAt,
                                targetVersionCode = targetVersionCode,
                                targetVersionName = targetVersionName,
                                downloadUrl = downloadUrl,
                                actionLabel = actionLabel
                            )
                        },
                        onUpdateNotificationWithUpdate = { nid, title, body, category, routeKey, targetUserId, targetRole, targetOrganizationId, imageUrl, status, scheduledAt, targetVersionCode, targetVersionName, downloadUrl, actionLabel ->
                            viewModel.updateNotification(
                                notificationId = nid,
                                title = title,
                                body = body,
                                category = category,
                                routeKey = routeKey,
                                targetUserId = targetUserId,
                                targetRole = targetRole,
                                targetOrganizationId = targetOrganizationId,
                                imageUrl = imageUrl,
                                status = status,
                                scheduledAt = scheduledAt,
                                targetVersionCode = targetVersionCode,
                                targetVersionName = targetVersionName,
                                downloadUrl = downloadUrl,
                                actionLabel = actionLabel
                            )
                        },
                        crmFacets = adminCrmFacets,
                        audiencePreview = notificationAudiencePreview,
                        onRequestAudiencePreview = { payload ->
                            viewModel.requestNotificationAudiencePreview(
                                audienceMode = payload.audienceMode,
                                targetUserId = payload.targetUserId,
                                targetUserIds = payload.targetUserIds,
                                targetRole = payload.targetRole,
                                targetOrganizationId = payload.targetOrganizationId,
                                targetSectionType = payload.targetSectionType,
                                targetSectionId = payload.targetSectionId,
                                targetMembershipStatus = payload.targetMembershipStatus
                            )
                        },
                        onClearPreselectedUsers = { viewModel.clearNotificationAudiencePreview() },
                        onClearAudiencePreview = { viewModel.clearNotificationAudiencePreview() },
                        onSendTargetedNotification = { title, body, category, routeKey, audience, imageUrl, status, scheduledAt, targetVersionCode, targetVersionName, downloadUrl, actionLabel ->
                            viewModel.sendNotification(
                                title = title,
                                body = body,
                                category = category,
                                routeKey = routeKey,
                                targetUserId = audience.targetUserId,
                                targetRole = audience.targetRole,
                                targetOrganizationId = audience.targetOrganizationId,
                                audienceMode = audience.audienceMode,
                                targetUserIds = audience.targetUserIds,
                                targetSectionType = audience.targetSectionType,
                                targetSectionId = audience.targetSectionId,
                                targetMembershipStatus = audience.targetMembershipStatus,
                                targetSummary = audience.targetSummary,
                                imageUrl = imageUrl,
                                status = status,
                                scheduledAt = scheduledAt,
                                targetVersionCode = targetVersionCode,
                                targetVersionName = targetVersionName,
                                downloadUrl = downloadUrl,
                                actionLabel = actionLabel
                            )
                        },
                        onUpdateTargetedNotification = { nid, title, body, category, routeKey, audience, imageUrl, status, scheduledAt, targetVersionCode, targetVersionName, downloadUrl, actionLabel ->
                            viewModel.updateNotification(
                                notificationId = nid,
                                title = title,
                                body = body,
                                category = category,
                                routeKey = routeKey,
                                targetUserId = audience.targetUserId,
                                targetRole = audience.targetRole,
                                targetOrganizationId = audience.targetOrganizationId,
                                audienceMode = audience.audienceMode,
                                targetUserIds = audience.targetUserIds,
                                targetSectionType = audience.targetSectionType,
                                targetSectionId = audience.targetSectionId,
                                targetMembershipStatus = audience.targetMembershipStatus,
                                targetSummary = audience.targetSummary,
                                imageUrl = imageUrl,
                                status = status,
                                scheduledAt = scheduledAt,
                                targetVersionCode = targetVersionCode,
                                targetVersionName = targetVersionName,
                                downloadUrl = downloadUrl,
                                actionLabel = actionLabel
                            )
                        },
                        deliveryLogs = notificationDeliveryLogs,
                        onRefreshNotificationHistory = { viewModel.refreshNotificationDeliveryHistory() },
                        onDeleteTicket = { ticket ->
                            if (isOwner || hasPerm("REQUESTS")) pendingDeleteTicket = ticket
                        },
                        onDeleteNotification = { notif ->
                            if (isOwner || hasPerm("PAGES")) pendingDeleteNotification = notif
                        },
                        onViewTicketDetails = { ticket -> viewingTicketState = ticket to false },
                        onEditTicket = { ticket -> viewingTicketState = ticket to true },
                        onViewNotificationDetails = { notif -> viewingNotification = notif },
                        deletingTicketIds = deletingTicketIds,
                        deletingNotificationIds = deletingNotificationIds
                    )
                }
                "BTMO_MANAGEMENT" -> adminBtmoManagementSection(
                    workspace = btmoAdminWorkspace,
                    isLoading = btmoLoading,
                    isSubmitting = btmoSubmitting,
                    canManageCatalog = viewModel.canManageBtmoCatalog(),
                    canManageIndividuals = viewModel.canManageBtmoIndividuals(),
                    canReviewRequests = viewModel.canReviewBtmoRequests(),
                    canCorrectSubscriptions = viewModel.canCorrectBtmoSubscriptions(),
                    onRefreshWorkspace = { viewModel.refreshAdminBtmoWorkspace() },
                    onSaveCenter = { viewModel.saveAdminBtmoCenter(it) },
                    onMoveCenter = { id, delta -> viewModel.moveAdminBtmoCenter(id, delta) },
                    onDeleteCenter = { id, reason -> viewModel.deleteAdminBtmoCenter(id, reason) },
                    onSaveIndividual = { member, clearReq -> viewModel.saveAdminBtmoIndividual(member, clearReq) },
                    onDeleteIndividual = { id, reason -> viewModel.deleteAdminBtmoIndividual(id, reason) },
                    onReviewRequest = { reqId, st, note -> viewModel.reviewAdminBtmoRequest(reqId, st, note) },
                    onManageSubscription = { subId, act, reason, st ->
                        viewModel.manageAdminBtmoSubscription(subId, act, reason, st)
                    },
                    onSaveDisplayItems = { items -> viewModel.saveAdminBtmoDisplayItems(items) },
                    onDeleteDisplayItem = { id -> viewModel.deleteAdminBtmoDisplayItem(id) },
                    onUploadMediaFile = { folder, fname, bytes, mime, onUploaded ->
                        viewModel.uploadSpaceMediaFile(folder, fname, bytes, mime, onUploaded)
                    }
                )
                "BTMO_STRUCTURE" -> adminOrganizationsFloorsPositionsSocialSection(
                    organizations = scopedOrganizations,
                    floors = floors,
                    positions = positionsConfig,
                    socialLinks = socialLinks,
                    onAddOrg = { editingOrg = null; showOrgDialog = true },
                    onEditOrg = { editingOrg = it; showOrgDialog = true },
                    onDeleteOrg = { viewModel.deleteOrganization(it) },
                    onAddFloor = { editingFloor = null; showFloorDialog = true },
                    onEditFloor = { editingFloor = it; showFloorDialog = true },
                    onEditPosition = { editingPos = it },
                    onAddSocial = { editingSocial = null; showSocialDialog = true },
                    onEditSocial = { editingSocial = it; showSocialDialog = true },
                    onDeleteSocial = { viewModel.deleteSocialLink(it) },
                    showcaseConfig = btmoShowcaseConfig,
                    onSaveShowcase = { viewModel.saveBtmoShowcaseConfig(it) },
                    onUploadMediaFile = { folder, fname, bytes, mime, onUploaded ->
                        viewModel.uploadSpaceMediaFile(folder, fname, bytes, mime, onUploaded)
                    }
                )
                "HOUSES_USERS" -> adminHousesClubsAndUsersSection(
                    houses = houses,
                    clubs = clubs,
                    managedUsers = managedUsers,
                    onAddHouse = { editingHouse = null; houseClubDialogMode = "HOUSE" },
                    onEditHouse = { editingHouse = it; houseClubDialogMode = "HOUSE" },
                    onAddClub = { editingClub = null; houseClubDialogMode = "CLUB" },
                    onEditClub = { editingClub = it; houseClubDialogMode = "CLUB" },
                    onSetUserRole = { uid, role -> viewModel.updateUserRoleAndAngels(uid, newRole = role) },
                    onSetAngelsStatus = { uid, st -> viewModel.updateUserRoleAndAngels(uid, newAngelsStatus = st) },
                    onSetAngelsColorGroup = { uid, st, cg ->
                        viewModel.updateUserRoleAndAngels(uid, newAngelsStatus = st, newColorGroup = cg)
                    },
                    clubPublicPrograms = clubPublicPrograms,
                    onAddClubPublicProgram = { editingClubProgram = null; showClubProgramDialog = true },
                    onEditClubPublicProgram = { editingClubProgram = it; showClubProgramDialog = true },
                    onDeleteClubPublicProgram = { viewModel.deleteClubPublicProgram(it) }
                )
                "CHAT_OVERSIGHT" -> adminChatOversightSection(
                    state = chatOversightState,
                    chatRooms = chatRooms,
                    chatMessages = chatMessages,
                    chatReports = chatReports,
                    venues = venues,
                    managedUsers = managedUsers,
                    moderationState = chatModerationState,
                    onlinePresenceUsers = onlinePresenceUsers,
                    auditLogs = adminAuditLogs,
                    onRefreshPresence = { viewModel.refreshOnlinePresence() },
                    onSetRoomActive = { rId, active -> viewModel.adminSetChatRoomActive(rId, active) },
                    onDeleteMessage = { _, mId -> viewModel.adminDeleteChatMessage(mId) },
                    onSetUserBan = { rId, uid, uname, action, reason ->
                        val isBan = action.equals("BAN", ignoreCase = true)
                        val isMute = action.equals("MUTE", ignoreCase = true)
                        viewModel.adminSetChatUserBan(rId, uid, uname, isBan, isMute, reason)
                    },
                    onManageMembers = { rId, addId, removeId ->
                        viewModel.manageChatRoomMembers(rId, addId, removeId)
                    },
                    onUpdateReportStatus = { rid, st -> viewModel.updateChatReportStatus(rid, st) },
                    onOpenChatRoom = onOpenChatRoom,
                    isOwner = isOwner,
                    canManageTeamForum = canManageTeamForum,
                    teamForumAuthorizedUserIds = teamForumAuthorizedUserIds,
                    teamForumMembers = teamForumMembers,
                    teamForumLookupResults = teamForumLookupResults,
                    teamForumLookupLoading = teamForumLookupLoading,
                    teamForumLookupError = teamForumLookupError,
                    onLookupTeamForumUsers = viewModel::lookupTeamForumUsers,
                    onClearTeamForumLookup = viewModel::clearTeamForumLookup,
                    onUpdateTeamForumAccess = viewModel::updateTeamForumMemberAccess,
                    onChangeTeamForumMemberAccess = viewModel::changeTeamForumMemberAccess
                )
                "MODERATION" -> adminModerationAndProductionsSection(
                    chatReports = chatReports,
                    groupProductions = scopedGroupProductions,
                    onUpdateReportStatus = { rid, st -> viewModel.updateChatReportStatus(rid, st) },
                    onUpdateProductionStatus = { pid, st, note -> viewModel.updateGroupProductionStatus(pid, st, note) }
                )
                "TIMERS" -> adminTimersSection(
                    timers = eventTimers,
                    onAddTimer = { editingTimer = null; showTimerDialog = true },
                    onEditTimer = { editingTimer = it; showTimerDialog = true },
                    onDeleteTimer = { viewModel.deleteEventTimer(it) }
                )
                "CHAIRS" -> adminChairsSection(
                    chairs = scopedChairs,
                    registrations = scopedChairRegistrations,
                    onAddChair = { editingChair = null; showChairDialog = true },
                    onEditChair = { editingChair = it; showChairDialog = true },
                    onDeleteChair = { viewModel.deleteFreeThinkingChair(it) },
                    onUpdateRegistrationStatus = { regId, st -> viewModel.updateChairRegistrationStatus(regId, st) }
                )
                "PAGES" -> {
                    item { AdminAddButton("افزودن صفحه جدید") { editingPage = null; showPageDialog = true } }
                    itemsIndexed(
                        items = pages.distinctByNormalizedId { it.id },
                        key = { idx, page -> "admin_page_${page.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, page ->
                        val pageVisId = "cms_page_${page.id}"
                        val isHidden = cmsConfig.isHidden(pageVisId) || !page.status.equals("PUBLISHED", ignoreCase = true)
                        AdminItemRow(
                            title = page.title,
                            subtitle = "بخش: ${page.categoryId} | وضعیت: ${if (isHidden) "مخفی از کاربران" else page.status}",
                            onEdit = { editingPage = page; showPageDialog = true },
                            onDelete = {
                                viewModel.toggleCmsComponentVisibility(pageVisId, page.title)
                                viewModel.savePage(page.copy(status = if (isHidden) "PUBLISHED" else "DRAFT"))
                            },
                            useVisibilityEye = true,
                            isHidden = isHidden,
                            actionTag = "admin_page_eye_${page.id}"
                        )
                    }
                }
                "MENUS" -> {
                    item { AdminAddButton("افزودن دسته یا زیرمجموعه منو") { editingCategory = null; showCategoryDialog = true } }
                    itemsIndexed(
                        items = categories.distinctByNormalizedId { it.id },
                        key = { idx, cat -> "admin_cat_${cat.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, cat ->
                        val catVisId = "menu_cat_${cat.id}"
                        val isHidden = cmsConfig.isHidden(catVisId) || !cat.active
                        AdminItemRow(
                            title = "${cat.title} (${if (!isHidden) "فعال" else "مخفی از کاربران"})",
                            subtitle = "نوع: ${cat.sectionType} | ترتیب: ${cat.sortOrder}",
                            onEdit = { editingCategory = cat; showCategoryDialog = true },
                            onDelete = {
                                viewModel.toggleCmsComponentVisibility(catVisId, cat.title)
                                viewModel.saveCategory(cat.copy(active = isHidden))
                            },
                            useVisibilityEye = true,
                            isHidden = isHidden,
                            actionTag = "admin_menu_eye_${cat.id}"
                        )
                    }
                }
                "MEDIA" -> {
                    adminBargRizanArchiveVideosSection(
                        videos = bargRizanVideos,
                        onSaveVideo = { viewModel.saveBargRizanArchiveVideo(it) },
                        onDeleteVideo = { viewModel.deleteBargRizanArchiveVideo(it) },
                        onReorderVideos = { viewModel.reorderBargRizanArchiveVideos(it) },
                        onUploadMediaFile = { folder, fname, bytes, mime, onUploaded ->
                            viewModel.uploadSpaceMediaFile(folder, fname, bytes, mime, onUploaded)
                        },
                        onUploadMediaWithResult = viewModel::uploadMediaWithResult,
                        onDeleteUploadedMedia = viewModel::deleteUploadedMediaFile
                    )
                    item { AdminAddButton("افزودن اثر / رسانه (ویدئو، صوت، تصویر)") { editingMedia = null; showMediaDialog = true } }
                    itemsIndexed(
                        items = mediaItems.distinctByNormalizedId { it.id },
                        key = { idx, media -> "admin_media_${media.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, media ->
                        val sourceLabel = when {
                            media.sourceUrl.contains("aparat.com", ignoreCase = true) -> "لینک آپارات"
                            media.sourceUrl.isNotBlank() -> "فایل بارگذاری‌شده"
                            else -> "بدون فایل"
                        }
                        AdminItemRow(
                            title = "${media.title} (${if (media.approved) "تأییدشده" else "در انتظار تأیید"})",
                            subtitle = "${if (media.featured) "منتخب • " else ""}${media.sourceSection} • $sourceLabel",
                            onEdit = { editingMedia = media; showMediaDialog = true },
                            onDelete = { viewModel.deleteMedia(media.id) }
                        )
                    }
                }
                "NEWS" -> {
                    item { AdminAddButton("افزودن خبر / اطلاعیه جدید") { editingNews = null; showNewsDialog = true } }
                    itemsIndexed(
                        items = newsPosts.distinctByNormalizedId { it.id },
                        key = { idx, post -> "admin_news_${post.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, post ->
                        val catTitle = NewsCategory.fromKey(post.category).titleFa
                        AdminItemRow(
                            title = "${post.title}${if (post.pinned) " (برگزیده)" else ""}",
                            subtitle = "$catTitle • ${post.publisherName} • ${if (post.published) "منتشرشده" else "پیش‌نویس"}",
                            onEdit = { editingNews = post; showNewsDialog = true },
                            onDelete = { viewModel.deleteNewsPost(post.id) }
                        )
                    }
                }
                "EVENTS" -> adminEventsModuleSection(
                    portalSession = portalSession,
                    activeSubView = eventsSubView,
                    onSelectSubView = { eventsSubView = it },
                    events = events,
                    workshops = workshops,
                    timers = eventTimers,
                    eventCategories = eventCategories,
                    organizations = scopedOrganizations,
                    homeConfig = homeEventsDisplayConfig,
                    auditLogs = adminAuditLogs,
                    searchQuery = eventsSearchQuery,
                    onSearchQueryChange = { eventsSearchQuery = it },
                    selectedCategoryFilter = eventsCategoryFilter,
                    onCategoryFilterChange = { eventsCategoryFilter = it },
                    selectedTimeFilter = eventsTimeFilter,
                    onTimeFilterChange = { eventsTimeFilter = it },
                    selectedStatusFilter = eventsStatusFilter,
                    onStatusFilterChange = { eventsStatusFilter = it },
                    onOpenCreateEvent = { editingEvent = null; showEventDialog = true },
                    onEditEvent = { editingEvent = it; showEventDialog = true },
                    onCloneEvent = { viewModel.cloneEvent(it) },
                    onUpdateEventStatus = { eid, st -> viewModel.updateEventStatus(eid, st) },
                    onReorderEvents = { ordered -> viewModel.reorderEvents(ordered) },
                    onDeleteEvent = { viewModel.deleteEvent(it) },
                    onOpenCreateWorkshop = { editingWorkshop = null; showWorkshopDialog = true },
                    onEditWorkshop = { editingWorkshop = it; showWorkshopDialog = true },
                    onDeleteWorkshop = { viewModel.deleteWorkshop(it) },
                    onOpenCreateTimer = { editingTimer = null; showTimerDialog = true },
                    onEditTimer = { editingTimer = it; showTimerDialog = true },
                    onSaveTimer = { viewModel.saveEventTimer(it) },
                    onDeleteTimer = { viewModel.deleteEventTimer(it) },
                    onUpdateEventPoster = { eid, url -> viewModel.updateEventPoster(eid, url) },
                    onUploadEventPosterBytes = { eid, fname, bytes, mime, fallback, cb ->
                        viewModel.uploadEventPosterBytes(eid, fname, bytes, mime, fallback, cb)
                    },
                    onSaveEvent = { viewModel.saveEvent(it) },
                    onSaveHomeConfig = { viewModel.saveHomeEventsDisplayConfig(it) },
                    onSaveCategory = { viewModel.saveEventCategory(it) },
                    onToggleCategoryActive = { cid, act -> viewModel.toggleEventCategoryActive(cid, act) },
                    onRefreshAuditLogs = { viewModel.refreshAdminAuditLogs() },
                    eventBannerConfigs = eventBannerConfigs,
                    eventCalendarEntries = eventCalendarEntries,
                    debateTopicConfig = debateTopicConfig,
                    debateParticipants = debateParticipants,
                    ounBaManNeeds = ounBaManNeeds,
                    ounBaManViewpoints = ounBaManViewpoints,
                    eventRegistrations = eventRegistrations,
                    adminAppEventFilter = adminAppEventFilter,
                    onAdminAppEventFilterChange = { adminAppEventFilter = it },
                    adminAppStatusFilter = adminAppStatusFilter,
                    onAdminAppStatusFilterChange = { adminAppStatusFilter = it },
                    onSaveEventBanner = { viewModel.saveEventBannerConfig(it) },
                    onUploadSixEventMediaBytes = { folder, fname, bytes, mime, onUploaded ->
                        viewModel.uploadSpaceMediaFile(folder, fname, bytes, mime, onUploaded)
                    },
                    onSaveCalendarEntry = { viewModel.saveEventCalendarEntry(it) },
                    onDeleteCalendarEntry = { viewModel.deleteEventCalendarEntry(it) },
                    onSaveDebateTopic = { viewModel.saveDebateTopicConfig(it) },
                    onUpdateDebateParticipant = { pid, st, side, subRole, team, note ->
                        viewModel.updateDebateParticipant(pid, st, side, subRole, team, note)
                    },
                    onDeclareDebateWinner = { winnerSide, resultText ->
                        viewModel.declareDebateWinner(winnerSide, resultText)
                    },
                    onSaveOunBaManNeed = { viewModel.saveOunBaManNeed(it) },
                    onDeleteOunBaManNeed = { viewModel.deleteOunBaManNeed(it) },
                    onUpdateOunBaManProgress = { nid, st, note ->
                        viewModel.updateOunBaManNeedProgress(nid, st, note)
                    },
                    onToggleOunBaManViewpointApproved = { vid, approved ->
                        viewModel.updateOunBaManViewpointApproval(vid, approved)
                    },
                    onUpdateEventRegistrationStatus = { appId, st, note ->
                        viewModel.updateEventRegistrationStatus(appId, st, note)
                    }
                )
                "ARTISTS" -> {
                    item { AdminAddButton("افزودن هنرمند / نوازنده") { editingArtist = null; showArtistDialog = true } }
                    itemsIndexed(
                        items = artists.distinctByNormalizedId { it.id },
                        key = { idx, artist -> "admin_artist_${artist.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, artist ->
                        AdminItemRow(artist.name, "${artist.instrument} | ${if (artist.active) "فعال" else "غیرفعال"}", { editingArtist = artist; showArtistDialog = true }) { viewModel.deleteArtist(artist.id) }
                    }
                }
                "VENUES" -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(onClick = { editingVenue = null; showVenueDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite), modifier = Modifier.weight(1f).height(48.dp)) { Text("مکان اجرا") }
                            Button(onClick = { editingStore = null; showStoreDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite), modifier = Modifier.weight(1f).height(48.dp)) { Text("نمایشگاه موسیقی") }
                        }
                    }
                    itemsIndexed(
                        items = venues.distinctByNormalizedId { it.id },
                        key = { idx, v -> "admin_venue_${v.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, v -> AdminItemRow("${v.venueType}: ${v.name}", "${v.genreKey} | ${v.address}", { editingVenue = v; showVenueDialog = true }) { viewModel.deleteVenue(v.id) } }
                    itemsIndexed(
                        items = stores.distinctByNormalizedId { it.id },
                        key = { idx, s -> "admin_store_${s.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, s -> AdminItemRow("نمایشگاه: ${s.name}", s.phone.ifBlank { s.address }, { editingStore = s; showStoreDialog = true }) { viewModel.deleteStore(s.id) } }
                }
                "CAMPAIGNS" -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(onClick = { editingCampaign = null; showCampaignDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite), modifier = Modifier.weight(1f).height(48.dp)) { Text("پویش جدید") }
                            Button(onClick = { editingLink = null; showLinkDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite), modifier = Modifier.weight(1f).height(48.dp)) { Text("لینک / نظرسنجی") }
                        }
                    }
                    itemsIndexed(
                        items = campaigns.distinctByNormalizedId { it.id },
                        key = { idx, camp -> "admin_camp_${camp.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, camp ->
                        val pdfContext = LocalContext.current
                        var pendingSavePdfCampaign by remember { mutableStateOf<Campaign?>(null) }
                        var pdfFeedback by remember { mutableStateOf("") }
                        val createPdfLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.CreateDocument("application/pdf")
                        ) { targetUri ->
                            val targetCamp = pendingSavePdfCampaign
                            if (targetUri != null && targetCamp != null) {
                                CampaignPdfExporter.writeCampaignPdfToUri(pdfContext, targetUri, targetCamp).fold(
                                    onSuccess = { pdfFeedback = "فایل PDF پویش «${targetCamp.title}» ذخیره شد." },
                                    onFailure = { pdfFeedback = it.localizedMessage ?: "خطا در ذخیره فایل PDF" }
                                )
                            }
                            pendingSavePdfCampaign = null
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AdminItemRow(
                                title = "پویش ${camp.colorCategory}: ${camp.title}",
                                subtitle = "${if (camp.ounBaMan) "اون با من • " else ""}${camp.status} • ${camp.requirements.size} نیازمندی",
                                onEdit = { editingCampaign = camp; showCampaignDialog = true },
                                onDelete = { viewModel.deleteCampaign(camp.id) }
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        CampaignPdfExporter.exportToCacheAndShareIntent(pdfContext, camp).fold(
                                            onSuccess = { shareIntent ->
                                                runCatching { pdfContext.startActivity(shareIntent) }
                                                    .onFailure { pdfFeedback = "برنامه‌ای برای باز کردن PDF یافت نشد." }
                                            },
                                            onFailure = { pdfFeedback = it.localizedMessage ?: "خطا در ساخت PDF" }
                                        )
                                    },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.weight(1f).height(44.dp).testTag("admin_campaign_pdf_${camp.id}")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = DarkBrown)
                                    Spacer(Modifier.width(4.dp))
                                    Text("خروجی PDF", color = TextPrimary, fontWeight = FontWeight.Normal)
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingSavePdfCampaign = camp
                                        val safeName = camp.id.ifBlank { "campaign" }
                                        createPdfLauncher.launch("mok_$safeName.pdf")
                                    },
                                    border = BorderStroke(1.dp, DarkBrown.copy(alpha = 0.5f)),
                                    modifier = Modifier.weight(1f).height(44.dp).testTag("admin_campaign_save_pdf_${camp.id}")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, tint = DarkBrown)
                                    Spacer(Modifier.width(4.dp))
                                    Text("ذخیره PDF", color = TextPrimary)
                                }
                            }
                            if (pdfFeedback.isNotBlank()) {
                                Text(pdfFeedback, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                            }
                        }
                    }
                    itemsIndexed(
                        items = externalLinks.distinctByNormalizedId { it.id },
                        key = { idx, link -> "admin_link_${link.id.trim().ifBlank { idx.toString() }}" }
                    ) { _, link -> AdminItemRow("لینک (${link.linkType}): ${link.title}", link.url, { editingLink = link; showLinkDialog = true }) { viewModel.deleteExternalLink(link.id) } }
                }
                "HONOR_ROLL" -> adminNotableMembersSection(
                    members = notableMembers,
                    onAddMember = { editingNotableMember = null; showNotableMemberDialog = true },
                    onEditMember = { editingNotableMember = it; showNotableMemberDialog = true },
                    onDeleteMember = { viewModel.deleteNotableMember(it) }
                )
                "SUGGESTIONS" -> adminSuggestionsSection(
                    suggestions = suggestions,
                    onUpdateSuggestion = { sid, status, reply, featured ->
                        viewModel.updateSuggestionStatus(sid, status, reply, featured)
                    }
                )
                "REQUESTS" -> {
                    val distinctRequests = scopedRequests.distinctByNormalizedId { it.id }
                    val smartMembershipRequests = distinctRequests.filter {
                        it.requestType.equals("SMART_MEMBERSHIP", ignoreCase = true) ||
                            it.participantRole.startsWith("SMART_MEMBERSHIP_", ignoreCase = true)
                    }
                    val filteredRequests = distinctRequests.filter { req ->
                        selectedRequestStatusFilter == "ALL" ||
                            req.status.equals(selectedRequestStatusFilter, ignoreCase = true)
                    }
                    val newCount = distinctRequests.count { it.status.equals(UserRequestStatus.NEW, true) }
                    val reviewingCount = distinctRequests.count {
                        it.status.equals(UserRequestStatus.REVIEWING, true) ||
                            it.status.equals(UserRequestStatus.REVIEWED, true)
                    }
                    val approvedCount = distinctRequests.count { it.status.equals(UserRequestStatus.APPROVED, true) }
                    val rejectedCount = distinctRequests.count { it.status.equals(UserRequestStatus.REJECTED, true) }
                    val suspendedCount = distinctRequests.count { it.status.equals(UserRequestStatus.SUSPENDED, true) }
                    val pendingOrgMemCount = scopedOrgMemberships.count { it.status.equals(OrganizationMembershipStatus.PENDING, true) }

                    item(key = "req_kpi_strip") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            MokAdminKpiTile(
                                label = "همه",
                                count = distinctRequests.size,
                                accent = MokAdminPalette.Navy900,
                                selected = selectedRequestStatusFilter == "ALL",
                                tag = "admin_req_kpi_ALL",
                                onClick = { selectedRequestStatusFilter = "ALL" },
                                modifier = Modifier.weight(1f)
                            )
                            MokAdminKpiTile(
                                label = "جدید",
                                count = newCount,
                                accent = MokAdminPalette.Warning,
                                selected = selectedRequestStatusFilter == UserRequestStatus.NEW,
                                tag = "admin_req_kpi_NEW",
                                onClick = { selectedRequestStatusFilter = UserRequestStatus.NEW },
                                modifier = Modifier.weight(1f)
                            )
                            MokAdminKpiTile(
                                label = "در حال بررسی",
                                count = reviewingCount,
                                accent = MokAdminPalette.Warning,
                                selected = selectedRequestStatusFilter == UserRequestStatus.REVIEWING,
                                tag = "admin_req_kpi_REVIEWING",
                                onClick = { selectedRequestStatusFilter = UserRequestStatus.REVIEWING },
                                modifier = Modifier.weight(1f)
                            )
                            MokAdminKpiTile(
                                label = "تأییدشده",
                                count = approvedCount,
                                accent = MokAdminPalette.Success,
                                selected = selectedRequestStatusFilter == UserRequestStatus.APPROVED,
                                tag = "admin_req_kpi_APPROVED",
                                onClick = { selectedRequestStatusFilter = UserRequestStatus.APPROVED },
                                modifier = Modifier.weight(1f)
                            )
                            MokAdminKpiTile(
                                label = "ردشده",
                                count = rejectedCount,
                                accent = MokAdminPalette.Danger,
                                selected = selectedRequestStatusFilter == UserRequestStatus.REJECTED,
                                tag = "admin_req_kpi_REJECTED",
                                onClick = { selectedRequestStatusFilter = UserRequestStatus.REJECTED },
                                modifier = Modifier.weight(1f)
                            )
                            MokAdminKpiTile(
                                label = "معلق",
                                count = suspendedCount,
                                accent = MokAdminPalette.Info,
                                selected = selectedRequestStatusFilter == UserRequestStatus.SUSPENDED,
                                tag = "admin_req_kpi_SUSPENDED",
                                onClick = { selectedRequestStatusFilter = UserRequestStatus.SUSPENDED },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item(key = "req_filter_accordion") {
                        var filterExpanded by remember { mutableStateOf(false) }
                        MokAdminAccordionSection(
                            title = "فیلتر و مرتب‌سازی وضعیت درخواست‌ها",
                            subtitle = "وضعیت فعال: ${if (selectedRequestStatusFilter == "ALL") "همه درخواست‌ها" else UserRequestStatus.labelFa(selectedRequestStatusFilter)}",
                            expanded = filterExpanded,
                            onToggle = { filterExpanded = !filterExpanded },
                            icon = Icons.Default.FilterList,
                            headerTag = "admin_req_filter_accordion_header",
                            contentPaddingDp = 10
                        ) {
                            val requestFilterOptions = UserRequestStatus.filterStatuses.map { (code, labelFa) ->
                                val cnt = if (code == "ALL") distinctRequests.size
                                else distinctRequests.count { it.status.equals(code, ignoreCase = true) }
                                MokDropdownOption(
                                    value = code,
                                    label = labelFa,
                                    count = cnt,
                                    badgeColor = MokAdminPalette.Navy700,
                                    testTag = "admin_req_filter_$code"
                                )
                            }
                            MokStandardDropdown(
                                label = "فیلتر وضعیت درخواست‌ها",
                                options = requestFilterOptions,
                                selectedValue = selectedRequestStatusFilter,
                                onSelect = { selectedRequestStatusFilter = it },
                                testTag = "admin_req_filter_dropdown"
                            )
                        }
                    }

                    item(key = "req_general_accordion") {
                        var showGeneralRequests by remember { mutableStateOf(true) }
                        MokAdminAccordionSection(
                            title = "پیام‌ها و درخواست‌های عمومی / طرح‌ها",
                            subtitle = "برای مشاهده جزئیات کامل و تصمیم‌گیری، روی هر ردیف بزنید",
                            expanded = showGeneralRequests,
                            onToggle = { showGeneralRequests = !showGeneralRequests },
                            icon = Icons.Default.Inbox,
                            countBadge = filteredRequests.size,
                            alertBadgeCount = newCount,
                            headerTag = "admin_req_general_accordion_header",
                            contentPaddingDp = 0
                        ) {
                            if (filteredRequests.isEmpty()) {
                                Text(
                                    text = if (scopedRequests.isEmpty()) "هنوز پیام یا درخواستی ثبت نشده است."
                                    else "درخواستی با وضعیت انتخاب‌شده یافت نشد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MokAdminPalette.TextMuted,
                                    modifier = Modifier.padding(14.dp)
                                )
                            } else {
                                CompactRequestsListHeader()
                                filteredRequests.forEachIndexed { idx, req ->
                                    CompactAdminRequestRow(
                                        applicantName = req.userName,
                                        phoneNumber = req.phone,
                                        statusLabel = UserRequestStatus.labelFa(req.status),
                                        rawStatus = req.status,
                                        zebraAlt = idx % 2 == 1,
                                        onClick = { reviewingRequest = req },
                                        modifier = Modifier.testTag("admin_req_row_${req.id.trim().ifBlank { idx.toString() }}")
                                    )
                                }
                            }
                        }
                    }

                    item(key = "req_smart_accordion") {
                        var showSmartRequests by remember { mutableStateOf(false) }
                        val newSmartCount = smartMembershipRequests.count { it.status.equals(UserRequestStatus.NEW, true) }
                        MokAdminAccordionSection(
                            title = "پروفایل‌های هوشمند عضویت تشکل‌ها",
                            subtitle = "فهرست فشرده پرونده‌های عضویت هوشمند",
                            expanded = showSmartRequests,
                            onToggle = { showSmartRequests = !showSmartRequests },
                            icon = Icons.Default.Groups,
                            countBadge = smartMembershipRequests.size,
                            alertBadgeCount = newSmartCount,
                            headerTag = "admin_smart_membership_section_header",
                            contentPaddingDp = 0
                        ) {
                            if (smartMembershipRequests.isEmpty()) {
                                Text(
                                    text = "هنوز پروفایل هوشمند عضویتی ثبت نشده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MokAdminPalette.TextMuted,
                                    modifier = Modifier.padding(14.dp)
                                )
                            } else {
                                CompactRequestsListHeader()
                                smartMembershipRequests.forEachIndexed { idx, req ->
                                    CompactAdminRequestRow(
                                        applicantName = req.userName,
                                        phoneNumber = req.phone,
                                        statusLabel = UserRequestStatus.labelFa(req.status),
                                        rawStatus = req.status,
                                        zebraAlt = idx % 2 == 1,
                                        onClick = { reviewingRequest = req },
                                        modifier = Modifier.testTag("admin_smart_mem_card_${req.id}")
                                    )
                                }
                            }
                        }
                    }

                    item(key = "req_org_memberships_accordion") {
                        var showOrgMemberships by remember { mutableStateOf(false) }
                        MokAdminAccordionSection(
                            title = "درخواست‌های عضویت در تشکل‌ها",
                            subtitle = "بررسی درخواست‌های عضویت مستقیم در تشکل‌های MOK",
                            expanded = showOrgMemberships,
                            onToggle = { showOrgMemberships = !showOrgMemberships },
                            icon = Icons.Default.AccountTree,
                            countBadge = scopedOrgMemberships.size,
                            alertBadgeCount = pendingOrgMemCount,
                            headerTag = "admin_org_memberships_accordion_header",
                            contentPaddingDp = 0
                        ) {
                            if (scopedOrgMemberships.isEmpty()) {
                                Text(
                                    text = "درخواست عضویتی در تشکل‌ها ثبت نشده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MokAdminPalette.TextMuted,
                                    modifier = Modifier.padding(14.dp)
                                )
                            } else {
                                CompactRequestsListHeader()
                                scopedOrgMemberships.forEachIndexed { idx, mem ->
                                    val matchedUser = managedUsers.firstOrNull {
                                        it.id == mem.userId || (mem.userPhone.isNotBlank() && it.phone == mem.userPhone)
                                    }
                                    val applicantName = mem.userName.ifBlank { matchedUser?.name.orEmpty() }.ifBlank { mem.userId }
                                    val phone = mem.userPhone.ifBlank { matchedUser?.phone.orEmpty() }
                                    CompactAdminRequestRow(
                                        applicantName = applicantName,
                                        phoneNumber = phone,
                                        statusLabel = OrganizationMembershipStatus.labelFa(mem.status),
                                        rawStatus = mem.status,
                                        zebraAlt = idx % 2 == 1,
                                        onClick = { reviewingOrgMembership = mem },
                                        modifier = Modifier.testTag("admin_org_mem_row_${mem.id}")
                                    )
                                }
                            }
                        }
                    }
                }
                "SECTION_MEMBERSHIPS" -> if (isOwnerOrAdmin || hasPerm("REQUESTS") || hasPerm("PAGES")) {
                    sectionMembershipManagementSection(
                        memberships = sectionMemberships,
                        counts = sectionMembershipCounts,
                        auditLogs = sectionMembershipAuditLogs,
                        selectedSectionFilter = sectionFilter,
                        onSelectSectionFilter = { sectionFilter = it },
                        searchQuery = sectionSearchQuery,
                        onSearchQueryChange = { sectionSearchQuery = it },
                        activeSubTab = sectionSubTab,
                        onSelectSubTab = { sectionSubTab = it },
                        showSuspendedList = showSuspendedSections,
                        onToggleSuspendedList = { showSuspendedSections = !showSuspendedSections },
                        onRefresh = {
                            viewModel.refreshSectionMemberships()
                            viewModel.refreshSectionMembershipAuditLogs()
                            viewModel.refreshUnifiedAdminCenter()
                        },
                        onPerformAction = { item, action, note ->
                            viewModel.performSectionMembershipAction(
                                membershipId = item.id,
                                action = action,
                                adminNote = note
                            )
                        },
                        hierarchicalNodes = hierarchicalFilterTree,
                        selectedHierarchyKey = unifiedMembershipsQuery.filterKey,
                        onSelectHierarchyKey = { newKey ->
                            viewModel.updateUnifiedMembershipsQuery { q -> q.copy(filterKey = newKey, page = 1) }
                        },
                        unifiedRows = unifiedMembershipRows,
                        structures = unifiedStructures,
                        onRenewMembership = { row, days, reason ->
                            viewModel.renewSectionMembership(row.id, days, reason, row.version)
                        },
                        onOpenDossier = { row -> viewModel.loadMembershipDossier(row.id) },
                        onBulkAction = { ids, action, note ->
                            viewModel.performBulkSectionMembershipAction(ids, action, note)
                        },
                        onExportCsv = {
                            viewModel.exportUnifiedMembershipsCsvContent { res ->
                                res.onSuccess { csv ->
                                    MembershipCsvExporter.exportToCacheAndShareIntent(context, csv).onSuccess { intent ->
                                        runCatching { context.startActivity(intent) }
                                    }
                                }
                            }
                        },
                        onOpenUserCrmProfile = { selectedSectionKey = "MEMBERS_CRM" },
                        selectedDossier = selectedMembershipDossier,
                        dossierLoading = dossierLoading,
                        onDismissDossier = { viewModel.clearMembershipDossier() }
                    )
                }
                "CONTACT" -> if (isOwnerOrAdmin) {
                    item { ContactSettingsEditorCard(current = contactSettings, onSave = { viewModel.saveContactSettings(it) }) }
                }
                "SECURITY_USERS" -> if (isOwnerOrAdmin || hasPerm("USERS")) {
                    adminSecurityAndUsersSection(
                        portalSession = portalSession,
                        adminSession = adminSession,
                        backendAdmins = backendAdmins,
                        organizations = organizations,
                        managedUsers = managedUsers,
                        auditLogs = adminAuditLogs,
                        onLogoutAllSessions = { viewModel.logoutAllSessions() },
                        onSignOutAdmin = onSignOutAdmin,
                        onRefreshAdmins = { viewModel.refreshBackendAdmins() },
                        onOpenAddAdminDialog = { showAddAdminDialog = true },
                        onOpenOwnProfileEdit = { showOwnAdminProfileDialog = true },
                        onEditBackendAdmin = { editingAdminAccount = it },
                        onRevokeOrRestoreAdmin = { acc, revoke ->
                            viewModel.setTargetAdminAccountStatus(
                                targetUsername = acc.targetIdentifier,
                                action = if (revoke) "DEACTIVATE" else "ACTIVATE"
                            )
                        },
                        onRemoveBackendAdmin = { removingAdminAccount = it },
                        onUpdateBackendAdminRole = { targetUsername, newRole, perms, managedOrgId, displayTitle ->
                            viewModel.updateBackendAdminRole(
                                targetUsername = targetUsername,
                                newRole = newRole,
                                permissions = perms,
                                managedOrganizationId = managedOrgId,
                                displayTitle = displayTitle
                            )
                        },
                        onUpdateManagedUser = { userId, newRole, managedOrgId, isRevoked ->
                            viewModel.updateUserRoleAndAngels(
                                targetUserId = userId,
                                newRole = newRole,
                                managedOrganizationId = managedOrgId,
                                isRevoked = isRevoked
                            )
                        },
                        onRefreshAuditLogs = { viewModel.refreshAdminAuditLogs() },
                        identityChangeRequests = identityChangeRequests,
                        recoveryAuditLogs = recoveryAuditLogs,
                        onReviewIdentityChangeRequest = { reqId, approve, note ->
                            viewModel.reviewIdentityChangeRequest(reqId, approve, note)
                        },
                        onRefreshRecoveryAdminData = { viewModel.refreshRecoveryAdminData() },
                        isAdminMutationInProgress = isAdminMutationInProgress,
                        onViewAdminDetails = { acc ->
                            viewingDetailsAdmin = acc
                            viewModel.clearSelectedAdminDetails()
                            viewModel.loadAdminDetails(acc.targetIdentifier)
                        },
                        onOpenResetPassword = { resetPasswordAdmin = it },
                        onSuspendOrRestoreAdmin = { acc, suspend ->
                            suspendActionState = acc to suspend
                        }
                    )
                }
            }
            }
        }
    }

    if (showAddAdminDialog) {
        AddBackendAdminDialog(
            creatorRole = portalSession.role,
            organizations = organizations,
            creatorTierRank = portalSession.resolvedAdminTierRank,
            isSubmitting = isAdminMutationInProgress,
            onDismiss = { showAddAdminDialog = false }
        ) { user, pass, role, perms, managedOrgId, profile ->
            viewModel.createBackendAdmin(
                username = user,
                password = pass,
                role = role,
                permissions = perms,
                managedOrganizationId = managedOrgId,
                displayTitle = profile.displayTitle,
                firstName = profile.firstName,
                lastName = profile.lastName,
                phone = profile.phone,
                membershipCategory = profile.membershipCategory,
                userLevel = profile.userLevel,
                membershipStatus = profile.membershipStatus,
                notes = profile.notes
            )
        }
    }
    editingAdminAccount?.let { targetAcc ->
        EditBackendAdminDialog(
            account = targetAcc,
            creatorRole = portalSession.role,
            organizations = organizations,
            creatorTierRank = portalSession.resolvedAdminTierRank,
            isSubmitting = isAdminMutationInProgress,
            onDismiss = { editingAdminAccount = null },
            onRequestRemove = { removingAdminAccount = it },
            onSave = { username, newRole, perms, managedOrgId, isRevoked, profile ->
                viewModel.updateBackendAdminRole(
                    targetUsername = username,
                    newRole = newRole,
                    permissions = perms,
                    managedOrganizationId = managedOrgId,
                    displayTitle = profile.displayTitle,
                    isRevoked = isRevoked,
                    firstName = profile.firstName,
                    lastName = profile.lastName,
                    phone = profile.phone,
                    membershipCategory = profile.membershipCategory,
                    userLevel = profile.userLevel,
                    membershipStatus = profile.membershipStatus,
                    notes = profile.notes,
                    newUsername = profile.newUsername.ifBlank { null },
                    accountStatus = profile.membershipStatus.ifBlank { null }
                )
            }
        )
    }
    removingAdminAccount?.let { targetAcc ->
        ConfirmRemoveAdminDialog(
            account = targetAcc,
            isSubmitting = isAdminMutationInProgress,
            onDismiss = { removingAdminAccount = null },
            onConfirmWithMode = { mode ->
                viewModel.removeBackendAdmin(
                    targetUsername = targetAcc.targetIdentifier,
                    preserveUserAccount = mode == "REMOVE",
                    mode = mode,
                    targetId = targetAcc.id
                )
            }
        )
    }
    viewingDetailsAdmin?.let { targetAcc ->
        AdminAccountDetailsDialog(
            payload = selectedAdminDetails?.takeIf {
                it.admin.matchesIdentifier(targetAcc.targetIdentifier) ||
                    it.admin.username.equals(targetAcc.username, ignoreCase = true) ||
                    (targetAcc.id.isNotBlank() && it.admin.id == targetAcc.id)
            },
            fallbackAccount = targetAcc,
            isLoading = adminDetailsLoading,
            organizations = organizations,
            onDismiss = {
                viewingDetailsAdmin = null
                viewModel.clearSelectedAdminDetails()
            }
        )
    }
    resetPasswordAdmin?.let { targetAcc ->
        ResetAdminPasswordDialog(
            account = targetAcc,
            isSubmitting = isAdminMutationInProgress,
            onDismiss = { resetPasswordAdmin = null },
            onSubmit = { newPassword, confirmPassword, requireChange ->
                viewModel.resetTargetAdminPassword(
                    targetUsername = targetAcc.targetIdentifier,
                    newPassword = newPassword,
                    confirmPassword = confirmPassword,
                    requirePasswordChange = requireChange
                )
            }
        )
    }
    suspendActionState?.let { (targetAcc, suspend) ->
        ConfirmSuspendAdminDialog(
            account = targetAcc,
            suspend = suspend,
            isSubmitting = isAdminMutationInProgress,
            onDismiss = { suspendActionState = null },
            onConfirm = { reason ->
                viewModel.setTargetAdminAccountStatus(
                    targetUsername = targetAcc.targetIdentifier,
                    action = if (suspend) "SUSPEND" else "ACTIVATE",
                    reason = reason
                )
            }
        )
    }
    if (showOwnAdminProfileDialog) {
        val ownRecord = backendAdmins.firstOrNull {
            it.username.equals(portalSession.username, ignoreCase = true)
        }
        OwnAdminProfileDialog(
            session = portalSession,
            existingRecord = ownRecord,
            onDismiss = { showOwnAdminProfileDialog = false },
            onSave = { profile ->
                viewModel.updateOwnAdminProfile(
                    displayTitle = profile.displayTitle,
                    firstName = profile.firstName,
                    lastName = profile.lastName,
                    phone = profile.phone,
                    membershipCategory = profile.membershipCategory
                )
            }
        )
    }
    viewingTicketState?.let { (selectedTicket, startInEdit) ->
        val freshTicket = supportTickets.firstOrNull { it.id == selectedTicket.id } ?: selectedTicket
        val canManageTickets = isOwner || hasPerm("REQUESTS")
        AdminTicketQuickDetailDialog(
            ticket = freshTicket,
            messages = ticketMessages.filter { it.ticketId == freshTicket.id },
            startInEditMode = startInEdit,
            canEdit = canManageTickets,
            canDelete = canManageTickets,
            isDeleting = freshTicket.id in deletingTicketIds,
            authToken = portalSession.token,
            onDismiss = { viewingTicketState = null },
            onSaveEdit = { subject, category, status, priority ->
                viewModel.updateSupportTicket(
                    ticketId = freshTicket.id,
                    status = status,
                    priority = priority,
                    category = category,
                    subject = subject
                )
            },
            onDelete = { pendingDeleteTicket = freshTicket }
        )
    }
    viewingNotification?.let { selectedNotif ->
        val freshNotif = notifications.firstOrNull { it.id == selectedNotif.id } ?: selectedNotif
        val canManageNotifications = isOwner || hasPerm("PAGES")
        AdminNotificationDetailDialog(
            notification = freshNotif,
            canEdit = canManageNotifications,
            canDelete = canManageNotifications,
            isDeleting = freshNotif.id in deletingNotificationIds,
            onDismiss = { viewingNotification = null },
            onEdit = {
                editingNotification = freshNotif
                viewingNotification = null
            },
            onDelete = { pendingDeleteNotification = freshNotif }
        )
    }
    pendingDeleteTicket?.let { ticket ->
        AdminItemDeleteConfirmDialog(
            title = "حذف تیکت",
            itemLabel = ticket.subject.ifBlank { ticket.ticketCode.ifBlank { ticket.id } },
            isDeleting = ticket.id in deletingTicketIds,
            onDismiss = { pendingDeleteTicket = null },
            onConfirm = {
                viewModel.deleteSupportTicket(
                    ticketId = ticket.id,
                    onSuccess = {
                        if (viewingTicketState?.first?.id == ticket.id) viewingTicketState = null
                    },
                    onComplete = { pendingDeleteTicket = null }
                )
            }
        )
    }
    pendingDeleteNotification?.let { notif ->
        AdminItemDeleteConfirmDialog(
            title = "حذف اعلان",
            itemLabel = notif.title.ifBlank { notif.id },
            confirmMessage = ADMIN_NOTIFICATION_DELETE_CONFIRM_MESSAGE,
            isDeleting = notif.id in deletingNotificationIds,
            onDismiss = { pendingDeleteNotification = null },
            onConfirm = {
                viewModel.deleteNotification(
                    notificationId = notif.id,
                    onSuccess = {
                        if (editingNotification?.id == notif.id) editingNotification = null
                        if (viewingNotification?.id == notif.id) viewingNotification = null
                    },
                    onComplete = { pendingDeleteNotification = null }
                )
            }
        )
    }
    if (showTimerDialog) {
        ExtendedTimerEditDialog(
            initial = editingTimer,
            events = events,
            onDismiss = { showTimerDialog = false },
            onSave = { viewModel.saveEventTimer(it) },
            campaigns = campaigns
        )
    }
    if (showChairDialog) {
        FreeThinkingChairEditDialog(
            initial = editingChair,
            organizations = organizations,
            lockedOrganizationId = scopedOrgId,
            onUploadSpeakerPhoto = { fname, bytes, mime, fallback, cb ->
                viewModel.uploadEventPosterBytes(
                    editingChair?.id?.ifBlank { "chair_sp" } ?: "chair_sp",
                    fname,
                    bytes,
                    mime,
                    fallback,
                    cb
                )
            },
            onDismiss = { showChairDialog = false },
            onSave = { viewModel.saveFreeThinkingChair(it) }
        )
    }
    if (showPageDialog) PageEditDialog(
        initial = editingPage,
        categories = categories,
        onDismiss = { showPageDialog = false },
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.savePage(it) }
    if (showCategoryDialog) CategoryEditDialog(
        initial = editingCategory,
        onDismiss = { showCategoryDialog = false },
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.saveCategory(it) }
    if (showMediaDialog) MediaEditDialog(
        initial = editingMedia,
        onDismiss = { showMediaDialog = false },
        categories = categories,
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.saveMedia(it) }
    if (showProductDialog) ProductEditDialog(
        initial = editingProduct,
        onDismiss = { showProductDialog = false },
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.saveProduct(it) }
    AdminCmsStudioDialogs(
        state = cmsStudioState,
        config = cmsConfig,
        onSaveConfig = { updated -> viewModel.saveCmsConfig(updated) },
        onResetAll = { viewModel.resetCmsConfig() }
    )
    AdminAppStructureDialogs(
        uiState = appStructureUiState,
        state = adminAppStructure,
        onUpsertNode = { node -> viewModel.upsertAppStructureNode(node) },
        onPublish = { note -> viewModel.publishAppStructure(note) },
        onRollback = { version -> viewModel.rollbackAppStructure(version) }
    )
    if (showEventDialog) {
        val existingLinkedTimer = editingEvent?.let { target ->
            eventTimers.firstOrNull { it.eventId == target.id }
        }
        FullEventEditDialog(
            initial = editingEvent,
            initialLinkedTimer = existingLinkedTimer,
            categories = eventCategories,
            organizations = scopedOrganizations,
            onUploadPosterBytes = { eid, fname, bytes, mime, fallback, cb ->
                viewModel.uploadEventPosterBytes(eid, fname, bytes, mime, fallback, cb)
            },
            onUploadMedia = viewModel::uploadMediaWithResult,
            onDeleteMedia = viewModel::deleteUploadedMediaFile,
            onDismiss = { showEventDialog = false },
            onSave = { ev, linkedTimer ->
                viewModel.saveEventWithOptionalCountdown(ev, linkedTimer)
            }
        )
    }
    if (showWorkshopDialog) WorkshopEditDialog(
        initial = editingWorkshop,
        onDismiss = { showWorkshopDialog = false },
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.saveWorkshop(it) }
    if (showArtistDialog) {
        val instCats = categories.filter { it.sectionType == "HOME_INSTRUMENT" }.ifEmpty { SeedData.homeInstrumentCategories }
        ArtistEditDialog(
            initial = editingArtist,
            instrumentCategories = instCats,
            onDismiss = { showArtistDialog = false },
            onUploadMedia = viewModel::uploadMediaWithResult,
            onDeleteMedia = viewModel::deleteUploadedMediaFile
        ) { viewModel.saveArtist(it) }
    }
    if (showVenueDialog) VenueEditDialog(
        initial = editingVenue,
        onDismiss = { showVenueDialog = false },
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.saveVenue(it) }
    if (showStoreDialog) StoreEditDialog(
        initial = editingStore,
        onDismiss = { showStoreDialog = false },
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.saveStore(it) }
    if (showCampaignDialog) CampaignEditDialog(
        initial = editingCampaign,
        onDismiss = { showCampaignDialog = false },
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.saveCampaign(it) }
    if (showLinkDialog) ExternalLinkEditDialog(editingLink, { showLinkDialog = false }) { viewModel.saveExternalLink(it) }
    if (showOrgDialog) OrganizationEditDialog(editingOrg, { showOrgDialog = false }) { viewModel.saveOrganization(it) }
    if (showFloorDialog) FloorEditDialog(editingFloor, { showFloorDialog = false }) { viewModel.saveFloor(it) }
    editingPos?.let { pos -> PositionEditDialog(pos, { editingPos = null }) { viewModel.savePositionConfig(it) } }
    if (showSocialDialog) SocialLinkEditDialog(editingSocial, { showSocialDialog = false }) { viewModel.saveSocialLink(it) }
    if (showNewsDialog) NewsPostEditDialog(
        initial = editingNews,
        onDismiss = { showNewsDialog = false },
        onUploadMedia = viewModel::uploadMediaWithResult,
        onDeleteMedia = viewModel::deleteUploadedMediaFile
    ) { viewModel.saveNewsPost(it) }
    if (showNotableMemberDialog) {
        NotableMemberEditDialog(
            initial = editingNotableMember,
            onDismiss = { showNotableMemberDialog = false },
            onUploadPhoto = { fileName, bytes, mime, onUploaded ->
                viewModel.uploadNotableMemberPhoto(fileName, bytes, mime, onUploaded)
            },
            onSave = { viewModel.saveNotableMember(it) }
        )
    }
    houseClubDialogMode?.let { mode ->
        HouseOrClubEditDialog(
            initialHouse = editingHouse,
            initialClub = editingClub,
            isHouse = mode == "HOUSE",
            onDismiss = { houseClubDialogMode = null },
            onSaveHouse = { viewModel.saveHouse(it) },
            onSaveClub = { viewModel.saveClub(it) }
        )
    }
    if (showClubProgramDialog) {
        ClubPublicProgramEditDialog(
            initial = editingClubProgram,
            onDismiss = { showClubProgramDialog = false },
            onSave = { viewModel.saveClubPublicProgram(it) }
        )
    }
    reviewingRequest?.let { targetReq ->
        val matchedUser = managedUsers.firstOrNull {
            (targetReq.userId.isNotBlank() && it.id == targetReq.userId) ||
                (targetReq.phone.isNotBlank() && it.phone == targetReq.phone)
        }
        val previousRequests = scopedRequests
            .distinctByNormalizedId { it.id }
            .filter { other ->
                other.id != targetReq.id && (
                    (targetReq.userId.isNotBlank() && other.userId == targetReq.userId) ||
                        (targetReq.phone.isNotBlank() && other.phone == targetReq.phone)
                    )
            }
        AdminRequestDetailDialog(
            request = targetReq,
            matchedUser = matchedUser,
            previousRequests = previousRequests,
            onDismiss = { reviewingRequest = null },
            onSaveDecision = { status, reviewNotes, assignedTo ->
                viewModel.updateRequestStatus(
                    requestId = targetReq.id,
                    status = status,
                    reviewNotes = reviewNotes,
                    assignedTo = assignedTo
                )
            }
        )
    }
    reviewingOrgMembership?.let { targetMem ->
        val matchedUser = managedUsers.firstOrNull {
            it.id == targetMem.userId || (targetMem.userPhone.isNotBlank() && it.phone == targetMem.userPhone)
        }
        AdminOrgMembershipDetailDialog(
            membership = targetMem,
            organizations = organizations,
            matchedUser = matchedUser,
            onDismiss = { reviewingOrgMembership = null },
            onSelectStatus = { st ->
                viewModel.updateOrgMembershipStatus(targetMem.id, st)
            }
        )
    }

    AdminSpaceSubscriptionsDialogs(
        state = spaceSubsState,
        houses = houses,
        venues = venues,
        managedUsers = managedUsers,
        onSaveClubConfig = { viewModel.saveClubSubscriptionConfig(it) },
        onUpdateMembershipStatus = { id, status, note ->
            viewModel.updateSpaceMembershipStatus(id, status, note)
        },
        onGrantMembership = { type, id, title, uid, uname, phone, note ->
            viewModel.createOrActivateSpaceMembershipForUser(type, id, title, uid, uname, phone, note)
        },
        onUpdateExecRequestStatus = { reqId, st, note ->
            viewModel.updateClubExecutiveRequestStatus(reqId, st, note)
        },
        onSaveHallBanner = { viewModel.saveManagedHallBanner(it) },
        onUpdateExecRequestWorkflow = { reqId, st, note, trainingNote, hallAssignment, scheduledDate, equipmentNeeds ->
            viewModel.updateClubExecutionRequestWorkflow(
                requestId = reqId,
                status = st,
                adminNote = note,
                trainingSupportNote = trainingNote,
                hallAssignment = hallAssignment,
                scheduledDateTimeText = scheduledDate,
                equipmentNeeds = equipmentNeeds
            )
        },
        onPublishExecRequestVideo = { reqId, clubId, clubTitle, videoTitle, videoUrl, performersSummary, desc ->
            viewModel.publishClubExecutionVideoToArchive(
                requestId = reqId,
                clubId = clubId,
                clubTitle = clubTitle,
                videoTitle = videoTitle,
                videoUrl = videoUrl,
                performersSummary = performersSummary,
                description = desc
            )
        }
    )

    AdminChatOversightDialogs(
        state = chatOversightState,
        managedUsers = managedUsers,
        moderationState = chatModerationState,
        onSetUserBan = { rId, uid, uname, action, reason ->
            val isBan = action.equals("BAN", ignoreCase = true)
            val isMute = action.equals("MUTE", ignoreCase = true)
            viewModel.adminSetChatUserBan(rId, uid, uname, isBan, isMute, reason)
        },
        onManageMembers = { rId, addId, removeId ->
            viewModel.manageChatRoomMembers(rId, addId, removeId)
        }
    )
    }
}

@Composable
private fun AdminAddButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MokAdminPalette.Navy800,
            contentColor = MokAdminPalette.TextOnNavy
        )
    ) {
        Icon(Icons.Default.Add, contentDescription = null, tint = MokAdminPalette.TextOnNavy)
        Spacer(Modifier.width(6.dp))
        Text(label, fontWeight = FontWeight.Normal)
    }
}

private data class AdminGridTileSpec(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val badgeCount: Int = 0
)

@Composable
private fun AdminMenuGridTile(
    tile: AdminGridTileSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 82.dp)
            .testTag("admin_grid_tile_${tile.key}"),
        shape = RoundedCornerShape(8.dp),
        color = MokAdminPalette.SurfaceAlt,
        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            if (tile.badgeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MokAdminPalette.Danger,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = JalaliCalendar.toPersianDigits(tile.badgeCount.coerceAtMost(99).toString()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MokAdminPalette.TextOnNavy,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MokAdminPalette.Navy50),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = MokAdminPalette.Navy800,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MokAdminPalette.Navy900,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AdminItemRow(
    title: String,
    subtitle: String,
    onEdit: () -> Unit,
    useVisibilityEye: Boolean = false,
    isHidden: Boolean = false,
    actionTag: String = "",
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
        modifier = (if (isHidden) Modifier.alpha(0.55f) else Modifier).fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MokAdminPalette.Navy900,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MokAdminPalette.TextSecondary
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MokAdminPalette.Navy800)
            }
            IconButton(
                onClick = onDelete,
                modifier = if (actionTag.isNotBlank()) Modifier.testTag(actionTag) else Modifier
            ) {
                if (useVisibilityEye) {
                    Icon(
                        imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isHidden) "نمایان کردن" else "مخفی کردن",
                        tint = if (isHidden) MokAdminPalette.Danger else MokAdminPalette.Navy700
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف",
                        tint = MokAdminPalette.Danger
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactSettingsEditorCard(current: ContactSettings, onSave: (ContactSettings) -> Unit) {
    var academyName by remember(current) { mutableStateOf(current.academyName) }
    var teacherName by remember(current) { mutableStateOf(current.teacherName) }
    var primaryPhone by remember(current) { mutableStateOf(current.primaryPhone) }
    var supportText by remember(current) { mutableStateOf(current.supportText) }
    var workingHours by remember(current) { mutableStateOf(current.workingHours) }
    var address by remember(current) { mutableStateOf(current.address) }
    var socialLinks by remember(current) { mutableStateOf(current.socialLinks) }
    var aboutText by remember(current) { mutableStateOf(current.aboutText) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "تنظیمات مرکزی تماس MOK",
                style = MaterialTheme.typography.titleMedium,
                color = MokAdminPalette.Navy900,
                fontWeight = FontWeight.Normal
            )
            OutlinedTextField(value = academyName, onValueChange = { academyName = it }, label = { Text("نام پلتفرم") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = teacherName, onValueChange = { teacherName = it }, label = { Text("مسئول هماهنگی") }, modifier = Modifier.fillMaxWidth().testTag("admin_teacher_name_input"))
            OutlinedTextField(value = primaryPhone, onValueChange = { primaryPhone = it }, label = { Text("شماره تماس پشتیبانی") }, modifier = Modifier.fillMaxWidth().testTag("admin_phone_input"))
            OutlinedTextField(value = supportText, onValueChange = { supportText = it }, label = { Text("متن راهنمایی و پشتیبانی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = workingHours, onValueChange = { workingHours = it }, label = { Text("ساعات پاسخگویی") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("نشانی") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = socialLinks, onValueChange = { socialLinks = it }, label = { Text("یادداشت کانال‌های رسمی") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = aboutText, onValueChange = { aboutText = it }, label = { Text("معرفی MOK") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        ContactSettings(
                            id = "default",
                            academyName = academyName,
                            teacherName = teacherName,
                            primaryPhone = primaryPhone,
                            supportText = supportText,
                            aboutText = aboutText,
                            workingHours = workingHours,
                            address = address,
                            socialLinks = socialLinks
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MokAdminPalette.Navy800,
                    contentColor = MokAdminPalette.TextOnNavy
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_contact_button")
            ) { Text("ذخیره تنظیمات تماس", fontWeight = FontWeight.Normal) }
        }
    }
}
