package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManVideoItem
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.InlineNativeVideoPlayer
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils

@Composable
fun OunBaManStatusBadge(status: OunBaManCampaignStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        OunBaManCampaignStatus.ACTIVE -> TraditionalJade.copy(alpha = 0.14f) to TraditionalJade
        OunBaManCampaignStatus.FULL -> ErrorRed.copy(alpha = 0.14f) to ErrorRed
        OunBaManCampaignStatus.PAUSED -> FestivalAmber.copy(alpha = 0.20f) to DeepGold
        OunBaManCampaignStatus.HIDDEN -> Color.Gray.copy(alpha = 0.18f) to TextSecondary
        OunBaManCampaignStatus.CLOSED -> MokDeepNavy.copy(alpha = 0.14f) to MokDeepNavy
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = status.labelFa,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OunBaManCapacityBar(
    totalCapacity: Int,
    registeredCount: Int,
    status: OunBaManCampaignStatus,
    modifier: Modifier = Modifier
) {
    val isFull = status == OunBaManCampaignStatus.FULL || (totalCapacity > 0 && registeredCount >= totalCapacity)
    val remaining = if (totalCapacity > 0) (totalCapacity - registeredCount).coerceAtLeast(0) else -1
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (totalCapacity > 0) {
                    JalaliCalendar.toPersianDigits("ظرفیت کل: $totalCapacity • ثبت‌نام‌شده: $registeredCount")
                } else {
                    JalaliCalendar.toPersianDigits("ثبت‌نام‌شده: $registeredCount • بدون محدودیت ظرفیت")
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            if (isFull) {
                Text(
                    text = "ظرفیت تکمیل است",
                    style = MaterialTheme.typography.labelSmall,
                    color = ErrorRed
                )
            } else if (remaining >= 0) {
                Text(
                    text = JalaliCalendar.toPersianDigits("باقیمانده: $remaining"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TraditionalJade
                )
            }
        }
        if (totalCapacity > 0) {
            val progress = (registeredCount.toFloat() / totalCapacity.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                color = if (isFull) ErrorRed else TraditionalJade,
                trackColor = GoldHairline.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OunBaManCommentCard(
    comment: OunBaManViewpoint,
    isAdmin: Boolean,
    onToggleVisibility: () -> Unit = {},
    onReply: () -> Unit = {},
    onDeleteReply: () -> Unit = {},
    onDeletePermanent: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isHidden = comment.isHidden
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isHidden) ParchmentCream.copy(alpha = 0.7f) else CreamBg,
        border = BorderStroke(1.dp, if (isHidden) ErrorRed.copy(alpha = 0.45f) else GoldHairline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("obm_comment_card_${comment.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Author's full name prominently at the top
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = TraditionalJade.copy(alpha = 0.14f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = TraditionalJade,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                    Text(
                        text = comment.authorName.ifBlank { "مشارکت‌کننده" },
                        style = MaterialTheme.typography.titleSmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("obm_comment_author_${comment.id}")
                    )
                }
                if (isHidden && isAdmin) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ErrorRed.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "مخفی",
                            style = MaterialTheme.typography.labelSmall,
                            color = ErrorRed,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // 2. Comment title
            Text(
                text = comment.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.testTag("obm_comment_title_${comment.id}")
            )

            // 3. Comment body
            Text(
                text = comment.statement,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            // 4. Date / timestamp
            if (comment.createdAtText.isNotBlank()) {
                Text(
                    text = JalaliCalendar.toPersianDigits(comment.createdAtText),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Administrator reply beneath the original comment
            comment.adminReply?.let { reply ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokDeepNavy.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("obm_comment_reply_${comment.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "پاسخ مدیریت • ${reply.adminName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MokDeepNavy,
                                fontWeight = FontWeight.Normal
                            )
                            if (isAdmin) {
                                Row {
                                    IconButton(onClick = onReply) {
                                        Icon(Icons.Default.Edit, contentDescription = "ویرایش پاسخ", tint = MokDeepNavy, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = onDeleteReply) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف پاسخ", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        Text(
                            text = reply.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Inline admin moderation controls
            if (isAdmin) {
                HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = onReply,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Reply, null, modifier = Modifier.size(16.dp), tint = MokDeepNavy)
                        Spacer(Modifier.width(4.dp))
                        Text(if (comment.adminReply == null) "پاسخ مدیر" else "ویرایش پاسخ", style = MaterialTheme.typography.labelSmall, color = MokDeepNavy)
                    }
                    TextButton(
                        onClick = onToggleVisibility,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isHidden) TraditionalJade else DeepGold
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (isHidden) "نمایش مجدد" else "مخفی‌سازی",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isHidden) TraditionalJade else DeepGold
                        )
                    }
                    TextButton(
                        onClick = onDeletePermanent,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(16.dp), tint = ErrorRed)
                        Spacer(Modifier.width(4.dp))
                        Text("حذف دائم", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OunBaManNeedCard(
    need: OunBaManNeedItem,
    authToken: String = "",
    onParticipate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val status = need.parsedCampaignStatus
    val canJoin = need.isParticipationOpen

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = WarmWhite,
        border = BorderStroke(
            1.2.dp,
            if (need.isBandRequirement) GoldAccent else TraditionalJade.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("oun_ba_man_need_card_${need.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OunBaManStatusBadge(status = if (need.isFull) OunBaManCampaignStatus.FULL else status)
                if (need.category.isNotBlank()) {
                    BetmoAccentBadge(text = need.category, accentColor = MokRoyalNavy, lightText = false)
                }
                if (need.isBandRequirement) {
                    BetmoAccentBadge(text = "نیازمندی گروه‌نوازی", accentColor = FestivalAmber, lightText = false)
                }
            }

            Text(
                text = need.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )

            if (need.city.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.LocationOn, null, tint = DeepGold, modifier = Modifier.size(16.dp))
                    Text(need.city, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
            }

            if (need.description.isNotBlank()) {
                Text(need.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }

            // Optional supporting image
            need.imageUrls.firstOrNull { UrlUtils.isSafeWebUrl(it) }?.let { imgUrl ->
                AsyncImage(
                    model = imgUrl,
                    contentDescription = need.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            // Optional supporting video
            if (need.videoUrl.isNotBlank() && UrlUtils.isSafeWebUrl(need.videoUrl)) {
                InlineNativeVideoPlayer(
                    videoUrl = need.videoUrl,
                    authToken = authToken,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            if (need.requiredSkills.isNotBlank()) {
                Text(
                    text = "مهارت‌ها و توانمندی‌های مورد نیاز: ${need.requiredSkills}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MokRoyalNavy
                )
            }
            if (need.requiredEquipment.isNotBlank()) {
                Text(
                    text = "تجهیزات و امکانات مورد نیاز: ${need.requiredEquipment}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (need.opportunities.isNotBlank()) {
                Text(
                    text = "فرصت‌ها و مزایای مشارکت: ${need.opportunities}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraditionalJade
                )
            }
            if (need.participationRequirements.isNotBlank()) {
                Text(
                    text = "شرایط مشارکت: ${need.participationRequirements}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (need.additionalInfo.isNotBlank()) {
                Text(
                    text = need.additionalInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (need.contactPhone.isNotBlank() || (need.externalLink.isNotBlank() && UrlUtils.isSafeWebUrl(need.externalLink))) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (need.contactPhone.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, GoldHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Phone, null, tint = DeepGold, modifier = Modifier.size(14.dp))
                                Text(JalaliCalendar.toPersianDigits(need.contactPhone), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                    if (need.externalLink.isNotBlank() && UrlUtils.isSafeWebUrl(need.externalLink)) {
                        OutlinedButton(
                            onClick = { runCatching { uriHandler.openUri(need.externalLink) } },
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp), tint = DeepGold)
                            Spacer(Modifier.width(4.dp))
                            Text("مشاهده لینک مرتبط", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }
                }
            }

            OunBaManCapacityBar(
                totalCapacity = need.totalCapacity,
                registeredCount = need.registeredCount,
                status = if (need.isFull) OunBaManCampaignStatus.FULL else status
            )

            Button(
                onClick = onParticipate,
                enabled = canJoin,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TraditionalJade,
                    contentColor = WarmWhite,
                    disabledContainerColor = Color.Gray.copy(alpha = 0.25f),
                    disabledContentColor = TextSecondary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("oun_ba_man_accept_btn_${need.id}")
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        need.isFull -> "ظرفیت تکمیل است"
                        status == OunBaManCampaignStatus.PAUSED -> "پذیرش موقتاً متوقف است"
                        status == OunBaManCampaignStatus.CLOSED -> "مشارکت بسته شده است"
                        else -> "من در این نیازمندی شرکت می‌کنم"
                    },
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OunBaManVideoCard(
    video: OunBaManVideoItem,
    authToken: String = "",
    onParticipate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val effectiveStatus = if (video.isFull) OunBaManCampaignStatus.FULL else video.parsedEffectiveStatus
    val canParticipate = video.isParticipationOpen

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WarmWhite,
        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("obm_video_card_${video.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (video.videoUrl.isNotBlank() && UrlUtils.isSafeWebUrl(video.videoUrl)) {
                InlineNativeVideoPlayer(
                    videoUrl = video.videoUrl,
                    authToken = authToken,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OunBaManStatusBadge(status = effectiveStatus)
                if (video.linkedNeedTitle.isNotBlank()) {
                    BetmoAccentBadge(text = "مرتبط با: ${video.linkedNeedTitle}", accentColor = MokRoyalNavy, lightText = false)
                }
            }

            Text(
                text = video.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )

            if (video.description.isNotBlank()) {
                Text(
                    text = video.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }

            if (video.explanatoryText.isNotBlank()) {
                Text(
                    text = video.explanatoryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (video.promoText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldLight.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = video.promoText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (video.contactPhone.isNotBlank() || (video.externalLink.isNotBlank() && UrlUtils.isSafeWebUrl(video.externalLink))) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (video.contactPhone.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, GoldHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Phone, null, tint = DeepGold, modifier = Modifier.size(14.dp))
                                Text(JalaliCalendar.toPersianDigits(video.contactPhone), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                    if (video.externalLink.isNotBlank() && UrlUtils.isSafeWebUrl(video.externalLink)) {
                        OutlinedButton(
                            onClick = { runCatching { uriHandler.openUri(video.externalLink) } },
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp), tint = DeepGold)
                            Spacer(Modifier.width(4.dp))
                            Text("اطلاعات و لینک بیشتر", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }
                }
            }

            OunBaManCapacityBar(
                totalCapacity = video.resolvedCapacity,
                registeredCount = video.resolvedRegistered,
                status = effectiveStatus
            )

            Button(
                onClick = onParticipate,
                enabled = canParticipate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MokDeepNavy,
                    contentColor = GoldLight,
                    disabledContainerColor = Color.Gray.copy(alpha = 0.25f),
                    disabledContentColor = TextSecondary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("obm_video_participate_btn_${video.id}")
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        video.isFull -> "ظرفیت تکمیل است"
                        effectiveStatus == OunBaManCampaignStatus.PAUSED -> "پذیرش موقتاً متوقف است"
                        effectiveStatus == OunBaManCampaignStatus.CLOSED -> "مشارکت بسته شده است"
                        else -> "مشارکت در پویش اون با من"
                    },
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OunBaManCommentDialog(
    session: PortalAuthSession,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (authorName: String, authorPhone: String, title: String, statement: String, onResult: (Boolean, String) -> Unit) -> Unit
) {
    var authorName by remember(session.authenticated, session.displayName) {
        mutableStateOf(
            if (session.authenticated) session.displayName.takeIf { it.isNotBlank() && it != "مهمان MOK" }.orEmpty() else ""
        )
    }
    var authorPhone by remember(session.authenticated, session.phone) {
        mutableStateOf(if (session.authenticated) session.phone else "")
    }
    var title by remember { mutableStateOf("") }
    var statement by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        containerColor = WarmWhite,
        title = {
            Text(
                text = "ثبت دیدگاه مشارکت‌کنندگان",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = authorName,
                    onValueChange = { authorName = it; errorMsg = null },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth().testTag("obm_vp_name_input")
                )
                OutlinedTextField(
                    value = authorPhone,
                    onValueChange = { authorPhone = it },
                    label = { Text("شماره تماس (اختیاری)") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("عنوان دیدگاه") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth().testTag("obm_vp_title_input")
                )
                OutlinedTextField(
                    value = statement,
                    onValueChange = { statement = it; errorMsg = null },
                    label = { Text("متن دیدگاه یا پیشنهاد شما") },
                    minLines = 3,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth().testTag("obm_vp_statement_input")
                )
                errorMsg?.let { msg ->
                    Text(msg, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (submitting) return@Button
                    when {
                        authorName.trim().length < 2 -> errorMsg = "نام و نام خانوادگی را وارد کنید."
                        title.trim().length < 3 -> errorMsg = "عنوان دیدگاه باید حداقل ۳ کاراکتر باشد."
                        statement.trim().length < 5 -> errorMsg = "متن دیدگاه باید حداقل ۵ کاراکتر باشد."
                        else -> onSubmit(authorName, authorPhone, title, statement) { ok, msg ->
                            if (ok) onDismiss() else errorMsg = msg
                        }
                    }
                },
                enabled = !submitting,
                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                modifier = Modifier.heightIn(min = 48.dp).testTag("obm_vp_submit_btn")
            ) {
                if (submitting) {
                    CircularProgressIndicator(color = WarmWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Text("ثبت دیدگاه", fontWeight = FontWeight.Normal)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = TextSecondary)
            }
        }
    )
}

private val OBM_FAKE_NAME_TOKENS = setOf(
    "مهمان",
    "مهمان mok",
    "مهمان ام او کی",
    "مهمان بت مو",
    "کاربر مهمان",
    "mok",
    "guest",
    "guest mok",
    "guest user",
    "unknown",
    "نامشخص"
)

private fun isObmFakePlaceholderName(raw: String): Boolean {
    val norm = raw.trim().lowercase().replace(Regex("\\s+"), " ")
    return norm.isNotEmpty() && norm in OBM_FAKE_NAME_TOKENS
}

private fun normalizeObmIranianMobile(raw: String): String {
    val ascii = raw.map { ch ->
        when (ch) {
            in '۰'..'۹' -> ('0' + (ch - '۰'))
            in '٠'..'٩' -> ('0' + (ch - '٠'))
            else -> ch
        }
    }.joinToString("")
    var cleaned = ascii.filter { it.isDigit() || it == '+' }
    cleaned = when {
        cleaned.startsWith("+98") -> "0${cleaned.drop(3)}"
        cleaned.startsWith("0098") -> "0${cleaned.drop(4)}"
        cleaned.startsWith("98") && cleaned.length == 12 -> "0${cleaned.drop(2)}"
        cleaned.length == 10 && cleaned.startsWith("9") -> "0$cleaned"
        else -> cleaned
    }
    return cleaned.filter { it.isDigit() }
}

private fun resolveRealPrefillNames(session: PortalAuthSession): Pair<String, String> {
    if (!session.authenticated) return "" to ""
    val fRaw = session.firstName.trim()
    val lRaw = session.lastName.trim()
    if (fRaw.isNotEmpty() || lRaw.isNotEmpty()) {
        val safeFirst = if (isObmFakePlaceholderName(fRaw)) "" else fRaw
        val safeLast = if (isObmFakePlaceholderName(lRaw)) "" else lRaw
        return safeFirst to safeLast
    }
    val display = session.displayName.trim()
    if (display.isEmpty() || isObmFakePlaceholderName(display)) return "" to ""
    val parts = display.split(Regex("\\s+")).filter { it.isNotBlank() }
    val first = parts.firstOrNull().orEmpty().let { if (isObmFakePlaceholderName(it)) "" else it }
    val last = parts.drop(1).joinToString(" ").let { if (isObmFakePlaceholderName(it)) "" else it }
    return first to last
}

@Composable
fun OunBaManCityNeedSubmissionDialog(
    session: PortalAuthSession,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        firstName: String,
        lastName: String,
        phone: String,
        title: String,
        description: String,
        proposedSolution: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    val (prefillFirst, prefillLast) = remember(session.authenticated, session.firstName, session.lastName, session.displayName) {
        resolveRealPrefillNames(session)
    }
    val prefillPhone = remember(session.authenticated, session.phone) {
        if (session.authenticated) session.phone.trim() else ""
    }

    var firstName by remember(prefillFirst) { mutableStateOf(prefillFirst) }
    var lastName by remember(prefillLast) { mutableStateOf(prefillLast) }
    var phone by remember(prefillPhone) { mutableStateOf(prefillPhone) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var proposedSolution by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var submittedSuccessMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        containerColor = WarmWhite,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "ثبت نیازمندی موسیقی شهر",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "محل قرار دادن کاستی موسیقی شهر از دید شما",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraditionalJade
                )
            }
        },
        text = {
            if (submittedSuccessMsg != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .testTag("obm_city_need_success_view"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "ثبت موفق",
                        tint = TraditionalJade,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = submittedSuccessMsg.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!session.authenticated) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TraditionalJade.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "برای ثبت نیازمندی نیازی به ایجاد حساب کاربری نیست. لطفاً اطلاعات واقعی خود را وارد کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // بخش الف: اطلاعات متقاضی
                    Text(
                        text = "الف) اطلاعات متقاضی",
                        style = MaterialTheme.typography.labelLarge,
                        color = MokDeepNavy,
                        fontWeight = FontWeight.Normal
                    )
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it; errorMsg = null },
                        label = { Text("نام *") },
                        singleLine = true,
                        enabled = !submitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_city_need_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it; errorMsg = null },
                        label = { Text("نام خانوادگی *") },
                        singleLine = true,
                        enabled = !submitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_city_need_last_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = { Text("شماره تماس *") },
                        placeholder = { Text("مثلاً 09123456789") },
                        singleLine = true,
                        enabled = !submitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_city_need_phone_input")
                    )

                    HorizontalDivider(color = GoldHairline)

                    // بخش ب: اطلاعات نیازمندی موسیقی شهر
                    Text(
                        text = "ب) اطلاعات نیازمندی موسیقی شهر",
                        style = MaterialTheme.typography.labelLarge,
                        color = MokDeepNavy,
                        fontWeight = FontWeight.Normal
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; errorMsg = null },
                        label = { Text("عنوان کاستی موسیقی شهر *") },
                        singleLine = true,
                        enabled = !submitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_city_need_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it; errorMsg = null },
                        label = { Text("شرح کاستی *") },
                        minLines = 3,
                        enabled = !submitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_city_need_description_input")
                    )
                    OutlinedTextField(
                        value = proposedSolution,
                        onValueChange = { proposedSolution = it; errorMsg = null },
                        label = { Text("پیشنهاد جبران، توانایی‌ها یا امکانات موردنیاز (اختیاری)") },
                        minLines = 2,
                        enabled = !submitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_city_need_solution_input")
                    )

                    errorMsg?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ErrorRed.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = ErrorRed,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (submittedSuccessMsg != null) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("obm_city_need_done_btn")
                ) {
                    Text("بستن", fontWeight = FontWeight.Normal)
                }
            } else {
                Button(
                    onClick = {
                        if (submitting) return@Button
                        val cleanFirst = firstName.trim()
                        val cleanLast = lastName.trim()
                        val normalizedMobile = normalizeObmIranianMobile(phone)
                        val cleanTitle = title.trim()
                        val cleanDesc = description.trim()
                        when {
                            cleanFirst.length < 2 || isObmFakePlaceholderName(cleanFirst) ->
                                errorMsg = "لطفاً نام واقعی خود را وارد کنید."
                            cleanLast.length < 2 || isObmFakePlaceholderName(cleanLast) ->
                                errorMsg = "لطفاً نام خانوادگی واقعی خود را وارد کنید."
                            !Regex("^09\\d{9}$").matches(normalizedMobile) ->
                                errorMsg = "لطفاً شماره تماس معتبر (مانند 09123456789) وارد کنید."
                            cleanTitle.length < 3 ->
                                errorMsg = "عنوان کاستی موسیقی شهر باید حداقل ۳ کاراکتر باشد."
                            cleanDesc.length < 5 ->
                                errorMsg = "شرح کاستی باید حداقل ۵ کاراکتر باشد."
                            else -> onSubmit(
                                cleanFirst,
                                cleanLast,
                                normalizedMobile,
                                cleanTitle,
                                cleanDesc,
                                proposedSolution.trim()
                            ) { ok, msg ->
                                if (ok) {
                                    submittedSuccessMsg = msg.ifBlank {
                                        "نیازمندی شما با موفقیت ثبت شد و برای بررسی مدیریت ارسال گردید."
                                    }
                                    errorMsg = null
                                } else {
                                    errorMsg = msg
                                }
                            }
                        }
                    },
                    enabled = !submitting,
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("obm_city_need_submit_btn")
                ) {
                    if (submitting) {
                        CircularProgressIndicator(color = WarmWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("ثبت نیازمندی", fontWeight = FontWeight.Normal)
                    }
                }
            }
        },
        dismissButton = {
            if (submittedSuccessMsg == null) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !submitting,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف", color = TextSecondary)
                }
            }
        }
    )
}


@Composable
fun OunBaManParticipationDialog(
    targetTitle: String,
    targetSubtitle: String,
    session: PortalAuthSession,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (applicantName: String, phone: String, city: String, skillOrPlan: String, message: String, onResult: (Boolean, String) -> Unit) -> Unit
) {
    var applicantName by remember(session.authenticated, session.displayName) {
        mutableStateOf(
            if (session.authenticated) session.displayName.takeIf { it.isNotBlank() && it != "مهمان MOK" }.orEmpty() else ""
        )
    }
    var phone by remember(session.authenticated, session.phone) {
        mutableStateOf(if (session.authenticated) session.phone else "")
    }
    var city by remember { mutableStateOf("کرمانشاه") }
    var skillOrPlan by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        containerColor = WarmWhite,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "مشارکت در پویش اون با من",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = targetTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = TraditionalJade
                )
                if (targetSubtitle.isNotBlank()) {
                    Text(
                        text = targetSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = applicantName,
                    onValueChange = { applicantName = it; errorMsg = null },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth().testTag("obm_part_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth().testTag("obm_part_phone_input")
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("شهر") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = skillOrPlan,
                    onValueChange = { skillOrPlan = it },
                    label = { Text("توانمندی یا نحوه همکاری (اختیاری)") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("توضیحات یا پیام کوتاه (اختیاری)") },
                    minLines = 2,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { msg ->
                    Text(msg, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (submitting) return@Button
                    when {
                        applicantName.trim().length < 2 -> errorMsg = "نام و نام خانوادگی الزامی است."
                        phone.trim().length < 8 -> errorMsg = "شماره تماس معتبر وارد کنید."
                        else -> onSubmit(applicantName, phone, city, skillOrPlan, message) { ok, msg ->
                            if (ok) onDismiss() else errorMsg = msg
                        }
                    }
                },
                enabled = !submitting,
                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                modifier = Modifier.heightIn(min = 48.dp).testTag("obm_part_submit_btn")
            ) {
                if (submitting) {
                    CircularProgressIndicator(color = WarmWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Text("ثبت درخواست مشارکت", fontWeight = FontWeight.Normal)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = TextSecondary)
            }
        }
    )
}
