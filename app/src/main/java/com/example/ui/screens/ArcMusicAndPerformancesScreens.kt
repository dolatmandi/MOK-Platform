package com.example.ui.screens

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
import com.example.data.model.CategoryNode
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.ExternalLink
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SeedData
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Venue
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLinkActionCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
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
import com.example.util.ServerClock
import com.example.util.UrlUtils
import kotlinx.coroutines.delay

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
    var selectedArkTab by remember { mutableIntStateOf(0) }
    val arkTabs = listOf("Learning (آموزش)", "Training (اجرا)", "Branding (برند)")
    val arcItems = categories.filter { it.sectionType == "ARC_MUSIC" && it.active }
        .ifEmpty { SeedData.arcMusicSubsections }

    var inquiryName by remember(currentUserName) { mutableStateOf(currentUserName) }
    var inquiryPhone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var inquiryStage by remember { mutableStateOf("ARC_DISCOVERY") }
    var inquiryError by remember { mutableStateOf<String?>(null) }
    var inquirySubmitted by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BetmoSectionHeroCard(
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_hero_music_world,
                modifier = Modifier.testTag("ark_music_hero")
            ) {
                BetmoAccentBadge(text = "برنامه‌های تخصصی استعدادیابی", accentColor = ClassicalNavy)
                Text(
                    text = "ART MUSIC | طرح بزرگ استعدادیابی موسیقی",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("art_music_main_title")
                )
                Text(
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
                            Text(
                                text = "۱. کشف استعداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = StageBurgundy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "این افراد چون دارای استعداد ذاتی هستند در معرض آموزش ناخودآگاه موسیقی قرار می‌گیرند و این افراد در صورت کشف یا افزودن سواد موسیقی به توانایی‌شان می‌توانند بدرخشند. اگر احساس می‌کنید دارای استعداد هستید و منتظر کشف شدن هستید، با شرکت در بخش برندینگ وارد این فاز از ART MUSIC شوید تا برای شما موسیقی، ویدیو و ترک صوتی تهیه شود و شما وارد فضای تولید محتوا شوید. و اگر هنوز شک و شبهه‌ای در توانایی شما وجود داشته باشد، با رفتن به فضای TRYNG و شرکت در رویدادهای مرتبط می‌توانید در این راه قدم بردارید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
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
                                        Text(
                                            text = "BRANDING",
                                            fontFamily = CinzelFontFamily,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = StageBurgundy,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "آموزش موسیقی BTMO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkBrown,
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
                                        Text(
                                            text = "TRYNG",
                                            fontFamily = CinzelFontFamily,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = GoldLight,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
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
                            Text(
                                text = "۲. شکوفایی استعداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "این افراد دارای استعدادی ذاتی هستند که به دلایل مختلف پوشیده و پنهان است. از جمله این عوامل، عوامل محیطی، خانوادگی و یا عدم دریافت آموزش صحیحی است. این افراد با شناسایی باید در سیستم LEARNING وارد این فاز از ART MUSIC شوند و برای شکوفا شدن استعدادشان گام بردارند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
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
                            Text(
                                text = "۳. پرورش استعداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "این افراد دارای استعداد هستند اما در صورتی که مانند گیاهان گلخانه مورد مراقبت قرار گیرند شانس موفقیت دارند. یکی از مهمترین مراقبت‌ها آموزش صحیح و درخور شأن این افراد است. با ورود به فاز آموزش بلندمدت و ثمربخش ART MUSIC به رشد و بالندگی خود کمک کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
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
                            Text(
                                text = "۴. ساخت استعداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "این افراد دارای استعداد ذاتی نیستند، اما اگر شدیداً دلشان بخواهد که بااستعداد شوند و در جایگاه مستعدها قرار گیرند، این یک نشانه است که نشان می‌دهد آن‌ها دارای یک استعداد با قابلیت ترمیم یا قابلیت تصحیح هستند. با ورود به بخش LEARNING از ART MUSIC و با داشتن یک آموزش بلندمدت و ثمربخش از تمرین‌های ذهنی و فریلنسری که در این بخش موجود است به خودتان کمک کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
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

            // Direct Stage 1 Discovery & Stage 2 Blooming Inquiry Form
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("arc_discovery_inquiry_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, StageBurgundy.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BetmoAccentBadge(text = "مرحله ۱ و ۲: کشف استعداد و شکوفایی", accentColor = StageBurgundy)
                    Text(
                        text = "فرم درخواست مستقیم ارزیابی و شکوفایی استعداد",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "مسیر چرخه‌ای ART MUSIC: «کشف استعداد -> شکوفایی -> لرنینگ و برندینگ -> جامعه BTMO». نام و شماره تماس خود را ثبت کنید تا تیم مدیریت با شما تماس بگیرد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { inquiryStage = "ARC_DISCOVERY"; inquirySubmitted = false },
                        border = BorderStroke(
                            if (inquiryStage == "ARC_DISCOVERY") 1.8.dp else 1.dp,
                            if (inquiryStage == "ARC_DISCOVERY") StageBurgundy else DeepGold
                        ),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("arc_stage_discovery_btn")
                    ) {
                        Text(
                            "مرحله ۱: کشف استعداد",
                            color = if (inquiryStage == "ARC_DISCOVERY") StageBurgundy else DarkBrown,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { inquiryStage = "ARC_BLOOMING"; inquirySubmitted = false },
                        border = BorderStroke(
                            if (inquiryStage == "ARC_BLOOMING") 1.8.dp else 1.dp,
                            if (inquiryStage == "ARC_BLOOMING") ClassicalNavy else DeepGold
                        ),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("arc_stage_blooming_btn")
                    ) {
                        Text(
                            "مرحله ۲: شکوفایی",
                            color = if (inquiryStage == "ARC_BLOOMING") ClassicalNavy else DarkBrown,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                OutlinedTextField(
                    value = inquiryName,
                    onValueChange = { inquiryName = it; inquiryError = null },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("arc_discovery_name_input")
                )
                OutlinedTextField(
                    value = inquiryPhone,
                    onValueChange = { inquiryPhone = it; inquiryError = null },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("arc_discovery_phone_input")
                )
                if (inquiryError != null) {
                    Text(inquiryError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                LuxuryGoldButton(
                    onClick = {
                        when {
                            inquiryName.trim().length < 2 -> inquiryError = "نام و نام خانوادگی معتبر وارد کنید."
                            inquiryPhone.trim().length < 5 -> inquiryError = "شماره تماس معتبر وارد کنید."
                            else -> {
                                val title = if (inquiryStage == "ARC_DISCOVERY") {
                                    "کشف استعداد ARC MUSIC"
                                } else {
                                    "شکوفایی استعداد ARC MUSIC"
                                }
                                val desc = "درخواست پیگیری مستقیم برای $title — چرخه ARC MUSIC و اتصال به BTMO"
                                onSubmitRequest(inquiryName.trim(), inquiryPhone.trim(), inquiryStage, title, desc)
                                inquirySubmitted = true
                            }
                        }
                    },
                    darkStyle = true,
                    modifier = Modifier.fillMaxWidth().testTag("arc_discovery_submit_btn")
                ) {
                    Text("ثبت درخواست ارزیابی و پیگیری مدیر", fontWeight = FontWeight.Bold)
                }
                if (inquirySubmitted) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CreamBg,
                        border = BorderStroke(1.2.dp, DeepGold),
                        modifier = Modifier.fillMaxWidth().testTag("arc_discovery_waiting_notice")
                    ) {
                        Text(
                            text = "منتظر تماس ما باشید — درخواست شما برای پیگیری مدیران ARC MUSIC ثبت شد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // 3 Interactive Tabs: Learning, Training, Branding
        TabRow(
            selectedTabIndex = selectedArkTab,
            containerColor = ClassicalNavy,
            contentColor = GoldLight,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
        ) {
            arkTabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedArkTab == idx,
                    onClick = { selectedArkTab = idx },
                    text = {
                        Text(
                            text = label,
                            color = if (selectedArkTab == idx) GoldLight else WarmWhite.copy(alpha = 0.78f),
                            fontWeight = if (selectedArkTab == idx) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("ark_tab_$idx")
                )
            }
        }

        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ark_tab_panel_$selectedArkTab"),
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.35f))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (selectedArkTab) {
                    0 -> {
                        BetmoAccentBadge(text = "شکوفایی • پرورش • ساخت", accentColor = ClassicalNavy)
                        Text(
                            text = "Learning — آموزش و BTMO",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "بخش Learning رکن‌های شکوفایی، پرورش و ساخت را به ساختار آموزشی BTMO و کارگاه‌های تخصصی متصل می‌کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            LuxuryGoldButton(
                                onClick = onOpenAboutBtmo,
                                darkStyle = true,
                                modifier = Modifier.weight(1f).testTag("ark_learning_btmo_btn")
                            ) { Text("آشنایی با BTMO", maxLines = 1, fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = onOpenWorkshops,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ark_learning_workshops_btn")
                            ) { Text("کارگاه‌های آموزش", color = DarkBrown, maxLines = 1) }
                        }
                        OutlinedButton(
                            onClick = onOpenMusicEducation,
                            border = BorderStroke(1.dp, ClassicalNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("ark_learning_education_btn")
                        ) {
                            Text("درگاه یکپارچه آموزش موسیقی و وضعیت BTMO", color = ClassicalNavy, maxLines = 1)
                        }
                    }
                    1 -> {
                        BetmoAccentBadge(text = "صحنه اجرا و تمرین", accentColor = StageBurgundy)
                        Text(
                            text = "Training — شب‌های موسیقی کرمانشاه و اجراها",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "بستر عملی اجراهای صحنه‌ای، شب‌های موسیقی کرمانشاه و هم‌نوازی در کلوب‌ها، تالارها و سراهای نوازندگان.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("arc_training_states_pending_notice")
                        ) {
                            Text(
                                text = "وضعیت دو حالت ترکیبی رضایت / عدم رضایت در Training: پیاده‌سازی این منطق در انتظار دریافت تعریف و سناریوی رسمی از مدیریت است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        if (events.isNotEmpty()) {
                            events.take(2).forEach { ev ->
                                Text("• ${ev.title} (${ev.dateText})", style = MaterialTheme.typography.bodySmall, color = StageBurgundy, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onOpenClubs,
                                border = BorderStroke(1.dp, ClassicalNavy),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ark_training_clubs_btn")
                            ) { Text("کلوب‌ها", color = DarkBrown, maxLines = 1) }
                            OutlinedButton(
                                onClick = onOpenPerformances,
                                border = BorderStroke(1.dp, StageBurgundy),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ark_training_halls_btn")
                            ) { Text("فضاهای اجرا", color = DarkBrown, maxLines = 1) }
                            OutlinedButton(
                                onClick = onOpenHouses,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ark_training_houses_btn")
                            ) { Text("سراها", color = DarkBrown, maxLines = 1) }
                        }
                    }
                    else -> {
                        BetmoAccentBadge(text = "کشف استعداد", accentColor = DeepGold)
                        Text(
                            text = "Branding — کشف استعداد و برند BTMO",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "رکن کشف استعداد مستقیماً به برنامه ارک موسیقی و معرفی هنرمندان زیر چتر برند BTMO متصل است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        LuxuryGoldButton(
                            onClick = onOpenTalentPlan,
                            darkStyle = true,
                            modifier = Modifier.fillMaxWidth().testTag("ark_branding_talent_btn")
                        ) { Text("ورود به برنامه ارک موسیقی", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        if (showSubsections) {
            Text(
                text = "بخش‌های تخصصی ARC MUSIC",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            SeedData.arcCoreSections.forEach { (secId, secTitle, secDesc) ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("arc_core_card_$secId"),
                    shape = RoundedCornerShape(16.dp),
                    borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.35f)),
                    onClick = { onOpenCoreSection(secId) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(secTitle, style = MaterialTheme.typography.titleSmall, color = ClassicalNavy, fontWeight = FontWeight.Bold)
                            Text(secDesc, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ClassicalNavy)
                    }
                }
            }
            arcItems.forEach { item ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("arc_subsection_${item.id}"),
                    shape = RoundedCornerShape(18.dp),
                    onClick = { onOpenSubsection(item.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ClassicalNavy),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = GoldLight)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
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
                Text(
                    text = "LEARNING",
                    fontFamily = CinzelFontFamily,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDirection = TextDirection.Ltr
                    ),
                    color = ClassicalNavy,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "آموزش موسیقی BTMO",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown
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
                .background(CreamBg)
                .testTag("contest_empty_screen")
        )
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
            BetmoSectionHeroCard(
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                Text("ARC MUSIC • ${subsection.title}", style = MaterialTheme.typography.headlineSmall, color = GoldLight, fontWeight = FontWeight.Bold)
                Text(subsection.description, style = MaterialTheme.typography.bodyMedium, color = WarmWhite.copy(alpha = 0.9f))
                LuxuryGoldButton(
                    onClick = { showRequestDialog = true },
                    darkStyle = false,
                    modifier = Modifier.fillMaxWidth().testTag("arc_request_button")
                ) {
                    Text("ارسال فرم درخواست / پیگیری ${subsection.title}", fontWeight = FontWeight.Bold)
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
                        Text(page.title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(page.content, style = MaterialTheme.typography.bodyMedium)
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
    }
) {
    val venueTypes = SeedData.venueTypes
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
        mutableStateOf<ClubMembershipTarget?>(
            if (initialTabCode.equals("SOCIETY", ignoreCase = true) &&
                initialClubTarget.equals("GENERAL", ignoreCase = true)
            ) {
                PerformancesClubsCatalog.generalClubTarget
            } else {
                null
            }
        )
    }

    val activeType = venueTypes[selectedTypeIndex.coerceIn(0, venueTypes.lastIndex)]
    val activeTypeCode = activeType.first
    val stageAccent = venueAccentForType(activeTypeCode)

    BackHandler(enabled = activeTypeCode == "SOCIETY" && showingSpecializedClubs && !enteredSpecializedDirectly) {
        showingSpecializedClubs = false
    }

    val filteredVenues = when (activeTypeCode) {
        "CLUB" -> venues.filter { venue ->
            venue.venueType == "CLUB" &&
                (clubConfigs.firstOrNull { it.clubId == venue.id }?.active ?: true)
        }
        else -> emptyList()
    }
    val matchingHouses = if (activeTypeCode == "HOUSE") {
        houses.filter { it.active }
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
            .background(CreamBg)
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
                        Text(
                            text = label,
                            color = if (selectedTypeIndex == idx) GoldLight else WarmWhite.copy(alpha = 0.78f),
                            fontWeight = if (selectedTypeIndex == idx) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("venue_type_tab_$typeCode")
                )
            }
        }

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
                                    Text(
                                        text = "تالارها و مکان‌های برگزاری اجرا",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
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

                    val activeHalls = venues.filter { it.venueType == "HALL" && it.active }
                    if (activeHalls.isNotEmpty()) {
                        itemsIndexed(activeHalls, key = { _, v -> "hall_${v.id}" }) { idx, hall ->
                            StaggeredLuxuryReveal(index = idx) {
                                BetmoLuxuryGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                            Text(hall.name, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                            if (hall.address.isNotBlank()) {
                                                Text(hall.address, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                                    }
                                }
                            }
                        }
                    }
                }

                "CLUB" -> {
                    item {
                        LuxuryGoldButton(
                            onClick = { showClubMembershipDialog = true },
                            darkStyle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_membership_form_btn")
                        ) {
                            Text("ثبت فرم عضویت باشگاه تخصصی", fontWeight = FontWeight.Bold)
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
                            StaggeredLuxuryReveal(index = idx) {
                                BetmoLuxuryGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                            Text(
                                                text = venue.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (venue.styles.isNotBlank()) {
                                                Text(
                                                    text = venue.styles,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = stageAccent,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = "عضویت اشتراکی، گفت‌وگوی تخصصی و ثبت درخواست اجرا",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DarkBrown.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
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
                                        PerfSarayeHousePhotoCard(
                                            house = house,
                                            onClick = { onOpenHouse(house.id) },
                                            modifier = Modifier.weight(1f)
                                        )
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
                            activeClubMembershipTarget = PerformancesClubsCatalog.generalClubTarget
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
            Text(
                text = venue.name,
                style = MaterialTheme.typography.titleMedium,
                color = MokDeepNavy,
                fontWeight = FontWeight.Bold,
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
                Text(
                    text = notice.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmWhite,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (notice.dateText.isNotBlank()) {
                    Text(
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
                            Text(
                                text = formatCompactClock(remaining),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold,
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
                        Text(
                            text = "شاخه تخصصی",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = house.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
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
    onSubmitClubSubscription: (String, String) -> Unit = { _, _ -> },
    onSubmitClubExecutiveRequest: (String, String, String, String, Boolean, String) -> Unit = { _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    if (venue == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("اطلاعات مکان اجرا یافت نشد.", style = MaterialTheme.typography.titleMedium)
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
            onOpenContact = onOpenContact
        )
        return
    }
    val stageAccent = venueAccentForType(venue.venueType)
    val venueProducts = products.filter {
        it.active && it.published && it.ownerType.equals("VENUE", true) && it.ownerId == venue.id
    }
    val venueEvents = events.filter {
        it.location.contains(venue.name, ignoreCase = true)
    }
    var venueSection by remember { mutableStateOf("INFO") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg),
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
                Text(venue.name, style = MaterialTheme.typography.headlineSmall, color = GoldLight, fontWeight = FontWeight.Bold)
                if (venue.activityType.isNotBlank()) {
                    BetmoAccentBadge(text = "نوع فعالیت: ${venue.activityType}", accentColor = stageAccent)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilterChip(
                    selected = venueSection == "INFO",
                    onClick = { venueSection = "INFO" },
                    label = { Text("مشخصات") }
                )
                androidx.compose.material3.FilterChip(
                    selected = venueSection == "PRODUCTS",
                    onClick = { venueSection = "PRODUCTS" },
                    label = { Text("محصولات و خدمات (${venueProducts.size})") }
                )
                androidx.compose.material3.FilterChip(
                    selected = venueSection == "EVENTS",
                    onClick = { venueSection = "EVENTS" },
                    label = { Text("برنامه‌ها (${venueEvents.size})") }
                )
            }
        }

        when (venueSection) {
            "PRODUCTS" -> {
                if (venueProducts.isEmpty()) {
                    item {
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                            Text(
                                "هنوز محصول یا خدمتی برای این مجموعه ثبت نشده است.",
                                modifier = Modifier.padding(16.dp),
                                color = DarkBrown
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
                            Text(
                                venue.upcomingPrograms.ifBlank { "برنامه فعالی در تقویم این مکان ثبت نشده است." },
                                modifier = Modifier.padding(16.dp),
                                color = DarkBrown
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
                                Text(ev.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                Text("${ev.dateText} • ${ev.location}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (venue.description.isNotBlank()) Text(venue.description, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                            MusicalRhythmDivider(accentColor = stageAccent)
                            if (venue.address.isNotBlank()) Text("نشانی: ${venue.address}", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                            if (venue.capacity.isNotBlank()) Text("ظرفیت: ${venue.capacity}", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                            if (venue.styles.isNotBlank()) Text("سبک‌های موسیقی: ${venue.styles}", style = MaterialTheme.typography.bodyMedium, color = stageAccent)
                            if (venue.upcomingPrograms.isNotBlank()) Text("برنامه‌های آینده:\n${venue.upcomingPrograms}", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                if (venue.phone.isNotBlank()) {
                                    LuxuryGoldButton(
                                        onClick = { UrlUtils.dialPhone(context, venue.phone) },
                                        darkStyle = true,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, tint = GoldLight)
                                        Spacer(Modifier.width(6.dp))
                                        Text("تماس")
                                    }
                                }
                                if (venue.reservationLink.isNotBlank()) {
                                    LuxuryGoldButton(
                                        onClick = { onOpenInAppUrl("رزرو ${venue.name}", venue.reservationLink) },
                                        darkStyle = false,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("لینک رزرو", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (venue.registrationLink.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onOpenInAppUrl("ثبت‌نام ${venue.name}", venue.registrationLink) },
                                    border = BorderStroke(1.dp, stageAccent),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("لینک ثبت‌نام اجرا", color = DarkBrown)
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenOrgTracks,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("همکاری و عضویت در تشکل‌های مرتبط", color = DarkBrown, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}
