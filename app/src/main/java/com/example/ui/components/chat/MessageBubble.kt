package com.example.ui.components.chat

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatLinkPreview
import com.example.data.model.ChatMessage
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.PortalAuthSession
import com.example.ui.components.VoiceMessagePlayerRow
import com.example.ui.components.buildAuthorizedMediaImageRequest
import com.example.ui.screens.ProfileAvatarImage
import com.example.ui.theme.LocalReduceMotion
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun MessageBubbleItem(
    message: ChatMessage,
    portalSession: PortalAuthSession,
    palette: ChatPalette,
    onlinePresenceUsers: List<OnlinePresenceUser>,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isHighlighted: Boolean,
    onOpenContextMenu: (ChatMessage) -> Unit,
    onToggleSelect: (ChatMessage) -> Unit,
    onToggleReaction: (String) -> Unit,
    onJumpToMessage: (String) -> Unit,
    onOpenImagesLightbox: (List<String>, Int, String) -> Unit,
    onPlayVideo: (title: String, url: String) -> Unit,
    onRetryFailed: (ChatMessage) -> Unit,
    onOpenMemberProfile: ((identifier: String, displayName: String, username: String, avatarUrl: String, roleLabel: String) -> Unit)?,
    animateEntrance: Boolean = false,
    isPinned: Boolean = false,
    searchQuery: String = ""
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val isMine = message.isMine || (portalSession.userId.isNotBlank() && message.senderId == portalSession.userId)
    val senderColor = remember(message.senderId, message.senderUsername, message.senderName, palette.isDark, isMine) {
        senderColorFor(
            key = message.senderId.ifBlank { message.senderUsername.ifBlank { message.senderName } },
            isDark = palette.isDark || !isMine
        )
    }
    val bubbleLinkColor = if (!isMine) Color(0xFF7EC3FF) else if (palette.isDark) palette.accent else Color(0xFF1565C0)
    val bubbleReplyAccent = if (!isMine) Color(0xFF7EC3FF) else palette.replyAccent
    val roleLabel = remember(message.senderRole) { formatSenderRoleBadge(message.senderRole) }
    val resolvedAvatar = remember(message.senderAvatarUrl, isMine, portalSession.resolvedAvatarUrl, onlinePresenceUsers) {
        message.senderAvatarUrl.ifBlank {
            if (isMine) portalSession.resolvedAvatarUrl
            else onlinePresenceUsers.firstOrNull {
                (it.publicUsername.isNotBlank() && it.publicUsername.equals(message.senderUsername, ignoreCase = true)) ||
                    (it.userId.isNotBlank() && it.userId == message.senderId)
            }?.avatarUrl.orEmpty()
        }
    }
    val profileIdentifier = message.senderId.ifBlank { message.senderUsername }
    val openProfile = {
        if (onOpenMemberProfile != null && (profileIdentifier.isNotBlank() || message.senderName.isNotBlank())) {
            onOpenMemberProfile(
                profileIdentifier,
                message.senderName,
                message.senderUsername,
                resolvedAvatar,
                roleLabel
            )
        }
    }

    val isAnnouncement = message.messageType.equals("ANNOUNCEMENT", ignoreCase = true)
    val announcementAccent = if (palette.isDark) Color(0xFF64B5F6) else Color(0xFF1565C0)
    val announcementBg = if (palette.isDark) Color(0xFF122C47) else Color(0xFFE8F3FF)
    val bubbleBg by animateColorAsState(
        targetValue = when {
            isHighlighted -> palette.accent.copy(alpha = 0.24f)
            isAnnouncement -> announcementBg
            isMine -> palette.outgoingBubble
            else -> palette.incomingBubble
        },
        label = "bubbleBgAnim"
    )
    val bubbleBorder = when {
        isSelected -> palette.accent
        isAnnouncement -> announcementAccent.copy(alpha = 0.72f)
        isMine -> palette.outgoingBubbleBorder
        else -> palette.incomingBubbleBorder
    }
    val primaryTextColor = if (isAnnouncement) {
        if (palette.isDark) Color(0xFFF3F8FF) else Color(0xFF0C2340)
    } else if (isMine) palette.outgoingText else palette.incomingText
    val secondaryTextColor = if (isAnnouncement) {
        if (palette.isDark) Color(0xFFB3D4F5) else Color(0xFF325982)
    } else if (isMine) palette.outgoingSubtext else palette.incomingSubtext

    val entranceKey = message.id.ifBlank { message.clientMessageId }
    val entranceProgress = remember(entranceKey) {
        Animatable(if (animateEntrance && !reduceMotion) 0f else 1f)
    }
    LaunchedEffect(entranceKey, animateEntrance, reduceMotion) {
        if (reduceMotion) {
            entranceProgress.snapTo(1f)
        } else if (animateEntrance && entranceProgress.value < 1f) {
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = entranceProgress.value.coerceIn(0f, 1f)
                if (p < 0.999f) {
                    val slidePx = 42.dp.toPx() * (1f - p)
                    val dirSign = if (isRtl) (if (isMine) -1f else 1f) else (if (isMine) 1f else -1f)
                    alpha = p
                    translationX = slidePx * dirSign
                    val s = 0.95f + 0.05f * p
                    scaleX = s
                    scaleY = s
                }
            }
            .background(if (isSelected) palette.selectionOverlay else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            if (isSelectionMode) {
                IconButton(
                    onClick = { onToggleSelect(message) },
                    modifier = Modifier.size(48.dp).align(Alignment.CenterVertically)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = if (isSelected) "انتخاب‌شده" else "انتخاب پیام",
                        tint = if (isSelected) palette.accent else palette.headerSubtext.copy(alpha = 0.45f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (!isMine) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(senderColor.copy(alpha = 0.18f))
                        .clickable(enabled = onOpenMemberProfile != null) { openProfile() }
                        .testTag("chat_msg_avatar_${message.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (resolvedAvatar.isNotBlank()) {
                        ProfileAvatarImage(
                            avatarUrl = resolvedAvatar,
                            modifier = Modifier.fillMaxSize(),
                            applyDefaultTag = false
                        )
                    } else {
                        Text(
                            text = message.senderName.trim().take(1).ifBlank { "ع" },
                            style = MaterialTheme.typography.labelLarge,
                            color = senderColor,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
            }

            Surface(
                shape = if (isAnnouncement) RoundedCornerShape(18.dp) else bubbleShape,
                color = bubbleBg,
                border = BorderStroke(if (isSelected || isAnnouncement) 1.5.dp else 0.8.dp, bubbleBorder),
                shadowElevation = if (isAnnouncement) 2.dp else 1.dp,
                modifier = Modifier
                    .widthIn(min = 120.dp, max = if (isAnnouncement) 360.dp else 310.dp)
                    .clip(if (isAnnouncement) RoundedCornerShape(18.dp) else bubbleShape)
                    .combinedClickable(
                        onClick = {
                            if (isSelectionMode) onToggleSelect(message)
                            else onOpenContextMenu(message)
                        },
                        onLongClick = { onOpenContextMenu(message) }
                    )
                    .testTag("chat_msg_card_${message.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isAnnouncement) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = announcementAccent.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Campaign,
                                    contentDescription = "اطلاعیه رسمی",
                                    tint = announcementAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                MokText(
                                    text = "اطلاعیه رسمی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = announcementAccent,
                                    fontWeight = FontWeight.Normal,
                                    cmsRole = MokCmsTextRole.NOTIFICATION_TEXT
                                )
                            }
                        }
                    }
                    // Sender Header (for incoming messages)
                    if (!isMine) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = message.senderName.ifBlank { "عضو MOK" },
                                style = MaterialTheme.typography.labelMedium,
                                color = senderColor,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = onOpenMemberProfile != null) { openProfile() }
                                    .testTag("chat_msg_sender_${message.id}")
                            )
                            if (message.senderUsername.isNotBlank()) {
                                Text(
                                    text = "@${message.senderUsername.removePrefix("@")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clickable(enabled = onOpenMemberProfile != null) { openProfile() }
                                        .testTag("chat_msg_username_${message.id}")
                                )
                            }
                            if (roleLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = senderColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = roleLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = senderColor,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Forwarded From Banner
                    if (message.forwardedFromName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Forward,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "هدایت‌شده از ${message.forwardedFromName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Reply Quote Preview (clickable to scroll to quoted message)
                    if (message.replyPreview.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMine) palette.replyBarBgOutgoing else palette.replyBarBgIncoming,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    enabled = message.replyToId.isNotBlank() || isSelectionMode,
                                    onClick = {
                                        if (isSelectionMode) onToggleSelect(message)
                                        else if (message.replyToId.isNotBlank()) onJumpToMessage(message.replyToId)
                                    },
                                    onLongClick = { onOpenContextMenu(message) }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(28.dp)
                                        .background(bubbleReplyAccent, RoundedCornerShape(2.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    if (message.replyToSenderName.isNotBlank()) {
                                        Text(
                                            text = message.replyToSenderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = bubbleReplyAccent,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = message.replyPreview,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryTextColor.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Multimedia Attachments
                    BubbleMediaContent(
                        message = message,
                        isMine = isMine,
                        palette = palette,
                        authToken = portalSession.token,
                        onOpenImagesLightbox = onOpenImagesLightbox,
                        onPlayVideo = onPlayVideo
                    )

                    // Message Text with highlighted clickable links and search highlights
                    if (message.text.isNotBlank() && !isAutoVoiceCaption(message)) {
                        val linkedText = remember(message.text, bubbleLinkColor, searchQuery) {
                            buildLinkifiedMessageText(
                                text = message.text,
                                linkColor = bubbleLinkColor,
                                searchQuery = searchQuery,
                                onOpenUrl = { url -> UrlUtils.openExternalBrowser(context, url) }
                            )
                        }
                        Text(
                            text = linkedText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = primaryTextColor
                        )
                    }

                    // Rich Link Preview Card
                    message.linkPreview?.takeIf { it.url.isNotBlank() && (it.title.isNotBlank() || it.domain.isNotBlank()) }?.let { lp ->
                        LinkPreviewBubbleCard(
                            preview = lp,
                            isMine = isMine,
                            palette = palette,
                            authToken = portalSession.token,
                            primaryTextColor = primaryTextColor,
                            secondaryTextColor = secondaryTextColor,
                            onClick = {
                                if (isSelectionMode) onToggleSelect(message)
                                else UrlUtils.openExternalBrowser(context, lp.url)
                            },
                            onLongClick = { onOpenContextMenu(message) }
                        )
                    }

                    // Reaction Pills Row (renders voted reactions + retains msg_react_${id}_$emoji testTags)
                    val activeReactions = remember(message.reactions) {
                        message.reactions.filterValues { it.isNotEmpty() }
                    }
                    if (activeReactions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            activeReactions.forEach { (emoji, voters) ->
                                val votedByMe = portalSession.userId.isNotBlank() && portalSession.userId in voters
                                Surface(
                                    onClick = { onToggleReaction(emoji) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (votedByMe) palette.reactionPillSelectedBg else palette.reactionPillBg,
                                    border = BorderStroke(
                                        width = 0.8.dp,
                                        color = if (votedByMe) palette.accent else palette.reactionPillBorder
                                    ),
                                    modifier = Modifier.testTag("msg_react_${message.id}_$emoji")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(emoji, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = JalaliCalendar.toPersianDigits(voters.size.toString()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = primaryTextColor,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Metadata Row: Pinned icon, Edited badge, Timestamp, Delivery/Read status or Failed Retry
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "پیام سنجاق‌شده",
                                tint = secondaryTextColor,
                                modifier = Modifier
                                    .size(13.dp)
                                    .rotate(35f)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        if (message.isEdited) {
                            MokText(
                                text = "ویرایش‌شده",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor,
                                cmsRole = MokCmsTextRole.TEXT
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        val timeText = remember(message.createdAtEpochMs, message.createdAtText) {
                            if (message.createdAtEpochMs > 0L) {
                                JalaliCalendar.formatEpochJalaliTime(message.createdAtEpochMs)
                            } else {
                                JalaliCalendar.toPersianDigits(message.createdAtText.ifBlank { "" })
                            }
                        }
                        if (timeText.isNotBlank()) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor
                            )
                        }
                        if (isMine) {
                            Spacer(Modifier.width(4.dp))
                            val status = message.deliveryStatus.trim().uppercase()
                            val isRead = status == "READ" || message.isReadByOthers || message.readBy.size > 1
                            when {
                                status == "FAILED" -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onRetryFailed(message) }
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                            .testTag("retry_failed_msg_${message.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.ErrorOutline,
                                            contentDescription = "خطا در ارسال",
                                            tint = palette.errorTint,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        MokText(
                                            text = "تلاش مجدد",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.errorTint,
                                            fontWeight = FontWeight.Normal,
                                            cmsRole = MokCmsTextRole.BUTTON_LABEL
                                        )
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = null,
                                            tint = palette.errorTint,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                status == "PENDING" -> {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = "در حال ارسال",
                                        tint = secondaryTextColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                isRead -> {
                                    Icon(
                                        Icons.Default.DoneAll,
                                        contentDescription = "خوانده‌شده",
                                        tint = palette.checkRead,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                status == "DELIVERED" -> {
                                    Icon(
                                        Icons.Default.DoneAll,
                                        contentDescription = "تحویل‌شده",
                                        tint = palette.checkSent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                else -> {
                                    Icon(
                                        Icons.Default.Done,
                                        contentDescription = "ارسال‌شده",
                                        tint = palette.checkSent,
                                        modifier = Modifier.size(15.dp)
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
private fun BubbleMediaContent(
    message: ChatMessage,
    isMine: Boolean,
    palette: ChatPalette,
    authToken: String,
    onOpenImagesLightbox: (List<String>, Int, String) -> Unit,
    onPlayVideo: (title: String, url: String) -> Unit
) {
    val context = LocalContext.current
    val imageAttachments = remember(message.attachments, message.attachmentUrl, message.messageType) {
        val fromList = message.attachments.filter { isImageAttachment(it) }.map { it.url }
        when {
            fromList.isNotEmpty() -> fromList
            message.attachmentUrl.isNotBlank() && message.messageType.equals("IMAGE", ignoreCase = true) ->
                listOf(message.attachmentUrl)
            else -> emptyList()
        }
    }

    if (imageAttachments.size > 1) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            imageAttachments.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    pair.forEachIndexed { colIdx, imgUrl ->
                        val flatIdx = (rowIdx * 2) + colIdx
                        AsyncImage(
                            model = buildAuthorizedMediaImageRequest(context, imgUrl, authToken),
                            contentDescription = "تصویر پیوست ${flatIdx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .height(118.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenImagesLightbox(imageAttachments, flatIdx, message.text) }
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    if (imageAttachments.size == 1) {
        AsyncImage(
            model = buildAuthorizedMediaImageRequest(context, imageAttachments.first(), authToken),
            contentDescription = message.attachmentName.ifBlank { "تصویر ضمیمه‌شده در گفتگو" },
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenImagesLightbox(imageAttachments, 0, message.text) }
        )
        return
    }

    val url = message.attachmentUrl.ifBlank { message.attachments.firstOrNull()?.url.orEmpty() }
    if (url.isBlank()) return
    val name = message.attachmentName.ifBlank { message.attachments.firstOrNull()?.name.orEmpty() }
    val sizeBytes = if (message.attachmentSizeBytes > 0L) message.attachmentSizeBytes else message.attachments.firstOrNull()?.sizeBytes ?: 0L

    when (message.messageType.uppercase()) {
        "VOICE", "AUDIO", "AUDIO_LINK" -> {
            VoiceMessagePlayerRow(
                audioUrl = url,
                durationSec = message.durationSec,
                title = name.ifBlank { "پیام صوتی" },
                authToken = authToken,
                containerColor = if (isMine) palette.replyBarBgOutgoing else palette.replyBarBgIncoming,
                borderColor = palette.accent.copy(alpha = 0.35f),
                contentColor = if (isMine) palette.outgoingText else palette.incomingText,
                accentColor = palette.accent
            )
        }
        "VIDEO", "VIDEO_LINK" -> {
            Surface(
                onClick = { onPlayVideo(name.ifBlank { "ویدئو ارسالی" }, url) },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF101822),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("play_chat_video_${message.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.PlayCircle,
                        contentDescription = "پخش ویدئو",
                        tint = palette.accent,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = name.ifBlank { "ویدئو پیوست‌شده" },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MokText(
                                text = "برای پخش لمس کنید",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            if (sizeBytes > 0L) {
                                MokText(
                                    text = "• ${formatBubbleFileSize(sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    cmsEditable = false
                                )
                            }
                        }
                    }
                }
            }
        }
        else -> {
            val fileTitle = name.ifBlank { url.substringAfterLast('/').ifBlank { "فایل پیوست" } }
            Surface(
                onClick = { UrlUtils.downloadAuthenticatedMedia(context, url, fileTitle, authToken) },
                shape = RoundedCornerShape(12.dp),
                color = if (isMine) palette.replyBarBgOutgoing else palette.replyBarBgIncoming,
                border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = "فایل پیوست",
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = fileTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isMine) palette.outgoingText else palette.incomingText,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (sizeBytes > 0L) {
                            Text(
                                text = formatBubbleFileSize(sizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMine) palette.outgoingSubtext else palette.incomingSubtext
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinkPreviewBubbleCard(
    preview: ChatLinkPreview,
    isMine: Boolean,
    palette: ChatPalette,
    authToken: String,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isMine) palette.replyBarBgOutgoing else palette.replyBarBgIncoming,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(48.dp)
                    .background(palette.accent, RoundedCornerShape(2.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (preview.domain.isNotBlank()) {
                    Text(
                        text = preview.domain,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (preview.title.isNotBlank()) {
                    Text(
                        text = preview.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryTextColor,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (preview.description.isNotBlank()) {
                    Text(
                        text = preview.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (preview.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = buildAuthorizedMediaImageRequest(context, preview.imageUrl, authToken),
                    contentDescription = preview.title.ifBlank { "پیش‌نمایش لینک" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }
    }
}

private fun isAutoVoiceCaption(message: ChatMessage): Boolean {
    val isVoice = message.messageType.uppercase() in setOf("VOICE", "AUDIO", "AUDIO_LINK")
    return isVoice && message.attachmentUrl.isNotBlank() && message.text.startsWith("پیام صوتی")
}

private fun isImageAttachment(item: ChatAttachmentItem): Boolean {
    if (item.mimeType.startsWith("image/", ignoreCase = true)) return true
    val clean = item.url.substringBefore('?').lowercase(Locale.US)
    return clean.endsWith(".jpg") || clean.endsWith(".jpeg") || clean.endsWith(".png") || clean.endsWith(".webp")
}

private fun formatSenderRoleBadge(role: String): String = when (role.trim().uppercase()) {
    "OWNER" -> "مالک"
    "ADMIN" -> "مدیر"
    "ORG_MANAGER" -> "مدیر تشکل"
    "AMBASSADOR" -> "سفیر MOK"
    else -> ""
}

fun formatBubbleFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}

private fun buildLinkifiedMessageText(
    text: String,
    linkColor: Color,
    searchQuery: String = "",
    onOpenUrl: (String) -> Unit
) = buildAnnotatedString {
    append(text)
    val cleanQuery = searchQuery.trim()
    if (cleanQuery.isNotBlank()) {
        var idx = text.indexOf(cleanQuery, startIndex = 0, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                style = SpanStyle(
                    background = Color(0x66F59E0B),
                    fontWeight = FontWeight.Normal
                ),
                start = idx,
                end = idx + cleanQuery.length
            )
            idx = text.indexOf(cleanQuery, startIndex = idx + cleanQuery.length, ignoreCase = true)
        }
    }
    val urlRegex = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", RegexOption.IGNORE_CASE)
    urlRegex.findAll(text).forEach { match ->
        addLink(
            url = LinkAnnotation.Url(
                url = match.value,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = linkColor,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.Normal
                    )
                ),
                linkInteractionListener = { link ->
                    val target = (link as? LinkAnnotation.Url)?.url ?: match.value
                    onOpenUrl(target)
                }
            ),
            start = match.range.first,
            end = match.range.last + 1
        )
    }
}
