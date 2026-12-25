package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.LiveVideoApiClient
import com.example.data.model.CreateLiveRoomDraft
import com.example.data.model.LiveConnectionState
import com.example.data.model.LiveNetworkQuality
import com.example.data.model.LiveRoomItem
import com.example.data.model.LiveRoomJoinPayload
import com.example.data.model.LiveRoomParticipant
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveVideoQualityPreset
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BroadcastControlsBar
import com.example.ui.components.LiveRoomTransitionOverlay
import com.example.ui.components.LiveTransitionMode
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.components.VideoParticipantTile
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.video.LiveVideoRoomManager
import com.example.video.checkLiveMediaPermissions
import com.example.video.rememberLiveMediaPermissionController
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.livekit.android.renderer.SurfaceViewRenderer

/**
 * Hub screen listing active AUDIO & VIDEO live rooms with admin room creation form.
 */
@Composable
fun LiveVideoRoomsHubScreen(
    portalSession: PortalAuthSession,
    onBack: () -> Unit,
    onOpenRoom: (roomId: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val token = portalSession.token.takeIf { portalSession.authenticated }.orEmpty()
    val canCreate = portalSession.isAdminSession && (
        portalSession.isPrimaryOwner ||
            portalSession.hasPermission("VENUES") ||
            portalSession.hasPermission("HALLS")
        )

    var rooms by remember { mutableStateOf<List<LiveRoomItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var isCreating by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            isLoading = true
            LiveVideoApiClient.listRooms(token)
                .onSuccess {
                    rooms = it
                    isLoading = false
                    errorMsg = null
                }
                .onFailure {
                    isLoading = false
                    errorMsg = it.message ?: "بارگذاری اتاق‌های زنده ناموفق بود."
                }
        }
    }

    LaunchedEffect(token) { refresh() }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MokMidnight)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MokDeepNavy)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("live_hub_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت", tint = GoldLight)
                }
                MokText(
                    text = "اتاق‌های لایو تصویری و صوتی",
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmWhite,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { refresh() }, modifier = Modifier.testTag("live_hub_refresh_btn")) {
                    Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی", tint = GoldLight)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canCreate) {
                    item {
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("live_hub_create_room_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            MokText("ایجاد اتاق لایو تصویری یا صوتی جدید")
                        }
                    }
                }

                errorMsg?.let { msg ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFB71C1C).copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, Color(0xFFE57373))
                        ) {
                            MokText(msg, color = WarmWhite, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                    }
                }

                if (isLoading && rooms.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = GoldLight)
                        }
                    }
                } else if (rooms.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MokDeepNavy,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Videocam, contentDescription = null, tint = GoldLight, modifier = Modifier.size(36.dp))
                                MokText("در حال حاضر اتاق زنده فعالی وجود ندارد.", color = WarmWhite, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                } else {
                    items(rooms, key = { it.id }) { room ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MokDeepNavy,
                            border = BorderStroke(1.dp, MetallicGoldBrush),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenRoom(room.id) }
                                .testTag("live_hub_room_card_${room.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (room.roomType == LiveRoomType.VIDEO) TraditionalJade else GoldAccent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (room.roomType == LiveRoomType.VIDEO) Icons.Default.Videocam else Icons.Default.Mic,
                                                contentDescription = null,
                                                tint = if (room.roomType == LiveRoomType.VIDEO) WarmWhite else MokMidnight,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            MokText(
                                                text = room.roomType.labelFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (room.roomType == LiveRoomType.VIDEO) WarmWhite else MokMidnight
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Groups, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                                        MokText("${room.participantsCount} نفر", color = CreamBg, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                MokText(room.title, color = WarmWhite, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                if (room.description.isNotBlank()) {
                                    MokText(room.description, color = CreamBg.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MokText("میزبان: ${room.ownerName.ifBlank { "مدیریت" }}", color = GoldLight, style = MaterialTheme.typography.labelSmall)
                                    MokText(room.videoQualityPreset.labelFa, color = CreamBg.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateLiveRoomDialog(
            isSubmitting = isCreating,
            onDismiss = { showCreateDialog = false },
            onCreate = { draft ->
                isCreating = true
                scope.launch {
                    LiveVideoApiClient.createRoom(token, draft)
                        .onSuccess { created ->
                            isCreating = false
                            showCreateDialog = false
                            refresh()
                            onOpenRoom(created.id)
                        }
                        .onFailure {
                            isCreating = false
                            errorMsg = it.message ?: "ایجاد اتاق زنده ناموفق بود."
                        }
                }
            }
        )
    }
}

@Composable
private fun CreateLiveRoomDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onCreate: (CreateLiveRoomDraft) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var roomType by remember { mutableStateOf(LiveRoomType.VIDEO) }
    var preset by remember { mutableStateOf(LiveVideoQualityPreset.HD_720) }
    var allowCamera by remember { mutableStateOf(true) }
    var maxPubText by remember { mutableStateOf("6") }
    var err by remember { mutableStateOf<String?>(null) }

    MokSafeFormDialog(
        title = "ایجاد اتاق لایو جدید",
        headerColor = MokDeepNavy,
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "create_live_room_dialog",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "شروع اتاق زنده",
                accentColor = TraditionalJade,
                isSubmitting = isSubmitting,
                onCancel = onDismiss,
                onSubmit = {
                    if (title.trim().length < 2) {
                        err = "عنوان اتاق زنده الزامی است."
                        return@MokFormActionFooter
                    }
                    onCreate(
                        CreateLiveRoomDraft(
                            title = title.trim(),
                            description = description.trim(),
                            roomType = roomType,
                            allowCamera = roomType == LiveRoomType.VIDEO && allowCamera,
                            maxVideoPublishers = maxPubText.toIntOrNull()?.coerceIn(1, 24) ?: 6,
                            videoQualityPreset = preset
                        )
                    )
                },
                submitTestTag = "create_live_room_submit_btn"
            )
        }
    ) {
        err?.let { MokText(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; err = null },
            label = { MokText("عنوان پخش زنده *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_live_room_title_input")
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { MokText("توضیحات") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        MokText("نوع اتاق زنده", style = MaterialTheme.typography.labelMedium, color = DeepGold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiveRoomType.entries.forEach { t ->
                FilterChip(
                    selected = roomType == t,
                    onClick = { roomType = t },
                    label = { MokText(t.labelFa) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MokDeepNavy,
                        selectedLabelColor = GoldLight
                    )
                )
            }
        }
        if (roomType == LiveRoomType.VIDEO) {
            MokText("کیفیت تصویر", style = MaterialTheme.typography.labelMedium, color = DeepGold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiveVideoQualityPreset.entries.forEach { p ->
                    FilterChip(
                        selected = preset == p,
                        onClick = { preset = p },
                        label = { MokText(p.labelFa) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText("اجازه روشن کردن دوربین به پخش‌کنندگان", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Switch(checked = allowCamera, onCheckedChange = { allowCamera = it })
            }
        }
        OutlinedTextField(
            value = maxPubText,
            onValueChange = { maxPubText = it.filter(Char::isDigit) },
            label = { MokText("حداکثر پخش‌کننده هم‌زمان") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Full Live Video / Audio Room Screen with main stage, floating self-preview,
 * participant count, connection/network quality badge, speak request queue,
 * and admin moderation controls (mute/disable camera/promote/demote/kick/end).
 */
@Composable
fun LiveVideoRoomScreen(
    roomId: String,
    portalSession: PortalAuthSession,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val token = portalSession.token.takeIf { portalSession.authenticated }.orEmpty()
    val permController = rememberLiveMediaPermissionController()

    var joinPayload by remember { mutableStateOf<LiveRoomJoinPayload?>(null) }
    var joinError by remember { mutableStateOf<String?>(null) }
    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var showParticipantsSheet by remember { mutableStateOf(false) }
    var selectedModParticipant by remember { mutableStateOf<LiveRoomParticipant?>(null) }
    var qualityMenuExpanded by remember { mutableStateOf(false) }
    var joinAttempt by remember { mutableIntStateOf(0) }
    var entryTransitionActive by remember(roomId) { mutableStateOf(token.isNotBlank()) }
    var exitTransitionActive by remember(roomId) { mutableStateOf(false) }
    var exitTransitionTriggered by remember(roomId) { mutableStateOf(false) }

    LaunchedEffect(roomId, token, joinAttempt) {
        if (token.isBlank()) {
            joinError = "برای ورود به اتاق زنده ابتدا وارد حساب کاربری خود شوید."
            entryTransitionActive = false
            return@LaunchedEffect
        }
        joinError = null
        LiveVideoApiClient.joinRoom(token, roomId)
            .onSuccess { payload ->
                if (payload.room.status.equals("ENDED", ignoreCase = true)) {
                    joinError = "این پخش زنده به پایان رسیده است."
                    entryTransitionActive = false
                    return@onSuccess
                }
                joinPayload = payload
                joinError = null
            }
            .onFailure { err ->
                joinError = err.message ?: "ورود به اتاق زنده ناموفق بود."
                entryTransitionActive = false
            }
    }

    val payload = joinPayload
    val manager = remember(roomId, payload?.participant?.userId) {
        val p = payload ?: return@remember null
        LiveVideoRoomManager(
            appContext = context.applicationContext,
            roomId = roomId,
            bearerToken = token,
            initialRoom = p.room,
            initialMe = p.participant,
            initialSfu = p.sfu,
            onServerError = { msg -> actionFeedback = msg }
        )
    }

    val connState by (
        manager?.connectionState?.collectAsStateWithLifecycle()
            ?: remember { mutableStateOf(LiveConnectionState.CONNECTING) }
        )
    val lifecycleOwner = LocalLifecycleOwner.current
    var backDispatched by remember(roomId) { mutableStateOf(false) }

    fun safeBack() {
        if (backDispatched) return
        backDispatched = true
        onBack()
    }

    fun leaveManually() {
        manager?.disconnect()
        safeBack()
    }

    LaunchedEffect(manager) {
        val m = manager ?: return@LaunchedEffect
        val perms = checkLiveMediaPermissions(context)
        m.connect(hasCameraPermission = perms.hasCamera, hasAudioPermission = perms.hasAudio)
    }

    LaunchedEffect(connState, manager) {
        if (manager != null && connState == LiveConnectionState.ENDED && !exitTransitionTriggered) {
            exitTransitionTriggered = true
            entryTransitionActive = false
            manager.disconnect()
            exitTransitionActive = true
        }
    }

    DisposableEffect(lifecycleOwner, manager) {
        val m = manager ?: return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> m.onHostPause()
                Lifecycle.Event.ON_STOP -> m.onHostPause()
                Lifecycle.Event.ON_RESUME -> {
                    val perms = checkLiveMediaPermissions(context)
                    m.onHostResume(hasCameraPermission = perms.hasCamera, hasAudioPermission = perms.hasAudio)
                }
                Lifecycle.Event.ON_DESTROY -> m.disconnect()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            m.disconnect()
        }
    }

    // Single stable call site for EXIT transition.
    if (exitTransitionActive) {
        LiveRoomTransitionOverlay(
            mode = LiveTransitionMode.EXIT,
            onCompleted = { safeBack() }
        )
        return
    }

    // Single stable call site for ENTRY transition (persists across joinRoom HTTP + LiveKit connect).
    if (entryTransitionActive) {
        val entryReady = payload != null && connState == LiveConnectionState.CONNECTED
        val entryError = joinError != null ||
            (payload != null && (connState == LiveConnectionState.ERROR || connState == LiveConnectionState.DISCONNECTED))
        LiveRoomTransitionOverlay(
            mode = LiveTransitionMode.ENTRY,
            isConnectionReady = entryReady,
            hasConnectionError = entryError,
            onCompleted = { entryTransitionActive = false },
            onCancelled = { leaveManually() },
            onErrorExit = { entryTransitionActive = false }
        )
        return
    }

    if (payload == null || manager == null) {
        BackHandler(onBack = { safeBack() })
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MokMidnight)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (joinError == null) {
                        CircularProgressIndicator(color = GoldLight)
                        MokText("در حال اتصال به اتاق زنده...", color = WarmWhite)
                    } else {
                        MokText(joinError.orEmpty(), color = Color(0xFFFF8A80), style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (token.isNotBlank() && !joinError.orEmpty().contains("پایان")) {
                                Button(
                                    onClick = {
                                        entryTransitionActive = true
                                        joinAttempt += 1
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { MokText("تلاش مجدد") }
                            }
                            OutlinedButton(
                                onClick = { safeBack() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { MokText("بازگشت", color = GoldLight) }
                        }
                    }
                }
            }
        }
        return
    }

    val room by manager.room.collectAsStateWithLifecycle()
    val me by manager.me.collectAsStateWithLifecycle()
    val netQuality by manager.networkQuality.collectAsStateWithLifecycle()
    val preset by manager.qualityPreset.collectAsStateWithLifecycle()
    val remoteVideoAvailable by manager.remoteVideoAvailable.collectAsStateWithLifecycle()
    val remoteVideoName by manager.remoteVideoParticipantName.collectAsStateWithLifecycle()
    val canManage = payload.canManage

    BackHandler(enabled = true) {
        leaveManually()
    }

    val speakQueue = remember(room.participants) {
        room.participants.filter { it.handRaised && !it.canPublish }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MokMidnight)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar with live status, network quality, participant count, quality selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MokDeepNavy)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = { leaveManually() }, modifier = Modifier.testTag("live_room_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "خروج", tint = GoldLight)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(room.title, color = WarmWhite, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val badgeColor = when (connState) {
                                LiveConnectionState.CONNECTED -> Color(0xFF4CAF50)
                                LiveConnectionState.RECONNECTING, LiveConnectionState.CONNECTING -> GoldAccent
                                else -> Color(0xFFE57373)
                            }
                            Box(Modifier.size(8.dp).clip(CircleShape).background(badgeColor))
                            MokText(
                                text = "${connState.labelFa} • شبکه: ${netQuality.labelFa}",
                                color = CreamBg.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MokRoyalNavy,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable { showParticipantsSheet = true }
                            .testTag("live_room_participants_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = "شرکت‌کنندگان", tint = GoldLight, modifier = Modifier.size(16.dp))
                            MokText(room.participantsCount.toString(), color = WarmWhite, style = MaterialTheme.typography.labelSmall)
                            if (speakQueue.isNotEmpty() && canManage) {
                                MokText("(${speakQueue.size} صف)", color = GoldAccent, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (room.roomType == LiveRoomType.VIDEO) {
                        Box {
                            IconButton(onClick = { qualityMenuExpanded = true }, modifier = Modifier.testTag("live_room_quality_btn")) {
                                Icon(Icons.Default.MoreVert, contentDescription = "تنظیم کیفیت", tint = GoldLight)
                            }
                            DropdownMenu(expanded = qualityMenuExpanded, onDismissRequest = { qualityMenuExpanded = false }) {
                                LiveVideoQualityPreset.entries.forEach { q ->
                                    DropdownMenuItem(
                                        text = { MokText(q.labelFa) },
                                        onClick = {
                                            qualityMenuExpanded = false
                                            manager.setQualityPreset(q)
                                        }
                                    )
                                }
                                if (canManage) {
                                    DropdownMenuItem(
                                        text = { MokText("پایان دادن به پخش زنده", color = Color(0xFFD32F2F)) },
                                        leadingIcon = { Icon(Icons.Default.StopCircle, null, tint = Color(0xFFD32F2F)) },
                                        onClick = {
                                            qualityMenuExpanded = false
                                            manager.endLiveRoom {
                                                if (!exitTransitionTriggered) {
                                                    exitTransitionTriggered = true
                                                    entryTransitionActive = false
                                                    exitTransitionActive = true
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Error/info toast banner
                actionFeedback?.let { msg ->
                    Surface(
                        color = Color(0xFF4E342E),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MokText(msg, color = WarmWhite, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { actionFeedback = null }) { MokText("بستن", color = GoldLight) }
                        }
                    }
                }

                // Main video stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    if (room.roomType == LiveRoomType.VIDEO) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black,
                            border = BorderStroke(1.2.dp, MetallicGoldBrush),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AndroidView(
                                    factory = { ctx ->
                                        SurfaceViewRenderer(ctx).also { manager.attachRemoteRenderer(it) }
                                    },
                                    update = { renderer ->
                                        manager.attachRemoteRenderer(renderer)
                                    },
                                    onRelease = { renderer ->
                                        manager.detachRemoteRenderer(renderer)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (!remoteVideoAvailable) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(MokRoyalNavy.copy(alpha = 0.92f), MokMidnight))),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VideocamOff,
                                            contentDescription = "تصویر فعال نیست",
                                            tint = GoldLight.copy(alpha = 0.7f),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        MokText(
                                            text = when (connState) {
                                                LiveConnectionState.CONNECTING -> "در حال اتصال به سرور رسانه زنده (LiveKit)..."
                                                LiveConnectionState.RECONNECTING -> "در حال بازیابی اتصال رسانه..."
                                                LiveConnectionState.ERROR -> "اتصال به سرور رسانه زنده برقرار نشد"
                                                LiveConnectionState.ENDED -> "این پخش زنده به پایان رسیده است"
                                                else -> if (remoteVideoName.isNotBlank()) "دوربین $remoteVideoName خاموش است" else "در انتظار تصویر پخش‌کننده..."
                                            },
                                            color = WarmWhite,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (connState == LiveConnectionState.ERROR) {
                                            Spacer(Modifier.height(12.dp))
                                            Button(
                                                onClick = {
                                                    val perms = checkLiveMediaPermissions(context)
                                                    manager.retryConnection(perms.hasCamera, perms.hasAudio)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("live_room_retry_btn")
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                MokText("تلاش مجدد")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Floating self-preview
                        if (me.canPublish && me.isCameraOn) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, GoldLight),
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                                    .width(108.dp)
                                    .aspectRatio(3f / 4f)
                                    .testTag("live_room_self_preview")
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        SurfaceViewRenderer(ctx).also { manager.attachLocalRenderer(it) }
                                    },
                                    update = { renderer ->
                                        manager.attachLocalRenderer(renderer)
                                    },
                                    onRelease = { renderer ->
                                        manager.detachLocalRenderer(renderer)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        // Audio Room Grid Stage
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(room.participants.chunked(2)) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { p ->
                                        VideoParticipantTile(
                                            participant = p,
                                            isLocal = p.userId == me.userId,
                                            onClick = if (canManage && p.userId != me.userId) ({ selectedModParticipant = p }) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(140.dp)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Active quality pill in bottom-start of stage
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        MokText(
                            text = "${room.roomType.labelFa} • ${preset.labelFa}",
                            color = GoldLight,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Bottom broadcast controls bar
                BroadcastControlsBar(
                    canPublish = me.canPublish,
                    isVideoRoom = room.roomType == LiveRoomType.VIDEO,
                    isMicOn = me.isMicOn,
                    isCameraOn = me.isCameraOn,
                    handRaised = me.handRaised,
                    isServerMuted = me.isServerMuted,
                    isCameraDisabledByServer = me.isCameraServerDisabled,
                    onToggleMic = {
                        val perms = checkLiveMediaPermissions(context)
                        if (!perms.hasAudio) {
                            permController.requestPermissions(false)
                        } else {
                            manager.toggleMic(true)
                        }
                    },
                    onToggleCamera = {
                        val perms = checkLiveMediaPermissions(context)
                        if (!perms.hasCamera) {
                            permController.requestPermissions(true)
                        } else {
                            manager.toggleCamera(true)
                        }
                    },
                    onSwitchCamera = { manager.switchCamera() },
                    onToggleSpeakRequest = { manager.toggleSpeakRequest() },
                    onLeave = { leaveManually() },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (showParticipantsSheet) {
        AlertDialog(
            onDismissRequest = { showParticipantsSheet = false },
            containerColor = WarmWhite,
            title = { MokText("شرکت‌کنندگان و صف صحبت (${room.participantsCount})", color = MokDeepNavy) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (canManage && speakQueue.isNotEmpty()) {
                        item {
                            MokText("صف درخواست صحبت", color = DeepGold, style = MaterialTheme.typography.labelLarge)
                        }
                        items(speakQueue, key = { "q_${it.userId}" }) { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MokText(p.displayName, color = TextPrimary, modifier = Modifier.weight(1f))
                                TextButton(onClick = { manager.moderate(p.userId, "APPROVE_SPEAK") }) {
                                    MokText("تأیید", color = TraditionalJade)
                                }
                                TextButton(onClick = { manager.moderate(p.userId, "DENY_SPEAK") }) {
                                    MokText("رد", color = Color(0xFFD32F2F))
                                }
                            }
                        }
                    }
                    items(room.participants, key = { "all_${it.userId}" }) { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canManage && p.userId != me.userId) {
                                    showParticipantsSheet = false
                                    selectedModParticipant = p
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(p.displayName, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                MokText(if (p.canPublish) "پخش‌کننده" else "تماشاگر", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(if (p.isMicOn) Icons.Default.Mic else Icons.Default.MicOff, null, tint = if (p.isMicOn) TraditionalJade else TextSecondary, modifier = Modifier.size(16.dp))
                                Icon(if (p.isCameraOn) Icons.Default.Videocam else Icons.Default.VideocamOff, null, tint = if (p.isCameraOn) TraditionalJade else TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showParticipantsSheet = false }) { MokText("بستن") }
            }
        )
    }

    selectedModParticipant?.let { target ->
        AlertDialog(
            onDismissRequest = { selectedModParticipant = null },
            containerColor = WarmWhite,
            title = { MokText("مدیریت ${target.displayName}", color = MokDeepNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            manager.moderate(target.userId, if (target.canPublish) "DEMOTE_VIEWER" else "PROMOTE_PUBLISHER")
                            selectedModParticipant = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        MokText(if (target.canPublish) "تغییر به تماشاگر" else "ارتقا به پخش‌کننده")
                    }
                    OutlinedButton(
                        onClick = {
                            manager.moderate(target.userId, if (target.isServerMuted) "UNMUTE" else "MUTE")
                            selectedModParticipant = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        MokText(if (target.isServerMuted) "لغو بی‌صدا کردن" else "بی‌صدا کردن میکروفون")
                    }
                    if (room.roomType == LiveRoomType.VIDEO) {
                        OutlinedButton(
                            onClick = {
                                manager.moderate(target.userId, if (target.isCameraServerDisabled) "ALLOW_CAMERA" else "DISABLE_CAMERA")
                                selectedModParticipant = null
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            MokText(if (target.isCameraServerDisabled) "اجازه روشن کردن دوربین" else "مسدود کردن دوربین")
                        }
                    }
                    Button(
                        onClick = {
                            manager.moderate(target.userId, "KICK")
                            selectedModParticipant = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F), contentColor = WarmWhite),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PersonRemove, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        MokText("اخراج از اتاق")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedModParticipant = null }) { MokText("انصراف") }
            }
        )
    }
}
