package com.example.ui.halls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.cms.MokText
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Full Live Halls 2.0 hall editor dialog inside the existing MOK Admin Panel.
 * Supports custom free-text event_type, performer info, coordinates, schedule window, and external links.
 */
@Composable
fun AdminLiveHallsEditorDialog(
    initial: MusicHall = MusicHall(),
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (MusicHall) -> Unit
) {
    var name by remember(initial.hallId) { mutableStateOf(initial.name) }
    var eventType by remember(initial.hallId) { mutableStateOf(initial.eventType.ifBlank { initial.activityType }) }
    var introTitle by remember(initial.hallId) { mutableStateOf(initial.introTitle) }
    var location by remember(initial.hallId) { mutableStateOf(initial.location) }
    var address by remember(initial.hallId) { mutableStateOf(initial.address) }
    var latText by remember(initial.hallId) { mutableStateOf(initial.latitude?.toString().orEmpty()) }
    var lngText by remember(initial.hallId) { mutableStateOf(initial.longitude?.toString().orEmpty()) }
    var eventDate by remember(initial.hallId) { mutableStateOf(initial.eventDate) }
    var startTime by remember(initial.hallId) { mutableStateOf(initial.startTime) }
    var endTime by remember(initial.hallId) { mutableStateOf(initial.endTime) }
    var performerName by remember(initial.hallId) { mutableStateOf(initial.performerName) }
    var performerImageUrl by remember(initial.hallId) { mutableStateOf(initial.performerImageUrl) }
    var coverImageUrl by remember(initial.hallId) { mutableStateOf(initial.coverImageUrl) }
    var description by remember(initial.hallId) { mutableStateOf(initial.fullDescription) }
    var linksText by remember(initial.hallId) {
        mutableStateOf(initial.externalLinks.joinToString("\n") { "${it.label}|${it.url}" })
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DeepGold,
        unfocusedBorderColor = GoldHairline,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = DeepGold,
        unfocusedLabelColor = TextSecondary
    )

    MokSafeFormDialog(
        title = if (initial.hallId.isBlank()) "ایجاد تالار زنده جدید" else "ویرایش تالار زنده",
        headerColor = MokDeepNavy,
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "admin_live_hall_editor_dialog",
        footerContent = {
            MokFormActionFooter(
                submitLabel = if (initial.hallId.isBlank()) "ایجاد تالار" else "ذخیره تغییرات",
                accentColor = MokDeepNavy,
                isSubmitting = isSubmitting,
                onCancel = onDismiss,
                onSubmit = {
                    if (name.trim().length < 2) {
                        errorMsg = "نام تالار حداقل باید ۲ کاراکتر باشد."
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
                            name = name.trim(),
                            eventType = eventType.trim(),
                            activityType = eventType.trim().ifBlank { initial.activityType },
                            introTitle = introTitle.trim(),
                            location = location.trim(),
                            address = address.trim(),
                            latitude = latText.trim().toDoubleOrNull(),
                            longitude = lngText.trim().toDoubleOrNull(),
                            eventDate = eventDate.trim(),
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            performerName = performerName.trim(),
                            performerImageUrl = performerImageUrl.trim(),
                            coverImageUrl = coverImageUrl.trim(),
                            fullDescription = description.trim(),
                            externalLinks = parsedLinks,
                            status = initial.status.ifBlank { "OPEN" }
                        )
                    )
                },
                submitTestTag = "admin_live_hall_save_btn"
            )
        }
    ) {
        if (!errorMsg.isNullOrBlank()) {
            MokText(errorMsg.orEmpty(), color = ErrorRed, style = MaterialTheme.typography.bodySmall)
        }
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
            label = { MokText("نام مکان / شهر") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { MokText("آدرس دقیق") },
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
            label = { MokText("تاریخ (مثال: 2026-12-30)") },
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
            label = { MokText("نام هنرمند / مجری") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = performerImageUrl,
            onValueChange = { performerImageUrl = it },
            label = { MokText("لینک تصویر هنرمند") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = coverImageUrl,
            onValueChange = { coverImageUrl = it },
            label = { MokText("لینک تصویر کاور تالار") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { MokText("توضیحات") },
            minLines = 2,
            maxLines = 4,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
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
