package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun MusicalStaffBackground(
    modifier: Modifier = Modifier,
    lineColor: Color = GoldHairline.copy(alpha = 0.65f),
    waveColor: Color = GoldAccent.copy(alpha = 0.38f)
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Subtle curved musical staff lines (5 lines)
        val staffStartY = h * 0.14f
        val lineGap = 10.dp.toPx()
        for (i in 0 until 5) {
            val yOffset = staffStartY + i * lineGap
            val path = Path().apply {
                moveTo(0f, yOffset)
                cubicTo(
                    w * 0.30f, yOffset - 26.dp.toPx(),
                    w * 0.70f, yOffset + 22.dp.toPx(),
                    w, yOffset - 12.dp.toPx()
                )
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Golden acoustic wave curve
        val goldPath = Path().apply {
            moveTo(0f, h * 0.80f)
            cubicTo(
                w * 0.28f, h * 0.72f,
                w * 0.65f, h * 0.90f,
                w, h * 0.76f
            )
        }
        drawPath(
            path = goldPath,
            color = waveColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Subtle golden musical noteheads along staff
        val notePositions = listOf(
            Offset(w * 0.18f, staffStartY + lineGap * 1.2f),
            Offset(w * 0.48f, staffStartY + lineGap * 2.5f),
            Offset(w * 0.76f, staffStartY + lineGap * 0.7f)
        )
        notePositions.forEach { pos ->
            drawCircle(
                color = DeepGold.copy(alpha = 0.45f),
                radius = 4.5.dp.toPx(),
                center = pos
            )
            drawLine(
                color = DarkBrown.copy(alpha = 0.22f),
                start = Offset(pos.x + 4.dp.toPx(), pos.y),
                end = Offset(pos.x + 4.dp.toPx(), pos.y - 22.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun AcousticWaveBannerOverlay(
    modifier: Modifier = Modifier,
    accentColor: Color = GoldLight
) {
    val reduceMotion = LocalReduceMotion.current
    val phase = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "acoustic_wave")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        anim
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val barCount = 28
        val step = w / barCount
        for (i in 0 until barCount) {
            val x = i * step + step * 0.45f
            val norm = i.toFloat() / barCount.toFloat()
            val envelope = sin(norm * PI).toFloat().coerceAtLeast(0.15f)
            val amp = (0.35f + 0.65f * kotlin.math.abs(sin(phase + i * 0.48f))) * envelope
            val barH = (h * 0.34f * amp).coerceAtLeast(6.dp.toPx())
            val bottom = h * 0.94f
            drawLine(
                color = accentColor.copy(alpha = 0.14f + 0.10f * amp),
                start = Offset(x, bottom - barH),
                end = Offset(x, bottom),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun StageSpotlightBackdrop(
    modifier: Modifier = Modifier,
    primarySpotlight: Color = GoldLight,
    secondarySpotlight: Color = StageBurgundy
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primarySpotlight.copy(alpha = 0.24f),
                    GoldAccent.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(w * 0.18f, h * 0.12f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.18f, h * 0.12f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondarySpotlight.copy(alpha = 0.34f),
                    Color.Transparent
                ),
                center = Offset(w * 0.85f, h * 0.88f),
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = Offset(w * 0.85f, h * 0.88f)
        )
    }
}

@Composable
fun MusicalRhythmDivider(
    modifier: Modifier = Modifier,
    accentColor: Color = DeepGold
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, accentColor.copy(alpha = 0.55f))
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
    }
}

@DrawableRes
fun instrumentDrawableForKey(key: String): Int = when {
    key.contains("violin", ignoreCase = true) || key.contains("ویولن") -> R.drawable.img_inst_violin
    key.contains("piano", ignoreCase = true) || key.contains("پیانو") -> R.drawable.img_inst_piano
    key.contains("guitar", ignoreCase = true) || key.contains("گیتار") -> R.drawable.img_inst_guitar
    key.contains("flute", ignoreCase = true) || key.contains("flutist", ignoreCase = true) || key.contains("فلوت") -> R.drawable.img_inst_flute
    key.contains("vocal", ignoreCase = true) || key.contains("singer", ignoreCase = true) ||
        key.contains("آواز") || key.contains("خوانند") -> R.drawable.img_inst_vocals
    key.contains("santoor", ignoreCase = true) || key.contains("سنتور") -> R.drawable.img_inst_santoor
    key.contains("tar", ignoreCase = true) || key.contains("تار") -> R.drawable.img_inst_tar_setar
    key.contains("daf", ignoreCase = true) || key.contains("percussion", ignoreCase = true) ||
        key.contains("دف") || key.contains("کوبه") -> R.drawable.img_inst_daf
    else -> R.drawable.img_hero_music_world
}

@DrawableRes
fun clubHeroDrawableForKey(genreKeyOrId: String): Int = when {
    genreKeyOrId.contains("traditional", ignoreCase = true) ||
        genreKeyOrId.contains("سنتی") -> R.drawable.img_club_traditional
    genreKeyOrId.contains("pop", ignoreCase = true) ||
        genreKeyOrId.contains("پاپ") -> R.drawable.img_club_pop
    genreKeyOrId.contains("rock", ignoreCase = true) ||
        genreKeyOrId.contains("راک") -> R.drawable.img_club_rock
    genreKeyOrId.contains("classic", ignoreCase = true) ||
        genreKeyOrId.contains("کلاسیک") -> R.drawable.img_club_classic
    else -> R.drawable.img_venue_hall_stage
}

fun clubAccentForGenre(genreKeyOrId: String): Color = when {
    genreKeyOrId.contains("traditional", ignoreCase = true) ||
        genreKeyOrId.contains("folk", ignoreCase = true) -> TraditionalJade
    genreKeyOrId.contains("classic", ignoreCase = true) -> ClassicalNavy
    genreKeyOrId.contains("rock", ignoreCase = true) -> StageBurgundy
    genreKeyOrId.contains("pop", ignoreCase = true) ||
        genreKeyOrId.contains("fusion", ignoreCase = true) -> ContemporaryTeal
    else -> DarkBrown
}

fun venueAccentForType(venueType: String): Color = when (venueType.uppercase()) {
    "HALL" -> StageBurgundy
    "CLUB" -> ContemporaryTeal
    "SOCIETY" -> TraditionalJade
    else -> ClassicalNavy
}

fun programAccentForTab(tabIndex: Int): Color = when (tabIndex) {
    0 -> FestivalAmber
    1 -> ClassicalNavy
    2 -> ClassicalNavy
    else -> TraditionalJade
}
