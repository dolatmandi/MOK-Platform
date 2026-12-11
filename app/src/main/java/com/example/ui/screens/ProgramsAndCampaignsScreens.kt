package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.InternalBanner
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.model.distinctByNormalizedId
import com.example.data.repository.MusicClinicDraft
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import com.example.data.model.MusicClinicProblemAxis
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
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
    clinicProblems: List<MusicClinicProblemAxis> = SeedData.defaultMusicClinicProblems
) {
    // 4 Programs Categories: رویدادها، کارگاه‌ها، ARC MUSIC، کلینیک موزیک
    val tabs = listOf(
        "۱. رویدادها",
        "۲. کارگاه‌ها",
        "۳. ARC MUSIC",
        "۴. کلینیک موزیک"
    )
    var selectedTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, tabs.lastIndex)) }
    var freeOnlyFilter by remember { mutableStateOf<Boolean?>(null) }
    var eventDialogTarget by remember { mutableStateOf<Pair<MusicEvent, String>?>(null) }
    var workshopDialogTarget by remember { mutableStateOf<Workshop?>(null) }
    var campaignDialogTarget by remember { mutableStateOf<Campaign?>(null) }
    var accessDeniedNotice by remember { mutableStateOf<String?>(null) }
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
            .background(CreamBg)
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
                        Text(
                            text = title,
                            color = if (selectedTab == idx) GoldLight else WarmWhite.copy(alpha = 0.80f),
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal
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
                // Tab 0: Events (Participant vs Spectator)
                0 -> {
                    item {
                        BetmoSectionHeroCard(
                            accentColor = FestivalAmber,
                            backgroundImageRes = R.drawable.img_hero_music_world
                        ) {
                            BetmoAccentBadge(text = "جشنواره و اجراهای جمعی", accentColor = FestivalAmber)
                            Text(
                                text = "رویدادها و اجراهای صحنه‌ای",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مرور رویدادهای موسیقی استان کرمانشاه و ثبت‌نام مستقیم به‌عنوان شرکت‌کننده یا اجراکننده.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite.copy(alpha = 0.90f)
                            )
                        }
                    }
                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("programs_events_subsection_icons"),
                            shape = RoundedCornerShape(18.dp),
                            borderStroke = BorderStroke(1.2.dp, FestivalAmber.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "زیرمجموعه رویدادها",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = { onOpenArcSubsection("arc_contest") },
                                        shape = RoundedCornerShape(14.dp),
                                        color = ParchmentCream,
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(72.dp)
                                            .testTag("programs_events_contest_icon")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = "مسابقه",
                                                tint = DeepGold,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "مسابقه",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = onOpenOunBaMan,
                                        shape = RoundedCornerShape(14.dp),
                                        color = ParchmentCream,
                                        border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(72.dp)
                                            .testTag("programs_events_oun_ba_man_icon")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Groups,
                                                contentDescription = "پویش اون با من",
                                                tint = TraditionalJade,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "پویش اون با من",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (uniqueEvents.isEmpty()) {
                        item {
                            BetmoEmptyStateCard(
                                title = "هنوز رویداد یا برنامه‌ای ثبت نشده است",
                                subtitle = "برنامه‌ها و رویدادهای جدید از پنل مدیریت در این بخش منتشر می‌شوند.",
                                isEditor = isEditor,
                                onOpenAdmin = onOpenAdmin,
                                onContactSupport = onOpenContact
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uniqueEvents,
                            key = { idx, ev -> "prog_ev_${ev.id.trim().ifBlank { idx.toString() }}" }
                        ) { idx, ev ->
                            StaggeredLuxuryReveal(index = idx) {
                                BetmoLuxuryGlassCard(
                                    shape = RoundedCornerShape(18.dp),
                                    borderStroke = BorderStroke(1.2.dp, FestivalAmber.copy(alpha = 0.35f)),
                                    onClick = { onOpenEventDetail(ev.id) }
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val catTitle = eventCategories.firstOrNull { it.id == ev.categoryId }?.title.orEmpty()
                                        val evStatus = ev.effectiveLifecycleStatus()
                                        val hasRemotePoster = ev.imageUrl.isNotBlank() && PosterMediaValidator.isSafePosterUrl(ev.imageUrl)
                                        if (hasRemotePoster) {
                                            AsyncImage(
                                                model = ev.imageUrl,
                                                contentDescription = ev.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp))
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!hasRemotePoster) {
                                                Surface(
                                                    modifier = Modifier.size(56.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = LuxuryBlack,
                                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.75f))
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.img_rehearsal_ensemble_1796895866399),
                                                        contentDescription = ev.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (catTitle.isNotBlank() || evStatus == EventLifecycleStatus.CANCELLED || evStatus == EventLifecycleStatus.ENDED || evStatus == EventLifecycleStatus.ONGOING) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        if (catTitle.isNotBlank()) {
                                                            BetmoAccentBadge(text = catTitle, accentColor = FestivalAmber, lightText = false)
                                                        }
                                                        if (evStatus == EventLifecycleStatus.CANCELLED || evStatus == EventLifecycleStatus.ENDED || evStatus == EventLifecycleStatus.ONGOING) {
                                                            BetmoAccentBadge(
                                                                text = evStatus.titleFa,
                                                                accentColor = if (evStatus == EventLifecycleStatus.CANCELLED) StageBurgundy else TraditionalJade
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(ev.title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        val resolvedDate = ev.resolvedDateText()
                                        val resolvedTime = ev.resolvedTimeText()
                                        if (resolvedDate.isNotBlank() || resolvedTime.isNotBlank()) {
                                            Text("زمان: $resolvedDate $resolvedTime".trim(), style = MaterialTheme.typography.labelMedium, color = FestivalAmber, fontWeight = FontWeight.Bold)
                                        }
                                        if (ev.location.isNotBlank()) Text("مکان: ${ev.location}${if (ev.city.isNotBlank()) " (${ev.city})" else ""}", style = MaterialTheme.typography.bodySmall, color = DarkBrown, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (ev.resolvedShortSummary().isNotBlank()) Text(ev.resolvedShortSummary(), style = MaterialTheme.typography.bodySmall, color = DarkBrown, maxLines = 2, overflow = TextOverflow.Ellipsis)

                                        MusicalRhythmDivider(accentColor = FestivalAmber)

                                        LuxuryGoldButton(
                                            onClick = { eventDialogTarget = ev to "REGISTRATION" },
                                            darkStyle = true,
                                            modifier = Modifier.fillMaxWidth().testTag("event_register_btn_${ev.id}")
                                        ) {
                                            Icon(Icons.Default.HowToReg, contentDescription = null, tint = GoldAccent)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (ev.registrationLink.isNotBlank() && UrlUtils.isSafeWebUrl(ev.registrationLink)) {
                                                OutlinedButton(
                                                    onClick = { onOpenInAppUrl("ثبت‌نام ${ev.title}", ev.registrationLink) },
                                                    border = BorderStroke(1.dp, DeepGold),
                                                    modifier = Modifier.weight(1f).height(46.dp)
                                                ) { Text("لینک خارجی", color = DarkBrown) }
                                            }
                                            if (ev.videoLink.isNotBlank() && UrlUtils.isSafeWebUrl(ev.videoLink)) {
                                                OutlinedButton(
                                                    onClick = { onOpenInAppUrl("ویدئو ${ev.title}", UrlUtils.toAparatEmbedUrl(ev.videoLink)) },
                                                    border = BorderStroke(1.dp, DeepGold),
                                                    modifier = Modifier.weight(1f).height(46.dp)
                                                ) {
                                                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = DeepGold)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ویدئوی اجرا", color = DarkBrown)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("programs_chairs_entry_card"),
                            shape = RoundedCornerShape(16.dp),
                            borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.45f))
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "کرسی‌های آزاداندیشی موسیقی کرمانشاه",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ClassicalNavy,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "ثبت‌نام حضوری، درخواست سخنرانی یا پیشنهاد موضوع جدید در نشست‌های گفتگومحور.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
                                )
                                OutlinedButton(
                                    onClick = onOpenChairs,
                                    border = BorderStroke(1.2.dp, ClassicalNavy),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("programs_open_chairs_btn")
                                ) {
                                    Text("ورود به کرسی‌های آزاداندیشی", color = ClassicalNavy, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Tab 1: Workshops (Free vs Paid filters + access-guarded registration)
                1 -> {
                    item {
                        BetmoSectionHeroCard(
                            accentColor = ClassicalNavy,
                            backgroundImageRes = R.drawable.img_workshop_studio_1796895864516
                        ) {
                            BetmoAccentBadge(text = "آموزش و مسترکلاس", accentColor = ClassicalNavy)
                            Text(
                                text = "کارگاه‌های موسیقی (رایگان و غیررایگان)",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "کارگاه‌های رایگان برای عموم علاقه‌مندان و کارگاه‌های غیررایگان/تخصصی ویژه اعضای واجد شرایط.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite.copy(alpha = 0.90f)
                            )
                            OutlinedButton(
                                onClick = onOpenMusicEducation,
                                border = BorderStroke(1.dp, GoldLight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("workshops_open_education_btn")
                            ) {
                                Text("بازگشت به درگاه آموزش موسیقی و ARC Learning", color = GoldLight, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = freeOnlyFilter == null,
                                onClick = { freeOnlyFilter = null },
                                label = { Text("همه") },
                                modifier = Modifier.testTag("ws_filter_all")
                            )
                            FilterChip(
                                selected = freeOnlyFilter == true,
                                onClick = { freeOnlyFilter = true },
                                label = { Text("کارگاه‌های رایگان") },
                                modifier = Modifier.testTag("ws_filter_free")
                            )
                            FilterChip(
                                selected = freeOnlyFilter == false,
                                onClick = { freeOnlyFilter = false },
                                label = { Text("کارگاه‌های غیررایگان") },
                                modifier = Modifier.testTag("ws_filter_paid")
                            )
                        }
                    }
                    if (filteredWorkshops.isEmpty()) {
                        item {
                            BetmoEmptyStateCard(
                                title = "کارگاهی در این دسته ثبت نشده است",
                                subtitle = "کارگاه‌های رایگان و غیررایگان توسط مدیر مجموعه از پنل مدیریت اضافه می‌شوند.",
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
                                            Text(
                                                text = ws.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (ws.free) CampaignGreen.copy(alpha = 0.14f) else GoldAccent.copy(alpha = 0.25f)
                                            ) {
                                                Text(
                                                    text = if (ws.free) "رایگان" else ws.priceText.ifBlank { "غیررایگان" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (ws.free) CampaignGreen else DarkBrown,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (ws.instructor.isNotBlank()) Text("مدرس: ${ws.instructor}", style = MaterialTheme.typography.bodySmall, color = ClassicalNavy, fontWeight = FontWeight.SemiBold)
                                        if (ws.dateText.isNotBlank() || ws.timeText.isNotBlank()) Text("زمان: ${ws.dateText} ${ws.timeText}".trim(), style = MaterialTheme.typography.bodySmall)
                                        if (ws.location.isNotBlank()) Text("محل برگزاری: ${ws.location}", style = MaterialTheme.typography.bodySmall)
                                        if (ws.conditions.isNotBlank()) Text("شرایط شرکت: ${ws.conditions}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                                        if (ws.description.isNotBlank()) Text(ws.description, style = MaterialTheme.typography.bodyMedium)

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
                                            Text("ثبت‌نام در کارگاه", fontWeight = FontWeight.Bold)
                                        }
                                        if (ws.registrationLink.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { onOpenInAppUrl("ثبت‌نام ${ws.title}", ws.registrationLink) },
                                                border = BorderStroke(1.dp, DeepGold),
                                                modifier = Modifier.fillMaxWidth().height(46.dp)
                                            ) {
                                                Text("لینک ثبت‌نام تکمیلی", color = DarkBrown)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tab 2: ARC MUSIC inside Programs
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
                            onOpenMusicEducation = onOpenMusicEducation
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
                            onSubmitClinicRequest = { name, phone, instrumentName, issueDesc ->
                                onSubmitRequest(
                                    name,
                                    phone,
                                    "MUSIC_CLINIC",
                                    "کلینیک موسیقی ($instrumentName)",
                                    issueDesc
                                )
                            }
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
                Text(
                    text = "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده — ${eventItem.title}",
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it; regError = null },
                        label = { Text("نام و نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_reg_name_input")
                    )
                    OutlinedTextField(
                        value = regPhone,
                        onValueChange = { regPhone = it; regError = null },
                        label = { Text("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_reg_phone_input")
                    )
                    OutlinedTextField(
                        value = regInstrument,
                        onValueChange = { regInstrument = it },
                        label = { Text("نقش / ساز یا سبک اجرایی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_reg_instrument_input")
                    )
                    OutlinedTextField(
                        value = regDesc,
                        onValueChange = { regDesc = it; regError = null },
                        label = { Text("توضیحات، تشکل معرف یا عنوان قطعه") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("event_reg_desc_input")
                    )
                    if (regError != null) {
                        Text(regError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
                ) { Text("ثبت نهایی") }
            },
            dismissButton = {
                TextButton(onClick = { eventDialogTarget = null }) { Text("انصراف", color = DeepGold) }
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
            title = { Text("محدودیت سطح دسترسی عضویت", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium, color = DarkBrown) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            accessDeniedNotice = null
                            onRequireAuth(selectedTab)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        modifier = Modifier.testTag("programs_access_require_auth_btn")
                    ) { Text("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { accessDeniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { accessDeniedNotice = null }) { Text("بستن", color = DeepGold) }
                }
            } else null
        )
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
    onRequireAuth: () -> Unit = {}
) {
    var selectedColor by remember { mutableStateOf<String?>(null) }
    var ounBaManOnly by remember { mutableStateOf(false) }
    var campaignDialogTarget by remember { mutableStateOf<Campaign?>(null) }
    var deniedNotice by remember { mutableStateOf<String?>(null) }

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
            .background(CreamBg)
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
                Text(
                    text = "پویش‌های موسیقی MOK و «اون با من»",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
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
                        Text(
                            text = "پویش ویژه «اون با من»",
                            style = MaterialTheme.typography.titleSmall,
                            color = LuxuryBlack,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                LuxuryGoldButton(
                    onClick = onOpenOunBaMan,
                    darkStyle = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_open_oun_ba_man_btn")
                ) {
                    Text("ورود به ساختار چندلایه «اون با من» (۶ شاخه سبک)", fontWeight = FontWeight.Bold)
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
                                Text(label, color = WarmWhite, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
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
                                Text(label, color = WarmWhite, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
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
                            Text(
                                text = if (isActive) "من مسئولیتش را به عهده می‌گیرم / مشارکت" else "پویش غیرفعال است",
                                color = if (isActive) DarkBrown else Color.Gray,
                                fontWeight = FontWeight.Bold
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
            title = { Text("شرط مشارکت در پویش", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium, color = DarkBrown) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            deniedNotice = null
                            onRequireAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { deniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { deniedNotice = null }) { Text("بستن", color = DeepGold) }
                }
            } else null
        )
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
                            Text(
                                text = campaign.colorCategory,
                                color = WarmWhite,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) CampaignGreen.copy(alpha = 0.16f) else Color(0xFF9EA5B0).copy(alpha = 0.25f),
                            modifier = Modifier.testTag("campaign_status_badge_${campaign.id}")
                        ) {
                            Text(
                                text = if (isActive) "فعال (ACTIVE)" else "غیرفعال (INACTIVE)",
                                color = if (isActive) CampaignGreen else Color(0xFF4F5661),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (campaign.ounBaMan) {
                        Surface(shape = RoundedCornerShape(8.dp), color = GoldAccent.copy(alpha = 0.30f)) {
                            Text(
                                text = "اون با من",
                                color = DarkBrown,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Text(campaign.title, style = MaterialTheme.typography.titleLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                if (campaign.summary.isNotBlank()) {
                    Text(campaign.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (campaign.requirements.isNotEmpty()) {
                    Text(
                        text = "نیازمندی‌ها: ${campaign.requirements.joinToString(" • ") { "${it.instrument} (${it.count} نفر)" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClassicalNavy,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (campaign.startDate.isNotBlank() || campaign.endDate.isNotBlank()) {
                    Text(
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
            Text("اطلاعات پویش یافت نشد.", style = MaterialTheme.typography.titleMedium)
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
            .background(CreamBg)
            .testTag("campaign_detail_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BetmoSectionHeroCard(accentColor = bannerColor) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = WarmWhite.copy(alpha = 0.2f)) {
                        Text(campaign.colorCategory, color = WarmWhite, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = if (isActive) CampaignGreen else Color(0xFF5A616D)) {
                        Text(
                            text = if (isActive) "فعال (ACTIVE)" else "غیرفعال (INACTIVE)",
                            color = WarmWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (campaign.ounBaMan) {
                        Surface(shape = RoundedCornerShape(8.dp), color = GoldAccent) {
                            Text("اون با من", color = LuxuryBlack, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
                Text(campaign.title, style = MaterialTheme.typography.headlineSmall, color = GoldLight, fontWeight = FontWeight.Bold)
                if (campaign.summary.isNotBlank()) Text(campaign.summary, style = MaterialTheme.typography.bodyMedium, color = WarmWhite.copy(alpha = 0.9f))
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
                    if (campaign.description.isNotBlank()) Text(campaign.description, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    if (campaign.goals.isNotBlank()) Text("اهداف:\n${campaign.goals}", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    if (campaign.conditions.isNotBlank()) Text("شرایط مشارکت:\n${campaign.conditions}", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)

                    // نیازمندی‌های پویش (سازها، تعداد، پارت‌بندی)
                    if (campaign.requirements.isNotEmpty()) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.45f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("campaign_requirements_section"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "نیازمندی‌های پویش (ساز، تعداد و پارت‌بندی)",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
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
                                            Text(
                                                text = req.instrument,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold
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
                                                        Text(
                                                            text = part,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = DarkBrown,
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
                        Text(
                            text = "تالارها و فضاهای همکار: ${campaign.linkedVenueNames.joinToString("، ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TraditionalJade,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (campaign.startDate.isNotBlank() || campaign.endDate.isNotBlank()) {
                        Text("تاریخ شروع: ${campaign.startDate}  |  پایان: ${campaign.endDate}", style = MaterialTheme.typography.labelMedium, color = DeepGold)
                    }
                    if (campaign.contactInfo.isNotBlank()) {
                        Text("اطلاعات تماس پویش: ${campaign.contactInfo}", style = MaterialTheme.typography.bodySmall)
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
                        Text(
                            text = if (isActive) "من مسئولیتش را به عهده می‌گیرم / مشارکت" else "این پویش در حال حاضر غیرفعال است",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (campaign.registrationLink.isNotBlank()) {
                            LuxuryGoldButton(
                                onClick = { onOpenInAppUrl("ثبت‌نام ${campaign.title}", campaign.registrationLink) },
                                darkStyle = true,
                                modifier = Modifier.weight(1f)
                            ) { Text("لینک ثبت‌نام") }
                        }
                        if (campaign.participationLink.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl("مشارکت ${campaign.title}", campaign.participationLink) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("لینک مشارکت", color = DarkBrown) }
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
            title = { Text("شرط مشارکت در پویش", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium, color = DarkBrown) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            deniedNotice = null
                            onRequireAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { deniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { deniedNotice = null }) { Text("بستن", color = DeepGold) }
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
            Text(
                text = "پذیرش مسئولیت در «${campaign.title}»",
                color = DarkBrown,
                fontWeight = FontWeight.Bold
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
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_dialog_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_dialog_phone")
                )
                if (campaign.requirements.isNotEmpty()) {
                    Text(
                        text = "انتخاب ساز موردنیاز:",
                        style = MaterialTheme.typography.labelMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        campaign.requirements.forEachIndexed { idx, req ->
                            FilterChip(
                                selected = selectedReqIndex == idx,
                                onClick = { selectedReqIndex = idx },
                                label = { Text("${req.instrument} (${req.count})") },
                                modifier = Modifier.testTag("campaign_dialog_req_$idx")
                            )
                        }
                    }
                    Text(
                        text = "انتخاب پارت یا سطح اجرا:",
                        style = MaterialTheme.typography.labelMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableParts.forEachIndexed { pIdx, part ->
                            FilterChip(
                                selected = selectedPart == part,
                                onClick = { selectedPart = part },
                                label = { Text(part) },
                                modifier = Modifier.testTag("campaign_dialog_part_$pIdx")
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customInstrument,
                        onValueChange = { customInstrument = it },
                        label = { Text("ساز یا حوزه همکاری (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("توضیحات یا آمادگی زمانی") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
                Text("ثبت مشارکت")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = DeepGold) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicClinicContent(
    currentUserName: String,
    clinicProblems: List<MusicClinicProblemAxis> = SeedData.defaultMusicClinicProblems,
    clinicDraft: MusicClinicDraft = MusicClinicDraft(),
    onClinicDraftChange: (MusicClinicDraft) -> Unit = {},
    onSubmitClinicRequest: (userName: String, phone: String, instrumentName: String, issueDescription: String) -> Unit
) {
    val activeProblems = remember(clinicProblems) {
        clinicProblems
            .filter { it.active }
            .sortedBy { it.sortOrder }
            .ifEmpty { SeedData.defaultMusicClinicProblems }
    }
    var selectedProblemIds by remember { mutableStateOf(clinicDraft.selectedProblemIds) }
    var expandedProblemIds by remember { mutableStateOf(emptySet<String>()) }
    var userName by remember(currentUserName) {
        mutableStateOf(clinicDraft.name.ifBlank { currentUserName })
    }
    var phone by remember { mutableStateOf(clinicDraft.phone) }
    var problemDescription by remember {
        mutableStateOf(clinicDraft.problemDescription.ifBlank { clinicDraft.notes })
    }
    var extraNotes by remember { mutableStateOf(clinicDraft.extraNotes) }
    var hadPersistedDraft by remember {
        mutableStateOf(
            clinicDraft.phone.isNotBlank() ||
                clinicDraft.problemDescription.isNotBlank() ||
                clinicDraft.notes.isNotBlank() ||
                clinicDraft.extraNotes.isNotBlank() ||
                clinicDraft.selectedProblemIds.isNotEmpty()
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(clinicDraft) {
        val draftHasContent = clinicDraft.name.isNotBlank() ||
            clinicDraft.phone.isNotBlank() ||
            clinicDraft.problemDescription.isNotBlank() ||
            clinicDraft.notes.isNotBlank() ||
            clinicDraft.extraNotes.isNotBlank() ||
            clinicDraft.selectedProblemIds.isNotEmpty()
        if (draftHasContent) {
            hadPersistedDraft = true
            if (clinicDraft.selectedProblemIds.isNotEmpty()) selectedProblemIds = clinicDraft.selectedProblemIds
            if (clinicDraft.name.isNotBlank()) userName = clinicDraft.name
            if (clinicDraft.phone.isNotBlank()) phone = clinicDraft.phone
            val mergedDesc = clinicDraft.problemDescription.ifBlank { clinicDraft.notes }
            if (mergedDesc.isNotBlank()) problemDescription = mergedDesc
            if (clinicDraft.extraNotes.isNotBlank()) extraNotes = clinicDraft.extraNotes
        } else if (hadPersistedDraft) {
            hadPersistedDraft = false
            selectedProblemIds = emptySet()
            phone = ""
            problemDescription = ""
            extraNotes = ""
        }
    }

    val selectedTitles = remember(activeProblems, selectedProblemIds) {
        activeProblems.filter { it.id in selectedProblemIds }.map { it.title }
    }

    val syncDraft: (Set<String>, String, String, String, String) -> Unit = { ids, name, ph, desc, extra ->
        val summaryLabel = activeProblems.filter { it.id in ids }
            .joinToString("، ") { it.title }
            .ifBlank { "کلینیک موسیقی" }
        onClinicDraftChange(
            MusicClinicDraft(
                service = summaryLabel,
                name = name,
                phone = ph,
                notes = desc,
                selectedProblemIds = ids,
                problemDescription = desc,
                extraNotes = extra
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_clinic_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BetmoSectionHeroCard(
            accentColor = ContemporaryTeal,
            backgroundImageRes = R.drawable.img_workshop_studio_1796895864516
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("music_clinic_banner_items"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("بهبود نوازندگی", "ترمیم نوازندگی", "درمان نوازندگی").forEach { itemLabel ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Healing,
                            contentDescription = itemLabel,
                            tint = GoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = itemLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        BetmoLuxuryGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.2.dp, ContemporaryTeal.copy(alpha = 0.45f))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "لطفاً محورهای مرتبط را انتخاب کرده و در صورت تمایل شرح دقیق‌تری از مشکل خود ثبت کنید:",
                    style = MaterialTheme.typography.labelLarge,
                    color = ContemporaryTeal,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("music_clinic_focus_categories_card")
                )

                activeProblems.forEach { problem ->
                    val isSelected = problem.id in selectedProblemIds
                    val isExpanded = problem.id in expandedProblemIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) ContemporaryTeal.copy(alpha = 0.10f) else WarmWhite,
                        border = BorderStroke(
                            width = if (isSelected) 1.4.dp else 1.dp,
                            color = if (isSelected) ContemporaryTeal else GoldAccent.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clinic_problem_card_${problem.id}")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedProblemIds = if (isExpanded) {
                                            expandedProblemIds - problem.id
                                        } else {
                                            expandedProblemIds + problem.id
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        val nextIds = if (checked) {
                                            selectedProblemIds + problem.id
                                        } else {
                                            selectedProblemIds - problem.id
                                        }
                                        selectedProblemIds = nextIds
                                        validationError = null
                                        syncDraft(nextIds, userName, phone, problemDescription, extraNotes)
                                    },
                                    modifier = Modifier.testTag("clinic_problem_checkbox_${problem.id}")
                                )
                                Text(
                                    text = problem.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkBrown,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        expandedProblemIds = if (isExpanded) {
                                            expandedProblemIds - problem.id
                                        } else {
                                            expandedProblemIds + problem.id
                                        }
                                    },
                                    modifier = Modifier.testTag("clinic_problem_expand_${problem.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (isExpanded) "بستن توضیحات ${problem.title}" else "نمایش توضیحات ${problem.title}",
                                        tint = ContemporaryTeal
                                    )
                                }
                            }
                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (problem.description.isNotBlank()) {
                                        Text(
                                            text = problem.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DarkBrown.copy(alpha = 0.88f)
                                        )
                                    }
                                    if (problem.subgroups.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            problem.subgroups.forEach { sub ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = ParchmentCream,
                                                    border = BorderStroke(0.8.dp, ContemporaryTeal.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        text = "• $sub",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DarkBrown,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentCream,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_clinic_selected_summary")
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (selectedTitles.isEmpty()) {
                                "خلاصه موارد انتخاب‌شده: هنوز موردی انتخاب نشده است"
                            } else {
                                "موارد انتخاب‌شده (${selectedTitles.size}): ${selectedTitles.joinToString(" • ")}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                OutlinedTextField(
                    value = userName,
                    onValueChange = {
                        userName = it
                        validationError = null
                        syncDraft(selectedProblemIds, it, phone, problemDescription, extraNotes)
                    },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("music_clinic_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        validationError = null
                        syncDraft(selectedProblemIds, userName, it, problemDescription, extraNotes)
                    },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("music_clinic_phone_input")
                )
                OutlinedTextField(
                    value = problemDescription,
                    onValueChange = {
                        problemDescription = it
                        validationError = null
                        syncDraft(selectedProblemIds, userName, phone, it, extraNotes)
                    },
                    label = { Text("شرح مشکل (توضیح تجربه یا وضعیت فعلی)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("music_clinic_problem_desc_input")
                )
                OutlinedTextField(
                    value = extraNotes,
                    onValueChange = {
                        extraNotes = it
                        syncDraft(selectedProblemIds, userName, phone, problemDescription, it)
                    },
                    label = { Text("توضیحات تکمیلی و سابقه تمرین (اختیاری)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("music_clinic_notes_input")
                )
                if (validationError != null) {
                    Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                LuxuryGoldButton(
                    onClick = {
                        when {
                            userName.trim().isEmpty() -> validationError = "نام خود را وارد کنید."
                            phone.trim().length < 5 -> validationError = "شماره تماس معتبر وارد کنید."
                            selectedTitles.isEmpty() && problemDescription.isBlank() -> {
                                validationError = "لطفاً دست‌کم یک محور مشکل را انتخاب کنید یا شرح مشکل خود را بنویسید."
                            }
                            else -> {
                                syncDraft(
                                    selectedProblemIds,
                                    userName.trim(),
                                    phone.trim(),
                                    problemDescription.trim(),
                                    extraNotes.trim()
                                )
                                val targetLabel = selectedTitles.joinToString("، ")
                                    .ifBlank { "ارزیابی تخصصی کلینیک موسیقی" }
                                val fullIssue = buildString {
                                    if (selectedTitles.isNotEmpty()) {
                                        append("موارد انتخاب‌شده: ").append(selectedTitles.joinToString(" • "))
                                    }
                                    if (problemDescription.isNotBlank()) {
                                        if (isNotEmpty()) append("\n")
                                        append("شرح مشکل: ").append(problemDescription.trim())
                                    }
                                    if (extraNotes.isNotBlank()) {
                                        if (isNotEmpty()) append("\n")
                                        append("توضیحات تکمیلی: ").append(extraNotes.trim())
                                    }
                                }
                                onSubmitClinicRequest(userName.trim(), phone.trim(), targetLabel, fullIssue)
                            }
                        }
                    },
                    darkStyle = true,
                    modifier = Modifier.fillMaxWidth().testTag("music_clinic_submit_btn")
                ) {
                    Text("درخواست ارزیابی و مشاوره کلینیک موسیقی", fontWeight = FontWeight.Bold)
                }
            }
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
