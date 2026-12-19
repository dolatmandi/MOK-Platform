package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UnifiedMembershipAdminOverview
import com.example.data.model.UnifiedMembershipCountdown
import com.example.data.model.UnifiedMembershipRecord
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokTypography
import com.example.util.JalaliCalendar

private val AdminCategoryFilters = listOf(
    "ALL" to "همه",
    "PENDING" to "در انتظار بررسی",
    "RENEWAL_PENDING" to "تمدید در انتظار",
    "RENEWAL" to "تمدیدها",
    "ATLAS" to "پورتال آتلس‌ها",
    "ACTIVE" to "فعال",
    "REJECTED" to "ردشده",
    "EVENT_APPROVAL_ROLES" to "نقش‌های رویداد",
    "CLINIC_REQUESTS" to "کلینیک موسیقی",
    "PERMANENT" to "عضویت دائمی",
    "SUBSCRIPTION_30D" to "اشتراک ۳۰ روزه",
    "SUB_AND_APPROVAL" to "اشتراک + تأیید",
    "EXPIRING_SOON" to "رو به پایان (۵ روز)",
    "EXPIRED" to "منقضی‌شده"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPhoneSubscriptionPanel(
    overview: UnifiedMembershipAdminOverview,
    isLoading: Boolean,
    canManage: Boolean,
    activeCategory: String,
    searchQuery: String,
    onCategoryChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onRunExpirySweep: () -> Unit,
    onPerformAction: (recordId: String, action: String, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var panelExpanded by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var showAuditLogs by remember { mutableStateOf(false) }
    var activeRecord by remember { mutableStateOf<UnifiedMembershipRecord?>(null) }

    val effectiveNow = if (overview.serverTimeMs > 0L) overview.serverTimeMs else System.currentTimeMillis()

    MokAdminAccordionSection(
        title = "مدیریت عضویت‌ها، اشتراک‌های ۳۰ روزه و تأیید کارشناسی",
        subtitle = "بررسی اشتراک‌ها، کلینیک موسیقی و تمدیدهای دوره‌ای",
        expanded = panelExpanded,
        onToggle = { panelExpanded = !panelExpanded },
        icon = Icons.Default.Verified,
        countBadge = overview.counts.total,
        alertBadgeCount = overview.counts.pending,
        headerTag = "admin_phone_subscription_panel_header",
        modifier = modifier.testTag("admin_phone_subscription_panel"),
        trailingAction = {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("admin_membership_refresh_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MokAdminPalette.Navy700)
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "به‌روزرسانی فهرست عضویت‌ها",
                        tint = MokAdminPalette.Navy700,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        contentPaddingDp = 10
    ) {
        // KPI Strip + Sweep action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MokAdminKpiTile("کل", overview.counts.total, MokAdminPalette.Navy800)
            MokAdminKpiTile("در انتظار", overview.counts.pending, MokAdminPalette.Warning)
            MokAdminKpiTile("تمدید در انتظار", overview.counts.renewalPending, MokAdminPalette.Warning)
            MokAdminKpiTile("آتلس", overview.counts.atlasPending, MokAdminPalette.Info)
            MokAdminKpiTile("نقش رویداد", overview.counts.eventRolesPending, MokAdminPalette.Warning)
            MokAdminKpiTile("کلینیک", overview.counts.clinicPending, MokAdminPalette.Warning)
            MokAdminKpiTile("دائمی فعال", overview.counts.activePermanent, MokAdminPalette.Success)
            MokAdminKpiTile("اشتراک فعال", overview.counts.activeSubscription, MokAdminPalette.Info)
            MokAdminKpiTile("۵ روز پایانی", overview.counts.expiringSoon, MokAdminPalette.Warning)
            MokAdminKpiTile("منقضی", overview.counts.expired, MokAdminPalette.Danger)
            OutlinedButton(
                onClick = onRunExpirySweep,
                border = BorderStroke(0.8.dp, MokAdminPalette.Warning),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_membership_sweep_button")
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = "بررسی انقضا", tint = MokAdminPalette.Warning, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("اعلان انقضا", style = MokTypography.buttonSecondary, color = MokAdminPalette.Warning, fontWeight = FontWeight.Normal)
            }
        }

        // Compact Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("جست‌وجو با شماره، نام کاربر یا نوع عضویت...", style = MokTypography.bodySecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MokAdminPalette.Navy700, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_membership_search_input")
        )

        // Collapsible category filters
        MokAdminAccordionSection(
            title = "فیلتر دسته‌بندی اشتراک‌ها",
            expanded = filtersExpanded,
            onToggle = { filtersExpanded = !filtersExpanded },
            countBadge = if (activeCategory != "ALL") 1 else null,
            contentPaddingDp = 8
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AdminCategoryFilters.forEach { (key, label) ->
                    FilterChip(
                        selected = activeCategory == key,
                        onClick = { onCategoryChange(key) },
                        label = { Text(label, style = MokTypography.chipLabel) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_membership_filter_$key")
                    )
                }
            }
        }

        // Compact Excel-like Subscriptions Table
        if (overview.records.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MokAdminPalette.SurfaceAlt,
                border = BorderStroke(0.7.dp, MokAdminPalette.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "درخواست یا اشتراکی در این دسته‌بندی یافت نشد.",
                    style = MokTypography.bodySecondary,
                    color = MokAdminPalette.TextMuted,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MokAdminPalette.Surface,
                border = BorderStroke(0.8.dp, MokAdminPalette.BorderStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    Row(
                        modifier = Modifier.background(MokAdminPalette.Navy900).heightIn(min = 38.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SubHeaderCell("نام کاربر", 136.dp)
                        SubVerticalLine(MokAdminPalette.Navy700)
                        SubHeaderCell("شماره تماس", 118.dp)
                        SubVerticalLine(MokAdminPalette.Navy700)
                        SubHeaderCell("نوع عضویت / بخش", 156.dp)
                        SubVerticalLine(MokAdminPalette.Navy700)
                        SubHeaderCell("نوع درخواست", 114.dp)
                        SubVerticalLine(MokAdminPalette.Navy700)
                        SubHeaderCell("شروع", 96.dp)
                        SubVerticalLine(MokAdminPalette.Navy700)
                        SubHeaderCell("پایان", 96.dp)
                        SubVerticalLine(MokAdminPalette.Navy700)
                        SubHeaderCell("باقی‌مانده", 98.dp)
                        SubVerticalLine(MokAdminPalette.Navy700)
                        SubHeaderCell("وضعیت", 112.dp)
                    }
                    overview.records.take(80).forEachIndexed { idx, rec ->
                        val bg = if (idx % 2 == 0) MokAdminPalette.Surface else MokAdminPalette.SurfaceAlt
                        val effStatus = rec.effectiveUiStatus.ifBlank { rec.status }
                        val snap = UnifiedMembershipCountdown.compute(
                            status = rec.status,
                            requiresSubscription = rec.requiresSubscription,
                            startAtMs = rec.startAtMs,
                            endAtMs = rec.endAtMs,
                            nowMs = effectiveNow
                        )
                        val displayName = listOf(rec.firstName, rec.lastName)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { rec.userName.ifBlank { "بدون نام" } }
                        Row(
                            modifier = Modifier
                                .background(bg)
                                .heightIn(min = 48.dp)
                                .clickable { activeRecord = rec }
                                .testTag("admin_membership_card_${rec.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SubTextCell(displayName, 136.dp, MokAdminPalette.TextPrimary, bold = false)
                            SubVerticalLine()
                            Box(modifier = Modifier.width(118.dp).padding(horizontal = 6.dp)) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(JalaliCalendar.toPersianDigits(rec.userPhone.ifBlank { "—" }), style = MokTypography.tableCell, color = MokAdminPalette.TextSecondary, maxLines = 1)
                                }
                            }
                            SubVerticalLine()
                            SubTextCell(rec.entitlementTitleFa.ifBlank { rec.tier.labelFa }, 156.dp, MokAdminPalette.Navy700)
                            SubVerticalLine()
                            SubTextCell(
                                rec.requestKindLabelFa.ifBlank { UnifiedMembershipCountdown.requestKindLabelFa(rec.requestKind) },
                                114.dp,
                                MokAdminPalette.TextPrimary
                            )
                            SubVerticalLine()
                            SubTextCell(if (rec.startAtMs > 0L) JalaliCalendar.formatEpochJalaliDate(rec.startAtMs) else "—", 96.dp, MokAdminPalette.TextSecondary)
                            SubVerticalLine()
                            SubTextCell(if (rec.endAtMs > 0L) JalaliCalendar.formatEpochJalaliDate(rec.endAtMs) else "—", 96.dp, MokAdminPalette.TextSecondary)
                            SubVerticalLine()
                            Box(modifier = Modifier.width(98.dp).padding(horizontal = 4.dp)) {
                                val badgeRaw = when {
                                    snap.isExpired -> "EXPIRED"
                                    snap.isExpiringSoon -> "EXPIRING_SOON"
                                    else -> effStatus
                                }
                                val remText = when {
                                    !rec.requiresSubscription -> "دائمی"
                                    snap.isExpired -> "منقضی"
                                    snap.fullDays > 0 -> "${JalaliCalendar.toPersianDigits(snap.fullDays.toString())} روز"
                                    else -> "—"
                                }
                                MokAdminStatusBadge(remText, badgeRaw)
                            }
                            SubVerticalLine()
                            Box(modifier = Modifier.width(112.dp).padding(horizontal = 4.dp)) {
                                MokAdminStatusBadge(UnifiedMembershipCountdown.statusLabelFa(effStatus), effStatus)
                            }
                        }
                        HorizontalDivider(color = MokAdminPalette.GridLine, thickness = 0.7.dp)
                    }
                }
            }
        }

        // Collapsible Audit History
        MokAdminAccordionSection(
            title = "تاریخچه تغییرات و لاگ تأییدها",
            expanded = showAuditLogs,
            onToggle = { showAuditLogs = !showAuditLogs },
            icon = Icons.Default.History,
            countBadge = overview.auditLogs.size,
            headerTag = "admin_membership_toggle_audit",
            contentPaddingDp = 8
        ) {
            overview.auditLogs.take(25).forEach { log ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MokAdminPalette.SurfaceAlt,
                    border = BorderStroke(0.6.dp, MokAdminPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${UnifiedMembershipCountdown.actionLabelFa(log.action)} • ${log.actorUsername.ifBlank { "system" }}",
                            style = MokTypography.adminLabel,
                            color = MokAdminPalette.Navy900,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "${UnifiedMembershipCountdown.statusLabelFa(log.previousStatus)} ← ${UnifiedMembershipCountdown.statusLabelFa(log.newStatus)} ${if (log.note.isNotBlank()) "— ${log.note}" else ""}",
                            style = MokTypography.bodySupporting,
                            color = MokAdminPalette.TextSecondary
                        )
                        if (log.createdAt.isNotBlank()) {
                            Text(
                                text = JalaliCalendar.formatIsoDateTimeJalali(log.createdAt, log.createdAt),
                                style = MokTypography.bodySupporting,
                                color = MokAdminPalette.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }

    activeRecord?.let { rec ->
        SubscriptionActionDialog(
            record = rec,
            serverTimeMs = effectiveNow,
            canManage = canManage,
            onDismiss = { activeRecord = null },
            onPerformAction = { action, note ->
                onPerformAction(rec.id, action, note)
                activeRecord = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionActionDialog(
    record: UnifiedMembershipRecord,
    serverTimeMs: Long,
    canManage: Boolean,
    onDismiss: () -> Unit,
    onPerformAction: (action: String, note: String) -> Unit
) {
    var note by remember(record.id) { mutableStateOf("") }
    var rejectReasonMissing by remember(record.id) { mutableStateOf(false) }
    val effStatus = record.effectiveUiStatus.ifBlank { record.status }
    val isRenewalRequest = record.requestKind.equals("RENEWAL", ignoreCase = true)
    val snap = UnifiedMembershipCountdown.compute(
        status = record.status,
        requiresSubscription = record.requiresSubscription,
        startAtMs = record.startAtMs,
        endAtMs = record.endAtMs,
        nowMs = serverTimeMs
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MokAdminPalette.Surface,
                border = BorderStroke(1.dp, MokAdminPalette.BorderStrong),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 560.dp)
                    .testTag("admin_subscription_action_dialog")
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MokAdminPalette.Navy900)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val headerName = listOf(record.firstName, record.lastName)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { record.userName.ifBlank { "کاربر" } }
                        Column(Modifier.weight(1f)) {
                            Text(headerName, color = MokAdminPalette.TextOnNavy, fontWeight = FontWeight.Normal, style = MaterialTheme.typography.titleSmall)
                            Text(record.entitlementTitleFa, color = MokAdminPalette.TextOnNavyMuted, style = MokTypography.bodySupporting)
                        }
                        MokAdminStatusBadge(UnifiedMembershipCountdown.statusLabelFa(effStatus), effStatus)
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = MokAdminPalette.TextOnNavy)
                        }
                    }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (record.firstName.isNotBlank()) MokAdminInfoRow("نام", record.firstName)
                        if (record.lastName.isNotBlank()) MokAdminInfoRow("نام خانوادگی", record.lastName)
                        MokAdminInfoRow("شماره تماس", JalaliCalendar.toPersianDigits(record.userPhone.ifBlank { "—" }))
                        if (record.entitlementKey.contains("ATLAS", ignoreCase = true) && record.restrictedNationalId.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.Navy50,
                                border = BorderStroke(1.dp, MokAdminPalette.Navy700.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_atlas_restricted_national_id")
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "کد ملی متقاضی آتلس (دسترسی محدود کارشناس مجاز)",
                                        style = MokTypography.adminLabel,
                                        color = MokAdminPalette.Navy800,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Text(
                                        text = JalaliCalendar.toPersianDigits(record.restrictedNationalId),
                                        style = MokTypography.bodySecondary,
                                        color = MokAdminPalette.Navy900,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                        MokAdminInfoRow(
                            "نوع درخواست",
                            record.requestKindLabelFa.ifBlank { UnifiedMembershipCountdown.requestKindLabelFa(record.requestKind) }
                        )
                        MokAdminInfoRow("بخش و نوع دسترسی", "${record.entitlementTitleFa} • ${record.tier.labelFa}${if (record.isClinicRequest) " • کلینیک موسیقی" else ""}")
                        if (record.createdAt.isNotBlank()) {
                            MokAdminInfoRow("تاریخ ثبت درخواست", JalaliCalendar.formatIsoDateTimeJalali(record.createdAt, record.createdAt))
                        }
                        MokAdminInfoRow("اعتبار / باقی‌مانده", snap.labelFa)
                        if (record.startAtMs > 0L) MokAdminInfoRow("تاریخ شروع", JalaliCalendar.formatEpochJalaliDate(record.startAtMs))
                        if (record.endAtMs > 0L) MokAdminInfoRow("تاریخ پایان", JalaliCalendar.formatEpochJalaliDate(record.endAtMs))
                        if (record.btmoEligible && record.status == "ACTIVE") {
                            MokAdminInfoRow("دسترسی BTMO", record.btmoStatusLabelFa.ifBlank { "مجاز برای BTMO" })
                        }
                        if (record.requestNote.isNotBlank()) MokAdminInfoRow("یادداشت کاربر", record.requestNote)
                        if (record.rejectionReason.isNotBlank()) MokAdminInfoRow("علت رد ثبت‌شده", record.rejectionReason)
                        if (record.hasIdentityConflict) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.Warning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MokAdminPalette.Warning),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "هشدار مغایرت هویتی: اطلاعات ثبت‌شده در این درخواست با پروفایل پایه کاربر تفاوت دارد.",
                                    style = MokTypography.bodySupporting,
                                    color = MokAdminPalette.TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        if (canManage) {
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it; rejectReasonMissing = false },
                                label = { Text("توضیح کارشناس / علت رد (در صورت رد الزامی)") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_sub_note_input")
                            )
                            if (rejectReasonMissing) {
                                Text(
                                    text = "برای رد درخواست، لطفاً علت رد را در کادر بالا وارد کنید.",
                                    style = MokTypography.bodySupporting,
                                    color = MokAdminPalette.Danger,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (record.status == "PENDING" || record.status == "REJECTED") {
                                    Button(
                                        onClick = { onPerformAction("APPROVE", note.trim()) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Success, contentColor = MokAdminPalette.TextOnNavy),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_action_approve_${record.id}")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isRenewalRequest) "تأیید و تمدید ۳۰ روزه" else "تأیید و فعال‌سازی",
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                                if (!record.requiresSubscription && record.status != "ACTIVE") {
                                    OutlinedButton(
                                        onClick = { onPerformAction("ACTIVATE_PERMANENT", note.trim()) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_action_perm_${record.id}")
                                    ) {
                                        Text("فعال‌سازی دائمی", color = MokAdminPalette.Navy800, fontWeight = FontWeight.Normal)
                                    }
                                }
                                if (record.requiresSubscription && record.status != "PENDING") {
                                    Button(
                                        onClick = {
                                            val action = if (record.status == "ACTIVE" || record.status == "EXPIRED") "RENEW_30D" else "ACTIVATE_30D"
                                            onPerformAction(action, note.trim())
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Navy800, contentColor = MokAdminPalette.TextOnNavy),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_action_30d_${record.id}")
                                    ) {
                                        Text(
                                            text = if (record.status == "ACTIVE" || record.status == "EXPIRED") "تمدید ۳۰ روزه" else "فعال‌سازی ۳۰ روزه",
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                                if (record.status == "PENDING") {
                                    OutlinedButton(
                                        onClick = {
                                            if (note.trim().isEmpty()) {
                                                rejectReasonMissing = true
                                            } else {
                                                onPerformAction("REJECT", note.trim())
                                            }
                                        },
                                        border = BorderStroke(1.dp, MokAdminPalette.Danger),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_action_reject_${record.id}")
                                    ) {
                                        Text("رد درخواست", color = MokAdminPalette.Danger, fontWeight = FontWeight.Normal)
                                    }
                                }
                                if (record.status == "ACTIVE") {
                                    OutlinedButton(
                                        onClick = { onPerformAction("DEACTIVATE", note.trim()) },
                                        border = BorderStroke(1.dp, MokAdminPalette.Danger.copy(alpha = 0.7f)),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_action_deactivate_${record.id}")
                                    ) {
                                        Text("غیرفعال‌سازی", color = MokAdminPalette.Danger, fontWeight = FontWeight.Normal)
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
private fun SubVerticalLine(color: Color = MokAdminPalette.GridLine) {
    Box(modifier = Modifier.width(0.7.dp).height(40.dp).background(color))
}

@Composable
private fun SubHeaderCell(title: String, width: Dp) {
    Text(
        text = title,
        style = MokTypography.tableHeader,
        color = MokAdminPalette.TextOnNavy,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 6.dp)
    )
}

@Composable
private fun SubTextCell(text: String, width: Dp, color: Color, bold: Boolean = false) {
    Text(
        text = text.ifBlank { "—" },
        style = MokTypography.tableCell,
        fontWeight = if (bold) FontWeight.Normal else FontWeight.Normal,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 6.dp)
    )
}
