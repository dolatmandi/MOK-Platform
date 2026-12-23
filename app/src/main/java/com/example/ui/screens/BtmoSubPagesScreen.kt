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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.ExternalLink
import com.example.data.model.SeedData
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLinkActionCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldLight
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun BtmoSubPageDetailScreen(
    subPageKey: String,
    pages: List<CmsPage>,
    externalLinks: List<ExternalLink>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenLink: (ExternalLink) -> Unit,
    onOpenAngelsCenter: () -> Unit,
    onOpenPerformances: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenContact: () -> Unit
) {
    val subPageMeta = SeedData.btmoWorldSubPages.firstOrNull { it.first == subPageKey }
    val title = subPageMeta?.second ?: "بخش اختصاصی MOK"
    val subtitle = subPageMeta?.third ?: ""

    val matchingPages = pages.filter {
        it.categoryId == subPageKey && (it.status == "PUBLISHED" || isEditor)
    }.sortedBy { it.sortOrder }

    val matchingLinks = externalLinks.filter {
        it.categoryId == subPageKey && it.active
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("btmo_subpage_detail_$subPageKey"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = DeepGold,
                backgroundImageRes = R.drawable.img_btmo_corridor
            ) {
                BetmoAccentBadge(text = "زیرمجموعه دنیای MOK", accentColor = DeepGold)
                MokText(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.testTag("btmo_subpage_title")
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

        if (matchingPages.isEmpty() && matchingLinks.isEmpty()) {
            item {
                BetmoEmptyStateCard(
                    title = title,
                    subtitle = "اطلاعات این بخش به‌زودی منتشر می‌شود.",
                    isEditor = isEditor,
                    onOpenAdmin = onOpenAdmin,
                    onContactSupport = onOpenContact,
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .testTag("btmo_subpage_empty_state")
                )
            }
        } else {
            items(matchingPages, key = { it.id }) { page ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MokText(
                            text = page.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        if (page.coverImage.isNotBlank()) {
                            AsyncImage(
                                model = page.coverImage,
                                contentDescription = page.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        if (page.content.isNotBlank()) {
                            MokText(
                                text = page.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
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
        }

        when (subPageKey) {
            "btmo_angels" -> item {
                LuxuryGoldButton(
                    onClick = onOpenAngelsCenter,
                    darkStyle = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("subpage_open_angels_center_btn")
                ) {
                    Icon(Icons.Default.Hub, contentDescription = null, tint = GoldLight)
                    Spacer(Modifier.height(0.dp))
                    MokText("  ورود به مرکز مهارت‌آموزی انجلز", fontWeight = FontWeight.Normal)
                }
            }
            "btmo_halls" -> item {
                OutlinedButton(
                    onClick = onOpenPerformances,
                    border = BorderStroke(1.2.dp, DeepGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .height(48.dp)
                ) {
                    MokText("مشاهده فهرست تالارها و مکان‌های اجرا", color = TextPrimary, fontWeight = FontWeight.Normal)
                }
            }
            "btmo_class_format", "btmo_hybrid_education" -> item {
                OutlinedButton(
                    onClick = onOpenPrograms,
                    border = BorderStroke(1.2.dp, DeepGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .height(48.dp)
                ) {
                    MokText("مشاهده برنامه‌ها و کارگاه‌های فعال", color = TextPrimary, fontWeight = FontWeight.Normal)
                }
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
