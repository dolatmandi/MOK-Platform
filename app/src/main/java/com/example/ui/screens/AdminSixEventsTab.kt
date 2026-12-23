package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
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
import com.example.data.model.EventCustomContentBlock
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
        MokText(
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
                        MokText(
                            text = eventKey.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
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
                        MokText("ویرایش بنر")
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

private val DEFAULT_EVENT_PAGE_SECTIONS = listOf(
    "banner" to "بنر و تیتر اصلی",
    "announcement" to "اطلاعیه و پیام نمایشی",
    "calendar" to "تقویم و زمان‌بندی",
    "registration" to "فرم و دکمه ثبت درخواست",
    "videos" to "ویدیوها و رسانه",
    "custom_sections" to "بخش‌های محتوایی سفارشی",
    "history" to "سوابق درخواست‌های کاربر"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminBannerEditDialog(
    eventKey: MokEventKey,
    initial: EventBannerConfig,
    onDismiss: () -> Unit,
    onUploadImageBytes: (folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit,
    onSave: (EventBannerConfig) -> Unit
) {
    val context = LocalContext.current
    var pageTitle by remember(initial) { mutableStateOf(initial.pageTitle) }
    var headline by remember(initial) { mutableStateOf(initial.headline) }
    var subtitle by remember(initial) { mutableStateOf(initial.subtitle) }
    var badgeText by remember(initial) { mutableStateOf(initial.badgeText) }
    var ctaText by remember(initial) { mutableStateOf(initial.ctaText) }
    var secondaryBtnText by remember(initial) { mutableStateOf(initial.buttonLabels["secondary_cta"].orEmpty()) }
    var accordionTitle by remember(initial) { mutableStateOf(initial.accordionTitle) }
    var announcementText by remember(initial) { mutableStateOf(initial.announcementText) }
    var imageUrl by remember(initial) { mutableStateOf(initial.imageUrl) }
    var descOverride by remember(initial) { mutableStateOf(initial.descriptionOverride) }
    var extraDesc by remember(initial) { mutableStateOf(initial.extraDescription) }
    var active by remember(initial) { mutableStateOf(initial.active) }
    var disabledSections by remember(initial) { mutableStateOf(initial.disabledSections.toSet()) }
    var sectionOrder by remember(initial) {
        val defaultIds = DEFAULT_EVENT_PAGE_SECTIONS.map { it.first }
        val merged = (initial.sectionOrder.filter { it in defaultIds } + defaultIds).distinct()
        mutableStateOf(merged)
    }
    var customSections by remember(initial) {
        mutableStateOf(initial.customSections.sortedBy { it.order })
    }
    var editingBlock by remember { mutableStateOf<EventCustomContentBlock?>(null) }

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
        title = {
            MokText(
                "مدیریت کامل صفحه و محتوای ${eventKey.titleFa}",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = pageTitle,
                    onValueChange = { pageTitle = it },
                    label = { MokText("عنوان صفحه و رویداد (خالی = ${eventKey.titleFa})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_cms_page_title_${eventKey.key}")
                )
                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { MokText("تیتر اصلی بنر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { MokText("زیرعنوان / زیرتیتر بنر") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = badgeText,
                    onValueChange = { badgeText = it },
                    label = { MokText("برچسب کوتاه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = announcementText,
                    onValueChange = { announcementText = it },
                    label = { MokText("اطلاعیه و پیام نمایشی بالای صفحه") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("admin_cms_announcement_${eventKey.key}")
                )
                OutlinedTextField(
                    value = accordionTitle,
                    onValueChange = { accordionTitle = it },
                    label = { MokText("عنوان بخش معرفی / کادر جمع‌شونده") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ctaText,
                    onValueChange = { ctaText = it },
                    label = { MokText("متن دکمه اصلی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = secondaryBtnText,
                    onValueChange = { secondaryBtnText = it },
                    label = { MokText("متن دکمه فرعی / اقدام دوم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { MokText("نشانی تصویر بنر (URL)") },
                    singleLine = true,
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
                    MokText("انتخاب تصویر از گالری")
                }
                OutlinedTextField(
                    value = descOverride,
                    onValueChange = { descOverride = it },
                    label = { MokText("توضیحات اصلی (خالی = متن رسمی)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = extraDesc,
                    onValueChange = { extraDesc = it },
                    label = { MokText("متن تکمیلی / راهنمای شرکت‌کنندگان") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = GoldHairline)
                MokText(
                    "ترتیب و فعال/غیرفعال‌سازی بخش‌های صفحه",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                sectionOrder.forEachIndexed { idx, secId ->
                    val label = DEFAULT_EVENT_PAGE_SECTIONS.firstOrNull { it.first == secId }?.second ?: secId
                    val isEnabled = secId !in disabledSections
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val next = sectionOrder.toMutableList()
                                        val tmp = next[idx - 1]
                                        next[idx - 1] = next[idx]
                                        next[idx] = tmp
                                        sectionOrder = next
                                    }
                                },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "بالا بردن بخش", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < sectionOrder.lastIndex) {
                                        val next = sectionOrder.toMutableList()
                                        val tmp = next[idx + 1]
                                        next[idx + 1] = next[idx]
                                        next[idx] = tmp
                                        sectionOrder = next
                                    }
                                },
                                enabled = idx < sectionOrder.lastIndex
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "پایین بردن بخش", modifier = Modifier.size(18.dp))
                            }
                            Switch(
                                checked = isEnabled,
                                onCheckedChange = { checked ->
                                    disabledSections = if (checked) disabledSections - secId else disabledSections + secId
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = GoldHairline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText(
                        "بخش‌ها و کارت‌های محتوایی سفارشی",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            editingBlock = EventCustomContentBlock(
                                id = "blk_${System.currentTimeMillis()}",
                                order = customSections.size + 1,
                                enabled = true
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_cms_add_block_${eventKey.key}")
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("افزودن بخش")
                    }
                }
                if (customSections.isEmpty()) {
                    MokText("هنوز کارت یا بخش محتوایی اضافی تعریف نشده است.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    customSections.forEachIndexed { idx, blk ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, if (blk.enabled) DeepGold.copy(alpha = 0.4f) else GoldHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    MokText(blk.title.ifBlank { "بخش بدون عنوان" }, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    MokText(if (blk.enabled) "فعال" else "غیرفعال", style = MaterialTheme.typography.labelSmall, color = if (blk.enabled) TraditionalJade else TextSecondary)
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val next = customSections.toMutableList()
                                            val tmp = next[idx - 1]
                                            next[idx - 1] = next[idx]
                                            next[idx] = tmp
                                            customSections = next.mapIndexed { i, item -> item.copy(order = i + 1) }
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "بالا", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { editingBlock = blk }) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش بخش", tint = MokDeepNavy, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    customSections = customSections.filterNot { it.id == blk.id }.mapIndexed { i, item -> item.copy(order = i + 1) }
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف بخش", tint = ErrorRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = GoldHairline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText("نمایش فعال رویداد", color = TextPrimary)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedButtons = initial.buttonLabels.toMutableMap().apply {
                        if (secondaryBtnText.trim().isNotBlank()) put("secondary_cta", secondaryBtnText.trim())
                        else remove("secondary_cta")
                    }
                    onSave(
                        initial.copy(
                            eventKey = eventKey.key,
                            pageTitle = pageTitle,
                            headline = headline,
                            subtitle = subtitle,
                            badgeText = badgeText,
                            ctaText = ctaText,
                            accordionTitle = accordionTitle,
                            announcementText = announcementText,
                            imageUrl = imageUrl,
                            descriptionOverride = descOverride,
                            extraDescription = extraDesc,
                            buttonLabels = updatedButtons,
                            sectionOrder = sectionOrder,
                            disabledSections = disabledSections.toList(),
                            customSections = customSections.mapIndexed { i, item -> item.copy(order = i + 1) },
                            active = active
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_cms_save_btn_${eventKey.key}")
            ) {
                MokText("ذخیره تغییرات صفحه")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("انصراف", color = TextSecondary)
            }
        }
    )

    editingBlock?.let { blk ->
        var bTitle by remember(blk) { mutableStateOf(blk.title) }
        var bSub by remember(blk) { mutableStateOf(blk.subtitle) }
        var bBody by remember(blk) { mutableStateOf(blk.body) }
        var bImg by remember(blk) { mutableStateOf(blk.imageUrl) }
        var bBtn by remember(blk) { mutableStateOf(blk.buttonLabel) }
        var bEnabled by remember(blk) { mutableStateOf(blk.enabled) }

        AlertDialog(
            onDismissRequest = { editingBlock = null },
            containerColor = WarmWhite,
            title = { MokText("ویرایش کارت محتوایی", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = bTitle, onValueChange = { bTitle = it }, label = { MokText("تیتر بخش") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bSub, onValueChange = { bSub = it }, label = { MokText("زیرعنوان (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bBody, onValueChange = { bBody = it }, label = { MokText("متن کامل بخش") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bImg, onValueChange = { bImg = it }, label = { MokText("نشانی تصویر (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bBtn, onValueChange = { bBtn = it }, label = { MokText("برچسب دکمه (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        MokText("فعال باشد", color = TextPrimary)
                        Switch(checked = bEnabled, onCheckedChange = { bEnabled = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = blk.copy(
                            title = bTitle.trim(),
                            subtitle = bSub.trim(),
                            body = bBody.trim(),
                            imageUrl = bImg.trim(),
                            buttonLabel = bBtn.trim(),
                            enabled = bEnabled
                        )
                        val exists = customSections.any { it.id == updated.id }
                        customSections = if (exists) {
                            customSections.map { if (it.id == updated.id) updated else it }
                        } else {
                            customSections + updated.copy(order = customSections.size + 1)
                        }
                        editingBlock = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("تأیید بخش") }
            },
            dismissButton = {
                TextButton(onClick = { editingBlock = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", color = TextSecondary)
                }
            }
        )
    }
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
                    MokText(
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
                    MokText("افزودن تاریخ")
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                calendarEvents.forEach { ev ->
                    FilterChip(
                        selected = selectedEventKey == ev,
                        onClick = { selectedEventKey = ev },
                        label = { MokText(ev.titleFa) },
                        modifier = Modifier.testTag("admin_cal_event_filter_${ev.key}")
                    )
                }
            }

            if (filtered.isEmpty()) {
                MokText(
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
                                MokText(
                                    text = "${entry.formattedJalaliDateFa()} • ${entry.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (entry.active) TextPrimary else TextSecondary,
                                    fontWeight = FontWeight.Normal
                                )
                                if (entry.timeText.isNotBlank() || entry.endTimeText.isNotBlank() || entry.location.isNotBlank()) {
                                    MokText(
                                        text = listOf(entry.formattedTimeRangeFa(), entry.location)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                if (entry.exactAddress.isNotBlank()) {
                                    MokText(
                                        text = "آدرس: ${entry.exactAddress}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (!entry.active) {
                                    MokText("وضعیت: غیرفعال", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                                }
                            }
                            Switch(
                                checked = entry.active,
                                onCheckedChange = { checked -> onSaveEntry(entry.copy(active = checked)) }
                            )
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
        var endTimeText by remember(base) { mutableStateOf(base.endTimeText) }
        var location by remember(base) { mutableStateOf(base.location) }
        var exactAddress by remember(base) { mutableStateOf(base.exactAddress) }
        var extraInfo by remember(base) { mutableStateOf(base.extraInfo) }
        var description by remember(base) { mutableStateOf(base.description) }
        var entryActive by remember(base) { mutableStateOf(base.active) }
        var localError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEntryDialog = false },
            containerColor = WarmWhite,
            title = { MokText("ثبت تاریخ اجرایی — ${selectedEventKey.titleFa}", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { yearText = it.filter(Char::isDigit).take(4); localError = null },
                            label = { MokText("سال شمسی") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_cal_year_input")
                        )
                        OutlinedTextField(
                            value = dayText,
                            onValueChange = { dayText = it.filter(Char::isDigit).take(2); localError = null },
                            label = { MokText("روز") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_cal_day_input")
                        )
                    }
                    MokText("ماه شمسی:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..12).forEach { m ->
                            FilterChip(
                                selected = monthInt == m,
                                onClick = { monthInt = m },
                                label = { MokText(JalaliCalendar.persianMonthName(m), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; localError = null },
                        label = { MokText("عنوان برنامه در این تاریخ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_cal_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = timeText,
                            onValueChange = { timeText = it },
                            label = { MokText("ساعت شروع (۱۸:۳۰)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_cal_start_time_input")
                        )
                        OutlinedTextField(
                            value = endTimeText,
                            onValueChange = { endTimeText = it },
                            label = { MokText("ساعت پایان (۲۱:۰۰)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_cal_end_time_input")
                        )
                    }
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { MokText("مکان / سالن برگزاری") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_cal_location_input")
                    )
                    OutlinedTextField(
                        value = exactAddress,
                        onValueChange = { exactAddress = it },
                        label = { MokText("آدرس دقیق") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_cal_address_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { MokText("توضیحات برنامه") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = extraInfo,
                        onValueChange = { extraInfo = it },
                        label = { MokText("اطلاعات تکمیلی (ظرفیت، شرایط حضور...)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText("نمایش فعال در صفحه عمومی", color = TextPrimary)
                        Switch(checked = entryActive, onCheckedChange = { entryActive = it })
                    }
                    localError?.let { MokText(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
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
                                endTimeText = endTimeText,
                                location = location,
                                exactAddress = exactAddress,
                                extraInfo = extraInfo,
                                description = description,
                                active = entryActive
                            )
                        )
                        showEntryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_cal_save_btn")
                ) {
                    MokText("ثبت در تقویم")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEntryDialog = false }) { MokText("انصراف", color = TextSecondary) }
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
                MokText(
                    text = "پنل مدیریت ← رویدادها ← پویش ← آن با من",
                    style = MaterialTheme.typography.labelMedium,
                    color = TraditionalJade,
                    fontWeight = FontWeight.Normal
                )
                MokText(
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
            MokText(
                text = "مدیریت «کرسی‌های آزاداندیشی»",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )

            MokText(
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
                        label = { MokText(lbl) }
                    )
                }
            }
            OutlinedTextField(
                value = finalResultText,
                onValueChange = { finalResultText = it },
                label = { MokText("شرح رأی نهایی داوران") },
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
                MokText("اعلام برنده و پایان کرسی", fontWeight = FontWeight.Normal)
            }

            if (participants.isNotEmpty()) {
                HorizontalDivider(color = GoldHairline)
                MokText(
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
                            MokText(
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
                                        label = { MokText(st.labelFa, style = MaterialTheme.typography.labelSmall) }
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
                MokText(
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
                    MokText("کاستی جدید")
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
                            MokText(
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
                            MokText(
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
                                    label = { MokText(statusOpt.labelFa, style = MaterialTheme.typography.labelSmall) }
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
            title = { MokText("ثبت یا ویرایش نیاز پویش اون با من", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { MokText("عنوان کاستی یا نیاز") },
                        modifier = Modifier.fillMaxWidth().testTag("admin_obm_need_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { MokText("شرح کامل نیاز") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = skills,
                        onValueChange = { skills = it },
                        label = { MokText("توانمندی یا امکانات مورد نیاز") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = requirements,
                        onValueChange = { requirements = it },
                        label = { MokText("شرایط مشارکت") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isBandReq, onCheckedChange = { isBandReq = it })
                        MokText("مرتبط با نیازمندی گروه‌نوازی شهر کرمانشاه", color = TextPrimary)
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
                    MokText("ذخیره نیاز")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNeedDialog = false }) { MokText("انصراف", color = TextSecondary) }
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
    item {
        AdminEventApplicationsFilterHeader(
            applications = applications,
            selectedEventFilter = selectedEventFilter,
            onEventFilterChange = onEventFilterChange,
            selectedStatusFilter = selectedStatusFilter,
            onStatusFilterChange = onStatusFilterChange,
            onUpdateApplicationStatus = onUpdateApplicationStatus
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminEventApplicationsFilterHeader(
    applications: List<EventRegistrationApplication>,
    selectedEventFilter: String,
    onEventFilterChange: (String) -> Unit,
    selectedStatusFilter: String,
    onStatusFilterChange: (String) -> Unit,
    onUpdateApplicationStatus: (applicationId: String, statusKey: String, adminNotes: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var roleTypeFilter by remember { mutableStateOf("ALL") }
    var sortMode by remember { mutableStateOf("NEWEST") } // NEWEST, OLDEST, TYPE
    var detailApp by remember { mutableStateOf<EventRegistrationApplication?>(null) }

    val availableRoles = remember(applications, selectedEventFilter) {
        applications
            .filter { selectedEventFilter == "ALL" || it.eventKey == selectedEventFilter }
            .map { it.participationRoleLabel.ifBlank { it.participationRoleKey } }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val filtered = remember(applications, selectedEventFilter, selectedStatusFilter, roleTypeFilter, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        applications.filter { app ->
            val matchEvent = selectedEventFilter == "ALL" || app.eventKey == selectedEventFilter
            val matchStatus = selectedStatusFilter == "ALL" || app.statusKey == selectedStatusFilter
            val roleLabel = app.participationRoleLabel.ifBlank { app.participationRoleKey }
            val matchRole = roleTypeFilter == "ALL" || roleLabel == roleTypeFilter
            val matchQuery = q.isBlank() || listOf(
                app.applicantName,
                app.phone,
                app.eventTitle,
                app.participationRoleLabel,
                app.instrumentOrSkill,
                app.ensembleName,
                app.notes,
                app.selectedDateLabel,
                app.relatedNeedTitle
            ).any { it.lowercase().contains(q) }
            matchEvent && matchStatus && matchRole && matchQuery
        }.let { list ->
            when (sortMode) {
                "OLDEST" -> list.sortedBy { it.createdAtEpochMs }
                "TYPE" -> list.sortedWith(compareBy({ it.eventKey }, { it.participationRoleLabel }, { -it.createdAtEpochMs }))
                else -> list.sortedByDescending { it.createdAtEpochMs }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                MokText(
                    text = "مدیریت و بررسی درخواست‌های رویدادها (${JalaliCalendar.toPersianDigits(filtered.size.toString())} مورد)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { MokText("جست‌وجو بر اساس نام، شماره، نوع مشارکت یا توضیحات...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جست‌وجو") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_apps_search_input")
                )
                MokText("فیلتر رویداد:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedEventFilter == "ALL",
                        onClick = { onEventFilterChange("ALL"); roleTypeFilter = "ALL" },
                        label = { MokText("همه (${JalaliCalendar.toPersianDigits(applications.size.toString())})") }
                    )
                    MokEventKey.entries.filter { it != MokEventKey.ORG_MUSIC_EVENTS }.forEach { ev ->
                        val cnt = applications.count { it.eventKey == ev.key }
                        FilterChip(
                            selected = selectedEventFilter == ev.key,
                            onClick = { onEventFilterChange(ev.key); roleTypeFilter = "ALL" },
                            label = { MokText("${ev.titleFa} (${JalaliCalendar.toPersianDigits(cnt.toString())})", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (availableRoles.size > 1) {
                    MokText("نوع مشارکت / درخواست:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = roleTypeFilter == "ALL",
                            onClick = { roleTypeFilter = "ALL" },
                            label = { MokText("همه انواع", style = MaterialTheme.typography.labelSmall) }
                        )
                        availableRoles.forEach { roleLabel ->
                            FilterChip(
                                selected = roleTypeFilter == roleLabel,
                                onClick = { roleTypeFilter = roleLabel },
                                label = { MokText(roleLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                MokText("وضعیت:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedStatusFilter == "ALL",
                        onClick = { onStatusFilterChange("ALL") },
                        label = { MokText("همه وضعیت‌ها") }
                    )
                    EventApplicationStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatusFilter == st.key,
                            onClick = { onStatusFilterChange(st.key) },
                            label = { MokText(st.labelFa, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                MokText("مرتب‌سازی:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NEWEST" to "جدیدترین", "OLDEST" to "قدیمی‌ترین", "TYPE" to "بر اساس نوع درخواست").forEach { (k, lbl) ->
                        FilterChip(
                            selected = sortMode == k,
                            onClick = { sortMode = k },
                            label = { MokText(lbl, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("admin_apps_sort_$k")
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = "درخواستی با این فیلترها یافت نشد.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            filtered.forEach { app ->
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
                                MokText(
                                    text = "${app.applicantName} • ${JalaliCalendar.toPersianDigits(app.phone)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = "${app.eventTitle} — ${app.participationRoleLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MokRoyalNavy,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(shape = RoundedCornerShape(50), color = bg) {
                                    MokText(
                                        text = status.labelFa,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                IconButton(
                                    onClick = { detailApp = app },
                                    modifier = Modifier.testTag("admin_app_detail_${app.id}")
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = "مشاهده جزئیات درخواست", tint = MokDeepNavy, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (app.instrumentOrSkill.isNotBlank()) {
                            MokText("ساز / تخصص: ${app.instrumentOrSkill}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        if (app.ensembleName.isNotBlank()) {
                            MokText("گروه اجرایی: ${app.ensembleName} (${app.ensembleMemberCount.ifBlank { "نامشخص" }})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        if (app.debaterSubRole.isNotBlank()) {
                            MokText("نقش مناظره: ${app.debaterSubRole}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        if (app.selectedDateLabel.isNotBlank()) {
                            MokText("تاریخ انتخابی: ${app.selectedDateLabel}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        if (app.relatedNeedTitle.isNotBlank()) {
                            MokText("کاستی مرتبط: ${app.relatedNeedTitle}", style = MaterialTheme.typography.bodySmall, color = TraditionalJade)
                        }
                        if (app.notes.isNotBlank()) {
                            MokText("توضیحات متقاضی: ${app.notes}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { MokText("یادداشت مدیر برای متقاضی") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EventApplicationStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = app.statusKey == st.key,
                                    onClick = { onUpdateApplicationStatus(app.id, st.key, noteText) },
                                    label = { MokText(st.labelFa, style = MaterialTheme.typography.labelSmall) },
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

    detailApp?.let { app ->
        val status = EventApplicationStatus.fromKey(app.statusKey)
        AlertDialog(
            onDismissRequest = { detailApp = null },
            containerColor = WarmWhite,
            title = { MokText("جزئیات درخواست رویداد", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MokText("متقاضی: ${app.applicantName}", color = TextPrimary)
                    MokText("شماره تماس: ${JalaliCalendar.toPersianDigits(app.phone)}", color = TextPrimary)
                    MokText("شهر: ${app.city.ifBlank { "ثبت‌نشده" }}", color = TextPrimary)
                    MokText("رویداد: ${app.eventTitle} (${app.eventKey})", color = MokRoyalNavy)
                    MokText("نوع مشارکت: ${app.participationRoleLabel}", color = TextPrimary)
                    MokText("وضعیت فعلی: ${status.labelFa}", color = TextPrimary)
                    if (app.createdAtEpochMs > 0L) {
                        MokText(
                            "زمان ثبت: ${JalaliCalendar.formatEpochJalaliDate(app.createdAtEpochMs)} — ${JalaliCalendar.formatEpochJalaliTime(app.createdAtEpochMs)}",
                            color = TextSecondary
                        )
                    }
                    if (app.selectedDateLabel.isNotBlank()) MokText("تاریخ برنامه: ${app.selectedDateLabel}", color = TextPrimary)
                    if (app.instrumentOrSkill.isNotBlank()) MokText("ساز / تخصص: ${app.instrumentOrSkill}", color = TextPrimary)
                    if (app.ensembleName.isNotBlank()) MokText("نام گروه: ${app.ensembleName} (${app.ensembleMemberCount} نفر)", color = TextPrimary)
                    if (app.debaterSubRole.isNotBlank()) MokText("نقش مناظره: ${app.debaterSubRole}", color = TextPrimary)
                    if (app.relatedNeedTitle.isNotBlank()) MokText("کاستی / نیاز مرتبط: ${app.relatedNeedTitle}", color = TraditionalJade)
                    if (app.notes.isNotBlank()) MokText("شرح درخواست: ${app.notes}", color = TextPrimary)
                    if (app.adminNotes.isNotBlank()) MokText("یادداشت مدیر: ${app.adminNotes}", color = TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = { detailApp = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("بستن") }
            }
        )
    }
}
