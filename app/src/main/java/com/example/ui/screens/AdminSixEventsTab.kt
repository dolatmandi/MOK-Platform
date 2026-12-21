package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.DebateTopicConfig
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.MokEventKey
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
import com.example.data.model.OunBaManViewpoint
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.eventApplicationStatusColors
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminSixEventsBannersSection(
    bannerConfigs: List<EventBannerConfig>,
    onSaveBanner: (EventBannerConfig) -> Unit,
    onUploadImageBytes: (folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit
) {
    item {
        Text(
            text = "مدیریت بنرها و معرفی رویدادهای اصلی",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Normal
        )
    }

    items(
        items = MokEventKey.entries.filter { it != MokEventKey.ORG_MUSIC_EVENTS },
        key = { "admin_six_banner_${it.key}" }
    ) { eventKey ->
        val existing = bannerConfigs.firstOrNull { it.eventKey == eventKey.key }
            ?: EventBannerConfig(eventKey = eventKey.key)
        var showEditDialog by remember(eventKey.key) { mutableStateOf(false) }

        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_six_banner_card_${eventKey.key}")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = eventKey.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = existing.headline.ifBlank { "تیتر پیش‌فرض" },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_six_banner_edit_${eventKey.key}")
                    ) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ویرایش بنر")
                    }
                }
            }
        }

        if (showEditDialog) {
            AdminBannerEditDialog(
                eventKey = eventKey,
                initial = existing,
                onDismiss = { showEditDialog = false },
                onUploadImageBytes = onUploadImageBytes,
                onSave = { updated ->
                    onSaveBanner(updated)
                    showEditDialog = false
                }
            )
        }
    }
}

