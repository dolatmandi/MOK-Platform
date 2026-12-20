package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.BargRizanVideoSorter
import com.example.data.model.BargRizanVideoSourceType
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ContactSettings
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.MediaItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.UserPosition
import com.example.ui.components.BargRizanVideoStatsRow
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.MokVideoSearchBar
import com.example.ui.components.MokVideoSearchIconButton
import com.example.ui.components.shareMokVideoLink
import com.example.util.JalaliCalendar
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.InternalBannerStrip
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.UnifiedTwoIconMembershipCard
import com.example.ui.components.clubAccentForGenre
import com.example.ui.components.clubDrawableForGenre
import com.example.ui.components.instrumentDrawableForKey
import com.example.util.PosterMediaValidator
import com.example.util.UrlUtils
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

/**
 * Shared explanation card clarifying the difference between:
 * - خانه ساز (سرای نوازندگان): by Instrument, max 1 primary selection
 * - کلوب‌ها و باشگاه‌های موسیقی: by musical specialization (Angels-only Club Chat)
 */
@Composable
fun HouseVsClubDistinctionCard(modifier: Modifier = Modifier) {
    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("house_vs_club_distinction_card"),
        shape = RoundedCornerShape(18.dp),
        containerColor = ParchmentCream,
        borderStroke = BorderStroke(1.2.dp, GoldAccent)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BetmoAccentBadge(text = "سرای نوازندگان", accentColor = TraditionalJade)
                Text("در برابر", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                BetmoAccentBadge(text = "کلوب‌ها و باشگاه‌ها", accentColor = ContemporaryTeal)
            }
            Text(
                text = "تفاوت «سرای نوازندگان (خانه ساز)» و «کلوب‌ها و باشگاه‌های موسیقی»",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = "• خانه ساز (بر اساس ساز): هر نوازنده حداکثر یک خانه ساز اصلی را برای فعالیت تخصصی انتخاب می‌کند (دارای فضای داخلی گفتگو/تولید اثر و ویترین عمومی برگ\u200Cریزان).",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
            Text(
                text = "• کلوب‌ها و باشگاه‌ها (سنتی، پاپ، راک، کلاسیک، تلفیقی و محلی): مشاهده فضا و برنامه‌های کلوب برای اعضا آزاد است، اما ورود به اتاق گفتگوی کلوب منحصراً ویژه اعضای تأییدشده جایگاه «انجلسها» است.",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun SarayeNavazandeganScreen(
    houses: List<InstrumentHouse>,
    selectedHouseId: String,
    contactSettings: ContactSettings,
    onSelectPrimaryHouse: (String) -> Unit,
    onOpenInternalSpace: (InstrumentHouse) -> Unit,
    onOpenPublicBargRizan: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenHouseDetail: (String) -> Unit = {},
    portalSession: PortalAuthSession = PortalAuthSession(),
    onSaveHouse: ((InstrumentHouse) -> Unit)? = null,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitHouseMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    var audienceMode by remember { mutableStateOf("PRODUCE") } // "WATCH" or "PRODUCE"
    var editingHouseDialog by remember { mutableStateOf<Pair<Boolean, InstrumentHouse?>>(false to null) }
    val canManageHouses = portalSession.isAdminSession && portalSession.hasPermission("ARTISTS")
    val sarayeCms = com.example.ui.cms.LocalMokCmsConfig.current
    val sarayeEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg)))
            .testTag("saraye_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = TraditionalJade,
                backgroundImageRes = R.drawable.img_inst_tar_setar
            ) {
                BetmoAccentBadge(text = "۹ خانه تخصصی ساز", accentColor = TraditionalJade)
                Text(
                    text = "سرای نوازندگان (خانه‌های تخصصی ساز)",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "شاخه‌های تخصصی ۹ ساز برای گردهمایی، گفتگو، تولید آثار گروهی و معرفی آثار برگزیده به برگ\u200Cریزان. هر نوازنده یک خانه ساز اصلی انتخاب می‌کند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.90f)
                )
            }
        }

        item {
            DualAudienceModeCard(
                sectionTitle = "تفکیک مخاطبان سرای نوازندگان",
                selectedMode = audienceMode,
                onSelectMode = { audienceMode = it },
                watchSummary = "حالت مشاهده و تماشا: آشنایی با ۹ خانه ساز و تماشای آثار عمومی هنرمندان در برگ\u200Cریزان (مناسب عموم علاقه‌مندان).",
                produceSummary = "حالت ورود و مشارکت در تولید: انتخاب خانه ساز اصلی، هم‌نوازی گروهی و ورود به فضای داخلی تولید اثر.",
                testTagPrefix = "saraye"
            )
        }

        item { HouseVsClubDistinctionCard() }

        item {
            UnifiedTwoIconMembershipCard(
                entitlementKey = "HOUSE_MEMBER",
                sectionTitleFa = "عضویت و تمدید سرای نوازنده‌ها (۳۰ روزه)",
                sectionSubtitleFa = "با تأیید کارشناس، اشتراک ۳۰ روزه سرای نوازنده‌ها فعال شده و دسترسی مجاز برای BTMO باز می‌شود.",
                overview = unifiedMembershipOverview,
                portalSession = portalSession,
                isBusy = isMembershipBusy,
                requiresNationalId = false,
                showBtmoBadge = true,
                onRequireAuth = onRequireAuthForMembership,
                onSubmitRequest = onSubmitHouseMembership,
                tagPrefix = "saraye_house"
            )
        }

        val visibleHouses = houses.filter {
            it.active && (!sarayeCms.isHidden("house_card_${it.id}") || sarayeEditor.canEditCms)
        }.sortedBy { it.sortOrder }

        itemsIndexed(visibleHouses, key = { _, h -> h.id }) { idx, house ->
            val houseVisId = "house_card_${house.id}"
            val isHouseHidden = sarayeCms.isHidden(houseVisId)
            val isPrimary = selectedHouseId == house.id
            val instrumentDrawable = instrumentDrawableForKey(house.id)
            StaggeredLuxuryReveal(index = idx) {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isHouseHidden) 0.45f else 1f)
                        .testTag("house_card_${house.id}"),
                    shape = RoundedCornerShape(20.dp),
                    borderStroke = BorderStroke(
                        if (isPrimary) 2.2.dp else 1.2.dp,
                        if (isPrimary) GoldAccent else DeepGold.copy(alpha = 0.35f)
                    )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        // Photographic Instrument Atelier Banner
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            Image(
                                painter = painterResource(id = instrumentDrawable),
                                contentDescription = house.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                LuxuryBlack.copy(alpha = 0.45f),
                                                LuxuryBlack.copy(alpha = 0.90f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopStart)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BetmoAccentBadge(
                                    text = "ساز تخصصی: ${house.instrumentName}",
                                    accentColor = TraditionalJade
                                )
                                if (isPrimary) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = GoldAccent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LuxuryBlack, modifier = Modifier.size(14.dp))
                                            Text("خانه اصلی من", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = GoldAccent.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, GoldLight)
                                ) {
                                    Icon(
                                        Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = GoldLight,
                                        modifier = Modifier.padding(6.dp).size(18.dp)
                                    )
                                }
                                Text(
                                    text = house.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmWhite,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(house.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)

                            // Dual-Space Callout (Internal vs Public Showcase)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ParchmentCream,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "فضای داخلی: هم‌نوازی و گفتگو",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TraditionalJade.copy(alpha = 0.12f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "ویترین عمومی: برگ\u200Cریزان",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TraditionalJade,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (house.internalSpaceNote.isNotBlank()) {
                                Text(
                                    text = house.internalSpaceNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            MusicalRhythmDivider(accentColor = DeepGold)

                            if (audienceMode == "WATCH") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onOpenHouseDetail(house.id) },
                                        border = BorderStroke(1.dp, TraditionalJade),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text("آشنایی و تماشای خانه ساز", color = TraditionalJade, maxLines = 1)
                                    }
                                    Button(
                                        onClick = onOpenPublicBargRizan,
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Icon(Icons.Default.VideoLibrary, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("تماشا در برگ\u200Cریزان", maxLines = 1)
                                    }
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onSelectPrimaryHouse(house.id) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPrimary) DeepGold else DarkBrown,
                                            contentColor = WarmWhite
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("select_primary_house_${house.id}")
                                    ) {
                                        Text(
                                            text = if (isPrimary) "انتخاب‌شده (اصلی)" else "انتخاب به عنوان خانه اصلی",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenInternalSpace(house) },
                                        border = BorderStroke(1.dp, DeepGold),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("enter_house_internal_${house.id}")
                                    ) {
                                        Icon(Icons.Default.Forum, contentDescription = null, tint = DeepGold)
                                        Spacer(Modifier.width(4.dp))
                                        Text("فضای داخلی", color = TextPrimary, maxLines = 1)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onOpenHouseDetail(house.id) },
                                        border = BorderStroke(1.dp, TraditionalJade),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) {
                                        Text("صفحه خانه ساز", color = TraditionalJade, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenPublicBargRizan,
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) {
                                        Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = DeepGold)
                                        Spacer(Modifier.width(4.dp))
                                        Text("برگ\u200Cریزان", color = TextPrimary, maxLines = 1)
                                    }
                                }
                            }
                            if (canManageHouses && onSaveHouse != null) {
                                GlobalAdminCardActionsRow(
                                    onEdit = { editingHouseDialog = true to house },
                                    onDelete = null,
                                    editTag = "saraye_admin_edit_house_${house.id}",
                                    visibilityComponentId = houseVisId,
                                    visibilityTitleFa = house.name,
                                    visibilityTag = "saraye_admin_eye_house_${house.id}"
                                )
                            }
                        }
                    }
                }
            }
        }

        item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (editingHouseDialog.first && canManageHouses && onSaveHouse != null) {
        HouseOrClubEditDialog(
            initialHouse = editingHouseDialog.second,
            initialClub = null,
            isHouse = true,
            onDismiss = { editingHouseDialog = false to null },
            onSaveHouse = { h ->
                onSaveHouse(h)
                editingHouseDialog = false to null
            },
            onSaveClub = {}
        )
    }
}

