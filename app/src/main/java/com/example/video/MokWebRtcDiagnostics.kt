package com.example.video

import android.util.Log
import com.example.data.model.LiveRoomIceServer
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import livekit.org.webrtc.RTCStatsReport as LkRtcStatsReport
import org.webrtc.RTCStatsReport as NativeRtcStatsReport

enum class MokRtcErrorKind(val userMessageFa: String, val probableCause: String) {
    TURN_AUTH_ERROR(
        userMessageFa = "احراز هویت سرور واسط (TURN) ناموفق بود. لطفاً دوباره وارد اتاق شوید.",
        probableCause = "TURN REST credential mismatch, expired timestamp, or secret mismatch with coturn"
    ),
    AUTH_FORBIDDEN(
        userMessageFa = "احراز هویت اتاق زنده ناموفق بود یا مجوز شما منقضی شده است.",
        probableCause = "LiveKit room token rejected (401/403) or expired"
    ),
    TIMEOUT(
        userMessageFa = "اتصال به اتاق برقرار نشد. لطفاً اینترنت خود را بررسی کنید و دوباره تلاش کنید.",
        probableCause = "ICE/signaling connection timed out (possible CGNAT/4G UDP block or unreachable TURN relay)"
    ),
    DNS_ERROR(
        userMessageFa = "خطا در شناسایی نشانی سرور پخش زنده. لطفاً اینترنت خود را بررسی کنید.",
        probableCause = "DNS resolution failed for LiveKit or signaling host"
    ),
    WS_DISCONNECTED(
        userMessageFa = "ارتباط با سرور اتاق قطع شد. در حال تلاش مجدد...",
        probableCause = "WebSocket signaling connection closed or dropped"
    ),
    NETWORK_ERROR(
        userMessageFa = "اتصال به اتاق برقرار نشد. لطفاً اینترنت خود را بررسی کنید و دوباره تلاش کنید.",
        probableCause = "Underlying network unreachable or reset"
    ),
    UNKNOWN(
        userMessageFa = "اتصال به اتاق برقرار نشد. لطفاً اینترنت خود را بررسی کنید و دوباره تلاش کنید.",
        probableCause = "Unclassified WebRTC/LiveKit connection failure"
    )
}

data class MokCandidatePairSummary(
    val selectedLocalType: String = "unknown",
    val selectedRemoteType: String = "unknown",
    val selectedProtocol: String = "unknown",
    val pathKind: String = "UNKNOWN", // DIRECT | RELAY | UNKNOWN
    val localCandidatesCount: Int = 0,
    val remoteCandidatesCount: Int = 0,
    val relayCandidatesCount: Int = 0,
    val srflxCandidatesCount: Int = 0,
    val hostCandidatesCount: Int = 0
)

/**
 * Secret-safe diagnostic logger for LiveKit SFU & WebRTC connections in MOK.
 *
 * Strictly redacts / omits:
 * - Room JWT tokens
 * - TURN usernames & credentials / passwords
 * - Shared secrets & user personal data
 */
object MokWebRtcDiagnostics {
    const val TAG = "MokRtcDiag"
    const val LIVEKIT_TAG = "LIVEKIT"
    const val TAG_LIVEKIT = "MOK_LIVEKIT"
    const val TAG_MEDIA = "MOK_LIVE_MEDIA"
    const val TAG_STATE = "MOK_LIVE_STATE"
    const val TAG_PERMISSION = "MOK_LIVE_PERMISSION"
    const val TAG_BACKEND = "MOK_LIVE_BACKEND"

    private fun utcTimestamp(): String {
        val ms = System.currentTimeMillis()
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return sdf.format(java.util.Date(ms))
    }

    private fun logTagged(tag: String, level: Int, event: String, error: Throwable? = null) {
        val errDetail = if (error != null) {
            " err=${error.javaClass.simpleName} msg=${sanitizeSensitiveText(error.message.orEmpty())}"
        } else ""
        val clean = sanitizeSensitiveText(event)
        val line = "ts=${utcTimestamp()} $clean$errDetail"
        runCatching {
            when (level) {
                Log.ERROR -> Log.e(tag, line, null)
                Log.WARN -> Log.w(tag, line)
                else -> Log.i(tag, line)
            }
        }
    }

