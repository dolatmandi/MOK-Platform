package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AccessCheckResult
import com.example.data.model.Campaign
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.EventsRedesignSeedData
import com.example.data.model.InternalBanner
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MokEventKey
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.model.distinctByNormalizedId
import com.example.data.repository.MusicClinicDraft
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.MusicClinicCategorySpec
import com.example.data.model.MusicClinicProblemAxis
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.GlobalAdminDeleteConfirmDialog
import com.example.ui.components.InternalBannerStrip
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.SlimEventCountdownBar
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.programAccentForTab
import com.example.ui.theme.CampaignBlue
import com.example.ui.theme.CampaignDark
import com.example.ui.theme.CampaignGreen
import com.example.ui.theme.CampaignRed
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.PosterMediaValidator
import com.example.util.ServerClock
import com.example.util.UrlUtils

@Composable
fun ProgramsScreen(
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    campaigns: List<Campaign>,
    pages: List<CmsPage>,
    contactSettings: ContactSettings,
    currentUserName: String,
    isEditor: Boolean,
    onOpenCampaign: (String) -> Unit,
    onOpenInAppUrl: (String, String) -> Unit,
    onSubmitRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenCampaignsSection: () -> Unit = {},
    onOpenEventDetail: (String) -> Unit = {},
    onOpenWorkshopDetail: (String) -> Unit = {},
    onOpenTalentPlan: () -> Unit = {},
    onSubmitEventRegistration: (
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        participantRole: String,
        instrument: String
    ) -> Unit = { name, phone, type, title, desc, _, _ ->
        onSubmitRequest(name, phone, type, title, desc)
    },
    portalSession: PortalAuthSession = PortalAuthSession(),
    internalBanners: List<InternalBanner> = emptyList(),
    onOpenBannerRoute: (String) -> Unit = {},
    onOpenOunBaMan: () -> Unit = {},
    onSubmitWorkshopRegistration: (Workshop, userName: String, phone: String, details: String) -> Unit = { ws, name, phone, details ->
        onSubmitRequest(name, phone, "WORKSHOP", ws.title, details)
    },
    onSubmitCampaignRegistration: (Campaign, userName: String, phone: String, details: String) -> Unit = { camp, name, phone, details ->
        onSubmitRequest(name, phone, "CAMPAIGN", camp.title, details)
    },
    categories: List<CategoryNode> = emptyList(),
    venues: List<Venue> = emptyList(),
    onOpenClubs: () -> Unit = {},
    onOpenHouses: () -> Unit = {},
    onOpenPerformances: () -> Unit = {},
    onOpenAboutBtmo: () -> Unit = {},
    onOpenArcCoreSection: (String) -> Unit = {},
    onOpenArcSubsection: (String) -> Unit = {},
    onSubmitCampaignParticipation: (
        Campaign,
        userName: String,
        phone: String,
        details: String,
        instrument: String,
        participantRole: String
    ) -> Unit = { camp, name, phone, details, inst, role ->
        val merged = listOfNotNull(
            inst.takeIf { it.isNotBlank() }?.let { "ساز: $it" },
            role.takeIf { it.isNotBlank() }?.let { "پارت/نقش: $it" },
            details.takeIf { it.isNotBlank() }
        ).joinToString(" | ")
        onSubmitCampaignRegistration(camp, name, phone, merged)
    },
    initialTabIndex: Int = 0,
    musicClinicDraft: MusicClinicDraft = MusicClinicDraft(),
    onMusicClinicDraftChange: (MusicClinicDraft) -> Unit = {},
    onRequireAuth: (Int) -> Unit = {},
    onOpenMusicEducation: () -> Unit = {},
    eventTimers: List<EventCountdownTimer> = emptyList(),
    onOpenChairs: () -> Unit = {},
    eventCategories: List<EventCategory> = SeedData.defaultEventCategories,
    clinicProblems: List<MusicClinicProblemAxis> = SeedData.defaultMusicClinicProblems,
    eventBannerConfigs: List<EventBannerConfig> = EventsRedesignSeedData.defaultBannerConfigs,
    eventCalendarEntries: List<EventCalendarEntry> = EventsRedesignSeedData.defaultCalendarEntries,
    ounBaManNeeds: List<OunBaManNeedItem> = EventsRedesignSeedData.defaultOunBaManNeeds,
    eventRegistrations: List<EventRegistrationApplication> = emptyList(),
    onOpenSixEvent: (MokEventKey) -> Unit = { key ->
        when (key) {
            MokEventKey.FREE_THINKING_CHAIRS -> onOpenChairs()
            MokEventKey.OUN_BA_MAN -> onOpenOunBaMan()
            else -> onOpenArcSubsection(key.key)
        }
    },
    onSubmitClinicRequestStructured: ((
        userName: String,
        phone: String,
        targetTitle: String,
        description: String,
        instrument: String,
        onComplete: (Result<Unit>) -> Unit
    ) -> Unit)? = null,
    organizations: List<OrganizationItem> = emptyList(),
    onUploadEventPosterBytes: ((eventId: String, fileName: String, bytes: ByteArray, mime: String, localFallbackUrl: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    onSaveEventWithCountdown: ((MusicEvent, EventCountdownTimer?) -> Unit)? = null,
    onSaveEvent: ((MusicEvent) -> Unit)? = null,
    onDeleteEvent: ((String) -> Unit)? = null,
    onSaveWorkshop: ((Workshop) -> Unit)? = null,
    onDeleteWorkshop: ((String) -> Unit)? = null
) {
    // 4 Programs Categories: رویدادها، کارگاه‌ها، ART MUSIC، کلینیک موزیک
    val tabs = listOf(
        "۱. رویدادها",
        "۲. کارگاه‌ها",
        "۳. آرک موزیک",
        "۴. کلینیک موزیک"
    )
    var selectedTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, tabs.lastIndex)) }
    var freeOnlyFilter by remember { mutableStateOf<Boolean?>(null) }
    var eventDialogTarget by remember { mutableStateOf<Pair<MusicEvent, String>?>(null) }
    var workshopDialogTarget by remember { mutableStateOf<Workshop?>(null) }
    var campaignDialogTarget by remember { mutableStateOf<Campaign?>(null) }
    var accessDeniedNotice by remember { mutableStateOf<String?>(null) }
    var editingEventDialog by remember { mutableStateOf<Pair<Boolean, MusicEvent?>>(false to null) }
    var deletingEventTarget by remember { mutableStateOf<MusicEvent?>(null) }
    var editingWorkshopDialog by remember { mutableStateOf<Pair<Boolean, Workshop?>>(false to null) }
    var deletingWorkshopTarget by remember { mutableStateOf<Workshop?>(null) }

    val canManageEventsOrWorkshops = portalSession.isAdminSession && (
        portalSession.hasPermission("EVENTS") ||
            portalSession.hasPermission("EVENTS_CREATE") ||
            portalSession.hasPermission("EVENTS_EDIT")
        )
    val canDeleteEventsOrWorkshops = portalSession.isAdminSession && (
        portalSession.hasPermission("EVENTS") ||
            portalSession.hasPermission("EVENTS_DELETE")
        )
    val uniqueEvents = remember(events, isEditor) {
        events.distinctByNormalizedId { it.id }
            .filter { isEditor || it.isVisibleToPublic() }
            .sortedWith(compareBy<MusicEvent>({ it.priorityOrder }, { it.startEpochMs.takeIf { s -> s > 0L } ?: Long.MAX_VALUE }))
    }
    val uniqueWorkshops = remember(workshops) { workshops.distinctByNormalizedId { it.id } }
    val filteredWorkshops = remember(uniqueWorkshops, freeOnlyFilter) {
        uniqueWorkshops.filter { freeOnlyFilter == null || it.free == freeOnlyFilter }
    }
    val uniqueCampaigns = remember(campaigns) { campaigns.distinctByNormalizedId { it.id } }
    val filteredProgramBanners = remember(internalBanners) {
        internalBanners.filterNot { banner ->
            banner.id == "banner_kermanshah_nights" ||
                banner.title.contains("فراخوان شب‌های موسیقی") ||
                banner.title.contains("شب‌های موسیقی کرمانشاه") ||
                banner.subtitle.contains("شب‌های موسیقی کرمانشاه")
        }
    }
    val tabAccent = programAccentForTab(selectedTab)
    val listState = rememberLazyListState()
    LaunchedEffect(selectedTab) {
        listState.scrollToItem(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = tabAccent,
            contentColor = GoldLight,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        MokText(
                            text = title,
                            color = if (selectedTab == idx) GoldLight else WarmWhite.copy(alpha = 0.80f),
                            fontWeight = if (selectedTab == idx) FontWeight.Normal else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("programs_tab_$idx")
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("programs_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredProgramBanners.isNotEmpty()) {
                item {
                    InternalBannerStrip(
                        banners = filteredProgramBanners,
                        placement = "PROGRAMS",
                        onOpenBannerRoute = onOpenBannerRoute
                    )
                }
            }

            when (selectedTab) {
                // Tab 0: Events (Six Core Redesigned Events + Legacy Event Cards)
                0 -> {
                    eventsHubSectionItems(
                        bannerConfigs = eventBannerConfigs,
                        calendarEntries = eventCalendarEntries,
                        ounBaManNeeds = ounBaManNeeds,
                        eventRegistrations = eventRegistrations,
                        uniqueEvents = uniqueEvents,
                        eventCategories = eventCategories,
                        isEditor = isEditor,
                        onOpenSixEvent = onOpenSixEvent,
                        onOpenEventDetail = onOpenEventDetail,
                        onOpenEventDialog = { ev -> eventDialogTarget = ev to "REGISTRATION" },
                        onOpenInAppUrl = onOpenInAppUrl,
                        onOpenArcSubsection = onOpenArcSubsection,
                        onOpenOunBaMan = onOpenOunBaMan,
                        onOpenChairs = onOpenChairs,
                        onOpenAdmin = onOpenAdmin,
                        onOpenContact = onOpenContact,
                        portalSession = portalSession,
                        onOpenEditEvent = if (onSaveEventWithCountdown != null || onSaveEvent != null) {
                            { ev -> editingEventDialog = true to ev }
                        } else null,
                        onRequestDeleteEvent = if (onDeleteEvent != null) {
                            { ev -> deletingEventTarget = ev }
                        } else null
                    )
                }

                // Tab 1: Workshops (Public vs Exclusive filters + access-guarded registration)
                1 -> {
                    item {
                        BetmoSectionHeroCard(
                            accentColor = ClassicalNavy,
                            backgroundImageRes = R.drawable.img_workshop_studio_1796895864516
                        ) {
                            BetmoAccentBadge(text = "آموزش و مسترکلاس", accentColor = ClassicalNavy)
                            MokText(
                                text = "کارگاه‌های موسیقی (عمومی و اختصاصی)",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "کارگاه‌های عمومی برای عموم علاقه‌مندان و کارگاه‌های اختصاصی ویژه اعضای واجد شرایط.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite.copy(alpha = 0.90f)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = freeOnlyFilter == null,
                                onClick = { freeOnlyFilter = null },
                                label = { MokText("همه") },
                                modifier = Modifier.testTag("ws_filter_all")
                            )
                            FilterChip(
                                selected = freeOnlyFilter == true,
                                onClick = { freeOnlyFilter = true },
                                label = { MokText("کارگاه‌های عمومی") },
                                modifier = Modifier.testTag("ws_filter_free")
                            )
                            FilterChip(
                                selected = freeOnlyFilter == false,
                                onClick = { freeOnlyFilter = false },
                                label = { MokText("کارگاه‌های اختصاصی") },
                                modifier = Modifier.testTag("ws_filter_paid")
                            )
                        }
                    }
                    if (canManageEventsOrWorkshops && onSaveWorkshop != null) {
                        item(key = "ws_admin_add_banner") {
                            GlobalAdminAddButton(
                                label = "مدیریت سریع کارگاه‌های آموزشی",
                                testTagName = "programs_admin_add_workshop_btn",
                                onClick = { editingWorkshopDialog = true to null }
                            )
                        }
                    }
                    if (filteredWorkshops.isEmpty()) {
                        item {
                            BetmoEmptyStateCard(
                                title = "کارگاهی در این دسته ثبت نشده است",
                                subtitle = "کارگاه‌های عمومی و اختصاصی توسط مدیر مجموعه از پنل مدیریت اضافه می‌شوند.",
                                isEditor = isEditor,
                                onOpenAdmin = onOpenAdmin,
                                onContactSupport = onOpenContact
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = filteredWorkshops,
                            key = { idx, ws -> "prog_ws_${ws.id.trim().ifBlank { idx.toString() }}" }
                        ) { idx, ws ->
                            StaggeredLuxuryReveal(index = idx) {
                                BetmoLuxuryGlassCard(
                                    modifier = Modifier.testTag("workshop_card_${ws.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    borderStroke = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.28f)),
                                    onClick = { onOpenWorkshopDetail(ws.id) }
                                ) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(56.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                color = LuxuryBlack,
                                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
                                            ) {
                                                if (ws.imageUrl.isNotBlank() && PosterMediaValidator.isSafePosterUrl(ws.imageUrl)) {
                                                    AsyncImage(
                                                        model = ws.imageUrl,
                                                        contentDescription = ws.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.img_workshop_studio_1796895864516),
                                                        contentDescription = ws.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            MokText(
                                                text = ws.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Normal,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (ws.free) CampaignGreen.copy(alpha = 0.14f) else GoldAccent.copy(alpha = 0.25f)
                                            ) {
                                                MokText(
                                                    text = ws.displayTypeOrPriceLabel(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (ws.free) CampaignGreen else DarkBrown,
                                                    fontWeight = FontWeight.Normal,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (ws.instructor.isNotBlank()) MokText("مدرس: ${ws.instructor}", style = MaterialTheme.typography.bodySmall, color = ClassicalNavy, fontWeight = FontWeight.Normal)
                                        if (ws.dateText.isNotBlank() || ws.timeText.isNotBlank()) MokText("زمان: ${ws.dateText} ${ws.timeText}".trim(), style = MaterialTheme.typography.bodySmall)
                                        if (ws.location.isNotBlank()) MokText("محل برگزاری: ${ws.location}", style = MaterialTheme.typography.bodySmall)
                                        if (ws.conditions.isNotBlank()) MokText("شرایط شرکت: ${ws.conditions}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                                        if (ws.description.isNotBlank()) MokText(ws.description, style = MaterialTheme.typography.bodyMedium)

                                        LuxuryGoldButton(
                                            onClick = {
                                                when (val access = MokAccessPolicy.canJoinWorkshop(portalSession, ws)) {
                                                    AccessCheckResult.Allowed -> workshopDialogTarget = ws
                                                    is AccessCheckResult.Denied -> accessDeniedNotice = access.message
                                                }
                                            },
                                            darkStyle = true,
                                            modifier = Modifier.fillMaxWidth().testTag("ws_register_btn_${ws.id}")
                                        ) {
                                            MokText("ثبت‌نام در کارگاه", fontWeight = FontWeight.Normal)
                                        }
                                        if (ws.registrationLink.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { onOpenInAppUrl("ثبت‌نام ${ws.title}", ws.registrationLink) },
                                                border = BorderStroke(1.dp, DeepGold),
                                                modifier = Modifier.fillMaxWidth().height(46.dp)
                                            ) {
                                                MokText("لینک ثبت‌نام تکمیلی", color = TextPrimary)
                                            }
                                        }
                                        if (canManageEventsOrWorkshops && onSaveWorkshop != null) {
                                            GlobalAdminCardActionsRow(
                                                onEdit = { editingWorkshopDialog = true to ws },
                                                onDelete = if (canDeleteEventsOrWorkshops && onDeleteWorkshop != null) {
                                                    { deletingWorkshopTarget = ws }
                                                } else null,
                                                editTag = "programs_admin_edit_workshop_${ws.id}",
                                                deleteTag = "programs_admin_delete_workshop_${ws.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tab 2: ART MUSIC inside Programs
                2 -> {
                    item {
                        ArkMusicProgramContent(
                            categories = categories,
                            events = uniqueEvents,
                            currentUserName = currentUserName,
                            defaultPhone = portalSession.phone,
                            onSubmitRequest = onSubmitRequest,
                            onOpenSubsection = onOpenArcSubsection,
                            onOpenCoreSection = onOpenArcCoreSection,
                            onOpenTalentPlan = onOpenTalentPlan,
                            onOpenWorkshops = { selectedTab = 1 },
                            onOpenAboutBtmo = onOpenAboutBtmo,
                            onOpenPerformances = onOpenPerformances,
                            onOpenClubs = onOpenClubs,
                            onOpenHouses = onOpenHouses,
                            showSubsections = true,
                            onOpenMusicEducation = onOpenMusicEducation,
                            onOpenMusicNights = { onOpenSixEvent(MokEventKey.MUSIC_NIGHTS) }
                        )
                    }
                }

                // Tab 3: Music Clinic (کلینیک موزیک)
                3 -> {
                    item {
                        MusicClinicContent(
                            currentUserName = currentUserName,
                            clinicProblems = clinicProblems,
                            clinicDraft = musicClinicDraft,
                            onClinicDraftChange = onMusicClinicDraftChange,
                            onSubmitClinicRequest = { name, phone, targetLabel, issueDesc ->
                                onSubmitRequest(
                                    name,
                                    phone,
                                    "MUSIC_CLINIC",
                                    targetLabel,
                                    issueDesc
                                )
                            },
                            onSubmitClinicRequestStructured = onSubmitClinicRequestStructured
                        )
                    }
                }
            }

            item {
                BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
            }
        }
    }

    eventDialogTarget?.let { (eventItem, regMode) ->
        var regName by remember(eventItem.id, regMode) { mutableStateOf(currentUserName) }
        var regPhone by remember(eventItem.id, regMode) { mutableStateOf("") }
        var regInstrument by remember(eventItem.id, regMode) { mutableStateOf("") }
        var regDesc by remember(eventItem.id, regMode) { mutableStateOf("") }
        var regError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { eventDialogTarget = null },
            containerColor = WarmWhite,
            title = {
                MokText(
                    text = "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده — ${eventItem.title}",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it; regError = null },
                        label = { MokText("نام و نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_reg_name_input")
                    )
                    OutlinedTextField(
                        value = regPhone,
                        onValueChange = { regPhone = it; regError = null },
                        label = { MokText("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_reg_phone_input")
                    )
                    OutlinedTextField(
                        value = regInstrument,
                        onValueChange = { regInstrument = it },
                        label = { MokText("نقش / ساز یا سبک اجرایی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_reg_instrument_input")
                    )
                    OutlinedTextField(
                        value = regDesc,
                        onValueChange = { regDesc = it; regError = null },
                        label = { MokText("توضیحات، تشکل معرف یا عنوان قطعه") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("event_reg_desc_input")
                    )
                    if (regError != null) {
                        MokText(regError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            regName.trim().isEmpty() -> regError = "نام خود را وارد کنید."
                            regPhone.trim().length < 5 -> regError = "شماره تماس معتبر وارد کنید."
                            else -> {
                                onSubmitEventRegistration(
                                    regName,
                                    regPhone,
                                    "EVENT_REGISTRATION",
                                    eventItem.title,
                                    regDesc.ifBlank { "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده" },
                                    "PERFORMER_OR_PARTICIPANT",
                                    regInstrument
                                )
                                eventDialogTarget = null
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.testTag("event_reg_submit_btn")
                ) { MokText("ثبت نهایی") }
            },
            dismissButton = {
                TextButton(onClick = { eventDialogTarget = null }) { MokText("انصراف", color = DeepGold) }
            }
        )
    }

    workshopDialogTarget?.let { ws ->
        RequestSubmissionDialog(
            title = "ثبت‌نام کارگاه: ${ws.title}",
            requestType = "WORKSHOP",
            targetTitle = ws.title,
            defaultName = currentUserName,
            onDismiss = { workshopDialogTarget = null },
            onSubmit = { name, phone, _, _, desc ->
                onSubmitWorkshopRegistration(ws, name, phone, desc)
            }
        )
    }

    campaignDialogTarget?.let { camp ->
        CampaignParticipationDialog(
            campaign = camp,
            defaultName = currentUserName,
            onDismiss = { campaignDialogTarget = null },
            onSubmit = { name, phone, details, instrument, partRole ->
                onSubmitCampaignParticipation(camp, name, phone, details, instrument, partRole)
            }
        )
    }

    accessDeniedNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { accessDeniedNotice = null },
            containerColor = WarmWhite,
            title = { MokText("محدودیت سطح دسترسی عضویت", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = { MokText(msg, style = MaterialTheme.typography.bodyMedium, color = TextPrimary) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            accessDeniedNotice = null
                            onRequireAuth(selectedTab)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        modifier = Modifier.testTag("programs_access_require_auth_btn")
                    ) { MokText("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { accessDeniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { accessDeniedNotice = null }) { MokText("بستن", color = DeepGold) }
                }
            } else null
        )
    }

    if (editingEventDialog.first && canManageEventsOrWorkshops && (onSaveEventWithCountdown != null || onSaveEvent != null)) {
        val editingItem = editingEventDialog.second
        val linkedTimer = editingItem?.let { ev ->
            eventTimers.firstOrNull { it.eventId == ev.id }
        }
        val scopedDefaultEvent = editingItem ?: if (portalSession.role.isOrgManager && portalSession.managedOrganizationId.isNotBlank()) {
            MusicEvent(organizationId = portalSession.managedOrganizationId)
        } else null
        if (onUploadEventPosterBytes != null && onSaveEventWithCountdown != null) {
            FullEventEditDialog(
                initial = scopedDefaultEvent,
                initialLinkedTimer = linkedTimer,
                categories = eventCategories,
                organizations = organizations,
                onUploadPosterBytes = onUploadEventPosterBytes,
                onDismiss = { editingEventDialog = false to null },
                onSave = { ev, timer ->
                    val normalizedEv = if (portalSession.role.isOrgManager && portalSession.managedOrganizationId.isNotBlank()) {
                        ev.copy(organizationId = portalSession.managedOrganizationId)
                    } else ev
                    onSaveEventWithCountdown(normalizedEv, timer)
                    editingEventDialog = false to null
                }
            )
        } else if (onSaveEvent != null) {
            EventEditDialog(
                initial = scopedDefaultEvent,
                onDismiss = { editingEventDialog = false to null },
                onSave = { ev ->
                    val normalizedEv = if (portalSession.role.isOrgManager && portalSession.managedOrganizationId.isNotBlank()) {
                        ev.copy(organizationId = portalSession.managedOrganizationId)
                    } else ev
                    onSaveEvent(normalizedEv)
                    editingEventDialog = false to null
                }
            )
        }
    }

    deletingEventTarget?.let { target ->
        if (canDeleteEventsOrWorkshops && onDeleteEvent != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.title,
                confirmTag = "programs_admin_confirm_delete_event_btn",
                onConfirm = {
                    onDeleteEvent(target.id)
                    deletingEventTarget = null
                },
                onDismiss = { deletingEventTarget = null }
            )
        }
    }

    if (editingWorkshopDialog.first && canManageEventsOrWorkshops && onSaveWorkshop != null) {
        WorkshopEditDialog(
            initial = editingWorkshopDialog.second,
            onDismiss = { editingWorkshopDialog = false to null },
            onSave = { ws ->
                onSaveWorkshop(ws)
                editingWorkshopDialog = false to null
            }
        )
    }

    deletingWorkshopTarget?.let { target ->
        if (canDeleteEventsOrWorkshops && onDeleteWorkshop != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.title,
                confirmTag = "programs_admin_confirm_delete_workshop_btn",
                onConfirm = {
                    onDeleteWorkshop(target.id)
                    deletingWorkshopTarget = null
                },
                onDismiss = { deletingWorkshopTarget = null }
            )
        }
    }
}

@Composable
fun CampaignsScreen(
    campaigns: List<Campaign>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenCampaign: (String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenOunBaMan: () -> Unit = {},
    portalSession: PortalAuthSession = PortalAuthSession(),
    internalBanners: List<InternalBanner> = emptyList(),
    onOpenBannerRoute: (String) -> Unit = {},
    currentUserName: String = "",
    onSubmitCampaignRegistration: (Campaign, userName: String, phone: String, details: String) -> Unit = { _, _, _, _ -> },
    onSubmitCampaignParticipation: (
        Campaign,
        userName: String,
        phone: String,
        details: String,
        instrument: String,
        participantRole: String
    ) -> Unit = { camp, name, phone, details, inst, role ->
        val merged = listOfNotNull(
            inst.takeIf { it.isNotBlank() }?.let { "ساز: $it" },
            role.takeIf { it.isNotBlank() }?.let { "پارت/نقش: $it" },
            details.takeIf { it.isNotBlank() }
        ).joinToString(" | ")
        onSubmitCampaignRegistration(camp, name, phone, merged)
    },
    onRequireAuth: () -> Unit = {},
    onSaveCampaign: ((Campaign) -> Unit)? = null,
    onDeleteCampaign: ((String) -> Unit)? = null
) {
    var selectedColor by remember { mutableStateOf<String?>(null) }
    var ounBaManOnly by remember { mutableStateOf(false) }
    var campaignDialogTarget by remember { mutableStateOf<Campaign?>(null) }
    var deniedNotice by remember { mutableStateOf<String?>(null) }
    var editingCampaignDialog by remember { mutableStateOf<Pair<Boolean, Campaign?>>(false to null) }
    var deletingCampaignTarget by remember { mutableStateOf<Campaign?>(null) }
    val canManageCampaigns = portalSession.isAdminSession && portalSession.hasPermission("CAMPAIGNS")

    val uniqueCampaigns = remember(campaigns) { campaigns.distinctByNormalizedId { it.id } }
    val filtered = remember(uniqueCampaigns, selectedColor, ounBaManOnly) {
        uniqueCampaigns.filter {
            (selectedColor == null || it.colorCategory == selectedColor) &&
                (!ounBaManOnly || it.ounBaMan)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("campaigns_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = ContemporaryTeal,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                BetmoAccentBadge(text = "پویش‌های مستقل فرهنگی و هنری", accentColor = ContemporaryTeal)
                MokText(
                    text = "پویش‌های موسیقی MOK و «اون با من»",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "پویش محوری «اون با من» به همراه چهار دسته رنگی RED، DARK، BLUE و GREEN",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.90f)
                )
            }
        }

        if (internalBanners.isNotEmpty()) {
            item {
                InternalBannerStrip(
                    banners = internalBanners,
                    placement = "CAMPAIGNS",
                    onOpenBannerRoute = onOpenBannerRoute
                )
            }
        }

        // Color Category Cards + "اون با من"
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clickable { ounBaManOnly = !ounBaManOnly }
                        .testTag("campaign_filter_oun_ba_man"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (ounBaManOnly) GoldAccent else WarmWhite,
                    border = BorderStroke(1.6.dp, GoldAccent)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = LuxuryBlack)
                        Spacer(Modifier.width(8.dp))
                        MokText(
                            text = "پویش ویژه «اون با من»",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                LuxuryGoldButton(
                    onClick = onOpenOunBaMan,
                    darkStyle = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_open_oun_ba_man_btn")
                ) {
                    MokText("ورود به ساختار چندلایه «اون با من» (۶ شاخه سبک)", fontWeight = FontWeight.Normal)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeedData.campaignColors.take(2).forEach { (code, label, _) ->
                        val color = campaignColorValue(code)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clickable { selectedColor = if (selectedColor == code) null else code }
                                .testTag("campaign_filter_$code"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selectedColor == code) color else color.copy(alpha = 0.88f),
                            border = if (selectedColor == code) BorderStroke(2.2.dp, GoldLight) else BorderStroke(1.dp, GoldLight.copy(alpha = 0.25f))
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                MokText(label, color = WarmWhite, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Normal, maxLines = 1)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeedData.campaignColors.drop(2).forEach { (code, label, _) ->
                        val color = campaignColorValue(code)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clickable { selectedColor = if (selectedColor == code) null else code }
                                .testTag("campaign_filter_$code"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selectedColor == code) color else color.copy(alpha = 0.88f),
                            border = if (selectedColor == code) BorderStroke(2.2.dp, GoldLight) else BorderStroke(1.dp, GoldLight.copy(alpha = 0.25f))
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                MokText(label, color = WarmWhite, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Normal, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (canManageCampaigns && onSaveCampaign != null) {
            item(key = "campaigns_admin_add_banner") {
                GlobalAdminAddButton(
                    label = "مدیریت سریع پویش‌ها",
                    testTagName = "campaigns_admin_add_btn",
                    onClick = { editingCampaignDialog = true to null }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                BetmoEmptyStateCard(
                    title = "هنوز پویشی در این دسته ثبت نشده است",
                    subtitle = "مدیر مجموعه می‌تواند پویش‌های RED، DARK، BLUE، GREEN و «اون با من» را در پنل مدیریت تعریف و منتشر کند.",
                    isEditor = isEditor,
                    onOpenAdmin = onOpenAdmin,
                    onContactSupport = onOpenContact
                )
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { idx, camp -> "camp_list_${camp.id.trim().ifBlank { idx.toString() }}" }
            ) { idx, camp ->
                val isActive = camp.isActiveCampaign
                StaggeredLuxuryReveal(index = idx) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CampaignCard(campaign = camp, onClick = { onOpenCampaign(camp.id) })
                        OutlinedButton(
                            onClick = {
                                when (val access = MokAccessPolicy.canJoinCampaign(portalSession, camp)) {
                                    AccessCheckResult.Allowed -> campaignDialogTarget = camp
                                    is AccessCheckResult.Denied -> deniedNotice = access.message
                                }
                            },
                            enabled = isActive,
                            border = BorderStroke(1.dp, if (isActive) DeepGold else Color.Gray.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("campaigns_join_btn_${camp.id}")
                        ) {
                            MokText(
                                text = if (isActive) "من مسئولیتش را به عهده می‌گیرم / مشارکت" else "پویش غیرفعال است",
                                color = if (isActive) DarkBrown else Color.Gray,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (canManageCampaigns && onSaveCampaign != null) {
                            GlobalAdminCardActionsRow(
                                onEdit = { editingCampaignDialog = true to camp },
                                onDelete = onDeleteCampaign?.let { { deletingCampaignTarget = camp } },
                                editTag = "campaigns_admin_edit_${camp.id}",
                                deleteTag = "campaigns_admin_delete_${camp.id}"
                            )
                        }
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    campaignDialogTarget?.let { camp ->
        CampaignParticipationDialog(
            campaign = camp,
            defaultName = currentUserName,
            onDismiss = { campaignDialogTarget = null },
            onSubmit = { name, phone, details, instrument, partRole ->
                onSubmitCampaignParticipation(camp, name, phone, details, instrument, partRole)
            }
        )
    }

    deniedNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { deniedNotice = null },
            containerColor = WarmWhite,
            title = { MokText("شرط مشارکت در پویش", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = { MokText(msg, style = MaterialTheme.typography.bodyMedium, color = TextPrimary) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            deniedNotice = null
                            onRequireAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { deniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { deniedNotice = null }) { MokText("بستن", color = DeepGold) }
                }
            } else null
        )
    }

    if (editingCampaignDialog.first && canManageCampaigns && onSaveCampaign != null) {
        CampaignEditDialog(
            initial = editingCampaignDialog.second,
            onDismiss = { editingCampaignDialog = false to null },
            onSave = { camp ->
                onSaveCampaign(camp)
                editingCampaignDialog = false to null
            }
        )
    }

    deletingCampaignTarget?.let { target ->
        if (canManageCampaigns && onDeleteCampaign != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.title,
                confirmTag = "campaigns_admin_confirm_delete_btn",
                onConfirm = {
                    onDeleteCampaign(target.id)
                    deletingCampaignTarget = null
                },
                onDismiss = { deletingCampaignTarget = null }
            )
        }
    }
}

@Composable
fun CampaignCard(campaign: Campaign, onClick: () -> Unit) {
    val isActive = campaign.isActiveCampaign
    val badgeColor = if (isActive) campaignColorValue(campaign.colorCategory) else Color(0xFF6E7582)
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isActive) 1f else 0.62f)
            .testTag("campaign_card_${campaign.id}"),
        shape = RoundedCornerShape(18.dp),
        containerColor = if (isActive) WarmWhite else Color(0xFFECEEF2),
        borderStroke = BorderStroke(
            1.2.dp,
            if (isActive) badgeColor.copy(alpha = 0.45f) else Color(0xFFB5BBC4)
        ),
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(
                        if (isActive) Brush.horizontalGradient(listOf(badgeColor, GoldAccent))
                        else Brush.horizontalGradient(listOf(Color(0xFF8B929E), Color(0xFFB5BBC4)))
                    )
            )
            if (campaign.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = campaign.imageUrl,
                    contentDescription = "پوستر ${campaign.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                )
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(8.dp), color = badgeColor) {
                            MokText(
                                text = campaign.colorCategory,
                                color = WarmWhite,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) CampaignGreen.copy(alpha = 0.16f) else Color(0xFF9EA5B0).copy(alpha = 0.25f),
                            modifier = Modifier.testTag("campaign_status_badge_${campaign.id}")
                        ) {
                            MokText(
                                text = if (isActive) "فعال (ACTIVE)" else "غیرفعال (INACTIVE)",
                                color = if (isActive) CampaignGreen else Color(0xFF4F5661),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (campaign.ounBaMan) {
                        Surface(shape = RoundedCornerShape(8.dp), color = GoldAccent.copy(alpha = 0.30f)) {
                            MokText(
                                text = "اون با من",
                                color = TextPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                MokText(campaign.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                if (campaign.summary.isNotBlank()) {
                    MokText(campaign.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (campaign.requirements.isNotEmpty()) {
                    MokText(
                        text = "نیازمندی‌ها: ${campaign.requirements.joinToString(" • ") { "${it.instrument} (${it.count} نفر)" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClassicalNavy,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (campaign.startDate.isNotBlank() || campaign.endDate.isNotBlank()) {
                    MokText(
                        text = "بازه: ${campaign.startDate} تا ${campaign.endDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampaignDetailScreen(
    campaign: Campaign?,
    contactSettings: ContactSettings,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenContact: () -> Unit,
    portalSession: PortalAuthSession = PortalAuthSession(),
    currentUserName: String = "",
    onSubmitCampaignRegistration: (Campaign, userName: String, phone: String, details: String) -> Unit = { _, _, _, _ -> },
    onSubmitCampaignParticipation: (
        Campaign,
        userName: String,
        phone: String,
        details: String,
        instrument: String,
        participantRole: String
    ) -> Unit = { camp, name, phone, details, inst, role ->
        val merged = listOfNotNull(
            inst.takeIf { it.isNotBlank() }?.let { "ساز: $it" },
            role.takeIf { it.isNotBlank() }?.let { "پارت/نقش: $it" },
            details.takeIf { it.isNotBlank() }
        ).joinToString(" | ")
        onSubmitCampaignRegistration(camp, name, phone, merged)
    },
    onRequireAuth: () -> Unit = {}
) {
    if (campaign == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            MokText("اطلاعات پویش یافت نشد.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }
    val isActive = campaign.isActiveCampaign
    val bannerColor = if (isActive) campaignColorValue(campaign.colorCategory) else Color(0xFF6E7582)
    var showJoinDialog by remember { mutableStateOf(false) }
    var deniedNotice by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("campaign_detail_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BetmoSectionHeroCard(accentColor = bannerColor) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = WarmWhite.copy(alpha = 0.2f)) {
                        MokText(campaign.colorCategory, color = WarmWhite, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = if (isActive) CampaignGreen else Color(0xFF5A616D)) {
                        MokText(
                            text = if (isActive) "فعال (ACTIVE)" else "غیرفعال (INACTIVE)",
                            color = WarmWhite,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (campaign.ounBaMan) {
                        Surface(shape = RoundedCornerShape(8.dp), color = GoldAccent) {
                            MokText("اون با من", color = TextPrimary, fontWeight = FontWeight.Normal, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
                MokText(campaign.title, style = MaterialTheme.typography.headlineSmall, color = GoldLight, fontWeight = FontWeight.Normal)
                if (campaign.summary.isNotBlank()) MokText(campaign.summary, style = MaterialTheme.typography.bodyMedium, color = WarmWhite.copy(alpha = 0.9f))
            }
        }
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (campaign.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = campaign.imageUrl,
                            contentDescription = campaign.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    if (campaign.description.isNotBlank()) MokText(campaign.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    if (campaign.goals.isNotBlank()) MokText("اهداف:\n${campaign.goals}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    if (campaign.conditions.isNotBlank()) MokText("شرایط مشارکت:\n${campaign.conditions}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)

                    // نیازمندی‌های پویش (سازها، تعداد، پارت‌بندی)
                    if (campaign.requirements.isNotEmpty()) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.45f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("campaign_requirements_section"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MokText(
                                text = "نیازمندی‌های پویش (ساز، تعداد و پارت‌بندی)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            campaign.requirements.forEach { req ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ParchmentCream,
                                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MokText(
                                                text = req.instrument,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Normal
                                            )
                                            BetmoAccentBadge(text = "${req.count} نفر", accentColor = ClassicalNavy)
                                        }
                                        if (req.parts.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                req.parts.forEach { part ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = WarmWhite,
                                                        border = BorderStroke(1.dp, GoldAccent)
                                                    ) {
                                                        MokText(
                                                            text = part,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextPrimary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (campaign.linkedVenueNames.isNotEmpty()) {
                        MokText(
                            text = "تالارها و فضاهای همکار: ${campaign.linkedVenueNames.joinToString("، ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    if (campaign.startDate.isNotBlank() || campaign.endDate.isNotBlank()) {
                        MokText("تاریخ شروع: ${campaign.startDate}  |  پایان: ${campaign.endDate}", style = MaterialTheme.typography.labelMedium, color = DeepGold)
                    }
                    if (campaign.contactInfo.isNotBlank()) {
                        MokText("اطلاعات تماس پویش: ${campaign.contactInfo}", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            when (val access = MokAccessPolicy.canJoinCampaign(portalSession, campaign)) {
                                AccessCheckResult.Allowed -> showJoinDialog = true
                                is AccessCheckResult.Denied -> deniedNotice = access.message
                            }
                        },
                        enabled = isActive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkBrown,
                            contentColor = GoldLight,
                            disabledContainerColor = Color(0xFFD5D8DE),
                            disabledContentColor = Color(0xFF6E7582)
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("campaign_detail_join_btn")
                    ) {
                        MokText(
                            text = if (isActive) "من مسئولیتش را به عهده می‌گیرم / مشارکت" else "این پویش در حال حاضر غیرفعال است",
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (campaign.registrationLink.isNotBlank()) {
                            LuxuryGoldButton(
                                onClick = { onOpenInAppUrl("ثبت‌نام ${campaign.title}", campaign.registrationLink) },
                                darkStyle = true,
                                modifier = Modifier.weight(1f)
                            ) { MokText("لینک ثبت‌نام") }
                        }
                        if (campaign.participationLink.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl("مشارکت ${campaign.title}", campaign.participationLink) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { MokText("لینک مشارکت", color = TextPrimary) }
                        }
                    }
                }
            }
        }
        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    if (showJoinDialog) {
        CampaignParticipationDialog(
            campaign = campaign,
            defaultName = currentUserName,
            onDismiss = { showJoinDialog = false },
            onSubmit = { name, phone, details, instrument, partRole ->
                onSubmitCampaignParticipation(campaign, name, phone, details, instrument, partRole)
            }
        )
    }

    deniedNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { deniedNotice = null },
            containerColor = WarmWhite,
            title = { MokText("شرط مشارکت در پویش", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = { MokText(msg, style = MaterialTheme.typography.bodyMedium, color = TextPrimary) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            deniedNotice = null
                            onRequireAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { deniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { deniedNotice = null }) { MokText("بستن", color = DeepGold) }
                }
            } else null
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampaignParticipationDialog(
    campaign: Campaign,
    defaultName: String,
    onDismiss: () -> Unit,
    onSubmit: (
        userName: String,
        phone: String,
        details: String,
        instrument: String,
        partRole: String
    ) -> Unit
) {
    var userName by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf("") }
    var selectedReqIndex by remember { mutableIntStateOf(0) }
    val selectedReq = campaign.requirements.getOrNull(selectedReqIndex)
    val availableParts = remember(selectedReq) {
        selectedReq?.parts?.takeIf { it.isNotEmpty() } ?: listOf("تک‌نوازی / پارت اصلی", "هم‌نوازی گروهی")
    }
    var selectedPart by remember(selectedReq) { mutableStateOf(availableParts.firstOrNull() ?: "") }
    var customInstrument by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            MokText(
                text = "پذیرش مسئولیت در «${campaign.title}»",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it; errorMsg = null },
                    label = { MokText("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_dialog_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { MokText("شماره تماس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_dialog_phone")
                )
                if (campaign.requirements.isNotEmpty()) {
                    MokText(
                        text = "انتخاب ساز موردنیاز:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        campaign.requirements.forEachIndexed { idx, req ->
                            FilterChip(
                                selected = selectedReqIndex == idx,
                                onClick = { selectedReqIndex = idx },
                                label = { MokText("${req.instrument} (${req.count})") },
                                modifier = Modifier.testTag("campaign_dialog_req_$idx")
                            )
                        }
                    }
                    MokText(
                        text = "انتخاب پارت یا سطح اجرا:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableParts.forEachIndexed { pIdx, part ->
                            FilterChip(
                                selected = selectedPart == part,
                                onClick = { selectedPart = part },
                                label = { MokText(part) },
                                modifier = Modifier.testTag("campaign_dialog_part_$pIdx")
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customInstrument,
                        onValueChange = { customInstrument = it },
                        label = { MokText("ساز یا حوزه همکاری (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { MokText("توضیحات یا آمادگی زمانی") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    MokText(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        userName.trim().isEmpty() -> errorMsg = "لطفاً نام خود را وارد کنید."
                        phone.trim().length < 5 -> errorMsg = "شماره تماس معتبر وارد کنید."
                        else -> {
                            val finalInstrument = selectedReq?.instrument ?: customInstrument.trim()
                            val finalRole = selectedPart
                            val finalDesc = notes.ifBlank { "اعلام آمادگی و پذیرش مسئولیت در پویش ${campaign.title}" }
                            onSubmit(userName.trim(), phone.trim(), finalDesc, finalInstrument, finalRole)
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.testTag("campaign_dialog_submit")
            ) {
                MokText("ثبت مشارکت")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف", color = DeepGold) }
        }
    )
}

private fun splitClinicPersonName(rawName: String): Pair<String, String> {
    val clean = rawName.trim()
    if (clean.isBlank() || clean == "مهمان MOK") return "" to ""
    val parts = clean.split(Regex("\\s+"), limit = 2)
    return parts.getOrElse(0) { "" } to parts.getOrElse(1) { "" }
}

private fun clinicPhoneDigitCount(raw: String): Int =
    raw.count { ch -> ch in '0'..'9' || ch in '۰'..'۹' || ch in '٠'..'٩' }

@Composable
fun MusicClinicContent(
    currentUserName: String,
    clinicProblems: List<MusicClinicProblemAxis> = SeedData.defaultMusicClinicProblems,
    clinicDraft: MusicClinicDraft = MusicClinicDraft(),
    onClinicDraftChange: (MusicClinicDraft) -> Unit = {},
    onSubmitClinicRequest: (userName: String, phone: String, instrumentName: String, issueDescription: String) -> Unit = { _, _, _, _ -> },
    onSubmitClinicRequestStructured: ((
        userName: String,
        phone: String,
        targetTitle: String,
        issueDescription: String,
        instrumentType: String,
        onComplete: (Result<Unit>) -> Unit
    ) -> Unit)? = null,
    unifiedMembershipOverview: com.example.data.model.UnifiedMembershipUserOverview = com.example.data.model.UnifiedMembershipUserOverview(),
    isAuthenticated: Boolean = false,
    isSubmittingClinicMembership: Boolean = false,
    onRequireAuthForClinicRequest: () -> Unit = {},
    onSubmitClinicMembershipRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> }
) {
    val categories = SeedData.defaultMusicClinicCategories
    val sessionProfile = com.example.ui.components.LocalPortalSession.current
    val activeProblems = remember(clinicProblems) {
        clinicProblems
            .filter { it.active }
            .sortedBy { it.sortOrder }
            .map { it.copy(description = "", subgroups = emptyList()) }
            .ifEmpty { SeedData.defaultMusicClinicProblems }
    }
    val initialNameSeed = remember(clinicDraft.name, currentUserName, sessionProfile.displayName) {
        splitClinicPersonName(
            clinicDraft.name.ifBlank { currentUserName.ifBlank { sessionProfile.displayName } }
        )
    }

    var selectedProblemIds by remember { mutableStateOf(clinicDraft.selectedProblemIds) }
    var firstName by remember(currentUserName, sessionProfile.userId) {
        mutableStateOf(
            clinicDraft.firstName
                .ifBlank { sessionProfile.firstName }
                .ifBlank { initialNameSeed.first }
        )
    }
    var lastName by remember(currentUserName, sessionProfile.userId) {
        mutableStateOf(
            clinicDraft.lastName
                .ifBlank { sessionProfile.lastName }
                .ifBlank { initialNameSeed.second }
        )
    }
    var phone by remember(sessionProfile.userId) {
        mutableStateOf(clinicDraft.phone.ifBlank { sessionProfile.phone })
    }
    LaunchedEffect(sessionProfile.firstName, sessionProfile.lastName, sessionProfile.phone) {
        if (firstName.isBlank() && sessionProfile.firstName.isNotBlank()) firstName = sessionProfile.firstName
        if (lastName.isBlank() && sessionProfile.lastName.isNotBlank()) lastName = sessionProfile.lastName
        if (phone.isBlank() && sessionProfile.phone.isNotBlank()) phone = sessionProfile.phone
    }
    var instrumentType by remember { mutableStateOf(clinicDraft.instrumentType) }
    var problemDescription by remember {
        mutableStateOf(clinicDraft.problemDescription.ifBlank { clinicDraft.notes })
    }
    var hadPersistedDraft by remember {
        mutableStateOf(
            clinicDraft.firstName.isNotBlank() ||
                clinicDraft.lastName.isNotBlank() ||
                clinicDraft.phone.isNotBlank() ||
                clinicDraft.instrumentType.isNotBlank() ||
                clinicDraft.problemDescription.isNotBlank() ||
                clinicDraft.notes.isNotBlank() ||
                clinicDraft.selectedProblemIds.isNotEmpty()
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var submissionSuccessMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(clinicDraft) {
        val draftHasContent = clinicDraft.firstName.isNotBlank() ||
            clinicDraft.lastName.isNotBlank() ||
            clinicDraft.name.isNotBlank() ||
            clinicDraft.phone.isNotBlank() ||
            clinicDraft.instrumentType.isNotBlank() ||
            clinicDraft.problemDescription.isNotBlank() ||
            clinicDraft.notes.isNotBlank() ||
            clinicDraft.selectedProblemIds.isNotEmpty()
        if (draftHasContent) {
            hadPersistedDraft = true
            if (clinicDraft.selectedProblemIds.isNotEmpty()) selectedProblemIds = clinicDraft.selectedProblemIds
            val parsedName = splitClinicPersonName(clinicDraft.name)
            val resolvedFirst = clinicDraft.firstName.ifBlank { parsedName.first }
            val resolvedLast = clinicDraft.lastName.ifBlank { parsedName.second }
            if (resolvedFirst.isNotBlank()) firstName = resolvedFirst
            if (resolvedLast.isNotBlank()) lastName = resolvedLast
            if (clinicDraft.phone.isNotBlank()) phone = clinicDraft.phone
            if (clinicDraft.instrumentType.isNotBlank()) instrumentType = clinicDraft.instrumentType
            val mergedDesc = clinicDraft.problemDescription.ifBlank { clinicDraft.notes }
            if (mergedDesc.isNotBlank()) problemDescription = mergedDesc
        } else if (hadPersistedDraft) {
            hadPersistedDraft = false
            selectedProblemIds = emptySet()
            val resetSeed = splitClinicPersonName(currentUserName)
            firstName = resetSeed.first
            lastName = resetSeed.second
            phone = ""
            instrumentType = ""
            problemDescription = ""
        }
    }

    val selectedTitles = remember(activeProblems, selectedProblemIds) {
        activeProblems.filter { it.id in selectedProblemIds }.map { it.title }
    }

    val syncDraft: (Set<String>, String, String, String, String, String) -> Unit =
        { ids, fName, lName, ph, inst, desc ->
            val topicsLabel = activeProblems.filter { it.id in ids }
                .joinToString("، ") { it.title }
                .ifBlank { "کلینیک موسیقی" }
            val mergedFullName = listOf(fName.trim(), lName.trim())
                .filter { it.isNotBlank() }
                .joinToString(" ")
            onClinicDraftChange(
                MusicClinicDraft(
                    service = topicsLabel,
                    selectedCategoryId = "",
                    firstName = fName,
                    lastName = lName,
                    name = mergedFullName,
                    phone = ph,
                    instrumentType = inst,
                    notes = desc,
                    selectedProblemIds = ids,
                    problemDescription = desc,
                    extraNotes = ""
                )
            )
        }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("music_clinic_section"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero + Exact Main Description
            BetmoSectionHeroCard(
                accentColor = ContemporaryTeal,
                backgroundImageRes = R.drawable.img_workshop_studio_1796895864516
            ) {
                BetmoAccentBadge(text = "کلینیک موسیقی", accentColor = ContemporaryTeal)
                MokText(
                    text = SeedData.musicClinicMainDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.testTag("music_clinic_main_description")
                )
            }

            // 2. Three Strictly Static Visual Category Cards in a Single Equal-Height Horizontal Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .testTag("music_clinic_categories_section"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    MusicClinicStaticCategoryCard(
                        category = cat,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            com.example.ui.components.MusicClinicMembershipRequestsCard(
                overview = unifiedMembershipOverview,
                isAuthenticated = isAuthenticated,
                isBusy = isSubmittingClinicMembership,
                onRequireAuth = onRequireAuthForClinicRequest,
                onSubmitClinicRequest = onSubmitClinicMembershipRequest
            )

            // 3 & 4. Separate Consultation Topics List (9 Exact Options) + Unified Consultation Request Form
            BetmoLuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, ContemporaryTeal.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MokText(
                        text = "موضوعات مشاوره",
                        style = MaterialTheme.typography.titleMedium,
                        color = ContemporaryTeal,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("music_clinic_focus_categories_card")
                    )

                    activeProblems.forEach { problem ->
                        val isSelected = problem.id in selectedProblemIds
                        val toggleTopic = {
                            val nextIds = if (isSelected) {
                                selectedProblemIds - problem.id
                            } else {
                                selectedProblemIds + problem.id
                            }
                            selectedProblemIds = nextIds
                            validationError = null
                            submissionSuccessMessage = null
                            syncDraft(nextIds, firstName, lastName, phone, instrumentType, problemDescription)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) ContemporaryTeal.copy(alpha = 0.10f) else WarmWhite,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) ContemporaryTeal else GoldAccent.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = toggleTopic)
                                .testTag("clinic_problem_card_${problem.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { toggleTopic() },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = ContemporaryTeal,
                                        uncheckedColor = DeepGold
                                    ),
                                    modifier = Modifier.testTag("clinic_problem_checkbox_${problem.id}")
                                )
                                MokText(
                                    text = problem.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Normal else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Separate Text Area for Problem Description
                    OutlinedTextField(
                        value = problemDescription,
                        onValueChange = {
                            problemDescription = it
                            validationError = null
                            submissionSuccessMessage = null
                            syncDraft(selectedProblemIds, firstName, lastName, phone, instrumentType, it)
                        },
                        label = { MokText("مشکل نوازندگی خود را شرح دهید و ارسال نمایید.") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_clinic_problem_desc_input")
                    )

                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.45f))

                    // Unified Consultation Request Form
                    MokText(
                        text = "فرم درخواست مشاوره",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("music_clinic_form_title")
                    )

                    OutlinedTextField(
                        value = firstName,
                        onValueChange = {
                            firstName = it
                            validationError = null
                            submissionSuccessMessage = null
                            syncDraft(selectedProblemIds, it, lastName, phone, instrumentType, problemDescription)
                        },
                        label = { MokText("نام") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_clinic_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = {
                            lastName = it
                            validationError = null
                            submissionSuccessMessage = null
                            syncDraft(selectedProblemIds, firstName, it, phone, instrumentType, problemDescription)
                        },
                        label = { MokText("نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_clinic_last_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            validationError = null
                            submissionSuccessMessage = null
                            syncDraft(selectedProblemIds, firstName, lastName, it, instrumentType, problemDescription)
                        },
                        label = { MokText("شماره تماس") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_clinic_phone_input")
                    )
                    OutlinedTextField(
                        value = instrumentType,
                        onValueChange = {
                            instrumentType = it
                            validationError = null
                            submissionSuccessMessage = null
                            syncDraft(selectedProblemIds, firstName, lastName, phone, it, problemDescription)
                        },
                        label = { MokText("نوع ساز") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_clinic_instrument_input")
                    )

                    if (validationError != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_clinic_validation_error")
                        ) {
                            MokText(
                                text = validationError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (submissionSuccessMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TraditionalJade.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_clinic_success_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = TraditionalJade,
                                    modifier = Modifier.size(18.dp)
                                )
                                MokText(
                                    text = submissionSuccessMessage!!,
                                    color = TraditionalJade,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }

                    LuxuryGoldButton(
                        onClick = {
                            if (isSubmitting) return@LuxuryGoldButton
                            val cleanFirst = firstName.trim()
                            val cleanLast = lastName.trim()
                            val cleanPhone = phone.trim()
                            val cleanInstrument = instrumentType.trim()
                            val cleanDesc = problemDescription.trim()
                            when {
                                selectedTitles.isEmpty() -> {
                                    validationError = "لطفاً حداقل یک موضوع مشاوره را انتخاب کنید."
                                }
                                cleanDesc.isEmpty() -> {
                                    validationError = "لطفاً مشکل نوازندگی خود را در بخش توضیحات بنویسید."
                                }
                                cleanFirst.isEmpty() -> {
                                    validationError = "لطفاً نام خود را وارد کنید."
                                }
                                cleanLast.isEmpty() -> {
                                    validationError = "لطفاً نام خانوادگی خود را وارد کنید."
                                }
                                clinicPhoneDigitCount(cleanPhone) < 8 -> {
                                    validationError = "لطفاً شماره تماس معتبر وارد کنید."
                                }
                                cleanInstrument.isEmpty() -> {
                                    validationError = "لطفاً نوع ساز خود را وارد کنید."
                                }
                                else -> {
                                    validationError = null
                                    submissionSuccessMessage = null
                                    syncDraft(
                                        selectedProblemIds,
                                        cleanFirst,
                                        cleanLast,
                                        cleanPhone,
                                        cleanInstrument,
                                        cleanDesc
                                    )
                                    val fullName = "$cleanFirst $cleanLast"
                                    val targetLabel = "کلینیک موسیقی — ${selectedTitles.joinToString("، ")}"
                                    val fullIssue = buildString {
                                        append("موضوع مشاوره: ").append(selectedTitles.joinToString(" • "))
                                        append("\nنام: ").append(cleanFirst)
                                        append("\nنام خانوادگی: ").append(cleanLast)
                                        append("\nشماره تماس: ").append(cleanPhone)
                                        append("\nنوع ساز: ").append(cleanInstrument)
                                        append("\nشرح مشکل نوازندگی: ").append(cleanDesc)
                                    }
                                    val structuredHandler = onSubmitClinicRequestStructured
                                    if (structuredHandler != null) {
                                        isSubmitting = true
                                        structuredHandler(
                                            fullName,
                                            cleanPhone,
                                            targetLabel,
                                            fullIssue,
                                            cleanInstrument
                                        ) { result ->
                                            isSubmitting = false
                                            result.fold(
                                                onSuccess = {
                                                    submissionSuccessMessage = "درخواست مشاوره شما با موفقیت ثبت شد."
                                                },
                                                onFailure = { err ->
                                                    validationError = err.localizedMessage ?: "ارسال درخواست مشاوره با خطا مواجه شد."
                                                }
                                            )
                                        }
                                    } else {
                                        onSubmitClinicRequest(fullName, cleanPhone, targetLabel, fullIssue)
                                        submissionSuccessMessage = "درخواست مشاوره شما با موفقیت ثبت شد."
                                    }
                                }
                            }
                        },
                        darkStyle = true,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("music_clinic_submit_btn")
                    ) {
                        MokText(
                            text = if (isSubmitting) "در حال ارسال درخواست..." else "ارسال درخواست مشاوره",
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicClinicStaticCategoryCard(
    category: MusicClinicCategorySpec,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WarmWhite,
        border = BorderStroke(1.2.dp, ContemporaryTeal.copy(alpha = 0.38f)),
        shadowElevation = 1.dp,
        modifier = modifier.testTag("music_clinic_category_card_${category.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MokText(
                text = category.titleFa,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            MokText(
                text = category.titleEn,
                style = MaterialTheme.typography.labelSmall.copy(
                    textDirection = TextDirection.Ltr
                ),
                color = ContemporaryTeal,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            MokText(
                text = category.phraseFa,
                style = MaterialTheme.typography.labelMedium,
                color = DeepGold,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun campaignColorValue(colorKey: String): Color = when (colorKey.uppercase()) {
    "RED" -> CampaignRed
    "DARK" -> CampaignDark
    "BLUE" -> CampaignBlue
    "GREEN" -> CampaignGreen
    else -> DarkBrown
}
