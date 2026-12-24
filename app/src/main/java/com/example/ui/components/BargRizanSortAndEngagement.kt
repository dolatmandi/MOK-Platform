package com.example.ui.components

import com.example.ui.cms.MokText

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.draw.scale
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BargRizanVideoCommentItem
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.BargRizanVideoSorter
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
import com.example.ui.theme.TraditionalJade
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
 * Shares a dedicated video link via the native OS share sheet with clipboard fallback.
 */
fun shareMokVideoLink(
    context: Context,
    title: String,
    shareUrl: String
) {
    val safeUrl = shareUrl.trim().ifBlank { BargRizanVideoSorter.SHARE_BASE_URL }
    val shareText = if (title.isNotBlank()) "$title\n$safeUrl" else safeUrl
    val launched = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "ویدئو در MOK" })
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(intent, "اشتراک‌گذاری ویدئو").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.isSuccess
    if (!launched) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("MOK Video Link", safeUrl))
        Toast.makeText(context, "لینک ویدئو در حافظه کپی شد.", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Refined, medium-sized magnifying glass search trigger icon (48.dp touch target, 36.dp badge).
 */
@Composable
fun MokVideoSearchIconButton(
    isExpanded: Boolean,
    hasActiveQuery: Boolean,
    onClick: () -> Unit,
    darkSurface: Boolean = true,
    testTagName: String = "video_search_toggle_btn",
    contentDescriptionText: String = "جست‌وجو در ویدئوها",
    modifier: Modifier = Modifier
) {
    val highlighted = isExpanded || hasActiveQuery
    IconButton(
        onClick = onClick,
        modifier = modifier
            .testTag(testTagName)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        highlighted && darkSurface -> GoldAccent.copy(alpha = 0.24f)
                        highlighted && !darkSurface -> DeepGold.copy(alpha = 0.16f)
                        darkSurface -> MokMidnight.copy(alpha = 0.85f)
                        else -> WarmWhite.copy(alpha = 0.9f)
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        highlighted -> if (darkSurface) GoldLight else DeepGold
                        darkSurface -> GoldAccent.copy(alpha = 0.6f)
                        else -> GoldAccent.copy(alpha = 0.45f)
                    },
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isExpanded) Icons.Default.Close else Icons.Default.Search,
                contentDescription = null,
                tint = if (darkSurface) GoldLight else DarkBrown,
                modifier = Modifier.size(20.dp)
            )
            if (hasActiveQuery && !isExpanded) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (darkSurface) GoldLight else DeepGold)
                )
            }
        }
    }
}

/**
 * Expandable video search bar with clear button and clean typography.
 */
@Composable
fun MokVideoSearchBar(
    visible: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "جست‌وجو بر اساس عنوان، موضوع یا کلیدواژه...",
    darkSurface: Boolean = true,
    testTagPrefix: String = "video_search",
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = visible, modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (darkSurface) MokDeepNavy.copy(alpha = 0.94f) else WarmWhite,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = if (darkSurface) 0.55f else 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    MokText(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (darkSurface) WarmWhite.copy(alpha = 0.6f) else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = if (darkSurface) GoldLight else DeepGold,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("${testTagPrefix}_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "پاک کردن جست‌وجو",
                                tint = if (darkSurface) GoldLight else DarkBrown,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldAccent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = if (darkSurface) WarmWhite else DarkBrown,
                    unfocusedTextColor = if (darkSurface) WarmWhite else DarkBrown,
                    cursorColor = GoldAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_input")
            )
        }
    }
}

/**
 * Compact, delicate filter & sort menu icon button styled for the Barg-Rizan luxury header.
 * Keeps a 48.dp touch target while rendering a refined 36.dp inner visual badge.
 */
