package com.example.ui.components.chat

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatConnectionStatus
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatTypingIndicator
import com.example.data.model.SeedData
import com.example.ui.screens.ProfileAvatarImage
import com.example.util.JalaliCalendar
import com.example.util.ServerClock

@Composable
fun ChatHeader(
    activeRoom: ChatRoom?,
    palette: ChatPalette,
    onlineCount: Int,
    connectionStatus: ChatConnectionStatus,
    typingUsers: List<ChatTypingIndicator>,
    isFocusedManagementHall: Boolean,
    isOwner: Boolean,
    selectedMessageCount: Int,
    canDeleteSelected: Boolean,
    searchQuery: String,
    isSearchOpen: Boolean,
    onSearchOpenChanged: (Boolean) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onClearSelection: () -> Unit,
    onCopySelected: () -> Unit,
    onForwardSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onOpenChatSettings: () -> Unit,
    onOpenTeamForumAccess: (() -> Unit)? = null,
    onOpenMembers: (() -> Unit)? = null,
    onOpenCreateRoom: (() -> Unit)? = null,
    onRefreshMessages: (() -> Unit)? = null,
    onNavigateBack: (() -> Unit)? = null,
    contactAvatarUrl: String = "",
    contactLastSeenMs: Long = 0L,
    isContactOnline: Boolean = false,
    onOpenContactProfile: (() -> Unit)? = null,
    onStartOrJoinCall: (() -> Unit)? = null,
    isRoomPinned: Boolean = false,
    onTogglePinRoom: (() -> Unit)? = null,
    pinnedMessage: ChatMessage? = null,
    onJumpToPinnedMessage: ((String) -> Unit)? = null,
    onUnpinMessage: (() -> Unit)? = null,
    searchMatchCount: Int? = null,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = palette.headerBackground,
        border = BorderStroke(0.6.dp, palette.headerBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_room_status_strip")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (selectedMessageCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("chat_multiselect_toolbar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onClearSelection,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_multiselect_clear_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "لغو انتخاب", tint = palette.headerContent)
                        }
                        MokText(
                            text = "${JalaliCalendar.toPersianDigits(selectedMessageCount.toString())} پیام انتخاب‌شده",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.headerContent,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onCopySelected,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_multiselect_copy_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "کپی پیام‌ها", tint = palette.accent)
                        }
                        IconButton(
                            onClick = onForwardSelected,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_multiselect_forward_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = "هدایت پیام‌ها", tint = palette.accent)
                        }
                        if (canDeleteSelected) {
                            IconButton(
                                onClick = onDeleteSelected,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_multiselect_delete_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف پیام‌های انتخاب‌شده", tint = palette.errorTint)
                            }
                        }
                    }
                }
            } else if (activeRoom != null) {
                val isTeamForumRoom = activeRoom.id == SeedData.TEAM_FORUM_ROOM_ID ||
                    activeRoom.roomType.equals("TEAM_FORUM", ignoreCase = true)
                val isDm = activeRoom.roomType.uppercase() in setOf("DM", "DIRECT")
                val displayTitle = if (isTeamForumRoom) "تالار هم‌اندیشی و مدیریت موک" else activeRoom.title
                val avatarBg = senderColorFor(activeRoom.id, palette.isDark)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onNavigateBack != null) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_header_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت به فهرست گفتگوها",
                                tint = palette.headerContent
                            )
                        }
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }

                    // Avatar + Name/Status (avatar & name clickable when DM profile or group members available; status stays unmerged)
                    val headerProfileAction = onOpenContactProfile ?: onOpenMembers
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .then(
                                    if (headerProfileAction != null) {
                                        Modifier.clickable { headerProfileAction() }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.size(42.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(avatarBg.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        contactAvatarUrl.isNotBlank() -> {
                                            ProfileAvatarImage(
                                                avatarUrl = contactAvatarUrl,
                                                modifier = Modifier.fillMaxSize(),
                                                applyDefaultTag = false
                                            )
                                        }
                                        isTeamForumRoom -> {
                                            Icon(
                                                Icons.Default.Shield,
                                                contentDescription = null,
                                                tint = avatarBg,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        else -> {
                                            MokText(
                                                text = displayTitle.trim().take(1).ifBlank { "گ" },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = avatarBg,
                                                fontWeight = FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                                if ((isDm && isContactOnline) || (!isDm && onlineCount > 0)) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .align(Alignment.BottomStart)
                                            .clip(CircleShape)
                                            .background(Color(0xFF22C55E))
                                            .border(1.8.dp, palette.headerBackground, CircleShape)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MokText(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.headerContent,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (headerProfileAction != null) {
                                            Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { headerProfileAction() }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 2.dp, vertical = 2.dp)
                                    .testTag("chat_active_room_title")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (typingUsers.isNotEmpty()) {
                                    val typer = typingUsers.first().displayName.ifBlank { "عضو" }
                                    MokText(
                                        text = "$typer در حال نوشتن...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("chat_typing_indicator")
                                    )
                                } else {
                                    val statusText = when {
                                        isDm && isContactOnline -> "آنلاین"
                                        isDm && contactLastSeenMs > 0L -> formatHeaderLastSeen(contactLastSeenMs)
                                        else -> "آنلاین: ${JalaliCalendar.toPersianDigits(onlineCount.coerceAtLeast(1).toString())} نفر"
                                    }
                                    val statusColor = when {
                                        isDm && !isContactOnline && contactLastSeenMs > 0L -> palette.headerSubtext
                                        else -> palette.checkRead
                                    }
                                    MokText(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("chat_online_members_count")
                                    )
                                }
                                if (connectionStatus != ChatConnectionStatus.CONNECTED && connectionStatus != ChatConnectionStatus.IDLE) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.accent.copy(alpha = 0.14f)
                                    ) {
                                        MokText(
                                            text = connectionStatus.labelFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onStartOrJoinCall != null) {
                            IconButton(
                                onClick = onStartOrJoinCall,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_header_call_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = "تماس صوتی زنده",
                                    tint = palette.accent
                                )
                            }
                        }

                        IconButton(
                            onClick = { onSearchOpenChanged(!isSearchOpen) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_inroom_search_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (isSearchOpen) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "جستجو در پیام‌های اتاق",
                                tint = palette.headerContent
                            )
                        }

                        if (isFocusedManagementHall && isOwner && onOpenTeamForumAccess != null) {
                            IconButton(
                                onClick = onOpenTeamForumAccess,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("team_forum_access_manage_btn")
                            ) {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = "مدیریت دسترسی اعضای تالار موک",
                                    tint = palette.accent
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_settings_menu_btn")
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "منوی تنظیمات گفتگو",
                                    tint = palette.headerContent
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = palette.surfaceCard
                            ) {
                                if (onTogglePinRoom != null && !isFocusedManagementHall) {
                                    DropdownMenuItem(
                                        text = {
                                            MokText(
                                                text = if (isRoomPinned) "برداشتن سنجاق گفتگو" else "سنجاق کردن گفتگو",
                                                color = palette.headerContent
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.PushPin,
                                                contentDescription = null,
                                                tint = if (isRoomPinned) palette.accent else palette.headerSubtext
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onTogglePinRoom()
                                        },
                                        modifier = Modifier.testTag("chat_pin_room_menu_item")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { MokText("ظاهر و پس‌زمینه گفتگو", color = palette.headerContent, fontWeight = FontWeight.Normal) },
                                    leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, tint = palette.accent) },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenChatSettings()
                                    },
                                    modifier = Modifier.testTag("chat_open_appearance_settings_item")
                                )
                                if (onStartOrJoinCall != null) {
                                    DropdownMenuItem(
                                        text = { MokText("اتاق تماس صوتی زنده", color = palette.headerContent) },
                                        leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, tint = palette.accent) },
                                        onClick = {
                                            menuExpanded = false
                                            onStartOrJoinCall()
                                        }
                                    )
                                }
                                if (onOpenMembers != null) {
                                    DropdownMenuItem(
                                        text = { MokText("اعضای این گفتگو", color = palette.headerContent) },
                                        leadingIcon = { Icon(Icons.Default.People, contentDescription = null, tint = palette.headerSubtext) },
                                        onClick = {
                                            menuExpanded = false
                                            onOpenMembers()
                                        }
                                    )
                                }
                                if (onOpenCreateRoom != null && !isFocusedManagementHall) {
                                    DropdownMenuItem(
                                        text = { MokText("ایجاد گروه / گفتگوی خصوصی", color = palette.headerContent) },
                                        leadingIcon = { Icon(Icons.Default.GroupAdd, contentDescription = null, tint = palette.headerSubtext) },
                                        onClick = {
                                            menuExpanded = false
                                            onOpenCreateRoom()
                                        }
                                    )
                                }
                                if (onRefreshMessages != null) {
                                    DropdownMenuItem(
                                        text = { MokText("به‌روزرسانی پیام‌ها", color = palette.headerContent) },
                                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.headerSubtext) },
                                        onClick = {
                                            menuExpanded = false
                                            onRefreshMessages()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isSearchOpen && selectedMessageCount == 0) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = { MokText("جستجو در متن پیام‌های این گفتگو...", color = palette.composerHint) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.headerSubtext) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { onSearchQueryChanged("") },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "پاک کردن جستجو", tint = palette.headerSubtext)
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.composerText,
                            unfocusedTextColor = palette.composerText,
                            focusedContainerColor = palette.composerFieldBg,
                            unfocusedContainerColor = palette.composerFieldBg,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.composerBorder
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("chat_inroom_search_input")
                    )
                    if (searchQuery.isNotBlank() && searchMatchCount != null) {
                        MokText(
                            text = "${JalaliCalendar.toPersianDigits(searchMatchCount.toString())} پیام منطبق یافت شد",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.headerSubtext,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = pinnedMessage != null && selectedMessageCount == 0) {
                pinnedMessage?.let { pinned ->
                    ChatPinnedMessageBanner(
                        pinnedMessage = pinned,
                        palette = palette,
                        onJumpToPinned = { onJumpToPinnedMessage?.invoke(pinned.id) },
                        onUnpin = onUnpinMessage
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatPinnedMessageBanner(
    pinnedMessage: ChatMessage,
    palette: ChatPalette,
    onJumpToPinned: () -> Unit,
    onUnpin: (() -> Unit)?
) {
    val snippet = remember(pinnedMessage) {
        pinnedMessage.text.ifBlank {
            when (pinnedMessage.messageType.uppercase()) {
                "IMAGE" -> "پیام تصویری"
                "VOICE", "AUDIO", "AUDIO_LINK" -> "پیام صوتی"
                "VIDEO", "VIDEO_LINK" -> "پیام ویدئویی"
                else -> pinnedMessage.attachmentName.ifBlank { "پیام پیوست‌شده" }
            }
        }
    }
    Surface(
        color = palette.composerFieldBg.copy(alpha = 0.85f),
        border = BorderStroke(0.5.dp, palette.headerBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onJumpToPinned)
            .testTag("chat_pinned_message_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .background(palette.accent, RoundedCornerShape(2.dp))
            )
            Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = "پیام سنجاق‌شده",
                tint = palette.accent,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(35f)
            )
            Column(modifier = Modifier.weight(1f)) {
                MokText(
                    text = "پیام سنجاق‌شده • ${pinnedMessage.senderName.ifBlank { "عضو" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MokText(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.headerContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onUnpin != null) {
                IconButton(
                    onClick = onUnpin,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_unpin_message_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "برداشتن سنجاق پیام",
                        tint = palette.headerSubtext,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun formatHeaderLastSeen(lastSeenMs: Long): String {
    if (lastSeenMs <= 0L) return "آخرین بازدید اخیراً"
    val nowMs = ServerClock.nowMs()
    val today = JalaliCalendar.epochMsToJalaliParts(nowMs)
    val yesterday = JalaliCalendar.epochMsToJalaliParts(nowMs - 86_400_000L)
    val target = JalaliCalendar.epochMsToJalaliParts(lastSeenMs)
    return when {
        target.year == today.year && target.month == today.month && target.day == today.day ->
            "آخرین بازدید امروز ${JalaliCalendar.formatEpochJalaliTime(lastSeenMs)}"
        target.year == yesterday.year && target.month == yesterday.month && target.day == yesterday.day ->
            "آخرین بازدید دیروز ${JalaliCalendar.formatEpochJalaliTime(lastSeenMs)}"
        else ->
            "آخرین بازدید ${target.formattedDate()}"
    }
}
