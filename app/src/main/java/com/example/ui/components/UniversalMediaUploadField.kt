package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MediaUploadKind {
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    VIDEO_OR_APARAT
}

typealias MediaUploadHandler = (
    folder: String,
    fileName: String,
    bytes: ByteArray,
    mimeType: String,
    onResult: (Result<String>) -> Unit
) -> Unit

private data class PickedDeviceMedia(
    val fileName: String,
    val bytes: ByteArray,
    val mimeType: String,
    val sizeBytes: Long
)

fun isDirectUploadedOrStreamVideoUrl(url: String, mediaType: String = ""): Boolean {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return false
    if (trimmed.contains("aparat.com", ignoreCase = true)) return false
    if (mediaType.equals("AUDIO", ignoreCase = true) || mediaType.equals("IMAGE", ignoreCase = true)) return false
    val lower = trimmed.lowercase()
    return mediaType.equals("VIDEO", ignoreCase = true) ||
        lower.contains("/api/portal/media/") ||
        Regex("\\.(mp4|webm|mov|m4v|3gp|mkv)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(lower)
}

fun isServerUploadedMediaUrl(url: String): Boolean {
    val lower = url.trim().lowercase()
    return lower.contains("/api/portal/media/") || lower.contains("/storage/v1/object/")
}

private fun formatMediaSizeFa(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} کیلوبایت"
    val mb = kb / 1024.0
    return String.format(java.util.Locale.US, "%.1f مگابایت", mb)
}

private fun maxBytesForKind(kind: MediaUploadKind): Long = when (kind) {
    MediaUploadKind.IMAGE -> 10L * 1024L * 1024L
    MediaUploadKind.VIDEO, MediaUploadKind.VIDEO_OR_APARAT -> 50L * 1024L * 1024L
    MediaUploadKind.AUDIO -> 15L * 1024L * 1024L
    MediaUploadKind.DOCUMENT -> 15L * 1024L * 1024L
}

private fun defaultMimeForKind(kind: MediaUploadKind, fileName: String): String {
    val lower = fileName.lowercase()
    return when {
        lower.endsWith(".mp4") || lower.endsWith(".m4v") -> "video/mp4"
        lower.endsWith(".webm") -> "video/webm"
        lower.endsWith(".mov") -> "video/quicktime"
        lower.endsWith(".3gp") -> "video/3gpp"
        lower.endsWith(".mkv") -> "video/x-matroska"
        lower.endsWith(".mp3") -> "audio/mpeg"
        lower.endsWith(".m4a") || lower.endsWith(".aac") -> "audio/mp4"
        lower.endsWith(".wav") -> "audio/wav"
        lower.endsWith(".ogg") -> "audio/ogg"
        lower.endsWith(".pdf") -> "application/pdf"
        lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        lower.endsWith(".doc") -> "application/msword"
        lower.endsWith(".txt") -> "text/plain"
        lower.endsWith(".png") -> "image/png"
        lower.endsWith(".webp") -> "image/webp"
        lower.endsWith(".gif") -> "image/gif"
        lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
        kind == MediaUploadKind.IMAGE -> "image/jpeg"
        kind == MediaUploadKind.VIDEO || kind == MediaUploadKind.VIDEO_OR_APARAT -> "video/mp4"
        kind == MediaUploadKind.AUDIO -> "audio/mp4"
        else -> "application/pdf"
    }
}

private fun validateMimeForKind(kind: MediaUploadKind, mime: String): Boolean {
    val lower = mime.lowercase().substringBefore(";").trim()
    return when (kind) {
        MediaUploadKind.IMAGE -> lower.startsWith("image/")
        MediaUploadKind.VIDEO, MediaUploadKind.VIDEO_OR_APARAT -> lower.startsWith("video/")
        MediaUploadKind.AUDIO -> lower.startsWith("audio/")
        MediaUploadKind.DOCUMENT -> lower == "application/pdf" ||
            lower == "application/msword" ||
            lower == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
            lower == "text/plain" ||
            lower.startsWith("image/")
    }
}

