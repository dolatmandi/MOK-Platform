package com.example

import com.example.data.model.LiveRoomIceServer
import com.example.video.MokLiveKitConfigHelper
import com.example.video.MokRtcErrorKind
import com.example.video.MokWebRtcDiagnostics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class MokLiveKitTurnConfigTest {

    @Test
    fun shouldPassCustomIceServers_avoidsDuplicationWhenLiveKitManagesTurn() {
        val sampleServers = listOf(
            LiveRoomIceServer(
                urls = listOf("turn:5.160.203.192:3478?transport=udp", "turn:5.160.203.192:3478?transport=tcp"),
                username = "1700043200:u42",
                credential = "redacted-test-credential"
            )
        )
        assertFalse(
            MokLiveKitConfigHelper.shouldPassCustomIceServersToLiveKit(
                iceConfigSource = "LIVEKIT_SERVER",
                iceServers = sampleServers
            )
        )
        assertTrue(
            MokLiveKitConfigHelper.shouldPassCustomIceServersToLiveKit(
                iceConfigSource = "BACKEND_TURN_REST",
                iceServers = sampleServers
            )
        )
        assertFalse(
            MokLiveKitConfigHelper.shouldPassCustomIceServersToLiveKit(
                iceConfigSource = "BACKEND_TURN_REST",
                iceServers = emptyList()
            )
        )
    }

    @Test
    fun isTurnCredentialExpired_respectsRefreshBuffer() {
        val nowMs = 1_700_000_000_000L
        val nowSec = nowMs / 1000L
        assertFalse(MokLiveKitConfigHelper.isTurnCredentialExpired(0L, nowMs))
        assertTrue(MokLiveKitConfigHelper.isTurnCredentialExpired(nowSec + 100L, nowMs, bufferSec = 300L))
        assertFalse(MokLiveKitConfigHelper.isTurnCredentialExpired(nowSec + 3_600L, nowMs, bufferSec = 300L))
    }

    @Test
    fun summarizeIceServers_redactsCredentialsAndFlagsPresence() {
        val secretCredential = "SUPER_SECRET_SHOULD_NOT_APPEAR"
        val secretUser = "1700043200:secret_user_id"
        val summary = MokWebRtcDiagnostics.summarizeIceServers(
            listOf(
                LiveRoomIceServer(urls = listOf("stun:stun.l.google.com:19302")),
                LiveRoomIceServer(
                    urls = listOf(
                        "turn:5.160.203.192:3478?transport=udp",
                        "turn:5.160.203.192:3478?transport=tcp"
                    ),
                    username = secretUser,
                    credential = secretCredential
                ),
                LiveRoomIceServer(urls = listOf("turn:5.160.203.192:3478?transport=udp"))
            )
        )
        assertFalse(summary.contains(secretCredential))
        assertFalse(summary.contains(secretUser))
        assertTrue(summary.contains("turn:5.160.203.192:3478?transport=udp[auth=present]"))
        assertTrue(summary.contains("turn:5.160.203.192:3478?transport=tcp[auth=present]"))
        assertTrue(summary.contains("turn:5.160.203.192:3478?transport=udp[auth=MISSING]"))
    }

    @Test
    fun sanitizeEndpointHost_stripsPathAndQueryTokens() {
        assertEquals(
            "ws://5.160.203.192:7880",
            MokWebRtcDiagnostics.sanitizeEndpointHost("ws://5.160.203.192:7880/livekit/?access_token=SECRET_JWT")
        )
        assertEquals(
            "wss://live.example.com",
            MokWebRtcDiagnostics.sanitizeEndpointHost("wss://live.example.com/rtc?token=abc")
        )
        assertEquals("<empty>", MokWebRtcDiagnostics.sanitizeEndpointHost("   "))
    }

    @Test
    fun classifyError_mapsErrorsToActionableKinds() {
        assertEquals(
            MokRtcErrorKind.TURN_AUTH_ERROR,
            MokWebRtcDiagnostics.classifyError(RuntimeException("TURN 401 unauthorized credential"))
        )
        assertEquals(
            MokRtcErrorKind.AUTH_FORBIDDEN,
            MokWebRtcDiagnostics.classifyError(RuntimeException("HTTP 403 invalid token"))
        )
        assertEquals(
            MokRtcErrorKind.TIMEOUT,
            MokWebRtcDiagnostics.classifyError(SocketTimeoutException("connect timed out"))
        )
        assertEquals(
            MokRtcErrorKind.DNS_ERROR,
            MokWebRtcDiagnostics.classifyError(UnknownHostException("Unable to resolve host"))
        )
    }

    @Test
    fun candidatePathAndCounter_distinguishDirectFromRelay() {
        assertEquals("DIRECT", MokWebRtcDiagnostics.classifyCandidatePath("host", "srflx"))
        assertEquals("RELAY", MokWebRtcDiagnostics.classifyCandidatePath("relay", "host"))
        assertEquals("RELAY", MokWebRtcDiagnostics.classifyCandidatePath("srflx", "relay"))
        assertEquals("UNKNOWN", MokWebRtcDiagnostics.classifyCandidatePath("unknown", "unknown"))

        val counter = MokWebRtcDiagnostics.CandidateCounter()
        assertEquals(
            "host",
            counter.record("candidate:1 1 udp 2122260223 192.168.1.5 52000 typ host generation 0")
        )
        assertEquals(
            "srflx",
            counter.record("candidate:2 1 udp 1686052607 5.160.1.1 52001 typ srflx raddr 192.168.1.5 rport 52000")
        )
        assertEquals(
            "relay",
            counter.record("candidate:3 1 udp 41885439 5.160.203.192 55012 typ relay raddr 5.160.1.1 rport 52001")
        )
        assertEquals("total=3, host=1, srflx=1, relay=1", counter.snapshot())
    }
}
