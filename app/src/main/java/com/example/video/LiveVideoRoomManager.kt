package com.example.video

import android.content.Context
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.auth.LiveVideoApiClient
import com.example.data.model.LiveConnectionState
import com.example.data.model.LiveNetworkQuality
import com.example.data.model.LiveRoomItem
import com.example.data.model.LiveRoomParticipant
import com.example.data.model.LiveRoomSfuCredentials
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveVideoApiException
import com.example.data.model.LiveVideoQualityPreset
import io.livekit.android.LiveKit
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.renderer.SurfaceViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.participant.ConnectionQuality
import io.livekit.android.room.participant.RemoteParticipant
import io.livekit.android.room.participant.VideoTrackPublishOptions
import io.livekit.android.room.track.CameraPosition
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoCaptureParameter
import io.livekit.android.room.track.VideoEncoding
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import livekit.org.webrtc.RendererCommon
import livekit.org.webrtc.VideoFrame
import livekit.org.webrtc.VideoSink
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Dual-channel live audio/video room controller:
 *
 * - **Channel 1 (Media / SFU):** Official LiveKit Android SDK (`io.livekit:livekit-android`)
 *   connecting with backend-minted `sfuUrl` and JWT `sfuToken`. Handles real camera/mic capture,
 *   quality capture & encoding presets (`720p30`, `480p30`, `360p15`), remote video/audio tracks,
 *   front/back camera flip, active speakers, and connection quality.
 *
 * - **Channel 2 (MOK Control Plane):** REST `/api/live-rooms` + WebSocket `/ws/live-rooms`
 *   for room listing/join/leave, media state sync, speak queue, RBAC moderation, capacity,
 *   kicks, room end, and refreshed SFU JWT tokens.
 *
 * Security notes:
 * - JWT tokens are NEVER logged.
 * - Publishing is gated by both backend `canPublish` grants and OS camera/mic permissions.
 * - No automatic reconnect after `ENDED`, kick, or explicit `disconnect()`.
 */
