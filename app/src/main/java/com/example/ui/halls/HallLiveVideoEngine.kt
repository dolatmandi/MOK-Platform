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
import com.example.video.MokRtcErrorKind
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
import kotlinx.coroutines.TimeoutCancellationException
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
import java.util.concurrent.atomic.AtomicInteger

enum class HallLiveConnState(val labelFa: String) {
    IDLE("آماده"),
    CONNECTING("در حال اتصال..."),
    LIVE("در حال پخش زنده"),
    PAUSED("متوقف موقت"),
    RECONNECTING("در حال بازیابی اتصال..."),
    DISCONNECTED("قطع شده"),
    ENDED("پخش زنده پایان یافت"),
    ERROR("خطا در اتصال")
}

private class OwnedLiveKitRoom(val room: Room) {
    val disconnected = AtomicBoolean(false)
    val released = AtomicBoolean(false)

    fun disconnectOnce(onError: (Throwable) -> Unit) {
        if (disconnected.compareAndSet(false, true)) {
            runCatching { room.disconnect() }.onFailure(onError)
        }
    }

    fun releaseOnce(onError: (Throwable) -> Unit) {
        if (released.compareAndSet(false, true)) {
            runCatching { room.release() }.onFailure(onError)
        }
    }
}

/**
 * LiveKit SFU Broadcaster & Viewer Engine for MOK Live Halls 2.0.
 *
 * - Primary (strict): Official **LiveKit Android SDK (`io.livekit:livekit-android`)**
 *   when backend returns a valid `LIVEKIT_SFU` payload (`sfuMode`, `ws://`/`wss://` `sfuUrl`,
 *   `sfuToken`, and `sfuRoomName`).
 *   Broadcasters publish camera/microphone strictly according to `canPublish` and `canPublishSources`.
 *   Viewers never initialize or publish local camera/microphone media and subscribe when `canSubscribe` is true.
 * - Invalid/missing SFU config: Never falls back silently to legacy P2P WebRTC over `/ws/hall-live`.
 *   Transitions directly to [HallLiveConnState.ERROR] with the exact reason in [connectionError].
 * - Control plane (LiveKit mode only): single synchronized `/ws/hall-live` socket handles comments,
 *   deletions, floating hearts, status changes, and deduplicated viewer counts.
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
    companion object {
        private val engineSeq = AtomicInteger(0)
        private const val MAX_SIGNALING_RECONNECT_ATTEMPTS = 8
    }

    val engineId: String =
        "eng_${engineSeq.incrementAndGet()}_${Integer.toHexString(System.identityHashCode(this))}"
    private val roleLabel: String = if (isHost) "host" else "viewer"
    private val connectionAttemptSeq = AtomicInteger(0)
    @Volatile private var currentAttemptId: Int = 0

    private val tag = "HallLiveEngine"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)
    private val disposed = AtomicBoolean(false)
    private val audioFocusCleaned = AtomicBoolean(false)
    private val firstFrameLogged = AtomicBoolean(false)
    private val lifecyclePaused = AtomicBoolean(false)
    private val publishInFlight = AtomicBoolean(false)
    private var connectJob: Job? = null
    private var statsJob: Job? = null
    private val stateLock = Any()

    val sfuValidation: HallSfuConfigValidation = sfuInfo.validateForLiveKit()
    val usesLiveKitSfu: Boolean = sfuValidation is HallSfuConfigValidation.Valid

    val allowPublish: Boolean = isHost && sfuInfo.canPublish
    val allowPublishCamera: Boolean = isHost && sfuInfo.canPublishCamera
    val allowPublishMic: Boolean = isHost && sfuInfo.canPublishMicrophone
    val canSubscribeMedia: Boolean = sfuInfo.canSubscribe
    val canPublishDataFlag: Boolean = sfuInfo.canPublishData

    private fun diagCtx(attemptId: Int = currentAttemptId): String =
        "engineId=$engineId hallId=$hallId liveId=$liveId role=$roleLabel attempt=$attemptId"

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
    @Volatile private var activeOwnedRoom: OwnedLiveKitRoom? = null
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
    @Volatile private var lkFirstFrameSinkTrack: LkVideoTrack? = null

    private fun claimRendererRelease(renderer: Any?): Boolean {
        if (renderer == null) return false
        return synchronized(rendererLock) { releasedRenderers.add(renderer) }
    }

    private fun isRendererReleased(renderer: Any?): Boolean {
        if (renderer == null) return true
        return synchronized(rendererLock) { releasedRenderers.contains(renderer) }
    }

    private fun attachFirstFrameSinkLocked(track: LkVideoTrack) {
        val prev = synchronized(rendererLock) {
            if (lkFirstFrameSinkTrack === track) return
            val old = lkFirstFrameSinkTrack
            lkFirstFrameSinkTrack = track
            old
        }
        prev?.let { runCatching { it.removeRenderer(lkFirstFrameSink) } }
        runCatching {
            track.removeRenderer(lkFirstFrameSink)
            track.addRenderer(lkFirstFrameSink)
        }
    }

    private fun detachFirstFrameSink(track: LkVideoTrack?) {
        val target = synchronized(rendererLock) {
            val current = lkFirstFrameSinkTrack
            if (track == null || current === track) {
                lkFirstFrameSinkTrack = null
                current
            } else {
                track
            }
        }
        target?.let { runCatching { it.removeRenderer(lkFirstFrameSink) } }
    }

    private val lkFirstFrameSink = LkVideoSink { frame: LkVideoFrame ->
        if (!disposed.get() && firstFrameLogged.compareAndSet(false, true)) {
            _firstFrameRendered.value = true
            MokWebRtcDiagnostics.logState(
                tag,
                "firstFrameRendered",
                "OK",
                "${diagCtx()} w=${frame.rotatedWidth} h=${frame.rotatedHeight}"
            )
        }
    }

    // ── Legacy WebRTC P2P State (kept for binary/reference safety; never entered on invalid LiveKit config) ──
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

    private val wsLock = Any()
    private val wsGeneration = AtomicInteger(0)
    private var webSocket: WebSocket? = null
    private var wsOpenOrConnecting: Boolean = false
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0
    private var myClientId = ""

    private var localRendererInitialized = false
    private var remoteRendererInitialized = false

    @Volatile private var hasLiveKitConnectedOnce: Boolean = false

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
        if (disposed.get() || !canSubscribeMedia) return
        val shouldInit = synchronized(rendererLock) {
            if (lkRemoteRenderer !== renderer || releasedRenderers.contains(renderer)) return
            !lkRemoteRendererInitialized
        }
        runCatching {
            if (shouldInit) {
                MokWebRtcDiagnostics.logLiveKit("renderer_remote_init_start ${diagCtx()}")
                room.initVideoRenderer(renderer)
                renderer.setScalingType(LkRendererCommon.ScalingType.SCALE_ASPECT_FILL)
                renderer.setEnableHardwareScaler(true)
                synchronized(rendererLock) {
                    if (lkRemoteRenderer === renderer) lkRemoteRendererInitialized = true
                }
                MokWebRtcDiagnostics.logLiveKit("renderer_remote_init_done ${diagCtx()}")
            }
            val stillCurrent = synchronized(rendererLock) {
                lkRemoteRenderer === renderer && !disposed.get() && !releasedRenderers.contains(renderer)
            }
            if (!stillCurrent) return
            // Recover an active remote video track if the view mounted after TrackSubscribed fired.
            val activeTrack = lkRemoteVideoTrack ?: findFirstRemoteVideoTrack(room)?.also { found ->
                lkRemoteVideoTrack = found
                attachFirstFrameSinkLocked(found)
                _remoteVideoAvailable.value = true
                MokWebRtcDiagnostics.logLiveKit("remote_video_recovered_from_room ${diagCtx()}")
            }
            if (activeTrack != null) {
                val (alreadyBound, prevTrack) = synchronized(rendererLock) {
                    (lkBoundRemoteRenderer === renderer && lkBoundRemoteTrack === activeTrack) to lkBoundRemoteTrack
                }
                if (!alreadyBound) {
                    if (prevTrack != null && prevTrack !== activeTrack) {
                        runCatching { prevTrack.removeRenderer(renderer) }
                    }
                    runCatching { activeTrack.removeRenderer(renderer) }
                    activeTrack.addRenderer(renderer)
                    synchronized(rendererLock) {
                        if (lkRemoteRenderer === renderer && !releasedRenderers.contains(renderer)) {
                            lkBoundRemoteRenderer = renderer
                            lkBoundRemoteTrack = activeTrack
                        }
                    }
                    MokWebRtcDiagnostics.logState(tag, "remoteRenderer", "BOUND", diagCtx())
                    MokWebRtcDiagnostics.logLiveKit("renderer_remote_attached ${diagCtx()}")
                }
            }
        }.onFailure { MokWebRtcDiagnostics.logLiveKitError("renderer_remote_attach_error ${diagCtx()}", it) }
    }

    private fun findFirstRemoteVideoTrack(room: Room): LkVideoTrack? {
        if (!canSubscribeMedia) return null
        return room.remoteParticipants.values
            .asSequence()
            .filterIsInstance<RemoteParticipant>()
            .flatMap { it.videoTrackPublications.asSequence() }
            .firstOrNull { (pub, tr) -> !pub.muted && tr is LkVideoTrack }
            ?.second as? LkVideoTrack
    }

    fun ensureLiveKitLocalRendererBound(renderer: LkSurfaceViewRenderer) {
        if (disposed.get() || !allowPublishCamera) return
        if (synchronized(rendererLock) { lkLocalRenderer !== renderer }) {
            attachLiveKitLocalRenderer(renderer)
            return
        }
        val room = activeOwnedRoom?.room ?: return
        runOnMain { initAndBindLiveKitLocalRenderer(room, renderer) }
    }

    fun ensureLiveKitRemoteRendererBound(renderer: LkSurfaceViewRenderer) {
        if (disposed.get() || !canSubscribeMedia) return
        if (synchronized(rendererLock) { lkRemoteRenderer !== renderer }) {
            attachLiveKitRemoteRenderer(renderer)
            return
        }
        val room = activeOwnedRoom?.room ?: return
        runOnMain { initAndBindLiveKitRemoteRenderer(room, renderer) }
    }

    fun ensureNativeLocalRendererBound(renderer: SurfaceViewRenderer) {
        if (disposed.get() || !usesLiveKitSfu) return
        if (synchronized(rendererLock) { localRenderer !== renderer }) {
            attachLocalRenderer(renderer)
            return
        }
        runOnMain {
            if (disposed.get() || isRendererReleased(renderer)) return@runOnMain
            runCatching {
                localVideoTrack?.let { tr ->
                    tr.removeSink(renderer)
                    tr.addSink(renderer)
                }
            }
        }
    }

    fun ensureNativeRemoteRendererBound(renderer: SurfaceViewRenderer) {
        if (disposed.get() || !usesLiveKitSfu) return
        if (synchronized(rendererLock) { remoteRenderer !== renderer }) {
            attachRemoteRenderer(renderer)
            return
        }
        runOnMain {
            if (disposed.get() || isRendererReleased(renderer)) return@runOnMain
            runCatching {
                remoteVideoTrack?.let { tr ->
                    tr.removeSink(renderer)
                    tr.addSink(renderer)
                }
            }
        }
    }

    fun attachLiveKitLocalRenderer(renderer: LkSurfaceViewRenderer) {
        if (disposed.get() || !allowPublishCamera) return
        if (isRendererReleased(renderer)) {
            MokWebRtcDiagnostics.logLiveKitWarn("renderer_local_attach_ignored_released ${diagCtx()}")
            return
        }
        val oldToRelease: Pair<LkSurfaceViewRenderer, LkVideoTrack?>?
        synchronized(rendererLock) {
            if (lkLocalRenderer !== renderer) {
                val prev = lkLocalRenderer
                val prevInit = lkLocalRendererInitialized
                val prevTrack = lkBoundLocalTrack ?: lkLocalVideoTrack
                lkLocalRenderer = renderer
                lkLocalRendererInitialized = false
                if (lkBoundLocalRenderer === prev) {
                    lkBoundLocalRenderer = null
                    lkBoundLocalTrack = null
                }
                oldToRelease = if (prev != null && prevInit) (prev to prevTrack) else null
            } else {
                oldToRelease = null
            }
        }
        oldToRelease?.let { (old, oldTrack) ->
            runOnMain {
                runCatching { oldTrack?.removeRenderer(old) }
                if (claimRendererRelease(old)) {
                    runCatching { old.release() }
                        .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("renderer_local_old_release_err=${it.message} ${diagCtx()}") }
                }
            }
        }
        val room = activeOwnedRoom?.room ?: return
        runOnMain { initAndBindLiveKitLocalRenderer(room, renderer) }
    }

    fun detachLiveKitLocalRenderer(renderer: LkSurfaceViewRenderer) {
        val (shouldRelease, boundTrack) = synchronized(rendererLock) {
            val init = lkLocalRenderer === renderer && lkLocalRendererInitialized
            val track = lkBoundLocalTrack ?: lkLocalVideoTrack
            if (lkBoundLocalRenderer === renderer) {
                lkBoundLocalRenderer = null
                lkBoundLocalTrack = null
            }
            if (lkLocalRenderer === renderer) {
                lkLocalRenderer = null
                lkLocalRendererInitialized = false
            }
            init to track
        }
        runOnMain {
            runCatching { boundTrack?.removeRenderer(renderer) }
            if (shouldRelease && claimRendererRelease(renderer)) {
                runCatching { renderer.release() }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("renderer_local_release_err=${it.message} ${diagCtx()}") }
                MokWebRtcDiagnostics.logLiveKit("renderer_local_released ${diagCtx()}")
            }
        }
    }

    fun attachLiveKitRemoteRenderer(renderer: LkSurfaceViewRenderer) {
        if (disposed.get() || !canSubscribeMedia) return
        if (isRendererReleased(renderer)) {
            MokWebRtcDiagnostics.logLiveKitWarn("renderer_remote_attach_ignored_released ${diagCtx()}")
            return
        }
        val oldToRelease: Pair<LkSurfaceViewRenderer, LkVideoTrack?>?
        synchronized(rendererLock) {
            if (lkRemoteRenderer !== renderer) {
                val prev = lkRemoteRenderer
                val prevInit = lkRemoteRendererInitialized
                val prevTrack = lkBoundRemoteTrack ?: lkRemoteVideoTrack
                lkRemoteRenderer = renderer
                lkRemoteRendererInitialized = false
                if (lkBoundRemoteRenderer === prev) {
                    lkBoundRemoteRenderer = null
                    lkBoundRemoteTrack = null
                }
                oldToRelease = if (prev != null && prevInit) (prev to prevTrack) else null
            } else {
                oldToRelease = null
            }
        }
        oldToRelease?.let { (old, oldTrack) ->
            runOnMain {
                runCatching { oldTrack?.removeRenderer(old) }
                if (claimRendererRelease(old)) {
                    runCatching { old.release() }
                        .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("renderer_remote_old_release_err=${it.message} ${diagCtx()}") }
                }
            }
        }
        val room = activeOwnedRoom?.room ?: return
        runOnMain { initAndBindLiveKitRemoteRenderer(room, renderer) }
    }

    fun detachLiveKitRemoteRenderer(renderer: LkSurfaceViewRenderer) {
        val (shouldRelease, boundTrack) = synchronized(rendererLock) {
            val init = lkRemoteRenderer === renderer && lkRemoteRendererInitialized
            val track = lkBoundRemoteTrack ?: lkRemoteVideoTrack
            if (lkBoundRemoteRenderer === renderer) {
                lkBoundRemoteRenderer = null
                lkBoundRemoteTrack = null
            }
            if (lkRemoteRenderer === renderer) {
                lkRemoteRenderer = null
                lkRemoteRendererInitialized = false
            }
            init to track
        }
        runOnMain {
            runCatching { boundTrack?.removeRenderer(renderer) }
            if (shouldRelease && claimRendererRelease(renderer)) {
                runCatching { renderer.release() }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("renderer_remote_release_err=${it.message} ${diagCtx()}") }
                MokWebRtcDiagnostics.logLiveKit("renderer_remote_released ${diagCtx()}")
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
        if (disposed.get()) {
            MokWebRtcDiagnostics.logLiveKitWarn("start_ignored_disposed ${diagCtx()}")
            return
        }
        if (!started.compareAndSet(false, true)) {
            MokWebRtcDiagnostics.logLiveKitWarn("start_ignored_duplicate ${diagCtx()}")
            return
        }
        val attemptId = connectionAttemptSeq.incrementAndGet()
        currentAttemptId = attemptId
        MokWebRtcDiagnostics.logLiveKit(
            "engine_start ${diagCtx(attemptId)} sfuMode=${sfuInfo.sfuMode.ifBlank { "<missing>" }} " +
                "usesLiveKitSfu=$usesLiveKitSfu canPublish=${sfuInfo.canPublish} " +
                "allowPublish=$allowPublish allowCam=$allowPublishCamera allowMic=$allowPublishMic " +
                "canSubscribe=$canSubscribeMedia canPublishData=$canPublishDataFlag " +
                "sources=${sfuInfo.canPublishSources} hasToken=${sfuInfo.sfuToken.isNotBlank()} " +
                "room=${sfuInfo.sfuRoomName.ifBlank { "<missing>" }}"
        )

        val validation = sfuValidation
        if (validation is HallSfuConfigValidation.Invalid) {
            MokWebRtcDiagnostics.logLiveKitError(
                "invalid_sfu_config_abort ${diagCtx(attemptId)} code=${validation.code.name} reason=${validation.diagnosticReason}"
            )
            _connectionError.value = validation.userMessageFa
            _connState.value = HallLiveConnState.ERROR
            return
        }

        connectSignaling(attemptId)
        startLiveKitSfu(attemptId)
    }

    /**
     * Updates an existing Host engine when runtime CAMERA/RECORD_AUDIO permissions change,
     * avoiding engine recreation and duplicate signaling connections.
     */
    fun onMediaPermissionsUpdated(hasCamPerm: Boolean, hasMicPerm: Boolean) {
        if (disposed.get() || !usesLiveKitSfu || !allowPublish) return
        val owned = activeOwnedRoom ?: return
        if (owned.room.state != Room.State.CONNECTED) {
            MokWebRtcDiagnostics.logLiveKit(
                "permissions_updated_waiting_room ${diagCtx()} hasCam=$hasCamPerm hasMic=$hasMicPerm roomState=${owned.room.state.name}"
            )
            return
        }
        if (lifecyclePaused.get()) return
        if (hasCamPerm || hasMicPerm) {
            scope.launch {
                if (disposed.get() || activeOwnedRoom !== owned) return@launch
                MokWebRtcDiagnostics.logLiveKit(
                    "permissions_updated_publish ${diagCtx()} hasCam=$hasCamPerm hasMic=$hasMicPerm"
                )
                publishHostMedia(owned.room, hasCamPermOverride = hasCamPerm, hasMicPermOverride = hasMicPerm)
            }
        }
    }

    private fun startLiveKitSfu(attemptId: Int) {
        if (disposed.get()) return
        _connectionError.value = null
        _connState.value = HallLiveConnState.CONNECTING
        connectJob?.cancel()
        connectJob = scope.launch {
            var createdOwned: OwnedLiveKitRoom? = null
            try {
                val sfuUrl = sfuInfo.sfuUrl.trim()
                val sfuToken = sfuInfo.sfuToken.trim()
                MokWebRtcDiagnostics.logLiveKit(
                    "prepare_connect ${diagCtx(attemptId)} " +
                        "sfuMode=${sfuInfo.sfuMode} canPublish=${sfuInfo.canPublish} " +
                        "allowPublish=$allowPublish allowCam=$allowPublishCamera allowMic=$allowPublishMic " +
                        "canSubscribe=$canSubscribeMedia canPublishData=$canPublishDataFlag " +
                        "hasToken=${sfuToken.isNotBlank()} url=${MokWebRtcDiagnostics.sanitizeEndpointHost(sfuUrl)}"
                )

                val validation = sfuInfo.validateForLiveKit()
                if (validation is HallSfuConfigValidation.Invalid) {
                    MokWebRtcDiagnostics.logFailure(tag, "livekit.precheck", null, "${diagCtx(attemptId)} ${validation.diagnosticReason}")
                    if (!disposed.get()) {
                        _connectionError.value = validation.userMessageFa
                        _connState.value = HallLiveConnState.ERROR
                    }
                    return@launch
                }

                // Viewers and non-camera hosts never scan camera hardware.
                val resolvedStartPosition = if (allowPublishCamera) {
                    resolveInitialCameraPosition()
                } else {
                    CameraPosition.BACK
                }
                if (disposed.get()) return@launch

                // Create Room on Main Thread so internal AudioSwitchHandler, BroadcastReceivers, and EGL bind cleanly.
                val room = withContext(Dispatchers.Main) {
                    if (disposed.get()) return@withContext null
                    try {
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
                    } catch (t: Throwable) {
                        if (t is CancellationException) throw t
                        MokWebRtcDiagnostics.logFailure(tag, "livekit.create", t, diagCtx(attemptId))
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                            _connectionError.value = "راه‌اندازی موتور پخش زنده (LiveKit) ناموفق بود: ${t.message ?: t.javaClass.simpleName}"
                            _connState.value = HallLiveConnState.ERROR
                        }
                        null
                    }
                } ?: return@launch

                val owned = OwnedLiveKitRoom(room)
                createdOwned = owned

                val previousOwned: OwnedLiveKitRoom?
                val assigned = synchronized(stateLock) {
                    if (disposed.get()) {
                        previousOwned = null
                        false
                    } else {
                        previousOwned = activeOwnedRoom
                        activeOwnedRoom = owned
                        true
                    }
                }
                if (!assigned) {
                    runOnMain {
                        owned.releaseOnce { MokWebRtcDiagnostics.logLiveKitError("room_release_unassigned_err ${diagCtx(attemptId)}", it) }
                    }
                    return@launch
                }
                if (previousOwned != null && previousOwned !== owned) {
                    runOnMain {
                        previousOwned.disconnectOnce { MokWebRtcDiagnostics.logLiveKitError("prev_room_disconnect_err ${diagCtx(attemptId)}", it) }
                        previousOwned.releaseOnce { MokWebRtcDiagnostics.logLiveKitError("prev_room_release_err ${diagCtx(attemptId)}", it) }
                    }
                }

                observeLiveKitEvents(owned, attemptId)

                MokWebRtcDiagnostics.logConnectStart(
                    component = "$tag/$engineId",
                    mode = "LIVEKIT_SFU",
                    sfuUrl = sfuUrl,
                    iceConfigSource = sfuInfo.iceConfigSource,
                    iceTransportPolicy = sfuInfo.iceTransportPolicy,
                    turnConfigured = sfuInfo.turnConfigured,
                    turnExpiresAtSec = sfuInfo.turnExpiresAt,
                    iceServers = sfuInfo.iceServers
                )

                val connectOptions = MokLiveKitConfigHelper.buildLiveKitConnectOptions(
                    autoSubscribe = canSubscribeMedia,
                    iceServers = sfuInfo.iceServers,
                    iceConfigSource = sfuInfo.iceConfigSource,
                    iceTransportPolicy = sfuInfo.iceTransportPolicy
                )

                MokWebRtcDiagnostics.logLiveKit("livekit_connecting ${diagCtx(attemptId)} autoSubscribe=$canSubscribeMedia")
                withTimeout(MokLiveKitConfigHelper.DEFAULT_CONNECT_TIMEOUT_MS) {
                    withContext(Dispatchers.Main) {
                        if (disposed.get() || activeOwnedRoom !== owned) return@withContext
                        if (allowPublishCamera) {
                            lkLocalRenderer?.let { initAndBindLiveKitLocalRenderer(room, it) }
                        }
                        if (canSubscribeMedia) {
                            lkRemoteRenderer?.let { initAndBindLiveKitRemoteRenderer(room, it) }
                        }
                        room.connect(
                            url = sfuUrl,
                            token = sfuToken,
                            options = connectOptions
                        )
                    }
                }

                if (disposed.get() || activeOwnedRoom !== owned) {
                    runOnMain {
                        owned.disconnectOnce { MokWebRtcDiagnostics.logLiveKitError("stale_room_disconnect_err ${diagCtx(attemptId)}", it) }
                        owned.releaseOnce { MokWebRtcDiagnostics.logLiveKitError("stale_room_release_err ${diagCtx(attemptId)}", it) }
                    }
                    return@launch
                }

                if (room.state != Room.State.CONNECTED) {
                    MokWebRtcDiagnostics.logFailure(
                        tag,
                        "livekit.connect.state_verify",
                        null,
                        "${diagCtx(attemptId)} roomState=${room.state.name}"
                    )
                    if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                        _connectionError.value = "اتصال به اتاق پخش زنده تکمیل نشد (وضعیت: ${room.state.name})."
                        _connState.value = HallLiveConnState.ERROR
                    }
                    return@launch
                }

                hasLiveKitConnectedOnce = true
                MokWebRtcDiagnostics.logLiveKit("livekit_connected ${diagCtx(attemptId)} roomState=${room.state.name}")

                if (allowPublish) {
                    publishHostMedia(room)
                } else {
                    // Strictly one-way: viewers NEVER initialize or publish camera/microphone media.
                    if (canSubscribeMedia) {
                        refreshRemoteTrackState(room)
                        bindFirstRemoteVideoTrack(room)
                    } else {
                        MokWebRtcDiagnostics.logLiveKitWarn("viewer_subscribe_disabled ${diagCtx(attemptId)}")
                    }
                }
                if (disposed.get() || activeOwnedRoom !== owned) return@launch
                _connectionError.value = null
                _connState.value = HallLiveConnState.LIVE
                MokWebRtcDiagnostics.logState(tag, "livekit", "LIVE", diagCtx(attemptId))
                scheduleLiveKitIceStatsLog(room)
            } catch (te: TimeoutCancellationException) {
                MokWebRtcDiagnostics.logFailure(tag, "livekit.connect.timeout", te, diagCtx(attemptId))
                if (!disposed.get() && _connState.value != HallLiveConnState.ENDED) {
                    _connectionError.value = MokRtcErrorKind.TIMEOUT.userMessageFa
                    _connState.value = HallLiveConnState.ERROR
                }
                createdOwned?.let { owned ->
                    runOnMain {
                        owned.disconnectOnce {}
                        owned.releaseOnce {}
                    }
                    synchronized(stateLock) {
                        if (activeOwnedRoom === owned) activeOwnedRoom = null
                    }
                }
            } catch (ce: CancellationException) {
                MokWebRtcDiagnostics.logLiveKit("livekit_connect_cancelled ${diagCtx(attemptId)} disposed=${disposed.get()}")
                throw ce
            } catch (err: Throwable) {
                if (disposed.get()) return@launch
                val kind = MokWebRtcDiagnostics.classifyError(err)
                MokWebRtcDiagnostics.logFailure(tag, "livekit.connect", err, diagCtx(attemptId))
                if (_connState.value != HallLiveConnState.ENDED) {
                    _connectionError.value = kind.userMessageFa
                    _connState.value = HallLiveConnState.ERROR
                }
                createdOwned?.let { owned ->
                    runOnMain {
                        owned.disconnectOnce {}
                        owned.releaseOnce {}
                    }
                    synchronized(stateLock) {
                        if (activeOwnedRoom === owned) activeOwnedRoom = null
                    }
                }
            }
        }
    }

    private suspend fun publishHostMedia(
        room: Room,
        hasCamPermOverride: Boolean? = null,
        hasMicPermOverride: Boolean? = null
    ) {
        if (disposed.get() || lifecyclePaused.get()) return
        if (!allowPublish) {
            MokWebRtcDiagnostics.logLiveKitWarn("publish_denied_by_permission ${diagCtx()}")
            return
        }
        if (room.state != Room.State.CONNECTED) {
            MokWebRtcDiagnostics.logLiveKitWarn("publish_skipped ${diagCtx()} roomState=${room.state.name}")
            return
        }
        if (!publishInFlight.compareAndSet(false, true)) {
            MokWebRtcDiagnostics.logLiveKit("publish_already_in_flight ${diagCtx()}")
            return
        }
        try {
            val hasCamPerm = hasCamPermOverride ?: (
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                )
            val hasMicPerm = hasMicPermOverride ?: (
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                )

            if (allowPublishMic) {
                val existingMic = room.localParticipant.getTrackPublication(Track.Source.MICROPHONE)?.track
                if (hasMicPerm && existingMic == null) {
                    runCatching {
                        val micOk = room.localParticipant.setMicrophoneEnabled(true)
                        MokWebRtcDiagnostics.logLiveKit("local_mic_enabled=$micOk ${diagCtx()}")
                    }.onFailure { err ->
                        MokWebRtcDiagnostics.logLiveKitError("local_mic_enable_failed ${diagCtx()}", err)
                    }
                } else if (!hasMicPerm) {
                    MokWebRtcDiagnostics.logLiveKitWarn("local_mic_permission_missing ${diagCtx()}")
                }
            } else {
                MokWebRtcDiagnostics.logLiveKit("local_mic_not_allowed_by_sources ${diagCtx()}")
            }

            if (!allowPublishCamera) {
                MokWebRtcDiagnostics.logLiveKit("local_camera_not_allowed_by_sources ${diagCtx()}")
                return
            }

            if (!hasCamPerm) {
                MokWebRtcDiagnostics.logLiveKitError("local_video_permission_missing ${diagCtx()}")
                _cameraNotice.value = "دسترسی دوربین فعال نیست؛ امکان پخش تصویر وجود ندارد."
                return
            }

            val existingCam = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LkVideoTrack
            if (existingCam != null) {
                withContext(Dispatchers.Main) {
                    if (disposed.get()) return@withContext
                    lkLocalVideoTrack = existingCam
                    lkLocalRenderer?.let { r -> initAndBindLiveKitLocalRenderer(room, r) }
                    _cameraNotice.value = null
                }
                return
            }

            var publishedTrack: LkVideoTrack? = null
            for (attempt in 1..2) {
                if (disposed.get() || lifecyclePaused.get()) return
                runCatching {
                    val camOk = room.localParticipant.setCameraEnabled(true)
                    MokWebRtcDiagnostics.logLiveKit("local_camera_enable_attempt=$attempt result=$camOk ${diagCtx()}")
                }.onFailure { err ->
                    MokWebRtcDiagnostics.logLiveKitError("local_camera_enable_failed attempt=$attempt ${diagCtx()}", err)
                    if (attempt == 2) {
                        _cameraNotice.value = "راه‌اندازی دوربین با خطا مواجه شد: ${err.message ?: "خطای ناشناخته"}"
                    }
                }
                val pub = room.localParticipant.getTrackPublication(Track.Source.CAMERA)
                val tr = pub?.track as? LkVideoTrack
                if (tr != null) {
                    publishedTrack = tr
                    MokWebRtcDiagnostics.logLiveKit(
                        "local_video_published sid=${pub.sid} enabled=${tr.enabled} muted=${pub.muted} ${diagCtx()}"
                    )
                    break
                }
                if (attempt == 1) {
                    MokWebRtcDiagnostics.logLiveKitWarn("local_video_track_missing_retrying ${diagCtx()}")
                    delay(350L)
                }
            }

            if (publishedTrack == null) {
                MokWebRtcDiagnostics.logLiveKitError("local_video_publish_unverified ${diagCtx()}")
                if (_cameraNotice.value == null) {
                    _cameraNotice.value = "انتشار تصویر دوربین تأیید نشد؛ لطفاً دسترسی دوربین را بررسی کنید."
                }
                return
            }

            withContext(Dispatchers.Main) {
                if (disposed.get()) return@withContext
                _cameraNotice.value = null
                lkLocalVideoTrack = publishedTrack
                lkLocalRenderer?.let { r -> initAndBindLiveKitLocalRenderer(room, r) }
                MokWebRtcDiagnostics.logState(tag, "trackPublished", "LOCAL_CAMERA", diagCtx())
            }
        } finally {
            publishInFlight.set(false)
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

    private fun observeLiveKitEvents(owned: OwnedLiveKitRoom, attemptId: Int) {
        val room = owned.room
        liveKitEventsJob?.cancel()
        liveKitEventsJob = scope.launch {
            room.events.collect { event ->
                if (disposed.get() || activeOwnedRoom !== owned) return@collect
                when (event) {
                    is RoomEvent.Connected -> {
                        hasLiveKitConnectedOnce = true
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "CONNECTED", diagCtx(attemptId))
                        MokWebRtcDiagnostics.logLiveKit("ice_state=CONNECTED room_event=Connected ${diagCtx(attemptId)}")
                        if (!allowPublish && canSubscribeMedia) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                        scheduleLiveKitIceStatsLog(room)
                    }
                    is RoomEvent.ParticipantConnected -> {
                        MokWebRtcDiagnostics.logLiveKit(
                            "participant_connected id=${event.participant.identity?.value ?: "unknown"} ${diagCtx(attemptId)}"
                        )
                        if (!allowPublish && canSubscribeMedia) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                    }
                    is RoomEvent.TrackPublished -> {
                        MokWebRtcDiagnostics.logState(
                            tag,
                            "trackPublished",
                            event.publication.kind.name,
                            "${diagCtx(attemptId)} source=${event.publication.source.name}"
                        )
                        MokWebRtcDiagnostics.logLiveKit(
                            "remote_track_published kind=${event.publication.kind.name} " +
                                "source=${event.publication.source.name} subscribed=${event.publication.subscribed} " +
                                "muted=${event.publication.muted} ${diagCtx(attemptId)}"
                        )
                        if (!allowPublish && canSubscribeMedia) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                    }
                    is RoomEvent.TrackPublicationFailed -> {
                        MokWebRtcDiagnostics.logLiveKitError(
                            "local_track_publish_failed kind=${event.track.kind.name} " +
                                "participant=${event.participant.identity?.value ?: "local"} ${diagCtx(attemptId)}"
                        )
                    }
                    is RoomEvent.LocalTrackSubscribed -> {
                        MokWebRtcDiagnostics.logLiveKit(
                            "local_track_subscribed sid=${event.publication.sid} kind=${event.publication.kind.name} ${diagCtx(attemptId)}"
                        )
                    }
                    is RoomEvent.TrackSubscribed -> {
                        MokWebRtcDiagnostics.logState(
                            tag,
                            "trackSubscribed",
                            event.track.kind.name,
                            "${diagCtx(attemptId)} muted=${event.publication.muted}"
                        )
                        if (!canSubscribeMedia) {
                            MokWebRtcDiagnostics.logLiveKitWarn("track_subscribed_ignored_canSubscribe_false ${diagCtx(attemptId)}")
                            return@collect
                        }
                        if (event.track is LkVideoTrack) {
                            MokWebRtcDiagnostics.logLiveKit(
                                "remote_video_subscribed sid=${event.publication.sid} " +
                                    "participant=${event.participant.identity?.value ?: "unknown"} " +
                                    "muted=${event.publication.muted} ${diagCtx(attemptId)}"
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
                            "${diagCtx(attemptId)} sid=${event.sid}"
                        )
                    }
                    is RoomEvent.TrackUnsubscribed -> {
                        MokWebRtcDiagnostics.logState(tag, "trackUnsubscribed", event.track.kind.name, diagCtx(attemptId))
                        MokWebRtcDiagnostics.logLiveKit("remote_track_unsubscribed kind=${event.track.kind.name} ${diagCtx(attemptId)}")
                        val unsubTrack = event.track
                        val shouldDetach = synchronized(rendererLock) {
                            unsubTrack === lkRemoteVideoTrack || unsubTrack === lkBoundRemoteTrack
                        }
                        if (shouldDetach) {
                            val oldTrack = lkRemoteVideoTrack
                            val rendererSnap = synchronized(rendererLock) {
                                val r = lkRemoteRenderer
                                lkBoundRemoteTrack = null
                                lkBoundRemoteRenderer = null
                                r
                            }
                            lkRemoteVideoTrack = null
                            withContext(Dispatchers.Main) {
                                detachFirstFrameSink(oldTrack ?: (unsubTrack as? LkVideoTrack))
                                rendererSnap?.let { r ->
                                    if (!isRendererReleased(r)) {
                                        runCatching { (oldTrack ?: (unsubTrack as? LkVideoTrack))?.removeRenderer(r) }
                                    }
                                }
                            }
                            _remoteVideoAvailable.value = false
                            firstFrameLogged.set(false)
                            _firstFrameRendered.value = false
                        }
                        if (!allowPublish && canSubscribeMedia) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                    }
                    is RoomEvent.TrackMuted,
                    is RoomEvent.TrackUnmuted,
                    is RoomEvent.ParticipantDisconnected -> {
                        if (!allowPublish && canSubscribeMedia) {
                            refreshRemoteTrackState(room)
                            bindFirstRemoteVideoTrack(room)
                        }
                    }
                    is RoomEvent.ConnectionQualityChanged -> {
                        if (event.participant == room.localParticipant) {
                            MokWebRtcDiagnostics.logLiveKit("ice_state=QUALITY_${event.quality.name} ${diagCtx(attemptId)}")
                        }
                    }
                    is RoomEvent.Reconnecting -> {
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "RECONNECTING", diagCtx(attemptId))
                        MokWebRtcDiagnostics.logLiveKit("ice_state=RECONNECTING ${diagCtx(attemptId)}")
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED && _connState.value != HallLiveConnState.ERROR) {
                            _connState.value = HallLiveConnState.RECONNECTING
                        }
                    }
                    is RoomEvent.Disconnected -> {
                        val reasonName = event.reason?.name ?: "unknown"
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "DISCONNECTED", "${diagCtx(attemptId)} reason=$reasonName")
                        MokWebRtcDiagnostics.logLiveKit("ice_state=DISCONNECTED reason=$reasonName ${diagCtx(attemptId)}")
                        val prevTrack = lkRemoteVideoTrack
                        val rendererSnap = synchronized(rendererLock) {
                            val r = lkRemoteRenderer
                            lkBoundRemoteTrack = null
                            lkBoundRemoteRenderer = null
                            r
                        }
                        lkRemoteVideoTrack = null
                        withContext(Dispatchers.Main) {
                            detachFirstFrameSink(prevTrack)
                            rendererSnap?.let { r ->
                                if (!isRendererReleased(r)) {
                                    runCatching { prevTrack?.removeRenderer(r) }
                                }
                            }
                        }
                        _remoteVideoAvailable.value = false
                        _hasRemoteAudioTrack.value = false
                        if (!disposed.get() &&
                            _connState.value != HallLiveConnState.ENDED &&
                            _connState.value != HallLiveConnState.ERROR
                        ) {
                            _connState.value = HallLiveConnState.DISCONNECTED
                        }
                    }
                    is RoomEvent.Reconnected -> {
                        MokWebRtcDiagnostics.logState(tag, "roomEvent", "RECONNECTED", diagCtx(attemptId))
                        MokWebRtcDiagnostics.logLiveKit("ice_state=RECONNECTED roomState=${room.state.name} ${diagCtx(attemptId)}")
                        if (!disposed.get() && _connState.value != HallLiveConnState.ENDED && room.state == Room.State.CONNECTED) {
                            _connectionError.value = null
                            _connState.value = HallLiveConnState.LIVE
                            if (!allowPublish && canSubscribeMedia) {
                                refreshRemoteTrackState(room)
                                bindFirstRemoteVideoTrack(room)
                            }
                            scheduleLiveKitIceStatsLog(room)
                        }
                    }
                    is RoomEvent.FailedToConnect -> {
                        val kind = MokWebRtcDiagnostics.classifyError(event.error)
                        MokWebRtcDiagnostics.logFailure(tag, "roomEvent.FailedToConnect", event.error, diagCtx(attemptId))
                        MokWebRtcDiagnostics.logLiveKit("ice_state=FAILED ${diagCtx(attemptId)}")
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
        if (disposed.get() || !canSubscribeMedia) return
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
        if (disposed.get() || !canSubscribeMedia) return
        val track = findFirstRemoteVideoTrack(room)
        if (track != null) {
            bindRemoteLkTrack(room, track)
        } else {
            val old = lkRemoteVideoTrack
            if (old != null) {
                lkRemoteVideoTrack = null
                val rendererSnap = synchronized(rendererLock) {
                    val r = lkRemoteRenderer
                    lkBoundRemoteTrack = null
                    lkBoundRemoteRenderer = null
                    r
                }
                withContext(Dispatchers.Main) {
                    detachFirstFrameSink(old)
                    rendererSnap?.let { r ->
                        if (!isRendererReleased(r)) runCatching { old.removeRenderer(r) }
                    }
                }
            }
            _remoteVideoAvailable.value = false
        }
    }

    private suspend fun bindRemoteLkTrack(room: Room, track: LkVideoTrack) {
        if (disposed.get() || !canSubscribeMedia) return
        withContext(Dispatchers.Main) {
            if (disposed.get()) return@withContext
            val old = lkRemoteVideoTrack
            if (old !== track) {
                val rendererSnap = synchronized(rendererLock) {
                    val r = lkRemoteRenderer
                    lkBoundRemoteTrack = null
                    lkBoundRemoteRenderer = null
                    r
                }
                detachFirstFrameSink(old)
                rendererSnap?.let { r ->
                    if (!isRendererReleased(r)) runCatching { old?.removeRenderer(r) }
                }
                lkRemoteVideoTrack = track
                attachFirstFrameSinkLocked(track)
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
        if (disposed.get() || !allowPublishCamera) return
        if (usesLiveKitSfu) {
            scope.launch {
                if (disposed.get()) return@launch
                val room = activeOwnedRoom?.room ?: return@launch
                val track = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack ?: return@launch
                runCatching {
                    track.switchCamera()
                    val next = !_usingFrontCamera.value
                    _usingFrontCamera.value = next
                    runOnMain {
                        lkLocalRenderer?.let { r ->
                            if (!isRendererReleased(r)) runCatching { r.setMirror(next) }
                        }
                    }
                    MokWebRtcDiagnostics.logLiveKit("camera_switched front=$next ${diagCtx()}")
                }.onFailure { err ->
                    MokWebRtcDiagnostics.logLiveKitError("camera_switch_failed ${diagCtx()}", err)
                }
            }
            return
        }
    }

    fun setLocalMediaPaused(paused: Boolean) {
        if (disposed.get() || !usesLiveKitSfu || !allowPublish) return
        scope.launch {
            if (disposed.get()) return@launch
            val room = activeOwnedRoom?.room ?: return@launch
            if (allowPublishCamera) {
                runCatching { room.localParticipant.setCameraEnabled(!paused) }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitError("pause_camera_err ${diagCtx()}", it) }
            }
            if (allowPublishMic) {
                runCatching { room.localParticipant.setMicrophoneEnabled(!paused) }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitError("pause_mic_err ${diagCtx()}", it) }
            }
        }
        _connState.value = if (paused) HallLiveConnState.PAUSED else {
            if (activeOwnedRoom?.room?.state == Room.State.CONNECTED) HallLiveConnState.LIVE else _connState.value
        }
    }

    fun sendFloatingHeart(colorIndex: Int = 0) {
        if (disposed.get() || !usesLiveKitSfu) return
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
        val encLive = URLEncoder.encode(liveId, "UTF-8")
        val encHall = URLEncoder.encode(hallId, "UTF-8")
        val encToken = URLEncoder.encode(authToken, "UTF-8")
        return "$wsBase${sfuInfo.signalingPath}?liveId=$encLive&hallId=$encHall&role=$roleLabel&token=$encToken"
    }

    private fun connectSignaling(attemptId: Int = currentAttemptId, forceReplace: Boolean = false) {
        if (disposed.get() || _connState.value == HallLiveConnState.ENDED || !usesLiveKitSfu) {
            return
        }
        val myGen: Int
        val previousWs: WebSocket?
        synchronized(wsLock) {
            if (disposed.get() || _connState.value == HallLiveConnState.ENDED) return
            if (!forceReplace && wsOpenOrConnecting && webSocket != null) {
                MokWebRtcDiagnostics.logLiveKit("ws_connect_skipped_active ${diagCtx(attemptId)} wsGen=${wsGeneration.get()}")
                return
            }
            reconnectJob?.cancel()
            reconnectJob = null
            previousWs = webSocket
            webSocket = null
            wsOpenOrConnecting = true
            myGen = wsGeneration.incrementAndGet()
        }
        if (previousWs != null) {
            MokWebRtcDiagnostics.logLiveKit("ws_close_previous ${diagCtx(attemptId)} newWsGen=$myGen")
            runCatching { previousWs.close(1000, "replaced") }
        }

        val wsUrl = buildWsUrl()
        MokWebRtcDiagnostics.logLiveKit(
            "ws_connect_start ${diagCtx(attemptId)} wsGen=$myGen path=${sfuInfo.signalingPath}"
        )
        val req = runCatching { Request.Builder().url(wsUrl).build() }.getOrElse { err ->
            synchronized(wsLock) {
                if (wsGeneration.get() == myGen) wsOpenOrConnecting = false
            }
            MokWebRtcDiagnostics.logLiveKitError("ws_request_build_failed ${diagCtx(attemptId)} wsGen=$myGen", err)
            return
        }

        val createdSocket = runCatching {
            okHttp.newWebSocket(req, object : WebSocketListener() {
                private fun isCurrent(ws: WebSocket): Boolean = synchronized(wsLock) {
                    !disposed.get() && wsGeneration.get() == myGen && webSocket === ws
                }

                override fun onOpen(ws: WebSocket, response: Response) {
                    if (!isCurrent(ws)) {
                        MokWebRtcDiagnostics.logLiveKit("ws_stale_onOpen_ignored ${diagCtx(attemptId)} wsGen=$myGen")
                        runCatching { ws.close(1000, "stale") }
                        return
                    }
                    synchronized(wsLock) {
                        reconnectAttempts = 0
                        wsOpenOrConnecting = true
                    }
                    MokWebRtcDiagnostics.logLiveKit(
                        "ws_open ${diagCtx(attemptId)} wsGen=$myGen code=${response.code}"
                    )
                }

                override fun onMessage(ws: WebSocket, text: String) {
                    if (!isCurrent(ws)) return
                    handleSignalMessage(text)
                }

                override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                    val stale = !isCurrent(ws)
                    if (stale) {
                        MokWebRtcDiagnostics.logLiveKit("ws_stale_onFailure_ignored ${diagCtx(attemptId)} wsGen=$myGen")
                        return
                    }
                    synchronized(wsLock) {
                        if (webSocket === ws) webSocket = null
                        wsOpenOrConnecting = false
                    }
                    if (disposed.get() || _connState.value == HallLiveConnState.ENDED) return
                    MokWebRtcDiagnostics.logLiveKitWarn(
                        "ws_failure ${diagCtx(attemptId)} wsGen=$myGen httpCode=${response?.code ?: -1} err=${t.javaClass.simpleName}"
                    )
                    scheduleReconnect(attemptId)
                }

                override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                    val stale = !isCurrent(ws)
                    if (stale) {
                        MokWebRtcDiagnostics.logLiveKit("ws_stale_onClosed_ignored ${diagCtx(attemptId)} wsGen=$myGen code=$code")
                        return
                    }
                    synchronized(wsLock) {
                        if (webSocket === ws) webSocket = null
                        wsOpenOrConnecting = false
                    }
                    MokWebRtcDiagnostics.logLiveKit("ws_closed ${diagCtx(attemptId)} wsGen=$myGen code=$code")
                    if (disposed.get() || _connState.value == HallLiveConnState.ENDED || code == 1000) return
                    scheduleReconnect(attemptId)
                }
            })
        }.getOrElse { err ->
            synchronized(wsLock) {
                if (wsGeneration.get() == myGen) wsOpenOrConnecting = false
            }
            MokWebRtcDiagnostics.logLiveKitError("ws_create_failed ${diagCtx(attemptId)} wsGen=$myGen", err)
            return
        }

        val accepted = synchronized(wsLock) {
            if (disposed.get() || wsGeneration.get() != myGen) {
                false
            } else {
                webSocket = createdSocket
                true
            }
        }
        if (!accepted) {
            runCatching { createdSocket.close(1000, "superseded") }
        }
    }

    private fun scheduleReconnect(attemptId: Int = currentAttemptId) {
        synchronized(wsLock) {
            if (disposed.get() ||
                !usesLiveKitSfu ||
                _connState.value == HallLiveConnState.ENDED ||
                reconnectJob?.isActive == true
            ) {
                return
            }
            if (reconnectAttempts >= MAX_SIGNALING_RECONNECT_ATTEMPTS) {
                MokWebRtcDiagnostics.logLiveKitWarn("ws_reconnect_exhausted ${diagCtx(attemptId)} attempts=$reconnectAttempts")
                return
            }
            reconnectAttempts += 1
            val attempt = reconnectAttempts
            val waitMs = (1500L * attempt).coerceAtMost(12_000L)
            MokWebRtcDiagnostics.logLiveKit("ws_reconnect_scheduled ${diagCtx(attemptId)} retry=$attempt waitMs=$waitMs")
            reconnectJob = scope.launch {
                delay(waitMs)
                if (!disposed.get() && usesLiveKitSfu && _connState.value != HallLiveConnState.ENDED) {
                    connectSignaling(attemptId = attemptId, forceReplace = false)
                }
            }
        }
    }

    private fun sendWs(obj: JSONObject) {
        if (disposed.get()) return
        val socket = synchronized(wsLock) { webSocket }
        runCatching { socket?.send(obj.toString()) }
    }

    private fun handleSignalMessage(raw: String) {
        if (disposed.get()) return
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        when (json.optString("type").uppercase()) {
            "WELCOME" -> {
                myClientId = json.optString("clientId")
                MokWebRtcDiagnostics.logLiveKit("ws_welcome ${diagCtx()} clientId=$myClientId")
            }
            "LIVE_VIEWERS" -> _viewerCount.value = json.optInt("viewer_count", 0).coerceAtLeast(0)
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
                val cmtEnabled = if (json.has("comments_enabled") && !json.isNull("comments_enabled")) {
                    json.optBoolean("comments_enabled")
                } else null
                val archId = json.optString("archived_media_id")
                if (st.equals("ENDED", true)) {
                    stopForEnd()
                } else if (st.equals("PAUSED", true)) {
                    if (_connState.value == HallLiveConnState.LIVE) {
                        _connState.value = HallLiveConnState.PAUSED
                    }
                } else if (st.equals("LIVE", true)) {
                    // Never treat WS control status as media connected; only resume from PAUSED when LiveKit Room is CONNECTED.
                    if (_connState.value == HallLiveConnState.PAUSED &&
                        activeOwnedRoom?.room?.state == Room.State.CONNECTED
                    ) {
                        _connState.value = HallLiveConnState.LIVE
                    }
                }
                onLiveStatusChanged(st, cmtEnabled, archId)
            }
            // Legacy P2P WebRTC signaling messages are strictly ignored in LiveKit SFU mode.
            "VIEWER_JOINED", "WEBRTC_OFFER", "WEBRTC_ANSWER", "WEBRTC_ICE" -> {
                MokWebRtcDiagnostics.logLiveKitWarn("ignored_legacy_p2p_signal ${diagCtx()} type=${json.optString("type")}")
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
        MokWebRtcDiagnostics.logLiveKit("lifecycle_pause reason=$reason ${diagCtx()}")
        if (usesLiveKitSfu && allowPublish) {
            val room = activeOwnedRoom?.room
            if (room != null) {
                scope.launch {
                    if (allowPublishCamera) {
                        runCatching { (room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack)?.stopCapture() }
                            .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("pause_stop_capture_err=${it.message} ${diagCtx()}") }
                    }
                    if (allowPublishMic) {
                        runCatching { room.localParticipant.setMicrophoneEnabled(false) }
                    }
                }
            }
        }
        resetSystemAudioMode("PAUSE_$reason")
    }

    fun resumeFromLifecycle(hasCamPerm: Boolean, hasMicPerm: Boolean) {
        if (disposed.get()) return
        if (!lifecyclePaused.compareAndSet(true, false)) return
        MokWebRtcDiagnostics.logLiveKit("lifecycle_resume hasCam=$hasCamPerm hasMic=$hasMicPerm ${diagCtx()}")
        if (usesLiveKitSfu) {
            val room = activeOwnedRoom?.room ?: return
            if (allowPublish && room.state == Room.State.CONNECTED) {
                scope.launch {
                    if (allowPublishCamera && hasCamPerm) {
                        runCatching {
                            val localTr = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
                            if (localTr != null) {
                                localTr.startCapture()
                                withContext(Dispatchers.Main) {
                                    lkLocalVideoTrack = localTr
                                    lkLocalRenderer?.let { initAndBindLiveKitLocalRenderer(room, it) }
                                }
                            } else {
                                publishHostMedia(room, hasCamPermOverride = hasCamPerm, hasMicPermOverride = hasMicPerm)
                            }
                        }.onFailure { MokWebRtcDiagnostics.logLiveKitError("resume_camera_err ${diagCtx()}", it) }
                    }
                    if (allowPublishMic && hasMicPerm) {
                        runCatching { room.localParticipant.setMicrophoneEnabled(true) }
                    }
                }
            } else if (!allowPublish && canSubscribeMedia) {
                scope.launch {
                    refreshRemoteTrackState(room)
                    bindFirstRemoteVideoTrack(room)
                }
            }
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
            MokWebRtcDiagnostics.logLiveKit("audio_focus_released reason=$reason ${diagCtx()}")
        }.onFailure { MokWebRtcDiagnostics.logLiveKitWarn("audio_focus_release_err=${it.message} ${diagCtx()}") }
    }

    /**
     * Strict 5-step idempotent teardown:
     * 1. Stop active processes (block callbacks via AtomicBoolean, advance wsGeneration, cancel all jobs/timers, close WS)
     * 2. Detach VideoTracks & release SurfaceViewRenderers safely on Main Thread (prevent double dispose)
     * 3. Disconnect & release owned LiveKit Room once each inside separate try/catch guards
     * 4. Release system audio focus / hardware resources (no leaked mic/camera/audio mode)
     * 5. Cancel coroutine scope & log completion
     */
    fun release(reason: String = "LEAVE") {
        val claimed = disposed.compareAndSet(false, true)
        MokWebRtcDiagnostics.logLiveKit("engine_dispose reason=$reason atomic_claimed=$claimed ${diagCtx()}")
        if (!claimed) return

        // Step 1: Stop active coroutines, timers, observers, and signaling socket
        MokWebRtcDiagnostics.logState(tag, "lifecycle", "RELEASING", diagCtx())
        connectJob?.cancel()
        connectJob = null
        statsJob?.cancel()
        statsJob = null
        liveKitEventsJob?.cancel()
        liveKitEventsJob = null

        val socketToClose: WebSocket?
        synchronized(wsLock) {
            wsGeneration.incrementAndGet()
            reconnectJob?.cancel()
            reconnectJob = null
            wsOpenOrConnecting = false
            socketToClose = webSocket
            webSocket = null
        }
        runCatching { socketToClose?.close(1000, "closed") }

        val lkLocalRSnap: LkSurfaceViewRenderer?
        val lkRemoteRSnap: LkSurfaceViewRenderer?
        val lkLocalRInit: Boolean
        val lkRemoteRInit: Boolean
        val firstFrameTrackSnap: LkVideoTrack?
        val nativeLocalRSnap: SurfaceViewRenderer?
        val nativeRemoteRSnap: SurfaceViewRenderer?
        val nativeLocalRInit: Boolean
        val nativeRemoteRInit: Boolean
        synchronized(rendererLock) {
            lkLocalRSnap = lkLocalRenderer
            lkRemoteRSnap = lkRemoteRenderer
            lkLocalRInit = lkLocalRendererInitialized
            lkRemoteRInit = lkRemoteRendererInitialized
            firstFrameTrackSnap = lkFirstFrameSinkTrack
            lkFirstFrameSinkTrack = null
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
        val ownedRoomSnapshot = synchronized(stateLock) {
            val r = activeOwnedRoom
            activeOwnedRoom = null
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
            runCatching { firstFrameTrackSnap?.removeRenderer(lkFirstFrameSink) }
            runCatching { lkRemoteTrackSnap?.removeRenderer(lkFirstFrameSink) }
            lkRemoteRSnap?.let { r ->
                if (!isRendererReleased(r)) runCatching { lkRemoteTrackSnap?.removeRenderer(r) }
            }
            lkLocalRSnap?.let { r ->
                if (!isRendererReleased(r)) runCatching { lkLocalTrackSnap?.removeRenderer(r) }
            }
            if (lkLocalRInit && claimRendererRelease(lkLocalRSnap)) {
                runCatching { lkLocalRSnap?.release() }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("release_local_renderer_err=${it.message} ${diagCtx()}") }
            }
            if (lkRemoteRInit && claimRendererRelease(lkRemoteRSnap)) {
                runCatching { lkRemoteRSnap?.release() }
                    .onFailure { MokWebRtcDiagnostics.logLiveKitWarn("release_remote_renderer_err=${it.message} ${diagCtx()}") }
            }
            runCatching { (lkLocalTrackSnap as? LocalVideoTrack)?.stopCapture() }

            // Step 3: Disconnect & release owned LiveKit Room once each in protected try/catch blocks
            ownedRoomSnapshot?.let { owned ->
                owned.disconnectOnce { MokWebRtcDiagnostics.logLiveKitError("room_disconnect_err ${diagCtx()}", it) }
                owned.releaseOnce { MokWebRtcDiagnostics.logLiveKitError("room_release_err ${diagCtx()}", it) }
            }

            // Legacy P2P cleanup in strict order (only non-null if legacy path ever ran)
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

            MokWebRtcDiagnostics.logState(tag, "lifecycle", "RELEASED", diagCtx())
            MokWebRtcDiagnostics.logLiveKit("teardown_complete reason=$reason ${diagCtx()}")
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
