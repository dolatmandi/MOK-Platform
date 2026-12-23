package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppStructureDefaults
import com.example.data.model.AppStructureNode
import com.example.data.model.AppStructurePayload
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

/**
 * Reusable Server-Driven UI screen that renders any dynamic SUBMENU or DYNAMIC_PAGE node
 * published from the backend without requiring a new APK release.
 * Strictly data-driven — never downloads or executes remote code.
 */
@Composable
fun DynamicStructureScreen(
    node: AppStructureNode,
    structure: AppStructurePayload,
    onBack: () -> Unit,
    onOpenChildNode: (AppStructureNode) -> Unit,
    onOpenExternalUrl: (title: String, url: String) -> Unit,
    onOpenInternalRoute: (route: String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val children = structure.childrenOf(node.id)
    val bannerUrl = node.bannerUrl.ifBlank { node.imageUrl }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg, WarmWhite)))
            .testTag("dynamic_structure_screen_${node.id}"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MokMidnight,
                border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("dynamic_structure_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = GoldLight
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GoldAccent,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppStructureDefaults.resolveIcon(node.iconKey),
                                    contentDescription = node.title,
                                    tint = LuxuryBlack,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = node.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            if (node.subtitle.isNotBlank()) {
                                MokText(
                                    text = node.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmWhite.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                    if (bannerUrl.isNotBlank() && AppStructureDefaults.isSafeUrl(bannerUrl)) {
                        AsyncImage(
                            model = bannerUrl,
                            contentDescription = node.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }

        if (node.description.isNotBlank()) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    borderStroke = BorderStroke(1.dp, GoldHairline)
                ) {
                    MokText(
                        text = node.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (children.isNotEmpty()) {
            item {
                MokText(
                    text = "زیرمجموعه‌ها (${children.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            items(children, key = { it.id }) { child ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dynamic_child_card_${child.id}"),
                    shape = RoundedCornerShape(14.dp),
                    borderStroke = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.25f)),
                    onClick = { onOpenChildNode(child) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DeepGold.copy(alpha = 0.14f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppStructureDefaults.resolveIcon(child.iconKey),
                                    contentDescription = child.title,
                                    tint = DarkBrown,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = child.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            if (child.subtitle.isNotBlank()) {
                                MokText(
                                    text = child.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "ورود به ${child.title}",
                            tint = DeepGold
                        )
                    }
                }
            }
        } else if (node.targetType.equals("EXTERNAL_URL", ignoreCase = true) && node.targetRoute.isNotBlank()) {
            item {
                LuxuryGoldButton(
                    onClick = { onOpenExternalUrl(node.title, node.targetRoute) },
                    darkStyle = true,
                    modifier = Modifier.fillMaxWidth().testTag("dynamic_open_external_url_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = GoldLight)
                    Spacer(Modifier.width(6.dp))
                    MokText("مشاهده صفحه", fontWeight = FontWeight.Normal)
                }
            }
        } else if (node.targetType.equals("INTERNAL_ROUTE", ignoreCase = true) && node.targetRoute.isNotBlank()) {
            item {
                LuxuryGoldButton(
                    onClick = { onOpenInternalRoute(node.targetRoute) },
                    darkStyle = true,
                    modifier = Modifier.fillMaxWidth().testTag("dynamic_open_internal_route_btn")
                ) {
                    MokText("ورود به بخش ${node.title}", fontWeight = FontWeight.Normal)
                }
            }
        } else if (node.description.isBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "هنوز محتوا یا زیرمجموعه‌ای برای این بخش منتشر نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item { Spacer(Modifier.height(64.dp)) }
    }
}
