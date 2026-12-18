package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import com.example.data.model.UnifiedMembershipAdminOverview
import com.example.data.model.UnifiedMembershipCountdown
import com.example.data.model.UnifiedMembershipRecord
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

private val AdminCategoryFilters = listOf(
    "ALL" to "همه",
    "PENDING" to "در انتظار بررسی",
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
    var showAuditLogs by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_phone_subscription_panel"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmWhite),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مدیریت عضویت‌ها، اشتراک‌های ۳۰ روزه و تأیید کارشناسی",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تمام درخواست‌ها (تشکل، کلوب، گروه‌نوازی، BTMO، کلینیک موسیقی و رویدادها) در همین بخش بررسی می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRunExpirySweep,
                        modifier = Modifier.testTag("admin_membership_sweep_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "بررسی انقضا و ارسال اعلان‌های ۵ روز پایانی",
                            tint = FestivalAmber
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("admin_membership_refresh_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DeepGold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "به‌روزرسانی فهرست عضویت‌ها",
                                tint = DarkBrown
                            )
                        }
                    }
                }
            }

            // KPI chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminKpiPill("کل", overview.counts.total, DarkBrown)
                AdminKpiPill("در انتظار", overview.counts.pending, DeepGold)
                AdminKpiPill("کلینیک", overview.counts.clinicPending, FestivalAmber)
                AdminKpiPill("دائمی فعال", overview.counts.activePermanent, SuccessGreen)
                AdminKpiPill("اشتراک فعال", overview.counts.activeSubscription, TraditionalJade)
                AdminKpiPill("۵ روز پایانی", overview.counts.expiringSoon, FestivalAmber)
                AdminKpiPill("منقضی", overview.counts.expired, ErrorRed)
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("جستجو با شماره موبایل، نام کاربر یا نوع عضویت") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_membership_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdminCategoryFilters.forEach { (key, label) ->
                    FilterChip(
                        selected = activeCategory == key,
                        onClick = { onCategoryChange(key) },
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_membership_filter_$key")
                    )
                }
            }

            if (overview.records.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentCream.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "درخواست یا اشتراکی در این دسته‌بندی یافت نشد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                overview.records.take(60).forEach { rec ->
                    AdminMembershipRequestCard(
                        record = rec,
                        serverTimeMs = if (overview.serverTimeMs > 0L) overview.serverTimeMs else System.currentTimeMillis(),
                        canManage = canManage,
                        onPerformAction = onPerformAction
                    )
                }
            }

            HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))
            TextButton(
                onClick = { showAuditLogs = !showAuditLogs },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_membership_toggle_audit")
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = DarkBrown, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (showAuditLogs) "مخفی‌کردن تاریخچه تغییرات (${JalaliCalendar.toPersianDigits(overview.auditLogs.size.toString())})"
                    else "مشاهده تاریخچه تغییرات و لاگ تأییدها (${JalaliCalendar.toPersianDigits(overview.auditLogs.size.toString())})",
                    color = DarkBrown
                )
            }

            if (showAuditLogs) {
                overview.auditLogs.take(25).forEach { log ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ParchmentCream.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${UnifiedMembershipCountdown.actionLabelFa(log.action)} • ${log.actorUsername.ifBlank { "system" }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${UnifiedMembershipCountdown.statusLabelFa(log.previousStatus)} ← ${UnifiedMembershipCountdown.statusLabelFa(log.newStatus)} ${if (log.note.isNotBlank()) "— ${log.note}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            if (log.createdAt.isNotBlank()) {
                                Text(
                                    text = JalaliCalendar.formatIsoDateTimeJalali(log.createdAt, log.createdAt),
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
}

@Composable
private fun AdminKpiPill(
    label: String,
    count: Int,
    accent: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = DarkBrown)
            Text(
                text = JalaliCalendar.toPersianDigits(count.toString()),
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminMembershipRequestCard(
    record: UnifiedMembershipRecord,
    serverTimeMs: Long,
    canManage: Boolean,
    onPerformAction: (recordId: String, action: String, note: String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ParchmentCream.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, GoldHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_membership_card_${record.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.userName.ifBlank { "کاربر بدون نام" },
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    // Phone number paired directly with the 30-day countdown pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = DeepGold, modifier = Modifier.size(14.dp))
                        Text(
                            text = JalaliCalendar.toPersianDigits(record.userPhone.ifBlank { "—" }),
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.SemiBold
                        )
                        SubscriptionCountdownBadge(
                            status = record.status,
                            requiresSubscription = record.requiresSubscription,
                            startAtMs = record.startAtMs,
                            endAtMs = record.endAtMs,
                            nowMs = serverTimeMs,
                            compact = true
                        )
                    }
                }
            }

            Text(
                text = "${record.entitlementTitleFa} • ${record.tier.labelFa}${if (record.isClinicRequest) " • کلینیک موسیقی" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown,
                fontWeight = FontWeight.Medium
            )

            if (record.startAtMs > 0L || record.endAtMs > 0L) {
                Text(
                    text = buildString {
                        if (record.startAtMs > 0L) append("شروع: ${JalaliCalendar.formatEpochJalaliDate(record.startAtMs)}")
                        if (record.startAtMs > 0L && record.endAtMs > 0L) append("  |  ")
                        if (record.endAtMs > 0L) append("پایان: ${JalaliCalendar.formatEpochJalaliDate(record.endAtMs)}")
                        if (record.renewalCount > 0) append("  |  تمدید: ${JalaliCalendar.toPersianDigits(record.renewalCount.toString())} بار")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            if (record.requestNote.isNotBlank()) {
                Text(
                    text = "یادداشت کاربر: ${record.requestNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            if (canManage) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (record.status == "PENDING" || record.status == "REJECTED") {
                        Button(
                            onClick = { onPerformAction(record.id, "APPROVE", "") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_action_approve_${record.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = WarmWhite)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تأیید")
                        }
                    }
                    if (!record.requiresSubscription && record.status != "ACTIVE") {
                        OutlinedButton(
                            onClick = { onPerformAction(record.id, "ACTIVATE_PERMANENT", "") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_action_perm_${record.id}")
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فعال‌سازی دائمی")
                        }
                    }
                    if (record.requiresSubscription) {
                        Button(
                            onClick = {
                                val action = if (record.status == "ACTIVE" || record.status == "EXPIRED") "RENEW_30D" else "ACTIVATE_30D"
                                onPerformAction(record.id, action, "")
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_action_30d_${record.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite)
                        ) {
                            Text(if (record.status == "ACTIVE" || record.status == "EXPIRED") "تمدید ۳۰ روزه" else "فعال‌سازی ۳۰ روزه")
                        }
                    }
                    if (record.status == "PENDING") {
                        OutlinedButton(
                            onClick = { onPerformAction(record.id, "REJECT", "") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_action_reject_${record.id}"),
                            border = BorderStroke(1.dp, ErrorRed)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("رد", color = ErrorRed)
                        }
                    }
                    if (record.status == "ACTIVE") {
                        OutlinedButton(
                            onClick = { onPerformAction(record.id, "DEACTIVATE", "") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_action_deactivate_${record.id}"),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f))
                        ) {
                            Text("غیرفعال‌سازی", color = ErrorRed)
                        }
                    }
                }
            }
        }
    }
}
