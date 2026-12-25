package com.example.ui.halls

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.auth.MusicHallsApiClient
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveKitHallFixTest {

    @Test
    fun parseSfu_validHostResponse_parsesAllFieldsAndValidates() {
        val json = JSONObject().apply {
            put("sfuMode", "LIVEKIT_SFU")
            put("sfuUrl", "ws://5.160.203.192:7880")
            put("sfuRoomName", "hall_h1_live_l1")
            put("sfuToken", "sample.test.jwt-placeholder")
            put("canPublish", true)
            put("canSubscribe", true)
            put("canPublishData", true)
            put("canPublishSources", JSONArray().put("camera").put("microphone"))
            put("signalingPath", "/ws/hall-live")
            put("iceTransportPolicy", "all")
            put("iceConfigSource", "coturn")
            put("turnConfigured", true)
            put("turnExpiresAt", 1790000000L)
            put(
                "iceServers",
                JSONArray().put(
                    JSONObject().apply {
                        put("urls", JSONArray().put("stun:stun.l.google.com:19302"))
                        put("username", "user")
                        put("credential", "pass")
                    }
                )
            )
        }

        val sfu = MusicHallsApiClient.parseSfu(json)
        assertEquals("LIVEKIT_SFU", sfu.sfuMode)
        assertEquals("ws://5.160.203.192:7880", sfu.sfuUrl)
        assertEquals("hall_h1_live_l1", sfu.sfuRoomName)
        assertEquals("sample.test.jwt-placeholder", sfu.sfuToken)
        assertTrue(sfu.canPublish)
        assertTrue(sfu.canSubscribe)
        assertTrue(sfu.canPublishData)
        assertTrue(sfu.canPublishSourcesPresent)
        assertEquals(listOf("camera", "microphone"), sfu.canPublishSources)
        assertTrue(sfu.canPublishCamera)
        assertTrue(sfu.canPublishMicrophone)
        assertEquals("/ws/hall-live", sfu.signalingPath)
        assertEquals("all", sfu.iceTransportPolicy)
        assertEquals("coturn", sfu.iceConfigSource)
        assertTrue(sfu.turnConfigured)
        assertEquals(1790000000L, sfu.turnExpiresAt)
        assertEquals(1, sfu.iceServers.size)
        assertEquals(HallSfuConfigValidation.Valid, sfu.validateForLiveKit())
    }

    @Test
    fun parseSfu_validViewerResponse_preservesFalseCanPublishAndEmptySources() {
        val json = JSONObject().apply {
            put("sfuMode", "LIVEKIT_SFU")
            put("sfuUrl", "ws://5.160.203.192:7880")
            put("sfuRoomName", "hall_h1_live_l1")
            put("sfuToken", "viewer.test.token")
            put("canPublish", false)
            put("canSubscribe", true)
            put("canPublishData", true)
            put("canPublishSources", JSONArray())
            put("signalingPath", "/ws/hall-live")
            put("iceTransportPolicy", "relay")
            put("iceConfigSource", "server")
            put("turnConfigured", false)
        }

        val sfu = MusicHallsApiClient.parseSfu(json)
        assertFalse(sfu.canPublish)
        assertTrue(sfu.canSubscribe)
        assertTrue(sfu.canPublishData)
        assertTrue(sfu.canPublishSourcesPresent)
        assertTrue(sfu.canPublishSources.isEmpty())
        assertFalse(sfu.canPublishCamera)
        assertFalse(sfu.canPublishMicrophone)
        assertFalse(sfu.turnConfigured)
        assertEquals("relay", sfu.iceTransportPolicy)
        assertEquals(HallSfuConfigValidation.Valid, sfu.validateForLiveKit())
    }

    @Test
    fun parseSfu_preservesExplicitFalseBooleans() {
        val json = JSONObject().apply {
            put("sfuMode", "LIVEKIT_SFU")
            put("sfuUrl", "ws://5.160.203.192:7880")
            put("sfuRoomName", "room_false")
            put("sfuToken", "tok_false")
            put("canPublish", false)
            put("canSubscribe", false)
            put("canPublishData", false)
            put("turnConfigured", false)
        }

        val sfu = MusicHallsApiClient.parseSfu(json)
        assertFalse(sfu.canPublish)
        assertFalse(sfu.canSubscribe)
        assertFalse(sfu.canPublishData)
        assertFalse(sfu.turnConfigured)
        // Legacy omitted canPublishSources still respects canPublish == false
        assertFalse(sfu.canPublishSourcesPresent)
        assertFalse(sfu.canPublishCamera)
        assertFalse(sfu.canPublishMicrophone)
    }

    @Test
    fun parseSfu_canPublishSourcesVariants_workCorrectly() {
        val micOnly = MusicHallsApiClient.parseSfu(
            JSONObject().apply {
                put("sfuMode", "LIVEKIT_SFU")
                put("sfuUrl", "ws://5.160.203.192:7880")
                put("sfuRoomName", "r1")
                put("sfuToken", "t1")
                put("canPublish", true)
                put("canPublishSources", JSONArray().put("microphone"))
            }
        )
        assertFalse(micOnly.canPublishCamera)
        assertTrue(micOnly.canPublishMicrophone)

        val explicitEmpty = MusicHallsApiClient.parseSfu(
            JSONObject().apply {
                put("sfuMode", "LIVEKIT_SFU")
                put("sfuUrl", "ws://5.160.203.192:7880")
                put("sfuRoomName", "r2")
                put("sfuToken", "t2")
                put("canPublish", true)
                put("canPublishSources", JSONArray())
            }
        )
        assertTrue(explicitEmpty.canPublishSourcesPresent)
        assertFalse(explicitEmpty.canPublishCamera)
        assertFalse(explicitEmpty.canPublishMicrophone)

        val omittedLegacy = MusicHallsApiClient.parseSfu(
            JSONObject().apply {
                put("sfuMode", "LIVEKIT_SFU")
                put("sfuUrl", "ws://5.160.203.192:7880")
                put("sfuRoomName", "r3")
                put("sfuToken", "t3")
                put("canPublish", true)
            }
        )
        assertFalse(omittedLegacy.canPublishSourcesPresent)
        assertTrue(omittedLegacy.canPublishCamera)
        assertTrue(omittedLegacy.canPublishMicrophone)
    }

    @Test
    fun parseSfu_handlesNullMalformedAndUnexpectedTypesWithoutCrashing() {
        val nullParsed = MusicHallsApiClient.parseSfu(null)
        assertEquals("", nullParsed.sfuMode)
        assertEquals("", nullParsed.sfuUrl)
        assertEquals("", nullParsed.sfuToken)
        assertEquals("", nullParsed.sfuRoomName)
        assertFalse(nullParsed.canPublish)

        val badJson = JSONObject().apply {
            put("sfuMode", JSONObject.NULL)
            put("sfuUrl", "null")
            put("sfuToken", JSONObject().put("nested", true))
            put("sfuRoomName", JSONArray().put("x"))
            put("canPublish", "maybe")
            put("canSubscribe", JSONObject().put("x", 1))
            put("canPublishData", "not_bool")
            put("canPublishSources", "camera")
            put("signalingPath", JSONObject.NULL)
            put("iceTransportPolicy", 12345)
            put("iceConfigSource", JSONArray())
            put("turnConfigured", "invalid")
            put("turnExpiresAt", "not-a-number")
            put(
                "iceServers",
                JSONArray()
                    .put("bad-entry")
                    .put(JSONObject.NULL)
                    .put(JSONObject().put("urls", JSONObject().put("bad", true)))
                    .put(
                        JSONObject().apply {
                            put("urls", "stun:valid.example.com:3478")
                            put("username", "u")
                            put("credential", "p")
                        }
                    )
            )
        }

        val parsed = MusicHallsApiClient.parseSfu(badJson)
        assertEquals("", parsed.sfuMode)
        assertEquals("", parsed.sfuUrl)
        assertEquals("", parsed.sfuToken)
        assertEquals("", parsed.sfuRoomName)
        assertFalse(parsed.canPublish)
        assertTrue(parsed.canSubscribe)
        assertTrue(parsed.canPublishData)
        assertFalse(parsed.turnConfigured)
        assertEquals(0L, parsed.turnExpiresAt)
        assertEquals(1, parsed.iceServers.size)
        assertEquals(listOf("stun:valid.example.com:3478"), parsed.iceServers.first().urls)
    }

    @Test
    fun parseLive_preservesFalseCommentsEnabledAndHandlesNulls() {
        val liveJson = JSONObject().apply {
            put("live_id", "live_123")
            put("hall_id", "hall_1")
            put("title", "Test Live")
            put("status", "LIVE")
            put("viewer_count", 7)
            put("comments_enabled", false)
            put("host_display_name", JSONObject.NULL)
        }

        val parsed = MusicHallsApiClient.parseLive(liveJson)
        assertNotNull(parsed)
        assertEquals("live_123", parsed!!.liveId)
        assertEquals("hall_1", parsed.hallId)
        assertEquals("LIVE", parsed.status)
        assertEquals(7, parsed.viewerCount)
        assertFalse(parsed.commentsEnabled)
        assertEquals("", parsed.hostDisplayName)
    }

    @Test
    fun validateForLiveKit_distinguishesEveryErrorCode() {
        val base = MusicHallSfuInfo(
            sfuMode = "LIVEKIT_SFU",
            sfuUrl = "ws://5.160.203.192:7880",
            sfuRoomName = "room_ok",
            sfuToken = "token_ok"
        )
        assertEquals(HallSfuConfigValidation.Valid, base.validateForLiveKit())

        val missingMode = base.copy(sfuMode = "").validateForLiveKit() as HallSfuConfigValidation.Invalid
        assertEquals(HallSfuConfigErrorCode.MISSING_SFU_MODE, missingMode.code)
        assertTrue(missingMode.userMessageFa.contains("sfuMode is missing"))

        val invalidMode = base.copy(sfuMode = "WEBRTC_P2P").validateForLiveKit() as HallSfuConfigValidation.Invalid
        assertEquals(HallSfuConfigErrorCode.INVALID_SFU_MODE, invalidMode.code)
        assertTrue(invalidMode.userMessageFa.contains("sfuMode=WEBRTC_P2P"))

        val missingUrl = base.copy(sfuUrl = "  ").validateForLiveKit() as HallSfuConfigValidation.Invalid
        assertEquals(HallSfuConfigErrorCode.MISSING_SFU_URL, missingUrl.code)
        assertTrue(missingUrl.userMessageFa.contains("sfuUrl is missing"))

        val invalidUrl = base.copy(sfuUrl = "http://5.160.203.192:7880").validateForLiveKit() as HallSfuConfigValidation.Invalid
        assertEquals(HallSfuConfigErrorCode.INVALID_SFU_URL, invalidUrl.code)

        val missingToken = base.copy(sfuToken = "").validateForLiveKit() as HallSfuConfigValidation.Invalid
        assertEquals(HallSfuConfigErrorCode.MISSING_SFU_TOKEN, missingToken.code)
        assertTrue(missingToken.userMessageFa.contains("sfuToken is missing"))

        val missingRoom = base.copy(sfuRoomName = "").validateForLiveKit() as HallSfuConfigValidation.Invalid
        assertEquals(HallSfuConfigErrorCode.MISSING_SFU_ROOM_NAME, missingRoom.code)
        assertTrue(missingRoom.userMessageFa.contains("sfuRoomName is missing"))
    }

    @Test
    fun hallLiveJoinHandoff_isOneShotRoleScopedAndExpires() {
        HallLiveJoinHandoff.clear()
        val samplePayload = HallLiveJoinPayload(
            live = MusicHallLiveSession(liveId = "live_1", hallId = "hall_1", status = "LIVE"),
            sfu = MusicHallSfuInfo(
                sfuMode = "LIVEKIT_SFU",
                sfuUrl = "ws://5.160.203.192:7880",
                sfuRoomName = "room_1",
                sfuToken = "tok_1",
                canPublish = true
            ),
            comments = emptyList(),
            likesCount = 0,
            isLiked = false,
            serverNowEpochMs = 1_000L
        )
        // Host handoff cannot be consumed by Viewer
        HallLiveJoinHandoff.put("hall_1", "live_1", isHost = true, payload = samplePayload, nowMs = 1_000L)
        assertEquals(null, HallLiveJoinHandoff.consume("hall_1", "live_1", isHost = false, nowMs = 2_000L))

        // Consumed once by matching Host, then empty
        HallLiveJoinHandoff.put("hall_1", "live_1", isHost = true, payload = samplePayload, nowMs = 1_000L)
        val first = HallLiveJoinHandoff.consume("hall_1", "live_1", isHost = true, nowMs = 2_000L)
        assertNotNull(first)
        assertTrue(first!!.sfu.canPublish)
        assertEquals(null, HallLiveJoinHandoff.consume("hall_1", "live_1", isHost = true, nowMs = 2_500L))

        // Expires after TTL (60s)
        HallLiveJoinHandoff.put("hall_1", "live_1", isHost = false, payload = samplePayload, nowMs = 1_000L)
        assertEquals(null, HallLiveJoinHandoff.consume("hall_1", "live_1", isHost = false, nowMs = 62_000L))
    }

    @Test
    fun engine_invalidSfuConfigs_transitionToErrorWithoutFallbackAndAreIdempotent() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val invalidConfigs = listOf(
            MusicHallSfuInfo(sfuMode = "", sfuUrl = "ws://5.160.203.192:7880", sfuRoomName = "r", sfuToken = "t"),
            MusicHallSfuInfo(sfuMode = "WEBRTC_SFU_SIGNALING", sfuUrl = "ws://5.160.203.192:7880", sfuRoomName = "r", sfuToken = "t"),
            MusicHallSfuInfo(sfuMode = "LIVEKIT_SFU", sfuUrl = "", sfuRoomName = "r", sfuToken = "t"),
            MusicHallSfuInfo(sfuMode = "LIVEKIT_SFU", sfuUrl = "ws://5.160.203.192:7880", sfuRoomName = "r", sfuToken = "")
        )

        val seenEngineIds = mutableSetOf<String>()
        invalidConfigs.forEach { badSfu ->
            val engine = HallLiveVideoEngine(
                appContext = app,
                isHost = true,
                baseHttpUrl = "http://5.160.203.192:8080",
                hallId = "hall_1",
                liveId = "live_1",
                authToken = "auth_placeholder",
                sfuInfo = badSfu,
                onLiveComment = {},
                onCommentDeleted = {},
                onFloatingHeart = {},
                onLiveStatusChanged = { _, _, _ -> }
            )
            assertFalse(engine.usesLiveKitSfu)
            assertTrue(seenEngineIds.add(engine.engineId))

            engine.start()
            // Second start must be a safe idempotent no-op
            engine.start()

            assertEquals(HallLiveConnState.ERROR, engine.connState.value)
            assertNotNull(engine.connectionError.value)
            assertTrue(engine.connectionError.value!!.isNotBlank())

            // Double release must be a safe no-op
            engine.release("TEST_FIRST")
            engine.release("TEST_SECOND")
        }

        assertEquals(invalidConfigs.size, seenEngineIds.size)
        assertNotEquals("", seenEngineIds.first())
    }
}
