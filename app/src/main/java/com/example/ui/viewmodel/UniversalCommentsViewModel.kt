package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.SocialInteractionsApiClient
import com.example.data.model.QUICK_REACTION_EMOJIS
import com.example.data.model.QuickReactionSummary
import com.example.data.model.UniversalCommentItem
import com.example.data.model.UniversalCommentsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Shared StateFlow controller for the universal Instagram-inspired comments bottom sheet.
 * Prevents duplicate sheets, handles optimistic likes/reactions with rollback, pagination,
 * reply targeting, and retryable send errors.
 */
class UniversalCommentsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(UniversalCommentsUiState())
    val uiState: StateFlow<UniversalCommentsUiState> = _uiState.asStateFlow()

    fun openForTarget(
        contentType: String,
        contentId: String,
        title: String,
        bearerToken: String,
        fallbackComments: List<UniversalCommentItem> = emptyList(),
        commentsEnabled: Boolean = true
    ) {
        val current = _uiState.value
        if (current.isOpen && current.contentType == contentType && current.contentId == contentId) {
            return // Prevent duplicate simultaneous sheet opening for the same target
        }
        _uiState.value = UniversalCommentsUiState(
            isOpen = true,
            contentType = contentType,
            contentId = contentId,
            title = title,
            comments = fallbackComments,
            totalCount = fallbackComments.sumOf { 1 + it.replies.size },
            commentsEnabled = commentsEnabled,
            isLoading = true,
            reactions = QUICK_REACTION_EMOJIS.map { QuickReactionSummary(it) }
        )
        loadComments(offset = 0, bearerToken = bearerToken, append = false)
    }

    fun dismiss() {
        _uiState.value = UniversalCommentsUiState(isOpen = false)
    }

    fun refresh(bearerToken: String) {
        loadComments(offset = 0, bearerToken = bearerToken, append = false)
    }

    fun loadMore(bearerToken: String) {
        val state = _uiState.value
        val nextOffset = state.nextOffset ?: return
        if (!state.hasMore || state.isLoadingMore || state.isLoading) return
        loadComments(offset = nextOffset, bearerToken = bearerToken, append = true)
    }

    private fun loadComments(offset: Int, bearerToken: String, append: Boolean) {
        val snapshot = _uiState.value
        if (!snapshot.isOpen || snapshot.contentType.isBlank() || snapshot.contentId.isBlank()) return

        _uiState.update {
            if (append) it.copy(isLoadingMore = true, errorText = null)
            else it.copy(isLoading = true, errorText = null)
        }

        viewModelScope.launch {
            SocialInteractionsApiClient.listComments(
                contentType = snapshot.contentType,
                contentId = snapshot.contentId,
                limit = 30,
                offset = offset,
                bearerToken = bearerToken
            ).onSuccess { page ->
                _uiState.update { cur ->
                    if (cur.contentId != snapshot.contentId || cur.contentType != snapshot.contentType) return@update cur
                    val merged = if (append) {
                        val existingIds = cur.comments.mapTo(mutableSetOf()) { it.commentId }
                        cur.comments + page.comments.filterNot { it.commentId in existingIds }
                    } else {
                        page.comments
                    }
                    cur.copy(
                        comments = merged,
                        totalCount = page.total,
                        hasMore = page.hasMore,
                        nextOffset = page.nextOffset,
                        commentsEnabled = page.commentsEnabled,
                        reactions = page.reactions.ifEmpty { cur.reactions },
                        myReaction = page.myReaction,
                        isLoading = false,
                        isLoadingMore = false,
                        errorText = null
                    )
                }
            }.onFailure { err ->
                _uiState.update { cur ->
                    if (cur.contentId != snapshot.contentId || cur.contentType != snapshot.contentType) return@update cur
                    // Keep any fallback comments already visible if offline; show error only if empty.
                    cur.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        errorText = if (cur.comments.isEmpty()) (err.message ?: "خطا در دریافت دیدگاه‌ها.") else null
                    )
                }
            }
        }
    }

    fun setReplyTarget(target: UniversalCommentItem?) {
        _uiState.update { it.copy(replyingTo = target, sendErrorText = null) }
    }

    fun submitComment(
        body: String,
        bearerToken: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        val state = _uiState.value
        val trimmed = body.trim()
        if (trimmed.isEmpty() || state.isSending || !state.commentsEnabled) {
            onDone(false)
            return
        }
        val parentId = state.replyingTo?.let { it.parentCommentId.ifBlank { it.commentId } }.orEmpty()
        _uiState.update { it.copy(isSending = true, sendErrorText = null) }

        viewModelScope.launch {
            SocialInteractionsApiClient.postComment(
                contentType = state.contentType,
                contentId = state.contentId,
                bodyText = trimmed,
                parentCommentId = parentId,
                bearerToken = bearerToken
            ).onSuccess { (created, newTotal) ->
                _uiState.update { cur ->
                    val updatedList = if (created.parentCommentId.isBlank()) {
                        listOf(created) + cur.comments
                    } else {
                        cur.comments.map { top ->
                            if (top.commentId == created.parentCommentId) {
                                val nextReplies = top.replies + created
                                top.copy(replies = nextReplies, replyCount = nextReplies.size)
                            } else top
                        }
                    }
                    cur.copy(
                        comments = updatedList,
                        totalCount = maxOf(newTotal, cur.totalCount + 1),
                        isSending = false,
                        sendErrorText = null,
                        replyingTo = null
                    )
                }
                onDone(true)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSending = false,
                        sendErrorText = err.message ?: "ارسال دیدگاه ناموفق بود. دوباره تلاش کنید."
                    )
                }
                onDone(false)
            }
        }
    }

    fun clearSendError() {
        _uiState.update { it.copy(sendErrorText = null) }
    }

    fun toggleCommentLike(comment: UniversalCommentItem, bearerToken: String) {
        if (bearerToken.isBlank()) return
        val prevComments = _uiState.value.comments
        val targetLiked = !comment.isLiked
        val delta = if (targetLiked) 1 else -1

        fun mapItem(item: UniversalCommentItem): UniversalCommentItem {
            if (item.commentId == comment.commentId) {
                return item.copy(isLiked = targetLiked, likesCount = (item.likesCount + delta).coerceAtLeast(0))
            }
            if (item.replies.isNotEmpty()) {
                return item.copy(replies = item.replies.map(::mapItem))
            }
            return item
        }
        _uiState.update { it.copy(comments = it.comments.map(::mapItem)) }

        viewModelScope.launch {
            SocialInteractionsApiClient.toggleLike(
                contentType = "COMMENT",
                contentId = comment.commentId,
                action = "toggle",
                bearerToken = bearerToken
            ).onSuccess { (liked, count) ->
                fun syncItem(item: UniversalCommentItem): UniversalCommentItem {
                    if (item.commentId == comment.commentId) {
                        return item.copy(isLiked = liked, likesCount = count)
                    }
                    if (item.replies.isNotEmpty()) {
                        return item.copy(replies = item.replies.map(::syncItem))
                    }
                    return item
                }
                _uiState.update { it.copy(comments = it.comments.map(::syncItem)) }
            }.onFailure {
                _uiState.update { it.copy(comments = prevComments) }
            }
        }
    }

    fun deleteComment(comment: UniversalCommentItem, bearerToken: String, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        val state = _uiState.value
        viewModelScope.launch {
            SocialInteractionsApiClient.deleteComment(
                commentId = comment.commentId,
                contentType = state.contentType,
                contentId = state.contentId,
                bearerToken = bearerToken
            ).onSuccess { newTotal ->
                _uiState.update { cur ->
                    val updated = cur.comments
                        .filterNot { it.commentId == comment.commentId }
                        .map { top ->
                            val nextReplies = top.replies.filterNot { it.commentId == comment.commentId }
                            if (nextReplies.size != top.replies.size) {
                                top.copy(replies = nextReplies, replyCount = nextReplies.size)
                            } else top
                        }
                    cur.copy(comments = updated, totalCount = newTotal)
                }
                onDone(true, null)
            }.onFailure { err ->
                onDone(false, err.message ?: "حذف دیدگاه ناموفق بود.")
            }
        }
    }

    fun toggleQuickReaction(emoji: String, bearerToken: String, onRequireAuth: () -> Unit = {}) {
        if (bearerToken.isBlank()) {
            onRequireAuth()
            return
        }
        val state = _uiState.value
        val prevReactions = state.reactions
        val prevMine = state.myReaction
        val nextMine = if (prevMine == emoji) "" else emoji

        // Optimistic toggle / replace
        _uiState.update { cur ->
            val updated = cur.reactions.map { r ->
                when (r.emoji) {
                    prevMine -> r.copy(count = (r.count - 1).coerceAtLeast(0), selected = false)
                    nextMine -> r.copy(count = r.count + 1, selected = true)
                    else -> r.copy(selected = false)
                }
            }
            cur.copy(myReaction = nextMine, reactions = updated)
        }

        viewModelScope.launch {
            SocialInteractionsApiClient.toggleReaction(
                contentType = state.contentType,
                contentId = state.contentId,
                emoji = emoji,
                bearerToken = bearerToken
            ).onSuccess { (serverMine, serverReactions) ->
                _uiState.update { it.copy(myReaction = serverMine, reactions = serverReactions) }
            }.onFailure {
                _uiState.update { it.copy(myReaction = prevMine, reactions = prevReactions) }
            }
        }
    }
}
