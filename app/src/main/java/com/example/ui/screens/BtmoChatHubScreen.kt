package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AccessCheckResult
import com.example.data.model.AppUser
import com.example.data.model.BlockedUser
import com.example.data.model.ChatMessage
import com.example.data.model.ChatModerationState
import com.example.data.model.ChatRoom
import com.example.data.model.ChatUploadState
import com.example.data.model.GroupProductionRequest
import com.example.data.model.MokAccessPolicy
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MessageReactionsRow
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.VoiceMessagePlayerRow
import com.example.ui.components.VoiceMessageRecorderBar
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import java.io.InputStream
import kotlinx.coroutines.delay

/**
 * Internal Communication Space & Group Production Hub:
 * 1. Mandatory 7-Rule Acceptance Gate before reading/posting
 * 2. House/Club Chatrooms, Custom Groups, Direct 1-to-1 DM
 * 3. Supports Text, Photo Picker Images (zero storage permission), Audio/Video/Work links
 * 4. Violation Reporting & User Blocking
 * 5. Supervised Group Production Form under approved Organizations
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BtmoChatHubScreen(
    portalSession: PortalAuthSession,
    chatRooms: List<ChatRoom>,
    chatMessages: List<ChatMessage>,
    blockedUsers: List<BlockedUser>,
    organizations: List<OrganizationItem>,
    groupProductions: List<GroupProductionRequest>,
    initialRoomId: String = "",
    onOpenAuth: () -> Unit,
    onAcceptChatRules: () -> Unit,
    onCreateRoom: (title: String, roomType: String, scopeKey: String) -> Unit,
    onPostMessage: (roomId: String, messageType: String, text: String, attachmentUrl: String) -> Unit,
    onReportViolation: (roomId: String, messageId: String, reportedUserId: String, reportedUserName: String, reason: String) -> Unit,
    onBlockUser: (targetUserId: String, targetUserName: String) -> Unit,
    onSubmitGroupProduction: (
        title: String,
        membersSummary: String,
        organizationId: String,
        organizationTitle: String,
        activityType: String,
        genre: String,
        neededInstruments: String,
        projectDetails: String,
        rehearsalVenue: String
    ) -> Unit,
    chatUploadState: ChatUploadState = ChatUploadState.Idle,
    managedUsers: List<AppUser> = emptyList(),
    onCreateRoomExtended: ((title: String, roomType: String, scopeKey: String, memberIds: List<String>, description: String) -> Unit)? = null,
    onPostMessageExtended: ((roomId: String, messageType: String, text: String, attachmentUrl: String, replyToId: String, replyPreview: String, attachmentName: String, attachmentSizeBytes: Long, attachmentMime: String) -> Unit)? = null,
    onManageMembers: (roomId: String, addUserId: String, removeUserId: String) -> Unit = { _, _, _ -> },
    onUploadFile: (roomId: String, fileName: String, sizeBytes: Long, mimeType: String, openStream: () -> InputStream?) -> Unit = { _, _, _, _, _ -> },
    onCancelUpload: () -> Unit = {},
    onClearUpload: () -> Unit = {},
    onMarkRoomRead: (roomId: String) -> Unit = {},
    onCheckSubscribedChatAccess: ((ChatRoom) -> AccessCheckResult)? = null,
    onOpenSubscriptionSpace: (ChatRoom) -> Unit = {},
    chatModerationState: ChatModerationState = ChatModerationState(),
    onlinePresenceUsers: List<OnlinePresenceUser> = emptyList(),
    onToggleReaction: (roomId: String, messageId: String, emoji: String) -> Unit = { _, _, _ -> },
    onAdminDeleteMessage: (roomId: String, messageId: String) -> Unit = { _, _ -> },
    onUploadMediaBytes: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, fallbackDataUri: String, onComplete: (String) -> Unit) -> Unit)? = null,
    onPostVoiceMessage: ((roomId: String, audioUrl: String, fileName: String, sizeBytes: Long, durationSec: Int) -> Unit)? = null,
    teamForumAuthorizedUserIds: Set<String> = emptySet(),
    chatRoomHasMore: Map<String, Boolean> = emptyMap(),
    onUpdateTeamForumAccess: ((userId: String, grant: Boolean) -> Unit)? = null,
    onRefreshRoomMessages: ((roomId: String) -> Unit)? = null,
    onLoadOlderMessages: ((roomId: String, beforeId: String) -> Unit)? = null,
    onOpenMemberProfile: ((identifier: String, displayName: String, username: String, avatarUrl: String, roleLabel: String) -> Unit)? = null
) {
    val canonicalInitialRoomId = remember(initialRoomId) {
        if (initialRoomId == SeedData.MANAGEMENT_CHAT_ROOM_ID) SeedData.TEAM_FORUM_ROOM_ID else initialRoomId
    }
    val isFocusedManagementHall = remember(canonicalInitialRoomId) {
        canonicalInitialRoomId == SeedData.TEAM_FORUM_ROOM_ID
    }
    val canAccessTeamForum = remember(portalSession, teamForumAuthorizedUserIds) {
        MokAccessPolicy.canAccessTeamForum(portalSession, teamForumAuthorizedUserIds) is AccessCheckResult.Allowed
    }
    if (!portalSession.authenticated) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = DeepGold)
                    Text("فضای داخلی گفتگو ویژه اعضا", style = MaterialTheme.typography.titleLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                    Text("برای حضور در اتاق‌های گفتگوی خانه‌های ساز، کلوب‌ها و ثبت پروژه گروهی ابتدا وارد حساب کاربری خود شوید.", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    LuxuryGoldButton(onClick = onOpenAuth, darkStyle = true, modifier = Modifier.fillMaxWidth()) {
                        Text("ورود / ثبت‌نام کاربر", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    // Mandatory 7-Rule Acceptance Gate (authorized team members entering the private Team Forum directly are exempt)
    val bypassRulesForTeamForum = isFocusedManagementHall && canAccessTeamForum
    if (!portalSession.chatRulesAccepted && !portalSession.isAdminSession && !bypassRulesForTeamForum) {
        var rulesChecked by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
                .testTag("chat_rules_gate_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BetmoSectionHeroCard(
                accentColor = StageBurgundy,
                backgroundImageRes = R.drawable.img_btmo_lobby
            ) {
                BetmoAccentBadge(text = "تعهد اخلاقی و هنری جامعه MOK", accentColor = StageBurgundy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = GoldLight)
                    Text("منشور ۷گانه فضای گفتگوی MOK", style = MaterialTheme.typography.titleLarge, color = GoldLight, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "پیش از ورود به اتاق‌های گفتگو، پیام‌های خصوصی و هماهنگی تولید آثار، پذیرش قوانین ۷گانه زیر الزامی است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmWhite.copy(alpha = 0.90f)
                )
            }

            MusicalRhythmDivider(accentColor = StageBurgundy)

            BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeedData.chatRules7.forEach { rule ->
                        Text(rule, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(
                    checked = rulesChecked,
                    onCheckedChange = { rulesChecked = it },
                    modifier = Modifier.testTag("chat_rules_checkbox")
                )
                Text("تمامی قوانین ۷گانه را مطالعه کرده و متعهد به رعایت آن هستم.", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
            }

            LuxuryGoldButton(
                onClick = onAcceptChatRules,
                enabled = rulesChecked,
                darkStyle = true,
                modifier = Modifier.fillMaxWidth().testTag("accept_chat_rules_btn")
            ) {
                Text("پذیرش قوانین و ورود به گفتگو", fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val allRooms = remember(chatRooms, canAccessTeamForum) {
        val base = chatRooms.ifEmpty { SeedData.defaultChatRooms }.toMutableList()
        if (canAccessTeamForum && base.none { it.id == SeedData.TEAM_FORUM_ROOM_ID || it.roomType.equals("TEAM_FORUM", ignoreCase = true) }) {
            SeedData.defaultChatRooms.firstOrNull { it.id == SeedData.TEAM_FORUM_ROOM_ID }?.let { base.add(0, it) }
        }
        base.filter { room ->
            val isLegacyManagement = room.id == SeedData.MANAGEMENT_CHAT_ROOM_ID || room.roomType.equals("MANAGEMENT", ignoreCase = true)
            val isTeamForum = room.roomType.equals("TEAM_FORUM", ignoreCase = true) || room.id == SeedData.TEAM_FORUM_ROOM_ID
            !isLegacyManagement && (!isTeamForum || canAccessTeamForum)
        }
    }
    var roomCategoryFilter by remember(canonicalInitialRoomId, canAccessTeamForum) {
        mutableStateOf(
            when {
                canonicalInitialRoomId == SeedData.TEAM_FORUM_ROOM_ID && canAccessTeamForum -> "TEAM_FORUM"
                canonicalInitialRoomId.startsWith("room_hall_") -> "HALL"
                else -> "ALL"
            }
        )
    }
    var roomSearchQuery by remember { mutableStateOf("") }
    var activeRoomId by remember(canonicalInitialRoomId, allRooms, canAccessTeamForum) {
        mutableStateOf(
            when {
                isFocusedManagementHall && canAccessTeamForum -> SeedData.TEAM_FORUM_ROOM_ID
                isFocusedManagementHall && !canAccessTeamForum -> ""
                canonicalInitialRoomId.isNotBlank() && allRooms.any { it.id == canonicalInitialRoomId } -> canonicalInitialRoomId
                else -> allRooms.firstOrNull()?.id.orEmpty()
            }
        )
    }
    val activeRoom = remember(allRooms, activeRoomId, isFocusedManagementHall, canAccessTeamForum) {
        allRooms.firstOrNull { it.id == activeRoomId } ?: if (isFocusedManagementHall && canAccessTeamForum) {
            ChatRoom(
                id = SeedData.TEAM_FORUM_ROOM_ID,
                title = "تالار هم‌اندیشی و مدیریت موک",
                roomType = "TEAM_FORUM",
                scopeKey = "mok_team_forum"
            )
        } else null
    }
    val filteredRooms = remember(allRooms, roomSearchQuery, roomCategoryFilter) {
        val byCat = when (roomCategoryFilter) {
            "TEAM_FORUM" -> allRooms.filter {
                it.roomType.equals("TEAM_FORUM", ignoreCase = true) || it.id == SeedData.TEAM_FORUM_ROOM_ID
            }
            "HALL" -> allRooms.filter { it.roomType.equals("HALL", ignoreCase = true) }
            "CLUB" -> allRooms.filter { it.roomType.equals("CLUB", ignoreCase = true) }
            "HOUSE" -> allRooms.filter { it.roomType.equals("HOUSE", ignoreCase = true) }
            "GROUP" -> allRooms.filter { it.roomType.uppercase() in setOf("GROUP", "DM", "DIRECT") }
            else -> allRooms
        }
        val q = roomSearchQuery.trim()
        if (q.isBlank()) byCat
        else byCat.filter { it.title.contains(q, ignoreCase = true) || it.roomType.contains(q, ignoreCase = true) }
    }
    val activeRoomOnlineUsers = remember(onlinePresenceUsers, activeRoomId) {
        onlinePresenceUsers.filter { it.roomId == activeRoomId || it.roomId.isBlank() }
    }
    val activeRoomDisabled = remember(activeRoom, chatModerationState) {
        activeRoom != null && (
            !activeRoom.active ||
                chatModerationState.isRoomDisabled(activeRoom.id)
            )
    }
    val activeUserBan = remember(chatModerationState, activeRoomId, portalSession.userId) {
        chatModerationState.banFor(activeRoomId, portalSession.userId)?.takeIf { it.banned || it.muted }
    }

    var messageType by remember { mutableStateOf("TEXT") }
    var messageText by remember { mutableStateOf("") }
    var attachmentUrl by remember { mutableStateOf("") }
    var attachmentName by remember { mutableStateOf("") }
    var attachmentSizeBytes by remember { mutableStateOf(0L) }
    var attachmentMime by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showTeamForumAccessDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var playingVideoTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty().ifBlank { "image/jpeg" }
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty() && bytes.size <= 3_500_000 && onUploadMediaBytes != null) {
                onUploadMediaBytes("chat", "photo_${System.currentTimeMillis()}.jpg", bytes, mime, uri.toString()) { url ->
                    attachmentUrl = url
                    attachmentName = "تصویر پیوست"
                    attachmentSizeBytes = bytes.size.toLong()
                    attachmentMime = mime
                    messageType = "IMAGE"
                }
            } else {
                attachmentUrl = uri.toString()
                attachmentName = "تصویر پیوست"
                attachmentMime = mime
                messageType = "IMAGE"
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty().ifBlank { "video/mp4" }
            attachmentUrl = uri.toString()
            attachmentName = "ویدئو پیوست"
            attachmentMime = mime
            messageType = "VIDEO_LINK"
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty() && bytes.size <= 8_000_000 && onUploadMediaBytes != null) {
                onUploadMediaBytes("chat", "video_${System.currentTimeMillis()}.mp4", bytes, mime, uri.toString()) { url ->
                    attachmentUrl = url
                    attachmentSizeBytes = bytes.size.toLong()
                }
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "attachment.bin"
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty().ifBlank { "attachment.bin" }
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            val mimeType = context.contentResolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
            onUploadFile(activeRoomId, displayName, sizeBytes, mimeType) {
                context.contentResolver.openInputStream(uri)
            }
        }
    }

    LaunchedEffect(chatUploadState) {
        if (chatUploadState is ChatUploadState.Ready) {
            attachmentUrl = chatUploadState.url
            attachmentName = chatUploadState.fileName
            attachmentSizeBytes = chatUploadState.sizeBytes
            attachmentMime = chatUploadState.mimeType
            messageType = when {
                chatUploadState.mimeType.startsWith("image/") -> "IMAGE"
                chatUploadState.mimeType.startsWith("audio/") -> "AUDIO_LINK"
                else -> "WORK_SHARE"
            }
        }
    }

    val blockedIds = remember(blockedUsers) {
        blockedUsers.map { it.blockedUserId }.filter { it.isNotBlank() }.toSet()
    }
    val blockedUsernames = remember(blockedUsers) {
        blockedUsers.map { it.blockedUsername.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
    }
    val roomMessages = remember(chatMessages, activeRoomId, blockedIds, blockedUsernames) {
        chatMessages.filter { msg ->
            msg.roomId == activeRoomId &&
                (msg.senderId.isBlank() || msg.senderId !in blockedIds) &&
                (msg.senderUsername.isBlank() || msg.senderUsername.trim().lowercase() !in blockedUsernames)
        }
    }

    LaunchedEffect(activeRoomId, roomMessages.size) {
        if (activeRoomId.isNotBlank() && roomMessages.isNotEmpty()) {
            onMarkRoomRead(activeRoomId)
        }
    }

    LaunchedEffect(activeRoomId, onRefreshRoomMessages) {
        if (activeRoomId.isNotBlank() && onRefreshRoomMessages != null) {
            while (true) {
                onRefreshRoomMessages(activeRoomId)
                delay(6_000L)
            }
        }
    }

    if (isFocusedManagementHall && !canAccessTeamForum) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .padding(24.dp)
                .testTag("management_hall_access_denied_card"),
            contentAlignment = Alignment.Center
        ) {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(22.dp), borderStroke = BorderStroke(1.3.dp, StageBurgundy)) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(36.dp))
                    Text(
                        text = "دسترسی محدود به اعضای مجاز مدیریت",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تالار هم‌اندیشی و مدیریت موک فقط برای مالک و اعضای مجاز تیم مدیریت قابل مشاهده و استفاده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkBrown
                    )
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(WarmWhite)) {
        if (!isFocusedManagementHall) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = LuxuryBlack,
                contentColor = GoldLight
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("اتاق‌های گفتگو و پیام خصوصی", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("chat_hub_tab_rooms")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("تولید آثار گروهی", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("chat_hub_tab_productions")
                )
            }
        }

        if (selectedTab == 0 || isFocusedManagementHall) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isFocusedManagementHall) {
                    OutlinedTextField(
                        value = roomSearchQuery,
                        onValueChange = { roomSearchQuery = it },
                        placeholder = { Text("جستجو در اتاق‌ها و گفتگوها...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجوی اتاق") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("chat_room_search_input")
                    )

                    val categoryOptions = buildList {
                        add("ALL" to "همه")
                        if (canAccessTeamForum) {
                            add("TEAM_FORUM" to "تالار هم‌اندیشی و مدیریت")
                        }
                        add("HALL" to "تالارها")
                        add("CLUB" to "کلوب‌ها (۴)")
                        add("HOUSE" to "خانه‌ها (۹)")
                        add("GROUP" to "گروه/خصوصی")
                    }
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("chat_room_category_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(categoryOptions, key = { it.first }) { (key, label) ->
                            FilterChip(
                                selected = roomCategoryFilter == key,
                                onClick = { roomCategoryFilter = key },
                                label = {
                                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                },
                                modifier = Modifier.testTag("chat_cat_chip_$key")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredRooms, key = { it.id }) { room ->
                                val unreadCount = chatMessages.count {
                                    it.roomId == room.id &&
                                        !it.isMine &&
                                        it.senderId != portalSession.userId &&
                                        portalSession.userId !in it.readBy
                                }
                                val typeLabelFa = when (room.roomType.uppercase()) {
                                    "TEAM_FORUM" -> "مدیریت"
                                    "HALL" -> "تالار"
                                    "CLUB" -> "کلوب"
                                    "HOUSE" -> "خانه"
                                    "DM", "DIRECT" -> "خصوصی"
                                    else -> "گروه"
                                }
                                FilterChip(
                                    selected = room.id == activeRoomId,
                                    onClick = { activeRoomId = room.id },
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (room.roomType.equals("TEAM_FORUM", ignoreCase = true)) {
                                                Icon(Icons.Default.Shield, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(14.dp))
                                            }
                                            Text(
                                                if (room.roomType.equals("TEAM_FORUM", ignoreCase = true)) room.title
                                                else "${room.title} ($typeLabelFa)",
                                                maxLines = 1
                                            )
                                            if (unreadCount > 0) {
                                                Badge(containerColor = GoldAccent, contentColor = LuxuryBlack) {
                                                    Text(unreadCount.coerceAtMost(99).toString())
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("chat_room_chip_${room.id}")
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        val isTeamForumActive = activeRoom?.id == SeedData.TEAM_FORUM_ROOM_ID || activeRoom?.roomType.equals("TEAM_FORUM", ignoreCase = true)
                        if (isTeamForumActive && portalSession.role == UserRole.OWNER && onUpdateTeamForumAccess != null) {
                            IconButton(
                                onClick = { showTeamForumAccessDialog = true },
                                modifier = Modifier.size(48.dp).testTag("team_forum_access_manage_btn")
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = "مدیریت دسترسی اعضای تالار MOK", tint = StageBurgundy)
                            }
                        } else if (activeRoom != null && activeRoom.roomType.uppercase() in setOf("GROUP", "DM", "DIRECT")) {
                            IconButton(
                                onClick = { showMembersDialog = true },
                                modifier = Modifier.size(48.dp).testTag("chat_room_members_btn")
                            ) {
                                Icon(Icons.Default.People, contentDescription = "اعضای اتاق", tint = DeepGold)
                            }
                        }
                        OutlinedButton(
                            onClick = { showCreateRoomDialog = true },
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.height(48.dp).testTag("create_chat_room_btn")
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, tint = DeepGold)
                            Spacer(Modifier.width(4.dp))
                            Text("گروه / خصوصی", color = DarkBrown)
                        }
                    }
                }

                // Single Clean Room Header & Online Member Count
                if (activeRoom != null) {
                    val isTeamForumRoom = activeRoom.id == SeedData.TEAM_FORUM_ROOM_ID || activeRoom.roomType.equals("TEAM_FORUM", ignoreCase = true)
                    Surface(
                        color = if (isTeamForumRoom) StageBurgundy.copy(alpha = 0.09f) else CreamBg,
                        border = BorderStroke(0.8.dp, if (isTeamForumRoom) StageBurgundy.copy(alpha = 0.55f) else DeepGold.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("chat_room_status_strip"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isTeamForumRoom) "تالار هم‌اندیشی و مدیریت موک" else activeRoom.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).testTag("chat_active_room_title")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (activeRoomOnlineUsers.isNotEmpty()) {
                                        "آنلاین: ${activeRoomOnlineUsers.size} نفر"
                                    } else {
                                        "آنلاین: ۱ نفر"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("chat_online_members_count")
                                )
                                if (isFocusedManagementHall && portalSession.role == UserRole.OWNER && onUpdateTeamForumAccess != null) {
                                    IconButton(
                                        onClick = { showTeamForumAccessDialog = true },
                                        modifier = Modifier.size(48.dp).testTag("team_forum_access_manage_btn")
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = "مدیریت دسترسی اعضای تالار موک", tint = StageBurgundy)
                                    }
                                }
                            }
                        }
                    }
                }

                val activeRoomAccess = when {
                    activeRoomId == SeedData.TEAM_FORUM_ROOM_ID || activeRoom?.roomType.equals("TEAM_FORUM", ignoreCase = true) ->
                        MokAccessPolicy.canAccessTeamForum(portalSession, teamForumAuthorizedUserIds)
                    activeRoom != null && activeRoom.roomType.uppercase() in setOf("HOUSE", "CLUB") && onCheckSubscribedChatAccess != null ->
                        onCheckSubscribedChatAccess(activeRoom)
                    activeRoom != null ->
                        MokAccessPolicy.canAccessClubChat(portalSession, activeRoom.roomType)
                    else -> AccessCheckResult.Allowed
                }

                if (activeRoomAccess is AccessCheckResult.Denied) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(CreamBg)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_chat_angels_lock_card"),
                            shape = RoundedCornerShape(20.dp),
                            borderStroke = BorderStroke(1.5.dp, GoldAccent)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(36.dp))
                                Text(
                                    text = if (activeRoomAccess.isAtlasUser) {
                                        "محدودیت دسترسی اطلس هنرمندان"
                                    } else {
                                        "تأیید عضویت در ${activeRoom?.title.orEmpty()} مورد نیاز است"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = activeRoomAccess.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkBrown
                                )
                                if (!activeRoomAccess.isAtlasUser && activeRoom != null && activeRoom.roomType.uppercase() in setOf("HOUSE", "CLUB")) {
                                    LuxuryGoldButton(
                                        onClick = { onOpenSubscriptionSpace(activeRoom) },
                                        darkStyle = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("chat_subscribe_space_btn")
                                    ) {
                                        Text("مشاهده صفحه و درخواست عضویت", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().background(CreamBg).testTag("chat_messages_list"),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (chatRoomHasMore[activeRoomId] == true && roomMessages.isNotEmpty() && onLoadOlderMessages != null) {
                            item(key = "load_older_messages_$activeRoomId") {
                                OutlinedButton(
                                    onClick = { onLoadOlderMessages(activeRoomId, roomMessages.first().id) },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.fillMaxWidth().testTag("chat_load_older_messages_btn")
                                ) {
                                    Text("بارگذاری پیام‌های قدیمی‌تر", color = DarkBrown, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (roomMessages.isEmpty()) {
                            item {
                                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                                    Text(
                                        text = if (activeRoomId == SeedData.TEAM_FORUM_ROOM_ID) {
                                            "هنوز پیامی در تالار هم‌اندیشی و مدیریت MOK ثبت نشده است. نخستین پیام، یادداشت صوتی یا فایل هماهنگی تیم را ارسال کنید."
                                        } else {
                                            "هنوز پیامی در این اتاق ثبت نشده است. اولین پیام تخصصی، نمونه صوت یا تصویر تمرین را ارسال کنید."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkBrown,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    items(roomMessages, key = { it.id }) { msg ->
                        val isMine = msg.isMine || (portalSession.userId.isNotBlank() && msg.senderId == portalSession.userId)
                        val senderRoleBadge = formatChatSenderRoleLabel(msg.senderRole)
                        val resolvedAvatar = msg.senderAvatarUrl.ifBlank {
                            if (isMine) portalSession.resolvedAvatarUrl
                            else onlinePresenceUsers.firstOrNull {
                                (it.publicUsername.isNotBlank() && it.publicUsername.equals(msg.senderUsername, ignoreCase = true)) ||
                                    (it.userId.isNotBlank() && it.userId == msg.senderId)
                            }?.avatarUrl.orEmpty()
                        }
                        val profileIdentifier = msg.senderId.ifBlank { msg.senderUsername }
                        val openSenderProfile = {
                            if (onOpenMemberProfile != null && (profileIdentifier.isNotBlank() || msg.senderName.isNotBlank())) {
                                onOpenMemberProfile(
                                    profileIdentifier,
                                    msg.senderName,
                                    msg.senderUsername,
                                    resolvedAvatar,
                                    senderRoleBadge
                                )
                            }
                        }
                        BetmoLuxuryGlassCard(
                            modifier = Modifier.fillMaxWidth().testTag("chat_msg_card_${msg.id}"),
                            shape = RoundedCornerShape(16.dp),
                            borderStroke = BorderStroke(1.dp, if (isMine) GoldAccent else DeepGold.copy(alpha = 0.25f))
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(MokDeepNavy)
                                            .clickable(enabled = onOpenMemberProfile != null) { openSenderProfile() }
                                            .testTag("chat_msg_avatar_${msg.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ProfileAvatarImage(
                                            avatarUrl = resolvedAvatar,
                                            modifier = Modifier.fillMaxSize(),
                                            applyDefaultTag = false
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = msg.senderName.ifBlank { "عضو موک" },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clickable(enabled = onOpenMemberProfile != null) { openSenderProfile() }
                                                    .testTag("chat_msg_sender_${msg.id}")
                                            )
                                            if (msg.senderUsername.isNotBlank()) {
                                                Text(
                                                    text = "@${msg.senderUsername.removePrefix("@")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DeepGold,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier
                                                        .clickable(enabled = onOpenMemberProfile != null) { openSenderProfile() }
                                                        .testTag("chat_msg_username_${msg.id}")
                                                )
                                            }
                                            if (senderRoleBadge.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = StageBurgundy.copy(alpha = 0.12f),
                                                    border = BorderStroke(0.6.dp, StageBurgundy.copy(alpha = 0.4f))
                                                ) {
                                                    Text(
                                                        text = senderRoleBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = StageBurgundy,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (msg.createdAtText.isNotBlank() || isMine) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (msg.createdAtText.isNotBlank()) {
                                                    Text(msg.createdAtText, style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.65f))
                                                }
                                                if (isMine) {
                                                    val seen = msg.isReadByOthers || msg.readBy.size > 1
                                                    val statusLabel = if (seen) "خوانده‌شده" else "تحویل‌شده"
                                                    Icon(
                                                        imageVector = Icons.Default.DoneAll,
                                                        contentDescription = statusLabel,
                                                        tint = if (seen) TraditionalJade else DarkBrown.copy(alpha = 0.45f),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = statusLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (seen) TraditionalJade else DarkBrown.copy(alpha = 0.55f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        TextButton(
                                            onClick = { replyTarget = msg },
                                            modifier = Modifier.testTag("reply_msg_${msg.id}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "پاسخ", tint = DeepGold, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(2.dp))
                                            Text("پاسخ", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                        }
                                        if (portalSession.isAdminOrOwner) {
                                            IconButton(
                                                onClick = { onAdminDeleteMessage(msg.roomId, msg.id) },
                                                modifier = Modifier.size(40.dp).testTag("admin_delete_msg_${msg.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "حذف پیام توسط مدیریت",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (!isMine) {
                                            val blockKey = msg.senderId.ifBlank { msg.senderUsername }
                                            TextButton(
                                                onClick = { reportTarget = msg },
                                                modifier = Modifier.testTag("report_msg_${msg.id}")
                                            ) {
                                                Icon(Icons.Default.Flag, contentDescription = "گزارش تخلف", tint = MaterialTheme.colorScheme.error)
                                                Spacer(Modifier.width(2.dp))
                                                Text("گزارش", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                            }
                                            if (blockKey.isNotBlank()) {
                                                TextButton(
                                                    onClick = { onBlockUser(blockKey, msg.senderName) },
                                                    modifier = Modifier.testTag("block_user_${blockKey}")
                                                ) {
                                                    Icon(Icons.Default.Block, contentDescription = "مسدودسازی", tint = DarkBrown)
                                                    Spacer(Modifier.width(2.dp))
                                                    Text("مسدود", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (msg.replyPreview.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = GoldLight.copy(alpha = 0.24f),
                                        border = BorderStroke(0.8.dp, DeepGold.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "در پاسخ به: ${msg.replyPreview}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkBrown,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                if (msg.text.isNotBlank()) {
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                                }
                                if (msg.attachmentUrl.isNotBlank()) {
                                    when {
                                        msg.messageType.equals("IMAGE", ignoreCase = true) -> {
                                            AsyncImage(
                                                model = msg.attachmentUrl,
                                                contentDescription = msg.attachmentName.ifBlank { "تصویر ضمیمه‌شده در گفتگو" },
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(170.dp)
                                            )
                                        }
                                        msg.messageType.uppercase() in setOf("VOICE", "AUDIO", "AUDIO_LINK") -> {
                                            VoiceMessagePlayerRow(
                                                audioUrl = msg.attachmentUrl,
                                                durationSec = msg.durationSec,
                                                title = msg.attachmentName.ifBlank { "پیام صوتی" },
                                                authToken = portalSession.token
                                            )
                                        }
                                        msg.messageType.uppercase() in setOf("VIDEO", "VIDEO_LINK") -> {
                                            Surface(
                                                onClick = {
                                                    playingVideoTarget = (msg.attachmentName.ifBlank { "ویدئو ارسالی" }) to msg.attachmentUrl
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = LuxuryBlack,
                                                border = BorderStroke(1.dp, GoldAccent),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("play_chat_video_${msg.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(Icons.Default.PlayCircle, contentDescription = "پخش ویدئو", tint = GoldAccent, modifier = Modifier.size(30.dp))
                                                    Column(Modifier.weight(1f)) {
                                                        Text(
                                                            text = msg.attachmentName.ifBlank { "پخش ویدئو پیوست‌شده" },
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = GoldLight,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "برای پخش ویدئو لمس کنید",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = WarmWhite.copy(alpha = 0.8f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        else -> {
                                            val attachTitle = msg.attachmentName.ifBlank { msg.attachmentUrl }
                                            val sizeInfo = if (msg.attachmentSizeBytes > 0L) " (${formatChatFileSize(msg.attachmentSizeBytes)})" else ""
                                            Text(
                                                text = "پیوست (${msg.messageType}): $attachTitle$sizeInfo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeepGold
                                            )
                                        }
                                    }
                                }
                                MessageReactionsRow(
                                    messageId = msg.id,
                                    reactions = msg.reactions,
                                    currentUserId = portalSession.userId,
                                    onToggleReaction = { emoji ->
                                        onToggleReaction(msg.roomId, msg.id, emoji)
                                    }
                                )
                            }
                        }
                    }
                    }

                    // Composer Box
                    Surface(
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        replyTarget?.let { target ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldLight.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "پاسخ به ${target.senderName}: ${target.text.ifBlank { target.attachmentName.ifBlank { target.messageType } }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "لغو پاسخ", tint = DarkBrown)
                                    }
                                }
                            }
                        }

                        when (chatUploadState) {
                            is ChatUploadState.Uploading -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CreamBg,
                                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth().testTag("chat_upload_progress")
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "در حال بارگذاری ${chatUploadState.fileName} (${formatChatFileSize(chatUploadState.sizeBytes)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkBrown,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = onCancelUpload) {
                                                Text("لغو", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { chatUploadState.progress },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = DeepGold
                                        )
                                    }
                                }
                            }
                            is ChatUploadState.Ready -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TraditionalJade.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, TraditionalJade),
                                    modifier = Modifier.fillMaxWidth().testTag("chat_upload_ready")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "آماده ارسال: ${chatUploadState.fileName} (${formatChatFileSize(chatUploadState.sizeBytes)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TraditionalJade,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = {
                                            onClearUpload()
                                            attachmentUrl = ""
                                            attachmentName = ""
                                            attachmentSizeBytes = 0L
                                            attachmentMime = ""
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "حذف فایل پیوست", tint = DarkBrown)
                                        }
                                    }
                                }
                            }
                            is ChatUploadState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth().testTag("chat_upload_error")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = chatUploadState.message,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = onClearUpload) { Text("بستن") }
                                    }
                                }
                            }
                            ChatUploadState.Idle -> Unit
                        }

                        if (activeRoomDisabled && !portalSession.canAccessManagementChat) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth().testTag("chat_room_disabled_banner")
                            ) {
                                Text(
                                    text = "این اتاق گفتگو توسط مدیریت موقتاً غیرفعال شده است.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else if (activeUserBan != null && !portalSession.canAccessManagementChat) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth().testTag("chat_user_banned_banner")
                            ) {
                                Text(
                                    text = if (activeUserBan.muted && !activeUserBan.banned) {
                                        "ارسال پیام شما در این اتاق توسط مدیریت محدود (سکوت) شده است."
                                    } else {
                                        "دسترسی شما به این اتاق توسط مدیریت مسدود شده است."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else {
                        VoiceMessageRecorderBar(
                            enabled = activeRoomId.isNotBlank(),
                            onVoiceRecorded = { fileName, bytes, mime, durationSec ->
                                val base64Fallback = "data:$mime;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                                val sendVoice: (String) -> Unit = { resolvedUrl ->
                                    if (onPostVoiceMessage != null) {
                                        onPostVoiceMessage(activeRoomId, resolvedUrl, fileName, bytes.size.toLong(), durationSec)
                                    } else if (onPostMessageExtended != null) {
                                        onPostMessageExtended(activeRoomId, "VOICE", "پیام صوتی (${durationSec} ثانیه)", resolvedUrl, "", "", fileName, bytes.size.toLong(), mime)
                                    } else {
                                        onPostMessage(activeRoomId, "VOICE", "پیام صوتی", resolvedUrl)
                                    }
                                }
                                if (onUploadMediaBytes != null) {
                                    onUploadMediaBytes("voice", fileName, bytes, mime, base64Fallback, sendVoice)
                                } else {
                                    sendVoice(base64Fallback)
                                }
                            }
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("chat_composer_actions_row")
                        ) {
                            items(listOf("TEXT" to "متن", "IMAGE" to "تصویر", "AUDIO_LINK" to "لینک صوت", "VIDEO_LINK" to "لینک ویدئو", "WORK_SHARE" to "اشتراک اثر")) { (code, label) ->
                                FilterChip(
                                    selected = messageType == code,
                                    onClick = { messageType = code },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.height(48.dp).testTag("pick_chat_image_btn")
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("تصویر", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    },
                                    modifier = Modifier.height(48.dp).testTag("pick_chat_video_btn")
                                ) {
                                    Icon(Icons.Default.VideoLibrary, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("ویدئو", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        filePicker.launch(arrayOf("*/*"))
                                    },
                                    modifier = Modifier.height(48.dp).testTag("pick_chat_file_btn")
                                ) {
                                    Icon(Icons.Default.AttachFile, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("فایل", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (messageType != "TEXT") {
                            OutlinedTextField(
                                value = attachmentUrl,
                                onValueChange = { attachmentUrl = it },
                                label = { Text("نشانی فایل صوت/ویدئو/اثر یا تصویر انتخاب‌شده") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = messageText,
                                onValueChange = { messageText = it },
                                placeholder = { Text("پیام خود را بنویسید...") },
                                modifier = Modifier.weight(1f).testTag("chat_message_input"),
                                maxLines = 3
                            )
                            Button(
                                onClick = {
                                    if (messageText.isNotBlank() || attachmentUrl.isNotBlank()) {
                                        val rId = activeRoomId
                                        val repId = replyTarget?.id.orEmpty()
                                        val repPrev = replyTarget?.let {
                                            "${it.senderName}: ${it.text.ifBlank { it.attachmentName.ifBlank { it.messageType } }}".take(80)
                                        }.orEmpty()
                                        if (onPostMessageExtended != null) {
                                            onPostMessageExtended(
                                                rId,
                                                messageType,
                                                messageText,
                                                attachmentUrl,
                                                repId,
                                                repPrev,
                                                attachmentName,
                                                attachmentSizeBytes,
                                                attachmentMime
                                            )
                                        } else {
                                            onPostMessage(rId, messageType, messageText, attachmentUrl)
                                        }
                                        messageText = ""
                                        attachmentUrl = ""
                                        attachmentName = ""
                                        attachmentSizeBytes = 0L
                                        attachmentMime = ""
                                        replyTarget = null
                                        messageType = "TEXT"
                                        onClearUpload()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                modifier = Modifier.height(52.dp).testTag("chat_send_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال پیام")
                            }
                        }
                        }
                    }
                }
                }
            }
        } else {
            // Group Production Request Tab (under approved Organization supervision)
            GroupProductionRequestTab(
                organizations = organizations.filter { it.active },
                groupProductions = groupProductions,
                onSubmitGroupProduction = onSubmitGroupProduction
            )
        }
    }

    if (showCreateRoomDialog) {
        var roomTitle by remember { mutableStateOf("") }
        var roomType by remember { mutableStateOf("GROUP") }
        var roomDescription by remember { mutableStateOf("") }
        var memberIdsInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateRoomDialog = false },
            containerColor = WarmWhite,
            title = { Text("ایجاد گروه تخصصی یا گفتگوی خصوصی ۱ به ۱", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = roomType == "GROUP", onClick = { roomType = "GROUP" }, label = { Text("گروه هم‌نوازی") })
                        FilterChip(selected = roomType == "DM", onClick = { roomType = "DM" }, label = { Text("گفتگوی خصوصی ۱ به ۱") })
                    }
                    OutlinedTextField(
                        value = roomTitle,
                        onValueChange = { roomTitle = it },
                        label = { Text(if (roomType == "DM") "نام مخاطب برای گفتگوی خصوصی" else "عنوان گروه موسیقی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roomDescription,
                        onValueChange = { roomDescription = it },
                        label = { Text("توضیحات اتاق (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = memberIdsInput,
                        onValueChange = { memberIdsInput = it },
                        label = { Text("شناسه اعضا با کاما (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (roomTitle.isNotBlank()) {
                            val parsedIds = memberIdsInput.split(',').map { it.trim() }.filter { it.isNotBlank() }
                            if (onCreateRoomExtended != null) {
                                onCreateRoomExtended(roomTitle, roomType, roomType.lowercase(), parsedIds, roomDescription.trim())
                            } else {
                                onCreateRoom(roomTitle, roomType, roomType.lowercase())
                            }
                            showCreateRoomDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                ) { Text("ایجاد") }
            },
            dismissButton = { TextButton(onClick = { showCreateRoomDialog = false }) { Text("انصراف", color = DeepGold) } }
        )
    }

    if (showMembersDialog && activeRoom != null) {
        var addUserIdInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            containerColor = WarmWhite,
            title = { Text("اعضای اتاق «${activeRoom.title}»", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (activeRoom.memberIds.isEmpty()) {
                        Text("فهرست اعضای اختصاصی ثبت نشده یا اتاق عمومی است.", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    } else {
                        activeRoom.memberIds.forEach { memberId ->
                            val matchedUser = managedUsers.firstOrNull { it.id == memberId }
                            val userName = when {
                                matchedUser != null && matchedUser.name.isNotBlank() ->
                                    if (matchedUser.publicUsername.isNotBlank()) "${matchedUser.name} (@${matchedUser.publicUsername})"
                                    else matchedUser.name
                                portalSession.isAdminOrOwner -> memberId
                                else -> "عضو اتاق"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(userName, style = MaterialTheme.typography.bodySmall, color = DarkBrown, modifier = Modifier.weight(1f))
                                if (memberId != portalSession.userId && portalSession.isAdminOrOwner) {
                                    TextButton(onClick = { onManageMembers(activeRoom.id, "", memberId) }) {
                                        Text("حذف", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    if (portalSession.isAdminOrOwner) {
                        OutlinedTextField(
                            value = addUserIdInput,
                            onValueChange = { addUserIdInput = it },
                            label = { Text("شناسه یا نام کاربری برای افزودن به اتاق") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (managedUsers.isNotEmpty()) {
                            managedUsers.take(5).forEach { u ->
                                if (u.id !in activeRoom.memberIds) {
                                    val fallbackHandle = u.publicUsername.trim().removePrefix("@")
                                        .takeIf { it.isNotBlank() }?.let { "@$it" } ?: "عضو"
                                    TextButton(onClick = { onManageMembers(activeRoom.id, u.id, "") }) {
                                        Text("افزودن ${u.name.ifBlank { fallbackHandle }}", color = DeepGold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (portalSession.isAdminOrOwner) {
                    Button(
                        onClick = {
                            if (addUserIdInput.isNotBlank()) {
                                onManageMembers(activeRoom.id, addUserIdInput.trim(), "")
                                addUserIdInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("افزودن عضو") }
                }
            },
            dismissButton = { TextButton(onClick = { showMembersDialog = false }) { Text("بستن") } }
        )
    }

    reportTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            containerColor = WarmWhite,
            title = { Text("گزارش تخلف از قوانین ۷گانه", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("کاربر: ${target.senderName}", style = MaterialTheme.typography.labelMedium, color = DeepGold)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("دلیل تخلف") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reason.isNotBlank()) {
                            onReportViolation(
                                target.roomId,
                                target.id,
                                target.senderId.ifBlank { target.senderUsername },
                                target.senderName,
                                reason
                            )
                            reportTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("ثبت گزارش") }
            },
            dismissButton = { TextButton(onClick = { reportTarget = null }) { Text("انصراف") } }
        )
    }

    if (showTeamForumAccessDialog && portalSession.role == UserRole.OWNER && onUpdateTeamForumAccess != null) {
        var grantUserIdInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTeamForumAccessDialog = false },
            containerColor = WarmWhite,
            title = {
                Text(
                    text = "مدیریت دسترسی تالار هم‌اندیشی MOK",
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("team_forum_access_dialog")
                ) {
                    Text(
                        text = "تالار هم‌اندیشی و مدیریت موک فقط ویژه مالک و اعضای مجاز مدیریت است. از این بخش می‌توانید اعضای مجاز تیم مدیریت را اضافه یا حذف کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.8f)
                    )
                    if (teamForumAuthorizedUserIds.isEmpty()) {
                        Text(
                            text = "هنوز عضو اجرایی اختصاصی اضافه نشده است.",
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
                                Text("$label ($uid)", style = MaterialTheme.typography.bodySmall, color = DarkBrown, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onUpdateTeamForumAccess(uid, false) }) {
                                    Text("لغو", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = grantUserIdInput,
                        onValueChange = { grantUserIdInput = it },
                        label = { Text("شناسه کاربر (User ID)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("team_forum_dialog_uid_input")
                    )
                    if (managedUsers.isNotEmpty()) {
                        managedUsers.take(5).forEach { u ->
                            if (u.id !in teamForumAuthorizedUserIds) {
                                TextButton(onClick = { onUpdateTeamForumAccess(u.id, true) }) {
                                    Text("اعطای دسترسی به ${u.name.ifBlank { u.id }}", color = DeepGold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = grantUserIdInput.trim()
                        if (clean.isNotBlank()) {
                            onUpdateTeamForumAccess(clean, true)
                            grantUserIdInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.testTag("team_forum_dialog_grant_btn")
                ) { Text("اعطای دسترسی") }
            },
            dismissButton = {
                TextButton(onClick = { showTeamForumAccessDialog = false }) { Text("بستن", color = DeepGold) }
            }
        )
    }

    playingVideoTarget?.let { (vTitle, vUrl) ->
        VideoPlayerDialog(
            title = vTitle,
            videoUrl = vUrl,
            isLiveStream = false,
            onDismiss = { playingVideoTarget = null }
        )
    }
}

private fun formatChatSenderRoleLabel(role: String): String = when (role.trim().uppercase()) {
    "OWNER" -> "مالک"
    "ADMIN" -> "مدیر"
    "ORG_MANAGER" -> "مدیر تشکل"
    "AMBASSADOR" -> "سفیر MOK"
    "USER" -> ""
    else -> ""
}

private fun formatChatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
    else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupProductionRequestTab(
    organizations: List<OrganizationItem>,
    groupProductions: List<GroupProductionRequest>,
    onSubmitGroupProduction: (
        title: String,
        membersSummary: String,
        organizationId: String,
        organizationTitle: String,
        activityType: String,
        genre: String,
        neededInstruments: String,
        projectDetails: String,
        rehearsalVenue: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var membersSummary by remember { mutableStateOf("") }
    var selectedOrg by remember(organizations) { mutableStateOf(organizations.firstOrNull()) }
    var orgExpanded by remember { mutableStateOf(false) }
    var activityType by remember { mutableStateOf("تولید قطعه مشترک") }
    var genre by remember { mutableStateOf("موسیقی سنتی") }
    var neededInstruments by remember { mutableStateOf("") }
    var projectDetails by remember { mutableStateOf("") }
    var rehearsalVenue by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "فرم درخواست تولید اثر گروهی (تحت نظارت تشکل تأییدشده)",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تمامی تولیدات آثار گروهی و هماهنگی تمرین‌ها باید تحت نظارت یکی از تشکل‌های رسمی جامعه موسیقی کرمانشاه ثبت و تأیید شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold
                    )
                    OutlinedTextField(value = title, onValueChange = { title = it; errorText = null }, label = { Text("عنوان پروژه یا اثر گروهی") }, modifier = Modifier.fillMaxWidth().testTag("gp_title_input"))
                    OutlinedTextField(value = membersSummary, onValueChange = { membersSummary = it; errorText = null }, label = { Text("اعضای گروه / همکاران") }, modifier = Modifier.fillMaxWidth().testTag("gp_members_input"))

                    ExposedDropdownMenuBox(
                        expanded = orgExpanded,
                        onExpandedChange = { orgExpanded = !orgExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedOrg?.name ?: "انتخاب تشکل ناظر",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("تشکل مرتبط و ناظر") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = orgExpanded, onDismissRequest = { orgExpanded = false }) {
                            organizations.forEach { org ->
                                DropdownMenuItem(
                                    text = { Text(org.name) },
                                    onClick = { selectedOrg = org; orgExpanded = false }
                                )
                            }
                        }
                    }

                    OutlinedTextField(value = activityType, onValueChange = { activityType = it }, label = { Text("نوع فعالیت (اجرا، ضبط، تمرین گروهی)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("سبک موسیقی") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = neededInstruments, onValueChange = { neededInstruments = it }, label = { Text("سازها و تخصص‌های مورد نیاز") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rehearsalVenue, onValueChange = { rehearsalVenue = it }, label = { Text("محل پیشنهادی تمرین (تالار / پلاتو تشکل)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = projectDetails, onValueChange = { projectDetails = it; errorText = null }, label = { Text("توضیحات طرح و زمان‌بندی") }, minLines = 3, modifier = Modifier.fillMaxWidth().testTag("gp_details_input"))

                    if (errorText != null) {
                        Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    LuxuryGoldButton(
                        onClick = {
                            if (title.isBlank() || selectedOrg == null || projectDetails.isBlank()) {
                                errorText = "لطفاً عنوان پروژه، تشکل ناظر و توضیحات طرح را تکمیل کنید."
                            } else {
                                onSubmitGroupProduction(
                                    title,
                                    membersSummary,
                                    selectedOrg!!.id,
                                    selectedOrg!!.name,
                                    activityType,
                                    genre,
                                    neededInstruments,
                                    projectDetails,
                                    rehearsalVenue
                                )
                                title = ""
                                membersSummary = ""
                                neededInstruments = ""
                                projectDetails = ""
                                rehearsalVenue = ""
                            }
                        },
                        darkStyle = true,
                        modifier = Modifier.fillMaxWidth().testTag("gp_submit_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = GoldAccent)
                        Spacer(Modifier.width(6.dp))
                        Text("ارسال درخواست تولید گروهی", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (groupProductions.isNotEmpty()) {
            item {
                Text("پروژه‌های ثبت‌شده شما", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
            }
            items(groupProductions, key = { it.id }) { prod ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${prod.title} (${prod.status})", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text("تشکل ناظر: ${prod.organizationTitle} • سبک: ${prod.genre}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        Text(prod.projectDetails, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        if (prod.adminNote.isNotBlank()) {
                            Text("یادداشت مدیریت: ${prod.adminNote}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
