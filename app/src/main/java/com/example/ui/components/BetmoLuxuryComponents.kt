package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GlassCream
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalMokCardThemeConfig
import com.example.ui.theme.LocalMokResolvedCardColors
import com.example.ui.theme.LocalMokSectionId
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.resolveMokCardColors
import com.example.ui.theme.wcagContrastRatio
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val MetallicGoldBrush: Brush
    get() = Brush.linearGradient(
        colors = listOf(DeepGold, GoldAccent, GoldLight, GoldAccent, DeepGold)
    )

val LuxuryDarkGoldBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(LuxuryBlack, DarkBrown, Color(0xFF0C2B54))
    )

@Composable
fun Modifier.goldShimmerSweep(durationMillis: Int = 3400): Modifier {
    if (LocalReduceMotion.current) return this
    val transition = rememberInfiniteTransition(label = "gold_shimmer")
    val progress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val startX = w * progress
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    GoldLight.copy(alpha = 0.22f),
                    WarmWhite.copy(alpha = 0.28f),
                    GoldAccent.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                start = Offset(startX - w * 0.25f, 0f),
                end = Offset(startX + w * 0.25f, h)
            )
        )
    }
}

@Composable
fun FloatingMusicalAtmosphere(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = false
) {
    val reduceMotion = LocalReduceMotion.current
    val drift: Float
    val glowPulse: Float
    if (reduceMotion) {
        drift = 0.4f
        glowPulse = 0.18f
    } else {
        val infinite = rememberInfiniteTransition(label = "musical_atmosphere")
        val animatedDrift by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "note_drift"
        )
        val animatedGlow by infinite.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_pulse"
        )
        drift = animatedDrift
        glowPulse = animatedGlow
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GoldLight.copy(alpha = if (darkTheme) glowPulse else glowPulse * 0.85f),
                    GoldAccent.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.18f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.5f, h * 0.18f)
        )

        val staffTop = h * 0.11f
        val staffColor = if (darkTheme) GoldLight.copy(alpha = 0.16f) else DeepGold.copy(alpha = 0.16f)
        val gap = 9.dp.toPx()
        for (i in 0 until 5) {
            val y = staffTop + i * gap + sin(drift + i * 0.25f) * 2.5.dp.toPx()
            val path = Path().apply {
                moveTo(0f, y)
                cubicTo(
                    w * 0.32f, y - 24.dp.toPx(),
                    w * 0.68f, y + 20.dp.toPx(),
                    w, y - 10.dp.toPx()
                )
            }
            drawPath(
                path = path,
                color = staffColor,
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        val noteSpecs = listOf(
            Triple(0.14f, 0.14f, 0f),
            Triple(0.84f, 0.18f, 1.4f),
            Triple(0.24f, 0.48f, 2.7f),
            Triple(0.76f, 0.62f, 4.1f),
            Triple(0.50f, 0.85f, 5.2f)
        )
        val stemColor = if (darkTheme) GoldLight.copy(alpha = 0.35f) else DarkBrown.copy(alpha = 0.24f)
        noteSpecs.forEach { (fx, fy, phase) ->
            val cx = w * fx + cos(drift + phase) * 6.dp.toPx()
            val cy = h * fy + sin(drift + phase) * 8.dp.toPx()
            val r = 4.5.dp.toPx()
            drawCircle(
                color = GoldAccent.copy(alpha = if (darkTheme) 0.52f else 0.40f),
                radius = r,
                center = Offset(cx, cy)
            )
            drawLine(
                color = stemColor,
                start = Offset(cx + r * 0.85f, cy),
                end = Offset(cx + r * 0.85f, cy - 18.dp.toPx()),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = GoldAccent.copy(alpha = 0.45f),
                start = Offset(cx + r * 0.85f, cy - 18.dp.toPx()),
                end = Offset(cx + r * 0.85f + 7.dp.toPx(), cy - 14.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun BetmoLuxuryGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color = GlassCream,
    borderStroke: BorderStroke = BorderStroke(1.2.dp, MetallicGoldBrush),
    shadowElevation: Dp = 6.dp,
    enableShimmer: Boolean = false,
    onClick: (() -> Unit)? = null,
    cardId: String? = null,
    sectionId: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val themeConfig = LocalMokCardThemeConfig.current
    val effectiveSectionId = sectionId ?: LocalMokSectionId.current
    val resolved = remember(themeConfig, effectiveSectionId, cardId, containerColor) {
        resolveMokCardColors(
            config = themeConfig,
            sectionId = effectiveSectionId,
            cardId = cardId,
            defaultContainerColor = containerColor
        )
    }
    val effectiveContainerColor = if (resolved.isCustomized) resolved.containerColor else containerColor
    val effectiveBorderStroke = if (resolved.isCustomized) {
        BorderStroke(1.3.dp, resolved.borderColor)
    } else {
        borderStroke
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reduceMotion && pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 450f),
        label = "card_press_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (!reduceMotion && pressed && onClick != null) 2.2f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 450f),
        label = "card_tilt_x"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = tiltX
                cameraDistance = 12f * density
            }
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(
                            color = if (resolved.isCustomized) resolved.accentColor else GoldAccent
                        ),
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = shape,
        color = effectiveContainerColor,
        contentColor = if (resolved.isCustomized) resolved.primaryTextColor else MaterialTheme.colorScheme.onSurface,
        border = effectiveBorderStroke,
        shadowElevation = shadowElevation
    ) {
        if (resolved.isCustomized) {
            val adaptedScheme = MaterialTheme.colorScheme.copy(
                surface = resolved.containerColor,
                surfaceVariant = resolved.containerSecondaryColor,
                onSurface = resolved.primaryTextColor,
                onSurfaceVariant = resolved.secondaryTextColor,
                onBackground = resolved.primaryTextColor,
                outline = resolved.borderColor
            )
            MaterialTheme(colorScheme = adaptedScheme) {
                CompositionLocalProvider(
                    LocalContentColor provides resolved.primaryTextColor,
                    LocalMokResolvedCardColors provides resolved
                ) {
                    Box(
                        modifier = if (enableShimmer) Modifier.goldShimmerSweep() else Modifier,
                        content = content
                    )
                }
            }
        } else {
            CompositionLocalProvider(LocalMokResolvedCardColors provides resolved) {
                Box(
                    modifier = if (enableShimmer) Modifier.goldShimmerSweep() else Modifier,
                    content = content
                )
            }
        }
    }
}

@Composable
fun BetmoSectionHeroCard(
    modifier: Modifier = Modifier,
    accentColor: Color = StageBurgundy,
    @DrawableRes backgroundImageRes: Int? = null,
    shape: Shape = RoundedCornerShape(24.dp),
    cardId: String = "hero_banner",
    sectionId: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val themeConfig = LocalMokCardThemeConfig.current
    val effectiveSectionId = sectionId ?: LocalMokSectionId.current
    val resolved = remember(themeConfig, effectiveSectionId, cardId, accentColor) {
        resolveMokCardColors(
            config = themeConfig,
            sectionId = effectiveSectionId,
            cardId = cardId,
            defaultContainerColor = LuxuryBlack,
            defaultAccentColor = accentColor
        )
    }
    val heroContainer = if (resolved.isCustomized) resolved.containerColor else LuxuryBlack
    val heroBorder = if (resolved.isCustomized) {
        BorderStroke(1.4.dp, resolved.borderColor)
    } else {
        BorderStroke(1.4.dp, MetallicGoldBrush)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = heroContainer,
        contentColor = if (resolved.isCustomized) resolved.primaryTextColor else WarmWhite,
        border = heroBorder,
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (backgroundImageRes != null) {
                Image(
                    painter = painterResource(id = backgroundImageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(if (resolved.isCustomized && !resolved.isDarkSurface) 0.16f else 0.38f)
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (resolved.isCustomized) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    resolved.containerColor.copy(alpha = 0.94f),
                                    resolved.containerSecondaryColor.copy(alpha = 0.96f),
                                    resolved.containerColor.copy(alpha = 0.98f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.80f),
                                    LuxuryBlack.copy(alpha = 0.88f),
                                    LuxuryBlack.copy(alpha = 0.96f)
                                )
                            )
                        }
                    )
            )
            StageSpotlightBackdrop(
                modifier = Modifier.matchParentSize(),
                primarySpotlight = if (resolved.isCustomized) resolved.accentColor else GoldLight,
                secondarySpotlight = if (resolved.isCustomized) resolved.borderColor else accentColor
            )
            AcousticWaveBannerOverlay(
                modifier = Modifier.matchParentSize(),
                accentColor = if (resolved.isCustomized) resolved.accentColor else GoldLight
            )
            if (resolved.isCustomized) {
                val adaptedScheme = MaterialTheme.colorScheme.copy(
                    surface = resolved.containerColor,
                    surfaceVariant = resolved.containerSecondaryColor,
                    onSurface = resolved.primaryTextColor,
                    onSurfaceVariant = resolved.secondaryTextColor,
                    onBackground = resolved.primaryTextColor,
                    outline = resolved.borderColor
                )
                MaterialTheme(colorScheme = adaptedScheme) {
                    CompositionLocalProvider(
                        LocalContentColor provides resolved.primaryTextColor,
                        LocalMokResolvedCardColors provides resolved
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            content = content
                        )
                    }
                }
            } else {
                CompositionLocalProvider(LocalMokResolvedCardColors provides resolved) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun StaggeredLuxuryReveal(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (LocalReduceMotion.current) {
        Box(modifier = modifier) { content() }
        return
    }
    val progress = remember { Animatable(0.25f) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(8) * 40L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = (1f - p) * 28f
        }
    ) {
        content()
    }
}

@Composable
fun LuxuryGoldButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    darkStyle: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reduceMotion && pressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "btn_scale"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, if (darkStyle) GoldAccent else GoldLight),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (darkStyle) DarkBrown else GoldAccent,
            contentColor = if (darkStyle) WarmWhite else LuxuryBlack,
            disabledContainerColor = CreamBg,
            disabledContentColor = DarkBrown.copy(alpha = 0.4f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        content = content
    )
}

