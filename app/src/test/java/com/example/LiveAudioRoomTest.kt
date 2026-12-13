package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.audio.LiveAudioRoomManager
import com.example.audio.LiveAudioTransport
import com.example.audio.LiveAudioTransportListener
import com.example.data.model.AudioModerationAction
import com.example.data.model.AudioParticipantRole
import com.example.data.model.AudioRoomAccessLevel
import com.example.data.model.AudioRoomConnectionState
import com.example.data.model.AudioRoomItem
import com.example.data.model.AudioRoomJoinBundle
import com.example.data.model.AudioRoomParticipant
import com.example.data.model.AudioRoomStatus
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.UserRole
import com.example.ui.components.LiveAudioRoomsSection
import com.example.ui.screens.LiveAudioRoomScreen
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveAudioRoomTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun liveAudioRoomScreen_separatesSpeakersAndListeners_andEnforcesServerMute() {
        val roomState = mutableStateOf(
            AudioRoomItem(
                id = "room_1",
                title = "نشست تخصصی موسیقی کوردی",
                sectionType = SectionType.CLUB,
                sectionId = "club_a",
                sectionTitle = "باشگاه الف",
                accessLevel = AudioRoomAccessLevel.PRIVATE,
                status = AudioRoomStatus.ACTIVE,
                ownerUserId = "u_host",
                ownerName = "استاد کیانی",
                participants = listOf(
                    AudioRoomParticipant(
                        id = "p_host",
                        roomId = "room_1",
                        userId = "u_host",
                        displayName = "استاد کیانی",
                        roomRole = AudioParticipantRole.OWNER,
                        canSpeak = true,
                        isMicOn = true
                    ),
                    AudioRoomParticipant(
                        id = "p_spk",
                        roomId = "room_1",
                        userId = "u_speaker_muted",
                        displayName = "ماهان",
                        roomRole = AudioParticipantRole.SPEAKER,
                        canSpeak = true,
                        isMicOn = false,
                        isServerMuted = true
                    ),
                    AudioRoomParticipant(
                        id = "p_lst",
                        roomId = "room_1",
                        userId = "u_listener_hand",
                        displayName = "رها",
                        roomRole = AudioParticipantRole.LISTENER,
                        canSpeak = false,
                        handRaised = true
                    )
                )
            )
        )
        val moderated = mutableListOf<Pair<String, AudioModerationAction>>()

        val hostSession = PortalAuthSession(
            authenticated = true,
            userId = "u_host",
            displayName = "استاد کیانی",
            role = UserRole.ADMIN
        )

        composeRule.setContent {
            BetmoTheme {
                LiveAudioRoomScreen(
                    room = roomState.value,
                    portalSession = hostSession,
                    connectionState = AudioRoomConnectionState.CONNECTED,
                    speakerphoneOn = true,
                    serverWarning = null,
                    onDismissWarning = {},
                    onToggleHandRaise = {},
                    onToggleMic = {},
                    onToggleSpeakerphone = {},
                    onModerateParticipant = { uid, act -> moderated.add(uid to act) },
                    onLeaveRoom = {}
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("audio_speak_queue_card"))
        composeRule.onNodeWithTag("audio_speak_queue_card").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("audio_speakers_list_header"))
        composeRule.onNodeWithTag("audio_speakers_list_header").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("audio_speaker_row_u_host"))
        composeRule.onNodeWithTag("audio_speaker_row_u_host").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("audio_speaker_row_u_speaker_muted"))
        composeRule.onNodeWithTag("audio_speaker_row_u_speaker_muted").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("audio_listeners_list_header"))
        composeRule.onNodeWithTag("audio_listeners_list_header").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("audio_listener_row_u_listener_hand"))
        composeRule.onNodeWithTag("audio_listener_row_u_listener_hand").assertIsDisplayed()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("audio_speak_queue_card"))
        composeRule.onNodeWithTag("audio_approve_speak_u_listener_hand").performClick()
        assertEquals(listOf("u_listener_hand" to AudioModerationAction.APPROVE_SPEAK), moderated)
    }

    @Test
    fun liveAudioRoomScreen_disablesMicButtonWhenServerMuted() {
        val room = AudioRoomItem(
            id = "room_2",
            title = "جلسه تمرینی",
            sectionType = SectionType.HOUSE,
            sectionId = "house_1",
            status = AudioRoomStatus.ACTIVE,
            ownerUserId = "u_host",
            participants = listOf(
                AudioRoomParticipant(
                    id = "p_muted",
                    roomId = "room_2",
                    userId = "u_muted_user",
                    displayName = "آرش",
                    roomRole = AudioParticipantRole.SPEAKER,
                    canSpeak = true,
                    isMicOn = false,
                    isServerMuted = true
                )
            )
        )

        composeRule.setContent {
            BetmoTheme {
                LiveAudioRoomScreen(
                    room = room,
                    portalSession = PortalAuthSession(authenticated = true, userId = "u_muted_user", displayName = "آرش"),
                    connectionState = AudioRoomConnectionState.CONNECTED,
                    speakerphoneOn = true,
                    serverWarning = null,
                    onDismissWarning = {},
                    onToggleHandRaise = {},
                    onToggleMic = {},
                    onToggleSpeakerphone = {},
                    onModerateParticipant = { _, _ -> },
                    onLeaveRoom = {}
                )
            }
        }

        composeRule.onNodeWithTag("audio_mic_toggle_btn").assertIsNotEnabled()
        composeRule.onNodeWithText("میکروفون توسط مدیر بسته شده", substring = true).assertIsDisplayed()
    }

    @Test
    fun liveAudioRoomsSection_blocksSuspendedMemberFromPrivateRoom() {
        var joinedRoomId: String? = null
        val privateRoom = AudioRoomItem(
            id = "room_priv_1",
            title = "جلسه اختصاصی اعضا",
            sectionType = SectionType.CLUB,
            sectionId = "club_a",
            accessLevel = AudioRoomAccessLevel.PRIVATE,
            status = AudioRoomStatus.ACTIVE,
            ownerUserId = "u_host"
        )

        composeRule.setContent {
            BetmoTheme {
                LiveAudioRoomsSection(
                    sectionType = SectionType.CLUB,
                    sectionId = "club_a",
                    sectionTitle = "باشگاه الف",
                    portalSession = PortalAuthSession(authenticated = true, userId = "u_user"),
                    rooms = listOf(privateRoom),
                    currentSectionStatus = SectionMembershipStatus.SUSPENDED,
                    legacySectionActive = true,
                    onRequireAuth = {},
                    onJoinRoom = { joinedRoomId = it },
                    onCreateRoom = { _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("audio_room_join_btn_room_priv_1").performClick()
        composeRule.onNodeWithTag("audio_room_access_warning").assertIsDisplayed()
        assertEquals(null, joinedRoomId)
    }

    @Test
    fun liveAudioRoomManager_passesCorrectMicGatingFlagsToTransport() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        var lastAllowedState: Boolean? = null
        val fakeTransport = object : LiveAudioTransport {
            override fun connect(
                baseHttpUrl: String,
                token: String,
                joinBundle: AudioRoomJoinBundle,
                currentUserId: String,
                listener: LiveAudioTransportListener
            ) {
                listener.onConnectionStateChanged(AudioRoomConnectionState.CONNECTED)
            }

            override fun setLocalMicrophoneEnabled(enabled: Boolean, canSpeak: Boolean, isServerMuted: Boolean) {
                lastAllowedState = enabled && canSpeak && !isServerMuted
            }

            override fun setSpeakerphoneEnabled(enabled: Boolean) {}
            override fun disconnect() {}
        }

        val manager = LiveAudioRoomManager(ctx) { fakeTransport }
        val dummyRoom = AudioRoomItem(id = "r1", title = "تست", sectionType = SectionType.HALL)
        val dummyPart = AudioRoomParticipant(id = "p1", roomId = "r1", userId = "u1", displayName = "تست")
        manager.startSession(
            baseUrl = "http://127.0.0.1:8787",
            token = "tok",
            joinBundle = AudioRoomJoinBundle(dummyRoom, dummyPart, com.example.data.model.SfuJoinCredentials()),
            currentUserId = "u1",
            onRoomUpdated = {},
            onRoomEndedOrKicked = {}
        )

        manager.updateMicState(enabled = true, canSpeak = false, isServerMuted = false)
        assertFalse(lastAllowedState == true)

        manager.updateMicState(enabled = true, canSpeak = true, isServerMuted = true)
        assertFalse(lastAllowedState == true)

        manager.updateMicState(enabled = true, canSpeak = true, isServerMuted = false)
        assertTrue(lastAllowedState == true)
    }
}
