package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.PositionConfig
import com.example.data.model.SeedData
import com.example.data.model.UserPosition
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.PositionApplicationDialog
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

/**
 * 4 Core BTMO Positions Hub:
 * 1. جامعه عمومی (PUBLIC)
 * 2. جامعه تخصصی (SPECIALIZED)
 * 3. اطلس (ATLAS)
 * 4. انجلز (ANGELS - hosts مرکز مهارت‌آموزی موسیقی و دیپلم موسیقی)
 */
@Composable
fun PositionsHubScreen(
    positions: List<PositionConfig>,
    activePosition: UserPosition,
    portalSession: PortalAuthSession,
    onSelectAndOpenPosition: (PositionConfig) -> Unit,
    onOpenElevator: () -> Unit,
    onOpenBand: (() -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg))),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                BetmoAccentBadge(text = "۴ دسته‌بندی عضویت MOK", accentColor = ClassicalNavy)
                MokText(
                    text = "دسته‌بندی عضویت خود را بشناسید و درخواست دهید",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "۱. جامعه عمومی (فضای یکپارچه شهروندان، دانش‌آموزان، والدین، دانشجویان و علاقه‌مندان) • ۲. جامعه اختصاصی (دانش‌آموزان واجد شرایط) • ۳. اطلس هنرمندان (هنرجویان خارج از BTMO) • ۴. انجلسها (اعضای تأییدشده BTMO).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.88f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    MokText(
                        text = "دسته‌بندی فعال شما: ${activePosition.titleFa}",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (onOpenBand != null) {
                    OutlinedButton(
                        onClick = onOpenBand,
                        border = BorderStroke(1.2.dp, GoldLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("positions_open_band_btn")
                    ) {
                        MokText("ساختار تخصصی گروه‌نوازی (سبک‌ها و رده‌های سنی)", color = GoldLight, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        itemsIndexed(positions.filter { it.active }.sortedBy { it.sortOrder }, key = { _, p -> p.id }) { idx, pos ->
            val posEnum = UserPosition.fromRaw(pos.positionKey)
            val isCurrent = activePosition == posEnum
            val icon = when (posEnum) {
                UserPosition.PUBLIC -> Icons.Default.Groups
                UserPosition.SPECIALIZED -> Icons.Default.MusicNote
                UserPosition.ATLAS -> Icons.Default.Explore
                UserPosition.ANGELS -> Icons.Default.WorkspacePremium
            }
            val posAccent = positionAccent(posEnum)
            StaggeredLuxuryReveal(index = idx) {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("position_card_${pos.positionKey}"),
                    shape = RoundedCornerShape(20.dp),
                    borderStroke = BorderStroke(
                        if (isCurrent) 2.dp else 1.2.dp,
                        if (isCurrent) GoldAccent else posAccent.copy(alpha = 0.35f)
                    ),
                    onClick = { onSelectAndOpenPosition(pos) }
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = posAccent,
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.6f)),
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = GoldLight
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MokText(
                                        text = pos.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "فعال",
                                            tint = posAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                MokText(
                                    text = pos.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = posAccent
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = posAccent)
                        }
                        MokText(pos.intro, style = MaterialTheme.typography.bodySmall, color = DarkBrown.copy(alpha = 0.88f))
                        if (posEnum == UserPosition.ANGELS) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (portalSession.isAngelsApproved) GoldLight.copy(alpha = 0.35f) else CreamBg,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (portalSession.isAngelsApproved) Icons.Default.Verified else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = StageBurgundy,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    MokText(
                                        text = if (portalSession.isAngelsApproved) {
                                            "دسترسی انجلسها و مرکز مهارت‌آموزی فعال است • رنگ: ${portalSession.angelsColorGroup.titleFa}"
                                        } else {
                                            "میزبان مرکز مهارت‌آموزی، دسته‌بندی رنگی و دیپلم موسیقی (${portalSession.angelsStatus.titleFa})"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenElevator,
                border = BorderStroke(1.2.dp, DeepGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Apartment, contentDescription = null, tint = DeepGold)
                Spacer(Modifier.width(8.dp))
                MokText("باز کردن آسانسور راهنمای طبقات", color = TextPrimary, fontWeight = FontWeight.Normal)
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
fun PositionDetailScreen(
    positionConfig: PositionConfig?,
    portalSession: PortalAuthSession,
    contactSettings: ContactSettings,
    organizations: List<OrganizationItem> = SeedData.defaultOrganizations,
    onOpenPerformances: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenBargRizan: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenHouses: () -> Unit,
    onOpenClubs: () -> Unit,
    onOpenChatHub: () -> Unit,
    onOpenAngelsSkillCenter: () -> Unit,
    onOpenAboutBtmo: () -> Unit = {},
    onSubmitRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onSubmitRequestWithIdentity: ((
        firstName: String,
        lastName: String,
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        confirmOverwrite: Boolean
    ) -> Unit)? = null
) {
    if (positionConfig == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            MokText("اطلاعات دسته‌بندی یافت نشد.", color = TextPrimary)
        }
        return
    }

    val posEnum = UserPosition.fromRaw(positionConfig.positionKey)
    val accent = positionAccent(posEnum)
    var applicationPosition by remember { mutableStateOf<UserPosition?>(null) }
    var showPublicActivities by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("position_detail_screen_${posEnum.key}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = accent,
                backgroundImageRes = when (posEnum) {
                    UserPosition.PUBLIC -> R.drawable.img_venue_hall_stage
                    UserPosition.SPECIALIZED -> R.drawable.img_inst_tar_setar
                    UserPosition.ATLAS -> R.drawable.img_btmo_corridor
                    UserPosition.ANGELS -> R.drawable.img_hero_music_world
                }
            ) {
                BetmoAccentBadge(text = positionConfig.subtitle, accentColor = accent)
                MokText(
                    text = positionConfig.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = positionConfig.intro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MokText("شرایط و حدود دسترسی دسته‌بندی", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(positionConfig.conditions, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    MusicalRhythmDivider(accentColor = accent)
                    MokText("امکانات و خدمات", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(positionConfig.services, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }

        when (posEnum) {
            UserPosition.PUBLIC -> {
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderStroke = BorderStroke(1.2.dp, ContemporaryTeal.copy(alpha = 0.45f))
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MokText(
                                text = "فضای یکپارچه جامعه عمومی",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "این بخش به‌صورت یکپارچه برای دانش‌آموزان، والدین، دانشجویان، شهروندان، اعضای تشکل‌های آزاد و علاقه‌مندان موسیقی طراحی شده است. مجاز به مشاهده فضاها و ثبت‌نام به‌عنوان تماشاگر هستید؛ ثبت‌نام اجرایی رویدادها و کارگاه‌ها یا پویش‌های اختصاصی ویژه دسته‌بندی‌های تخصصی است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.9f)
                            )
                            OutlinedButton(
                                onClick = { showPublicActivities = !showPublicActivities },
                                border = BorderStroke(1.2.dp, ContemporaryTeal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("public_activities_toggle_btn")
                            ) {
                                MokText(
                                    text = "مشاهده فعالیتهای انجمن",
                                    color = ContemporaryTeal,
                                    fontWeight = FontWeight.Normal
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (showPublicActivities) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = ContemporaryTeal
                                )
                            }
                            AnimatedVisibility(visible = showPublicActivities) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .testTag("public_activities_list"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SeedData.publicAssociationActivities.forEach { (actTitle, actDesc) ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = CreamBg,
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                MokText(actTitle, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                                                MokText(actDesc, style = MaterialTheme.typography.bodySmall, color = DarkBrown.copy(alpha = 0.85f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LuxuryGoldButton(onClick = onOpenPerformances, darkStyle = true, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Stadium, contentDescription = null, tint = GoldAccent)
                            Spacer(Modifier.width(8.dp))
                            MokText("مشاهده بخش اجرا (تالارها، کلوب‌ها، باشگاه‌ها و خانه‌ها)", fontWeight = FontWeight.Normal)
                        }
                        LuxuryGoldButton(onClick = onOpenEvents, darkStyle = false, modifier = Modifier.fillMaxWidth()) {
                            MokText("رویدادها و ثبت‌نام تماشاگران", fontWeight = FontWeight.Normal)
                        }
                        OutlinedButton(
                            onClick = onOpenBargRizan,
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { MokText("تماشای برگ\u200Cریزان", color = TextPrimary) }
                    }
                }
            }
            UserPosition.SPECIALIZED -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LuxuryGoldButton(
                            onClick = { applicationPosition = UserPosition.SPECIALIZED },
                            darkStyle = true,
                            modifier = Modifier.fillMaxWidth().testTag("specialized_apply_button")
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = GoldAccent)
                            Spacer(Modifier.width(8.dp))
                            MokText("ثبت درخواست عضویت جامعه اختصاصی (دانش‌آموزان)", fontWeight = FontWeight.Normal)
                        }
                        LuxuryGoldButton(onClick = onOpenHouses, darkStyle = false, modifier = Modifier.fillMaxWidth().testTag("pos_spec_houses_btn")) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = DarkBrown)
                            Spacer(Modifier.width(8.dp))
                            MokText("سرای نوازندگان (خانه‌های تخصصی ساز)", fontWeight = FontWeight.Normal)
                        }
                        OutlinedButton(
                            onClick = onOpenClubs,
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pos_spec_clubs_btn")
                        ) { MokText("کلوب‌ها و باشگاه‌های موسیقی", color = TextPrimary, fontWeight = FontWeight.Normal) }
                        OutlinedButton(
                            onClick = onOpenChatHub,
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null, tint = DeepGold)
                            Spacer(Modifier.width(8.dp))
                            MokText("فضای گفتگو و تولید آثار گروهی", color = TextPrimary, fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
            UserPosition.ATLAS -> {
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MokText(
                                text = "حدود دسترسی اطلس هنرمندان",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "هنرجویان مشغول آموزش خارج از بتمو می‌توانند فضاها، تالارها، کلوب‌ها و فعالیت‌ها را مشاهده و در رویدادها/کارگاه‌ها ثبت‌نام کنند؛ گفتگوی داخلی کلوب‌ها منحصراً ویژه اعضای تأییدشده انجلسهاست.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.88f)
                            )
                            LuxuryGoldButton(
                                onClick = { applicationPosition = UserPosition.ATLAS },
                                darkStyle = true,
                                modifier = Modifier.fillMaxWidth().testTag("atlas_apply_button")
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = null, tint = GoldAccent)
                                Spacer(Modifier.width(8.dp))
                                MokText("تکمیل فرم درخواست اطلس هنرمندان", fontWeight = FontWeight.Normal)
                            }
                            OutlinedButton(
                                onClick = onOpenClubs,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                MokText("مشاهده کلوب‌ها و فضاهای اجرا", color = TextPrimary, fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }
            UserPosition.ANGELS -> {
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderStroke = BorderStroke(1.5.dp, GoldAccent)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.School, contentDescription = null, tint = StageBurgundy)
                                MokText(
                                    text = "تأیید انجلسها، تعیین رنگ و مرکز مهارت‌آموزی",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            MokText(
                                text = "وضعیت فعلی انجلس: ${if (portalSession.isAdminSession) "مدیر تأییدشده" else portalSession.angelsStatus.titleFa}",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepGold,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("angels_status_label")
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(portalSession.angelsColorGroup.hexColor).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(portalSession.angelsColorGroup.hexColor)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Palette, contentDescription = null, tint = Color(portalSession.angelsColorGroup.hexColor))
                                    MokText(
                                        text = "دسته رنگی انجلس: ${portalSession.angelsColorGroup.titleFa}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.testTag("angels_color_group_label")
                                    )
                                }
                            }
                            if (portalSession.isAngelsApproved) {
                                LuxuryGoldButton(
                                    onClick = onOpenAngelsSkillCenter,
                                    darkStyle = true,
                                    modifier = Modifier.fillMaxWidth().testTag("open_angels_skill_center_btn")
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = GoldAccent)
                                    Spacer(Modifier.width(8.dp))
                                    MokText("ورود به مرکز مهارت‌آموزی موسیقی", fontWeight = FontWeight.Normal)
                                }
                                OutlinedButton(
                                    onClick = onOpenChatHub,
                                    border = BorderStroke(1.2.dp, StageBurgundy),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Default.Forum, contentDescription = null, tint = StageBurgundy)
                                    Spacer(Modifier.width(8.dp))
                                    MokText("ورود به گفتگوی کلوب‌ها (ویژه انجلسها)", color = StageBurgundy, fontWeight = FontWeight.Normal)
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CreamBg,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = DeepGold)
                                        MokText(
                                            text = "تأیید عضویت انجلسها، تعیین دسته رنگی (طلایی، قرمز، آبی، سبز، تیره) و دسترسی به گفتگوی کلوب‌ها و مرکز مهارت‌آموزی پس از ثبت درخواست و ارزیابی مدیریت فعال می‌شود.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                                if (portalSession.angelsStatus == AngelsStatus.NONE || portalSession.angelsStatus == AngelsStatus.REJECTED) {
                                    LuxuryGoldButton(
                                        onClick = { applicationPosition = UserPosition.ANGELS },
                                        darkStyle = true,
                                        modifier = Modifier.fillMaxWidth().testTag("angels_apply_button")
                                    ) {
                                        MokText("ثبت درخواست تأیید و تعیین رنگ انجلس", fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenAboutBtmo,
                border = BorderStroke(1.2.dp, GoldAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("position_about_btmo_btn")
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = DeepGold)
                Spacer(Modifier.width(8.dp))
                MokText("آشنایی با BTMO و مراکز تخصصی همکار", color = TextPrimary, fontWeight = FontWeight.Normal)
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    applicationPosition?.let { targetPos ->
        PositionApplicationDialog(
            position = targetPos,
            targetTitle = positionConfig.title,
            organizations = organizations,
            defaultName = portalSession.displayName,
            defaultPhone = portalSession.phone,
            onDismiss = { applicationPosition = null },
            onSubmit = onSubmitRequest,
            onSubmitWithIdentity = onSubmitRequestWithIdentity
        )
    }
}

/**
 * Angels-exclusive Skill Center & Music Diploma section.
 * Strictly gated by portalSession.isAngelsApproved!
 */
@Composable
fun AngelsSkillCenterScreen(
    portalSession: PortalAuthSession,
    pages: List<CmsPage>,
    contactSettings: ContactSettings,
    onSubmitRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onBackToAngels: () -> Unit,
    onOpenContact: () -> Unit
) {
    var showSkillRequestDialog by remember { mutableStateOf(false) }

    if (!portalSession.isAngelsApproved) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WarmWhite)
                .padding(24.dp)
                .testTag("angels_skill_locked_screen"),
            contentAlignment = Alignment.Center
        ) {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(44.dp))
                    MokText(
                        text = "بخش ویژه اعضای تأییدشده انجلز (Angels)",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "مرکز مهارت‌آموزی موسیقی و دیپلم موسیقی فقط برای کاربران دارای تأییدیه انجلز فعال است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Button(
                        onClick = onBackToAngels,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        MokText("بازگشت به صفحه انجلز و ثبت درخواست", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
        return
    }

    val matchedPages = pages.filter { it.categoryId == "angels_skill_center" || it.categoryId == "comm_skill_center" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("angels_skill_unlocked_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = StageBurgundy,
                backgroundImageRes = R.drawable.img_inst_piano
            ) {
                BetmoAccentBadge(text = "بخش تأییدشده انجلز", accentColor = StageBurgundy)
                MokText(
                    text = "مرکز مهارت‌آموزی موسیقی و دیپلم موسیقی",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "ویژه اعضای تأییدشده دسته‌بندی انجلسها (Angels) در پلتفرم MOK — راهنمای مسیر مهارت‌آموزی، شرایط ارزیابی و دیپلم مهارتی موسیقی.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.9f)
                )
                LuxuryGoldButton(
                    onClick = { showSkillRequestDialog = true },
                    darkStyle = false,
                    modifier = Modifier.fillMaxWidth().testTag("skill_center_request_btn")
                ) {
                    MokText("ثبت درخواست ارزیابی و مشاوره مهارت‌آموزی", fontWeight = FontWeight.Normal)
                }
            }
        }

        itemsIndexed(matchedPages) { _, p ->
            BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MokText(p.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(p.content, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }

        if (matchedPages.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MokText("سرفصل‌های مسیر مهارت‌آموزی و دیپلم موسیقی", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText(
                            text = "• معرفی استانداردهای مهارت‌آموزی موسیقی در تشکل‌های همکار کرمانشاه\n• راهنمای شرکت در آزمون‌های عملی و نظری دیپلم موسیقی\n• هماهنگی مستقیم با اساتید و کارگروه تخصصی انجلز",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showSkillRequestDialog) {
        RequestSubmissionDialog(
            title = "درخواست مرکز مهارت‌آموزی و دیپلم موسیقی",
            requestType = "SKILL_CENTER",
            targetTitle = "مرکز مهارت‌آموزی انجلز",
            defaultName = portalSession.displayName,
            onDismiss = { showSkillRequestDialog = false },
            onSubmit = onSubmitRequest
        )
    }
}

private fun positionAccent(position: UserPosition): Color = when (position) {
    UserPosition.PUBLIC -> ContemporaryTeal
    UserPosition.SPECIALIZED -> TraditionalJade
    UserPosition.ATLAS -> ClassicalNavy
    UserPosition.ANGELS -> StageBurgundy
}
