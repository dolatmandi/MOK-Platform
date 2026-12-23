package com.example.ui.screens

import com.example.ui.cms.MokText

import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessCheckResult
import com.example.data.model.AppUser
import com.example.data.model.BlockedUser
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatConnectionStatus
import com.example.data.model.ChatLinkPreview
import com.example.data.model.ChatMessage
import com.example.data.model.ChatModerationState
import com.example.data.model.ChatPendingUploadTask
import com.example.data.model.ChatRoom
import com.example.data.model.ChatTypingIndicator
import com.example.data.model.ChatUploadConfig
import com.example.data.model.ChatUploadState
import com.example.data.model.GroupProductionRequest
import com.example.data.model.MokAccessPolicy
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.TeamForumAccessStatus
import com.example.data.model.TeamForumMemberRecord
import com.example.data.model.TeamForumUserLookupResult
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.chat.ChatAttachmentPickerSheet
import com.example.ui.components.chat.ChatBackgroundLayer
import com.example.ui.components.chat.ChatConversationsList
import com.example.ui.components.chat.ChatHeader
import com.example.ui.components.chat.ChatImageLightboxDialog
import com.example.ui.components.chat.ChatRoomMembersDialog
import com.example.ui.components.chat.ChatRulesGateView
import com.example.ui.components.chat.ChatSettingsScreenDialog
import com.example.ui.components.chat.CreateChatRoomDialog
import com.example.ui.components.chat.ForwardRoomPickerDialog
import com.example.ui.components.chat.GroupProductionRequestTab
import com.example.ui.components.chat.MessageComposer
import com.example.ui.components.chat.MessageContextMenuDialog
import com.example.ui.components.chat.MessageList
import com.example.ui.components.chat.ReportChatViolationDialog
import com.example.ui.components.chat.TeamForumAccessDialog
import com.example.ui.components.chat.rememberChatPalette
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ForumShieldBlue
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.BetmoViewModel
import com.example.util.UrlUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.InputStream

