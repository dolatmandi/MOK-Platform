package com.example.data.model

import androidx.annotation.Keep

/**
 * Per-room moderation restriction (ban or mute) enforced by backend and UI.
 */
@Keep
data class ChatRoomBanRecord(
    val roomId: String = "",
    val userId: String = "",
    val userName: String = "",
    val banned: Boolean = false,
    val muted: Boolean = false,
    val reason: String = "",
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L
)

/**
 * Real backend-tracked online user presence (with server heartbeat TTL).
 */
@Keep
data class OnlinePresenceUser(
    val userId: String = "",
    val displayName: String = "",
    val publicUsername: String = "",
    val avatarUrl: String = "",
    val role: String = "USER",
    val roomId: String = "",
    val lastSeenMs: Long = 0L
)

/**
 * Uploaded/recorded video entry for a Hall venue (independent of live streaming).
 */
@Keep
data class HallUploadedVideo(
    val id: String = "",
    val title: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val durationLabel: String = "",
    val uploadedBy: String = "",
    val uploadedAtMs: Long = 0L
)

/**
 * Hall media configuration separating Live Stream from Uploaded Videos.
 */
@Keep
data class HallMediaConfig(
    val venueId: String = "",
    val liveStreamUrl: String = "",
    val liveStreamTitle: String = "",
    val liveStreamActive: Boolean = false,
    val uploadedVideos: List<HallUploadedVideo> = emptyList(),
    val reactionCounts: Map<String, Int> = emptyMap()
)

/**
 * Interactive Hall audience reactions including Persian «جیغ، دست و هورا».
 */
enum class HallAudienceReactionType(
    val key: String,
    val titleFa: String,
    val badgeSymbol: String
) {
    CHEER_APPLAUSE("CHEER_APPLAUSE", "جیغ، دست و هورا", "👏🎉"),
    HEART("HEART", "قلب", "❤️"),
    LIKE("LIKE", "پسند", "👍"),
    ENCORE("ENCORE", "عالی / تکرار", "🔥");

    companion object {
        fun fromKey(raw: String): HallAudienceReactionType? =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) }
    }
}

/**
 * Centralized moderation state synced with backend (mok_chat_moderation).
 */
@Keep
data class ChatModerationState(
    val disabledRoomIds: Set<String> = emptySet(),
    val bans: List<ChatRoomBanRecord> = emptyList(),
    val deletedMessageIds: Set<String> = emptySet(),
    val messageReactions: Map<String, Map<String, List<String>>> = emptyMap()
) {
    fun banFor(roomId: String, userId: String): ChatRoomBanRecord? =
        bans.firstOrNull { it.roomId == roomId && it.userId == userId }

    fun isRoomDisabled(roomId: String): Boolean = roomId in disabledRoomIds
}
