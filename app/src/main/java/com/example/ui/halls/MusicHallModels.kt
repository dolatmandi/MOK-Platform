package com.example.ui.halls

import androidx.compose.runtime.Immutable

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
    val address: String = "",
    val phone: String = "",
    val capacity: Int = 0,
    val musicGenres: List<String> = emptyList(),
    val fullDescription: String = "",
    val coverImageUrl: String = "",
    val galleryUrls: List<String> = emptyList(),
    val status: String = "OPEN", // OPEN, CLOSED, SCHEDULED, LIVE, ARCHIVED, INACTIVE
    val closedMessage: String = "",
    val managerName: String = "",
    val managerPhone: String = "",
    val managerUserId: String = "",
    val organizationId: String = "",
    val viewsCount: Long = 0L,
    val followersCount: Int = 0,
    val isFollowing: Boolean = false,
    val eventsCount: Int = 0,
    val videosCount: Int = 0,
    val hasActiveLive: Boolean = false,
    val activeLive: MusicHallLiveSummary? = null,
    val activeSchedule: MusicHallSchedule? = null,
    val serverNowEpochMs: Long = 0L
)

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

@Immutable
data class MusicHallSfuInfo(
    val sfuMode: String = "WEBRTC_SFU_SIGNALING",
    val sfuUrl: String = "",
    val sfuRoomName: String = "",
    val sfuToken: String = "",
    val signalingPath: String = "/ws/hall-live",
    val iceUrls: List<String> = listOf("stun:stun.l.google.com:19302")
)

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
    val serverNowEpochMs: Long
)
