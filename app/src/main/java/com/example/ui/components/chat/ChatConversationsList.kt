package com.example.ui.components.chat

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUser
import com.example.data.model.ChatConnectionStatus
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatTypingIndicator
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.ui.screens.ProfileAvatarImage
import com.example.ui.theme.ForumShieldBlue
import com.example.ui.theme.StageBurgundy
import com.example.util.JalaliCalendar
import com.example.util.ServerClock

@Composable
fun ChatConversationsList(
    rooms: List<ChatRoom>,
    allMessages: List<ChatMessage>,
    portalSession: PortalAuthSession,
    palette: ChatPalette,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: String,
    onSelectedCategoryChange: (String) -> Unit,
    canAccessTeamForum: Boolean,
    canManageTeamForum: Boolean,
    hasTeamForumMutationHandler: Boolean,
    activeRoomId: String,
    showActiveHighlight: Boolean,
    pinnedRoomIds: Set<String>,
    onlinePresenceUsers: List<OnlinePresenceUser>,
    chatOnlineCountByRoom: Map<String, Int>,
    typingIndicatorsByRoom: Map<String, List<ChatTypingIndicator>>,
    managedUsers: List<AppUser>,
    connectionStatus: ChatConnectionStatus,
    onSelectRoom: (ChatRoom) -> Unit,
    onTogglePinRoom: (String) -> Unit,
    onOpenCreateRoom: () -> Unit,
    onOpenTeamForumAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestMessageByRoom = remember(allMessages) {
        allMessages
            .groupBy { it.roomId }
            .mapValues { (_, msgs) ->
                msgs.maxByOrNull { it.createdAtEpochMs } ?: msgs.lastOrNull()
            }
    }

    val unreadCountByRoom = remember(allMessages, portalSession.userId) {
        allMessages
            .filter {
                !it.isMine &&
                    it.senderId != portalSession.userId &&
                    portalSession.userId !in it.readBy
            }
            .groupingBy { it.roomId }
            .eachCount()
    }

    val filteredAndSortedRooms = remember(
        rooms,
        selectedCategory,
        searchQuery,
        pinnedRoomIds,
        latestMessageByRoom
    ) {
        val byCategory = when (selectedCategory) {
            "TEAM_FORUM" -> rooms.filter {
                it.roomType.equals("TEAM_FORUM", ignoreCase = true) || it.id == SeedData.TEAM_FORUM_ROOM_ID
            }
            "HALL" -> rooms.filter { it.roomType.equals("HALL", ignoreCase = true) }
            "CLUB" -> rooms.filter { it.roomType.equals("CLUB", ignoreCase = true) }
            "HOUSE" -> rooms.filter { it.roomType.equals("HOUSE", ignoreCase = true) }
            "GROUP" -> rooms.filter { it.roomType.uppercase() in setOf("GROUP", "DM", "DIRECT") }
            else -> rooms
        }
        val cleanQuery = searchQuery.trim()
        val matching = if (cleanQuery.isBlank()) {
            byCategory
        } else {
            byCategory.filter { room ->
                val lastMsg = latestMessageByRoom[room.id]
                room.title.contains(cleanQuery, ignoreCase = true) ||
                    room.roomType.contains(cleanQuery, ignoreCase = true) ||
                    room.description.contains(cleanQuery, ignoreCase = true) ||
                    (lastMsg?.text?.contains(cleanQuery, ignoreCase = true) == true) ||
                    (lastMsg?.senderName?.contains(cleanQuery, ignoreCase = true) == true)
            }
        }
        matching.sortedWith(
            compareByDescending<ChatRoom> { it.id in pinnedRoomIds }
                .thenByDescending { latestMessageByRoom[it.id]?.createdAtEpochMs ?: 0L }
                .thenBy { it.title }
        )
    }

    val hallCount = remember(rooms) { rooms.count { it.roomType.equals("HALL", ignoreCase = true) } }
    val clubCount = remember(rooms) { rooms.count { it.roomType.equals("CLUB", ignoreCase = true) } }
    val houseCount = remember(rooms) { rooms.count { it.roomType.equals("HOUSE", ignoreCase = true) } }

    val categoryOptions = remember(canAccessTeamForum, hallCount, clubCount, houseCount) {
        buildList {
            add("ALL" to "همه")
            if (canAccessTeamForum) {
                add("TEAM_FORUM" to "تالار مدیریت")
            }
            add("HALL" to "تالارها")
            add("CLUB" to "کلوب‌ها (${JalaliCalendar.toPersianDigits(clubCount.coerceAtLeast(4).toString())})")
            add("HOUSE" to "خانه‌ها (${JalaliCalendar.toPersianDigits(houseCount.coerceAtLeast(9).toString())})")
            add("GROUP" to "گروه / خصوصی")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.headerBackground)
    ) {
        // Top Utility Row: Title + Connection + Team Forum Manage + Create Group/DM
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                MokText(
                    text = "گفتگوها",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.headerContent,
                    fontWeight = FontWeight.Normal
                )
                if (connectionStatus != ChatConnectionStatus.CONNECTED && connectionStatus != ChatConnectionStatus.IDLE) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accent.copy(alpha = 0.14f)
                    ) {
                        MokText(
                            text = connectionStatus.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (canManageTeamForum && hasTeamForumMutationHandler) {
                    IconButton(
                        onClick = onOpenTeamForumAccess,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("team_forum_access_manage_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "مدیریت دسترسی اعضای تالار MOK",
                            tint = ForumShieldBlue
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenCreateRoom,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("create_chat_room_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.GroupAdd,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    MokText(
                        text = "گروه / خصوصی",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.headerContent,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }

        // Conversation Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                MokText(
                    text = "جستجو در گفتگوها و آخرین پیام‌ها...",
                    color = palette.composerHint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "جستجوی گفتگو",
                    tint = palette.headerSubtext
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "پاک کردن جستجو",
                            tint = palette.headerSubtext
                        )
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
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .testTag("chat_room_search_input")
        )

        // Category Filter Chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .testTag("chat_room_category_row"),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(categoryOptions, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = selectedCategory == key,
                    onClick = { onSelectedCategoryChange(key) },
                    label = {
                        MokText(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.18f),
                        selectedLabelColor = palette.accent,
                        labelColor = palette.headerContent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedCategory == key,
                        borderColor = palette.surfaceBorder,
                        selectedBorderColor = palette.accent.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("chat_cat_chip_$key")
                )
            }
        }

        // Conversation Cards List
        if (filteredAndSortedRooms.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfaceCard,
                    border = BorderStroke(0.8.dp, palette.surfaceBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokText(
                            text = "گفتگویی با این مشخصات یافت نشد",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.headerContent,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "عبارت جستجو یا دسته‌بندی را تغییر دهید یا یک گفتگوی جدید بسازید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.headerSubtext
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("chat_conversations_list"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredAndSortedRooms, key = { it.id }) { room ->
                    val lastMsg = latestMessageByRoom[room.id]
                    val unreadCount = unreadCountByRoom[room.id] ?: 0
                    val isPinned = room.id in pinnedRoomIds
                    val typingUsers = typingIndicatorsByRoom[room.id].orEmpty()
                    val isDm = room.roomType.uppercase() in setOf("DM", "DIRECT")
                    val otherMemberId = if (isDm) {
                        room.memberIds.firstOrNull { it.isNotBlank() && it != portalSession.userId }.orEmpty()
                    } else ""
                    val dmMatchedUser = if (isDm) {
                        managedUsers.firstOrNull {
                            (otherMemberId.isNotBlank() && it.id == otherMemberId) ||
                                it.name.equals(room.title, ignoreCase = true)
                        }
                    } else null
                    val dmPresence = if (isDm) {
                        onlinePresenceUsers.firstOrNull {
                            (otherMemberId.isNotBlank() && it.userId == otherMemberId) ||
                                it.displayName.equals(room.title, ignoreCase = true)
                        }
                    } else null
                    val roomOnlineCount = chatOnlineCountByRoom[room.id]
                        ?: onlinePresenceUsers.count { it.roomId == room.id }
                    val isOnline = if (isDm) {
                        dmPresence != null || roomOnlineCount > 0
                    } else {
                        roomOnlineCount > 0
                    }
                    val avatarUrl = when {
                        dmPresence?.avatarUrl?.isNotBlank() == true -> dmPresence.avatarUrl
                        dmMatchedUser?.avatarUrl?.isNotBlank() == true -> dmMatchedUser.avatarUrl
                        isDm && lastMsg != null && !lastMsg.isMine && lastMsg.senderAvatarUrl.isNotBlank() ->
                            lastMsg.senderAvatarUrl
                        else -> ""
                    }

                    ConversationListCard(
                        room = room,
                        lastMessage = lastMsg,
                        unreadCount = unreadCount,
                        isPinned = isPinned,
                        isSelected = showActiveHighlight && room.id == activeRoomId,
                        isOnline = isOnline,
                        avatarUrl = avatarUrl,
                        typingUsers = typingUsers,
                        currentUserId = portalSession.userId,
                        palette = palette,
                        onClick = { onSelectRoom(room) },
                        onTogglePin = { onTogglePinRoom(room.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationListCard(
    room: ChatRoom,
    lastMessage: ChatMessage?,
    unreadCount: Int,
    isPinned: Boolean,
    isSelected: Boolean,
    isOnline: Boolean,
    avatarUrl: String,
    typingUsers: List<ChatTypingIndicator>,
    currentUserId: String,
    palette: ChatPalette,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    val isTeamForum = room.id == SeedData.TEAM_FORUM_ROOM_ID || room.roomType.equals("TEAM_FORUM", ignoreCase = true)
    val typeLabelFa = when (room.roomType.uppercase()) {
        "TEAM_FORUM" -> "مدیریت"
        "HALL" -> "تالار"
        "CLUB" -> "کلوب"
        "HOUSE" -> "خانه"
        "DM", "DIRECT" -> "خصوصی"
        else -> "گروه"
    }
    val avatarBg = if (isTeamForum) ForumShieldBlue else senderColorFor(room.id, palette.isDark)
    val cardColor = when {
        isSelected -> palette.accent.copy(alpha = 0.12f)
        isPinned -> palette.surfaceCard
        else -> palette.surfaceCard
    }
    val cardBorder = when {
        isSelected -> BorderStroke(1.3.dp, palette.accent)
        isPinned -> BorderStroke(1.dp, palette.accent.copy(alpha = 0.42f))
        else -> BorderStroke(0.75.dp, palette.surfaceBorder)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardColor,
        border = cardBorder,
        tonalElevation = if (isPinned || isSelected) 2.dp else 0.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onTogglePin
            )
            .testTag("chat_room_chip_${room.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar with Online Dot
            Box(modifier = Modifier.size(50.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(avatarBg.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        avatarUrl.isNotBlank() -> {
                            ProfileAvatarImage(
                                avatarUrl = avatarUrl,
                                modifier = Modifier.fillMaxSize(),
                                applyDefaultTag = false
                            )
                        }
                        isTeamForum -> {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = room.title,
                                tint = StageBurgundy,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        else -> {
                            MokText(
                                text = room.title.trim().take(1).ifBlank { "گ" },
                                style = MaterialTheme.typography.titleMedium,
                                color = avatarBg,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
                if (isOnline) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .align(Alignment.BottomStart)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                            .border(2.dp, palette.surfaceCard, CircleShape)
                            .testTag("chat_room_online_dot_${room.id}")
                    )
                }
            }

            // Center Column: Title + Category Pill & Last Message Preview
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MokText(
                        text = room.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.headerContent,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.composerFieldBg
                    ) {
                        MokText(
                            text = typeLabelFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.headerSubtext,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                // Typing or Last Message Row
                if (typingUsers.isNotEmpty()) {
                    val typer = typingUsers.first().displayName.ifBlank { "عضو" }
                    MokText(
                        text = "$typer در حال نوشتن...",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (lastMessage != null) {
                    val mine = lastMessage.isMine || (currentUserId.isNotBlank() && lastMessage.senderId == currentUserId)
                    val isGroupStyle = room.roomType.uppercase() !in setOf("DM", "DIRECT")
                    val senderPrefix = when {
                        mine -> "شما: "
                        isGroupStyle && lastMessage.senderName.isNotBlank() -> "${lastMessage.senderName}: "
                        else -> ""
                    }
                    val previewBody = buildLastMessagePreviewText(lastMessage)
                    MokText(
                        text = "$senderPrefix$previewBody",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unreadCount > 0) palette.headerContent else palette.headerSubtext,
                        fontWeight = if (unreadCount > 0) FontWeight.Normal else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    MokText(
                        text = room.description.ifBlank { "برای آغاز گفتگو لمس کنید" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.headerSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Metadata Column: Time + Checkmarks, Pin Indicator & Unread Badge
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (lastMessage != null) {
                        val mine = lastMessage.isMine || (currentUserId.isNotBlank() && lastMessage.senderId == currentUserId)
                        if (mine) {
                            val status = lastMessage.deliveryStatus.trim().uppercase()
                            val isRead = status == "READ" || lastMessage.isReadByOthers || lastMessage.readBy.size > 1
                            when {
                                status == "FAILED" -> Icon(
                                    Icons.Default.ErrorOutline,
                                    contentDescription = "خطا",
                                    tint = palette.errorTint,
                                    modifier = Modifier.size(14.dp)
                                )
                                status == "PENDING" -> Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = "در حال ارسال",
                                    tint = palette.headerSubtext,
                                    modifier = Modifier.size(14.dp)
                                )
                                isRead -> Icon(
                                    Icons.Default.DoneAll,
                                    contentDescription = "خوانده‌شده",
                                    tint = palette.checkRead,
                                    modifier = Modifier.size(14.dp)
                                )
                                status == "DELIVERED" -> Icon(
                                    Icons.Default.DoneAll,
                                    contentDescription = "تحویل‌شده",
                                    tint = palette.headerSubtext,
                                    modifier = Modifier.size(14.dp)
                                )
                                else -> Icon(
                                    Icons.Default.Done,
                                    contentDescription = "ارسال‌شده",
                                    tint = palette.headerSubtext,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        val formattedTime = formatConversationListTime(lastMessage)
                        if (formattedTime.isNotBlank()) {
                            MokText(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unreadCount > 0) palette.accent else palette.headerSubtext,
                                modifier = Modifier.testTag("chat_room_time_${room.id}")
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "گفتگوی سنجاق‌شده",
                            tint = palette.accent,
                            modifier = Modifier
                                .size(15.dp)
                                .rotate(35f)
                                .testTag("chat_room_pinned_badge_${room.id}")
                        )
                    }
                    if (unreadCount > 0) {
                        Badge(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                            modifier = Modifier.testTag("chat_room_unread_${room.id}")
                        ) {
                            MokText(
                                text = JalaliCalendar.toPersianDigits(
                                    if (unreadCount > 99) "+99" else unreadCount.toString()
                                ),
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildLastMessagePreviewText(msg: ChatMessage): String {
    if (msg.text.isNotBlank()) return msg.text.replace('\n', ' ').trim()
    return when (msg.messageType.trim().uppercase()) {
        "IMAGE" -> if (msg.attachments.size > 1) "${JalaliCalendar.toPersianDigits(msg.attachments.size.toString())} تصویر" else "تصویر"
        "VOICE", "AUDIO", "AUDIO_LINK" -> "پیام صوتی"
        "VIDEO", "VIDEO_LINK" -> "ویدئو"
        else -> msg.attachmentName.ifBlank { "فایل پیوست" }
    }
}

private fun formatConversationListTime(msg: ChatMessage): String {
    val epoch = msg.createdAtEpochMs
    if (epoch <= 0L) return JalaliCalendar.toPersianDigits(msg.createdAtText.take(10))
    val nowMs = ServerClock.nowMs()
    val today = JalaliCalendar.epochMsToJalaliParts(nowMs)
    val yesterday = JalaliCalendar.epochMsToJalaliParts(nowMs - 86_400_000L)
    val target = JalaliCalendar.epochMsToJalaliParts(epoch)
    return when {
        target.year == today.year && target.month == today.month && target.day == today.day ->
            JalaliCalendar.formatEpochJalaliTime(epoch)
        target.year == yesterday.year && target.month == yesterday.month && target.day == yesterday.day ->
            "دیروز"
        else -> target.formattedDate()
    }
}
