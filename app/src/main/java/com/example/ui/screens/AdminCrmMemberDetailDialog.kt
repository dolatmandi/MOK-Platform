package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CrmMemberDetail
import com.example.data.model.CrmMemberRecord
import com.example.data.model.CrmMembershipEntry
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils

internal fun formatCrmDate(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return "—"
    return JalaliCalendar.formatIsoDateTimeJalali(clean, clean)
}

internal fun crmMembershipStatusLabel(status: String): Pair<String, Color> = when (status.uppercase()) {
    "ACTIVE", "APPROVED" -> "فعال" to SuccessGreen
    "PENDING" -> "در انتظار بررسی" to FestivalAmber
    "SUSPENDED" -> "معلق" to ErrorRed
    "REJECTED" -> "ردشده" to ErrorRed
    "REVOKED" -> "لغوشده" to ErrorRed
    else -> "بدون عضویت" to ClassicalNavy
}

internal fun crmSubscriptionStatusLabel(status: String): Pair<String, Color> = when (status.uppercase()) {
    "ACTIVE" -> "اشتراک فعال" to SuccessGreen
    "EXPIRING_SOON" -> "رو به اتمام" to FestivalAmber
    "EXPIRED" -> "منقضی‌شده" to ErrorRed
    "SUSPENDED" -> "اشتراک معلق" to ErrorRed
    "PENDING" -> "در انتظار تأیید" to DeepGold
    else -> "بدون اشتراک" to ClassicalNavy.copy(alpha = 0.72f)
}

