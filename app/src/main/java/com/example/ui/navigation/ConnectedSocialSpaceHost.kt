package com.example.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.CmsPage
import com.example.data.model.ExternalLink
import com.example.data.model.MediaItem
import com.example.data.model.SocialSpaceIdUtils
import com.example.data.model.SocialSpaceTab
import com.example.ui.components.ClubNineStageRequestCard
import com.example.ui.components.clubAccentForGenre
import com.example.ui.components.socialspace.SocialSpaceChatCallbacks
import com.example.ui.components.socialspace.SocialSpaceChatState
import com.example.ui.screens.ClubExecutiveRequestDialog
import com.example.ui.screens.SocialSpaceCallbacks
import com.example.ui.screens.SocialSpaceScreen
import com.example.ui.theme.ForumShieldBlue
import com.example.ui.viewmodel.BetmoViewModel

@Composable
internal fun ConnectedSocialSpaceHost(
    viewModel: BetmoViewModel,
    sectionType: String,
    sectionId: String,
    fallbackTitle: String,
    fallbackSubtitle: String = "",
    fallbackDescription: String = "",
    fallbackImageUrl: String = "",
    @DrawableRes fallbackBackdropRes: Int,
    bannerPlacement: String = "CLUBS",
    initialTab: SocialSpaceTab = SocialSpaceTab.PUBLIC_CHAT,
    currentRouteForAuth: String,
    requireAuthOr: (String?, () -> Unit) -> Unit,
    onOpenAuth: () -> Unit,
    onBack: () -> Unit,
    onOpenInAppUrl: (title: String, url: String) -> Unit,
    onOpenBannerRoute: (String) -> Unit,
    onOpenChatHub: (roomId: String) -> Unit,
    onOpenEvent: (eventId: String) -> Unit,
    onOpenWorkshop: (workshopId: String) -> Unit,
    onOpenSupport: () -> Unit,
    extraAboutContent: (@Composable () -> Unit)? = null,
    extraExclusiveContent: (@Composable () -> Unit)? = null,
    onOpenBtmoMembership: ((returnRoute: String, returnLabel: String) -> Unit)? = null
) {
    val normalizedType = remember(sectionType) { SocialSpaceIdUtils.normalizeSectionType(sectionType) }
    val canonicalId = remember(normalizedType, sectionId) { SocialSpaceIdUtils.canonicalSectionId(normalizedType, sectionId) }
    val aliases = remember(normalizedType, sectionId) { SocialSpaceIdUtils.aliases(normalizedType, sectionId) }

    val portalSession by viewModel.portalSession.collectAsStateWithLifecycle()
    val uiState by viewModel.socialSpaceState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatRoomHasMore by viewModel.chatRoomHasMore.collectAsStateWithLifecycle()
    val chatOnlineCountByRoom by viewModel.chatOnlineCountByRoom.collectAsStateWithLifecycle()
    val onlinePresenceUsers by viewModel.onlinePresenceUsers.collectAsStateWithLifecycle()
    val chatModerationState by viewModel.chatModerationState.collectAsStateWithLifecycle()
    val chatUploadConfig by viewModel.chatUploadConfig.collectAsStateWithLifecycle()
    val chatUploadState by viewModel.chatUploadState.collectAsStateWithLifecycle()
    val pendingChatUploads by viewModel.pendingChatUploads.collectAsStateWithLifecycle()
    val stagedChatAttachments by viewModel.stagedChatAttachments.collectAsStateWithLifecycle()
    val composerLinkPreview by viewModel.composerLinkPreview.collectAsStateWithLifecycle()
    val typingIndicatorsByRoom by viewModel.typingIndicatorsByRoom.collectAsStateWithLifecycle()
    val chatConnectionStatus by viewModel.chatConnectionStatus.collectAsStateWithLifecycle()
    val chatAppearancePreferences by viewModel.chatAppearancePreferences.collectAsStateWithLifecycle()
    val pinnedChatMessageByRoom by viewModel.pinnedChatMessageByRoom.collectAsStateWithLifecycle()
    val internalBanners by viewModel.internalBanners.collectAsStateWithLifecycle()
    val allEvents by viewModel.events.collectAsStateWithLifecycle()
    val allWorkshops by viewModel.workshops.collectAsStateWithLifecycle()
    val allClubPrograms by viewModel.clubPublicPrograms.collectAsStateWithLifecycle()
    val allEventTimers by viewModel.eventTimers.collectAsStateWithLifecycle()
    val socialEventDetailsById by viewModel.socialEventDetailsById.collectAsStateWithLifecycle()
    val socialEventsBusy by viewModel.socialEventsBusy.collectAsStateWithLifecycle()
    val btmoMembershipGate by viewModel.btmoMembershipGate.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(normalizedType, canonicalId, portalSession.userId, portalSession.authenticated) {
        viewModel.refreshSocialEvents(sectionType = normalizedType, sectionId = canonicalId)
        if (normalizedType == "CLUB" || normalizedType == "HOUSE") {
            viewModel.refreshBtmoMembershipGate()
            viewModel.loadSocialSpace(normalizedType, sectionId, forceRefresh = true)
        }
    }

    val publicRoomId = uiState.overview?.publicRoomId?.ifBlank {
        SocialSpaceIdUtils.publicRoomIdForSpace(normalizedType, sectionId)
    } ?: SocialSpaceIdUtils.publicRoomIdForSpace(normalizedType, sectionId)
    val managerRoomId = uiState.overview?.managerRoomId?.ifBlank {
        SocialSpaceIdUtils.managerRoomIdForSpace(normalizedType, sectionId)
    } ?: SocialSpaceIdUtils.managerRoomIdForSpace(normalizedType, sectionId)

    val spaceNameLower = (uiState.overview?.name?.ifBlank { fallbackTitle } ?: fallbackTitle).trim().lowercase()
    val relatedEvents = remember(allEvents, normalizedType, aliases, spaceNameLower) {
        allEvents.filter { ev ->
            ev.isVisibleToPublic() && (
                (ev.organizationId.isNotBlank() && ev.organizationId in aliases) ||
                    (ev.categoryId.isNotBlank() && ev.categoryId in aliases) ||
                    (spaceNameLower.length >= 4 && (
                        ev.organizer.lowercase().contains(spaceNameLower) ||
                            ev.location.lowercase().contains(spaceNameLower)
                        ))
                )
        }
    }
    val relatedWorkshops = remember(allWorkshops, aliases, spaceNameLower) {
        allWorkshops.filter { ws ->
            ws.active && (
                (ws.categoryKey.isNotBlank() && ws.categoryKey in aliases) ||
                    (spaceNameLower.length >= 4 && (
                        ws.location.lowercase().contains(spaceNameLower) ||
                            ws.title.lowercase().contains(spaceNameLower)
                        ))
                )
        }
    }
    val relatedPrograms = remember(allClubPrograms, normalizedType) {
        if (normalizedType == "CLUB") allClubPrograms.filter { it.active } else emptyList()
    }

    val publicChatState = remember(
        chatMessages, chatRoomHasMore, chatOnlineCountByRoom, onlinePresenceUsers,
        chatModerationState, chatUploadConfig, chatUploadState, pendingChatUploads,
        stagedChatAttachments, composerLinkPreview, typingIndicatorsByRoom,
        chatConnectionStatus, chatAppearancePreferences, pinnedChatMessageByRoom, publicRoomId
    ) {
        SocialSpaceChatState(
            messages = chatMessages.filter { it.roomId == publicRoomId },
            hasMore = chatRoomHasMore[publicRoomId] ?: false,
            onlineCount = chatOnlineCountByRoom[publicRoomId] ?: 0,
            onlinePresenceUsers = onlinePresenceUsers,
            chatModerationState = chatModerationState,
            chatUploadConfig = chatUploadConfig,
            chatUploadState = chatUploadState,
            pendingUploads = pendingChatUploads,
            stagedAttachments = stagedChatAttachments,
            linkPreview = composerLinkPreview,
            typingIndicators = typingIndicatorsByRoom[publicRoomId].orEmpty(),
            connectionStatus = chatConnectionStatus,
            appearancePreferences = chatAppearancePreferences,
            pinnedMessageId = pinnedChatMessageByRoom[publicRoomId].orEmpty()
        )
    }

    val managerChatState = remember(
        chatMessages, chatRoomHasMore, chatOnlineCountByRoom, onlinePresenceUsers,
        chatModerationState, chatUploadConfig, chatUploadState, pendingChatUploads,
        stagedChatAttachments, composerLinkPreview, typingIndicatorsByRoom,
        chatConnectionStatus, chatAppearancePreferences, pinnedChatMessageByRoom, managerRoomId
    ) {
        SocialSpaceChatState(
            messages = chatMessages.filter { it.roomId == managerRoomId },
            hasMore = chatRoomHasMore[managerRoomId] ?: false,
            onlineCount = chatOnlineCountByRoom[managerRoomId] ?: 0,
            onlinePresenceUsers = onlinePresenceUsers,
            chatModerationState = chatModerationState,
            chatUploadConfig = chatUploadConfig,
            chatUploadState = chatUploadState,
            pendingUploads = pendingChatUploads,
            stagedAttachments = stagedChatAttachments,
            linkPreview = composerLinkPreview,
            typingIndicators = typingIndicatorsByRoom[managerRoomId].orEmpty(),
            connectionStatus = chatConnectionStatus,
            appearancePreferences = chatAppearancePreferences,
            pinnedMessageId = pinnedChatMessageByRoom[managerRoomId].orEmpty()
        )
    }

    val chatCallbacks = remember(viewModel, currentRouteForAuth) {
        SocialSpaceChatCallbacks(
            onEnterRoom = { rId ->
                if (rId.isNotBlank()) {
                    viewModel.refreshChatRoomMessages(rId)
                    viewModel.connectToChatRoomRealtime(rId)
                    viewModel.markChatMessagesRead(rId)
                }
            },
            onLeaveRoom = { viewModel.disconnectChatRealtime() },
            onSendMessage = { rId, mType, text, attachUrl, aName, aSize, aMime, replyId, replyPrev, replySender, attachments ->
                viewModel.postChatMessage(
                    roomId = rId,
                    messageType = mType,
                    text = text,
                    attachmentUrl = attachUrl,
                    replyToId = replyId,
                    replyPreview = replyPrev,
                    attachmentName = aName,
                    attachmentSizeBytes = aSize,
                    attachmentMime = aMime,
                    replyToSenderName = replySender,
                    attachments = attachments
                )
            },
            onEditMessage = { mId, newText -> viewModel.editChatMessage(mId, newText) },
            onDeleteMessage = { _, mId -> viewModel.deleteChatMessage(mId) },
            onToggleReaction = { _, mId, emoji -> viewModel.toggleChatMessageReaction(mId, emoji) },
            onTogglePin = { rId, mId -> viewModel.togglePinChatMessage(rId, mId) },
            onRetryFailed = { failed -> viewModel.retryFailedChatMessage(failed) },
            onLoadOlder = { rId, beforeId -> viewModel.loadOlderChatMessages(rId, beforeId) },
            onAcceptChatRules = { viewModel.acceptChatRules() },
            onOpenMemberProfile = { identifier, displayName, username, avatarUrl, roleLabel ->
                viewModel.openPublicMemberProfile(identifier, displayName, username, avatarUrl, roleLabel)
            },
            onReportMessage = { rId, mId, uId, uName, reason, uUsername ->
                viewModel.reportChatViolation(rId, mId, uId, uName, reason, uUsername)
            },
            onBlockSender = { uId, uName, uUsername ->
                viewModel.blockChatUser(uId, uName, uUsername)
            },
            onTypingChanged = { rId, isTyping -> viewModel.sendChatTyping(rId, isTyping) },
            onComposerTextChanged = { txt -> viewModel.onComposerTextChangedForLinkPreview(txt) },
            onDismissLinkPreview = { viewModel.dismissComposerLinkPreview() },
            onUploadSingle = { rId, fName, fSize, fMime, openStream ->
                viewModel.uploadAndPrepareChatAttachment(rId, fName, fSize, fMime, openStream)
            },
            onUploadMultiple = { rId, items -> viewModel.uploadMultipleChatImages(rId, items) },
            onVoiceRecorded = { rId, fName, bytes, mime, dur ->
                viewModel.uploadPortalMediaBytes(
                    folder = "voice/$rId",
                    fileName = fName,
                    bytes = bytes,
                    mimeType = mime
                ) { url ->
                    viewModel.postChatMessage(
                        roomId = rId,
                        messageType = "VOICE",
                        text = "پیام صوتی ($dur ثانیه)",
                        attachmentUrl = url,
                        attachmentName = fName,
                        attachmentSizeBytes = bytes.size.toLong(),
                        attachmentMime = mime.ifBlank { "audio/mp4" },
                        durationSec = dur
                    )
                }
            },
            onCancelUpload = { viewModel.cancelChatUpload() },
            onClearUpload = { viewModel.clearChatUploadState() },
            onCancelPendingTask = { taskId -> viewModel.cancelPendingChatUpload(taskId) },
            onRetryPendingTask = { taskId -> viewModel.retryPendingChatUpload(taskId) },
            onRemoveStagedAttachment = { url -> viewModel.removeStagedChatAttachment(url) },
            onOpenFullChat = { rId -> onOpenChatHub(rId) }
        )
    }

    val callbacks = remember(viewModel, normalizedType, sectionId, canonicalId, fallbackTitle, currentRouteForAuth) {
        val uploadFolder = "social-space/${normalizedType.lowercase()}/$canonicalId"
        SocialSpaceCallbacks(
            onBack = onBack,
            onRefresh = { force -> viewModel.loadSocialSpace(normalizedType, sectionId, forceRefresh = force) },
            onOpenAuth = onOpenAuth,
            onJoinOrRequest = { note ->
                requireAuthOr(currentRouteForAuth) {
                    viewModel.joinOrRequestSocialSpace(normalizedType, sectionId, fallbackTitle, note)
                }
            },
            onLeave = { reason ->
                requireAuthOr(currentRouteForAuth) {
                    viewModel.leaveSocialSpace(normalizedType, sectionId, reason)
                }
            },
            onUpdateInfo = { patch ->
                viewModel.updateSocialSpaceInfo(normalizedType, sectionId, patch)
            },
            onUploadSpaceMedia = { fName, bytes, mime, onUploaded ->
                viewModel.uploadPortalMediaBytes(uploadFolder, fName, bytes, mime, "", onUploaded)
            },
            onOpenMemberProfile = { identifier, displayName, username, avatarUrl, roleLabel ->
                viewModel.openPublicMemberProfile(identifier, displayName, username, avatarUrl, roleLabel)
            },
            onChangeMemberRole = { targetUserId, role ->
                viewModel.updateSocialSpaceMemberRole(normalizedType, sectionId, targetUserId, role.wireValue)
            },
            onRemoveMember = { targetUserId, reason ->
                viewModel.removeSocialSpaceMember(normalizedType, sectionId, targetUserId, reason)
            },
            onBlockMember = { targetUserId, reason ->
                viewModel.setSocialSpaceMemberBlock(normalizedType, sectionId, targetUserId, true, reason)
            },
            onUnblockMember = { targetUserId ->
                viewModel.setSocialSpaceMemberBlock(normalizedType, sectionId, targetUserId, false)
            },
            onReviewMembershipRequest = { membershipId, approve ->
                viewModel.reviewSocialSpaceMembershipRequest(
                    normalizedType,
                    sectionId,
                    membershipId,
                    if (approve) "APPROVE" else "REJECT"
                )
            },
            onCreateAnnouncement = { title, body, url, name, mime, pinned, alsoChat ->
                viewModel.createSocialSpaceAnnouncement(normalizedType, sectionId, title, body, url, name, mime, pinned, alsoChat)
            },
            onToggleAnnouncementPin = { ann ->
                viewModel.toggleSocialSpaceAnnouncementPin(normalizedType, sectionId, ann.id, !ann.isPinned)
            },
            onDeleteAnnouncement = { ann ->
                viewModel.deleteSocialSpaceAnnouncement(normalizedType, sectionId, ann.id)
            },
            onCreateContent = { title, body, cType, url, name, mime, membersOnly ->
                viewModel.createSocialSpaceContent(normalizedType, sectionId, title, body, cType, url, name, mime, membersOnly)
            },
            onDeleteContent = { item ->
                viewModel.deleteSocialSpaceContent(normalizedType, sectionId, item.id)
            },
            onOpenEvent = { ev -> onOpenEvent(ev.id) },
            onOpenWorkshop = { ws -> onOpenWorkshop(ws.id) },
            onOpenInAppUrl = { url, title -> onOpenInAppUrl(title, url) },
            onOpenBannerRoute = onOpenBannerRoute,
            onOpenSupport = onOpenSupport,
            onOpenFullChat = onOpenChatHub,
            onCreateSocialEvent = { req ->
                requireAuthOr(currentRouteForAuth) {
                    viewModel.createSocialEvent(normalizedType, canonicalId, req)
                }
            },
            onRsvpSocialEvent = { ev, status ->
                requireAuthOr(currentRouteForAuth) {
                    viewModel.rsvpToSocialEvent(ev.id, status)
                }
            },
            onOpenBtmoMembership = {
                val label = uiState.overview?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
                if (onOpenBtmoMembership != null) {
                    onOpenBtmoMembership(currentRouteForAuth, label)
                } else {
                    viewModel.setPendingBtmoReturnRoute(currentRouteForAuth, label)
                }
            },
            onRefreshBtmoGate = {
                viewModel.refreshBtmoMembershipGate()
                viewModel.loadSocialSpace(normalizedType, sectionId, forceRefresh = true)
            }
        )
    }

    SocialSpaceScreen(
        sectionType = normalizedType,
        sectionId = sectionId,
        uiState = uiState,
        portalSession = portalSession,
        fallbackBackdropRes = fallbackBackdropRes,
        fallbackTitle = fallbackTitle,
        fallbackSubtitle = fallbackSubtitle,
        fallbackDescription = fallbackDescription,
        fallbackImageUrl = fallbackImageUrl,
        banners = internalBanners,
        bannerPlacement = bannerPlacement,
        events = relatedEvents,
        workshops = relatedWorkshops,
        programs = relatedPrograms,
        publicChatState = publicChatState,
        managerChatState = managerChatState,
        chatCallbacks = chatCallbacks,
        btmoMembershipGate = btmoMembershipGate,
        callbacks = callbacks,
        initialTab = initialTab,
        extraAboutContent = extraAboutContent,
        extraExclusiveContent = extraExclusiveContent,
        eventTimers = allEventTimers,
        eventDetailsById = socialEventDetailsById,
        socialEventsBusy = socialEventsBusy
    )
}

