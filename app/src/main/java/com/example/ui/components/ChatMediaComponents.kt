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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LiveTv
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.delay
import java.io.File

/**
 * Real Android voice message recorder bar using runtime RECORD_AUDIO permission and MediaRecorder (M4A/AAC).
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
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var recorderError by remember { mutableStateOf<String?>(null) }
    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeFile by remember { mutableStateOf<File?>(null) }
    var pendingPreviewFile by remember { mutableStateOf<File?>(null) }
    var pendingPreviewDuration by remember { mutableIntStateOf(0) }

    fun clearPendingPreview() {
        runCatching { pendingPreviewFile?.delete() }
        pendingPreviewFile = null
        pendingPreviewDuration = 0
    }

    fun releaseRecorder(deleteOutput: Boolean) {
        try {
            activeRecorder?.apply {
                try { stop() } catch (_: Exception) {}
                reset()
                release()
            }
        } catch (_: Exception) {}
        activeRecorder = null
        if (deleteOutput) {
            try { activeFile?.delete() } catch (_: Exception) {}
            activeFile = null
        }
        isRecording = false
    }

    fun startRecording() {
        recorderError = null
        clearPendingPreview()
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
            elapsedSeconds = 0
            isRecording = true
        } catch (ex: Exception) {
            releaseRecorder(deleteOutput = true)
            recorderError = "ضبط صدا روی این دستگاه در دسترس نیست (${ex.message?.take(48).orEmpty()})."
        }
    }

    fun stopAndEmit() {
        val file = activeFile
        val duration = elapsedSeconds.coerceAtLeast(1)
        releaseRecorder(deleteOutput = false)
        activeFile = null
        if (file != null && file.exists() && file.length() > 0L) {
            if (requirePreviewBeforeSend) {
                pendingPreviewFile = file
                pendingPreviewDuration = duration
            } else {
                val bytes = runCatching { file.readBytes() }.getOrNull()
                runCatching { file.delete() }
                if (bytes != null && bytes.isNotEmpty()) {
                    onVoiceRecorded("voice_${System.currentTimeMillis()}.m4a", bytes, "audio/mp4", duration)
                } else {
                    recorderError = "فایل صوتی ضبط‌شده خالی است."
                }
            }
        } else {
            runCatching { file?.delete() }
            recorderError = "ضبط صدا تکمیل نشد."
        }
    }

    fun confirmSendPendingPreview() {
        val file = pendingPreviewFile ?: return
        val duration = pendingPreviewDuration.coerceAtLeast(1)
        val bytes = runCatching { file.readBytes() }.getOrNull()
        clearPendingPreview()
        if (bytes != null && bytes.isNotEmpty()) {
            onVoiceRecorded("voice_${System.currentTimeMillis()}.m4a", bytes, "audio/mp4", duration)
        } else {
            recorderError = "فایل صوتی ضبط‌شده خالی است."
        }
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

    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        while (isRecording) {
            delay(1_000L)
            elapsedSeconds += 1
            if (elapsedSeconds >= 180) {
                stopAndEmit()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseRecorder(deleteOutput = true)
            clearPendingPreview()
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (isUploading) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GoldLight.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, DeepGold),
                modifier = Modifier.fillMaxWidth().testTag("voice_uploading_indicator")
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "در حال بارگذاری و ارسال پیام صوتی...",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = DeepGold,
                        trackColor = DarkBrown.copy(alpha = 0.14f)
                    )
                }
            }
        }

        if (isRecording) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StageBurgundy.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, StageBurgundy),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_recording_active_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "در حال ضبط صدا",
                            tint = StageBurgundy,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "در حال ضبط پیام صوتی... ${formatDurationSec(elapsedSeconds)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StageBurgundy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { releaseRecorder(deleteOutput = true) },
                            modifier = Modifier.size(48.dp).testTag("voice_record_cancel_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "لغو ضبط صدا", tint = ErrorRed)
                        }
                        Button(
                            onClick = { stopAndEmit() },
                            colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("voice_record_send_btn")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (requirePreviewBeforeSend) "پایان و پیش‌نمایش" else "ارسال صدا",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else if (pendingPreviewFile != null) {
            val previewUri = Uri.fromFile(pendingPreviewFile).toString()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, DeepGold),
                modifier = Modifier.fillMaxWidth().testTag("voice_preview_before_send_card")
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "پیش‌نمایش پیام صوتی قبل از ارسال (${formatDurationSec(pendingPreviewDuration)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    VoiceMessagePlayerRow(
                        audioUrl = previewUri,
                        durationSec = pendingPreviewDuration,
                        title = "پیش‌نمایش فایل ضبط‌شده"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { clearPendingPreview() },
                            border = BorderStroke(1.dp, ErrorRed),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("discard_recorded_voice_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("حذف / ضبط مجدد", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                        }
                        Button(
                            onClick = { confirmSendPendingPreview() },
                            enabled = enabled && !isUploading,
                            colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("send_recorded_voice_btn")
                        ) {
                            Text("ارسال پیام صوتی", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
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
                enabled = enabled && !isUploading,
                border = BorderStroke(1.dp, DeepGold),
                modifier = Modifier.heightIn(min = 48.dp).testTag("record_voice_message_btn")
            ) {
                Icon(Icons.Default.Mic, contentDescription = "ضبط پیام صوتی", tint = StageBurgundy, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(buttonLabel, style = MaterialTheme.typography.labelSmall, color = DarkBrown)
            }
        }

        recorderError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed,
                modifier = Modifier.testTag("voice_recorder_error")
            )
        }
    }
}

/**
 * Inline audio playback row for voice messages (supports http/https URLs, content URIs, and data:audio base64 URIs).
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
    var isPlaying by remember(audioUrl) { mutableStateOf(false) }
    var isPreparing by remember(audioUrl) { mutableStateOf(false) }
    var isPrepared by remember(audioUrl) { mutableStateOf(false) }
    var progress by remember(audioUrl) { mutableFloatStateOf(0f) }
    var currentSec by remember(audioUrl) { mutableIntStateOf(0) }
    var resolvedDurationSec by remember(audioUrl, durationSec) { mutableIntStateOf(durationSec) }
    var playError by remember(audioUrl) { mutableStateOf<String?>(null) }
    var player by remember(audioUrl) { mutableStateOf<MediaPlayer?>(null) }
    var tempFile by remember(audioUrl) { mutableStateOf<File?>(null) }

    fun releasePlayer() {
        try {
            player?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        } catch (_: Exception) {}
        player = null
        isPlaying = false
        isPreparing = false
        isPrepared = false
        progress = 0f
        currentSec = 0
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val mp = player
            if (mp != null && mp.isPlaying && mp.duration > 0) {
                val durMs = mp.duration
                val posMs = mp.currentPosition
                progress = (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
                currentSec = (posMs / 1000).coerceAtLeast(0)
                if (resolvedDurationSec <= 0) {
                    resolvedDurationSec = (durMs / 1000).coerceAtLeast(1)
                }
            }
            delay(200L)
        }
    }

    DisposableEffect(audioUrl) {
        onDispose {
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
            runCatching { current.start() }
            isPlaying = true
            return
        }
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
        if (mp != null && isPrepared && mp.duration > 0) {
            val targetMs = (mp.duration * clamped).toInt()
            runCatching { mp.seekTo(targetMs) }
            currentSec = (targetMs / 1000).coerceAtLeast(0)
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_message_player")
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { togglePlayback() }
                        .testTag("voice_play_toggle_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPreparing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "توقف پخش" else "پخش پیام صوتی",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val durLabel = when {
                            isPlaying && resolvedDurationSec > 0 -> "${formatDurationSec(currentSec)} / ${formatDurationSec(resolvedDurationSec)}"
                            resolvedDurationSec > 0 -> formatDurationSec(resolvedDurationSec)
                            isPlaying -> formatDurationSec(currentSec)
                            else -> ""
                        }
                        if (durLabel.isNotBlank()) {
                            Text(
                                text = durLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    androidx.compose.material3.Slider(
                        value = progress,
                        onValueChange = { seekToFraction(it) },
                        enabled = isPrepared || isPlaying,
                        colors = androidx.compose.material3.SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = contentColor.copy(alpha = 0.2f),
                            disabledThumbColor = accentColor.copy(alpha = 0.6f),
                            disabledActiveTrackColor = accentColor.copy(alpha = 0.5f),
                            disabledInactiveTrackColor = contentColor.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                    )
                }
            }
            playError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = ErrorRed)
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
                                    Text("پخش زنده", style = MaterialTheme.typography.labelSmall, color = WarmWhite, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold,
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
                                Text("اتصال مجدد", fontWeight = FontWeight.Bold)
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
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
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
