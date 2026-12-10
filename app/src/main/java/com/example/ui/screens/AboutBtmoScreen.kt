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
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.model.BtmoShowcaseConfig
import com.example.R
import com.example.data.model.ContactSettings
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
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.UrlUtils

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
    showcaseConfig: BtmoShowcaseConfig = SeedData.defaultBtmoShowcaseConfig,
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> }
) {
    var showVideoPlayerDialog by remember { mutableStateOf(false) }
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
                            text = "مفهوم BTMO و حفظ استقلال تشکل‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = showcaseConfig.conceptText.ifBlank {
                            "هر تشکل، انجمن، دانشگاه و آموزشگاه همکار هویت و جامعه مستقل خود را حفظ می‌کند. نقش بتمو ایجاد زیرساخت ارتباطی، شناسایی و پرورش استعدادها، معرفی مراکز همکار و ارائه خدمات حرفه‌ای برای اعضاست."
                        },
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

        // Golden Angels & Colorful Showcase Cards
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_btmo_angels_colorful_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ParchmentCream,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepGold)
                                Text(
                                    text = "معرفی Golden Angels",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = showcaseConfig.goldenAngelsText.ifBlank {
                                    "جایگاه Golden Angels ویژه حامیان، سرمایه‌گذاران فرهنگی و همراهان کلیدی است که از پروژه‌ها و اجراهای موسیقی حمایت می‌کنند."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, ContemporaryTeal.copy(alpha = 0.48f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Palette, contentDescription = null, tint = ContemporaryTeal)
                                Text(
                                    text = "معرفی Colorful",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = showcaseConfig.colorfulText.ifBlank {
                                    "ساختار Colorful نشان‌دهنده گروه‌ها، سبک‌ها و تنوع رنگ‌های تخصصی اعضا و انجلز در اکوسیستم MOK است."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
                            )
                        }
                    }
                }
            }
        }

        // BTMO Intro Video Card (CMS-driven)
        item {
            val videoUrl = showcaseConfig.introVideoUrl.trim()
            val hasVideo = videoUrl.isNotBlank() && UrlUtils.isSafeWebUrl(videoUrl)
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_btmo_video_card"),
                borderStroke = BorderStroke(1.2.dp, MetallicGoldBrush)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = showcaseConfig.introVideoTitle.ifBlank { "ویدئوی معرفی BTMO" },
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(LuxuryBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showcaseConfig.introVideoCoverUrl.isNotBlank()) {
                            AsyncImage(
                                model = showcaseConfig.introVideoCoverUrl,
                                contentDescription = showcaseConfig.introVideoTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_btmo_lobby),
                                contentDescription = showcaseConfig.introVideoTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (hasVideo) {
                            Surface(
                                shape = CircleShape,
                                color = LuxuryBlack.copy(alpha = 0.78f),
                                border = BorderStroke(1.2.dp, GoldLight)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircle,
                                    contentDescription = "پخش ویدئوی معرفی BTMO",
                                    tint = GoldLight,
                                    modifier = Modifier.padding(8.dp).size(42.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LuxuryBlack.copy(alpha = 0.82f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.VideocamOff, contentDescription = null, tint = GoldLight)
                                    Text(
                                        text = "در انتظار انتشار ویدئو توسط مدیریت",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GoldLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    if (hasVideo) {
                        LuxuryGoldButton(
                            onClick = {
                                val lower = videoUrl.lowercase()
                                if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains("/object/public/")) {
                                    showVideoPlayerDialog = true
                                } else {
                                    onOpenInAppUrl(showcaseConfig.introVideoTitle.ifBlank { "ویدئوی معرفی BTMO" }, videoUrl)
                                }
                            },
                            darkStyle = false,
                            modifier = Modifier.fillMaxWidth().testTag("about_btmo_play_video_btn")
                        ) {
                            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = LuxuryBlack)
                            Spacer(Modifier.width(8.dp))
                            Text("پخش ویدئوی معرفی BTMO", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (showcaseConfig.goalsAndStructureText.isNotBlank()) {
                        HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                        Text(
                            text = "اهداف و ساختار تکمیلی BTMO",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = showcaseConfig.goalsAndStructureText,
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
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

    if (showVideoPlayerDialog && showcaseConfig.introVideoUrl.isNotBlank()) {
        Dialog(onDismissRequest = { showVideoPlayerDialog = false }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = showcaseConfig.introVideoTitle.ifBlank { "ویدئوی معرفی BTMO" },
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(android.net.Uri.parse(showcaseConfig.introVideoUrl))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = false
                                    start()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                    OutlinedButton(
                        onClick = { showVideoPlayerDialog = false },
                        border = BorderStroke(1.dp, GoldLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("بستن پخش‌کننده", color = GoldLight)
                    }
                }
            }
        }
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
