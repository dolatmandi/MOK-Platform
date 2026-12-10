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
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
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
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ContactSettings
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.MediaItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserPosition
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoBottomAuthCard
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.InternalBannerStrip
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.clubAccentForGenre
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

@Composable
fun SarayeNavazandeganScreen(
    houses: List<InstrumentHouse>,
    selectedHouseId: String = "",
    contactSettings: ContactSettings,
    onSelectPrimaryHouse: (String) -> Unit = {},
    onOpenInternalSpace: (InstrumentHouse) -> Unit = {},
    onOpenPublicBargRizan: () -> Unit = {},
    onOpenContact: () -> Unit,
    onOpenHouseDetail: (String) -> Unit = {}
) {
    val activeHouses = remember(houses) {
        houses.filter { it.active }.sortedBy { it.sortOrder }
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg)))
            .testTag("saraye_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saraye_houses_header_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BetmoAccentBadge(text = "خانه‌های تخصصی موسیقی", accentColor = TraditionalJade)
                    Text(
                        text = "انتخاب و ورود به خانه‌های تخصصی",
                        style = MaterialTheme.typography.titleLarge,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "فضای گفت‌وگو و تعامل تخصصی نوازندگان و علاقه‌مندان در ۹ رشته تخصصی موسیقی.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                }
            }
        }

        itemsIndexed(activeHouses, key = { _, h -> h.id }) { idx, house ->
            val instrumentDrawable = instrumentDrawableForKey(house.id)
            StaggeredLuxuryReveal(index = idx) {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("house_card_${house.id}"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.42f)),
                    onClick = { onOpenHouseDetail(house.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (house.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = house.imageUrl,
                                contentDescription = house.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Image(
                                painter = painterResource(id = instrumentDrawable),
                                contentDescription = house.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = house.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "فضای تخصصی ارتباط و تعامل نوازندگان ${house.instrumentName.ifBlank { house.name }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "ورود به ${house.name}",
                            tint = DeepGold
                        )
                    }
                }
            }
        }

        item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
        item { Spacer(Modifier.height(72.dp)) }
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
    onOpenClubWorkspace: ((GenreClub) -> Unit)? = null
) {
    val canEnterClubChat = portalSession.isAngelsApproved
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val clubTabs = listOf("۱. عمومی", "۲. تخصصی", "۳. برگزان")
    val activePublicPrograms = remember(clubPublicPrograms) {
        clubPublicPrograms.filter { it.active }.sortedBy { it.sortOrder }
    }
    val clubMedia = remember(mediaItems) {
        mediaItems.filter { it.approved && it.active }
    }
    val clubAudioMedia = remember(clubMedia) {
        clubMedia.filter { it.mediaType.equals("AUDIO", ignoreCase = true) }
    }
    val clubBargEntries = remember(bargRizanEntries) {
        bargRizanEntries.filter { it.status == "APPROVED" }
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
            BetmoSectionHeroCard(
                accentColor = ContemporaryTeal,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                BetmoAccentBadge(text = "ساختار سه‌بخشی باشگاه‌ها", accentColor = ContemporaryTeal)
                Text(
                    text = "باشگاه‌ها",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "به تولیدات موسیقی کرمانشاه گوش بسپارید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.94f),
                    fontWeight = FontWeight.SemiBold
                )
                if (onOpenQuickAccess != null) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onOpenQuickAccess,
                        border = BorderStroke(1.dp, GoldLight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clubs_open_quick_access_btn")
                    ) {
                        Text(
                            text = "دسترسی سریع بخش‌های MOK",
                            color = GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = ContemporaryTeal,
                contentColor = GoldLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .testTag("clubs_tabs_row")
            ) {
                clubTabs.forEachIndexed { idx, tabLabel ->
                    Tab(
                        selected = selectedTabIndex == idx,
                        onClick = {
                            selectedTabIndex = idx
                        },
                        text = {
                            Text(
                                text = tabLabel,
                                color = if (selectedTabIndex == idx) GoldLight else WarmWhite.copy(alpha = 0.80f),
                                fontWeight = if (selectedTabIndex == idx) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("clubs_tab_$idx")
                    )
                }
            }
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

        when (selectedTabIndex) {
            0 -> {
                // Tab 0: عمومی — بدون محتوای شلوغ پیش‌فرض و قابل مدیریت از پنل مدیریت
                if (activePublicPrograms.isEmpty()) {
                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clubs_public_empty_state"),
                            shape = RoundedCornerShape(18.dp),
                            borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "بخش عمومی باشگاه‌ها",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "در حال حاضر برنامه عمومی برای نمایش منتشر نشده است؛ برنامه‌ها و محتوای عمومی باشگاه‌ها پس از ثبت از پنل مدیریت در این بخش نمایش داده می‌شوند.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkBrown.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(activePublicPrograms, key = { _, p -> "pub_prog_${p.id}" }) { idx, prog ->
                        StaggeredLuxuryReveal(index = idx) {
                            BetmoLuxuryGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("club_public_program_card_${prog.id}"),
                                shape = RoundedCornerShape(18.dp),
                                borderStroke = BorderStroke(1.2.dp, ContemporaryTeal.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = prog.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val metaText = listOf(prog.dateTimeText, prog.location)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                    if (metaText.isNotBlank()) {
                                        Text(
                                            text = metaText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ContemporaryTeal,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (prog.description.isNotBlank()) {
                                        Text(
                                            text = prog.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DarkBrown
                                        )
                                    }
                                    if (prog.details.isNotBlank()) {
                                        Text(
                                            text = prog.details,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Tab 1: تخصصی (۶ ژانر + گفتگوی تخصصی انجلسها + آرشیو صوتی و تصویری)
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clubs_angels_chat_notice"),
                        shape = RoundedCornerShape(16.dp),
                        borderStroke = BorderStroke(1.2.dp, if (canEnterClubChat) TraditionalJade else GoldAccent)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (canEnterClubChat) {
                                    "دسترسی کامل گفتگوی کلوب‌ها (انجلس تأییدشده)"
                                } else if (portalSession.position == UserPosition.ATLAS) {
                                    "دسترسی اطلس هنرمندان: مشاهده کلوب‌ها آزاد | گفتگوی کلوب مخصوص انجلسها"
                                } else {
                                    "اتاق گفتگوی تخصصی کلوب‌ها منحصراً ویژه اعضای تأییدشده دسته‌بندی «انجلسها» است"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canEnterClubChat) TraditionalJade else DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            if (!canEnterClubChat) {
                                Text(
                                    text = "برای ورود به اتاق گفتگوی کلوب‌ها لازم است عضویت شما در دسته‌بندی انجلسها (Angels) بررسی و تأیید شده باشد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepGold
                                )
                            }
                        }
                    }
                }
                itemsIndexed(clubs.filter { it.active }.sortedBy { it.sortOrder }, key = { _, c -> "spec_${c.id}" }) { idx, club ->
                    val joined = club.id in joinedClubIds
                    val clubAccent = clubAccentForGenre(club.id)
                    StaggeredLuxuryReveal(index = idx) {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_card_${club.id}"),
                            shape = RoundedCornerShape(18.dp),
                            borderStroke = BorderStroke(if (joined) 2.dp else 1.2.dp, if (joined) GoldAccent else clubAccent.copy(alpha = 0.35f))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Brush.horizontalGradient(listOf(clubAccent, LuxuryBlack)))
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = GoldAccent.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, GoldLight)
                                            ) {
                                                Icon(
                                                    Icons.Default.Groups,
                                                    contentDescription = null,
                                                    tint = GoldLight,
                                                    modifier = Modifier.padding(6.dp).size(20.dp)
                                                )
                                            }
                                            Column {
                                                Text(club.name, style = MaterialTheme.typography.titleMedium, color = WarmWhite, fontWeight = FontWeight.Bold)
                                                Text("سبک: ${club.genreName}", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                                            }
                                        }
                                        if (joined) {
                                            Surface(shape = RoundedCornerShape(10.dp), color = GoldAccent) {
                                                Text(
                                                    text = "عضو کلوب",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LuxuryBlack,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(club.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                    MusicalRhythmDivider(accentColor = clubAccent)
                                    if (onOpenClubWorkspace != null) {
                                        Button(
                                            onClick = { onOpenClubWorkspace(club) },
                                            colors = ButtonDefaults.buttonColors(containerColor = clubAccent, contentColor = WarmWhite),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .testTag("club_open_workspace_${club.id}")
                                        ) {
                                            Text("ورود به صفحه تخصصی، اعضا، قطعات و آرشیو کلوب", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        LuxuryGoldButton(
                                            onClick = { onToggleJoinClub(club.id) },
                                            darkStyle = !joined,
                                            height = 46.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("toggle_club_${club.id}")
                                        ) {
                                            Text(if (joined) "لغو عضویت" else "عضویت در کلوب", maxLines = 1, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onOpenInternalSpace(club) },
                                            border = BorderStroke(1.dp, if (canEnterClubChat) clubAccent else DeepGold.copy(alpha = 0.65f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("enter_club_internal_${club.id}")
                                        ) {
                                            Icon(Icons.Default.Forum, contentDescription = null, tint = if (canEnterClubChat) clubAccent else DeepGold)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (canEnterClubChat) "گفتگوی کلوب" else "گفتگو (انجلسها)",
                                                color = DarkBrown,
                                                maxLines = 1,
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
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clubs_media_section"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(1.2.dp, TraditionalJade.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BetmoAccentBadge(text = "پخش صوتی و تصویری باشگاه", accentColor = TraditionalJade)
                            Text(
                                text = "آرشیو معرفی صوتی و ویدئویی کلوب‌ها",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            if (clubMedia.isNotEmpty()) {
                                clubMedia.forEach { itemMedia ->
                                    val isAudio = itemMedia.mediaType.equals("AUDIO", ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ParchmentCream,
                                        border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.4f)),
                                        onClick = { onOpenVideo(itemMedia.id) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("clubs_media_item_${itemMedia.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isAudio) Icons.Default.AudioFile else Icons.Default.PlayCircle,
                                                contentDescription = if (isAudio) "پخش صوتی" else "پخش ویدئویی",
                                                tint = TraditionalJade
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(itemMedia.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                                val meta = listOf(if (isAudio) "فایل صوتی" else "ویدئو", itemMedia.genreTag, itemMedia.duration)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (clubAudioMedia.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CreamBg,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("clubs_audio_status_notice")
                                ) {
                                    Text(
                                        text = "وضعیت فایل‌های صوتی باشگاه: جایگاه پخش صوتی باشگاه‌ها آماده است؛ منبع و فایل‌های صوتی اختصاصی پس از تأیید و بارگذاری مدیریت منتشر می‌شوند.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DarkBrown,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Tab 2: برگزان (آثار منتخب ما + تولیدات موسیقی کرمانشاه + اجراها)
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clubs_barg_rizan_section"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BetmoAccentBadge(text = "برگزان و تولیدات باشگاه‌ها", accentColor = ContemporaryTeal)
                            Text(
                                text = "آثار منتخب ما",
                                style = MaterialTheme.typography.titleLarge,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("clubs_selected_works_title")
                            )
                            Text(
                                text = "به تولیدات موسیقی کرمانشاه گوش بسپارید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepGold,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (clubBargEntries.isEmpty()) {
                                Text(
                                    text = "آثار برگزیده باشگاه‌ها در صفحه کامل برگزان دسترس‌پذیر است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepGold
                                )
                            } else {
                                clubBargEntries.forEach { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ParchmentCream,
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                        onClick = { if (entry.mediaId.isNotBlank()) onOpenVideo(entry.mediaId) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(entry.title, style = MaterialTheme.typography.labelLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                                            Text("${entry.performerOrGroupName} • ${entry.genreOrInstrument}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                        }
                                    }
                                }
                            }
                            LuxuryGoldButton(
                                onClick = onOpenPublicBargRizan,
                                darkStyle = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clubs_open_barg_rizan_btn")
                            ) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = GoldLight)
                                Spacer(Modifier.width(6.dp))
                                Text("ورود به صفحه کامل برگزان", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onOpenPerformances,
                                border = BorderStroke(1.2.dp, ContemporaryTeal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("clubs_open_performances_btn")
                            ) {
                                Text("مشاهده بخش اجراها و سالن‌های کرمانشاه", color = ContemporaryTeal, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoBottomAuthCard(
                isAuthenticated = isAuthenticated,
                onOpenAuth = onOpenAuth,
                onOpenProfile = onOpenProfile,
                testTagPrefix = "clubs"
            )
        }
        item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
        item { Spacer(Modifier.height(72.dp)) }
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
                color = DarkBrown,
                fontWeight = FontWeight.Bold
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
