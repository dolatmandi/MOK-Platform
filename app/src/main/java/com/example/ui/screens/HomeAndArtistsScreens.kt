package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Artist
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.EventCountdownTimer
import com.example.data.model.ExternalLink
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.MediaItem
import com.example.data.model.MokSpaceMappings
import com.example.data.model.MusicEvent
import com.example.data.model.SeedData
import com.example.data.model.SpaceSubscriptionMember
import com.example.ui.components.AcousticWaveBannerOverlay
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoBottomAuthCard
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLinkActionCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.EventCountdownBanner
import com.example.ui.components.resolveVisibleCountdownTimers
import com.example.ui.components.FloatingMusicalAtmosphere
import com.example.ui.components.InternalBannerStrip
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.StageSpotlightBackdrop
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.goldShimmerSweep
import com.example.ui.components.instrumentDrawableForKey
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.ServerClock
import com.example.util.UrlUtils
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    categories: List<CategoryNode>,
    artists: List<Artist>,
    featuredMedia: List<MediaItem>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenMainSection: (String) -> Unit,
    onOpenInstrumentCategory: (String) -> Unit,
    onOpenMediaItem: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenPositions: () -> Unit = {},
    onOpenHouses: () -> Unit = {},
    onOpenClubs: () -> Unit = {},
    onOpenAmbassadorPortal: () -> Unit = {},
    onOpenAboutBtmo: () -> Unit = {},
    onOpenBand: () -> Unit = {},
    onOpenNews: () -> Unit = {},
    internalBanners: List<InternalBanner> = emptyList(),
    onOpenBannerRoute: (String) -> Unit = {},
    onOpenAtlasPortal: () -> Unit = {},
    onOpenColorfulPortal: () -> Unit = {},
    onOpenGoldenAngelsPortal: () -> Unit = {},
    onOpenSuggestions: () -> Unit = {},
    onOpenNotableMembers: () -> Unit = {},
    onOpenCreateOrgRequest: () -> Unit = {},
    onOpenProgramsTab: (Int) -> Unit = { _ -> },
    onOpenOunBaMan: () -> Unit = {},
    onOpenPaykarha: () -> Unit = {},
    onOpenMusicEducation: () -> Unit = {},
    onOpenClinicMusic: () -> Unit = { onOpenProgramsTab(3) },
    onOpenElevator: () -> Unit = {},
    onOpenBargRizan: () -> Unit = {},
    isAuthenticated: Boolean = false,
    onOpenAuth: (registerMode: Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenSupport: () -> Unit = onOpenContact,
    eventTimers: List<EventCountdownTimer> = emptyList(),
    onOpenStudentOnboarding: () -> Unit = {},
    onOpenChairs: () -> Unit = {},
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    events: List<MusicEvent> = emptyList(),
    homeEventsDisplayConfig: HomeEventsDisplayConfig? = null,
    onOpenEventDetail: (String) -> Unit = {},
    houses: List<InstrumentHouse> = emptyList(),
    activeSpaceMembers: List<SpaceSubscriptionMember> = emptyList()
) {
    val instrumentCats = remember(categories, houses, isEditor) {
        val baseCats = categories.filter { it.sectionType == "HOME_INSTRUMENT" && it.active }
            .ifEmpty { SeedData.homeInstrumentCategories }
        if (houses.isEmpty()) {
            baseCats
        } else {
            val houseById = houses.associateBy { it.id }
            val mappedBase = baseCats.mapNotNull { cat ->
                val resolvedHouseId = MokSpaceMappings.resolveHouseId(cat.id)
                val matchingHouse = houseById[resolvedHouseId]
                when {
                    matchingHouse == null -> cat
                    !matchingHouse.active && !isEditor -> null
                    else -> cat.copy(
                        title = cat.title.ifBlank { matchingHouse.name },
                        description = matchingHouse.description.ifBlank { cat.description },
                        imageUrl = matchingHouse.imageUrl.ifBlank { cat.imageUrl }
                    )
                }
            }
            val coveredHouseIds = mappedBase.map { MokSpaceMappings.resolveHouseId(it.id) }.toSet()
            val extraHouses = houses.filter { (isEditor || it.active) && it.id !in coveredHouseIds }
                .mapIndexed { idx, h ->
                    CategoryNode(
                        id = h.id,
                        parentId = "menu_home",
                        sectionType = "HOME_INSTRUMENT",
                        title = h.name,
                        slug = h.id,
                        description = h.description,
                        imageUrl = h.imageUrl,
                        sortOrder = 100L + idx,
                        active = h.active
                    )
                }
            mappedBase + extraHouses
        }
    }

    val reduceMotion = LocalReduceMotion.current
    val listState = rememberLazyListState()
    val parallaxOffset by remember(reduceMotion) {
        derivedStateOf {
            if (reduceMotion) 0f
            else if (listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset * 0.25f
            } else 120f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(WarmWhite, CreamBg, WarmWhite))
            )
    ) {
        FloatingMusicalAtmosphere(darkTheme = false)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact Welcome Banner (~1/3 size of previous hero banner)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp)
                        .testTag("home_hero_banner"),
                    shape = RoundedCornerShape(18.dp),
                    color = MokMidnight,
                    border = BorderStroke(1.3.dp, MetallicGoldBrush),
                    shadowElevation = 5.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MokMidnight, MokDeepNavy, MokMidnight)
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GoldAccent
                                ) {
                                    Text(
                                        text = "موسیقی کرمانشاه",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MokMidnight,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.mok_logo),
                                        contentDescription = "نشان رسمی MOK",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Text(
                                        text = "MOK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "به تشکل‌های موسیقی کرمانشاه خوش آمدید؛ اینجا موسیقی فقط شنیده نمی‌شود، بلکه زندگی می‌شود.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmWhite,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.testTag("home_hero_title")
                            )
                        }
                    }
                }
            }

            // Slim Stopwatch Festival Countdown Strip (links directly to festival details / events)
            val visibleHomeTimers = resolveVisibleCountdownTimers(
                timers = eventTimers,
                events = events,
                scopeKey = CountdownScope.ALL.key,
                nowMs = ServerClock.nowMs(),
                homeConfig = homeEventsDisplayConfig,
                isHomePlacement = true
            )
            val primaryFestivalTimer = visibleHomeTimers.firstOrNull()
            if (primaryFestivalTimer != null) {
                item {
                    var nowMs by remember(primaryFestivalTimer.id) { mutableLongStateOf(ServerClock.nowMs()) }
                    if (!reduceMotion) {
                        LaunchedEffect(primaryFestivalTimer.id, primaryFestivalTimer.targetEpochMs) {
                            while (true) {
                                nowMs = ServerClock.nowMs()
                                delay(1000L)
                            }
                        }
                    }
                    val linkedEvent = events.firstOrNull { it.id == primaryFestivalTimer.eventId }
                    val isCancelled = linkedEvent?.status?.equals(
                        com.example.data.model.EventLifecycleStatus.CANCELLED.key,
                        ignoreCase = true
                    ) == true
                    val remaining = primaryFestivalTimer.remainingAt(nowMs)
                    val clockText = when {
                        isCancelled -> "لغو شد"
                        remaining.isExpired -> "در حال برگزاری"
                        else -> {
                            val d = remaining.days.toString().padStart(2, '0')
                            val h = remaining.hours.toString().padStart(2, '0')
                            val m = remaining.minutes.toString().padStart(2, '0')
                            val s = remaining.seconds.toString().padStart(2, '0')
                            JalaliCalendar.toPersianDigits("$d : $h : $m : $s")
                        }
                    }
                    Surface(
                        onClick = {
                            if (primaryFestivalTimer.eventId.isNotBlank() && linkedEvent != null) {
                                onOpenEventDetail(primaryFestivalTimer.eventId)
                            } else {
                                onOpenProgramsTab(0)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MokDeepNavy,
                        border = BorderStroke(1.dp, GoldAccent),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("home_festival_countdown_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "شمارش معکوس جشنواره",
                                tint = GoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = primaryFestivalTimer.resolvedTitle().ifBlank { "جشنواره شب‌های موسیقی کرمانشاه" },
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MokMidnight,
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("home_festival_countdown_clock")
                            ) {
                                Text(
                                    text = clockText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldLight,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Smart Student Registration & Free-Thinking Chairs Featured Entry
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuxuryGoldButton(
                        onClick = onOpenStudentOnboarding,
                        darkStyle = false,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("home_student_onboarding_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = LuxuryBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "ثبت‌نام دانش‌آموزی",
                            style = MaterialTheme.typography.labelLarge,
                            color = LuxuryBlack,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenChairs,
                        border = BorderStroke(1.3.dp, ClassicalNavy),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = WarmWhite,
                            contentColor = ClassicalNavy
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("home_chairs_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = ClassicalNavy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "کرسی‌های آزاداندیشی",
                            style = MaterialTheme.typography.labelLarge,
                            color = ClassicalNavy,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Portals Section directly below Hero Banner (no label truncation)
            item {
                val portalItems = listOf(
                    HomePortalSpec(
                        tag = "home_portal_ambassador_btn",
                        title = "پورتال سفیران",
                        style = HomePortalStyle.FILLED_NAVY,
                        onClick = onOpenAmbassadorPortal
                    ),
                    HomePortalSpec(
                        tag = "home_portal_atlas_btn",
                        title = "اطلس هنرمندان",
                        style = HomePortalStyle.FILLED_GOLD,
                        onClick = onOpenAtlasPortal
                    ),
                    HomePortalSpec(
                        tag = "home_portal_golden_btn",
                        title = "Golden Angels",
                        style = HomePortalStyle.OUTLINED_GOLD,
                        onClick = onOpenGoldenAngelsPortal
                    ),
                    HomePortalSpec(
                        tag = "home_portal_btmo_btn",
                        title = "آشنایی با BTMO",
                        style = HomePortalStyle.OUTLINED_GOLD,
                        onClick = onOpenAboutBtmo
                    ),
                    HomePortalSpec(
                        tag = "home_portal_positions_btn",
                        title = "دسته‌بندی‌های عضویت",
                        style = HomePortalStyle.OUTLINED_GOLD,
                        onClick = onOpenPositions
                    ),
                    HomePortalSpec(
                        tag = "home_portal_news_btn",
                        title = "اخبار و اطلاعیه‌ها",
                        style = HomePortalStyle.FILLED_GOLD,
                        onClick = onOpenNews
                    ),
                    HomePortalSpec(
                        tag = "home_portal_suggestions_btn",
                        title = "پورتال پیشنهادات",
                        style = HomePortalStyle.OUTLINED_GOLD,
                        onClick = onOpenSuggestions
                    )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_portals_section"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "پرتال‌ها",
                            style = MaterialTheme.typography.titleLarge,
                            color = MokDeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "درگاه‌های عضویت، پیوند تشکل‌ها، اخبار، پیشنهادات و آشنایی با BTMO",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                    }
                    portalItems.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { spec ->
                                HomePortalPillButton(
                                    spec = spec,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Internal Announcement Banners (Home): exclude Farakhan & Barg-Rizan/Bargozidegan promo banners from Home ONLY
            val filteredHomeBanners = internalBanners.filter { banner ->
                val title = banner.title.trim()
                banner.id != "banner_kermanshah_nights" &&
                    banner.id != "banner_barg_rizan_month" &&
                    !banner.targetRouteKey.equals("BARG_RIZAN", ignoreCase = true) &&
                    !title.contains("فراخوان شب‌های موسیقی") &&
                    !title.contains("برگزیدگان") &&
                    !title.contains("برگ‌ریزان") &&
                    !title.contains("برگریزان")
            }
            if (filteredHomeBanners.isNotEmpty()) {
                item {
                    InternalBannerStrip(
                        banners = filteredHomeBanners,
                        placement = "HOME",
                        onOpenBannerRoute = onOpenBannerRoute
                    )
                }
            }

            // Program Sections (7 cards in 2-column grid matching layout)
            item {
                val programSections = listOf(
                    HomeProgramCardSpec(
                        tag = "home_section_community",
                        title = "جامعه شرکت‌کنندگان",
                        icon = Icons.Default.Groups,
                        iconBg = MokDeepNavy
                    ) { onOpenMainSection("community") },
                    HomeProgramCardSpec(
                        tag = "home_section_stores",
                        title = "فروشگاه‌ها",
                        icon = Icons.Default.Storefront,
                        iconBg = DeepGold
                    ) { onOpenMainSection("stores") },
                    HomeProgramCardSpec(
                        tag = "home_section_music_services",
                        title = "مراکز خدمات موسیقی",
                        icon = Icons.Default.MusicNote,
                        iconBg = MokDeepNavy
                    ) { onOpenMainSection("music-services") },
                    HomeProgramCardSpec(
                        tag = "home_section_saraye",
                        title = "سرای نوازندگان",
                        icon = Icons.Default.MusicNote,
                        iconBg = MokDeepNavy
                    ) { onOpenHouses() },
                    HomeProgramCardSpec(
                        tag = "home_section_performances",
                        title = "اجراها",
                        icon = Icons.Default.Stadium,
                        iconBg = MokDeepNavy
                    ) { onOpenMainSection("performances") },
                    HomeProgramCardSpec(
                        tag = "home_section_clubs",
                        title = "کلوب‌ها",
                        icon = Icons.Default.Groups,
                        iconBg = MokDeepNavy
                    ) { onOpenClubs() },
                    HomeProgramCardSpec(
                        tag = "home_section_programs",
                        title = "برنامه‌ها",
                        icon = Icons.Default.Event,
                        iconBg = DeepGold
                    ) { onOpenMainSection("programs") }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_program_sections"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MusicalRhythmDivider(accentColor = DeepGold)
                    Text(
                        text = "بخش‌های برنامه",
                        style = MaterialTheme.typography.titleLarge,
                        color = MokDeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "۱. جامعه شرکت‌کنندگان ۲. فروشگاه‌ها ۳. مراکز خدمات موسیقی ۴. سرای نوازندگان ۵. اجراها ۶. کلوب‌ها ۷. برنامه‌ها",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold
                    )
                    programSections.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { cardSpec ->
                                HomeProgramSectionCard(
                                    spec = cardSpec,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenBand,
                    border = BorderStroke(1.5.dp, MokDeepNavy),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = WarmWhite,
                        contentColor = MokDeepNavy
                    ),
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("home_band_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.LibraryMusic,
                        contentDescription = null,
                        tint = MokDeepNavy,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ساختار و دسته‌بندی Band (گروه‌ها و سبک‌ها)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MokDeepNavy,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Support & Invitation to Found a New Organization in MOK
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_create_org_invite_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = LuxuryBlack,
                    border = BorderStroke(1.5.dp, MetallicGoldBrush),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BetmoAccentBadge(text = "دعوت به ایجاد تشکل در MOK", accentColor = GoldAccent, lightText = false)
                        Text(
                            text = "«شما هم اگر علاقه‌مند به ایجاد تشکل در MOK هستید، به ما بپیوندید.»",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "دانش‌آموزان، دانشجویان، هنرمندان و علاقه‌مندان فعال موسیقی می‌توانند پیشنهاد تأسیس کانون یا تشکل جدید خود را برای بررسی و راه‌اندازی ثبت کنند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldLight.copy(alpha = 0.92f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenSupport,
                                border = BorderStroke(1.3.dp, GoldLight),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MokDeepNavy.copy(alpha = 0.85f),
                                    contentColor = GoldLight
                                ),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("home_support_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SupportAgent,
                                    contentDescription = null,
                                    tint = GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "پشتیبانی و راهنمایی",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center
                                )
                            }
                            LuxuryGoldButton(
                                onClick = onOpenCreateOrgRequest,
                                darkStyle = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("home_create_org_btn")
                            ) {
                                Text(
                                    text = "دعوت به ایجاد تشکل در MOK",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LuxuryBlack,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Instrument / Musician House Categories (1-to-1 synced with سرای نوازندگان)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MusicalRhythmDivider(accentColor = DeepGold)
                    Text(
                        text = "سازها و خانه‌های تخصصی موسیقی",
                        style = MaterialTheme.typography.titleLarge,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ورود مستقیم به سرای نوازندگان و خانه تخصصی هر ساز (${JalaliCalendar.toPersianDigits(instrumentCats.size.toString())} خانه)",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            val instrumentRows = instrumentCats.chunked(2)
            items(instrumentRows.size) { rowIdx ->
                val pair = instrumentRows[rowIdx]
                StaggeredLuxuryReveal(index = rowIdx) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { cat ->
                            val resolvedHouseId = MokSpaceMappings.resolveHouseId(cat.id)
                            val matchingHouse = houses.firstOrNull { MokSpaceMappings.matchesSameHouse(it.id, resolvedHouseId) }
                            val artistMatches = artists.count {
                                it.active && (
                                    it.categoryId == cat.id ||
                                        MokSpaceMappings.matchesSameHouse(it.categoryId, resolvedHouseId) ||
                                        (matchingHouse != null && it.instrument.contains(matchingHouse.instrumentName, ignoreCase = true))
                                    )
                            }
                            val memberMatches = activeSpaceMembers.count {
                                it.targetType.equals("HOUSE", true) &&
                                    MokSpaceMappings.matchesSameHouse(it.targetId, resolvedHouseId)
                            }
                            val count = artistMatches + memberMatches
                            InstrumentCategoryCard(
                                category = cat,
                                artistCount = count,
                                onClick = { onOpenInstrumentCategory(resolvedHouseId) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Contact Footer
            item {
                BetmoContactFooter(
                    contactSettings = contactSettings,
                    onOpenContactPage = onOpenContact
                )
            }

            // بخش ورود / ثبت‌نام در پایین صفحه خانه
            item {
                BetmoBottomAuthCard(
                    isAuthenticated = isAuthenticated,
                    onOpenAuth = onOpenAuth,
                    onOpenProfile = onOpenProfile,
                    testTagPrefix = "home"
                )
            }
        }
    }
}

private enum class HomePortalStyle {
    FILLED_NAVY,
    FILLED_GOLD,
    OUTLINED_NAVY,
    OUTLINED_GOLD
}

private data class HomePortalSpec(
    val tag: String,
    val title: String,
    val style: HomePortalStyle,
    val onClick: () -> Unit
)

@Composable
private fun HomePortalPillButton(
    spec: HomePortalSpec,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)
    val padding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    when (spec.style) {
        HomePortalStyle.FILLED_NAVY -> {
            Button(
                onClick = spec.onClick,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MokDeepNavy,
                    contentColor = WarmWhite
                ),
                contentPadding = padding,
                modifier = modifier
                    .heightIn(min = 52.dp)
                    .testTag(spec.tag)
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
        HomePortalStyle.FILLED_GOLD -> {
            Button(
                onClick = spec.onClick,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = MokMidnight
                ),
                contentPadding = padding,
                modifier = modifier
                    .heightIn(min = 52.dp)
                    .testTag(spec.tag)
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
        HomePortalStyle.OUTLINED_NAVY -> {
            OutlinedButton(
                onClick = spec.onClick,
                shape = shape,
                border = BorderStroke(1.2.dp, MokDeepNavy),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = WarmWhite,
                    contentColor = MokDeepNavy
                ),
                contentPadding = padding,
                modifier = modifier
                    .heightIn(min = 52.dp)
                    .testTag(spec.tag)
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
        HomePortalStyle.OUTLINED_GOLD -> {
            OutlinedButton(
                onClick = spec.onClick,
                shape = shape,
                border = BorderStroke(1.2.dp, DeepGold),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = WarmWhite,
                    contentColor = DarkBrown
                ),
                contentPadding = padding,
                modifier = modifier
                    .heightIn(min = 52.dp)
                    .testTag(spec.tag)
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

private data class HomeProgramCardSpec(
    val tag: String,
    val title: String,
    val icon: ImageVector,
    val iconBg: Color,
    val onClick: () -> Unit
)

@Composable
private fun HomeProgramSectionCard(
    spec: HomeProgramCardSpec,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier
            .heightIn(min = 82.dp)
            .testTag(spec.tag),
        shape = RoundedCornerShape(20.dp),
        containerColor = WarmWhite,
        borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.28f)),
        shadowElevation = 3.dp,
        onClick = spec.onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 82.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(spec.iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = GoldLight,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = MokDeepNavy,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QuickAccessHubScreen(
    contactSettings: ContactSettings,
    onOpenClubs: () -> Unit,
    onOpenBand: () -> Unit,
    onOpenMainSection: (String) -> Unit,
    onOpenPaykarha: () -> Unit,
    onOpenMusicEducation: () -> Unit,
    onOpenClinicMusic: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenFeedbackSupport: () -> Unit = onOpenMusicEducation,
    onOpenAboutBtmo: () -> Unit = {},
    onOpenSaraye: () -> Unit = { onOpenMainSection("houses") },
    onOpenPerformancesHalls: () -> Unit = { onOpenMainSection("performances") },
    onOpenPerformancesClubs: () -> Unit = onOpenClubs
) {
    val row1Items = listOf(
        HomeGridIconSpec("home_grid_band", "گروه‌نوازی", Icons.Default.LibraryMusic, DarkBrown, onOpenBand),
        HomeGridIconSpec("home_grid_stores", "فروشگاه‌ها", Icons.Default.Storefront, DeepGold) { onOpenMainSection("stores") },
        HomeGridIconSpec("home_grid_community", "تشکل‌ها", Icons.Default.Groups, TraditionalJade) { onOpenMainSection("community") },
        HomeGridIconSpec("home_grid_paykarha", "پای‌کارها", Icons.Default.VerifiedUser, StageBurgundy, onOpenPaykarha)
    )
    val row2Items = listOf(
        HomeGridIconSpec("home_grid_programs", "برنامه‌ها", Icons.Default.Event, FestivalAmber) { onOpenMainSection("programs") },
        HomeGridIconSpec("home_grid_clinic_music", "CLINIC MUSIC", Icons.Default.Healing, ContemporaryTeal, onOpenClinicMusic),
        HomeGridIconSpec("home_grid_arc_music", "ARC MUSIC", Icons.Default.GraphicEq, DeepGold) { onOpenMainSection("arc-music") },
        HomeGridIconSpec("home_grid_feedback_support", "انتقادات، پیشنهادات و پشتیبانی", Icons.Default.SupportAgent, ClassicalNavy, onOpenFeedbackSupport)
    )
    val entryCards = listOf(
        Triple("quick_entry_btmo", "BTMO" to "آشنایی با بتمو", Icons.Default.Hub to onOpenAboutBtmo),
        Triple("quick_entry_club", "کلوب" to "ارتباط هنرمندان", Icons.Default.Groups to onOpenPerformancesClubs),
        Triple("quick_entry_saraye", "سرای نوازنده‌ها" to "خانه‌های تخصصی سازها", Icons.Default.MusicNote to onOpenSaraye),
        Triple("quick_entry_hall", "تالار" to "مکان‌های اجرای موسیقی", Icons.Default.Stadium to onOpenPerformancesHalls)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg, WarmWhite)))
            .testTag("quick_access_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_clubs_featured_btn"),
                shape = RoundedCornerShape(20.dp),
                containerColor = LuxuryBlack,
                borderStroke = BorderStroke(1.5.dp, MetallicGoldBrush),
                enableShimmer = true,
                onClick = onOpenClubs
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GoldAccent,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.VideoLibrary,
                                contentDescription = "باشگاه‌ها",
                                tint = LuxuryBlack,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "باشگاه‌ها",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "به تولیدات موسیقی کرمانشاه گوش بسپارید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmWhite.copy(alpha = 0.92f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "ورود به باشگاه‌ها",
                        tint = GoldLight
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_main_grid_section"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MusicalRhythmDivider(accentColor = DeepGold)
                Text(
                    text = "دسترسی سریع بخش‌های MOK",
                    style = MaterialTheme.typography.titleLarge,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                StaggeredLuxuryReveal(index = 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_grid_row_1"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row1Items.forEach { spec ->
                            HomeMenuIconTile(
                                spec = spec,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                StaggeredLuxuryReveal(index = 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_grid_row_2"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row2Items.forEach { spec ->
                            HomeMenuIconTile(
                                spec = spec,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                entryCards.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (tag, labels, actionPair) ->
                            val (icon, onClickAction) = actionPair
                            BetmoLuxuryGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tag),
                                shape = RoundedCornerShape(16.dp),
                                containerColor = MokDeepNavy,
                                borderStroke = BorderStroke(1.2.dp, MetallicGoldBrush),
                                onClick = onClickAction
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(icon, contentDescription = labels.first, tint = GoldLight, modifier = Modifier.size(20.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(labels.first, style = MaterialTheme.typography.titleSmall, color = GoldLight, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text(labels.second, style = MaterialTheme.typography.labelSmall, color = WarmWhite.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact
            )
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

private data class HomeGridIconSpec(
    val tag: String,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit
)

@Composable
private fun HomeMenuIconTile(
    spec: HomeGridIconSpec,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier
            .height(104.dp)
            .testTag(spec.tag),
        shape = RoundedCornerShape(16.dp),
        containerColor = WarmWhite.copy(alpha = 0.96f),
        borderStroke = BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.30f)),
        shadowElevation = 4.dp,
        onClick = spec.onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(spec.accentColor, spec.accentColor.copy(alpha = 0.78f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.title,
                    tint = GoldLight,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = spec.title,
                style = MaterialTheme.typography.labelMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InstrumentCategoryCard(
    category: CategoryNode,
    artistCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoRes = instrumentDrawableForKey(category.id)
    val badgeText = if (artistCount > 0) {
        JalaliCalendar.toPersianDigits("$artistCount هنرمند")
    } else {
        "شاخه تخصصی"
    }
    BetmoLuxuryGlassCard(
        modifier = modifier
            .height(198.dp)
            .testTag("instrument_card_${category.id}"),
        shape = RoundedCornerShape(20.dp),
        containerColor = LuxuryBlack,
        borderStroke = BorderStroke(1.3.dp, MetallicGoldBrush),
        shadowElevation = 7.dp,
        enableShimmer = true,
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (category.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = category.imageUrl,
                    contentDescription = category.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = photoRes),
                    contentDescription = category.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                LuxuryBlack.copy(alpha = 0.42f),
                                LuxuryBlack.copy(alpha = 0.93f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LuxuryBlack.copy(alpha = 0.76f),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = category.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmWhite.copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun InstrumentCategoryScreen(
    category: CategoryNode,
    artists: List<Artist>,
    pages: List<CmsPage>,
    mediaItems: List<MediaItem>,
    links: List<ExternalLink>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenArtist: (String) -> Unit,
    onOpenMedia: (String) -> Unit,
    onOpenLink: (ExternalLink) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val categoryArtists = artists.filter { it.categoryId == category.id }
    val categoryPages = pages.filter { it.categoryId == category.id }
    val categoryMedia = mediaItems.filter { it.categoryId == category.id }
    val categoryLinks = links.filter { it.categoryId == category.id }
    val localPhoto = instrumentDrawableForKey(category.id)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = TraditionalJade,
                backgroundImageRes = localPhoto
            ) {
                if (category.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = category.imageUrl,
                        contentDescription = category.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Image(
                        painter = painterResource(id = localPhoto),
                        contentDescription = category.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                BetmoAccentBadge(text = "شاخه تخصصی ساز", accentColor = TraditionalJade)
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = category.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.9f)
                )
            }
        }

        if (categoryPages.isNotEmpty()) {
            items(categoryPages) { page ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(page.title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(page.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            MusicalRhythmDivider(accentColor = DeepGold)
            Text(
                text = "هنرمندان این بخش",
                style = MaterialTheme.typography.titleLarge,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
        }

        if (categoryArtists.isEmpty()) {
            item {
                BetmoEmptyStateCard(
                    title = "هنوز هنرمندی در دسته ${category.title} ثبت نشده است",
                    subtitle = "پروفایل نوازندگان و خوانندگان این شاخه از طریق پنل مدیریت MOK به‌روزرسانی می‌شود.",
                    isEditor = isEditor,
                    onOpenAdmin = onOpenAdmin,
                    onContactSupport = onOpenContact
                )
            }
        } else {
            items(categoryArtists) { artist ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("artist_card_${artist.id}"),
                    shape = RoundedCornerShape(18.dp),
                    onClick = { onOpenArtist(artist.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(GoldLight.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (artist.imageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = artist.imageUrl,
                                    contentDescription = artist.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Person, contentDescription = null, tint = DarkBrown)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(artist.name, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(artist.instrument, style = MaterialTheme.typography.labelMedium, color = DeepGold)
                            if (artist.biography.isNotBlank()) {
                                Text(
                                    text = artist.biography,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (categoryMedia.isNotEmpty()) {
            item {
                Text("ویدئوها و نمونه‌اجراهای مرتبط", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
            }
            items(categoryMedia) { media ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    onClick = { onOpenMedia(media.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = DeepGold, modifier = Modifier.size(34.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(media.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            if (media.description.isNotBlank()) {
                                Text(media.description, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        if (categoryLinks.isNotEmpty()) {
            item {
                Text("لینک‌های ارتباطی و تکمیلی", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
            }
            items(categoryLinks) { link ->
                BetmoLinkActionCard(link = link, onOpenLink = onOpenLink)
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artist: Artist?,
    contactSettings: ContactSettings,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenContact: () -> Unit
) {
    val context = LocalContext.current
    if (artist == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("اطلاعات هنرمند یافت نشد.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(GoldLight.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (artist.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = artist.imageUrl,
                                contentDescription = artist.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Person, contentDescription = null, tint = DarkBrown, modifier = Modifier.size(54.dp))
                        }
                    }
                    Text(artist.name, style = MaterialTheme.typography.headlineSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GoldLight.copy(alpha = 0.30f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = artist.instrument,
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (artist.biography.isNotBlank()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("بیوگرافی", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(artist.biography, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (artist.resume.isNotBlank()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("سوابق هنری و نمونه‌اجراها", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(artist.resume, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (artist.aparatLink.isNotBlank()) {
            item {
                LuxuryGoldButton(
                    onClick = { onOpenInAppUrl(artist.name, UrlUtils.toAparatEmbedUrl(artist.aparatLink)) },
                    darkStyle = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = GoldLight)
                    Spacer(Modifier.width(8.dp))
                    Text("مشاهده نمونه اجرای آپارات")
                }
            }
        }

        if (artist.socialLinks.isNotBlank()) {
            item {
                OutlinedButton(
                    onClick = { UrlUtils.openExternalBrowser(context, artist.socialLinks) },
                    border = BorderStroke(1.2.dp, DeepGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("شبکه‌های اجتماعی هنرمند", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (artist.contactInfo.isNotBlank()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("اطلاعات تماس مجاز", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(artist.contactInfo, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}
