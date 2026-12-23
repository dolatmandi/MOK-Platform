package com.example.ui.screens

import com.example.ui.cms.MokText

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatThemeMode
import com.example.data.model.ClubPublicProgram
import com.example.data.model.CommunityRole
import com.example.data.model.InternalBanner
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.SocialSpaceAnnouncement
import com.example.data.model.SocialSpaceBlockedMember
import com.example.data.model.SocialSpaceExclusiveItem
import com.example.data.model.SocialSpaceIdUtils
import com.example.data.model.SocialSpaceMember
import com.example.data.model.SocialSpaceOverview
import com.example.data.model.SocialSpacePendingRequest
import com.example.data.model.SocialSpaceTab
import com.example.data.model.SocialSpaceUiState
import com.example.data.model.Workshop
import com.example.ui.components.InternalBannerStrip
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.chat.ChatImageLightboxDialog
import com.example.ui.components.socialspace.CreateAnnouncementDialog
import com.example.ui.components.socialspace.CreateExclusiveContentDialog
import com.example.ui.components.socialspace.EditSocialSpaceInfoDialog
import com.example.ui.components.socialspace.SocialSpaceAboutPane
import com.example.ui.components.socialspace.SocialSpaceAnnouncementsPane
import com.example.ui.components.socialspace.SocialSpaceChatCallbacks
import com.example.ui.components.socialspace.SocialSpaceChatState
import com.example.ui.components.socialspace.SocialSpaceConfirmActionDialog
import com.example.ui.components.socialspace.SocialSpaceConversationPane
import com.example.ui.components.socialspace.SocialSpaceEventsPane
import com.example.ui.components.socialspace.SocialSpaceExclusivePane
import com.example.ui.components.socialspace.SocialSpaceFilesPane
import com.example.ui.components.socialspace.SocialSpaceHeader
import com.example.ui.components.socialspace.SocialSpaceMediaPane
import com.example.ui.components.socialspace.SocialSpaceMembersPane
import com.example.ui.components.socialspace.SocialSpaceRolePickerDialog
import com.example.ui.components.socialspace.SocialSpaceSideNavRail
import com.example.ui.components.socialspace.SocialSpaceTabStrip
import com.example.ui.components.socialspace.rememberSocialSpacePalette
import org.json.JSONObject

