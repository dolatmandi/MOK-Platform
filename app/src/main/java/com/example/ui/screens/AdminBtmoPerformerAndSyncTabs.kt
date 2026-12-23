package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.data.model.BtmoSyncLogRecord
import com.example.data.model.EventPerformerApplicationRecord
import com.example.data.model.EventPerformerApplicationStatus
import com.example.ui.components.MokAdminStatusBadge
import com.example.ui.theme.DeepGold
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import androidx.compose.foundation.verticalScroll

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminBtmoPerformerApplicationsTab(
    applications: List<EventPerformerApplicationRecord>,
    canReview: Boolean,
    isSubmitting: Boolean,
    onRefresh: () -> Unit,
    onReviewApplication: (
        applicationId: String,
        status: String,
        reviewerNotes: String,
        rejectionReason: String
    ) -> Unit
) {
    var eventFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var reviewTarget by remember { mutableStateOf<Pair<EventPerformerApplicationRecord, String>?>(null) }
    var reviewerNotes by remember { mutableStateOf("") }

    val filtered = remember(applications, eventFilter, statusFilter) {
        applications.filter { app ->
            val evOk = eventFilter == "ALL" || app.eventKey.equals(eventFilter, ignoreCase = true)
            val stOk = statusFilter == "ALL" || app.status.wireValue == statusFilter
            evOk && stOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MokText(
                text = "درخواست‌های اجراکنندگان (مسابقه بی‌برنده و پنجره)",
                style = MaterialTheme.typography.titleSmall,
                color = MokAdminPalette.Navy900,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btmo_admin_perf_refresh_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                MokText("بروزرسانی")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ALL" to "همه رویدادها",
                "NO_WINNER_CONTEST" to "مسابقه بی‌برنده",
                "PANJEREH" to "رویداد پنجره"
            ).forEach { (k, label) ->
                FilterChip(
                    selected = eventFilter == k,
                    onClick = { eventFilter = k },
                    label = { MokText(label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btmo_admin_perf_ev_$k")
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
                "ALL" to "همه وضعیت‌ها",
                "SUBMITTED" to "ثبت‌شده",
                "UNDER_REVIEW" to "در حال بررسی",
                "APPROVED" to "تأییدشده",
                "NEEDS_CORRECTION" to "نیازمند اصلاح",
                "REJECTED" to "ردشده"
            ).forEach { (k, label) ->
                FilterChip(
                    selected = statusFilter == k,
                    onClick = { statusFilter = k },
                    label = { MokText(label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btmo_admin_perf_st_$k")
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = "درخواست اجراکنندگی با این فیلتر یافت نشد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MokAdminPalette.Navy700,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { app ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btmo_admin_perf_card_${app.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(
                                    text = app.eventTitleFa.ifBlank { app.eventKey },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MokAdminPalette.Navy900,
                                    fontWeight = FontWeight.SemiBold
                                )
                                MokText(
                                    text = "${app.applicantFullName.ifBlank { "متقاضی" }} • ${JalaliCalendar.toPersianDigits(app.applicantPhone)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MokAdminPalette.Navy800
                                )
                            }
                            MokAdminStatusBadge(
                                label = app.status.titleFa,
                                rawStatus = when (app.status) {
                                    EventPerformerApplicationStatus.APPROVED -> "APPROVED"
                                    EventPerformerApplicationStatus.REJECTED -> "REJECTED"
                                    EventPerformerApplicationStatus.UNDER_REVIEW -> "REVIEWING"
                                    else -> "NEW"
                                }
                            )
                        }
                        if (app.membershipId.isNotBlank()) {
                            MokText(
                                text = "عضویت تأییدشده BTMO: ${app.membershipId} (${app.membershipRole.ifBlank { "عضو" }})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TraditionalJade
                            )
                        }
                        val details = listOfNotNull(
                            app.instrumentOrSkill.takeIf { it.isNotBlank() }?.let { "ساز/تخصص: $it" },
                            app.applicantCity.takeIf { it.isNotBlank() }?.let { "شهر: $it" },
                            app.preferredSlot.takeIf { it.isNotBlank() }?.let { "تاریخ پیشنهادی: $it" }
                        ).joinToString(" • ")
                        if (details.isNotBlank()) {
                            MokText(details, style = MaterialTheme.typography.bodySmall, color = MokAdminPalette.Navy700)
                        }
                        if (app.experience.isNotBlank() || app.notes.isNotBlank()) {
                            MokText(
                                text = app.experience.ifBlank { app.notes },
                                style = MaterialTheme.typography.bodySmall,
                                color = MokAdminPalette.Navy800
                            )
                        }
                        if (app.reviewerName.isNotBlank()) {
                            MokText(
                                text = "بررسی‌کننده: ${app.reviewerName} (${app.reviewerRole})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MokAdminPalette.Navy600
                            )
                        }
                        if (app.reviewerNotes.isNotBlank()) {
                            MokText(
                                text = "یادداشت کارشناس: ${app.reviewerNotes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MokAdminPalette.Navy700
                            )
                        }
                        if (app.rejectionReason.isNotBlank()) {
                            MokText(
                                text = "دلیل رد: ${app.rejectionReason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StageBurgundy
                            )
                        }
                        if (canReview) {
                            HorizontalDivider(color = MokAdminPalette.Navy100)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { reviewerNotes = ""; reviewTarget = app to "UNDER_REVIEW" },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.HourglassTop, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("بررسی")
                                }
                                Button(
                                    onClick = { reviewerNotes = ""; reviewTarget = app to "APPROVED" },
                                    enabled = !isSubmitting,
                                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("تأیید")
                                }
                                OutlinedButton(
                                    onClick = { reviewerNotes = ""; reviewTarget = app to "NEEDS_CORRECTION" },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("اصلاح")
                                }
                                Button(
                                    onClick = { reviewerNotes = ""; reviewTarget = app to "REJECTED" },
                                    enabled = !isSubmitting,
                                    colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("رد")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pending = reviewTarget
    if (pending != null) {
        val (app, nextStatus) = pending
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = {
                MokText(
                    when (nextStatus) {
                        "APPROVED" -> "تأیید درخواست اجراکنندگی"
                        "REJECTED" -> "رد درخواست اجراکنندگی"
                        "NEEDS_CORRECTION" -> "درخواست اصلاح اطلاعات"
                        else -> "در دست بررسی"
                    }
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                OutlinedTextField(
                    value = reviewerNotes,
                    onValueChange = { reviewerNotes = it },
                    label = { MokText(if (nextStatus == "REJECTED") "دلیل رد درخواست" else "یادداشت کارشناس") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btmo_admin_perf_review_note_input")
                )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewApplication(
                            app.id,
                            nextStatus,
                            reviewerNotes.trim(),
                            if (nextStatus == "REJECTED") reviewerNotes.trim() else ""
                        )
                        reviewTarget = null
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btmo_admin_perf_review_confirm_btn")
                ) {
                    MokText("ثبت نتیجه")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { reviewTarget = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    MokText("انصراف")
                }
            }
        )
    }
}

@Composable
internal fun AdminBtmoSyncLogsTab(
    logs: List<BtmoSyncLogRecord>,
    canRetry: Boolean,
    onRefresh: () -> Unit,
    onRetryLog: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                Icon(Icons.Default.Sync, contentDescription = null, tint = MokDeepNavy, modifier = Modifier.size(18.dp))
                MokText(
                    text = "لاگ همگام‌سازی BTMO ← MOK",
                    style = MaterialTheme.typography.titleSmall,
                    color = MokAdminPalette.Navy900
                )
            }
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btmo_admin_sync_refresh_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                MokText("بروزرسانی")
            }
        }

        if (logs.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = "هنوز رویداد همگام‌سازی ثبت نشده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MokAdminPalette.Navy700,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            logs.forEach { log ->
                val isFailed = log.status.equals("FAILED", ignoreCase = true)
                val badgeColor = when {
                    log.status.equals("SUCCESS", ignoreCase = true) -> TraditionalJade
                    isFailed -> StageBurgundy
                    else -> DeepGold
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btmo_sync_log_${log.id}")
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
                                text = "${log.operation} (${log.membershipStatus})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MokAdminPalette.Navy900,
                                modifier = Modifier.weight(1f)
                            )
                            MokText(
                                text = log.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor
                            )
                        }
                        MokText(
                            text = "کاربر: ${log.userId} • مرجع: ${log.referenceId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.Navy700
                        )
                        if (log.errorMessage.isNotBlank()) {
                            MokText(
                                text = "خطا: ${log.errorMessage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StageBurgundy
                            )
                        }
                        if (isFailed && canRetry) {
                            OutlinedButton(
                                onClick = { onRetryLog(log.id) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_sync_retry_${log.id}")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تلاش مجدد همگام‌سازی")
                            }
                        }
                    }
                }
            }
        }
    }
}
