package com.example.ui.components.socialspace

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatConnectionStatus
import com.example.data.model.ChatLinkPreview
import com.example.data.model.ChatMessage
import com.example.data.model.ChatModerationState
import com.example.data.model.ChatPendingUploadTask
import com.example.data.model.ChatTypingIndicator
import com.example.data.model.ChatUploadConfig
import com.example.data.model.ChatUploadState
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.PortalAuthSession
import com.example.data.model.SocialSpaceMyMembership
import com.example.data.model.SocialSpacePermissions
import com.example.data.model.UserRole
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.chat.ChatAttachmentPickerSheet
import com.example.ui.components.chat.ChatBackgroundLayer
import com.example.ui.components.chat.ChatImageLightboxDialog
import com.example.ui.components.chat.MessageComposer
import com.example.ui.components.chat.MessageContextMenuDialog
import com.example.ui.components.chat.MessageList
import com.example.ui.components.chat.rememberChatPalette
import com.example.ui.viewmodel.BetmoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.InputStream

@Immutable
data class SocialSpaceChatState(
    val messages: List<ChatMessage> = emptyList(),
    val hasMore: Boolean = false,
    val onlineCount: Int = 0,
    val onlinePresenceUsers: List<OnlinePresenceUser> = emptyList(),
    val chatModerationState: ChatModerationState = ChatModerationState(),
    val chatUploadConfig: ChatUploadConfig = ChatUploadConfig(),
    val chatUploadState: ChatUploadState = ChatUploadState.Idle,
    val pendingUploads: List<ChatPendingUploadTask> = emptyList(),
    val stagedAttachments: List<ChatAttachmentItem> = emptyList(),
    val linkPreview: ChatLinkPreview? = null,
    val typingIndicators: List<ChatTypingIndicator> = emptyList(),
    val connectionStatus: ChatConnectionStatus = ChatConnectionStatus.IDLE,
    val appearancePreferences: ChatAppearancePreferences = ChatAppearancePreferences(),
    val pinnedMessageId: String = ""
)

