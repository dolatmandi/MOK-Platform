package com.example.ui.components.chat

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatBackgroundPresets
import com.example.data.model.ChatPatternStyle
import com.example.ui.components.buildAuthorizedMediaImageRequest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@DrawableRes
fun resolvePresetDrawableRes(drawableName: String): Int? = when (drawableName) {
    "img_chat_bg_persian_cream_1797344183074" -> R.drawable.img_chat_bg_persian_cream_1797344183074
    "img_chat_bg_midnight_stars_1797344181716" -> R.drawable.img_chat_bg_midnight_stars_1797344181716
    "img_chat_bg_acoustic_warm_1797344181986" -> R.drawable.img_chat_bg_acoustic_warm_1797344181986
    "img_chat_bg_emerald_calm_1797344183153" -> R.drawable.img_chat_bg_emerald_calm_1797344183153
    "img_chat_bg_burgundy_velvet_1797344182020" -> R.drawable.img_chat_bg_burgundy_velvet_1797344182020
    else -> null
}

@Composable
fun ChatBackgroundLayer(
    preferences: ChatAppearancePreferences,
    palette: ChatPalette,
    modifier: Modifier = Modifier,
    authToken: String = "",
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val preset = ChatBackgroundPresets.findById(preferences.backgroundId)
    val isCustom = preferences.backgroundId == ChatBackgroundPresets.CUSTOM_GALLERY_ID &&
        preferences.customBackgroundUrl.isNotBlank()
    val drawableRes = resolvePresetDrawableRes(preset.drawableName)

    Box(modifier = modifier) {
        when {
            isCustom -> {
                AsyncImage(
                    model = buildAuthorizedMediaImageRequest(context, preferences.customBackgroundUrl, authToken),
                    contentDescription = "پس‌زمینه سفارشی گفتگو",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            drawableRes != null -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = preset.titleFa,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                val (startColor, endColor) = if (preset.id == ChatBackgroundPresets.DEFAULT_ID && palette.isDark) {
                    Color(0xFF0E1621) to Color(0xFF162230)
                } else if (preset.id == ChatBackgroundPresets.DEFAULT_ID && !palette.isDark) {
                    Color(0xFFE7EFF7) to Color(0xFFD5E3EF)
                } else {
                    Color(preset.primaryColorHex) to Color(preset.secondaryColorHex)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(startColor, endColor)
                            )
                        )
                )
            }
        }

        if (preferences.patternEnabled && preset.patternStyle != ChatPatternStyle.NONE && !isCustom && drawableRes == null) {
            val patternTint = if (palette.isDark || preset.isDarkOptimized) {
                Color.White.copy(alpha = preset.patternAlpha.coerceIn(0.05f, 0.22f))
            } else {
                Color(0xFF3E556B).copy(alpha = preset.patternAlpha.coerceIn(0.05f, 0.22f))
            }
            ChatVectorPatternOverlay(
                style = preset.patternStyle,
                tint = patternTint,
                modifier = Modifier.fillMaxSize()
            )
        }

        val effectiveScrimAlpha = when {
            palette.isDark -> {
                val base = if (!preset.isDarkOptimized && preset.id != ChatBackgroundPresets.DEFAULT_ID) 0.36f else 0.06f
                (preferences.dimAmount.coerceIn(0f, 0.75f) + base).coerceIn(0f, 0.82f)
            }
            else -> {
                val base = if (preset.isDarkOptimized) 0.12f else 0f
                (preferences.dimAmount.coerceIn(0f, 0.75f) * 0.65f + base).coerceIn(0f, 0.65f)
            }
        }
        if (effectiveScrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = effectiveScrimAlpha))
            )
        }

        content()
    }
}

@Composable
private fun ChatVectorPatternOverlay(
    style: ChatPatternStyle,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = 110f
        when (style) {
            ChatPatternStyle.SOFT_DOTS -> {
                var y = step * 0.4f
                var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) step * 0.4f else step * 0.9f
                    while (x < w) {
                        drawCircle(color = tint, radius = 5.5f, center = Offset(x, y))
                        x += step
                    }
                    y += step * 0.85f
                    row++
                }
            }
            ChatPatternStyle.DIAMOND_LATTICE -> {
                var y = 0f
                while (y < h + step) {
                    var x = 0f
                    while (x < w + step) {
                        val path = Path().apply {
                            moveTo(x, y - 26f)
                            lineTo(x + 26f, y)
                            lineTo(x, y + 26f)
                            lineTo(x - 26f, y)
                            close()
                        }
                        drawPath(path = path, color = tint, style = Stroke(width = 1.6f))
                        x += step
                    }
                    y += step
                }
            }
            ChatPatternStyle.GEOMETRIC_WAVES -> {
                var y = 60f
                while (y < h) {
                    val path = Path().apply {
                        moveTo(0f, y)
                        var x = 0f
                        while (x <= w + 40f) {
                            val wy = y + sin((x / 90f) * PI).toFloat() * 14f
                            lineTo(x, wy)
                            x += 20f
                        }
                    }
                    drawPath(path = path, color = tint, style = Stroke(width = 1.8f))
                    y += 88f
                }
            }
            ChatPatternStyle.STARS_AND_NOTES -> {
                var y = 55f
                var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) 45f else 95f
                    while (x < w) {
                        if ((row + (x / step).toInt()) % 2 == 0) {
                            // Subtle 4-point star
                            val star = Path().apply {
                                moveTo(x, y - 12f)
                                lineTo(x + 3.5f, y - 3.5f)
                                lineTo(x + 12f, y)
                                lineTo(x + 3.5f, y + 3.5f)
                                lineTo(x, y + 12f)
                                lineTo(x - 3.5f, y + 3.5f)
                                lineTo(x - 12f, y)
                                lineTo(x - 3.5f, y - 3.5f)
                                close()
                            }
                            drawPath(star, color = tint)
                        } else {
                            // Subtle music note
                            drawCircle(color = tint, radius = 5f, center = Offset(x - 4f, y + 8f))
                            drawLine(
                                color = tint,
                                start = Offset(x + 0.5f, y + 8f),
                                end = Offset(x + 0.5f, y - 10f),
                                strokeWidth = 2f
                            )
                            drawLine(
                                color = tint,
                                start = Offset(x + 0.5f, y - 10f),
                                end = Offset(x + 10f, y - 6f),
                                strokeWidth = 2.4f
                            )
                        }
                        x += step
                    }
                    y += step
                    row++
                }
            }
            ChatPatternStyle.NONE -> Unit
        }
    }
}
