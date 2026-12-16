package com.example.chat

import com.example.auth.AdminAuthClient
import com.example.data.mapper.PortalJsonMappers
import com.example.data.model.ChatConnectionStatus
import com.example.data.model.ChatMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

sealed class ChatSocketEvent {
    data class Connected(val roomId: String, val serverNowMs: Long) : ChatSocketEvent()
    data class Subscribed(val roomId: String, val onlineCount: Int) : ChatSocketEvent()
    data class MessageCreated(val roomId: String, val message: ChatMessage) : ChatSocketEvent()
    data class MessageUpdated(val roomId: String, val message: ChatMessage) : ChatSocketEvent()
    data class MessageDeleted(val roomId: String, val messageId: String) : ChatSocketEvent()
    data class ReactionUpdated(
        val roomId: String,
        val messageId: String,
        val reactions: Map<String, List<String>>
    ) : ChatSocketEvent()
    data class RoomRead(
        val roomId: String,
        val readMessageIds: List<String>,
        val readerPublicUsername: String,
        val updatedCount: Int
    ) : ChatSocketEvent()
    data class PresenceUpdated(val roomId: String, val onlineCount: Int) : ChatSocketEvent()
    data class TypingUpdate(
        val roomId: String,
        val displayName: String,
        val publicUsername: String,
        val isTyping: Boolean,
        val atMs: Long
    ) : ChatSocketEvent()
    data class AccessRevoked(
        val roomId: String,
        val reason: String,
        val status: String = "REVOKED"
    ) : ChatSocketEvent()
    data class TeamForumAccessUpdated(
        val roomId: String,
        val canAccess: Boolean,
        val accessStatus: String,
        val reason: String = ""
    ) : ChatSocketEvent()
    data class RoomAccessDenied(val roomId: String, val code: String, val message: String) : ChatSocketEvent()
}

class ChatWebSocketClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val okHttp = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val _connectionStatus = MutableStateFlow(ChatConnectionStatus.IDLE)
    val connectionStatus: StateFlow<ChatConnectionStatus> = _connectionStatus.asStateFlow()

    private val _events = MutableSharedFlow<ChatSocketEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<ChatSocketEvent> = _events.asSharedFlow()

    private val disposed = AtomicBoolean(false)
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var heartbeatJob: Job? = null
    private var activeBaseUrl: String = ""
    private var activeToken: String = ""
    private var activeRoomId: String = ""
    private var reconnectAttempts = 0

    fun connect(baseHttpUrl: String, token: String, roomId: String) {
        val cleanBase = baseHttpUrl.trim().trimEnd('/')
        if (cleanBase.isBlank() || token.isBlank()) {
            disconnect()
            return
        }
        val cleanRoom = roomId.trim()
        if (webSocket != null &&
            activeBaseUrl == cleanBase &&
            activeToken == token &&
            _connectionStatus.value == ChatConnectionStatus.CONNECTED
        ) {
            if (cleanRoom.isNotBlank() && activeRoomId != cleanRoom) {
                val prevRoom = activeRoomId
                activeRoomId = cleanRoom
                if (prevRoom.isNotBlank()) unsubscribeRoom(prevRoom)
                subscribeRoom(cleanRoom)
            }
            return
        }

        disconnectInternal(resetStatus = false)
        disposed.set(false)
        activeBaseUrl = cleanBase
        activeToken = token
        activeRoomId = cleanRoom
        reconnectAttempts = 0
        openSocket()
    }

    fun subscribeRoom(roomId: String) {
        val clean = roomId.trim()
        if (clean.isBlank()) return
        activeRoomId = clean
        sendJson(JSONObject().apply {
            put("type", "SUBSCRIBE_ROOM")
            put("roomId", clean)
        })
    }

    fun unsubscribeRoom(roomId: String) {
        val clean = roomId.trim()
        if (clean.isBlank()) return
        sendJson(JSONObject().apply {
            put("type", "UNSUBSCRIBE_ROOM")
            put("roomId", clean)
        })
    }

    fun sendTyping(roomId: String, isTyping: Boolean) {
        val clean = roomId.trim()
        if (clean.isBlank()) return
        sendJson(JSONObject().apply {
            put("type", "TYPING")
            put("roomId", clean)
            put("isTyping", isTyping)
        })
    }

    fun sendReadRoom(roomId: String) {
        val clean = roomId.trim()
        if (clean.isBlank()) return
        sendJson(JSONObject().apply {
            put("type", "READ_ROOM")
            put("roomId", clean)
        })
    }

    fun disconnect() {
        disposed.set(true)
        disconnectInternal(resetStatus = true)
    }

    private fun disconnectInternal(resetStatus: Boolean) {
        reconnectJob?.cancel()
        reconnectJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null
        try {
            webSocket?.close(1000, "client_close")
        } catch (_: Throwable) {
        }
        webSocket = null
        if (resetStatus) {
            _connectionStatus.value = ChatConnectionStatus.DISCONNECTED
        }
    }

    private fun openSocket() {
        if (disposed.get() || activeBaseUrl.isBlank() || activeToken.isBlank()) return
        _connectionStatus.value = if (reconnectAttempts > 0) {
            ChatConnectionStatus.RECONNECTING
        } else {
            ChatConnectionStatus.CONNECTING
        }
        val wsBase = when {
            activeBaseUrl.startsWith("https://", ignoreCase = true) ->
                "wss://${activeBaseUrl.substringAfter("://")}"
            activeBaseUrl.startsWith("http://", ignoreCase = true) ->
                "ws://${activeBaseUrl.substringAfter("://")}"
            else -> activeBaseUrl
        }
        val encodedToken = URLEncoder.encode(activeToken, "UTF-8")
        val encodedRoom = URLEncoder.encode(activeRoomId, "UTF-8")
        val url = "$wsBase/ws/chat?token=$encodedToken&roomId=$encodedRoom"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $activeToken")
            .build()

        webSocket = okHttp.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (disposed.get()) {
                    webSocket.close(1000, "disposed")
                    return
                }
                reconnectAttempts = 0
                _connectionStatus.value = ChatConnectionStatus.CONNECTED
                if (activeRoomId.isNotBlank()) {
                    subscribeRoom(activeRoomId)
                }
                startHeartbeat()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingJson(text)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                heartbeatJob?.cancel()
                if (!disposed.get()) {
                    scheduleReconnect()
                } else {
                    _connectionStatus.value = ChatConnectionStatus.DISCONNECTED
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                heartbeatJob?.cancel()
                if (!disposed.get()) {
                    scheduleReconnect()
                } else {
                    _connectionStatus.value = ChatConnectionStatus.DISCONNECTED
                }
            }
        })
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (!disposed.get()) {
                delay(22_000L)
                if (disposed.get()) break
                sendJson(JSONObject().apply {
                    put("type", "PING")
                    if (activeRoomId.isNotBlank()) put("roomId", activeRoomId)
                })
            }
        }
    }

    private fun scheduleReconnect() {
        if (disposed.get()) return
        reconnectJob?.cancel()
        reconnectAttempts = (reconnectAttempts + 1).coerceAtMost(6)
        _connectionStatus.value = ChatConnectionStatus.RECONNECTING
        val delayMs = (1500L * (1 shl (reconnectAttempts - 1))).coerceAtMost(20_000L)
        reconnectJob = scope.launch {
            delay(delayMs)
            if (!disposed.get()) {
                openSocket()
            }
        }
    }

    private fun sendJson(obj: JSONObject) {
        try {
            webSocket?.send(obj.toString())
        } catch (_: Throwable) {
        }
    }

    private fun handleIncomingJson(raw: String) {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val type = obj.optString("type", "").trim().uppercase()
        val roomId = obj.optString("roomId", activeRoomId).trim()
        val base = activeBaseUrl.ifBlank { AdminAuthClient.baseUrlOrNull().orEmpty() }

        when (type) {
            "CONNECTED" -> {
                _events.tryEmit(
                    ChatSocketEvent.Connected(
                        roomId = roomId,
                        serverNowMs = obj.optLong("serverNowMs", System.currentTimeMillis())
                    )
                )
            }
            "SUBSCRIBED" -> {
                _events.tryEmit(
                    ChatSocketEvent.Subscribed(
                        roomId = roomId,
                        onlineCount = obj.optInt("onlineCount", 1)
                    )
                )
            }
            "MESSAGE_CREATED" -> {
                val msgObj = obj.optJSONObject("message") ?: return
                val mapped = PortalJsonMappers.mapChatMessage(msgObj, roomId, base)
                _events.tryEmit(ChatSocketEvent.MessageCreated(roomId, mapped))
            }
            "MESSAGE_UPDATED" -> {
                val msgObj = obj.optJSONObject("message") ?: return
                val mapped = PortalJsonMappers.mapChatMessage(msgObj, roomId, base)
                _events.tryEmit(ChatSocketEvent.MessageUpdated(roomId, mapped))
            }
            "MESSAGE_DELETED" -> {
                val messageId = obj.optString("messageId", "").trim()
                if (messageId.isNotBlank()) {
                    _events.tryEmit(ChatSocketEvent.MessageDeleted(roomId, messageId))
                }
            }
            "REACTION_UPDATED" -> {
                val messageId = obj.optString("messageId", "").trim()
                val reactionsObj = obj.optJSONObject("reactions")
                val reactionsMap = buildMap<String, List<String>> {
                    if (reactionsObj != null) {
                        val keys = reactionsObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val arr = reactionsObj.optJSONArray(k) ?: JSONArray()
                            val users = buildList {
                                for (i in 0 until arr.length()) {
                                    arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                                }
                            }
                            if (users.isNotEmpty()) put(k, users)
                        }
                    }
                }
                if (messageId.isNotBlank()) {
                    _events.tryEmit(ChatSocketEvent.ReactionUpdated(roomId, messageId, reactionsMap))
                }
            }
            "ROOM_READ" -> {
                val arr = obj.optJSONArray("readMessageIds") ?: JSONArray()
                val ids = buildList {
                    for (i in 0 until arr.length()) {
                        arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                _events.tryEmit(
                    ChatSocketEvent.RoomRead(
                        roomId = roomId,
                        readMessageIds = ids,
                        readerPublicUsername = obj.optString("readerPublicUsername", ""),
                        updatedCount = obj.optInt("updatedCount", ids.size)
                    )
                )
            }
            "PRESENCE_UPDATED" -> {
                _events.tryEmit(
                    ChatSocketEvent.PresenceUpdated(
                        roomId = roomId,
                        onlineCount = obj.optInt("onlineCount", 1)
                    )
                )
            }
            "TYPING_UPDATE" -> {
                _events.tryEmit(
                    ChatSocketEvent.TypingUpdate(
                        roomId = roomId,
                        displayName = obj.optString("displayName", ""),
                        publicUsername = obj.optString("publicUsername", ""),
                        isTyping = obj.optBoolean("isTyping", false),
                        atMs = obj.optLong("atMs", System.currentTimeMillis())
                    )
                )
            }
            "ACCESS_REVOKED" -> {
                _events.tryEmit(
                    ChatSocketEvent.AccessRevoked(
                        roomId = roomId,
                        reason = obj.optString("reason", "دسترسی شما به این اتاق گفتگو لغو شد."),
                        status = obj.optString("status", "REVOKED")
                    )
                )
                if (roomId.isBlank()) {
                    disconnect()
                }
            }
            "TEAM_FORUM_ACCESS_UPDATED" -> {
                _events.tryEmit(
                    ChatSocketEvent.TeamForumAccessUpdated(
                        roomId = roomId.ifBlank { com.example.data.model.SeedData.TEAM_FORUM_ROOM_ID },
                        canAccess = obj.optBoolean("canAccess", false),
                        accessStatus = obj.optString("accessStatus", "NONE"),
                        reason = obj.optString("reason", "")
                    )
                )
            }
            "ROOM_ACCESS_DENIED" -> {
                _events.tryEmit(
                    ChatSocketEvent.RoomAccessDenied(
                        roomId = roomId,
                        code = obj.optString("code", "FORBIDDEN"),
                        message = obj.optString("message", "دسترسی به این اتاق گفتگو مجاز نیست.")
                    )
                )
            }
        }
    }
}