data class SocialSpaceChatCallbacks(
    val onEnterRoom: (roomId: String) -> Unit = {},
    val onLeaveRoom: () -> Unit = {},
    val onSendMessage: (
        roomId: String,
        messageType: String,
        text: String,
        attachmentUrl: String,
        attachmentName: String,
        attachmentSizeBytes: Long,
        attachmentMime: String,
        replyToId: String,
        replyPreview: String,
        replyToSenderName: String,
        attachments: List<ChatAttachmentItem>
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    val onEditMessage: (messageId: String, newText: String) -> Unit = { _, _ -> },
    val onDeleteMessage: (roomId: String, messageId: String) -> Unit = { _, _ -> },
    val onToggleReaction: (roomId: String, messageId: String, emoji: String) -> Unit = { _, _, _ -> },
    val onTogglePin: (roomId: String, messageId: String) -> Unit = { _, _ -> },
    val onRetryFailed: (ChatMessage) -> Unit = {},
    val onLoadOlder: (roomId: String, beforeId: String) -> Unit = { _, _ -> },
    val onAcceptChatRules: () -> Unit = {},
    val onOpenMemberProfile: (identifier: String, displayName: String, username: String, avatarUrl: String, roleLabel: String) -> Unit = { _, _, _, _, _ -> },
    val onReportMessage: (roomId: String, messageId: String, senderId: String, senderName: String, reason: String, senderUsername: String) -> Unit = { _, _, _, _, _, _ -> },
    val onBlockSender: (senderId: String, senderName: String, senderUsername: String) -> Unit = { _, _, _ -> },
    val onTypingChanged: (roomId: String, isTyping: Boolean) -> Unit = { _, _ -> },
    val onComposerTextChanged: (String) -> Unit = {},
    val onDismissLinkPreview: () -> Unit = {},
    val onUploadSingle: (roomId: String, fileName: String, sizeBytes: Long, mimeType: String, openStream: () -> InputStream?) -> Unit = { _, _, _, _, _ -> },
    val onUploadMultiple: (roomId: String, items: List<BetmoViewModel.PickedChatUploadItem>) -> Unit = { _, _ -> },
    val onVoiceRecorded: (roomId: String, fileName: String, bytes: ByteArray, mimeType: String, durationSec: Int) -> Unit = { _, _, _, _, _ -> },
    val onCancelUpload: () -> Unit = {},
    val onClearUpload: () -> Unit = {},
    val onCancelPendingTask: (String) -> Unit = {},
    val onRetryPendingTask: (String) -> Unit = {},
    val onRemoveStagedAttachment: (String) -> Unit = {},
    val onOpenFullChat: (roomId: String) -> Unit = {}
)

@Composable
fun SocialSpaceConversationPane(
    roomId: String,
    isManagerChat: Boolean,
    portalSession: PortalAuthSession,
    myMembership: SocialSpaceMyMembership,
    permissions: SocialSpacePermissions,
    chatState: SocialSpaceChatState,
    callbacks: SocialSpaceChatCallbacks,
    palette: SocialSpacePalette,
    onOpenAuth: () -> Unit,
    onJoinOrRequest: () -> Unit,
    sectionType: String = "",
    spaceTitle: String = "",
    btmoMembershipGate: com.example.data.model.BtmoMembershipGateState? = null,
    onOpenBtmoMembership: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val chatPalette = rememberChatPalette(chatState.appearancePreferences.themeMode)

    val isPrivilegedAdmin = portalSession.authenticated &&
        !portalSession.isRevoked &&
        portalSession.isAdminSession &&
        (portalSession.role == UserRole.OWNER || portalSession.role == UserRole.ADMIN)
    val canRead = isPrivilegedAdmin || if (isManagerChat) permissions.canAccessManagerChat else permissions.canReadPublicChat
    val canPost = isPrivilegedAdmin || if (isManagerChat) permissions.canPostManagerChat else permissions.canPostPublicChat
    val isBlocked = !isPrivilegedAdmin && (myMembership.isBlocked || myMembership.status.equals("BLOCKED", true))

    if (isManagerChat && !(isPrivilegedAdmin || permissions.canAccessManagerChat)) {
        LockedConversationCard(
            icon = Icons.Default.Lock,
            title = "گفتگوی اختصاصی مدیران",
            subtitle = "گفتگوی مدیران ویژه مدیر اصلی، مدیر مجموعه و مدیران گفتگوی این مجموعه است.",
            ctaLabel = null,
            palette = palette,
            onCtaClick = {},
            modifier = modifier.testTag("social_space_manager_chat_locked")
        )
        return
    }

    val normSectionType = sectionType.uppercase()
    val isBtmoGatedSpace = normSectionType == "CLUB" || normSectionType == "HOUSE"
    val isBtmoApproved = btmoMembershipGate?.canApplyForPerformance == true
    val isBtmoChatLocked = !isManagerChat && isBtmoGatedSpace && !isPrivilegedAdmin && !isBtmoApproved

    if (!canRead || roomId.isBlank() || isBtmoChatLocked) {
        val (icon, title, subtitle, cta, action) = when {
            isBlocked -> LockedCardSpec(
                Icons.Default.Block,
                "دسترسی شما مسدود شده است",
                myMembership.blockReason.ifBlank { "امکان مشاهده یا ارسال پیام در گفتگوی این مجموعه برای شما محدود شده است." },
                null
            ) {}
            isBtmoChatLocked -> {
                val gateStatus = btmoMembershipGate?.status ?: com.example.data.model.BtmoGateMembershipStatus.NOT_REGISTERED
                val isHouse = normSectionType == "HOUSE"
                val baseMsg = if (isHouse) {
                    val label = spaceTitle.ifBlank { "این خانه موسیقی" }
                    "برای ورود به گفتگوی $label و مشاهده و مشارکت در بحث‌های عمومی، باید عضویت تأییدشده در BTMO داشته باشید."
                } else {
                    "برای ورود به گفتگوی این کلوب و مشارکت در بحث‌های عمومی، باید عضویت تأییدشده در BTMO داشته باشید."
                }
                when (gateStatus) {
                    com.example.data.model.BtmoGateMembershipStatus.PENDING -> LockedCardSpec(
                        Icons.Default.Lock,
                        "عضویت BTMO در انتظار بررسی",
                        "درخواست عضویت شما در BTMO ثبت شده و در انتظار بررسی کارشناس است. پس از تأیید، گفتگوی عمومی باز می‌شود.",
                        "پیگیری در BTMO",
                        onOpenBtmoMembership
                    )
                    com.example.data.model.BtmoGateMembershipStatus.REJECTED -> LockedCardSpec(
                        Icons.Default.Lock,
                        "عضویت BTMO تأیید نشده است",
                        btmoMembershipGate?.rejectionReason.orEmpty().let { r ->
                            if (r.isNotBlank()) "درخواست عضویت شما در BTMO تأیید نشده است. دلیل: $r"
                            else "درخواست عضویت شما در BTMO تأیید نشده است."
                        },
                        "اصلاح در BTMO",
                        onOpenBtmoMembership
                    )
                    com.example.data.model.BtmoGateMembershipStatus.SUSPENDED -> LockedCardSpec(
                        Icons.Default.Lock,
                        "عضویت BTMO غیرفعال یا منقضی است",
                        btmoMembershipGate?.deactivationReason.orEmpty().ifBlank {
                            "عضویت BTMO شما در حال حاضر غیرفعال یا منقضی شده است."
                        },
                        "بررسی در BTMO",
                        onOpenBtmoMembership
                    )
                    else -> LockedCardSpec(
                        Icons.Default.Lock,
                        "گفتگوی عمومی قفل است",
                        baseMsg,
                        "عضویت در BTMO",
                        onOpenBtmoMembership
                    )
                }
            }
            !portalSession.authenticated -> LockedCardSpec(
                Icons.Default.Forum,
                "برای ورود به گفتگو وارد شوید",
                "برای مشاهده و مشارکت در گفتگوی عمومی این مجموعه ابتدا وارد حساب کاربری خود شوید.",
                "ورود به حساب",
                onOpenAuth
            )
            myMembership.status.equals("PENDING", true) || myMembership.status.equals("UNDER_REVIEW", true) -> LockedCardSpec(
                Icons.Default.Lock,
                "درخواست عضویت در انتظار تأیید",
                "پس از تأیید مدیران مجموعه، دسترسی شما به گفتگوی عمومی به‌صورت خودکار فعال می‌شود.",
                null
            ) {}
            else -> LockedCardSpec(
                Icons.Default.Lock,
                "گفتگوی ویژه اعضای مجموعه",
                "برای مطالعه و ارسال پیام در گفتگوی عمومی، عضویت خود در این مجموعه را ثبت کنید.",
                "عضویت در مجموعه",
                onJoinOrRequest
            )
        }
        LockedConversationCard(
            icon = icon,
            title = title,
            subtitle = subtitle,
            ctaLabel = cta,
            palette = palette,
            onCtaClick = action,
            modifier = modifier.testTag("social_space_chat_locked")
        )
        return
    }

    val roomMessages = remember(chatState.messages, roomId, chatState.chatModerationState.deletedMessageIds) {
        chatState.messages
            .filter { it.roomId == roomId && it.id !in chatState.chatModerationState.deletedMessageIds }
            .sortedBy { it.createdAtEpochMs }
    }
    val listState = rememberLazyListState()

    var searchOpen by remember(roomId) { mutableStateOf(false) }
    var searchQuery by remember(roomId) { mutableStateOf("") }
    var activeMatchCursor by remember(roomId) { mutableIntStateOf(0) }
    var highlightedMessageId by remember(roomId) { mutableStateOf<String?>(null) }
    var selectedMessageIds by remember(roomId) { mutableStateOf<Set<String>>(emptySet()) }
    var contextMenuMessage by remember(roomId) { mutableStateOf<ChatMessage?>(null) }

    var messageText by remember(roomId) { mutableStateOf("") }
    var messageType by remember(roomId) { mutableStateOf("TEXT") }
    var attachmentUrl by remember(roomId) { mutableStateOf("") }
    var attachmentName by remember(roomId) { mutableStateOf("") }
    var attachmentMime by remember(roomId) { mutableStateOf("") }
    var attachmentSizeBytes by remember(roomId) { mutableStateOf(0L) }
    var showManualUrlField by remember(roomId) { mutableStateOf(false) }
    var replyTarget by remember(roomId) { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember(roomId) { mutableStateOf<ChatMessage?>(null) }
    var postAsAnnouncement by remember(roomId) { mutableStateOf(false) }
    var showAttachmentSheet by remember(roomId) { mutableStateOf(false) }

    var lightboxState by remember { mutableStateOf<Triple<List<String>, Int, String>?>(null) }
    var videoPlayerState by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(chatState.chatUploadState) {
        val st = chatState.chatUploadState
        if (st is ChatUploadState.Ready) {
            attachmentUrl = st.url
            attachmentName = st.fileName
            attachmentMime = st.mimeType
            attachmentSizeBytes = st.sizeBytes
            if (!postAsAnnouncement) {
                messageType = when {
                    st.mimeType.startsWith("image/", true) -> "IMAGE"
                    st.mimeType.startsWith("video/", true) -> "VIDEO"
                    st.mimeType.startsWith("audio/", true) -> "VOICE"
                    else -> "FILE"
                }
            }
        }
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(2200L)
            highlightedMessageId = null
        }
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val matchingMessageIds = remember(roomMessages, normalizedQuery) {
        if (normalizedQuery.isEmpty()) emptyList()
        else roomMessages.filter { msg ->
            msg.text.lowercase().contains(normalizedQuery) ||
                msg.senderName.lowercase().contains(normalizedQuery) ||
                msg.attachmentName.lowercase().contains(normalizedQuery)
        }.map { it.id }
    }

    fun jumpToMessage(targetId: String) {
        val idx = roomMessages.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            highlightedMessageId = targetId
            scope.launch {
                runCatching { listState.animateScrollToItem(idx) }
            }
        }
    }

    fun shareText(text: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری پیام"))
        }
    }

    val singleImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val meta = queryPickedUriMeta(context, uri)
            callbacks.onUploadSingle(roomId, meta.fileName, meta.sizeBytes, meta.mimeType) {
                runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            }
        }
    }
    val multiImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) {
            val items = uris.map { uri ->
                val meta = queryPickedUriMeta(context, uri)
                BetmoViewModel.PickedChatUploadItem(
                    fileName = meta.fileName,
                    sizeBytes = meta.sizeBytes,
                    mimeType = meta.mimeType,
                    localUriString = uri.toString(),
                    openStream = { runCatching { context.contentResolver.openInputStream(uri) }.getOrNull() }
                )
            }
            callbacks.onUploadMultiple(roomId, items)
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val meta = queryPickedUriMeta(context, uri)
            callbacks.onUploadSingle(roomId, meta.fileName, meta.sizeBytes, meta.mimeType) {
                runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            }
        }
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val meta = queryPickedUriMeta(context, uri)
            callbacks.onUploadSingle(roomId, meta.fileName, meta.sizeBytes, meta.mimeType) {
                runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            }
        }
    }

    val pinnedMessage = remember(roomMessages, chatState.pinnedMessageId) {
        chatState.pinnedMessageId.takeIf { it.isNotBlank() }?.let { pid ->
            roomMessages.firstOrNull { it.id == pid }
        }
    }

    val typingNames = remember(chatState.typingIndicators) {
        chatState.typingIndicators.mapNotNull { it.displayName.takeIf(String::isNotBlank) }.distinct()
    }
    val subtitleText = when {
        typingNames.isNotEmpty() -> "${typingNames.take(2).joinToString(" و ")} در حال نوشتن..."
        chatState.onlineCount > 0 -> "${formatPersianNumber(chatState.onlineCount)} آنلاین • ${chatState.connectionStatus.labelFa}"
        else -> chatState.connectionStatus.labelFa
    }

    val needsRulesAcceptance = !isManagerChat && canPost && !portalSession.chatRulesAccepted && !portalSession.isAdminSession
    val activeBan = chatState.chatModerationState.banFor(roomId, portalSession.userId)
    val isRoomDisabled = chatState.chatModerationState.isRoomDisabled(roomId)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isManagerChat) "social_space_manager_chat_pane" else "social_space_public_chat_pane"),
        shape = RoundedCornerShape(20.dp),
        color = palette.cardBackground,
        border = BorderStroke(1.dp, palette.cardBorder),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Conversation toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(chatPalette.headerBackground)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.activeBlueContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isManagerChat) Icons.Default.AdminPanelSettings else Icons.Default.Forum,
                        contentDescription = null,
                        tint = palette.activeBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    MokText(
                        text = if (isManagerChat) "گفتگوی مدیران" else "گفتگوی عمومی",
                        style = MaterialTheme.typography.titleSmall,
                        color = chatPalette.headerContent,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        cmsRole = MokCmsTextRole.TITLE
                    )
                    MokText(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (typingNames.isNotEmpty()) palette.activeBlue else chatPalette.headerSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        cmsEditable = false
                    )
                }
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier.testTag("social_space_chat_search_btn")
                ) {
                    Icon(Icons.Default.Search, contentDescription = "جستجو در گفتگو", tint = chatPalette.headerContent)
                }
                IconButton(
                    onClick = { callbacks.onOpenFullChat(roomId) },
                    modifier = Modifier.testTag("social_space_chat_fullscreen_btn")
                ) {
                    Icon(Icons.Default.OpenInFull, contentDescription = "نمای تمام‌صفحه گفتگو", tint = chatPalette.headerContent)
                }
            }
            HorizontalDivider(color = chatPalette.headerBorder)

            // Multi-select action bar
            AnimatedVisibility(visible = selectedMessageIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.activeBlueContainer)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = formatPersianNumber(selectedMessageIds.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.activeBlue,
                            fontWeight = FontWeight.Normal,
                            cmsEditable = false
                        )
                        MokText(
                            text = "پیام انتخاب‌شده",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.activeBlue,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    IconButton(onClick = {
                        val combined = roomMessages
                            .filter { it.id in selectedMessageIds }
                            .joinToString("\n") { "${it.senderName}: ${it.text}" }
                        clipboard.setText(AnnotatedString(combined))
                        Toast.makeText(context, "متن پیام‌ها کپی شد.", Toast.LENGTH_SHORT).show()
                        selectedMessageIds = emptySet()
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "کپی پیام‌های انتخاب‌شده", tint = palette.activeBlue)
                    }
                    IconButton(onClick = { selectedMessageIds = emptySet() }) {
                        Icon(Icons.Default.Close, contentDescription = "لغو انتخاب", tint = palette.activeBlue)
                    }
                }
            }

            // Inline search bar
            AnimatedVisibility(visible = searchOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.cardElevated)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            activeMatchCursor = 0
                        },
                        placeholder = { MokText("جستجو در پیام‌ها...", cmsRole = MokCmsTextRole.PLACEHOLDER) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("social_space_chat_search_input")
                    )
                    if (normalizedQuery.isNotEmpty()) {
                        val countLabel = if (matchingMessageIds.isEmpty()) "۰" else {
                            val clamped = activeMatchCursor.coerceIn(0, matchingMessageIds.lastIndex)
                            "${clamped + 1}/${matchingMessageIds.size}"
                        }
                        MokText(
                            text = formatPersianDigits(countLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            cmsEditable = false,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = {
                                if (matchingMessageIds.isNotEmpty()) {
                                    activeMatchCursor = (activeMatchCursor - 1).floorMod(matchingMessageIds.size)
                                    jumpToMessage(matchingMessageIds[activeMatchCursor])
                                }
                            }
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "نتیجه قبلی")
                        }
                        IconButton(
                            onClick = {
                                if (matchingMessageIds.isNotEmpty()) {
                                    activeMatchCursor = (activeMatchCursor + 1).floorMod(matchingMessageIds.size)
                                    jumpToMessage(matchingMessageIds[activeMatchCursor])
                                }
                            }
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "نتیجه بعدی")
                        }
                    }
                    IconButton(onClick = {
                        searchQuery = ""
                        searchOpen = false
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "بستن جستجو")
                    }
                }
            }

            // Pinned message banner
            if (pinnedMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.activeBlueContainer.copy(alpha = 0.72f))
                        .clickable { jumpToMessage(pinnedMessage.id) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("social_space_pinned_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.PushPin, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(17.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MokText(
                                text = "پیام سنجاق‌شده",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.activeBlue,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1
                            )
                            MokText(
                                text = "• ${pinnedMessage.senderName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.activeBlue,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                cmsEditable = false
                            )
                        }
                        MokText(
                            text = pinnedMessage.text.ifBlank { pinnedMessage.attachmentName.ifBlank { "پیوست" } },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            cmsEditable = false
                        )
                    }
                    if (permissions.canPinMessages) {
                        IconButton(onClick = { callbacks.onTogglePin(roomId, pinnedMessage.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "برداشتن سنجاق پیام", tint = palette.textSecondary)
                        }
                    }
                }
                HorizontalDivider(color = palette.activeBlue.copy(alpha = 0.2f))
            }

            // Chat rules acceptance banner
            if (needsRulesAcceptance) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.subtleSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(18.dp))
                    MokText(
                        text = "برای ارسال پیام، قوانین احترام و گفتگوی سالم MOK را بپذیرید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = callbacks.onAcceptChatRules) {
                        MokText(
                            "پذیرش قوانین گفتگو",
                            fontWeight = FontWeight.Normal,
                            color = palette.activeBlue,
                            cmsRole = MokCmsTextRole.BUTTON_LABEL
                        )
                    }
                }
            }

            // Messages list
            ChatBackgroundLayer(
                preferences = chatState.appearancePreferences,
                palette = chatPalette,
                authToken = portalSession.token,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (roomMessages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SocialSpaceEmptyCard(
                            icon = if (isManagerChat) Icons.Default.AdminPanelSettings else Icons.Default.Forum,
                            title = if (isManagerChat) "گفتگوی مدیران آماده است" else "هنوز پیامی ارسال نشده است",
                            subtitle = if (canPost) "اولین پیام این گفتگو را بنویسید." else "پیام‌های جدید در این بخش نمایش داده می‌شوند.",
                            palette = palette
                        )
                    }
                } else {
                    MessageList(
                        messages = roomMessages,
                        activeRoomId = roomId,
                        hasMoreMessages = chatState.hasMore,
                        listState = listState,
                        palette = chatPalette,
                        portalSession = portalSession,
                        onlinePresenceUsers = chatState.onlinePresenceUsers,
                        selectedMessageIds = selectedMessageIds,
                        highlightedMessageId = highlightedMessageId,
                        onLoadOlderMessages = if (chatState.hasMore && roomMessages.isNotEmpty()) {
                            { callbacks.onLoadOlder(roomId, roomMessages.first().id) }
                        } else null,
                        onOpenContextMenu = { msg -> contextMenuMessage = msg },
                        onToggleSelect = { msg ->
                            selectedMessageIds = if (msg.id in selectedMessageIds) {
                                selectedMessageIds - msg.id
                            } else {
                                selectedMessageIds + msg.id
                            }
                        },
                        onToggleReaction = { messageId, emoji ->
                            callbacks.onToggleReaction(roomId, messageId, emoji)
                        },
                        onJumpToMessage = ::jumpToMessage,
                        onOpenImagesLightbox = { urls, index, caption ->
                            lightboxState = Triple(urls, index, caption)
                        },
                        onPlayVideo = { title, url ->
                            videoPlayerState = title to url
                        },
                        onRetryFailed = callbacks.onRetryFailed,
                        onOpenMemberProfile = callbacks.onOpenMemberProfile,
                        pinnedMessageId = chatState.pinnedMessageId,
                        searchQuery = searchQuery,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Optional announcement mode toggle for authorized managers in public chat
            if (canPost && !isManagerChat && permissions.canManageAnnouncements && !needsRulesAcceptance) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(chatPalette.composerBackground)
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = postAsAnnouncement,
                        onClick = { postAsAnnouncement = !postAsAnnouncement },
                        label = {
                            MokText(
                                "ارسال به‌عنوان اطلاعیه رسمی",
                                style = MaterialTheme.typography.labelSmall,
                                cmsRole = MokCmsTextRole.BUTTON_LABEL
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.activeBlueContainer,
                            selectedLabelColor = palette.activeBlue,
                            selectedLeadingIconColor = palette.activeBlue
                        )
                    )
                }
            }

            // Composer or read-only banner
            if (canPost && !needsRulesAcceptance) {
                MessageComposer(
                    activeRoomId = roomId,
                    palette = chatPalette,
                    messageText = messageText,
                    onMessageTextChange = { next ->
                        messageText = next
                        callbacks.onComposerTextChanged(next)
                        callbacks.onTypingChanged(roomId, next.isNotBlank())
                    },
                    messageType = if (postAsAnnouncement && !isManagerChat) "ANNOUNCEMENT" else messageType,
                    attachmentUrl = attachmentUrl,
                    onAttachmentUrlChange = { attachmentUrl = it },
                    showManualUrlField = showManualUrlField,
                    onCloseManualUrlField = { showManualUrlField = false },
                    replyTarget = replyTarget,
                    onCancelReply = { replyTarget = null },
                    editingMessage = editingMessage,
                    onCancelEdit = {
                        editingMessage = null
                        messageText = ""
                    },
                    linkPreview = chatState.linkPreview,
                    onDismissLinkPreview = callbacks.onDismissLinkPreview,
                    chatUploadState = chatState.chatUploadState,
                    pendingUploads = chatState.pendingUploads.filter { it.roomId == roomId },
                    stagedAttachments = chatState.stagedAttachments,
                    onCancelUpload = callbacks.onCancelUpload,
                    onClearUpload = {
                        callbacks.onClearUpload()
                        attachmentUrl = ""
                        attachmentName = ""
                        attachmentMime = ""
                        attachmentSizeBytes = 0L
                        messageType = "TEXT"
                    },
                    onCancelPendingTask = callbacks.onCancelPendingTask,
                    onRetryPendingTask = callbacks.onRetryPendingTask,
                    onRemoveStagedAttachment = callbacks.onRemoveStagedAttachment,
                    onPreviewStagedImage = { urls, idx -> lightboxState = Triple(urls, idx, "") },
                    onOpenAttachmentSheet = { showAttachmentSheet = true },
                    onPickSingleImage = { singleImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onPickVideo = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                    onPickFile = { documentPicker.launch(arrayOf("*/*")) },
                    onSendOrSaveMessage = {
                        val trimmed = messageText.trim()
                        val editing = editingMessage
                        if (editing != null) {
                            if (trimmed.isNotBlank()) {
                                callbacks.onEditMessage(editing.id, trimmed)
                            }
                            editingMessage = null
                            messageText = ""
                            return@MessageComposer
                        }
                        val hasStaged = chatState.stagedAttachments.isNotEmpty()
                        val hasSingle = attachmentUrl.isNotBlank()
                        if (trimmed.isBlank() && !hasStaged && !hasSingle) return@MessageComposer
                        val effectiveType = when {
                            postAsAnnouncement && !isManagerChat -> "ANNOUNCEMENT"
                            hasStaged -> "IMAGE"
                            hasSingle && messageType != "TEXT" -> messageType
                            hasSingle -> "FILE"
                            else -> "TEXT"
                        }
                        callbacks.onSendMessage(
                            roomId,
                            effectiveType,
                            trimmed,
                            attachmentUrl.ifBlank { chatState.stagedAttachments.firstOrNull()?.url.orEmpty() },
                            attachmentName.ifBlank { chatState.stagedAttachments.firstOrNull()?.name.orEmpty() },
                            if (attachmentSizeBytes > 0L) attachmentSizeBytes else chatState.stagedAttachments.sumOf { it.sizeBytes },
                            attachmentMime.ifBlank { chatState.stagedAttachments.firstOrNull()?.mimeType.orEmpty() },
                            replyTarget?.id.orEmpty(),
                            replyTarget?.text.orEmpty().take(120),
                            replyTarget?.senderName.orEmpty(),
                            chatState.stagedAttachments
                        )
                        messageText = ""
                        attachmentUrl = ""
                        attachmentName = ""
                        attachmentMime = ""
                        attachmentSizeBytes = 0L
                        messageType = "TEXT"
                        showManualUrlField = false
                        replyTarget = null
                        postAsAnnouncement = false
                        callbacks.onTypingChanged(roomId, false)
                        callbacks.onClearUpload()
                    },
                    onVoiceRecorded = { fName, bytes, mime, dur ->
                        callbacks.onVoiceRecorded(roomId, fName, bytes, mime, dur)
                    },
                    isRoomDisabledBanner = if (isRoomDisabled) "ارسال پیام در این گفتگو موقتاً توسط مدیریت غیرفعال شده است." else null,
                    isUserBanBanner = if (isBlocked || activeBan != null) {
                        myMembership.blockReason.ifBlank { "ارسال پیام برای حساب شما در این گفتگو محدود شده است." }
                    } else null,
                    authToken = portalSession.token
                )
            } else if (!canPost) {
                Surface(
                    color = palette.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = if (!portalSession.authenticated) "برای ارسال پیام وارد حساب کاربری خود شوید." else "فقط اعضای مجاز می‌توانند در این گفتگو پیام ارسال کنند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }

    contextMenuMessage?.let { msg ->
        val isMine = msg.isMine || (portalSession.userId.isNotBlank() &&
            (msg.senderId == portalSession.userId || msg.senderId == "admin:${portalSession.userId}"))
        val canDelete = isMine || (permissions.canModerateMessages &&
            (!msg.messageType.equals("ANNOUNCEMENT", true) || permissions.canManageAnnouncements))
        MessageContextMenuDialog(
            message = msg,
            currentUserId = portalSession.userId,
            isMine = isMine,
            canEdit = isMine && !msg.messageType.equals("VOICE", true),
            canDelete = canDelete,
            allowedReactions = chatState.chatUploadConfig.allowedReactions,
            palette = chatPalette,
            onReact = { emoji ->
                callbacks.onToggleReaction(roomId, msg.id, emoji)
                contextMenuMessage = null
            },
            onReply = {
                replyTarget = msg
                editingMessage = null
                contextMenuMessage = null
            },
            onCopy = {
                clipboard.setText(AnnotatedString(msg.text.ifBlank { msg.attachmentUrl }))
                Toast.makeText(context, "پیام کپی شد.", Toast.LENGTH_SHORT).show()
                contextMenuMessage = null
            },
            onEdit = {
                editingMessage = msg
                replyTarget = null
                messageText = msg.text
                contextMenuMessage = null
            },
            onDelete = {
                callbacks.onDeleteMessage(roomId, msg.id)
                contextMenuMessage = null
            },
            onForward = {
                shareText(msg.text.ifBlank { msg.attachmentName })
                contextMenuMessage = null
            },
            onShare = {
                shareText(msg.text.ifBlank { msg.attachmentName })
                contextMenuMessage = null
            },
            onSelect = {
                selectedMessageIds = selectedMessageIds + msg.id
                contextMenuMessage = null
            },
            onReport = {
                callbacks.onReportMessage(
                    roomId,
                    msg.id,
                    msg.senderId,
                    msg.senderName,
                    "گزارش پیام از فضای مجموعه",
                    msg.senderUsername
                )
                contextMenuMessage = null
            },
            onBlock = {
                callbacks.onBlockSender(msg.senderId, msg.senderName, msg.senderUsername)
                contextMenuMessage = null
            },
            onDismiss = { contextMenuMessage = null },
            isPinned = chatState.pinnedMessageId == msg.id,
            onPin = if (permissions.canPinMessages) {
                {
                    callbacks.onTogglePin(roomId, msg.id)
                    contextMenuMessage = null
                }
            } else null
        )
    }

    if (showAttachmentSheet) {
        ChatAttachmentPickerSheet(
            uploadConfig = chatState.chatUploadConfig,
            palette = chatPalette,
            onPickSingleImage = {
                showAttachmentSheet = false
                singleImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickMultipleImages = {
                showAttachmentSheet = false
                multiImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickVideo = {
                showAttachmentSheet = false
                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onPickDocument = {
                showAttachmentSheet = false
                documentPicker.launch(arrayOf("*/*"))
            },
            onAttachManualLink = {
                showAttachmentSheet = false
                showManualUrlField = true
            },
            onDismiss = { showAttachmentSheet = false }
        )
    }

    lightboxState?.let { (urls, idx, caption) ->
        ChatImageLightboxDialog(
            imageUrls = urls,
            initialIndex = idx,
            caption = caption,
            authToken = portalSession.token,
            onDismiss = { lightboxState = null }
        )
    }

    videoPlayerState?.let { (title, url) ->
        VideoPlayerDialog(
            title = title,
            videoUrl = url,
            authToken = portalSession.token,
            onDismiss = { videoPlayerState = null }
        )
    }
}

private data class LockedCardSpec(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    val ctaLabel: String?,
    val action: () -> Unit
)

@Composable
private fun LockedConversationCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String?,
    palette: SocialSpacePalette,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.cardBackground,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(palette.activeBlueContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(28.dp))
            }
            MokText(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                fontWeight = FontWeight.Normal,
                cmsRole = MokCmsTextRole.TITLE
            )
            MokText(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            if (!ctaLabel.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onCtaClick,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.activeBlue, contentColor = palette.onActiveBlue)
                ) {
                    MokText(ctaLabel, fontWeight = FontWeight.Normal, cmsRole = MokCmsTextRole.BUTTON_LABEL)
                }
            }
        }
    }
}

private fun Int.floorMod(mod: Int): Int {
    if (mod <= 0) return 0
    val r = this % mod
    return if (r < 0) r + mod else r
}
