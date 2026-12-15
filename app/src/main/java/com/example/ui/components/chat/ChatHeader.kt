package com.example.ui.components.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatConnectionStatus
import com.example.data.model.ChatRoom
import com.example.data.model.ChatTypingIndicator
import com.example.data.model.SeedData
import com.example.util.JalaliCalendar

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
                            modifier = Modifier.size(48.dp).testTag("chat_multiselect_clear_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "لغو انتخاب", tint = palette.headerContent)
                        }
                        Text(
                            text = "${JalaliCalendar.toPersianDigits(selectedMessageCount.toString())} پیام انتخاب‌شده",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.headerContent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onCopySelected,
                            modifier = Modifier.size(48.dp).testTag("chat_multiselect_copy_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "کپی پیام‌ها", tint = palette.accent)
                        }
                        IconButton(
                            onClick = onForwardSelected,
                            modifier = Modifier.size(48.dp).testTag("chat_multiselect_forward_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = "هدایت پیام‌ها", tint = palette.accent)
                        }
                        if (canDeleteSelected) {
                            IconButton(
                                onClick = onDeleteSelected,
                                modifier = Modifier.size(48.dp).testTag("chat_multiselect_delete_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف پیام‌های انتخاب‌شده", tint = palette.errorTint)
                            }
                        }
                    }
                }
            } else if (activeRoom != null) {
                val isTeamForumRoom = activeRoom.id == SeedData.TEAM_FORUM_ROOM_ID ||
                    activeRoom.roomType.equals("TEAM_FORUM", ignoreCase = true)
                val displayTitle = if (isTeamForumRoom) "تالار هم‌اندیشی و مدیریت موک" else activeRoom.title
                val avatarBg = senderColorFor(activeRoom.id, palette.isDark)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(avatarBg.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isTeamForumRoom) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = avatarBg,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = displayTitle.trim().take(1).ifBlank { "گ" },
                                style = MaterialTheme.typography.titleMedium,
                                color = avatarBg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.headerContent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("chat_active_room_title")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (typingUsers.isNotEmpty()) {
                                val typer = typingUsers.first().displayName.ifBlank { "عضو" }
                                Text(
                                    text = "$typer در حال نوشتن...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("chat_typing_indicator")
                                )
                            } else {
                                Text(
                                    text = "آنلاین: ${JalaliCalendar.toPersianDigits(onlineCount.coerceAtLeast(1).toString())} نفر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.checkRead,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("chat_online_members_count")
                                )
                            }
                            if (connectionStatus != ChatConnectionStatus.CONNECTED && connectionStatus != ChatConnectionStatus.IDLE) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.accent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = connectionStatus.labelFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSearchOpenChanged(!isSearchOpen) },
                            modifier = Modifier.size(48.dp).testTag("chat_inroom_search_toggle_btn")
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
                                modifier = Modifier.size(48.dp).testTag("team_forum_access_manage_btn")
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
                                modifier = Modifier.size(48.dp).testTag("chat_settings_menu_btn")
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
                                DropdownMenuItem(
                                    text = { Text("ظاهر و پس‌زمینه گفتگو", color = palette.headerContent, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, tint = palette.accent) },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenChatSettings()
                                    },
                                    modifier = Modifier.testTag("chat_open_appearance_settings_item")
                                )
                                if (onOpenMembers != null) {
                                    DropdownMenuItem(
                                        text = { Text("اعضای این گفتگو", color = palette.headerContent) },
                                        leadingIcon = { Icon(Icons.Default.People, contentDescription = null, tint = palette.headerSubtext) },
                                        onClick = {
                                            menuExpanded = false
                                            onOpenMembers()
                                        }
                                    )
                                }
                                if (onOpenCreateRoom != null && !isFocusedManagementHall) {
                                    DropdownMenuItem(
                                        text = { Text("ایجاد گروه / گفتگوی خصوصی", color = palette.headerContent) },
                                        leadingIcon = { Icon(Icons.Default.GroupAdd, contentDescription = null, tint = palette.headerSubtext) },
                                        onClick = {
                                            menuExpanded = false
                                            onOpenCreateRoom()
                                        }
                                    )
                                }
                                if (onRefreshMessages != null) {
                                    DropdownMenuItem(
                                        text = { Text("به‌روزرسانی پیام‌ها", color = palette.headerContent) },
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
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = { Text("جستجو در متن پیام‌های این گفتگو...", color = palette.composerHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.headerSubtext) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchQueryChanged("") }) {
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
            }
        }
    }
}
