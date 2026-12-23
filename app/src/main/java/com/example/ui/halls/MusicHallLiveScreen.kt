package com.example.ui.halls

import com.example.ui.cms.MokText

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CommentsDisabled
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.auth.MusicHallsApiClient
import com.example.auth.MusicHallsGuestStore
import com.example.data.model.PortalAuthSession
import com.example.ui.components.LiveRoomTransitionOverlay
import com.example.ui.components.LiveTransitionMode
import com.example.ui.theme.CreamBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.launch
import org.webrtc.SurfaceViewRenderer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
fun MusicHallLiveScreen(
    hallId: String,
    liveId: String,
    isHost: Boolean,
    portalSession: PortalAuthSession,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bearerToken = portalSession.token.takeIf { portalSession.authenticated }.orEmpty()
    var guestIdentity by remember { mutableStateOf(MusicHallsGuestStore.load(context)) }
    val activeGuestToken = guestIdentity?.guestToken.orEmpty()

    var hasMediaPermissions by remember {
        mutableStateOf(
            !isHost || (
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                )
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasMediaPermissions = grants[Manifest.permission.CAMERA] == true &&
            grants[Manifest.permission.RECORD_AUDIO] == true
    }

    LaunchedEffect(isHost) {
        if (isHost && !hasMediaPermissions) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    var joinPayload by remember { mutableStateOf<HallLiveJoinPayload?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var commentsEnabled by remember { mutableStateOf(true) }
    var isPaused by remember { mutableStateOf(false) }
    var isLiked by remember { mutableStateOf(false) }
    var likesCount by remember { mutableIntStateOf(0) }
    var heartTrigger by remember { mutableIntStateOf(0) }
    var heartColorIndex by remember { mutableIntStateOf(0) }
    val liveComments = remember { mutableStateListOf<MusicHallComment>() }
    var commentDraft by remember { mutableStateOf("") }
    var showGuestModal by remember { mutableStateOf(false) }
    var showEndDialog by remember { mutableStateOf(false) }
    var archiveUrlInput by remember { mutableStateOf("") }
    var endErrorMsg by remember { mutableStateOf<String?>(null) }
    var entryTransitionActive by remember(hallId, liveId) { mutableStateOf(true) }
    var exitTransitionActive by remember(hallId, liveId) { mutableStateOf(false) }
    var exitTransitionTriggered by remember(hallId, liveId) { mutableStateOf(false) }
    var liveEndedByServer by remember(hallId, liveId) { mutableStateOf(false) }
    var joinAttempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(hallId, liveId, joinAttempt) {
        loadError = null
        MusicHallsApiClient.joinLive(hallId, liveId, bearerToken, activeGuestToken)
            .onSuccess { p ->
                if (p.live.status.equals("ENDED", ignoreCase = true)) {
                    loadError = "این پخش زنده به پایان رسیده است."
                    entryTransitionActive = false
                    return@onSuccess
                }
                joinPayload = p
                commentsEnabled = p.live.commentsEnabled
                isLiked = p.isLiked
                likesCount = p.likesCount
                liveComments.clear()
                liveComments.addAll(p.comments.takeLast(40))
            }
            .onFailure {
                loadError = it.message ?: "اتصال به پخش زنده ممکن نشد."
                entryTransitionActive = false
            }
    }

    val engine = remember(joinPayload?.sfu?.sfuRoomName, hasMediaPermissions, isHost) {
        val p = joinPayload ?: return@remember null
        if (isHost && !hasMediaPermissions) return@remember null
        HallLiveVideoEngine(
            appContext = context.applicationContext,
            isHost = isHost,
            baseHttpUrl = MusicHallsApiClient.baseUrl(),
            liveId = liveId,
            authToken = if (isHost) bearerToken else (bearerToken.ifBlank { activeGuestToken }),
            sfuInfo = p.sfu,
            onLiveComment = { c ->
                scope.launch {
                    if (liveComments.none { it.commentId == c.commentId }) {
                        liveComments.add(c)
                        if (liveComments.size > 60) liveComments.removeAt(0)
                    }
                }
            },
            onCommentDeleted = { cid ->
                scope.launch { liveComments.removeAll { it.commentId == cid } }
            },
            onFloatingHeart = { idx ->
                scope.launch {
                    heartColorIndex = idx
                    heartTrigger += 1
                }
            },
            onLiveStatusChanged = { st, cmtEnabled, _ ->
                scope.launch {
                    if (cmtEnabled != null) commentsEnabled = cmtEnabled
                    if (st.equals("PAUSED", true)) isPaused = true
                    else if (st.equals("LIVE", true)) isPaused = false
                    else if (st.equals("ENDED", true)) liveEndedByServer = true
                }
            }
        )
    }

    DisposableEffect(engine) {
        engine?.start()
        onDispose { engine?.release() }
    }

    val connState by (engine?.connState?.collectAsState() ?: remember { mutableStateOf(HallLiveConnState.CONNECTING) })
    val viewerCount by (engine?.viewerCount?.collectAsState() ?: remember { mutableStateOf(joinPayload?.live?.viewerCount ?: 0) })

    fun leaveManually() {
        engine?.release()
        onBack()
    }

    fun triggerServerEndExit() {
        if (exitTransitionTriggered) return
        exitTransitionTriggered = true
        entryTransitionActive = false
        showEndDialog = false
        engine?.stopForEnd()
        exitTransitionActive = true
    }

    LaunchedEffect(connState, liveEndedByServer) {
        if (liveEndedByServer || connState == HallLiveConnState.ENDED) {
            triggerServerEndExit()
        }
    }

    BackHandler(enabled = !entryTransitionActive && !exitTransitionActive) {
        leaveManually()
    }

    val isEntryReady = joinPayload != null && (
        connState == HallLiveConnState.LIVE ||
            connState == HallLiveConnState.PAUSED ||
            (isHost && !hasMediaPermissions)
        )
    val hasEntryError = loadError != null || connState == HallLiveConnState.ERROR

    fun sendCommentNow() {
        val text = commentDraft.trim()
        if (text.isEmpty()) return
        if (!portalSession.authenticated && guestIdentity == null) {
            showGuestModal = true
            return
        }
        scope.launch {
            MusicHallsApiClient.postComment(hallId, "LIVE", liveId, text, "", bearerToken, guestIdentity?.guestToken.orEmpty())
                .onSuccess { c ->
                    commentDraft = ""
                    if (liveComments.none { it.commentId == c.commentId }) liveComments.add(c)
                }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("music_hall_live_screen")
        ) {
            if (exitTransitionActive) {
                LiveRoomTransitionOverlay(
                    mode = LiveTransitionMode.EXIT,
                    onCompleted = { onBack() }
                )
                return@Box
            }

            if (entryTransitionActive) {
                LiveRoomTransitionOverlay(
                    mode = LiveTransitionMode.ENTRY,
                    isConnectionReady = isEntryReady,
                    hasConnectionError = hasEntryError,
                    onCompleted = { entryTransitionActive = false },
                    onCancelled = { leaveManually() },
                    onErrorExit = { entryTransitionActive = false }
                )
                return@Box
            }

            // Real WebRTC Video Surface (mounted only after transition completes to avoid SurfaceView Z-order bleed)
            if (engine != null && connState != HallLiveConnState.ERROR && loadError == null) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).also { renderer ->
                            if (isHost) engine.attachLocalRenderer(renderer)
                            else engine.attachRemoteRenderer(renderer)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isHost && !hasMediaPermissions && loadError == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MokText("برای شروع پخش زنده، دسترسی دوربین و میکروفون لازم است.", color = WarmWhite)
                    Button(
                        onClick = { permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { MokText("دادن دسترسی دوربین و میکروفون") }
                }
            } else if (loadError != null || connState == HallLiveConnState.ERROR) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(loadError ?: "اتصال به سرور پخش زنده برقرار نشد.", color = WarmWhite)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (loadError == null || !loadError.orEmpty().contains("پایان")) {
                            Button(
                                onClick = {
                                    entryTransitionActive = true
                                    joinPayload = null
                                    joinAttempt += 1
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { MokText("تلاش مجدد") }
                        }
                        TextButton(onClick = { leaveManually() }, modifier = Modifier.heightIn(min = 48.dp)) {
                            MokText("بازگشت", color = GoldLight)
                        }
                    }
                }
            } else {
                CircularProgressIndicator(color = GoldLight, modifier = Modifier.align(Alignment.Center))
            }

            // Atmospheric top/bottom scrims
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
            )

            // Floating live hearts canvas
            MokFloatingHeartsOverlay(
                triggerCount = heartTrigger,
                lastColorIndex = heartColorIndex,
                modifier = Modifier.fillMaxSize()
            )

            // Top HUD bar (Instagram-Live caliber with MOK luxury styling)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (connState == HallLiveConnState.LIVE) Color(0xFFD32F2F) else MokDeepNavy.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.RadioButtonChecked, null, tint = WarmWhite, modifier = Modifier.size(14.dp))
                            MokText(
                                text = if (connState == HallLiveConnState.LIVE) "LIVE" else connState.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.48f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.RemoveRedEye, null, tint = GoldLight, modifier = Modifier.size(15.dp))
                            MokText(viewerCount.toString(), color = WarmWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isHost) {
                        IconButton(onClick = { engine?.switchCamera() }) {
                            Icon(Icons.Default.Cameraswitch, contentDescription = "تعویض دوربین", tint = WarmWhite)
                        }
                    }
                    IconButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "پخش زنده ${joinPayload?.live?.title.orEmpty()}\n${MusicHallsApiClient.baseUrl()}/halls/$hallId/live/$liveId")
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "اشتراک‌گذاری پخش زنده")) }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "اشتراک‌گذاری", tint = GoldLight)
                    }
                    IconButton(onClick = { leaveManually() }, modifier = Modifier.testTag("live_close_btn")) {
                        Icon(Icons.Default.Close, contentDescription = "خروج", tint = WarmWhite)
                    }
                }
            }

            // Host-end feedback banner when ending fails
            endErrorMsg?.let { msg ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 60.dp, start = 16.dp, end = 16.dp),
                    color = ErrorRed.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(msg, color = WarmWhite, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { endErrorMsg = null }) { MokText("بستن", color = GoldLight) }
                    }
                }
            }

            // Bottom Comments Stream + Action Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Scrolling live comment overlay
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .heightIn(max = 210.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(liveComments.takeLast(12), key = { it.commentId }) { c ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.44f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    MokText(
                                        text = c.authorName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (c.isAdminReply) GoldLight else Color(0xFFFFD580),
                                        fontWeight = FontWeight.Medium
                                    )
                                    MokText(c.body, style = MaterialTheme.typography.bodySmall, color = WarmWhite, lineHeight = 18.sp)
                                }
                                if (isHost) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "حذف",
                                        tint = Color.White.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                scope.launch {
                                                    MusicHallsApiClient.deleteComment(bearerToken, hallId, c.commentId)
                                                        .onSuccess { liveComments.removeAll { it.commentId == c.commentId } }
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                // Host Control Row
                if (isHost) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val next = !isPaused
                                isPaused = next
                                engine?.setLocalMediaPaused(next)
                                scope.launch { MusicHallsApiClient.controlLive(bearerToken, hallId, liveId, if (next) "PAUSE" else "RESUME") }
                            },
                            modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = "توقف/ادامه", tint = GoldLight)
                        }
                        IconButton(
                            onClick = {
                                val next = !commentsEnabled
                                commentsEnabled = next
                                scope.launch { MusicHallsApiClient.controlLive(bearerToken, hallId, liveId, "TOGGLE_COMMENTS", commentsEnabled = next) }
                            },
                            modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(if (commentsEnabled) Icons.Default.ChatBubble else Icons.Default.CommentsDisabled, contentDescription = "دیدگاه‌ها", tint = GoldLight)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { showEndDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("live_host_end_btn")
                        ) {
                            Icon(Icons.Default.StopCircle, null)
                            Spacer(Modifier.width(5.dp))
                            MokText("پایان پخش")
                        }
                    }
                }

                // Comment Input & Floating Heart Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (commentsEnabled) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            placeholder = { MokText("دیدگاه زنده...", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldLight,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                                focusedTextColor = WarmWhite,
                                unfocusedTextColor = WarmWhite,
                                cursorColor = GoldLight
                            ),
                            modifier = Modifier.weight(1f).testTag("live_comment_input")
                        )
                        IconButton(
                            onClick = { sendCommentNow() },
                            modifier = Modifier.clip(CircleShape).background(GoldAccent).testTag("live_comment_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال", tint = MokMidnight)
                        }
                    } else {
                        Surface(
                            color = Color.Black.copy(alpha = 0.48f),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MokText(
                                "دیدگاه‌ها توسط میزبان غیرفعال شده‌اند.",
                                color = CreamBg.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            heartColorIndex = (heartColorIndex + 1) % 5
                            heartTrigger += 1
                            engine?.sendFloatingHeart(heartColorIndex)
                            if (!isLiked) {
                                scope.launch {
                                    MusicHallsApiClient.toggleLike(hallId, "LIVE", liveId, bearerToken, activeGuestToken)
                                        .onSuccess { (liked, count) -> isLiked = liked; likesCount = count }
                                }
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .border(1.dp, HeartCrimson.copy(alpha = 0.6f), CircleShape)
                            .testTag("live_heart_btn")
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = "ارسال قلب", tint = HeartCrimson)
                    }
                }
            }
        }
    }

    if (showGuestModal) {
        MokGuestIdentityDialog(
            onDismiss = { showGuestModal = false },
            onAuthenticated = { identity ->
                guestIdentity = identity
                showGuestModal = false
                sendCommentNow()
            }
        )
    }

    if (showEndDialog) {
        AlertDialog(
            onDismissRequest = { showEndDialog = false },
            containerColor = MokDeepNavy,
            titleContentColor = GoldLight,
            textContentColor = CreamBg,
            title = { MokText("پایان پخش زنده") },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText("آیا مایلید پخش زنده پایان یابد؟ در صورت داشتن لینک ضبط‌شده، می‌توانید آن را به عنوان ویدیو آرشیو کنید.")
                    OutlinedTextField(
                        value = archiveUrlInput,
                        onValueChange = { archiveUrlInput = it },
                        label = { MokText("نشانی ویدیو ضبط‌شده (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndDialog = false
                        val recUrl = archiveUrlInput.trim()
                        scope.launch {
                            MusicHallsApiClient.controlLive(
                                bearerToken,
                                hallId,
                                liveId,
                                "END",
                                archiveAsVideo = recUrl.isNotBlank(),
                                recordedVideoUrl = recUrl
                            ).onSuccess {
                                liveEndedByServer = true
                                triggerServerEndExit()
                            }.onFailure { err ->
                                endErrorMsg = err.message ?: "پایان دادن به پخش زنده ناموفق بود."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite)
                ) { MokText("پایان پخش") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDialog = false }) { MokText("ادامه پخش", color = GoldLight) }
            }
        )
    }
}
