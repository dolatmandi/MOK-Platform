package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactSettings
import com.example.data.model.SocialLinkItem
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.UrlUtils

@Composable
fun ContactUsScreen(
    contactSettings: ContactSettings,
    socialLinks: List<SocialLinkItem> = emptyList(),
    defaultUserName: String,
    onSubmitContactMessage: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit
) {
    val context = LocalContext.current
    var name by remember(defaultUserName) { mutableStateOf(defaultUserName) }
    var phone by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val activeSocialLinks = socialLinks.filter { it.active && UrlUtils.isSafeWebUrl(it.url) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("contact_us_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_btmo_lobby
            ) {
                BetmoAccentBadge(text = "همراهی و پاسخگویی مستقیم", accentColor = StageBurgundy)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LuxuryBlack,
                        border = BorderStroke(1.2.dp, GoldAccent)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mok_logo),
                            contentDescription = "MOK",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(54.dp)
                        )
                    }
                    Column {
                        MokText(
                            text = contactSettings.academyName,
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "ارتباط با پشتیبانی و هماهنگی تشکل‌های موسیقی کرمانشاه",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite.copy(alpha = 0.9f)
                        )
                    }
                }
                MokText(
                    text = contactSettings.aboutText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.94f)
                )
            }
        }

        item {
            StaggeredLuxuryReveal(index = 0) {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MokText(
                            text = "راهنمای پشتیبانی و پاسخگویی",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = contactSettings.supportText.ifBlank { stringResource(R.string.btmo_default_support_text) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = DeepGold)
                            MokText(
                                text = if (contactSettings.teacherName.isNotBlank()) {
                                    "مسئول هماهنگی و پشتیبانی: ${contactSettings.teacherName}"
                                } else {
                                    "واحد پشتیبانی و هماهنگی MOK"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }

                        if (contactSettings.workingHours.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, tint = DeepGold)
                                MokText("ساعات پاسخگویی: ${contactSettings.workingHours}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }

                        if (contactSettings.address.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = DeepGold)
                                MokText("نشانی: ${contactSettings.address}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }

                        LuxuryGoldButton(
                            onClick = { UrlUtils.dialPhone(context, contactSettings.primaryPhone) },
                            darkStyle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_direct_call_button")
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = LuxuryBlack)
                            Spacer(Modifier.width(8.dp))
                            MokText("تماس مستقیم: ", color = TextPrimary, fontWeight = FontWeight.Normal)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                MokText(contactSettings.primaryPhone, color = TextPrimary, fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }

        // Dynamic "ما را دنبال کنید" section driven strictly by Admin-managed socialLinks
        item {
            StaggeredLuxuryReveal(index = 1) {
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f))
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = DeepGold)
                            MokText("ما را دنبال کنید", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        }
                        if (activeSocialLinks.isEmpty()) {
                            MokText(
                                text = "لینک‌های رسمی شبکه‌های اجتماعی پس از ثبت توسط مدیریت MOK در این بخش نمایش داده می‌شوند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.testTag("follow_us_empty_notice")
                            )
                        } else {
                            activeSocialLinks.forEach { item ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { UrlUtils.openExternalBrowser(context, item.url) }
                                        .testTag("social_link_${item.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = CreamBg,
                                    border = BorderStroke(1.dp, GoldHairline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            MokText(item.platform, style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Normal)
                                            MokText(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                        }
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = item.title, tint = DeepGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            MusicalRhythmDivider(accentColor = DeepGold)
            StaggeredLuxuryReveal(index = 2) {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MokText("فرم ارسال پیام و پشتیبانی", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText(
                            text = "پیام شما در پایگاه داده مرکزی ثبت می‌شود و در پنل مدیریت مجموعه قابل پیگیری است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; errorText = null },
                            label = { MokText("نام و نام خانوادگی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; errorText = null },
                            label = { MokText("شماره تماس") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_phone_input")
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it; errorText = null },
                            label = { MokText("متن پیام") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_message_input")
                        )
                        if (errorText != null) {
                            MokText(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        LuxuryGoldButton(
                            onClick = {
                                when {
                                    name.trim().isEmpty() -> errorText = "لطفاً نام خود را وارد کنید."
                                    phone.trim().length < 3 -> errorText = "شماره تماس معتبر وارد کنید."
                                    message.trim().isEmpty() -> errorText = "متن پیام را بنویسید."
                                    else -> {
                                        onSubmitContactMessage(name, phone, "CONTACT", "ارتباط با ما", message)
                                        message = ""
                                    }
                                }
                            },
                            darkStyle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_submit_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = GoldLight)
                            Spacer(Modifier.width(8.dp))
                            MokText("ارسال پیام", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