@Composable
fun ClubsScreen(
    clubs: List<GenreClub>,
    joinedClubIds: Set<String>,
    contactSettings: ContactSettings,
    onToggleJoinClub: (String) -> Unit,
    onOpenInternalSpace: (GenreClub) -> Unit,
    onOpenPublicBargRizan: () -> Unit,
    onOpenContact: () -> Unit,
    portalSession: PortalAuthSession = PortalAuthSession(),
    internalBanners: List<InternalBanner> = emptyList(),
    onOpenBannerRoute: (String) -> Unit = {},
    mediaItems: List<MediaItem> = emptyList(),
    bargRizanEntries: List<BargRizanMonthlyEntry> = emptyList(),
    onOpenVideo: (String) -> Unit = {},
    onOpenPerformances: () -> Unit = {},
    isAuthenticated: Boolean = portalSession.authenticated,
    onOpenAuth: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenQuickAccess: (() -> Unit)? = null,
    eventTimers: List<com.example.data.model.EventCountdownTimer> = emptyList(),
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    clubPublicPrograms: List<ClubPublicProgram> = emptyList(),
    currentUserName: String = "",
    onOpenBtmo: () -> Unit = {},
    onOpenSpecializedClubs: () -> Unit = {},
    onOpenGeneralClub: () -> Unit = {},
    onOpenEvents: () -> Unit = {},
    onSubmitClubMembership: (userName: String, phone: String, targetTitle: String, description: String) -> Unit = { _, _, _, _ -> },
    onSaveClub: ((GenreClub) -> Unit)? = null,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitClubMembershipUnified: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    var editingClubDialog by remember { mutableStateOf<Pair<Boolean, GenreClub?>>(false to null) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val canManageClubs = !portalSession.isRevoked &&
        portalSession.isAdminSession &&
        (portalSession.isAdminOrOwner ||
            portalSession.hasPermission("ARTISTS") ||
            portalSession.hasPermission("VENUES") ||
            portalSession.hasPermission("CLUBS"))
    val clubsCms = com.example.ui.cms.LocalMokCmsConfig.current
    val clubSectionBars = remember {
        listOf(
            Triple("clubs_bar_public", "عمومی", Icons.Default.Groups),
            Triple("clubs_bar_specialized", "تخصصی", Icons.Default.MusicNote),
            Triple("clubs_bar_barg_rizan", "برگزیدگان", Icons.Default.VideoLibrary),
            Triple("clubs_bar_events", "رویداد", Icons.Default.Event)
        )
    }
    val matchingClubs = remember(clubs, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else clubs.filter {
            it.active && BargRizanVideoSorter.matchesQuery(searchQuery, it.name, it.description, it.genreName)
        }
    }
    val matchingClubVideos = remember(mediaItems, searchQuery, canManageClubs) {
        if (searchQuery.isBlank()) emptyList()
        else mediaItems.filter {
            (it.approved || canManageClubs) && BargRizanVideoSorter.matchesQuery(
                searchQuery,
                it.title,
                it.description,
                it.genreTag,
                it.instrumentTag,
                it.categoryId
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg)))
            .testTag("clubs_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                BetmoSectionHeroCard(
                    accentColor = ContemporaryTeal,
                    backgroundImageRes = R.drawable.img_hero_music_world
                ) {
                    Text(
                        text = "باشگاه‌ها؛ به تولیدات موسیقی کرمانشاه گوش بسپارید",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier
                            .padding(end = 44.dp)
                            .testTag("clubs_banner_text")
                    )
                }
                MokVideoSearchIconButton(
                    isExpanded = searchExpanded,
                    hasActiveQuery = searchQuery.isNotBlank(),
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded && searchQuery.isNotBlank()) searchQuery = ""
                    },
                    darkSurface = true,
                    testTagName = "clubs_search_toggle_btn",
                    contentDescriptionText = "جست‌وجو در باشگاه‌ها و ویدئوهای کلوب",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                )
            }
        }

        if (searchExpanded || searchQuery.isNotBlank()) {
            item(key = "clubs_search_bar") {
                MokVideoSearchBar(
                    visible = true,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "جست‌وجو در ویدئوها و موضوعات باشگاه‌ها...",
                    darkSurface = false,
                    testTagPrefix = "clubs_search"
                )
            }
        }

        if (searchQuery.isNotBlank()) {
            if (matchingClubs.isEmpty() && matchingClubVideos.isEmpty()) {
                item(key = "clubs_search_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, ContemporaryTeal.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clubs_search_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "موردی با عبارت «${searchQuery.trim()}» در باشگاه‌ها یافت نشد.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            OutlinedButton(
                                onClick = { searchQuery = "" },
                                border = BorderStroke(1.dp, ContemporaryTeal),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("clubs_search_empty_clear_btn")
                            ) {
                                Text("پاک کردن جست‌وجو", color = ContemporaryTeal)
                            }
                        }
                    }
                }
            } else {
                if (matchingClubVideos.isNotEmpty()) {
                    item(key = "clubs_search_videos_header") {
                        Text(
                            text = "ویدئوهای مرتبط (${JalaliCalendar.toPersianDigits(matchingClubVideos.size.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    itemsIndexed(matchingClubVideos, key = { _, m -> "clubs_search_video_${m.id}" }) { _, media ->
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clubs_search_video_card_${media.id}"),
                            shape = RoundedCornerShape(16.dp),
                            borderStroke = BorderStroke(1.dp, ContemporaryTeal.copy(alpha = 0.4f)),
                            onClick = { onOpenVideo(media.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = media.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                if (media.description.isNotBlank()) {
                                    Text(
                                        text = media.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DarkBrown.copy(alpha = 0.82f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BargRizanVideoStatsRow(
                                        viewCount = media.viewCount,
                                        likesCount = media.likesCount,
                                        commentsCount = media.commentsCount,
                                        likedByMe = media.likedByMe
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val link = BargRizanVideoSorter.buildShareUrl(
                                                section = "clubs",
                                                videoType = BargRizanVideoSourceType.MEDIA.apiKey,
                                                videoId = media.id
                                            )
                                            shareMokVideoLink(context, media.title, link)
                                        },
                                        border = BorderStroke(0.8.dp, ContemporaryTeal.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("clubs_video_share_${media.id}")
                                    ) {
                                        Text("اشتراک", style = MaterialTheme.typography.labelSmall, color = ContemporaryTeal)
                                    }
                                }
                            }
                        }
                    }
                }
                if (matchingClubs.isNotEmpty()) {
                    item(key = "clubs_search_clubs_header") {
                        Text(
                            text = "باشگاه‌های مرتبط (${JalaliCalendar.toPersianDigits(matchingClubs.size.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    itemsIndexed(matchingClubs, key = { _, c -> "clubs_search_club_${c.id}" }) { _, club ->
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clubs_search_club_card_${club.id}"),
                            shape = RoundedCornerShape(16.dp),
                            borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                            onClick = { onOpenInternalSpace(club) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(club.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                if (club.description.isNotBlank()) {
                                    Text(
                                        text = club.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DarkBrown.copy(alpha = 0.82f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            UnifiedTwoIconMembershipCard(
                entitlementKey = "CLUB_MEMBER",
                sectionTitleFa = "عضویت و تمدید کلوب‌های تخصصی (۳۰ روزه)",
                sectionSubtitleFa = "عضویت ۳۰ روزه کلوب‌ها پس از تأیید کارشناس فعال شده و دسترسی مجاز برای BTMO نمایش داده می‌شود.",
                overview = unifiedMembershipOverview,
                portalSession = portalSession,
                isBusy = isMembershipBusy,
                requiresNationalId = false,
                showBtmoBadge = true,
                onRequireAuth = onRequireAuthForMembership,
                onSubmitRequest = onSubmitClubMembershipUnified,
                tagPrefix = "clubs_section"
            )
        }

        if (internalBanners.isNotEmpty()) {
            item {
                InternalBannerStrip(
                    banners = internalBanners,
                    placement = "CLUBS",
                    onOpenBannerRoute = onOpenBannerRoute
                )
            }
        }

        itemsIndexed(clubSectionBars, key = { _, item -> item.first }) { idx, (tag, label, iconVec) ->
            StaggeredLuxuryReveal(index = idx) {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 62.dp)
                        .testTag(tag),
                    shape = RoundedCornerShape(16.dp),
                    borderStroke = BorderStroke(1.2.dp, ContemporaryTeal.copy(alpha = 0.45f)),
                    onClick = {
                        when (tag) {
                            "clubs_bar_public" -> onOpenGeneralClub()
                            "clubs_bar_specialized" -> onOpenSpecializedClubs()
                            "clubs_bar_barg_rizan" -> onOpenPublicBargRizan()
                            "clubs_bar_events" -> onOpenEvents()
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ContemporaryTeal.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ContemporaryTeal.copy(alpha = 0.4f))
                        ) {
                            Icon(
                                imageVector = iconVec,
                                contentDescription = label,
                                tint = ContemporaryTeal,
                                modifier = Modifier.padding(8.dp).size(22.dp)
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "انتخاب $label",
                            tint = DeepGold
                        )
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .testTag("clubs_enter_btmo_btn"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.5.dp, GoldAccent),
                onClick = onOpenBtmo
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LuxuryBlack,
                        border = BorderStroke(1.2.dp, GoldAccent),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = "ورود به BTMO",
                                tint = GoldLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Text(
                        text = "ورود به BTMO",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = DeepGold
                    )
                }
            }
        }

        if (canManageClubs && onSaveClub != null) {
            item(key = "clubs_admin_add_banner") {
                GlobalAdminAddButton(
                    label = "مدیریت سریع کلوب‌های سبک",
                    testTagName = "clubs_admin_add_btn",
                    onClick = { editingClubDialog = true to null }
                )
            }
            itemsIndexed(clubs.sortedBy { it.sortOrder }, key = { _, c -> "club_admin_row_${c.id}" }) { _, club ->
                val clubVisId = "club_card_${club.id}"
                val isClubHidden = clubsCms.isHidden(clubVisId) || !club.active
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isClubHidden) 0.45f else 1f)
                        .testTag("clubs_admin_card_${club.id}"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(club.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        if (club.description.isNotBlank()) {
                            Text(
                                text = club.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        GlobalAdminCardActionsRow(
                            onEdit = { editingClubDialog = true to club },
                            onDelete = null,
                            editTag = "clubs_admin_edit_${club.id}",
                            visibilityComponentId = clubVisId,
                            visibilityTitleFa = club.name,
                            visibilityTag = "clubs_admin_eye_${club.id}"
                        )
                    }
                }
            }
        }

        item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (editingClubDialog.first && canManageClubs && onSaveClub != null) {
        HouseOrClubEditDialog(
            initialHouse = null,
            initialClub = editingClubDialog.second,
            isHouse = false,
            onDismiss = { editingClubDialog = false to null },
            onSaveHouse = {},
            onSaveClub = { club ->
                onSaveClub(club)
                editingClubDialog = false to null
            }
        )
    }
}

@Composable
internal fun DualAudienceModeCard(
    sectionTitle: String,
    selectedMode: String,
    onSelectMode: (String) -> Unit,
    watchSummary: String,
    produceSummary: String,
    testTagPrefix: String
) {
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_dual_audience_card"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedMode == "WATCH",
                    onClick = { onSelectMode("WATCH") },
                    label = { Text("۱. مشاهده و تماشا", maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("${testTagPrefix}_mode_watch")
                )
                FilterChip(
                    selected = selectedMode == "PRODUCE",
                    onClick = { onSelectMode("PRODUCE") },
                    label = { Text("۲. ورود و مشارکت تولید", maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("${testTagPrefix}_mode_produce")
                )
            }
            Text(
                text = if (selectedMode == "WATCH") watchSummary else produceSummary,
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.88f)
            )
        }
    }
}
