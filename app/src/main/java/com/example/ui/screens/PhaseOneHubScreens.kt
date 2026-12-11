package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactSettings
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.WarmWhite

/**
 * مرکز تجمیع «پای‌کارها» — شامل سه بخش کاملاً مستقل:
 * ۱. پورتال سفیران MOK
 * ۲. پورتال Colorful Angels
 * ۳. بخش مستقل اطلس‌ها (بدون ادغام با سایر بخش‌ها تا تصمیم نهایی مدیریت)
 */
@Composable
fun PaykarhaHubScreen(
    contactSettings: ContactSettings,
    onOpenAmbassadorPortal: () -> Unit,
    onOpenColorfulAngels: () -> Unit,
    onOpenAtlasPortal: () -> Unit,
    onOpenContact: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("paykarha_hub_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(accentColor = DeepGold) {
                BetmoAccentBadge(text = "بخش اصلی MOK", accentColor = GoldAccent)
                Text(
                    text = "پای‌کارها",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "دسترسی یکپارچه به شاخه‌های مستقل همکاری و مشارکت در جامعه موسیقی کرمانشاه",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }
        }

        item {
            PaykarhaPathCard(
                title = "۱. پورتال سفیران MOK",
                subtitle = "مسیر مستقل درخواست دوحالته (سفیر / رابط) با ثبت شهر و سابقه فعالیت و معرفی هنرمندان و مدارس/دانشگاه‌ها",
                badge = "مسیر مستقل",
                accentColor = ClassicalNavy,
                icon = Icons.Default.VerifiedUser,
                buttonLabel = "ورود به پورتال سفیران",
                tag = "paykarha_ambassador_card",
                onClick = onOpenAmbassadorPortal
            )
        }

        item {
            PaykarhaPathCard(
                title = "۲. Golden Angels",
                subtitle = "این شاخه ویژه افرادی است که به‌صورت حرفه‌ای در حوزه موسیقی فعالیت ندارند، اما می‌توانند در تیم موک و جامعه موسیقی کرمانشاه نقش مؤثری داشته باشند و از طریق توانمندی‌ها، تخصص‌ها و فعالیت‌های خود در پیشبرد اهداف موک مشارکت کنند.",
                badge = "مسیر مستقل",
                accentColor = StageBurgundy,
                icon = Icons.Default.Palette,
                buttonLabel = "ورود به Golden Angels",
                tag = "paykarha_colorful_card",
                onClick = onOpenColorfulAngels
            )
        }

        item {
            PaykarhaPathCard(
                title = "۳. اطلس‌ها (بخش مستقل)",
                subtitle = "اطلس‌ها بستری برای معرفی و مشارکت خوانندگان، موزیسین‌ها و هنرمندانی هستند که خارج از مجموعه موک آموزش دیده‌اند و می‌توانند با تکیه بر مهارت‌ها و تجربیات هنری خود، در فعالیت‌ها و برنامه‌های موسیقی موک حضور داشته باشند.",
                badge = "مستقل",
                accentColor = ContemporaryTeal,
                icon = Icons.Default.Explore,
                buttonLabel = "ورود به بخش اطلس‌ها",
                tag = "paykarha_atlas_card",
                onClick = onOpenAtlasPortal
            )
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}

@Composable
private fun PaykarhaPathCard(
    title: String,
    subtitle: String,
    badge: String,
    accentColor: Color,
    icon: ImageVector,
    buttonLabel: String,
    tag: String,
    onClick: () -> Unit
) {
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(20.dp),
        borderStroke = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.35f)),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.padding(10.dp).size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    BetmoAccentBadge(text = badge, accentColor = accentColor)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.85f)
            )
            LuxuryGoldButton(
                onClick = onClick,
                darkStyle = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(buttonLabel, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = GoldLight)
            }
        }
    }
}