@Composable
fun BetmoMusicalLoader(modifier: Modifier = Modifier) {
    val fracs = if (LocalReduceMotion.current) {
        listOf(0.65f, 0.95f, 0.55f)
    } else {
        val infinite = rememberInfiniteTransition(label = "betmo_loader")
        val bar1 by infinite.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
            label = "bar1"
        )
        val bar2 by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
            label = "bar2"
        )
        val bar3 by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
            label = "bar3"
        )
        listOf(bar1, bar2, bar3)
    }
    Row(
        modifier = modifier.padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        fracs.forEach { frac ->
            Box(
                modifier = Modifier
                    .size(width = 5.dp, height = (26.dp * frac).coerceAtLeast(8.dp))
                    .clip(RoundedCornerShape(3.dp))
                    .background(MetallicGoldBrush)
            )
        }
    }
}

@Composable
fun BetmoAccentBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    lightText: Boolean = true
) {
    val autoLight = remember(accentColor) {
        wcagContrastRatio(WarmWhite, accentColor) >= wcagContrastRatio(LuxuryBlack, accentColor)
    }
    val textColor = if (wcagContrastRatio(if (lightText) WarmWhite else LuxuryBlack, accentColor) >= 4.2) {
        if (lightText) WarmWhite else LuxuryBlack
    } else {
        if (autoLight) WarmWhite else LuxuryBlack
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = accentColor,
        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
