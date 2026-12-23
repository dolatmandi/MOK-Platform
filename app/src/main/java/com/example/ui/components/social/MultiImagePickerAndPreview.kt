package com.example.ui.components.social

import com.example.ui.cms.MokText

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AlbumImageDraft
import com.example.data.model.AlbumUploadStatus
import com.example.data.model.DEFAULT_MAX_ALBUM_IMAGES
import com.example.ui.components.MediaUploadHandler
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private data class ReadMediaPayload(
    val fileName: String,
    val bytes: ByteArray,
    val mimeType: String
)

private suspend fun readUriBytes(context: Context, uri: Uri): ReadMediaPayload? = withContext(Dispatchers.IO) {
    try {
        val cr = context.contentResolver
        val mime = cr.getType(uri)?.lowercase() ?: "image/jpeg"
        if (!mime.startsWith("image/")) return@withContext null
        var fileName = "mok_album_${System.currentTimeMillis()}.jpg"
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) fileName = cursor.getString(idx) ?: fileName
            }
        }
        val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
        if (bytes.isEmpty()) null else ReadMediaPayload(fileName, bytes, mime)
    } catch (_: Exception) {
        null
    }
}

/**
 * Zero-permission multi-image picker & album manager using Android Photo Picker
 * (ActivityResultContracts.PickMultipleVisualMedia).
 *
 * Features:
 * - Simultaneous multi-selection up to maxItems (default 4).
 * - Ordered preview cards (۱..۴) with cover badge on index 0.
 * - Add more up to maxItems, remove, reorder (left/right), set as cover.
 * - Individual upload progress and per-image Retry without losing other images.
 * - Final AlbumCarousel preview toggle.
 */