@Composable
fun BargRizanSortFilterButton(
    selectedSort: BargRizanVideoSort,
    onSelectSort: (BargRizanVideoSort) -> Unit,
    defaultSort: BargRizanVideoSort = BargRizanVideoSort.NEWEST,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val isCustomSort = selectedSort != defaultSort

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
                MokText(
                    text = "مرتب‌سازی ویدیوها",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal,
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
                                MokText(
                                    text = option.labelFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) GoldLight else WarmWhite,
                                    fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MokText(
                                    text = option.subtitleFa,
                                    style = MaterialTheme.typography.labelSmall,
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
    val contentTint = if (darkSurface) WarmWhite.copy(alpha = 0.80f) else TextSecondary
    val heartTint = if (likedByMe) Color(0xFFFF304F) else contentTint
    val chipBg = if (darkSurface) WarmWhite.copy(alpha = 0.08f) else DeepGold.copy(alpha = 0.07f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatChip(
            icon = Icons.Default.Visibility,
            value = JalaliCalendar.toPersianDigits(viewCount.coerceAtLeast(0L).toString()),
            tint = contentTint,
            bgColor = chipBg,
            label = "تعداد بازدید"
        )
        StatChip(
            icon = if (likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            value = JalaliCalendar.toPersianDigits(likesCount.coerceAtLeast(0).toString()),
            tint = heartTint,
            bgColor = if (likedByMe) Color(0xFFFF304F).copy(alpha = if (darkSurface) 0.18f else 0.11f) else chipBg,
            label = "تعداد لایک"
        )
        StatChip(
            icon = Icons.Default.ChatBubbleOutline,
            value = JalaliCalendar.toPersianDigits(commentsCount.coerceAtLeast(0).toString()),
            tint = contentTint,
            bgColor = chipBg,
            label = "تعداد دیدگاه"
        )
    }
}

@Composable
private fun StatChip(
    icon: ImageVector,
    value: String,
    tint: Color,
    bgColor: Color,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        modifier = Modifier.semantics { contentDescription = "$label: $value" }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            MokText(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/**
 * Instagram-inspired minimal horizontal video interaction bar:
 * - Animated heart like button + expanding ring + Persian count
 * - Comment bubble button + Persian count
 * - Share icon button + optional share count
 * - End-aligned Bookmark/Save icon with spring animation
 * - Subtle view count caption row beneath
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BargRizanVideoEngagementBar(
    viewCount: Long,
    likesCount: Int,
    commentsCount: Int,
    likedByMe: Boolean,
    onToggleLike: () -> Unit,
    onFocusComments: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier,
    savedByMe: Boolean = false,
    savesCount: Int = 0,
    sharesCount: Int = 0,
    onToggleSave: (() -> Unit)? = null
) {
    val primaryInk = if (darkSurface) WarmWhite else DarkBrown
    val subtleInk = if (darkSurface) WarmWhite.copy(alpha = 0.74f) else TextSecondary
    val accentGold = if (darkSurface) GoldLight else DeepGold
    val activeHeart = Color(0xFFFF304F)
    val heartTint by animateColorAsState(
        targetValue = if (likedByMe) activeHeart else primaryInk,
        animationSpec = tween(180),
        label = "barg_heart_tint"
    )
    val likePillBg by animateColorAsState(
        targetValue = if (likedByMe) activeHeart.copy(alpha = if (darkSurface) 0.16f else 0.10f) else primaryInk.copy(alpha = 0.06f),
        animationSpec = tween(220),
        label = "barg_like_bg"
    )
    val likePillBorder by animateColorAsState(
        targetValue = if (likedByMe) activeHeart.copy(alpha = 0.45f) else primaryInk.copy(alpha = 0.14f),
        animationSpec = tween(220),
        label = "barg_like_border"
    )

    val heartScale = remember { Animatable(1f) }
    val ringScale = remember { Animatable(0.65f) }
    val ringAlpha = remember { Animatable(0f) }
    var previousLiked by remember { mutableStateOf(likedByMe) }
    LaunchedEffect(likedByMe) {
        if (likedByMe && !previousLiked) {
            launch {
                heartScale.snapTo(0.72f)
                heartScale.animateTo(1.28f, spring(dampingRatio = 0.40f, stiffness = Spring.StiffnessMedium))
                heartScale.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow))
            }
            launch {
                ringScale.snapTo(0.65f)
                ringAlpha.snapTo(0.7f)
                launch { ringScale.animateTo(1.75f, tween(420, easing = FastOutSlowInEasing)) }
                ringAlpha.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
            }
        } else if (!likedByMe && previousLiked) {
            heartScale.animateTo(0.88f, tween(90))
            heartScale.animateTo(1f, spring(dampingRatio = 0.6f))
        }
        previousLiked = likedByMe
    }

    val saveScale by animateFloatAsState(
        targetValue = if (savedByMe) 1.14f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "save_bookmark_scale"
    )
    val pillBg = primaryInk.copy(alpha = 0.06f)
    val pillBorder = primaryInk.copy(alpha = 0.14f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Like (animated heart pill + expanding ring)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = likePillBg,
                    border = BorderStroke(0.9.dp, likePillBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onToggleLike)
                        .testTag("barg_video_like_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(24.dp)) {
                            if (ringAlpha.value > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = ringScale.value
                                            scaleY = ringScale.value
                                            alpha = ringAlpha.value
                                        }
                                        .border(1.8.dp, activeHeart, CircleShape)
                                )
                            }
                            Icon(
                                imageVector = if (likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (likedByMe) "لغو لایک" else "لایک ویدیو",
                                tint = heartTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = heartScale.value
                                        scaleY = heartScale.value
                                    }
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        AnimatedContent(
                            targetState = likesCount.coerceAtLeast(0),
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInVertically { it / 2 } + fadeIn(tween(180))) togetherWith
                                        (slideOutVertically { -it / 2 } + fadeOut(tween(140)))
                                } else {
                                    (slideInVertically { -it / 2 } + fadeIn(tween(180))) togetherWith
                                        (slideOutVertically { it / 2 } + fadeOut(tween(140)))
                                }
                            },
                            label = "barg_like_count"
                        ) { count ->
                            MokText(
                                text = JalaliCalendar.toPersianDigits(count.toString()),
                                style = MaterialTheme.typography.labelLarge,
                                color = heartTint,
                                fontWeight = if (likedByMe) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Comment pill
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = pillBg,
                    border = BorderStroke(0.9.dp, pillBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .then(
                            if (onFocusComments != null) Modifier.clickable(onClick = onFocusComments)
                            else Modifier
                        )
                        .testTag("barg_video_comment_count_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "دیدگاه‌ها",
                            tint = primaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        MokText(
                            text = JalaliCalendar.toPersianDigits(commentsCount.coerceAtLeast(0).toString()),
                            style = MaterialTheme.typography.labelLarge,
                            color = primaryInk,
                            fontWeight = if (commentsCount > 0) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }

                // Share pill
                if (onShare != null) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = pillBg,
                        border = BorderStroke(0.9.dp, pillBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onShare)
                            .testTag("barg_video_share_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "اشتراک‌گذاری ویدئو",
                                tint = primaryInk,
                                modifier = Modifier.size(19.dp)
                            )
                            if (sharesCount > 0) {
                                Spacer(Modifier.width(5.dp))
                                MokText(
                                    text = JalaliCalendar.toPersianDigits(sharesCount.coerceAtLeast(0).toString()),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = primaryInk,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // End-aligned Bookmark / Save
            if (onToggleSave != null) {
                Surface(
                    shape = CircleShape,
                    color = if (savedByMe) accentGold.copy(alpha = 0.14f) else pillBg,
                    border = BorderStroke(0.9.dp, if (savedByMe) accentGold.copy(alpha = 0.45f) else pillBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleSave)
                        .testTag("barg_video_save_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        if (savesCount > 0) {
                            MokText(
                                text = JalaliCalendar.toPersianDigits(savesCount.toString()),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (savedByMe) accentGold else subtleInk,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Icon(
                            imageVector = if (savedByMe) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (savedByMe) "حذف از ذخیره‌شده‌ها" else "ذخیره ویدیو",
                            tint = if (savedByMe) accentGold else primaryInk,
                            modifier = Modifier
                                .size(22.dp)
                                .scale(saveScale)
                        )
                    }
                }
            }
        }

        // Subtle caption line: view count + likes summary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .testTag("barg_video_view_count_badge"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MokText(
                text = "${JalaliCalendar.toPersianDigits(viewCount.coerceAtLeast(0L).toString())} بازدید",
                style = MaterialTheme.typography.labelSmall,
                color = subtleInk,
                maxLines = 1
            )
            if (likesCount > 0) {
                MokText(
                    text = "•  ${JalaliCalendar.toPersianDigits(likesCount.toString())} پسند",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (likedByMe) activeHeart else subtleInk,
                    fontWeight = if (likedByMe) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Persistent server-backed comment thread for a Barg-Rizan or Club video.
 * Requires a completed profile to post comments; shows the exact prompt and
 * «تکمیل پروفایل» button for guests or members with incomplete profiles.
 */
@Composable
fun BargRizanVideoCommentsSection(
    comments: List<BargRizanVideoCommentItem>,
    isLoading: Boolean,
    isAuthenticated: Boolean,
    isProfileComplete: Boolean = isAuthenticated,
    darkSurface: Boolean = false,
    onRequireAuth: () -> Unit,
    onOpenProfile: () -> Unit = onRequireAuth,
    onSubmitComment: (body: String, parentCommentId: String, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<BargRizanVideoCommentItem?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val primaryInk = if (darkSurface) WarmWhite else DarkBrown
    val subtleInk = if (darkSurface) WarmWhite.copy(alpha = 0.7f) else TextSecondary
    val cardBg = if (darkSurface) WarmWhite.copy(alpha = 0.06f) else WarmWhite.copy(alpha = 0.92f)
    val canComment = isAuthenticated && isProfileComplete
    val topLevel = remember(comments) { comments.filter { it.parentCommentId.isBlank() } }
    val repliesByParent = remember(comments) {
        comments.filter { it.parentCommentId.isNotBlank() }.groupBy { it.parentCommentId }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("barg_video_comments_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MokText(
            text = "دیدگاه‌ها (${JalaliCalendar.toPersianDigits(comments.size.toString())})",
            style = MaterialTheme.typography.titleSmall,
            color = if (darkSurface) GoldLight else DarkBrown,
            fontWeight = FontWeight.Normal
        )

        if (canComment) {
            replyingTo?.let { target ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (darkSurface) GoldAccent.copy(alpha = 0.16f) else DeepGold.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText(
                            text = "پاسخ به ${target.userName}: ${target.body}",
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { replyingTo = null },
                            modifier = Modifier.testTag("barg_video_cancel_reply_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "لغو پاسخ",
                                tint = primaryInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    placeholder = {
                        MokText(if (replyingTo != null) "پاسخ خود را بنویسید..." else "نظر خود را درباره این اجرا بنویسید...")
                    },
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
                        onSubmitComment(clean, replyingTo?.id.orEmpty()) { ok ->
                            isSubmitting = false
                            if (ok) {
                                draft = ""
                                replyingTo = null
                            }
                        }
                    },
                    enabled = draft.isNotBlank() && !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = LuxuryBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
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
                            contentDescription = "ارسال دیدگاه",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (darkSurface) GoldAccent.copy(alpha = 0.12f) else DeepGold.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("barg_video_profile_gate_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = null,
                            tint = if (darkSurface) GoldLight else DeepGold,
                            modifier = Modifier.size(20.dp)
                        )
                        MokText(
                            text = BargRizanVideoSorter.COMMENT_PROFILE_INCOMPLETE_MESSAGE,
                            style = MaterialTheme.typography.bodySmall,
                            color = primaryInk,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Button(
                        onClick = { if (isAuthenticated) onOpenProfile() else onRequireAuth() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldAccent,
                            contentColor = LuxuryBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("barg_video_complete_profile_btn")
                    ) {
                        MokText(
                            text = "تکمیل پروفایل",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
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
            MokText(
                text = "هنوز دیدگاهی ثبت نشده است. نخستین نفر باشید!",
                style = MaterialTheme.typography.bodySmall,
                color = subtleInk
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                topLevel.forEach { comment ->
                    val replies = repliesByParent[comment.id].orEmpty()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("barg_video_comment_${comment.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                        MokText(
                                            text = comment.userName.ifBlank { "عضو MOK" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (darkSurface) GoldLight else DeepGold,
                                            fontWeight = FontWeight.Normal
                                        )
                                        if (comment.createdAtMs > 0L) {
                                            MokText(
                                                text = JalaliCalendar.formatEpochJalaliDate(comment.createdAtMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = subtleInk
                                            )
                                        }
                                    }
                                    MokText(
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
                            if (canComment) {
                                TextButton(
                                    onClick = { replyingTo = comment },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("barg_video_reply_comment_${comment.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Reply,
                                        contentDescription = "پاسخ",
                                        tint = if (darkSurface) GoldLight else DeepGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    MokText(
                                        text = "پاسخ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (darkSurface) GoldLight else DeepGold
                                    )
                                }
                            }
                            if (replies.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.padding(start = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    replies.forEach { reply ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (darkSurface) WarmWhite.copy(alpha = 0.05f) else DeepGold.copy(alpha = 0.06f),
                                            border = BorderStroke(0.6.dp, GoldAccent.copy(alpha = 0.22f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("barg_video_reply_${reply.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        MokText(
                                                            text = reply.userName.ifBlank { "عضو MOK" },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (darkSurface) GoldLight else TraditionalJade,
                                                            fontWeight = FontWeight.Normal
                                                        )
                                                        if (reply.createdAtMs > 0L) {
                                                            MokText(
                                                                text = JalaliCalendar.formatEpochJalaliDate(reply.createdAtMs),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = subtleInk
                                                            )
                                                        }
                                                    }
                                                    MokText(
                                                        text = reply.body,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = primaryInk
                                                    )
                                                }
                                                if (reply.canDelete) {
                                                    IconButton(
                                                        onClick = { onDeleteComment(reply.id) },
                                                        modifier = Modifier.testTag("barg_video_delete_comment_${reply.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DeleteOutline,
                                                            contentDescription = "حذف پاسخ",
                                                            tint = ErrorRed.copy(alpha = 0.9f),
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
                    }
                }
            }
        }
    }
}
