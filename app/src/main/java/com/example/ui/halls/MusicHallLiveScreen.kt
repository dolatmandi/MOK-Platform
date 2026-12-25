package com.example.ui.halls

import com.example.ui.cms.MokText

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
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
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.ScreenRotation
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import io.livekit.android.renderer.SurfaceViewRenderer as LkSurfaceViewRenderer

enum class LiveFullscreenMode {
    NORMAL,
    PORTRAIT_FULLSCREEN,
    LANDSCAPE_FULLSCREEN
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun MusicHallLiveScreen(
    hallId: String,
    liveId: String,
    isHost: Boolean,
    portalSession: PortalAuthSession,
    skipEntryAnimation: Boolean = false,
    onFullscreenChanged: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val liveTheme = LocalLiveHallsTheme.current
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
    var entryTransitionActive by remember(hallId, liveId, skipEntryAnimation) {
        mutableStateOf(!skipEntryAnimation)
    }
    var exitTransitionActive by remember(hallId, liveId) { mutableStateOf(false) }
    var exitTransitionTriggered by remember(hallId, liveId) { mutableStateOf(false) }
    var liveEndedByServer by remember(hallId, liveId) { mutableStateOf(false) }
    var joinAttempt by remember { mutableIntStateOf(0) }
    var fullscreenMode by remember { mutableStateOf(LiveFullscreenMode.NORMAL) }
    var showLandscapeExitConfirm by remember { mutableStateOf(false) }
    var userForcedOrientation by remember { mutableStateOf(false) }
    var backDispatched by remember(hallId, liveId) { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun safeBack() {
        if (backDispatched) return
        backDispatched = true
        onBack()
    }

    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val activity = remember(context) { context.findActivity() }
    val initialOrientation = remember(activity) {
        activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    // Follow physical rotation cleanly when the user has not explicitly locked a mode.
    LaunchedEffect(configuration.orientation) {
        if (!userForcedOrientation) {
            fullscreenMode = if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                LiveFullscreenMode.LANDSCAPE_FULLSCREEN
            } else if (fullscreenMode == LiveFullscreenMode.LANDSCAPE_FULLSCREEN) {
                LiveFullscreenMode.NORMAL
            } else {
                fullscreenMode
            }
        }
    }

    // Apply immersive system bars & requested orientation without recreating the Activity.
    LaunchedEffect(fullscreenMode, activity) {
        onFullscreenChanged(fullscreenMode != LiveFullscreenMode.NORMAL)
        val win = activity?.window
        if (win != null) {
            val controller = WindowCompat.getInsetsController(win, view)
            if (fullscreenMode != LiveFullscreenMode.NORMAL) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(activity) {
        onDispose {
            onFullscreenChanged(false)
            activity?.let { act ->
                val controller = WindowCompat.getInsetsController(act.window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = initialOrientation
            }
        }
    }

    fun applyFullscreenMode(next: LiveFullscreenMode, forceOrientation: Boolean = true) {
        userForcedOrientation = forceOrientation
        fullscreenMode = next
        activity?.requestedOrientation = when (next) {
            LiveFullscreenMode.LANDSCAPE_FULLSCREEN -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            LiveFullscreenMode.PORTRAIT_FULLSCREEN -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            LiveFullscreenMode.NORMAL -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        if (next == LiveFullscreenMode.NORMAL) {
            userForcedOrientation = false
        }
    }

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

    val engine = remember(
        joinPayload?.sfu?.sfuRoomName,
        joinPayload?.sfu?.sfuToken,
        joinPayload?.sfu?.turnExpiresAt,
        hasMediaPermissions,
        isHost
    ) {
        val p = joinPayload ?: return@remember null
        if (isHost && !hasMediaPermissions) return@remember null
        HallLiveVideoEngine(
            appContext = context.applicationContext,
            isHost = isHost,
            baseHttpUrl = MusicHallsApiClient.baseUrl(),
            hallId = hallId,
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

    DisposableEffect(lifecycleOwner, engine, activity) {
        engine?.start()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY && activity?.isFinishing == true) {
                engine?.release()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            engine?.release()
        }
    }

    LaunchedEffect(fullscreenMode, engine) {
        engine?.setFullscreenScaling(fitContent = fullscreenMode == LiveFullscreenMode.LANDSCAPE_FULLSCREEN)
    }

    val connState by (engine?.connState?.collectAsState() ?: remember { mutableStateOf(HallLiveConnState.CONNECTING) })
    val engineError by (engine?.connectionError?.collectAsState() ?: remember { mutableStateOf<String?>(null) })
    val viewerCount by (engine?.viewerCount?.collectAsState() ?: remember { mutableStateOf(joinPayload?.live?.viewerCount ?: 0) })
    val cameraNotice by (engine?.cameraNotice?.collectAsState() ?: remember { mutableStateOf<String?>(null) })
    val remoteVideoAvailable by (engine?.remoteVideoAvailable?.collectAsState() ?: remember { mutableStateOf(false) })
    val hasRemoteAudioTrack by (engine?.hasRemoteAudioTrack?.collectAsState() ?: remember { mutableStateOf(false) })

    fun leaveManually() {
        applyFullscreenMode(LiveFullscreenMode.NORMAL, forceOrientation = false)
        engine?.release()
        safeBack()
    }

    fun triggerServerEndExit() {
        if (exitTransitionTriggered) return
        exitTransitionTriggered = true
        entryTransitionActive = false
        showEndDialog = false
        showLandscapeExitConfirm = false
        applyFullscreenMode(LiveFullscreenMode.NORMAL, forceOrientation = false)
        engine?.stopForEnd()
        exitTransitionActive = true
    }

    LaunchedEffect(connState, liveEndedByServer) {
        if (liveEndedByServer || connState == HallLiveConnState.ENDED) {
            triggerServerEndExit()
        }
    }

    BackHandler(enabled = !entryTransitionActive && !exitTransitionActive) {
        if (fullscreenMode != LiveFullscreenMode.NORMAL) {
            applyFullscreenMode(LiveFullscreenMode.NORMAL, forceOrientation = false)
        } else {
            leaveManually()
        }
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
                    onCompleted = { safeBack() }
                )
                return@Box
            }

            if (entryTransitionActive) {
                LiveRoomTransitionOverlay(
                    mode = LiveTransitionMode.ENTRY,
                    hallName = joinPayload?.hall?.name?.ifBlank { joinPayload?.live?.title.orEmpty() }
                        ?: joinPayload?.live?.title.orEmpty(),
                    isConnectionReady = isEntryReady,
                    hasConnectionError = hasEntryError,
                    onCompleted = { entryTransitionActive = false },
                    onCancelled = { leaveManually() },
                    onErrorExit = { entryTransitionActive = false }
                )
                return@Box
            }

            // Real One-Way Video Surface (LiveKit SFU primary, WebRTC P2P fallback)
            if (engine != null && connState != HallLiveConnState.ERROR && loadError == null) {
                if (engine.usesLiveKitSfu) {
                    AndroidView(
                        factory = { ctx ->
                            LkSurfaceViewRenderer(ctx).also { renderer ->
                                if (isHost) engine.attachLiveKitLocalRenderer(renderer)
                                else engine.attachLiveKitRemoteRenderer(renderer)
                            }
                        },
                        onRelease = { renderer ->
                            if (isHost) engine.detachLiveKitLocalRenderer(renderer)
                            else engine.detachLiveKitRemoteRenderer(renderer)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).also { renderer ->
                                if (isHost) engine.attachLocalRenderer(renderer)
                                else engine.attachRemoteRenderer(renderer)
                            }
                        },
                        onRelease = { renderer ->
                            if (isHost) engine.detachLocalRenderer(renderer)
                            else engine.detachRemoteRenderer(renderer)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (!isHost && !remoteVideoAvailable) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (connState == HallLiveConnState.CONNECTING || connState == HallLiveConnState.RECONNECTING) {
                            CircularProgressIndicator(color = liveTheme.primaryAccent)
                        }
                        val statusMsg = when {
                            connState == HallLiveConnState.RECONNECTING -> "در حال بازیابی اتصال تصویر..."
                            connState == HallLiveConnState.CONNECTING -> "در حال اتصال به پخش زنده..."
                            hasRemoteAudioTrack -> "پخش صوتی فعال است؛ تصویر میزبان در حال حاضر خاموش است."
                            else -> "در انتظار دریافت تصویر از میزبان..."
                        }
                        MokText(
                            text = statusMsg,
                            color = liveTheme.textPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else if (isHost && !hasMediaPermissions && loadError == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MokText("برای شروع پخش زنده، دسترسی دوربین و میکروفون لازم است.", color = liveTheme.textPrimary)
                    Button(
                        onClick = { permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) },
                        colors = ButtonDefaults.buttonColors(containerColor = liveTheme.buttonBackground, contentColor = liveTheme.buttonText),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { MokText("دادن دسترسی دوربین و میکروفون") }
                }
            } else if (loadError != null || connState == HallLiveConnState.ERROR) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(loadError ?: engineError ?: "اتصال به سرور پخش زنده برقرار نشد.", color = liveTheme.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (loadError == null || !loadError.orEmpty().contains("پایان")) {
                            Button(
                                onClick = {
                                    entryTransitionActive = true
                                    joinPayload = null
                                    joinAttempt += 1
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = liveTheme.buttonBackground, contentColor = liveTheme.buttonText),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { MokText("تلاش مجدد") }
                        }
                        TextButton(onClick = { leaveManually() }, modifier = Modifier.heightIn(min = 48.dp)) {
                            MokText("بازگشت", color = liveTheme.secondaryAccent)
                        }
                    }
                }
            } else {
                CircularProgressIndicator(color = liveTheme.primaryAccent, modifier = Modifier.align(Alignment.Center))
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

            // Floating live hearts canvas (hidden in landscape fullscreen for unobstructed view)
            if (fullscreenMode != LiveFullscreenMode.LANDSCAPE_FULLSCREEN) {
                MokFloatingHeartsOverlay(
                    triggerCount = heartTrigger,
                    lastColorIndex = heartColorIndex,
                    modifier = Modifier.fillMaxSize()
                )
            }

            val liveColors = LiveHallsThemeHolder.current.colors
            val displayHallName = joinPayload?.hall?.name?.ifBlank { joinPayload?.live?.title.orEmpty() }
                ?: joinPayload?.live?.title.orEmpty().ifBlank { "تالار زنده موک" }

            // In LANDSCAPE_FULLSCREEN: hide all overlays and show ONLY one clear «خروج از لایو» button.
            if (fullscreenMode == LiveFullscreenMode.LANDSCAPE_FULLSCREEN) {
                Button(
                    onClick = { showLandscapeExitConfirm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Black.copy(alpha = 0.72f),
                        contentColor = WarmWhite
                    ),
                    border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(18.dp)
                        .heightIn(min = 48.dp)
                        .testTag("live_landscape_exit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "خروج از لایو",
                        tint = GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    MokText("خروج از لایو", color = WarmWhite, fontWeight = FontWeight.Bold)
                }
                return@Box
            }

            if (fullscreenMode == LiveFullscreenMode.PORTRAIT_FULLSCREEN) {
                // Compact floating controls in Portrait Fullscreen while keeping comments & composer accessible below.
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("live_portrait_fullscreen_controls"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { applyFullscreenMode(LiveFullscreenMode.NORMAL, forceOrientation = false) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .testTag("live_exit_fullscreen_btn")
                    ) {
                        Icon(Icons.Default.FullscreenExit, contentDescription = "خروج از تمام‌صفحه", tint = liveColors.primaryAccent)
                    }
                    IconButton(
                        onClick = { applyFullscreenMode(LiveFullscreenMode.LANDSCAPE_FULLSCREEN, forceOrientation = true) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .testTag("live_rotate_landscape_btn")
                    ) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = "نمای افقی تمام‌صفحه", tint = WarmWhite)
                    }
                    if (isHost) {
                        IconButton(
                            onClick = { engine?.switchCamera() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.58f))
                                .testTag("live_fullscreen_switch_camera_btn")
                        ) {
                            Icon(Icons.Default.Cameraswitch, contentDescription = "تعویض دوربین", tint = WarmWhite)
                        }
                    }
                    IconButton(
                        onClick = { leaveManually() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .testTag("live_fullscreen_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "خروج", tint = WarmWhite)
                    }
                }
            } else {
            // Top Floating Rounded Info Card matching Live Halls 2.0 design
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.56f),
                border = BorderStroke(0.8.dp, liveColors.primaryAccent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // Gold "موک" brand badge
                        Surface(
                            color = liveColors.surface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, liveColors.primaryAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MokText(
                                    text = "موک",
                                    color = liveColors.primaryAccent,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MokText(
                                    text = displayHallName,
                                    color = WarmWhite,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    color = if (connState == HallLiveConnState.LIVE) LiveBadgeDangerRed else liveColors.surface,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                        MokText(
                                            text = if (connState == HallLiveConnState.LIVE) "زنده" else connState.labelFa,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RemoveRedEye,
                                    contentDescription = "تعداد بینندگان",
                                    tint = WarmWhite.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                                MokText(
                                    text = "${formatPersianCount(viewerCount)} بیننده",
                                    color = WarmWhite.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isHost) {
                            IconButton(onClick = { engine?.switchCamera() }) {
                                Icon(Icons.Default.Cameraswitch, contentDescription = "تعویض دوربین", tint = WarmWhite)
                            }
                        }
                        IconButton(
                            onClick = {
                                val next = when (fullscreenMode) {
                                    LiveFullscreenMode.NORMAL -> LiveFullscreenMode.PORTRAIT_FULLSCREEN
                                    LiveFullscreenMode.PORTRAIT_FULLSCREEN -> LiveFullscreenMode.LANDSCAPE_FULLSCREEN
                                    LiveFullscreenMode.LANDSCAPE_FULLSCREEN -> LiveFullscreenMode.NORMAL
                                }
                                applyFullscreenMode(next, forceOrientation = true)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("live_fullscreen_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (fullscreenMode == LiveFullscreenMode.NORMAL) {
                                    Icons.Default.Fullscreen
                                } else {
                                    Icons.Default.FullscreenExit
                                },
                                contentDescription = if (fullscreenMode == LiveFullscreenMode.NORMAL) {
                                    "تمام‌صفحه"
                                } else {
                                    "خروج از تمام‌صفحه"
                                },
                                tint = liveColors.primaryAccent
                            )
                        }
                        IconButton(
                            onClick = { leaveManually() },
                            modifier = Modifier
                                .testTag("live_close_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "خروج", tint = WarmWhite, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            }

            // Camera fallback notice banner (e.g., rear camera unavailable)
            cameraNotice?.let { notice ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 84.dp, start = 16.dp, end = 16.dp)
                        .testTag("live_camera_notice_banner"),
                    color = liveTheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, liveTheme.primaryAccent.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(notice, color = liveTheme.textPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { engine?.dismissCameraNotice() }, modifier = Modifier.heightIn(min = 48.dp)) {
                            MokText("متوجه شدم", color = liveTheme.secondaryAccent)
                        }
                    }
                }
            }

            // Host-end feedback banner when ending fails
            endErrorMsg?.let { msg ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = if (cameraNotice != null) 142.dp else 84.dp, start = 16.dp, end = 16.dp),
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
                // Floating RTL live comment stream with circular avatars & gold author names
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(liveComments.takeLast(12), key = { it.commentId }) { c ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.50f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Circular user avatar
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(liveColors.primaryAccent.copy(alpha = 0.25f))
                                        .border(1.dp, liveColors.primaryAccent.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (c.authorAvatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = c.authorAvatarUrl,
                                            contentDescription = c.authorName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        MokText(
                                            text = c.authorName.trim().take(1).ifBlank { "ک" },
                                            color = liveColors.secondaryAccent,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                MokText(
                                    text = "${c.authorName}: ${c.body}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmWhite,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                if (isHost) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                MusicHallsApiClient.deleteComment(bearerToken, hallId, c.commentId)
                                                    .onSuccess { liveComments.removeAll { it.commentId == c.commentId } }
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "حذف دیدگاه",
                                            tint = Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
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

                // Bottom Composer: pill input with inline golden send icon + golden circular heart button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (commentsEnabled) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            placeholder = {
                                MokText(
                                    "نظر خود را بنویسید...",
                                    color = Color.White.copy(alpha = 0.62f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            trailingIcon = {
                                IconButton(
                                    onClick = { sendCommentNow() },
                                    modifier = Modifier.testTag("live_comment_send_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "ارسال دیدگاه",
                                        tint = liveColors.primaryAccent
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Black.copy(alpha = 0.55f),
                                unfocusedContainerColor = Color.Black.copy(alpha = 0.45f),
                                focusedBorderColor = liveColors.primaryAccent.copy(alpha = 0.8f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                focusedTextColor = WarmWhite,
                                unfocusedTextColor = WarmWhite,
                                cursorColor = liveColors.primaryAccent
                            ),
                            modifier = Modifier.weight(1f).testTag("live_comment_input")
                        )
                    } else {
                        Surface(
                            color = Color.Black.copy(alpha = 0.52f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MokText(
                                "دیدگاه‌ها توسط میزبان غیرفعال شده‌اند.",
                                color = CreamBg.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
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
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(liveColors.buttonBackground)
                            .testTag("live_heart_btn")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "ارسال قلب",
                            tint = liveColors.buttonText
                        )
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
            containerColor = liveTheme.surface,
            titleContentColor = liveTheme.secondaryAccent,
            textContentColor = liveTheme.textPrimary,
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
                TextButton(onClick = { showEndDialog = false }) { MokText("ادامه پخش", color = liveTheme.secondaryAccent) }
            }
        )
    }

    if (showLandscapeExitConfirm) {
        AlertDialog(
            onDismissRequest = { showLandscapeExitConfirm = false },
            containerColor = liveTheme.surface,
            titleContentColor = liveTheme.secondaryAccent,
            textContentColor = liveTheme.textPrimary,
            title = { MokText("خروج از پخش زنده") },
            text = { MokText("آیا مطمئن هستید که می‌خواهید از پخش زنده خارج شوید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showLandscapeExitConfirm = false
                        leaveManually()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    MokText("خروج از لایو")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            showLandscapeExitConfirm = false
                            applyFullscreenMode(LiveFullscreenMode.NORMAL, forceOrientation = false)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        MokText("بازگشت به عادی", color = liveTheme.secondaryAccent)
                    }
                    TextButton(
                        onClick = { showLandscapeExitConfirm = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        MokText("ادامه تماشا", color = CreamBg)
                    }
                }
            }
        )
    }
}
