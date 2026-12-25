package com.example.ui.halls

import androidx.compose.runtime.Immutable

@Immutable
data class HallExternalLink(
    val label: String = "",
    val url: String = ""
)

enum class HallLifecycleState {
    INACTIVE,
    SCHEDULED,
    COUNTDOWN,
    OPEN,
    LIVE,
    FINISHED,
    CANCELLED,
    ARCHIVED;

    val isLive: Boolean get() = this == LIVE
    val isScheduledOrCountdown: Boolean get() = this == SCHEDULED || this == COUNTDOWN
    val isClosedOrEnded: Boolean get() = this == INACTIVE || this == FINISHED || this == CANCELLED || this == ARCHIVED

    companion object {
        fun fromWire(raw: String?): HallLifecycleState =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: INACTIVE
    }
}

@Immutable
data class MusicHallSchedule(
    val scheduleId: String = "",
    val hallId: String = "",
    val eventId: String = "",
    val openDate: String = "",
    val openTime: String = "",
    val timezone: String = "Asia/Tehran",
    val opensAtEpochMs: Long = 0L,
    val opensAtIso: String = "",
    val preOpenMessage: String = "",
    val destinationType: String = "MUSIC_PAGE", // LIVE, VIDEO, MUSIC_PAGE, EVENT_PAGE
    val destinationId: String = "",
    val status: String = "SCHEDULED", // SCHEDULED, OPEN, CANCELLED, ENDED
    val remainingMs: Long = 0L,
    val isUnlocked: Boolean = false,
    val serverNowEpochMs: Long = 0L
)

@Immutable
data class MusicHallLiveSummary(
    val liveId: String = "",
    val title: String = "",
    val status: String = "LIVE",
    val viewerCount: Int = 0,
    val likesCount: Int = 0,
    val startedAt: String = ""
)

@Immutable
data class MusicHall(
    val hallId: String = "",
    val moduleId: String = "mok",
    val sectionId: String = "halls",
    val name: String = "",
    val introTitle: String = "",
    val history: String = "",
    val activityType: String = "اجرای زنده موسیقی",
    val eventType: String = "",
    val location: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val eventDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val performerName: String = "",
    val performerImageUrl: String = "",
    val externalLinks: List<HallExternalLink> = emptyList(),
    val scheduledStartEpochMs: Long = 0L,
    val remainingMs: Long = 0L,
    val phone: String = "",
    val capacity: Int = 0,
    val musicGenres: List<String> = emptyList(),
    val fullDescription: String = "",
    val coverImageUrl: String = "",
    val galleryUrls: List<String> = emptyList(),
    val status: String = "OPEN", // INACTIVE, SCHEDULED, COUNTDOWN, OPEN, LIVE, FINISHED, CANCELLED, ARCHIVED
    val closedMessage: String = "",
    val managerName: String = "",
    val managerPhone: String = "",
    val managerUserId: String = "",
    val organizationId: String = "",
    val viewsCount: Long = 0L,
    val followersCount: Int = 0,
    val isFollowing: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val eventsCount: Int = 0,
    val videosCount: Int = 0,
    val livesCount: Int = 0,
    val createdAt: String = "",
    val hasCustomTheme: Boolean = false,
    val mokSignatureEnabled: Boolean = true,
    val theme: LiveHallsThemeConfig? = null,
    val hasActiveLive: Boolean = false,
    val activeLive: MusicHallLiveSummary? = null,
    val activeSchedule: MusicHallSchedule? = null,
    val serverNowEpochMs: Long = 0L
) {
    val lifecycleState: HallLifecycleState get() = HallLifecycleState.fromWire(status)

    /** Authoritative live check: status must be LIVE with an active non-ended live session. */
    val isActuallyLive: Boolean
        get() = lifecycleState == HallLifecycleState.LIVE &&
            hasActiveLive &&
            activeLive != null &&
            activeLive.status.equals("LIVE", ignoreCase = true)

    val displayEventType: String
        get() = eventType.ifBlank { activityType.ifBlank { introTitle } }

    val displayLocation: String
        get() = listOf(location, address).filter { it.isNotBlank() }.distinct().joinToString("، ")

    val displayTimeRange: String
        get() {
            val timePart = when {
                startTime.isNotBlank() && endTime.isNotBlank() -> "$startTime الی $endTime"
                startTime.isNotBlank() -> "ساعت $startTime"
                else -> ""
            }
            return listOf(eventDate, timePart).filter { it.isNotBlank() }.joinToString(" — ")
        }
}