/**
 * درگاه «آموزش موسیقی» متصل به صفحه خانه.
 * توجه: پیوند با پلتفرم BETMO بدون ساخت اتصال جعلی و منوط به دریافت مشخصات فنی از مدیریت نگهداری می‌شود.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicEducationGatewayScreen(
    contactSettings: ContactSettings,
    onOpenArcMusic: () -> Unit,
    onOpenWorkshops: () -> Unit,
    onOpenContact: () -> Unit
) {
    val languageOptions = remember {
        listOf(
            "fa" to ("فارسی" to "درگاه جامع آموزش موسیقی — یادگیری، ارزیابی و کارگاه‌های تخصصی"),
            "ku" to ("کُردی" to "دەرگای فێرکاری مۆسیقا — فێربوون، هەڵسەنگاندن و وۆرکشۆپە تایبەتەکان"),
            "en" to ("English" to "Music Education Gateway — Unified learning, assessment, and workshops"),
            "ar" to ("العربية" to "بوابة تعليم الموسيقى — التعلم والتقييم وورش العمل المتخصصة"),
            "fr" to ("Français" to "Portail d'éducation musicale — Apprentissage, évaluation et ateliers"),
            "de" to ("Deutsch" to "Musikbildungsportal — Lernen, Bewertung und Fachworkshops")
        )
    }
    var selectedLangKey by remember { mutableStateOf("fa") }
    val selectedLangLabelAndDesc = remember(selectedLangKey, languageOptions) {
        languageOptions.firstOrNull { it.first == selectedLangKey }?.second ?: languageOptions.first().second
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("music_education_gateway_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("education_language_selector"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Translate, contentDescription = "انتخاب زبان آموزش", tint = ClassicalNavy)
                        Text(
                            text = "انتخاب زبان آموزش (۶ زبان)",
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        languageOptions.forEach { (code, pair) ->
                            val (langTitle, _) = pair
                            FilterChip(
                                selected = selectedLangKey == code,
                                onClick = { selectedLangKey = code },
                                label = { Text(langTitle, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ClassicalNavy,
                                    selectedLabelColor = GoldLight
                                ),
                                modifier = Modifier.testTag("education_lang_chip_$code")
                            )
                        }
                    }
                    Text(
                        text = selectedLangLabelAndDesc.second,
                        style = MaterialTheme.typography.bodySmall,
                        color = ClassicalNavy,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("education_lang_preview")
                    )
                }
            }
        }

        item {
            BetmoSectionHeroCard(accentColor = ClassicalNavy) {
                BetmoAccentBadge(text = "آموزش یکپارچه", accentColor = GoldAccent)
                Text(
                    text = "آموزش موسیقی BTMO",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "بخش آموزش موسیقی BTMO در MOK به‌صورت هم‌افزا با مسیر یادگیری ART MUSIC و کارگاه‌های تخصصی عمل می‌کند و به عنوان یک سامانه آموزشی موازی جداگانه طراحی نمی‌شود.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("betmo_integration_status_card"),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, tint = ClassicalNavy)
                        Text(
                            text = "اتصال به سامانه آموزش BTMO",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "درگاه اتصال این بخش به پلتفرم آموزش موسیقی BTMO آماده است. نشانی رسمی، سازوکار انتقال حساب و نحوه بازگشت خودکار به MOK پس از تأیید نهایی مشخصات فنی توسط مدیریت متصل خواهد شد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                    LuxuryGoldButton(
                        onClick = onOpenArcMusic,
                        darkStyle = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("education_open_arc_music_btn")
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = GoldLight)
                        Spacer(Modifier.width(8.dp))
                        Text("مسیر یادگیری و ارزیابی در ARC MUSIC", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenWorkshops,
                        border = BorderStroke(1.2.dp, DeepGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("education_open_workshops_btn")
                    ) {
                        Text("مشاهده کارگاه‌های آموزشی در بخش برنامه‌ها", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("flute_sheet_pending_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "وضعیت فایل نت فلوت و دکمه «انجام دادم»",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "فایل اصلی نت فلوت هنوز در مخزن پروژه بارگذاری نشده است؛ اصلاح میزان ۷ صفحه اول و جانمایی دقیق دکمه «انجام دادم» بدون حدس‌زدن و منحصراً پس از دریافت فایل اصلی و تأیید مدیریت اعمال خواهد شد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}
