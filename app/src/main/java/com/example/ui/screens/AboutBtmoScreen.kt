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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Stars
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ContactSettings
import com.example.data.model.MediaItem
import com.example.data.model.SeedData
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MusicalRhythmDivider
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
import com.example.util.JalaliCalendar

/**
 * Dedicated screen introducing BTMO/MOK's role, partner centers (Azad Uni, Student Music Assoc,
 * Skill Training Center), and certificate issuing centers.
 */
@Composable
fun AboutBtmoScreen(
    contactSettings: ContactSettings,
    onOpenOrgTracks: () -> Unit,
    onOpenPositions: () -> Unit = {},
    onOpenHouses: () -> Unit = {},
    onOpenClubs: () -> Unit = {},
    onOpenAmbassadorPortal: () -> Unit = {},
    onOpenChatHub: () -> Unit = {},
    onOpenContact: () -> Unit,
    onOpenBtmoSubPage: (String) -> Unit = {},
    onOpenOunBaMan: () -> Unit = {},
    mediaItems: List<MediaItem> = emptyList(),
    isEditor: Boolean = false,
    onOpenVideo: (String) -> Unit = {},
    onOpenAdmin: () -> Unit = {},
    onOpenGoldenAngelsPortal: () -> Unit = {},
    onOpenColorfulPortal: () -> Unit = {}
) {
    val introVideos = mediaItems
        .filter {
            it.active && it.approved &&
                (it.categoryId.equals("about_btmo_intro", ignoreCase = true) ||
                    it.sourceSection.equals("BTMO_INTRO", ignoreCase = true))
        }
        .sortedBy { it.sortOrder }
    val journeySteps = listOf(
        "۱. ورود به فضای تشکل‌های جامعه موسیقی کرمانشاه بدون اجبار به ثبت‌نام اولیه",
        "۲. آشنایی با فعالیت‌ها، اجراها، محصولات، رویدادها و مجموعه‌های فعال استان",
        "۳. کشف زمینه علاقه، سطح مهارت و هدف موسیقایی خود",
        "۴. هدایت به تشکل یا جایگاه عضویت متناسب با شرایط و علاقه فردی",
        "۵. بهره‌مندی از مراکز همکار، کارگاه‌های مهارتی و مدارک معتبر موسیقی",
        "۶. اقدام آگاهانه و داوطلبانه برای عضویت، همکاری یا شرکت در اجراها"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("about_btmo_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_btmo_lobby
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.6.dp, MetallicGoldBrush),
                        color = LuxuryBlack
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mok_logo),
                            contentDescription = "نشان رسمی مرکز MOK",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(58.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        BetmoAccentBadge(text = "مرکز سازماندهی، مراکز همکار و مدارک موسیقی", accentColor = ClassicalNavy)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "آشنایی با BTMO و مراکز تخصصی MOK",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("about_btmo_title")
                        )
                    }
                }
                Text(
                    text = "بتمو / MOK ساختار پشتیبان، راهنما و پیونددهنده میان تشکل‌های مستقل موسیقی کرمانشاه است و بدون دخالت در هویت مستقل تشکل‌ها، خدمات تخصصی و مسیرهای مهارتی را در اختیار اعضا می‌گذارد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.94f),
                    textAlign = TextAlign.Justify
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Hub, contentDescription = null, tint = DeepGold)
                        Text(
                            text = "نقش بتمو و حفظ استقلال تشکل‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "هر تشکل، انجمن، دانشگاه و آموزشگاه همکار هویت و جامعه مستقل خود را حفظ می‌کند. نقش بتمو ایجاد زیرساخت ارتباطی، شناسایی و پرورش استعدادها، معرفی مراکز همکار و ارائه خدمات حرفه‌ای برای اعضاست.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkBrown,
                        textAlign = TextAlign.Justify
                    )
                    MusicalRhythmDivider(accentColor = TraditionalJade)
                    Text(
                        text = "مسیر تدریجی تجربه کاربر در پلتفرم",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepGold,
                        fontWeight = FontWeight.Bold
                    )
                    journeySteps.forEach { step ->
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LuxuryGoldButton(
                        onClick = onOpenOrgTracks,
                        darkStyle = true,
                        modifier = Modifier.fillMaxWidth().testTag("about_btmo_org_tracks_btn")
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = GoldAccent)
                        Spacer(Modifier.width(8.dp))
                        Text("انتخاب تشکل مناسب (۴ بخش اصلی)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // BTMO Introduction Video Section (managed by Admin)
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_btmo_video_card"),
                borderStroke = BorderStroke(1.3.dp, GoldAccent.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = DeepGold)
                        Text(
                            text = "ویدئوی معرفی BTMO",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "آشنایی تصویری با مفهوم، اهداف، ساختار و فعالیت‌های BTMO در سامانه MOK",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold
                    )
                    if (introVideos.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ParchmentCream,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircle,
                                    contentDescription = null,
                                    tint = DeepGold,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "فضای اختصاصی نمایش ویدئوی معرفی BTMO آماده است؛ پس از ثبت ویدئو توسط مدیریت MOK، در اینجا پخش می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    textAlign = TextAlign.Center
                                )
                                if (isEditor) {
                                    OutlinedButton(
                                        onClick = onOpenAdmin,
                                        border = BorderStroke(1.dp, ClassicalNavy),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .testTag("about_btmo_admin_video_btn")
                                    ) {
                                        Text("بارگذاری ویدئوی معرفی در پنل مدیریت", color = ClassicalNavy, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        introVideos.forEach { video ->
                            Surface(
                                onClick = { onOpenVideo(video.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = LuxuryBlack,
                                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_btmo_video_${video.id}")
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(176.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (video.thumbnailUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = video.thumbnailUrl,
                                                contentDescription = video.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_btmo_lobby),
                                                contentDescription = video.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = LuxuryBlack.copy(alpha = 0.78f),
                                            border = BorderStroke(1.5.dp, GoldLight)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayCircle,
                                                contentDescription = "پخش ویدئوی معرفی BTMO",
                                                tint = GoldLight,
                                                modifier = Modifier.padding(6.dp).size(40.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = video.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GoldLight,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (video.description.isNotBlank()) {
                                            Text(
                                                text = video.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = WarmWhite.copy(alpha = 0.88f)
                                            )
                                        }
                                        if (video.duration.isNotBlank()) {
                                            Text(
                                                text = "مدت: ${JalaliCalendar.toPersianDigits(video.duration)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldAccent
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

        // Golden Angels Introduction Card
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_golden_angels_card"),
                borderStroke = BorderStroke(1.3.dp, GoldAccent.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Stars, contentDescription = null, tint = DeepGold)
                        Text(
                            text = "معرفی Golden Angels (گلدن انجلز)",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Golden Angels جایگاه اعضای فعال، متخصص و تأییدشده BTMO است. اعضای این جایگاه پس از ارزیابی و تأیید پرونده هنری، به کلوب‌های تخصصی، فضای گفت‌وگوی هنرمندان، مرکز مهارت‌آموزی موسیقی، مسترکلاس‌ها و برنامه‌های ویژه اجرا دسترسی کامل دارند.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkBrown,
                        textAlign = TextAlign.Justify
                    )
                    OutlinedButton(
                        onClick = onOpenGoldenAngelsPortal,
                        border = BorderStroke(1.2.dp, DeepGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("about_open_golden_angels_btn")
                    ) {
                        Text("ورود به پرتال Golden Angels", color = DarkBrown, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Colorful (رنگ‌ها) Introduction Card
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_colorful_card"),
                borderStroke = BorderStroke(1.3.dp, ContemporaryTeal.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = ContemporaryTeal)
                        Text(
                            text = "معرفی Colorful (رنگ‌ها در BTMO)",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "ساختار Colorful یا دسته‌بندی رنگ‌ها در BTMO مسیرها و گرایش‌های گوناگون فعالیت هنرمندان و پویش‌های تخصصی را مشخص می‌کند تا هر عضو متناسب با رنگ و حوزه فعالیت خود به برنامه‌ها، کارگاه‌ها و هم‌افزایی‌های هدفمند متصل شود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkBrown,
                        textAlign = TextAlign.Justify
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "قرمز (RED)" to StageBurgundy,
                            "آبی (BLUE)" to ClassicalNavy,
                            "سبز (GREEN)" to TraditionalJade,
                            "تیره (DARK)" to LuxuryBlack,
                            "طلایی (GOLD)" to FestivalAmber
                        ).forEach { (label, color) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = color.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenColorfulPortal,
                        border = BorderStroke(1.2.dp, ContemporaryTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("about_open_colorful_btn")
                    ) {
                        Text("مشاهده ساختار Colorful و پرتال‌ها", color = ContemporaryTeal, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Partner Centers (دانشگاه آزاد اسلامی، انجمن موسیقی دانش‌آموزی، مرکز مهارت‌آموزی موسیقی)
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_partner_centers_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "مراکز همکار و خدمات تخصصی",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    SeedData.partnerCenters.forEach { center ->
                        val accent = Color(center.accentHex)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ParchmentCream,
                            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_center_${center.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BetmoAccentBadge(text = center.badge, accentColor = accent)
                                Text(
                                    text = center.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = center.shortIntro,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
                                )
                                Text(
                                    text = "خدمات و مدارک: ${center.servicesAndCertificates}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "شرایط استفاده: ${center.conditions}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { onOpenBtmoSubPage(center.routeKey) },
                                    border = BorderStroke(1.dp, accent),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Text("مشاهده و اقدام برای ${center.name}", color = accent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Certificate Issuing Centers (مراکز صادرکننده مدارک موسیقی)
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_cert_centers_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = DeepGold)
                        Text(
                            text = "مراکز صادرکننده مدارک موسیقی",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    SeedData.certIssuingCenters.forEach { cert ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = WarmWhite,
                            border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cert_center_${cert.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = cert.centerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "مدارک قابل دریافت: ${cert.certificateTypes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "کاربرد و اعتبار: ${cert.applicationsAndValue}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
                                )
                                Text(
                                    text = "شرایط: ${cert.conditions}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "مراحل اقدام: ${cert.applicationSteps}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClassicalNavy,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focused Supporting Subpages
        if (SeedData.btmoWorldSubPages.isNotEmpty()) {
            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "راهنمای تکمیلی مراکز و فضاها",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        SeedData.btmoWorldSubPages.forEach { (key, subTitle, subSubtitle) ->
                            BetmoLuxuryGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_subpage_$key"),
                                shape = RoundedCornerShape(14.dp),
                                borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.35f)),
                                onClick = { onOpenBtmoSubPage(key) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(subTitle, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                        Text(subSubtitle, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                                }
                            }
                        }
                        TextButtonOrHint()
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun TextButtonOrHint() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold, modifier = Modifier.size(14.dp))
        Text(
            text = "تمام خدمات بدون اجبار و متناسب با علاقه شما در دسترس است.",
            style = MaterialTheme.typography.labelSmall,
            color = DeepGold
        )
    }
}