private suspend fun readPickedUri(
    context: Context,
    uri: Uri,
    kind: MediaUploadKind
): Result<PickedDeviceMedia> = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        var displayName = ""
        var reportedSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
            }
        }
        val fallbackExt = when (kind) {
            MediaUploadKind.IMAGE -> "jpg"
            MediaUploadKind.VIDEO, MediaUploadKind.VIDEO_OR_APARAT -> "mp4"
            MediaUploadKind.AUDIO -> "m4a"
            MediaUploadKind.DOCUMENT -> "pdf"
        }
        val cleanName = displayName.trim().ifBlank { "media_${System.currentTimeMillis()}.$fallbackExt" }
        val resolvedMime = resolver.getType(uri)?.trim()?.lowercase()?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: defaultMimeForKind(kind, cleanName)
        if (!validateMimeForKind(kind, resolvedMime)) {
            error("فرمت فایل انتخاب‌شده با نوع رسانه مطابقت ندارد.")
        }
        val maxBytes = maxBytesForKind(kind)
        if (reportedSize > maxBytes) {
            error("حجم فایل بیش از حد مجاز (${maxBytes / (1024 * 1024)} مگابایت) است.")
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
        if (bytes.isEmpty()) error("فایل انتخاب‌شده خالی است.")
        if (bytes.size.toLong() > maxBytes) {
            error("حجم فایل بیش از حد مجاز (${maxBytes / (1024 * 1024)} مگابایت) است.")
        }
        PickedDeviceMedia(
            fileName = cleanName,
            bytes = bytes,
            mimeType = resolvedMime,
            sizeBytes = bytes.size.toLong()
        )
    }
}

/**
 * Play-Policy-compliant universal direct media uploader with optional external URL fallback.
 * Uses Android Photo Picker (PickVisualMedia) for images/videos and Storage Access Framework (OpenDocument)
 * for audio/documents — requiring zero broad storage permissions.
 */
