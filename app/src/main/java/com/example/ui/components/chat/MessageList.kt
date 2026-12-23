package com.example.ui.components.chat

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.ui.theme.LocalReduceMotion
import com.example.util.JalaliCalendar
import com.example.util.ServerClock
import kotlinx.coroutines.launch

@Composable
fun MessageList(
    messages: List<ChatMessage>,
    activeRoomId: String,
    hasMoreMessages: Boolean,
    listState: LazyListState,
    palette: ChatPalette,
    portalSession: PortalAuthSession,
    onlinePresenceUsers: List<OnlinePresenceUser>,
    selectedMessageIds: Set<String>,
    highlightedMessageId: String?,
    onLoadOlderMessages: (() -> Unit)?,
    onOpenContextMenu: (ChatMessage) -> Unit,
    onToggleSelect: (ChatMessage) -> Unit,
    onToggleReaction: (messageId: String, emoji: String) -> Unit,
    onJumpToMessage: (messageId: String) -> Unit,
    onOpenImagesLightbox: (List<String>, Int, String) -> Unit,
    onPlayVideo: (title: String, url: String) -> Unit,
    onRetryFailed: (ChatMessage) -> Unit,
    onOpenMemberProfile: ((identifier: String, displayName: String, username: String, avatarUrl: String, roleLabel: String) -> Unit)?,
    modifier: Modifier = Modifier,
    pinnedMessageId: String = "",
    searchQuery: String = ""
) {
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val isSelectionMode = selectedMessageIds.isNotEmpty()
    val totalCount = messages.size
    val showScrollToBottom by remember(listState, totalCount) {
        derivedStateOf {
            if (totalCount <= 1) false
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible < totalCount - 2
            }
        }
    }

    var historySeeded by remember(activeRoomId) { mutableStateOf(false) }
    val knownMessageKeys = remember(activeRoomId) { HashSet<String>() }
    val animatedArrivalKeys = remember(activeRoomId) { HashSet<String>() }
    var maxKnownEpochMs by remember(activeRoomId) { mutableLongStateOf(0L) }

    val messageKeys = remember(messages) {
        messages.map { it.id.ifBlank { it.clientMessageId } }
    }
    LaunchedEffect(activeRoomId, messageKeys) {
        if (!historySeeded) {
            if (messages.isNotEmpty()) {
                messageKeys.forEach { if (it.isNotBlank()) knownMessageKeys.add(it) }
                maxKnownEpochMs = messages.maxOfOrNull { it.createdAtEpochMs } ?: 0L
                historySeeded = true
            }
        } else {
            val tailThreshold = maxKnownEpochMs
            messages.forEachIndexed { idx, msg ->
                val k = msg.id.ifBlank { msg.clientMessageId }
                if (k.isNotBlank() && k !in knownMessageKeys) {
                    val isTailArrival = msg.createdAtEpochMs >= tailThreshold ||
                        tailThreshold <= 0L ||
                        idx == messages.lastIndex
                    if (isTailArrival) {
                        animatedArrivalKeys.add(k)
                    }
                    knownMessageKeys.add(k)
                    if (msg.createdAtEpochMs > maxKnownEpochMs) {
                        maxKnownEpochMs = msg.createdAtEpochMs
                    }
                }
            }
        }
    }

    // Auto-scroll when room changes or new message is appended while user is near the bottom
    LaunchedEffect(activeRoomId) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem((messages.size).coerceAtLeast(0))
        }
    }

    val lastMsgId = messages.lastOrNull()?.id.orEmpty()
    LaunchedEffect(lastMsgId) {
        if (messages.isNotEmpty()) {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val nearBottom = lastVisible >= (messages.size - 4).coerceAtLeast(0)
            val mineLast = messages.lastOrNull()?.let {
                it.isMine || (portalSession.userId.isNotBlank() && it.senderId == portalSession.userId)
            } == true
            if (nearBottom || mineLast) {
                if (reduceMotion) {
                    listState.scrollToItem(messages.size)
                } else {
                    listState.animateScrollToItem(messages.size)
                }
            }
        }
    }

    // Smooth auto-pagination when user scrolls to the very top of loaded history
    val firstVisibleIdx by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }
    val oldestMsgId = messages.firstOrNull()?.id.orEmpty()
    var lastAutoPagedBeforeId by remember(activeRoomId) { mutableStateOf("") }
    LaunchedEffect(activeRoomId, firstVisibleIdx, hasMoreMessages, oldestMsgId) {
        if (hasMoreMessages &&
            onLoadOlderMessages != null &&
            messages.size >= 15 &&
            firstVisibleIdx <= 1 &&
            oldestMsgId.isNotBlank() &&
            lastAutoPagedBeforeId != oldestMsgId
        ) {
            lastAutoPagedBeforeId = oldestMsgId
            onLoadOlderMessages()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("chat_messages_list"),
            contentPadding = PaddingValues(top = 10.dp, bottom = 14.dp, start = 4.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hasMoreMessages && messages.isNotEmpty() && onLoadOlderMessages != null) {
                item(key = "load_older_messages_$activeRoomId") {
                    OutlinedButton(
                        onClick = onLoadOlderMessages,
                        border = BorderStroke(1.dp, palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("chat_load_older_messages_btn")
                    ) {
                        MokText(
                            text = "بارگذاری پیام‌های قدیمی‌تر",
                            color = palette.accent,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                item(key = "empty_room_state_$activeRoomId") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surfaceCard.copy(alpha = 0.92f),
                            border = BorderStroke(0.8.dp, palette.surfaceBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MokText(
                                    text = if (activeRoomId == SeedData.TEAM_FORUM_ROOM_ID) {
                                        "هنوز پیامی در تالار هم‌اندیشی و مدیریت MOK ثبت نشده است"
                                    } else {
                                        "هنوز پیامی در این گفتگو ثبت نشده است"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.headerContent,
                                    fontWeight = FontWeight.Normal,
                                    textAlign = TextAlign.Center
                                )
                                MokText(
                                    text = "نخستین پیام متنی، یادداشت صوتی، تصویر یا فایل تمرین خود را ارسال کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.headerSubtext,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            itemsIndexed(
                items = messages,
                key = { _, msg -> msg.id.ifBlank { msg.clientMessageId } }
            ) { index, msg ->
                val msgKey = msg.id.ifBlank { msg.clientMessageId }
                val isTailArrivalNow = historySeeded &&
                    msgKey.isNotBlank() &&
                    (msgKey in animatedArrivalKeys || (msgKey !in knownMessageKeys && (msg.createdAtEpochMs >= maxKnownEpochMs || maxKnownEpochMs <= 0L || index == messages.lastIndex)))
                val currentDayLabel = resolveJalaliDateSeparator(msg.createdAtEpochMs)
                val previousDayLabel = if (index > 0) {
                    resolveJalaliDateSeparator(messages[index - 1].createdAtEpochMs)
                } else {
                    ""
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (reduceMotion) {
                                Modifier
                            } else {
                                Modifier.animateItem(
                                    fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    placementSpec = spring<IntOffset>(
                                        dampingRatio = 0.85f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        )
                ) {
                    if (currentDayLabel.isNotBlank() && currentDayLabel != previousDayLabel) {
                        DateSeparatorChip(
                            label = currentDayLabel,
                            palette = palette,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    }

                    MessageBubbleItem(
                        message = msg,
                        portalSession = portalSession,
                        palette = palette,
                        onlinePresenceUsers = onlinePresenceUsers,
                        isSelected = msg.id in selectedMessageIds,
                        isSelectionMode = isSelectionMode,
                        isHighlighted = msg.id == highlightedMessageId,
                        onOpenContextMenu = onOpenContextMenu,
                        onToggleSelect = onToggleSelect,
                        onToggleReaction = { emoji -> onToggleReaction(msg.id, emoji) },
                        onJumpToMessage = onJumpToMessage,
                        onOpenImagesLightbox = onOpenImagesLightbox,
                        onPlayVideo = onPlayVideo,
                        onRetryFailed = onRetryFailed,
                        onOpenMemberProfile = onOpenMemberProfile,
                        animateEntrance = isTailArrivalNow,
                        isPinned = pinnedMessageId.isNotBlank() && msg.id == pinnedMessageId,
                        searchQuery = searchQuery
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showScrollToBottom,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    if (messages.isNotEmpty()) {
                        scope.launch { listState.animateScrollToItem(messages.size) }
                    }
                },
                shape = CircleShape,
                containerColor = palette.headerBackground,
                contentColor = palette.accent,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_scroll_to_bottom_btn")
            ) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "رفتن به آخرین پیام")
            }
        }
    }
}

@Composable
private fun DateSeparatorChip(
    label: String,
    palette: ChatPalette,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.dateChipBg
        ) {
            MokText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.dateChipText,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

private fun resolveJalaliDateSeparator(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val nowMs = ServerClock.nowMs()
    val today = JalaliCalendar.epochMsToJalaliParts(nowMs)
    val yesterday = JalaliCalendar.epochMsToJalaliParts(nowMs - 86_400_000L)
    val target = JalaliCalendar.epochMsToJalaliParts(epochMs)
    return when {
        target.year == today.year && target.month == today.month && target.day == today.day -> "امروز"
        target.year == yesterday.year && target.month == yesterday.month && target.day == yesterday.day -> "دیروز"
        else -> target.formattedDate()
    }
}