data class SocialSpaceCallbacks(
    val onBack: () -> Unit = {},
    val onRefresh: (force: Boolean) -> Unit = {},
    val onOpenAuth: () -> Unit = {},
    val onJoinOrRequest: (note: String) -> Unit = {},
    val onLeave: (reason: String) -> Unit = {},
    val onUpdateInfo: (patch: JSONObject) -> Unit = {},
    val onUploadSpaceMedia: (fileName: String, bytes: ByteArray, mime: String, onUploaded: (String) -> Unit) -> Unit = { _, _, _, _ -> },
    val onOpenMemberProfile: (identifier: String, displayName: String, username: String, avatarUrl: String, roleLabel: String) -> Unit = { _, _, _, _, _ -> },
    val onChangeMemberRole: (targetUserId: String, role: CommunityRole) -> Unit = { _, _ -> },
    val onRemoveMember: (targetUserId: String, reason: String) -> Unit = { _, _ -> },
    val onBlockMember: (targetUserId: String, reason: String) -> Unit = { _, _ -> },
    val onUnblockMember: (targetUserId: String) -> Unit = {},
    val onReviewMembershipRequest: (membershipId: String, approve: Boolean) -> Unit = { _, _ -> },
    val onCreateAnnouncement: (title: String, body: String, attachmentUrl: String, attachmentName: String, attachmentMime: String, isPinned: Boolean, alsoPostToChat: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    val onToggleAnnouncementPin: (SocialSpaceAnnouncement) -> Unit = {},
    val onDeleteAnnouncement: (SocialSpaceAnnouncement) -> Unit = {},
    val onCreateContent: (title: String, body: String, contentType: String, mediaUrl: String, fileName: String, fileMime: String, membersOnly: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    val onDeleteContent: (SocialSpaceExclusiveItem) -> Unit = {},
    val onOpenEvent: (MusicEvent) -> Unit = {},
    val onOpenWorkshop: (Workshop) -> Unit = {},
    val onOpenInAppUrl: (url: String, title: String) -> Unit = { _, _ -> },
    val onOpenBannerRoute: (String) -> Unit = {},
    val onOpenSupport: () -> Unit = {},
    val onOpenFullChat: (roomId: String) -> Unit = {},
    val onCreateSocialEvent: (com.example.data.model.SocialEventUpsertRequest) -> Unit = {},
    val onRsvpSocialEvent: (MusicEvent, com.example.data.model.SocialEventRsvpStatus) -> Unit = { _, _ -> },
    val onOpenBtmoMembership: () -> Unit = {},
    val onRefreshBtmoGate: () -> Unit = {}
)

@Composable
fun SocialSpaceScreen(
    sectionType: String,
    sectionId: String,
    uiState: SocialSpaceUiState,
    portalSession: PortalAuthSession,
    @DrawableRes fallbackBackdropRes: Int,
    fallbackTitle: String = "",
    fallbackSubtitle: String = "",
    fallbackDescription: String = "",
    fallbackImageUrl: String = "",
    banners: List<InternalBanner> = emptyList(),
    bannerPlacement: String = "CLUBS",
    events: List<MusicEvent> = emptyList(),
    workshops: List<Workshop> = emptyList(),
    programs: List<ClubPublicProgram> = emptyList(),
    publicChatState: SocialSpaceChatState = SocialSpaceChatState(),
    managerChatState: SocialSpaceChatState = SocialSpaceChatState(),
    chatCallbacks: SocialSpaceChatCallbacks = SocialSpaceChatCallbacks(),
    btmoMembershipGate: com.example.data.model.BtmoMembershipGateState? = null,
    callbacks: SocialSpaceCallbacks = SocialSpaceCallbacks(),
    initialTab: SocialSpaceTab = SocialSpaceTab.PUBLIC_CHAT,
    extraAboutContent: (@Composable () -> Unit)? = null,
    extraExclusiveContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    eventTimers: List<com.example.data.model.EventCountdownTimer> = emptyList(),
    eventDetailsById: Map<String, com.example.data.model.SocialEventDetailPayload> = emptyMap(),
    socialEventsBusy: Boolean = false
) {
    val context = LocalContext.current
    val normalizedType = remember(sectionType) { SocialSpaceIdUtils.normalizeSectionType(sectionType) }
    val spaceKey = remember(normalizedType, sectionId) { SocialSpaceIdUtils.spaceKey(normalizedType, sectionId) }
    var selectedTabName by rememberSaveable(spaceKey) { mutableStateOf(initialTab.name) }
    val selectedTab = remember(selectedTabName) { SocialSpaceTab.fromRaw(selectedTabName) }

    val overview = remember(uiState.overview, normalizedType, sectionId, fallbackTitle, fallbackSubtitle, fallbackDescription, fallbackImageUrl) {
        val base = uiState.overview ?: SocialSpaceOverview(
            spaceKey = spaceKey,
            sectionType = normalizedType,
            sectionId = SocialSpaceIdUtils.canonicalSectionId(normalizedType, sectionId),
            rawId = sectionId,
            categoryLabelFa = SocialSpaceIdUtils.categoryLabelFa(normalizedType),
            name = fallbackTitle,
            subtitle = fallbackSubtitle,
            description = fallbackDescription,
            logoUrl = fallbackImageUrl,
            publicRoomId = SocialSpaceIdUtils.publicRoomIdForSpace(normalizedType, sectionId),
            managerRoomId = SocialSpaceIdUtils.managerRoomIdForSpace(normalizedType, sectionId)
        )
        base.copy(
            name = base.name.ifBlank { fallbackTitle.ifBlank { "مجموعه اجتماعی" } },
            subtitle = base.subtitle.ifBlank { fallbackSubtitle },
            description = base.description.ifBlank { fallbackDescription },
            logoUrl = base.logoUrl.ifBlank { fallbackImageUrl },
            publicRoomId = base.publicRoomId.ifBlank { SocialSpaceIdUtils.publicRoomIdForSpace(normalizedType, sectionId) }
        )
    }

    val forceDark = when (publicChatState.appearancePreferences.themeMode) {
        ChatThemeMode.DARK -> true
        ChatThemeMode.LIGHT -> false
        ChatThemeMode.AUTO -> null
    }
    val palette = rememberSocialSpacePalette(accentColorHex = overview.accentColorHex, forceDark = forceDark)

    var showEditInfoDialog by remember { mutableStateOf(false) }
    var showCreateAnnouncementDialog by remember { mutableStateOf(false) }
    var createContentInitialType by remember { mutableStateOf<String?>(null) }
    var showLeaveConfirmDialog by remember { mutableStateOf(false) }
    var rolePickerTarget by remember { mutableStateOf<SocialSpaceMember?>(null) }
    var removeMemberTarget by remember { mutableStateOf<SocialSpaceMember?>(null) }
    var blockMemberTarget by remember { mutableStateOf<SocialSpaceMember?>(null) }
    var unblockMemberTarget by remember { mutableStateOf<SocialSpaceBlockedMember?>(null) }
    var deleteAnnouncementTarget by remember { mutableStateOf<SocialSpaceAnnouncement?>(null) }
    var deleteContentTarget by remember { mutableStateOf<SocialSpaceExclusiveItem?>(null) }
    var lightboxState by remember { mutableStateOf<Triple<List<String>, Int, String>?>(null) }
    var videoPlayerState by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(normalizedType, sectionId, portalSession.token) {
        callbacks.onRefresh(false)
    }

    val isManagerTab = selectedTab == SocialSpaceTab.MANAGER_CHAT
    val isPublicTab = selectedTab == SocialSpaceTab.PUBLIC_CHAT
    val activeRoomId = when {
        isManagerTab && overview.permissions.canAccessManagerChat -> overview.managerRoomId
        isPublicTab && overview.permissions.canReadPublicChat -> overview.publicRoomId
        else -> ""
    }

    LaunchedEffect(activeRoomId) {
        if (activeRoomId.isNotBlank()) {
            chatCallbacks.onEnterRoom(activeRoomId)
        }
    }
    DisposableEffect(activeRoomId) {
        onDispose {
            if (activeRoomId.isNotBlank()) {
                chatCallbacks.onLeaveRoom()
            }
        }
    }

    BackHandler(enabled = selectedTab != initialTab) {
        selectedTabName = initialTab.name
    }

    val badgeCounts = remember(overview, uiState, events, workshops, programs) {
        mapOf(
            SocialSpaceTab.ANNOUNCEMENTS to maxOf(overview.announcementsCount, uiState.announcements.size),
            SocialSpaceTab.MEMBERS to maxOf(overview.memberCount, uiState.members.size),
            SocialSpaceTab.MEDIA to maxOf(overview.mediaCount, uiState.mediaItems.size),
            SocialSpaceTab.FILES to maxOf(overview.filesCount, uiState.fileItems.size),
            SocialSpaceTab.EVENTS to (events.size + workshops.size + programs.size),
            SocialSpaceTab.EXCLUSIVE to maxOf(overview.exclusiveCount, uiState.exclusiveItems.size + uiState.lockedExclusiveCount)
        )
    }

    fun openAttachmentUrl(url: String, title: String) {
        if (url.isBlank()) return
        val lower = url.lowercase()
        when {
            Regex("\\.(png|jpe?g|webp|gif)(\\?|#|$)").containsMatchIn(lower) -> {
                lightboxState = Triple(listOf(url), 0, title)
            }
            Regex("\\.(mp4|webm|m3u8|mov|mkv)(\\?|#|$)").containsMatchIn(lower) -> {
                videoPlayerState = title to url
            }
            else -> callbacks.onOpenInAppUrl(url, title)
        }
    }

    fun shareSpace() {
        runCatching {
            val shareBody = buildString {
                append(overview.name)
                if (overview.subtitle.isNotBlank()) append("\n").append(overview.subtitle)
                if (overview.description.isNotBlank()) append("\n\n").append(overview.description.take(280))
                append("\n\nپلتفرم تشکل‌های موسیقی MOK")
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareBody)
            }
            context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری مجموعه"))
        }
    }

    val activeBanners = remember(banners, bannerPlacement) {
        banners.filter {
            it.active && (it.placement.equals("ALL", true) || it.placement.equals(bannerPlacement, true))
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(palette.pageBackground)
                .testTag("social_space_screen")
        ) {
            val isWide = maxWidth >= 840.dp
            val chatPaneHeight = (maxHeight * 0.76f).coerceIn(460.dp, 740.dp)
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = if (isWide) 20.dp else 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1320.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.isLoading && uiState.overview != null) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.activeBlue,
                            trackColor = palette.activeBlueContainer
                        )
                    }

                    if (uiState.isOfflineFallback) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardBackground,
                            border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, tint = palette.warning, modifier = Modifier.size(18.dp))
                                MokText(
                                    text = "نمایش اطلاعات آفلاین؛ برای همگام‌سازی کامل مجدداً تلاش کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { callbacks.onRefresh(true) }) {
                                    MokText("تلاش مجدد", color = palette.activeBlue, fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                    }

                    SocialSpaceHeader(
                        overview = overview,
                        isAuthenticated = portalSession.authenticated,
                        isMutating = uiState.isMutating,
                        onlineCount = publicChatState.onlineCount,
                        fallbackBackdropRes = fallbackBackdropRes,
                        palette = palette,
                        onPrimaryMembershipClick = {
                            if (!portalSession.authenticated) callbacks.onOpenAuth()
                            else callbacks.onJoinOrRequest("")
                        },
                        onLeaveClick = { showLeaveConfirmDialog = true },
                        onEditInfoClick = { showEditInfoDialog = true },
                        onRefreshClick = { callbacks.onRefresh(true) },
                        onShareClick = ::shareSpace,
                        onOpenFullChatClick = {
                            val target = if (isManagerTab && overview.permissions.canAccessManagerChat) {
                                overview.managerRoomId
                            } else {
                                overview.publicRoomId
                            }
                            callbacks.onOpenFullChat(target)
                        },
                        onOpenRulesClick = { selectedTabName = SocialSpaceTab.ABOUT.name },
                        onOpenSupportClick = callbacks.onOpenSupport,
                        onStaffClick = { staff ->
                            val id = staff.actorId.ifBlank { staff.publicUsername }
                            if (id.isNotBlank()) {
                                callbacks.onOpenMemberProfile(id, staff.displayName, staff.publicUsername, staff.avatarUrl, staff.roleLabelFa)
                            }
                        },
                        btmoMembershipGate = btmoMembershipGate,
                        isAdminSession = portalSession.authenticated && portalSession.isAdminSession && !portalSession.isRevoked,
                        onOpenBtmoMembership = callbacks.onOpenBtmoMembership,
                        onRefreshBtmoGate = callbacks.onRefreshBtmoGate
                    )

                    if (activeBanners.isNotEmpty()) {
                        InternalBannerStrip(
                            banners = banners,
                            placement = bannerPlacement,
                            onOpenBannerRoute = callbacks.onOpenBannerRoute,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val activePaneContent: @Composable () -> Unit = {
                        when (selectedTab) {
                            SocialSpaceTab.PUBLIC_CHAT -> {
                                val effectiveState = publicChatState.copy(
                                    pinnedMessageId = publicChatState.pinnedMessageId.ifBlank {
                                        overview.pinnedPublicMessageIds.firstOrNull().orEmpty()
                                    }
                                )
                                SocialSpaceConversationPane(
                                    roomId = overview.publicRoomId,
                                    isManagerChat = false,
                                    portalSession = portalSession,
                                    myMembership = overview.myMembership,
                                    permissions = overview.permissions,
                                    chatState = effectiveState,
                                    callbacks = chatCallbacks,
                                    palette = palette,
                                    onOpenAuth = callbacks.onOpenAuth,
                                    onJoinOrRequest = { callbacks.onJoinOrRequest("") },
                                    sectionType = overview.sectionType,
                                    spaceTitle = overview.name,
                                    btmoMembershipGate = btmoMembershipGate,
                                    onOpenBtmoMembership = callbacks.onOpenBtmoMembership,
                                    modifier = Modifier.height(chatPaneHeight)
                                )
                            }
                            SocialSpaceTab.MANAGER_CHAT -> {
                                val effectiveState = managerChatState.copy(
                                    pinnedMessageId = managerChatState.pinnedMessageId.ifBlank {
                                        overview.pinnedManagerMessageIds.firstOrNull().orEmpty()
                                    }
                                )
                                SocialSpaceConversationPane(
                                    roomId = overview.managerRoomId,
                                    isManagerChat = true,
                                    portalSession = portalSession,
                                    myMembership = overview.myMembership,
                                    permissions = overview.permissions,
                                    chatState = effectiveState,
                                    callbacks = chatCallbacks,
                                    palette = palette,
                                    onOpenAuth = callbacks.onOpenAuth,
                                    onJoinOrRequest = { callbacks.onJoinOrRequest("") },
                                    modifier = if (overview.permissions.canAccessManagerChat) Modifier.height(chatPaneHeight) else Modifier
                                )
                            }
                            SocialSpaceTab.ANNOUNCEMENTS -> {
                                SocialSpaceAnnouncementsPane(
                                    announcements = uiState.announcements,
                                    canManageAnnouncements = overview.permissions.canManageAnnouncements,
                                    isMutating = uiState.isMutating,
                                    palette = palette,
                                    onCreateClick = { showCreateAnnouncementDialog = true },
                                    onTogglePin = callbacks.onToggleAnnouncementPin,
                                    onDelete = { deleteAnnouncementTarget = it },
                                    onOpenAttachment = ::openAttachmentUrl
                                )
                            }
                            SocialSpaceTab.MEMBERS -> {
                                SocialSpaceMembersPane(
                                    members = uiState.members,
                                    pendingRequests = uiState.pendingRequests,
                                    blockedMembers = uiState.blockedMembers,
                                    permissions = overview.permissions,
                                    currentUserId = portalSession.userId,
                                    isMutating = uiState.isMutating,
                                    palette = palette,
                                    onOpenProfile = { member ->
                                        val id = member.id.ifBlank { member.publicUsername }
                                        if (id.isNotBlank()) {
                                            callbacks.onOpenMemberProfile(id, member.displayName, member.publicUsername, member.avatarUrl, member.roleLabelFa)
                                        }
                                    },
                                    onChangeRoleClick = { rolePickerTarget = it },
                                    onRemoveClick = { removeMemberTarget = it },
                                    onBlockClick = { blockMemberTarget = it },
                                    onUnblockClick = { unblockMemberTarget = it },
                                    onReviewRequest = { req: SocialSpacePendingRequest, approve: Boolean ->
                                        callbacks.onReviewMembershipRequest(req.membershipId, approve)
                                    }
                                )
                            }
                            SocialSpaceTab.MEDIA -> {
                                SocialSpaceMediaPane(
                                    mediaItems = uiState.mediaItems,
                                    canUpload = overview.permissions.canManageContent,
                                    palette = palette,
                                    onUploadClick = { createContentInitialType = "IMAGE" },
                                    onOpenImage = { urls, idx -> lightboxState = Triple(urls, idx, overview.name) },
                                    onPlayVideo = { title, url -> videoPlayerState = title to url }
                                )
                            }
                            SocialSpaceTab.FILES -> {
                                SocialSpaceFilesPane(
                                    fileItems = uiState.fileItems,
                                    canUpload = overview.permissions.canManageContent,
                                    palette = palette,
                                    onUploadClick = { createContentInitialType = "DOCUMENT" },
                                    onOpenFile = callbacks.onOpenInAppUrl
                                )
                            }
                            SocialSpaceTab.EVENTS -> {
                                var showCreateEventDialog by remember { mutableStateOf(false) }
                                val canCreateEv = overview.permissions.canManageInfo || overview.permissions.canManageContent
                                SocialSpaceEventsPane(
                                    events = events,
                                    workshops = workshops,
                                    programs = programs,
                                    palette = palette,
                                    onOpenEvent = callbacks.onOpenEvent,
                                    onOpenWorkshop = callbacks.onOpenWorkshop,
                                    eventTimers = eventTimers,
                                    eventDetailsById = eventDetailsById,
                                    canCreateEvent = canCreateEv,
                                    onCreateEventClick = if (canCreateEv) ({ showCreateEventDialog = true }) else null,
                                    onRsvpEvent = { ev, st ->
                                        if (!portalSession.authenticated) callbacks.onOpenAuth()
                                        else callbacks.onRsvpSocialEvent(ev, st)
                                    }
                                )
                                if (showCreateEventDialog) {
                                    com.example.ui.components.socialevents.SocialEventEditorDialog(
                                        defaultOrganizer = overview.name,
                                        isBusy = socialEventsBusy,
                                        onDismiss = { showCreateEventDialog = false },
                                        onSubmit = { req ->
                                            showCreateEventDialog = false
                                            callbacks.onCreateSocialEvent(req)
                                        }
                                    )
                                }
                            }
                            SocialSpaceTab.ABOUT -> {
                                SocialSpaceAboutPane(
                                    overview = overview,
                                    palette = palette,
                                    onStaffClick = { staff ->
                                        val id = staff.actorId.ifBlank { staff.publicUsername }
                                        if (id.isNotBlank()) {
                                            callbacks.onOpenMemberProfile(id, staff.displayName, staff.publicUsername, staff.avatarUrl, staff.roleLabelFa)
                                        }
                                    },
                                    extraAboutContent = extraAboutContent
                                )
                            }
                            SocialSpaceTab.EXCLUSIVE -> {
                                SocialSpaceExclusivePane(
                                    items = uiState.exclusiveItems,
                                    lockedCount = uiState.lockedExclusiveCount,
                                    canManageContent = overview.permissions.canManageContent,
                                    isMutating = uiState.isMutating,
                                    palette = palette,
                                    onCreateClick = { createContentInitialType = "POST" },
                                    onDelete = { deleteContentTarget = it },
                                    onOpenUrl = ::openAttachmentUrl,
                                    onJoinPromptClick = {
                                        if (!portalSession.authenticated) callbacks.onOpenAuth()
                                        else callbacks.onJoinOrRequest("")
                                    },
                                    extraExclusiveContent = extraExclusiveContent
                                )
                            }
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            SocialSpaceSideNavRail(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTabName = it.name },
                                canAccessManagerChat = overview.permissions.canAccessManagerChat,
                                badgeCounts = badgeCounts,
                                palette = palette
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                activePaneContent()
                            }
                        }
                    } else {
                        SocialSpaceTabStrip(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTabName = it.name },
                            canAccessManagerChat = overview.permissions.canAccessManagerChat,
                            badgeCounts = badgeCounts,
                            palette = palette
                        )
                        activePaneContent()
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showEditInfoDialog) {
        EditSocialSpaceInfoDialog(
            overview = overview,
            palette = palette,
            onUploadSpaceMedia = callbacks.onUploadSpaceMedia,
            onDismiss = { showEditInfoDialog = false },
            onSave = { patch ->
                showEditInfoDialog = false
                callbacks.onUpdateInfo(patch)
            }
        )
    }

    if (showCreateAnnouncementDialog) {
        CreateAnnouncementDialog(
            palette = palette,
            onUploadSpaceMedia = callbacks.onUploadSpaceMedia,
            onDismiss = { showCreateAnnouncementDialog = false },
            onSubmit = { title, body, url, name, mime, pinned, alsoChat ->
                showCreateAnnouncementDialog = false
                callbacks.onCreateAnnouncement(title, body, url, name, mime, pinned, alsoChat)
            }
        )
    }

    createContentInitialType?.let { initType ->
        CreateExclusiveContentDialog(
            initialContentType = initType,
            palette = palette,
            onUploadSpaceMedia = callbacks.onUploadSpaceMedia,
            onDismiss = { createContentInitialType = null },
            onSubmit = { title, body, cType, url, name, mime, membersOnly ->
                createContentInitialType = null
                callbacks.onCreateContent(title, body, cType, url, name, mime, membersOnly)
            }
        )
    }

    if (showLeaveConfirmDialog) {
        val isPending = overview.myMembership.status.equals("PENDING", true) || overview.myMembership.status.equals("UNDER_REVIEW", true)
        SocialSpaceConfirmActionDialog(
            title = if (isPending) "لغو درخواست عضویت" else "خروج از مجموعه",
            message = if (isPending) "آیا مطمئن هستید که می‌خواهید درخواست عضویت خود در «${overview.name}» را لغو کنید؟" else "آیا می‌خواهید از «${overview.name}» خارج شوید؟ سابقه شما حفظ می‌شود و در صورت تمایل می‌توانید مجدداً درخواست دهید.",
            confirmLabel = if (isPending) "لغو درخواست" else "خروج از مجموعه",
            palette = palette,
            onDismiss = { showLeaveConfirmDialog = false },
            onConfirm = { reason ->
                showLeaveConfirmDialog = false
                callbacks.onLeave(reason)
            }
        )
    }

    rolePickerTarget?.let { member ->
        SocialSpaceRolePickerDialog(
            member = member,
            permissions = overview.permissions,
            palette = palette,
            onDismiss = { rolePickerTarget = null },
            onConfirm = { role ->
                rolePickerTarget = null
                callbacks.onChangeMemberRole(member.actionTargetId, role)
            }
        )
    }

    removeMemberTarget?.let { member ->
        SocialSpaceConfirmActionDialog(
            title = "حذف عضو از مجموعه",
            message = "آیا از حذف «${member.displayName}» از این مجموعه مطمئن هستید؟",
            confirmLabel = "حذف عضو",
            requireReason = true,
            palette = palette,
            onDismiss = { removeMemberTarget = null },
            onConfirm = { reason ->
                removeMemberTarget = null
                callbacks.onRemoveMember(member.actionTargetId, reason)
            }
        )
    }

    blockMemberTarget?.let { member ->
        SocialSpaceConfirmActionDialog(
            title = "مسدودسازی عضو",
            message = "کاربر «${member.displayName}» پس از مسدودسازی قادر به مشاهده گفتگو یا ارسال درخواست مجدد در این مجموعه نخواهد بود.",
            confirmLabel = "مسدودسازی",
            requireReason = true,
            palette = palette,
            onDismiss = { blockMemberTarget = null },
            onConfirm = { reason ->
                blockMemberTarget = null
                callbacks.onBlockMember(member.actionTargetId, reason)
            }
        )
    }

    unblockMemberTarget?.let { blk ->
        SocialSpaceConfirmActionDialog(
            title = "رفع مسدودیت",
            message = "آیا می‌خواهید مسدودیت «${blk.displayName}» را در این مجموعه برطرف کنید؟",
            confirmLabel = "رفع مسدودیت",
            isDestructive = false,
            palette = palette,
            onDismiss = { unblockMemberTarget = null },
            onConfirm = {
                unblockMemberTarget = null
                callbacks.onUnblockMember(blk.userId)
            }
        )
    }

    deleteAnnouncementTarget?.let { ann ->
        SocialSpaceConfirmActionDialog(
            title = "حذف اطلاعیه",
            message = "آیا از حذف اطلاعیه «${ann.title}» مطمئن هستید؟",
            confirmLabel = "حذف",
            palette = palette,
            onDismiss = { deleteAnnouncementTarget = null },
            onConfirm = {
                deleteAnnouncementTarget = null
                callbacks.onDeleteAnnouncement(ann)
            }
        )
    }

    deleteContentTarget?.let { item ->
        SocialSpaceConfirmActionDialog(
            title = "حذف محتوای اختصاصی",
            message = "آیا از حذف «${item.title}» مطمئن هستید؟",
            confirmLabel = "حذف",
            palette = palette,
            onDismiss = { deleteContentTarget = null },
            onConfirm = {
                deleteContentTarget = null
                callbacks.onDeleteContent(item)
            }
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
