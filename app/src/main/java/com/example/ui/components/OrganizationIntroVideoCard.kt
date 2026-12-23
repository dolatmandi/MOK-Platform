package com.example.ui.components

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.OrgIntroVideoCategory
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.UrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OrganizationIntroVideoCard(
    category: OrgIntroVideoCategory,
    videoUrl: String,
    coverUrl: String,
    accent: Color,
    isEditor: Boolean = false,
    onOpenInAppUrl: (title: String, url: String) -> Unit = { _, _ -> },
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onSaveVideoSlot: (newVideoUrl: String, newCoverUrl: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editableVideoUrl by remember(videoUrl) { mutableStateOf(videoUrl) }
    var editableCoverUrl by remember(coverUrl) { mutableStateOf(coverUrl) }
    var uploadStatus by remember { mutableStateOf("") }
    var activePlayerUrl by remember { mutableStateOf<String?>(null) }

    val cleanVideoUrl = videoUrl.trim()
    val cleanCoverUrl = coverUrl.trim()
    val hasPlayableVideo = cleanVideoUrl.isNotBlank() && UrlUtils.isSafeWebUrl(cleanVideoUrl)
    val hasCover = cleanCoverUrl.isNotBlank() && UrlUtils.isSafeWebUrl(cleanCoverUrl)

    fun readUriBytes(uri: Uri, defaultExt: String, defaultMime: String): Triple<String, ByteArray, String>? {
        val mime = context.contentResolver.getType(uri) ?: defaultMime
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty().ifBlank { "org_${category.key}_${System.currentTimeMillis()}.$defaultExt" }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        return Triple(name, bytes, mime)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { readUriBytes(uri, "mp4", "video/mp4") }
                if (loaded != null) {
                    val (fname, bytes, mime) = loaded
                    if (bytes.size > 50 * 1024 * 1024) {
                        uploadStatus = "حجم ویدیو نباید بیشتر از ۵۰ مگابایت باشد."
                    } else {
                        uploadStatus = "در حال بارگذاری ویدیو..."
                        onUploadMediaFile("org_intro_${category.key}", fname, bytes, mime) { uploadedUrl ->
                            if (uploadedUrl.isNotBlank()) {
                                editableVideoUrl = uploadedUrl
                                onSaveVideoSlot(uploadedUrl, editableCoverUrl.trim())
                                uploadStatus = "ویدیوی معرفی ${category.titleFa} با موفقیت بارگذاری و ثبت شد."
                            } else {
                                uploadStatus = "بارگذاری ویدیو ناموفق بود؛ لطفاً دوباره تلاش کنید."
                            }
                        }
                    }
                }
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { readUriBytes(uri, "jpg", "image/jpeg") }
                if (loaded != null) {
                    val (fname, bytes, mime) = loaded
                    if (bytes.size > 10 * 1024 * 1024) {
                        uploadStatus = "حجم تصویر کاور نباید بیشتر از ۱۰ مگابایت باشد."
                    } else {
                        uploadStatus = "در حال بارگذاری تصویر کاور..."
                        onUploadMediaFile("org_intro_${category.key}", fname, bytes, mime) { uploadedUrl ->
                            if (uploadedUrl.isNotBlank()) {
                                editableCoverUrl = uploadedUrl
                                onSaveVideoSlot(editableVideoUrl.trim(), uploadedUrl)
                                uploadStatus = "تصویر کاور ${category.titleFa} با موفقیت بارگذاری و ثبت شد."
                            } else {
                                uploadStatus = "بارگذاری تصویر کاور ناموفق بود؛ لطفاً دوباره تلاش کنید."
                            }
                        }
                    }
                }
            }
        }
    }

    val playAction: () -> Unit = {
        if (hasPlayableVideo) {
            val lower = cleanVideoUrl.lowercase()
            if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains("/object/public/")) {
                activePlayerUrl = cleanVideoUrl
            } else {
                onOpenInAppUrl("ویدیوی معرفی این تشکل - ${category.titleFa}", cleanVideoUrl)
            }
        }
    }

    val orgCardId = when (category) {
        OrgIntroVideoCategory.STUDENT_SCHOOL -> "org_intro_student"
        OrgIntroVideoCategory.UNIVERSITY -> "org_intro_university"
        OrgIntroVideoCategory.CIVIC -> "org_intro_civic"
        OrgIntroVideoCategory.MUSICIANS -> "org_intro_musicians"
    }

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_intro_video_card_${category.key}"),
        shape = RoundedCornerShape(16.dp),
        cardId = orgCardId,
        borderStroke = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = "ویدیوی معرفی این تشکل",
                            tint = accent,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(19.dp)
                        )
                    }
                    MokText(
                        text = "ویدیوی معرفی این تشکل",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("org_intro_video_title_${category.key}")
                    )
                }
                BetmoAccentBadge(text = category.titleFa, accentColor = accent)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MokMidnight, MokDeepNavy, LuxuryBlack)
                        )
                    )
                    .testTag("org_intro_video_stage_${category.key}"),
                contentAlignment = Alignment.Center
            ) {
                if (hasPlayableVideo) {
                    if (hasCover) {
                        AsyncImage(
                            model = cleanCoverUrl,
                            contentDescription = "تصویر کاور ویدیوی معرفی ${category.titleFa}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(LuxuryBlack.copy(alpha = 0.32f))
                        )
                    }
                    Surface(
                        onClick = playAction,
                        shape = CircleShape,
                        color = LuxuryBlack.copy(alpha = 0.82f),
                        border = BorderStroke(1.5.dp, GoldLight),
                        modifier = Modifier.testTag("org_intro_video_play_icon_${category.key}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = "پخش ویدیوی معرفی ${category.titleFa}",
                            tint = GoldLight,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(48.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("org_intro_video_empty_${category.key}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = WarmWhite.copy(alpha = 0.10f),
                            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = "جایگاه اختصاصی ویدیوی معرفی ${category.titleFa}",
                                tint = GoldLight,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(30.dp)
                            )
                        }
                        MokText(
                            text = "هنوز ویدیویی برای این تشکل بارگذاری نشده است",
                            style = MaterialTheme.typography.titleSmall,
                            color = WarmWhite,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Center
                        )
                        MokText(
                            text = "ویدیوی معرفی اختصاصی ${category.titleFa} پس از بارگذاری توسط مدیریت MOK در این بخش نمایش داده می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldLight.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (hasPlayableVideo) {
                LuxuryGoldButton(
                    onClick = playAction,
                    darkStyle = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("org_intro_video_play_btn_${category.key}")
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = LuxuryBlack)
                    Spacer(Modifier.width(8.dp))
                    MokText("پخش ویدیوی معرفی این تشکل", fontWeight = FontWeight.Normal)
                }
            }

            if (isEditor) {
                HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                MokText(
                    text = "مدیریت ویدیوی معرفی ${category.titleFa}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ClassicalNavy,
                    fontWeight = FontWeight.Normal
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { videoPicker.launch("video/*") },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("org_intro_video_upload_btn_${category.key}")
                    ) {
                        Icon(Icons.Default.VideoFile, contentDescription = null, tint = DarkBrown)
                        Spacer(Modifier.width(4.dp))
                        MokText(
                            text = if (hasPlayableVideo) "جایگزینی ویدیو" else "آپلود ویدیو",
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("org_intro_cover_upload_btn_${category.key}")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = DarkBrown)
                        Spacer(Modifier.width(4.dp))
                        MokText("آپلود کاور", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }
                OutlinedTextField(
                    value = editableVideoUrl,
                    onValueChange = { editableVideoUrl = it },
                    label = { MokText("نشانی ویدیوی معرفی (${category.titleFa})") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("org_intro_video_url_input_${category.key}")
                )
                OutlinedTextField(
                    value = editableCoverUrl,
                    onValueChange = { editableCoverUrl = it },
                    label = { MokText("نشانی تصویر کاور (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("org_intro_cover_url_input_${category.key}")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            onSaveVideoSlot(editableVideoUrl.trim(), editableCoverUrl.trim())
                            uploadStatus = "تغییرات ویدیوی معرفی ${category.titleFa} ذخیره شد."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("org_intro_video_save_btn_${category.key}")
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, tint = GoldLight)
                        Spacer(Modifier.width(6.dp))
                        MokText("ذخیره ویدیو", fontWeight = FontWeight.Normal)
                    }
                    if (cleanVideoUrl.isNotBlank() || cleanCoverUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                editableVideoUrl = ""
                                editableCoverUrl = ""
                                onSaveVideoSlot("", "")
                                uploadStatus = "ویدیوی معرفی ${category.titleFa} حذف شد."
                            },
                            border = BorderStroke(1.dp, ErrorRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("org_intro_video_delete_btn_${category.key}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف ویدیو", tint = ErrorRed)
                            Spacer(Modifier.width(4.dp))
                            MokText("حذف", fontWeight = FontWeight.Normal)
                        }
                    }
                }
                if (uploadStatus.isNotBlank()) {
                    MokText(
                        text = uploadStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade
                    )
                }
            }
        }
    }

    if (activePlayerUrl != null) {
        val playingUrl = activePlayerUrl!!
        Dialog(
            onDismissRequest = { activePlayerUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            com.example.ui.components.MokSafeDialogInsetsFrame(
                scrimAlpha = 0.50f,
                onDismissRequest = { activePlayerUrl = null }
            ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.2.dp, GoldLight)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText(
                            text = "ویدیوی معرفی این تشکل • ${category.titleFa}",
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { activePlayerUrl = null }) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پخش ویدیو", tint = WarmWhite)
                        }
                    }
                    InlineNativeVideoPlayer(
                        videoUrl = playingUrl,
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
}
