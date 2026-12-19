package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Generates deterministic, natural-looking audio waveform bar heights (0.18..1.0)
 * seeded from an audio URL or identifier so each voice message keeps a consistent
 * silhouette across recompositions.
 */
fun generateDeterministicWaveform(seed: String, barCount: Int = 34): List<Float> {
    if (barCount <= 0) return emptyList()
    var hash = seed.hashCode().toLong() and 0xFFFFFFFFL
    if (hash == 0L) hash = 2654435761L
    return List(barCount) { index ->
        hash = (hash * 1664525L + 1013904223L) and 0xFFFFFFFFL
        val pseudo = (hash % 1000L).toFloat() / 1000f
        val envelope = 0.45f + 0.55f * abs(sin((index.toFloat() / barCount) * PI.toFloat() * 1.3f))
        (0.18f + pseudo * 0.72f * envelope).coerceIn(0.18f, 1.0f)
    }
}

/**
 * Normalizes a raw [android.media.MediaRecorder.getMaxAmplitude] sample (0..32767)
 * into a smooth visual bar amplitude (0.08..1.0).
 */
fun normalizeRecorderAmplitude(rawAmplitude: Int): Float {
    if (rawAmplitude <= 0) return 0.08f
    val linear = (rawAmplitude.toFloat() / 18_000f).coerceIn(0f, 1f)
    // Gentle square-root curve makes normal speech clearly responsive without clipping.
    return kotlin.math.sqrt(linear.toDouble()).toFloat().coerceIn(0.10f, 1.0f)
}

/**
 * Live amplitude waveform visualizer drawn directly on [Canvas] for zero-jank updates
 * during voice message recording.
 */
@Composable
fun MokLiveWaveformCanvas(
    amplitudes: List<Float>,
    activeColor: Color,
    inactiveColor: Color,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val barColor = if (isPaused) inactiveColor else activeColor
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .semantics {
                contentDescription = if (isPaused) "نمودار موج صدا در حالت مکث" else "نمودار زنده موج صدای در حال ضبط"
            }
    ) {
        val count = amplitudes.size.coerceAtLeast(1)
        val gapPx = 2.5.dp.toPx()
        val totalGap = gapPx * (count - 1)
        val barWidth = ((size.width - totalGap) / count).coerceAtLeast(2.dp.toPx())
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val centerY = size.height / 2f
        val maxHeight = size.height * 0.92f
        val minHeight = 3.dp.toPx()

        amplitudes.forEachIndexed { index, rawAmp ->
            val amp = rawAmp.coerceIn(0.08f, 1f)
            val barH = (maxHeight * amp).coerceAtLeast(minHeight)
            val x = index * (barWidth + gapPx)
            drawRoundRect(
                color = barColor.copy(alpha = (0.45f + 0.55f * amp).coerceIn(0.45f, 1f)),
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Interactive seekable waveform progress bar for inline voice playback bubbles.
 * Supports both tap-to-seek and horizontal drag-to-seek.
 */
@Composable
fun MokSeekableWaveformBar(
    seedKey: String,
    progress: Float,
    playedColor: Color,
    unplayedColor: Color,
    enabled: Boolean,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int = 34
) {
    val bars = remember(seedKey, barCount) { generateDeterministicWaveform(seedKey, barCount) }
    val clampedProgress = progress.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .semantics {
                contentDescription = "نوار پیشرفت صوتی"
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        onSeekFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
    ) {
        val count = bars.size.coerceAtLeast(1)
        val gapPx = 2.dp.toPx()
        val totalGap = gapPx * (count - 1)
        val barWidth = ((size.width - totalGap) / count).coerceAtLeast(2.dp.toPx())
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val centerY = size.height / 2f
        val maxHeight = size.height * 0.88f
        val minHeight = 3.dp.toPx()
        val activeBarCount = clampedProgress * count

        bars.forEachIndexed { index, amp ->
            val barH = (maxHeight * amp).coerceAtLeast(minHeight)
            val x = index * (barWidth + gapPx)
            val isPlayed = index.toFloat() < activeBarCount
            drawRoundRect(
                color = if (isPlayed) playedColor else unplayedColor,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = corner
            )
        }

        // Subtle playhead indicator when playback has started.
        if (clampedProgress > 0.005f) {
            val headX = (size.width * clampedProgress).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
            drawCircle(
                color = playedColor,
                radius = 4.5.dp.toPx(),
                center = Offset(headX, centerY)
            )
        }
    }
}

/**
 * Formats playback speed multiplier cleanly for compact pill display.
 */
fun formatPlaybackSpeedLabel(speed: Float): String {
    return when {
        speed >= 1.9f -> "2x"
        speed >= 1.4f -> "1.5x"
        else -> "1x"
    }
}

/**
 * Cycles supported voice playback speeds: 1x -> 1.5x -> 2x -> 1x.
 */
fun nextPlaybackSpeed(current: Float): Float {
    return when {
        current < 1.25f -> 1.5f
        current < 1.75f -> 2.0f
        else -> 1.0f
    }
}