@Composable
internal fun ClubExecutiveRequestsExtraSection(
    clubId: String,
    clubTitle: String,
    genreKey: String,
    requests: List<ClubExecutiveRequest>,
    onSubmitExecutiveRequest: (kind: String, title: String, city: String, equip: String, filming: Boolean, desc: String) -> Unit
) {
    var dialogKind by remember { mutableStateOf<String?>(null) }
    val accent = remember(genreKey, clubId) { clubAccentForGenre(genreKey.ifBlank { clubId }) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { dialogKind = "PERFORMANCE" },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForumShieldBlue)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                MokText(
                    "درخواست اجرای کلوب",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    cmsRole = MokCmsTextRole.BUTTON_LABEL
                )
            }
            OutlinedButton(
                onClick = { dialogKind = "MUSIC_IDEA" },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                MokText(
                    "ثبت ایده موسیقی",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    cmsRole = MokCmsTextRole.BUTTON_LABEL
                )
            }
        }
        requests.forEach { req ->
            ClubNineStageRequestCard(request = req, accentColor = accent)
        }
    }

    dialogKind?.let { kind ->
        ClubExecutiveRequestDialog(
            clubTitle = clubTitle,
            requestKind = kind,
            onDismiss = { dialogKind = null },
            onSubmit = { title, city, equip, filming, desc ->
                dialogKind = null
                onSubmitExecutiveRequest(kind, title, city, equip, filming, desc)
            }
        )
    }
}

@Composable
internal fun SpaceLegacyInfoCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    if (body.isBlank()) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MokText(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Normal,
                cmsEditable = false
            )
            MokText(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                cmsEditable = false
            )
        }
    }
}

@Composable
internal fun SpaceLegacyPagesAndLinksSection(
    pages: List<CmsPage>,
    links: List<ExternalLink>,
    mediaItems: List<MediaItem>,
    onOpenLink: (ExternalLink) -> Unit,
    onOpenMedia: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        pages.forEach { page ->
            SpaceLegacyInfoCard(title = page.title, body = page.content)
        }
        links.forEach { link ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLink(link) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = ForumShieldBlue)
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            link.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Normal,
                            cmsEditable = false
                        )
                        if (link.description.isNotBlank()) {
                            MokText(
                                link.description,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                cmsEditable = false
                            )
                        }
                    }
                }
            }
        }
        mediaItems.forEach { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMedia(item.id) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = ForumShieldBlue)
                    MokText(
                        item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Normal,
                        cmsEditable = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
