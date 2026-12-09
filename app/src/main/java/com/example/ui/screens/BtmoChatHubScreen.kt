package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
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
import com.example.data.model.ChatRoom
import com.example.data.model.ChatUploadState
import com.example.data.model.GroupProductionRequest
import com.example.data.model.MokAccessPolicy
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.SpaceSubscriptionMember
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import java.io.InputStream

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
    spaceMemberships: List<SpaceSubscriptionMember> = emptyList(),
    onOpenSpaceDetail: (roomType: String, scopeKey: String) -> Unit = { _, _ -> }
) {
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

    // Mandatory 7-Rule Acceptance Gate
    if (!portalSession.chatRulesAccepted && !portalSession.isAdminSession) {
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
    val rooms = chatRooms.ifEmpty { SeedData.defaultChatRooms }
    var roomSearchQuery by remember { mutableStateOf("") }
    var activeRoomId by remember(initialRoomId, rooms) {
        mutableStateOf(
            if (initialRoomId.isNotBlank() && rooms.any { it.id == initialRoomId }) initialRoomId
            else rooms.firstOrNull()?.id.orEmpty()
        )
    }
    val activeRoom = remember(rooms, activeRoomId) {
        rooms.firstOrNull { it.id == activeRoomId }
    }
    val filteredRooms = remember(rooms, roomSearchQuery) {
        val q = roomSearchQuery.trim()
        if (q.isBlank()) rooms
        else rooms.filter { it.title.contains(q, ignoreCase = true) || it.roomType.contains(q, ignoreCase = true) }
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
    var reportTarget by remember { mutableStateOf<ChatMessage?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachmentUrl = uri.toString()
            messageType = "IMAGE"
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

    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUserId }.toSet() }
    val roomMessages = remember(chatMessages, activeRoomId, blockedIds) {
        chatMessages.filter { it.roomId == activeRoomId && it.senderId !in blockedIds }
    }

    LaunchedEffect(activeRoomId, roomMessages.size) {
        if (activeRoomId.isNotBlank() && roomMessages.isNotEmpty()) {
            onMarkRoomRead(activeRoomId)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(WarmWhite)) {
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

        if (selectedTab == 0) {
            Column(modifier = Modifier.fillMaxSize()) {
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
                                it.roomId == room.id && it.senderId != portalSession.userId && portalSession.userId !in it.readBy
                            }
                            FilterChip(
                                selected = room.id == activeRoomId,
                                onClick = { activeRoomId = room.id },
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${room.title} (${room.roomType})", maxLines = 1)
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
                    if (activeRoom != null && activeRoom.roomType.uppercase() in setOf("GROUP", "DM", "DIRECT")) {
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

                val activeRoomAccess = remember(portalSession, activeRoom, spaceMemberships) {
                    activeRoom?.let {
                        MokAccessPolicy.canAccessSpaceChatRoom(portalSession, it, spaceMemberships)
                    } ?: AccessCheckResult.Allowed
                }

                if (activeRoomAccess is AccessCheckResult.Denied) {
                    val lockedRoom = activeRoom
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(CreamBg)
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
                                    text = when {
                                        lockedRoom?.roomType.equals("HOUSE", true) ->
                                            "گفت‌وگوی اختصاصی اعضای خانه تخصصی"
                                        activeRoomAccess.isAtlasUser ->
                                            "محدودیت دسترسی اطلس هنرمندان"
                                        else ->
                                            "اتاق گفت‌وگوی اختصاصی اعضای کلوب"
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
                                if (lockedRoom != null && (lockedRoom.roomType.equals("HOUSE", true) || lockedRoom.roomType.equals("CLUB", true))) {
                                    LuxuryGoldButton(
                                        onClick = { onOpenSpaceDetail(lockedRoom.roomType, lockedRoom.scopeKey) },
                                        darkStyle = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("space_chat_go_subscribe_btn")
                                    ) {
                                        Text("مشاهده صفحه عضویت و اشتراک", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().background(CreamBg),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (roomMessages.isEmpty()) {
                            item {
                                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                                    Text(
                                        text = "هنوز پیامی در این اتاق ثبت نشده است. اولین پیام تخصصی، نمونه صوت یا تصویر تمرین را ارسال کنید.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkBrown,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    items(roomMessages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == portalSession.userId
                        BetmoLuxuryGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            borderStroke = BorderStroke(1.dp, if (isMine) GoldAccent else DeepGold.copy(alpha = 0.25f))
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "${msg.senderName} • ${msg.messageType}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DeepGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (msg.createdAtText.isNotBlank() || isMine) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (msg.createdAtText.isNotBlank()) {
                                                    Text(msg.createdAtText, style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.65f))
                                                }
                                                if (isMine) {
                                                    val seen = msg.readBy.size > 1
                                                    Icon(
                                                        imageVector = Icons.Default.DoneAll,
                                                        contentDescription = if (seen) "خوانده‌شده" else "ارسال‌شده",
                                                        tint = if (seen) TraditionalJade else DarkBrown.copy(alpha = 0.45f),
                                                        modifier = Modifier.size(15.dp)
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
                                        if (!isMine) {
                                            TextButton(
                                                onClick = { reportTarget = msg },
                                                modifier = Modifier.testTag("report_msg_${msg.id}")
                                            ) {
                                                Icon(Icons.Default.Flag, contentDescription = "گزارش تخلف", tint = MaterialTheme.colorScheme.error)
                                                Spacer(Modifier.width(2.dp))
                                                Text("گزارش", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                            }
                                            TextButton(
                                                onClick = { onBlockUser(msg.senderId, msg.senderName) },
                                                modifier = Modifier.testTag("block_user_${msg.senderId}")
                                            ) {
                                                Icon(Icons.Default.Block, contentDescription = "مسدودسازی", tint = DarkBrown)
                                                Spacer(Modifier.width(2.dp))
                                                Text("مسدود", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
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
                                    if (msg.messageType == "IMAGE") {
                                        AsyncImage(
                                            model = msg.attachmentUrl,
                                            contentDescription = msg.attachmentName.ifBlank { "تصویر ضمیمه‌شده در گفتگو" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(160.dp)
                                        )
                                    } else {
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
                                    Text("انتخاب تصویر", style = MaterialTheme.typography.labelSmall)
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
                                    Text("فایل تا ۵۰ مگابایت", style = MaterialTheme.typography.labelSmall)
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
                            val userName = managedUsers.firstOrNull { it.id == memberId }?.name?.ifBlank { memberId } ?: memberId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(userName, style = MaterialTheme.typography.bodySmall, color = DarkBrown, modifier = Modifier.weight(1f))
                                if (memberId != portalSession.userId) {
                                    TextButton(onClick = { onManageMembers(activeRoom.id, "", memberId) }) {
                                        Text("حذف", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = addUserIdInput,
                        onValueChange = { addUserIdInput = it },
                        label = { Text("شناسه کاربر برای افزودن به اتاق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (managedUsers.isNotEmpty()) {
                        managedUsers.take(5).forEach { u ->
                            if (u.id !in activeRoom.memberIds) {
                                TextButton(onClick = { onManageMembers(activeRoom.id, u.id, "") }) {
                                    Text("افزودن ${u.name.ifBlank { u.id }}", color = DeepGold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (addUserIdInput.isNotBlank()) {
                            onManageMembers(activeRoom.id, addUserIdInput.trim(), "")
                            addUserIdInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                ) { Text("افزودن عضو") }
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
                            onReportViolation(target.roomId, target.id, target.senderId, target.senderName, reason)
                            reportTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("ثبت گزارش") }
            },
            dismissButton = { TextButton(onClick = { reportTarget = null }) { Text("انصراف") } }
        )
    }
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
