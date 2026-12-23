package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AudioRoomAccessLevel
import com.example.data.model.AudioRoomItem
import com.example.data.model.CategoryNode
import com.example.data.model.ChatMessage
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.ExternalLink
import com.example.data.model.HallAudienceReactionType
import com.example.data.model.HallMediaConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.MusicEvent
import com.example.ui.components.HallInteractiveRoomSection
import com.example.ui.components.LiveAudioRoomsSection
import com.example.ui.components.SectionMembershipUserCard
import com.example.ui.halls.MusicHallsHubBlock
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.Venue
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLinkActionCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.GlobalAdminDeleteConfirmDialog
import com.example.ui.components.InternalBannerStrip
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.SlimEventCountdownBar
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.clubDrawableForGenre
import com.example.ui.components.formatCompactClock
import com.example.ui.components.instrumentDrawableForKey
import com.example.ui.components.venueAccentForType
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.ServerClock
import com.example.util.UrlUtils
import kotlinx.coroutines.delay

@Suppress("UNUSED_PARAMETER")
@Composable
fun ArkMusicProgramContent(
    categories: List<CategoryNode> = emptyList(),
    events: List<MusicEvent> = emptyList(),
    onOpenSubsection: (String) -> Unit = {},
    onOpenCoreSection: (String) -> Unit = {},
    onOpenTalentPlan: () -> Unit = {},
    onOpenWorkshops: () -> Unit = {},
    onOpenAboutBtmo: () -> Unit = {},
    onOpenPerformances: () -> Unit = {},
    onOpenClubs: () -> Unit = {},
    onOpenHouses: () -> Unit = {},
    showSubsections: Boolean = true,
    onOpenMusicEducation: () -> Unit = {},
    onOpenMusicNights: () -> Unit = {},
    currentUserName: String = "",
    defaultPhone: String = "",
    onSubmitRequest: (
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String
    ) -> Unit = { _, _, _, _, _ -> }
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BetmoSectionHeroCard(
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_hero_music_world,
                modifier = Modifier.testTag("ark_music_hero")
            ) {
                BetmoAccentBadge(text = "برنامه‌های تخصصی استعدادیابی", accentColor = ClassicalNavy)
                MokText(
                    text = "آرک موزیک | طرح بزرگ استعدادیابی موسیقی",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.testTag("art_music_main_title")
                )
                MokText(
                    text = "کشف استعداد • شکوفایی استعداد • پرورش استعداد • ساخت استعداد",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }

            // 4 Exact ART MUSIC Talent Branches
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ark_talent_pillars_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.6f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Branch 1: کشف استعداد (with BRANDING and dark-blue TRYNG clickable cards)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StageBurgundy.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, StageBurgundy.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ark_pillar_discovery")
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MokText(
                                text = "۱. کشف استعداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = StageBurgundy,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "این افراد چون دارای استعداد ذاتی هستند در معرض آموزش ناخودآگاه موسیقی قرار می‌گیرند و این افراد در صورت کشف یا افزودن سواد موسیقی به توانایی‌شان می‌توانند بدرخشند. اگر احساس می‌کنید دارای استعداد هستید و منتظر کشف شدن هستید، با شرکت در بخش برندینگ وارد این فاز از آرک موزیک شوید تا برای شما موسیقی، ویدیو و ترک صوتی تهیه شود و شما وارد فضای تولید محتوا شوید. و اگر هنوز شک و شبهه‌ای در توانایی شما وجود داشته باشد، با رفتن به فضای TRYNG و شرکت در رویدادهای مرتبط می‌توانید در این راه قدم بردارید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = onOpenMusicEducation,
                                    shape = RoundedCornerShape(12.dp),
                                    color = WarmWhite,
                                    border = BorderStroke(1.4.dp, StageBurgundy.copy(alpha = 0.55f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("art_card_branding")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        MokText(
                                            text = "BRANDING",
                                            fontFamily = CinzelFontFamily,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = StageBurgundy,
                                            fontWeight = FontWeight.Normal,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        MokText(
                                            text = "آموزش موسیقی BTMO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onOpenMusicNights,
                                    shape = RoundedCornerShape(12.dp),
                                    color = MokDeepNavy,
                                    border = BorderStroke(1.4.dp, GoldAccent),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("art_card_tryng")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        MokText(
                                            text = "TRYNG",
                                            fontFamily = CinzelFontFamily,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = GoldLight,
                                            fontWeight = FontWeight.Normal,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        MokText(
                                            text = "شب‌های موسیقی کرمانشاه",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmWhite,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Branch 2: شکوفایی استعداد (with clickable LEARNING card)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ClassicalNavy.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ark_pillar_blooming")
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MokText(
                                text = "۲. شکوفایی استعداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "این افراد دارای استعدادی ذاتی هستند که به دلایل مختلف پوشیده و پنهان است. از جمله این عوامل، عوامل محیطی، خانوادگی و یا عدم دریافت آموزش صحیحی است. این افراد با شناسایی باید در سیستم LEARNING وارد این فاز از آرک موزیک شوند و برای شکوفا شدن استعدادشان گام بردارند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            ArtMusicLearningCard(
                                onClick = onOpenMusicEducation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("art_card_learning_blooming")
                            )
                        }
                    }

                    // Branch 3: پرورش استعداد (STRICTLY title + description ONLY; NO cards, buttons, icons, or clicks)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ParchmentCream.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ark_pillar_nurturing")
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MokText(
                                text = "۳. پرورش استعداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "این افراد دارای استعداد هستند اما در صورتی که مانند گیاهان گلخانه مورد مراقبت قرار گیرند شانس موفقیت دارند. یکی از مهمترین مراقبت‌ها آموزش صحیح و درخور شأن این افراد است. با ورود به فاز آموزش بلندمدت و ثمربخش آرک موزیک به رشد و بالندگی خود کمک کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }

                    // Branch 4: ساخت استعداد (with clickable LEARNING card)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ClassicalNavy.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ark_pillar_building")
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MokText(
                                text = "۴. ساخت استعداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "این افراد دارای استعداد ذاتی نیستند، اما اگر شدیداً دلشان بخواهد که بااستعداد شوند و در جایگاه مستعدها قرار گیرند، این یک نشانه است که نشان می‌دهد آن‌ها دارای یک استعداد با قابلیت ترمیم یا قابلیت تصحیح هستند. با ورود به بخش LEARNING از آرک موزیک و با داشتن یک آموزش بلندمدت و ثمربخش از تمرین‌های ذهنی و فریلنسری که در این بخش موجود است به خودتان کمک کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            ArtMusicLearningCard(
                                onClick = onOpenMusicEducation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("art_card_learning_building")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtMusicLearningCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = WarmWhite,
        border = BorderStroke(1.4.dp, ClassicalNavy.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MokText(
                    text = "LEARNING",
                    fontFamily = CinzelFontFamily,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDirection = TextDirection.Ltr
                    ),
                    color = ClassicalNavy,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "آموزش موسیقی BTMO",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "ورود به آموزش موسیقی BTMO",
                tint = ClassicalNavy
            )
        }
    }
}

@Composable
fun ArcMusicScreen(
    categories: List<CategoryNode>,
    contactSettings: ContactSettings,
    onOpenSubsection: (String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenCoreSection: (String) -> Unit = {},
    onOpenTalentPlan: () -> Unit = {},
    onOpenWorkshops: () -> Unit = {},
    onOpenAboutBtmo: () -> Unit = {},
    onOpenPerformances: () -> Unit = {},
    onOpenClubs: () -> Unit = {},
    onOpenHouses: () -> Unit = {},
    events: List<MusicEvent> = emptyList(),
    onOpenMusicEducation: () -> Unit = {},
    onOpenMusicNights: () -> Unit = {},
    currentUserName: String = "",
    defaultPhone: String = "",
    onSubmitRequest: (
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String
    ) -> Unit = { _, _, _, _, _ -> }
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg))),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ArkMusicProgramContent(
                categories = categories,
                events = events,
                onOpenSubsection = onOpenSubsection,
                onOpenCoreSection = onOpenCoreSection,
                onOpenTalentPlan = onOpenTalentPlan,
                onOpenWorkshops = onOpenWorkshops,
                onOpenAboutBtmo = onOpenAboutBtmo,
                onOpenPerformances = onOpenPerformances,
                onOpenClubs = onOpenClubs,
                onOpenHouses = onOpenHouses,
                showSubsections = true,
                onOpenMusicEducation = onOpenMusicEducation,
                onOpenMusicNights = onOpenMusicNights,
                currentUserName = currentUserName,
                defaultPhone = defaultPhone,
                onSubmitRequest = onSubmitRequest
            )
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}

@Composable
fun ArcSubsectionDetailScreen(
    subsection: CategoryNode,
    pages: List<CmsPage>,
    links: List<ExternalLink>,
    contactSettings: ContactSettings,
    currentUserName: String,
    isEditor: Boolean,
    onOpenLink: (ExternalLink) -> Unit,
    onSubmitRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val subPages = pages.filter { it.categoryId == subsection.id }
    val subLinks = links.filter { it.categoryId == subsection.id }
    var showRequestDialog by remember { mutableStateOf(false) }

    if (subsection.id == "arc_contest" && subPages.isEmpty() && subLinks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .testTag("contest_empty_screen")
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                MokText("ARC MUSIC • ${subsection.title}", style = MaterialTheme.typography.headlineSmall, color = GoldLight, fontWeight = FontWeight.Normal)
                MokText(subsection.description, style = MaterialTheme.typography.bodyMedium, color = WarmWhite.copy(alpha = 0.9f))
                LuxuryGoldButton(
                    onClick = { showRequestDialog = true },
                    darkStyle = false,
                    modifier = Modifier.fillMaxWidth().testTag("arc_request_button")
                ) {
                    MokText("ارسال فرم درخواست / پیگیری ${subsection.title}", fontWeight = FontWeight.Normal)
                }
            }
        }

        if (subPages.isEmpty() && subLinks.isEmpty()) {
            item {
                BetmoEmptyStateCard(
                    title = "جزئیات و فایل‌های ${subsection.title}",
                    subtitle = "متن معرفی کامل، تصاویر، مستندات و لینک‌های این بخش از طریق پنل مدیریت قابل ویرایش و انتشار است.",
                    isEditor = isEditor,
                    onOpenAdmin = onOpenAdmin,
                    onContactSupport = onOpenContact
                )
            }
        } else {
            items(subPages) { page ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (page.coverImage.isNotBlank()) {
                            AsyncImage(
                                model = page.coverImage,
                                contentDescription = page.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp))
                            )
                        }
                        MokText(page.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText(page.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(subLinks) { link ->
                BetmoLinkActionCard(link = link, onOpenLink = onOpenLink)
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    if (showRequestDialog) {
        RequestSubmissionDialog(
            title = "ثبت تقاضا: ${subsection.title}",
            requestType = "ARC_MUSIC",
            targetTitle = subsection.title,
            defaultName = currentUserName,
            onDismiss = { showRequestDialog = false },
            onSubmit = onSubmitRequest
        )
    }
}

@Composable
fun PerformancesScreen(
    venues: List<Venue>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenVenue: (String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenSarayeNavazandegan: () -> Unit = {},
    onOpenGenreClubs: () -> Unit = {},
    internalBanners: List<InternalBanner> = emptyList(),
    onOpenBannerRoute: (String) -> Unit = {},
    onOpenBargRizan: () -> Unit = {},
    houses: List<InstrumentHouse> = emptyList(),
    onOpenHouse: (String) -> Unit = {},
    eventTimers: List<EventCountdownTimer> = emptyList(),
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    events: List<MusicEvent> = emptyList(),
    clubConfigs: List<ClubSubscriptionConfig> = emptyList(),
    onOpenEventDetails: (String) -> Unit = {},
    initialTabCode: String = "HALL",
    initialOpenClubMembership: Boolean = false,
    initialClubTarget: String = "",
    currentUserName: String = "",
    onSubmitClubMembership: (userName: String, phone: String, targetTitle: String, description: String) -> Unit = { _, _, _, _ -> },
    onOpenEvents: () -> Unit = {},
    defaultPhone: String = "",
    onSubmitClubMembershipRequest: (
        firstName: String,
        lastName: String,
        phone: String,
        clubTitle: String,
        clubCategory: String,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit = { firstName, lastName, phone, clubTitle, clubCategory, onResult ->
        val fullName = "$firstName $lastName".trim()
        val desc = "درخواست عضویت در $clubTitle | نام: $firstName | نام خانوادگی: $lastName | شماره تماس: $phone | دسته‌بندی باشگاه: $clubCategory | وضعیت اولیه: $CLUB_MEMBERSHIP_INITIAL_STATUS_FA"
        onSubmitClubMembership(fullName, phone, clubTitle, desc)
        onResult(Result.success(Unit))
    },
    portalSession: PortalAuthSession = PortalAuthSession(),
    onSaveVenue: ((Venue) -> Unit)? = null,
    onDeleteVenue: ((String) -> Unit)? = null,
    onSaveHouse: ((InstrumentHouse) -> Unit)? = null,
    onOpenMusicHall: (String) -> Unit = {},
    onOpenMusicHallLive: (hallId: String, liveId: String, isHost: Boolean) -> Unit = { _, _, _ -> },
    onOpenLiveVideoRooms: (() -> Unit)? = null,
    onUploadMediaFile: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit)? = null
) {
    val venueTypes = SeedData.venueTypes
    var editingVenueDialog by remember { mutableStateOf<Pair<Boolean, Venue?>>(false to null) }
    var deletingVenueTarget by remember { mutableStateOf<Venue?>(null) }
    var editingHouseDialog by remember { mutableStateOf<Pair<Boolean, InstrumentHouse?>>(false to null) }
    val canManageVenues = portalSession.isAdminSession && portalSession.hasPermission("VENUES")
    val canManageHouses = portalSession.isAdminSession && portalSession.hasPermission("ARTISTS")
    val initialTabIndex = remember(initialTabCode, venueTypes) {
        venueTypes.indexOfFirst { it.first.equals(initialTabCode, ignoreCase = true) }
            .let { if (it >= 0) it else 0 }
    }
    var selectedTypeIndex by remember(initialTabCode) { mutableIntStateOf(initialTabIndex) }
    var showClubMembershipDialog by remember(initialOpenClubMembership, initialTabCode) {
        mutableStateOf(initialOpenClubMembership && initialTabCode.equals("CLUB", ignoreCase = true))
    }
    val enteredSpecializedDirectly = remember(initialTabCode, initialClubTarget) {
        initialTabCode.equals("SOCIETY", ignoreCase = true) &&
            initialClubTarget.equals("SPECIALIZED", ignoreCase = true)
    }
    var showingSpecializedClubs by remember(initialTabCode, initialClubTarget) {
        mutableStateOf(enteredSpecializedDirectly)
    }
    var activeClubMembershipTarget by remember(initialTabCode, initialClubTarget) {
        mutableStateOf<ClubMembershipTarget?>(null)
    }
    LaunchedEffect(initialTabCode, initialClubTarget) {
        if (initialTabCode.equals("SOCIETY", ignoreCase = true) &&
            initialClubTarget.equals("GENERAL", ignoreCase = true)
        ) {
            activeClubMembershipTarget = null
            onOpenBargRizan()
        }
    }

    val activeType = venueTypes[selectedTypeIndex.coerceIn(0, venueTypes.lastIndex)]
    val activeTypeCode = activeType.first
    val stageAccent = venueAccentForType(activeTypeCode)

    BackHandler(enabled = activeTypeCode == "SOCIETY" && showingSpecializedClubs && !enteredSpecializedDirectly) {
        showingSpecializedClubs = false
    }

    val perfCmsConfig = com.example.ui.cms.LocalMokCmsConfig.current
    val perfCmsEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
    val filteredVenues = when (activeTypeCode) {
        "CLUB" -> venues.filter { venue ->
            venue.venueType == "CLUB" &&
                (clubConfigs.firstOrNull { it.clubId == venue.id }?.active ?: true) &&
                (!perfCmsConfig.isHidden("venue_card_${venue.id}") || perfCmsEditor.canEditCms)
        }
        else -> emptyList()
    }
    val matchingHouses = if (activeTypeCode == "HOUSE") {
        houses.filter { it.active && (!perfCmsConfig.isHidden("house_card_${it.id}") || perfCmsEditor.canEditCms) }
    } else {
        emptyList()
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeTypeCode) {
        if (activeTypeCode != "SOCIETY") {
            showingSpecializedClubs = false
        }
    }
    LaunchedEffect(activeTypeCode, showingSpecializedClubs) {
        listState.scrollToItem(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
    ) {
        TabRow(
            selectedTabIndex = selectedTypeIndex,
            containerColor = stageAccent,
            contentColor = GoldLight
        ) {
            venueTypes.forEachIndexed { idx, (typeCode, label) ->
                Tab(
                    selected = selectedTypeIndex == idx,
                    onClick = { selectedTypeIndex = idx },
                    text = {
                        MokText(
                            text = label,
                            color = if (selectedTypeIndex == idx) GoldLight else WarmWhite.copy(alpha = 0.78f),
                            fontWeight = if (selectedTypeIndex == idx) FontWeight.Normal else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("venue_type_tab_$typeCode")
                )
            }
        }

        val cmsConfig = com.example.ui.cms.LocalMokCmsConfig.current
        val cmsEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val useTwoColumnsForClubs = maxWidth >= 560.dp
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("performances_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            when (activeTypeCode) {
                "HALL" -> {
                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("performances_halls_intro_card"),
                            shape = RoundedCornerShape(18.dp),
                            borderStroke = BorderStroke(1.dp, stageAccent.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(stageAccent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Stadium, contentDescription = null, tint = GoldLight)
                                    }
                                    MokText(
                                        text = "تالارها و مکان‌های برگزاری اجرا",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                MokText(
                                    text = "در این بخش، تالارها، سالن‌های اجرا، آمفی‌تئاترها و مکان‌های برگزاری جشنواره‌ها و رویدادهای موسیقی معرفی و اطلاع‌رسانی خواهند شد.\n\nهمچنین اطلاعات مربوط به برنامه‌های آینده، جشنواره‌ها، اجراهای هنری و مکان برگزاری آن‌ها از طریق این بخش در اختیار مخاطبان قرار می‌گیرد.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkBrown.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }

                    if (eventTimers.any { it.active }) {
                        item {
                            SlimEventCountdownBar(
                                timers = eventTimers,
                                events = events,
                                scopeKey = CountdownScope.ALL.key,
                                onOpenEventDetails = onOpenEventDetails
                            )
                        }
                    }

                    item(key = "mok_music_halls_live_experience_hub") {
                        MusicHallsHubBlock(
                            portalSession = portalSession,
                            onOpenHall = onOpenMusicHall,
                            onOpenLive = onOpenMusicHallLive,
                            canManageVenues = canManageVenues && onSaveVenue != null,
                            onAddVenue = if (canManageVenues && onSaveVenue != null) {
                                { editingVenueDialog = true to Venue(venueType = "HALL") }
                            } else {
                                null
                            },
                            onOpenLiveVideoRooms = onOpenLiveVideoRooms,
                            onUploadMediaFile = onUploadMediaFile
                        )
                    }

                    val activeHalls = venues.filter { v ->
                        v.venueType == "HALL" && v.active && (!cmsConfig.isHidden("venue_card_${v.id}") || cmsEditor.canEditCms)
                    }
                    if (activeHalls.isNotEmpty()) {
                        itemsIndexed(activeHalls, key = { _, v -> "hall_${v.id}" }) { idx, hall ->
                            val hallVisId = "venue_card_${hall.id}"
                            val isHallHidden = cmsConfig.isHidden(hallVisId)
                            StaggeredLuxuryReveal(index = idx) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    BetmoLuxuryGlassCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .alpha(if (isHallHidden) 0.45f else 1f)
                                            .testTag("venue_card_${hall.id}"),
                                        shape = RoundedCornerShape(18.dp),
                                        borderStroke = BorderStroke(1.dp, stageAccent.copy(alpha = 0.42f)),
                                        onClick = { onOpenVenue(hall.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(60.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                color = MokMidnight,
                                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.55f))
                                            ) {
                                                Box(modifier = Modifier.fillMaxSize()) {
                                                    if (hall.imageUrl.isNotBlank()) {
                                                        AsyncImage(
                                                            model = hall.imageUrl,
                                                            contentDescription = hall.name,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.img_venue_hall_stage),
                                                            contentDescription = hall.name,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    listOf(Color.Transparent, MokMidnight.copy(alpha = 0.65f))
                                                                )
                                                            )
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.Stadium,
                                                        contentDescription = null,
                                                        tint = GoldLight,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(4.dp)
                                                            .size(16.dp)
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                MokText(hall.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                                                if (hall.address.isNotBlank()) {
                                                    MokText(hall.address, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                                        }
                                    }
                                    if (canManageVenues && onSaveVenue != null) {
                                        GlobalAdminCardActionsRow(
                                            onEdit = { editingVenueDialog = true to hall },
                                            onDelete = null,
                                            editTag = "performances_admin_edit_venue_${hall.id}",
                                            visibilityComponentId = hallVisId,
                                            visibilityTitleFa = hall.name,
                                            visibilityTag = "performances_admin_eye_venue_${hall.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "CLUB" -> {
                    if (canManageVenues && onSaveVenue != null) {
                        item(key = "perf_admin_add_club_banner") {
                            GlobalAdminAddButton(
                                label = "مدیریت سریع کلوب‌های اجرا",
                                testTagName = "performances_admin_add_club_btn",
                                onClick = { editingVenueDialog = true to Venue(venueType = "CLUB") }
                            )
                        }
                    }
                    item {
                        LuxuryGoldButton(
                            onClick = { showClubMembershipDialog = true },
                            darkStyle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_membership_form_btn")
                        ) {
                            MokText(
                                text = "ثبت فرم عضویت باشگاه تخصصی",
                                contentKey = "perf.club.join_btn",
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                    if (filteredVenues.isEmpty()) {
                        item {
                            BetmoEmptyStateCard(
                                title = "کلوب فعالی ثبت نشده است",
                                subtitle = "کلوب‌های تخصصی موسیقی پس از فعال‌سازی توسط مدیریت در این بخش نمایش داده می‌شوند.",
                                isEditor = isEditor,
                                onOpenAdmin = onOpenAdmin,
                                onContactSupport = onOpenContact
                            )
                        }
                    } else {
                        itemsIndexed(filteredVenues, key = { _, v -> "club_${v.id}" }) { idx, venue ->
                            val isClubVenueHidden = perfCmsConfig.isHidden("venue_card_${venue.id}")
                            StaggeredLuxuryReveal(index = idx) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    BetmoLuxuryGlassCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .alpha(if (isClubVenueHidden) 0.45f else 1f)
                                            .testTag("venue_card_${venue.id}"),
                                        shape = RoundedCornerShape(18.dp),
                                        borderStroke = BorderStroke(1.dp, stageAccent.copy(alpha = 0.42f)),
                                        onClick = { onOpenVenue(venue.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(60.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                color = MokMidnight,
                                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f))
                                            ) {
                                                Box(modifier = Modifier.fillMaxSize()) {
                                                    if (venue.imageUrl.isNotBlank()) {
                                                        AsyncImage(
                                                            model = venue.imageUrl,
                                                            contentDescription = venue.name,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        Image(
                                                            painter = painterResource(
                                                                id = clubDrawableForGenre(venue.genreKey.ifBlank { venue.id })
                                                            ),
                                                            contentDescription = venue.name,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    listOf(Color.Transparent, MokMidnight.copy(alpha = 0.65f))
                                                                )
                                                            )
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.GraphicEq,
                                                        contentDescription = null,
                                                        tint = GoldLight,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(4.dp)
                                                            .size(16.dp)
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                MokText(
                                                    text = venue.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Normal
                                                )
                                                if (venue.styles.isNotBlank()) {
                                                    MokText(
                                                        text = venue.styles,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = stageAccent,
                                                        fontWeight = FontWeight.Normal
                                                    )
                                                }
                                                MokText(
                                                    text = "درخواست عضویت، گفت‌وگوی تخصصی و ثبت درخواست اجرا",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = DarkBrown.copy(alpha = 0.78f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                                        }
                                    }
                                    if (canManageVenues && onSaveVenue != null) {
                                        GlobalAdminCardActionsRow(
                                            onEdit = { editingVenueDialog = true to venue },
                                            onDelete = null,
                                            editTag = "performances_admin_edit_venue_${venue.id}",
                                            visibilityComponentId = "venue_card_${venue.id}",
                                            visibilityTitleFa = venue.name,
                                            visibilityTag = "performances_admin_eye_venue_${venue.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (eventTimers.any { it.active }) {
                        item {
                            SlimEventCountdownBar(
                                timers = eventTimers,
                                events = events,
                                scopeKey = CountdownScope.ALL.key,
                                onOpenEventDetails = onOpenEventDetails
                            )
                        }
                    }
                }

                "HOUSE" -> {
                    if (matchingHouses.isEmpty()) {
                        item {
                            BetmoEmptyStateCard(
                                title = "خانه‌ای ثبت نشده است",
                                subtitle = "خانه‌های تخصصی سازها پس از فعال‌سازی توسط مدیریت در این بخش نمایش داده می‌شوند.",
                                isEditor = isEditor,
                                onOpenAdmin = onOpenAdmin,
                                onContactSupport = onOpenContact
                            )
                        }
                    } else {
                        val houseRows = matchingHouses.chunked(2)
                        itemsIndexed(
                            items = houseRows,
                            key = { rowIdx, row -> "house_row_${row.firstOrNull()?.id ?: rowIdx}" }
                        ) { rowIdx, pair ->
                            StaggeredLuxuryReveal(index = rowIdx) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { house ->
                                        Column(modifier = Modifier.weight(1f)) {
                                            PerfSarayeHousePhotoCard(
                                                house = house,
                                                onClick = { onOpenHouse(house.id) },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (canManageHouses && onSaveHouse != null) {
                                                GlobalAdminCardActionsRow(
                                                    onEdit = { editingHouseDialog = true to house },
                                                    onDelete = null,
                                                    editTag = "performances_admin_edit_house_${house.id}"
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Tab "SOCIETY" (اجراها ← باشگاه‌ها): 4 main categories + 6 specialized music clubs
                    performancesClubsTabContent(
                        showingSpecializedClubs = showingSpecializedClubs,
                        useTwoColumns = useTwoColumnsForClubs,
                        onOpenGeneralClubForm = {
                            onOpenBargRizan()
                        },
                        onEnterSpecializedClubs = {
                            showingSpecializedClubs = true
                        },
                        onBackToMainClubs = {
                            showingSpecializedClubs = false
                        },
                        onOpenSpecializedClubForm = { club ->
                            activeClubMembershipTarget = club.toMembershipTarget()
                        },
                        onOpenSelectedMusic = onOpenBargRizan,
                        onOpenEvents = onOpenEvents
                    )
                }
            }

            if (activeTypeCode != "SOCIETY") {
                item {
                    BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
                }
            }
        }
        }
    }

    if (showClubMembershipDialog) {
        RequestSubmissionDialog(
            title = "فرم عضویت باشگاه — تخصصی",
            requestType = "CLUB_MEMBERSHIP",
            targetTitle = "باشگاه تخصصی",
            defaultName = currentUserName,
            onDismiss = { showClubMembershipDialog = false },
            onSubmit = { userName, phone, _, target, desc ->
                onSubmitClubMembership(userName, phone, target, desc)
                showClubMembershipDialog = false
            }
        )
    }

    activeClubMembershipTarget?.let { target ->
        val nameParts = remember(currentUserName) {
            val parts = currentUserName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (parts.size >= 2) parts.first() to parts.drop(1).joinToString(" ")
            else (parts.firstOrNull().orEmpty()) to ""
        }
        ClubMembershipRequestDialog(
            target = target,
            defaultFirstName = nameParts.first,
            defaultLastName = nameParts.second,
            defaultPhone = defaultPhone,
            onDismiss = { activeClubMembershipTarget = null },
            onSubmitRequest = onSubmitClubMembershipRequest
        )
    }

    if (editingVenueDialog.first && canManageVenues && onSaveVenue != null) {
        VenueEditDialog(
            initial = editingVenueDialog.second,
            onDismiss = { editingVenueDialog = false to null },
            onSave = { venue ->
                onSaveVenue(venue)
                editingVenueDialog = false to null
            }
        )
    }

    deletingVenueTarget?.let { target ->
        if (canManageVenues && onDeleteVenue != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.name,
                confirmTag = "performances_admin_confirm_delete_venue_btn",
                onConfirm = {
                    onDeleteVenue(target.id)
                    deletingVenueTarget = null
                },
                onDismiss = { deletingVenueTarget = null }
            )
        }
    }

    if (editingHouseDialog.first && canManageHouses && onSaveHouse != null) {
        HouseOrClubEditDialog(
            initialHouse = editingHouseDialog.second,
            initialClub = null,
            isHouse = true,
            onDismiss = { editingHouseDialog = false to null },
            onSaveHouse = { house ->
                onSaveHouse(house)
                editingHouseDialog = false to null
            },
            onSaveClub = {}
        )
    }
}

@Composable
private fun SocietyClubSimpleCard(
    venue: Venue,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val genreIcon = when (venue.genreKey.lowercase()) {
        "pop" -> Icons.Default.Mic
        "rock" -> Icons.Default.ElectricBolt
        else -> Icons.Default.MusicNote
    }
    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .heightIn(min = 84.dp)
            .testTag("venue_card_${venue.id}"),
        shape = RoundedCornerShape(18.dp),
        containerColor = WarmWhite,
        borderStroke = BorderStroke(1.2.dp, MetallicGoldBrush),
        shadowElevation = 3.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(MokMidnight)
                    .border(1.2.dp, GoldAccent, RoundedCornerShape(15.dp))
                    .testTag("society_club_icon_${venue.id}")
            ) {
                if (venue.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = venue.imageUrl,
                        contentDescription = venue.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(
                            id = clubDrawableForGenre(venue.genreKey.ifBlank { venue.id })
                        ),
                        contentDescription = venue.name,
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
                                    MokMidnight.copy(alpha = 0.68f)
                                )
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = MokMidnight.copy(alpha = 0.88f),
                    border = BorderStroke(0.8.dp, GoldLight.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = genreIcon,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            MokText(
                text = venue.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = DeepGold,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private data class SocietyFestivalNotice(
    val title: String,
    val dateText: String,
    val targetEpochMs: Long,
    val showCountdown: Boolean,
    val eventId: String,
    val routeKey: String
)

private fun isFestivalRelevantText(text: String): Boolean =
    text.contains("فراخوان") || text.contains("شب‌های موسیقی") || text.contains("جشنواره")

private fun isValidFestivalDateText(dateText: String): Boolean {
    val clean = dateText.trim()
    return clean.isNotBlank() &&
        !clean.contains("نامشخص") &&
        !clean.contains("تعیین نشده") &&
        clean != "-" &&
        clean != "—"
}

@Composable
private fun SocietyFestivalNoticeBar(
    events: List<MusicEvent>,
    eventTimers: List<EventCountdownTimer>,
    internalBanners: List<InternalBanner>,
    onOpenEventDetails: (String) -> Unit,
    onOpenBannerRoute: (String) -> Unit,
    overrideNowMs: Long? = null,
    modifier: Modifier = Modifier
) {
    var liveNowMs by remember(overrideNowMs) {
        mutableLongStateOf(overrideNowMs ?: ServerClock.nowMs())
    }
    LaunchedEffect(overrideNowMs) {
        if (overrideNowMs != null) {
            liveNowMs = overrideNowMs
        } else {
            while (true) {
                liveNowMs = ServerClock.nowMs()
                delay(1_000L)
            }
        }
    }

    val notice = remember(events, eventTimers, internalBanners, liveNowMs) {
        val matchingEvent = events.firstOrNull { ev ->
            val status = ev.effectiveLifecycleStatus(liveNowMs)
            ev.isVisibleToPublic(liveNowMs) &&
                status != EventLifecycleStatus.CANCELLED &&
                status != EventLifecycleStatus.ENDED &&
                (ev.id == "event_kermanshah_nights" || isFestivalRelevantText(ev.title))
        }
        val matchingTimer = eventTimers.firstOrNull { timer ->
            timer.active &&
                (
                    (matchingEvent != null && timer.eventId == matchingEvent.id) ||
                        timer.id == "timer_kermanshah_nights" ||
                        isFestivalRelevantText(timer.resolvedTitle())
                    )
        }?.takeIf { !it.remainingAt(liveNowMs).isExpired }
        val matchingBanner = internalBanners.firstOrNull { banner ->
            banner.active && (
                banner.id == "banner_kermanshah_nights" ||
                    isFestivalRelevantText(banner.title) ||
                    isFestivalRelevantText(banner.subtitle)
                )
        }

        if (matchingEvent == null && matchingTimer == null && matchingBanner == null) {
            null
        } else {
            val rawDate = listOf(
                matchingTimer?.eventDateText.orEmpty(),
                matchingEvent?.resolvedDateText().orEmpty()
            ).firstOrNull { isValidFestivalDateText(it) }.orEmpty()
            val candidateEpochMs = when {
                matchingTimer != null && matchingTimer.targetEpochMs > 0L -> matchingTimer.targetEpochMs
                matchingEvent != null && matchingEvent.startEpochMs > 0L -> matchingEvent.startEpochMs
                else -> 0L
            }
            val showCountdown = candidateEpochMs > liveNowMs
            SocietyFestivalNotice(
                title = "جشنواره فراخوان موسیقی کرمانشاه",
                dateText = rawDate,
                targetEpochMs = candidateEpochMs,
                showCountdown = showCountdown,
                eventId = matchingTimer?.eventId?.ifBlank { matchingEvent?.id.orEmpty() }
                    ?: matchingEvent?.id.orEmpty(),
                routeKey = matchingBanner?.targetRouteKey.orEmpty()
            )
        }
    } ?: return

    val clickAction: (() -> Unit)? = when {
        notice.eventId.isNotBlank() -> ({ onOpenEventDetails(notice.eventId) })
        notice.routeKey.isNotBlank() -> ({ onOpenBannerRoute(notice.routeKey) })
        else -> null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .padding(top = 4.dp)
            .then(if (clickAction != null) Modifier.clickable(onClick = clickAction) else Modifier)
            .testTag("society_festival_notice_bar"),
        shape = RoundedCornerShape(12.dp),
        color = MokMidnight.copy(alpha = 0.94f),
        border = BorderStroke(0.9.dp, GoldAccent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Campaign,
                contentDescription = "اطلاعیه جشنواره",
                tint = GoldAccent,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                MokText(
                    text = notice.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (notice.dateText.isNotBlank()) {
                    MokText(
                        text = notice.dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (notice.showCountdown) {
                val dummyTimer = remember(notice.targetEpochMs) {
                    EventCountdownTimer(targetEpochMs = notice.targetEpochMs, active = true)
                }
                val remaining = dummyTimer.remainingAt(liveNowMs)
                if (!remaining.isExpired) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.72f))
                        ) {
                            MokText(
                                text = formatCompactClock(remaining),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                    .testTag("society_festival_countdown_clock")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PerfSarayeHousePhotoCard(
    house: InstrumentHouse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoRes = instrumentDrawableForKey(house.id.removePrefix("house_"))
    val summaryText = house.description.ifBlank {
        "فضای تخصصی ارتباط و تعامل نوازندگان ${house.instrumentName}"
    }
    BetmoLuxuryGlassCard(
        modifier = modifier
            .height(198.dp)
            .testTag("perf_house_card_${house.id}"),
        shape = RoundedCornerShape(20.dp),
        containerColor = LuxuryBlack,
        borderStroke = BorderStroke(1.3.dp, MetallicGoldBrush),
        shadowElevation = 7.dp,
        enableShimmer = true,
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (house.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = house.imageUrl,
                    contentDescription = house.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = photoRes),
                    contentDescription = house.name,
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
                        MokText(
                            text = "شاخه تخصصی",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MokText(
                        text = house.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MokText(
                        text = summaryText,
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
fun VenueDetailScreen(
    venue: Venue?,
    contactSettings: ContactSettings,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenContact: () -> Unit,
    products: List<ProductItem> = emptyList(),
    events: List<MusicEvent> = emptyList(),
    onOpenProduct: (String) -> Unit = {},
    onOpenEvent: (String) -> Unit = {},
    onOpenOrgTracks: () -> Unit = {},
    portalSession: PortalAuthSession = PortalAuthSession(),
    clubConfig: ClubSubscriptionConfig? = null,
    clubMembership: SpaceSubscriptionMember? = null,
    clubExecutiveRequests: List<ClubExecutiveRequest> = emptyList(),
    onRequireAuth: () -> Unit = {},
    onOpenClubChat: (Venue) -> Unit = {},
    onSubmitClubSubscription: (String) -> Unit = {},
    onSubmitClubExecutiveRequest: (String, String, String, String, Boolean, String) -> Unit = { _, _, _, _, _, _ -> },
    hallMediaConfig: HallMediaConfig? = null,
    hallMessages: List<ChatMessage> = emptyList(),
    onOpenHallChatRoom: (String) -> Unit = {},
    onPostHallMessage: (roomId: String, messageType: String, text: String, attachmentUrl: String, fileName: String, sizeBytes: Long, durationSec: Int) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleHallMessageReaction: (roomId: String, messageId: String, emoji: String) -> Unit = { _, _, _ -> },
    onRecordHallAudienceReaction: (HallAudienceReactionType) -> Unit = {},
    onSaveHallMediaConfig: (HallMediaConfig) -> Unit = {},
    onUploadHallMediaBytes: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, fallbackDataUri: String, onComplete: (String) -> Unit) -> Unit)? = null,
    sectionMembership: SectionMembershipItem? = null,
    audioRooms: List<AudioRoomItem> = emptyList(),
    onRequestSectionMembership: (SectionType, String) -> Unit = { _, _ -> },
    onJoinAudioRoom: (String) -> Unit = {},
    onCreateAudioRoom: (SectionType, String, String, AudioRoomAccessLevel) -> Unit = { _, _, _, _ -> },
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onSubmitUnifiedMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    if (venue == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            MokText("اطلاعات مکان اجرا یافت نشد.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }
    if (venue.venueType.equals("CLUB", ignoreCase = true)) {
        ClubSubscriptionDetailScreen(
            venue = venue,
            events = events,
            portalSession = portalSession,
            clubConfig = clubConfig,
            currentMembership = clubMembership,
            userRequests = clubExecutiveRequests,
            contactSettings = contactSettings,
            onRequireAuth = onRequireAuth,
            onOpenClubChat = onOpenClubChat,
            onSubmitSubscriptionRequest = onSubmitClubSubscription,
            onSubmitExecutiveRequest = onSubmitClubExecutiveRequest,
            onOpenEvent = onOpenEvent,
            onOpenContact = onOpenContact,
            sectionMembership = sectionMembership,
            audioRooms = audioRooms,
            onRequestSectionMembership = { note -> onRequestSectionMembership(SectionType.CLUB, note) },
            onJoinAudioRoom = onJoinAudioRoom,
            onCreateAudioRoom = { title, desc, access ->
                onCreateAudioRoom(SectionType.CLUB, title, desc, access)
            },
            unifiedMembershipOverview = unifiedMembershipOverview,
            isMembershipBusy = isMembershipBusy,
            onSubmitUnifiedMembership = onSubmitUnifiedMembership
        )
        return
    }
    val stageAccent = venueAccentForType(venue.venueType)
    val isHallVenue = venue.venueType.equals("HALL", ignoreCase = true)
    val venueProducts = products.filter {
        it.active && it.published && it.ownerType.equals("VENUE", true) && it.ownerId == venue.id
    }
    val venueEvents = events.filter {
        it.location.contains(venue.name, ignoreCase = true)
    }
    var venueSection by remember(venue.id) { mutableStateOf(if (isHallVenue) "HALL_LIVE" else "INFO") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val detailBackdropRes = if (venue.venueType.equals("SOCIETY", ignoreCase = true)) {
                clubDrawableForGenre(venue.genreKey.ifBlank { venue.id })
            } else {
                R.drawable.img_venue_hall_stage
            }
            BetmoSectionHeroCard(
                accentColor = stageAccent,
                backgroundImageRes = detailBackdropRes
            ) {
                if (venue.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = venue.imageUrl,
                        contentDescription = venue.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(175.dp).clip(RoundedCornerShape(14.dp))
                    )
                }
                MokText(venue.name, style = MaterialTheme.typography.headlineSmall, color = GoldLight, fontWeight = FontWeight.Normal)
                if (venue.activityType.isNotBlank()) {
                    BetmoAccentBadge(text = "نوع فعالیت: ${venue.activityType}", accentColor = stageAccent)
                }
            }
        }

        item {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isHallVenue) {
                    item {
                        androidx.compose.material3.FilterChip(
                            selected = venueSection == "HALL_LIVE",
                            onClick = { venueSection = "HALL_LIVE" },
                            label = { MokText("پخش زنده، ویدئو و تعامل") },
                            modifier = Modifier.testTag("venue_tab_hall_live")
                        )
                    }
                }
                item {
                    androidx.compose.material3.FilterChip(
                        selected = venueSection == "INFO",
                        onClick = { venueSection = "INFO" },
                        label = { MokText("مشخصات") }
                    )
                }
                item {
                    androidx.compose.material3.FilterChip(
                        selected = venueSection == "PRODUCTS",
                        onClick = { venueSection = "PRODUCTS" },
                        label = { MokText("محصولات و خدمات (${venueProducts.size})") }
                    )
                }
                item {
                    androidx.compose.material3.FilterChip(
                        selected = venueSection == "EVENTS",
                        onClick = { venueSection = "EVENTS" },
                        label = { MokText("برنامه‌ها (${venueEvents.size})") }
                    )
                }
            }
        }

        when (venueSection) {
            "HALL_LIVE" -> {
                item {
                    HallInteractiveRoomSection(
                        venue = venue,
                        portalSession = portalSession,
                        hallConfig = hallMediaConfig ?: HallMediaConfig(venueId = venue.id),
                        hallMessages = hallMessages,
                        onRequireAuth = onRequireAuth,
                        onOpenFullHallChat = onOpenHallChatRoom,
                        onPostHallMessage = onPostHallMessage,
                        onToggleMessageReaction = onToggleHallMessageReaction,
                        onRecordAudienceReaction = onRecordHallAudienceReaction,
                        onSaveHallConfig = onSaveHallMediaConfig,
                        onUploadMediaBytes = onUploadHallMediaBytes
                    )
                }
            }
            "PRODUCTS" -> {
                if (venueProducts.isEmpty()) {
                    item {
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                            MokText(
                                "هنوز محصول یا خدمتی برای این مجموعه ثبت نشده است.",
                                modifier = Modifier.padding(16.dp),
                                color = TextPrimary
                            )
                        }
                    }
                } else {
                    items(venueProducts, key = { it.id }) { prod ->
                        ProductPreviewCard(product = prod, onOpenProduct = onOpenProduct)
                    }
                }
            }
            "EVENTS" -> {
                if (venueEvents.isEmpty()) {
                    item {
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                            MokText(
                                venue.upcomingPrograms.ifBlank { "برنامه فعالی در تقویم این مکان ثبت نشده است." },
                                modifier = Modifier.padding(16.dp),
                                color = TextPrimary
                            )
                        }
                    }
                } else {
                    items(venueEvents, key = { it.id }) { ev ->
                        BetmoLuxuryGlassCard(
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onOpenEvent(ev.id) }
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                MokText(ev.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                MokText("${ev.dateText} • ${ev.location}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (venue.description.isNotBlank()) MokText(venue.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            MusicalRhythmDivider(accentColor = stageAccent)
                            if (venue.address.isNotBlank()) MokText("نشانی: ${venue.address}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            if (venue.capacity.isNotBlank()) MokText("ظرفیت: ${venue.capacity}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            if (venue.styles.isNotBlank()) MokText("سبک‌های موسیقی: ${venue.styles}", style = MaterialTheme.typography.bodyMedium, color = stageAccent)
                            if (venue.upcomingPrograms.isNotBlank()) MokText("برنامه‌های آینده:\n${venue.upcomingPrograms}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                if (venue.phone.isNotBlank()) {
                                    LuxuryGoldButton(
                                        onClick = { UrlUtils.dialPhone(context, venue.phone) },
                                        darkStyle = true,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, tint = GoldLight)
                                        Spacer(Modifier.width(6.dp))
                                        MokText("تماس")
                                    }
                                }
                                if (venue.reservationLink.isNotBlank()) {
                                    LuxuryGoldButton(
                                        onClick = { onOpenInAppUrl("رزرو ${venue.name}", venue.reservationLink) },
                                        darkStyle = false,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        MokText("لینک رزرو", fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                            if (venue.registrationLink.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onOpenInAppUrl("ثبت‌نام ${venue.name}", venue.registrationLink) },
                                    border = BorderStroke(1.dp, stageAccent),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    MokText("لینک ثبت‌نام اجرا", color = TextPrimary)
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenOrgTracks,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                MokText("همکاری و عضویت در تشکل‌های مرتبط", color = TextPrimary, fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
        val hallSectionType = if (venue.venueType.equals("SOCIETY", ignoreCase = true)) SectionType.CLUB else SectionType.HALL
        item {
            SectionMembershipUserCard(
                sectionType = hallSectionType,
                sectionId = venue.id,
                sectionTitle = venue.name,
                portalSession = portalSession,
                membership = sectionMembership,
                onRequireAuth = onRequireAuth,
                onRequestMembership = { note -> onRequestSectionMembership(hallSectionType, note) }
            )
        }
        item {
            LiveAudioRoomsSection(
                sectionType = hallSectionType,
                sectionId = venue.id,
                sectionTitle = venue.name,
                portalSession = portalSession,
                rooms = audioRooms,
                currentSectionStatus = sectionMembership?.status,
                legacySectionActive = false,
                onRequireAuth = onRequireAuth,
                onJoinRoom = onJoinAudioRoom,
                onCreateRoom = { title, desc, access ->
                    onCreateAudioRoom(hallSectionType, title, desc, access)
                }
            )
        }
        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}