@Composable
fun MultiImagePickerAndPreview(
    label: String,
    folder: String,
    drafts: List<AlbumImageDraft>,
    onDraftsChange: (List<AlbumImageDraft>) -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    maxItems: Int = DEFAULT_MAX_ALBUM_IMAGES,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "album_picker"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCarouselPreview by remember { mutableStateOf(false) }
    var noticeText by remember { mutableStateOf<String?>(null) }

    // Use a ref-like holder updated on every callback so parallel uploads never clobber sibling drafts
    val latestDrafts = remember { mutableStateOf(drafts) }
    latestDrafts.value = drafts

    fun updateDraft(localId: String, transform: (AlbumImageDraft) -> AlbumImageDraft) {
        val next = latestDrafts.value.map { if (it.localId == localId) transform(it) else it }
        latestDrafts.value = next
        onDraftsChange(next)
    }

    fun uploadSingleDraft(draft: AlbumImageDraft) {
        val handler = onUploadMedia ?: return
        val uriStr = draft.localUri
        if (uriStr.isBlank()) return
        updateDraft(draft.localId) {
            it.copy(status = AlbumUploadStatus.UPLOADING, progress = 0.2f, errorMessage = "")
        }
        scope.launch {
            val payload = readUriBytes(context, Uri.parse(uriStr))
            if (payload == null) {
                updateDraft(draft.localId) {
                    it.copy(
                        status = AlbumUploadStatus.FAILED,
                        progress = 0f,
                        errorMessage = "فایل تصویر خوانده نشد یا فرمت آن مجاز نیست."
                    )
                }
                return@launch
            }
            updateDraft(draft.localId) { it.copy(fileName = payload.fileName, mimeType = payload.mimeType, sizeBytes = payload.bytes.size.toLong(), progress = 0.5f) }
            handler(folder, payload.fileName, payload.bytes, payload.mimeType) { result ->
                result.onSuccess { remoteUrl ->
                    updateDraft(draft.localId) {
                        it.copy(
                            remoteUrl = remoteUrl,
                            progress = 1f,
                            status = AlbumUploadStatus.UPLOADED,
                            errorMessage = ""
                        )
                    }
                }.onFailure { err ->
                    updateDraft(draft.localId) {
                        it.copy(
                            progress = 0f,
                            status = AlbumUploadStatus.FAILED,
                            errorMessage = err.message ?: "خطا در بارگذاری تصویر"
                        )
                    }
                }
            }
        }
    }

    val remainingSlots = (maxItems - drafts.size).coerceAtLeast(0)
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = maxItems.coerceAtLeast(2))
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        if (onUploadMedia == null) {
            noticeText = "امکان آپلود مستقیم تصویر در این بخش فعال نیست."
            return@rememberLauncherForActivityResult
        }
        val accepted = uris.take(remainingSlots)
        if (uris.size > remainingSlots) {
            noticeText = "حداکثر ${toPersianDigits(maxItems.toString())} تصویر مجاز است؛ موارد اضافی نادیده گرفته شد."
        } else {
            noticeText = null
        }
        if (accepted.isEmpty()) return@rememberLauncherForActivityResult
        val newDrafts = accepted.map { uri ->
            AlbumImageDraft(
                localId = UUID.randomUUID().toString(),
                localUri = uri.toString(),
                status = AlbumUploadStatus.LOCAL_PENDING,
                progress = 0f
            )
        }
        val merged = (latestDrafts.value + newDrafts).take(maxItems)
        latestDrafts.value = merged
        onDraftsChange(merged)
        newDrafts.forEach(::uploadSingleDraft)
    }

    val uploadedUrls = remember(drafts) {
        drafts.filter { it.status == AlbumUploadStatus.UPLOADED && it.remoteUrl.isNotBlank() }
            .map { it.remoteUrl }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTagPrefix),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MokText(
                text = "$label (${toPersianDigits(drafts.size.toString())}/${toPersianDigits(maxItems.toString())})",
                style = MaterialTheme.typography.labelLarge,
                color = DeepGold,
                fontWeight = FontWeight.Medium
            )
            if (uploadedUrls.size > 1) {
                TextButton(
                    onClick = { showCarouselPreview = !showCarouselPreview },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    MokText(
                        text = if (showCarouselPreview) "بستن پیش‌نمایش" else "پیش‌نمایش آلبوم",
                        color = MokDeepNavy
                    )
                }
            }
        }

        if (showCarouselPreview && uploadedUrls.isNotEmpty()) {
            AlbumCarousel(
                imageUrls = uploadedUrls,
                contentDescription = label,
                aspectRatio = 16f / 10f,
                cornerRadius = 12.dp
            )
        }

        if (drafts.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                drafts.forEachIndexed { index, draft ->
                    val isCover = index == 0
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamBg,
                        border = BorderStroke(
                            width = if (isCover) 1.5.dp else 1.dp,
                            color = when (draft.status) {
                                AlbumUploadStatus.FAILED -> ErrorRed
                                AlbumUploadStatus.UPLOADED -> if (isCover) DeepGold else GoldHairline
                                else -> GoldAccent
                            }
                        ),
                        modifier = Modifier.width(136.dp)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                                    .background(MokMidnight)
                            ) {
                                AsyncImage(
                                    model = draft.displayModel,
                                    contentDescription = "تصویر ${toPersianDigits((index + 1).toString())}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                // Order badge
                                Surface(
                                    color = if (isCover) DeepGold else Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(bottomEnd = 10.dp),
                                    modifier = Modifier.align(Alignment.TopStart)
                                ) {
                                    MokText(
                                        text = if (isCover) "کاور • ۱" else toPersianDigits((index + 1).toString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmWhite,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                // Remove button (48.dp touch target)
                                IconButton(
                                    onClick = {
                                        onDraftsChange(drafts.filterNot { it.localId == draft.localId })
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .testTag("${testTagPrefix}_remove_$index")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.68f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "حذف تصویر",
                                            tint = WarmWhite,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                // Upload status overlay
                                when (draft.status) {
                                    AlbumUploadStatus.UPLOADING, AlbumUploadStatus.LOCAL_PENDING -> {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .background(Color.Black.copy(alpha = 0.45f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = GoldLight,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    AlbumUploadStatus.FAILED -> {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .background(ErrorRed.copy(alpha = 0.68f))
                                                .clickable { uploadSingleDraft(draft) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(Icons.Default.Refresh, contentDescription = "تلاش مجدد", tint = WarmWhite, modifier = Modifier.size(24.dp))
                                                MokText("تلاش مجدد", style = MaterialTheme.typography.labelSmall, color = WarmWhite)
                                            }
                                        }
                                    }
                                    AlbumUploadStatus.UPLOADED -> {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "آپلود شد",
                                            tint = SuccessGreen,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .size(18.dp)
                                        )
                                    }
                                }
                            }
                            // Reorder & cover controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    enabled = index > 0,
                                    onClick = {
                                        val m = drafts.toMutableList()
                                        val item = m.removeAt(index)
                                        m.add(index - 1, item)
                                        onDraftsChange(m)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "جابجایی به جلو",
                                        tint = if (index > 0) TextPrimary else TextSecondary.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    enabled = !isCover,
                                    onClick = {
                                        val m = drafts.toMutableList()
                                        val item = m.removeAt(index)
                                        m.add(0, item)
                                        onDraftsChange(m)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "انتخاب به عنوان کاور",
                                        tint = if (isCover) DeepGold else TextSecondary.copy(alpha = 0.55f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    enabled = index < drafts.lastIndex,
                                    onClick = {
                                        val m = drafts.toMutableList()
                                        val item = m.removeAt(index)
                                        m.add(index + 1, item)
                                        onDraftsChange(m)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "جابجایی به عقب",
                                        tint = if (index < drafts.lastIndex) TextPrimary else TextSecondary.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (draft.status == AlbumUploadStatus.FAILED && draft.errorMessage.isNotBlank()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(13.dp))
                                    MokText(
                                        text = draft.errorMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ErrorRed,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (remainingSlots > 0 && onUploadMedia != null) {
            OutlinedButton(
                onClick = {
                    pickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                border = BorderStroke(1.dp, DeepGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_add_btn")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = DeepGold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                MokText(
                    text = if (drafts.isEmpty()) {
                        "انتخاب تصاویر از گالری (حداکثر ${toPersianDigits(maxItems.toString())} تصویر)"
                    } else {
                        "افزودن تصویر (${toPersianDigits(remainingSlots.toString())} جای خالی)"
                    },
                    color = TextPrimary
                )
            }
        }

        noticeText?.let {
            MokText(it, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
        }
    }
}
