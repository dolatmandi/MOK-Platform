package com.example.ui.components.socialspace

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.SocialSpaceAnnouncement
import com.example.data.model.SocialSpaceExclusiveItem
import com.example.data.model.SocialSpaceOverview
import com.example.data.model.SocialSpaceStaffSummary
import com.example.ui.screens.ProfileAvatarImage

@Composable
fun SocialSpaceAnnouncementsPane(
    announcements: List<SocialSpaceAnnouncement>,
    canManageAnnouncements: Boolean,
    isMutating: Boolean,
    palette: SocialSpacePalette,
    onCreateClick: () -> Unit,
    onTogglePin: (SocialSpaceAnnouncement) -> Unit,
    onDelete: (SocialSpaceAnnouncement) -> Unit,
    onOpenAttachment: (url: String, title: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_space_announcements_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canManageAnnouncements) {
            Button(
                onClick = onCreateClick,
                enabled = !isMutating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("social_space_new_announcement_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.activeBlue,
                    contentColor = palette.onActiveBlue
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                MokText("انتشار اطلاعیه جدید", fontWeight = FontWeight.Normal)
            }
        }

        if (announcements.isEmpty()) {
            SocialSpaceEmptyCard(
                icon = Icons.Default.Campaign,
                title = "هنوز اطلاعیه‌ای ثبت نشده است",
                subtitle = if (canManageAnnouncements) {
                    "از دکمه بالا برای انتشار اطلاعیه‌های رسمی و مهم این مجموعه استفاده کنید."
                } else {
                    "اطلاعیه‌های رسمی مدیران مجموعه در این بخش نمایش داده می‌شوند."
                },
                palette = palette
            )
        } else {
            announcements.forEach { ann ->
                val (badgeBg, badgeFg) = roleBadgeColors(ann.authorRole, palette)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardBackground,
                    border = BorderStroke(
                        width = if (ann.isPinned) 1.5.dp else 1.dp,
                        color = if (ann.isPinned) palette.activeBlue.copy(alpha = 0.65f) else palette.cardBorder
                    ),
                    shadowElevation = if (ann.isPinned) 2.dp else 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                if (ann.authorAvatarUrl.isNotBlank()) {
                                    ProfileAvatarImage(
                                        avatarUrl = ann.authorAvatarUrl,
                                        modifier = Modifier.fillMaxSize(),
                                        applyDefaultTag = false
                                    )
                                } else {
                                    Icon(Icons.Default.Campaign, contentDescription = null, tint = badgeFg, modifier = Modifier.size(19.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MokText(
                                        text = ann.authorName.ifBlank { "مدیریت مجموعه" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ann.authorRoleLabelFa.isNotBlank()) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                                            MokText(
                                                text = ann.authorRoleLabelFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = badgeFg,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                val ts = formatShortTimestampFa(ann.createdAtEpochMs, ann.createdAt)
                                if (ts.isNotBlank()) {
                                    MokText(
                                        text = ts,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            if (ann.isPinned) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.activeBlueContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.PushPin, contentDescription = "سنجاق‌شده", tint = palette.activeBlue, modifier = Modifier.size(13.dp))
                                        MokText("سنجاق‌شده", style = MaterialTheme.typography.labelSmall, color = palette.activeBlue, fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                        }

                        MokText(
                            text = ann.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = ann.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )

                        if (ann.attachmentUrl.isNotBlank()) {
                            val isImage = ann.attachmentMime.startsWith("image/", true) ||
                                Regex("\\.(png|jpe?g|webp|gif)(\\?|#|$)", RegexOption.IGNORE_CASE).containsMatchIn(ann.attachmentUrl)
                            if (isImage) {
                                AsyncImage(
                                    model = ann.attachmentUrl,
                                    contentDescription = ann.attachmentName.ifBlank { ann.title },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenAttachment(ann.attachmentUrl, ann.title) }
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.subtleSurface,
                                    border = BorderStroke(1.dp, palette.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { onOpenAttachment(ann.attachmentUrl, ann.attachmentName.ifBlank { ann.title }) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.AttachFile, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(18.dp))
                                        MokText(
                                            text = ann.attachmentName.ifBlank { "مشاهده فایل پیوست" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.activeBlue,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        if (canManageAnnouncements) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { onTogglePin(ann) },
                                    enabled = !isMutating
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = if (ann.isPinned) "برداشتن سنجاق" else "سنجاق کردن اطلاعیه",
                                        tint = if (ann.isPinned) palette.activeBlue else palette.textMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(ann) },
                                    enabled = !isMutating
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "حذف اطلاعیه",
                                        tint = palette.danger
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

@Composable
fun SocialSpaceExclusivePane(
    items: List<SocialSpaceExclusiveItem>,
    lockedCount: Int,
    canManageContent: Boolean,
    isMutating: Boolean,
    palette: SocialSpacePalette,
    onCreateClick: () -> Unit,
    onDelete: (SocialSpaceExclusiveItem) -> Unit,
    onOpenUrl: (url: String, title: String) -> Unit,
    onJoinPromptClick: () -> Unit,
    extraExclusiveContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_space_exclusive_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (extraExclusiveContent != null) {
            extraExclusiveContent()
        }

        if (canManageContent) {
            Button(
                onClick = onCreateClick,
                enabled = !isMutating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("social_space_new_exclusive_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.activeBlue,
                    contentColor = palette.onActiveBlue
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                MokText("افزودن محتوای اختصاصی", fontWeight = FontWeight.Normal)
            }
        }

        if (lockedCount > 0) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.activeBlueContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, palette.activeBlue.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJoinPromptClick() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            text = "${formatPersianNumber(lockedCount)} محتوای ویژه اعضا",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "برای دسترسی به منابع و محتوای اختصاصی، عضو این مجموعه شوید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        if (items.isEmpty() && extraExclusiveContent == null && lockedCount == 0) {
            SocialSpaceEmptyCard(
                icon = Icons.Default.WorkspacePremium,
                title = "محتوای اختصاصی ثبت نشده است",
                subtitle = "جزوه‌ها، یادداشت‌ها، منابع آموزشی و فایل‌های ویژه اعضای مجموعه در این بخش قرار می‌گیرند.",
                palette = palette
            )
        } else {
            items.forEach { item ->
                val typeLabel = when (item.contentType.uppercase()) {
                    "ARTICLE" -> "مقاله"
                    "IMAGE" -> "تصویر"
                    "VIDEO" -> "ویدئو"
                    "AUDIO" -> "صوت"
                    "DOCUMENT" -> "سند"
                    else -> "مطلب"
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardBackground,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = palette.activeBlueContainer) {
                                MokText(
                                    text = typeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.activeBlue,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (item.membersOnly) {
                                Surface(shape = RoundedCornerShape(8.dp), color = palette.subtleSurface) {
                                    MokText(
                                        text = "ویژه اعضا",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            if (canManageContent) {
                                IconButton(
                                    onClick = { onDelete(item) },
                                    enabled = !isMutating
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف محتوا", tint = palette.danger)
                                }
                            }
                        }
                        MokText(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        if (item.body.isNotBlank()) {
                            MokText(
                                text = item.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        if (item.mediaUrl.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.subtleSurface,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onOpenUrl(item.mediaUrl, item.fileName.ifBlank { item.title }) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(18.dp))
                                    MokText(
                                        text = item.fileName.ifBlank { "مشاهده منبع پیوست" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.activeBlue,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
fun SocialSpaceAboutPane(
    overview: SocialSpaceOverview,
    palette: SocialSpacePalette,
    onStaffClick: (SocialSpaceStaffSummary) -> Unit,
    extraAboutContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_space_about_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (overview.description.isNotBlank() || overview.aboutExtra.isNotBlank() || overview.activitiesSummary.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.cardBackground,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(20.dp))
                        MokText("درباره ${overview.name}", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Normal)
                    }
                    if (overview.description.isNotBlank()) {
                        MokText(overview.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    if (overview.activitiesSummary.isNotBlank()) {
                        MokText(
                            text = "فعالیت‌ها و برنامه‌ها",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(overview.activitiesSummary, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    if (overview.aboutExtra.isNotBlank()) {
                        MokText(overview.aboutExtra, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                }
            }
        }

        val showCapacity = !overview.sectionType.equals("CLUB", ignoreCase = true) && overview.capacityCount > 0
        if (overview.address.isNotBlank() || showCapacity) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.cardBackground,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (overview.address.isNotBlank()) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(19.dp))
                            MokText(overview.address, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }
                    if (showCapacity) {
                        MokText(
                            text = "ظرفیت مجموعه: ${formatPersianNumber(overview.capacityCount)} نفر",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        if (overview.rulesText.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.cardBackground,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Gavel, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(19.dp))
                        MokText("قوانین و ضوابط مجموعه", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Normal)
                    }
                    MokText(overview.rulesText, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }
        }

        if (extraAboutContent != null) {
            extraAboutContent()
        }
    }
}

@Composable
fun SocialSpaceEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    palette: SocialSpacePalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.cardBackground,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(palette.activeBlueContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(26.dp))
            }
            MokText(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Normal)
            MokText(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        }
    }
}
