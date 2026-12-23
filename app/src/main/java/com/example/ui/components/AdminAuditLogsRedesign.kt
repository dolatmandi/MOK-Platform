package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAuditLog
import com.example.data.model.BackendAdminAccount
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokTypography
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TraditionalJade
import com.example.util.JalaliCalendar

private data class AdminAuditGroup(
    val actorKey: String,
    val userId: String,
    val fullName: String,
    val roleLabel: String,
    val phone: String,
    val latestLoginAt: String,
    val latestIp: String,
    val logs: List<AdminAuditLog>
)

private fun buildAdminAuditGroups(
    logs: List<AdminAuditLog>,
    admins: List<BackendAdminAccount>,
    sortNewestFirst: Boolean
): List<AdminAuditGroup> {
    val adminsByKey = mutableMapOf<String, BackendAdminAccount>()
    admins.forEach { acc ->
        if (acc.username.isNotBlank()) adminsByKey[acc.username.lowercase()] = acc
        if (acc.id.isNotBlank()) adminsByKey[acc.id.lowercase()] = acc
    }

    val grouped = logs.groupBy { log ->
        log.actorUsername.ifBlank { log.actorId.ifBlank { "system" } }.lowercase()
    }

    return grouped.entries.map { (key, entries) ->
        val sortedLogs = if (sortNewestFirst) {
            entries.sortedByDescending { it.createdAt }
        } else {
            entries.sortedBy { it.createdAt }
        }
        val first = sortedLogs.first()
        val acc = adminsByKey[key] ?: adminsByKey[first.actorId.lowercase()]
        val resolvedFullName = first.actorFullName.ifBlank {
            listOfNotNull(acc?.firstName?.takeIf { it.isNotBlank() }, acc?.lastName?.takeIf { it.isNotBlank() })
                .joinToString(" ")
                .ifBlank { acc?.displayTitle.orEmpty() }
                .ifBlank { first.actorUsername.ifBlank { "سیستم" } }
        }
        val resolvedPhone = first.actorPhone.ifBlank { acc?.phone.orEmpty() }
        val resolvedRole = acc?.roleLabelFa?.ifBlank { acc.role }.orEmpty()
            .ifBlank { first.actorRole.ifBlank { "—" } }
        val latestLogin = sortedLogs.firstOrNull { it.loginAt.isNotBlank() }?.loginAt
            ?: sortedLogs.firstOrNull { it.actionType.equals("ADMIN_LOGIN", true) }?.createdAt
            ?: ""
        val latestIp = sortedLogs.firstOrNull { it.ipAddress.isNotBlank() }?.ipAddress.orEmpty()
        val resolvedUserId = first.actorId.ifBlank { acc?.id.orEmpty() }.ifBlank { key }

        AdminAuditGroup(
            actorKey = key,
            userId = resolvedUserId,
            fullName = resolvedFullName,
            roleLabel = resolvedRole,
            phone = resolvedPhone,
            latestLoginAt = latestLogin,
            latestIp = latestIp,
            logs = sortedLogs
        )
    }.sortedByDescending { it.logs.firstOrNull()?.createdAt.orEmpty() }
}

/**
 * Compact expandable per-admin Security & Audit Logs list.
 * Collapsed row shows Full Name, Role/Position, and Phone Number.
 * Expanded card reveals real backend IP Address, User ID, Full Name, Role,
 * Login Date & Time, Action Type, Change Details, and Activity History.
 */
