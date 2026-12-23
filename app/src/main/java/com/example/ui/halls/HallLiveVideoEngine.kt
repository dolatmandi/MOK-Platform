package com.example.ui.halls

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
 * Real WebRTC Video Broadcaster & Viewer Engine for MOK Music Halls.
 * Uses existing project dependency `io.getstream:stream-webrtc-android`.
 * Connects to `/ws/hall-live` for real SDP offer/answer & ICE relay, viewer counts,
 * floating hearts, and live comment/moderation push events.
 */
class HallLiveVideoEngine(
    private val appContext: Context,
    private val isHost: Boolean,
    private val baseHttpUrl: String,
    private val liveId: String,
    private val authToken: String,
    private val sfuInfo: MusicHallSfuInfo,
    private val onLiveComment: (MusicHallComment) -> Unit = {},
    private val onCommentDeleted: (String) -> Unit = {},
    private val onFloatingHeart: (Int) -> Unit = {},
    private val onLiveStatusChanged: (status: String, commentsEnabled: Boolean?, archivedId: String) -> Unit = { _, _, _ -> }
) {
    private val tag = "HallLiveWebRTC"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val disposed = AtomicBoolean(false)

    val eglBase: EglBase = EglBase.create()
    private val okHttp = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val _connState = MutableStateFlow(HallLiveConnState.CONNECTING)
    val connState: StateFlow<HallLiveConnState> = _connState.asStateFlow()

    private val _viewerCount = MutableStateFlow(0)
    val viewerCount: StateFlow<Int> = _viewerCount.asStateFlow()

    private val _usingFrontCamera = MutableStateFlow(true)
    val usingFrontCamera: StateFlow<Boolean> = _usingFrontCamera.asStateFlow()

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

    // For host: one PeerConnection per connected viewer. For viewer: single entry keyed by "host".
    private val peerConnections = ConcurrentHashMap<String, PeerConnection>()
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0
    private var myClientId = ""

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        if (localRenderer === renderer) return
        localRenderer = renderer
        runCatching {
            renderer.init(eglBase.eglBaseContext, null)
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
        runCatching {
            renderer.init(eglBase.eglBaseContext, null)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            renderer.setMirror(false)
            renderer.setEnableHardwareScaler(true)
            remoteVideoTrack?.addSink(renderer)
        }
    }

    fun start() {
        if (disposed.get()) return
        initWebRtcFactory()
        if (isHost) {
            startLocalCameraAndAudio()
        }
        connectSignaling()
    }

    private fun initWebRtcFactory() {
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
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
                .createPeerConnectionFactory()
        }.onFailure {
            Log.e(tag, "WebRTC init error", it)
            _connState.value = HallLiveConnState.ERROR
        }
    }

    private fun startLocalCameraAndAudio() {
        val f = factory ?: return
        runCatching {
            val enumerator = Camera2Enumerator(appContext)
            val deviceName = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
                ?: enumerator.deviceNames.firstOrNull()
                ?: error("دوربین دستگاه در دسترس نیست.")
            val capturer = enumerator.createCapturer(deviceName, null)
                ?: error("راه‌اندازی دوربین ممکن نشد.")
            videoCapturer = capturer
            surfaceTextureHelper = SurfaceTextureHelper.create("MokHallCamThread", eglBase.eglBaseContext)
            localVideoSource = f.createVideoSource(capturer.isScreencast)
            capturer.initialize(surfaceTextureHelper, appContext, localVideoSource!!.capturerObserver)
            capturer.startCapture(720, 1280, 24)
            localVideoTrack = f.createVideoTrack("mok_hall_v0", localVideoSource).apply {
                setEnabled(true)
                localRenderer?.let { addSink(it) }
            }
            localAudioSource = f.createAudioSource(MediaConstraints())
            localAudioTrack = f.createAudioTrack("mok_hall_a0", localAudioSource).apply { setEnabled(true) }
        }.onFailure {
            Log.e(tag, "Camera/audio start error", it)
            _connState.value = HallLiveConnState.ERROR
        }
    }

    fun switchCamera() {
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
        localVideoTrack?.setEnabled(!paused)
        localAudioTrack?.setEnabled(!paused)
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
        val encToken = URLEncoder.encode(authToken, "UTF-8")
        return "$wsBase${sfuInfo.signalingPath}?liveId=$encLive&role=$role&token=$encToken"
    }

    private fun connectSignaling() {
        if (disposed.get()) return
        val req = Request.Builder().url(buildWsUrl()).build()
        webSocket = okHttp.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempts = 0
                if (isHost) {
                    _connState.value = HallLiveConnState.LIVE
                } else {
                    sendWs(JSONObject().put("type", "REQUEST_OFFER"))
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
        _connState.value = HallLiveConnState.RECONNECTING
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
            "VIEWER_JOINED" -> if (isHost) {
                val viewerId = json.optString("clientId")
                if (viewerId.isNotBlank()) createOfferForViewer(viewerId)
            }
            "WEBRTC_OFFER" -> if (!isHost) {
                val fromHost = json.optString("fromClientId")
                val sdp = json.optString("sdp")
                if (fromHost.isNotBlank() && sdp.isNotBlank()) handleOfferAsViewer(fromHost, sdp)
            }
            "WEBRTC_ANSWER" -> if (isHost) {
                val fromViewer = json.optString("fromClientId")
                val sdp = json.optString("sdp")
                peerConnections[fromViewer]?.setRemoteDescription(
                    SimpleSdpObserver(),
                    SessionDescription(SessionDescription.Type.ANSWER, sdp)
                )
            }
            "WEBRTC_ICE" -> {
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
        val iceServers = sfuInfo.iceUrls.map { PeerConnection.IceServer.builder(it).createIceServer() }
        val cfg = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        val pc = f.createPeerConnection(cfg, object : PeerConnection.Observer {
            override fun onSignalingChange(s: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(s: PeerConnection.IceConnectionState?) {
                if (s == PeerConnection.IceConnectionState.CONNECTED || s == PeerConnection.IceConnectionState.COMPLETED) {
                    _connState.value = HallLiveConnState.LIVE
                } else if (s == PeerConnection.IceConnectionState.DISCONNECTED && !disposed.get()) {
                    _connState.value = HallLiveConnState.RECONNECTING
                }
            }
            override fun onIceConnectionReceivingChange(b: Boolean) {}
            override fun onIceGatheringChange(s: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(c: IceCandidate?) {
                if (c == null) return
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

    /**
     * Immediately stops publishing/receiving media and cancels reconnects when the server ends the live,
     * keeping connState as ENDED so the screen can play the exit transition cleanly.
     */
    fun stopForEnd() {
        _connState.value = HallLiveConnState.ENDED
        release()
    }

    fun release() {
        if (!disposed.compareAndSet(false, true)) return
        reconnectJob?.cancel()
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
        runCatching { eglBase.release() }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(p0: String?) {}
    }
}
