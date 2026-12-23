package com.example.video.modular

enum class VideoSourceOrigin {
    REMOTE,
    LOCAL_FALLBACK
}

enum class VideoAccessLevel {
    PUBLIC,
    AUTHENTICATED,
    MEMBER,
    ADMIN;

    companion object {
        fun fromRaw(raw: String?): VideoAccessLevel = when (raw?.trim()?.uppercase()) {
            "AUTHENTICATED", "AUTH", "LOGGED_IN" -> AUTHENTICATED
            "MEMBER", "MEMBERS_ONLY", "BTMO" -> MEMBER
            "ADMIN", "STAFF", "OWNER" -> ADMIN
            else -> PUBLIC
        }
    }
}

data class VideoAccessPolicy(
    val accessLevel: VideoAccessLevel = VideoAccessLevel.PUBLIC,
    val requiresSignedUrl: Boolean = false,
    val allowOfflineCache: Boolean = false,
    val allowedRoles: Set<String> = emptySet()
)

data class VideoQuality(
    val id: String,
    val label: String,
    val streamUrl: String,
    val width: Int = 0,
    val height: Int = 0,
    val bitrateBps: Long = 0L,
    val mimeType: String = ""
)

data class VideoSubtitle(
    val languageCode: String,
    val label: String,
    val url: String,
    val mimeType: String = "text/vtt",
    val isDefault: Boolean = false
)

data class VideoMetadata(
    val sectionKey: String = "",
    val category: String = "",
    val tags: List<String> = emptyList(),
    val performer: String = "",
    val publishedAtEpochMs: Long = 0L,
    val viewCount: Long = 0L,
    val likeCount: Long = 0L,
    val sortOrder: Long = 0L,
    val extra: Map<String, String> = emptyMap()
)

data class VideoItem(
    val id: String,
    val mediaKey: String = "",
    val titleKey: String = "",
    val descriptionKey: String = "",
    val posterUrl: String = "",
    val durationSec: Long = 0L,
    val isLive: Boolean = false,
    val accessLevel: VideoAccessLevel = VideoAccessLevel.PUBLIC,
    val accessPolicy: VideoAccessPolicy = VideoAccessPolicy(accessLevel = accessLevel),
    val metadata: VideoMetadata = VideoMetadata(),
    val fallbackTitle: String = "",
    val fallbackDescription: String = "",
    val directPlaybackUrl: String = "",
    val origin: VideoSourceOrigin = VideoSourceOrigin.LOCAL_FALLBACK
)

data class PlaybackSource(
    val videoId: String,
    val streamUrl: String,
    val mimeType: String = "",
    val headers: Map<String, String> = emptyMap(),
    val expiresAtEpochMs: Long? = null,
    val subtitles: List<VideoSubtitle> = emptyList(),
    val qualities: List<VideoQuality> = emptyList(),
    val isLive: Boolean = false,
    val origin: VideoSourceOrigin = VideoSourceOrigin.LOCAL_FALLBACK
) {
    /**
     * Returns true when this source has an expiry timestamp and is either already expired
     * or within [refreshMarginMs] of expiring.
     */
    fun isExpired(nowEpochMs: Long, refreshMarginMs: Long = VideoModuleConfig.PLAYBACK_URL_REFRESH_MARGIN_MS): Boolean {
        val expiry = expiresAtEpochMs ?: return false
        return nowEpochMs >= (expiry - refreshMarginMs.coerceAtLeast(0L))
    }

    fun fallbackQualityAfter(failedQualityId: String?): VideoQuality? {
        if (qualities.isEmpty()) return null
        if (failedQualityId.isNullOrBlank()) return qualities.firstOrNull()
        val sorted = qualities.sortedByDescending { it.height * 10_000L + it.bitrateBps.coerceAtLeast(0L) / 1_000L }
        val idx = sorted.indexOfFirst { it.id == failedQualityId }
        return if (idx in 0 until sorted.lastIndex) sorted[idx + 1] else null
    }
}

data class LivePlaybackSource(
    val videoId: String,
    val streamUrl: String,
    val backupStreamUrl: String = "",
    val mimeType: String = "application/x-mpegURL",
    val headers: Map<String, String> = emptyMap(),
    val expiresAtEpochMs: Long? = null,
    val lowLatency: Boolean = true,
    val dvrEnabled: Boolean = false,
    val origin: VideoSourceOrigin = VideoSourceOrigin.LOCAL_FALLBACK
)

data class VideoProgress(
    val videoId: String,
    val positionMs: Long,
    val durationMs: Long,
    val watchedPercent: Double,
    val completed: Boolean = watchedPercent >= 95.0,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

data class VideoPlaybackError(
    val errorCode: String,
    val message: String,
    val retryable: Boolean = false,
    val httpStatus: Int? = null,
    val retryAfterMs: Long? = null,
    val isAuthError: Boolean = false,
    val isExpiredUrl: Boolean = false
)

sealed class PlaybackState {
    data object Idle : PlaybackState()
    data class Loading(val videoId: String) : PlaybackState()
    data class Buffering(val videoId: String, val positionMs: Long = 0L) : PlaybackState()
    data class Ready(val videoId: String, val durationMs: Long = 0L, val origin: VideoSourceOrigin = VideoSourceOrigin.LOCAL_FALLBACK) : PlaybackState()
    data class Playing(val videoId: String, val positionMs: Long = 0L, val durationMs: Long = 0L) : PlaybackState()
    data class Paused(val videoId: String, val positionMs: Long = 0L, val durationMs: Long = 0L) : PlaybackState()
    data class Ended(val videoId: String, val durationMs: Long = 0L) : PlaybackState()
    data class Error(
        val errorCode: String,
        val message: String,
        val retryable: Boolean
    ) : PlaybackState()
}

data class VideoFetchResult<T>(
    val data: T,
    val origin: VideoSourceOrigin,
    val fetchedAtEpochMs: Long,
    val fromCache: Boolean = false,
    val warningError: VideoPlaybackError? = null
)
