package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.example.auth.AdminAuthClient
import com.example.data.model.AudioRoomConnectionState
import com.example.data.model.AudioRoomItem
import com.example.data.model.AudioRoomJoinBundle
import com.example.data.model.LiveRoomIceServer
import com.example.data.model.SfuIceServerConfig
import com.example.data.model.SfuJoinCredentials
import com.example.video.MokLiveKitConfigHelper
import com.example.video.MokWebRtcDiagnostics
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
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

interface LiveAudioTransportListener {
    fun onConnectionStateChanged(state: AudioRoomConnectionState)
    fun onRoomUpdated(room: AudioRoomItem)
    fun onMicRestricted(message: String)
    fun onKicked(message: String)
    fun onRoomEnded(room: AudioRoomItem)
}

interface LiveAudioTransport {
    fun connect(
        baseHttpUrl: String,
        token: String,
        joinBundle: AudioRoomJoinBundle,
        currentUserId: String,
        listener: LiveAudioTransportListener
    )
    fun setLocalMicrophoneEnabled(enabled: Boolean, canSpeak: Boolean, isServerMuted: Boolean)
    fun setSpeakerphoneEnabled(enabled: Boolean)
    fun disconnect()
}

class WebRtcSfuAudioTransport(
    private val appContext: Context
) : LiveAudioTransport {

    private val tag = "WebRtcSfuAudio"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val okHttp = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val disposed = AtomicBoolean(false)
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var activeBaseUrl: String = ""
    private var activeToken: String = ""
    private var activeRoomId: String = ""
    private var activeUserId: String = ""
    private var activeSfu: SfuJoinCredentials? = null
    private var listener: LiveAudioTransportListener? = null
    private var reconnectAttempts = 0

    // WebRTC peer connection & audio pipeline
    private var peerFactory: PeerConnectionFactory? = null
    private var audioDeviceModule: JavaAudioDeviceModule? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var peerConnection: PeerConnection? = null
    private var prevAudioMode: Int = AudioManager.MODE_NORMAL
    private var audioConfigured = false

    override fun connect(
        baseHttpUrl: String,
        token: String,
        joinBundle: AudioRoomJoinBundle,
        currentUserId: String,
        listener: LiveAudioTransportListener
    ) {
        disconnectInternal(keepAudioMode = false)
        disposed.set(false)
        this.activeBaseUrl = baseHttpUrl.trimEnd('/')
        this.activeToken = token
        this.activeRoomId = joinBundle.room.id
        this.activeUserId = currentUserId
        this.activeSfu = joinBundle.sfu
        this.listener = listener
        this.reconnectAttempts = 0

        configureAndroidAudioCommunication(true)
        initWebRtcAudioPipeline(joinBundle.sfu)
        setLocalMicrophoneEnabled(
            enabled = joinBundle.participant.isMicOn,
            canSpeak = joinBundle.participant.canSpeak,
            isServerMuted = joinBundle.participant.isServerMuted
        )
        openWebSocket()
    }

    private fun configureAndroidAudioCommunication(enable: Boolean) {
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (enable) {
                if (!audioConfigured) {
                    prevAudioMode = am.mode
                    audioConfigured = true
                }
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                am.isSpeakerphoneOn = true
            } else if (audioConfigured) {
                am.isSpeakerphoneOn = false
                am.mode = prevAudioMode
                audioConfigured = false
            }
        }
    }

    override fun setSpeakerphoneEnabled(enabled: Boolean) {
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            am.isSpeakerphoneOn = enabled
        }
    }

    private fun initWebRtcAudioPipeline(sfu: SfuJoinCredentials) {
        val iceServers: List<SfuIceServerConfig> = sfu.iceServers
        try {
            if (!webrtcInitialized) {
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(appContext)
                        .setEnableInternalTracer(false)
                        .createInitializationOptions()
                )
                webrtcInitialized = true
            }

            val adm = JavaAudioDeviceModule.builder(appContext)
                .setUseHardwareAcousticEchoCanceler(true)
                .setUseHardwareNoiseSuppressor(true)
                .createAudioDeviceModule()
            audioDeviceModule = adm

            val factory = PeerConnectionFactory.builder()
                .setAudioDeviceModule(adm)
                .createPeerConnectionFactory()
            peerFactory = factory

            val constraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            val source = factory.createAudioSource(constraints)
            audioSource = source
            val track = factory.createAudioTrack("MOK_MIC_AUDIO", source)
            track.setEnabled(false)
            localAudioTrack = track

            val mappedIceServers = iceServers.map {
                LiveRoomIceServer(urls = it.urls, username = it.username, credential = it.credential)
            }
            MokWebRtcDiagnostics.logConnectStart(
                component = tag,
                mode = "AUDIO_SFU_WEBRTC",
                sfuUrl = activeBaseUrl,
                iceConfigSource = sfu.iceConfigSource,
                iceTransportPolicy = sfu.iceTransportPolicy,
                turnConfigured = sfu.turnConfigured,
                turnExpiresAtSec = sfu.turnExpiresAt,
                iceServers = mappedIceServers
            )

            val rtcConfig = MokLiveKitConfigHelper.buildNativeRtcConfig(
                servers = mappedIceServers,
                iceTransportPolicy = sfu.iceTransportPolicy
            )
            val candidateCounter = MokWebRtcDiagnostics.CandidateCounter()
            var createdPc: PeerConnection? = null

            val pc = factory.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
                override fun onSignalingChange(state: PeerConnection.SignalingState?) {
                    MokWebRtcDiagnostics.logState(tag, "signaling", state?.name ?: "null")
                }
                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                    if (disposed.get()) return
                    MokWebRtcDiagnostics.logState(tag, "iceConnection", state?.name ?: "null")
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            listener?.onConnectionStateChanged(AudioRoomConnectionState.CONNECTED)
                            createdPc?.getStats { report ->
                                if (disposed.get()) return@getStats
                                val summary = MokWebRtcDiagnostics.summarizeNativeStats(report)
                                MokWebRtcDiagnostics.logCandidateSummary(tag, summary)
                            }
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED ->
                            listener?.onConnectionStateChanged(AudioRoomConnectionState.RECONNECTING)
                        PeerConnection.IceConnectionState.FAILED ->
                            MokWebRtcDiagnostics.logFailure(
                                tag,
                                "iceFailed",
                                null,
                                "candidates=(${candidateCounter.snapshot()})"
                            )
                        else -> Unit
                    }
                }
                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {
                    if (disposed.get()) return
                    val extra = if (state == PeerConnection.IceGatheringState.COMPLETE) {
                        "candidates=(${candidateCounter.snapshot()})"
                    } else ""
                    MokWebRtcDiagnostics.logState(tag, "iceGathering", state?.name ?: "null", extra)
                }
                override fun onIceCandidate(candidate: IceCandidate?) {
                    if (!disposed.get() && candidate != null) {
                        candidateCounter.record(candidate.sdp)
                        val payload = JSONObject().apply {
                            put("type", "SFU_ICE")
                            put(
                                "candidate",
                                JSONObject().apply {
                                    put("sdpMid", candidate.sdpMid ?: "")
                                    put("sdpMLineIndex", candidate.sdpMLineIndex)
                                    put("sdp", candidate.sdp)
                                }
                            )
                        }
                        runCatching { webSocket?.send(payload.toString()) }
                    }
                }
                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {}
                override fun onRemoveStream(stream: MediaStream?) {}
                override fun onDataChannel(dc: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {}
            })
            createdPc = pc
            pc?.addTrack(track, listOf("mok_audio_stream"))
            peerConnection = pc
        } catch (t: Throwable) {
            // Native WebRTC library may be absent in JVM test hosts; continue signaling gracefully
            Log.w(tag, "WebRTC native audio pipeline unavailable in current runtime: ${t.message}")
        }
    }

    private fun openWebSocket() {
        if (disposed.get() || activeBaseUrl.isBlank() || activeRoomId.isBlank()) return
        listener?.onConnectionStateChanged(
            if (reconnectAttempts == 0) AudioRoomConnectionState.CONNECTING else AudioRoomConnectionState.RECONNECTING
        )
        val wsBase = activeBaseUrl
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        val path = activeSfu?.signalingPath?.ifBlank { "/ws/audio-rooms" } ?: "/ws/audio-rooms"
        val url = "$wsBase$path?token=${URLEncoder.encode(activeToken, "UTF-8")}&roomId=${URLEncoder.encode(activeRoomId, "UTF-8")}"

        val req = Request.Builder().url(url).build()
        webSocket = okHttp.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (disposed.get()) return
                reconnectAttempts = 0
                listener?.onConnectionStateChanged(AudioRoomConnectionState.CONNECTED)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (disposed.get()) return
                handleSignalingMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (disposed.get()) return
        reconnectAttempts += 1
        if (reconnectAttempts > 6) {
            listener?.onConnectionStateChanged(AudioRoomConnectionState.DISCONNECTED)
            return
        }
        listener?.onConnectionStateChanged(AudioRoomConnectionState.RECONNECTING)
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val backoffMs = (1000L shl (reconnectAttempts - 1)).coerceAtMost(15_000L)
            delay(backoffMs)
            if (!disposed.get()) openWebSocket()
        }
    }

    private fun handleSignalingMessage(raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val type = json.optString("type", "")
        when (type) {
            "ROOM_SNAPSHOT",
            "PARTICIPANT_JOINED",
            "PARTICIPANT_LEFT",
            "HAND_RAISED_UPDATED",
            "MIC_STATE_UPDATED",
            "PARTICIPANT_UPDATED" -> {
                json.optJSONObject("room")?.let { roomObj ->
                    val room = AdminAuthClient.parseAudioRoom(roomObj)
                    val me = room.participants.firstOrNull { it.userId == activeUserId }
                    if (me != null) {
                        localAudioTrack?.setEnabled(me.canSpeak && !me.isServerMuted && me.isMicOn)
                    }
                    listener?.onRoomUpdated(room)
                }
            }
            "PARTICIPANT_KICKED" -> {
                val targetId = json.optString("targetUserId", "")
                if (targetId == activeUserId) {
                    disposed.set(true)
                    localAudioTrack?.setEnabled(false)
                    listener?.onKicked("شما توسط مدیر از اتاق صوتی خارج شدید.")
                    disconnectInternal(keepAudioMode = false)
                } else {
                    json.optJSONObject("room")?.let { listener?.onRoomUpdated(AdminAuthClient.parseAudioRoom(it)) }
                }
            }
            "ROOM_ENDED" -> {
                disposed.set(true)
                localAudioTrack?.setEnabled(false)
                val roomObj = json.optJSONObject("room")
                if (roomObj != null) {
                    listener?.onRoomEnded(AdminAuthClient.parseAudioRoom(roomObj))
                }
                disconnectInternal(keepAudioMode = false)
            }
            "MIC_RESTRICTED" -> {
                localAudioTrack?.setEnabled(false)
                listener?.onMicRestricted(
                    json.optString("message", "دسترسی میکروفون توسط سرور محدود شده است.")
                )
            }
            "SFU_ANSWER" -> {
                val sdp = json.optString("sdp", "")
                if (sdp.isNotBlank()) {
                    peerConnection?.setRemoteDescription(
                        noopSdpObserver,
                        SessionDescription(SessionDescription.Type.ANSWER, sdp)
                    )
                }
            }
            "SFU_ICE" -> {
                val c = json.optJSONObject("candidate") ?: return
                val cand = IceCandidate(
                    c.optString("sdpMid", ""),
                    c.optInt("sdpMLineIndex", 0),
                    c.optString("sdp", "")
                )
                peerConnection?.addIceCandidate(cand)
            }
        }
    }

    override fun setLocalMicrophoneEnabled(enabled: Boolean, canSpeak: Boolean, isServerMuted: Boolean) {
        val allowed = enabled && canSpeak && !isServerMuted
        runCatching { localAudioTrack?.setEnabled(allowed) }
        webSocket?.send(
            JSONObject()
                .put("type", "MIC_STATE")
                .put("micOn", allowed)
                .toString()
        )
        if (allowed) {
            createAndSendAudioOffer()
        }
    }

    private fun createAndSendAudioOffer() {
        if (disposed.get()) return
        val pc = peerConnection ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }
        runCatching {
            pc.createOffer(object : SdpObserver {
                override fun onCreateSuccess(desc: SessionDescription?) {
                    if (disposed.get() || desc == null) return
                    pc.setLocalDescription(noopSdpObserver, desc)
                    runCatching {
                        webSocket?.send(
                            JSONObject()
                                .put("type", "SFU_OFFER")
                                .put("sdp", desc.description)
                                .toString()
                        )
                    }
                }
                override fun onSetSuccess() {}
                override fun onCreateFailure(err: String?) {}
                override fun onSetFailure(err: String?) {}
            }, constraints)
        }
    }

    override fun disconnect() {
        disconnectInternal(keepAudioMode = false)
    }

    @Synchronized
    private fun disconnectInternal(keepAudioMode: Boolean) {
        disposed.set(true)
        listener = null
        reconnectJob?.cancel()
        reconnectJob = null
        val wsSnap = webSocket
        webSocket = null
        runCatching { wsSnap?.close(1000, "client_leave") }
        val trackSnap = localAudioTrack
        localAudioTrack = null
        runCatching { trackSnap?.setEnabled(false) }
        runCatching { trackSnap?.dispose() }
        val srcSnap = audioSource
        audioSource = null
        runCatching { srcSnap?.dispose() }
        val pcSnap = peerConnection
        peerConnection = null
        runCatching { pcSnap?.close() }
        runCatching { pcSnap?.dispose() }
        val admSnap = audioDeviceModule
        audioDeviceModule = null
        runCatching { admSnap?.release() }
        val factorySnap = peerFactory
        peerFactory = null
        runCatching { factorySnap?.dispose() }
        if (!keepAudioMode) configureAndroidAudioCommunication(false)
    }

    private val noopSdpObserver = object : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(err: String?) {}
        override fun onSetFailure(err: String?) {}
    }

    companion object {
        @Volatile
        private var webrtcInitialized = false
    }
}