    fun logLiveKit(event: String) {
        val clean = sanitizeSensitiveText(event)
        runCatching { Log.i(LIVEKIT_TAG, "[LIVEKIT] $clean") }
        logTagged(TAG_LIVEKIT, Log.INFO, clean)
    }

    fun logLiveKitWarn(event: String) {
        val clean = sanitizeSensitiveText(event)
        runCatching { Log.w(LIVEKIT_TAG, "[LIVEKIT] $clean") }
        logTagged(TAG_LIVEKIT, Log.WARN, clean)
    }

    fun logLiveKitError(event: String, error: Throwable? = null) {
        val errDetail = if (error != null) {
            " err=${error.javaClass.simpleName} msg=${sanitizeSensitiveText(error.message.orEmpty())}"
        } else ""
        val clean = sanitizeSensitiveText(event)
        runCatching { Log.e(LIVEKIT_TAG, "[LIVEKIT] $clean$errDetail", null) }
        logTagged(TAG_LIVEKIT, Log.ERROR, clean, error)
    }

    fun logMedia(event: String) = logTagged(TAG_MEDIA, Log.INFO, event)
    fun logMediaWarn(event: String) = logTagged(TAG_MEDIA, Log.WARN, event)
    fun logMediaError(event: String, error: Throwable? = null) = logTagged(TAG_MEDIA, Log.ERROR, event, error)

    fun logLiveState(event: String) = logTagged(TAG_STATE, Log.INFO, event)
    fun logLiveStateWarn(event: String) = logTagged(TAG_STATE, Log.WARN, event)
    fun logLiveStateError(event: String, error: Throwable? = null) = logTagged(TAG_STATE, Log.ERROR, event, error)

    fun logPermission(event: String) = logTagged(TAG_PERMISSION, Log.INFO, event)
    fun logPermissionWarn(event: String) = logTagged(TAG_PERMISSION, Log.WARN, event)

    fun logBackend(event: String) = logTagged(TAG_BACKEND, Log.INFO, event)
    fun logBackendWarn(event: String) = logTagged(TAG_BACKEND, Log.WARN, event)
    fun logBackendError(event: String, error: Throwable? = null) = logTagged(TAG_BACKEND, Log.ERROR, event, error)

    private fun sanitizeSensitiveText(raw: String): String {
        if (raw.isEmpty()) return ""
        return raw
            .replace(Regex("""(access_token|sfuToken|authToken|guestToken|token|credential|password|authorization|apiSecret|secret)=([^&\s,]+)""", RegexOption.IGNORE_CASE), "$1=<redacted>")
            .replace(Regex("""Bearer\s+[A-Za-z0-9\-._~+/]+=*""", RegexOption.IGNORE_CASE), "Bearer <redacted>")
            .replace(Regex("""eyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}"""), "<jwt-redacted>")
    }

    fun sanitizeEndpointHost(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return "<empty>"
        return runCatching {
            val uri = URI(clean)
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host.orEmpty()
            val port = if (uri.port > 0) ":${uri.port}" else ""
            if (host.isNotEmpty()) "$scheme://$host$port" else "<invalid>"
        }.getOrElse { "<invalid>" }
    }

    fun summarizeIceServers(servers: List<LiveRoomIceServer>): String {
        if (servers.isEmpty()) return "none"
        return servers.flatMap { srv ->
            val hasAuth = srv.username.isNotBlank() && srv.credential.isNotBlank()
            srv.urls.map { url ->
                val clean = url.trim().substringBefore("?").take(64)
                val transport = url.substringAfter("?transport=", missingDelimiterValue = "")
                    .substringBefore("&")
                    .lowercase()
                val suffix = buildString {
                    if (transport.isNotEmpty()) append("?transport=$transport")
                    if (clean.startsWith("turn", ignoreCase = true)) {
                        append(if (hasAuth) "[auth=present]" else "[auth=MISSING]")
                    }
                }
                "$clean$suffix"
            }
        }.joinToString(", ")
    }