/**
 * Full-featured MOK Real-Time Messaging Hub & Group Production Center.
 */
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
    teamForumAccessStatus: TeamForumAccessStatus? = null,
    teamForumCanManage: Boolean = false,
    teamForumMembers: List<TeamForumMemberRecord> = emptyList(),
    teamForumLookupResults: List<TeamForumUserLookupResult> = emptyList(),
    teamForumLookupLoading: Boolean = false,
    teamForumLookupError: String? = null,
    onLookupTeamForumUsers: ((String) -> Unit)? = null,
    onClearTeamForumLookup: (() -> Unit)? = null,
    onChangeTeamForumMemberAccess: ((userId: String, action: String) -> Unit)? = null,
    onRefreshTeamForumAccess: (() -> Unit)? = null,
    chatRoomHasMore: Map<String, Boolean> = emptyMap(),
    onUpdateTeamForumAccess: ((userId: String, grant: Boolean) -> Unit)? = null,
    onRefreshRoomMessages: ((roomId: String) -> Unit)? = null,
    onLoadOlderMessages: ((roomId: String, beforeId: String) -> Unit)? = null,
    onOpenMemberProfile: ((identifier: String, displayName: String, username: String, avatarUrl: String, roleLabel: String) -> Unit)? = null,
    // Messaging Part-2 & Stage-3 Extensions (with safe defaults for unit/UI tests)
    chatAppearancePreferences: ChatAppearancePreferences = ChatAppearancePreferences(),
    onUpdateChatAppearance: (ChatAppearancePreferences) -> Unit = {},
    onUploadCustomChatBackground: (fileName: String, sizeBytes: Long, mimeType: String, openStream: () -> InputStream?) -> Unit = { _, _, _, _ -> },
    stagedCustomChatBackgroundUrl: String? = null,
    onClearStagedCustomChatBackground: () -> Unit = {},
    chatConnectionStatus: ChatConnectionStatus = ChatConnectionStatus.CONNECTED,
    chatOnlineCountByRoom: Map<String, Int> = emptyMap(),
    typingIndicatorsByRoom: Map<String, List<ChatTypingIndicator>> = emptyMap(),
    chatUploadConfig: ChatUploadConfig = ChatUploadConfig(),
    pendingChatUploads: List<ChatPendingUploadTask> = emptyList(),
    stagedChatAttachments: List<ChatAttachmentItem> = emptyList(),
    composerLinkPreview: ChatLinkPreview? = null,
    onUploadMultipleImages: (roomId: String, items: List<BetmoViewModel.PickedChatUploadItem>) -> Unit = { _, _ -> },
    onCancelPendingUpload: (String) -> Unit = {},
    onRetryPendingUpload: (String) -> Unit = {},
    onRemoveStagedAttachment: (String) -> Unit = {},
    onPostMessageWithAttachments: ((roomId: String, messageType: String, text: String, attachments: List<ChatAttachmentItem>, replyToId: String, replyPreview: String, replyToSenderName: String) -> Unit)? = null,
    onEditMessage: ((messageId: String, newText: String) -> Unit)? = null,
    onDeleteMessage: ((roomId: String, messageId: String) -> Unit)? = null,
    onForwardMessages: ((messages: List<ChatMessage>, targetRoomId: String) -> Unit)? = null,
    onRetryFailedMessage: ((ChatMessage) -> Unit)? = null,
    onConnectRoomRealtime: ((String) -> Unit)? = null,
    onDisconnectRealtime: (() -> Unit)? = null,
    onSendTyping: ((roomId: String, isTyping: Boolean) -> Unit)? = null,
    onComposerTextChangedForLinkPreview: ((String) -> Unit)? = null,
    onDismissLinkPreview: (() -> Unit)? = null,
    pinnedRoomIds: Set<String> = emptySet(),
    onTogglePinRoom: ((String) -> Unit)? = null,
    pinnedMessageByRoom: Map<String, String> = emptyMap(),
    onTogglePinMessage: ((roomId: String, messageId: String) -> Unit)? = null,
    canSupportRoomCall: ((ChatRoom) -> Boolean)? = null,
    onStartOrJoinRoomCall: ((ChatRoom) -> Unit)? = null
) {
    val canonicalInitialRoomId = remember(initialRoomId) {
        if (initialRoomId == SeedData.MANAGEMENT_CHAT_ROOM_ID) SeedData.TEAM_FORUM_ROOM_ID else initialRoomId
    }
    val isFocusedManagementHall = remember(canonicalInitialRoomId) {
        canonicalInitialRoomId == SeedData.TEAM_FORUM_ROOM_ID
    }
    val canAccessTeamForum = remember(portalSession, teamForumAuthorizedUserIds, teamForumAccessStatus) {
        MokAccessPolicy.canAccessTeamForum(
            session = portalSession,
            authorizedUserIds = teamForumAuthorizedUserIds,
            serverAccessStatus = teamForumAccessStatus
        ) is AccessCheckResult.Allowed
    }
    val canManageTeamForum = remember(portalSession, teamForumCanManage) {
        teamForumCanManage || portalSession.canManageTeamForum
    }
    val hasTeamForumMutationHandler = onUpdateTeamForumAccess != null || onChangeTeamForumMemberAccess != null

    LaunchedEffect(isFocusedManagementHall, portalSession.authenticated, portalSession.userId, portalSession.token) {
        if (isFocusedManagementHall && portalSession.authenticated) {
            onRefreshTeamForumAccess?.invoke()
        }
    }

    if (!portalSession.authenticated) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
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
                    MokText("فضای داخلی گفتگو ویژه اعضا", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("برای حضور در اتاق‌های گفتگوی خانه‌های ساز، کلوب‌ها و ثبت پروژه گروهی ابتدا وارد حساب کاربری خود شوید.", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    LuxuryGoldButton(onClick = onOpenAuth, darkStyle = true, modifier = Modifier.fillMaxWidth()) {
                        MokText("ورود / ثبت‌نام کاربر", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
        return
    }

    if (isFocusedManagementHall && !canAccessTeamForum) {
        val deniedTitle = when (teamForumAccessStatus) {
            TeamForumAccessStatus.DISABLED -> "دسترسی شما موقتاً غیرفعال است"
            TeamForumAccessStatus.REVOKED -> "دسترسی شما به تالار لغو شده است"
            else -> "مخصوص اعضای مجاز مدیریت MOK"
        }
        val deniedBody = when (teamForumAccessStatus) {
            TeamForumAccessStatus.DISABLED -> "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK به‌صورت موقت غیرفعال شده است. ورود فعلاً غیرفعال است."
            TeamForumAccessStatus.REVOKED -> "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK توسط مدیریت لغو شده است."
            else -> "تالار هم‌اندیشی و مدیریت MOK فقط برای مالک و اعضای تأییدشده و مجاز مدیریت قابل ورود و مشاهده است."
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .padding(24.dp)
                .testTag("management_hall_access_denied_card"),
            contentAlignment = Alignment.Center
        ) {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(22.dp), borderStroke = BorderStroke(1.3.dp, ForumShieldBlue)) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "آیکون سپر آبی تالار هم‌اندیشی و مدیریت MOK",
                        tint = ForumShieldBlue,
                        modifier = Modifier.size(40.dp)
                    )
                    MokText(
                        text = deniedTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = deniedBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }
        return
    }

    val bypassRulesForTeamForum = isFocusedManagementHall && canAccessTeamForum
    if (!portalSession.chatRulesAccepted && !portalSession.isAdminSession && !bypassRulesForTeamForum) {
        ChatRulesGateView(onAcceptChatRules = onAcceptChatRules)
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = rememberChatPalette(chatAppearancePreferences.themeMode)

    // Pinning fallback state for standalone previews/tests without ViewModel callbacks
    var localPinnedRoomIds by remember { mutableStateOf(emptySet<String>()) }
    var localPinnedMsgByRoom by remember { mutableStateOf(emptyMap<String, String>()) }
    val effectivePinnedRoomIds = if (onTogglePinRoom != null) pinnedRoomIds else localPinnedRoomIds
    val effectivePinnedMsgByRoom = if (onTogglePinMessage != null) pinnedMessageByRoom else localPinnedMsgByRoom
    val handleTogglePinRoom: (String) -> Unit = { roomId ->
        if (onTogglePinRoom != null) {
            onTogglePinRoom(roomId)
        } else {
            localPinnedRoomIds = if (roomId in localPinnedRoomIds) localPinnedRoomIds - roomId else localPinnedRoomIds + roomId
        }
    }
    val handleTogglePinMessage: (String, String) -> Unit = { roomId, msgId ->
        if (onTogglePinMessage != null) {
            onTogglePinMessage(roomId, msgId)
        } else {
            val next = localPinnedMsgByRoom.toMutableMap()
            if (next[roomId] == msgId) next.remove(roomId) else next[roomId] = msgId
            localPinnedMsgByRoom = next
        }
    }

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
    var openedRoomId by remember(canonicalInitialRoomId, allRooms, canAccessTeamForum) {
        mutableStateOf(
            when {
                isFocusedManagementHall && canAccessTeamForum -> SeedData.TEAM_FORUM_ROOM_ID
                isFocusedManagementHall && !canAccessTeamForum -> ""
                canonicalInitialRoomId.isNotBlank() && allRooms.any { it.id == canonicalInitialRoomId } -> canonicalInitialRoomId
                else -> ""
            }
        )
    }

    val draftByRoom = remember { mutableStateMapOf<String, String>() }
    var messageType by remember { mutableStateOf("TEXT") }
    var messageText by remember { mutableStateOf("") }
    var attachmentUrl by remember { mutableStateOf("") }
    var attachmentName by remember { mutableStateOf("") }
    var attachmentSizeBytes by remember { mutableStateOf(0L) }
    var attachmentMime by remember { mutableStateOf("") }
    var showManualUrlField by remember { mutableStateOf(false) }

    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var contextMenuTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessageIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var forwardTargets by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var inRoomSearchOpen by remember { mutableStateOf(false) }
    var inRoomSearchQuery by remember { mutableStateOf("") }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }

    // Modals
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showTeamForumAccessDialog by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showChatSettingsDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var playingVideoTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var lightboxState by remember { mutableStateOf<Triple<List<String>, Int, String>?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSplitPane = maxWidth >= 720.dp && !isFocusedManagementHall
        val activeRoomId = remember(isSplitPane, openedRoomId, allRooms) {
            if (isSplitPane) openedRoomId.ifBlank { allRooms.firstOrNull()?.id.orEmpty() }
            else openedRoomId
        }
        val switchRoom: (String) -> Unit = { targetId ->
            if (activeRoomId.isNotBlank() && editingMessage == null) {
                draftByRoom[activeRoomId] = messageText
            }
            openedRoomId = targetId
            messageText = if (targetId.isNotBlank()) draftByRoom[targetId].orEmpty() else ""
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

        val activeRoomOnlineUsers = remember(onlinePresenceUsers, activeRoomId) {
            onlinePresenceUsers.filter { it.roomId == activeRoomId || it.roomId.isBlank() }
        }
        val resolvedOnlineCount = chatOnlineCountByRoom[activeRoomId] ?: activeRoomOnlineUsers.size.coerceAtLeast(1)
        val roomTypingUsers = typingIndicatorsByRoom[activeRoomId].orEmpty()

        val activeRoomDisabled = remember(activeRoom, chatModerationState) {
            activeRoom != null && (!activeRoom.active || chatModerationState.isRoomDisabled(activeRoom.id))
        }
        val activeUserBan = remember(chatModerationState, activeRoomId, portalSession.userId) {
            chatModerationState.banFor(activeRoomId, portalSession.userId)?.takeIf { it.banned || it.muted }
        }

        if (selectedMessageIds.isNotEmpty()) {
            BackHandler { selectedMessageIds = emptySet() }
        } else if (editingMessage != null) {
            BackHandler {
                editingMessage = null
                messageText = ""
            }
        } else if (inRoomSearchOpen) {
            BackHandler {
                inRoomSearchOpen = false
                inRoomSearchQuery = ""
            }
        } else if (!isSplitPane && !isFocusedManagementHall && openedRoomId.isNotBlank()) {
            BackHandler { switchRoom("") }
        }

        // Pickers (zero broad storage permissions — always persist to server before sending)
        val singlePhotoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null && activeRoomId.isNotBlank()) {
                var displayName = "photo_${System.currentTimeMillis()}.jpg"
                var sizeBytes = 0L
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty().ifBlank { displayName }
                        if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
                val rawMime = context.contentResolver.getType(uri).orEmpty()
                val mime = com.example.util.ChatUploadValidator.normalizeMimeType(rawMime.ifBlank { "image/jpeg" }, displayName)
                onUploadFile(activeRoomId, displayName, sizeBytes, mime) {
                    context.contentResolver.openInputStream(uri)
                }
            }
        }

        val multiPhotoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickMultipleVisualMedia(10)
        ) { uris ->
            if (uris.isNotEmpty() && activeRoomId.isNotBlank()) {
                val picked = uris.mapIndexed { idx, uri ->
                    var displayName = "photo_${System.currentTimeMillis()}_$idx.jpg"
                    var sizeBytes = 0L
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty().ifBlank { displayName }
                            if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                    val rawMime = context.contentResolver.getType(uri).orEmpty()
                    val mime = com.example.util.ChatUploadValidator.normalizeMimeType(rawMime.ifBlank { "image/jpeg" }, displayName)
                    BetmoViewModel.PickedChatUploadItem(
                        fileName = displayName,
                        sizeBytes = sizeBytes,
                        mimeType = mime,
                        localUriString = uri.toString(),
                        openStream = { context.contentResolver.openInputStream(uri) }
                    )
                }
                onUploadMultipleImages(activeRoomId, picked)
            }
        }

        val videoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null && activeRoomId.isNotBlank()) {
                var displayName = "video_${System.currentTimeMillis()}.mp4"
                var sizeBytes = 0L
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty().ifBlank { displayName }
                        if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
                val rawMime = context.contentResolver.getType(uri).orEmpty()
                val mime = com.example.util.ChatUploadValidator.normalizeMimeType(rawMime.ifBlank { "video/mp4" }, displayName)
                onUploadFile(activeRoomId, displayName, sizeBytes, mime) {
                    context.contentResolver.openInputStream(uri)
                }
            }
        }

        val filePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null && activeRoomId.isNotBlank()) {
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
                val rawMime = context.contentResolver.getType(uri).orEmpty()
                val mimeType = com.example.util.ChatUploadValidator.normalizeMimeType(rawMime, displayName)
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
                    chatUploadState.mimeType.startsWith("video/") -> "VIDEO_LINK"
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
        val roomUnfilteredMessages = remember(chatMessages, activeRoomId, blockedIds, blockedUsernames) {
            if (activeRoomId.isBlank()) emptyList()
            else chatMessages.filter { msg ->
                msg.roomId == activeRoomId &&
                    (msg.senderId.isBlank() || msg.senderId !in blockedIds) &&
                    (msg.senderUsername.isBlank() || msg.senderUsername.trim().lowercase() !in blockedUsernames)
            }
        }
        val roomMessages = remember(roomUnfilteredMessages, inRoomSearchQuery) {
            val q = inRoomSearchQuery.trim()
            if (q.isBlank()) roomUnfilteredMessages
            else roomUnfilteredMessages.filter {
                it.text.contains(q, ignoreCase = true) ||
                    it.senderName.contains(q, ignoreCase = true) ||
                    it.attachmentName.contains(q, ignoreCase = true)
            }
        }
        val pinnedMessageId = effectivePinnedMsgByRoom[activeRoomId].orEmpty()
        val pinnedMessage = remember(roomUnfilteredMessages, pinnedMessageId) {
            if (pinnedMessageId.isBlank()) null
            else roomUnfilteredMessages.firstOrNull { it.id == pinnedMessageId }
        }

        LaunchedEffect(activeRoomId, roomMessages.size) {
            if (activeRoomId.isNotBlank() && roomMessages.isNotEmpty()) {
                onMarkRoomRead(activeRoomId)
            }
        }

        LaunchedEffect(activeRoomId) {
            selectedMessageIds = emptySet()
            editingMessage = null
            replyTarget = null
            inRoomSearchOpen = false
            inRoomSearchQuery = ""
            if (activeRoomId.isNotBlank()) {
                onConnectRoomRealtime?.invoke(activeRoomId)
            } else {
                onDisconnectRealtime?.invoke()
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                onDisconnectRealtime?.invoke()
            }
        }

        LaunchedEffect(activeRoomId, onRefreshRoomMessages, chatConnectionStatus) {
            if (activeRoomId.isNotBlank() && onRefreshRoomMessages != null) {
                val intervalMs = if (chatConnectionStatus == ChatConnectionStatus.CONNECTED) 45_000L else 15_000L
                while (true) {
                    onRefreshRoomMessages(activeRoomId)
                    delay(intervalMs)
                }
            }
        }

        // Typing pulse debounce
        LaunchedEffect(messageText, activeRoomId) {
            if (activeRoomId.isBlank() || onSendTyping == null) return@LaunchedEffect
            if (messageText.isNotBlank() && editingMessage == null) {
                onSendTyping(activeRoomId, true)
                delay(3_500L)
                onSendTyping(activeRoomId, false)
            } else {
                onSendTyping(activeRoomId, false)
            }
        }

        val listState = rememberLazyListState()

        val renderConversationPane: @Composable (Modifier) -> Unit = { paneModifier ->
            // Resolve DM contact info for Header (avatar, online, last-seen, clickable profile)
            val isDm = activeRoom?.roomType?.uppercase() in setOf("DM", "DIRECT")
            val dmOtherMemberId = remember(activeRoom, portalSession.userId, isDm) {
                if (isDm && activeRoom != null) {
                    activeRoom.memberIds.firstOrNull { it.isNotBlank() && it != portalSession.userId }.orEmpty()
                } else ""
            }
            val dmMatchedUser = remember(managedUsers, dmOtherMemberId, activeRoom?.title, isDm) {
                if (!isDm || activeRoom == null) null
                else managedUsers.firstOrNull {
                    (dmOtherMemberId.isNotBlank() && it.id == dmOtherMemberId) ||
                        it.name.equals(activeRoom.title, ignoreCase = true)
                }
            }
            val dmPresence = remember(onlinePresenceUsers, dmOtherMemberId, activeRoom?.title, isDm) {
                if (!isDm || activeRoom == null) null
                else onlinePresenceUsers.firstOrNull {
                    (dmOtherMemberId.isNotBlank() && it.userId == dmOtherMemberId) ||
                        it.displayName.equals(activeRoom.title, ignoreCase = true)
                }
            }
            val dmLatestIncoming = remember(roomUnfilteredMessages, portalSession.userId, isDm) {
                if (!isDm) null
                else roomUnfilteredMessages.lastOrNull {
                    !it.isMine && (portalSession.userId.isBlank() || it.senderId != portalSession.userId)
                }
            }
            val contactAvatarUrl = when {
                dmPresence?.avatarUrl?.isNotBlank() == true -> dmPresence.avatarUrl
                dmMatchedUser?.avatarUrl?.isNotBlank() == true -> dmMatchedUser.avatarUrl
                dmLatestIncoming?.senderAvatarUrl?.isNotBlank() == true -> dmLatestIncoming.senderAvatarUrl
                else -> ""
            }
            val isContactOnline = dmPresence != null
            val contactLastSeenMs = dmPresence?.lastSeenMs ?: dmLatestIncoming?.createdAtEpochMs ?: 0L
            val openContactProfile: (() -> Unit)? = if (isDm && activeRoom != null && onOpenMemberProfile != null) {
                val targetId = dmOtherMemberId
                    .ifBlank { dmMatchedUser?.id.orEmpty() }
                    .ifBlank { dmLatestIncoming?.senderId.orEmpty() }
                    .ifBlank { dmLatestIncoming?.senderUsername.orEmpty() }
                    .ifBlank { activeRoom.title }
                val targetName = dmMatchedUser?.name?.ifBlank { activeRoom.title }
                    ?: dmLatestIncoming?.senderName?.ifBlank { activeRoom.title }
                    ?: activeRoom.title
                val targetUsername = dmMatchedUser?.publicUsername
                    ?: dmPresence?.publicUsername
                    ?: dmLatestIncoming?.senderUsername.orEmpty()
                val callback: () -> Unit = {
                    onOpenMemberProfile(targetId, targetName, targetUsername, contactAvatarUrl, "")
                }
                callback
            } else null

            val selectedMessages = remember(selectedMessageIds, roomMessages) {
                roomMessages.filter { it.id in selectedMessageIds }
            }
            val canDeleteAllSelected = selectedMessages.isNotEmpty() && selectedMessages.all { m ->
                val mine = m.isMine || (portalSession.userId.isNotBlank() && m.senderId == portalSession.userId)
                (mine && m.deliveryStatus != "PENDING") || portalSession.isAdminOrOwner
            }

            Column(modifier = paneModifier.fillMaxSize()) {
                ChatHeader(
                    activeRoom = activeRoom,
                    palette = palette,
                    onlineCount = resolvedOnlineCount,
                    connectionStatus = chatConnectionStatus,
                    typingUsers = roomTypingUsers,
                    isFocusedManagementHall = isFocusedManagementHall,
                    isOwner = canManageTeamForum,
                    selectedMessageCount = selectedMessages.size,
                    canDeleteSelected = canDeleteAllSelected,
                    searchQuery = inRoomSearchQuery,
                    isSearchOpen = inRoomSearchOpen,
                    onSearchOpenChanged = {
                        inRoomSearchOpen = it
                        if (!it) inRoomSearchQuery = ""
                    },
                    onSearchQueryChanged = { inRoomSearchQuery = it },
                    onClearSelection = { selectedMessageIds = emptySet() },
                    onCopySelected = {
                        val combined = selectedMessages.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }.joinToString("\n")
                        UrlUtils.copyToClipboard(context, "پیام‌های MOK", combined)
                        selectedMessageIds = emptySet()
                    },
                    onForwardSelected = { forwardTargets = selectedMessages },
                    onDeleteSelected = {
                        selectedMessages.forEach { m ->
                            if (onDeleteMessage != null) onDeleteMessage(m.roomId, m.id)
                            else onAdminDeleteMessage(m.roomId, m.id)
                        }
                        selectedMessageIds = emptySet()
                    },
                    onOpenChatSettings = { showChatSettingsDialog = true },
                    onOpenTeamForumAccess = if (isFocusedManagementHall && canManageTeamForum && hasTeamForumMutationHandler) {
                        { showTeamForumAccessDialog = true }
                    } else null,
                    onOpenMembers = if (activeRoom != null && activeRoom.roomType.uppercase() in setOf("GROUP", "DM", "DIRECT")) {
                        { showMembersDialog = true }
                    } else null,
                    onOpenCreateRoom = if (!isFocusedManagementHall) {
                        { showCreateRoomDialog = true }
                    } else null,
                    onRefreshMessages = if (onRefreshRoomMessages != null && activeRoomId.isNotBlank()) {
                        { onRefreshRoomMessages(activeRoomId) }
                    } else null,
                    onNavigateBack = if (!isSplitPane && !isFocusedManagementHall) {
                        { switchRoom("") }
                    } else null,
                    contactAvatarUrl = contactAvatarUrl,
                    contactLastSeenMs = contactLastSeenMs,
                    isContactOnline = isContactOnline,
                    onOpenContactProfile = openContactProfile,
                    onStartOrJoinCall = if (activeRoom != null && onStartOrJoinRoomCall != null && (canSupportRoomCall?.invoke(activeRoom) != false)) {
                        { onStartOrJoinRoomCall(activeRoom) }
                    } else null,
                    isRoomPinned = activeRoomId in effectivePinnedRoomIds,
                    onTogglePinRoom = if (activeRoomId.isNotBlank() && !isFocusedManagementHall) {
                        { handleTogglePinRoom(activeRoomId) }
                    } else null,
                    pinnedMessage = pinnedMessage,
                    onJumpToPinnedMessage = { targetId ->
                        inRoomSearchOpen = false
                        inRoomSearchQuery = ""
                        val idx = roomUnfilteredMessages.indexOfFirst { it.id == targetId }
                        if (idx >= 0) {
                            scope.launch {
                                listState.animateScrollToItem(idx)
                                highlightedMessageId = targetId
                                delay(1_600L)
                                if (highlightedMessageId == targetId) highlightedMessageId = null
                            }
                        }
                    },
                    onUnpinMessage = if (pinnedMessage != null && activeRoomId.isNotBlank()) {
                        { handleTogglePinMessage(activeRoomId, pinnedMessage.id) }
                    } else null,
                    searchMatchCount = if (inRoomSearchQuery.isNotBlank()) roomMessages.size else null
                )

                val activeRoomAccess = when {
                    activeRoomId == SeedData.TEAM_FORUM_ROOM_ID || activeRoom?.roomType.equals("TEAM_FORUM", ignoreCase = true) ->
                        MokAccessPolicy.canAccessTeamForum(portalSession, teamForumAuthorizedUserIds, teamForumAccessStatus)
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
                            .background(com.example.ui.theme.mokScreenBackgroundFallback())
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
                                MokText(
                                    text = if (activeRoomAccess.isAtlasUser) {
                                        "محدودیت دسترسی اطلس هنرمندان"
                                    } else {
                                        "تأیید عضویت در ${activeRoom?.title.orEmpty()} مورد نیاز است"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = activeRoomAccess.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                if (!activeRoomAccess.isAtlasUser && activeRoom != null && activeRoom.roomType.uppercase() in setOf("HOUSE", "CLUB")) {
                                    LuxuryGoldButton(
                                        onClick = { onOpenSubscriptionSpace(activeRoom) },
                                        darkStyle = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("chat_subscribe_space_btn")
                                    ) {
                                        MokText("مشاهده صفحه و درخواست عضویت", fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    ChatBackgroundLayer(
                        preferences = chatAppearancePreferences,
                        palette = palette,
                        authToken = portalSession.token,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        MessageList(
                            messages = roomMessages,
                            activeRoomId = activeRoomId,
                            hasMoreMessages = chatRoomHasMore[activeRoomId] == true,
                            listState = listState,
                            palette = palette,
                            portalSession = portalSession,
                            onlinePresenceUsers = onlinePresenceUsers,
                            selectedMessageIds = selectedMessageIds,
                            highlightedMessageId = highlightedMessageId,
                            onLoadOlderMessages = if (onLoadOlderMessages != null && roomMessages.isNotEmpty()) {
                                { onLoadOlderMessages(activeRoomId, roomMessages.first().id) }
                            } else null,
                            onOpenContextMenu = { msg -> contextMenuTarget = msg },
                            onToggleSelect = { msg ->
                                selectedMessageIds = if (msg.id in selectedMessageIds) {
                                    selectedMessageIds - msg.id
                                } else {
                                    selectedMessageIds + msg.id
                                }
                            },
                            onToggleReaction = { msgId, emoji ->
                                onToggleReaction(activeRoomId, msgId, emoji)
                            },
                            onJumpToMessage = { targetId ->
                                val idx = roomMessages.indexOfFirst { it.id == targetId }
                                if (idx >= 0) {
                                    scope.launch {
                                        listState.animateScrollToItem(idx)
                                        highlightedMessageId = targetId
                                        delay(1_600L)
                                        if (highlightedMessageId == targetId) highlightedMessageId = null
                                    }
                                }
                            },
                            onOpenImagesLightbox = { urls, index, caption ->
                                lightboxState = Triple(urls, index, caption)
                            },
                            onPlayVideo = { title, url ->
                                playingVideoTarget = title to url
                            },
                            onRetryFailed = { failedMsg ->
                                onRetryFailedMessage?.invoke(failedMsg)
                            },
                            onOpenMemberProfile = onOpenMemberProfile,
                            pinnedMessageId = pinnedMessageId,
                            searchQuery = inRoomSearchQuery
                        )
                    }

                    val disabledBanner = if (activeRoomDisabled && !portalSession.canAccessManagementChat) {
                        "این اتاق گفتگو توسط مدیریت موقتاً غیرفعال شده است."
                    } else null
                    val banBanner = if (activeUserBan != null && !portalSession.canAccessManagementChat) {
                        if (activeUserBan.muted && !activeUserBan.banned) {
                            "ارسال پیام شما در این اتاق توسط مدیریت محدود (سکوت) شده است."
                        } else {
                            "دسترسی شما به این اتاق توسط مدیریت مسدود شده است."
                        }
                    } else null

                    MessageComposer(
                        activeRoomId = activeRoomId,
                        palette = palette,
                        messageText = messageText,
                        onMessageTextChange = {
                            messageText = it
                            onComposerTextChangedForLinkPreview?.invoke(it)
                        },
                        authToken = portalSession.token,
                        messageType = messageType,
                        attachmentUrl = attachmentUrl,
                        onAttachmentUrlChange = { attachmentUrl = it },
                        showManualUrlField = showManualUrlField,
                        onCloseManualUrlField = {
                            showManualUrlField = false
                            attachmentUrl = ""
                            messageType = "TEXT"
                        },
                        replyTarget = replyTarget,
                        onCancelReply = { replyTarget = null },
                        editingMessage = editingMessage,
                        onCancelEdit = {
                            editingMessage = null
                            messageText = ""
                        },
                        linkPreview = composerLinkPreview,
                        onDismissLinkPreview = { onDismissLinkPreview?.invoke() },
                        chatUploadState = chatUploadState,
                        pendingUploads = pendingChatUploads,
                        stagedAttachments = stagedChatAttachments,
                        onCancelUpload = onCancelUpload,
                        onClearUpload = {
                            onClearUpload()
                            attachmentUrl = ""
                            attachmentName = ""
                            attachmentSizeBytes = 0L
                            attachmentMime = ""
                            messageType = "TEXT"
                        },
                        onCancelPendingTask = onCancelPendingUpload,
                        onRetryPendingTask = onRetryPendingUpload,
                        onRemoveStagedAttachment = onRemoveStagedAttachment,
                        onPreviewStagedImage = { urls, idx ->
                            lightboxState = Triple(urls, idx, "پیش‌نمایش پیش از ارسال")
                        },
                        onOpenAttachmentSheet = { showAttachmentSheet = true },
                        onPickSingleImage = {
                            singlePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickVideo = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        onPickFile = {
                            filePicker.launch(arrayOf("*/*"))
                        },
                        onSendOrSaveMessage = {
                            val editTarget = editingMessage
                            if (editTarget != null) {
                                val cleanEdit = messageText.trim()
                                if (cleanEdit.isNotBlank()) {
                                    onEditMessage?.invoke(editTarget.id, cleanEdit)
                                    editingMessage = null
                                    messageText = ""
                                }
                            } else if (stagedChatAttachments.isNotEmpty() && onPostMessageWithAttachments != null) {
                                val repId = replyTarget?.id.orEmpty()
                                val repPrev = replyTarget?.let {
                                    "${it.senderName}: ${it.text.ifBlank { it.attachmentName.ifBlank { it.messageType } }}".take(80)
                                }.orEmpty()
                                onPostMessageWithAttachments(
                                    activeRoomId,
                                    "IMAGE",
                                    messageText,
                                    stagedChatAttachments,
                                    repId,
                                    repPrev,
                                    replyTarget?.senderName.orEmpty()
                                )
                                messageText = ""
                                draftByRoom[activeRoomId] = ""
                                replyTarget = null
                            } else if (messageText.isNotBlank() || attachmentUrl.isNotBlank()) {
                                val repId = replyTarget?.id.orEmpty()
                                val repPrev = replyTarget?.let {
                                    "${it.senderName}: ${it.text.ifBlank { it.attachmentName.ifBlank { it.messageType } }}".take(80)
                                }.orEmpty()
                                if (onPostMessageExtended != null) {
                                    onPostMessageExtended(
                                        activeRoomId,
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
                                    onPostMessage(activeRoomId, messageType, messageText, attachmentUrl)
                                }
                                messageText = ""
                                draftByRoom[activeRoomId] = ""
                                attachmentUrl = ""
                                attachmentName = ""
                                attachmentSizeBytes = 0L
                                attachmentMime = ""
                                replyTarget = null
                                messageType = "TEXT"
                                showManualUrlField = false
                                onClearUpload()
                            }
                        },
                        onVoiceRecorded = { fileName, bytes, mime, durationSec ->
                            val sendVoice: (String) -> Unit = { resolvedUrl ->
                                if (resolvedUrl.isNotBlank() && !com.example.util.ChatUploadValidator.isEphemeralLocalUrl(resolvedUrl)) {
                                    if (onPostVoiceMessage != null) {
                                        onPostVoiceMessage(activeRoomId, resolvedUrl, fileName, bytes.size.toLong(), durationSec)
                                    } else if (onPostMessageExtended != null) {
                                        onPostMessageExtended(activeRoomId, "VOICE", "پیام صوتی ($durationSec ثانیه)", resolvedUrl, "", "", fileName, bytes.size.toLong(), mime)
                                    } else {
                                        onPostMessage(activeRoomId, "VOICE", "پیام صوتی", resolvedUrl)
                                    }
                                }
                            }
                            onUploadMediaBytes?.invoke(
                                "voice/${activeRoomId.trim().ifBlank { "general" }}",
                                fileName,
                                bytes,
                                mime,
                                "",
                                sendVoice
                            )
                        },
                        isRoomDisabledBanner = disabledBanner,
                        isUserBanBanner = banBanner
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize().background(palette.headerBackground)) {
            val showTopHubTabs = !isFocusedManagementHall && (isSplitPane || openedRoomId.isBlank() || selectedTab == 1)
            if (showTopHubTabs) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = LuxuryBlack,
                    contentColor = GoldLight
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { MokText("اتاق‌های گفتگو و پیام خصوصی", fontWeight = FontWeight.Normal) },
                        modifier = Modifier.testTag("chat_hub_tab_rooms")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { MokText("تولید آثار گروهی", fontWeight = FontWeight.Normal) },
                        modifier = Modifier.testTag("chat_hub_tab_productions")
                    )
                }
            }

            if (selectedTab == 0 || isFocusedManagementHall) {
                if (isSplitPane) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        ChatConversationsList(
                            rooms = allRooms,
                            allMessages = chatMessages,
                            portalSession = portalSession,
                            palette = palette,
                            searchQuery = roomSearchQuery,
                            onSearchQueryChange = { roomSearchQuery = it },
                            selectedCategory = roomCategoryFilter,
                            onSelectedCategoryChange = { roomCategoryFilter = it },
                            canAccessTeamForum = canAccessTeamForum,
                            canManageTeamForum = canManageTeamForum,
                            hasTeamForumMutationHandler = hasTeamForumMutationHandler,
                            activeRoomId = activeRoomId,
                            showActiveHighlight = true,
                            pinnedRoomIds = effectivePinnedRoomIds,
                            onlinePresenceUsers = onlinePresenceUsers,
                            chatOnlineCountByRoom = chatOnlineCountByRoom,
                            typingIndicatorsByRoom = typingIndicatorsByRoom,
                            managedUsers = managedUsers,
                            connectionStatus = chatConnectionStatus,
                            onSelectRoom = { room -> switchRoom(room.id) },
                            onTogglePinRoom = handleTogglePinRoom,
                            onOpenCreateRoom = { showCreateRoomDialog = true },
                            onOpenTeamForumAccess = { showTeamForumAccessDialog = true },
                            modifier = Modifier
                                .width(340.dp)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(palette.headerBorder)
                        )
                        if (activeRoom != null) {
                            renderConversationPane(Modifier.weight(1f).fillMaxHeight())
                        } else {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                MokText(
                                    text = "یک گفتگو را برای شروع انتخاب کنید",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.headerSubtext
                                )
                            }
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = openedRoomId.isNotBlank() || isFocusedManagementHall,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "chatHubPaneTransition",
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) { inConversation ->
                        if (inConversation) {
                            renderConversationPane(Modifier.fillMaxSize())
                        } else {
                            ChatConversationsList(
                                rooms = allRooms,
                                allMessages = chatMessages,
                                portalSession = portalSession,
                                palette = palette,
                                searchQuery = roomSearchQuery,
                                onSearchQueryChange = { roomSearchQuery = it },
                                selectedCategory = roomCategoryFilter,
                                onSelectedCategoryChange = { roomCategoryFilter = it },
                                canAccessTeamForum = canAccessTeamForum,
                                canManageTeamForum = canManageTeamForum,
                                hasTeamForumMutationHandler = hasTeamForumMutationHandler,
                                activeRoomId = activeRoomId,
                                showActiveHighlight = false,
                                pinnedRoomIds = effectivePinnedRoomIds,
                                onlinePresenceUsers = onlinePresenceUsers,
                                chatOnlineCountByRoom = chatOnlineCountByRoom,
                                typingIndicatorsByRoom = typingIndicatorsByRoom,
                                managedUsers = managedUsers,
                                connectionStatus = chatConnectionStatus,
                                onSelectRoom = { room -> switchRoom(room.id) },
                                onTogglePinRoom = handleTogglePinRoom,
                                onOpenCreateRoom = { showCreateRoomDialog = true },
                                onOpenTeamForumAccess = { showTeamForumAccessDialog = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            } else {
                HorizontalDivider(color = palette.headerBorder)
                GroupProductionRequestTab(
                    organizations = organizations.filter { it.active },
                    groupProductions = groupProductions,
                    onSubmitGroupProduction = onSubmitGroupProduction
                )
            }
        }

        // Dialogs & Sheets
        contextMenuTarget?.let { msg ->
            val isMine = msg.isMine || (portalSession.userId.isNotBlank() && msg.senderId == portalSession.userId)
            val canEdit = isMine && msg.deliveryStatus != "PENDING" && msg.deliveryStatus != "FAILED" && msg.text.isNotBlank()
            val canDelete = (isMine && msg.deliveryStatus != "PENDING") || portalSession.isAdminOrOwner
            val canPin = msg.deliveryStatus != "PENDING" && msg.deliveryStatus != "FAILED"
            MessageContextMenuDialog(
                message = msg,
                currentUserId = portalSession.userId,
                isMine = isMine,
                canEdit = canEdit,
                canDelete = canDelete,
                allowedReactions = chatUploadConfig.allowedReactions,
                palette = palette,
                onReact = { emoji -> onToggleReaction(msg.roomId, msg.id, emoji) },
                onReply = {
                    editingMessage = null
                    replyTarget = msg
                },
                onCopy = { UrlUtils.copyToClipboard(context, "پیام MOK", msg.text) },
                onEdit = {
                    replyTarget = null
                    editingMessage = msg
                    messageText = msg.text
                },
                onDelete = {
                    if (onDeleteMessage != null) onDeleteMessage(msg.roomId, msg.id)
                    else onAdminDeleteMessage(msg.roomId, msg.id)
                },
                onForward = { forwardTargets = listOf(msg) },
                onShare = {
                    val shareBody = buildString {
                        if (msg.senderName.isNotBlank()) append("${msg.senderName}: ")
                        append(msg.text.ifBlank { msg.attachmentName.ifBlank { msg.attachmentUrl } })
                    }
                    UrlUtils.shareContent(context, activeRoom?.title ?: "گفتگوی MOK", shareBody)
                },
                onSelect = { selectedMessageIds = selectedMessageIds + msg.id },
                onReport = { reportTarget = msg },
                onBlock = {
                    val blockKey = msg.senderId.ifBlank { msg.senderUsername }
                    if (blockKey.isNotBlank()) onBlockUser(blockKey, msg.senderName)
                },
                onDismiss = { contextMenuTarget = null },
                isPinned = msg.id == pinnedMessageId,
                onPin = if (canPin && activeRoomId.isNotBlank()) {
                    { handleTogglePinMessage(activeRoomId, msg.id) }
                } else null
            )
        }

        if (forwardTargets.isNotEmpty()) {
            val eligibleRooms = allRooms.filter { it.id != activeRoomId }
            ForwardRoomPickerDialog(
                rooms = eligibleRooms.ifEmpty { allRooms },
                messageCount = forwardTargets.size,
                palette = palette,
                onSelectRoom = { targetRoom ->
                    onForwardMessages?.invoke(forwardTargets, targetRoom.id)
                    forwardTargets = emptyList()
                    selectedMessageIds = emptySet()
                },
                onDismiss = { forwardTargets = emptyList() }
            )
        }

        if (showAttachmentSheet) {
            ChatAttachmentPickerSheet(
                uploadConfig = chatUploadConfig,
                palette = palette,
                onPickSingleImage = {
                    singlePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPickMultipleImages = {
                    multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPickVideo = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                onPickDocument = { filePicker.launch(arrayOf("*/*")) },
                onAttachManualLink = {
                    showManualUrlField = true
                    if (messageType == "TEXT") messageType = "WORK_SHARE"
                },
                onDismiss = { showAttachmentSheet = false }
            )
        }

        if (showChatSettingsDialog) {
            ChatSettingsScreenDialog(
                currentPreferences = chatAppearancePreferences,
                onApplyPreferences = onUpdateChatAppearance,
                onUploadCustomBackground = onUploadCustomChatBackground,
                onDismiss = { showChatSettingsDialog = false },
                authToken = portalSession.token,
                pendingUploadedCustomUrl = stagedCustomChatBackgroundUrl,
                onClearPendingCustomUrl = onClearStagedCustomChatBackground
            )
        }

        lightboxState?.let { (urls, initialIndex, caption) ->
            ChatImageLightboxDialog(
                imageUrls = urls,
                initialIndex = initialIndex,
                caption = caption,
                authToken = portalSession.token,
                onDismiss = { lightboxState = null }
            )
        }

        if (showCreateRoomDialog) {
            CreateChatRoomDialog(
                onCreateRoom = onCreateRoom,
                onCreateRoomExtended = onCreateRoomExtended,
                onDismiss = { showCreateRoomDialog = false }
            )
        }

        if (showMembersDialog && activeRoom != null) {
            ChatRoomMembersDialog(
                activeRoom = activeRoom,
                portalSession = portalSession,
                managedUsers = managedUsers,
                onManageMembers = onManageMembers,
                onDismiss = { showMembersDialog = false }
            )
        }

        reportTarget?.let { target ->
            ReportChatViolationDialog(
                target = target,
                onSubmitReport = onReportViolation,
                onDismiss = { reportTarget = null }
            )
        }

        if (showTeamForumAccessDialog && canManageTeamForum && hasTeamForumMutationHandler) {
            TeamForumAccessDialog(
                teamForumAuthorizedUserIds = teamForumAuthorizedUserIds,
                managedUsers = managedUsers,
                onUpdateTeamForumAccess = onUpdateTeamForumAccess ?: { uid, grant ->
                    onChangeTeamForumMemberAccess?.invoke(uid, if (grant) "GRANT" else "REVOKE")
                    Unit
                },
                onDismiss = { showTeamForumAccessDialog = false },
                teamForumMembers = teamForumMembers,
                lookupResults = teamForumLookupResults,
                lookupLoading = teamForumLookupLoading,
                lookupError = teamForumLookupError,
                onLookupUsers = onLookupTeamForumUsers,
                onClearLookup = onClearTeamForumLookup,
                onChangeMemberAccess = onChangeTeamForumMemberAccess
            )
        }

        playingVideoTarget?.let { (vTitle, vUrl) ->
            VideoPlayerDialog(
                title = vTitle,
                videoUrl = vUrl,
                isLiveStream = false,
                authToken = portalSession.token,
                onDismiss = { playingVideoTarget = null }
            )
        }
    }
}
