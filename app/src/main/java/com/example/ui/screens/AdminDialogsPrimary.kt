package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.Workshop
import com.example.ui.theme.NavyBlue
import com.example.util.UrlUtils
import java.io.File

@Composable
fun CategoryEditDialog(
    initial: CategoryNode?,
    onDismiss: () -> Unit,
    onSave: (CategoryNode) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var parentId by remember { mutableStateOf(initial?.parentId ?: "") }
    var sectionType by remember { mutableStateOf(initial?.sectionType ?: "CUSTOM") }
    var slug by remember { mutableStateOf(initial?.slug ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 10L).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    val types = listOf("MAIN_MENU", "HOME_INSTRUMENT", "COMMUNITY_GROUP", "ARC_MUSIC", "CUSTOM")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن دسته‌بندی / منو" else "ویرایش دسته‌بندی", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentId, onValueChange = { parentId = it }, label = { Text("شناسه والد (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("نوع بخش:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    types.take(3).forEach { t ->
                        FilterChip(selected = sectionType == t, onClick = { sectionType = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    types.drop(3).forEach { t ->
                        FilterChip(selected = sectionType == t, onClick = { sectionType = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("اسلاگ انگلیسی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("لینک تصویر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { Text("ترتیب نمایش") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("فعال و قابل نمایش")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        CategoryNode(
                            id = initial?.id ?: "",
                            parentId = parentId,
                            sectionType = sectionType,
                            title = title,
                            slug = slug,
                            description = description,
                            imageUrl = imageUrl,
                            sortOrder = sortOrderText.toLongOrNull() ?: 0L,
                            active = active
                        )
                    )
                    onDismiss()
                }
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun PageEditDialog(
    initial: CmsPage?,
    categories: List<CategoryNode>,
    onDismiss: () -> Unit,
    onSave: (CmsPage) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: (categories.firstOrNull()?.id ?: "menu_home")) }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var coverImage by remember { mutableStateOf(initial?.coverImage ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: "PUBLISHED") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ایجاد صفحه جدید" else "ویرایش صفحه", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان صفحه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = categoryId, onValueChange = { categoryId = it }, label = { Text("شناسه بخش یا دسته مرتبط (مثلاً arc_about یا program_talent)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("متن و محتوای صفحه") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = coverImage, onValueChange = { coverImage = it }, label = { Text("لینک تصویر شاخص") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { Text("ترتیب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PUBLISHED", "DRAFT", "DISABLED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank() && categoryId.isNotBlank()) {
                    onSave(
                        CmsPage(
                            id = initial?.id ?: "",
                            categoryId = categoryId,
                            title = title,
                            content = content,
                            coverImage = coverImage,
                            status = status,
                            sortOrder = sortOrderText.toLongOrNull() ?: 0L
                        )
                    )
                    onDismiss()
                }
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

private fun savePickedMediaBytesLocally(
    context: Context,
    mediaId: String,
    kind: String,
    uri: Uri,
    defaultMime: String,
    defaultExt: String
): Triple<ByteArray, String, String>? = runCatching {
    val mime = context.contentResolver.getType(uri) ?: defaultMime
    val ext = when {
        mime.contains("png", true) -> "png"
        mime.contains("webp", true) -> "webp"
        mime.contains("mp4", true) -> "mp4"
        mime.contains("webm", true) -> "webm"
        else -> defaultExt
    }
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
    if (bytes.isEmpty() || bytes.size > 25 * 1024 * 1024) return@runCatching null
    val dir = File(context.filesDir, "media_assets").apply { mkdirs() }
    val outFile = File(dir, "${mediaId}_${kind}_${System.currentTimeMillis()}.$ext")
    outFile.writeBytes(bytes)
    Triple(bytes, mime, outFile.toURI().toString())
}.getOrNull()

@Composable
fun MediaEditDialog(
    initial: MediaItem?,
    onDismiss: () -> Unit,
    onUploadAssetBytes: ((
        mediaId: String,
        assetKind: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        localFallbackUrl: String,
        onUploaded: (String) -> Unit
    ) -> Unit)? = null,
    onSave: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val resolvedId = remember(initial?.id) {
        initial?.id?.takeIf { it.isNotBlank() } ?: "vid_${System.currentTimeMillis()}"
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var sourceUrl by remember { mutableStateOf(initial?.sourceUrl ?: "") }
    var thumbnailUrl by remember { mutableStateOf(initial?.thumbnailUrl ?: "") }
    var duration by remember { mutableStateOf(initial?.duration ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId?.ifBlank { "menu_barg_rizan" } ?: "menu_barg_rizan") }
    var sourceSection by remember { mutableStateOf(initial?.sourceSection?.ifBlank { "ویدئو" } ?: "ویدئو") }
    var mediaType by remember {
        mutableStateOf(
            initial?.mediaType?.takeIf { it.isNotBlank() }
                ?: if (sourceSection == "تصویر") "IMAGE" else "VIDEO"
        )
    }
    var instrumentTag by remember { mutableStateOf(initial?.instrumentTag ?: "") }
    var genreTag by remember { mutableStateOf(initial?.genreTag ?: "") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }
    var approved by remember { mutableStateOf(initial?.approved ?: true) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var uploadStatusText by remember { mutableStateOf<String?>(null) }
    val mediaTypes = listOf("VIDEO", "APARAT", "AUDIO", "IMAGE", "BANNER")

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = savePickedMediaBytesLocally(context, resolvedId, "cover", uri, "image/jpeg", "jpg")
            if (saved == null) {
                uploadStatusText = "خطا در خواندن تصویر کاور (حداکثر ۲۵ مگابایت)."
            } else {
                val (bytes, mime, fallbackUrl) = saved
                thumbnailUrl = fallbackUrl
                if (onUploadAssetBytes != null) {
                    uploadStatusText = "در حال بارگذاری تصویر کاور..."
                    onUploadAssetBytes(resolvedId, "cover", "cover_${resolvedId}.jpg", bytes, mime, fallbackUrl) { url ->
                        thumbnailUrl = url
                        uploadStatusText = "تصویر کاور ثبت شد."
                    }
                } else {
                    uploadStatusText = "تصویر کاور انتخاب شد."
                }
            }
        }
    }

    val videoFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = savePickedMediaBytesLocally(context, resolvedId, "video", uri, "video/mp4", "mp4")
            if (saved == null) {
                uploadStatusText = "خطا در خواندن فایل ویدئو (حداکثر ۲۵ مگابایت)."
            } else {
                val (bytes, mime, fallbackUrl) = saved
                sourceUrl = fallbackUrl
                mediaType = "VIDEO"
                if (onUploadAssetBytes != null) {
                    uploadStatusText = "در حال بارگذاری فایل ویدئو..."
                    onUploadAssetBytes(resolvedId, "video", "video_${resolvedId}.mp4", bytes, mime, fallbackUrl) { url ->
                        sourceUrl = url
                        uploadStatusText = "فایل ویدئو با موفقیت ثبت شد."
                    }
                } else {
                    uploadStatusText = "فایل ویدئو انتخاب شد."
                }
            }
        }
    }

    val isBtmoIntro = categoryId.equals("about_btmo_intro", ignoreCase = true) ||
        sourceSection.equals("BTMO_INTRO", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن ویدئو / رسانه" else "ویرایش ویدئو / رسانه", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("مقصد نمایش:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = !isBtmoIntro,
                        onClick = {
                            categoryId = "menu_barg_rizan"
                            if (sourceSection.equals("BTMO_INTRO", true)) sourceSection = "ویدئو"
                        },
                        label = { Text("آرشیو برگ‌ریزان", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("media_target_barg_rizan_chip")
                    )
                    FilterChip(
                        selected = isBtmoIntro,
                        onClick = {
                            categoryId = "about_btmo_intro"
                            sourceSection = "BTMO_INTRO"
                        },
                        label = { Text("ویدئوی معرفی BTMO", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("media_target_btmo_intro_chip")
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان ویدئو / اثر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("media_edit_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات کوتاه") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("media_edit_desc_input")
                )
                Text("نوع رسانه:", style = MaterialTheme.typography.labelMedium)
                mediaTypes.chunked(3).forEach { rowTypes ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        rowTypes.forEach { mt ->
                            FilterChip(
                                selected = mediaType == mt,
                                onClick = { mediaType = mt },
                                label = { Text(mt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("لینک ویدئو / آپارات یا فایل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("media_edit_source_input")
                )
                OutlinedButton(
                    onClick = { videoFilePicker.launch("video/*") },
                    modifier = Modifier.fillMaxWidth().testTag("media_pick_video_btn")
                ) {
                    Text("انتخاب فایل ویدئو از دستگاه")
                }
                OutlinedTextField(
                    value = thumbnailUrl,
                    onValueChange = { thumbnailUrl = it },
                    label = { Text("لینک تصویر کاور") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("media_edit_cover_input")
                )
                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().testTag("media_pick_cover_btn")
                ) {
                    Text("انتخاب تصویر کاور از گالری")
                }
                if (uploadStatusText != null) {
                    Text(uploadStatusText!!, style = MaterialTheme.typography.bodySmall, color = NavyBlue)
                }
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("مدت زمان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instrumentTag, onValueChange = { instrumentTag = it }, label = { Text("برچسب ساز") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = genreTag, onValueChange = { genreTag = it }, label = { Text("برچسب سبک") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { Text("ترتیب نمایش") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("media_edit_order_input"))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = approved, onCheckedChange = { approved = it })
                    Text("تأییدشده برای انتشار عمومی در برگ‌ریزان / BTMO")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("اثر منتخب (Featured)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("فعال و قابل نمایش")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            MediaItem(
                                id = initial?.id?.ifBlank { resolvedId } ?: resolvedId,
                                title = title.trim(),
                                description = description.trim(),
                                mediaType = mediaType.ifBlank {
                                    if (sourceSection == "تصویر") "IMAGE" else "VIDEO"
                                },
                                sourceUrl = sourceUrl.trim(),
                                embedUrl = if (mediaType == "APARAT") UrlUtils.toAparatEmbedUrl(sourceUrl) else sourceUrl.trim(),
                                thumbnailUrl = thumbnailUrl.trim(),
                                duration = duration.trim(),
                                categoryId = categoryId.trim(),
                                sourceSection = sourceSection.trim(),
                                instrumentTag = instrumentTag.trim(),
                                genreTag = genreTag.trim(),
                                viewCount = initial?.viewCount ?: 0L,
                                approved = approved,
                                featured = featured,
                                active = active,
                                sortOrder = sortOrderText.toLongOrNull() ?: 1L
                            )
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("media_edit_save_btn")
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun EventEditDialog(
    initial: MusicEvent?,
    onDismiss: () -> Unit,
    onSave: (MusicEvent) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var dateText by remember { mutableStateOf(initial?.dateText ?: "") }
    var timeText by remember { mutableStateOf(initial?.timeText ?: "") }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var artistsSummary by remember { mutableStateOf(initial?.artistsSummary ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var registrationLink by remember { mutableStateOf(initial?.registrationLink ?: "") }
    var videoLink by remember { mutableStateOf(initial?.videoLink ?: "") }
    var participantFormHint by remember { mutableStateOf(initial?.participantFormHint ?: "") }
    var spectatorFormHint by remember { mutableStateOf(initial?.spectatorFormHint ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var active by remember { mutableStateOf((initial?.status ?: "ACTIVE") == "ACTIVE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن رویداد موسیقی" else "ویرایش رویداد", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان رویداد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text("ساعت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("مکان برگزاری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = artistsSummary, onValueChange = { artistsSummary = it }, label = { Text("تشکل‌ها و گروه‌های همکار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = participantFormHint, onValueChange = { participantFormHint = it }, label = { Text("راهنمای فرم شرکت‌کننده (نوازنده/گروه)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = spectatorFormHint, onValueChange = { spectatorFormHint = it }, label = { Text("راهنمای فرم تماشاگر") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("لینک تصویر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { Text("لینک ثبت‌نام خارجی (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = videoLink, onValueChange = { videoLink = it }, label = { Text("لینک ویدئو آپارات") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("فعال")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        MusicEvent(
                            id = initial?.id ?: "",
                            title = title,
                            description = description,
                            location = location,
                            dateText = dateText,
                            timeText = timeText,
                            artistsSummary = artistsSummary,
                            imageUrl = imageUrl,
                            registrationLink = registrationLink,
                            videoLink = videoLink,
                            participantFormHint = participantFormHint,
                            spectatorFormHint = spectatorFormHint,
                            status = if (active) "ACTIVE" else "INACTIVE"
                        )
                    )
                    onDismiss()
                }
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun WorkshopEditDialog(
    initial: Workshop?,
    onDismiss: () -> Unit,
    onSave: (Workshop) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var instructor by remember { mutableStateOf(initial?.instructor ?: "") }
    var free by remember { mutableStateOf(initial?.free ?: true) }
    var priceText by remember { mutableStateOf(initial?.priceText ?: "") }
    var dateText by remember { mutableStateOf(initial?.dateText ?: "") }
    var timeText by remember { mutableStateOf(initial?.timeText ?: "") }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var conditions by remember { mutableStateOf(initial?.conditions ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var registrationLink by remember { mutableStateOf(initial?.registrationLink ?: "") }
    var linkedEventId by remember { mutableStateOf(initial?.linkedEventId ?: "") }
    var capacity by remember { mutableStateOf(initial?.capacity ?: "") }
    var categoryKey by remember { mutableStateOf(initial?.categoryKey ?: "general") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن کارگاه" else "ویرایش کارگاه", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان کارگاه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("نام مدرس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = free, onCheckedChange = { free = it })
                    Text("کارگاه رایگان است")
                }
                if (!free) {
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("هزینه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text("ساعت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("محل برگزاری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("ظرفیت پذیرش (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = categoryKey, onValueChange = { categoryKey = it }, label = { Text("دسته / کلید بخش (مثلاً arc_training)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = linkedEventId, onValueChange = { linkedEventId = it }, label = { Text("شناسه رویداد مرتبط (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { Text("شرایط شرکت") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("لینک تصویر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { Text("لینک ثبت‌نام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("فعال")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        Workshop(
                            id = initial?.id ?: "",
                            title = title,
                            instructor = instructor,
                            free = free,
                            priceText = if (free) "رایگان" else priceText,
                            dateText = dateText,
                            timeText = timeText,
                            location = location,
                            conditions = conditions,
                            description = description,
                            imageUrl = imageUrl,
                            registrationLink = registrationLink,
                            linkedEventId = linkedEventId.trim(),
                            capacity = capacity.trim(),
                            categoryKey = categoryKey.trim().ifBlank { "general" },
                            active = active
                        )
                    )
                    onDismiss()
                }
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
