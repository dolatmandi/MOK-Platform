package com.example.data.model

import androidx.compose.runtime.Immutable

enum class AudioRoomAccessLevel(val wireValue: String, val persianLabel: String) {
    PUBLIC("PUBLIC", "عمومی (همه کاربران)"),
    PRIVATE("PRIVATE", "خصوصی (اعضای تاییدشده بخش)"),
    ADMINISTRATIVE("ADMINISTRATIVE", "مدیریتی (مالک و مدیران)");

    companion object {
        fun fromRaw(raw: String): AudioRoomAccessLevel {
            return when (raw.trim().uppercase()) {
                "PRIVATE" -> PRIVATE
                "ADMINISTRATIVE", "ADMIN" -> ADMINISTRATIVE
                else -> PUBLIC
            }
        }
    }
}

enum class AudioRoomStatus(val wireValue: String, val persianLabel: String) {
    ACTIVE("ACTIVE", "در حال برگزاری"),
    ENDED("ENDED", "پایان‌یافته");

    companion object {
        fun fromRaw(raw: String): AudioRoomStatus =
            if (raw.trim().uppercase() == "ENDED") ENDED else ACTIVE
    }
}

enum class AudioParticipantRole(val wireValue: String, val persianLabel: String) {
    OWNER("OWNER", "مالک / ایجادکننده"),
    MODERATOR("MODERATOR", "مدیر اتاق"),
    SPEAKER("SPEAKER", "سخنران"),
    LISTENER("LISTENER", "شنونده");

    companion object {
        fun fromRaw(raw: String): AudioParticipantRole {
            return when (raw.trim().uppercase()) {
                "OWNER" -> OWNER
                "MODERATOR" -> MODERATOR
                "SPEAKER" -> SPEAKER
                else -> LISTENER
            }
        }
    }
}

enum class AudioModerationAction(val wireValue: String, val persianLabel: String) {
    APPROVE_SPEAK("APPROVE_SPEAK", "اجازه صحبت"),
    DENY_SPEAK("DENY_SPEAK", "رد درخواست صحبت"),
    MUTE("MUTE", "بستن میکروفون"),
    UNMUTE("UNMUTE", "آزادسازی میکروفون"),
    REVOKE_SPEAK("REVOKE_SPEAK", "بازگرداندن به شنونده"),
    KICK("KICK", "اخراج از اتاق"),
    END_ROOM("END_ROOM", "پایان جلسه صوتی")
}

enum class AudioRoomConnectionState(val persianLabel: String) {
    DISCONNECTED("قطع‌شده"),
    CONNECTING("در حال اتصال صوتی..."),
    CONNECTED("متصل (زنده)"),
    RECONNECTING("در حال اتصال مجدد..."),
    ENDED("جلسه پایان یافت"),
    KICKED("خارج‌شده توسط مدیر")
}

@Immutable
data class AudioRoomParticipant(
    val id: String,
    val roomId: String,
    val userId: String,
    val displayName: String,
    val userRole: String = "USER",
    val roomRole: AudioParticipantRole = AudioParticipantRole.LISTENER,
    val canSpeak: Boolean = false,
    val isMicOn: Boolean = false,
    val isServerMuted: Boolean = false,
    val handRaised: Boolean = false,
    val handRaisedAt: String = "",
    val isKicked: Boolean = false,
    val connectionState: String = "CONNECTED",
    val joinedAt: String = ""
)

@Immutable
data class AudioRoomItem(
    val id: String,
    val title: String,
    val description: String = "",
    val sectionType: SectionType = SectionType.HALL,
    val sectionId: String = "",
    val sectionTitle: String = "",
    val accessLevel: AudioRoomAccessLevel = AudioRoomAccessLevel.PUBLIC,
    val status: AudioRoomStatus = AudioRoomStatus.ACTIVE,
    val ownerUserId: String = "",
    val ownerName: String = "",
    val sfuRoomName: String = "",
    val createdAt: String = "",
    val endedAt: String = "",
    val participants: List<AudioRoomParticipant> = emptyList(),
    val speakersCount: Int = 0,
    val listenersCount: Int = 0,
    val speakQueueCount: Int = 0
) {
    val speakers: List<AudioRoomParticipant>
        get() = participants.filter { it.canSpeak && !it.isKicked }

    val listeners: List<AudioRoomParticipant>
        get() = participants.filter { !it.canSpeak && !it.isKicked }

    val speakQueue: List<AudioRoomParticipant>
        get() = participants.filter { it.handRaised && !it.canSpeak && !it.isKicked }
}

@Immutable
data class SfuIceServerConfig(
    val urls: List<String> = emptyList(),
    val username: String = "",
    val credential: String = ""
)

@Immutable
data class SfuJoinCredentials(
    val sfuMode: String = "WEBRTC_SFU_SIGNALING",
    val sfuUrl: String = "",
    val sfuRoomName: String = "",
    val sfuToken: String = "",
    val canPublish: Boolean = false,
    val iceServers: List<SfuIceServerConfig> = emptyList(),
    val signalingPath: String = "/ws/audio-rooms",
    val iceTransportPolicy: String = "all",
    val iceConfigSource: String = "",
    val turnConfigured: Boolean = false,
    val turnExpiresAt: Long = 0L
)

@Immutable
data class AudioRoomJoinBundle(
    val room: AudioRoomItem,
    val participant: AudioRoomParticipant,
    val sfu: SfuJoinCredentials
)
