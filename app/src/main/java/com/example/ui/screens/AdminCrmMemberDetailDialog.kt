package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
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
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.TextPrimary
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
    onSendNotificationToMember: (CrmMemberRecord) -> Unit,
    onUpdateMemberProfile: ((AdminEditUserProfileFormState, (Boolean) -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    val resolvedMember = detail?.member?.takeIf { it.userId == member.userId } ?: member
    var noteInput by remember(resolvedMember.userId) { mutableStateOf("") }
    var pendingConfirm by remember { mutableStateOf<Triple<String, String, (() -> Unit)>?>(null) }
    var showEditProfileDialog by remember(resolvedMember.userId) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss
        ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MokAdminPalette.Surface,
            border = BorderStroke(1.dp, MokAdminPalette.BorderStrong),
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 860.dp)
                .padding(vertical = 12.dp)
                .testTag("crm_member_detail_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Corporate Navy Header
                Surface(
                    color = MokAdminPalette.Navy900,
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
                            MokText(
                                text = resolvedMember.fullName.ifBlank { "پرونده کاربر MOK" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MokAdminPalette.TextOnNavy,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val unameDisplay = resolvedMember.publicUsername.ifBlank { resolvedMember.adminUsername }
                            MokText(
                                text = buildString {
                                    append(JalaliCalendar.toPersianDigits(resolvedMember.phone.ifBlank { "—" }))
                                    if (unameDisplay.isNotBlank()) append(" • @$unameDisplay")
                                    append(" • ${if (resolvedMember.isOrdinaryUser) "کاربر عادی" else resolvedMember.roleLabel}")
                                    append(" • شناسه: ${resolvedMember.userId}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MokAdminPalette.TextOnNavyMuted
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("crm_detail_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پرونده عضو", tint = MokAdminPalette.TextOnNavy)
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
                            MokText("در حال همگام‌سازی جزئیات کامل پرونده از سرور...", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }

                    // Contact & Status Overview
                    val (accLabel, accColor) = crmAccountStatusLabel(resolvedMember.accountActivityStatus)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MokAdminPalette.SurfaceAlt,
                        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CrmStatusPill("حساب: $accLabel", accColor)
                                CrmStatusPill(if (resolvedMember.isAdminAccount) "مدیر RBAC" else if (resolvedMember.isOrdinaryUser) "کاربر عادی" else "عضو ساختار", TraditionalJade)
                                CrmStatusPill("عضویت‌ها: ${JalaliCalendar.toPersianDigits(resolvedMember.membershipCount.toString())} (فعال ${JalaliCalendar.toPersianDigits(resolvedMember.activeMembershipCount.toString())})", ClassicalNavy)
                                CrmStatusPill("تیکت‌ها: ${JalaliCalendar.toPersianDigits(resolvedMember.ticketCount.toString())}", DeepGold)
                                val profilePillLabel = when {
                                    !resolvedMember.isProfileCreated -> "بدون پروفایل"
                                    resolvedMember.profileCompletedBy.equals("ADMIN", true) -> "پروفایل توسط ادمین (${JalaliCalendar.toPersianDigits(resolvedMember.profileCompletionPercent.toString())}٪)"
                                    else -> "پروفایل توسط کاربر (${JalaliCalendar.toPersianDigits(resolvedMember.profileCompletionPercent.toString())}٪)"
                                }
                                CrmStatusPill(
                                    profilePillLabel,
                                    if (resolvedMember.isProfileCreated) TraditionalJade else FestivalAmber
                                )
                                if (resolvedMember.hasDuplicatePhone) {
                                    CrmStatusPill("شماره تکراری شناسایی‌شده", StageBurgundy)
                                }
                            }
                            MokText(
                                text = "ثبت‌نام: ${formatCrmDate(resolvedMember.createdAt.ifBlank { resolvedMember.registrationDate })} • آخرین فعالیت: ${formatCrmDate(resolvedMember.lastActiveAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                            val profileDetailsText = listOfNotNull(
                                resolvedMember.city.takeIf { it.isNotBlank() }?.let { "شهر: $it" },
                                resolvedMember.specialty.takeIf { it.isNotBlank() }?.let { "تخصص: $it" },
                                resolvedMember.primaryInstrument.takeIf { it.isNotBlank() }?.let { "ساز: $it" }
                            ).joinToString(" • ")
                            if (profileDetailsText.isNotBlank()) {
                                MokText(
                                    text = profileDetailsText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold
                                )
                            }
                            if (resolvedMember.bio.isNotBlank()) {
                                MokText(
                                    text = "معرفی: ${resolvedMember.bio}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.85f)
                                )
                            }
                            if (resolvedMember.subscriptionTitle.isNotBlank() || resolvedMember.subscriptionEndAt.isNotBlank()) {
                                val subRemText = when {
                                    resolvedMember.subscriptionStatus == "EXPIRED" -> "منقضی‌شده"
                                    resolvedMember.subscriptionDaysRemaining > 0 -> "${JalaliCalendar.toPersianDigits(resolvedMember.subscriptionDaysRemaining.toString())} روز باقیمانده"
                                    else -> ""
                                }
                                MokText(
                                    text = buildString {
                                        append("اشتراک: ")
                                        append(resolvedMember.subscriptionTitle.ifBlank { "اشتراک فعال" })
                                        if (resolvedMember.subscriptionStartAt.isNotBlank()) append(" • شروع: ${formatCrmDate(resolvedMember.subscriptionStartAt)}")
                                        if (resolvedMember.subscriptionEndAt.isNotBlank()) append(" • پایان: ${formatCrmDate(resolvedMember.subscriptionEndAt)}")
                                        if (subRemText.isNotBlank()) append(" ($subRemText)")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (resolvedMember.subscriptionStatus == "EXPIRED") ErrorRed else TraditionalJade
                                )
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
                                        MokText("تماس", color = TraditionalJade, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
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
                                        MokText("پیامک", color = ClassicalNavy, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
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
                                        MokText("ارسال اعلان هدفمند", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
                                    }
                                }
                                if (canManageUsers && onUpdateMemberProfile != null) {
                                    Button(
                                        onClick = { showEditProfileDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_detail_edit_profile_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (resolvedMember.isProfileCreated) Icons.Default.Edit else Icons.Default.PersonAdd,
                                            contentDescription = if (resolvedMember.isProfileCreated) "ویرایش پروفایل کاربر" else "تشکیل پروفایل کاربر",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        MokText(
                                            text = if (resolvedMember.isProfileCreated) "ویرایش پروفایل" else "تشکیل پروفایل",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Normal
                                        )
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
                                        ) { MokText("فعال‌سازی حساب", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal) }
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
                                        ) { MokText("تعلیق حساب", color = ErrorRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal) }
                                    }
                                }
                            }
                        }
                    }

                    if (canManageMemberships || canManageUsers) {
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { MokText("یادداشت مدیریتی برای ثبت در سابقه / لاگ ممیزی") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("crm_detail_admin_note_input")
                        )
                    }

                    // Independent Memberships History
                    MokText(
                        text = "عضویت‌های ثبت‌شده در بخش‌های MOK (${JalaliCalendar.toPersianDigits(resolvedMember.memberships.size.toString())})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    if (resolvedMember.memberships.isEmpty()) {
                        MokText("هنوز عضویتی برای این کاربر در بخش‌ها ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = DeepGold)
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

                    // Tickets Summary
                    val userTickets = detail?.tickets.orEmpty()
                    if (userTickets.isNotEmpty()) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                        MokText(
                            text = "سوابق تیکت‌های عضو (${JalaliCalendar.toPersianDigits(userTickets.size.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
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
                                        MokText("${tk.ticketCode.ifBlank { tk.id }} • ${tk.subject}", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                                        MokText("${tk.category} • ${formatCrmDate(tk.createdAtText)}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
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
                        MokText(
                            text = "گزارش ممیزی اقدامات مدیریتی (${JalaliCalendar.toPersianDigits(auditLogs.size.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        auditLogs.take(6).forEach { log ->
                            MokText(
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
    }

    pendingConfirm?.let { (title, message, onConfirm) ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = WarmWhite,
            title = { MokText(title, color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = { MokText(message, color = TextPrimary, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirm = null
                        onConfirm()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.testTag("crm_detail_confirm_action_btn")
                ) { MokText("تأیید و اجرا", fontWeight = FontWeight.Normal) }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { MokText("انصراف", color = TextPrimary) }
            }
        )
    }

    if (showEditProfileDialog && onUpdateMemberProfile != null) {
        AdminEditUserProfileDialog(
            member = resolvedMember,
            onDismiss = { showEditProfileDialog = false },
            onSubmit = { form, done ->
                onUpdateMemberProfile(form, done)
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
                    MokText(
                        text = "${entry.sectionTypeLabel}: ${entry.sectionTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CrmStatusPill(stLabel, stColor)
            }
            MokText(
                text = "ثبت: ${formatCrmDate(entry.createdAt)}${if (entry.reviewedBy.isNotBlank()) " • بررسی: ${entry.reviewedBy}" else ""}${if (entry.subUnit.isNotBlank()) " • زیرشاخه: ${entry.subUnit}" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = DeepGold
            )
            if (entry.adminNote.isNotBlank()) {
                MokText("یادداشت: ${entry.adminNote}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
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
                                    if (entry.status in setOf("EXPIRED", "REVOKED", "CANCELLED")) "RENEW" else "APPROVE",
                                    if (entry.status in setOf("EXPIRED", "REVOKED", "CANCELLED")) "تمدید / فعال‌سازی مجدد عضویت" else "تأیید و فعال‌سازی عضویت",
                                    "عضویت در «${entry.sectionTitle}» برای دوره ۳۰ روزه فعال شود؟"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_membership_approve_${entry.id}")
                        ) { MokText(if (entry.status in setOf("EXPIRED", "REVOKED", "CANCELLED")) "تمدید ۳۰ روزه" else "تأیید / فعال‌سازی", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (entry.status == "ACTIVE") {
                        OutlinedButton(
                            onClick = {
                                onAction(
                                    "RENEW",
                                    "تمدید عضویت فعال",
                                    "اعتبار عضویت در «${entry.sectionTitle}» به مدت ۳۰ روز تمدید شود؟"
                                )
                            },
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_membership_renew_${entry.id}")
                        ) { MokText("تمدید ۳۰ روزه", color = TraditionalJade, style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(
                            onClick = {
                                onAction(
                                    "REVOKE",
                                    "لغو عضویت",
                                    "عضویت کاربر در «${entry.sectionTitle}» لغو شود؟"
                                )
                            },
                            border = BorderStroke(1.dp, ErrorRed),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("crm_membership_suspend_${entry.id}")
                        ) { MokText("لغو عضویت", color = ErrorRed, style = MaterialTheme.typography.labelSmall) }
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
                        ) { MokText("رد درخواست", color = ErrorRed, style = MaterialTheme.typography.labelSmall) }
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
        MokText(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
