package com.example.ui.components.social

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.QUICK_REACTION_EMOJIS
import com.example.data.model.QuickReactionSummary
import com.example.data.model.UniversalCommentItem
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite

private fun formatRelativeFa(epochMs: Long, createdAtIso: String): String {
    val ts = if (epochMs > 0L) epochMs else return if (createdAtIso.length >= 10) toPersianDigits(createdAtIso.take(10)) else "همین الان"
    val diffSec = ((System.currentTimeMillis() - ts) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "لحظاتی پیش"
        diffSec < 3600L -> "${toPersianDigits((diffSec / 60L).toString())} دقیقه پیش"
        diffSec < 86_400L -> "${toPersianDigits((diffSec / 3600L).toString())} ساعت پیش"
        diffSec < 604_800L -> "${toPersianDigits((diffSec / 86_400L).toString())} روز پیش"
        else -> "${toPersianDigits((diffSec / 604_800L).toString())} هفته پیش"
    }
}

/**
 * Instagram-inspired expandable 2-stage comments Bottom Sheet for MOK:
 * - Initial open at ~55% height (SheetValue.PartiallyExpanded) with dimmed backdrop & drag handle.
 * - Smooth drag up to full height (SheetValue.Expanded) and down to half or dismiss.
 * - Preserves LazyColumn scroll state across expansion transitions.
 * - Pinned IME-safe reply chip, quick reactions bar, and composer at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalCommentsBottomSheet(
    title: String,
    comments: List<UniversalCommentItem>,
    totalCount: Int = comments.sumOf { 1 + it.replies.size },
    isLoading: Boolean = false,
    isLoadingMore: Boolean = false,
    hasMore: Boolean = false,
    isSending: Boolean = false,
    errorText: String? = null,
    sendErrorText: String? = null,
    commentsEnabled: Boolean = true,
    canModerate: Boolean = false,
    isAuthenticated: Boolean = true,
    currentDisplayName: String = "",
    currentAvatarUrl: String = "",
    darkSurface: Boolean = true,
    reactions: List<QuickReactionSummary> = QUICK_REACTION_EMOJIS.map { QuickReactionSummary(it) },
    replyingTo: UniversalCommentItem? = null,
    onReplyTargetChange: (UniversalCommentItem?) -> Unit = {},
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit = {},
    onSubmitComment: (body: String, onDone: (Boolean) -> Unit) -> Unit,
    onToggleCommentLike: (UniversalCommentItem) -> Unit,
    onSelectReaction: (String) -> Unit = {},
    onDeleteComment: (UniversalCommentItem) -> Unit = {},
    onReportComment: ((UniversalCommentItem) -> Unit)? = null,
    onBlockUser: ((UniversalCommentItem) -> Unit)? = null,
    onRequireAuth: (() -> Unit)? = null,
    sheetTestTag: String = "universal_comments_sheet"
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }
    var lastFailedDraft by remember { mutableStateOf<String?>(null) }
    val expandedReplies = remember { mutableStateMapOf<String, Boolean>() }

    // Ensure clean 2-stage height fraction: partially expanded fills ~55%, expanded fills ~95%
    val sheetHeightFraction = when (sheetState.targetValue) {
        SheetValue.Expanded -> 0.96f
        else -> 0.62f
    }

    val containerColor = if (darkSurface) MokMidnight else WarmWhite
    val primaryText = if (darkSurface) WarmWhite else TextPrimary
    val secondaryText = if (darkSurface) CreamBg.copy(alpha = 0.72f) else TextSecondary
    val dividerColor = if (darkSurface) GoldAccent.copy(alpha = 0.24f) else GoldHairline
    val handleColor = if (darkSurface) GoldLight.copy(alpha = 0.50f) else DeepGold.copy(alpha = 0.42f)

    // Auto-expand replies when a user adds a reply or taps reply on a parent thread
    LaunchedEffect(replyingTo?.commentId) {
        val parentKey = replyingTo?.let { it.parentCommentId.ifBlank { it.commentId } }
        if (!parentKey.isNullOrBlank()) expandedReplies[parentKey] = true
    }

    fun sendNow(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || isSending || !commentsEnabled) return
        lastFailedDraft = null
        onSubmitComment(trimmed) { ok ->
            if (ok) {
                draft = ""
                onReplyTargetChange(null)
            } else {
                lastFailedDraft = trimmed
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = containerColor,
        contentColor = primaryText,
        scrimColor = Color.Black.copy(alpha = 0.58f),
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) },
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(handleColor)
                )
            }
        }
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(sheetHeightFraction)
                    .navigationBarsPadding()
                    .imePadding()
                    .testTag(sheetTestTag)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MokText(
                                text = "نظرات",
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            MokText(
                                text = toPersianDigits(totalCount.coerceAtLeast(0).toString()),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (darkSurface) GoldLight else DeepGold
                            )
                        }
                        if (title.isNotBlank()) {
                            MokText(
                                text = title,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن نظرات",
                            tint = primaryText
                        )
                    }
                }
                HorizontalDivider(color = dividerColor)

                // Scrollable Comments Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when {
                        isLoading && comments.isEmpty() -> {
                            CircularProgressIndicator(
                                color = if (darkSurface) GoldLight else DeepGold,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        !errorText.isNullOrBlank() && comments.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MokText(
                                    text = errorText,
                                    color = primaryText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onRefresh,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (darkSurface) GoldAccent else MokDeepNavy,
                                        contentColor = if (darkSurface) MokMidnight else GoldLight
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    MokText("تلاش مجدد")
                                }
                            }
                        }
                        comments.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = (if (darkSurface) GoldLight else DeepGold).copy(alpha = 0.65f),
                                    modifier = Modifier.size(44.dp)
                                )
                                MokText(
                                    text = if (commentsEnabled) "هنوز نظری ثبت نشده است" else "ثبت نظر برای این محتوا غیرفعال است",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = primaryText
                                )
                                if (commentsEnabled) {
                                    MokText(
                                        text = "اولین نفری باشید که دیدگاه خود را به اشتراک می‌گذارد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryText,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("comments_lazy_list"),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(comments, key = { it.commentId }) { item ->
                                    val repliesExpanded = expandedReplies[item.commentId] == true
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CommentItem(
                                            comment = item,
                                            isReply = false,
                                            darkSurface = darkSurface,
                                            canModerate = canModerate,
                                            onReply = { onReplyTargetChange(item) },
                                            onLike = { onToggleCommentLike(item) },
                                            onDelete = { onDeleteComment(item) },
                                            onReport = onReportComment?.let { cb -> { cb(item) } },
                                            onBlock = onBlockUser?.let { cb -> { cb(item) } }
                                        )
                                        if (item.replies.isNotEmpty()) {
                                            if (repliesExpanded) {
                                                Column(
                                                    modifier = Modifier
                                                        .padding(start = 42.dp)
                                                        .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    item.replies.forEach { reply ->
                                                        CommentItem(
                                                            comment = reply,
                                                            isReply = true,
                                                            darkSurface = darkSurface,
                                                            canModerate = canModerate,
                                                            onReply = { onReplyTargetChange(reply) },
                                                            onLike = { onToggleCommentLike(reply) },
                                                            onDelete = { onDeleteComment(reply) },
                                                            onReport = onReportComment?.let { cb -> { cb(reply) } },
                                                            onBlock = onBlockUser?.let { cb -> { cb(reply) } }
                                                        )
                                                    }
                                                }
                                            }
                                            TextButton(
                                                onClick = { expandedReplies[item.commentId] = !repliesExpanded },
                                                modifier = Modifier
                                                    .padding(start = 38.dp)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                MokText(
                                                    text = if (repliesExpanded) {
                                                        "پنهان کردن پاسخ‌ها"
                                                    } else {
                                                        "مشاهده ${toPersianDigits(item.replies.size.toString())} پاسخ"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (darkSurface) GoldLight else DeepGold
                                                )
                                            }
                                        }
                                    }
                                }
                                if (hasMore) {
                                    item(key = "load_more_footer") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isLoadingMore) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    color = if (darkSurface) GoldLight else DeepGold,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            } else {
                                                TextButton(
                                                    onClick = onLoadMore,
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    MokText(
                                                        "نمایش نظرات بیشتر",
                                                        color = if (darkSurface) GoldLight else DeepGold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Reply target chip
                AnimatedVisibility(visible = replyingTo != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (darkSurface) MokRoyalNavy else CreamBg)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText(
                            text = "در حال پاسخ به ${replyingTo?.authorName.orEmpty()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (darkSurface) GoldLight else DeepGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onReplyTargetChange(null) }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "لغو پاسخ",
                                tint = primaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Send error banner with retry
                AnimatedVisibility(visible = !sendErrorText.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ErrorRed.copy(alpha = 0.14f))
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText(
                            text = sendErrorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (darkSurface) WarmWhite else ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                        lastFailedDraft?.let { retryText ->
                            TextButton(
                                onClick = { sendNow(retryText) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                MokText("تلاش مجدد", color = if (darkSurface) GoldLight else ErrorRed)
                            }
                        }
                    }
                }

                HorizontalDivider(color = dividerColor)

                // Quick emoji reactions pinned above input
                CommentReactionBar(
                    reactions = reactions,
                    onSelectReaction = onSelectReaction,
                    darkSurface = darkSurface
                )

                // Pinned IME-safe composer
                if (!commentsEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (darkSurface) MokDeepNavy else CreamBg)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = secondaryText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText("امکان ثبت نظر برای این محتوا غیرفعال است.", style = MaterialTheme.typography.bodySmall, color = secondaryText)
                    }
                } else if (!isAuthenticated && onRequireAuth != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (darkSurface) MokDeepNavy else CreamBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRequireAuth,
                            border = BorderStroke(1.dp, if (darkSurface) GoldLight else DeepGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("comments_require_auth_btn")
                        ) {
                            MokText(
                                text = "برای ثبت نظر وارد حساب کاربری شوید",
                                color = if (darkSurface) GoldLight else TextPrimary
                            )
                        }
                    }
                } else {
                    CommentInputBar(
                        draft = draft,
                        onDraftChange = { draft = it },
                        avatarUrl = currentAvatarUrl,
                        displayName = currentDisplayName,
                        isSending = isSending,
                        darkSurface = darkSurface,
                        onSend = { sendNow(draft) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentInputBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    avatarUrl: String,
    displayName: String,
    isSending: Boolean,
    darkSurface: Boolean,
    onSend: () -> Unit
) {
    val bgColor = if (darkSurface) MokDeepNavy else CreamBg
    val textColor = if (darkSurface) WarmWhite else TextPrimary
    val hintColor = if (darkSurface) CreamBg.copy(alpha = 0.56f) else TextSecondary
    val accent = if (darkSurface) GoldLight else DeepGold

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (darkSurface) MokRoyalNavy else WarmWhite)
                .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = displayName.ifBlank { "تصویر کاربر" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PersonOutline,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            placeholder = {
                MokText(
                    text = if (displayName.isNotBlank()) "نظر شما با نام $displayName..." else "نظر خود را بنویسید...",
                    style = MaterialTheme.typography.bodySmall,
                    color = hintColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            maxLines = 4,
            shape = RoundedCornerShape(24.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (draft.isNotBlank()) onSend() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = accent.copy(alpha = 0.35f),
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
                cursorColor = accent
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("universal_comment_input")
        )
        IconButton(
            enabled = draft.isNotBlank() && !isSending,
            onClick = onSend,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(
                    when {
                        draft.isNotBlank() && darkSurface -> GoldAccent
                        draft.isNotBlank() -> MokDeepNavy
                        darkSurface -> MokRoyalNavy
                        else -> GoldHairline
                    }
                )
                .testTag("universal_comment_send_btn")
        ) {
            if (isSending) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = if (darkSurface) MokMidnight else GoldLight,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "ارسال نظر",
                    tint = when {
                        draft.isNotBlank() && darkSurface -> MokMidnight
                        draft.isNotBlank() -> GoldLight
                        else -> hintColor
                    },
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun CommentItem(
    comment: UniversalCommentItem,
    isReply: Boolean,
    darkSurface: Boolean,
    canModerate: Boolean,
    onReply: () -> Unit,
    onLike: () -> Unit,
    onDelete: () -> Unit,
    onReport: (() -> Unit)? = null,
    onBlock: (() -> Unit)? = null
) {
    var menuOpen by remember { mutableStateOf(false) }
    val primaryText = if (darkSurface) WarmWhite else TextPrimary
    val bodyText = if (darkSurface) CreamBg.copy(alpha = 0.94f) else TextPrimary
    val secondaryText = if (darkSurface) CreamBg.copy(alpha = 0.60f) else TextSecondary
    val accent = if (darkSurface) GoldLight else DeepGold
    val showMenu = comment.isOwnComment || canModerate || onReport != null

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (isReply) 30.dp else 36.dp)
                .clip(CircleShape)
                .background(if (comment.isAdminReply) GoldAccent.copy(alpha = 0.25f) else if (darkSurface) MokRoyalNavy else CreamBg)
                .border(1.dp, if (comment.isAdminReply || comment.isVerified) accent else accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (comment.authorAvatarUrl.isNotBlank()) {
                AsyncImage(
                    model = comment.authorAvatarUrl,
                    contentDescription = comment.authorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                MokText(
                    text = comment.authorName.trim().take(1).ifBlank { "ک" },
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MokText(
                    text = comment.authorName.ifBlank { "کاربر MOK" },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (comment.isAdminReply) accent else primaryText,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (comment.isVerified || comment.isAdminReply) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "تایید شده",
                        tint = if (comment.isAdminReply) accent else Color(0xFF4FC3F7),
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (comment.isAdminReply) {
                    Surface(
                        color = GoldAccent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        MokText(
                            text = "مدیریت",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                MokText(
                    text = formatRelativeFa(comment.createdAtEpochMs, comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText
                )
            }

            MokText(
                text = buildString {
                    if (comment.replyToName.isNotBlank()) {
                        append("@")
                        append(comment.replyToName)
                        append("  ")
                    }
                    append(comment.body)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = bodyText,
                lineHeight = 20.sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onReply)
                        .padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "پاسخ",
                        tint = secondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    MokText("پاسخ", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                }
                if (showMenu) {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "گزینه‌های بیشتر",
                                tint = secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            if (onReport != null) {
                                DropdownMenuItem(
                                    text = { MokText("گزارش نظر") },
                                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                    onClick = { menuOpen = false; onReport() }
                                )
                            }
                            if (comment.isOwnComment || canModerate) {
                                DropdownMenuItem(
                                    text = { MokText("حذف نظر", color = ErrorRed) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ErrorRed) },
                                    onClick = { menuOpen = false; onDelete() }
                                )
                            }
                            if (canModerate && onBlock != null) {
                                DropdownMenuItem(
                                    text = { MokText("مسدودسازی کاربر", color = ErrorRed) },
                                    leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = ErrorRed) },
                                    onClick = { menuOpen = false; onBlock() }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Independent Instagram-style comment heart like
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onLike)
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = if (comment.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (comment.isLiked) "لغو پسندیدن نظر" else "پسندیدن نظر",
                tint = if (comment.isLiked) SocialHeartColor else secondaryText,
                modifier = Modifier.size(18.dp)
            )
            if (comment.likesCount > 0) {
                MokText(
                    text = formatSocialCountFa(comment.likesCount.toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (comment.isLiked) SocialHeartColor else secondaryText
                )
            }
        }
    }
}