@Immutable
data class MusicHallEvent(
    val eventId: String = "",
    val hallId: String = "",
    val title: String = "",
    val description: String = "",
    val eventDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val promoImageUrl: String = "",
    val eventType: String = "اجرای زنده",
    val status: String = "UPCOMING", // UPCOMING, OPEN, LIVE, ENDED, DISABLED, ARCHIVED
    val timezone: String = "Asia/Tehran",
    val opensAtEpochMs: Long = 0L,
    val opensAtIso: String = ""
)

@Immutable
data class MusicHallVideo(
    val mediaId: String = "",
    val catalogMediaId: String = "",
    val hallId: String = "",
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val coverUrl: String = "",
    val tags: List<String> = emptyList(),
    val status: String = "PUBLISHED",
    val viewsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val isLiked: Boolean = false,
    val shareUrl: String = "",
    val publishedAt: String = ""
)

@Immutable
data class MusicHallLiveSession(
    val liveId: String = "",
    val hallId: String = "",
    val sfuRoomName: String = "",
    val title: String = "",
    val status: String = "LIVE",
    val hostDisplayName: String = "",
    val commentsEnabled: Boolean = true,
    val qualityProfile: String = "AUTO_720P",
    val viewerCount: Int = 0,
    val peakViewerCount: Int = 0,
    val likesCount: Int = 0,
    val archivedMediaId: String = "",
    val startedAt: String = "",
    val endedAt: String = ""
)

enum class HallSfuConfigErrorCode {
    MISSING_SFU_MODE,
    INVALID_SFU_MODE,
    MISSING_SFU_URL,
    INVALID_SFU_URL,
    MISSING_SFU_TOKEN,
    MISSING_SFU_ROOM_NAME
}

sealed class HallSfuConfigValidation {
    data object Valid : HallSfuConfigValidation()
    data class Invalid(
        val code: HallSfuConfigErrorCode,
        val diagnosticReason: String,
        val userMessageFa: String
    ) : HallSfuConfigValidation()
}

