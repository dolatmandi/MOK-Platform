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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CategoryNode
import com.example.data.model.ChatMessage
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.EventCountdownTimer
import com.example.data.model.ExternalLink
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.MediaItem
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
import com.example.ui.components.EventCountdownBanner
import com.example.ui.components.InternalBannerStrip
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.SlimEventCountdownBar
import com.example.ui.components.StaggeredLuxuryReveal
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
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.WarmWhite
import com.example.util.UrlUtils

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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BetmoSectionHeroCard(
            accentColor = ClassicalNavy,
            backgroundImageRes = R.drawable.img_hero_music_world,
            modifier = Modifier.testTag("ark_music_hero")
        ) {
            BetmoAccentBadge(text = "زیرمجموعه تخصصی برنامه‌ها", accentColor = ClassicalNavy)
            Text(
                text = "ARC MUSIC",
                fontFamily = CinzelFontFamily,
                style = MaterialTheme.typography.headlineMedium,
                color = GoldLight,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "چهار رکن استعدادیابی (کشف، شکوفایی، پرورش، ساخت) و سه محور Learning، Training و Branding",
                style = MaterialTheme.typography.bodyMedium,
                color = WarmWhite.copy(alpha = 0.92f)
            )
        }

        // 4 Talent Pillars Diagram
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ark_talent_pillars_card"),
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.6f))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "۴ رکن استعدادیابی ARC MUSIC",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenTalentPlan,
                        shape = RoundedCornerShape(14.dp),
                        color = StageBurgundy.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StageBurgundy.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ark_pillar_discovery")
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("۱. کشف استعداد", style = MaterialTheme.typography.labelLarge, color = StageBurgundy, fontWeight = FontWeight.Bold)
                            Text("متصل به ارک موسیقی و Branding", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                        }
                    }
                    Surface(
                        onClick = { selectedArkTab = 0 },
                        shape = RoundedCornerShape(14.dp),
                        color = ClassicalNavy.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ark_pillar_blooming")
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("۲. شکوفایی", style = MaterialTheme.typography.labelLarge, color = ClassicalNavy, fontWeight = FontWeight.Bold)
                            Text("متصل به Learning و BTMO", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { selectedArkTab = 0 },
                        shape = RoundedCornerShape(14.dp),
                        color = ClassicalNavy.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ark_pillar_nurturing")
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("۳. پرورش", style = MaterialTheme.typography.labelLarge, color = ClassicalNavy, fontWeight = FontWeight.Bold)
                            Text("متصل به Learning و آموزش", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                        }
                    }
                    Surface(
                        onClick = { selectedArkTab = 0 },
                        shape = RoundedCornerShape(14.dp),
                        color = ClassicalNavy.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ark_pillar_building")
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("۴. ساخت", style = MaterialTheme.typography.labelLarge, color = ClassicalNavy, fontWeight = FontWeight.Bold)
                            Text("متصل به Learning و کارگاه‌ها", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                        }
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
                    text = "مسیر چرخه‌ای ARC MUSIC: «کشف استعداد -> شکوفایی -> لرنینگ و برندینگ -> جامعه BTMO». نام و شماره تماس خود را ثبت کنید تا تیم مدیریت با شما تماس بگیرد.",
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
                            Text("درگاه یکپارچه آموزش موسیقی و وضعیت BETMO", color = ClassicalNavy, maxLines = 1)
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
    initialTypeTab: String = "HALL"
) {
    val venueTypes = SeedData.venueTypes
    val genres = SeedData.performanceGenres
    val resolvedInitialIndex = remember(initialTypeTab, venueTypes) {
        venueTypes.indexOfFirst { it.first.equals(initialTypeTab, ignoreCase = true) }.coerceAtLeast(0)
    }
    var selectedTypeIndex by remember(initialTypeTab) { mutableIntStateOf(resolvedInitialIndex) }
    var selectedGenreIndex by remember { mutableIntStateOf(0) }
    var audienceMode by remember { mutableStateOf("PRODUCE") } // "WATCH" or "PRODUCE"

    val activeType = venueTypes[selectedTypeIndex.coerceIn(0, venueTypes.lastIndex)]
    val activeTypeCode = activeType.first
    val activeGenre = genres[selectedGenreIndex]
    val stageAccent = venueAccentForType(activeTypeCode)

    val filteredVenues = when (activeTypeCode) {
        "CLUB" -> venues.filter { venue ->
            venue.venueType == "CLUB" &&
                (clubConfigs.firstOrNull { it.clubId == venue.id }?.active ?: true)
        }
        "SOCIETY" -> venues.filter {
            it.venueType == "SOCIETY" &&
                (activeGenre.first == "intro" || it.genreKey == activeGenre.first)
        }
        else -> emptyList()
    }
    val matchingHouses = if (activeTypeCode == "HOUSE") {
        houses.filter { it.active }
    } else {
        emptyList()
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

        if (activeTypeCode == "SOCIETY") {
            ScrollableTabRow(
                selectedTabIndex = selectedGenreIndex,
                containerColor = WarmWhite,
                contentColor = DarkBrown,
                edgePadding = 12.dp
            ) {
                genres.forEachIndexed { idx, (genreKey, genreLabel) ->
                    Tab(
                        selected = selectedGenreIndex == idx,
                        onClick = { selectedGenreIndex = idx },
                        text = {
                            Text(
                                text = genreLabel,
                                color = if (selectedGenreIndex == idx) stageAccent else DarkBrown.copy(alpha = 0.7f),
                                fontWeight = if (selectedGenreIndex == idx) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("venue_genre_tab_$genreKey")
                    )
                }
            }
        }

        LazyColumn(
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
                                    text = "بستر معرفی تالارهای رسمی، مکان‌های برگزاری کنسرت و برنامه‌های صحنه‌ای استان کرمانشاه.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkBrown.copy(alpha = 0.88f)
                                )
                                Text(
                                    text = "اطلاعات هر تالار، جزئیات برنامه‌ها، تاریخ و ساعت اجراها و لینک تهیه بلیت پس از برنامه‌ریزی و تأیید مدیریت در این بخش منتشر خواهد شد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.78f)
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
                }

                "CLUB" -> {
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
                                        val clubDrawableRes = com.example.ui.components.clubHeroDrawableForKey(venue.genreKey.ifBlank { venue.id })
                                        Surface(
                                            modifier = Modifier
                                                .size(60.dp)
                                                .testTag("perf_club_icon_${venue.id}"),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.72f)),
                                            color = LuxuryBlack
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
                                                    painter = painterResource(id = clubDrawableRes),
                                                    contentDescription = venue.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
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
                        itemsIndexed(matchingHouses, key = { _, h -> "house_${h.id}" }) { idx, house ->
                            StaggeredLuxuryReveal(index = idx) {
                                BetmoLuxuryGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("perf_house_card_${house.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    borderStroke = BorderStroke(1.dp, stageAccent.copy(alpha = 0.45f)),
                                    onClick = { onOpenHouse(house.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        val houseIconRes = instrumentDrawableForKey("${house.id} ${house.instrumentName} ${house.name}")
                                        Surface(
                                            modifier = Modifier
                                                .size(60.dp)
                                                .testTag("perf_house_icon_${house.id}"),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.72f)),
                                            color = LuxuryBlack
                                        ) {
                                            Image(
                                                painter = painterResource(id = houseIconRes),
                                                contentDescription = house.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = house.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (house.instrumentName.isNotBlank()) {
                                                Text(
                                                    text = house.instrumentName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = stageAccent,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = "فضای تخصصی ارتباط و تعامل نوازندگان ${house.instrumentName}",
                                                style = MaterialTheme.typography.bodySmall,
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
                }

                else -> {
                    // Tab "SOCIETY" (باشگاه‌ها) preserved intact
                    if (internalBanners.isNotEmpty()) {
                        item {
                            InternalBannerStrip(
                                banners = internalBanners,
                                placement = "PERFORMANCES",
                                onOpenBannerRoute = onOpenBannerRoute
                            )
                        }
                    }

                    item {
                        BetmoSectionHeroCard(
                            accentColor = stageAccent,
                            backgroundImageRes = R.drawable.img_venue_hall_stage
                        ) {
                            BetmoAccentBadge(text = "${activeType.second} • ${activeGenre.second}", accentColor = stageAccent)
                            Text(
                                text = "بخش اجرا: ۱. تالارها، ۲. کلوب‌ها، ۳. باشگاه‌ها و ۴. خانه‌ها",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "فضاهای فیزیکی اجرا شامل تالارهای رسمی، کلوب‌ها، باشگاه‌ها و خانه‌ها هستند؛ این بخش مستقل از ساختار «گروه‌نوازی» بوده و در کنار برگ‌ریزان قرار دارد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite.copy(alpha = 0.90f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onOpenSarayeNavazandegan,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack),
                                    modifier = Modifier.weight(1f).height(44.dp).testTag("perf_open_saraye_btn")
                                ) { Text("سرای نوازندگان", maxLines = 1, fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = onOpenGenreClubs,
                                    border = BorderStroke(1.dp, GoldLight),
                                    modifier = Modifier.weight(1f).height(44.dp).testTag("perf_open_clubs_btn")
                                ) { Text("کلوب‌ها و باشگاه‌ها", color = GoldLight, maxLines = 1, fontWeight = FontWeight.SemiBold) }
                            }
                            LuxuryGoldButton(
                                onClick = onOpenBargRizan,
                                darkStyle = false,
                                modifier = Modifier.fillMaxWidth().testTag("perf_open_barg_rizan_btn")
                            ) {
                                Text("ورود به برگ‌ریزان و آرشیو اجراها", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (eventTimers.any { it.active && it.matchesScope(CountdownScope.HALLS.key) }) {
                        item {
                            EventCountdownBanner(
                                timers = eventTimers,
                                scopeKey = CountdownScope.HALLS.key,
                                onOpenTicketUrl = onOpenInAppUrl
                            )
                        }
                    }

                    item {
                        DualAudienceModeCard(
                            sectionTitle = "تفکیک مخاطبان فضاهای اجرا",
                            selectedMode = audienceMode,
                            onSelectMode = { audienceMode = it },
                            watchSummary = "حالت مشاهده و تماشا: مرور تالارها، کلوب‌ها، باشگاه‌ها، خانه‌ها و تقویم اجراها بدون نیاز به عضویت اجرایی.",
                            produceSummary = "حالت ورود و مشارکت تولید: هماهنگی اجرا، رزرو صحنه و همکاری گروه‌های موسیقی در ۴ بستر اجرایی.",
                            testTagPrefix = "performances"
                        )
                    }

                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("performances_independence_card"),
                            shape = RoundedCornerShape(16.dp),
                            borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.6f))
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "استقلال تالارها و بسترهای اجرا",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "تالارهای رسمی، کلوب‌ها، باشگاه‌ها و خانه‌های موسیقی هویت مستقل خود را حفظ می‌کنند و با گروه‌نوازی ادغام نمی‌شوند.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    if (filteredVenues.isEmpty()) {
                        item {
                            BetmoEmptyStateCard(
                                title = "مکانی در ${activeType.second} (${activeGenre.second}) ثبت نشده است",
                                subtitle = "مشخصات باشگاه‌های موسیقی پس از تایید مدیر در پنل مدیریت نمایش داده می‌شوند.",
                                isEditor = isEditor,
                                onOpenAdmin = onOpenAdmin,
                                onContactSupport = onOpenContact
                            )
                        }
                    } else {
                        itemsIndexed(filteredVenues) { idx, venue ->
                            StaggeredLuxuryReveal(index = idx) {
                                BetmoLuxuryGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("venue_card_${venue.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    borderStroke = BorderStroke(1.dp, stageAccent.copy(alpha = 0.35f)),
                                    onClick = { onOpenVenue(venue.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(stageAccent),
                                            contentAlignment = Alignment.Center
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
                                                    painter = painterResource(id = R.drawable.img_venue_hall_stage),
                                                    contentDescription = venue.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Icon(Icons.Default.Stadium, contentDescription = null, tint = GoldLight)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(venue.name, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                            if (venue.address.isNotBlank()) {
                                                Text(venue.address, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            if (venue.styles.isNotBlank()) {
                                                Text(venue.styles, style = MaterialTheme.typography.labelSmall, color = stageAccent, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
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
    onSubmitClubExecutiveRequest: (String, String, String, String, Boolean, String) -> Unit = { _, _, _, _, _, _ -> },
    clubChatPreviewMessages: List<ChatMessage> = emptyList(),
    clubMediaPreview: List<MediaItem> = emptyList(),
    onOpenVideo: (String) -> Unit = {},
    artists: List<com.example.data.model.Artist> = emptyList(),
    houses: List<InstrumentHouse> = emptyList(),
    clubs: List<com.example.data.model.GenreClub> = emptyList(),
    activeSpaceMembers: List<SpaceSubscriptionMember> = emptyList(),
    clubPieceProposals: List<com.example.data.model.SpacePieceProposal> = emptyList(),
    clubArchiveComments: List<com.example.data.model.SpaceArchiveComment> = emptyList(),
    onSubmitClubPieceProposal: (String, String, List<String>, String, String) -> Unit = { _, _, _, _, _ -> },
    onToggleClubProposalInterest: (String) -> Unit = {},
    onFormClubProposalGroup: (com.example.data.model.SpacePieceProposal) -> Unit = {},
    onSubmitGroupClubExecutiveRequest: ((String, String, String, String, String, String, String, Boolean, String, String) -> Unit)? = null,
    onAddClubArchiveComment: (String, String, String) -> Unit = { _, _, _ -> },
    onToggleClubArchiveCommentLike: (String) -> Unit = {},
    onDeleteClubArchiveComment: (String) -> Unit = {},
    onOpenArtistPage: (String) -> Unit = {},
    onOpenLinkedHouse: (String) -> Unit = {},
    onOpenLinkedClub: (String) -> Unit = {}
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
            onOpenContact = onOpenContact,
            chatPreviewMessages = clubChatPreviewMessages,
            clubMediaPreview = clubMediaPreview,
            onOpenVideo = onOpenVideo,
            artists = artists,
            houses = houses,
            clubs = clubs,
            activeMembers = activeSpaceMembers,
            pieceProposals = clubPieceProposals,
            archiveComments = clubArchiveComments,
            onSubmitPieceProposal = onSubmitClubPieceProposal,
            onToggleProposalInterest = onToggleClubProposalInterest,
            onFormProposalGroup = onFormClubProposalGroup,
            onSubmitGroupExecutiveRequest = onSubmitGroupClubExecutiveRequest,
            onAddArchiveComment = onAddClubArchiveComment,
            onToggleArchiveCommentLike = onToggleClubArchiveCommentLike,
            onDeleteArchiveComment = onDeleteClubArchiveComment,
            onOpenArtistPage = onOpenArtistPage,
            onOpenLinkedHouse = onOpenLinkedHouse,
            onOpenLinkedClub = onOpenLinkedClub,
            onOpenInAppUrl = onOpenInAppUrl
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
            BetmoSectionHeroCard(
                accentColor = stageAccent,
                backgroundImageRes = R.drawable.img_venue_hall_stage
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