class LiveVideoRoomManager(
    private val appContext: Context,
    private val roomId: String,
    private val bearerToken: String,
    initialRoom: LiveRoomItem,
    initialMe: LiveRoomParticipant,
    initialSfu: LiveRoomSfuCredentials,
    private val onServerError: (String) -> Unit = {}
) {
    private val tag = "LiveVideoRoomMgr"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val disposed = AtomicBoolean(false)
    private val roomDisconnected = AtomicBoolean(false)
    private val roomReleased = AtomicBoolean(false)
    private val audioFocusCleaned = AtomicBoolean(false)
    private val roomEnded = AtomicBoolean(false)
    private val liveKitConnecting = AtomicBoolean(false)
    private val firstFrameLogged = AtomicBoolean(false)
    private val mediaMutex = Mutex()
    private val rendererLock = Any()
    private val releasedRenderers = java.util.Collections.newSetFromMap(java.util.WeakHashMap<Any, Boolean>())
    private val maxReconnectAttempts = 5
    private var statsJob: Job? = null

    private fun claimRendererRelease(renderer: Any?): Boolean {
        if (renderer == null) return false
        return synchronized(rendererLock) { releasedRenderers.add(renderer) }
    }

    private val okHttp = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val _room = MutableStateFlow(initialRoom)
    val room: StateFlow<LiveRoomItem> = _room.asStateFlow()

    private val _me = MutableStateFlow(initialMe)
    val me: StateFlow<LiveRoomParticipant> = _me.asStateFlow()

    private val _sfu = MutableStateFlow(initialSfu)
    val sfu: StateFlow<LiveRoomSfuCredentials> = _sfu.asStateFlow()

    private val _connectionState = MutableStateFlow(LiveConnectionState.IDLE)
    val connectionState: StateFlow<LiveConnectionState> = _connectionState.asStateFlow()

    private val _wsConnected = MutableStateFlow(false)
    val wsConnected: StateFlow<Boolean> = _wsConnected.asStateFlow()

    private val _networkQuality = MutableStateFlow(LiveNetworkQuality.GOOD)
    val networkQuality: StateFlow<LiveNetworkQuality> = _networkQuality.asStateFlow()

    private val _usingFrontCamera = MutableStateFlow(true)
    val usingFrontCamera: StateFlow<Boolean> = _usingFrontCamera.asStateFlow()

    private val _qualityPreset = MutableStateFlow(initialRoom.videoQualityPreset)
    val qualityPreset: StateFlow<LiveVideoQualityPreset> = _qualityPreset.asStateFlow()

    private val _remoteVideoAvailable = MutableStateFlow(false)
    val remoteVideoAvailable: StateFlow<Boolean> = _remoteVideoAvailable.asStateFlow()

    private val _remoteVideoParticipantName = MutableStateFlow("")
    val remoteVideoParticipantName: StateFlow<String> = _remoteVideoParticipantName.asStateFlow()

    private val _activeSpeakerIds = MutableStateFlow<Set<String>>(emptySet())
    val activeSpeakerIds: StateFlow<Set<String>> = _activeSpeakerIds.asStateFlow()

    private var liveKitRoom: Room? = null
    private var liveKitEventsJob: Job? = null
    private var liveKitReconnectJob: Job? = null
    private var liveKitReconnectAttempts = 0
    private var currentLocalVideoTrack: LocalVideoTrack? = null
    private var currentRemoteVideoTrack: VideoTrack? = null
    private var lastCameraPermission = false
    private var lastAudioPermission = false
    private var hostPaused = false
    private var cameraWantedBeforePause = false

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null
    private var localRendererInitialized = false
    private var remoteRendererInitialized = false

    private var webSocket: WebSocket? = null
    private var wsReconnectJob: Job? = null
    private var wsReconnectAttempts = 0
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null
    private val firstFrameSink = VideoSink { frame: VideoFrame ->
        if (!disposed.get() && firstFrameLogged.compareAndSet(false, true)) {
            MokWebRtcDiagnostics.logState(
                tag,
                "firstFrameRendered",
                "OK",
                "w=${frame.rotatedWidth} h=${frame.rotatedHeight}"
            )
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private suspend fun ensureLiveKitRoom(): Room? {
        liveKitRoom?.let { return it }
        val created = withContext(Dispatchers.Main) {
            if (disposed.get() || roomEnded.get()) return@withContext null
            liveKitRoom?.let { return@withContext it }
            val r = LiveKit.create(
                appContext = appContext,
                options = RoomOptions(
                    adaptiveStream = true,
                    dynacast = true,
                    videoTrackCaptureDefaults = LocalVideoTrackOptions(
                        position = if (_usingFrontCamera.value) CameraPosition.FRONT else CameraPosition.BACK,
                        captureParams = _qualityPreset.value.toCaptureParams()
                    )
                )
            )
            liveKitRoom = r
            r
        } ?: return null
        initPendingRenderers(created)
        startCollectingRoomEvents(created)
        return created
    }

    private fun initPendingRenderers(lkRoom: Room) {
        if (disposed.get()) return
        runOnMain {
            if (disposed.get()) return@runOnMain
            localRenderer?.let { r ->
                val stillLocal = synchronized(rendererLock) { localRenderer === r && !releasedRenderers.contains(r) && !localRendererInitialized }
                if (stillLocal) {
                    runCatching {
                        lkRoom.initVideoRenderer(r)
                        r.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                        r.setMirror(_usingFrontCamera.value)
                        r.setEnableHardwareScaler(true)
                        synchronized(rendererLock) { if (localRenderer === r) localRendererInitialized = true }
                    }.onFailure { Log.w(tag, "initLocalRenderer: ${it.message}") }
                }
                if (synchronized(rendererLock) { localRenderer === r && !disposed.get() }) {
                    currentLocalVideoTrack?.let { tr ->
                        runCatching {
                            tr.removeRenderer(r)
                            tr.addRenderer(r)
                        }
                    }
                }
            }
            remoteRenderer?.let { r ->
                val stillRemote = synchronized(rendererLock) { remoteRenderer === r && !releasedRenderers.contains(r) && !remoteRendererInitialized }
                if (stillRemote) {
                    runCatching {
                        lkRoom.initVideoRenderer(r)
                        r.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)
                        r.setEnableHardwareScaler(true)
                        synchronized(rendererLock) { if (remoteRenderer === r) remoteRendererInitialized = true }
                    }.onFailure { Log.w(tag, "initRemoteRenderer: ${it.message}") }
                }
                if (synchronized(rendererLock) { remoteRenderer === r && !disposed.get() }) {
                    currentRemoteVideoTrack?.let { tr ->
                        runCatching {
                            tr.removeRenderer(r)
                            tr.addRenderer(r)
                        }
                    }
                }
            }
        }
    }

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        if (disposed.get()) return
        val oldToRelease: SurfaceViewRenderer?
        synchronized(rendererLock) {
            if (localRenderer !== renderer) {
                val prev = localRenderer
                val prevInit = localRendererInitialized
                localRenderer = renderer
                localRendererInitialized = false
                oldToRelease = if (prev != null && prevInit) prev else null
            } else {
                oldToRelease = null
            }
        }
        oldToRelease?.let { old ->
            runCatching { currentLocalVideoTrack?.removeRenderer(old) }
            if (claimRendererRelease(old)) runCatching { old.release() }
        }
        val lkRoom = liveKitRoom ?: return
        runOnMain {
            if (disposed.get()) return@runOnMain
            val shouldInit = synchronized(rendererLock) {
                if (localRenderer !== renderer || releasedRenderers.contains(renderer)) return@runOnMain
                !localRendererInitialized
            }
            runCatching {
                if (shouldInit) {
                    lkRoom.initVideoRenderer(renderer)
                    renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    renderer.setMirror(_usingFrontCamera.value)
                    renderer.setEnableHardwareScaler(true)
                    synchronized(rendererLock) { if (localRenderer === renderer) localRendererInitialized = true }
                }
                if (synchronized(rendererLock) { localRenderer === renderer && !disposed.get() }) {
                    currentLocalVideoTrack?.let { tr ->
                        tr.removeRenderer(renderer)
                        tr.addRenderer(renderer)
                    }
                }
            }.onFailure { Log.w(tag, "attachLocalRenderer: ${it.message}") }
        }
    }

    fun detachLocalRenderer(renderer: SurfaceViewRenderer) {
        runCatching { currentLocalVideoTrack?.removeRenderer(renderer) }
        val shouldRelease = synchronized(rendererLock) {
            val init = localRenderer === renderer && localRendererInitialized
            if (localRenderer === renderer) {
                localRenderer = null
                localRendererInitialized = false
            }
            init
        }
        if (shouldRelease && claimRendererRelease(renderer)) {
            runCatching { renderer.release() }
        }
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer) {
        if (disposed.get()) return
        val oldToRelease: SurfaceViewRenderer?
        synchronized(rendererLock) {
            if (remoteRenderer !== renderer) {
                val prev = remoteRenderer
                val prevInit = remoteRendererInitialized
                remoteRenderer = renderer
                remoteRendererInitialized = false
                oldToRelease = if (prev != null && prevInit) prev else null
            } else {
                oldToRelease = null
            }
        }
        oldToRelease?.let { old ->
            runCatching { currentRemoteVideoTrack?.removeRenderer(old) }
            if (claimRendererRelease(old)) runCatching { old.release() }
        }
        val lkRoom = liveKitRoom ?: return
        runOnMain {
            if (disposed.get()) return@runOnMain
            val shouldInit = synchronized(rendererLock) {
                if (remoteRenderer !== renderer || releasedRenderers.contains(renderer)) return@runOnMain
                !remoteRendererInitialized
            }
            runCatching {
                if (shouldInit) {
                    lkRoom.initVideoRenderer(renderer)
                    renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)
                    renderer.setEnableHardwareScaler(true)
                    synchronized(rendererLock) { if (remoteRenderer === renderer) remoteRendererInitialized = true }
                }
                if (synchronized(rendererLock) { remoteRenderer === renderer && !disposed.get() }) {
                    currentRemoteVideoTrack?.let { tr ->
                        tr.removeRenderer(renderer)
                        tr.addRenderer(renderer)
                    }
                }
            }.onFailure { Log.w(tag, "attachRemoteRenderer: ${it.message}") }
        }
    }

    fun detachRemoteRenderer(renderer: SurfaceViewRenderer) {
        runCatching { currentRemoteVideoTrack?.removeRenderer(renderer) }
        val shouldRelease = synchronized(rendererLock) {
            val init = remoteRenderer === renderer && remoteRendererInitialized
            if (remoteRenderer === renderer) {
                remoteRenderer = null
                remoteRendererInitialized = false
            }
            init
        }
        if (shouldRelease && claimRendererRelease(renderer)) {
            runCatching { renderer.release() }
        }
    }

    fun connect(hasCameraPermission: Boolean, hasAudioPermission: Boolean) {
        if (disposed.get() || roomEnded.get()) return
        lastCameraPermission = hasCameraPermission
        lastAudioPermission = hasAudioPermission
        registerNetworkMonitor()
        openControlWebSocket()
        connectLiveKitSfu()
    }

    fun retryConnection(hasCameraPermission: Boolean, hasAudioPermission: Boolean) {
        if (disposed.get() || roomEnded.get()) return
        lastCameraPermission = hasCameraPermission
        lastAudioPermission = hasAudioPermission
        liveKitReconnectAttempts = 0
        wsReconnectAttempts = 0
        if (!_wsConnected.value) openControlWebSocket()
        connectLiveKitSfu(force = true)
    }

    private fun connectLiveKitSfu(force: Boolean = false) {
        if (disposed.get() || roomEnded.get()) return
        val initialCreds = _sfu.value
        val initialUrl = initialCreds.sfuUrl.trim()
        val initialToken = initialCreds.sfuToken.trim()

        if (initialUrl.isBlank() || initialToken.isBlank()) {
            _connectionState.value = LiveConnectionState.ERROR
            MokWebRtcDiagnostics.logFailure(tag, "precheck", null, "missing_sfu_url_or_token")
            onServerError("سرور رسانه زنده (LiveKit SFU) هنوز پیکربندی نشده است؛ نشانی یا توکن اتصال دریافت نشد.")
            return
        }
        val validScheme = initialUrl.startsWith("wss://", ignoreCase = true) ||
            initialUrl.startsWith("ws://", ignoreCase = true)
        if (!validScheme) {
            _connectionState.value = LiveConnectionState.ERROR
            MokWebRtcDiagnostics.logFailure(tag, "precheck", null, "invalid_sfu_scheme")
            onServerError("نشانی سرور رسانه زنده نامعتبر است (باید با wss:// یا ws:// آغاز شود).")
            return
        }
        if (!force && !liveKitConnecting.compareAndSet(false, true)) {
            return
        }
        if (force) {
            liveKitConnecting.set(true)
        }

        val isRetry = liveKitReconnectAttempts > 0
        _connectionState.value = if (isRetry) LiveConnectionState.RECONNECTING else LiveConnectionState.CONNECTING

        scope.launch {
            try {
                var creds = _sfu.value
                if (isRetry && MokLiveKitConfigHelper.isTurnCredentialExpired(creds.turnExpiresAt)) {
                    MokWebRtcDiagnostics.logState(tag, "turnCredential", "expired_refreshing")
                    LiveVideoApiClient.joinRoom(bearerToken, roomId).onSuccess { refreshed ->
                        _room.value = refreshed.room
                        _me.value = refreshed.participant
                        _sfu.value = refreshed.sfu
                        creds = refreshed.sfu
                    }.onFailure { refreshErr ->
                        MokWebRtcDiagnostics.logFailure(tag, "turnRefresh", refreshErr)
                    }
                }

                val sfuUrl = creds.sfuUrl.trim()
                val sfuToken = creds.sfuToken.trim()
                val lkRoom = ensureLiveKitRoom() ?: return@launch
                if (disposed.get() || roomEnded.get()) return@launch

                MokWebRtcDiagnostics.logConnectStart(
                    component = tag,
                    mode = "LIVEKIT_SFU",
                    sfuUrl = sfuUrl,
                    iceConfigSource = creds.iceConfigSource,
                    iceTransportPolicy = creds.iceTransportPolicy,
                    turnConfigured = creds.turnConfigured,
                    turnExpiresAtSec = creds.turnExpiresAt,
                    iceServers = creds.iceServers
                )

                val connectOptions = MokLiveKitConfigHelper.buildLiveKitConnectOptions(
                    autoSubscribe = creds.canSubscribe,
                    iceServers = creds.iceServers,
                    iceConfigSource = creds.iceConfigSource,
                    iceTransportPolicy = creds.iceTransportPolicy
                )

                MokWebRtcDiagnostics.logLiveKit("connecting")
                withTimeout(MokLiveKitConfigHelper.DEFAULT_CONNECT_TIMEOUT_MS) {
                    withContext(Dispatchers.Main) {
                        if (disposed.get() || roomEnded.get()) return@withContext
                        lkRoom.connect(
                            url = sfuUrl,
                            token = sfuToken,
                            options = connectOptions
                        )
                    }
                }

                if (disposed.get() || roomEnded.get()) {
                    runOnMain {
                        if (roomDisconnected.compareAndSet(false, true)) runCatching { lkRoom.disconnect() }
                        if (roomReleased.compareAndSet(false, true)) runCatching { lkRoom.release() }
                    }
                    return@launch
                }

                liveKitReconnectAttempts = 0
                _connectionState.value = LiveConnectionState.CONNECTED
                _networkQuality.value = LiveNetworkQuality.GOOD
                MokWebRtcDiagnostics.logState(tag, "livekit", "connected", "attempt=$liveKitReconnectAttempts")
                MokWebRtcDiagnostics.logLiveKit("connected roomState=${lkRoom.state.name}")
                syncInitialPublishedTracks(lkRoom)
                rebindBestRemoteVideoTrack(lkRoom)
                scheduleLiveKitIceStatsLog(lkRoom)
            } catch (ce: CancellationException) {
                MokWebRtcDiagnostics.logLiveKit("connect_cancelled disposed=${disposed.get()}")
                throw ce
            } catch (err: Exception) {
                if (disposed.get() || roomEnded.get()) return@launch
                val kind = MokWebRtcDiagnostics.classifyError(err)
                MokWebRtcDiagnostics.logFailure(
                    component = tag,
                    stage = "connect",
                    error = err,
                    hint = "attempt=$liveKitReconnectAttempts"
                )
                if (kind == MokRtcErrorKind.AUTH_FORBIDDEN || kind == MokRtcErrorKind.TURN_AUTH_ERROR) {
                    _connectionState.value = LiveConnectionState.ERROR
                    onServerError(kind.userMessageFa)
                } else {
                    scheduleLiveKitReconnect(lastError = err)
                }
            } finally {
                liveKitConnecting.set(false)
            }
        }
    }

    private fun scheduleLiveKitIceStatsLog(lkRoom: Room) {
        statsJob?.cancel()
        statsJob = scope.launch {
            delay(2_500L)
            if (disposed.get() || roomEnded.get()) return@launch
            runCatching {
                lkRoom.getSubscriberRTCStats { report ->
                    if (disposed.get()) return@getSubscriberRTCStats
                    val summary = MokWebRtcDiagnostics.summarizeLiveKitStats(report)
                    MokWebRtcDiagnostics.logCandidateSummary("$tag/sub", summary)
                    MokWebRtcDiagnostics.logLiveKit(
                        "ice_state=sub_stats path=${summary.pathKind} local=${summary.selectedLocalType} " +
                            "remote=${summary.selectedRemoteType} proto=${summary.selectedProtocol}"
                    )
                }
            }
            if (_me.value.canPublish) {
                runCatching {
                    lkRoom.getPublisherRTCStats { report ->
                        if (disposed.get()) return@getPublisherRTCStats
                        val summary = MokWebRtcDiagnostics.summarizeLiveKitStats(report)
                        MokWebRtcDiagnostics.logCandidateSummary("$tag/pub", summary)
                        MokWebRtcDiagnostics.logLiveKit(
                            "ice_state=pub_stats path=${summary.pathKind} local=${summary.selectedLocalType} " +
                                "remote=${summary.selectedRemoteType} proto=${summary.selectedProtocol}"
                        )
                    }
                }
            }
        }
    }

    private suspend fun syncInitialPublishedTracks(lkRoom: Room) {
        mediaMutex.withLock {
            val currentMe = _me.value
            val currentRoom = _room.value
            if (!currentMe.canPublish) {
                unpublishAllLocalTracks(lkRoom)
                return
            }
            if (lastAudioPermission && currentMe.isMicOn && !currentMe.isServerMuted) {
                runCatching { lkRoom.localParticipant.setMicrophoneEnabled(true) }
                    .onFailure { onServerError("فعال‌سازی میکروفون ناموفق بود.") }
            } else {
                runCatching { lkRoom.localParticipant.setMicrophoneEnabled(false) }
            }

            val allowCam = currentRoom.roomType == LiveRoomType.VIDEO &&
                currentRoom.allowCamera &&
                !currentMe.isCameraServerDisabled &&
                currentMe.isCameraOn &&
                lastCameraPermission &&
                !hostPaused
            if (allowCam) {
                publishOrUpdateLocalCameraLocked(lkRoom, _qualityPreset.value)
            } else {
                disableLocalCameraLocked(lkRoom)
            }
        }
    }

    private suspend fun publishOrUpdateLocalCameraLocked(lkRoom: Room, preset: LiveVideoQualityPreset) {
        val localParticipant = lkRoom.localParticipant
        val existingTrack = currentLocalVideoTrack
        val options = LocalVideoTrackOptions(
            isScreencast = false,
            position = if (_usingFrontCamera.value) CameraPosition.FRONT else CameraPosition.BACK,
            captureParams = preset.toCaptureParams()
        )
        if (existingTrack != null) {
            runCatching {
                existingTrack.restartTrack(options)
                existingTrack.startCapture()
                withContext(Dispatchers.Main) {
                    localRenderer?.let { r ->
                        r.setMirror(_usingFrontCamera.value)
                        existingTrack.addRenderer(r)
                    }
                }
            }.onFailure {
                Log.w(tag, "restartTrack failed: ${it.message}")
                onServerError("تنظیم مجدد دوربین ناموفق بود.")
            }
            return
        }

        runCatching {
            val videoTrack = localParticipant.createVideoTrack(
                name = "mok_cam_${roomId}",
                options = options
            )
            localParticipant.publishVideoTrack(
                track = videoTrack,
                options = VideoTrackPublishOptions(
                    name = "mok_cam_${roomId}",
                    simulcast = true,
                    videoEncoding = VideoEncoding(
                        maxBitrate = preset.maxBitrateBps,
                        maxFps = preset.fps
                    )
                )
            )
            currentLocalVideoTrack = videoTrack
            MokWebRtcDiagnostics.logLiveKit(
                "local_video_published component=$tag roomId=$roomId enabled=${videoTrack.enabled}"
            )
            withContext(Dispatchers.Main) {
                localRenderer?.let { r ->
                    r.setMirror(_usingFrontCamera.value)
                    videoTrack.addRenderer(r)
                }
            }
        }.onFailure {
            Log.w(tag, "publishLocalCamera failed: ${it.message}")
            onServerError("انتشار تصویر دوربین ناموفق بود.")
        }
    }

    private suspend fun disableLocalCameraLocked(lkRoom: Room) {
        val existing = currentLocalVideoTrack
        if (existing != null) {
            withContext(Dispatchers.Main) {
                localRenderer?.let { runCatching { existing.removeRenderer(it) } }
            }
            runCatching { existing.stopCapture() }
            runCatching { lkRoom.localParticipant.unpublishTrack(existing, true) }
            currentLocalVideoTrack = null
        } else {
            runCatching { lkRoom.localParticipant.setCameraEnabled(false) }
        }
    }

    private suspend fun unpublishAllLocalTracks(lkRoom: Room) {
        runCatching { lkRoom.localParticipant.setMicrophoneEnabled(false) }
        disableLocalCameraLocked(lkRoom)
    }

    private fun startCollectingRoomEvents(lkRoom: Room) {
        liveKitEventsJob?.cancel()
        liveKitEventsJob = scope.launch {
            lkRoom.events.collect { event ->
                if (disposed.get()) return@collect
                when (event) {
                    is RoomEvent.Connected -> {
                        liveKitReconnectAttempts = 0
                        _connectionState.value = LiveConnectionState.CONNECTED
                        _networkQuality.value = LiveNetworkQuality.GOOD
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "CONNECTED")
                        scheduleLiveKitIceStatsLog(lkRoom)
                    }
                    is RoomEvent.Reconnecting -> {
                        if (!roomEnded.get()) {
                            _connectionState.value = LiveConnectionState.RECONNECTING
                            MokWebRtcDiagnostics.logState(tag, "roomEvent", "RECONNECTING")
                        }
                    }
                    is RoomEvent.Reconnected -> {
                        liveKitReconnectAttempts = 0
                        _connectionState.value = LiveConnectionState.CONNECTED
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "RECONNECTED")
                        rebindBestRemoteVideoTrack(lkRoom)
                        scheduleLiveKitIceStatsLog(lkRoom)
                    }
                    is RoomEvent.Disconnected -> {
                        MokWebRtcDiagnostics.logState(
                            tag,
                            "roomEvent",
                            "DISCONNECTED",
                            "reason=${event.reason?.name ?: "unknown"}"
                        )
                        if (roomEnded.get()) {
                            _connectionState.value = LiveConnectionState.ENDED
                        } else if (!disposed.get()) {
                            _networkQuality.value = LiveNetworkQuality.LOST
                            scheduleLiveKitReconnect(lastError = event.error)
                        }
                    }
                    is RoomEvent.FailedToConnect -> {
                        MokWebRtcDiagnostics.logFailure(tag, "roomEvent.FailedToConnect", event.error)
                        if (!roomEnded.get() && !disposed.get()) {
                            scheduleLiveKitReconnect(lastError = event.error)
                        }
                    }
                    is RoomEvent.TrackPublished -> {
                        MokWebRtcDiagnostics.logState(
                            tag,
                            "trackPublished",
                            event.publication.kind.name,
                            "source=${event.publication.source.name}"
                        )
                        MokWebRtcDiagnostics.logLiveKit(
                            "remote_track_published component=$tag kind=${event.publication.kind.name} source=${event.publication.source.name}"
                        )
                    }
                    is RoomEvent.TrackSubscribed -> {
                        MokWebRtcDiagnostics.logState(
                            tag,
                            "trackSubscribed",
                            event.track.kind.name,
                            "muted=${event.publication.muted}"
                        )
                        if (event.track is VideoTrack) {
                            MokWebRtcDiagnostics.logLiveKit(
                                "remote_video_subscribed component=$tag sid=${event.publication.sid} muted=${event.publication.muted}"
                            )
                            attachRemoteVideoTrack(event.track as VideoTrack, event.participant.name ?: event.participant.identity?.value.orEmpty())
                        }
                    }
                    is RoomEvent.TrackSubscriptionFailed -> {
                        MokWebRtcDiagnostics.logFailure(
                            tag,
                            "trackSubscriptionFailed",
                            event.exception,
                            "sid=${event.sid}"
                        )
                    }
                    is RoomEvent.TrackUnsubscribed -> {
                        MokWebRtcDiagnostics.logState(tag, "trackUnsubscribed", event.track.kind.name)
                        if (event.track === currentRemoteVideoTrack) {
                            detachCurrentRemoteVideoTrack()
                            rebindBestRemoteVideoTrack(lkRoom)
                        }
                    }
                    is RoomEvent.TrackMuted -> {
                        if (event.publication.track === currentRemoteVideoTrack && event.participant is RemoteParticipant) {
                            detachCurrentRemoteVideoTrack()
                            rebindBestRemoteVideoTrack(lkRoom)
                        }
                    }
                    is RoomEvent.TrackUnmuted -> {
                        if (event.publication.kind == Track.Kind.VIDEO && event.participant is RemoteParticipant) {
                            rebindBestRemoteVideoTrack(lkRoom)
                        }
                    }
                    is RoomEvent.ParticipantDisconnected -> {
                        rebindBestRemoteVideoTrack(lkRoom)
                    }
                    is RoomEvent.ActiveSpeakersChanged -> {
                        _activeSpeakerIds.value = event.speakers.mapNotNull { it.identity?.value }.toSet()
                    }
                    is RoomEvent.ConnectionQualityChanged -> {
                        if (event.participant == lkRoom.localParticipant) {
                            _networkQuality.value = when (event.quality) {
                                ConnectionQuality.EXCELLENT -> LiveNetworkQuality.EXCELLENT
                                ConnectionQuality.GOOD -> LiveNetworkQuality.GOOD
                                ConnectionQuality.POOR -> LiveNetworkQuality.POOR
                                ConnectionQuality.LOST -> LiveNetworkQuality.LOST
                                ConnectionQuality.UNKNOWN -> _networkQuality.value
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun rebindBestRemoteVideoTrack(lkRoom: Room) {
        val candidate = lkRoom.remoteParticipants.values.firstNotNullOfOrNull { p ->
            p.videoTrackPublications.firstOrNull { (pub, track) ->
                !pub.muted && track is VideoTrack
            }?.let { (_, track) ->
                (track as VideoTrack) to (p.name?.ifBlank { null } ?: p.identity?.value.orEmpty())
            }
        }
        if (candidate != null) {
            attachRemoteVideoTrack(candidate.first, candidate.second)
        } else {
            detachCurrentRemoteVideoTrack()
        }
    }

    private fun attachRemoteVideoTrack(track: VideoTrack, displayName: String) {
        if (disposed.get()) return
        if (currentRemoteVideoTrack === track) {
            _remoteVideoAvailable.value = true
            _remoteVideoParticipantName.value = displayName
            return
        }
        runOnMain {
            if (disposed.get()) return@runOnMain
            val old = currentRemoteVideoTrack
            runCatching { old?.removeRenderer(firstFrameSink) }
            remoteRenderer?.let { r ->
                runCatching { old?.removeRenderer(r) }
                runCatching {
                    track.removeRenderer(r)
                    track.addRenderer(r)
                }
            }
            runCatching {
                track.removeRenderer(firstFrameSink)
                track.addRenderer(firstFrameSink)
            }
            currentRemoteVideoTrack = track
            _remoteVideoAvailable.value = true
            _remoteVideoParticipantName.value = displayName
            MokWebRtcDiagnostics.logState(tag, "remoteRenderer", "BOUND")
        }
    }

    private fun detachCurrentRemoteVideoTrack() {
        val old = currentRemoteVideoTrack ?: run {
            _remoteVideoAvailable.value = false
            _remoteVideoParticipantName.value = ""
            return
        }
        currentRemoteVideoTrack = null
        _remoteVideoAvailable.value = false
        _remoteVideoParticipantName.value = ""
        firstFrameLogged.set(false)
        runOnMain {
            runCatching { old.removeRenderer(firstFrameSink) }
            remoteRenderer?.let { r -> runCatching { old.removeRenderer(r) } }
        }
    }

    fun switchCamera() {
        if (disposed.get()) return
        val track = currentLocalVideoTrack ?: return
        val nextFront = !_usingFrontCamera.value
        runCatching {
            track.switchCamera(position = if (nextFront) CameraPosition.FRONT else CameraPosition.BACK)
            _usingFrontCamera.value = nextFront
            runOnMain {
                if (!disposed.get()) localRenderer?.setMirror(nextFront)
            }
        }.onFailure {
            onServerError("تغییر دوربین ناموفق بود.")
        }
    }

    fun setQualityPreset(preset: LiveVideoQualityPreset) {
        _qualityPreset.value = preset
        val lkRoom = liveKitRoom ?: return
        if (!_me.value.canPublish || !_me.value.isCameraOn || _me.value.isCameraServerDisabled) return
        scope.launch {
            mediaMutex.withLock {
                publishOrUpdateLocalCameraLocked(lkRoom, preset)
            }
        }
    }

    fun onHostPause() {
        hostPaused = true
        val current = currentLocalVideoTrack ?: return
        cameraWantedBeforePause = _me.value.isCameraOn && !_me.value.isCameraServerDisabled
        runCatching { current.stopCapture() }
    }

    fun onHostResume(hasCameraPermission: Boolean, hasAudioPermission: Boolean) {
        hostPaused = false
        lastCameraPermission = hasCameraPermission
        lastAudioPermission = hasAudioPermission
        val lkRoom = liveKitRoom ?: return
        if (disposed.get() || roomEnded.get()) return
        if (cameraWantedBeforePause &&
            hasCameraPermission &&
            _me.value.canPublish &&
            _me.value.isCameraOn &&
            !_me.value.isCameraServerDisabled
        ) {
            scope.launch {
                mediaMutex.withLock {
                    publishOrUpdateLocalCameraLocked(lkRoom, _qualityPreset.value)
                }
            }
        }
        if (!hasAudioPermission && _me.value.isMicOn) {
            scope.launch {
                runCatching { lkRoom.localParticipant.setMicrophoneEnabled(false) }
                LiveVideoApiClient.updateMediaState(bearerToken, roomId, micOn = false)
            }
        }
        if (!hasCameraPermission && _me.value.isCameraOn) {
            scope.launch {
                mediaMutex.withLock { disableLocalCameraLocked(lkRoom) }
                LiveVideoApiClient.updateMediaState(bearerToken, roomId, cameraOn = false)
            }
        }
    }

    fun toggleMic(hasAudioPermission: Boolean) {
        if (disposed.get() || roomEnded.get()) return
        lastAudioPermission = hasAudioPermission
        val current = _me.value
        val next = !current.isMicOn
        if (next && !hasAudioPermission) {
            onServerError("برای روشن کردن میکروفون، مجوز دسترسی به میکروفون لازم است.")
            return
        }
        if (next && (!current.canPublish || current.isServerMuted)) {
            onServerError("مجوز روشن کردن میکروفون برای حساب شما فعال نیست.")
            return
        }
        scope.launch {
            LiveVideoApiClient.updateMediaState(bearerToken, roomId, micOn = next)
                .onSuccess { (updatedMe, updatedRoom) ->
                    if (disposed.get()) return@onSuccess
                    _me.value = updatedMe
                    _room.value = updatedRoom
                    val lkRoom = liveKitRoom ?: return@onSuccess
                    runCatching {
                        lkRoom.localParticipant.setMicrophoneEnabled(updatedMe.isMicOn && !updatedMe.isServerMuted)
                    }.onFailure {
                        onServerError("هماهنگی وضعیت میکروفون با سرور رسانه ناموفق بود.")
                    }
                }
                .onFailure { err -> onServerError(mapLiveApiError(err, "تغییر وضعیت میکروفون ناموفق بود.")) }
        }
    }

    fun toggleCamera(hasCameraPermission: Boolean) {
        if (disposed.get() || roomEnded.get()) return
        lastCameraPermission = hasCameraPermission
        val current = _me.value
        val next = !current.isCameraOn
        if (next && !hasCameraPermission) {
            onServerError("برای روشن کردن دوربین، مجوز دسترسی به دوربین لازم است.")
            return
        }
        if (next && (_room.value.roomType != LiveRoomType.VIDEO || !_room.value.allowCamera || !current.canPublish || current.isCameraServerDisabled)) {
            onServerError("دوربین در این اتاق یا برای حساب شما مجاز نیست.")
            return
        }
        scope.launch {
            LiveVideoApiClient.updateMediaState(bearerToken, roomId, cameraOn = next)
                .onSuccess { (updatedMe, updatedRoom) ->
                    _me.value = updatedMe
                    _room.value = updatedRoom
                    val lkRoom = liveKitRoom ?: return@onSuccess
                    mediaMutex.withLock {
                        if (updatedMe.isCameraOn && !updatedMe.isCameraServerDisabled) {
                            publishOrUpdateLocalCameraLocked(lkRoom, _qualityPreset.value)
                        } else {
                            disableLocalCameraLocked(lkRoom)
                        }
                    }
                }
                .onFailure { err -> onServerError(mapLiveApiError(err, "تغییر وضعیت دوربین ناموفق بود.")) }
        }
    }

    fun toggleSpeakRequest() {
        val nextRaised = !_me.value.handRaised
        scope.launch {
            LiveVideoApiClient.requestSpeak(bearerToken, roomId, nextRaised)
                .onSuccess { (updatedMe, updatedRoom) ->
                    _me.value = updatedMe
                    _room.value = updatedRoom
                }
                .onFailure { err -> onServerError(mapLiveApiError(err, "ارسال درخواست صحبت ناموفق بود.")) }
        }
    }

    fun moderate(targetUserId: String, action: String) {
        scope.launch {
            LiveVideoApiClient.moderateParticipant(bearerToken, roomId, targetUserId, action)
                .onSuccess { updatedRoom ->
                    _room.value = updatedRoom
                    updatedRoom.participants.firstOrNull { it.userId == _me.value.userId }?.let { _me.value = it }
                }
                .onFailure { err -> onServerError(mapLiveApiError(err, "عملیات مدیریتی ناموفق بود.")) }
        }
    }

    fun endLiveRoom(onEnded: () -> Unit) {
        scope.launch {
            LiveVideoApiClient.endRoom(bearerToken, roomId)
                .onSuccess { updatedRoom ->
                    roomEnded.set(true)
                    _room.value = updatedRoom
                    _connectionState.value = LiveConnectionState.ENDED
                    disconnect()
                    onEnded()
                }
                .onFailure { err -> onServerError(mapLiveApiError(err, "پایان دادن به پخش زنده ناموفق بود.")) }
        }
    }

    private fun mapLiveApiError(err: Throwable, fallback: String): String {
        if (err is LiveVideoApiException) {
            return when (err.errorCode.uppercase()) {
                "FORBIDDEN" -> err.message.ifBlank { "شما مجوز انجام این عملیات را ندارید." }
                "SECTION_FORBIDDEN" -> err.message.ifBlank { "ورود به این اتاق نیازمند عضویت فعال در بخش مربوطه است." }
                "CAMERA_NOT_ALLOWED" -> err.message.ifBlank { "فعال‌سازی دوربین در این اتاق یا برای حساب شما مجاز نیست." }
                "ROOM_FULL_PUBLISHERS" -> err.message.ifBlank { "ظرفیت پخش‌کنندگان هم‌زمان این اتاق تکمیل است." }
                "INVALID_MEDIA_STATE" -> err.message.ifBlank { "وضعیت درخواستی رسانه معتبر نیست." }
                else -> err.message.ifBlank { fallback }
            }
        }
        return err.message?.takeIf { it.isNotBlank() } ?: fallback
    }

    private fun buildWsUrl(): String {
        val httpBase = LiveVideoApiClient.baseUrl()
        val wsBase = when {
            httpBase.startsWith("https://") -> "wss://${httpBase.removePrefix("https://")}"
            httpBase.startsWith("http://") -> "ws://${httpBase.removePrefix("http://")}"
            else -> httpBase
        }
        val path = _sfu.value.signalingPath.ifBlank { "/ws/live-rooms" }
        val rEnc = URLEncoder.encode(roomId, "UTF-8")
        val tEnc = URLEncoder.encode(bearerToken, "UTF-8")
        return "$wsBase$path?roomId=$rEnc&token=$tEnc"
    }

    private fun openControlWebSocket() {
        if (disposed.get() || roomEnded.get()) return
        val req = Request.Builder().url(buildWsUrl()).build()
        webSocket?.cancel()
        webSocket = okHttp.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (disposed.get()) return
                wsReconnectAttempts = 0
                _wsConnected.value = true
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (disposed.get()) return
                handleWsMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _wsConnected.value = false
                webSocket.close(1000, null)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _wsConnected.value = false
                if (!disposed.get() && !roomEnded.get()) {
                    scheduleWsReconnect()
                }
            }
        })
    }

    private fun handleWsMessage(raw: String) {
        if (disposed.get()) return
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        when (json.optString("type")) {
            "ROOM_SNAPSHOT" -> {
                json.optJSONObject("room")?.let { _room.value = LiveVideoApiClient.parseRoom(it) }
                json.optJSONObject("participant")?.let { _me.value = LiveVideoApiClient.parseParticipant(it) }
                json.optJSONObject("sfu")?.let { _sfu.value = LiveVideoApiClient.parseSfu(it) }
            }
            "ROOM_UPDATED", "MEDIA_STATE_UPDATED" -> {
                val previousCanPublish = _me.value.canPublish
                json.optJSONObject("room")?.let { rObj ->
                    val updated = LiveVideoApiClient.parseRoom(rObj)
                    _room.value = updated
                    updated.participants.firstOrNull { it.userId == _me.value.userId }?.let { latestMe ->
                        _me.value = latestMe
                        liveKitRoom?.let { lkRoom ->
                            scope.launch {
                                mediaMutex.withLock {
                                    if (!latestMe.canPublish || latestMe.isServerMuted || !latestMe.isMicOn) {
                                        runCatching { lkRoom.localParticipant.setMicrophoneEnabled(false) }
                                    }
                                    if (!latestMe.canPublish || latestMe.isCameraServerDisabled || !latestMe.isCameraOn) {
                                        disableLocalCameraLocked(lkRoom)
                                    }
                                }
                            }
                        }
                    }
                }
                val targetUserId = json.optString("targetUserId")
                json.optJSONObject("sfu")?.let { sfuObj ->
                    if (targetUserId.isBlank() || targetUserId == _me.value.userId) {
                        val updatedSfu = LiveVideoApiClient.parseSfu(sfuObj)
                        val tokenChanged = updatedSfu.sfuToken.isNotBlank() && updatedSfu.sfuToken != _sfu.value.sfuToken
                        _sfu.value = updatedSfu
                        if (tokenChanged && previousCanPublish != updatedSfu.canPublish && !roomEnded.get()) {
                            connectLiveKitSfu(force = true)
                        }
                    }
                }
            }
            "PARTICIPANT_KICKED" -> {
                if (json.optString("targetUserId") == _me.value.userId) {
                    roomEnded.set(true)
                    _connectionState.value = LiveConnectionState.DISCONNECTED
                    onServerError("شما توسط مدیر از این اتاق زنده اخراج شدید.")
                    disconnect()
                }
            }
            "ROOM_ENDED" -> {
                roomEnded.set(true)
                json.optJSONObject("room")?.let { _room.value = LiveVideoApiClient.parseRoom(it) }
                _connectionState.value = LiveConnectionState.ENDED
                disconnect()
            }
        }
    }

    private fun scheduleLiveKitReconnect(lastError: Throwable? = null) {
        if (disposed.get() || roomEnded.get() || liveKitReconnectJob?.isActive == true) return
        if (liveKitReconnectAttempts >= maxReconnectAttempts) {
            _connectionState.value = LiveConnectionState.ERROR
            val kind = MokWebRtcDiagnostics.classifyError(lastError)
            onServerError(kind.userMessageFa)
            return
        }
        _connectionState.value = LiveConnectionState.RECONNECTING
        val delayMs = minOf(30_000L, 1_500L shl minOf(liveKitReconnectAttempts, 4))
        liveKitReconnectAttempts += 1
        MokWebRtcDiagnostics.logState(
            tag,
            "reconnect",
            "scheduled",
            "attempt=$liveKitReconnectAttempts delayMs=$delayMs"
        )
        liveKitReconnectJob = scope.launch {
            delay(delayMs)
            if (!disposed.get() && !roomEnded.get()) {
                connectLiveKitSfu()
            }
        }
    }

    private fun scheduleWsReconnect() {
        if (disposed.get() || roomEnded.get() || wsReconnectJob?.isActive == true) return
        if (wsReconnectAttempts >= maxReconnectAttempts) return
        val delayMs = minOf(30_000L, 1_500L shl minOf(wsReconnectAttempts, 4))
        wsReconnectAttempts += 1
        wsReconnectJob = scope.launch {
            delay(delayMs)
            if (!disposed.get() && !roomEnded.get()) {
                openControlWebSocket()
            }
        }
    }

    private fun registerNetworkMonitor() {
        if (connectivityCallback != null) return
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (disposed.get() || roomEnded.get()) return
                if (!_wsConnected.value) {
                    wsReconnectAttempts = 0
                    openControlWebSocket()
                }
                if (_connectionState.value == LiveConnectionState.RECONNECTING) {
                    liveKitReconnectAttempts = 0
                    connectLiveKitSfu()
                }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val down = caps.linkDownstreamBandwidthKbps
                _networkQuality.value = when {
                    down >= 2500 -> LiveNetworkQuality.EXCELLENT
                    down >= 800 -> LiveNetworkQuality.GOOD
                    else -> LiveNetworkQuality.POOR
                }
            }

            override fun onLost(network: Network) {
                if (!disposed.get() && !roomEnded.get()) {
                    _networkQuality.value = LiveNetworkQuality.LOST
                    _connectionState.value = LiveConnectionState.RECONNECTING
                }
            }
        }
        connectivityCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    /**
     * Immediate, idempotent teardown that NEVER blocks camera/mic/Room release on HTTP leaveRoom.
     * Order: block callbacks -> cancel jobs/WS/network monitor -> snapshot & clear refs
     *        -> on main thread: detach tracks -> stop capture -> release renderers -> disconnect & release Room.
     *        -> fire-and-forget leaveRoom HTTP notification on a detached IO coroutine.
     */
    fun disconnect() {
        val claimed = disposed.compareAndSet(false, true)
        MokWebRtcDiagnostics.logLiveKit("safe_leave component=$tag atomic_claimed=$claimed")
        if (!claimed) return
        MokWebRtcDiagnostics.logState(tag, "lifecycle", "DISCONNECTING")
        statsJob?.cancel()
        statsJob = null
        liveKitReconnectJob?.cancel()
        liveKitReconnectJob = null
        wsReconnectJob?.cancel()
        wsReconnectJob = null
        liveKitEventsJob?.cancel()
        liveKitEventsJob = null
        connectivityCallback?.let { cb ->
            runCatching { appContext.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb) }
        }
        connectivityCallback = null
        runCatching { webSocket?.close(1000, "leave") }
        webSocket = null
        _wsConnected.value = false

        val localR: SurfaceViewRenderer?
        val remoteR: SurfaceViewRenderer?
        val localRInit: Boolean
        val remoteRInit: Boolean
        synchronized(rendererLock) {
            localR = localRenderer
            remoteR = remoteRenderer
            localRInit = localRendererInitialized
            remoteRInit = remoteRendererInitialized
            localRenderer = null
            remoteRenderer = null
            localRendererInitialized = false
            remoteRendererInitialized = false
        }
        val lkRoom = liveKitRoom
        val localTrack = currentLocalVideoTrack
        val remoteTrack = currentRemoteVideoTrack
        liveKitRoom = null
        currentLocalVideoTrack = null
        currentRemoteVideoTrack = null
        _remoteVideoAvailable.value = false
        _remoteVideoParticipantName.value = ""

        val shouldNotifyServer = !roomEnded.get()
        val tokenCopy = bearerToken
        val roomIdCopy = roomId

        runOnMain {
            runCatching { remoteTrack?.removeRenderer(firstFrameSink) }
            runCatching { localR?.let { localTrack?.removeRenderer(it) } }
            runCatching { remoteR?.let { remoteTrack?.removeRenderer(it) } }
            if (localRInit && claimRendererRelease(localR)) runCatching { localR?.release() }
            if (remoteRInit && claimRendererRelease(remoteR)) runCatching { remoteR?.release() }
            runCatching { localTrack?.stopCapture() }
            runCatching { localTrack?.dispose() }
            if (lkRoom != null) {
                if (roomDisconnected.compareAndSet(false, true)) {
                    runCatching { lkRoom.disconnect() }
                        .onFailure { MokWebRtcDiagnostics.logLiveKitError("room_disconnect_err", it) }
                }
                if (roomReleased.compareAndSet(false, true)) {
                    runCatching { lkRoom.release() }
                        .onFailure { MokWebRtcDiagnostics.logLiveKitError("room_release_err", it) }
                }
            }
            if (audioFocusCleaned.compareAndSet(false, true)) {
                runCatching {
                    val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    if (am != null && (am.mode == AudioManager.MODE_IN_COMMUNICATION || am.mode == AudioManager.MODE_IN_CALL)) {
                        am.mode = AudioManager.MODE_NORMAL
                    }
                    @Suppress("DEPRECATION")
                    am?.abandonAudioFocus(null)
                }
            }
            MokWebRtcDiagnostics.logState(tag, "lifecycle", "DISCONNECTED_RELEASED")
            MokWebRtcDiagnostics.logLiveKit("teardown_complete component=$tag")
        }

        scope.cancel()

        if (shouldNotifyServer && tokenCopy.isNotBlank() && roomIdCopy.isNotBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { LiveVideoApiClient.leaveRoom(tokenCopy, roomIdCopy) }
            }
        }
    }

    private fun LiveVideoQualityPreset.toCaptureParams(): VideoCaptureParameter =
        VideoCaptureParameter(
            width = width,
            height = height,
            maxFps = fps,
            adaptOutputToDimensions = true
        )
}
