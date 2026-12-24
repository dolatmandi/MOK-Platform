package com.example.ui.halls

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.cms.MokText
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full Live Halls 2.1 create/edit dialog reused in both the Halls screen manager mode
 * and the existing MOK Admin Panel.
 *
 * - Defaults newly created halls to INACTIVE (never falsely sets LIVE).
 * - Supports zero-permission Photo Picker cover upload via existing app media infrastructure.
 * - Shows actual server validation errors without closing the form.
 */
@Composable
fun AdminLiveHallsEditorDialog(
    initial: MusicHall = MusicHall(status = HallLifecycleState.INACTIVE.name),
    isSubmitting: Boolean,
    serverError: String? = null,
    onUploadMediaFile: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (MusicHall) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNewHall = initial.hallId.isBlank()

    var name by remember(initial.hallId, initial.name) { mutableStateOf(initial.name) }
    var eventType by remember(initial.hallId, initial.eventType) { mutableStateOf(initial.eventType.ifBlank { initial.activityType }) }
    var introTitle by remember(initial.hallId, initial.introTitle) { mutableStateOf(initial.introTitle) }
    var location by remember(initial.hallId, initial.location) { mutableStateOf(initial.location) }
    var address by remember(initial.hallId, initial.address) { mutableStateOf(initial.address) }
    var phone by remember(initial.hallId, initial.phone) { mutableStateOf(initial.phone) }
    var latText by remember(initial.hallId, initial.latitude) { mutableStateOf(initial.latitude?.toString().orEmpty()) }
    var lngText by remember(initial.hallId, initial.longitude) { mutableStateOf(initial.longitude?.toString().orEmpty()) }
    var eventDate by remember(initial.hallId, initial.eventDate) { mutableStateOf(initial.eventDate) }
    var startTime by remember(initial.hallId, initial.startTime) { mutableStateOf(initial.startTime) }
    var endTime by remember(initial.hallId, initial.endTime) { mutableStateOf(initial.endTime) }
    var performerName by remember(initial.hallId, initial.performerName) { mutableStateOf(initial.performerName) }
    var performerImageUrl by remember(initial.hallId, initial.performerImageUrl) { mutableStateOf(initial.performerImageUrl) }
    var coverImageUrl by remember(initial.hallId, initial.coverImageUrl) { mutableStateOf(initial.coverImageUrl) }
    var description by remember(initial.hallId, initial.fullDescription) { mutableStateOf(initial.fullDescription) }
    var selectedStatus by remember(initial.hallId, initial.status) {
        val initialWire = initial.status.uppercase()
        val allowed = setOf("INACTIVE", "OPEN", "SCHEDULED", "COUNTDOWN", "FINISHED", "CANCELLED")
        mutableStateOf(
            when {
                isNewHall -> if (initialWire in setOf("INACTIVE", "OPEN", "SCHEDULED")) initialWire else "INACTIVE"
                initialWire == "LIVE" -> "LIVE"
                initialWire in allowed -> initialWire
                else -> "INACTIVE"
            }
        )
    }
    var linksText by remember(initial.hallId, initial.externalLinks) {
        mutableStateOf(initial.externalLinks.joinToString("\n") { "${it.label}|${it.url}" })
    }
    var errorMsg by remember(initial.hallId) { mutableStateOf<String?>(null) }
    var isUploadingCover by remember { mutableStateOf(false) }
    var uploadNotice by remember { mutableStateOf<String?>(null) }

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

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
                        uploadNotice = "تصویر کاور با موفقیت بارگذاری شد."
                    } else {
                        uploadNotice = "آپلود تصویر کاور ناموفق بود؛ نشانی معتبر را می‌توانید دستی وارد کنید."
                    }
                }
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DeepGold,
        unfocusedBorderColor = GoldHairline,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = DeepGold,
        unfocusedLabelColor = TextSecondary
    )

    val displayedError = errorMsg?.takeIf { it.isNotBlank() } ?: serverError?.takeIf { it.isNotBlank() }

    MokSafeFormDialog(
        title = if (isNewHall) "افزودن تالار جدید" else "ویرایش اطلاعات تالار",
        headerColor = MokDeepNavy,
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting && !isUploadingCover,
        dialogTestTag = "admin_live_hall_editor_dialog",
        footerContent = {
            MokFormActionFooter(
                submitLabel = if (isNewHall) "ثبت تالار" else "ذخیره تغییرات",
                accentColor = MokDeepNavy,
                isSubmitting = isSubmitting || isUploadingCover,
                onCancel = onDismiss,
                onSubmit = {
                    val trimmedName = name.trim()
                    if (trimmedName.length < 2) {
                        errorMsg = "نام تالار حداقل باید ۲ کاراکتر باشد."
                        return@MokFormActionFooter
                    }
                    val trimmedCover = coverImageUrl.trim()
                    if (trimmedCover.isNotBlank() &&
                        !trimmedCover.startsWith("https://", ignoreCase = true) &&
                        !trimmedCover.startsWith("http://", ignoreCase = true) &&
                        !trimmedCover.startsWith("/")
                    ) {
                        errorMsg = "نشانی تصویر کاور باید با https:// یا http:// یا / شروع شود."
                        return@MokFormActionFooter
                    }
                    val parsedLinks = linksText.lines().mapNotNull { line ->
                        val trimmed = line.trim()
                        if (trimmed.isBlank()) return@mapNotNull null
                        val parts = trimmed.split("|", limit = 2)
                        val (lbl, url) = if (parts.size == 2) parts[0].trim() to parts[1].trim() else "لینک" to parts[0].trim()
                        if (url.startsWith("https://") || url.startsWith("http://")) HallExternalLink(lbl, url) else null
                    }
                    errorMsg = null
                    onSave(
                        initial.copy(
                            name = trimmedName,
                            eventType = eventType.trim(),
                            activityType = eventType.trim().ifBlank { initial.activityType },
                            introTitle = introTitle.trim(),
                            location = location.trim(),
                            address = address.trim(),
                            phone = phone.trim(),
                            latitude = latText.trim().toDoubleOrNull(),
                            longitude = lngText.trim().toDoubleOrNull(),
                            eventDate = eventDate.trim(),
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            performerName = performerName.trim(),
                            performerImageUrl = performerImageUrl.trim(),
                            coverImageUrl = trimmedCover,
                            fullDescription = description.trim(),
                            externalLinks = parsedLinks,
                            status = selectedStatus
                        )
                    )
                },
                submitTestTag = "admin_live_hall_save_btn"
            )
        }
    ) {
        if (!displayedError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ErrorRed.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("admin_hall_editor_error")
            ) {
                MokText(
                    displayedError,
                    color = ErrorRed,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Cover photo preview + Photo Picker upload
        if (coverImageUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF121418))
            ) {
                AsyncImage(
                    model = coverImageUrl,
                    contentDescription = "پیش‌نمایش کاور تالار",
                    contentScale = ContentScale.Crop,
                    colorFilter = if (selectedStatus == "LIVE") null else grayscaleFilter,
                    modifier = Modifier.matchParentSize()
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    MokText(
                        text = if (selectedStatus == "LIVE") "پخش زنده (رنگی)" else "غیرزنده (سیاه‌وسفید در نوار بالایی)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedStatus == "LIVE") LiveRingEmerald else WarmWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (onUploadMediaFile != null) {
            OutlinedButton(
                onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !isUploadingCover && !isSubmitting,
                border = BorderStroke(1.dp, DeepGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_hall_pick_cover_btn")
            ) {
                if (isUploadingCover) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = DeepGold)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                MokText(
                    if (isUploadingCover) "در حال بارگذاری تصویر..." else "انتخاب و آپلود تصویر کاور از گالری",
                    color = DeepGold
                )
            }
        }
        uploadNotice?.let {
            MokText(it, style = MaterialTheme.typography.bodySmall, color = DeepGold)
        }

        OutlinedTextField(
            value = coverImageUrl,
            onValueChange = { coverImageUrl = it; errorMsg = null },
            label = { MokText("نشانی تصویر کاور (URL یا پس از آپلود)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("admin_hall_cover_url_field")
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; errorMsg = null },
            label = { MokText("نام تالار *") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("admin_hall_name_field")
        )
        OutlinedTextField(
            value = eventType,
            onValueChange = { eventType = it },
            label = { MokText("نوع مراسم / برنامه (دلخواه)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("admin_hall_event_type_field")
        )
        OutlinedTextField(
            value = introTitle,
            onValueChange = { introTitle = it },
            label = { MokText("زیرعنوان معرفی") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { MokText("محدوده / شهر") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("admin_hall_location_field")
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { MokText("آدرس دقیق") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("admin_hall_address_field")
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { MokText("شماره تماس (اختیاری)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = latText,
                onValueChange = { latText = it },
                label = { MokText("عرض جغرافیایی") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lngText,
                onValueChange = { lngText = it },
                label = { MokText("طول جغرافیایی") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = eventDate,
            onValueChange = { eventDate = it },
            label = { MokText("تاریخ مراسم (مثال: 2026-12-30)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = startTime,
                onValueChange = { startTime = it },
                label = { MokText("ساعت شروع") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = endTime,
                onValueChange = { endTime = it },
                label = { MokText("ساعت پایان") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = performerName,
            onValueChange = { performerName = it },
            label = { MokText("نام هنرمند / مجری (اختیاری)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = performerImageUrl,
            onValueChange = { performerImageUrl = it },
            label = { MokText("لینک تصویر هنرمند (اختیاری)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { MokText("توضیحات تالار") },
            minLines = 2,
            maxLines = 4,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("admin_hall_description_field")
        )

        // Initial / Non-live status selector (LIVE can only start via authorized broadcast endpoint)
        MokText(
            text = if (isNewHall) "وضعیت اولیه (برای شروع لایو واقعی از دکمه «شروع پخش زنده» استفاده کنید):" else "وضعیت تالار:",
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
        val statusOptions = if (isNewHall) {
            listOf("INACTIVE" to "غیرفعال (پیش‌فرض)", "OPEN" to "فعال / آماده", "SCHEDULED" to "زمان‌بندی‌شده")
        } else if (selectedStatus == "LIVE") {
            listOf("LIVE" to "در حال پخش زنده")
        } else {
            listOf(
                "INACTIVE" to "غیرفعال",
                "OPEN" to "فعال / آماده",
                "SCHEDULED" to "زمان‌بندی‌شده",
                "COUNTDOWN" to "شمارش معکوس",
                "FINISHED" to "پایان‌یافته",
                "CANCELLED" to "لغوشده"
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            statusOptions.forEach { (code, label) ->
                val selected = selectedStatus == code
                FilterChip(
                    selected = selected,
                    onClick = { if (code != "LIVE") selectedStatus = code },
                    label = { MokText(label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (code == "LIVE") LiveRingEmerald else MokDeepNavy,
                        selectedLabelColor = WarmWhite
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_hall_status_chip_$code")
                )
            }
        }

        OutlinedTextField(
            value = linksText,
            onValueChange = { linksText = it },
            label = { MokText("لینک‌های خارجی (هر خط: عنوان|https://...)") },
            minLines = 2,
            maxLines = 4,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
