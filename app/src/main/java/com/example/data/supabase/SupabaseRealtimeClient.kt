package com.example.data.supabase

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class SupabaseRealtimeEvent(
    val table: String,
    val eventType: String, // INSERT, UPDATE, DELETE
    val record: JSONObject = JSONObject(),
    val oldRecord: JSONObject = JSONObject()
)

class SupabaseRealtimeClient(
    private val okHttpClient: OkHttpClient = defaultOkHttpClient()
) {
    private val _events = MutableSharedFlow<SupabaseRealtimeEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<SupabaseRealtimeEvent> = _events.asSharedFlow()

    private val refCounter = AtomicLong(1L)
    private var activeWebSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var currentJwt: String = ""

    fun connect(
        jwt: String,
        scope: CoroutineScope,
        tables: List<String> = DEFAULT_TABLES,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ) {
        if (!SupabaseConfig.isSupabaseConfigured(overrideBaseUrl, overridePublishableKey)) return
        if (!SupabaseConfig.isValidJwt(jwt)) return
        val wsUrl = SupabaseConfig.realtimeWebSocketUrlOrNull(overrideBaseUrl, overridePublishableKey) ?: return

        if (activeWebSocket != null && currentJwt == jwt.trim()) {
            return
        }
        disconnect()
        currentJwt = jwt.trim()

        val request = Request.Builder().url(wsUrl).build()
        val ws = okHttpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    tables.forEach { table ->
                        val ref = refCounter.getAndIncrement().toString()
                        val joinFrame = JSONObject().apply {
                            put("topic", "realtime:public:$table")
                            put("event", "phx_join")
                            put("ref", ref)
                            put("payload", JSONObject().apply {
                                put("config", JSONObject().apply {
                                    put(
                                        "postgres_changes",
                                        JSONArray().put(
                                            JSONObject().apply {
                                                put("event", "*")
                                                put("schema", "public")
                                                put("table", table)
                                            }
                                        )
                                    )
                                })
                                put("access_token", currentJwt)
                            })
                        }
                        webSocket.send(joinFrame.toString())
                    }
                    heartbeatJob?.cancel()
                    heartbeatJob = scope.launch(Dispatchers.IO) {
                        while (isActive && activeWebSocket === webSocket) {
                            delay(HEARTBEAT_INTERVAL_MS)
                            val hb = JSONObject().apply {
                                put("topic", "phoenix")
                                put("event", "heartbeat")
                                put("payload", JSONObject())
                                put("ref", refCounter.getAndIncrement().toString())
                            }
                            if (!webSocket.send(hb.toString())) break
                        }
                    }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    parseRealtimeFrame(text)?.let { evt ->
                        _events.tryEmit(evt)
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (activeWebSocket === webSocket) {
                        heartbeatJob?.cancel()
                        activeWebSocket = null
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (activeWebSocket === webSocket) {
                        heartbeatJob?.cancel()
                        activeWebSocket = null
                    }
                }
            }
        )
        activeWebSocket = ws
    }

    fun disconnect() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        activeWebSocket?.close(1000, "client_disconnect")
        activeWebSocket = null
        currentJwt = ""
    }

    companion object {
        const val HEARTBEAT_INTERVAL_MS = 25_000L

        val DEFAULT_TABLES = listOf(
            "chat_messages",
            "notifications",
            "support_tickets",
            "support_ticket_messages",
            "news_posts",
            "news_comments",
            "suggestions"
        )

        private fun defaultOkHttpClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(25, TimeUnit.SECONDS)
                .build()

        fun parseRealtimeFrame(rawJson: String): SupabaseRealtimeEvent? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val event = root.optString("event", "")
            val payload = root.optJSONObject("payload") ?: return null
            val topic = root.optString("topic", "")
            val fallbackTable = topic.substringAfterLast(':', "")

            if (event == "postgres_changes") {
                val data = payload.optJSONObject("data") ?: return null
                val type = data.optString("type", "").uppercase()
                if (type !in setOf("INSERT", "UPDATE", "DELETE")) return null
                val table = data.optString("table", fallbackTable).trim()
                if (table.isBlank()) return null
                return SupabaseRealtimeEvent(
                    table = table,
                    eventType = type,
                    record = data.optJSONObject("record") ?: JSONObject(),
                    oldRecord = data.optJSONObject("old_record") ?: JSONObject()
                )
            }

            val directType = event.uppercase()
            if (directType in setOf("INSERT", "UPDATE", "DELETE")) {
                val table = payload.optString("table", fallbackTable).trim()
                if (table.isBlank()) return null
                return SupabaseRealtimeEvent(
                    table = table,
                    eventType = directType,
                    record = payload.optJSONObject("record") ?: JSONObject(),
                    oldRecord = payload.optJSONObject("old_record") ?: JSONObject()
                )
            }
            return null
        }
    }
}