@Immutable
data class MusicHallSfuInfo(
    val sfuMode: String = "",
    val sfuUrl: String = "",
    val sfuRoomName: String = "",
    val sfuToken: String = "",
    val canPublish: Boolean = false,
    val canSubscribe: Boolean = true,
    val canPublishData: Boolean = true,
    val canPublishSources: List<String> = emptyList(),
    val signalingPath: String = "/ws/hall-live",
    val iceUrls: List<String> = listOf("stun:stun.l.google.com:19302"),
    val iceServers: List<com.example.data.model.LiveRoomIceServer> = emptyList(),
    val iceTransportPolicy: String = "all",
    val iceConfigSource: String = "",
    val turnConfigured: Boolean = false,
    val turnExpiresAt: Long = 0L,
    val canPublishSourcesPresent: Boolean = false
) {
    val canPublishCamera: Boolean
        get() = canPublish && (
            if (canPublishSourcesPresent) {
                canPublishSources.any { it.equals("camera", ignoreCase = true) }
            } else {
                true
            }
        )

    val canPublishMicrophone: Boolean
        get() = canPublish && (
            if (canPublishSourcesPresent) {
                canPublishSources.any { it.equals("microphone", ignoreCase = true) }
            } else {
                true
            }
        )

    fun validateForLiveKit(): HallSfuConfigValidation {
        val mode = sfuMode.trim()
        if (mode.isEmpty()) {
            return HallSfuConfigValidation.Invalid(
                code = HallSfuConfigErrorCode.MISSING_SFU_MODE,
                diagnosticReason = "sfuMode is missing",
                userMessageFa = "تنظیمات پخش زنده ناقص است (sfuMode is missing)."
            )
        }
        if (!mode.equals("LIVEKIT_SFU", ignoreCase = true)) {
            return HallSfuConfigValidation.Invalid(
                code = HallSfuConfigErrorCode.INVALID_SFU_MODE,
                diagnosticReason = "invalid_sfuMode=$mode",
                userMessageFa = "حالت پخش زنده پشتیبانی نمی‌شود (sfuMode=$mode)."
            )
        }
        val url = sfuUrl.trim()
        if (url.isEmpty()) {
            return HallSfuConfigValidation.Invalid(
                code = HallSfuConfigErrorCode.MISSING_SFU_URL,
                diagnosticReason = "sfuUrl is missing",
                userMessageFa = "نشانی سرور پخش زنده ارسال نشده است (sfuUrl is missing)."
            )
        }
        val parsedUri = runCatching { java.net.URI(url) }.getOrNull()
        val scheme = parsedUri?.scheme?.lowercase().orEmpty()
        val host = parsedUri?.host.orEmpty()
        if ((scheme != "ws" && scheme != "wss") || host.isBlank()) {
            return HallSfuConfigValidation.Invalid(
                code = HallSfuConfigErrorCode.INVALID_SFU_URL,
                diagnosticReason = "invalid_sfuUrl_scheme_or_host",
                userMessageFa = "نشانی سرور پخش زنده (sfuUrl) معتبر نیست."
            )
        }
        if (sfuToken.trim().isEmpty()) {
            return HallSfuConfigValidation.Invalid(
                code = HallSfuConfigErrorCode.MISSING_SFU_TOKEN,
                diagnosticReason = "sfuToken is missing",
                userMessageFa = "مجوز اتصال به سرور پخش زنده ارسال نشده است (sfuToken is missing)."
            )
        }
        if (sfuRoomName.trim().isEmpty()) {
            return HallSfuConfigValidation.Invalid(
                code = HallSfuConfigErrorCode.MISSING_SFU_ROOM_NAME,
                diagnosticReason = "sfuRoomName is missing",
                userMessageFa = "نام اتاق پخش زنده ارسال نشده است (sfuRoomName is missing)."
            )
        }
        return HallSfuConfigValidation.Valid
    }
}

@Immutable
data class MusicHallComment(
    val commentId: String = "",
    val hallId: String = "",
    val targetType: String = "VIDEO",
    val targetId: String = "",
    val parentCommentId: String = "",
    val replyToName: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String = "",
    val isRegisteredUser: Boolean = false,
    val isVerified: Boolean = false,
    val isAdminReply: Boolean = false,
    val isOwnComment: Boolean = false,
    val body: String = "",
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val replyCount: Int = 0,
    val createdAt: String = "",
    val createdAtEpochMs: Long = 0L
)

@Immutable
data class MusicHallGuestIdentity(
    val guestId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val displayName: String = "",
    val phoneMasked: String = "",
    val guestToken: String = ""
)

@Immutable
data class MusicHallReportItem(
    val id: String = "",
    val commentId: String = "",
    val commentExcerpt: String = "",
    val authorName: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    val createdAt: String = ""
)

@Immutable
data class MusicHallBlockItem(
    val id: String = "",
    val actorKey: String = "",
    val displayName: String = "",
    val reason: String = "",
    val active: Boolean = true,
    val createdAt: String = ""
)

@Immutable
data class MusicHallAuditItem(
    val id: String = "",
    val actorDisplayName: String = "",
    val action: String = "",
    val summary: String = "",
    val createdAt: String = ""
)