    fun logConnectStart(
        component: String,
        mode: String,
        sfuUrl: String,
        iceConfigSource: String,
        iceTransportPolicy: String,
        turnConfigured: Boolean,
        turnExpiresAtSec: Long,
        iceServers: List<LiveRoomIceServer>
    ) {
        val expiredFlag = MokLiveKitConfigHelper.isTurnCredentialExpired(turnExpiresAtSec)
        val summary = summarizeIceServers(iceServers)
        val endpoint = sanitizeEndpointHost(sfuUrl)
        safeLogI(
            "[$component] connectStart mode=$mode endpoint=$endpoint " +
                "iceSource=${iceConfigSource.ifBlank { "default" }} policy=$iceTransportPolicy " +
                "turnConfigured=$turnConfigured turnExpired=$expiredFlag " +
                "iceCount=${iceServers.size} iceServers=[$summary]"
        )
        logLiveKit(
            "join_url=$endpoint mode=$mode iceSource=${iceConfigSource.ifBlank { "default" }} " +
                "policy=$iceTransportPolicy turnConfigured=$turnConfigured turnExpired=$expiredFlag iceCount=${iceServers.size}"
        )
    }

    fun logState(component: String, stage: String, state: String, extra: String = "") {
        val suffix = if (extra.isNotBlank()) " $extra" else ""
        safeLogI("[$component] $stage=$state$suffix")
    }

    fun logFailure(component: String, stage: String, error: Throwable?, hint: String = "") {
        val kind = classifyError(error)
        val errClass = error?.javaClass?.simpleName ?: "None"
        val hintText = if (hint.isNotBlank()) " hint=$hint" else ""
        safeLogW(
            "[$component] failure stage=$stage kind=${kind.name} err=$errClass " +
                "cause=\"${kind.probableCause}\"$hintText"
        )
        logLiveKitError("connect_error=${kind.name} component=$component stage=$stage$hintText", error)
    }

    fun classifyError(error: Throwable?): MokRtcErrorKind {
        val msg = error?.message.orEmpty().lowercase()
        val name = error?.javaClass?.simpleName.orEmpty().lowercase()
        return when {
            msg.contains("turn") && (msg.contains("401") || msg.contains("auth") || msg.contains("credential")) ->
                MokRtcErrorKind.TURN_AUTH_ERROR
            msg.contains("401") || msg.contains("403") || msg.contains("unauthorized") ||
                msg.contains("forbidden") || msg.contains("invalid token") ->
                MokRtcErrorKind.AUTH_FORBIDDEN
            name.contains("timeout") || msg.contains("timeout") || msg.contains("timed out") ->
                MokRtcErrorKind.TIMEOUT
            name.contains("unknownhost") || msg.contains("unable to resolve host") || msg.contains("dns") ->
                MokRtcErrorKind.DNS_ERROR
            msg.contains("websocket") || msg.contains("socket closed") ->
                MokRtcErrorKind.WS_DISCONNECTED
            name.contains("ioexception") || name.contains("connectexception") ||
                msg.contains("network") || msg.contains("unreachable") || msg.contains("ice") ->
                MokRtcErrorKind.NETWORK_ERROR
            else -> MokRtcErrorKind.UNKNOWN
        }
    }

    fun classifyCandidatePath(localCandidateType: String, remoteCandidateType: String): String {
        val l = localCandidateType.trim().lowercase()
        val r = remoteCandidateType.trim().lowercase()
        return when {
            l == "relay" || r == "relay" -> "RELAY"
            l in setOf("host", "srflx", "prflx") || r in setOf("host", "srflx", "prflx") -> "DIRECT"
            else -> "UNKNOWN"
        }
    }

    fun extractCandidateTypeFromSdp(sdp: String?): String {
        if (sdp.isNullOrBlank()) return "unknown"
        val match = Regex("""\btyp\s+(host|srflx|prflx|relay)\b""", RegexOption.IGNORE_CASE).find(sdp)
        return match?.groupValues?.getOrNull(1)?.lowercase() ?: "unknown"
    }

    fun summarizeLiveKitStats(report: LkRtcStatsReport?): MokCandidatePairSummary {
        if (report == null) return MokCandidatePairSummary()
        return summarizeStatsEntries(
            report.statsMap.values.map { stat ->
                Triple(stat.id, stat.type, stat.members)
            }
        )
    }

