package com.example.ui.halls

import android.content.Context
import android.util.Log
import com.example.video.MokLiveKitConfigHelper
import com.example.video.MokWebRtcDiagnostics
import io.livekit.android.LiveKit
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.renderer.SurfaceViewRenderer as LkSurfaceViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.participant.RemoteParticipant
import io.livekit.android.room.track.CameraPosition
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack as LkVideoTrack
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import livekit.org.webrtc.RendererCommon as LkRendererCommon
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RendererCommon
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.JavaAudioDeviceModule
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

enum class HallLiveConnState(val labelFa: String) {
    IDLE("آماده"),
    CONNECTING("در حال اتصال..."),
    LIVE("در حال پخش زنده"),
    PAUSED("متوقف موقت"),
    RECONNECTING("در حال بازیابی اتصال..."),
    ENDED("پخش زنده پایان یافت"),
    ERROR("خطا در اتصال")
}

/**
 * Dual-mode one-way Live Video Broadcaster & Viewer Engine for MOK Live Halls 2.0.
 *
 * - Primary (production): Official **LiveKit Android SDK (`io.livekit:livekit-android`)**
 *   when backend returns `sfuMode == "LIVEKIT_SFU"` with a valid `wss://` URL and short-lived JWT.
 *   Broadcasters (`isHost && sfuInfo.canPublish`) publish camera+microphone; viewers strictly subscribe.
 * - Fallback signaling: Existing WebRTC P2P engine via `/ws/hall-live` when LiveKit env vars are absent.
 * - Control plane (both modes): `/ws/hall-live` handles comments, deletions, floating hearts,
 *   status changes, and deduplicated viewer counts.
 */
