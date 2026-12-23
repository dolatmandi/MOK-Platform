package com.example.ui.components.socialevents

import com.example.ui.cms.MokText

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MusicEvent
import com.example.data.model.SocialEventUpsertRequest
import com.example.util.JalaliCalendar
import com.example.util.ServerClock

@Composable
fun SocialEventEditorDialog(
    initialEvent: MusicEvent? = null,
    defaultOrganizer: String = "",
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (SocialEventUpsertRequest) -> Unit
) {
    val baseMs = remember(initialEvent) {
        initialEvent?.startEpochMs?.takeIf { it > 0L } ?: (ServerClock.nowMs() + 24L * 60L * 60L * 1000L)
    }
    val startParts = remember(baseMs, initialEvent) {
        JalaliCalendar.epochMsToJalaliParts(baseMs, initialEvent?.timezoneId?.ifBlank { "Asia/Tehran" } ?: "Asia/Tehran")
    }

    var title by remember(initialEvent) { mutableStateOf(initialEvent?.title.orEmpty()) }
    var description by remember(initialEvent) { mutableStateOf(initialEvent?.description.orEmpty()) }
    var imageUrl by remember(initialEvent) { mutableStateOf(initialEvent?.imageUrl.orEmpty()) }
    var location by remember(initialEvent) { mutableStateOf(initialEvent?.location.orEmpty()) }
    var registrationLink by remember(initialEvent) { mutableStateOf(initialEvent?.registrationLink.orEmpty()) }
    var organizer by remember(initialEvent) { mutableStateOf(initialEvent?.organizer?.ifBlank { defaultOrganizer } ?: defaultOrganizer) }
    var maxCapacityText by remember(initialEvent) {
        mutableStateOf(if ((initialEvent?.maxCapacity ?: 0) > 0) initialEvent!!.maxCapacity.toString() else "")
    }
    var timezoneId by remember(initialEvent) { mutableStateOf(initialEvent?.timezoneId?.ifBlank { "Asia/Tehran" } ?: "Asia/Tehran") }

    var startYear by remember(startParts) { mutableStateOf(startParts.year.toString()) }
    var startMonth by remember(startParts) { mutableStateOf(startParts.month.toString()) }
    var startDay by remember(startParts) { mutableStateOf(startParts.day.toString()) }
    var startHour by remember(startParts) { mutableStateOf(startParts.hour.toString().padStart(2, '0')) }
    var startMinute by remember(startParts) { mutableStateOf(startParts.minute.toString().padStart(2, '0')) }

    var hasDeadline by remember(initialEvent) { mutableStateOf((initialEvent?.registrationDeadlineEpochMs ?: 0L) > 0L) }
    val deadlineParts = remember(initialEvent, baseMs) {
        val dlMs = initialEvent?.registrationDeadlineEpochMs?.takeIf { it > 0L } ?: (baseMs - 2L * 60L * 60L * 1000L)
        JalaliCalendar.epochMsToJalaliParts(dlMs, timezoneId)
    }
    var dlYear by remember(deadlineParts) { mutableStateOf(deadlineParts.year.toString()) }
    var dlMonth by remember(deadlineParts) { mutableStateOf(deadlineParts.month.toString()) }
    var dlDay by remember(deadlineParts) { mutableStateOf(deadlineParts.day.toString()) }
    var dlHour by remember(deadlineParts) { mutableStateOf(deadlineParts.hour.toString().padStart(2, '0')) }

    var membersOnly by remember(initialEvent) { mutableStateOf(initialEvent?.membersOnly ?: false) }
    var showCountdown by remember { mutableStateOf(true) }
    var notifyRegistrants by remember { mutableStateOf(true) }
    var formError by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            MokText(
                text = if (initialEvent == null) "ایجاد رویداد اجتماعی جدید" else "ویرایش رویداد اجتماعی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; formError = "" },
                    label = { MokText("عنوان رویداد *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("event_editor_title")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { MokText("توضیحات رویداد") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("event_editor_description")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { MokText("محل برگزاری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("event_editor_location")
                )
                OutlinedTextField(
                    value = organizer,
                    onValueChange = { organizer = it },
                    label = { MokText("نام برگزارکننده") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = registrationLink,
                    onValueChange = { registrationLink = it },
                    label = { MokText("لینک شرکت یا اطلاعات ثبت‌نام") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { MokText("نشانی تصویر رویداد (HTTPS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = maxCapacityText,
                    onValueChange = { maxCapacityText = it.filter(Char::isDigit) },
                    label = { MokText("ظرفیت شرکت‌کنندگان (۰ = نامحدود)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("event_editor_capacity")
                )

                MokText("تاریخ و ساعت برگزاری (شمسی)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Normal)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startYear,
                        onValueChange = { startYear = it.filter(Char::isDigit).take(4) },
                        label = { MokText("سال") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = startMonth,
                        onValueChange = { startMonth = it.filter(Char::isDigit).take(2) },
                        label = { MokText("ماه") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startDay,
                        onValueChange = { startDay = it.filter(Char::isDigit).take(2) },
                        label = { MokText("روز") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                        label = { MokText("ساعت") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startMinute,
                        onValueChange = { startMinute = it.filter(Char::isDigit).take(2) },
                        label = { MokText("دقیقه") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JalaliCalendar.supportedTimeZones.forEach { (id, label) ->
                        FilterChip(
                            selected = timezoneId == id,
                            onClick = { timezoneId = id },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { MokText(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText("تعیین مهلت پایان ثبت‌نام", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = hasDeadline, onCheckedChange = { hasDeadline = it })
                }
                if (hasDeadline) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = dlYear,
                            onValueChange = { dlYear = it.filter(Char::isDigit).take(4) },
                            label = { MokText("سال") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = dlMonth,
                            onValueChange = { dlMonth = it.filter(Char::isDigit).take(2) },
                            label = { MokText("ماه") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dlDay,
                            onValueChange = { dlDay = it.filter(Char::isDigit).take(2) },
                            label = { MokText("روز") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dlHour,
                            onValueChange = { dlHour = it.filter(Char::isDigit).take(2) },
                            label = { MokText("ساعت") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText("محدود به اعضای همین مجموعه", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = membersOnly,
                        onCheckedChange = { membersOnly = it },
                        modifier = Modifier.testTag("event_editor_members_only")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText("نمایش شمارنده معکوس خودکار", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = showCountdown, onCheckedChange = { showCountdown = it })
                }
                if (initialEvent != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText("ارسال اعلان تغییر به ثبت‌نام‌شدگان", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = notifyRegistrants, onCheckedChange = { notifyRegistrants = it })
                    }
                }

                if (formError.isNotBlank()) {
                    MokText(
                        text = formError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("event_editor_submit"),
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isBlank()) {
                        formError = "لطفاً عنوان رویداد را وارد کنید."
                        return@Button
                    }
                    val jy = startYear.toIntOrNull() ?: 0
                    val jm = startMonth.toIntOrNull() ?: 0
                    val jd = startDay.toIntOrNull() ?: 0
                    val hh = (startHour.toIntOrNull() ?: 18).coerceIn(0, 23)
                    val mm = (startMinute.toIntOrNull() ?: 0).coerceIn(0, 59)
                    if (jy < 1390 || jm !in 1..12 || jd !in 1..JalaliCalendar.daysInJalaliMonth(jy, jm)) {
                        formError = "تاریخ شروع رویداد معتبر نیست."
                        return@Button
                    }
                    val startEpochMs = JalaliCalendar.jalaliDateTimeToEpochMs(jy, jm, jd, hh, mm, timezoneId)
                    val deadlineMs = if (hasDeadline) {
                        val dy = dlYear.toIntOrNull() ?: jy
                        val dm = (dlMonth.toIntOrNull() ?: jm).coerceIn(1, 12)
                        val dd = (dlDay.toIntOrNull() ?: jd).coerceIn(1, JalaliCalendar.daysInJalaliMonth(dy, dm))
                        val dh = (dlHour.toIntOrNull() ?: hh).coerceIn(0, 23)
                        JalaliCalendar.jalaliDateTimeToEpochMs(dy, dm, dd, dh, 0, timezoneId)
                    } else 0L

                    val dateText = JalaliCalendar.formatEpochJalaliDate(startEpochMs, timezoneId)
                    val timeText = JalaliCalendar.formatEpochJalaliTime(startEpochMs, timezoneId)

                    onSubmit(
                        SocialEventUpsertRequest(
                            title = cleanTitle,
                            description = description.trim(),
                            imageUrl = imageUrl.trim(),
                            startEpochMs = startEpochMs,
                            endEpochMs = startEpochMs + 3L * 60L * 60L * 1000L,
                            timezoneId = timezoneId,
                            dateText = dateText,
                            timeText = timeText,
                            location = location.trim(),
                            fullAddress = location.trim(),
                            registrationLink = registrationLink.trim(),
                            organizer = organizer.trim(),
                            maxCapacity = maxCapacityText.toIntOrNull() ?: 0,
                            registrationDeadlineEpochMs = deadlineMs,
                            membersOnly = membersOnly,
                            showCountdown = showCountdown,
                            notifyRegistrants = notifyRegistrants
                        )
                    )
                }
            ) {
                MokText(if (initialEvent == null) "ثبت رویداد" else "ذخیره تغییرات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("انصراف")
            }
        }
    )
}

@Composable
fun SocialEventCancelDialog(
    eventTitle: String,
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, notifyRegistrants: Boolean) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var notify by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { MokText("لغو رویداد", fontWeight = FontWeight.Normal) },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MokText(
                    text = "آیا از لغو رویداد «$eventTitle» اطمینان دارید؟ سابقه رویداد و ثبت‌نام‌ها حفظ خواهد شد.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { MokText("دلیل لغو (اختیاری)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("event_cancel_reason")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText("ارسال اعلان به شرکت‌کنندگان", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = notify, onCheckedChange = { notify = it })
                }
            }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = { onConfirm(reason.trim(), notify) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("event_cancel_confirm")
            ) {
                MokText("تأیید لغو رویداد")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("بازگشت")
            }
        }
    )
}
