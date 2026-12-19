package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokTypography
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

private enum class VoiceRecorderUiPhase {
    IDLE,
    RECORDING,
    PREVIEW,
    UPLOADING
}

private const val MAX_VOICE_RECORD_MS = 180_000L
private const val LIVE_WAVEFORM_BAR_COUNT = 24
private const val AMPLITUDE_POLL_INTERVAL_MS = 70L

/**
 * Upgraded MOK voice message recorder bar using runtime RECORD_AUDIO permission and MediaRecorder (M4A/AAC).
 *
 * Features:
 * - Smooth animated transitions between idle, recording, preview, and uploading phases
 * - Real-time microphone amplitude waveform visualizer
 * - Accurate elapsed timer honoring pause & resume (API 24+)
 * - Swipe-left gesture to cancel & delete recording
 * - Swipe-up gesture to lock hands-free recording mode
 * - Preview player with seekable waveform and speed control before sending
 * - Lifecycle-safe pause/cleanup on app backgrounding or disposal
 * - Duplicate-send protection during upload
 */
@Composable
fun VoiceMessageRecorderBar(
    enabled: Boolean = true,
    requirePreviewBeforeSend: Boolean = false,
    isUploading: Boolean = false,
    buttonLabel: String = "پیام صوتی",
    onVoiceRecorded: (fileName: String, bytes: ByteArray, mimeType: String, durationSec: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var elapsedActiveMs by remember { mutableLongStateOf(0L) }
    var recorderError by remember { mutableStateOf<String?>(null) }
    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeFile by remember { mutableStateOf<File?>(null) }
    var pendingPreviewFile by remember { mutableStateOf<File?>(null) }
    var pendingPreviewDuration by remember { mutableIntStateOf(0) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Swipe gesture feedback state
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val cancelThresholdPx = with(density) { -88.dp.toPx() }
    val lockThresholdPx = with(density) { -54.dp.toPx() }

    val liveAmplitudes = remember {
        mutableStateListOf<Float>().apply {
            repeat(LIVE_WAVEFORM_BAR_COUNT) { add(0.10f) }
        }
    }

    val elapsedSeconds = (elapsedActiveMs / 1000L).toInt()

    fun resetWaveform() {
        liveAmplitudes.clear()
        repeat(LIVE_WAVEFORM_BAR_COUNT) { liveAmplitudes.add(0.10f) }
    }

    fun clearPendingPreview() {
        runCatching { pendingPreviewFile?.delete() }
        pendingPreviewFile = null
        pendingPreviewDuration = 0
    }

    fun releaseRecorder(deleteOutput: Boolean) {
        val recorder = activeRecorder
        activeRecorder = null
        if (recorder != null) {
            runCatching {
                if (isPaused && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    runCatching { recorder.resume() }
                }
                recorder.stop()
            }
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
        }
        if (deleteOutput) {
            runCatching { activeFile?.delete() }
            activeFile = null
        }
        isRecording = false
        isPaused = false
        isLocked = false
        dragOffsetX = 0f
        dragOffsetY = 0f
        resetWaveform()
    }

    fun startRecording() {
        if (isUploading || isSubmitting) return
        recorderError = null
        clearPendingPreview()
        resetWaveform()
        val outFile = File(context.cacheDir, "mok_voice_${System.currentTimeMillis()}.m4a")
        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(64_000)
            recorder.setAudioSamplingRate(22_050)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
            activeRecorder = recorder
            activeFile = outFile
            elapsedActiveMs = 0L
            isPaused = false
            isLocked = false
            dragOffsetX = 0f
            dragOffsetY = 0f
            isRecording = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (ex: Exception) {
            releaseRecorder(deleteOutput = true)
            recorderError = "ضبط صدا روی این دستگاه در دسترس نیست (${ex.message?.take(48).orEmpty()})."
        }
    }

    fun togglePauseResume() {
        val recorder = activeRecorder ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        if (!isPaused) {
            runCatching {
                recorder.pause()
                isPaused = true
                isLocked = true
            }.onFailure {
                recorderError = "امکان مکث ضبط در این لحظه وجود ندارد."
            }
        } else {
            runCatching {
                recorder.resume()
                isPaused = false
                recorderError = null
            }.onFailure {
                recorderError = "امکان ادامه ضبط وجود ندارد."
            }
        }
    }

    fun stopAndEmit(forcePreview: Boolean = requirePreviewBeforeSend) {
        val file = activeFile
        val duration = elapsedSeconds.coerceAtLeast(1)
        releaseRecorder(deleteOutput = false)
        activeFile = null
        if (file != null && file.exists() && file.length() > 0L) {
            if (forcePreview) {
                pendingPreviewFile = file
                pendingPreviewDuration = duration
            } else {
                val bytes = runCatching { file.readBytes() }.getOrNull()
                runCatching { file.delete() }
                if (bytes != null && bytes.isNotEmpty() && !isSubmitting) {
                    isSubmitting = true
                    try {
                        onVoiceRecorded("voice_${System.currentTimeMillis()}.m4a", bytes, "audio/mp4", duration)
                    } finally {
                        isSubmitting = false
                    }
                } else {
                    recorderError = "فایل صوتی ضبط‌شده خالی است."
                }
            }
        } else {
            runCatching { file?.delete() }
            recorderError = "ضبط صدا تکمیل نشد. لطفاً دوباره تلاش کنید."
        }
    }

    fun confirmSendPendingPreview() {
        if (isUploading || isSubmitting) return
        val file = pendingPreviewFile ?: return
        val duration = pendingPreviewDuration.coerceAtLeast(1)
        val bytes = runCatching { file.readBytes() }.getOrNull()
        clearPendingPreview()
        if (bytes != null && bytes.isNotEmpty()) {
            isSubmitting = true
            try {
                onVoiceRecorded("voice_${System.currentTimeMillis()}.m4a", bytes, "audio/mp4", duration)
            } finally {
                isSubmitting = false
            }
        } else {
            recorderError = "فایل صوتی ضبط‌شده خالی است."
        }
    }

    fun cancelRecordingWithFeedback() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        releaseRecorder(deleteOutput = true)
        elapsedActiveMs = 0L
        recorderError = null
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            recorderError = "برای ارسال پیام صوتی، اجازه دسترسی به میکروفون مورد نیاز است."
        }
    }

    // Live amplitude sampling + accurate active elapsed timer
    LaunchedEffect(isRecording, isPaused) {
        if (!isRecording || isPaused) return@LaunchedEffect
        var lastTickMs = System.currentTimeMillis()
        while (isRecording && !isPaused) {
            val amp = runCatching { activeRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            val normalized = normalizeRecorderAmplitude(amp)
            if (liveAmplitudes.size >= LIVE_WAVEFORM_BAR_COUNT) {
                liveAmplitudes.removeAt(0)
            }
            liveAmplitudes.add(normalized)

            delay(AMPLITUDE_POLL_INTERVAL_MS)
            val nowMs = System.currentTimeMillis()
            elapsedActiveMs += (nowMs - lastTickMs).coerceAtLeast(0L)
            lastTickMs = nowMs

            if (elapsedActiveMs >= MAX_VOICE_RECORD_MS) {
                stopAndEmit()
                break
            }
        }
    }

    // Lifecycle safety: pause on background interruption, finalize to preview on ON_STOP
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (isRecording && !isPaused && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        runCatching {
                            activeRecorder?.pause()
                            isPaused = true
                            isLocked = true
                        }
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (isRecording) {
                        if (elapsedActiveMs >= 1_000L) {
                            stopAndEmit(forcePreview = true)
                        } else {
                            releaseRecorder(deleteOutput = true)
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            releaseRecorder(deleteOutput = true)
            clearPendingPreview()
        }
    }

    val phase = when {
        isUploading -> VoiceRecorderUiPhase.UPLOADING
        isRecording -> VoiceRecorderUiPhase.RECORDING
        pendingPreviewFile != null -> VoiceRecorderUiPhase.PREVIEW
        else -> VoiceRecorderUiPhase.IDLE
    }

    val infinitePulse = rememberInfiniteTransition(label = "mok_rec_pulse")
    val pulseAlpha by infinitePulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_dot_alpha"
    )
    val pulseScale by infinitePulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_dot_scale"
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 6 } + scaleIn(tween(180), initialScale = 0.96f))
                    .togetherWith(
                        fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 8 } + scaleOut(tween(140), targetScale = 0.97f)
                    )
            },
            label = "voice_recorder_phase"
        ) { currentPhase ->
            when (currentPhase) {
                VoiceRecorderUiPhase.UPLOADING -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GoldLight.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_uploading_indicator")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = DeepGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "در حال بارگذاری و ارسال پیام صوتی...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = DeepGold,
                                trackColor = DarkBrown.copy(alpha = 0.14f)
                            )
                        }
                    }
                }

                VoiceRecorderUiPhase.RECORDING -> {
                    val cancelProgress = (dragOffsetX / cancelThresholdPx).coerceIn(0f, 1f)
                    val lockProgress = (dragOffsetY / lockThresholdPx).coerceIn(0f, 1f)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Subtle gesture hint / lock badge row above the active bar
                        AnimatedVisibility(visible = true) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                        contentDescription = if (isLocked) "ضبط قفل‌شده" else "برای قفل ضبط به بالا بکشید",
                                        tint = if (isLocked || lockProgress > 0.35f) DeepGold else DarkBrown.copy(alpha = 0.65f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = when {
                                            isPaused -> "ضبط متوقف شد (مکث)"
                                            isLocked -> "ضبط قفل‌شده • بدون نیاز به نگه داشتن"
                                            lockProgress > 0.35f -> "رها کنید تا ضبط قفل شود"
                                            else -> "برای قفل به بالا ↑ و برای لغو به چپ ← بکشید"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isLocked) DeepGold else DarkBrown.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (cancelProgress > 0.55f) {
                                ErrorRed.copy(alpha = 0.14f)
                            } else {
                                StageBurgundy.copy(alpha = 0.10f)
                            },
                            border = BorderStroke(
                                width = 1.2.dp,
                                color = if (cancelProgress > 0.55f) ErrorRed else StageBurgundy
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset {
                                    IntOffset(
                                        x = dragOffsetX.roundToInt().coerceAtMost(0),
                                        y = dragOffsetY.roundToInt().coerceIn(lockThresholdPx.roundToInt(), 0)
                                    )
                                }
                                .pointerInput(isLocked) {
                                    if (isLocked) return@pointerInput
                                    detectDragGestures(
                                        onDragEnd = {
                                            when {
                                                dragOffsetX <= cancelThresholdPx -> cancelRecordingWithFeedback()
                                                dragOffsetY <= lockThresholdPx -> {
                                                    isLocked = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    dragOffsetX = 0f
                                                    dragOffsetY = 0f
                                                }
                                                else -> {
                                                    dragOffsetX = 0f
                                                    dragOffsetY = 0f
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(cancelThresholdPx * 1.25f, 0f)
                                            dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(lockThresholdPx * 1.2f, 0f)
                                        }
                                    )
                                }
                                .testTag("voice_recording_active_bar")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Top row: live indicator dot + accurate timer + live waveform
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .scale(if (isPaused) 1f else pulseScale)
                                            .alpha(if (isPaused) 0.5f else pulseAlpha)
                                            .background(
                                                color = if (isPaused) DeepGold else ErrorRed,
                                                shape = CircleShape
                                            )
                                    )
                                    Text(
                                        text = JalaliCalendar.toPersianDigits(formatDurationSec(elapsedSeconds)),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isPaused) DeepGold else StageBurgundy,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokLiveWaveformCanvas(
                                        amplitudes = liveAmplitudes,
                                        activeColor = StageBurgundy,
                                        inactiveColor = DeepGold.copy(alpha = 0.55f),
                                        isPaused = isPaused,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Controls row: Delete • Pause/Resume • Stop/Preview or Send
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = { cancelRecordingWithFeedback() },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("voice_record_cancel_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "حذف و لغو ضبط صدا",
                                                tint = ErrorRed
                                            )
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                            Surface(
                                                onClick = { togglePauseResume() },
                                                shape = CircleShape,
                                                color = WarmWhite,
                                                border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.65f)),
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("voice_record_pause_resume_btn")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                                        contentDescription = if (isPaused) "ادامه ضبط" else "مکث ضبط",
                                                        tint = if (isPaused) TraditionalJade else DarkBrown,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = { stopAndEmit() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = TraditionalJade,
                                            contentColor = WarmWhite
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("voice_record_send_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (requirePreviewBeforeSend) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (requirePreviewBeforeSend) "پایان و پیش‌نمایش" else "ارسال صدا",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                VoiceRecorderUiPhase.PREVIEW -> {
                    val file = pendingPreviewFile
                    if (file != null) {
                        val previewUri = Uri.fromFile(file).toString()
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = WarmWhite,
                            border = BorderStroke(1.2.dp, DeepGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_preview_before_send_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "پیش‌نمایش پیام صوتی قبل از ارسال",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = GoldLight.copy(alpha = 0.35f)
                                    ) {
                                        Text(
                                            text = JalaliCalendar.toPersianDigits(formatDurationSec(pendingPreviewDuration)),
                                            style = MokTypography.badge,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                VoiceMessagePlayerRow(
                                    audioUrl = previewUri,
                                    durationSec = pendingPreviewDuration,
                                    title = "فایل ضبط‌شده",
                                    containerColor = CreamBg,
                                    borderColor = GoldAccent.copy(alpha = 0.5f),
                                    accentColor = MokDeepNavy
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { clearPendingPreview() },
                                        border = BorderStroke(1.dp, ErrorRed),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("discard_recorded_voice_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = ErrorRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "حذف / ضبط مجدد",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ErrorRed,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { confirmSendPendingPreview() },
                                        enabled = enabled && !isUploading && !isSubmitting,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = TraditionalJade,
                                            contentColor = WarmWhite
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("send_recorded_voice_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "ارسال پیام صوتی",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                VoiceRecorderUiPhase.IDLE -> {
                    OutlinedButton(
                        onClick = {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                startRecording()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        enabled = enabled && !isUploading && !isSubmitting,
                        border = BorderStroke(1.dp, DeepGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("record_voice_message_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "ضبط پیام صوتی",
                            tint = StageBurgundy,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = buttonLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = recorderError != null) {
            recorderError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, ErrorRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_recorder_error")
                        )
                        IconButton(
                            onClick = { recorderError = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن خطا",
                                tint = ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Professional MOK inline voice player bubble featuring:
 * - 48dp accessible play/pause circle button
 * - Interactive tap/drag seekable waveform visualization
 * - Live elapsed / total time display in Persian digits
 * - Playback speed cycle pill (1x / 1.5x / 2x)
 * - Lifecycle-safe pause & cleanup plus retry button on playback error
 */
@Composable
fun VoiceMessagePlayerRow(
    audioUrl: String,
    durationSec: Int = 0,
    title: String = "پیام صوتی",
    authToken: String = "",
    modifier: Modifier = Modifier,
    containerColor: Color = GoldLight.copy(alpha = 0.22f),
    borderColor: Color = DeepGold.copy(alpha = 0.45f),
    contentColor: Color = DarkBrown,
    accentColor: Color = DeepGold
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isPlaying by remember(audioUrl) { mutableStateOf(false) }
    var isPreparing by remember(audioUrl) { mutableStateOf(false) }
    var isPrepared by remember(audioUrl) { mutableStateOf(false) }
    var progress by remember(audioUrl) { mutableFloatStateOf(0f) }
    var currentSec by remember(audioUrl) { mutableIntStateOf(0) }
    var resolvedDurationSec by remember(audioUrl, durationSec) { mutableIntStateOf(durationSec) }
    var playbackSpeed by remember(audioUrl) { mutableFloatStateOf(1.0f) }
    var playError by remember(audioUrl) { mutableStateOf<String?>(null) }
    var player by remember(audioUrl) { mutableStateOf<MediaPlayer?>(null) }
    var tempFile by remember(audioUrl) { mutableStateOf<File?>(null) }

    fun applySpeed(mp: MediaPlayer?, speed: Float) {
        if (mp == null || !isPrepared) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = mp.playbackParams
                params.speed = speed
                mp.playbackParams = params
            }
        }
    }

    fun releasePlayer() {
        val current = player
        player = null
        if (current != null) {
            runCatching {
                if (current.isPlaying) current.stop()
            }
            runCatching { current.reset() }
            runCatching { current.release() }
        }
        isPlaying = false
        isPreparing = false
        isPrepared = false
        progress = 0f
        currentSec = 0
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val mp = player
            if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                val durMs = runCatching { mp.duration }.getOrDefault(0)
                val posMs = runCatching { mp.currentPosition }.getOrDefault(0)
                if (durMs > 0) {
                    progress = (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
                    currentSec = (posMs / 1000).coerceAtLeast(0)
                    if (resolvedDurationSec <= 0) {
                        resolvedDurationSec = (durMs / 1000).coerceAtLeast(1)
                    }
                }
            }
            delay(120L)
        }
    }

    DisposableEffect(audioUrl, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && isPlaying) {
                runCatching { player?.pause() }
                isPlaying = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            releasePlayer()
            runCatching { tempFile?.delete() }
            tempFile = null
        }
    }

    fun togglePlayback() {
        val current = player
        if (current != null && isPlaying) {
            runCatching { current.pause() }
            isPlaying = false
            return
        }
        if (current != null && !isPlaying && !isPreparing && isPrepared) {
            runCatching {
                applySpeed(current, playbackSpeed)
                current.start()
            }
            isPlaying = true
            return
        }
        releasePlayer()
        playError = null
        isPreparing = true
        try {
            val mp = MediaPlayer()
            if (audioUrl.startsWith("data:audio/", ignoreCase = true) && audioUrl.contains("base64,")) {
                val b64 = audioUrl.substringAfter("base64,")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                val tmp = File(context.cacheDir, "mok_play_${System.currentTimeMillis()}.m4a")
                tmp.writeBytes(bytes)
                tempFile = tmp
                mp.setDataSource(tmp.absolutePath)
            } else if (audioUrl.startsWith("content://") || audioUrl.startsWith("file://")) {
                mp.setDataSource(context, Uri.parse(audioUrl))
            } else if (authToken.isNotBlank() && (audioUrl.startsWith("http://") || audioUrl.startsWith("https://"))) {
                mp.setDataSource(
                    context,
                    Uri.parse(audioUrl),
                    mapOf("Authorization" to "Bearer $authToken")
                )
            } else {
                mp.setDataSource(audioUrl)
            }
            mp.setOnPreparedListener { ready ->
                isPreparing = false
                isPrepared = true
                if (ready.duration > 0 && resolvedDurationSec <= 0) {
                    resolvedDurationSec = (ready.duration / 1000).coerceAtLeast(1)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && playbackSpeed != 1.0f) {
                    runCatching {
                        val params = ready.playbackParams
                        params.speed = playbackSpeed
                        ready.playbackParams = params
                    }
                }
                ready.start()
                isPlaying = true
            }
            mp.setOnCompletionListener {
                isPlaying = false
                progress = 0f
                currentSec = 0
                runCatching { it.seekTo(0) }
            }
            mp.setOnErrorListener { _, _, _ ->
                isPreparing = false
                isPlaying = false
                isPrepared = false
                playError = "پخش فایل صوتی با خطا مواجه شد."
                true
            }
            player = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            isPreparing = false
            isPlaying = false
            isPrepared = false
            playError = "امکان پخش این فایل صوتی وجود ندارد."
        }
    }

    fun seekToFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        progress = clamped
        val mp = player
        if (mp != null && isPrepared) {
            val durMs = runCatching { mp.duration }.getOrDefault(0)
            if (durMs > 0) {
                val targetMs = (durMs * clamped).toInt()
                runCatching { mp.seekTo(targetMs) }
                currentSec = (targetMs / 1000).coerceAtLeast(0)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_message_player")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { togglePlayback() },
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_play_toggle_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPreparing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "توقف پخش" else "پخش پیام صوتی",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val durLabel = when {
                            (isPlaying || progress > 0.01f) && resolvedDurationSec > 0 ->
                                "${JalaliCalendar.toPersianDigits(formatDurationSec(currentSec))} / ${JalaliCalendar.toPersianDigits(formatDurationSec(resolvedDurationSec))}"
                            resolvedDurationSec > 0 ->
                                JalaliCalendar.toPersianDigits(formatDurationSec(resolvedDurationSec))
                            isPlaying ->
                                JalaliCalendar.toPersianDigits(formatDurationSec(currentSec))
                            else -> ""
                        }
                        if (durLabel.isNotBlank()) {
                            Text(
                                text = durLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokSeekableWaveformBar(
                            seedKey = audioUrl,
                            progress = progress,
                            playedColor = accentColor,
                            unplayedColor = contentColor.copy(alpha = 0.22f),
                            enabled = isPrepared || isPlaying,
                            onSeekFraction = { seekToFraction(it) },
                            modifier = Modifier.weight(1f)
                        )

                        // Speed toggle pill (1x / 1.5x / 2x) with 48dp accessible touch target
                        Surface(
                            onClick = {
                                val next = nextPlaybackSpeed(playbackSpeed)
                                playbackSpeed = next
                                if (isPrepared) {
                                    applySpeed(player, next)
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            border = BorderStroke(0.7.dp, accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_speed_toggle_btn")
                        ) {
                            Text(
                                text = formatPlaybackSpeedLabel(playbackSpeed),
                                style = MokTypography.badge,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = playError != null) {
                playError?.let { err ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { togglePlayback() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("تلاش مجدد", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

fun buildAuthorizedMediaImageRequest(
    context: android.content.Context,
    rawUrl: String,
    authToken: String
): Any {
    if (authToken.isNotBlank() && rawUrl.contains("/api/portal/media/")) {
        return coil.request.ImageRequest.Builder(context)
            .data(rawUrl)
            .addHeader("Authorization", "Bearer $authToken")
            .build()
    }
    return rawUrl
}

/**
 * Interactive video/live-stream player dialog powered by Android VideoView + MediaController.
 * Supports HLS (.m3u8), progressive HTTPS MP4 streams, and content:// local video URIs.
 */
@Composable
fun VideoPlayerDialog(
    title: String,
    videoUrl: String,
    isLiveStream: Boolean = false,
    authToken: String = "",
    onDismiss: () -> Unit
) {
    var reloadNonce by remember { mutableIntStateOf(0) }
    var isBuffering by remember(videoUrl, reloadNonce) { mutableStateOf(true) }
    var playbackError by remember(videoUrl, reloadNonce) { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("mok_video_player_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = LuxuryBlack,
            border = BorderStroke(1.2.dp, GoldAccent)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isLiveStream) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ErrorRed
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.LiveTv, contentDescription = null, tint = WarmWhite, modifier = Modifier.size(14.dp))
                                    Text("پخش زنده", style = MaterialTheme.typography.labelSmall, color = WarmWhite, fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("video_player_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "بستن پخش‌کننده", tint = WarmWhite)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (playbackError == null) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setOnPreparedListener { mp ->
                                        isBuffering = false
                                        mp.isLooping = false
                                        start()
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        isBuffering = false
                                        playbackError = if (isLiveStream) {
                                            "اتصال به جریان پخش زنده برقرار نشد. وضعیت سرور پخش را بررسی کرده و دوباره تلاش کنید."
                                        } else {
                                            "پخش این ویدئو با خطا مواجه شد."
                                        }
                                        true
                                    }
                                    val videoHeaders = if (authToken.isNotBlank() && videoUrl.contains("/api/portal/media/")) {
                                        mapOf("Authorization" to "Bearer $authToken")
                                    } else {
                                        null
                                    }
                                    if (videoHeaders != null) {
                                        setVideoURI(Uri.parse(videoUrl), videoHeaders)
                                    } else {
                                        setVideoURI(Uri.parse(videoUrl))
                                    }
                                }
                            },
                            update = { view ->
                                if (reloadNonce > 0 && !view.isPlaying && playbackError == null) {
                                    val videoHeaders = if (authToken.isNotBlank() && videoUrl.contains("/api/portal/media/")) {
                                        mapOf("Authorization" to "Bearer $authToken")
                                    } else {
                                        null
                                    }
                                    if (videoHeaders != null) {
                                        view.setVideoURI(Uri.parse(videoUrl), videoHeaders)
                                    } else {
                                        view.setVideoURI(Uri.parse(videoUrl))
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        )
                        if (isBuffering) {
                            CircularProgressIndicator(color = GoldAccent)
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = playbackError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite
                            )
                            Button(
                                onClick = {
                                    playbackError = null
                                    isBuffering = true
                                    reloadNonce += 1
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("video_player_retry_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("اتصال مجدد", fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive message reaction chips row (👍 ❤️ 👏🎉 🔥).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessageReactionsRow(
    messageId: String,
    reactions: Map<String, List<String>>,
    currentUserId: String,
    onToggleReaction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickEmojis = listOf("👍", "❤️", "👏🎉", "🔥")
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        quickEmojis.forEach { emoji ->
            val voters = reactions[emoji].orEmpty()
            val selected = currentUserId.isNotBlank() && currentUserId in voters
            Surface(
                onClick = { onToggleReaction(emoji) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) GoldAccent.copy(alpha = 0.25f) else CreamBg,
                border = BorderStroke(
                    width = if (selected) 1.dp else 0.7.dp,
                    color = if (selected) DeepGold else DeepGold.copy(alpha = 0.30f)
                ),
                modifier = Modifier.testTag("msg_react_${messageId}_$emoji")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(emoji, style = MaterialTheme.typography.labelSmall)
                    if (voters.isNotEmpty()) {
                        Text(
                            text = voters.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

fun formatDurationSec(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
