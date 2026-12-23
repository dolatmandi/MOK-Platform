package com.example.ui.components.chat

import com.example.ui.cms.MokText

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatLinkPreview
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPendingUploadTask
import com.example.data.model.ChatUploadState
import com.example.ui.components.MokLiveWaveformCanvas
import com.example.ui.components.formatDurationSec
import com.example.ui.components.normalizeRecorderAmplitude
import com.example.util.JalaliCalendar
import kotlinx.coroutines.delay
import java.io.File

private val ComposerEmojiList = listOf(
    "😀", "😂", "❤️", "👍", "👏🎉", "🔥", "🎵", "🎶",
    "🎸", "🎹", "🎻", "🥁", "🎤", "🙏", "✨", "🌟",
    "😮", "😢", "🤝", "💯"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessageComposer(
    activeRoomId: String,
    palette: ChatPalette,
    messageText: String,
    onMessageTextChange: (String) -> Unit,
    messageType: String,
    attachmentUrl: String,
    onAttachmentUrlChange: (String) -> Unit,
    showManualUrlField: Boolean,
    onCloseManualUrlField: () -> Unit,
    replyTarget: ChatMessage?,
    onCancelReply: () -> Unit,
    editingMessage: ChatMessage?,
    onCancelEdit: () -> Unit,
    linkPreview: ChatLinkPreview?,
    onDismissLinkPreview: () -> Unit,
    chatUploadState: ChatUploadState,
    pendingUploads: List<ChatPendingUploadTask>,
    stagedAttachments: List<ChatAttachmentItem>,
    onCancelUpload: () -> Unit,
    onClearUpload: () -> Unit,
    onCancelPendingTask: (String) -> Unit,
    onRetryPendingTask: (String) -> Unit,
    onRemoveStagedAttachment: (String) -> Unit,
    onPreviewStagedImage: (List<String>, Int) -> Unit,
    onOpenAttachmentSheet: () -> Unit,
    onPickSingleImage: () -> Unit = {},
    onPickVideo: () -> Unit = {},
    onPickFile: () -> Unit = {},
    onSendOrSaveMessage: () -> Unit,
    onVoiceRecorded: (fileName: String, bytes: ByteArray, mimeType: String, durationSec: Int) -> Unit,
    isRoomDisabledBanner: String? = null,
    isUserBanBanner: String? = null,
    authToken: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showEmojiDrawer by remember { mutableStateOf(false) }

    // Inline Voice Recording state
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var elapsedActiveMs by remember { mutableLongStateOf(0L) }
    val elapsedSeconds = (elapsedActiveMs / 1000L).toInt()
    var recorderError by remember { mutableStateOf<String?>(null) }
    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeFile by remember { mutableStateOf<File?>(null) }
    val liveAmplitudes = remember {
        mutableStateListOf<Float>().apply {
            repeat(20) { add(0.10f) }
        }
    }

    fun resetWaveform() {
        liveAmplitudes.clear()
        repeat(20) { liveAmplitudes.add(0.10f) }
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
        resetWaveform()
    }

    fun startRecording() {
        recorderError = null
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
            isRecording = true
        } catch (ex: Exception) {
            releaseRecorder(deleteOutput = true)
            recorderError = "ضبط صدا روی این دستگاه در دسترس نیست (${ex.message?.take(40).orEmpty()})."
        }
    }

    fun togglePauseResume() {
        val recorder = activeRecorder ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        if (!isPaused) {
            runCatching {
                recorder.pause()
                isPaused = true
            }
        } else {
            runCatching {
                recorder.resume()
                isPaused = false
            }
        }
    }

    fun stopAndSendVoice() {
        val file = activeFile
        val duration = elapsedSeconds.coerceAtLeast(1)
        releaseRecorder(deleteOutput = false)
        activeFile = null
        if (file != null && file.exists() && file.length() > 0L) {
            val bytes = runCatching { file.readBytes() }.getOrNull()
            runCatching { file.delete() }
            if (bytes != null && bytes.isNotEmpty()) {
                onVoiceRecorded("voice_${System.currentTimeMillis()}.m4a", bytes, "audio/mp4", duration)
            } else {
                recorderError = "فایل صوتی ضبط‌شده خالی است."
            }
        } else {
            runCatching { file?.delete() }
            recorderError = "ضبط صدا تکمیل نشد."
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
        else recorderError = "برای ارسال پیام صوتی، اجازه میکروفون مورد نیاز است."
    }

    LaunchedEffect(isRecording, isPaused) {
        if (!isRecording || isPaused) return@LaunchedEffect
        var lastTickMs = System.currentTimeMillis()
        while (isRecording && !isPaused) {
            val amp = runCatching { activeRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            if (liveAmplitudes.size >= 20) liveAmplitudes.removeAt(0)
            liveAmplitudes.add(normalizeRecorderAmplitude(amp))

            delay(75L)
            val nowMs = System.currentTimeMillis()
            elapsedActiveMs += (nowMs - lastTickMs).coerceAtLeast(0L)
            lastTickMs = nowMs
            if (elapsedActiveMs >= 180_000L) {
                stopAndSendVoice()
                break
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (isRecording && !isPaused && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        runCatching {
                            activeRecorder?.pause()
                            isPaused = true
                        }
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (isRecording) {
                        releaseRecorder(deleteOutput = true)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            releaseRecorder(deleteOutput = true)
        }
    }

    Surface(
        color = palette.composerBackground,
        border = BorderStroke(0.6.dp, palette.composerBorder),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isRoomDisabledBanner != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.errorTint.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().testTag("chat_room_disabled_banner")
                ) {
                    MokText(
                        text = isRoomDisabledBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.errorTint,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                return@Column
            }

            if (isUserBanBanner != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.errorTint.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().testTag("chat_user_banned_banner")
                ) {
                    MokText(
                        text = isUserBanBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.errorTint,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                return@Column
            }

            // Edit Mode Banner
            editingMessage?.let { target ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth().testTag("chat_edit_mode_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Column(Modifier.weight(1f)) {
                            MokText("در حال ویرایش پیام", style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Normal)
                            MokText(target.text, style = MaterialTheme.typography.labelSmall, color = palette.headerContent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = onCancelEdit, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "لغو ویرایش", tint = palette.headerSubtext, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Reply Preview Banner
            replyTarget?.let { target ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth().testTag("chat_reply_mode_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(26.dp)
                                .background(palette.accent, RoundedCornerShape(2.dp))
                        )
                        Column(Modifier.weight(1f)) {
                            MokText(
                                text = "پاسخ به ${target.senderName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = target.text.ifBlank { target.attachmentName.ifBlank { target.messageType } },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.headerContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onCancelReply, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "لغو پاسخ", tint = palette.headerSubtext, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Live Draft Link Preview Card
            linkPreview?.takeIf { it.url.isNotBlank() && (it.title.isNotBlank() || it.domain.isNotBlank()) }?.let { lp ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.composerFieldBg,
                    border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("chat_composer_link_preview")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            MokText(lp.domain.ifBlank { lp.url }, style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Normal)
                            if (lp.title.isNotBlank()) {
                                MokText(lp.title, style = MaterialTheme.typography.labelSmall, color = palette.headerContent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = onDismissLinkPreview, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پیش‌نمایش لینک", tint = palette.headerSubtext, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Multi-upload queue & staged image previews
            if (pendingUploads.isNotEmpty() || stagedAttachments.isNotEmpty()) {
                ChatUploadQueuePanel(
                    pendingTasks = pendingUploads,
                    stagedAttachments = stagedAttachments,
                    palette = palette,
                    authToken = authToken,
                    onCancelTask = onCancelPendingTask,
                    onRetryTask = onRetryPendingTask,
                    onRemoveStagedAttachment = onRemoveStagedAttachment,
                    onPreviewStagedImage = onPreviewStagedImage
                )
            }

            // Legacy Single-File Upload Banner (preserves chat_upload_progress / chat_upload_ready / chat_upload_error)
            when (chatUploadState) {
                is ChatUploadState.Uploading -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.composerFieldBg,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("chat_upload_progress")
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    text = "در حال بارگذاری ${chatUploadState.fileName} (${formatBubbleFileSize(chatUploadState.sizeBytes)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.headerContent,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onCancelUpload) {
                                    MokText("لغو", color = palette.errorTint)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { chatUploadState.progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.accent
                            )
                        }
                    }
                }
                is ChatUploadState.Ready -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.checkRead.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.checkRead),
                        modifier = Modifier.fillMaxWidth().testTag("chat_upload_ready")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MokText(
                                text = "آماده ارسال: ${chatUploadState.fileName} (${formatBubbleFileSize(chatUploadState.sizeBytes)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.checkRead,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearUpload) {
                                Icon(Icons.Default.Close, contentDescription = "حذف فایل پیوست", tint = palette.headerContent)
                            }
                        }
                    }
                }
                is ChatUploadState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.errorTint.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().testTag("chat_upload_error")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MokText(
                                text = chatUploadState.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.errorTint,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearUpload) { MokText("بستن", color = palette.errorTint) }
                        }
                    }
                }
                ChatUploadState.Idle -> Unit
            }

            if (showManualUrlField || (messageType != "TEXT" && attachmentUrl.isNotBlank())) {
                OutlinedTextField(
                    value = attachmentUrl,
                    onValueChange = onAttachmentUrlChange,
                    label = { MokText("نشانی فایل صوت/ویدئو/اثر") },
                    trailingIcon = {
                        IconButton(onClick = onCloseManualUrlField) {
                            Icon(Icons.Default.Close, contentDescription = "بستن")
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.composerText,
                        unfocusedTextColor = palette.composerText,
                        focusedContainerColor = palette.composerFieldBg,
                        unfocusedContainerColor = palette.composerFieldBg
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            recorderError?.let { err ->
                MokText(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.errorTint,
                    modifier = Modifier.testTag("voice_recorder_error")
                )
            }

            // Main Bottom Bar: either Voice Recording Bar OR Emoji + TextField + Attach + Mic/Send
            if (isRecording) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.errorTint.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.errorTint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_recording_active_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.GraphicEq,
                                contentDescription = "در حال ضبط صدا",
                                tint = palette.errorTint,
                                modifier = Modifier.size(20.dp)
                            )
                            MokText(
                                text = JalaliCalendar.toPersianDigits(formatDurationSec(elapsedSeconds)),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.errorTint,
                                fontWeight = FontWeight.Normal
                            )
                            MokLiveWaveformCanvas(
                                amplitudes = liveAmplitudes,
                                activeColor = palette.errorTint,
                                inactiveColor = palette.accent.copy(alpha = 0.55f),
                                isPaused = isPaused,
                                modifier = Modifier.weight(1f)
                            )
                        }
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
                                    onClick = { releaseRecorder(deleteOutput = true) },
                                    modifier = Modifier.size(48.dp).testTag("voice_record_cancel_btn")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "لغو ضبط صدا", tint = palette.errorTint)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    IconButton(
                                        onClick = { togglePauseResume() },
                                        modifier = Modifier.size(48.dp).testTag("voice_record_pause_resume_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                            contentDescription = if (isPaused) "ادامه ضبط" else "مکث ضبط",
                                            tint = if (isPaused) palette.checkRead else palette.headerContent
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = { stopAndSendVoice() },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.checkRead, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("voice_record_send_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال پیام صوتی", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("ارسال", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            } else {
                val hasSendableContent = messageText.isNotBlank() ||
                    attachmentUrl.isNotBlank() ||
                    stagedAttachments.isNotEmpty() ||
                    editingMessage != null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.composerFieldBg,
                        border = BorderStroke(0.8.dp, palette.composerBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            IconButton(
                                onClick = { showEmojiDrawer = !showEmojiDrawer },
                                modifier = Modifier.size(48.dp).testTag("chat_emoji_picker_btn")
                            ) {
                                Icon(
                                    imageVector = if (showEmojiDrawer) Icons.Default.Keyboard else Icons.Default.EmojiEmotions,
                                    contentDescription = "انتخاب ایموجی",
                                    tint = palette.headerSubtext
                                )
                            }
                            OutlinedTextField(
                                value = messageText,
                                onValueChange = onMessageTextChange,
                                placeholder = {
                                    MokText(
                                        text = if (editingMessage != null) "متن ویرایش‌شده..." else "پیام خود را بنویسید...",
                                        color = palette.composerHint
                                    )
                                },
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = palette.composerText,
                                    unfocusedTextColor = palette.composerText,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )
                            IconButton(
                                onClick = onOpenAttachmentSheet,
                                modifier = Modifier.size(48.dp).testTag("chat_open_attachment_sheet_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = "افزودن پیوست",
                                    tint = palette.headerSubtext
                                )
                            }
                        }
                    }

                    if (hasSendableContent) {
                        Surface(
                            onClick = onSendOrSaveMessage,
                            shape = CircleShape,
                            color = palette.accent,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_send_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (editingMessage != null) Icons.Default.Check else Icons.AutoMirrored.Filled.Send,
                                    contentDescription = if (editingMessage != null) "ذخیره ویرایش" else "ارسال پیام",
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) startRecording()
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            shape = CircleShape,
                            color = palette.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("record_voice_message_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "ضبط پیام صوتی",
                                    tint = palette.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Inline Emoji Picker Drawer
            AnimatedVisibility(visible = showEmojiDrawer && !isRecording) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.composerFieldBg,
                    border = BorderStroke(0.8.dp, palette.composerBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_emoji_drawer")
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ComposerEmojiList.forEach { emoji ->
                            Surface(
                                onClick = { onMessageTextChange(messageText + emoji) },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Transparent,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MokText(emoji, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
