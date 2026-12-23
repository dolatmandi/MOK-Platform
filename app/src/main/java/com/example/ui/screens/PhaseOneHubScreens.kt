package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.TextPrimary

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
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("paykarha_hub_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(accentColor = DeepGold) {
                BetmoAccentBadge(text = "بخش اصلی MOK", accentColor = GoldAccent)
                MokText(
                    text = "پای‌کارها",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )
                MokText(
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
                    MokText(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
            MokText(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.85f)
            )
            LuxuryGoldButton(
                onClick = onClick,
                darkStyle = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(buttonLabel, fontWeight = FontWeight.Normal)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = GoldLight)
            }
        }
    }
}
