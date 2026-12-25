package com.example.ui.halls

import com.example.ui.cms.MokText

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.SystemClock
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
import androidx.compose.runtime.key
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
import com.example.video.MokWebRtcDiagnostics
import kotlinx.coroutines.launch
import org.webrtc.SurfaceViewRenderer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import io.livekit.android.renderer.SurfaceViewRenderer as LkSurfaceViewRenderer
import java.util.concurrent.atomic.AtomicBoolean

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

    var hasCameraPermission by remember {
        mutableStateOf(
            !isHost || ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPermission by remember {
        mutableStateOf(
            !isHost || ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val hasMediaPermissions = hasCameraPermission && hasMicPermission
    var awaitingPermissionResult by remember(hallId, liveId, isHost) { mutableStateOf(false) }
    var activeEngineCallbackRef by remember { mutableStateOf<((Boolean, Boolean) -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        awaitingPermissionResult = false
        val camOk = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val micOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        hasCameraPermission = !isHost || camOk
        hasMicPermission = !isHost || micOk
        MokWebRtcDiagnostics.logPermission(
            "permission_result hallId=$hallId liveId=$liveId role=${if (isHost) "host" else "viewer"} " +
                "camGranted=$camOk micGranted=$micOk"
        )
        if (isHost) {
            activeEngineCallbackRef?.invoke(camOk, micOk)
        }
    }

    LaunchedEffect(isHost) {
        if (isHost && (!hasCameraPermission || !hasMicPermission)) {
            awaitingPermissionResult = true
            MokWebRtcDiagnostics.logPermission(
                "permission_request_initial hallId=$hallId liveId=$liveId cam=$hasCameraPermission mic=$hasMicPermission"
            )
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    var joinPayload by remember(hallId, liveId, isHost) { mutableStateOf<HallLiveJoinPayload?>(null) }
    var loadError by remember(hallId, liveId, isHost) { mutableStateOf<String?>(null) }
    var joinPhase by remember(hallId, liveId, isHost) { mutableStateOf(HallLiveJoinPhase.IDLE) }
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
    var joinAttempt by remember(hallId, liveId, isHost) { mutableIntStateOf(0) }
    var connectAttempt by remember(hallId, liveId, isHost) { mutableIntStateOf(0) }
    var lastStartedJoinKey by remember(hallId, liveId, isHost) { mutableStateOf<String?>(null) }
    var lastRetryElapsedMs by remember { mutableStateOf(0L) }
    val joinInFlight = remember(hallId, liveId, isHost) { AtomicBoolean(false) }
    var fullscreenMode by remember { mutableStateOf(LiveFullscreenMode.NORMAL) }
    var showLandscapeExitConfirm by remember { mutableStateOf(false) }
    var userForcedOrientation by remember { mutableStateOf(false) }
    val leaveClaimed = remember(hallId, liveId) { AtomicBoolean(false) }
    val backDispatched = remember(hallId, liveId) { AtomicBoolean(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun safeBack() {
        if (backDispatched.compareAndSet(false, true)) {
            onBack()
        }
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

    // Idempotent JOIN state machine: IDLE -> JOINING -> JOINED -> CONNECTING -> CONNECTED.
    // Never re-fires POST /join on recomposition or LiveKit failures; consumes one-shot handoff when available.
    LaunchedEffect(hallId, liveId, isHost, joinAttempt) {
        val joinKey = "$hallId|$liveId|$isHost|$joinAttempt"
        if (leaveClaimed.get() || lastStartedJoinKey == joinKey) return@LaunchedEffect

        fun applyJoinPayload(p: HallLiveJoinPayload, source: String) {
            if (leaveClaimed.get()) {
                MokWebRtcDiagnostics.logLiveKit(
                    "joinLive_ignored_after_leave hallId=$hallId liveId=$liveId attempt=$joinAttempt source=$source"
                )
                return
            }
            if (p.live.status.equals("ENDED", ignoreCase = true)) {
                joinPhase = HallLiveJoinPhase.ENDED
                loadError = "این پخش زنده به پایان رسیده است."
                entryTransitionActive = false
                MokWebRtcDiagnostics.logLiveKit(
                    "join_phase=ENDED hallId=$hallId liveId=$liveId role=${if (isHost) "host" else "viewer"} source=$source"
                )
                return
            }
            commentsEnabled = p.live.commentsEnabled
            isLiked = p.isLiked
            likesCount = p.likesCount
            liveComments.clear()
            liveComments.addAll(p.comments.takeLast(40))
            joinPayload = p
            val validation = p.sfu.validateForLiveKit()
            if (validation is HallSfuConfigValidation.Invalid) {
                joinPhase = HallLiveJoinPhase.CONFIG_ERROR
                loadError = validation.userMessageFa
                entryTransitionActive = false
                MokWebRtcDiagnostics.logLiveKitError(
                    "join_phase=CONFIG_ERROR hallId=$hallId liveId=$liveId " +
                        "role=${if (isHost) "host" else "viewer"} attempt=$joinAttempt source=$source " +
                        "code=${validation.code.name} reason=${validation.diagnosticReason}"
                )
            } else {
                loadError = null
                joinPhase = HallLiveJoinPhase.JOINED
                MokWebRtcDiagnostics.logLiveKit(
                    "join_phase=JOINED hallId=$hallId liveId=$liveId " +
                        "role=${if (isHost) "host" else "viewer"} attempt=$joinAttempt source=$source " +
                        "sfuMode=${p.sfu.sfuMode} canPublish=${p.sfu.canPublish}"
                )
            }
        }

        if (joinAttempt == 0) {
            val handedOff = HallLiveJoinHandoff.consume(hallId, liveId, isHost)
            if (handedOff != null) {
                lastStartedJoinKey = joinKey
                applyJoinPayload(handedOff, source = "handoff")
                return@LaunchedEffect
            }
        }

        if (!joinInFlight.compareAndSet(false, true)) {
            MokWebRtcDiagnostics.logLiveKitWarn(
                "joinLive_skipped_inflight hallId=$hallId liveId=$liveId attempt=$joinAttempt"
            )
            return@LaunchedEffect
        }
        lastStartedJoinKey = joinKey
        loadError = null
        joinPhase = HallLiveJoinPhase.JOINING
        MokWebRtcDiagnostics.logLiveKit(
            "join_phase=JOINING hallId=$hallId liveId=$liveId role=${if (isHost) "host" else "viewer"} attempt=$joinAttempt"
        )
        try {
            MusicHallsApiClient.joinLive(hallId, liveId, bearerToken, activeGuestToken)
                .onSuccess { p -> applyJoinPayload(p, source = "network") }
                .onFailure { err ->
                    if (leaveClaimed.get()) return@onFailure
                    joinPhase = HallLiveJoinPhase.JOIN_FAILED
                    loadError = err.message ?: "اتصال به پخش زنده ممکن نشد."
                    entryTransitionActive = false
                    MokWebRtcDiagnostics.logLiveKitError(
                        "join_phase=JOIN_FAILED hallId=$hallId liveId=$liveId attempt=$joinAttempt",
                        err
                    )
                }
        } finally {
            joinInFlight.set(false)
        }
    }

    val engineRef = remember(hallId, liveId, isHost, connectAttempt) {
        arrayOfNulls<HallLiveVideoEngine>(1)
    }
    var sessionEngine by remember(hallId, liveId, isHost, connectAttempt) {
        mutableStateOf<HallLiveVideoEngine?>(null)
    }
    val engine = sessionEngine

    // Create and start exactly ONE HallLiveVideoEngine per (hallId, liveId, isHost, connectAttempt) session.
    // Permission grants, recompositions, and failed joins MUST NOT recreate the engine or duplicate the WS.
    LaunchedEffect(joinPayload, hallId, liveId, isHost, connectAttempt) {
        val p = joinPayload ?: return@LaunchedEffect
        if (leaveClaimed.get()) return@LaunchedEffect
        if (joinPhase == HallLiveJoinPhase.CONFIG_ERROR || joinPhase == HallLiveJoinPhase.ENDED) return@LaunchedEffect
        if (engineRef[0] != null) return@LaunchedEffect
        val created = HallLiveVideoEngine(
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
        engineRef[0] = created
        sessionEngine = created
        activeEngineCallbackRef = { camOk, micOk -> created.onMediaPermissionsUpdated(camOk, micOk) }
        joinPhase = HallLiveJoinPhase.CONNECTING
        MokWebRtcDiagnostics.logLiveKit(
            "screen_engine_created engineId=${created.engineId} hallId=$hallId liveId=$liveId " +
                "role=${if (isHost) "host" else "viewer"} joinAttempt=$joinAttempt connectAttempt=$connectAttempt"
        )
        created.start()
    }

    // Dispose the engine ONLY when the connect attempt key changes (retry) or the screen leaves composition.
    DisposableEffect(hallId, liveId, isHost, connectAttempt) {
        onDispose {
            activeEngineCallbackRef = null
            val current = engineRef[0]
            engineRef[0] = null
            sessionEngine = null
            if (current != null) {
                MokWebRtcDiagnostics.logLiveKit(
                    "screen_session_dispose engineId=${current.engineId} hallId=$hallId liveId=$liveId " +
                        "role=${if (isHost) "host" else "viewer"} joinAttempt=$joinAttempt connectAttempt=$connectAttempt"
                )
                current.release("SESSION_DISPOSE")
            }
        }
    }

    fun restoreSystemChromeSafely() {
        runCatching {
            onFullscreenChanged(false)
            activity?.let { act ->
                val controller = WindowCompat.getInsetsController(act.window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = initialOrientation
            }
        }
    }

    /**
     * Central, idempotent exit path for Live Hall (Host & Viewer).
     * Wired to Leave, Close, Back, Hardware Back, Gesture Back, Transition Cancel, Server END,
     * ON_PAUSE/ON_STOP (when finishing), ON_DESTROY, and Compose disposal.
     */
    fun safeLeaveLiveHall(reason: String, navigateBack: Boolean = true) {
        val claimed = leaveClaimed.compareAndSet(false, true)
        val active = engineRef[0] ?: sessionEngine
        MokWebRtcDiagnostics.logLiveKit(
            "safeLeaveLiveHall reason=$reason navigateBack=$navigateBack atomic_claimed=$claimed " +
                "engineId=${active?.engineId ?: "none"}"
        )
        if (claimed) {
            // Step 1-4: Full engine teardown (cancels jobs/observers, detaches renderers,
            // disconnects & releases Room once each, cleans AudioManager focus/mode).
            active?.release(reason)
            restoreSystemChromeSafely()
        }
        if (navigateBack) {
            safeBack()
        }
    }

    // Lifecycle observer only forwards foreground/background transitions.
    // It MUST NOT call start() or release("COMPOSE_DISPOSE").
    DisposableEffect(lifecycleOwner, engine, activity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (activity?.isFinishing == true) {
                        safeLeaveLiveHall("ON_PAUSE_FINISHING", navigateBack = false)
                    } else if (awaitingPermissionResult) {
                        MokWebRtcDiagnostics.logPermission(
                            "on_pause_skipped_for_permission_dialog hallId=$hallId liveId=$liveId"
                        )
                    } else {
                        engine?.pauseForLifecycle("ON_PAUSE")
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (activity?.isFinishing == true || activity?.isDestroyed == true) {
                        safeLeaveLiveHall("ON_STOP_FINISHING", navigateBack = false)
                    } else if (!awaitingPermissionResult) {
                        engine?.pauseForLifecycle("ON_STOP")
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    awaitingPermissionResult = false
                    val camOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                    val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    MokWebRtcDiagnostics.logPermission(
                        "on_resume_check hallId=$hallId liveId=$liveId role=${if (isHost) "host" else "viewer"} " +
                            "camGranted=$camOk micGranted=$micOk"
                    )
                    if (isHost) {
                        hasCameraPermission = camOk
                        hasMicPermission = micOk
                        engine?.onMediaPermissionsUpdated(camOk, micOk)
                    }
                    engine?.resumeFromLifecycle(hasCamPerm = camOk, hasMicPerm = micOk)
                }
                Lifecycle.Event.ON_DESTROY -> {
                    safeLeaveLiveHall("ON_DESTROY", navigateBack = false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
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

    fun leaveManually(reason: String = "LEAVE_BUTTON") {
        safeLeaveLiveHall(reason = reason, navigateBack = true)
    }

    fun triggerServerEndExit() {
        if (exitTransitionTriggered) return
        exitTransitionTriggered = true
        entryTransitionActive = false
        showEndDialog = false
        showLandscapeExitConfirm = false
        restoreSystemChromeSafely()
        engine?.stopForEnd()
        leaveClaimed.set(true)
        exitTransitionActive = true
    }

    LaunchedEffect(connState, liveEndedByServer, engine) {
        if (engine != null && joinPhase != HallLiveJoinPhase.CONFIG_ERROR && joinPhase != HallLiveJoinPhase.JOIN_FAILED) {
            joinPhase = when (connState) {
                HallLiveConnState.IDLE -> HallLiveJoinPhase.JOINED
                HallLiveConnState.CONNECTING -> HallLiveJoinPhase.CONNECTING
                HallLiveConnState.LIVE, HallLiveConnState.PAUSED -> HallLiveJoinPhase.CONNECTED
                HallLiveConnState.RECONNECTING -> HallLiveJoinPhase.RECONNECTING
                HallLiveConnState.DISCONNECTED -> HallLiveJoinPhase.DISCONNECTED
                HallLiveConnState.ERROR, HallLiveConnState.TERMINAL_FAILURE -> HallLiveJoinPhase.CONNECT_ERROR
                HallLiveConnState.ENDED -> HallLiveJoinPhase.ENDED
            }
        }
        if (liveEndedByServer || connState == HallLiveConnState.ENDED) {
            joinPhase = HallLiveJoinPhase.ENDED
            triggerServerEndExit()
        }
    }

    // Intercepts both Android Hardware Back and Gesture Navigation Back cleanly.
    BackHandler(enabled = !entryTransitionActive && !exitTransitionActive) {
        if (fullscreenMode != LiveFullscreenMode.NORMAL) {
            applyFullscreenMode(LiveFullscreenMode.NORMAL, forceOrientation = false)
        } else {
            safeLeaveLiveHall(reason = "HARDWARE_OR_GESTURE_BACK", navigateBack = true)
        }
    }

    val isEntryReady = joinPayload != null && (
        joinPhase == HallLiveJoinPhase.CONNECTED ||
            connState == HallLiveConnState.LIVE ||
            connState == HallLiveConnState.PAUSED
        )
    val isTerminalState = connState == HallLiveConnState.ERROR ||
        connState == HallLiveConnState.TERMINAL_FAILURE
    val hasEntryError = loadError != null ||
        joinPhase == HallLiveJoinPhase.JOIN_FAILED ||
        joinPhase == HallLiveJoinPhase.CONFIG_ERROR ||
        joinPhase == HallLiveJoinPhase.CONNECT_ERROR ||
        joinPhase == HallLiveJoinPhase.DISCONNECTED ||
        isTerminalState ||
        connState == HallLiveConnState.DISCONNECTED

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

    val liveWhite = Color(0xFFFFFFFF)
    val liveSoftBg = Color(0xFFF7F8FA)
    val liveDeepNavy = Color(0xFF09182B)
    val liveNavy = Color(0xFF102542)
    val liveInk = Color(0xFF171717)
    val liveMuted = Color(0xFF454545)
    val liveGold = Color(0xFFD6A83D)
    val liveGoldText = Color(0xFF8C6209)
    val showVideoActive = engine != null &&
        !isTerminalState &&
        connState != HallLiveConnState.DISCONNECTED &&
        loadError == null &&
        (isHost || remoteVideoAvailable)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (showVideoActive) Color.Black else liveWhite)
                .testTag("music_hall_live_screen")
        ) {
            if (exitTransitionActive) {
                LiveRoomTransitionOverlay(
                    mode = LiveTransitionMode.EXIT,
                    onCompleted = { safeLeaveLiveHall(reason = "EXIT_TRANSITION", navigateBack = true) }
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
                    onCancelled = { safeLeaveLiveHall(reason = "ENTRY_CANCEL", navigateBack = true) },
                    onErrorExit = { entryTransitionActive = false }
                )
                return@Box
            }

            // Real One-Way LiveKit SFU Video Surface (stays mounted during CONNECTING and RECONNECTING)
            val showTerminalError = loadError != null ||
                isTerminalState ||
                connState == HallLiveConnState.DISCONNECTED
            if (engine != null && engine.usesLiveKitSfu && !showTerminalError) {
                key(engine) {
                    AndroidView(
                        factory = { ctx ->
                            LkSurfaceViewRenderer(ctx).also { renderer ->
                                if (isHost) engine.attachLiveKitLocalRenderer(renderer)
                                else engine.attachLiveKitRemoteRenderer(renderer)
                            }
                        },
                        update = { renderer ->
                            if (isHost) engine.ensureLiveKitLocalRendererBound(renderer)
                            else engine.ensureLiveKitRemoteRendererBound(renderer)
                        },
                        onRelease = { renderer ->
                            if (isHost) engine.detachLiveKitLocalRenderer(renderer)
                            else engine.detachLiveKitRemoteRenderer(renderer)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (isHost && (connState == HallLiveConnState.CONNECTING || connState == HallLiveConnState.RECONNECTING)) {
                    Surface(
                        color = liveWhite.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, liveGold.copy(alpha = 0.65f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("live_connecting_indicator")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = liveNavy,
                                trackColor = liveSoftBg,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            MokText(
                                text = if (connState == HallLiveConnState.RECONNECTING) {
                                    "در حال بازیابی اتصال..."
                                } else {
                                    "در حال اتصال به اتاق پخش زنده..."
                                },
                                color = liveDeepNavy,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else if (!isHost && !remoteVideoAvailable) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(liveWhite),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = liveWhite,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, liveGold.copy(alpha = 0.55f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .padding(28.dp)
                                .testTag("live_connecting_indicator")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (connState == HallLiveConnState.CONNECTING || connState == HallLiveConnState.RECONNECTING) {
                                    CircularProgressIndicator(
                                        color = liveNavy,
                                        trackColor = liveSoftBg,
                                        strokeWidth = 3.dp
                                    )
                                }
                                val statusMsg = when {
                                    connState == HallLiveConnState.RECONNECTING -> "در حال بازیابی اتصال تصویر..."
                                    connState == HallLiveConnState.CONNECTING -> "در حال اتصال به پخش زنده..."
                                    hasRemoteAudioTrack -> "پخش صوتی فعال است؛ تصویر میزبان در حال حاضر خاموش است."
                                    else -> "در انتظار دریافت تصویر از میزبان..."
                                }
                                MokText(
                                    text = statusMsg,
                                    color = liveDeepNavy,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            } else if (showTerminalError) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val fallbackMsg = if (connState == HallLiveConnState.DISCONNECTED) {
                        "اتصال به سرور پخش زنده قطع شد."
                    } else {
                        "اتصال به سرور پخش زنده برقرار نشد."
                    }
                    MokText(
                        text = loadError ?: engineError ?: fallbackMsg,
                        color = liveDeepNavy,
                        modifier = Modifier.testTag("live_error_message")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (loadError == null || !loadError.orEmpty().contains("پایان")) {
                            Button(
                                onClick = {
                                    val nowElapsed = SystemClock.elapsedRealtime()
                                    if (nowElapsed - lastRetryElapsedMs < 500L) return@Button
                                    lastRetryElapsedMs = nowElapsed
                                    entryTransitionActive = false
                                    val existing = joinPayload
                                    val canReuseJoin = existing != null &&
                                        existing.sfu.validateForLiveKit() is HallSfuConfigValidation.Valid &&
                                        joinPhase != HallLiveJoinPhase.CONFIG_ERROR &&
                                        joinPhase != HallLiveJoinPhase.JOIN_FAILED
                                    if (canReuseJoin) {
                                        MokWebRtcDiagnostics.logLiveKit(
                                            "retry_reconnect_livekit_only hallId=$hallId liveId=$liveId connectAttempt=${connectAttempt + 1}"
                                        )
                                        loadError = null
                                        joinPhase = HallLiveJoinPhase.JOINED
                                        connectAttempt += 1
                                    } else {
                                        MokWebRtcDiagnostics.logLiveKit(
                                            "retry_fresh_join hallId=$hallId liveId=$liveId joinAttempt=${joinAttempt + 1}"
                                        )
                                        loadError = null
                                        joinPayload = null
                                        joinPhase = HallLiveJoinPhase.IDLE
                                        joinAttempt += 1
                                        connectAttempt += 1
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = liveNavy, contentColor = Color.White),
                                border = BorderStroke(1.dp, liveGold),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("live_retry_btn")
                            ) { MokText("تلاش مجدد") }
                        }
                        TextButton(onClick = { leaveManually() }, modifier = Modifier.heightIn(min = 48.dp)) {
                            MokText("بازگشت", color = liveNavy)
                        }
                    }
                }
            } else {
                CircularProgressIndicator(color = liveNavy, modifier = Modifier.align(Alignment.Center))
            }

            // Atmospheric top/bottom scrims only when live video is active so connecting state stays crisp white
            if (showVideoActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                )
            }

            // Floating live hearts canvas (hidden in landscape fullscreen for unobstructed view)
            if (fullscreenMode != LiveFullscreenMode.LANDSCAPE_FULLSCREEN) {
                MokFloatingHeartsOverlay(
                    triggerCount = heartTrigger,
                    lastColorIndex = heartColorIndex,
                    modifier = Modifier.fillMaxSize()
                )
            }

            val displayHallName = joinPayload?.hall?.name?.ifBlank { joinPayload?.live?.title.orEmpty() }
                ?: joinPayload?.live?.title.orEmpty().ifBlank { "تالار زنده موک" }

            // In LANDSCAPE_FULLSCREEN: hide all overlays and show ONLY one clear «خروج از لایو» button.
            if (fullscreenMode == LiveFullscreenMode.LANDSCAPE_FULLSCREEN) {
                Button(
                    onClick = { showLandscapeExitConfirm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = liveNavy.copy(alpha = 0.92f),
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, liveGold),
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
                        tint = liveGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    MokText("خروج از لایو", color = Color.White, fontWeight = FontWeight.Bold)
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
                            .background(liveWhite.copy(alpha = 0.92f))
                            .border(1.dp, liveGold.copy(alpha = 0.65f), CircleShape)
                            .testTag("live_exit_fullscreen_btn")
                    ) {
                        Icon(Icons.Default.FullscreenExit, contentDescription = "خروج از تمام‌صفحه", tint = liveNavy)
                    }
                    IconButton(
                        onClick = { applyFullscreenMode(LiveFullscreenMode.LANDSCAPE_FULLSCREEN, forceOrientation = true) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(liveWhite.copy(alpha = 0.92f))
                            .border(1.dp, liveGold.copy(alpha = 0.65f), CircleShape)
                            .testTag("live_rotate_landscape_btn")
                    ) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = "نمای افقی تمام‌صفحه", tint = liveNavy)
                    }
                    if (isHost) {
                        IconButton(
                            onClick = { engine?.switchCamera() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(liveWhite.copy(alpha = 0.92f))
                                .border(1.dp, liveGold.copy(alpha = 0.65f), CircleShape)
                                .testTag("live_fullscreen_switch_camera_btn")
                        ) {
                            Icon(Icons.Default.Cameraswitch, contentDescription = "تعویض دوربین", tint = liveNavy)
                        }
                    }
                    IconButton(
                        onClick = { leaveManually() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(liveWhite.copy(alpha = 0.92f))
                            .border(1.dp, liveGold.copy(alpha = 0.65f), CircleShape)
                            .testTag("live_fullscreen_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "خروج", tint = liveNavy)
                    }
                }
            } else {
            // Top Floating Rounded Info Card — crisp white, deep navy, subtle gold border
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                shape = RoundedCornerShape(18.dp),
                color = liveWhite.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, liveGold.copy(alpha = 0.65f)),
                shadowElevation = 4.dp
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
                        // Brand badge
                        Surface(
                            color = liveSoftBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, liveGold),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MokText(
                                    text = "موک",
                                    color = liveGoldText,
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
                                    color = liveDeepNavy,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val effectiveBadgeState = when (joinPhase) {
                                    HallLiveJoinPhase.JOIN_FAILED,
                                    HallLiveJoinPhase.CONFIG_ERROR,
                                    HallLiveJoinPhase.CONNECT_ERROR -> HallLiveConnState.ERROR
                                    HallLiveJoinPhase.DISCONNECTED -> HallLiveConnState.DISCONNECTED
                                    HallLiveJoinPhase.ENDED -> HallLiveConnState.ENDED
                                    HallLiveJoinPhase.RECONNECTING -> HallLiveConnState.RECONNECTING
                                    HallLiveJoinPhase.CONNECTED -> if (connState == HallLiveConnState.PAUSED) HallLiveConnState.PAUSED else HallLiveConnState.LIVE
                                    else -> connState
                                }
                                val badgeBg = when (effectiveBadgeState) {
                                    HallLiveConnState.LIVE -> LiveBadgeDangerRed
                                    HallLiveConnState.ERROR, HallLiveConnState.TERMINAL_FAILURE, HallLiveConnState.DISCONNECTED -> ErrorRed.copy(alpha = 0.14f)
                                    else -> liveSoftBg
                                }
                                val badgeDot = when (effectiveBadgeState) {
                                    HallLiveConnState.LIVE -> Color.White
                                    HallLiveConnState.ERROR, HallLiveConnState.TERMINAL_FAILURE, HallLiveConnState.DISCONNECTED -> ErrorRed
                                    else -> liveGold
                                }
                                val badgeTextColor = when (effectiveBadgeState) {
                                    HallLiveConnState.LIVE -> Color.White
                                    HallLiveConnState.ERROR, HallLiveConnState.TERMINAL_FAILURE, HallLiveConnState.DISCONNECTED -> ErrorRed
                                    else -> liveNavy
                                }
                                Surface(
                                    color = badgeBg,
                                    border = if (effectiveBadgeState == HallLiveConnState.LIVE) null else BorderStroke(0.8.dp, badgeDot.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.testTag("live_connection_badge")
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
                                                .background(badgeDot)
                                        )
                                        MokText(
                                            text = if (effectiveBadgeState == HallLiveConnState.LIVE) "زنده" else effectiveBadgeState.labelFa,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = badgeTextColor,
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
                                    tint = liveNavy,
                                    modifier = Modifier.size(14.dp)
                                )
                                MokText(
                                    text = "${formatPersianCount(viewerCount)} بیننده",
                                    color = liveMuted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isHost) {
                            IconButton(onClick = { engine?.switchCamera() }) {
                                Icon(Icons.Default.Cameraswitch, contentDescription = "تعویض دوربین", tint = liveNavy)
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
                                tint = liveNavy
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
                                    .background(liveSoftBg)
                                    .border(0.8.dp, liveGold.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "خروج", tint = liveNavy, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            }

            // Non-blocking Host permission banner so SFU errors and connections are never stalled
            if (isHost && !hasMediaPermissions && !isTerminalState && loadError == null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 84.dp, start = 16.dp, end = 16.dp)
                        .testTag("live_permission_banner"),
                    color = liveWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, liveGold.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val missingLabel = when {
                            !hasCameraPermission && !hasMicPermission -> "برای ارسال تصویر و صدا، دسترسی دوربین و میکروفون لازم است."
                            !hasCameraPermission -> "برای ارسال تصویر، دسترسی دوربین لازم است."
                            else -> "برای ارسال صدا، دسترسی میکروفون لازم است."
                        }
                        MokText(
                            text = missingLabel,
                            color = liveDeepNavy,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                awaitingPermissionResult = true
                                MokWebRtcDiagnostics.logPermission(
                                    "permission_request_banner hallId=$hallId liveId=$liveId cam=$hasCameraPermission mic=$hasMicPermission"
                                )
                                permissionLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = liveNavy, contentColor = Color.White),
                            border = BorderStroke(1.dp, liveGold),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("live_grant_permissions_btn")
                        ) {
                            MokText("اعطای دسترسی", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            val topBannerOffset = when {
                isHost && !hasMediaPermissions && !isTerminalState && loadError == null -> 150.dp
                else -> 84.dp
            }

            // Camera fallback notice banner (e.g., rear camera unavailable)
            cameraNotice?.let { notice ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = topBannerOffset, start = 16.dp, end = 16.dp)
                        .testTag("live_camera_notice_banner"),
                    color = liveWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, liveGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(notice, color = liveDeepNavy, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { engine?.dismissCameraNotice() }, modifier = Modifier.heightIn(min = 48.dp)) {
                            MokText("متوجه شدم", color = liveNavy)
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
                        .padding(top = if (cameraNotice != null) topBannerOffset + 58.dp else topBannerOffset, start = 16.dp, end = 16.dp),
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
                            color = liveWhite.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.8.dp, liveGold.copy(alpha = 0.5f)),
                            shadowElevation = 2.dp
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
                                        .background(liveSoftBg)
                                        .border(1.dp, liveGold, CircleShape),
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
                                            color = liveDeepNavy,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                MokText(
                                    text = "${c.authorName}: ${c.body}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = liveInk,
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
                                            tint = liveMuted,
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
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(liveWhite.copy(alpha = 0.94f))
                                .border(1.dp, liveGold, CircleShape)
                        ) {
                            Icon(if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = "توقف/ادامه", tint = liveNavy)
                        }
                        IconButton(
                            onClick = {
                                val next = !commentsEnabled
                                commentsEnabled = next
                                scope.launch { MusicHallsApiClient.controlLive(bearerToken, hallId, liveId, "TOGGLE_COMMENTS", commentsEnabled = next) }
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(liveWhite.copy(alpha = 0.94f))
                                .border(1.dp, liveGold, CircleShape)
                        ) {
                            Icon(if (commentsEnabled) Icons.Default.ChatBubble else Icons.Default.CommentsDisabled, contentDescription = "دیدگاه‌ها", tint = liveNavy)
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

                // Bottom Composer: crisp white pill input with navy send icon + navy/gold circular heart button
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
                                    color = liveMuted,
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
                                        tint = liveNavy
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = liveWhite,
                                unfocusedContainerColor = liveSoftBg,
                                focusedBorderColor = liveNavy,
                                unfocusedBorderColor = liveGold.copy(alpha = 0.7f),
                                focusedTextColor = liveInk,
                                unfocusedTextColor = liveInk,
                                cursorColor = liveNavy
                            ),
                            modifier = Modifier.weight(1f).testTag("live_comment_input")
                        )
                    } else {
                        Surface(
                            color = liveSoftBg,
                            border = BorderStroke(1.dp, liveGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MokText(
                                "دیدگاه‌ها توسط میزبان غیرفعال شده‌اند.",
                                color = liveMuted,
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
                            .background(liveNavy)
                            .border(1.2.dp, liveGold, CircleShape)
                            .testTag("live_heart_btn")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "ارسال قلب",
                            tint = if (isLiked) Color(0xFFEF4444) else liveGold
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
            containerColor = Color.White,
            titleContentColor = Color(0xFF09182B),
            textContentColor = Color(0xFF171717),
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
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color(0xFFF7F8FA),
                            focusedBorderColor = Color(0xFF102542),
                            unfocusedBorderColor = Color(0xFFD6A83D).copy(alpha = 0.65f),
                            focusedTextColor = Color(0xFF171717),
                            unfocusedTextColor = Color(0xFF171717),
                            focusedLabelColor = Color(0xFF102542),
                            unfocusedLabelColor = Color(0xFF454545),
                            cursorColor = Color(0xFF102542)
                        ),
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
                TextButton(onClick = { showEndDialog = false }) { MokText("ادامه پخش", color = Color(0xFF102542)) }
            }
        )
    }

    if (showLandscapeExitConfirm) {
        AlertDialog(
            onDismissRequest = { showLandscapeExitConfirm = false },
            containerColor = Color.White,
            titleContentColor = Color(0xFF09182B),
            textContentColor = Color(0xFF171717),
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
                        MokText("بازگشت به عادی", color = Color(0xFF102542))
                    }
                    TextButton(
                        onClick = { showLandscapeExitConfirm = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        MokText("ادامه تماشا", color = Color(0xFF454545))
                    }
                }
            }
        )
    }
}
