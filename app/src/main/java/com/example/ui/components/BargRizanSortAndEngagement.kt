package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BargRizanVideoCommentItem
import com.example.data.model.BargRizanVideoSort
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

private fun BargRizanVideoSort.menuIcon(): ImageVector = when (this) {
    BargRizanVideoSort.NEWEST -> Icons.Default.NewReleases
    BargRizanVideoSort.OLDEST -> Icons.Default.History
    BargRizanVideoSort.MOST_VIEWED -> Icons.Default.TrendingUp
    BargRizanVideoSort.MOST_LIKED -> Icons.Default.Favorite
    BargRizanVideoSort.MOST_COMMENTED -> Icons.Default.ChatBubbleOutline
}

/**
 * Compact, delicate filter & sort menu icon button styled for the Barg-Rizan luxury header.
 * Keeps a 48.dp touch target while rendering a refined 36.dp inner visual badge.
 */
@Composable
fun BargRizanSortFilterButton(
    selectedSort: BargRizanVideoSort,
    onSelectSort: (BargRizanVideoSort) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val isCustomSort = selectedSort != BargRizanVideoSort.NEWEST

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier
                .testTag("barg_rizan_filter_button")
                .semantics {
                    contentDescription = "مرتب‌سازی و فیلتر ویدیوهای برگ‌ریزان (فعال: ${selectedSort.labelFa})"
                }
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isCustomSort) GoldAccent.copy(alpha = 0.22f)
                        else MokMidnight.copy(alpha = 0.85f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isCustomSort) GoldLight else GoldAccent.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    tint = GoldLight,
                    modifier = Modifier.size(20.dp)
                )
                if (isCustomSort) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(GoldLight)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MokDeepNavy,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .width(248.dp)
                .testTag("barg_rizan_filter_menu")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "مرتب‌سازی ویدیوها",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                Spacer(Modifier.height(2.dp))
                BargRizanVideoSort.entries.forEach { option ->
                    val selected = option == selectedSort
                    Surface(
                        onClick = {
                            onSelectSort(option)
                            expanded = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) GoldAccent.copy(alpha = 0.20f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("barg_rizan_sort_option_${option.apiKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = option.menuIcon(),
                                contentDescription = null,
                                tint = if (selected) GoldLight else WarmWhite.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.labelFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) GoldLight else WarmWhite,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = option.subtitleFa,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = WarmWhite.copy(alpha = 0.60f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "انتخاب‌شده",
                                    tint = GoldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact stats footer displayed inside Barg-Rizan video cards.
 */
@Composable
fun BargRizanVideoStatsRow(
    viewCount: Long,
    likesCount: Int,
    commentsCount: Int,
    likedByMe: Boolean = false,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val contentTint = if (darkSurface) WarmWhite.copy(alpha = 0.78f) else TextSecondary
    val heartTint = if (likedByMe) StageBurgundy else contentTint
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatChip(
            icon = Icons.Default.Visibility,
            value = JalaliCalendar.toPersianDigits(viewCount.coerceAtLeast(0L).toString()),
            tint = contentTint,
            label = "تعداد بازدید"
        )
        StatChip(
            icon = if (likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            value = JalaliCalendar.toPersianDigits(likesCount.coerceAtLeast(0).toString()),
            tint = heartTint,
            label = "تعداد لایک"
        )
        StatChip(
            icon = Icons.Default.ChatBubbleOutline,
            value = JalaliCalendar.toPersianDigits(commentsCount.coerceAtLeast(0).toString()),
            tint = contentTint,
            label = "تعداد دیدگاه"
        )
    }
}

@Composable
private fun StatChip(
    icon: ImageVector,
    value: String,
    tint: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.semantics { contentDescription = "$label: $value" }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}

/**
 * Interactive video engagement strip showing real view count, toggleable like button,
 * and comment counter.
 */
@Composable
fun BargRizanVideoEngagementBar(
    viewCount: Long,
    likesCount: Int,
    commentsCount: Int,
    likedByMe: Boolean,
    onToggleLike: () -> Unit,
    onFocusComments: (() -> Unit)? = null,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryInk = if (darkSurface) WarmWhite else DarkBrown
    val subtleInk = if (darkSurface) WarmWhite.copy(alpha = 0.72f) else TextSecondary
    val chipBg = if (darkSurface) WarmWhite.copy(alpha = 0.08f) else DeepGold.copy(alpha = 0.09f)
    val likedBg = if (darkSurface) StageBurgundy.copy(alpha = 0.45f) else StageBurgundy.copy(alpha = 0.14f)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = chipBg,
            border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.35f)),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("barg_video_view_count_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = "تعداد بازدید",
                    tint = if (darkSurface) GoldLight else DeepGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${JalaliCalendar.toPersianDigits(viewCount.coerceAtLeast(0L).toString())} بازدید",
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryInk,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Surface(
            onClick = onToggleLike,
            shape = RoundedCornerShape(12.dp),
            color = if (likedByMe) likedBg else chipBg,
            border = BorderStroke(
                1.dp,
                if (likedByMe) StageBurgundy else GoldAccent.copy(alpha = 0.35f)
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("barg_video_like_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (likedByMe) "لغو لایک" else "لایک ویدیو",
                    tint = if (likedByMe) Color(0xFFFF6B81) else subtleInk,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = JalaliCalendar.toPersianDigits(likesCount.coerceAtLeast(0).toString()),
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = chipBg,
            border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.35f)),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .then(
                    if (onFocusComments != null) Modifier.clickable(onClick = onFocusComments)
                    else Modifier
                )
                .testTag("barg_video_comment_count_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = "تعداد نظرات",
                    tint = subtleInk,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = JalaliCalendar.toPersianDigits(commentsCount.coerceAtLeast(0).toString()),
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryInk,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Persistent server-backed comment thread for a Barg-Rizan video.
 */
@Composable
fun BargRizanVideoCommentsSection(
    comments: List<BargRizanVideoCommentItem>,
    isLoading: Boolean,
    isAuthenticated: Boolean,
    darkSurface: Boolean = false,
    onRequireAuth: () -> Unit,
    onSubmitComment: (String, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val primaryInk = if (darkSurface) WarmWhite else DarkBrown
    val subtleInk = if (darkSurface) WarmWhite.copy(alpha = 0.7f) else TextSecondary
    val cardBg = if (darkSurface) WarmWhite.copy(alpha = 0.06f) else WarmWhite.copy(alpha = 0.92f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("barg_video_comments_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "دیدگاه‌ها (${JalaliCalendar.toPersianDigits(comments.size.toString())})",
            style = MaterialTheme.typography.titleSmall,
            color = if (darkSurface) GoldLight else DarkBrown,
            fontWeight = FontWeight.Bold
        )

        if (isAuthenticated) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    placeholder = { Text("نظر خود را درباره این اجرا بنویسید...") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = if (darkSurface) WarmWhite.copy(alpha = 0.28f) else DeepGold.copy(alpha = 0.4f),
                        focusedTextColor = primaryInk,
                        unfocusedTextColor = primaryInk,
                        cursorColor = GoldAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("barg_video_comment_input")
                )
                Button(
                    onClick = {
                        val clean = draft.trim()
                        if (clean.isEmpty() || isSubmitting) return@Button
                        isSubmitting = true
                        onSubmitComment(clean) { ok ->
                            isSubmitting = false
                            if (ok) draft = ""
                        }
                    },
                    enabled = draft.isNotBlank() && !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = LuxuryBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("barg_video_comment_send_btn")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = LuxuryBlack
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسال نظر",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            OutlinedButton(
                onClick = onRequireAuth,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("barg_video_login_to_comment_btn")
            ) {
                Text(
                    text = "برای ثبت لایک، بازدید و دیدگاه وارد حساب کاربری شوید",
                    color = if (darkSurface) GoldLight else DarkBrown,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (isLoading && comments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GoldAccent, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        } else if (comments.isEmpty()) {
            Text(
                text = "هنوز دیدگاهی ثبت نشده است. نخستین نفر باشید!",
                style = MaterialTheme.typography.bodySmall,
                color = subtleInk
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                comments.forEach { comment ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("barg_video_comment_${comment.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = comment.userName.ifBlank { "عضو MOK" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (darkSurface) GoldLight else DeepGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (comment.createdAtMs > 0L) {
                                        Text(
                                            text = JalaliCalendar.formatEpochJalaliDate(comment.createdAtMs),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = subtleInk
                                        )
                                    }
                                }
                                Text(
                                    text = comment.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = primaryInk
                                )
                            }
                            if (comment.canDelete) {
                                IconButton(
                                    onClick = { onDeleteComment(comment.id) },
                                    modifier = Modifier.testTag("barg_video_delete_comment_${comment.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "حذف نظر",
                                        tint = ErrorRed.copy(alpha = 0.9f),
                                        modifier = Modifier.size(18.dp)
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
