package com.example.video

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import com.example.auth.LiveVideoApiClient
import com.example.data.model.LiveConnectionState
import com.example.data.model.LiveNetworkQuality
import com.example.data.model.LiveRoomItem
import com.example.data.model.LiveRoomParticipant
import com.example.data.model.LiveRoomSfuCredentials
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveVideoQualityPreset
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
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RendererCommon
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.JavaAudioDeviceModule
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages live audio/video room lifecycle using existing `io.getstream:stream-webrtc-android`
 * paired with `/ws/live-rooms` signaling and `/api/live-rooms` state synchronization.
 *
 * Includes:
 * - Exponential backoff reconnect on socket drop
 * - `ConnectivityManager` network drop detection
 * - Adaptive quality presets (`720p30` / `480p30` / `360p15`)
 * - Real camera/mic toggle & front/back switch
 * - Server-synced media state and RBAC refresh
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val disposed = AtomicBoolean(false)

    val eglBase: EglBase = EglBase.create()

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

    private val _connectionState = MutableStateFlow(LiveConnectionState.CONNECTING)
    val connectionState: StateFlow<LiveConnectionState> = _connectionState.asStateFlow()

    private val _networkQuality = MutableStateFlow(LiveNetworkQuality.GOOD)
    val networkQuality: StateFlow<LiveNetworkQuality> = _networkQuality.asStateFlow()

    private val _usingFrontCamera = MutableStateFlow(true)
    val usingFrontCamera: StateFlow<Boolean> = _usingFrontCamera.asStateFlow()

    private val _qualityPreset = MutableStateFlow(initialRoom.videoQualityPreset)
    val qualityPreset: StateFlow<LiveVideoQualityPreset> = _qualityPreset.asStateFlow()

    private val _remoteVideoAvailable = MutableStateFlow(false)
    val remoteVideoAvailable: StateFlow<Boolean> = _remoteVideoAvailable.asStateFlow()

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
    private var peerConnection: PeerConnection? = null
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        if (localRenderer === renderer) return
        localRenderer = renderer
        runCatching {
            renderer.init(eglBase.eglBaseContext, null)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            renderer.setMirror(_usingFrontCamera.value)
            renderer.setEnableHardwareScaler(true)
            localVideoTrack?.addSink(renderer)
        }.onFailure { Log.w(tag, "attachLocalRenderer: ${it.message}") }
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer) {
        if (remoteRenderer === renderer) return
        remoteRenderer = renderer
        runCatching {
            renderer.init(eglBase.eglBaseContext, null)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)
            renderer.setEnableHardwareScaler(true)
        }.onFailure { Log.w(tag, "attachRemoteRenderer: ${it.message}") }
    }

    fun connect(hasCameraPermission: Boolean, hasAudioPermission: Boolean) {
        if (disposed.get()) return
        registerNetworkMonitor()
        initWebRtcFactory()
        if (_me.value.canPublish) {
            if (hasAudioPermission) startLocalAudio(_me.value.isMicOn && !_me.value.isServerMuted)
            if (_room.value.roomType == LiveRoomType.VIDEO &&
                _room.value.allowCamera &&
                !_me.value.isCameraServerDisabled &&
                hasCameraPermission
            ) {
                startLocalVideo(_qualityPreset.value, _me.value.isCameraOn)
            }
        }
        openWebSocket()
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
        }.onFailure { Log.e(tag, "initWebRtcFactory failed: ${it.message}") }
    }

    private fun startLocalAudio(enabled: Boolean) {
        val f = factory ?: return
        if (localAudioTrack != null) {
            localAudioTrack?.setEnabled(enabled)
            return
        }
        runCatching {
            val constraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            localAudioSource = f.createAudioSource(constraints)
            localAudioTrack = f.createAudioTrack("mok_live_audio_${roomId}", localAudioSource)
            localAudioTrack?.setEnabled(enabled)
        }.onFailure { Log.e(tag, "startLocalAudio failed: ${it.message}") }
    }

    private fun startLocalVideo(preset: LiveVideoQualityPreset, enabled: Boolean) {
        val f = factory ?: return
        if (localVideoTrack != null) {
            localVideoTrack?.setEnabled(enabled)
            return
        }
        runCatching {
            val enumerator = Camera2Enumerator(appContext)
            val deviceName = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
                ?: enumerator.deviceNames.firstOrNull()
                ?: return
            _usingFrontCamera.value = enumerator.isFrontFacing(deviceName)
            val capturer = enumerator.createCapturer(deviceName, null) ?: return
            surfaceTextureHelper = SurfaceTextureHelper.create("MokLiveCapture", eglBase.eglBaseContext)
            localVideoSource = f.createVideoSource(false)
            capturer.initialize(surfaceTextureHelper, appContext, localVideoSource!!.capturerObserver)
            capturer.startCapture(preset.width, preset.height, preset.fps)
            videoCapturer = capturer
            localVideoTrack = f.createVideoTrack("mok_live_video_${roomId}", localVideoSource)
            localVideoTrack?.setEnabled(enabled)
            localRenderer?.let { r ->
                r.setMirror(_usingFrontCamera.value)
                localVideoTrack?.addSink(r)
            }
        }.onFailure { Log.e(tag, "startLocalVideo failed: ${it.message}") }
    }

    fun switchCamera() {
        val capturer = videoCapturer ?: return
        capturer.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(isFront: Boolean) {
                _usingFrontCamera.value = isFront
                localRenderer?.setMirror(isFront)
            }

            override fun onCameraSwitchError(errorDescription: String?) {
                onServerError("تغییر دوربین ناموفق بود.")
            }
        })
    }

    fun setQualityPreset(preset: LiveVideoQualityPreset) {
        _qualityPreset.value = preset
        runCatching {
            videoCapturer?.changeCaptureFormat(preset.width, preset.height, preset.fps)
        }
    }

    fun toggleMic(hasAudioPermission: Boolean) {
        val current = _me.value
        val next = !current.isMicOn
        if (next && !hasAudioPermission) {
            onServerError("برای روشن کردن میکروفون، مجوز دسترسی به میکروفون لازم است.")
            return
        }
        scope.launch {
            LiveVideoApiClient.updateMediaState(bearerToken, roomId, micOn = next)
                .onSuccess { (updatedMe, updatedRoom) ->
                    _me.value = updatedMe
                    _room.value = updatedRoom
                    startLocalAudio(updatedMe.isMicOn)
                }
                .onFailure { onServerError(it.message ?: "تغییر وضعیت میکروفون ناموفق بود.") }
        }
    }

    fun toggleCamera(hasCameraPermission: Boolean) {
        val current = _me.value
        val next = !current.isCameraOn
        if (next && !hasCameraPermission) {
            onServerError("برای روشن کردن دوربین، مجوز دسترسی به دوربین لازم است.")
            return
        }
        scope.launch {
            LiveVideoApiClient.updateMediaState(bearerToken, roomId, cameraOn = next)
                .onSuccess { (updatedMe, updatedRoom) ->
                    _me.value = updatedMe
                    _room.value = updatedRoom
                    if (updatedMe.isCameraOn) {
                        startLocalVideo(_qualityPreset.value, true)
                    } else {
                        localVideoTrack?.setEnabled(false)
                    }
                }
                .onFailure { onServerError(it.message ?: "تغییر وضعیت دوربین ناموفق بود.") }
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
                .onFailure { onServerError(it.message ?: "ارسال درخواست صحبت ناموفق بود.") }
        }
    }

    fun moderate(targetUserId: String, action: String) {
        scope.launch {
            LiveVideoApiClient.moderateParticipant(bearerToken, roomId, targetUserId, action)
                .onSuccess { updatedRoom ->
                    _room.value = updatedRoom
                    updatedRoom.participants.firstOrNull { it.userId == _me.value.userId }?.let { _me.value = it }
                }
                .onFailure { onServerError(it.message ?: "عملیات مدیریتی ناموفق بود.") }
        }
    }

    fun endLiveRoom(onEnded: () -> Unit) {
        scope.launch {
            LiveVideoApiClient.endRoom(bearerToken, roomId)
                .onSuccess { updatedRoom ->
                    _room.value = updatedRoom
                    _connectionState.value = LiveConnectionState.ENDED
                    onEnded()
                }
                .onFailure { onServerError(it.message ?: "پایان دادن به پخش زنده ناموفق بود.") }
        }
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

    private fun openWebSocket() {
        if (disposed.get()) return
        val req = Request.Builder().url(buildWsUrl()).build()
        _connectionState.value = if (reconnectAttempts == 0) {
            LiveConnectionState.CONNECTING
        } else {
            LiveConnectionState.RECONNECTING
        }
        webSocket = okHttp.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempts = 0
                _connectionState.value = LiveConnectionState.CONNECTED
                _networkQuality.value = LiveNetworkQuality.GOOD
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleWsMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!disposed.get() && _connectionState.value != LiveConnectionState.ENDED) {
                    _networkQuality.value = LiveNetworkQuality.LOST
                    scheduleReconnect()
                }
            }
        })
    }

    private fun handleWsMessage(raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        when (json.optString("type")) {
            "ROOM_SNAPSHOT" -> {
                json.optJSONObject("room")?.let { _room.value = LiveVideoApiClient.parseRoom(it) }
                json.optJSONObject("participant")?.let { _me.value = LiveVideoApiClient.parseParticipant(it) }
                json.optJSONObject("sfu")?.let { _sfu.value = LiveVideoApiClient.parseSfu(it) }
                _connectionState.value = LiveConnectionState.CONNECTED
            }
            "ROOM_UPDATED", "MEDIA_STATE_UPDATED" -> {
                json.optJSONObject("room")?.let { rObj ->
                    val updated = LiveVideoApiClient.parseRoom(rObj)
                    _room.value = updated
                    updated.participants.firstOrNull { it.userId == _me.value.userId }?.let { latestMe ->
                        _me.value = latestMe
                        localAudioTrack?.setEnabled(latestMe.isMicOn && !latestMe.isServerMuted)
                        localVideoTrack?.setEnabled(latestMe.isCameraOn && !latestMe.isCameraServerDisabled)
                    }
                }
                json.optJSONObject("sfu")?.let { _sfu.value = LiveVideoApiClient.parseSfu(it) }
            }
            "PARTICIPANT_KICKED" -> {
                if (json.optString("targetUserId") == _me.value.userId) {
                    _connectionState.value = LiveConnectionState.DISCONNECTED
                    onServerError("شما توسط مدیر از این اتاق زنده اخراج شدید.")
                    disconnect()
                }
            }
            "ROOM_ENDED" -> {
                json.optJSONObject("room")?.let { _room.value = LiveVideoApiClient.parseRoom(it) }
                _connectionState.value = LiveConnectionState.ENDED
                disconnect()
            }
            "ICE_CANDIDATE" -> {
                val candObj = json.optJSONObject("candidate") ?: return
                val ice = IceCandidate(
                    candObj.optString("sdpMid"),
                    candObj.optInt("sdpMLineIndex"),
                    candObj.optString("candidate")
                )
                peerConnection?.addIceCandidate(ice)
            }
            "SDP_ANSWER" -> {
                val sdp = json.optString("sdp")
                if (sdp.isNotBlank()) {
                    peerConnection?.setRemoteDescription(
                        SimpleSdpObserver(),
                        SessionDescription(SessionDescription.Type.ANSWER, sdp)
                    )
                }
            }
        }
    }

    private fun scheduleReconnect() {
        if (disposed.get() || reconnectJob?.isActive == true) return
        _connectionState.value = LiveConnectionState.RECONNECTING
        val delayMs = minOf(30_000L, 1_500L shl minOf(reconnectAttempts, 4))
        reconnectAttempts += 1
        reconnectJob = scope.launch {
            delay(delayMs)
            if (!disposed.get() && _connectionState.value != LiveConnectionState.ENDED) {
                openWebSocket()
            }
        }
    }

    private fun registerNetworkMonitor() {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (!disposed.get() && _connectionState.value == LiveConnectionState.RECONNECTING) {
                    reconnectAttempts = 0
                    openWebSocket()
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
                if (!disposed.get()) {
                    _networkQuality.value = LiveNetworkQuality.LOST
                    _connectionState.value = LiveConnectionState.RECONNECTING
                }
            }
        }
        connectivityCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    fun disconnect() {
        if (!disposed.compareAndSet(false, true)) return
        reconnectJob?.cancel()
        connectivityCallback?.let { cb ->
            runCatching { appContext.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb) }
        }
        scope.launch {
            runCatching { LiveVideoApiClient.leaveRoom(bearerToken, roomId) }
        }
        runCatching { webSocket?.close(1000, "leave") }
        runCatching { videoCapturer?.stopCapture() }
        runCatching { videoCapturer?.dispose() }
        runCatching { surfaceTextureHelper?.dispose() }
        runCatching { localVideoTrack?.dispose() }
        runCatching { localVideoSource?.dispose() }
        runCatching { localAudioTrack?.dispose() }
        runCatching { localAudioSource?.dispose() }
        runCatching { peerConnection?.close() }
        runCatching { peerConnection?.dispose() }
        runCatching { factory?.dispose() }
        runCatching { audioDeviceModule?.release() }
        runCatching { localRenderer?.release() }
        runCatching { remoteRenderer?.release() }
        runCatching { eglBase.release() }
    }

    private class SimpleSdpObserver : org.webrtc.SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(p0: String?) {}
    }
}