@Composable
private fun AdminBannerEditDialog(
    eventKey: MokEventKey,
    initial: EventBannerConfig,
    onDismiss: () -> Unit,
    onUploadImageBytes: (folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit,
    onSave: (EventBannerConfig) -> Unit
) {
    val context = LocalContext.current
    var headline by remember(initial) { mutableStateOf(initial.headline) }
    var subtitle by remember(initial) { mutableStateOf(initial.subtitle) }
    var badgeText by remember(initial) { mutableStateOf(initial.badgeText) }
    var ctaText by remember(initial) { mutableStateOf(initial.ctaText) }
    var imageUrl by remember(initial) { mutableStateOf(initial.imageUrl) }
    var descOverride by remember(initial) { mutableStateOf(initial.descriptionOverride) }
    var active by remember(initial) { mutableStateOf(initial.active) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) {
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                onUploadImageBytes("event-banners", "${eventKey.key.lowercase()}.jpg", bytes, mime) { url ->
                    imageUrl = url
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = { Text("ویرایش بنر ${eventKey.titleFa}", color = TextPrimary, fontWeight = FontWeight.Normal) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text("تیتر اصلی بنر") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("زیرتیتر بنر") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = badgeText,
                    onValueChange = { badgeText = it },
                    label = { Text("برچسب کوتاه") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ctaText,
                    onValueChange = { ctaText = it },
                    label = { Text("متن دکمه ورود") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("نشانی تصویر بنر (URL)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Image, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("انتخاب تصویر از گالری")
                }
                OutlinedTextField(
                    value = descOverride,
                    onValueChange = { descOverride = it },
                    label = { Text("توضیحات جایگزین (خالی = متن رسمی)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("نمایش فعال", color = TextPrimary)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            eventKey = eventKey.key,
                            headline = headline,
                            subtitle = subtitle,
                            badgeText = badgeText,
                            ctaText = ctaText,
                            imageUrl = imageUrl,
                            descriptionOverride = descOverride,
                            active = active
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("ذخیره بنر")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminSixEventsCalendarSection(
    calendarEntries: List<EventCalendarEntry>,
    onSaveEntry: (EventCalendarEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    item {
        AdminCalendarEditorCard(
            calendarEntries = calendarEntries,
            onSaveEntry = onSaveEntry,
            onDeleteEntry = onDeleteEntry
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCalendarEditorCard(
    calendarEntries: List<EventCalendarEntry>,
    onSaveEntry: (EventCalendarEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val calendarEvents = remember { MokEventKey.entries.filter { it.supportsCalendar } }
    var selectedEventKey by remember { mutableStateOf(MokEventKey.NO_WINNER_CONTEST) }
    var editingEntry by remember { mutableStateOf<EventCalendarEntry?>(null) }
    var showEntryDialog by remember { mutableStateOf(false) }

    val filtered = remember(calendarEntries, selectedEventKey) {
        calendarEntries.filter { it.eventKey == selectedEventKey.key }
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_calendar_manager_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, null, tint = MokDeepNavy)
                    Text(
                        text = "مدیریت تقویم شمسی رویدادها",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
                Button(
                    onClick = {
                        editingEntry = EventCalendarEntry(eventKey = selectedEventKey.key)
                        showEntryDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_calendar_add_btn")
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن تاریخ")
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                calendarEvents.forEach { ev ->
                    FilterChip(
                        selected = selectedEventKey == ev,
                        onClick = { selectedEventKey = ev },
                        label = { Text(ev.titleFa) },
                        modifier = Modifier.testTag("admin_cal_event_filter_${ev.key}")
                    )
                }
            }

            if (filtered.isEmpty()) {
                Text(
                    text = "برای رویداد «${selectedEventKey.titleFa}» هنوز هیچ تاریخی ثبت نشده است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                filtered.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.formattedJalaliDateFa()} • ${entry.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                if (entry.timeText.isNotBlank() || entry.location.isNotBlank()) {
                                    Text(
                                        text = "${entry.timeText} • ${entry.location}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    editingEntry = entry
                                    showEntryDialog = true
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش تاریخ", tint = MokDeepNavy)
                            }
                            IconButton(
                                onClick = { onDeleteEntry(entry.id) },
                                modifier = Modifier.testTag("admin_cal_delete_${entry.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف تاریخ", tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEntryDialog && editingEntry != null) {
        val base = editingEntry!!
        var yearText by remember(base) { mutableStateOf(base.jalaliYear.toString()) }
        var monthInt by remember(base) { mutableIntStateOf(base.jalaliMonth) }
        var dayText by remember(base) { mutableStateOf(base.jalaliDay.toString()) }
        var title by remember(base) { mutableStateOf(base.title) }
        var timeText by remember(base) { mutableStateOf(base.timeText) }
        var location by remember(base) { mutableStateOf(base.location) }
        var description by remember(base) { mutableStateOf(base.description) }
        var localError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEntryDialog = false },
            containerColor = WarmWhite,
            title = { Text("ثبت تاریخ اجرایی — ${selectedEventKey.titleFa}", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { yearText = it.filter(Char::isDigit).take(4); localError = null },
                            label = { Text("سال شمسی") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_cal_year_input")
                        )
                        OutlinedTextField(
                            value = dayText,
                            onValueChange = { dayText = it.filter(Char::isDigit).take(2); localError = null },
                            label = { Text("روز") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_cal_day_input")
                        )
                    }
                    Text("ماه شمسی:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..12).forEach { m ->
                            FilterChip(
                                selected = monthInt == m,
                                onClick = { monthInt = m },
                                label = { Text(JalaliCalendar.persianMonthName(m), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; localError = null },
                        label = { Text("عنوان برنامه در این تاریخ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_cal_title_input")
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("ساعت اجرا (مثلاً ۱۸:۳۰)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("محل برگزاری") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("توضیحات برنامه") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    localError?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val y = yearText.toIntOrNull() ?: 1405
                        val d = dayText.toIntOrNull() ?: 1
                        val maxDay = JalaliCalendar.daysInJalaliMonth(y, monthInt)
                        if (d !in 1..maxDay) {
                            localError = "روز معتبر بین ۱ تا $maxDay وارد کنید."
                            return@Button
                        }
                        if (title.trim().length < 2) {
                            localError = "عنوان برنامه الزامی است."
                            return@Button
                        }
                        onSaveEntry(
                            base.copy(
                                eventKey = selectedEventKey.key,
                                jalaliYear = y,
                                jalaliMonth = monthInt,
                                jalaliDay = d,
                                title = title,
                                timeText = timeText,
                                location = location,
                                description = description,
                                active = true
                            )
                        )
                        showEntryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_cal_save_btn")
                ) {
                    Text("ثبت در تقویم")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEntryDialog = false }) { Text("انصراف", color = TextSecondary) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminDebateAndOunBaManSection(
    debateTopic: DebateTopicConfig,
    debateParticipants: List<DebateParticipantRecord>,
    ounBaManNeeds: List<OunBaManNeedItem>,
    ounBaManViewpoints: List<OunBaManViewpoint>,
    onSaveDebateTopic: (DebateTopicConfig) -> Unit,
    onUpdateDebateParticipant: (id: String, statusKey: String, side: String, subRole: String, teamName: String, note: String) -> Unit,
    onDeclareDebateWinner: (winnerSide: String, finalResultText: String) -> Unit,
    onSaveOunBaManNeed: (OunBaManNeedItem) -> Unit,
    onDeleteOunBaManNeed: (String) -> Unit,
    onUpdateOunBaManProgress: (needId: String, statusKey: String, adminNotes: String) -> Unit,
    onToggleViewpointApproved: (viewpointId: String, approved: Boolean) -> Unit,
    submittedCityNeeds: List<com.example.data.model.OunBaManSubmittedNeedItem> = emptyList(),
    onRefreshCityNeeds: () -> Unit = {},
    onUpdateCityNeed: (needId: String, statusKey: String, adminNotes: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(true, "") }
) {
    item {
        AdminDebateControlCard(
            topic = debateTopic,
            participants = debateParticipants,
            onSaveTopic = onSaveDebateTopic,
            onUpdateParticipant = onUpdateDebateParticipant,
            onDeclareWinner = onDeclareDebateWinner
        )
    }

    item {
        AdminOunBaManNeedsCard(
            needs = ounBaManNeeds,
            viewpoints = ounBaManViewpoints,
            onSaveNeed = onSaveOunBaManNeed,
            onDeleteNeed = onDeleteOunBaManNeed,
            onUpdateProgress = onUpdateOunBaManProgress,
            onToggleViewpointApproved = onToggleViewpointApproved,
            submittedCityNeeds = submittedCityNeeds,
            onRefreshCityNeeds = onRefreshCityNeeds,
            onUpdateCityNeed = onUpdateCityNeed
        )
    }
}

fun LazyListScope.adminOunBaManCampaignSection(
    ounBaManNeeds: List<OunBaManNeedItem>,
    ounBaManViewpoints: List<OunBaManViewpoint>,
    onSaveOunBaManNeed: (OunBaManNeedItem) -> Unit,
    onDeleteOunBaManNeed: (String) -> Unit,
    onUpdateOunBaManProgress: (needId: String, statusKey: String, adminNotes: String) -> Unit,
    onToggleViewpointApproved: (viewpointId: String, approved: Boolean) -> Unit,
    submittedCityNeeds: List<com.example.data.model.OunBaManSubmittedNeedItem> = emptyList(),
    onRefreshCityNeeds: () -> Unit = {},
    onUpdateCityNeed: (needId: String, statusKey: String, adminNotes: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(true, "") }
) {
    item {
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(16.dp),
            borderStroke = BorderStroke(1.2.dp, TraditionalJade.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_obm_campaign_breadcrumb_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "پنل مدیریت ← رویدادها ← پویش ← آن با من",
                    style = MaterialTheme.typography.labelMedium,
                    color = TraditionalJade,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "مدیریت نیازمندی‌های ثبت‌شده در پویش «آن با من»",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }

    item {
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                AdminOunBaManCityNeedsSection(
                    submittedNeeds = submittedCityNeeds,
                    onRefresh = onRefreshCityNeeds,
                    onUpdateStatus = onUpdateCityNeed
                )
            }
        }
    }

    item {
        AdminOunBaManNeedsCard(
            needs = ounBaManNeeds,
            viewpoints = ounBaManViewpoints,
            onSaveNeed = onSaveOunBaManNeed,
            onDeleteNeed = onDeleteOunBaManNeed,
            onUpdateProgress = onUpdateOunBaManProgress,
            onToggleViewpointApproved = onToggleViewpointApproved,
            submittedCityNeeds = emptyList(),
            onRefreshCityNeeds = onRefreshCityNeeds,
            onUpdateCityNeed = onUpdateCityNeed,
            showCityNeedsSection = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminDebateControlCard(
    topic: DebateTopicConfig,
    participants: List<DebateParticipantRecord>,
    onSaveTopic: (DebateTopicConfig) -> Unit,
    onUpdateParticipant: (id: String, statusKey: String, side: String, subRole: String, teamName: String, note: String) -> Unit,
    onDeclareWinner: (winnerSide: String, finalResultText: String) -> Unit
) {
    var winnerSide by remember(topic) { mutableStateOf(topic.winnerSide.ifBlank { "AGREE" }) }
    var finalResultText by remember(topic) { mutableStateOf(topic.finalResultText) }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_debate_control_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "مدیریت «کرسی‌های آزاداندیشی»",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )

            Text(
                text = "اعلام برنده و اختتام مناظره توسط داوران",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("AGREE" to "برنده: موافق", "OPPOSE" to "برنده: مخالف", "DRAW" to "تساوی / جمع‌بندی").forEach { (k, lbl) ->
                    FilterChip(
                        selected = winnerSide == k,
                        onClick = { winnerSide = k },
                        label = { Text(lbl) }
                    )
                }
            }
            OutlinedTextField(
                value = finalResultText,
                onValueChange = { finalResultText = it },
                label = { Text("شرح رأی نهایی داوران") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("admin_debate_winner_note_input")
            )
            Button(
                onClick = { onDeclareWinner(winnerSide, finalResultText) },
                colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = WarmWhite),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_debate_declare_winner_btn")
            ) {
                Icon(Icons.Default.EmojiEvents, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("اعلام برنده و پایان کرسی", fontWeight = FontWeight.Normal)
            }

            if (participants.isNotEmpty()) {
                HorizontalDivider(color = GoldHairline)
                Text(
                    text = "شرکت‌کنندگان و مناظره‌کنندگان ثبت‌شده",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                participants.forEach { p ->
                    val status = EventApplicationStatus.fromKey(p.statusKey)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CreamBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${p.fullName} (${p.phone}) — ${if (p.side == "AGREE") "موافق" else "مخالف"} • ${status.labelFa}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EventApplicationStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = p.statusKey == st.key,
                                        onClick = {
                                            onUpdateParticipant(p.id, st.key, p.side, p.debaterSubRole, p.teamName, p.adminNote)
                                        },
                                        label = { Text(st.labelFa, style = MaterialTheme.typography.labelSmall) }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOunBaManNeedsCard(
    needs: List<OunBaManNeedItem>,
    viewpoints: List<OunBaManViewpoint>,
    onSaveNeed: (OunBaManNeedItem) -> Unit,
    onDeleteNeed: (String) -> Unit,
    onUpdateProgress: (needId: String, statusKey: String, adminNotes: String) -> Unit,
    onToggleViewpointApproved: (viewpointId: String, approved: Boolean) -> Unit,
    submittedCityNeeds: List<com.example.data.model.OunBaManSubmittedNeedItem> = emptyList(),
    onRefreshCityNeeds: () -> Unit = {},
    onUpdateCityNeed: (needId: String, statusKey: String, adminNotes: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(true, "") },
    showCityNeedsSection: Boolean = true
) {
    var editingNeed by remember { mutableStateOf<OunBaManNeedItem?>(null) }
    var showNeedDialog by remember { mutableStateOf(false) }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_oun_ba_man_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مدیریت کاستی‌ها و نیازمندی‌های «آن با من»",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        editingNeed = OunBaManNeedItem()
                        showNeedDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_obm_add_need_btn")
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("کاستی جدید")
                }
            }

            needs.forEach { need ->
                val st = OunBaManNeedStatus.fromKey(need.statusKey)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamBg,
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = need.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { editingNeed = need; showNeedDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش کاستی", tint = MokDeepNavy)
                            }
                            IconButton(onClick = { onDeleteNeed(need.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف کاستی", tint = ErrorRed)
                            }
                        }
                        if (need.responsibleName.isNotBlank()) {
                            Text(
                                text = "داوطلب «اون با من»: ${need.responsibleName} (${need.responsiblePhone})",
                                style = MaterialTheme.typography.labelMedium,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OunBaManNeedStatus.entries.forEach { statusOpt ->
                                FilterChip(
                                    selected = st == statusOpt,
                                    onClick = { onUpdateProgress(need.id, statusOpt.key, need.adminNotes) },
                                    label = { Text(statusOpt.labelFa, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            if (showCityNeedsSection) {
                HorizontalDivider(color = GoldHairline)
                AdminOunBaManCityNeedsSection(
                    submittedNeeds = submittedCityNeeds,
                    onRefresh = onRefreshCityNeeds,
                    onUpdateStatus = onUpdateCityNeed
                )
            }
        }
    }

    if (showNeedDialog && editingNeed != null) {
        val base = editingNeed!!
        var title by remember(base) { mutableStateOf(base.title) }
        var description by remember(base) { mutableStateOf(base.description) }
        var skills by remember(base) { mutableStateOf(base.requiredSkills) }
        var requirements by remember(base) { mutableStateOf(base.participationRequirements) }
        var isBandReq by remember(base) { mutableStateOf(base.isBandRequirement) }

        AlertDialog(
            onDismissRequest = { showNeedDialog = false },
            containerColor = WarmWhite,
            title = { Text("ثبت یا ویرایش نیاز پویش اون با من", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان کاستی یا نیاز") },
                        modifier = Modifier.fillMaxWidth().testTag("admin_obm_need_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("شرح کامل نیاز") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = skills,
                        onValueChange = { skills = it },
                        label = { Text("توانمندی یا امکانات مورد نیاز") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = requirements,
                        onValueChange = { requirements = it },
                        label = { Text("شرایط مشارکت") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isBandReq, onCheckedChange = { isBandReq = it })
                        Text("مرتبط با نیازمندی گروه‌نوازی شهر کرمانشاه", color = TextPrimary)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNeed(
                            base.copy(
                                title = title,
                                description = description,
                                requiredSkills = skills,
                                participationRequirements = requirements,
                                isBandRequirement = isBandReq
                            )
                        )
                        showNeedDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_obm_need_save_btn")
                ) {
                    Text("ذخیره نیاز")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNeedDialog = false }) { Text("انصراف", color = TextSecondary) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminEventApplicationsSection(
    applications: List<EventRegistrationApplication>,
    selectedEventFilter: String,
    onEventFilterChange: (String) -> Unit,
    selectedStatusFilter: String,
    onStatusFilterChange: (String) -> Unit,
    onUpdateApplicationStatus: (applicationId: String, statusKey: String, adminNotes: String) -> Unit
) {
    val filtered = applications.filter { app ->
        (selectedEventFilter == "ALL" || app.eventKey == selectedEventFilter) &&
            (selectedStatusFilter == "ALL" || app.statusKey == selectedStatusFilter)
    }

    item {
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_applications_filter_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "بررسی و مدیریت درخواست‌های رویدادها",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedEventFilter == "ALL",
                        onClick = { onEventFilterChange("ALL") },
                        label = { Text("همه رویدادها") }
                    )
                    MokEventKey.entries.filter { it != MokEventKey.ORG_MUSIC_EVENTS }.forEach { ev ->
                        FilterChip(
                            selected = selectedEventFilter == ev.key,
                            onClick = { onEventFilterChange(ev.key) },
                            label = { Text(ev.titleFa, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedStatusFilter == "ALL",
                        onClick = { onStatusFilterChange("ALL") },
                        label = { Text("همه وضعیت‌ها") }
                    )
                    EventApplicationStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatusFilter == st.key,
                            onClick = { onStatusFilterChange(st.key) },
                            label = { Text(st.labelFa, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    }

    if (filtered.isEmpty()) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "درخواستی در این فیلتر ثبت نشده است.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    } else {
        items(items = filtered, key = { it.id }) { app ->
            var noteText by remember(app.id, app.adminNotes) { mutableStateOf(app.adminNotes) }
            val status = EventApplicationStatus.fromKey(app.statusKey)
            val (bg, fg) = eventApplicationStatusColors(app.statusKey)

            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_app_card_${app.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${app.applicantName} • ${app.phone}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = "${app.eventTitle} — ${app.participationRoleLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MokRoyalNavy,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = bg) {
                            Text(
                                text = status.labelFa,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    if (app.instrumentOrSkill.isNotBlank()) {
                        Text("ساز / تخصص: ${app.instrumentOrSkill}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (app.ensembleName.isNotBlank()) {
                        Text("گروه اجرایی: ${app.ensembleName} (${app.ensembleMemberCount.ifBlank { "نامشخص" }})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (app.debaterSubRole.isNotBlank()) {
                        Text("نقش مناظره: ${app.debaterSubRole}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (app.selectedDateLabel.isNotBlank()) {
                        Text("تاریخ انتخابی: ${app.selectedDateLabel}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (app.relatedNeedTitle.isNotBlank()) {
                        Text("کاستی مرتبط: ${app.relatedNeedTitle}", style = MaterialTheme.typography.bodySmall, color = TraditionalJade)
                    }
                    if (app.notes.isNotBlank()) {
                        Text("توضیحات متقاضی: ${app.notes}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("یادداشت مدیر برای متقاضی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventApplicationStatus.entries.forEach { st ->
                            FilterChip(
                                selected = app.statusKey == st.key,
                                onClick = { onUpdateApplicationStatus(app.id, st.key, noteText) },
                                label = { Text(st.labelFa, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MokDeepNavy,
                                    selectedLabelColor = GoldLight
                                ),
                                modifier = Modifier.testTag("admin_app_status_${app.id}_${st.key}")
                            )
                        }
                    }
                }
            }
        }
    }
}