class LiveAudioRoomManager(
    appContext: Context,
    private val transportFactory: (Context) -> LiveAudioTransport = { ctx -> WebRtcSfuAudioTransport(ctx) }
) {
    private val appCtx = appContext.applicationContext
    private var transport: LiveAudioTransport? = null

    private val _connectionState = MutableStateFlow(AudioRoomConnectionState.DISCONNECTED)
    val connectionState: StateFlow<AudioRoomConnectionState> = _connectionState.asStateFlow()

    private val _speakerphoneOn = MutableStateFlow(true)
    val speakerphoneOn: StateFlow<Boolean> = _speakerphoneOn.asStateFlow()

    private val _serverWarning = MutableStateFlow<String?>(null)
    val serverWarning: StateFlow<String?> = _serverWarning.asStateFlow()

    fun startSession(
        baseUrl: String,
        token: String,
        joinBundle: AudioRoomJoinBundle,
        currentUserId: String,
        onRoomUpdated: (AudioRoomItem) -> Unit,
        onRoomEndedOrKicked: (String) -> Unit
    ) {
        _serverWarning.value = null
        _connectionState.value = AudioRoomConnectionState.CONNECTING
        transport?.disconnect()
        val nextTransport = transportFactory(appCtx)
        transport = nextTransport
        nextTransport.connect(
            baseHttpUrl = baseUrl,
            token = token,
            joinBundle = joinBundle,
            currentUserId = currentUserId,
            listener = object : LiveAudioTransportListener {
                override fun onConnectionStateChanged(state: AudioRoomConnectionState) {
                    _connectionState.value = state
                }

                override fun onRoomUpdated(room: AudioRoomItem) {
                    onRoomUpdated(room)
                }

                override fun onMicRestricted(message: String) {
                    _serverWarning.value = message
                }

                override fun onKicked(message: String) {
                    _connectionState.value = AudioRoomConnectionState.KICKED
                    onRoomEndedOrKicked(message)
                }

                override fun onRoomEnded(room: AudioRoomItem) {
                    _connectionState.value = AudioRoomConnectionState.ENDED
                    onRoomUpdated(room)
                    onRoomEndedOrKicked("جلسه صوتی توسط مدیر اتاق پایان یافت.")
                }
            }
        )
    }

    fun updateMicState(enabled: Boolean, canSpeak: Boolean, isServerMuted: Boolean) {
        transport?.setLocalMicrophoneEnabled(enabled, canSpeak, isServerMuted)
    }

    fun toggleSpeakerphone() {
        val next = !_speakerphoneOn.value
        _speakerphoneOn.value = next
        transport?.setSpeakerphoneEnabled(next)
    }

    fun clearWarning() {
        _serverWarning.value = null
    }

    fun stopSession() {
        transport?.disconnect()
        transport = null
        _connectionState.value = AudioRoomConnectionState.DISCONNECTED
    }
}
