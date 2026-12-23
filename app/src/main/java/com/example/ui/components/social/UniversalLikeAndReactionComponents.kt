package com.example.ui.components.social

import com.example.ui.cms.MokText

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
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
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium),
        label = "universal_heart_scale"
    )
    val defaultTint = if (darkSurface) CreamBg else TextPrimary
    val activeTint = if (darkSurface) SocialHeartColor else ErrorRed

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTagName)
    ) {
        Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (isLiked) "لغو پسندیدن" else "پسندیدن",
            tint = if (isLiked) activeTint else defaultTint,
            modifier = Modifier
                .size(22.dp)
                .scale(if (isLiked) scale else 1f)
        )
        Spacer(Modifier.width(5.dp))
        MokText(
            text = formatSocialCountFa(likesCount.toLong()),
            style = MaterialTheme.typography.labelLarge,
            color = if (isLiked) activeTint else defaultTint,
            fontWeight = if (isLiked) FontWeight.SemiBold else FontWeight.Normal
        )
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
        !commentsEnabled -> if (darkSurface) CreamBg.copy(alpha = 0.42f) else TextSecondary.copy(alpha = 0.55f)
        darkSurface -> CreamBg
        else -> TextPrimary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = true, onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTagName)
    ) {
        Icon(
            imageVector = Icons.Outlined.ChatBubbleOutline,
            contentDescription = if (commentsEnabled) "مشاهده و ثبت نظرات" else "نظرات غیرفعال است",
            tint = baseTint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(5.dp))
        MokText(
            text = if (commentsEnabled) formatSocialCountFa(commentsCount.toLong()) else "بسته",
            style = MaterialTheme.typography.labelLarge,
            color = baseTint
        )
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
    val selectedBg = if (darkSurface) GoldAccent.copy(alpha = 0.28f) else GoldLight.copy(alpha = 0.55f)
    val selectedBorder = if (darkSurface) GoldLight else DeepGold
    val countTint = if (darkSurface) GoldLight else TextPrimary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        reactions.forEach { reaction ->
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (reaction.selected) selectedBg else Color.Transparent,
                border = if (reaction.selected) BorderStroke(1.dp, selectedBorder) else null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onSelectReaction(reaction.emoji) }
                    .testTag("reaction_emoji_${reaction.emoji}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    MokText(
                        text = reaction.emoji,
                        fontSize = 21.sp
                    )
                    if (reaction.count > 0) {
                        MokText(
                            text = formatSocialCountFa(reaction.count.toLong()),
                            style = MaterialTheme.typography.labelSmall,
                            color = countTint,
                            fontWeight = if (reaction.selected) FontWeight.Bold else FontWeight.Normal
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

    LaunchedEffect(burstToken) {
        if (burstToken == 0) return@LaunchedEffect
        scale.snapTo(0.28f)
        alpha.snapTo(1f)
        launch {
            scale.animateTo(
                targetValue = 1.24f,
                animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)
            )
            scale.animateTo(1.04f, animationSpec = tween(140))
        }
        delay(420)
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
        if (alpha.value > 0.01f) {
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                            rotationZ = burstRotation
                            this.alpha = alpha.value
                        }
                        .clip(CircleShape)
                        .background(MokRoyalNavy.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = SocialHeartColor,
                        modifier = Modifier.size(84.dp)
                    )
                }
            }
        }
    }
}