fun LazyListScope.adminAuditLogsRedesignedSection(
    auditLogs: List<AdminAuditLog>,
    backendAdmins: List<BackendAdminAccount>,
    onRefreshAuditLogs: () -> Unit
) {
    item(key = "audit_logs_header") {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = DarkBrown)
                Column {
                    MokText(
                        text = "گزارش ممیزی امنیتی مدیران (${JalaliCalendar.toPersianDigits(auditLogs.size.toString())})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "نمای فشرده به‌تفکیک مدیر • برای جزئیات روی هر ردیف بزنید",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                }
            }
            IconButton(
                onClick = onRefreshAuditLogs,
                modifier = Modifier.testTag("refresh_audit_logs_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی گزارش ممیزی", tint = DarkBrown)
            }
        }
    }

    item(key = "audit_logs_immutable_notice") {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MokAdminPalette.Navy50,
            border = BorderStroke(0.8.dp, MokAdminPalette.Navy700.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MokAdminPalette.Navy800,
                    modifier = Modifier.size(16.dp)
                )
                MokText(
                    text = "گزارش‌های امنیتی تنها از داده‌های واقعی سرور ثبت می‌شوند و غیرقابل ویرایش یا حذف هستند.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MokAdminPalette.Navy900
                )
            }
        }
    }

    item(key = "audit_logs_compact_list") {
        var searchQuery by remember { mutableStateOf("") }
        var actionFilter by remember { mutableStateOf("ALL") }
        var sortNewestFirst by remember { mutableStateOf(true) }
        val expandedKeys = remember { mutableStateMapOf<String, Boolean>() }

        val actionTypes = remember(auditLogs) {
            listOf("ALL") + auditLogs.map { it.actionType }.filter { it.isNotBlank() }.distinct().sorted()
        }

        val normQuery = searchQuery.trim().lowercase()
        val filteredLogs = remember(auditLogs, searchQuery, actionFilter) {
            auditLogs.filter { log ->
                val actionMatch = actionFilter == "ALL" || log.actionType.equals(actionFilter, ignoreCase = true)
                val queryMatch = normQuery.isEmpty() ||
                    "${log.actorFullName} ${log.actorUsername} ${log.actorPhone} ${log.actorRole} ${log.actorId} ${log.ipAddress} ${log.actionType} ${log.summary} ${log.changeDetails}".lowercase()
                        .contains(normQuery)
                actionMatch && queryMatch
            }
        }

        val groups = remember(filteredLogs, backendAdmins, sortNewestFirst) {
            buildAdminAuditGroups(filteredLogs, backendAdmins, sortNewestFirst)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { MokText("جستجو با نام، شماره تماس، نقش، آی‌پی یا نوع عملیات...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "پاک کردن جستجو")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audit_logs_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = sortNewestFirst,
                    onClick = { sortNewestFirst = !sortNewestFirst },
                    label = { MokText(if (sortNewestFirst) "جدیدترین اول" else "قدیمی‌ترین اول") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                actionTypes.take(10).forEach { act ->
                    FilterChip(
                        selected = actionFilter == act,
                        onClick = { actionFilter = act },
                        label = { MokText(if (act == "ALL") "همه عملیات‌ها" else act) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MokAdminPalette.Navy900,
                            selectedLabelColor = MokAdminPalette.TextOnNavy
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            if (groups.isEmpty()) {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    MokText(
                        text = if (auditLogs.isEmpty()) {
                            "هنوز رویدادی در گزارش ممیزی ثبت نشده است."
                        } else {
                            "رویدادی مطابق با جستجو یا فیلتر انتخاب‌شده یافت نشد."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                groups.forEach { group ->
                    val isExpanded = expandedKeys[group.actorKey] == true
                    AdminAuditGroupCard(
                        group = group,
                        expanded = isExpanded,
                        onToggle = { expandedKeys[group.actorKey] = !isExpanded }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAuditGroupCard(
    group: AdminAuditGroup,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) MokAdminPalette.Navy700 else MokAdminPalette.Border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audit_admin_card_${group.actorKey}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Collapsed compact row: Full Name, Role/Position, Phone Number
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(MokAdminPalette.Navy50, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = MokAdminPalette.Navy800,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    MokText(
                        text = group.fullName,
                        style = MokTypography.adminSectionTitle,
                        color = MokAdminPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MokText(
                        text = group.roleLabel,
                        style = MokTypography.bodySupporting,
                        color = MokAdminPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    MokText(
                        text = JalaliCalendar.toPersianDigits(group.phone.ifBlank { "ثبت‌نشده" }),
                        style = MokTypography.tableCell,
                        color = MokAdminPalette.TextSecondary,
                        maxLines = 1
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MokAdminPalette.Navy50
                ) {
                    MokText(
                        text = JalaliCalendar.toPersianDigits(group.logs.size.toString()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MokAdminPalette.Navy900,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "بستن جزئیات مدیر" else "باز کردن جزئیات مدیر",
                    tint = MokAdminPalette.Navy700
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MokAdminPalette.SurfaceAlt)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MokAdminPalette.Border, thickness = 0.7.dp)

                    // Required Admin Identity & Real Login Metadata
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MokAdminPalette.Surface,
                        border = BorderStroke(0.7.dp, MokAdminPalette.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MokAdminInfoRow("آدرس IP", group.latestIp.ifBlank { "ثبت‌نشده" })
                            MokAdminInfoRow("شناسه کاربری", group.userId)
                            MokAdminInfoRow("نام و نام خانوادگی", group.fullName)
                            MokAdminInfoRow("سمت / نقش", group.roleLabel)
                            MokAdminInfoRow("شماره تماس", JalaliCalendar.toPersianDigits(group.phone.ifBlank { "ثبت‌نشده" }))
                            MokAdminInfoRow(
                                "تاریخ و ساعت ورود",
                                if (group.latestLoginAt.isNotBlank()) {
                                    JalaliCalendar.formatIsoDateTimeJalali(group.latestLoginAt, group.latestLoginAt)
                                } else {
                                    "ثبت‌نشده"
                                }
                            )
                        }
                    }

                    MokText(
                        text = "تاریخچه فعالیت‌ها (${JalaliCalendar.toPersianDigits(group.logs.size.toString())} رکورد)",
                        style = MokTypography.adminLabel,
                        color = MokAdminPalette.Navy900
                    )

                    group.logs.take(50).forEach { log ->
                        val isFailure = log.result.equals("FAILURE", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MokAdminPalette.Surface,
                            border = BorderStroke(
                                0.8.dp,
                                if (isFailure) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MokAdminPalette.Border
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MokText(
                                        text = log.actionType.ifBlank { "ACTION" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MokAdminPalette.Navy900,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = if (isFailure) MaterialTheme.colorScheme.errorContainer else TraditionalJade.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        MokText(
                                            text = if (isFailure) "ناموفق / مسدود" else "موفق",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isFailure) MaterialTheme.colorScheme.error else TraditionalJade,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                val details = log.changeDetails.ifBlank { log.summary }
                                if (details.isNotBlank()) {
                                    MokText(
                                        text = "جزئیات تغییرات: $details",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                                if (log.targetType.isNotBlank() || log.targetId.isNotBlank()) {
                                    MokText(
                                        text = "هدف: ${log.targetType} (${log.targetId.ifBlank { "—" }})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MokAdminPalette.TextSecondary
                                    )
                                }
                                MokText(
                                    text = "IP: ${log.ipAddress.ifBlank { "ثبت‌نشده" }} • زمان: ${JalaliCalendar.formatIsoDateTimeJalali(log.createdAt, log.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