class HallLiveVideoEngine(
    private val appContext: Context,
    private val isHost: Boolean,
    private val baseHttpUrl: String,
    private val hallId: String = "",
    private val liveId: String,
    private val authToken: String,
    private val sfuInfo: MusicHallSfuInfo,
    private val onLiveComment: (MusicHallComment) -> Unit = {},
    private val onCommentDeleted: (String) -> Unit = {},
    private val onFloatingHeart: (Int) -> Unit = {},
    private val onLiveStatusChanged: (status: String, commentsEnabled: Boolean?, archivedId: String) -> Unit = { _, _, _ -> }
) {
    private val tag = "HallLiveEngine"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val disposed = AtomicBoolean(false)

    val usesLiveKitSfu: Boolean =
        sfuInfo.sfuMode.equals("LIVEKIT_SFU", ignoreCase = true) &&
            sfuInfo.sfuUrl.isNotBlank() &&
            sfuInfo.sfuToken.isNotBlank()

    private val allowPublish: Boolean = isHost && sfuInfo.canPublish

    private val okHttp = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val _connState = MutableStateFlow(HallLiveConnState.CONNECTING)
    val connState: StateFlow<HallLiveConnState> = _connState.asStateFlow()

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

    private val _viewerCount = MutableStateFlow(0)
    val viewerCount: StateFlow<Int> = _viewerCount.asStateFlow()

    private val _usingFrontCamera = MutableStateFlow(false)
    val usingFrontCamera: StateFlow<Boolean> = _usingFrontCamera.asStateFlow()

    private val _cameraNotice = MutableStateFlow<String?>(null)
    val cameraNotice: StateFlow<String?> = _cameraNotice.asStateFlow()

    fun dismissCameraNotice() {
        _cameraNotice.value = null
    }

    private val p2pCandidateCounters = ConcurrentHashMap<String, MokWebRtcDiagnostics.CandidateCounter>()

    // ── LiveKit SFU State ──
    private var liveKitRoom: Room? = null
    private var liveKitEventsJob: Job? = null
    private var lkLocalRenderer: LkSurfaceViewRenderer? = null
    private var lkRemoteRenderer: LkSurfaceViewRenderer? = null
    private var lkRemoteVideoTrack: LkVideoTrack? = null

    // ── WebRTC P2P Fallback State ──
    private var eglBase: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var audioDeviceModule: JavaAudioDeviceModule? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var localVideoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var localAudioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null
    private var remoteVideoTrack: VideoTrack? = null
    private val peerConnections = ConcurrentHashMap<String, PeerConnection>()

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0
    private var myClientId = ""

    fun attachLiveKitLocalRenderer(renderer: LkSurfaceViewRenderer) {
        if (lkLocalRenderer === renderer) return
        lkLocalRenderer = renderer
        val room = liveKitRoom ?: return
        runCatching {
            room.initVideoRenderer(renderer)
            renderer.setScalingType(LkRendererCommon.ScalingType.SCALE_ASPECT_FILL)
            renderer.setMirror(_usingFrontCamera.value)
            renderer.setEnableHardwareScaler(true)
            room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track?.let { tr ->
                (tr as? LkVideoTrack)?.addRenderer(renderer)
            }
        }.onFailure { Log.w(tag, "attachLiveKitLocalRenderer: ${it.message}") }
    }

    fun attachLiveKitRemoteRenderer(renderer: LkSurfaceViewRenderer) {
        if (lkRemoteRenderer === renderer) return
        lkRemoteRenderer?.let { old -> runCatching { lkRemoteVideoTrack?.removeRenderer(old) } }
        lkRemoteRenderer = renderer
        val room = liveKitRoom ?: return
        runCatching {
            room.initVideoRenderer(renderer)
            renderer.setScalingType(LkRendererCommon.ScalingType.SCALE_ASPECT_FILL)
            renderer.setEnableHardwareScaler(true)
            lkRemoteVideoTrack?.addRenderer(renderer)
        }.onFailure { Log.w(tag, "attachLiveKitRemoteRenderer: ${it.message}") }
    }

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        if (localRenderer === renderer) return
        localRenderer = renderer
        val egl = eglBase ?: return
        runCatching {
            renderer.init(egl.eglBaseContext, null)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            renderer.setMirror(_usingFrontCamera.value)
            renderer.setEnableHardwareScaler(true)
            localVideoTrack?.addSink(renderer)
        }
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer) {
        if (remoteRenderer === renderer) return
        remoteRenderer?.let { old -> runCatching { remoteVideoTrack?.removeSink(old) } }
        remoteRenderer = renderer
        val egl = eglBase ?: return
        runCatching {
            renderer.init(egl.eglBaseContext, null)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            renderer.setMirror(false)
            renderer.setEnableHardwareScaler(true)
            remoteVideoTrack?.addSink(renderer)
        }
    }

    /**
     * Adjusts renderer scaling dynamically on orientation/fullscreen changes
     * without recreating renderers or renegotiating WebRTC/LiveKit tracks.
     */
    fun setFullscreenScaling(fitContent: Boolean) {
        val lkScale = if (fitContent) {
            LkRendererCommon.ScalingType.SCALE_ASPECT_FIT
        } else {
            LkRendererCommon.ScalingType.SCALE_ASPECT_FILL
        }
        val nativeScale = if (fitContent) {
            RendererCommon.ScalingType.SCALE_ASPECT_FIT
        } else {
            RendererCommon.ScalingType.SCALE_ASPECT_FILL
        }
        runCatching { lkLocalRenderer?.setScalingType(lkScale) }
        runCatching { lkRemoteRenderer?.setScalingType(lkScale) }
        runCatching { localRenderer?.setScalingType(nativeScale) }
        runCatching { remoteRenderer?.setScalingType(nativeScale) }
    }

    fun start() {
        if (disposed.get()) return
        connectSignaling()
        if (usesLiveKitSfu) {
            startLiveKitSfu()
        } else {
            eglBase = EglBase.create()
            initWebRtcFactory()
            if (isHost) {
                startLocalCameraAndAudio()
            }
        }
    }

    private fun startLiveKitSfu() {
        _connectionError.value = null
        scope.launch {
            try {
                val resolvedStartPosition = resolveInitialCameraPosition()
                val room = LiveKit.create(
                    appContext = appContext,
                    options = RoomOptions(
                        adaptiveStream = true,
                        dynacast = true,
                        videoTrackCaptureDefaults = LocalVideoTrackOptions(
                            position = resolvedStartPosition
                        )
                    )
                )
                liveKitRoom = room
                observeLiveKitEvents(room)

                val sfuUrl = sfuInfo.sfuUrl.trim()
                val sfuToken = sfuInfo.sfuToken.trim()
                MokWebRtcDiagnostics.logConnectStart(
                    component = tag,
                    mode = "LIVEKIT_SFU",
                    sfuUrl = sfuUrl,
                    iceConfigSource = sfuInfo.iceConfigSource,
                    iceTransportPolicy = sfuInfo.iceTransportPolicy,
                    turnConfigured = sfuInfo.turnConfigured,
                    turnExpiresAtSec = sfuInfo.turnExpiresAt,
                    iceServers = sfuInfo.iceServers
                )

                val connectOptions = MokLiveKitConfigHelper.buildLiveKitConnectOptions(
                    autoSubscribe = sfuInfo.canSubscribe,
                    iceServers = sfuInfo.iceServers,
                    iceConfigSource = sfuInfo.iceConfigSource,
                    iceTransportPolicy = sfuInfo.iceTransportPolicy
                )

                withTimeout(MokLiveKitConfigHelper.DEFAULT_CONNECT_TIMEOUT_MS) {
                    withContext(Dispatchers.Main) {
                        lkLocalRenderer?.let { attachLiveKitLocalRenderer(it) }
                        lkRemoteRenderer?.let { attachLiveKitRemoteRenderer(it) }
                        room.connect(
                            url = sfuUrl,
                            token = sfuToken,
                            options = connectOptions
                        )
                    }
                }

                if (disposed.get()) {
                    runCatching { room.disconnect() }
                    return@launch
                }

                if (allowPublish) {
                    runCatching { room.localParticipant.setMicrophoneEnabled(true) }
                    runCatching { room.localParticipant.setCameraEnabled(true) }
                    withContext(Dispatchers.Main) {
                        val tr = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LkVideoTrack
                        lkLocalRenderer?.let { r -> tr?.addRenderer(r) }
                    }
                } else {
                    // Strictly one-way: viewers NEVER publish camera or microphone
                    runCatching { room.localParticipant.setCameraEnabled(false) }
                    runCatching { room.localParticipant.setMicrophoneEnabled(false) }
                    bindFirstRemoteVideoTrack(room)
                }
                _connectionError.value = null
                _connState.value = HallLiveConnState.LIVE
                MokWebRtcDiagnostics.logState(tag, "livekit", "LIVE")
                scheduleLiveKitIceStatsLog(room)
            } catch (err: Exception) {
                val kind = MokWebRtcDiagnostics.classifyError(err)
                MokWebRtcDiagnostics.logFailure(tag, "livekit.connect", err)
                if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                    _connectionError.value = kind.userMessageFa
                    _connState.value = HallLiveConnState.ERROR
                }
            }
        }
    }

    private fun scheduleLiveKitIceStatsLog(room: Room) {
        scope.launch {
            delay(2_500L)
            if (disposed.get()) return@launch
            runCatching {
                room.getSubscriberRTCStats { report ->
                    val summary = MokWebRtcDiagnostics.summarizeLiveKitStats(report)
                    MokWebRtcDiagnostics.logCandidateSummary("$tag/sub", summary)
                }
            }
            if (allowPublish) {
                runCatching {
                    room.getPublisherRTCStats { report ->
                        val summary = MokWebRtcDiagnostics.summarizeLiveKitStats(report)
                        MokWebRtcDiagnostics.logCandidateSummary("$tag/pub", summary)
                    }
                }
            }
        }
    }

    private fun observeLiveKitEvents(room: Room) {
        liveKitEventsJob?.cancel()
        liveKitEventsJob = scope.launch {
            room.events.collect { event ->
                when (event) {
                    is RoomEvent.Connected -> {
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "CONNECTED")
                        scheduleLiveKitIceStatsLog(room)
                    }
                    is RoomEvent.TrackSubscribed -> {
                        if (!allowPublish && event.track is LkVideoTrack) {
                            bindRemoteLkTrack(event.track as LkVideoTrack)
                        }
                    }
                    is RoomEvent.TrackUnsubscribed -> {
                        if (event.track === lkRemoteVideoTrack) {
                            withContext(Dispatchers.Main) {
                                lkRemoteRenderer?.let { lkRemoteVideoTrack?.removeRenderer(it) }
                            }
                            lkRemoteVideoTrack = null
                        }
                    }
                    is RoomEvent.Reconnecting -> {
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "RECONNECTING")
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connState.value = HallLiveConnState.RECONNECTING
                        }
                    }
                    is RoomEvent.Disconnected -> {
                        MokWebRtcDiagnostics.logState(
                            tag,
                            "roomEvent",
                            "DISCONNECTED",
                            "reason=${event.reason?.name ?: "unknown"}"
                        )
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connState.value = HallLiveConnState.RECONNECTING
                        }
                    }
                    is RoomEvent.Reconnected -> {
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "RECONNECTED")
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connectionError.value = null
                            _connState.value = HallLiveConnState.LIVE
                            scheduleLiveKitIceStatsLog(room)
                        }
                    }
                    is RoomEvent.FailedToConnect -> {
                        val kind = MokWebRtcDiagnostics.classifyError(event.error)
                        MokWebRtcDiagnostics.logFailure(tag, "roomEvent.FailedToConnect", event.error)
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connectionError.value = kind.userMessageFa
                            _connState.value = HallLiveConnState.ERROR
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    private suspend fun bindFirstRemoteVideoTrack(room: Room) {
        val track = room.remoteParticipants.values
            .asSequence()
            .filterIsInstance<RemoteParticipant>()
            .flatMap { it.videoTrackPublications.asSequence() }
            .mapNotNull { it.second as? LkVideoTrack }
            .firstOrNull()
        if (track != null) bindRemoteLkTrack(track)
    }

    private suspend fun bindRemoteLkTrack(track: LkVideoTrack) {
        withContext(Dispatchers.Main) {
            lkRemoteRenderer?.let { r -> lkRemoteVideoTrack?.removeRenderer(r) }
            lkRemoteVideoTrack = track
            lkRemoteRenderer?.let { r -> track.addRenderer(r) }
        }
    }

    private fun initWebRtcFactory() {
        val egl = eglBase ?: return
        if (factory != null) return
        runCatching {
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
            )
            audioDeviceModule = JavaAudioDeviceModule.builder(appContext).createAudioDeviceModule()
            factory = PeerConnectionFactory.builder()
                .setAudioDeviceModule(audioDeviceModule)
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext))
                .createPeerConnectionFactory()
        }.onFailure {
            Log.e(tag, "WebRTC init error", it)
            _connState.value = HallLiveConnState.ERROR
        }
    }

    private fun resolveInitialCameraPosition(): CameraPosition {
        if (!allowPublish) {
            return if (_usingFrontCamera.value) CameraPosition.FRONT else CameraPosition.BACK
        }
        return runCatching {
            val enumerator = Camera2Enumerator(appContext)
            val hasBack = enumerator.deviceNames.any { enumerator.isBackFacing(it) }
            val hasFront = enumerator.deviceNames.any { enumerator.isFrontFacing(it) }
            when {
                !_usingFrontCamera.value && hasBack -> {
                    _cameraNotice.value = null
                    CameraPosition.BACK
                }
                !_usingFrontCamera.value && hasFront -> {
                    _usingFrontCamera.value = true
                    _cameraNotice.value = "دوربین عقب در این دستگاه در دسترس نیست؛ دوربین جلو فعال شد."
                    CameraPosition.FRONT
                }
                hasFront -> CameraPosition.FRONT
                hasBack -> {
                    _usingFrontCamera.value = false
                    CameraPosition.BACK
                }
                else -> {
                    _cameraNotice.value = "دوربینی روی این دستگاه شناسایی نشد."
                    CameraPosition.BACK
                }
            }
        }.getOrElse {
            if (_usingFrontCamera.value) CameraPosition.FRONT else CameraPosition.BACK
        }
    }

    private fun startLocalCameraAndAudio() {
        val f = factory ?: return
        val egl = eglBase ?: return
        runCatching {
            val enumerator = Camera2Enumerator(appContext)
            val backDevice = enumerator.deviceNames.firstOrNull { enumerator.isBackFacing(it) }
            val frontDevice = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
            val deviceName = when {
                backDevice != null -> {
                    _usingFrontCamera.value = false
                    _cameraNotice.value = null
                    backDevice
                }
                frontDevice != null -> {
                    _usingFrontCamera.value = true
                    _cameraNotice.value = "دوربین عقب در این دستگاه در دسترس نیست؛ دوربین جلو فعال شد."
                    frontDevice
                }
                else -> enumerator.deviceNames.firstOrNull()
                    ?: error("دوربین دستگاه در دسترس نیست.")
            }
            val capturer = enumerator.createCapturer(deviceName, null)
                ?: error("راه‌اندازی دوربین ممکن نشد.")
            videoCapturer = capturer
            surfaceTextureHelper = SurfaceTextureHelper.create("MokHallCamThread", egl.eglBaseContext)
            localVideoSource = f.createVideoSource(capturer.isScreencast)
            capturer.initialize(surfaceTextureHelper, appContext, localVideoSource!!.capturerObserver)
            capturer.startCapture(720, 1280, 24)
            localRenderer?.setMirror(_usingFrontCamera.value)
            localVideoTrack = f.createVideoTrack("mok_hall_v0", localVideoSource).apply {
                setEnabled(true)
                localRenderer?.let { addSink(it) }
            }
            localAudioSource = f.createAudioSource(MediaConstraints())
            localAudioTrack = f.createAudioTrack("mok_hall_a0", localAudioSource).apply { setEnabled(true) }
        }.onFailure {
            Log.e(tag, "Camera/audio start error", it)
            _cameraNotice.value = it.message ?: "راه‌اندازی دوربین با خطا مواجه شد."
            _connState.value = HallLiveConnState.ERROR
        }
    }

    fun switchCamera() {
        if (usesLiveKitSfu) {
            val next = !_usingFrontCamera.value
            _usingFrontCamera.value = next
            lkLocalRenderer?.setMirror(next)
            scope.launch {
                val room = liveKitRoom ?: return@launch
                val track = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? io.livekit.android.room.track.LocalVideoTrack
                runCatching { track?.switchCamera() }
            }
            return
        }
        val next = !_usingFrontCamera.value
        videoCapturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(isFrontCamera: Boolean) {
                _usingFrontCamera.value = isFrontCamera
                localRenderer?.setMirror(isFrontCamera)
            }
            override fun onCameraSwitchError(errorDescription: String?) {
                Log.w(tag, "switchCamera failed: $errorDescription")
            }
        })
        if (videoCapturer == null) _usingFrontCamera.value = next
    }

    fun setLocalMediaPaused(paused: Boolean) {
        if (usesLiveKitSfu && allowPublish) {
            scope.launch {
                val room = liveKitRoom ?: return@launch
                runCatching { room.localParticipant.setCameraEnabled(!paused) }
                runCatching { room.localParticipant.setMicrophoneEnabled(!paused) }
            }
        } else {
            localVideoTrack?.setEnabled(!paused)
            localAudioTrack?.setEnabled(!paused)
        }
        _connState.value = if (paused) HallLiveConnState.PAUSED else HallLiveConnState.LIVE
    }

    fun sendFloatingHeart(colorIndex: Int = 0) {
        sendWs(JSONObject().apply {
            put("type", "LIVE_HEART")
            put("colorIndex", colorIndex)
        })
    }

    private fun buildWsUrl(): String {
        val cleanBase = baseHttpUrl.trimEnd('/')
        val wsBase = when {
            cleanBase.startsWith("https://") -> "wss://${cleanBase.removePrefix("https://")}"
            cleanBase.startsWith("http://") -> "ws://${cleanBase.removePrefix("http://")}"
            else -> "ws://$cleanBase"
        }
        val role = if (isHost) "host" else "viewer"
        val encLive = URLEncoder.encode(liveId, "UTF-8")
        val encHall = URLEncoder.encode(hallId, "UTF-8")
        val encToken = URLEncoder.encode(authToken, "UTF-8")
        return "$wsBase${sfuInfo.signalingPath}?liveId=$encLive&hallId=$encHall&role=$role&token=$encToken"
    }

    private fun connectSignaling() {
        if (disposed.get()) return
        val req = Request.Builder().url(buildWsUrl()).build()
        webSocket = okHttp.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempts = 0
                if (!usesLiveKitSfu) {
                    if (isHost) {
                        _connState.value = HallLiveConnState.LIVE
                    } else {
                        sendWs(JSONObject().put("type", "REQUEST_OFFER"))
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleSignalMessage(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (disposed.get() || _connState.value == HallLiveConnState.ENDED) return
                Log.w(tag, "Signaling failure: ${t.message}")
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (disposed.get() || _connState.value == HallLiveConnState.ENDED) return
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (disposed.get() || _connState.value == HallLiveConnState.ENDED || reconnectJob?.isActive == true) return
        if (!usesLiveKitSfu) _connState.value = HallLiveConnState.RECONNECTING
        reconnectJob = scope.launch {
            reconnectAttempts += 1
            val waitMs = (1500L * reconnectAttempts).coerceAtMost(12_000L)
            delay(waitMs)
            if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) connectSignaling()
        }
    }

    private fun sendWs(obj: JSONObject) {
        runCatching { webSocket?.send(obj.toString()) }
    }

    private fun handleSignalMessage(raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        when (json.optString("type").uppercase()) {
            "WELCOME" -> myClientId = json.optString("clientId")
            "LIVE_VIEWERS" -> _viewerCount.value = json.optInt("viewer_count", 0)
            "LIVE_HEART" -> onFloatingHeart(json.optInt("colorIndex", 0))
            "LIVE_COMMENT" -> {
                val c = json.optJSONObject("comment") ?: return
                onLiveComment(
                    MusicHallComment(
                        commentId = c.optString("comment_id"),
                        hallId = c.optString("hall_id"),
                        targetType = "LIVE",
                        targetId = c.optString("target_id"),
                        authorName = c.optString("author_name"),
                        authorAvatarUrl = c.optString("author_avatar_url"),
                        isRegisteredUser = c.optBoolean("is_registered_user"),
                        isVerified = c.optBoolean("is_verified"),
                        isAdminReply = c.optBoolean("is_admin_reply"),
                        body = c.optString("body"),
                        createdAt = c.optString("created_at")
                    )
                )
            }
            "LIVE_COMMENT_DELETED" -> onCommentDeleted(json.optString("comment_id"))
            "LIVE_STATUS" -> {
                val st = json.optString("status")
                val cmtEnabled = if (json.has("comments_enabled")) json.optBoolean("comments_enabled") else null
                val archId = json.optString("archived_media_id")
                if (st.equals("ENDED", true)) {
                    stopForEnd()
                } else if (st.equals("PAUSED", true)) {
                    _connState.value = HallLiveConnState.PAUSED
                } else if (st.equals("LIVE", true)) {
                    _connState.value = HallLiveConnState.LIVE
                }
                onLiveStatusChanged(st, cmtEnabled, archId)
            }
            "VIEWER_JOINED" -> if (!usesLiveKitSfu && isHost) {
                val viewerId = json.optString("clientId")
                if (viewerId.isNotBlank()) createOfferForViewer(viewerId)
            }
            "WEBRTC_OFFER" -> if (!usesLiveKitSfu && !isHost) {
                val fromHost = json.optString("fromClientId")
                val sdp = json.optString("sdp")
                if (fromHost.isNotBlank() && sdp.isNotBlank()) handleOfferAsViewer(fromHost, sdp)
            }
            "WEBRTC_ANSWER" -> if (!usesLiveKitSfu && isHost) {
                val fromViewer = json.optString("fromClientId")
                val sdp = json.optString("sdp")
                peerConnections[fromViewer]?.setRemoteDescription(
                    SimpleSdpObserver(),
                    SessionDescription(SessionDescription.Type.ANSWER, sdp)
                )
            }
            "WEBRTC_ICE" -> if (!usesLiveKitSfu) {
                val fromId = json.optString("fromClientId")
                val candObj = json.optJSONObject("candidate") ?: return
                val pc = peerConnections[fromId] ?: peerConnections["host"] ?: return
                val candidate = IceCandidate(
                    candObj.optString("sdpMid"),
                    candObj.optInt("sdpMLineIndex"),
                    candObj.optString("candidate")
                )
                pc.addIceCandidate(candidate)
            }
        }
    }

    private fun createPeerConnection(peerKey: String): PeerConnection? {
        val f = factory ?: return null
        val counter = p2pCandidateCounters.getOrPut(peerKey) { MokWebRtcDiagnostics.CandidateCounter() }
        counter.reset()

        MokWebRtcDiagnostics.logConnectStart(
            component = "$tag/p2p",
            mode = "WEBRTC_P2P_FALLBACK",
            sfuUrl = baseHttpUrl,
            iceConfigSource = sfuInfo.iceConfigSource,
            iceTransportPolicy = sfuInfo.iceTransportPolicy,
            turnConfigured = sfuInfo.turnConfigured,
            turnExpiresAtSec = sfuInfo.turnExpiresAt,
            iceServers = sfuInfo.iceServers
        )

        val cfg = MokLiveKitConfigHelper.buildNativeRtcConfig(
            servers = sfuInfo.iceServers,
            fallbackUrls = sfuInfo.iceUrls,
            iceTransportPolicy = sfuInfo.iceTransportPolicy
        )
        var createdPc: PeerConnection? = null
        val pc = f.createPeerConnection(cfg, object : PeerConnection.Observer {
            override fun onSignalingChange(s: PeerConnection.SignalingState?) {
                MokWebRtcDiagnostics.logState("$tag/p2p", "signaling", s?.name ?: "null")
            }
            override fun onIceConnectionChange(s: PeerConnection.IceConnectionState?) {
                MokWebRtcDiagnostics.logState("$tag/p2p", "iceConnection", s?.name ?: "null")
                when (s) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> {
                        _connectionError.value = null
                        _connState.value = HallLiveConnState.LIVE
                        createdPc?.getStats { report ->
                            val summary = MokWebRtcDiagnostics.summarizeNativeStats(report)
                            MokWebRtcDiagnostics.logCandidateSummary("$tag/p2p", summary)
                        }
                    }
                    PeerConnection.IceConnectionState.DISCONNECTED -> {
                        if (!disposed.get()) _connState.value = HallLiveConnState.RECONNECTING
                    }
                    PeerConnection.IceConnectionState.FAILED -> {
                        MokWebRtcDiagnostics.logFailure(
                            "$tag/p2p",
                            "iceFailed",
                            null,
                            "candidates=(${counter.snapshot()})"
                        )
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connectionError.value = "اتصال به اتاق برقرار نشد. لطفاً اینترنت خود را بررسی کنید و دوباره تلاش کنید."
                            _connState.value = HallLiveConnState.ERROR
                        }
                    }
                    else -> Unit
                }
            }
            override fun onIceConnectionReceivingChange(b: Boolean) {}
            override fun onIceGatheringChange(s: PeerConnection.IceGatheringState?) {
                val extra = if (s == PeerConnection.IceGatheringState.COMPLETE) "candidates=(${counter.snapshot()})" else ""
                MokWebRtcDiagnostics.logState("$tag/p2p", "iceGathering", s?.name ?: "null", extra)
            }
            override fun onIceCandidate(c: IceCandidate?) {
                if (c == null) return
                counter.record(c.sdp)
                sendWs(JSONObject().apply {
                    put("type", "WEBRTC_ICE")
                    put("targetClientId", peerKey)
                    put("candidate", JSONObject().apply {
                        put("sdpMid", c.sdpMid)
                        put("sdpMLineIndex", c.sdpMLineIndex)
                        put("candidate", c.sdp)
                    })
                })
            }
            override fun onIceCandidatesRemoved(arr: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {
                if (!isHost) {
                    stream?.videoTracks?.firstOrNull()?.let { vt ->
                        remoteVideoTrack = vt
                        remoteRenderer?.let { vt.addSink(it) }
                    }
                }
            }
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(dc: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                if (!isHost) {
                    (receiver?.track() as? VideoTrack)?.let { vt ->
                        remoteVideoTrack = vt
                        remoteRenderer?.let { vt.addSink(it) }
                    }
                }
            }
        }) ?: return null
        createdPc = pc
        if (isHost) {
            localVideoTrack?.let { pc.addTrack(it, listOf("mok_hall_stream")) }
            localAudioTrack?.let { pc.addTrack(it, listOf("mok_hall_stream")) }
        }
        peerConnections[peerKey] = pc
        return pc
    }

    private fun createOfferForViewer(viewerId: String) {
        val pc = createPeerConnection(viewerId) ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "false"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) return
                pc.setLocalDescription(SimpleSdpObserver(), desc)
                sendWs(JSONObject().apply {
                    put("type", "WEBRTC_OFFER")
                    put("targetClientId", viewerId)
                    put("sdp", desc.description)
                })
            }
        }, constraints)
    }

    private fun handleOfferAsViewer(hostId: String, remoteSdp: String) {
        val pc = createPeerConnection(hostId) ?: return
        peerConnections["host"] = pc
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
                }
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(desc: SessionDescription?) {
                        if (desc == null) return
                        pc.setLocalDescription(SimpleSdpObserver(), desc)
                        sendWs(JSONObject().apply {
                            put("type", "WEBRTC_ANSWER")
                            put("targetClientId", hostId)
                            put("sdp", desc.description)
                        })
                    }
                }, constraints)
            }
        }, SessionDescription(SessionDescription.Type.OFFER, remoteSdp))
    }

    fun stopForEnd() {
        _connState.value = HallLiveConnState.ENDED
        release()
    }

    fun release() {
        if (!disposed.compareAndSet(false, true)) return
        reconnectJob?.cancel()
        liveKitEventsJob?.cancel()
        runCatching { liveKitRoom?.disconnect() }
        runCatching { liveKitRoom?.release() }
        liveKitRoom = null
        lkRemoteVideoTrack = null
        lkLocalRenderer = null
        lkRemoteRenderer = null

        runCatching { webSocket?.close(1000, "closed") }
        remoteVideoTrack = null
        peerConnections.values.forEach { runCatching { it.dispose() } }
        peerConnections.clear()
        runCatching { videoCapturer?.stopCapture() }
        runCatching { videoCapturer?.dispose() }
        runCatching { surfaceTextureHelper?.dispose() }
        runCatching { localVideoTrack?.dispose() }
        runCatching { localVideoSource?.dispose() }
        runCatching { localAudioTrack?.dispose() }
        runCatching { localAudioSource?.dispose() }
        runCatching { localRenderer?.release() }
        runCatching { remoteRenderer?.release() }
        runCatching { factory?.dispose() }
        runCatching { audioDeviceModule?.release() }
        runCatching { eglBase?.release() }
        scope.cancel()
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(p0: String?) {}
    }
}
