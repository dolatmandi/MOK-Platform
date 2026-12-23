package com.example.ui.components

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MEMBERSHIP_VALIDITY_DAYS
import com.example.data.model.MEMBERSHIP_VALIDITY_MS
import com.example.data.model.MembershipDetailDossier
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.UnifiedMembershipRow
import com.example.data.repository.UnifiedAdminProjectionHelper
import com.example.ui.screens.ProfileAvatarImage
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.ServerClock

@Composable
fun MembershipDossierDialog(
    row: UnifiedMembershipRow,
    dossier: MembershipDetailDossier?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onOpenUserCrmProfile: ((String) -> Unit)? = null,
    onApprove: (() -> Unit)? = null,
    onReject: (() -> Unit)? = null,
    onRenew: (() -> Unit)? = null,
    onRevoke: (() -> Unit)? = null
) {
    val resolved = dossier?.membership?.takeIf { it.id == row.id } ?: row
    val userSummary = dossier?.userProfile
    val priorList = dossier?.priorMemberships.orEmpty()
    val auditLogs = dossier?.auditLogs.orEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss
        ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WarmWhite,
            border = BorderStroke(1.2.dp, GoldAccent),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp)
                .padding(vertical = 14.dp)
                .testTag("membership_dossier_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(color = MokDeepNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ProfileAvatarImage(
                                avatarUrl = resolved.userAvatarUrl,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape),
                                applyDefaultTag = false
                            )
                            Column {
                                MokText(
                                    text = "پرونده عضویت • ${resolved.userName.ifBlank { resolved.userId }}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = "${resolved.sectionTitle} (${resolved.mainCategoryLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmWhite.copy(alpha = 0.85f)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("membership_dossier_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پرونده", tint = WarmWhite)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isLoading) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = DeepGold)
                        }
                    }

                    // Profile + Status summary
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MokText(
                                text = "اطلاعات متقاضی و ساختار درخواستی",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            val phoneNote = if (resolved.piiMasked) "${resolved.userPhone} (محدودیت نقش)" else resolved.userPhone.ifBlank { "—" }
                            MokText("نام و نام خانوادگی: ${userSummary?.fullName?.ifBlank { resolved.userName } ?: resolved.userName}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            MokText("شماره تماس: $phoneNote", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            MokText("بخش درخواستی: ${resolved.sectionTitle}", style = MaterialTheme.typography.bodySmall, color = DeepGold, fontWeight = FontWeight.Normal)
                            MokText("دسته اصلی و زیرمجموعه: ${resolved.mainCategoryLabel}${if (resolved.subCategoryLabel.isNotBlank()) " / ${resolved.subCategoryLabel}" else ""}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            if (resolved.createdAt.isNotBlank()) {
                                MokText("تاریخ و ساعت ثبت: ${JalaliCalendar.formatIsoDateTimeJalali(resolved.createdAt)} (${resolved.elapsedTimeLabel})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            MokText("وضعیت فعلی: ${resolved.status.persianLabel}", style = MaterialTheme.typography.labelLarge, color = statusAccentColor(resolved.status), fontWeight = FontWeight.Normal)
                            if (resolved.startAt.isNotBlank() || resolved.endAt.isNotBlank()) {
                                MokText(
                                    text = "بازه اعتبار ۳۰ روزه: ${JalaliCalendar.formatIsoDateTimeJalali(resolved.startAt, "—")} تا ${JalaliCalendar.formatIsoDateTimeJalali(resolved.endAt, "—")} (${JalaliCalendar.toPersianDigits(resolved.daysRemaining.toString())} روز باقیمانده)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            if (resolved.requestNote.isNotBlank()) {
                                MokText("توضیح متقاضی: ${resolved.requestNote}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            if (resolved.rejectionReason.isNotBlank()) {
                                MokText("دلیل رد: ${resolved.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                            }
                            if (resolved.cancellationReason.isNotBlank()) {
                                MokText("دلیل لغو: ${resolved.cancellationReason}", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                            }
                            if (onOpenUserCrmProfile != null) {
                                OutlinedButton(
                                    onClick = { onOpenUserCrmProfile(resolved.userId) },
                                    border = BorderStroke(1.dp, ClassicalNavy),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("dossier_open_user_crm_btn")
                                ) {
                                    Icon(Icons.Default.Badge, contentDescription = null, tint = ClassicalNavy)
                                    Spacer(Modifier.width(6.dp))
                                    MokText("مشاهده پرونده کامل کاربر در CRM", color = ClassicalNavy, fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                    }

                    // Prior & sibling memberships
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MokText(
                                text = "سایر عضویت‌ها و سوابق قبلی کاربر (${JalaliCalendar.toPersianDigits(priorList.size.toString())})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            if (priorList.isEmpty()) {
                                MokText("عضویت دیگری برای این کاربر ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = DarkBrown.copy(alpha = 0.75f))
                            } else {
                                priorList.take(8).forEach { prev ->
                                    MokText(
                                        text = "• ${prev.sectionTitle} (${prev.mainCategoryLabel}) — ${prev.status.persianLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Renewal history
                    if (resolved.renewalHistory.isNotEmpty()) {
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MokText(
                                    text = "سوابق تمدید عضویت (${JalaliCalendar.toPersianDigits(resolved.renewalCount.toString())} بار)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                resolved.renewalHistory.forEach { ren ->
                                    MokText(
                                        text = "• ${JalaliCalendar.formatIsoDateTimeJalali(ren.renewedAt)} توسط ${ren.renewedBy.ifBlank { "مدیر" }} (+${ren.durationDays} روز${if (ren.preservedRemainingDays > 0) "، حفظ ${ren.preservedRemainingDays} روز باقیمانده" else ""})${if (ren.reason.isNotBlank()) " — ${ren.reason}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Audit log
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MokText(
                                text = "تاریخچه تغییرات و ممیزی (${JalaliCalendar.toPersianDigits(auditLogs.size.toString())})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            if (auditLogs.isEmpty()) {
                                MokText("هنوز رویدادی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = DarkBrown.copy(alpha = 0.75f))
                            } else {
                                auditLogs.take(12).forEach { log ->
                                    MokText(
                                        text = "• ${log.action} (${log.previousStatus.ifBlank { "—" }} ← ${log.newStatus}) توسط ${log.actorUsername} • ${JalaliCalendar.formatIsoDateTimeJalali(log.createdAt)}${if (log.note.isNotBlank()) " | ${log.note}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (resolved.status.isPendingBucket && onApprove != null) {
                        Button(
                            onClick = onApprove,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            MokText("تأیید ۳۰ روزه")
                        }
                    }
                    if (resolved.status.isPendingBucket && onReject != null) {
                        Button(
                            onClick = onReject,
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            MokText("رد درخواست")
                        }
                    }
                    if ((resolved.status == SectionMembershipStatus.ACTIVE || resolved.status == SectionMembershipStatus.EXPIRED) && onRenew != null) {
                        Button(
                            onClick = onRenew,
                            colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Autorenew, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            MokText("تمدید ۳۰ روزه")
                        }
                    }
                    if (resolved.status == SectionMembershipStatus.ACTIVE && onRevoke != null) {
                        OutlinedButton(
                            onClick = onRevoke,
                            border = BorderStroke(1.dp, ErrorRed),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, tint = ErrorRed)
                            Spacer(Modifier.width(4.dp))
                            MokText("لغو عضویت", color = ErrorRed)
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun MembershipRejectReasonDialog(
    userName: String,
    sectionTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reasonInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("membership_reject_reason_dialog"),
        title = {
            MokText(
                text = "رد درخواست عضویت • $userName",
                color = ErrorRed,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MokText(
                    text = "بخش: $sectionTitle\nبرای رد درخواست عضویت، ذکر دلیل برای ثبت در پرونده و ممیزی الزامی است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = {
                        reasonInput = it
                        if (it.trim().isNotBlank()) showError = false
                    },
                    isError = showError,
                    label = { MokText("دلیل رد درخواست (الزامی)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("membership_reject_reason_input")
                )
                if (showError) {
                    MokText(
                        text = "لطفاً دلیل رد درخواست را وارد کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorRed,
                        modifier = Modifier.testTag("membership_reject_reason_error")
                    )
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = reasonInput.trim()
                    if (clean.isBlank()) {
                        showError = true
                    } else {
                        onConfirm(clean)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                modifier = Modifier.testTag("membership_reject_confirm_btn")
            ) {
                MokText("ثبت رد درخواست", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف", color = TextPrimary) }
        }
    )
}

@Composable
fun MembershipRevokeReasonDialog(
    userName: String,
    sectionTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reasonInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("membership_revoke_reason_dialog"),
        title = {
            MokText(
                text = "لغو عضویت • $userName",
                color = ErrorRed,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MokText(
                    text = "با لغو عضویت در «$sectionTitle»، فقط دسترسی کاربر به همین ساختار قطع می‌شود و حساب کاربری یا عضویت سایر ساختارهای او بدون تغییر باقی می‌ماند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = { reasonInput = it },
                    label = { MokText("دلیل لغو عضویت") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("membership_revoke_reason_input")
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reasonInput.trim().ifBlank { "لغو عضویت توسط مدیر" }) },
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                modifier = Modifier.testTag("membership_revoke_confirm_btn")
            ) {
                MokText("لغو عضویت همین بخش", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف", color = TextPrimary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MembershipRenewDialog(
    row: UnifiedMembershipRow,
    onDismiss: () -> Unit,
    onConfirm: (durationDays: Int, reason: String) -> Unit
) {
    var selectedDays by remember(row.id) { mutableIntStateOf(MEMBERSHIP_VALIDITY_DAYS) }
    var noteInput by remember(row.id) { mutableStateOf("") }

    val nowMs = ServerClock.nowMs()
    val (previewStartMs, previewEndMs, preservedDays) = UnifiedAdminProjectionHelper.computeRenewalDates(
        item = row.toSectionMembershipItem(),
        durationDays = selectedDays,
        nowMs = nowMs
    )
    val startJalali = JalaliCalendar.epochMsToJalaliParts(previewStartMs).formattedDate()
    val endJalali = JalaliCalendar.epochMsToJalaliParts(previewEndMs).formattedDate()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("membership_renew_dialog"),
        title = {
            MokText(
                text = "تمدید عضویت • ${row.userName.ifBlank { row.userId }}",
                color = TraditionalJade,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MokText(
                    text = "بخش: ${row.sectionTitle} (${row.mainCategoryLabel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TraditionalJade.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (preservedDays > 0) {
                            MokText(
                                text = "تمدید زودهنگام: ${JalaliCalendar.toPersianDigits(preservedDays.toString())} روز باقیمانده حفظ و به مدت جدید اضافه می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TraditionalJade,
                                fontWeight = FontWeight.Normal
                            )
                        } else {
                            MokText(
                                text = "شروع دوره جدید ${JalaliCalendar.toPersianDigits(selectedDays.toString())} روزه از امروز.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        MokText(
                            text = "شروع اعتبار: $startJalali\nپایان جدید اعتبار: $endJalali",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to "۳۰ روز", 60 to "۶۰ روز", 90 to "۹۰ روز").forEach { (days, label) ->
                        FilterChip(
                            selected = selectedDays == days,
                            onClick = { selectedDays = days },
                            label = { MokText(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { MokText("توضیح تمدید (اختیاری)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("membership_renew_reason_input")
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedDays, noteInput.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                modifier = Modifier.testTag("membership_renew_confirm_btn")
            ) {
                MokText("تأیید و تمدید", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف", color = TextPrimary) }
        }
    )
}

@Composable
fun MembershipHistoryDialog(
    row: UnifiedMembershipRow,
    auditLogs: List<SectionMembershipAuditLog>,
    onDismiss: () -> Unit
) {
    val itemLogs = remember(row.id, auditLogs) { auditLogs.filter { it.membershipId == row.id } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("membership_history_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.History, contentDescription = null, tint = DeepGold)
                MokText("تاریخچه عضویت • ${row.userName.ifBlank { row.userId }}", color = TextPrimary, fontWeight = FontWeight.Normal)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokText("${row.sectionTitle} (${row.mainCategoryLabel})", style = MaterialTheme.typography.bodySmall, color = DeepGold, fontWeight = FontWeight.Normal)
                MokText(
                    text = "تعداد تمدیدها: ${JalaliCalendar.toPersianDigits(row.renewalCount.toString())} بار",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
                if (row.renewalHistory.isNotEmpty()) {
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                    MokText("سوابق تمدید:", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                    row.renewalHistory.forEach { ren ->
                        MokText(
                            text = "• ${JalaliCalendar.formatIsoDateTimeJalali(ren.renewedAt)} — ${ren.renewedBy.ifBlank { "مدیر" }} (${ren.durationDays} روز) | پایان جدید: ${JalaliCalendar.formatIsoDateTimeJalali(ren.newEndAt)}${if (ren.reason.isNotBlank()) "\n  دلیل: ${ren.reason}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
                HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                MokText("ممیزی رویدادها:", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                if (itemLogs.isEmpty()) {
                    MokText("رویداد ممیزی جداگانه‌ای یافت نشد.", style = MaterialTheme.typography.bodySmall, color = DarkBrown.copy(alpha = 0.7f))
                } else {
                    itemLogs.forEach { log ->
                        MokText(
                            text = "• ${log.action} (${log.previousStatus.ifBlank { "—" }} ← ${log.newStatus}) • ${log.actorUsername} • ${JalaliCalendar.formatIsoDateTimeJalali(log.createdAt)}${if (log.note.isNotBlank()) " — ${log.note}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { MokText("بستن", color = TextPrimary) }
        }
    )
}

@Composable
fun BulkMembershipActionDialog(
    selectedCount: Int,
    action: SectionManagementAction,
    onDismiss: () -> Unit,
    onConfirm: (note: String) -> Unit
) {
    var noteInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val requiresReason = action == SectionManagementAction.REJECT

    val accent = when (action) {
        SectionManagementAction.APPROVE, SectionManagementAction.RENEW -> SuccessGreen
        SectionManagementAction.REJECT, SectionManagementAction.REVOKE -> ErrorRed
        SectionManagementAction.REVIEW, SectionManagementAction.SUSPEND -> ClassicalNavy
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("bulk_membership_action_dialog"),
        title = {
            MokText(
                text = "عملیات گروهی: ${action.buttonLabel} (${JalaliCalendar.toPersianDigits(selectedCount.toString())} مورد)",
                color = accent,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val info = when (action) {
                    SectionManagementAction.APPROVE -> "تمام درخواست‌های انتخاب‌شده با اعتبار ۳۰ روزه تأیید و فعال می‌شوند."
                    SectionManagementAction.RENEW -> "اعتبار ۳۰ روزه برای تمام موارد انتخاب‌شده تمدید می‌شود."
                    SectionManagementAction.REJECT -> "تمام درخواست‌های انتخاب‌شده رد می‌شوند. ثبت دلیل الزامی است."
                    SectionManagementAction.REVOKE -> "عضویت موارد انتخاب‌شده بدون حذف حساب کاربری لغو می‌شود."
                    else -> "تغییر وضعیت برای موارد انتخاب‌شده اعمال می‌شود."
                }
                MokText(info, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = {
                        noteInput = it
                        if (it.trim().isNotBlank()) showError = false
                    },
                    isError = showError,
                    label = { MokText(if (requiresReason) "دلیل رد درخواست‌ها (الزامی)" else "یادداشت یا دلیل مدیر (اختیاری)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_membership_note_input")
                )
                if (showError) {
                    MokText("لطفاً دلیل رد را وارد کنید.", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = noteInput.trim()
                    if (requiresReason && clean.isBlank()) {
                        showError = true
                    } else {
                        onConfirm(clean)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier.testTag("bulk_membership_confirm_btn")
            ) {
                MokText("اجرای عملیات گروهی", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف", color = TextPrimary) }
        }
    )
}

internal fun statusAccentColor(status: SectionMembershipStatus): Color = when (status) {
    SectionMembershipStatus.ACTIVE -> SuccessGreen
    SectionMembershipStatus.PENDING -> FestivalAmber
    SectionMembershipStatus.UNDER_REVIEW -> ClassicalNavy
    SectionMembershipStatus.SUSPENDED -> ClassicalNavy
    SectionMembershipStatus.EXPIRED -> FestivalAmber
    SectionMembershipStatus.REJECTED, SectionMembershipStatus.REVOKED -> ErrorRed
}

@Composable
internal fun MembershipValidityStatusChip(
    row: UnifiedMembershipRow,
    modifier: Modifier = Modifier
) {
    val isExpiringSoon = row.status == SectionMembershipStatus.ACTIVE && row.isExpiringSoon
    val chipColor = when {
        isExpiringSoon -> FestivalAmber
        else -> statusAccentColor(row.status)
    }
    val label = when {
        isExpiringSoon -> "نزدیک انقضا (${JalaliCalendar.toPersianDigits(row.daysRemaining.toString())} روز)"
        row.status == SectionMembershipStatus.ACTIVE && row.daysRemaining > 0 ->
            "فعال (${JalaliCalendar.toPersianDigits(row.daysRemaining.toString())} روز)"
        else -> row.status.persianLabel
    }

    Surface(
        color = chipColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isExpiringSoon) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = chipColor, modifier = Modifier.size(13.dp))
            }
            MokText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = chipColor,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
