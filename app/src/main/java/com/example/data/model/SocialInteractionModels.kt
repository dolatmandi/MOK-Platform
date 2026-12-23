package com.example.data.model

import androidx.compose.runtime.Immutable

val QUICK_REACTION_EMOJIS: List<String> = listOf("😂", "😮", "😍", "😢", "👏", "🔥", "🙌", "❤️")

const val DEFAULT_MAX_ALBUM_IMAGES = 4

@Immutable
data class QuickReactionSummary(
    val emoji: String,
    val count: Int = 0,
    val selected: Boolean = false
)

@Immutable
data class UniversalCommentItem(
    val commentId: String,
    val contentType: String = "",
    val contentId: String = "",
    val parentCommentId: String = "",
    val replyToUserId: String = "",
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
    val replies: List<UniversalCommentItem> = emptyList(),
    val createdAt: String = "",
    val createdAtEpochMs: Long = 0L
)

@Immutable
data class ContentEngagementSummary(
    val contentType: String,
    val contentId: String,
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val commentsCount: Int = 0,
    val commentsEnabled: Boolean = true,
    val myReaction: String = "",
    val totalReactions: Int = 0,
    val reactions: List<QuickReactionSummary> = QUICK_REACTION_EMOJIS.map { QuickReactionSummary(it) }
)

@Immutable
data class AlbumMediaItem(
    val mediaId: String = "",
    val mediaUrl: String,
    val sortOrder: Int = 0,
    val isCover: Boolean = false,
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L
)

enum class AlbumUploadStatus {
    LOCAL_PENDING,
    UPLOADING,
    UPLOADED,
    FAILED
}

@Immutable
data class AlbumImageDraft(
    val localId: String,
    val localUri: String = "",
    val remoteUrl: String = "",
    val fileName: String = "",
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val progress: Float = 0f,
    val status: AlbumUploadStatus = AlbumUploadStatus.UPLOADED,
    val errorMessage: String = ""
) {
    val displayModel: Any?
        get() = when {
            remoteUrl.isNotBlank() -> remoteUrl
            localUri.isNotBlank() -> localUri
            else -> null
        }
}

@Immutable
data class CommentsPageResult(
    val total: Int = 0,
    val topLevelTotal: Int = 0,
    val hasMore: Boolean = false,
    val nextOffset: Int? = null,
    val commentsEnabled: Boolean = true,
    val myReaction: String = "",
    val totalReactions: Int = 0,
    val reactions: List<QuickReactionSummary> = emptyList(),
    val comments: List<UniversalCommentItem> = emptyList()
)

@Immutable
data class UniversalCommentsUiState(
    val isOpen: Boolean = false,
    val contentType: String = "",
    val contentId: String = "",
    val title: String = "",
    val comments: List<UniversalCommentItem> = emptyList(),
    val totalCount: Int = 0,
    val commentsEnabled: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val nextOffset: Int? = null,
    val isSending: Boolean = false,
    val errorText: String? = null,
    val sendErrorText: String? = null,
    val replyingTo: UniversalCommentItem? = null,
    val reactions: List<QuickReactionSummary> = QUICK_REACTION_EMOJIS.map { QuickReactionSummary(it) },
    val myReaction: String = ""
)