@Immutable
data class MusicHallAnalytics(
    val hallViews: Long = 0L,
    val followersCount: Int = 0,
    val videosCount: Int = 0,
    val livesCount: Int = 0,
    val commentsCount: Int = 0,
    val likesCount: Int = 0,
    val sharesCount: Long = 0L,
    val peakLiveViewers: Int = 0,
    val openReportsCount: Int = 0,
    val blockedUsersCount: Int = 0,
    val reports: List<MusicHallReportItem> = emptyList(),
    val blocks: List<MusicHallBlockItem> = emptyList(),
    val auditLogs: List<MusicHallAuditItem> = emptyList(),
    val recentComments: List<MusicHallComment> = emptyList()
)

@Immutable
data class MusicHallDetailPayload(
    val hall: MusicHall,
    val events: List<MusicHallEvent>,
    val videos: List<MusicHallVideo>,
    val livestreams: List<MusicHallLiveSession>,
    val schedules: List<MusicHallSchedule>,
    val canManage: Boolean,
    val serverNowEpochMs: Long
)

@Immutable
data class HallLiveJoinPayload(
    val live: MusicHallLiveSession,
    val sfu: MusicHallSfuInfo,
    val comments: List<MusicHallComment>,
    val likesCount: Int,
    val isLiked: Boolean,
    val serverNowEpochMs: Long,
    val hall: MusicHall? = null
)

/**
 * Explicit, idempotent connection phase for Music Hall Live rooms.
 * Normal progression: IDLE -> JOINING -> JOINED -> CONNECTING -> CONNECTED.
 * Failure states are strictly separated so a successful JOIN never loops back into another POST /join.
 */
enum class HallLiveJoinPhase {
    IDLE,
    JOINING,
    JOINED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    JOIN_FAILED,
    CONFIG_ERROR,
    CONNECT_ERROR,
    DISCONNECTED,
    ENDED
}

/**
 * Ephemeral one-shot handoff so an already-fetched join/start payload (e.g., Host `canPublish=true`
 * from `startLive()` or pre-verified Viewer payload from `MusicHallDetailScreen`) is consumed once
 * by `MusicHallLiveScreen` without triggering a duplicate `POST /join` or overwriting Host permissions.
 *
 * Strictly in-memory with a short TTL — never persisted to SharedPreferences, DataStore, or DB.
 */
object HallLiveJoinHandoff {
    private const val MAX_TTL_MS = 60_000L

    private data class Entry(
        val key: String,
        val payload: HallLiveJoinPayload,
        val storedAtMs: Long
    )

    private val lock = Any()
    private var pending: Entry? = null

    private fun buildKey(hallId: String, liveId: String, isHost: Boolean): String =
        "${hallId.trim()}|${liveId.trim()}|$isHost"

    fun put(
        hallId: String,
        liveId: String,
        isHost: Boolean,
        payload: HallLiveJoinPayload,
        nowMs: Long = System.currentTimeMillis()
    ) {
        synchronized(lock) {
            pending = Entry(buildKey(hallId, liveId, isHost), payload, nowMs)
        }
    }

    fun consume(
        hallId: String,
        liveId: String,
        isHost: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): HallLiveJoinPayload? {
        synchronized(lock) {
            val current = pending ?: return null
            pending = null
            if (current.key != buildKey(hallId, liveId, isHost)) return null
            if (nowMs - current.storedAtMs > MAX_TTL_MS) return null
            return current.payload
        }
    }

    fun clear() {
        synchronized(lock) {
            pending = null
        }
    }
}

@Immutable
data class MusicHallsListPayload(
    val items: List<MusicHall>,
    val liveCount: Int,
    val theme: LiveHallsThemeConfig,
    val serverNowEpochMs: Long
)

@Immutable
data class HallLiveMonitoringInfo(
    val hallId: String = "",
    val hallStatus: String = "INACTIVE",
    val hasActiveLive: Boolean = false,
    val activeLive: MusicHallLiveSession? = null,
    val broadcasterConnected: Boolean = false,
    val viewerCount: Int = 0,
    val activeSockets: Int = 0,
    val liveKitConfigured: Boolean = false,
    val openReportsCount: Int = 0,
    val blockedUsersCount: Int = 0,
    val recentModerationEvents: List<MusicHallAuditItem> = emptyList(),
    val serverNowEpochMs: Long = 0L
)
