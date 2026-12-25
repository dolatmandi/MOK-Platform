package com.example.ui.halls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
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
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack as LkVideoTrack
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import livekit.org.webrtc.RendererCommon as LkRendererCommon
import livekit.org.webrtc.VideoFrame as LkVideoFrame
import livekit.org.webrtc.VideoSink as LkVideoSink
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
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val disposed = AtomicBoolean(false)
    private val roomDisconnected = AtomicBoolean(false)
    private val roomReleased = AtomicBoolean(false)
    private val audioFocusCleaned = AtomicBoolean(false)
    private val firstFrameLogged = AtomicBoolean(false)
    private val lifecyclePaused = AtomicBoolean(false)
    private var connectJob: Job? = null
    private var statsJob: Job? = null
    private val stateLock = Any()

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

    private val _remoteVideoAvailable = MutableStateFlow(false)
    val remoteVideoAvailable: StateFlow<Boolean> = _remoteVideoAvailable.asStateFlow()

    private val _hasRemoteAudioTrack = MutableStateFlow(false)
    val hasRemoteAudioTrack: StateFlow<Boolean> = _hasRemoteAudioTrack.asStateFlow()

    private val _firstFrameRendered = MutableStateFlow(false)
    val firstFrameRendered: StateFlow<Boolean> = _firstFrameRendered.asStateFlow()

    fun dismissCameraNotice() {
        _cameraNotice.value = null
    }

    private val p2pCandidateCounters = ConcurrentHashMap<String, MokWebRtcDiagnostics.CandidateCounter>()

    // ── LiveKit SFU State ──
    @Volatile private var liveKitRoom: Room? = null
    private var liveKitEventsJob: Job? = null
    private val rendererLock = Any()
    private val releasedRenderers = java.util.Collections.newSetFromMap(java.util.WeakHashMap<Any, Boolean>())

    @Volatile private var lkLocalRenderer: LkSurfaceViewRenderer? = null
    @Volatile private var lkRemoteRenderer: LkSurfaceViewRenderer? = null
    @Volatile private var lkLocalRendererInitialized = false
    @Volatile private var lkRemoteRendererInitialized = false
    @Volatile private var lkLocalVideoTrack: LkVideoTrack? = null
    @Volatile private var lkRemoteVideoTrack: LkVideoTrack? = null
    @Volatile private var lkBoundLocalRenderer: LkSurfaceViewRenderer? = null
    @Volatile private var lkBoundLocalTrack: LkVideoTrack? = null
    @Volatile private var lkBoundRemoteRenderer: LkSurfaceViewRenderer? = null
    @Volatile private var lkBoundRemoteTrack: LkVideoTrack? = null

    private fun claimRendererRelease(renderer: Any?): Boolean {
        if (renderer == null) return false
        return synchronized(rendererLock) { releasedRenderers.add(renderer) }
    }
    private val lkFirstFrameSink = LkVideoSink { frame: LkVideoFrame ->
        if (!disposed.get() && firstFrameLogged.compareAndSet(false, true)) {
            _firstFrameRendered.value = true
            MokWebRtcDiagnostics.logState(
                tag,
                "firstFrameRendered",
                "OK",
                "w=${frame.rotatedWidth} h=${frame.rotatedHeight}"
            )
        }
    }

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

    private var localRendererInitialized = false
    private var remoteRendererInitialized = false

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun initAndBindLiveKitLocalRenderer(room: Room, renderer: LkSurfaceViewRenderer) {
        if (disposed.get()) return
        val shouldInit = synchronized(rendererLock) {
            if (lkLocalRenderer !== renderer || releasedRenderers.contains(renderer)) return
            !lkLocalRendererInitialized
        }
        runCatching {
            if (shouldInit) {
                MokWebRtcDiagnostics.logLiveKit("renderer_local_init_start")
                room.initVideoRenderer(renderer)
                renderer.setScalingType(LkRendererCommon.ScalingType.SCALE_ASPECT_FILL)
                renderer.setMirror(_usingFrontCamera.value)
                renderer.setEnableHardwareScaler(true)
                synchronized(rendererLock) {
                    if (lkLocalRenderer === renderer) lkLocalRendererInitialized = true
                }
                MokWebRtcDiagnostics.logLiveKit("renderer_local_init_done")
            }
            val stillCurrent = synchronized(rendererLock) { lkLocalRenderer === renderer && !disposed.get() && !releasedRenderers.contains(renderer) }
            if (!stillCurrent) return
            val track = lkLocalVideoTrack
                ?: (room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LkVideoTrack)
            if (track != null) {
                val alreadyBound = synchronized(rendererLock) {
                    lkBoundLocalRenderer === renderer && lkBoundLocalTrack === track
                }
                lkLocalVideoTrack = track
                if (!alreadyBound) {
                    val prevTrack = synchronized(rendererLock) { lkBoundLocalTrack }
                    if (prevTrack != null && prevTrack !== track) {
                        runCatching { prevTrack.removeRenderer(renderer) }
                    }
                    track.removeRenderer(renderer)
                    track.addRenderer(renderer)
                    synchronized(rendererLock) {
                        lkBoundLocalRenderer = renderer
                        lkBoundLocalTrack = track
                    }
                    MokWebRtcDiagnostics.logLiveKit("renderer_local_attached")
                }
            }
        }.onFailure { MokWebRtcDiagnostics.logLiveKitError("renderer_local_attach_error", it) }
    }

    private fun initAndBindLiveKitRemoteRenderer(room: Room, renderer: LkSurfaceViewRenderer) {
        if (disposed.get()) return
        val shouldInit = synchronized(rendererLock) {
            if (lkRemoteRenderer !== renderer || releasedRenderers.contains(renderer)) return
            !lkRemoteRendererInitialized
        }
        runCatching {
            if (shouldInit) {
                MokWebRtcDiagnostics.logLiveKit("renderer_remote_init_start")
                room.initVideoRenderer(renderer)
                renderer.setScalingType(LkRendererCommon.ScalingType.SCALE_ASPECT_FILL)
                renderer.setEnableHardwareScaler(true)
                synchronized(rendererLock) {
                    if (lkRemoteRenderer === renderer) lkRemoteRendererInitialized = true
                }
                MokWebRtcDiagnostics.logLiveKit("renderer_remote_init_done")
            }
            val stillCurrent = synchronized(rendererLock) { lkRemoteRenderer === renderer && !disposed.get() && !releasedRenderers.contains(renderer) }
            if (!stillCurrent) return
            // Always scan active remote participants if no track is cached yet (covers recompose/re-enter).
            val activeTrack = lkRemoteVideoTrack ?: findFirstRemoteVideoTrack(room)?.also { found ->
                lkRemoteVideoTrack = found
                runCatching {
                    found.removeRenderer(lkFirstFrameSink)
                    found.addRenderer(lkFirstFrameSink)
                }
                _remoteVideoAvailable.value = true
                MokWebRtcDiagnostics.logLiveKit("remote_video_recovered_from_room")
            }
            if (activeTrack != null) {
                val alreadyBound = synchronized(rendererLock) {
                    lkBoundRemoteRenderer === renderer && lkBoundRemoteTrack === activeTrack
                }
                if (!alreadyBound) {
                    val prevTrack = synchronized(rendererLock) { lkBoundRemoteTrack }
                    if (prevTrack != null && prevTrack !== activeTrack) {
                        runCatching { prevTrack.removeRenderer(renderer) }
                    }
                    activeTrack.removeRenderer(renderer)
                    activeTrack.addRenderer(renderer)
                    synchronized(rendererLock) {
                        lkBoundRemoteRenderer = renderer
                        lkBoundRemoteTrack = activeTrack
                    }
                    MokWebRtcDiagnostics.logState(tag, "remoteRenderer", "BOUND")
                    MokWebRtcDiagnostics.logLiveKit("renderer_remote_attached")
                }
            }
        }.onFailure { MokWebRtcDiagnostics.logLiveKitError("renderer_remote_attach_error", it) }
    }

    private fun findFirstRemoteVideoTrack(room: Room): LkVideoTrack? {
        return room.remoteParticipants.values
            .asSequence()
            .filterIsInstance<RemoteParticipant>()
            .flatMap { it.videoTrackPublications.asSequence() }
            .firstOrNull { (pub, tr) -> !pub.muted && tr is LkVideoTrack }
            ?.second as? LkVideoTrack
    }

    fun ensureLiveKitLocalRendererBound(renderer: LkSurfaceViewRenderer) {
        if (disposed.get()) return
        if (synchronized(rendererLock) { lkLocalRenderer !== renderer }) {
            attachLiveKitLocalRenderer(renderer)
            return
        }
        val room = liveKitRoom ?: return
        runOnMain { initAndBindLiveKitLocalRenderer(room, renderer) }
    }

    fun ensureLiveKitRemoteRendererBound(renderer: LkSurfaceViewRenderer) {
        if (disposed.get()) return
        if (synchronized(rendererLock) { lkRemoteRenderer !== renderer }) {
            attachLiveKitRemoteRenderer(renderer)
            return
        }
        val room = liveKitRoom ?: return
        runOnMain { initAndBindLiveKitRemoteRenderer(room, renderer) }
    }

    fun ensureNativeLocalRendererBound(renderer: SurfaceViewRenderer) {
        if (disposed.get()) return
        if (synchronized(rendererLock) { localRenderer !== renderer }) {
            attachLocalRenderer(renderer)
            return
        }
        runOnMain {
            if (disposed.get()) return@runOnMain
            runCatching {
                localVideoTrack?.let { tr ->
                    tr.removeSink(renderer)
                    tr.addSink(renderer)
                }
            }
        }
    }

    fun ensureNativeRemoteRendererBound(renderer: SurfaceViewRenderer) {
        if (disposed.get()) return
        if (synchronized(rendererLock) { remoteRenderer !== renderer }) {
            attachRemoteRenderer(renderer)
            return
        }
        runOnMain {
            if (disposed.get()) return@runOnMain
            runCatching {
                remoteVideoTrack?.let { tr ->
                    tr.removeSink(renderer)
                    tr.addSink(renderer)
                }
            }
        }
    }

    fun attachLiveKitLocalRenderer(renderer: LkSurfaceViewRenderer) {
        if (disposed.get()) return
        val oldToRelease: LkSurfaceViewRenderer?
        synchronized(rendererLock) {
            if (lkLocalRenderer !== renderer) {
                val prev = lkLocalRenderer
                val prevInit = lkLocalRendererInitialized
                lkLocalRenderer = renderer
                lkLocalRendererInitialized = false
                if (lkBoundLocalRenderer === prev) {
                    lkBoundLocalRenderer = null
                    lkBoundLocalTrack = null
                }
                oldToRelease = if (prev != null && prevInit) prev else null
            } else {
                oldToRelease = null
            }
        }
        oldToRelease?.let { old ->
            runCatching { lkLocalVideoTrack?.removeRenderer(old) }
            if (claimRendererRelease(old)) runCatching { old.release() }
        }
        val room = liveKitRoom ?: return
        runOnMain { initAndBindLiveKitLocalRenderer(room, renderer) }
    }

    fun detachLiveKitLocalRenderer(renderer: LkSurfaceViewRenderer) {
        runCatching { lkLocalVideoTrack?.removeRenderer(renderer) }
        val shouldRelease = synchronized(rendererLock) {
            val init = lkLocalRenderer === renderer && lkLocalRendererInitialized
            if (lkBoundLocalRenderer === renderer) {
                lkBoundLocalRenderer = null
                lkBoundLocalTrack = null
            }
            if (lkLocalRenderer === renderer) {
                lkLocalRenderer = null
                lkLocalRendererInitialized = false
            }
            init
        }
        if (shouldRelease && claimRendererRelease(renderer)) {
            runOnMain {
                runCatching { renderer.release() }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("renderer_local_release_err=${it.message}") }
                MokWebRtcDiagnostics.logLiveKit("renderer_local_released")
            }
        }
    }

    fun attachLiveKitRemoteRenderer(renderer: LkSurfaceViewRenderer) {
        if (disposed.get()) return
        val oldToRelease: LkSurfaceViewRenderer?
        synchronized(rendererLock) {
            if (lkRemoteRenderer !== renderer) {
                val prev = lkRemoteRenderer
                val prevInit = lkRemoteRendererInitialized
                lkRemoteRenderer = renderer
                lkRemoteRendererInitialized = false
                if (lkBoundRemoteRenderer === prev) {
                    lkBoundRemoteRenderer = null
                    lkBoundRemoteTrack = null
                }
                oldToRelease = if (prev != null && prevInit) prev else null
            } else {
                oldToRelease = null
            }
        }
        oldToRelease?.let { old ->
            runCatching { lkRemoteVideoTrack?.removeRenderer(old) }
            if (claimRendererRelease(old)) runCatching { old.release() }
        }
        val room = liveKitRoom ?: return
        runOnMain { initAndBindLiveKitRemoteRenderer(room, renderer) }
    }

    fun detachLiveKitRemoteRenderer(renderer: LkSurfaceViewRenderer) {
        runCatching { lkRemoteVideoTrack?.removeRenderer(renderer) }
        val shouldRelease = synchronized(rendererLock) {
            val init = lkRemoteRenderer === renderer && lkRemoteRendererInitialized
            if (lkBoundRemoteRenderer === renderer) {
                lkBoundRemoteRenderer = null
                lkBoundRemoteTrack = null
            }
            if (lkRemoteRenderer === renderer) {
                lkRemoteRenderer = null
                lkRemoteRendererInitialized = false
            }
            init
        }
        if (shouldRelease && claimRendererRelease(renderer)) {
            runOnMain {
                runCatching { renderer.release() }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("renderer_remote_release_err=${it.message}") }
                MokWebRtcDiagnostics.logLiveKit("renderer_remote_released")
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
            runCatching { localVideoTrack?.removeSink(old) }
            if (claimRendererRelease(old)) runCatching { old.release() }
        }
        val egl = eglBase ?: return
        runOnMain {
            val shouldInit = synchronized(rendererLock) {
                if (disposed.get() || localRenderer !== renderer || releasedRenderers.contains(renderer)) return@runOnMain
                !localRendererInitialized
            }
            runCatching {
                if (shouldInit) {
                    renderer.init(egl.eglBaseContext, null)
                    renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    renderer.setMirror(_usingFrontCamera.value)
                    renderer.setEnableHardwareScaler(true)
                    synchronized(rendererLock) {
                        if (localRenderer === renderer) localRendererInitialized = true
                    }
                }
                if (synchronized(rendererLock) { localRenderer === renderer && !disposed.get() }) {
                    localVideoTrack?.let { tr ->
                        tr.removeSink(renderer)
                        tr.addSink(renderer)
                    }
                }
            }.onFailure { MokWebRtcDiagnostics.logLiveKitError("p2p_local_renderer_error", it) }
        }
    }

    fun detachLocalRenderer(renderer: SurfaceViewRenderer) {
        runCatching { localVideoTrack?.removeSink(renderer) }
        val shouldRelease = synchronized(rendererLock) {
            val init = localRenderer === renderer && localRendererInitialized
            if (localRenderer === renderer) {
                localRenderer = null
                localRendererInitialized = false
            }
            init
        }
        if (shouldRelease && claimRendererRelease(renderer)) {
            runOnMain { runCatching { renderer.release() } }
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
            runCatching { remoteVideoTrack?.removeSink(old) }
            if (claimRendererRelease(old)) runCatching { old.release() }
        }
        val egl = eglBase ?: return
        runOnMain {
            val shouldInit = synchronized(rendererLock) {
                if (disposed.get() || remoteRenderer !== renderer || releasedRenderers.contains(renderer)) return@runOnMain
                !remoteRendererInitialized
            }
            runCatching {
                if (shouldInit) {
                    renderer.init(egl.eglBaseContext, object : RendererCommon.RendererEvents {
                        override fun onFirstFrameRendered() {
                            if (!disposed.get() && firstFrameLogged.compareAndSet(false, true)) {
                                _firstFrameRendered.value = true
                                MokWebRtcDiagnostics.logState(tag, "p2p.firstFrameRendered", "OK")
                                MokWebRtcDiagnostics.logLiveKit("remote_first_frame mode=P2P")
                            }
                        }
                        override fun onFrameResolutionChanged(videoWidth: Int, videoHeight: Int, rotation: Int) {}
                    })
                    renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    renderer.setMirror(false)
                    renderer.setEnableHardwareScaler(true)
                    synchronized(rendererLock) {
                        if (remoteRenderer === renderer) remoteRendererInitialized = true
                    }
                }
                if (synchronized(rendererLock) { remoteRenderer === renderer && !disposed.get() }) {
                    remoteVideoTrack?.let { tr ->
                        tr.removeSink(renderer)
                        tr.addSink(renderer)
                    }
                }
            }.onFailure { MokWebRtcDiagnostics.logLiveKitError("p2p_remote_renderer_error", it) }
        }
    }

    fun detachRemoteRenderer(renderer: SurfaceViewRenderer) {
        runCatching { remoteVideoTrack?.removeSink(renderer) }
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
        if (disposed.get()) return
        _connectionError.value = null
        connectJob?.cancel()
        connectJob = scope.launch {
            try {
                val sfuUrl = sfuInfo.sfuUrl.trim()
                val sfuToken = sfuInfo.sfuToken.trim()
                MokWebRtcDiagnostics.logLiveKit(
                    "prepare_connect role=${if (isHost) "HOST" else "VIEWER"} " +
                        "sfuMode=${sfuInfo.sfuMode} canPublish=${sfuInfo.canPublish} " +
                        "allowPublish=$allowPublish canSubscribe=${sfuInfo.canSubscribe} " +
                        "hasToken=${sfuToken.isNotBlank()} url=${MokWebRtcDiagnostics.sanitizeEndpointHost(sfuUrl)}"
                )
                if (!sfuUrl.startsWith("ws://", ignoreCase = true) && !sfuUrl.startsWith("wss://", ignoreCase = true)) {
                    MokWebRtcDiagnostics.logFailure(tag, "livekit.precheck", null, "invalid_sfu_scheme")
                    if (!disposed.get()) {
                        _connectionError.value = "نشانی سرور پخش زنده نامعتبر است."
                        _connState.value = HallLiveConnState.ERROR
                    }
                    return@launch
                }

                val resolvedStartPosition = resolveInitialCameraPosition()
                if (disposed.get()) return@launch

                // Create Room on Main Thread so internal AudioSwitchHandler, BroadcastReceivers, and EGL bind cleanly.
                val room = withContext(Dispatchers.Main) {
                    if (disposed.get()) return@withContext null
                    LiveKit.create(
                        appContext = appContext,
                        options = RoomOptions(
                            adaptiveStream = true,
                            dynacast = true,
                            videoTrackCaptureDefaults = LocalVideoTrackOptions(
                                position = resolvedStartPosition
                            )
                        )
                    )
                } ?: return@launch

                val assigned = synchronized(stateLock) {
                    if (disposed.get()) {
                        false
                    } else {
                        liveKitRoom = room
                        true
                    }
                }
                if (!assigned) {
                    runOnMain {
                        if (roomReleased.compareAndSet(false, true)) {
                            runCatching { room.release() }
                        }
                    }
                    return@launch
                }
                observeLiveKitEvents(room)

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

                MokWebRtcDiagnostics.logLiveKit("connecting")
                withTimeout(MokLiveKitConfigHelper.DEFAULT_CONNECT_TIMEOUT_MS) {
                    withContext(Dispatchers.Main) {
                        if (disposed.get()) return@withContext
                        lkLocalRenderer?.let { initAndBindLiveKitLocalRenderer(room, it) }
                        lkRemoteRenderer?.let { initAndBindLiveKitRemoteRenderer(room, it) }
                        room.connect(
                            url = sfuUrl,
                            token = sfuToken,
                            options = connectOptions
                        )
                    }
                }

                if (disposed.get()) {
                    runOnMain {
                        if (roomDisconnected.compareAndSet(false, true)) {
                            runCatching { room.disconnect() }
                        }
                        if (roomReleased.compareAndSet(false, true)) {
                            runCatching { room.release() }
                        }
                    }
                    return@launch
                }

                MokWebRtcDiagnostics.logLiveKit("connected roomState=${room.state.name}")

                if (allowPublish) {
                    publishHostMedia(room)
                } else {
                    // Strictly one-way: viewers NEVER publish camera or microphone
                    runCatching { room.localParticipant.setCameraEnabled(false) }
                    runCatching { room.localParticipant.setMicrophoneEnabled(false) }
                    refreshRemoteTrackState(room)
                    bindFirstRemoteVideoTrack(room)
                }
                if (disposed.get()) return@launch
                _connectionError.value = null
                _connState.value = HallLiveConnState.LIVE
                MokWebRtcDiagnostics.logState(tag, "livekit", "LIVE")
                scheduleLiveKitIceStatsLog(room)
            } catch (ce: CancellationException) {
                MokWebRtcDiagnostics.logLiveKit("connect_cancelled disposed=${disposed.get()}")
                throw ce
            } catch (err: Exception) {
                if (disposed.get()) return@launch
                val kind = MokWebRtcDiagnostics.classifyError(err)
                MokWebRtcDiagnostics.logFailure(tag, "livekit.connect", err)
                if (_connState.value != HallLiveConnState.ENDED) {
                    _connectionError.value = kind.userMessageFa
                    _connState.value = HallLiveConnState.ERROR
                }
            }
        }
    }

    private suspend fun publishHostMedia(room: Room) {
        if (disposed.get() || lifecyclePaused.get()) return
        if (room.state != Room.State.CONNECTED) {
            MokWebRtcDiagnostics.logLiveKitWarn("publish_skipped roomState=${room.state.name}")
            return
        }
        val hasCamPerm = ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val hasMicPerm = ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

        if (hasMicPerm) {
            runCatching {
                val micOk = room.localParticipant.setMicrophoneEnabled(true)
                MokWebRtcDiagnostics.logLiveKit("local_mic_enabled=$micOk")
            }.onFailure { err ->
                MokWebRtcDiagnostics.logLiveKitError("local_mic_enable_failed", err)
            }
        } else {
            MokWebRtcDiagnostics.logLiveKitWarn("local_mic_permission_missing")
        }

        if (!hasCamPerm) {
            MokWebRtcDiagnostics.logLiveKitError("local_video_permission_missing")
            _cameraNotice.value = "دسترسی دوربین فعال نیست؛ امکان پخش تصویر وجود ندارد."
            return
        }

        var publishedTrack: LkVideoTrack? = null
        for (attempt in 1..2) {
            if (disposed.get() || lifecyclePaused.get()) return
            runCatching {
                val camOk = room.localParticipant.setCameraEnabled(true)
                MokWebRtcDiagnostics.logLiveKit("local_camera_enable_attempt=$attempt result=$camOk")
            }.onFailure { err ->
                MokWebRtcDiagnostics.logLiveKitError("local_camera_enable_failed attempt=$attempt", err)
                if (attempt == 2) {
                    _cameraNotice.value = "راه‌اندازی دوربین با خطا مواجه شد: ${err.message ?: "خطای ناشناخته"}"
                }
            }
            val pub = room.localParticipant.getTrackPublication(Track.Source.CAMERA)
            val tr = pub?.track as? LkVideoTrack
            if (tr != null) {
                publishedTrack = tr
                MokWebRtcDiagnostics.logLiveKit(
                    "local_video_published sid=${pub.sid} enabled=${tr.enabled} muted=${pub.muted}"
                )
                break
            }
            if (attempt == 1) {
                MokWebRtcDiagnostics.logLiveKitWarn("local_video_track_missing_retrying")
                delay(350L)
            }
        }

        if (publishedTrack == null) {
            MokWebRtcDiagnostics.logLiveKitError("local_video_publish_unverified")
            return
        }

        withContext(Dispatchers.Main) {
            if (disposed.get()) return@withContext
            lkLocalVideoTrack = publishedTrack
            lkLocalRenderer?.let { r -> initAndBindLiveKitLocalRenderer(room, r) }
            MokWebRtcDiagnostics.logState(tag, "trackPublished", "LOCAL_CAMERA")
        }
    }

    private fun scheduleLiveKitIceStatsLog(room: Room) {
        statsJob?.cancel()
        statsJob = scope.launch {
            delay(2_500L)
            if (disposed.get()) return@launch
            runCatching {
                room.getSubscriberRTCStats { report ->
                    if (disposed.get()) return@getSubscriberRTCStats
                    val summary = MokWebRtcDiagnostics.summarizeLiveKitStats(report)
                    MokWebRtcDiagnostics.logCandidateSummary("$tag/sub", summary)
                    MokWebRtcDiagnostics.logLiveKit(
                        "ice_state=sub_stats path=${summary.pathKind} local=${summary.selectedLocalType} " +
                            "remote=${summary.selectedRemoteType} proto=${summary.selectedProtocol} " +
                            "relay=${summary.relayCandidatesCount} srflx=${summary.srflxCandidatesCount}"
                    )
                }
            }
            if (allowPublish) {
                runCatching {
                    room.getPublisherRTCStats { report ->
                        if (disposed.get()) return@getPublisherRTCStats
                        val summary = MokWebRtcDiagnostics.summarizeLiveKitStats(report)
                        MokWebRtcDiagnostics.logCandidateSummary("$tag/pub", summary)
                        MokWebRtcDiagnostics.logLiveKit(
                            "ice_state=pub_stats path=${summary.pathKind} local=${summary.selectedLocalType} " +
                                "remote=${summary.selectedRemoteType} proto=${summary.selectedProtocol} " +
                                "relay=${summary.relayCandidatesCount} srflx=${summary.srflxCandidatesCount}"
                        )
                    }
                }
            }
        }
    }

    private fun observeLiveKitEvents(room: Room) {
        liveKitEventsJob?.cancel()
        liveKitEventsJob = scope.launch {
            room.events.collect { event ->
                if (disposed.get()) return@collect
                when (event) {
                    is RoomEvent.Connected -> {
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "CONNECTED")
                        MokWebRtcDiagnostics.logLiveKit("ice_state=CONNECTED room_event=Connected")
                        if (!allowPublish) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                        scheduleLiveKitIceStatsLog(room)
                    }
                    is RoomEvent.ParticipantConnected -> {
                        MokWebRtcDiagnostics.logLiveKit(
                            "participant_connected id=${event.participant.identity?.value ?: "unknown"}"
                        )
                        if (!allowPublish) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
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
                            "remote_track_published kind=${event.publication.kind.name} " +
                                "source=${event.publication.source.name} subscribed=${event.publication.subscribed} muted=${event.publication.muted}"
                        )
                        if (!allowPublish) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                    }
                    is RoomEvent.TrackPublicationFailed -> {
                        MokWebRtcDiagnostics.logLiveKitError(
                            "local_track_publish_failed kind=${event.track.kind.name} participant=${event.participant.identity?.value ?: "local"}"
                        )
                    }
                    is RoomEvent.LocalTrackSubscribed -> {
                        MokWebRtcDiagnostics.logLiveKit(
                            "local_track_subscribed sid=${event.publication.sid} kind=${event.publication.kind.name}"
                        )
                    }
                    is RoomEvent.TrackSubscribed -> {
                        MokWebRtcDiagnostics.logState(
                            tag,
                            "trackSubscribed",
                            event.track.kind.name,
                            "muted=${event.publication.muted}"
                        )
                        if (event.track is LkVideoTrack) {
                            MokWebRtcDiagnostics.logLiveKit(
                                "remote_video_subscribed sid=${event.publication.sid} " +
                                    "participant=${event.participant.identity?.value ?: "unknown"} muted=${event.publication.muted}"
                            )
                            if (!allowPublish) {
                                refreshRemoteTrackState(room)
                                bindRemoteLkTrack(room, event.track as LkVideoTrack)
                            }
                        } else if (!allowPublish) {
                            refreshRemoteTrackState(room)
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
                        MokWebRtcDiagnostics.logLiveKit("remote_track_unsubscribed kind=${event.track.kind.name}")
                        if (event.track === lkRemoteVideoTrack) {
                            val oldTrack = lkRemoteVideoTrack
                            lkRemoteVideoTrack = null
                            synchronized(rendererLock) {
                                lkBoundRemoteTrack = null
                                lkBoundRemoteRenderer = null
                            }
                            withContext(Dispatchers.Main) {
                                runCatching { oldTrack?.removeRenderer(lkFirstFrameSink) }
                                lkRemoteRenderer?.let { runCatching { oldTrack?.removeRenderer(it) } }
                            }
                            _remoteVideoAvailable.value = false
                            firstFrameLogged.set(false)
                            _firstFrameRendered.value = false
                        }
                        if (!allowPublish) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                    }
                    is RoomEvent.TrackMuted,
                    is RoomEvent.TrackUnmuted,
                    is RoomEvent.ParticipantDisconnected -> {
                        if (!allowPublish) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                    }
                    is RoomEvent.ConnectionQualityChanged -> {
                        if (event.participant == room.localParticipant) {
                            MokWebRtcDiagnostics.logLiveKit("ice_state=QUALITY_${event.quality.name}")
                        }
                    }
                    is RoomEvent.Reconnecting -> {
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "RECONNECTING")
                        MokWebRtcDiagnostics.logLiveKit("ice_state=RECONNECTING")
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connState.value = HallLiveConnState.RECONNECTING
                        }
                    }
                    is RoomEvent.Disconnected -> {
                        val reasonName = event.reason?.name ?: "unknown"
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "DISCONNECTED", "reason=$reasonName")
                        MokWebRtcDiagnostics.logLiveKit("ice_state=DISCONNECTED reason=$reasonName")
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connState.value = HallLiveConnState.RECONNECTING
                        }
                    }
                    is RoomEvent.Reconnected -> {
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "RECONNECTED")
                        MokWebRtcDiagnostics.logLiveKit("ice_state=RECONNECTED")
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connectionError.value = null
                            _connState.value = HallLiveConnState.LIVE
                            if (!allowPublish) {
                                refreshRemoteTrackState(room)
                                bindFirstRemoteVideoTrack(room)
                            }
                            scheduleLiveKitIceStatsLog(room)
                        }
                    }
                    is RoomEvent.FailedToConnect -> {
                        val kind = MokWebRtcDiagnostics.classifyError(event.error)
                        MokWebRtcDiagnostics.logFailure(tag, "roomEvent.FailedToConnect", event.error)
                        MokWebRtcDiagnostics.logLiveKit("ice_state=FAILED")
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

    private fun refreshRemoteTrackState(room: Room) {
        if (disposed.get()) return
        val hasAudio = room.remoteParticipants.values
            .asSequence()
            .filterIsInstance<RemoteParticipant>()
            .any { p -> p.audioTrackPublications.any { (pub, track) -> !pub.muted && track != null } }
        val hasVideo = room.remoteParticipants.values
            .asSequence()
            .filterIsInstance<RemoteParticipant>()
            .any { p -> p.videoTrackPublications.any { (pub, track) -> !pub.muted && track is LkVideoTrack } }
        _hasRemoteAudioTrack.value = hasAudio
        if (!hasVideo && lkRemoteVideoTrack == null) {
            _remoteVideoAvailable.value = false
        }
    }

    private suspend fun bindFirstRemoteVideoTrack(room: Room) {
        if (disposed.get()) return
        val track = room.remoteParticipants.values
            .asSequence()
            .filterIsInstance<RemoteParticipant>()
            .flatMap { it.videoTrackPublications.asSequence() }
            .firstOrNull { (pub, tr) -> !pub.muted && tr is LkVideoTrack }
            ?.second as? LkVideoTrack
        if (track != null) {
            bindRemoteLkTrack(room, track)
        } else {
            val old = lkRemoteVideoTrack
            if (old != null) {
                lkRemoteVideoTrack = null
                withContext(Dispatchers.Main) {
                    runCatching { old.removeRenderer(lkFirstFrameSink) }
                    lkRemoteRenderer?.let { r -> runCatching { old.removeRenderer(r) } }
                }
            }
            _remoteVideoAvailable.value = false
        }
    }

    private suspend fun bindRemoteLkTrack(room: Room, track: LkVideoTrack) {
        if (disposed.get()) return
        withContext(Dispatchers.Main) {
            if (disposed.get()) return@withContext
            val old = lkRemoteVideoTrack
            if (old !== track) {
                runCatching { old?.removeRenderer(lkFirstFrameSink) }
                lkRemoteRenderer?.let { r -> runCatching { old?.removeRenderer(r) } }
                synchronized(rendererLock) {
                    lkBoundRemoteTrack = null
                    lkBoundRemoteRenderer = null
                }
                lkRemoteVideoTrack = track
                runCatching {
                    track.removeRenderer(lkFirstFrameSink)
                    track.addRenderer(lkFirstFrameSink)
                }
            }
            lkRemoteRenderer?.let { r -> initAndBindLiveKitRemoteRenderer(room, r) }
            _remoteVideoAvailable.value = true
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
        if (disposed.get()) return
        if (usesLiveKitSfu) {
            val next = !_usingFrontCamera.value
            _usingFrontCamera.value = next
            runOnMain { runCatching { lkLocalRenderer?.setMirror(next) } }
            scope.launch {
                if (disposed.get()) return@launch
                val room = liveKitRoom ?: return@launch
                val track = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? io.livekit.android.room.track.LocalVideoTrack
                runCatching { track?.switchCamera() }
            }
            return
        }
        val next = !_usingFrontCamera.value
        videoCapturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(isFrontCamera: Boolean) {
                if (disposed.get()) return
                _usingFrontCamera.value = isFrontCamera
                runOnMain { runCatching { localRenderer?.setMirror(isFrontCamera) } }
            }
            override fun onCameraSwitchError(errorDescription: String?) {
                Log.w(tag, "switchCamera failed: $errorDescription")
            }
        })
        if (videoCapturer == null) _usingFrontCamera.value = next
    }

    fun setLocalMediaPaused(paused: Boolean) {
        if (disposed.get()) return
        if (usesLiveKitSfu && allowPublish) {
            scope.launch {
                if (disposed.get()) return@launch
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
        if (disposed.get()) return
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
                if (disposed.get()) return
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
                if (disposed.get()) return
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
        if (disposed.get()) return
        runCatching { webSocket?.send(obj.toString()) }
    }

    private fun handleSignalMessage(raw: String) {
        if (disposed.get()) return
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
                if (disposed.get()) return
                MokWebRtcDiagnostics.logState("$tag/p2p", "iceConnection", s?.name ?: "null")
                when (s) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> {
                        _connectionError.value = null
                        _connState.value = HallLiveConnState.LIVE
                        createdPc?.getStats { report ->
                            if (disposed.get()) return@getStats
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
                if (disposed.get()) return
                val extra = if (s == PeerConnection.IceGatheringState.COMPLETE) "candidates=(${counter.snapshot()})" else ""
                MokWebRtcDiagnostics.logState("$tag/p2p", "iceGathering", s?.name ?: "null", extra)
            }
            override fun onIceCandidate(c: IceCandidate?) {
                if (disposed.get() || c == null) return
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
                if (disposed.get() || isHost) return
                stream?.videoTracks?.firstOrNull()?.let { vt ->
                    remoteVideoTrack = vt
                    _remoteVideoAvailable.value = true
                    runOnMain {
                        if (!disposed.get()) remoteRenderer?.let { vt.addSink(it) }
                    }
                }
            }
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(dc: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                if (disposed.get() || isHost) return
                (receiver?.track() as? VideoTrack)?.let { vt ->
                    remoteVideoTrack = vt
                    _remoteVideoAvailable.value = true
                    runOnMain {
                        if (!disposed.get()) remoteRenderer?.let { vt.addSink(it) }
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
        release("SERVER_END")
    }

    /**
     * Pauses local capture and releases audio focus when the Activity enters background (ON_PAUSE/ON_STOP)
     * without permanently tearing down the LiveKit room (so system permission dialogs do not kick users out).
     */
    fun pauseForLifecycle(reason: String) {
        if (disposed.get()) return
        if (!lifecyclePaused.compareAndSet(false, true)) return
        MokWebRtcDiagnostics.logLiveKit("lifecycle_pause reason=$reason isHost=$isHost")
        if (usesLiveKitSfu && allowPublish) {
            val room = liveKitRoom
            if (room != null) {
                scope.launch {
                    runCatching { (room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack)?.stopCapture() }
                        .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("pause_stop_capture_err=${it.message}") }
                    runCatching { room.localParticipant.setMicrophoneEnabled(false) }
                }
            }
        } else {
            runCatching { localVideoTrack?.setEnabled(false) }
            runCatching { localAudioTrack?.setEnabled(false) }
        }
        resetSystemAudioMode("PAUSE_$reason")
    }

    fun resumeFromLifecycle(hasCamPerm: Boolean, hasMicPerm: Boolean) {
        if (disposed.get()) return
        if (!lifecyclePaused.compareAndSet(true, false)) return
        MokWebRtcDiagnostics.logLiveKit("lifecycle_resume hasCam=$hasCamPerm hasMic=$hasMicPerm")
        if (usesLiveKitSfu) {
            val room = liveKitRoom ?: return
            if (allowPublish && room.state == Room.State.CONNECTED) {
                scope.launch {
                    if (hasCamPerm) {
                        runCatching {
                            val localTr = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
                            if (localTr != null) {
                                localTr.startCapture()
                                withContext(Dispatchers.Main) {
                                    lkLocalVideoTrack = localTr
                                    lkLocalRenderer?.let { initAndBindLiveKitLocalRenderer(room, it) }
                                }
                            } else {
                                publishHostMedia(room)
                            }
                        }.onFailure { MokWebRtcDiagnostics.logLiveKitError("resume_camera_err", it) }
                    }
                    if (hasMicPerm) {
                        runCatching { room.localParticipant.setMicrophoneEnabled(true) }
                    }
                }
            } else if (!allowPublish) {
                scope.launch {
                    refreshRemoteTrackState(room)
                    bindFirstRemoteVideoTrack(room)
                }
            }
        } else {
            runCatching { localVideoTrack?.setEnabled(hasCamPerm) }
            runCatching { localAudioTrack?.setEnabled(hasMicPerm) }
        }
    }

    private fun resetSystemAudioMode(reason: String) {
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (am.mode == AudioManager.MODE_IN_COMMUNICATION || am.mode == AudioManager.MODE_IN_CALL) {
                am.mode = AudioManager.MODE_NORMAL
            }
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(null)
            MokWebRtcDiagnostics.logLiveKit("audio_focus_released reason=$reason")
        }.onFailure { MokWebRtcDiagnostics.logLiveKitWarn("audio_focus_release_err=${it.message}") }
    }

    /**
     * Strict 5-step idempotent teardown:
     * 1. Stop active processes (block callbacks via AtomicBoolean, cancel all jobs/timers/listeners, close WS)
     * 2. Detach VideoTracks & release SurfaceViewRenderers safely on Main Thread (prevent double dispose)
     * 3. Disconnect & release LiveKit Room once each inside separate try/catch guards
     * 4. Release system audio focus / hardware resources (no leaked mic/camera/audio mode)
     * 5. Cancel coroutine scope & log completion
     */
    fun release(reason: String = "LEAVE") {
        val claimed = disposed.compareAndSet(false, true)
        MokWebRtcDiagnostics.logLiveKit("safe_leave reason=$reason atomic_claimed=$claimed")
        if (!claimed) return

        // Step 1: Stop active coroutines, timers, observers, and signaling socket
        MokWebRtcDiagnostics.logState(tag, "lifecycle", "RELEASING")
        connectJob?.cancel()
        connectJob = null
        statsJob?.cancel()
        statsJob = null
        reconnectJob?.cancel()
        reconnectJob = null
        liveKitEventsJob?.cancel()
        liveKitEventsJob = null
        runCatching { webSocket?.close(1000, "closed") }
        webSocket = null

        val lkLocalRSnap: LkSurfaceViewRenderer?
        val lkRemoteRSnap: LkSurfaceViewRenderer?
        val lkLocalRInit: Boolean
        val lkRemoteRInit: Boolean
        val nativeLocalRSnap: SurfaceViewRenderer?
        val nativeRemoteRSnap: SurfaceViewRenderer?
        val nativeLocalRInit: Boolean
        val nativeRemoteRInit: Boolean
        synchronized(rendererLock) {
            lkLocalRSnap = lkLocalRenderer
            lkRemoteRSnap = lkRemoteRenderer
            lkLocalRInit = lkLocalRendererInitialized
            lkRemoteRInit = lkRemoteRendererInitialized
            lkLocalRenderer = null
            lkRemoteRenderer = null
            lkLocalRendererInitialized = false
            lkRemoteRendererInitialized = false
            lkBoundLocalRenderer = null
            lkBoundLocalTrack = null
            lkBoundRemoteRenderer = null
            lkBoundRemoteTrack = null

            nativeLocalRSnap = localRenderer
            nativeRemoteRSnap = remoteRenderer
            nativeLocalRInit = localRendererInitialized
            nativeRemoteRInit = remoteRendererInitialized
            localRenderer = null
            remoteRenderer = null
            localRendererInitialized = false
            remoteRendererInitialized = false
        }
        val roomSnapshot = synchronized(stateLock) {
            val r = liveKitRoom
            liveKitRoom = null
            r
        }
        val lkLocalTrackSnap = lkLocalVideoTrack
        val lkRemoteTrackSnap = lkRemoteVideoTrack
        lkLocalVideoTrack = null
        lkRemoteVideoTrack = null

        val pcSnapshots = peerConnections.values.toList()
        peerConnections.clear()
        val nativeLocalTrackSnap = localVideoTrack
        val nativeRemoteTrackSnap = remoteVideoTrack
        val capturerSnap = videoCapturer
        val stHelperSnap = surfaceTextureHelper
        val localVidSrcSnap = localVideoSource
        val localAudTrackSnap = localAudioTrack
        val localAudSrcSnap = localAudioSource
        val factorySnap = factory
        val admSnap = audioDeviceModule
        val eglSnap = eglBase
        localVideoTrack = null
        remoteVideoTrack = null
        videoCapturer = null
        surfaceTextureHelper = null
        localVideoSource = null
        localAudioTrack = null
        localAudioSource = null
        factory = null
        audioDeviceModule = null
        eglBase = null

        _remoteVideoAvailable.value = false
        _hasRemoteAudioTrack.value = false
        _firstFrameRendered.value = false

        runOnMain {
            // Step 2: Detach VideoTracks & release renderers safely on Main Thread
            runCatching { lkRemoteTrackSnap?.removeRenderer(lkFirstFrameSink) }
            runCatching { lkRemoteRSnap?.let { lkRemoteTrackSnap?.removeRenderer(it) } }
            runCatching { lkLocalRSnap?.let { lkLocalTrackSnap?.removeRenderer(it) } }
            if (lkLocalRInit && claimRendererRelease(lkLocalRSnap)) {
                runCatching { lkLocalRSnap?.release() }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("release_local_renderer_err=${it.message}") }
            }
            if (lkRemoteRInit && claimRendererRelease(lkRemoteRSnap)) {
                runCatching { lkRemoteRSnap?.release() }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("release_remote_renderer_err=${it.message}") }
            }
            runCatching { (lkLocalTrackSnap as? LocalVideoTrack)?.stopCapture() }

            // Step 3: Disconnect & release LiveKit Room once each in protected try/catch blocks
            if (roomSnapshot != null) {
                if (roomDisconnected.compareAndSet(false, true)) {
                    runCatching { roomSnapshot.disconnect() }
                        .onFailure { MokWebRtcDiagnostics.logLiveKitError("room_disconnect_err", it) }
                }
                if (roomReleased.compareAndSet(false, true)) {
                    runCatching { roomSnapshot.release() }
                        .onFailure { MokWebRtcDiagnostics.logLiveKitError("room_release_err", it) }
                }
            }

            // P2P fallback cleanup in strict order
            runCatching { nativeLocalRSnap?.let { nativeLocalTrackSnap?.removeSink(it) } }
            runCatching { nativeRemoteRSnap?.let { nativeRemoteTrackSnap?.removeSink(it) } }
            if (nativeLocalRInit && claimRendererRelease(nativeLocalRSnap)) runCatching { nativeLocalRSnap?.release() }
            if (nativeRemoteRInit && claimRendererRelease(nativeRemoteRSnap)) runCatching { nativeRemoteRSnap?.release() }
            pcSnapshots.forEach { runCatching { it.close() }; runCatching { it.dispose() } }
            runCatching { capturerSnap?.stopCapture() }
            runCatching { capturerSnap?.dispose() }
            runCatching { stHelperSnap?.dispose() }
            runCatching { nativeLocalTrackSnap?.dispose() }
            runCatching { localVidSrcSnap?.dispose() }
            runCatching { localAudTrackSnap?.dispose() }
            runCatching { localAudSrcSnap?.dispose() }
            runCatching { factorySnap?.dispose() }
            runCatching { admSnap?.release() }
            runCatching { eglSnap?.release() }

            // Step 4: Clean system AudioManager focus / mode once
            if (audioFocusCleaned.compareAndSet(false, true)) {
                resetSystemAudioMode("TEARDOWN_$reason")
            }

            MokWebRtcDiagnostics.logState(tag, "lifecycle", "RELEASED")
            MokWebRtcDiagnostics.logLiveKit("teardown_complete reason=$reason")
        }
        scope.cancel()
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(p0: String?) {}
    }
}
