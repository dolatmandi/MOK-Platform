package com.example.ui.components.social

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QuickReactionSummary
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val SocialHeartColor = Color(0xFFFF304F)

fun toPersianDigits(value: String): String {
    val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(value.length)
    for (ch in value) {
        if (ch in '0'..'9') sb.append(persian[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

fun formatSocialCountFa(count: Long): String = when {
    count >= 1_000_000L -> toPersianDigits(String.format("%.1fM", count / 1_000_000.0))
    count >= 1_000L -> toPersianDigits(String.format("%.1fK", count / 1_000.0))
    else -> toPersianDigits(count.coerceAtLeast(0L).toString())
}

@Composable
fun UniversalLikeButton(
    isLiked: Boolean,
    likesCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false,
    testTagName: String = "universal_like_btn"
) {
    val heartScale = remember { Animatable(1f) }
    val ringScale = remember { Animatable(0.6f) }
    val ringAlpha = remember { Animatable(0f) }
    var previousLiked by remember { mutableStateOf(isLiked) }

    LaunchedEffect(isLiked) {
        if (isLiked && !previousLiked) {
            launch {
                heartScale.snapTo(0.72f)
                heartScale.animateTo(
                    targetValue = 1.28f,
                    animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)
                )
                heartScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow)
                )
            }
            launch {
                ringScale.snapTo(0.65f)
                ringAlpha.snapTo(0.65f)
                launch {
                    ringScale.animateTo(1.75f, animationSpec = tween(420, easing = FastOutSlowInEasing))
                }
                ringAlpha.animateTo(0f, animationSpec = tween(420, easing = FastOutSlowInEasing))
            }
        } else if (!isLiked && previousLiked) {
            heartScale.animateTo(0.88f, animationSpec = tween(90))
            heartScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.6f))
        }
        previousLiked = isLiked
    }

    val defaultTint = if (darkSurface) CreamBg else TextPrimary
    val activeTint = if (darkSurface) SocialHeartColor else ErrorRed
    val pillBg by animateColorAsState(
        targetValue = when {
            isLiked -> activeTint.copy(alpha = if (darkSurface) 0.16f else 0.10f)
            darkSurface -> CreamBg.copy(alpha = 0.06f)
            else -> DeepGold.copy(alpha = 0.06f)
        },
        animationSpec = tween(220),
        label = "like_pill_bg"
    )
    val pillBorder by animateColorAsState(
        targetValue = when {
            isLiked -> activeTint.copy(alpha = 0.45f)
            darkSurface -> CreamBg.copy(alpha = 0.14f)
            else -> GoldHairline
        },
        animationSpec = tween(220),
        label = "like_pill_border"
    )
    val contentTint by animateColorAsState(
        targetValue = if (isLiked) activeTint else defaultTint,
        animationSpec = tween(180),
        label = "like_content_tint"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = pillBg,
        border = BorderStroke(0.9.dp, pillBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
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
                            .border(1.8.dp, activeTint, CircleShape)
                    )
                }
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "لغو پسندیدن" else "پسندیدن",
                    tint = contentTint,
                    modifier = Modifier
                        .size(21.dp)
                        .graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        }
                )
            }
            Spacer(Modifier.width(6.dp))
            AnimatedContent(
                targetState = likesCount,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInVertically { it / 2 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically { -it / 2 } + fadeOut(tween(140)))
                    } else {
                        (slideInVertically { -it / 2 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically { it / 2 } + fadeOut(tween(140)))
                    }
                },
                label = "like_count_anim"
            ) { count ->
                MokText(
                    text = formatSocialCountFa(count.toLong()),
                    style = MaterialTheme.typography.labelLarge,
                    color = contentTint,
                    fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun UniversalCommentButton(
    commentsCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    commentsEnabled: Boolean = true,
    darkSurface: Boolean = false,
    testTagName: String = "universal_comment_btn"
) {
    val baseTint = when {
        !commentsEnabled -> if (darkSurface) CreamBg.copy(alpha = 0.44f) else TextSecondary.copy(alpha = 0.58f)
        darkSurface -> CreamBg
        else -> TextPrimary
    }
    val pillBg = when {
        !commentsEnabled -> Color.Transparent
        darkSurface -> CreamBg.copy(alpha = 0.06f)
        else -> DeepGold.copy(alpha = 0.06f)
    }
    val pillBorder = when {
        !commentsEnabled -> (if (darkSurface) CreamBg else TextSecondary).copy(alpha = 0.16f)
        darkSurface -> CreamBg.copy(alpha = 0.14f)
        else -> GoldHairline
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = pillBg,
        border = BorderStroke(0.9.dp, pillBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = true, onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = if (commentsEnabled) "مشاهده و ثبت نظرات" else "نظرات غیرفعال است",
                tint = baseTint,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(6.dp))
            AnimatedContent(
                targetState = if (commentsEnabled) formatSocialCountFa(commentsCount.toLong()) else "بسته",
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "comment_count_anim"
            ) { label ->
                MokText(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = baseTint,
                    fontWeight = if (commentsEnabled && commentsCount > 0) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

/**
 * Instagram-style quick reactions bar pinned above the comment composer.
 * Supports toggle-off and replacement with clear active state and 48.dp touch targets.
 */
@Composable
fun CommentReactionBar(
    reactions: List<QuickReactionSummary>,
    onSelectReaction: (String) -> Unit,
    darkSurface: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bgColor = if (darkSurface) MokDeepNavy else CreamBg
    val selectedBg = if (darkSurface) GoldAccent.copy(alpha = 0.28f) else GoldLight.copy(alpha = 0.52f)
    val idleBg = if (darkSurface) WarmWhite.copy(alpha = 0.05f) else WarmWhite.copy(alpha = 0.65f)
    val selectedBorder = if (darkSurface) GoldLight else DeepGold
    val idleBorder = if (darkSurface) GoldAccent.copy(alpha = 0.16f) else GoldHairline
    val countTint = if (darkSurface) GoldLight else TextPrimary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        reactions.forEach { reaction ->
            val scale by animateFloatAsState(
                targetValue = if (reaction.selected) 1.05f else 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                label = "reaction_scale_${reaction.emoji}"
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (reaction.selected) selectedBg else idleBg,
                border = BorderStroke(if (reaction.selected) 1.2.dp else 0.7.dp, if (reaction.selected) selectedBorder else idleBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onSelectReaction(reaction.emoji) }
                    .testTag("reaction_emoji_${reaction.emoji}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MokText(
                        text = reaction.emoji,
                        fontSize = 20.sp
                    )
                    if (reaction.count > 0) {
                        MokText(
                            text = formatSocialCountFa(reaction.count.toLong()),
                            style = MaterialTheme.typography.labelSmall,
                            color = countTint,
                            fontWeight = if (reaction.selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Wraps any image or album viewport to enable single tap (open viewer) + double tap (like heart burst).
 */
@Composable
fun DoubleTapLikeSurface(
    onDoubleTapLike: () -> Unit,
    modifier: Modifier = Modifier,
    onSingleTap: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var burstToken by remember { mutableIntStateOf(0) }
    var burstRotation by remember { mutableFloatStateOf(-8f) }
    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.5f) }
    val ringAlpha = remember { Animatable(0f) }

    LaunchedEffect(burstToken) {
        if (burstToken == 0) return@LaunchedEffect
        scale.snapTo(0.24f)
        alpha.snapTo(1f)
        ringScale.snapTo(0.55f)
        ringAlpha.snapTo(0.75f)
        launch {
            ringScale.animateTo(1.65f, animationSpec = tween(480, easing = FastOutSlowInEasing))
        }
        launch {
            ringAlpha.animateTo(0f, animationSpec = tween(480, easing = FastOutSlowInEasing))
        }
        launch {
            scale.animateTo(
                targetValue = 1.24f,
                animationSpec = spring(dampingRatio = 0.40f, stiffness = Spring.StiffnessMedium)
            )
            scale.animateTo(1.02f, animationSpec = tween(140))
        }
        delay(430)
        alpha.animateTo(0f, animationSpec = tween(260, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier.pointerInput(onSingleTap, onDoubleTapLike) {
            detectTapGestures(
                onTap = { onSingleTap?.invoke() },
                onDoubleTap = {
                    burstRotation = if (burstToken % 2 == 0) -9f else 9f
                    burstToken += 1
                    onDoubleTapLike()
                }
            )
        }
    ) {
        content()
        if (alpha.value > 0.01f || ringAlpha.value > 0.01f) {
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.Center
            ) {
                if (ringAlpha.value > 0.01f) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer {
                                scaleX = ringScale.value
                                scaleY = ringScale.value
                                this.alpha = ringAlpha.value
                            }
                            .border(2.5.dp, WarmWhite.copy(alpha = 0.85f), CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                            rotationZ = burstRotation
                            this.alpha = alpha.value
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    SocialHeartColor.copy(alpha = 0.34f),
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = WarmWhite.copy(alpha = 0.88f),
                        modifier = Modifier.size(86.dp)
                    )
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = SocialHeartColor,
                        modifier = Modifier.size(76.dp)
                    )
                }
            }
        }
    }
}