internal fun crmAccountStatusLabel(status: String): Pair<String, Color> = when (status.uppercase()) {
    "ACTIVE" -> "فعال" to SuccessGreen
    "INACTIVE" -> "کم‌فعالیت" to FestivalAmber
    "SUSPENDED" -> "معلق / مسدود" to ErrorRed
    else -> status to ClassicalNavy
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrmMemberDetailDialog(
    member: CrmMemberRecord,
    detail: CrmMemberDetail?,
    isLoading: Boolean,
    canManageUsers: Boolean,
    canManageMemberships: Boolean,
    canSendNotifications: Boolean,
    onDismiss: () -> Unit,
    onReviewMembership: (
        source: String,
        recordId: String,
        action: String,
        adminNote: String,
        extendDays: Int
    ) -> Unit,
    onBulkUserAction: (userIds: List<String>, action: String, durationDays: Int, note: String) -> Unit,
    onSendNotificationToMember: (CrmMemberRecord) -> Unit
) {
    val context = LocalContext.current
    val resolvedMember = detail?.member?.takeIf { it.userId == member.userId } ?: member
    var noteInput by remember(resolvedMember.userId) { mutableStateOf("") }
    var pendingConfirm by remember { mutableStateOf<Triple<String, String, (() -> Unit)>?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WarmWhite,
            border = BorderStroke(1.2.dp, GoldAccent),
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 860.dp)
                .padding(vertical = 12.dp)
                .testTag("crm_member_detail_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Navy & Gold Header
                Surface(
                    color = MokDeepNavy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = resolvedMember.fullName.ifBlank { "پرونده عضو MOK" },
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${JalaliCalendar.toPersianDigits(resolvedMember.phone)} • ${resolvedMember.roleLabel} • شناسه: ${resolvedMember.userId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("crm_detail_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پرونده عضو", tint = GoldLight)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DeepGold)
                            Text("در حال همگام‌سازی جزئیات کامل پرونده از سرور...", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }

                    // Contact & Status Overview
                    val (accLabel, accColor) = crmAccountStatusLabel(resolvedMember.accountActivityStatus)
                    val (subLabel, subColor) = crmSubscriptionStatusLabel(resolvedMember.subscriptionStatus)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CrmStatusPill("حساب: $accLabel", accColor)
                                CrmStatusPill("اشتراک: $subLabel", subColor)
                                resolvedMember.remainingSubscriptionDays?.let { rem ->
                                    CrmStatusPill(
                                        text = "باقیمانده: ${JalaliCalendar.toPersianDigits(rem.toString())} روز",
                                        color = if (rem <= 7) FestivalAmber else TraditionalJade
                                    )
                                }
                                CrmStatusPill("عضویت‌ها: ${JalaliCalendar.toPersianDigits(resolvedMember.membershipCount.toString())}", ClassicalNavy)
                                CrmStatusPill("تیکت‌ها: ${JalaliCalendar.toPersianDigits(resolvedMember.ticketCount.toString())}", DeepGold)
                            }
                            Text(
                                text = "ثبت‌نام: ${formatCrmDate(resolvedMember.registrationDate)} • آخرین فعالیت: ${formatCrmDate(resolvedMember.lastActiveAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                            if (resolvedMember.primaryInstrument.isNotBlank() || resolvedMember.nationalIdMasked.isNotBlank()) {
                                val meta = buildList {
                                    if (resolvedMember.primaryInstrument.isNotBlank()) add("ساز/تخصص: ${resolvedMember.primaryInstrument}")
                                    if (resolvedMember.nationalIdMasked.isNotBlank()) add("کد ملی: ${JalaliCalendar.toPersianDigits(resolvedMember.nationalIdMasked)}")
                                }.joinToString(" • ")
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                            }

                            // Contact & Account Quick Actions
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (resolvedMember.phone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { UrlUtils.dialPhone(context, resolvedMember.phone) },
                                        border = BorderStroke(1.dp, TraditionalJade),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_detail_call_btn")
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = "تماس تلفنی با عضو", tint = TraditionalJade, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تماس", color = TraditionalJade, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${resolvedMember.phone}")).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(smsIntent)
                                            }.onFailure {
                                                Toast.makeText(context, "برنامه پیامک در دسترس نیست.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        border = BorderStroke(1.dp, ClassicalNavy),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_detail_sms_btn")
                                    ) {
                                        Icon(Icons.Default.Sms, contentDescription = "ارسال پیامک به عضو", tint = ClassicalNavy, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("پیامک", color = ClassicalNavy, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (canSendNotifications) {
                                    Button(
                                        onClick = { onSendNotificationToMember(resolvedMember) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MokRoyalNavy, contentColor = GoldLight),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_detail_notify_btn")
                                    ) {
                                        Icon(Icons.Default.NotificationsActive, contentDescription = "ارسال اعلان به عضو", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ارسال اعلان هدفمند", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (canManageUsers) {
                                    if (resolvedMember.isRevoked) {
                                        Button(
                                            onClick = {
                                                pendingConfirm = Triple(
                                                    "فعال‌سازی حساب کاربری",
                                                    "آیا از فعال‌سازی مجدد حساب «${resolvedMember.fullName}» اطمینان دارید؟"
                                                ) {
                                                    onBulkUserAction(listOf(resolvedMember.userId), "ACTIVATE_USERS", 0, noteInput)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = WarmWhite),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_detail_activate_user_btn")
                                        ) { Text("فعال‌سازی حساب", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                pendingConfirm = Triple(
                                                    "تعلیق حساب کاربری",
                                                    "آیا از تعلیق حساب «${resolvedMember.fullName}» اطمینان دارید؟"
                                                ) {
                                                    onBulkUserAction(listOf(resolvedMember.userId), "SUSPEND_USERS", 0, noteInput)
                                                }
                                            },
                                            border = BorderStroke(1.dp, ErrorRed),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_detail_suspend_user_btn")
                                        ) { Text("تعلیق حساب", color = ErrorRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                        }
                    }

                    if (canManageMemberships || canManageUsers) {
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("یادداشت مدیریتی برای ثبت در سابقه / لاگ ممیزی") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("crm_detail_admin_note_input")
                        )
                    }

                    // Independent Memberships History
                    Text(
                        text = "عضویت‌های ثبت‌شده در بخش‌های MOK (${JalaliCalendar.toPersianDigits(resolvedMember.memberships.size.toString())})",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    if (resolvedMember.memberships.isEmpty()) {
                        Text("هنوز عضویتی برای این کاربر در بخش‌ها ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    } else {
                        resolvedMember.memberships.forEach { m ->
                            CrmMembershipCardRow(
                                entry = m,
                                canManageMemberships = canManageMemberships,
                                onAction = { action, confirmTitle, confirmDesc ->
                                    pendingConfirm = Triple(confirmTitle, confirmDesc) {
                                        onReviewMembership(m.source, m.id, action, noteInput, 0)
                                    }
                                }
                            )
                        }
                    }

                    // Subscriptions History
                    Text(
                        text = "اشتراک‌ها و اعتبار زمانی (${JalaliCalendar.toPersianDigits(resolvedMember.subscriptions.size.toString())})",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    if (resolvedMember.subscriptions.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("اشتراک فعالی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                            if (canManageMemberships) {
                                OutlinedButton(
                                    onClick = {
                                        pendingConfirm = Triple(
                                            "فعال‌سازی اشتراک ۳۰ روزه",
                                            "اشتراک ۳۰ روزه جدید برای «${resolvedMember.fullName}» ثبت و فعال شود؟"
                                        ) {
                                            onBulkUserAction(listOf(resolvedMember.userId), "EXTEND_SUBSCRIPTION_30D", 30, noteInput)
                                        }
                                    },
                                    border = BorderStroke(1.dp, GoldAccent),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("اعطای اشتراک ۳۰ روزه", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    } else {
                        resolvedMember.subscriptions.forEach { sub ->
                            val (sLbl, sClr) = crmSubscriptionStatusLabel(sub.status)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CreamBg,
                                border = BorderStroke(1.dp, sClr.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${sub.targetTitle.ifBlank { sub.targetId }} (${sub.targetType})", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "وضعیت: $sLbl • خرید: ${formatCrmDate(sub.purchaseDate)} • انقضا: ${formatCrmDate(sub.expiresAt)} • باقیمانده: ${JalaliCalendar.toPersianDigits(sub.remainingDays.toString())} روز",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = sClr
                                        )
                                    }
                                    if (canManageMemberships) {
                                        OutlinedButton(
                                            onClick = {
                                                pendingConfirm = Triple(
                                                    "تمدید ۳۰ روزه اشتراک",
                                                    "آیا ۳۰ روز به اعتبار اشتراک «${sub.targetTitle}» افزوده شود؟"
                                                ) {
                                                    onReviewMembership("SPACE_SUBSCRIPTION", sub.id, "ACTIVATE", noteInput, 30)
                                                }
                                            },
                                            border = BorderStroke(1.dp, TraditionalJade),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_extend_sub_${sub.id}")
                                        ) {
                                            Text("+۳۰ روز", color = TraditionalJade, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Tickets Summary
                    val userTickets = detail?.tickets.orEmpty()
                    if (userTickets.isNotEmpty()) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                        Text(
                            text = "سوابق تیکت‌های عضو (${JalaliCalendar.toPersianDigits(userTickets.size.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        userTickets.take(5).forEach { tk ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CreamBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${tk.ticketCode.ifBlank { tk.id }} • ${tk.subject}", style = MaterialTheme.typography.labelMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                        Text("${tk.category} • ${formatCrmDate(tk.createdAtText)}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                    }
                                    CrmStatusPill(ticketStatusPersian(tk.status), ClassicalNavy)
                                }
                            }
                        }
                    }

                    // Audit Trail Summary
                    val auditLogs = detail?.auditLogs.orEmpty()
                    if (auditLogs.isNotEmpty()) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                        Text(
                            text = "گزارش ممیزی اقدامات مدیریتی (${JalaliCalendar.toPersianDigits(auditLogs.size.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        auditLogs.take(6).forEach { log ->
                            Text(
                                text = "• ${log.actionType} توسط ${log.actorUsername}: ${log.summary} (${formatCrmDate(log.createdAt)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }

    pendingConfirm?.let { (title, message, onConfirm) ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = WarmWhite,
            title = { Text(title, color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = { Text(message, color = DarkBrown, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirm = null
                        onConfirm()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.testTag("crm_detail_confirm_action_btn")
                ) { Text("تأیید و اجرا", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { Text("انصراف", color = DarkBrown) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrmMembershipCardRow(
    entry: CrmMembershipEntry,
    canManageMemberships: Boolean,
    onAction: (action: String, confirmTitle: String, confirmDesc: String) -> Unit
) {
    val (stLabel, stColor) = crmMembershipStatusLabel(entry.status)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CreamBg,
        border = BorderStroke(1.dp, stColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("crm_detail_membership_${entry.id}")
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = stColor, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${entry.sectionTypeLabel}: ${entry.sectionTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CrmStatusPill(stLabel, stColor)
            }
            Text(
                text = "ثبت: ${formatCrmDate(entry.createdAt)}${if (entry.reviewedBy.isNotBlank()) " • بررسی: ${entry.reviewedBy}" else ""}${if (entry.subUnit.isNotBlank()) " • زیرشاخه: ${entry.subUnit}" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = DeepGold
            )
            if (entry.adminNote.isNotBlank()) {
                Text("یادداشت: ${entry.adminNote}", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
            }
            if (canManageMemberships && entry.id.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (entry.status != "ACTIVE") {
                        Button(
                            onClick = {
                                onAction(
                                    "APPROVE",
                                    "تأیید و فعال‌سازی عضویت",
                                    "عضویت در «${entry.sectionTitle}» فعال شود؟"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_membership_approve_${entry.id}")
                        ) { Text("تأیید / فعال‌سازی", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (entry.status == "ACTIVE") {
                        OutlinedButton(
                            onClick = {
                                onAction(
                                    "SUSPEND",
                                    "تعلیق عضویت",
                                    "عضویت کاربر در «${entry.sectionTitle}» معلق شود؟"
                                )
                            },
                            border = BorderStroke(1.dp, ErrorRed),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_membership_suspend_${entry.id}")
                        ) { Text("تعلیق", color = ErrorRed, style = MaterialTheme.typography.labelSmall) }
                    }
                    if (entry.status == "PENDING") {
                        OutlinedButton(
                            onClick = {
                                onAction(
                                    "REJECT",
                                    "رد درخواست عضویت",
                                    "درخواست عضویت در «${entry.sectionTitle}» رد شود؟"
                                )
                            },
                            border = BorderStroke(1.dp, ErrorRed),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_membership_reject_${entry.id}")
                        ) { Text("رد درخواست", color = ErrorRed, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CrmStatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.13f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
