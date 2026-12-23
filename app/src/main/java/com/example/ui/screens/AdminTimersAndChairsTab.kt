package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ChairRegistration
import com.example.data.model.ChairSpeaker
import com.example.data.model.CountdownScope
import com.example.data.model.EventCountdownTimer
import com.example.data.model.FreeThinkingChair
import com.example.data.model.OrganizationItem
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.PosterMediaValidator
import com.example.util.PosterValidationResult
import java.io.File

fun LazyListScope.adminTimersSection(
    timers: List<EventCountdownTimer>,
    onAddTimer: () -> Unit,
    onEditTimer: (EventCountdownTimer) -> Unit,
    onDeleteTimer: (String) -> Unit
) {
    item {
        Button(
            onClick = onAddTimer,
            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_add_timer_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
            Spacer(Modifier.width(8.dp))
            MokText("افزودن شمارش معکوس رویداد جدید", fontWeight = FontWeight.Normal)
        }
    }

    if (timers.isEmpty()) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                MokText(
                    text = "هنوز تایمر شمارش معکوسی ثبت نشده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    } else {
        items(timers, key = { "admin_timer_${it.id}" }) { timer ->
            val rem = timer.remainingAt()
            val scopeLabel = CountdownScope.fromRaw(timer.categoryScope).titleFa
            val statusLabel = when {
                !timer.active -> "غیرفعال"
                rem.isExpired -> "پایان‌یافته"
                else -> "در حال شمارش: ${rem.days} روز و ${rem.hours} ساعت"
            }
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = DeepGold)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        MokText(
                            text = timer.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "${timer.eventDateText} • ${timer.eventTimeText} • جایگاه: $scopeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                        MokText(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rem.isExpired || !timer.active) MaterialTheme.colorScheme.error else TraditionalJade
                        )
                    }
                    IconButton(
                        onClick = { onEditTimer(timer) },
                        modifier = Modifier.testTag("admin_edit_timer_${timer.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "ویرایش تایمر", tint = DarkBrown)
                    }
                    IconButton(
                        onClick = { onDeleteTimer(timer.id) },
                        modifier = Modifier.testTag("admin_delete_timer_${timer.id}")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف تایمر", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

fun LazyListScope.adminChairsSection(
    chairs: List<FreeThinkingChair>,
    registrations: List<ChairRegistration>,
    onAddChair: () -> Unit,
    onEditChair: (FreeThinkingChair) -> Unit,
    onDeleteChair: (String) -> Unit,
    onUpdateRegistrationStatus: (registrationId: String, status: String) -> Unit
) {
    item {
        Button(
            onClick = onAddChair,
            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_add_chair_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
            Spacer(Modifier.width(8.dp))
            MokText("ایجاد نشست جدید کرسی آزاداندیشی", fontWeight = FontWeight.Normal)
        }
    }

    if (chairs.isEmpty()) {
        item {
            MokText("هیچ نشست کرسی آزاداندیشی تعریف نشده است.", style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        items(chairs, key = { "admin_chair_${it.id}" }) { chair ->
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Forum, contentDescription = null, tint = DeepGold)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        MokText(chair.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText("موضوع: ${chair.topic}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        MokText(
                            text = "${chair.dateText} • ${chair.timeText} • وضعیت: ${chair.status} • ظرفیت: ${chair.capacity}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    }
                    IconButton(
                        onClick = { onEditChair(chair) },
                        modifier = Modifier.testTag("admin_edit_chair_${chair.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "ویرایش کرسی", tint = DarkBrown)
                    }
                    IconButton(
                        onClick = { onDeleteChair(chair.id) },
                        modifier = Modifier.testTag("admin_delete_chair_${chair.id}")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف کرسی", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.45f))
        MokText(
            text = "ثبت‌نام‌ها و موضوعات پیشنهادی کرسی‌ها (${registrations.size})",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Normal
        )
    }

    if (registrations.isEmpty()) {
        item {
            MokText("هنوز ثبت‌نام یا موضوع پیشنهادی برای کرسی‌ها ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        items(registrations, key = { "admin_creg_${it.id}" }) { reg ->
            val kindLabel = when (reg.registrationKind.uppercase()) {
                "SPEAKER" -> "درخواست سخنرانی"
                "TOPIC_PROPOSAL" -> "پیشنهاد موضوع کرسی"
                else -> "ثبت‌نام حضوری"
            }
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MokText("${reg.fullName} (${reg.phone})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("$kindLabel • ${reg.chairTitle} • وضعیت: ${reg.status}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                    if (reg.proposedTopic.isNotBlank()) {
                        MokText("موضوع پیشنهادی: ${reg.proposedTopic}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (reg.notes.isNotBlank()) {
                        MokText(reg.notes, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PENDING" to "در انتظار", "APPROVED" to "تأیید", "REJECTED" to "رد").forEach { (st, lbl) ->
                            FilterChip(
                                selected = reg.status.equals(st, ignoreCase = true),
                                onClick = { onUpdateRegistrationStatus(reg.id, st) },
                                label = { MokText(lbl, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("admin_creg_${reg.id}_$st")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventTimerEditDialog(
    initial: EventCountdownTimer?,
    onDismiss: () -> Unit,
    onSave: (EventCountdownTimer) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var eventDateText by remember(initial) { mutableStateOf(initial?.eventDateText ?: "۲۵ اسفند ۱۴۰۴") }
    var eventTimeText by remember(initial) { mutableStateOf(initial?.eventTimeText ?: "۱۹:۰۰") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var location by remember(initial) { mutableStateOf(initial?.location ?: "") }
    var contactPhone by remember(initial) { mutableStateOf(initial?.contactPhone ?: "+989183596901") }
    var ticketUrl by remember(initial) { mutableStateOf(initial?.ticketUrl ?: "") }
    var categoryScope by remember(initial) { mutableStateOf(CountdownScope.fromRaw(initial?.categoryScope).key) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var targetEpochMs by remember(initial) {
        mutableLongStateOf(
            initial?.targetEpochMs?.takeIf { it > 0L } ?: (System.currentTimeMillis() + 3 * 86_400_000L)
        )
    }
    val initialRem = EventCountdownTimer(targetEpochMs = targetEpochMs).remainingAt()
    var customDays by remember(initial) { mutableStateOf(initialRem.days.toString()) }
    var customHours by remember(initial) { mutableStateOf(initialRem.hours.toString()) }
    var customMinutes by remember(initial) { mutableStateOf(initialRem.minutes.toString()) }

    fun applyDurationFromNow(days: Long, hours: Long, minutes: Long) {
        val ms = (days.coerceAtLeast(0L) * 86_400_000L) +
            (hours.coerceAtLeast(0L) * 3_600_000L) +
            (minutes.coerceAtLeast(0L) * 60_000L)
        targetEpochMs = System.currentTimeMillis() + ms
        customDays = days.coerceAtLeast(0L).toString()
        customHours = hours.coerceAtLeast(0L).toString()
        customMinutes = minutes.coerceAtLeast(0L).toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            MokText(
                text = if (initial == null) "افزودن شمارش معکوس رویداد" else "ویرایش شمارش معکوس رویداد",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { MokText("نام رویداد / برنامه *") },
                    modifier = Modifier.fillMaxWidth().testTag("timer_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = eventDateText,
                        onValueChange = { eventDateText = it },
                        label = { MokText("تاریخ (شمسی)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = eventTimeText,
                        onValueChange = { eventTimeText = it },
                        label = { MokText("ساعت") },
                        modifier = Modifier.weight(1f)
                    )
                }

                MokText("زمان باقی‌مانده تا شروع رویداد:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("۱ روز" to 1L, "۳ روز" to 3L, "۷ روز" to 7L, "۱۴ روز" to 14L).forEach { (lbl, d) ->
                        FilterChip(
                            selected = customDays == d.toString() && customHours == "0",
                            onClick = { applyDurationFromNow(d, 0L, 0L) },
                            label = { MokText(lbl, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = customDays,
                        onValueChange = {
                            customDays = it.filter(Char::isDigit)
                            applyDurationFromNow(customDays.toLongOrNull() ?: 0L, customHours.toLongOrNull() ?: 0L, customMinutes.toLongOrNull() ?: 0L)
                        },
                        label = { MokText("روز") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customHours,
                        onValueChange = {
                            customHours = it.filter(Char::isDigit)
                            applyDurationFromNow(customDays.toLongOrNull() ?: 0L, customHours.toLongOrNull() ?: 0L, customMinutes.toLongOrNull() ?: 0L)
                        },
                        label = { MokText("ساعت") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customMinutes,
                        onValueChange = {
                            customMinutes = it.filter(Char::isDigit)
                            applyDurationFromNow(customDays.toLongOrNull() ?: 0L, customHours.toLongOrNull() ?: 0L, customMinutes.toLongOrNull() ?: 0L)
                        },
                        label = { MokText("دقیقه") },
                        modifier = Modifier.weight(1f)
                    )
                }

                MokText("بخش نمایش در برنامه:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                CountdownScope.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { scope ->
                            FilterChip(
                                selected = categoryScope == scope.key,
                                onClick = { categoryScope = scope.key },
                                label = { MokText(scope.titleFa, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { MokText("مکان برگزاری") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { MokText("شماره تماس هماهنگی") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ticketUrl,
                    onValueChange = { ticketUrl = it },
                    label = { MokText("لینک تهیه بلیت / ثبت‌نام") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { MokText("توضیحات رویداد") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    MokText("فعال و قابل نمایش")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            EventCountdownTimer(
                                id = initial?.id ?: "",
                                title = title.trim(),
                                eventDateText = eventDateText.trim(),
                                eventTimeText = eventTimeText.trim(),
                                targetEpochMs = targetEpochMs.coerceAtLeast(System.currentTimeMillis() + 60_000L),
                                description = description.trim(),
                                location = location.trim(),
                                contactPhone = contactPhone.trim(),
                                ticketUrl = ticketUrl.trim(),
                                categoryScope = categoryScope,
                                active = active,
                                sortOrder = initial?.sortOrder ?: 1L
                            )
                        )
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier.testTag("timer_save_btn")
            ) {
                MokText("ذخیره تایمر")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف", color = DeepGold) }
        }
    )
}

@Composable
fun FreeThinkingChairEditDialog(
    initial: FreeThinkingChair?,
    organizations: List<OrganizationItem>,
    lockedOrganizationId: String = "",
    onUploadSpeakerPhoto: ((fileName: String, bytes: ByteArray, mime: String, fallbackUrl: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (FreeThinkingChair) -> Unit
) {
    val context = LocalContext.current
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var topic by remember(initial) { mutableStateOf(initial?.topic ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var dateText by remember(initial) { mutableStateOf(initial?.dateText ?: "") }
    var timeText by remember(initial) { mutableStateOf(initial?.timeText ?: "") }
    var location by remember(initial) { mutableStateOf(initial?.location ?: "") }
    var moderatorName by remember(initial) { mutableStateOf(initial?.moderatorName ?: "") }
    var capacityText by remember(initial) { mutableStateOf((initial?.capacity ?: 40).toString()) }
    var status by remember(initial) { mutableStateOf(initial?.status ?: "UPCOMING") }
    var orgId by remember(initial, lockedOrganizationId) {
        mutableStateOf(lockedOrganizationId.ifBlank { initial?.organizationId ?: "" })
    }
    var allowSpeaker by remember(initial) { mutableStateOf(initial?.allowSpeakerProposal ?: true) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var speakers by remember(initial) { mutableStateOf(initial?.speakers ?: emptyList()) }
    var newSpeakerName by remember(initial) { mutableStateOf("") }
    var newSpeakerInfo by remember(initial) { mutableStateOf("") }
    var newSpeakerPhotoUrl by remember(initial) { mutableStateOf("") }
    var speakerPhotoError by remember(initial) { mutableStateOf<String?>(null) }

    val speakerPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            when (val res = PosterMediaValidator.validateAndSaveLocalPoster(context, uri, "chair_sp")) {
                is PosterValidationResult.Invalid -> speakerPhotoError = res.message
                is PosterValidationResult.Valid -> {
                    speakerPhotoError = null
                    val filePath = res.storedUrlOrPath.removePrefix("file://")
                    val bytes = runCatching { File(filePath).readBytes() }.getOrNull()
                    if (bytes != null && onUploadSpeakerPhoto != null) {
                        onUploadSpeakerPhoto(
                            "chair_speaker_${System.currentTimeMillis()}.jpg",
                            bytes,
                            res.mimeType,
                            res.storedUrlOrPath
                        ) { uploadedUrl ->
                            newSpeakerPhotoUrl = uploadedUrl
                        }
                    } else {
                        newSpeakerPhotoUrl = res.storedUrlOrPath
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            MokText(
                text = if (initial == null) "افزودن کرسی آزاداندیشی" else "ویرایش کرسی آزاداندیشی",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { MokText("عنوان نشست *") },
                    modifier = Modifier.fillMaxWidth().testTag("chair_title_input")
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { MokText("موضوع محوری گفتگو *") },
                    modifier = Modifier.fillMaxWidth().testTag("chair_topic_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { MokText("تاریخ") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { MokText("ساعت") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { MokText("مکان برگزاری") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = moderatorName, onValueChange = { moderatorName = it }, label = { MokText("دبیر / تسهیل‌گر") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it.filter(Char::isDigit) },
                        label = { MokText("ظرفیت") },
                        modifier = Modifier.weight(0.6f)
                    )
                }
                MokText("وضعیت نشست:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("UPCOMING" to "در پیش", "OPEN" to "ثبت‌نام باز", "COMPLETED" to "برگزارشده").forEach { (st, lbl) ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { MokText(lbl, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                if (lockedOrganizationId.isBlank() && organizations.isNotEmpty()) {
                    MokText("تشکل میزبان (اختیاری):", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    organizations.take(6).chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { o ->
                                FilterChip(
                                    selected = orgId == o.id,
                                    onClick = { orgId = if (orgId == o.id) "" else o.id },
                                    label = { MokText(o.shortTitle.ifBlank { o.name }, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { MokText("شرح کامل و محورهای بحث") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowSpeaker, onCheckedChange = { allowSpeaker = it })
                    MokText("امکان درخواست سخنرانی و پیشنهاد موضوع فعال باشد")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    MokText("فعال و قابل مشاهده")
                }

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.4f))
                MokText("سخنرانان نشست (${speakers.size}):", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                speakers.forEach { sp ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (sp.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = sp.photoUrl,
                                    contentDescription = sp.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Icon(Icons.Default.Person, contentDescription = null, tint = DeepGold)
                            }
                            Column(Modifier.weight(1f)) {
                                MokText(sp.name, style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                                if (sp.info.isNotBlank()) {
                                    MokText(sp.info, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                }
                            }
                            IconButton(
                                onClick = { speakers = speakers.filterNot { it.id == sp.id } }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف سخنران", tint = ErrorRed)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newSpeakerName,
                    onValueChange = { newSpeakerName = it },
                    label = { MokText("نام سخنران") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("chair_speaker_name_input")
                )
                OutlinedTextField(
                    value = newSpeakerInfo,
                    onValueChange = { newSpeakerInfo = it },
                    label = { MokText("معرفی / اطلاعات سخنران") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("chair_speaker_info_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newSpeakerPhotoUrl,
                        onValueChange = { newSpeakerPhotoUrl = it },
                        label = { MokText("لینک عکس سخنران") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("chair_speaker_photo_input")
                    )
                    OutlinedButton(
                        onClick = {
                            speakerPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        MokText("انتخاب عکس")
                    }
                }
                if (!speakerPhotoError.isNullOrBlank()) {
                    MokText(speakerPhotoError!!, style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                }
                OutlinedButton(
                    onClick = {
                        val trimmed = newSpeakerName.trim()
                        if (trimmed.isNotEmpty()) {
                            speakers = speakers + ChairSpeaker(
                                id = "sp_${System.currentTimeMillis()}_${speakers.size}",
                                name = trimmed,
                                info = newSpeakerInfo.trim(),
                                photoUrl = newSpeakerPhotoUrl.trim()
                            )
                            newSpeakerName = ""
                            newSpeakerInfo = ""
                            newSpeakerPhotoUrl = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("chair_add_speaker_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    MokText("افزودن سخنران به لیست")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && topic.isNotBlank()) {
                        onSave(
                            FreeThinkingChair(
                                id = initial?.id ?: "",
                                title = title.trim(),
                                topic = topic.trim(),
                                description = description.trim(),
                                dateText = dateText.trim(),
                                timeText = timeText.trim(),
                                location = location.trim(),
                                moderatorName = moderatorName.trim(),
                                capacity = capacityText.toIntOrNull()?.coerceIn(5, 5000) ?: 40,
                                status = status,
                                allowSpeakerProposal = allowSpeaker,
                                organizationId = orgId,
                                active = active,
                                sortOrder = initial?.sortOrder ?: 1L,
                                speakers = speakers,
                                agreeCount = initial?.agreeCount ?: 0,
                                disagreeCount = initial?.disagreeCount ?: 0
                            )
                        )
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier.testTag("chair_save_btn")
            ) {
                MokText("ذخیره کرسی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف", color = DeepGold) }
        }
    )
}
