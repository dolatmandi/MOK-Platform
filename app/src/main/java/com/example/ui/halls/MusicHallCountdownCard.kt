package com.example.ui.halls

import com.example.ui.cms.MokText

import android.os.SystemClock
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.theme.CreamBg
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.delay

/**
 * Server-authoritative countdown & auto-reopening card for MOK Music Halls.
 *
 * Uses monotonic [SystemClock.elapsedRealtime] delta anchored to the server's
 * `serverNowEpochMs` so manipulating the phone's local clock cannot unlock early.
 */
@Composable
fun MusicHallCountdownCard(
    hallName: String,
    coverImageUrl: String,
    schedule: MusicHallSchedule,
    modifier: Modifier = Modifier,
    onAutoOpened: (destinationType: String, destinationId: String) -> Unit = { _, _ -> },
    onOpenNowClick: (() -> Unit)? = null
) {
    val liveTheme = LocalLiveHallsTheme.current
    val anchorServerMs = remember(schedule.scheduleId, schedule.serverNowEpochMs, schedule.opensAtEpochMs) {
        if (schedule.serverNowEpochMs > 0L) schedule.serverNowEpochMs else System.currentTimeMillis()
    }
    val anchorElapsedMs = remember(schedule.scheduleId, schedule.serverNowEpochMs, schedule.opensAtEpochMs) {
        SystemClock.elapsedRealtime()
    }
    var remainingMs by remember(schedule.scheduleId, schedule.opensAtEpochMs, schedule.isUnlocked) {
        val initial = if (schedule.isUnlocked || schedule.status.equals("OPEN", true)) {
            0L
        } else if (schedule.opensAtEpochMs > 0L) {
            (schedule.opensAtEpochMs - anchorServerMs).coerceAtLeast(0L)
        } else {
            schedule.remainingMs.coerceAtLeast(0L)
        }
        mutableLongStateOf(initial)
    }
    var unlockNotified by remember(schedule.scheduleId) { mutableStateOf(schedule.isUnlocked) }

    LaunchedEffect(schedule.scheduleId, schedule.opensAtEpochMs, schedule.isUnlocked) {
        if (schedule.isUnlocked || schedule.status.equals("OPEN", true)) {
            remainingMs = 0L
            return@LaunchedEffect
        }
        while (true) {
            val serverNowEstimate = anchorServerMs + (SystemClock.elapsedRealtime() - anchorElapsedMs)
            val left = (schedule.opensAtEpochMs - serverNowEstimate).coerceAtLeast(0L)
            remainingMs = left
            if (left <= 0L) {
                if (!unlockNotified) {
                    unlockNotified = true
                    onAutoOpened(schedule.destinationType, schedule.destinationId)
                }
                break
            }
            delay(1000L)
        }
    }

    val isOpen = remainingMs <= 0L || schedule.isUnlocked || schedule.status.equals("OPEN", true)
    val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
    val days = totalSec / 86_400L
    val hours = (totalSec % 86_400L) / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L

    val pulse by rememberInfiniteTransition(label = "countdown_pulse").animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    val destinationLabel = when (schedule.destinationType.uppercase()) {
        "LIVE" -> "پخش زنده اختصاصی"
        "VIDEO" -> "اکران ویدیو"
        "EVENT_PAGE" -> "صفحه رویداد"
        else -> "تالار موسیقی"
    }

    val isLight = liveTheme.background.luminance() > 0.5f
    val openGreen = if (isLight) Color(0xFF047857) else Color(0xFF4ADE80)
    val openPillBg = if (isLight) Color(0xFFECFDF5) else SuccessGreen.copy(alpha = 0.25f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("music_hall_countdown_card"),
        shape = RoundedCornerShape(22.dp),
        color = liveTheme.background,
        border = BorderStroke(1.dp, liveTheme.primaryAccent.copy(alpha = if (isLight) 0.55f else 0.5f)),
        shadowElevation = if (isLight) 3.dp else 8.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (coverImageUrl.isNotBlank()) {
                AsyncImage(
                    model = coverImageUrl,
                    contentDescription = hallName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(if (isLight) 0.10f else 0.24f)
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            if (isLight) {
                                listOf(
                                    liveTheme.background.copy(alpha = 0.90f),
                                    liveTheme.backgroundSecondary.copy(alpha = 0.96f)
                                )
                            } else {
                                listOf(
                                    liveTheme.background.copy(alpha = 0.78f),
                                    liveTheme.surface.copy(alpha = 0.94f)
                                )
                            }
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isOpen) openPillBg else if (isLight) liveTheme.backgroundSecondary else liveTheme.primaryAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isOpen) openGreen else liveTheme.primaryAccent.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .alpha(pulse)
                                .background(if (isOpen) openGreen else liveTheme.primaryAccent)
                        )
                        MokText(
                            text = if (isOpen) "بازگشایی شد • $destinationLabel" else "شمارش معکوس بازگشایی • $destinationLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOpen && isLight) openGreen else liveTheme.textPrimary
                        )
                    }
                }

                if (schedule.preOpenMessage.isNotBlank() && !isOpen) {
                    MokText(
                        text = schedule.preOpenMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = liveTheme.textSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                }

                if (isOpen) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, tint = openGreen)
                        MokText(
                            text = "درِ $hallName اکنون باز است",
                            style = MaterialTheme.typography.titleMedium,
                            color = liveTheme.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (onOpenNowClick != null) {
                        Button(
                            onClick = onOpenNowClick,
                            colors = ButtonDefaults.buttonColors(containerColor = liveTheme.buttonBackground, contentColor = liveTheme.buttonText),
                            border = if (isLight) BorderStroke(1.dp, liveTheme.primaryAccent) else null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("countdown_open_now_btn")
                        ) {
                            Icon(
                                imageVector = if (schedule.destinationType.equals("LIVE", true)) Icons.Default.Videocam else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(6.dp))
                            MokText("ورود به $destinationLabel")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        CountdownDigitBox(value = days, label = "روز", modifier = Modifier.weight(1f))
                        CountdownDigitBox(value = hours, label = "ساعت", modifier = Modifier.weight(1f))
                        CountdownDigitBox(value = minutes, label = "دقیقه", modifier = Modifier.weight(1f))
                        CountdownDigitBox(value = seconds, label = "ثانیه", modifier = Modifier.weight(1f))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (isLight) liveTheme.primaryAccent else liveTheme.secondaryAccent.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        MokText(
                            text = "زمان بازگشایی: ${schedule.openDate} • ساعت ${schedule.openTime} (${schedule.timezone})",
                            style = MaterialTheme.typography.labelSmall,
                            color = liveTheme.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownDigitBox(
    value: Long,
    label: String,
    modifier: Modifier = Modifier
) {
    val liveTheme = LocalLiveHallsTheme.current
    val isLight = liveTheme.background.luminance() > 0.5f
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isLight) liveTheme.backgroundSecondary else liveTheme.cardBackground.copy(alpha = 0.92f))
            .border(1.dp, liveTheme.border, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MokText(
            text = value.toString().padStart(2, '0'),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
            color = liveTheme.secondaryAccent
        )
        Spacer(Modifier.height(2.dp))
        MokText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = liveTheme.textSecondary
        )
    }
}
