package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAnalyticsReport
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPerformanceWorkflow
import com.example.data.model.ManagedHallBanner
import com.example.data.model.SectionType
import com.example.data.model.StructureSettingsUpdate
import com.example.data.model.UnifiedStructureItem
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.unifiedCapacityManagementSection(
    structures: List<UnifiedStructureItem>,
    analytics: AdminAnalyticsReport,
    selectedSectionFilter: SectionType?,
    canEditCapacity: Boolean,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onSelectSectionFilter: (SectionType?) -> Unit,
    onOpenStructureDetail: (UnifiedStructureItem) -> Unit,
    onEditCapacity: (UnifiedStructureItem) -> Unit = {},
    onSaveCapacitySettings: (StructureSettingsUpdate) -> Unit
) {
    val filtered = structures.filter { item ->
        (selectedSectionFilter == null || item.sectionType == selectedSectionFilter) &&
            (searchQuery.isBlank() ||
                item.title.contains(searchQuery.trim(), ignoreCase = true) ||
                item.subCategoryLabel.contains(searchQuery.trim(), ignoreCase = true) ||
                item.city.contains(searchQuery.trim(), ignoreCase = true))
    }

    val finiteStructures = filtered.filter { !it.isUnlimited }
    val totalFiniteCapacity = finiteStructures.sumOf { it.capacity }
    val totalActiveAll = filtered.sumOf { it.activeMembersCount }
    val totalActiveFinite = finiteStructures.sumOf { it.activeMembersCount }
    val totalRemainingFinite = finiteStructures.sumOf { it.remainingCapacity }
    val totalPending = filtered.sumOf { it.pendingRequestsCount }
    val overallUtil = if (totalFiniteCapacity > 0) {
        ((totalActiveFinite * 100f) / totalFiniteCapacity).toInt().coerceIn(0, 100)
    } else analytics.overallUtilizationPercent

    item(key = "capacity_overview_header") {
        var editingItem by remember { mutableStateOf<UnifiedStructureItem?>(null) }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MokDeepNavy,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unified_capacity_header")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Tune, contentDescription = "مدیریت یکپارچه ظرفیت‌ها", tint = GoldLight)
                        Column(Modifier.weight(1f)) {
                            MokText(
                                text = "مدیریت یکپارچه ظرفیت‌ها (خانه‌ها، کلوب‌ها، تالارها و تشکل‌ها)",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "ظرفیت و نمایش کلوب‌ها همگام با مرکز مدیریت MOK • ظرفیت ۰ = نامحدود • درخواست‌های در انتظار ظرفیت را اشغال نمی‌کنند",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CapacityMetricPill("ظرفیت ثبت‌شده", totalFiniteCapacity, GoldLight, Modifier.weight(1f))
                        CapacityMetricPill("اعضای فعال معتبر", totalActiveAll, SuccessGreen, Modifier.weight(1f))
                        CapacityMetricPill("ظرفیت باقی‌مانده", totalRemainingFinite, TraditionalJade, Modifier.weight(1f))
                        CapacityMetricPill("درخواست‌های در انتظار", totalPending, FestivalAmber, Modifier.weight(1f))
                        CapacityMetricPill("درصد تکمیل", overallUtil.toInt(), StageBurgundy, Modifier.weight(1f), suffix = "٪")
                    }
                }
            }

            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        label = { MokText("جستجوی ساختار بر اساس نام، نوع یا شهر...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجو", tint = DeepGold) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("capacity_search_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            null to "همه (${structures.size})",
                            SectionType.HOUSE to "خانه‌ها (${structures.count { it.sectionType == SectionType.HOUSE }})",
                            SectionType.CLUB to "کلوب‌ها و باشگاه‌ها (${structures.count { it.sectionType == SectionType.CLUB }})",
                            SectionType.HALL to "تالارها (${structures.count { it.sectionType == SectionType.HALL }})",
                            SectionType.ORGANIZATION to "تشکل‌ها (${structures.count { it.sectionType == SectionType.ORGANIZATION }})"
                        ).forEach { (type, label) ->
                            FilterChip(
                                selected = selectedSectionFilter == type,
                                onClick = { onSelectSectionFilter(type) },
                                label = { MokText(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("capacity_filter_${type?.wireValue ?: "ALL"}")
                            )
                        }
                    }
                }
            }
        }

        editingItem?.let { target ->
            CapacityEditDialog(
                structure = target,
                onDismiss = { editingItem = null },
                onSave = { upd ->
                    onSaveCapacitySettings(upd)
                    editingItem = null
                }
            )
        }
    }

    if (filtered.isEmpty()) {
        item(key = "capacity_empty") {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                MokText(
                    text = "ساختاری مطابق جستجو یا فیلتر فعلی یافت نشد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(filtered, key = { "cap_${it.sectionType.wireValue}_${it.id}" }) { item ->
            var showInlineEdit by remember(item.id, item.version) { mutableStateOf(false) }
            val statusColor = when {
                item.isUnlimited -> ClassicalNavy
                item.capacityStatus == "FULL" -> ErrorRed
                item.capacityStatus == "NEAR_FULL" -> FestivalAmber
                else -> TraditionalJade
            }
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                onClick = { onOpenStructureDetail(item) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("capacity_card_${item.id}")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            MokText(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = buildString {
                                    append(item.sectionType.persianLabel)
                                    if (item.subCategoryLabel.isNotBlank()) append(" • ${item.subCategoryLabel}")
                                    if (!item.active) append(" • غیرفعال در نمایش عمومی")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusColor.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.45f))
                        ) {
                            MokText(
                                text = item.capacityStatusLabelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = "ظرفیت کل: ${if (item.isUnlimited) "نامحدود" else "${JalaliCalendar.toPersianDigits(item.capacity.toString())} نفر"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "اعضای فعال: ${JalaliCalendar.toPersianDigits(item.activeMembersCount.toString())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                        if (!item.isUnlimited) {
                            MokText(
                                text = "باقی‌مانده: ${JalaliCalendar.toPersianDigits(item.remainingCapacity.toString())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "تکمیل: ${JalaliCalendar.toPersianDigits(item.utilizationPercent.toString())}٪",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (item.pendingRequestsCount > 0) {
                            MokText(
                                text = "در انتظار (بدون اشغال ظرفیت): ${JalaliCalendar.toPersianDigits(item.pendingRequestsCount.toString())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FestivalAmber,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    if (!item.isUnlimited && item.capacity > 0) {
                        LinearProgressIndicator(
                            progress = { (item.utilizationPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                            color = statusColor,
                            trackColor = GoldAccent.copy(alpha = 0.22f),
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenStructureDetail(item) },
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            MokText("جزئیات اعضا", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                        }
                        if (canEditCapacity) {
                            Button(
                                onClick = { onEditCapacity(item) },
                                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("capacity_edit_btn_${item.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش ظرفیت", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("ویرایش ظرفیت / نمایش", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CapacityMetricPill(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    suffix: String = ""
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WarmWhite.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier.widthIn(min = 96.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MokText(
                text = JalaliCalendar.toPersianDigits(value.toString()) + suffix,
                style = MaterialTheme.typography.titleSmall,
                color = GoldLight,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CapacityEditDialog(
    structure: UnifiedStructureItem,
    onDismiss: () -> Unit,
    onSave: (StructureSettingsUpdate) -> Unit
) {
    var capacityText by remember(structure.id, structure.capacity) {
        mutableStateOf(if (structure.capacity > 0) structure.capacity.toString() else "0")
    }
    var isUnlimited by remember(structure.id, structure.capacity) { mutableStateOf(structure.capacity <= 0) }
    var active by remember(structure.id) { mutableStateOf(structure.active) }
    var membershipEnabled by remember(structure.id) { mutableStateOf(structure.membershipEnabled) }

    val isClubStructure = structure.sectionType == SectionType.CLUB
    val parsedCap = if (isClubStructure || isUnlimited) 0 else (capacityText.toIntOrNull() ?: 0).coerceAtLeast(0)
    val belowActiveWarning = !isClubStructure && !isUnlimited && parsedCap in 1 until structure.activeMembersCount

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("capacity_edit_dialog_${structure.id}"),
        title = {
            MokText(
                text = if (isClubStructure) "وضعیت نمایش «${structure.title}»" else "ویرایش ظرفیت و وضعیت «${structure.title}»",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MokText(
                    text = "اعضای فعال فعلی: ${JalaliCalendar.toPersianDigits(structure.activeMembersCount.toString())} نفر • در انتظار: ${JalaliCalendar.toPersianDigits(structure.pendingRequestsCount.toString())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )
                if (isClubStructure) {
                    MokText(
                        text = "عضویت در کلوب‌ها آزاد و بدون محدودیت ظرفیت است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.Normal
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                val checked = !isUnlimited
                                isUnlimited = checked
                                if (checked) capacityText = "0" else if ((capacityText.toIntOrNull() ?: 0) <= 0) capacityText = "25"
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText("ظرفیت نامحدود (۰)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Checkbox(
                            checked = isUnlimited,
                            onCheckedChange = { checked ->
                                isUnlimited = checked
                                if (checked) capacityText = "0" else if ((capacityText.toIntOrNull() ?: 0) <= 0) capacityText = "25"
                            },
                            modifier = Modifier.testTag("capacity_unlimited_switch")
                        )
                    }
                    if (!isUnlimited) {
                        OutlinedTextField(
                            value = capacityText,
                            onValueChange = { capacityText = it.filter { ch -> ch.isDigit() } },
                            label = { MokText("ظرفیت کل (تعداد نفر)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("capacity_count_input")
                        )
                    }
                }
                if (belowActiveWarning) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = FestivalAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, FestivalAmber)
                    ) {
                        Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = FestivalAmber, modifier = Modifier.size(18.dp))
                            MokText(
                                text = "ظرفیت جدید از تعداد اعضای فعال فعلی کمتر است؛ پذیرش عضو جدید متوقف می‌شود.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { active = !active },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MokText(
                        text = if (structure.sectionType == SectionType.CLUB) "کلوب در بخش اجراها نمایش داده شود" else "ساختار فعال و قابل نمایش باشد",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(checked = active, onCheckedChange = { active = it })
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { membershipEnabled = !membershipEnabled },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MokText("پذیرش درخواست عضویت باز باشد", style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                    Checkbox(checked = membershipEnabled, onCheckedChange = { membershipEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        StructureSettingsUpdate(
                            sectionType = structure.sectionType,
                            sectionId = structure.id,
                            title = structure.title,
                            city = structure.city,
                            address = structure.address,
                            description = structure.description,
                            infrastructure = structure.infrastructure,
                            equipment = structure.equipment,
                            facilities = structure.facilities,
                            capacity = parsedCap,
                            active = active,
                            membershipEnabled = membershipEnabled,
                            expectedVersion = structure.version
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier.heightIn(min = 48.dp).testTag("capacity_save_confirm_btn")
            ) { MokText("ذخیره تغییرات ظرفیت", fontWeight = FontWeight.Normal) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("انصراف", color = TextPrimary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsClubWorkflowDialog(
    req: ClubExecutiveRequest,
    onDismiss: () -> Unit,
    onSaveWorkflow: (
        requestId: String,
        status: String,
        adminNote: String,
        trainingSupportNote: String,
        hallAssignment: String,
        scheduledDateTimeText: String,
        equipmentNeeds: String
    ) -> Unit
) {
    var status by remember(req.id) { mutableStateOf(req.status) }
    var note by remember(req.id) { mutableStateOf(req.adminNote) }
    var trainingNote by remember(req.id) { mutableStateOf(req.trainingSupportNote) }
    var hallAssignment by remember(req.id) { mutableStateOf(req.hallAssignment) }
    var scheduledDate by remember(req.id) { mutableStateOf(req.scheduledDateTimeText) }
    var equipmentNeeds by remember(req.id) { mutableStateOf(req.equipmentNeeds) }

    val stageChips = ClubPerformanceWorkflow.nineStages.map { it.key to it.labelFa } + listOf(
        "NEEDS_INFO" to "درخواست تکمیل اطلاعات",
        "REJECTED" to "ردشده"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("tools_exec_workflow_dialog"),
        title = { MokText("مدیریت ۹ مرحله‌ای: ${req.title}", color = TextPrimary, fontWeight = FontWeight.Normal) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokText("${req.clubTitle} • ${req.userName}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                stageChips.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (st, lbl) ->
                            FilterChip(
                                selected = status.equals(st, ignoreCase = true),
                                onClick = { status = st },
                                label = { MokText(lbl, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f).testTag("tools_exec_stage_$st")
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                OutlinedTextField(value = trainingNote, onValueChange = { trainingNote = it }, label = { MokText("یادداشت آموزش و آماده‌سازی MOK") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = equipmentNeeds, onValueChange = { equipmentNeeds = it }, label = { MokText("تجهیزات صوتی و فنی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hallAssignment, onValueChange = { hallAssignment = it }, label = { MokText("تالار / محل برگزاری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = scheduledDate, onValueChange = { scheduledDate = it }, label = { MokText("تاریخ و ساعت اجرا") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { MokText("توضیح مدیریت و تاریخچه اقدام") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveWorkflow(
                        req.id,
                        status,
                        note.trim(),
                        trainingNote.trim(),
                        hallAssignment.trim(),
                        scheduledDate.trim(),
                        equipmentNeeds.trim()
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier.heightIn(min = 48.dp).testTag("tools_exec_workflow_save_btn")
            ) { MokText("ذخیره مرحله") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { MokText("انصراف", color = TextPrimary) }
        }
    )
}

@Composable
fun ToolsPublishArchiveVideoDialog(
    req: ClubExecutiveRequest,
    onDismiss: () -> Unit,
    onPublish: (
        requestId: String,
        clubId: String,
        clubTitle: String,
        videoTitle: String,
        videoUrl: String,
        performersSummary: String,
        description: String
    ) -> Unit
) {
    var videoTitle by remember(req.id) { mutableStateOf("فیلم اجرای ${req.title}") }
    var videoUrl by remember(req.id) { mutableStateOf(req.publishedVideoUrl) }
    var performers by remember(req.id) {
        mutableStateOf(listOf(req.ensembleName, req.groupMembersSummary).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { req.userName })
    }
    var description by remember(req.id) { mutableStateOf(req.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("tools_publish_video_dialog"),
        title = { MokText("انتشار فیلم در آرشیو ${req.clubTitle}", color = TextPrimary, fontWeight = FontWeight.Normal) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = videoTitle, onValueChange = { videoTitle = it }, label = { MokText("عنوان ویدئوی اجرا *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { MokText("نشانی ویدئو (https://...) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = performers, onValueChange = { performers = it }, label = { MokText("اعضای اجراکننده") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات اجرا") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (videoTitle.trim().length >= 2 && videoUrl.trim().isNotBlank()) {
                        onPublish(req.id, req.clubId, req.clubTitle, videoTitle.trim(), videoUrl.trim(), performers.trim(), description.trim())
                        onDismiss()
                    }
                },
                enabled = videoTitle.trim().length >= 2 && videoUrl.trim().isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { MokText("انتشار در آرشیو") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { MokText("انصراف", color = TextPrimary) }
        }
    )
}

@Composable
fun ToolsManagedHallBannerDialog(
    initial: ManagedHallBanner,
    onDismiss: () -> Unit,
    onSave: (ManagedHallBanner) -> Unit
) {
    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var bannerUrl by remember(initial.id) { mutableStateOf(initial.bannerImageUrl) }
    var dateText by remember(initial.id) { mutableStateOf(initial.eventDateTimeText) }
    var address by remember(initial.id) { mutableStateOf(initial.address) }
    var ticketUrl by remember(initial.id) { mutableStateOf(initial.ticketUrl) }
    var desc by remember(initial.id) { mutableStateOf(initial.description) }
    var active by remember(initial.id) { mutableStateOf(initial.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("tools_hall_banner_dialog"),
        title = {
            MokText(
                text = if (initial.id.isBlank()) "افزودن زیرساخت و بنر تالار" else "ویرایش زیرساخت تالار",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان تالار / برنامه *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bannerUrl, onValueChange = { bannerUrl = it }, label = { MokText("لینک تصویر بنر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { MokText("تاریخ و ساعت برنامه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { MokText("نشانی تالار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ticketUrl, onValueChange = { ticketUrl = it }, label = { MokText("لینک تهیه بلیت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { MokText("توضیحات امکانات و صحنه") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    MokText("فعال و قابل نمایش", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isNotEmpty()) {
                        onSave(
                            initial.copy(
                                id = initial.id.ifBlank { "hall_${System.currentTimeMillis()}" },
                                title = title.trim(),
                                bannerImageUrl = bannerUrl.trim(),
                                eventDateTimeText = dateText.trim(),
                                address = address.trim(),
                                ticketUrl = ticketUrl.trim(),
                                description = desc.trim(),
                                active = active
                            )
                        )
                        onDismiss()
                    }
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { MokText("ذخیره") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { MokText("انصراف", color = TextPrimary) }
        }
    )
}
