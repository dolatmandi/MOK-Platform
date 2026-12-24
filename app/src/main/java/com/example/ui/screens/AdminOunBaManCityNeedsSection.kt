package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.OunBaManCityNeedHistoryItem
import com.example.data.model.OunBaManCityNeedStatus
import com.example.data.model.OunBaManSubmittedNeedItem
import com.example.ui.theme.CreamBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

@Composable
private fun cityNeedStatusColor(status: OunBaManCityNeedStatus): Color = when (status) {
    OunBaManCityNeedStatus.NEW -> GoldAccent
    OunBaManCityNeedStatus.REVIEWING -> MokDeepNavy
    OunBaManCityNeedStatus.REVIEWED -> TraditionalJade
    OunBaManCityNeedStatus.FOLLOW_UP -> Color(0xFF8C5B1A)
    OunBaManCityNeedStatus.RESOLVED -> SuccessGreen
    OunBaManCityNeedStatus.ARCHIVED -> TextSecondary
}

private fun formatCityNeedDate(item: OunBaManSubmittedNeedItem): String {
    if (item.createdAtMs > 0L) {
        val jalaliDate = JalaliCalendar.formatEpochJalaliDate(item.createdAtMs)
        val jalaliTime = JalaliCalendar.formatEpochJalaliTime(item.createdAtMs)
        val combined = listOf(jalaliDate, jalaliTime).filter { it.isNotBlank() }.joinToString(" ساعت ")
        if (combined.isNotBlank()) return JalaliCalendar.toPersianDigits(combined)
    }
    return JalaliCalendar.toPersianDigits(item.createdAtText.ifBlank { "ثبت‌شده" })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOunBaManCityNeedsSection(
    submittedNeeds: List<OunBaManSubmittedNeedItem>,
    onRefresh: () -> Unit = {},
    onUpdateStatus: (needId: String, statusKey: String, adminNotes: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(true, "") }
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var showStatusFilters by remember { mutableStateOf(false) }
    var sortNewestFirst by remember { mutableStateOf(true) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val newCount = remember(submittedNeeds) {
        submittedNeeds.count { it.parsedStatus == OunBaManCityNeedStatus.NEW }
    }

    val filteredNeeds = remember(submittedNeeds, statusFilter, sortNewestFirst) {
        submittedNeeds
            .filter { statusFilter == "ALL" || it.parsedStatus.key == statusFilter }
            .let { list ->
                if (sortNewestFirst) list.sortedByDescending { it.createdAtMs }
                else list.sortedBy { it.createdAtMs }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_obm_city_needs_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MokText(
                    text = "نیازمندی‌های ثبت‌شده پویش «آن با من»",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = JalaliCalendar.toPersianDigits("${submittedNeeds.size} مورد کل • $newCount مورد جدید"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { sortNewestFirst = !sortNewestFirst },
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_obm_city_needs_sort_btn")
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp), tint = MokDeepNavy)
                    Spacer(Modifier.width(4.dp))
                    MokText(
                        text = if (sortNewestFirst) "جدیدترین" else "قدیمی‌ترین",
                        style = MaterialTheme.typography.labelSmall,
                        color = MokDeepNavy
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("admin_obm_city_needs_refresh_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی نیازمندی‌ها", tint = TraditionalJade)
                }
            }
        }

        // Compact toggle control for status filters (hidden by default to reduce clutter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeStatusLabel = remember(statusFilter) {
                if (statusFilter == "ALL") "همه"
                else OunBaManCityNeedStatus.fromKey(statusFilter).labelFa
            }
            OutlinedButton(
                onClick = { showStatusFilters = !showStatusFilters },
                border = BorderStroke(1.dp, if (statusFilter != "ALL") TraditionalJade else GoldHairline),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_obm_city_needs_status_toggle_btn")
            ) {
                Icon(
                    imageVector = if (showStatusFilters) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (statusFilter != "ALL") TraditionalJade else MokDeepNavy
                )
                Spacer(Modifier.width(4.dp))
                MokText(
                    text = if (showStatusFilters) "مخفی کردن فیلتر وضعیت" else "نمایش فیلتر وضعیت",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (statusFilter != "ALL") TraditionalJade else MokDeepNavy
                )
                if (statusFilter != "ALL") {
                    Spacer(Modifier.width(4.dp))
                    MokText(
                        text = "($activeStatusLabel)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade,
                        cmsEditable = false
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showStatusFilters,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            // All 7 statuses preserved: همه، جدید، در حال بررسی، بررسی‌شده، در حال پیگیری، تمام‌شده، بایگانی
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = statusFilter == "ALL",
                    onClick = { statusFilter = "ALL" },
                    label = {
                        MokText(
                            JalaliCalendar.toPersianDigits("همه (${submittedNeeds.size})"),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MokDeepNavy,
                        selectedLabelColor = WarmWhite
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                OunBaManCityNeedStatus.entries.forEach { st ->
                    val count = submittedNeeds.count { it.parsedStatus == st }
                    FilterChip(
                        selected = statusFilter == st.key,
                        onClick = { statusFilter = st.key },
                        label = {
                            MokText(
                                JalaliCalendar.toPersianDigits("${st.labelFa} ($count)"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cityNeedStatusColor(st),
                            selectedLabelColor = WarmWhite
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (filteredNeeds.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CreamBg,
                border = BorderStroke(1.dp, GoldHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_obm_city_needs_empty")
            ) {
                MokText(
                    text = if (submittedNeeds.isEmpty()) {
                        "هنوز نیازمندی‌ای در پویش «آن با من» ثبت نشده است."
                    } else {
                        "موردی با فیلتر وضعیت انتخاب‌شده یافت نشد."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            filteredNeeds.forEach { item ->
                AdminSubmittedCityNeedCard(
                    item = item,
                    expanded = expandedId == item.id,
                    onToggleExpand = {
                        expandedId = if (expandedId == item.id) null else item.id
                    },
                    onUpdateStatus = onUpdateStatus
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminSubmittedCityNeedCard(
    item: OunBaManSubmittedNeedItem,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onUpdateStatus: (needId: String, statusKey: String, adminNotes: String, onResult: (Boolean, String) -> Unit) -> Unit
) {
    val statusColor = cityNeedStatusColor(item.parsedStatus)
    var selectedStatus by remember(item.id, item.statusKey) { mutableStateOf(item.parsedStatus) }
    var notesDraft by remember(item.id, item.adminNotes) { mutableStateOf(item.adminNotes) }
    var saving by remember(item.id) { mutableStateOf(false) }
    var feedbackMsg by remember(item.id) { mutableStateOf<Pair<Boolean, String>?>(null) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(if (expanded) 1.4.dp else 1.dp, if (expanded) statusColor else GoldHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_obm_city_need_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact summary row (clickable to expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MokText(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        maxLines = if (expanded) 4 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = item.displayFullName,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        MokText(
                            text = "• ${formatCityNeedDate(item)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.14f)
                        ) {
                            MokText(
                                text = item.parsedStatus.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (item.isGuest) Color(0xFF7A6D5D).copy(alpha = 0.12f) else TraditionalJade.copy(alpha = 0.12f)
                        ) {
                            MokText(
                                text = if (item.isGuest) "مهمان" else "حساب کاربری",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isGuest) TextSecondary else TraditionalJade,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "بستن جزئیات" else "مشاهده جزئیات",
                    tint = MokDeepNavy,
                    modifier = Modifier.size(24.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = GoldHairline)

                    // 1. Identity & Contact
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CreamBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MokText(
                                text = "اطلاعات هویتی و تماس ثبت‌کننده",
                                style = MaterialTheme.typography.labelLarge,
                                color = MokDeepNavy,
                                fontWeight = FontWeight.Normal
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (item.isGuest) Icons.Default.PersonOutline else Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = TraditionalJade,
                                    modifier = Modifier.size(18.dp)
                                )
                                MokText(
                                    text = "${item.firstName} ${item.lastName}".trim().ifBlank { item.displayFullName },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = MokDeepNavy, modifier = Modifier.size(16.dp))
                                MokText(
                                    text = JalaliCalendar.toPersianDigits(item.phone.ifBlank { "ثبت نشده" }),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                            if (item.userId.isNotBlank()) {
                                MokText(
                                    text = "شناسه کاربری: ${item.userId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    // 2. Full Need Details
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MokText(
                            text = "عنوان کاستی موسیقی شهر",
                            style = MaterialTheme.typography.labelLarge,
                            color = MokDeepNavy,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = item.title.ifBlank { "—" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        MokText(
                            text = "تاریخ و ساعت ثبت: ${formatCityNeedDate(item)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        MokText(
                            text = "شرح کامل کاستی موسیقی شهر",
                            style = MaterialTheme.typography.labelLarge,
                            color = MokDeepNavy,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = item.description.ifBlank { "—" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        if (item.proposedSolution.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TraditionalJade.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    MokText(
                                        text = "پیشنهاد جبران، توانایی‌ها یا امکانات موردنیاز",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(
                                        text = item.proposedSolution,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // 3. Real Applicant History (ONLY from verified DB records)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MokDeepNavy.copy(alpha = 0.04f),
                        border = BorderStroke(1.dp, MokDeepNavy.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = MokDeepNavy, modifier = Modifier.size(18.dp))
                                MokText(
                                    text = "سابقه واقعی کاربر در پایگاه داده",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MokDeepNavy,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            val ctx = item.applicantContext
                            if (!ctx.hasAccount) {
                                MokText(
                                    text = "این نیازمندی بدون حساب کاربری (مهمان) ثبت شده است و سابقه حساب کاربری ندارد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                if (ctx.city.isNotBlank() || ctx.primaryInstrument.isNotBlank()) {
                                    val profileBits = buildList {
                                        if (ctx.city.isNotBlank()) add("شهر: ${ctx.city}")
                                        if (ctx.primaryInstrument.isNotBlank()) add("ساز/تخصص: ${ctx.primaryInstrument}")
                                    }.joinToString(" • ")
                                    MokText(profileBits, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                                if (!ctx.hasAnyHistory) {
                                    MokText(
                                        text = "برای این حساب کاربری تاکنون عضویت، مشارکت یا درخواست قبلی ثبت نشده است.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                } else {
                                    if (ctx.memberships.isNotEmpty()) {
                                        HistoryGroup("عضویت‌ها", ctx.memberships)
                                    }
                                    if (ctx.participations.isNotEmpty()) {
                                        HistoryGroup("مشارکت‌ها در رویدادها و پویش", ctx.participations)
                                    }
                                    if (ctx.previousRequests.isNotEmpty()) {
                                        HistoryGroup("درخواست‌های قبلی", ctx.previousRequests)
                                    }
                                }
                            }
                        }
                    }

                    // 4. Status & Admin Notes
                    HorizontalDivider(color = GoldHairline)
                    MokText(
                        text = "مدیریت وضعیت و یادداشت بررسی",
                        style = MaterialTheme.typography.labelLarge,
                        color = MokDeepNavy,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OunBaManCityNeedStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st; feedbackMsg = null },
                                label = { MokText(st.labelFa, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cityNeedStatusColor(st),
                                    selectedLabelColor = WarmWhite
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it; feedbackMsg = null },
                        label = { MokText("یادداشت داخلی مدیر") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_obm_city_need_notes_${item.id}")
                    )
                    Button(
                        onClick = {
                            if (saving) return@Button
                            saving = true
                            feedbackMsg = null
                            onUpdateStatus(item.id, selectedStatus.key, notesDraft.trim()) { ok, msg ->
                                saving = false
                                feedbackMsg = ok to msg.ifBlank {
                                    if (ok) "ذخیره شد." else "خطا در ذخیره تغییرات."
                                }
                            }
                        },
                        enabled = !saving,
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_obm_city_need_save_${item.id}")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText(if (saving) "در حال ذخیره..." else "ذخیره وضعیت و یادداشت", fontWeight = FontWeight.Normal)
                    }
                    feedbackMsg?.let { (ok, msg) ->
                        MokText(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ok) SuccessGreen else ErrorRed
                        )
                    }

                    // 5. Status History
                    if (item.statusHistory.isNotEmpty()) {
                        HorizontalDivider(color = GoldHairline)
                        MokText(
                            text = "تاریخچه تغییرات وضعیت",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        item.statusHistory.takeLast(6).reversed().forEach { ev ->
                            val stLabel = OunBaManCityNeedStatus.fromKey(ev.statusKey).labelFa
                            val evDate = if (ev.atMs > 0L) {
                                val d = JalaliCalendar.formatEpochJalaliDate(ev.atMs)
                                val t = JalaliCalendar.formatEpochJalaliTime(ev.atMs)
                                JalaliCalendar.toPersianDigits(listOf(d, t).filter { it.isNotBlank() }.joinToString(" ساعت "))
                            } else ""
                            MokText(
                                text = "• $stLabel ${if (evDate.isNotBlank()) "($evDate)" else ""}${if (ev.actorName.isNotBlank()) " — ${ev.actorName}" else ""}${if (ev.note.isNotBlank()) ": ${ev.note}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryGroup(title: String, items: List<OunBaManCityNeedHistoryItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        MokText(
            text = JalaliCalendar.toPersianDigits("$title (${items.size}):"),
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Normal
        )
        items.take(10).forEach { entry ->
            MokText(
                text = "• ${entry.title}${if (entry.status.isNotBlank()) " (${entry.status})" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