    fun summarizeNativeStats(report: NativeRtcStatsReport?): MokCandidatePairSummary {
        if (report == null) return MokCandidatePairSummary()
        return summarizeStatsEntries(
            report.statsMap.values.map { stat ->
                Triple(stat.id, stat.type, stat.members)
            }
        )
    }

    private fun summarizeStatsEntries(
        entries: List<Triple<String, String, Map<String, Any>>>
    ): MokCandidatePairSummary {
        val localCandidates = mutableMapOf<String, Map<String, Any>>()
        val remoteCandidates = mutableMapOf<String, Map<String, Any>>()
        var selectedPair: Map<String, Any>? = null
        var transportSelectedPairId: String? = null
        val pairById = mutableMapOf<String, Map<String, Any>>()

        var relayCount = 0
        var srflxCount = 0
        var hostCount = 0

        for ((id, type, members) in entries) {
            when (type) {
                "local-candidate" -> {
                    localCandidates[id] = members
                    when (members["candidateType"]?.toString()?.lowercase()) {
                        "relay" -> relayCount += 1
                        "srflx" -> srflxCount += 1
                        "host" -> hostCount += 1
                    }
                }
                "remote-candidate" -> {
                    remoteCandidates[id] = members
                }
                "candidate-pair" -> {
                    pairById[id] = members
                    val isNominated = members["nominated"] == true
                    val isSucceeded = members["state"]?.toString()?.equals("succeeded", true) == true
                    if (isNominated && isSucceeded) {
                        selectedPair = members
                    }
                }
                "transport" -> {
                    val selId = members["selectedCandidatePairId"]?.toString()
                    if (!selId.isNullOrBlank()) transportSelectedPairId = selId
                }
            }
        }

        val effectivePair = transportSelectedPairId?.let { pairById[it] } ?: selectedPair
        val localCand = effectivePair?.get("localCandidateId")?.toString()?.let { localCandidates[it] }
        val remoteCand = effectivePair?.get("remoteCandidateId")?.toString()?.let { remoteCandidates[it] }
        val localType = localCand?.get("candidateType")?.toString()?.lowercase() ?: "unknown"
        val remoteType = remoteCand?.get("candidateType")?.toString()?.lowercase() ?: "unknown"
        val protocol = localCand?.get("protocol")?.toString()?.lowercase() ?: "unknown"

        return MokCandidatePairSummary(
            selectedLocalType = localType,
            selectedRemoteType = remoteType,
            selectedProtocol = protocol,
            pathKind = classifyCandidatePath(localType, remoteType),
            localCandidatesCount = localCandidates.size,
            remoteCandidatesCount = remoteCandidates.size,
            relayCandidatesCount = relayCount,
            srflxCandidatesCount = srflxCount,
            hostCandidatesCount = hostCount
        )
    }

    fun logCandidateSummary(component: String, summary: MokCandidatePairSummary) {
        safeLogI(
            "[$component] iceStats path=${summary.pathKind} " +
                "selectedPair=(local=${summary.selectedLocalType}, remote=${summary.selectedRemoteType}, proto=${summary.selectedProtocol}) " +
                "gathered=(totalLocal=${summary.localCandidatesCount}, host=${summary.hostCandidatesCount}, " +
                "srflx=${summary.srflxCandidatesCount}, relay=${summary.relayCandidatesCount}, remote=${summary.remoteCandidatesCount})"
        )
    }

    /** Lightweight per-session counter for gathered ICE candidates (host/srflx/relay). */
    class CandidateCounter {
        private val counts = ConcurrentHashMap<String, AtomicInteger>()

        fun record(sdp: String?): String {
            val type = extractCandidateTypeFromSdp(sdp)
            counts.getOrPut(type) { AtomicInteger(0) }.incrementAndGet()
            return type
        }

        fun snapshot(): String {
            val total = counts.values.sumOf { it.get() }
            val host = counts["host"]?.get() ?: 0
            val srflx = counts["srflx"]?.get() ?: 0
            val relay = counts["relay"]?.get() ?: 0
            return "total=$total, host=$host, srflx=$srflx, relay=$relay"
        }

        fun reset() = counts.clear()
    }

    private fun safeLogI(message: String) {
        runCatching { Log.i(TAG, message) }
    }

    private fun safeLogW(message: String) {
        runCatching { Log.w(TAG, message) }
    }
}
