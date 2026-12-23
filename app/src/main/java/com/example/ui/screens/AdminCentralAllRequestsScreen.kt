package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.CentralRequestItem
import com.example.data.model.CentralRequestsPayload
import com.example.data.model.FullAdminStatusLabels
import com.example.ui.theme.MokAdminPalette

@Composable
fun AdminCentralAllRequestsScreen(
    payload: CentralRequestsPayload,
    initialSectionFilter: String = "ALL",
    initialSubBranchFilter: String = "",
    isLoading: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onRefresh: (sectionKey: String, subBranchKey: String, status: String, search: String, sortBy: String) -> Unit,
    onAction: (
        item: CentralRequestItem,
        action: String,
        note: String,
        assignedTo: String,
        sectionFilter: String,
        subBranchFilter: String,
        statusFilter: String,
        searchFilter: String,
        sortBy: String,
        onDone: (Boolean) -> Unit
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    var sectionFilter by remember(initialSectionFilter) { mutableStateOf(initialSectionFilter.ifBlank { "ALL" }) }
    var subBranchFilter by remember(initialSubBranchFilter) { mutableStateOf(initialSubBranchFilter) }
    var statusFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("newest") }
    var selectedItem by remember { mutableStateOf<CentralRequestItem?>(null) }

    LaunchedEffect(sectionFilter, subBranchFilter, statusFilter, sortBy) {
        onRefresh(sectionFilter, subBranchFilter, statusFilter, searchQuery, sortBy)
    }

    val summary = payload.summary

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Surface(
            color = MokAdminPalette.Surface,
            border = BorderStroke(0.8.dp, MokAdminPalette.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("all_requests_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    Spacer(Modifier.width(4.dp))
                    MokText("بازگشت")
                }
                MokText(
                    text = "مدیریت تمامی درخواست‌ها (${summary.total})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MokAdminPalette.Navy900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = { onRefresh(sectionFilter, subBranchFilter, statusFilter, searchQuery, sortBy) },
                    modifier = Modifier.testTag("all_requests_refresh_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "تازه‌سازی فهرست درخواست‌ها", tint = MokAdminPalette.Navy800)
                }
            }
        }

        if (isLoading || isBusy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MokAdminPalette.Navy800,
                trackColor = MokAdminPalette.Navy100
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("all_requests_list"),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live summary counters
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryCounterChip("کل", summary.total, MokAdminPalette.Navy800) { statusFilter = "ALL" }
                    SummaryCounterChip("جدید", summary.newCount, MokAdminPalette.Danger) { statusFilter = "NEW" }
                    SummaryCounterChip("بررسی", summary.reviewingCount, MokAdminPalette.Warning) { statusFilter = "REVIEWING" }
                    SummaryCounterChip("تأییدشده", summary.approvedCount, MokAdminPalette.Success) { statusFilter = "APPROVED" }
                    SummaryCounterChip("ردشده", summary.rejectedCount, MokAdminPalette.Danger) { statusFilter = "REJECTED" }
                    SummaryCounterChip("تکمیل", summary.completedCount, MokAdminPalette.Info) { statusFilter = "COMPLETED" }
                    SummaryCounterChip("تکراری", summary.duplicateCount, MokAdminPalette.Warning) {}
                }
            }

            // Search bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        label = { MokText("جست‌وجو با نام، نام خانوادگی یا شماره تماس") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("all_requests_search_input")
                    )
                    Button(
                        onClick = { onRefresh(sectionFilter, subBranchFilter, statusFilter, searchQuery, sortBy) },
                        colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Navy800),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("all_requests_search_btn")
                    ) {
                        MokText("جست‌وجو")
                    }
                }
            }

            // Section filters
            item {
                val sectionFilters = if (payload.sections.isNotEmpty()) {
                    payload.sections
                } else {
                    listOf("ALL", "ENSEMBLES", "EVENTS", "WORKSHOPS", "ART_MUSIC", "EXHIBITIONS", "ORGANIZATIONS", "BASES", "MUSIC_CLINIC", "HOUSES", "HALLS", "CLUBS", "SPECIALIZED_CLUBS", "FEEDBACK")
                        .map { com.example.data.model.CentralRequestSectionFilter(it, if (it == "ALL") "همه بخش‌ها" else FullAdminStatusLabels.sectionLabel(it)) }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sectionFilters.forEach { sec ->
                        val count = if (sec.key == "ALL") summary.total else (summary.bySection[sec.key] ?: 0)
                        FilterChip(
                            selected = sectionFilter == sec.key,
                            onClick = {
                                sectionFilter = sec.key
                                subBranchFilter = ""
                            },
                            label = { MokText("${sec.titleFa} ($count)", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Status & sort chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "همه وضعیت‌ها",
                            "NEW" to "جدید",
                            "REVIEWING" to "در حال بررسی",
                            "APPROVED" to "تأییدشده",
                            "REJECTED" to "ردشده",
                            "COMPLETED" to "تکمیل‌شده",
                            "ARCHIVED" to "بایگانی‌شده"
                        ).forEach { (k, label) ->
                            FilterChip(
                                selected = statusFilter == k,
                                onClick = { statusFilter = k },
                                label = { MokText(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "newest" to "جدیدترین",
                            "oldest" to "قدیمی‌ترین",
                            "type" to "بر اساس بخش/نوع",
                            "status" to "بر اساس وضعیت"
                        ).forEach { (k, label) ->
                            FilterChip(
                                selected = sortBy == k,
                                onClick = { sortBy = k },
                                label = { MokText(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MokAdminPalette.DangerBg,
                        border = BorderStroke(1.dp, MokAdminPalette.DangerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(errorMessage, color = MokAdminPalette.Danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            if (payload.records.isEmpty() && !isLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MokAdminPalette.Surface,
                        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = "هیچ درخواستی با فیلترهای انتخاب‌شده یافت نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MokAdminPalette.TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(payload.records, key = { it.uid }) { item ->
                    CentralRequestRowCard(
                        item = item,
                        onClick = { selectedItem = item }
                    )
                }
            }
        }
    }

    selectedItem?.let { current ->
        CentralRequestDetailDialog(
            item = current,
            isBusy = isBusy,
            onDismiss = { selectedItem = null },
            onSubmitAction = { action, note, assignedTo ->
                onAction(
                    current,
                    action,
                    note,
                    assignedTo,
                    sectionFilter,
                    subBranchFilter,
                    statusFilter,
                    searchQuery,
                    sortBy
                ) { ok ->
                    if (ok) selectedItem = null
                }
            }
        )
    }
}

@Composable
private fun SummaryCounterChip(
    label: String,
    count: Int,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MokText(label, style = MaterialTheme.typography.labelSmall, color = MokAdminPalette.TextSecondary)
            MokText(count.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
private fun CentralRequestRowCard(
    item: CentralRequestItem,
    onClick: () -> Unit
) {
    val statusColor = when (item.status) {
        "APPROVED" -> MokAdminPalette.Success
        "REJECTED" -> MokAdminPalette.Danger
        "REVIEWING" -> MokAdminPalette.Warning
        "COMPLETED" -> MokAdminPalette.Info
        else -> MokAdminPalette.Navy800
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.8.dp, if (item.isDuplicate) MokAdminPalette.WarningBorder else MokAdminPalette.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("central_request_card_${item.sourceId}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = item.fullName.ifBlank { item.phone.ifBlank { "متقاضی" } },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MokAdminPalette.Navy900,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MokAdminPalette.SurfaceAlt,
                    border = BorderStroke(0.8.dp, statusColor)
                ) {
                    MokText(
                        text = FullAdminStatusLabels.toPersian(item.status),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            MokText(
                text = "${FullAdminStatusLabels.sectionLabel(item.sectionKey)} • ${item.title}",
                style = MaterialTheme.typography.bodySmall,
                color = MokAdminPalette.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = "${item.phone.ifBlank { "بدون شماره" }} | ${FullAdminStatusLabels.sourceLabel(item.sourceType)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MokAdminPalette.TextMuted
                )
                if (item.isDuplicate) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = "درخواست تکراری", tint = MokAdminPalette.Warning, modifier = Modifier.size(14.dp))
                        MokText("تکراری ×${item.duplicateCount}", style = MaterialTheme.typography.labelSmall, color = MokAdminPalette.Warning, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (item.assignedTo.isNotBlank()) {
                MokText(
                    text = "ارجاع‌شده به: ${item.assignedTo}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MokAdminPalette.Info
                )
            }
        }
    }
}

@Composable
private fun CentralRequestDetailDialog(
    item: CentralRequestItem,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitAction: (action: String, note: String, assignedTo: String) -> Unit
) {
    var note by remember(item.uid) { mutableStateOf(item.adminNote) }
    var assignedTo by remember(item.uid) { mutableStateOf(item.assignedTo) }
    var localError by remember(item.uid) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            MokText(
                text = item.fullName.ifBlank { "جزئیات درخواست" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokText("بخش: ${FullAdminStatusLabels.sectionLabel(item.sectionKey)} (${item.subBranchKey.ifBlank { "-" }})", style = MaterialTheme.typography.bodySmall)
                MokText("منبع واقعی: ${FullAdminStatusLabels.sourceLabel(item.sourceType)}", style = MaterialTheme.typography.bodySmall)
                MokText("شماره تماس: ${item.phone.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                MokText("وضعیت فعلی: ${FullAdminStatusLabels.toPersian(item.status)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                if (item.description.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MokAdminPalette.SurfaceAlt, modifier = Modifier.fillMaxWidth()) {
                        MokText(item.description, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                    }
                }
                OutlinedTextField(
                    value = assignedTo,
                    onValueChange = { assignedTo = it },
                    label = { MokText("ارجاع به مدیر / کارشناس") },
                    modifier = Modifier.fillMaxWidth().testTag("central_req_assignee_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        localError = ""
                    },
                    minLines = 2,
                    label = { MokText("یادداشت بررسی / علت رد (برای رد الزامی)") },
                    modifier = Modifier.fillMaxWidth().testTag("central_req_note_input")
                )
                if (localError.isNotBlank()) {
                    MokText(localError, color = MokAdminPalette.Danger, style = MaterialTheme.typography.labelSmall)
                }

                // Action buttons
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onSubmitAction("APPROVE", note, assignedTo) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Success),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("central_req_approve_btn")
                    ) { MokText("تأیید") }
                    Button(
                        onClick = {
                            if (note.isBlank()) {
                                localError = "برای رد درخواست، وارد کردن علت رد الزامی است."
                            } else {
                                onSubmitAction("REJECT", note, assignedTo)
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("central_req_reject_btn")
                    ) { MokText("رد") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onSubmitAction("REVIEWING", note, assignedTo) },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { MokText("در بررسی", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { onSubmitAction("COMPLETE", note, assignedTo) },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { MokText("تکمیل", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { onSubmitAction("ARCHIVE", note, assignedTo) },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { MokText("بایگانی", style = MaterialTheme.typography.labelSmall) }
                }

                if (item.history.isNotEmpty()) {
                    HorizontalDivider(color = MokAdminPalette.Border)
                    MokText("تاریخچه اقدامات:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    item.history.asReversed().forEach { h ->
                        MokText(
                            text = "• ${FullAdminStatusLabels.toPersian(h.newStatus)} توسط ${h.actor}${if (h.note.isNotBlank()) " — ${h.note}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.TextSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { MokText("بستن") }
        }
    )
}
