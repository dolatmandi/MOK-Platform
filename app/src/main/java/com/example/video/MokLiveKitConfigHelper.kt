package com.example.video

import com.example.data.model.LiveRoomIceServer
import io.livekit.android.ConnectOptions
import livekit.org.webrtc.PeerConnection as LkPeerConnection
import org.webrtc.PeerConnection as NativePeerConnection

/**
 * Single source of truth for LiveKit SFU and WebRTC ICE / TURN configuration across all MOK
 * audio/video rooms (`LiveVideoRoomManager`, `HallLiveVideoEngine`, `LiveAudioRoomManager`).
 *
 * Security invariants:
 * - Never embeds any TURN shared secret or hardcoded credentials.
 * - Uses `iceTransportsType = ALL` so Wi-Fi/unrestricted networks keep direct paths while
 *   4G / CGNAT / firewall networks fall back to TURN relay seamlessly.
 * - When the backend reports `iceConfigSource == "LIVEKIT_SERVER"`, avoids duplicating
 *   ICE servers client-side so LiveKit Server's `JoinResponse.ice_servers` stays authoritative.
 */
object MokLiveKitConfigHelper {

    const val ICE_SOURCE_LIVEKIT_SERVER = "LIVEKIT_SERVER"
    const val DEFAULT_CONNECT_TIMEOUT_MS = 20_000L
    const val CREDENTIAL_REFRESH_BUFFER_SEC = 300L

    fun shouldPassCustomIceServersToLiveKit(
        iceConfigSource: String,
        iceServers: List<LiveRoomIceServer>
    ): Boolean {
        if (iceConfigSource.equals(ICE_SOURCE_LIVEKIT_SERVER, ignoreCase = true)) return false
        return iceServers.any { it.urls.isNotEmpty() }
    }

    fun isTurnCredentialExpired(
        turnExpiresAtSec: Long,
        nowMs: Long = System.currentTimeMillis(),
        bufferSec: Long = CREDENTIAL_REFRESH_BUFFER_SEC
    ): Boolean {
        if (turnExpiresAtSec <= 0L) return false
        val nowSec = nowMs / 1000L
        return nowSec + bufferSec >= turnExpiresAtSec
    }

    fun toLiveKitIceServers(servers: List<LiveRoomIceServer>): List<LkPeerConnection.IceServer> {
        return servers.mapNotNull { cfg ->
            val cleanUrls = cfg.urls.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanUrls.isEmpty()) return@mapNotNull null
            val builder = LkPeerConnection.IceServer.builder(cleanUrls)
            if (cfg.username.isNotBlank()) builder.setUsername(cfg.username)
            if (cfg.credential.isNotBlank()) builder.setPassword(cfg.credential)
            builder.createIceServer()
        }
    }

    fun toNativeIceServers(
        servers: List<LiveRoomIceServer>,
        fallbackUrls: List<String> = emptyList()
    ): List<NativePeerConnection.IceServer> {
        val structured = servers.mapNotNull { cfg ->
            val cleanUrls = cfg.urls.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanUrls.isEmpty()) return@mapNotNull null
            val builder = NativePeerConnection.IceServer.builder(cleanUrls)
            if (cfg.username.isNotBlank()) builder.setUsername(cfg.username)
            if (cfg.credential.isNotBlank()) builder.setPassword(cfg.credential)
            builder.createIceServer()
        }
        if (structured.isNotEmpty()) return structured
        return fallbackUrls
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { NativePeerConnection.IceServer.builder(it).createIceServer() }
    }

    fun buildLiveKitConnectOptions(
        autoSubscribe: Boolean,
        iceServers: List<LiveRoomIceServer>,
        iceConfigSource: String,
        iceTransportPolicy: String = "all"
    ): ConnectOptions {
        val useCustomIce = shouldPassCustomIceServersToLiveKit(iceConfigSource, iceServers)
        val lkIceServers = if (useCustomIce) toLiveKitIceServers(iceServers) else emptyList()
        val policy = resolveLiveKitTransportPolicy(iceTransportPolicy)

        // Pass `rtcConfig` only when custom ICE servers or a non-default transport policy (e.g. relay)
        // are required. When LiveKit Server is the sole ICE authority (`iceConfigSource == LIVEKIT_SERVER`
        // and policy is ALL), leave `rtcConfig = null` so LiveKit's `JoinResponse.ice_servers` is untouched.
        val rtcConfig = if (lkIceServers.isNotEmpty() || policy != LkPeerConnection.IceTransportsType.ALL) {
            LkPeerConnection.RTCConfiguration(lkIceServers).apply {
                iceTransportsType = policy
                bundlePolicy = LkPeerConnection.BundlePolicy.MAXBUNDLE
                rtcpMuxPolicy = LkPeerConnection.RtcpMuxPolicy.REQUIRE
                continualGatheringPolicy = LkPeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            }
        } else {
            null
        }

        return ConnectOptions(
            autoSubscribe = autoSubscribe,
            iceServers = lkIceServers.takeIf { it.isNotEmpty() },
            rtcConfig = rtcConfig,
            audio = false,
            video = false
        )
    }

    fun buildNativeRtcConfig(
        servers: List<LiveRoomIceServer>,
        fallbackUrls: List<String> = emptyList(),
        iceTransportPolicy: String = "all"
    ): NativePeerConnection.RTCConfiguration {
        val iceServers = toNativeIceServers(servers, fallbackUrls)
        return NativePeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = NativePeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = NativePeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            iceTransportsType = resolveNativeTransportPolicy(iceTransportPolicy)
        }
    }

    private fun resolveLiveKitTransportPolicy(raw: String): LkPeerConnection.IceTransportsType {
        // Keep ALL as the safe default so direct connections remain active on unrestricted networks.
        return when (raw.trim().lowercase()) {
            "relay" -> LkPeerConnection.IceTransportsType.RELAY
            else -> LkPeerConnection.IceTransportsType.ALL
        }
    }

    private fun resolveNativeTransportPolicy(raw: String): NativePeerConnection.IceTransportsType {
        return when (raw.trim().lowercase()) {
            "relay" -> NativePeerConnection.IceTransportsType.RELAY
            else -> NativePeerConnection.IceTransportsType.ALL
        }
    }
}
