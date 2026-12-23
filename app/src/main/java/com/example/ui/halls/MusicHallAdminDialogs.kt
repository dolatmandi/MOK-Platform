package com.example.ui.halls

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite

@Composable
private fun lightFormColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = DeepGold,
    unfocusedBorderColor = GoldHairline,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = DeepGold,
    unfocusedLabelColor = TextSecondary
)

@Composable
fun MusicHallEditorDialog(
    initial: MusicHall = MusicHall(),
    isSubmitting: Boolean = false,
    onUploadMediaFile: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (MusicHall) -> Unit
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var isUploadingCover by remember { mutableStateOf(false) }
    var uploadNotice by remember { mutableStateOf<String?>(null) }
    var name by remember(initial.hallId) { mutableStateOf(initial.name) }
    var introTitle by remember(initial.hallId) { mutableStateOf(initial.introTitle) }
    var activityType by remember(initial.hallId) { mutableStateOf(initial.activityType.ifBlank { "اجرای زنده موسیقی" }) }
    var history by remember(initial.hallId) { mutableStateOf(initial.history) }
    var address by remember(initial.hallId) { mutableStateOf(initial.address) }
    var phone by remember(initial.hallId) { mutableStateOf(initial.phone) }
    var capacityText by remember(initial.hallId) { mutableStateOf(if (initial.capacity > 0) initial.capacity.toString() else "") }
    var genresText by remember(initial.hallId) { mutableStateOf(initial.musicGenres.joinToString("، ")) }
    var fullDescription by remember(initial.hallId) { mutableStateOf(initial.fullDescription) }
    var coverImageUrl by remember(initial.hallId) { mutableStateOf(initial.coverImageUrl) }
    var galleryText by remember(initial.hallId) { mutableStateOf(initial.galleryUrls.joinToString("\n")) }
    var galleryDrafts by remember(initial.hallId) {
        mutableStateOf(
            initial.galleryUrls.mapIndexed { idx, url ->
                com.example.data.model.AlbumImageDraft(
                    localId = "hall_gal_${idx}_${url.hashCode()}",
                    remoteUrl = url,
                    status = com.example.data.model.AlbumUploadStatus.UPLOADED,
                    progress = 1f
                )
            }
        )
    }
    var status by remember(initial.hallId) { mutableStateOf(initial.status.ifBlank { "OPEN" }) }
    var closedMessage by remember(initial.hallId) { mutableStateOf(initial.closedMessage) }
    var managerName by remember(initial.hallId) { mutableStateOf(initial.managerName) }
    var managerPhone by remember(initial.hallId) { mutableStateOf(initial.managerPhone) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val statusOptions = listOf(
        "OPEN" to "فعال و باز",
        "SCHEDULED" to "شمارش معکوس",
        "CLOSED" to "بسته",
        "ARCHIVED" to "آرشیو شده",
        "INACTIVE" to "غیرفعال"
    )
    val presetGenres = listOf("سنتی", "کلاسیک", "پاپ", "تلفیقی", "فولکلور", "کردی", "راک", "جز")

    MokSafeFormDialog(
        title = if (initial.hallId.isBlank()) "افزودن تالار جدید" else "ویرایش تالار",
        headerColor = MokDeepNavy,
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "music_hall_editor_dialog",
        footerContent = {
            MokFormActionFooter(
                submitLabel = if (initial.hallId.isBlank()) "ایجاد تالار" else "ذخیره تغییرات",
                accentColor = MokDeepNavy,
                isSubmitting = isSubmitting,
                onCancel = onDismiss,
                onSubmit = {
                    if (name.trim().length < 2) {
                        errorMsg = "نام تالار الزامی است."
                        return@MokFormActionFooter
                    }
                    errorMsg = null
                    val genres = genresText.split(",", "،").map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    val uploadedDraftUrls = galleryDrafts
                        .filter { it.status == com.example.data.model.AlbumUploadStatus.UPLOADED && it.remoteUrl.isNotBlank() }
                        .map { it.remoteUrl.trim() }
                    val gallery = (if (uploadedDraftUrls.isNotEmpty()) uploadedDraftUrls else galleryText.lines())
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            introTitle = introTitle.trim(),
                            activityType = activityType.trim(),
                            history = history.trim(),
                            address = address.trim(),
                            phone = phone.trim(),
                            capacity = normalizeDigitsToLatin(capacityText).toIntOrNull() ?: 0,
                            musicGenres = genres,
                            fullDescription = fullDescription.trim(),
                            coverImageUrl = coverImageUrl.trim(),
                            galleryUrls = gallery,
                            status = status,
                            closedMessage = closedMessage.trim(),
                            managerName = managerName.trim(),
                            managerPhone = managerPhone.trim()
                        )
                    )
                },
                submitTestTag = "music_hall_editor_save_btn"
            )
        }
    ) {
        val colors = lightFormColors()
        if (!errorMsg.isNullOrBlank()) {
            MokText(errorMsg.orEmpty(), color = ErrorRed, style = MaterialTheme.typography.bodySmall)
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; errorMsg = null },
            label = { MokText("نام تالار *") },
            singleLine = true,
            colors = colors,
            modifier = Modifier.fillMaxWidth().testTag("hall_name_input")
        )
        OutlinedTextField(
            value = introTitle,
            onValueChange = { introTitle = it },
            label = { MokText("عنوان معرفی") },
            singleLine = true,
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = activityType,
                onValueChange = { activityType = it },
                label = { MokText("نوع فعالیت") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.weight(1.3f)
            )
            OutlinedTextField(
                value = capacityText,
                onValueChange = { capacityText = it },
                label = { MokText("ظرفیت") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = colors,
                modifier = Modifier.weight(0.7f)
            )
        }
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { MokText("نشانی کامل") },
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { MokText("شماره تماس تالار") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        MokText("سبک‌های موسیقی", style = MaterialTheme.typography.labelMedium, color = DeepGold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val currentGenres = genresText.split(",", "،").map { it.trim() }.filter { it.isNotBlank() }
            presetGenres.forEach { g ->
                val selected = currentGenres.contains(g)
                FilterChip(
                    selected = selected,
                    onClick = {
                        val updated = if (selected) currentGenres - g else currentGenres + g
                        genresText = updated.joinToString("، ")
                    },
                    label = { MokText(g) },
                    leadingIcon = if (selected) ({ Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }) else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MokDeepNavy,
                        selectedLabelColor = GoldLight,
                        selectedLeadingIconColor = GoldLight
                    )
                )
            }
        }
        OutlinedTextField(
            value = genresText,
            onValueChange = { genresText = it },
            label = { MokText("سبک‌ها (جدا شده با ویرگول)") },
            singleLine = true,
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = history,
            onValueChange = { history = it },
            label = { MokText("تاریخچه تالار") },
            minLines = 2,
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = fullDescription,
            onValueChange = { fullDescription = it },
            label = { MokText("توضیحات کامل") },
            minLines = 3,
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri == null || onUploadMediaFile == null) return@rememberLauncherForActivityResult
            isUploadingCover = true
            uploadNotice = "در حال آپلود تصویر کاور..."
            scope.launch {
                val payload = withContext(Dispatchers.IO) {
                    try {
                        val cr = context.contentResolver
                        val mime = cr.getType(uri) ?: "image/jpeg"
                        var fname = "hall_cover_${System.currentTimeMillis()}.jpg"
                        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) {
                                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) fname = c.getString(idx) ?: fname
                            }
                        }
                        val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
                        Triple(fname, bytes, mime)
                    } catch (_: Exception) {
                        null
                    }
                }
                if (payload == null || payload.second.isEmpty()) {
                    isUploadingCover = false
                    uploadNotice = "خواندن فایل تصویر ناموفق بود."
                } else {
                    onUploadMediaFile("halls", payload.first, payload.second, payload.third) { url ->
                        isUploadingCover = false
                        if (url.isNotBlank()) {
                            coverImageUrl = url
                            uploadNotice = "تصویر کاور آپلود شد."
                        } else {
                            uploadNotice = "آپلود تصویر کاور ناموفق بود."
                        }
                    }
                }
            }
        }
        if (coverImageUrl.isNotBlank()) {
            AsyncImage(
                model = coverImageUrl,
                contentDescription = "پیش‌نمایش کاور تالار",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(MokMidnight, RoundedCornerShape(12.dp))
            )
        }
        if (onUploadMediaFile != null) {
            androidx.compose.material3.OutlinedButton(
                onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !isUploadingCover && !isSubmitting,
                border = BorderStroke(1.dp, DeepGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("hall_pick_cover_image_btn")
            ) {
                MokText(
                    text = if (isUploadingCover) "در حال آپلود کاور..." else "انتخاب و آپلود تصویر کاور تالار",
                    color = DeepGold
                )
            }
        }
        uploadNotice?.let {
            MokText(it, style = MaterialTheme.typography.bodySmall, color = DeepGold)
        }
        OutlinedTextField(
            value = coverImageUrl,
            onValueChange = { coverImageUrl = it },
            label = { MokText("نشانی تصویر کاور (URL یا پس از آپلود)") },
            singleLine = true,
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        val galleryUploadAdapter: com.example.ui.components.MediaUploadHandler? = onUploadMediaFile?.let { uploader ->
            { folder, fileName, bytes, mimeType, onResult ->
                uploader(folder, fileName, bytes, mimeType) { url ->
                    if (url.isNotBlank()) onResult(Result.success(url))
                    else onResult(Result.failure(IllegalStateException("آپلود تصویر ناموفق بود.")))
                }
            }
        }
        com.example.ui.components.social.MultiImagePickerAndPreview(
            label = "گالری تصاویر تالار",
            folder = "halls",
            drafts = galleryDrafts,
            onDraftsChange = { next ->
                galleryDrafts = next
                galleryText = next
                    .filter { it.status == com.example.data.model.AlbumUploadStatus.UPLOADED && it.remoteUrl.isNotBlank() }
                    .joinToString("\n") { it.remoteUrl }
            },
            onUploadMedia = galleryUploadAdapter,
            maxItems = com.example.data.model.DEFAULT_MAX_ALBUM_IMAGES,
            testTagPrefix = "hall_gallery_picker"
        )
        OutlinedTextField(
            value = galleryText,
            onValueChange = { galleryText = it },
            label = { MokText("یا نشانی‌های گالری (هر نشانی در یک خط)") },
            minLines = 2,
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        MokText("وضعیت تالار", style = MaterialTheme.typography.labelMedium, color = DeepGold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            statusOptions.forEach { (code, label) ->
                FilterChip(
                    selected = status.equals(code, true),
                    onClick = { status = code },
                    label = { MokText(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldAccent,
                        selectedLabelColor = MokMidnight
                    )
                )
            }
        }
        if (status.equals("CLOSED", true) || status.equals("SCHEDULED", true)) {
            OutlinedTextField(
                value = closedMessage,
                onValueChange = { closedMessage = it },
                label = { MokText("پیام وضعیت / زمان بسته‌بودن") },
                minLines = 2,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
        }
        HorizontalDivider(color = GoldHairline)
        MokText("اطلاعات مدیر / مسئول تالار", style = MaterialTheme.typography.labelMedium, color = DeepGold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = managerName,
                onValueChange = { managerName = it },
                label = { MokText("نام مدیر") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = managerPhone,
                onValueChange = { managerPhone = it },
                label = { MokText("شماره مدیر") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                colors = colors,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun MusicHallEventEditorDialog(
    hallId: String,
    initial: MusicHallEvent = MusicHallEvent(hallId = hallId),
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (MusicHallEvent) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var eventDate by remember { mutableStateOf(initial.eventDate.ifBlank { "2027-01-15" }) }
    var startTime by remember { mutableStateOf(initial.startTime.ifBlank { "20:00" }) }
    var endTime by remember { mutableStateOf(initial.endTime.ifBlank { "22:00" }) }
    var promoImageUrl by remember { mutableStateOf(initial.promoImageUrl) }
    var eventType by remember { mutableStateOf(initial.eventType.ifBlank { "اجرای زنده" }) }
    var status by remember { mutableStateOf(initial.status.ifBlank { "UPCOMING" }) }
    var err by remember { mutableStateOf<String?>(null) }

    MokSafeFormDialog(
        title = if (initial.eventId.isBlank()) "افزودن برنامه / رویداد آینده" else "ویرایش برنامه",
        headerColor = MokDeepNavy,
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "hall_event_editor_dialog",
        footerContent = {
            MokFormActionFooter(
                submitLabel = "ذخیره برنامه",
                accentColor = MokDeepNavy,
                isSubmitting = isSubmitting,
                onCancel = onDismiss,
                onSubmit = {
                    if (title.trim().length < 2) {
                        err = "عنوان برنامه الزامی است."
                        return@MokFormActionFooter
                    }
                    onSave(
                        initial.copy(
                            hallId = hallId,
                            title = title.trim(),
                            description = description.trim(),
                            eventDate = normalizeDigitsToLatin(eventDate.trim()),
                            startTime = normalizeDigitsToLatin(startTime.trim()),
                            endTime = normalizeDigitsToLatin(endTime.trim()),
                            promoImageUrl = promoImageUrl.trim(),
                            eventType = eventType.trim(),
                            status = status
                        )
                    )
                },
                submitTestTag = "hall_event_save_btn"
            )
        }
    ) {
        val colors = lightFormColors()
        if (!err.isNullOrBlank()) MokText(err.orEmpty(), color = ErrorRed, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = title, onValueChange = { title = it; err = null }, label = { MokText("عنوان برنامه *") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { MokText("تاریخ (YYYY-MM-DD)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { MokText("ساعت شروع") }, singleLine = true, colors = colors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { MokText("ساعت پایان") }, singleLine = true, colors = colors, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = eventType, onValueChange = { eventType = it }, label = { MokText("نوع برنامه") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = promoImageUrl, onValueChange = { promoImageUrl = it }, label = { MokText("پوستر برنامه (URL)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("UPCOMING" to "در پیش رو", "OPEN" to "باز", "LIVE" to "زنده", "DISABLED" to "غیرفعال", "ARCHIVED" to "آرشیو").forEach { (code, lbl) ->
                FilterChip(selected = status == code, onClick = { status = code }, label = { MokText(lbl) })
            }
        }
    }
}

@Composable
fun MusicHallVideoPublishDialog(
    hallId: String,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onPublish: (MusicHallVideo) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    MokSafeFormDialog(
        title = "انتشار ویدیو اختصاصی تالار",
        headerColor = MokDeepNavy,
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "hall_video_publish_dialog",
        footerContent = {
            MokFormActionFooter(
                submitLabel = "انتشار ویدیو",
                accentColor = GoldAccent,
                isSubmitting = isSubmitting,
                onCancel = onDismiss,
                onSubmit = {
                    if (title.trim().length < 2 || videoUrl.trim().isBlank()) {
                        err = "عنوان و نشانی ویدیو الزامی هستند."
                        return@MokFormActionFooter
                    }
                    onPublish(
                        MusicHallVideo(
                            hallId = hallId,
                            title = title.trim(),
                            description = description.trim(),
                            videoUrl = videoUrl.trim(),
                            coverUrl = coverUrl.trim(),
                            tags = tagsText.split(",", "،").map { it.trim() }.filter { it.isNotBlank() }
                        )
                    )
                },
                submitTestTag = "hall_video_publish_submit_btn"
            )
        }
    ) {
        val colors = lightFormColors()
        MokText(
            text = "این ویدیو فقط در کاتالوگ اختصاصی این تالار (mok/halls/$hallId) ثبت می‌شود و در بخش‌های دیگر نمایش داده نمی‌شود.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        if (!err.isNullOrBlank()) MokText(err.orEmpty(), color = ErrorRed, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = title, onValueChange = { title = it; err = null }, label = { MokText("عنوان ویدیو *") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it; err = null }, label = { MokText("نشانی ویدیو (MP4/HLS URL) *") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { MokText("تصویر کاور (URL)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { MokText("برچسب‌ها (جدا شده با ویرگول)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun MusicHallScheduleDialog(
    hallId: String,
    initial: MusicHallSchedule? = null,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (MusicHallSchedule) -> Unit
) {
    var openDate by remember { mutableStateOf(initial?.openDate.orEmpty().ifBlank { "2027-01-15" }) }
    var openTime by remember { mutableStateOf(initial?.openTime.orEmpty().ifBlank { "20:00" }) }
    var timezone by remember { mutableStateOf(initial?.timezone.orEmpty().ifBlank { "Asia/Tehran" }) }
    var preOpenMessage by remember { mutableStateOf(initial?.preOpenMessage.orEmpty()) }
    var destinationType by remember { mutableStateOf(initial?.destinationType.orEmpty().ifBlank { "MUSIC_PAGE" }) }
    var destinationId by remember { mutableStateOf(initial?.destinationId.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    MokSafeFormDialog(
        title = "زمان‌بندی و شمارش معکوس بازگشایی",
        headerColor = MokDeepNavy,
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "hall_schedule_dialog",
        footerContent = {
            MokFormActionFooter(
                submitLabel = "فعال‌سازی زمان‌بندی",
                accentColor = GoldAccent,
                isSubmitting = isSubmitting,
                onCancel = onDismiss,
                onSubmit = {
                    val d = normalizeDigitsToLatin(openDate.trim())
                    val t = normalizeDigitsToLatin(openTime.trim())
                    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(d) || !Regex("^\\d{2}:\\d{2}$").matches(t)) {
                        err = "فرمت تاریخ باید YYYY-MM-DD و ساعت HH:MM باشد."
                        return@MokFormActionFooter
                    }
                    onSave(
                        MusicHallSchedule(
                            scheduleId = initial?.scheduleId.orEmpty(),
                            hallId = hallId,
                            openDate = d,
                            openTime = t,
                            timezone = timezone.trim().ifBlank { "Asia/Tehran" },
                            preOpenMessage = preOpenMessage.trim(),
                            destinationType = destinationType,
                            destinationId = destinationId.trim()
                        )
                    )
                },
                submitTestTag = "hall_schedule_save_btn"
            )
        }
    ) {
        val colors = lightFormColors()
        if (!err.isNullOrBlank()) MokText(err.orEmpty(), color = ErrorRed, style = MaterialTheme.typography.bodySmall)
        MokText(
            text = "بازگشایی تالار صرفاً بر اساس ساعت سرور انجام می‌شود و با تغییر ساعت گوشی کاربر باز نخواهد شد.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = openDate, onValueChange = { openDate = it; err = null }, label = { MokText("تاریخ (YYYY-MM-DD)") }, singleLine = true, colors = colors, modifier = Modifier.weight(1.2f))
            OutlinedTextField(value = openTime, onValueChange = { openTime = it; err = null }, label = { MokText("ساعت (HH:MM)") }, singleLine = true, colors = colors, modifier = Modifier.weight(0.8f))
        }
        OutlinedTextField(value = timezone, onValueChange = { timezone = it }, label = { MokText("منطقه زمانی") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = preOpenMessage, onValueChange = { preOpenMessage = it }, label = { MokText("پیام پیش از بازگشایی") }, minLines = 2, colors = colors, modifier = Modifier.fillMaxWidth())
        MokText("مقصد پس از اتمام شمارش معکوس", style = MaterialTheme.typography.labelMedium, color = DeepGold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "LIVE" to "پخش زنده",
                "VIDEO" to "ویدیو",
                "MUSIC_PAGE" to "صفحه تالار",
                "EVENT_PAGE" to "صفحه رویداد"
            ).forEach { (code, lbl) ->
                FilterChip(selected = destinationType == code, onClick = { destinationType = code }, label = { MokText(lbl) })
            }
        }
        if (destinationType == "VIDEO" || destinationType == "EVENT_PAGE" || destinationType == "LIVE") {
            OutlinedTextField(value = destinationId, onValueChange = { destinationId = it }, label = { MokText("شناسه مقصد (اختیاری)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun MusicHallStartLiveDialog(
    hallName: String,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onStart: (title: String, commentsEnabled: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("پخش زنده $hallName") }
    var commentsEnabled by remember { mutableStateOf(true) }

    MokSafeFormDialog(
        title = "شروع پخش زنده (LIVE)",
        headerColor = Color(0xFFB31B2C),
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "hall_start_live_dialog",
        footerContent = {
            MokFormActionFooter(
                submitLabel = "شروع پخش زنده",
                accentColor = Color(0xFFB31B2C),
                isSubmitting = isSubmitting,
                onCancel = onDismiss,
                onSubmit = { onStart(title.trim().ifBlank { "پخش زنده $hallName" }, commentsEnabled) },
                submitTestTag = "hall_start_live_confirm_btn"
            )
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { MokText("عنوان پخش زنده") },
            singleLine = true,
            colors = lightFormColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MokText("فعال بودن دیدگاه‌های زنده", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Switch(
                checked = commentsEnabled,
                onCheckedChange = { commentsEnabled = it },
                colors = SwitchDefaults.colors(checkedThumbColor = GoldLight, checkedTrackColor = MokDeepNavy)
            )
        }
        MokText(
            text = "پس از تایید، دوربین و میکروفون شما فعال شده و تصویر زنده در صفحه تالار نمایش داده می‌شود.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicHallAnalyticsSheet(
    hallName: String,
    analytics: MusicHallAnalytics?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onDeleteComment: (String) -> Unit,
    onUnblockActor: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableStateOf("STATS") }
    var searchQuery by remember { mutableStateOf("") }

    com.example.ui.components.MokAdaptiveModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MokMidnight,
        contentColor = CreamBg,
        showDragHandle = false,
        maxHeightFraction = 0.90f
    ) { maxAllowed ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxAllowed)
        ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Analytics, contentDescription = null, tint = GoldLight)
                        MokText("آمار و مدیریت تعاملات • $hallName", style = MaterialTheme.typography.titleMedium, color = WarmWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "بستن", tint = CreamBg) }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "STATS" to "آمار",
                        "COMMENTS" to "دیدگاه‌ها",
                        "REPORTS" to "گزارش‌ها",
                        "BLOCKS" to "مسدودها",
                        "AUDIT" to "تاریخچه"
                    ).forEach { (id, lbl) ->
                        FilterChip(
                            selected = activeTab == id,
                            onClick = { activeTab = id },
                            label = { MokText(lbl) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldAccent,
                                selectedLabelColor = MokMidnight,
                                containerColor = MokRoyalNavy,
                                labelColor = CreamBg
                            )
                        )
                    }
                }
                HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))

                if (isLoading || analytics == null) {
                    Box(modifier = Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                        if (isLoading) CircularProgressIndicator(color = GoldLight)
                        else TextButton(onClick = onRefresh) { MokText("بارگذاری مجدد آمار", color = GoldLight) }
                    }
                } else {
                    when (activeTab) {
                        "STATS" -> LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatTile("بازدید تالار", analytics.hallViews.toString(), Modifier.weight(1f))
                                    StatTile("دنبال‌کنندگان", analytics.followersCount.toString(), Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatTile("لایک‌ها", analytics.likesCount.toString(), Modifier.weight(1f))
                                    StatTile("دیدگاه‌ها", analytics.commentsCount.toString(), Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatTile("اشتراک‌گذاری", analytics.sharesCount.toString(), Modifier.weight(1f))
                                    StatTile("اوج بیننده لایو", analytics.peakLiveViewers.toString(), Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatTile("ویدیوها", analytics.videosCount.toString(), Modifier.weight(1f))
                                    StatTile("پخش زنده‌ها", analytics.livesCount.toString(), Modifier.weight(1f))
                                }
                            }
                        }
                        "COMMENTS" -> Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { MokText("جستجو در دیدگاه‌ها...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val filtered = analytics.recentComments.filter {
                                searchQuery.isBlank() || it.body.contains(searchQuery, true) || it.authorName.contains(searchQuery, true)
                            }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(filtered, key = { it.commentId }) { c ->
                                    Surface(color = MokRoyalNavy, shape = RoundedCornerShape(12.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.ChatBubbleOutline, null, tint = GoldLight, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Column(Modifier.weight(1f)) {
                                                MokText(c.authorName, style = MaterialTheme.typography.labelMedium, color = GoldLight)
                                                MokText(c.body, style = MaterialTheme.typography.bodySmall, color = CreamBg)
                                            }
                                            IconButton(onClick = { onDeleteComment(c.commentId) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف دیدگاه", tint = ErrorRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        "REPORTS" -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (analytics.reports.isEmpty()) item { MokText("گزارش تخلف بازی وجود ندارد.", color = CreamBg.copy(alpha = 0.7f)) }
                            items(analytics.reports, key = { it.id }) { r ->
                                Surface(color = MokRoyalNavy, shape = RoundedCornerShape(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Flag, null, tint = GoldLight)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            MokText(r.reason, style = MaterialTheme.typography.labelMedium, color = GoldLight)
                                            MokText("${r.authorName}: ${r.commentExcerpt}", style = MaterialTheme.typography.bodySmall, color = CreamBg)
                                        }
                                    }
                                }
                            }
                        }
                        "BLOCKS" -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (analytics.blocks.isEmpty()) item { MokText("هیچ کاربری مسدود نشده است.", color = CreamBg.copy(alpha = 0.7f)) }
                            items(analytics.blocks, key = { it.id }) { b ->
                                Surface(color = MokRoyalNavy, shape = RoundedCornerShape(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Block, null, tint = ErrorRed)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            MokText(b.displayName.ifBlank { b.actorKey }, color = WarmWhite)
                                            if (b.reason.isNotBlank()) MokText(b.reason, style = MaterialTheme.typography.bodySmall, color = CreamBg.copy(alpha = 0.75f))
                                        }
                                        IconButton(onClick = { onUnblockActor(b.actorKey) }) {
                                            Icon(Icons.Default.LockOpen, contentDescription = "رفع مسدودیت", tint = SuccessGreen)
                                        }
                                    }
                                }
                            }
                        }
                        "AUDIT" -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (analytics.auditLogs.isEmpty()) item { MokText("تاریخچه‌ای ثبت نشده است.", color = CreamBg.copy(alpha = 0.7f)) }
                            items(analytics.auditLogs, key = { it.id }) { a ->
                                Surface(color = MokRoyalNavy, shape = RoundedCornerShape(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.History, null, tint = GoldLight)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            MokText("${a.action} • ${a.actorDisplayName}", style = MaterialTheme.typography.labelMedium, color = GoldLight)
                                            MokText(a.summary, style = MaterialTheme.typography.bodySmall, color = CreamBg)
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

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MokRoyalNavy,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MokText(value, style = MaterialTheme.typography.headlineSmall, color = GoldLight, fontWeight = FontWeight.Medium)
            MokText(label, style = MaterialTheme.typography.labelSmall, color = CreamBg.copy(alpha = 0.78f))
        }
    }
}
