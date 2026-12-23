package com.example.ui.components.chat

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatPendingUploadTask
import com.example.data.model.ChatUploadConfig
import com.example.data.model.ChatUploadTaskStatus
import com.example.ui.components.buildAuthorizedMediaImageRequest
import com.example.util.JalaliCalendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatAttachmentPickerSheet(
    uploadConfig: ChatUploadConfig,
    palette: ChatPalette,
    onPickSingleImage: () -> Unit,
    onPickMultipleImages: () -> Unit,
    onPickVideo: () -> Unit,
    onPickDocument: () -> Unit,
    onAttachManualLink: () -> Unit,
    onDismiss: () -> Unit
) {
    com.example.ui.components.MokAdaptiveModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        maxHeightFraction = 0.85f
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .testTag("chat_attachment_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MokText(
                text = "ارسال پیوست و چندرسانه‌ای",
                style = MaterialTheme.typography.titleMedium,
                color = palette.headerContent,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = "حداکثر حجم مجاز: تصویر ${formatBubbleFileSize(uploadConfig.maxImageBytes)} • ویدئو ${formatBubbleFileSize(uploadConfig.maxVideoBytes)} • فایل ${formatBubbleFileSize(uploadConfig.maxFileBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.headerSubtext
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachmentOptionTile(
                    icon = Icons.Default.Image,
                    title = "تصویر",
                    tint = Color(0xFF2B7DE9),
                    palette = palette,
                    testTag = "sheet_pick_image_btn",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onPickSingleImage()
                    }
                )
                AttachmentOptionTile(
                    icon = Icons.Default.Collections,
                    title = "چند تصویر",
                    tint = Color(0xFF00897B),
                    palette = palette,
                    testTag = "sheet_pick_multi_images_btn",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onPickMultipleImages()
                    }
                )
                AttachmentOptionTile(
                    icon = Icons.Default.VideoLibrary,
                    title = "ویدئو",
                    tint = Color(0xFF8E24AA),
                    palette = palette,
                    testTag = "sheet_pick_video_btn",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onPickVideo()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachmentOptionTile(
                    icon = Icons.Default.AttachFile,
                    title = "فایل و سند",
                    tint = Color(0xFFE65100),
                    palette = palette,
                    testTag = "sheet_pick_file_btn",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onPickDocument()
                    }
                )
                AttachmentOptionTile(
                    icon = Icons.Default.Link,
                    title = "لینک / اثر",
                    tint = palette.accent,
                    palette = palette,
                    testTag = "sheet_pick_link_btn",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAttachManualLink()
                    }
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AttachmentOptionTile(
    icon: ImageVector,
    title: String,
    tint: Color,
    palette: ChatPalette,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = palette.composerFieldBg,
        border = BorderStroke(0.8.dp, palette.surfaceBorder),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            }
            MokText(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = palette.headerContent,
                fontWeight = FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ChatUploadQueuePanel(
    pendingTasks: List<ChatPendingUploadTask>,
    stagedAttachments: List<ChatAttachmentItem>,
    palette: ChatPalette,
    authToken: String = "",
    onCancelTask: (String) -> Unit,
    onRetryTask: (String) -> Unit,
    onRemoveStagedAttachment: (String) -> Unit,
    onPreviewStagedImage: (List<String>, Int) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        pendingTasks.forEach { task ->
            val pct = JalaliCalendar.toPersianDigits("${(task.progress * 100).toInt().coerceIn(0, 100)}٪")
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.composerFieldBg,
                border = BorderStroke(
                    0.8.dp,
                    if (task.status == ChatUploadTaskStatus.FAILED) palette.errorTint else palette.accent.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(
                        if (task.status == ChatUploadTaskStatus.FAILED) "chat_upload_task_error_${task.id}"
                        else "chat_upload_task_progress_${task.id}"
                    )
            ) {
                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText(
                            text = if (task.status == ChatUploadTaskStatus.FAILED) {
                                "خطا در «${task.fileName}»: ${task.errorMessage}"
                            } else {
                                "در حال ارسال «${task.fileName}» ($pct)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (task.status == ChatUploadTaskStatus.FAILED) palette.errorTint else palette.headerContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (task.status == ChatUploadTaskStatus.FAILED) {
                            TextButton(onClick = { onRetryTask(task.id) }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                MokText("تلاش مجدد", color = palette.accent)
                            }
                        }
                        IconButton(
                            onClick = { onCancelTask(task.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "لغو بارگذاری", tint = palette.errorTint, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (task.status == ChatUploadTaskStatus.UPLOADING) {
                        LinearProgressIndicator(
                            progress = { task.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.accent
                        )
                    }
                }
            }
        }

        if (stagedAttachments.isNotEmpty()) {
            val allUrls = stagedAttachments.map { it.localPreviewUri.ifBlank { it.url } }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.composerFieldBg,
                border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_staged_attachments_tray")
            ) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MokText(
                        text = "پیش‌نمایش تصاویر آماده ارسال (${JalaliCalendar.toPersianDigits(stagedAttachments.size.toString())} مورد)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Normal
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(stagedAttachments, key = { it.url }) { item ->
                            val idx = stagedAttachments.indexOf(item)
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onPreviewStagedImage(allUrls, idx) }
                            ) {
                                AsyncImage(
                                    model = buildAuthorizedMediaImageRequest(
                                        context,
                                        item.localPreviewUri.ifBlank { item.url },
                                        authToken
                                    ),
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                                Surface(
                                    onClick = { onRemoveStagedAttachment(item.url) },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "حذف از پیش‌نمایش",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
