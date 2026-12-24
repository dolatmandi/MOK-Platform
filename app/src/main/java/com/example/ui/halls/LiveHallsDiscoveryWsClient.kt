package com.example.ui.halls

import com.example.auth.MusicHallsApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real-time discovery WebSocket client connecting to `/ws/hall-live?channel=discovery`.
 * Emits authoritative refresh triggers on hall/live/theme updates and immediate theme/viewer patches.
 */
class LiveHallsDiscoveryWsClient(
    private val onRefreshNeeded: () -> Unit,
    private val onThemeUpdated: (LiveHallsThemeConfig) -> Unit,
    private val onViewerSummary: (hallId: String, liveId: String, viewerCount: Int) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val disposed = AtomicBoolean(false)
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0

    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    fun connect() {
        if (disposed.get()) return
        val httpBase = MusicHallsApiClient.baseUrl().trimEnd('/')
        val wsBase = when {
            httpBase.startsWith("https://", ignoreCase = true) -> "wss://" + httpBase.removePrefix("https://")
            httpBase.startsWith("http://", ignoreCase = true) -> "ws://" + httpBase.removePrefix("http://")
            else -> httpBase
        }
        val req = Request.Builder()
            .url("$wsBase/ws/hall-live?channel=discovery")
            .build()

        runCatching { webSocket?.cancel() }
        webSocket = client.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val wasReconnect = reconnectAttempts > 0
                    reconnectAttempts = 0
                    if (wasReconnect) {
                        onRefreshNeeded()
                    }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val json = runCatching { JSONObject(text) }.getOrNull() ?: return
                    when (json.optString("type").uppercase()) {
                        "HALL_CREATED",
                        "HALL_UPDATED",
                        "HALL_DELETED",
                        "HALL_ARCHIVED",
                        "HALL_SCHEDULED",
                        "HALL_STATUS_CHANGED",
                        "HALL_LIVE_STARTED",
                        "HALL_LIVE_ENDED" -> onRefreshNeeded()
                        "HALL_THEME_UPDATED" -> {
                            val themeObj = json.optJSONObject("theme")
                            if (themeObj != null) {
                                val parsed = LiveHallsThemeConfig.fromJson(themeObj)
                                LiveHallsThemeHolder.current = parsed
                                onThemeUpdated(parsed)
                            } else {
                                onRefreshNeeded()
                            }
                        }
                        "LIVE_VIEWERS_SUMMARY" -> {
                            val hallId = json.optString("hall_id")
                            val liveId = json.optString("live_id")
                            val count = json.optInt("viewer_count", 0).coerceAtLeast(0)
                            if (hallId.isNotBlank() && liveId.isNotBlank()) {
                                onViewerSummary(hallId, liveId, count)
                            }
                        }
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    scheduleReconnect()
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (!disposed.get()) scheduleReconnect()
                }
            }
        )
    }

    private fun scheduleReconnect() {
        if (disposed.get()) return
        if (reconnectJob?.isActive == true) return
        val attempt = reconnectAttempts.coerceAtMost(5)
        reconnectAttempts += 1
        val delayMs = (1500L * (1L shl attempt)).coerceAtMost(20_000L)
        reconnectJob = scope.launch {
            delay(delayMs)
            if (!disposed.get()) connect()
        }
    }

    fun dispose() {
        if (!disposed.compareAndSet(false, true)) return
        reconnectJob?.cancel()
        runCatching { webSocket?.close(1000, "dispose") }
        webSocket = null
        scope.cancel()
        runCatching { client.dispatcher.executorService.shutdown() }
    }
}
