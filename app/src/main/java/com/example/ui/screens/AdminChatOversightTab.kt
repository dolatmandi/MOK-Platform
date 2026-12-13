package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAuditLog
import com.example.data.model.AppUser
import com.example.data.model.ChatMessage
import com.example.data.model.ChatModerationState
import com.example.data.model.ChatReport
import com.example.data.model.ChatRoom
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.SeedData
import com.example.data.model.Venue
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

class AdminChatOversightUiState {
    var categoryFilter by mutableStateOf("ALL")
    var expandedRoomId by mutableStateOf<String?>(null)
    var banDialogRoom by mutableStateOf<ChatRoom?>(null)
    var membersDialogRoom by mutableStateOf<ChatRoom?>(null)
}

@Composable
fun rememberAdminChatOversightUiState(): AdminChatOversightUiState = remember { AdminChatOversightUiState() }

/**
 * Centralized Chat Rooms & Communication Oversight section inside «پنل مدیریت MOK».
 * Covers: Management Team Chat, All Halls, 4 Clubs, 9 Houses, Custom Groups/DMs,
 * real backend-driven Online Users, Ban/Mute/Unban, Member Management, Message Deletion, Reports & Audit Logs.
 */
@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminChatOversightSection(
    state: AdminChatOversightUiState,
    chatRooms: List<ChatRoom>,
    chatMessages: List<ChatMessage>,
    chatReports: List<ChatReport>,
    venues: List<Venue>,
    managedUsers: List<AppUser>,
    moderationState: ChatModerationState,
    onlinePresenceUsers: List<OnlinePresenceUser>,
    auditLogs: List<AdminAuditLog> = emptyList(),
    onRefreshPresence: () -> Unit,
    onSetRoomActive: (roomId: String, active: Boolean) -> Unit,
    onDeleteMessage: (roomId: String, messageId: String) -> Unit,
    onSetUserBan: (roomId: String, userId: String, userName: String, actionType: String, reason: String) -> Unit,
    onManageMembers: (roomId: String, addUserId: String, removeUserId: String) -> Unit,
    onUpdateReportStatus: (reportId: String, status: String) -> Unit,
    onOpenChatRoom: ((String) -> Unit)? = null,
    isOwner: Boolean = false,
    teamForumAuthorizedUserIds: Set<String> = emptySet(),
    onUpdateTeamForumAccess: ((userId: String, grant: Boolean) -> Unit)? = null
) {
    val mergedRooms = buildList {
        val byId = linkedMapOf<String, ChatRoom>()
        (chatRooms.ifEmpty { SeedData.defaultChatRooms }).forEach { byId[it.id] = it }
        // Ensure Management Team Chat is always listed
        if (!byId.containsKey(SeedData.MANAGEMENT_CHAT_ROOM_ID)) {
            SeedData.defaultChatRooms.firstOrNull { it.id == SeedData.MANAGEMENT_CHAT_ROOM_ID }?.let {
                byId[it.id] = it
            }
        }
        // Ensure Private MOK Team Forum is always listed for authorized management oversight
        if (!byId.containsKey(SeedData.TEAM_FORUM_ROOM_ID)) {
            SeedData.defaultChatRooms.firstOrNull { it.id == SeedData.TEAM_FORUM_ROOM_ID }?.let {
                byId[it.id] = it
            }
        }
        // Ensure every Hall venue has a visible Hall room entry
        venues.filter { it.venueType.equals("HALL", ignoreCase = true) }.forEach { hall ->
            val hRoom = SeedData.hallRoomForVenue(hall)
            if (!byId.containsKey(hRoom.id)) {
                byId[hRoom.id] = hRoom
            }
        }
        addAll(byId.values)
    }

    val filteredRooms = when (state.categoryFilter) {
        "TEAM_FORUM" -> mergedRooms.filter {
            it.roomType.equals("TEAM_FORUM", true) || it.id == SeedData.TEAM_FORUM_ROOM_ID
        }
        "MANAGEMENT" -> mergedRooms.filter { it.roomType.equals("MANAGEMENT", true) }
        "HALL" -> mergedRooms.filter { it.roomType.equals("HALL", true) }
        "CLUB" -> mergedRooms.filter { it.roomType.equals("CLUB", true) }
        "HOUSE" -> mergedRooms.filter { it.roomType.equals("HOUSE", true) }
        "GROUP" -> mergedRooms.filter { it.roomType.uppercase() in setOf("GROUP", "DM", "DIRECT") }
        else -> mergedRooms
    }

    // 1. Live Online Users & Summary Header
    item(key = "oversight_header") {
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_chat_oversight_header"),
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.2.dp, GoldAccent)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = "نظارت متمرکز اتاق‌های گفتگو و رسانه",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "تعداد کل اتاق‌ها: ${mergedRooms.size} | کل پیام‌ها: ${chatMessages.size} | مسدودی فعال: ${moderationState.bans.count { it.banned || it.muted }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefreshPresence,
                        modifier = Modifier.size(48.dp).testTag("admin_refresh_presence_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی کاربران آنلاین", tint = DeepGold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamBg,
                    border = BorderStroke(0.8.dp, TraditionalJade.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("admin_online_presence_card")
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "کاربران آنلاین ثبت‌شده در سرور (${onlinePresenceUsers.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Bold
                        )
                        if (onlinePresenceUsers.isEmpty()) {
                            Text(
                                text = "در ۹۰ ثانیه اخیر نشست آنلاین دیگری ثبت نشده است.",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.72f)
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                onlinePresenceUsers.take(12).forEach { user ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = TraditionalJade.copy(alpha = 0.14f),
                                        border = BorderStroke(0.8.dp, TraditionalJade.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "● ${user.displayName.ifBlank { user.userId }} (${user.role})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkBrown,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

    // 1.5 Owner-only Private Team Forum Access Management
    if (isOwner && onUpdateTeamForumAccess != null) {
        item(key = "oversight_team_forum_access") {
            var grantUserId by remember { mutableStateOf("") }
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_team_forum_access_card"),
                shape = RoundedCornerShape(16.dp),
                borderStroke = BorderStroke(1.2.dp, StageBurgundy.copy(alpha = 0.65f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مدیریت دسترسی تالار هم‌اندیشی و مدیریت MOK",
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (onOpenChatRoom != null) {
                            OutlinedButton(
                                onClick = { onOpenChatRoom(SeedData.TEAM_FORUM_ROOM_ID) },
                                modifier = Modifier.testTag("admin_open_team_forum_btn")
                            ) {
                                Text("ورود به تالار", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text(
                        text = "مالک، مدیران مجاز، مدیران تشکل‌ها و سفیران تأییدشده به‌صورت خودکار دسترسی دارند. از این بخش می‌توانید برای اعضای اجرایی منتخب نیز دسترسی اختصاصی تعریف یا لغو کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBrown.copy(alpha = 0.78f)
                    )
                    if (teamForumAuthorizedUserIds.isEmpty()) {
                        Text(
                            text = "هیچ کاربر اجرایی خارج از نقش‌های مدیریتی به‌صورت اختصاصی اضافه نشده است.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    } else {
                        teamForumAuthorizedUserIds.sorted().forEach { uid ->
                            val label = managedUsers.firstOrNull { it.id == uid }?.name?.ifBlank { uid } ?: uid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$label ($uid)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { onUpdateTeamForumAccess(uid, false) },
                                    modifier = Modifier.testTag("admin_revoke_team_forum_$uid")
                                ) {
                                    Text("لغو دسترسی", color = ErrorRed)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = grantUserId,
                            onValueChange = { grantUserId = it },
                            label = { Text("شناسه کاربر اجرایی (User ID)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_team_forum_uid_input")
                        )
                        Button(
                            onClick = {
                                val clean = grantUserId.trim()
                                if (clean.isNotBlank()) {
                                    onUpdateTeamForumAccess(clean, true)
                                    grantUserId = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                            modifier = Modifier.testTag("admin_grant_team_forum_btn")
                        ) {
                            Text("اعطای دسترسی")
                        }
                    }
                }
            }
        }
    }

    // 2. Category Filter Bar (All / Team Forum / Management / Halls / 4 Clubs / 9 Houses / Groups)
    item(key = "oversight_filters") {
        val cats = listOf(
            "ALL" to "همه (${mergedRooms.size})",
            "TEAM_FORUM" to "تالار هم‌اندیشی MOK",
            "MANAGEMENT" to "تیم مدیریت",
            "HALL" to "تالارها (${mergedRooms.count { it.roomType.equals("HALL", true) }})",
            "CLUB" to "کلوب‌ها (${mergedRooms.count { it.roomType.equals("CLUB", true) }})",
            "HOUSE" to "خانه‌ها (${mergedRooms.count { it.roomType.equals("HOUSE", true) }})",
            "GROUP" to "گروه و خصوصی"
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth().testTag("admin_oversight_filter_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(cats, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = state.categoryFilter == key,
                    onClick = { state.categoryFilter = key },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("admin_oversight_filter_$key")
                )
            }
        }
    }

    // 3. Individual Room Management Cards
    items(filteredRooms, key = { "oversight_room_${it.id}" }) { room ->
        val isActive: Boolean = room.active && !moderationState.isRoomDisabled(room.id)
        val roomMsgs = chatMessages.filter { it.roomId == room.id }
        val roomBans = moderationState.bans.filter { it.roomId == room.id && (it.banned || it.muted) }
        val isExpanded = state.expandedRoomId == room.id
        val typeLabel = when (room.roomType.uppercase()) {
            "TEAM_FORUM" -> "تالار هم‌اندیشی MOK"
            "MANAGEMENT" -> "تیم مدیریت"
            "HALL" -> "تالار"
            "CLUB" -> "کلوب"
            "HOUSE" -> "خانه ساز"
            "DM", "DIRECT" -> "خصوصی"
            else -> "گروه"
        }

        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_room_card_${room.id}"),
            shape = RoundedCornerShape(16.dp),
            borderStroke = BorderStroke(
                width = 1.dp,
                color = if (!isActive) ErrorRed.copy(alpha = 0.65f) else DeepGold.copy(alpha = 0.45f)
            )
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = room.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$typeLabel • پیام‌ها: ${roomMsgs.size} • مسدودی: ${roomBans.size} • وضعیت: ${if (isActive) "فعال" else "غیرفعال"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) DeepGold else ErrorRed
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { checked -> onSetRoomActive(room.id, checked) },
                        modifier = Modifier.testTag("admin_room_toggle_${room.id}")
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { state.expandedRoomId = if (isExpanded) null else room.id },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_room_inspect_${room.id}")
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isExpanded) "بستن پیام‌ها" else "پیام‌ها (${roomMsgs.size})", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                    }
                    OutlinedButton(
                        onClick = { state.membersDialogRoom = room },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_room_members_${room.id}")
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اعضا (${room.memberIds.size})", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                    }
                    OutlinedButton(
                        onClick = { state.banDialogRoom = room },
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.7f)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_room_bans_${room.id}")
                    ) {
                        Icon(Icons.Default.Block, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسدود / سکوت (${roomBans.size})", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                    }
                    if (onOpenChatRoom != null) {
                        Button(
                            onClick = { onOpenChatRoom(room.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_room_enter_${room.id}")
                        ) {
                            Text("ورود به اتاق", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (isExpanded) {
                    if (roomMsgs.isEmpty()) {
                        Text(
                            text = "پیامی در این اتاق ثبت نشده است.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown.copy(alpha = 0.7f)
                        )
                    } else {
                        roomMsgs.takeLast(8).reversed().forEach { msg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CreamBg,
                                border = BorderStroke(0.7.dp, DeepGold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${msg.senderName} (${msg.messageType})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = msg.text.ifBlank { msg.attachmentName.ifBlank { "پیوست رسانه‌ای" } },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DarkBrown,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteMessage(room.id, msg.id) },
                                        modifier = Modifier.size(48.dp).testTag("admin_oversight_delete_msg_${msg.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف پیام", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 4. Reported Messages Queue
    if (chatReports.isNotEmpty()) {
        item(key = "oversight_reports_header") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.ReportProblem, contentDescription = null, tint = StageBurgundy)
                Text(
                    text = "گزارش‌های تخلف کاربران (${chatReports.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        items(chatReports, key = { "oversight_report_${it.id}" }) { report ->
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${report.reportedUserName} • اتاق: ${report.roomId} • وضعیت: ${report.status}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StageBurgundy,
                        fontWeight = FontWeight.Bold
                    )
                    Text("دلیل: ${report.reason}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onUpdateReportStatus(report.id, "RESOLVED") }) {
                            Text("تأیید و رسیدگی")
                        }
                        OutlinedButton(onClick = { onUpdateReportStatus(report.id, "DISMISSED") }) {
                            Text("رد گزارش")
                        }
                    }
                }
            }
        }
    }

    // 5. Moderation Audit Logs
    item(key = "oversight_audit_logs") {
        val moderationEntries: List<String> = buildList {
            moderationState.bans.filter { it.banned || it.muted }.forEach { b ->
                val kind = if (b.banned) "مسدود" else "سکوت"
                add("$kind کاربر ${b.userName.ifBlank { b.userId }} در اتاق ${b.roomId}${if (b.reason.isNotBlank()) " (${b.reason})" else ""}")
            }
            moderationState.disabledRoomIds.forEach { rid ->
                add("غیرفعال‌سازی اتاق $rid")
            }
            auditLogs.take(8).forEach { log ->
                add("${log.actionType} • ${log.actorUsername}: ${log.summary.ifBlank { log.targetId }}")
            }
        }
        BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("admin_moderation_audit_card")) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.History, contentDescription = null, tint = DeepGold)
                    Text(
                        text = "گزارش ممیزی اقدامات مدیریتی (${moderationEntries.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (moderationEntries.isEmpty()) {
                    Text(
                        text = "هنوز اقدام مدیریتی (مسدودسازی، غیرفعال‌سازی اتاق یا حذف پیام) ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.72f)
                    )
                } else {
                    moderationEntries.take(12).forEach { entry ->
                        Text("• $entry", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminChatOversightDialogs(
    state: AdminChatOversightUiState,
    managedUsers: List<AppUser>,
    moderationState: ChatModerationState,
    onSetUserBan: (roomId: String, userId: String, userName: String, actionType: String, reason: String) -> Unit,
    onManageMembers: (roomId: String, addUserId: String, removeUserId: String) -> Unit
) {
    state.banDialogRoom?.let { room ->
        var targetUserId by remember(room.id) { mutableStateOf("") }
        var targetUserName by remember(room.id) { mutableStateOf("") }
        var actionType by remember(room.id) { mutableStateOf("BAN") }
        var reason by remember(room.id) { mutableStateOf("") }
        val currentRoomBans = moderationState.bans.filter { it.roomId == room.id && (it.banned || it.muted) }

        AlertDialog(
            onDismissRequest = { state.banDialogRoom = null },
            containerColor = WarmWhite,
            title = { Text("مسدودی و سکوت کاربران در «${room.title}»", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentRoomBans.isNotEmpty()) {
                        Text("محدودیت‌های فعال:", style = MaterialTheme.typography.labelMedium, color = StageBurgundy, fontWeight = FontWeight.Bold)
                        currentRoomBans.forEach { ban ->
                            val banKindLabel = when {
                                ban.banned -> "مسدود"
                                ban.muted -> "سکوت"
                                else -> "فعال"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${ban.userName.ifBlank { ban.userId }} ($banKindLabel)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    onSetUserBan(room.id, ban.userId, ban.userName, "UNBAN", "رفع محدودیت")
                                }) {
                                    Text("رفع مسدودی", color = TraditionalJade)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = actionType == "BAN", onClick = { actionType = "BAN" }, label = { Text("مسدود کامل (Ban)") })
                        FilterChip(selected = actionType == "MUTE", onClick = { actionType = "MUTE" }, label = { Text("سکوت (Mute)") })
                    }
                    OutlinedTextField(
                        value = targetUserId,
                        onValueChange = { targetUserId = it },
                        label = { Text("شناسه کاربر (User ID)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetUserName,
                        onValueChange = { targetUserName = it },
                        label = { Text("نام نمایشی کاربر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("دلیل اعمال محدودیت") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (targetUserId.isNotBlank()) {
                            onSetUserBan(room.id, targetUserId.trim(), targetUserName.trim().ifBlank { targetUserId.trim() }, actionType, reason.trim())
                            state.banDialogRoom = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite)
                ) { Text("اعمال محدودیت") }
            },
            dismissButton = {
                TextButton(onClick = { state.banDialogRoom = null }) { Text("بستن", color = DeepGold) }
            }
        )
    }

    state.membersDialogRoom?.let { room ->
        var newMemberId by remember(room.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { state.membersDialogRoom = null },
            containerColor = WarmWhite,
            title = { Text("مدیریت اعضای «${room.title}»", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (room.memberIds.isEmpty()) {
                        Text("این اتاق عمومی است یا عضو اختصاصی ندارد.", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    } else {
                        room.memberIds.take(10).forEach { uid ->
                            val label = managedUsers.firstOrNull { it.id == uid }?.name?.ifBlank { uid } ?: uid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = DarkBrown, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onManageMembers(room.id, "", uid) }) {
                                    Text("حذف", color = ErrorRed)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newMemberId,
                        onValueChange = { newMemberId = it },
                        label = { Text("شناسه کاربر برای دعوت / افزودن") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newMemberId.isNotBlank()) {
                            onManageMembers(room.id, newMemberId.trim(), "")
                            newMemberId = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                ) { Text("افزودن عضو") }
            },
            dismissButton = {
                TextButton(onClick = { state.membersDialogRoom = null }) { Text("بستن", color = DeepGold) }
            }
        )
    }
}