@Composable
fun UniversalMediaUploadField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    kind: MediaUploadKind,
    folder: String,
    primaryButtonLabel: String = when (kind) {
        MediaUploadKind.IMAGE -> "بارگذاری تصویر از دستگاه"
        MediaUploadKind.VIDEO, MediaUploadKind.VIDEO_OR_APARAT -> "بارگذاری ویدئو از دستگاه"
        MediaUploadKind.AUDIO -> "بارگذاری فایل صوتی از دستگاه"
        MediaUploadKind.DOCUMENT -> "بارگذاری فایل یا سند از دستگاه"
    },
    optionalUrlLabel: String = when (kind) {
        MediaUploadKind.VIDEO_OR_APARAT -> "یا لینک آپارات / رسانه خارجی (اختیاری)"
        MediaUploadKind.IMAGE -> "یا نشانی مستقیم تصویر (اختیاری)"
        MediaUploadKind.AUDIO -> "یا لینک مستقیم فایل صوتی (اختیاری)"
        MediaUploadKind.DOCUMENT -> "یا لینک مستقیم فایل (اختیاری)"
        MediaUploadKind.VIDEO -> "یا لینک مستقیم ویدئو (اختیاری)"
    },
    supportingHint: String? = null,
    showUrlByDefault: Boolean = false,
    onUpload: MediaUploadHandler? = null,
    onUploadSuccessMetadata: ((url: String, fileName: String, sizeBytes: Long, mimeType: String) -> Unit)? = null,
    onDeleteRemote: ((String) -> Unit)? = null,
    testTagPrefix: String = "media_upload",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isUploading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var uploadedSummary by remember { mutableStateOf<String?>(null) }
    var lastFailedPayload by remember { mutableStateOf<PickedDeviceMedia?>(null) }
    var showVideoPreviewDialog by remember { mutableStateOf(false) }

    val hasExternalLink = value.isNotBlank() && !isServerUploadedMediaUrl(value)
    var showOptionalUrlInput by remember(showUrlByDefault, hasExternalLink, onUpload == null) {
        mutableStateOf(showUrlByDefault || hasExternalLink || onUpload == null)
    }

    fun startUpload(payload: PickedDeviceMedia) {
        val uploader = onUpload
        if (uploader == null) {
            errorMessage = "سرویس بارگذاری در دسترس نیست؛ می‌توانید لینک اختیاری را وارد کنید."
            showOptionalUrlInput = true
            return
        }
        isUploading = true
        errorMessage = null
        lastFailedPayload = null
        val previousUrl = value
        uploader(folder, payload.fileName, payload.bytes, payload.mimeType) { result ->
            isUploading = false
            result.fold(
                onSuccess = { remoteUrl ->
                    val cleaned = remoteUrl.trim()
                    if (cleaned.startsWith("content://") || cleaned.startsWith("file://")) {
                        errorMessage = "نشانی فایل نامعتبر است؛ لطفاً دوباره بارگذاری کنید."
                        lastFailedPayload = payload
                    } else {
                        if (previousUrl.isNotBlank() && previousUrl != cleaned && isServerUploadedMediaUrl(previousUrl)) {
                            onDeleteRemote?.invoke(previousUrl)
                        }
                        onValueChange(cleaned)
                        onUploadSuccessMetadata?.invoke(cleaned, payload.fileName, payload.sizeBytes, payload.mimeType)
                        val sizePart = formatMediaSizeFa(payload.sizeBytes)
                        uploadedSummary = if (sizePart.isNotBlank()) "${payload.fileName} ($sizePart)" else payload.fileName
                        errorMessage = null
                        lastFailedPayload = null
                    }
                },
                onFailure = { err ->
                    errorMessage = err.localizedMessage ?: "بارگذاری فایل ناموفق بود؛ دوباره تلاش کنید."
                    lastFailedPayload = payload
                }
            )
        }
    }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            isUploading = true
            errorMessage = null
            readPickedUri(context, uri, kind).fold(
                onSuccess = { payload ->
                    startUpload(payload)
                },
                onFailure = { err ->
                    isUploading = false
                    errorMessage = err.localizedMessage ?: "فایل انتخاب‌شده معتبر نیست."
                }
            )
        }
    }

    val visualMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedUri(uri) }

    fun launchPicker() {
        when (kind) {
            MediaUploadKind.IMAGE -> visualMediaPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            MediaUploadKind.VIDEO, MediaUploadKind.VIDEO_OR_APARAT -> visualMediaPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            )
            MediaUploadKind.AUDIO -> documentPicker.launch(arrayOf("audio/*"))
            MediaUploadKind.DOCUMENT -> documentPicker.launch(
                arrayOf(
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "text/plain",
                    "image/*"
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_container"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, GoldHairline.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when (kind) {
                            MediaUploadKind.IMAGE -> Icons.Default.Image
                            MediaUploadKind.VIDEO, MediaUploadKind.VIDEO_OR_APARAT -> Icons.Default.VideoFile
                            MediaUploadKind.AUDIO -> Icons.Default.AudioFile
                            MediaUploadKind.DOCUMENT -> Icons.Default.Description
                        },
                        contentDescription = null,
                        tint = MokRoyalNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Normal,
                        color = TextPrimary
                    )
                }
                if (value.isNotBlank() && !isUploading) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SuccessGreen.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isServerUploadedMediaUrl(value)) "بارگذاری شد" else "لینک متصل شد",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }

            if (!supportingHint.isNullOrBlank()) {
                Text(
                    text = supportingHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Primary Direct Device Upload Button
            Button(
                onClick = { launchPicker() },
                enabled = !isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_pick_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MokRoyalNavy,
                    contentColor = WarmWhite
                )
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isUploading) "در حال بارگذاری..." else if (value.isNotBlank()) "تغییر / $primaryButtonLabel" else primaryButtonLabel,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Upload Progress State
            if (isUploading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_progress"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp)),
                        color = GoldAccent,
                        trackColor = GoldHairline
                    )
                    Text(
                        text = "در حال انتقال امن فایل به سرور MOK...",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Error State + Retry Support
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_error"),
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                        if (lastFailedPayload != null) {
                            TextButton(
                                onClick = { lastFailedPayload?.let(::startUpload) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("${testTagPrefix}_retry_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "تلاش مجدد",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تلاش مجدد", fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }

            // Active Media Preview + Replace / Delete Actions
            if (value.isNotBlank() && !isUploading) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_preview"),
                    shape = RoundedCornerShape(12.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldHairline.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (kind) {
                            MediaUploadKind.IMAGE -> {
                                AsyncImage(
                                    model = value,
                                    contentDescription = "پیش‌نمایش $label",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MokDeepNavy.copy(alpha = 0.08f))
                                )
                            }
                            MediaUploadKind.AUDIO -> {
                                VoiceMessagePlayerRow(
                                    audioUrl = value,
                                    title = uploadedSummary ?: "پیش‌نمایش فایل صوتی"
                                )
                            }
                            MediaUploadKind.VIDEO, MediaUploadKind.VIDEO_OR_APARAT -> {
                                val isAparat = value.contains("aparat.com", ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VideoFile,
                                        contentDescription = null,
                                        tint = MokRoyalNavy,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isAparat) "لینک آپارات آماده پخش" else "ویدئو آماده پخش در برنامه",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Normal,
                                            color = TextPrimary
                                        )
                                        uploadedSummary?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (!isAparat) {
                                        OutlinedButton(
                                            onClick = { showVideoPreviewDialog = true },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("${testTagPrefix}_video_preview_btn"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("پیش‌نمایش")
                                        }
                                    }
                                }
                            }
                            MediaUploadKind.DOCUMENT -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = MokRoyalNavy,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = uploadedSummary ?: "فایل پیوست آماده انتشار است",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Normal,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    val oldUrl = value
                                    if (isServerUploadedMediaUrl(oldUrl)) {
                                        onDeleteRemote?.invoke(oldUrl)
                                    }
                                    uploadedSummary = null
                                    errorMessage = null
                                    onValueChange("")
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("${testTagPrefix}_remove_btn"),
                                colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "حذف فایل",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حذف رسانه", fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }

            // Optional External URL Toggle & Input
            TextButton(
                onClick = { showOptionalUrlInput = !showOptionalUrlInput },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_toggle_url_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = optionalUrlLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (showOptionalUrlInput) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (showOptionalUrlInput) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { next ->
                        uploadedSummary = null
                        onValueChange(next)
                    },
                    label = { Text(optionalUrlLabel) },
                    placeholder = {
                        Text(
                            if (kind == MediaUploadKind.VIDEO_OR_APARAT) "https://www.aparat.com/v/..." else "https://..."
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_url_input")
                )
            }
        }
    }

    if (showVideoPreviewDialog && value.isNotBlank()) {
        Dialog(
            onDismissRequest = { showVideoPreviewDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(18.dp),
                color = MokMidnight,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "پیش‌نمایش ویدئو",
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                        IconButton(onClick = { showVideoPreviewDialog = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن پیش‌نمایش",
                                tint = WarmWhite
                            )
                        }
                    }
                    InlineNativeVideoPlayer(
                        videoUrl = value,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }
}

/**
 * Reusable in-app native Android VideoView player with buffering state, MediaController controls,
 * and automatic retry support for uploaded MP4/WebM/MOV media streams.
 */
@Composable
fun InlineNativeVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
    onWatchProgress: ((watchedMs: Long, durationMs: Long, percentWatched: Double) -> Unit)? = null
) {
    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var playbackError by remember(videoUrl) { mutableStateOf<String?>(null) }
    var reloadKey by remember(videoUrl) { mutableIntStateOf(0) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(videoUrl, reloadKey, onWatchProgress != null) {
        val callback = onWatchProgress ?: return@LaunchedEffect
        var accumulatedWatchedMs = 0L
        var lastPosMs = -1L
        while (true) {
            delay(1_000L)
            val vv = videoViewRef ?: continue
            val isPlayingNow = runCatching { vv.isPlaying }.getOrDefault(false)
            if (!isPlayingNow) {
                lastPosMs = -1L
                continue
            }
            val posMs = runCatching { vv.currentPosition.toLong() }.getOrDefault(0L)
            val durMs = runCatching { vv.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
            val delta = if (lastPosMs in 0L until posMs) {
                (posMs - lastPosMs).coerceAtMost(2_500L)
            } else {
                1_000L
            }
            accumulatedWatchedMs += delta
            lastPosMs = posMs
            val percent = if (durMs > 0L) {
                ((maxOf(accumulatedWatchedMs, posMs).toDouble() / durMs.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            } else 0.0
            callback(accumulatedWatchedMs, durMs, percent)
        }
    }

    DisposableEffect(videoUrl, reloadKey) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = modifier.background(Color.Black),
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
                            playbackError = "پخش مستقیم این ویدئو با خطا مواجه شد."
                            true
                        }
                        setVideoURI(Uri.parse(videoUrl))
                        videoViewRef = this
                    }
                },
                update = { view ->
                    if (view.tag != "$videoUrl#$reloadKey") {
                        view.tag = "$videoUrl#$reloadKey"
                        isBuffering = true
                        view.setVideoURI(Uri.parse(videoUrl))
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isBuffering && playbackError == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(color = GoldAccent)
                Text(
                    text = "در حال بارگذاری ویدئو...",
                    color = WarmWhite,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        if (playbackError != null) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = playbackError.orEmpty(),
                    color = WarmWhite,
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = {
                        playbackError = null
                        isBuffering = true
                        reloadKey++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تلاش مجدد", fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}
