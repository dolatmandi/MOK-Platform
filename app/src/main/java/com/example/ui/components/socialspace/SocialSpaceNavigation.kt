package com.example.ui.components.socialspace

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SocialSpaceTab

fun iconForSocialSpaceTab(tab: SocialSpaceTab): ImageVector {
    return when (tab) {
        SocialSpaceTab.PUBLIC_CHAT -> Icons.Default.Forum
        SocialSpaceTab.MANAGER_CHAT -> Icons.Default.AdminPanelSettings
        SocialSpaceTab.ANNOUNCEMENTS -> Icons.Default.Campaign
        SocialSpaceTab.MEMBERS -> Icons.Default.Group
        SocialSpaceTab.MEDIA -> Icons.Default.PermMedia
        SocialSpaceTab.FILES -> Icons.Default.Description
        SocialSpaceTab.EVENTS -> Icons.Default.Event
        SocialSpaceTab.ABOUT -> Icons.Default.Info
        SocialSpaceTab.EXCLUSIVE -> Icons.Default.WorkspacePremium
    }
}

@Composable
fun SocialSpaceTabStrip(
    selectedTab: SocialSpaceTab,
    onSelectTab: (SocialSpaceTab) -> Unit,
    canAccessManagerChat: Boolean,
    badgeCounts: Map<SocialSpaceTab, Int>,
    palette: SocialSpacePalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.cardBackground,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(SocialSpaceTab.entries, key = { it.name }) { tab ->
                val selected = tab == selectedTab
                val locked = tab == SocialSpaceTab.MANAGER_CHAT && !canAccessManagerChat
                val count = badgeCounts[tab] ?: 0
                val shape = RoundedCornerShape(13.dp)
                Surface(
                    shape = shape,
                    color = if (selected) palette.activeBlue else Color.Transparent,
                    border = if (selected) null else BorderStroke(0.8.dp, palette.cardBorder.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .clickable { onSelectTab(tab) }
                        .testTag("social_space_tab_${tab.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (locked) Icons.Default.Lock else iconForSocialSpaceTab(tab),
                            contentDescription = null,
                            tint = when {
                                selected -> palette.onActiveBlue
                                locked -> palette.textMuted
                                else -> palette.textSecondary
                            },
                            modifier = Modifier.size(17.dp)
                        )
                        MokText(
                            text = tab.labelFa,
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                selected -> palette.onActiveBlue
                                locked -> palette.textMuted
                                else -> palette.textPrimary
                            },
                            fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal,
                            maxLines = 1
                        )
                        if (count > 0 && !locked) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) palette.onActiveBlue.copy(alpha = 0.22f) else palette.activeBlueContainer
                            ) {
                                MokText(
                                    text = formatPersianNumber(count),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.onActiveBlue else palette.activeBlue,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SocialSpaceSideNavRail(
    selectedTab: SocialSpaceTab,
    onSelectTab: (SocialSpaceTab) -> Unit,
    canAccessManagerChat: Boolean,
    badgeCounts: Map<SocialSpaceTab, Int>,
    palette: SocialSpacePalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(236.dp),
        shape = RoundedCornerShape(20.dp),
        color = palette.cardBackground,
        border = BorderStroke(1.dp, palette.cardBorder),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MokText(
                text = "بخش‌های مجموعه",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textMuted,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
            SocialSpaceTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val locked = tab == SocialSpaceTab.MANAGER_CHAT && !canAccessManagerChat
                val count = badgeCounts[tab] ?: 0
                val shape = RoundedCornerShape(13.dp)
                Surface(
                    shape = shape,
                    color = if (selected) palette.activeBlueContainer else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .clickable { onSelectTab(tab) }
                        .testTag("social_space_tab_${tab.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (locked) Icons.Default.Lock else iconForSocialSpaceTab(tab),
                            contentDescription = null,
                            tint = when {
                                selected -> palette.activeBlue
                                locked -> palette.textMuted
                                else -> palette.textSecondary
                            },
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        MokText(
                            text = tab.labelFa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                selected -> palette.activeBlue
                                locked -> palette.textMuted
                                else -> palette.textPrimary
                            },
                            fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (count > 0 && !locked) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) palette.activeBlue else palette.subtleSurface
                            ) {
                                MokText(
                                    text = formatPersianNumber(count),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.onActiveBlue else palette.textSecondary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
