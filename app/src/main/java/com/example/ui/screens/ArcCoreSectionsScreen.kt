package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.ExternalLink
import com.example.data.model.SeedData
import com.example.data.model.Workshop
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLinkActionCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldLight
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun ArcCoreSectionDetailScreen(
    sectionId: String,
    pages: List<CmsPage>,
    externalLinks: List<ExternalLink>,
    workshops: List<Workshop>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenLink: (ExternalLink) -> Unit,
    onOpenWorkshopDetail: (String) -> Unit,
    onOpenProgramsWorkshops: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenAboutBtmo: () -> Unit = {},
    onOpenTalentPlan: () -> Unit = {},
    onOpenAtlasOrBargRizan: () -> Unit = {}
) {
    val sectionMeta = SeedData.arcCoreSections.firstOrNull { it.first == sectionId }
    val title = sectionMeta?.second ?: "ARC MUSIC"
    val subtitle = sectionMeta?.third ?: ""

    val matchingPages = pages.filter {
        it.categoryId == sectionId && (it.status == "PUBLISHED" || isEditor)
    }.sortedBy { it.sortOrder }

    val matchingLinks = externalLinks.filter {
        it.categoryId == sectionId && it.active
    }

    val activeWorkshops = if (sectionId == "arc_training") {
        workshops.filter { it.active }
    } else emptyList()

    val hasBuiltInGuide = sectionId == "arc_learning" || sectionId == "arc_branding"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("arc_core_detail_$sectionId"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                BetmoAccentBadge(text = "ساختار اصلی ARC MUSIC", accentColor = ClassicalNavy)
                MokText(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.testTag("arc_core_title")
                )
                if (subtitle.isNotBlank()) {
                    MokText(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldLight
                    )
                }
            }
        }

        if (matchingPages.isEmpty() && matchingLinks.isEmpty() && activeWorkshops.isEmpty() && !hasBuiltInGuide) {
            item {
                BetmoEmptyStateCard(
                    title = title,
                    subtitle = "اطلاعات این بخش به‌زودی منتشر می‌شود.",
                    isEditor = isEditor,
                    onOpenAdmin = onOpenAdmin,
                    onContactSupport = onOpenContact,
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .testTag("arc_core_empty_state")
                )
            }
        } else {
            if (matchingPages.isEmpty() && matchingLinks.isEmpty()) {
                when (sectionId) {
                    "arc_learning" -> {
                        item {
                            BetmoLuxuryGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp)
                                    .testTag("arc_learning_guide_card"),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MokText(
                                        text = "مسیر Learning — شکوفایی، پرورش و ساخت در BTMO",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(
                                        text = "بخش Learning در ARC MUSIC مسئولیت هدایت هنرجویان و نوازندگان را در سه رکن شکوفایی، پرورش و ساخت بر عهده دارد و به‌صورت مستقیم به ساختار آموزشی BTMO و کارگاه‌های تخصصی متصل است.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    MokText(
                                        text = "• آشنایی با نظام آموزشی BTMO و سطح‌بندی مهارت\n• شرکت در کارگاه‌های عمومی و اختصاصی نوازندگی و تئوری\n• آماده‌سازی برای ورود به سراهای نوازندگان و اجرای صحنه",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DeepGold,
                                        fontWeight = FontWeight.Normal
                                    )
                                    LuxuryGoldButton(
                                        onClick = onOpenAboutBtmo,
                                        darkStyle = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("arc_core_learning_btmo_btn")
                                    ) {
                                        MokText("آشنایی با BTMO و ساختار آموزشی", fontWeight = FontWeight.Normal)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenProgramsWorkshops,
                                        border = BorderStroke(1.dp, DeepGold),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("arc_core_learning_workshops_btn")
                                    ) {
                                        MokText("مشاهده کارگاه‌های آموزشی", color = TextPrimary, fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }

                    "arc_branding" -> {
                        item {
                            BetmoLuxuryGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp)
                                    .testTag("arc_branding_guide_card"),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MokText(
                                        text = "مسیر Branding — کشف استعداد و هویت هنری MOK",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(
                                        text = "بخش Branding رکن «کشف استعداد» در ARC MUSIC است و استعدادهای برگزیده را به برنامه ارک موسیقی، اطلس هنرمندان و ویترین آثار برگ\u200Cریزان متصل می‌کند.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    MokText(
                                        text = "• ارزیابی اولیه و پذیرش در مراحل چهارگانه ارک موسیقی\n• مستندسازی آثار و پروفایل رسمی زیر چتر برند BTMO\n• معرفی چهره‌های شاخص در اطلس موسیقی و برگ\u200Cریزان",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DeepGold,
                                        fontWeight = FontWeight.Normal
                                    )
                                    LuxuryGoldButton(
                                        onClick = onOpenTalentPlan,
                                        darkStyle = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("arc_core_branding_talent_btn")
                                    ) {
                                        MokText("ورود به برنامه ارک موسیقی", fontWeight = FontWeight.Normal)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenAtlasOrBargRizan,
                                        border = BorderStroke(1.dp, DeepGold),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("arc_core_branding_atlas_btn")
                                    ) {
                                        MokText("مشاهده اطلس هنرمندان", color = TextPrimary, fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(matchingPages, key = { it.id }) { page ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(page.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        if (page.coverImage.isNotBlank()) {
                            AsyncImage(
                                model = page.coverImage,
                                contentDescription = page.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        if (page.content.isNotBlank()) {
                            MokText(page.content, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }

            items(matchingLinks, key = { it.id }) { link ->
                BetmoLinkActionCard(
                    link = link,
                    onOpenLink = onOpenLink,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            }

            if (activeWorkshops.isNotEmpty()) {
                item {
                    MokText(
                        text = "کارگاه‌های مرتبط بخش Training",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                    )
                }
                items(activeWorkshops, key = { it.id }) { ws ->
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                        shape = RoundedCornerShape(16.dp),
                        onClick = { onOpenWorkshopDetail(ws.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MokText(ws.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            MokText("مدرس: ${ws.instructor} • ${ws.displayTypeOrPriceLabel()}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                            if (ws.dateText.isNotBlank()) {
                                MokText("زمان: ${ws.dateText} ${ws.timeText}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        if (sectionId == "arc_training") {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("arc_core_training_states_pending_notice"),
                    shape = RoundedCornerShape(16.dp),
                    borderStroke = BorderStroke(1.2.dp, DeepGold.copy(alpha = 0.6f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MokText(
                            text = "وضعیت دو حالت ترکیبی رضایت / عدم رضایت در Training",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "پیاده‌سازی این بخش بدون حدس‌زدن و منوط به دریافت تعریف رسمی و جزئیات تاییدشده از مدیریت است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.85f)
                        )
                    }
                }
            }
            item {
                LuxuryGoldButton(
                    onClick = onOpenProgramsWorkshops,
                    darkStyle = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                ) {
                    MokText("مشاهده تمامی کارگاه‌ها و ثبت‌نام", fontWeight = FontWeight.Normal)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenContact,
                border = BorderStroke(1.dp, DeepGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .height(48.dp)
            ) {
                MokText("هماهنگی و پرسش درباره این بخش", color = TextPrimary, fontWeight = FontWeight.Normal)
            }
        }

        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact,
                modifier = Modifier.widthIn(max = 760.dp)
            )
            Spacer(Modifier.height(72.dp))
        }
    }
}
