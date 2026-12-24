package com.example.data.model

import androidx.compose.runtime.Immutable

enum class LiveRoomType(val key: String, val labelFa: String) {
    AUDIO("AUDIO", "صوتی"),
    VIDEO("VIDEO", "تصویری");

    companion object {
        fun fromKey(raw: String): LiveRoomType =
            if (raw.equals("AUDIO", ignoreCase = true)) AUDIO else VIDEO
    }
}

enum class LiveVideoQualityPreset(
    val key: String,
    val labelFa: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val maxBitrateBps: Int
) {
    HD_720("720p30", "HD (720p / 30fps)", 1280, 720, 30, 1_700_000),
    SD_480("480p30", "استاندارد (480p / 30fps)", 854, 480, 30, 800_000),
    LOW_360("360p15", "صرفه‌جویی (360p / 15fps)", 640, 360, 15, 350_000);

    companion object {
        fun fromKey(raw: String): LiveVideoQualityPreset = when (raw.trim().lowercase()) {
            "480p30" -> SD_480
            "360p15" -> LOW_360
            else -> HD_720
        }
    }
}

enum class LiveConnectionState(val labelFa: String) {
    IDLE("آماده"),
    CONNECTING("در حال اتصال..."),
    CONNECTED("متصل"),
    RECONNECTING("در حال بازیابی اتصال..."),
    DISCONNECTED("قطع ارتباط"),
    ENDED("پایان یافته"),
    ERROR("خطا در اتصال")
}

enum class LiveNetworkQuality(val key: String, val labelFa: String) {
    EXCELLENT("EXCELLENT", "عالی"),
    GOOD("GOOD", "خوب"),
    POOR("POOR", "ضعیف"),
    LOST("LOST", "قطع");

    companion object {
        fun fromKey(raw: String): LiveNetworkQuality = when (raw.trim().uppercase()) {
            "EXCELLENT" -> EXCELLENT
            "POOR" -> POOR
            "LOST" -> LOST
            else -> GOOD
        }
    }
}

@Immutable
data class LiveRoomParticipant(
    val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val userRole: String = "USER",
    val roomRole: String = "VIEWER",
    val canPublish: Boolean = false,
    val canScreenShare: Boolean = false,
    val isMicOn: Boolean = false,
    val isCameraOn: Boolean = false,
    val isScreenSharing: Boolean = false,
    val isServerMuted: Boolean = false,
    val isCameraServerDisabled: Boolean = false,
    val isSpeaking: Boolean = false,
    val handRaised: Boolean = false,
    val handRaisedAt: String = "",
    val networkQuality: LiveNetworkQuality = LiveNetworkQuality.GOOD,
    val connectionState: String = "CONNECTED",
    val joinedAt: String = ""
)

@Immutable
data class LiveRoomItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val roomType: LiveRoomType = LiveRoomType.VIDEO,
    val hallId: String = "",
    val sectionType: String = "HALL",
    val sectionId: String = "",
    val sectionTitle: String = "",
    val accessLevel: String = "PUBLIC",
    val allowCamera: Boolean = true,
    val allowScreenShare: Boolean = false,
    val maxVideoPublishers: Int = 6,
    val videoQualityPreset: LiveVideoQualityPreset = LiveVideoQualityPreset.HD_720,
    val capacity: Int = 200,
    val status: String = "ACTIVE",
    val ownerUserId: String = "",
    val ownerName: String = "",
    val sfuRoomName: String = "",
    val scheduledStartAt: String = "",
    val startedAt: String = "",
    val endedAt: String = "",
    val createdAt: String = "",
    val participantsCount: Int = 0,
    val publishersCount: Int = 0,
    val speakQueueCount: Int = 0,
    val participants: List<LiveRoomParticipant> = emptyList()
)

@Immutable
data class LiveRoomIceServer(
    val urls: List<String> = emptyList(),
    val username: String = "",
    val credential: String = ""
)

@Immutable
data class LiveRoomSfuCredentials(
    val sfuMode: String = "",
    val sfuUrl: String = "",
    val sfuRoomName: String = "",
    val sfuToken: String = "",
    val canPublish: Boolean = false,
    val canSubscribe: Boolean = true,
    val canPublishData: Boolean = true,
    val canPublishSources: List<String> = emptyList(),
    val signalingPath: String = "/ws/live-rooms",
    val videoQualityPreset: LiveVideoQualityPreset = LiveVideoQualityPreset.HD_720,
    val iceServers: List<LiveRoomIceServer> = emptyList(),
    val iceTransportPolicy: String = "all",
    val iceConfigSource: String = "",
    val turnConfigured: Boolean = false,
    val turnExpiresAt: Long = 0L
)

@Immutable
data class LiveRoomJoinPayload(
    val room: LiveRoomItem,
    val participant: LiveRoomParticipant,
    val canManage: Boolean,
    val sfu: LiveRoomSfuCredentials
)

data class LiveVideoApiException(
    val statusCode: Int,
    val errorCode: String,
    override val message: String
) : Exception(message)

@Immutable
data class CreateLiveRoomDraft(
    val title: String,
    val description: String = "",
    val roomType: LiveRoomType = LiveRoomType.VIDEO,
    val hallId: String = "",
    val sectionType: String = "HALL",
    val sectionId: String = "",
    val sectionTitle: String = "",
    val accessLevel: String = "PUBLIC",
    val allowCamera: Boolean = true,
    val allowScreenShare: Boolean = false,
    val maxVideoPublishers: Int = 6,
    val videoQualityPreset: LiveVideoQualityPreset = LiveVideoQualityPreset.HD_720,
    val capacity: Int = 200,
    val scheduledStartAt: String = ""
)
