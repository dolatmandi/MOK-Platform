package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppNotification
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.notifications.MokPushNotificationManager
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

const val ADMIN_DELETE_CONFIRM_MESSAGE =
    "آیا از حذف این مورد اطمینان دارید؟ پس از تأیید، این عملیات قابل بازگشت نخواهد بود."

const val ADMIN_NOTIFICATION_DELETE_CONFIRM_MESSAGE =
    "آیا از حذف این اعلان اطمینان دارید؟ پس از تأیید، اعلان از فهرست اعلانات فعال کاربران حذف خواهد شد."

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminEntityActionBar(
    viewTag: String,
    editTag: String,
    deleteTag: String,
    deleteLabel: String,
    canEdit: Boolean,
    canDelete: Boolean,
    isDeleting: Boolean = false,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compactPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onView,
            enabled = !isDeleting,
            border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ClassicalNavy),
            contentPadding = compactPadding,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(viewTag)
        ) {
            Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = "مشاهده جزئیات",
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            MokText(
                text = "مشاهده جزئیات",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal,
                maxLines = 1
            )
        }

        if (canEdit) {
            OutlinedButton(
                onClick = onEdit,
                enabled = !isDeleting,
                border = BorderStroke(1.dp, GoldAccent),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                contentPadding = compactPadding,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(editTag)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "ویرایش",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                MokText(
                    text = "ویرایش",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1
                )
            }
        }

        if (canDelete) {
            Button(
                onClick = onDelete,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorRed,
                    contentColor = WarmWhite,
                    disabledContainerColor = ErrorRed.copy(alpha = 0.5f),
                    disabledContentColor = WarmWhite
                ),
                contentPadding = compactPadding,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(deleteTag)
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = WarmWhite,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = deleteLabel,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                MokText(
                    text = deleteLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AdminItemDeleteConfirmDialog(
    title: String = "تأیید حذف",
    itemLabel: String = "",
    confirmMessage: String = ADMIN_DELETE_CONFIRM_MESSAGE,
    isDeleting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        containerColor = WarmWhite,
        icon = {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "هشدار حذف",
                tint = ErrorRed,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            MokText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MokText(
                    text = confirmMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                if (itemLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ErrorRed.copy(alpha = 0.08f),
                        border = BorderStroke(0.8.dp, ErrorRed.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = itemLabel.trim(),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_cancel_btn")
            ) {
                MokText(
                    text = "انصراف",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorRed,
                    contentColor = WarmWhite,
                    disabledContainerColor = ErrorRed.copy(alpha = 0.55f),
                    disabledContentColor = WarmWhite
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_ok_btn")
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = WarmWhite,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(6.dp))
                }
                MokText(
                    text = "تأیید حذف",
                    fontWeight = FontWeight.Normal
                )
            }
        },
        modifier = Modifier.testTag("admin_delete_confirm_dialog")
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminNotificationDetailDialog(
    notification: AppNotification,
    canEdit: Boolean,
    canDelete: Boolean,
    isDeleting: Boolean = false,
    onDismiss: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val categoryLabel = MokPushNotificationManager.notificationCategoryPersian(notification.category)
    val statusLabel = when (notification.status.uppercase()) {
        "DRAFT" -> "پیش‌نویس"
        "SCHEDULED" -> "زمان‌بندی‌شده"
        else -> "منتشرشده"
    }
    val audienceLabel = notification.targetSummary.ifBlank {
        when (notification.audienceMode.uppercase()) {
            "ORG" -> "تشکل انتخاب‌شده"
            "ROLE" -> "نقش کاربری: ${notification.targetRole.ifBlank { "مشخص" }}"
            "USER" -> "کاربر اختصاصی"
            "SECTION", "COMMUNITY" -> "بخش یا انجمن منتخب"
            "MEMBERSHIP" -> "وضعیت عضویت منتخب"
            else -> "همه کاربران"
        }
    }
    val createdLabel = notification.publishedAtText.ifBlank {
        notification.createdAtText.ifBlank {
            notification.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty()
        }
    }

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
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .padding(vertical = 12.dp)
                .testTag("admin_notif_detail_dialog")
        ) {
            Column(Modifier.fillMaxWidth()) {
                Surface(color = MokDeepNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = "جزئیات اعلان",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "$categoryLabel • $statusLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("admin_notif_detail_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن جزئیات اعلان",
                                tint = GoldLight
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        text = notification.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CreamBg,
                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = notification.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    DetailKeyValueLine("شناسه اعلان", notification.id)
                    DetailKeyValueLine("مخاطب هدف", audienceLabel)
                    DetailKeyValueLine(
                        "وضعیت تحویل",
                        buildString {
                            append(notification.deliveryStatus.ifBlank { statusLabel })
                            if (notification.deliveredCount > 0) {
                                append(" (${JalaliCalendar.toPersianDigits(notification.deliveredCount.toString())} دستگاه)")
                            }
                        }
                    )
                    if (createdLabel.isNotBlank()) {
                        DetailKeyValueLine("تاریخ ثبت / انتشار", createdLabel)
                    }
                    if (notification.scheduledAt.isNotBlank()) {
                        DetailKeyValueLine("زمان انتشار زمان‌بندی‌شده", notification.scheduledAt)
                    }
                    if (notification.isAppUpdate) {
                        if (notification.targetVersionName.isNotBlank() || notification.targetVersionCode > 0) {
                            DetailKeyValueLine(
                                "نسخه هدف",
                                "${notification.targetVersionName.ifBlank { "—" }} (کد ${JalaliCalendar.toPersianDigits(notification.targetVersionCode.toString())})"
                            )
                        }
                        if (notification.downloadUrl.isNotBlank()) {
                            DetailKeyValueLine("نشانی دریافت", notification.downloadUrl)
                        }
                    }

                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canEdit) {
                            OutlinedButton(
                                onClick = onEdit,
                                enabled = !isDeleting,
                                border = BorderStroke(1.dp, GoldAccent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_notif_detail_edit_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                MokText("ویرایش", fontWeight = FontWeight.Normal)
                            }
                        }
                        if (canDelete) {
                            Button(
                                onClick = onDelete,
                                enabled = !isDeleting,
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_notif_detail_delete_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                MokText("حذف اعلان", fontWeight = FontWeight.Normal)
                            }
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            MokText("بستن", color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTicketQuickDetailDialog(
    ticket: SupportTicket,
    messages: List<SupportTicketMessage>,
    startInEditMode: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    isDeleting: Boolean = false,
    authToken: String = "",
    onDismiss: () -> Unit,
    onSaveEdit: (subject: String, category: String, status: String, priority: String) -> Unit,
    onDelete: () -> Unit = {}
) {
    var isEditing by remember(ticket.id, startInEditMode) { mutableStateOf(startInEditMode && canEdit) }
    var subjectDraft by remember(ticket.id, ticket.subject) { mutableStateOf(ticket.subject) }
    var categoryDraft by remember(ticket.id, ticket.category) { mutableStateOf(ticket.category.ifBlank { "GENERAL" }.uppercase()) }
    var statusDraft by remember(ticket.id, ticket.status) { mutableStateOf(ticket.status.ifBlank { "OPEN" }.uppercase()) }
    var priorityDraft by remember(ticket.id, ticket.priority) { mutableStateOf(ticket.priority.ifBlank { "NORMAL" }.uppercase()) }

    val codeLabel = ticket.ticketCode.ifBlank { ticket.id }
    val createdLabel = ticket.createdAtText.ifBlank {
        ticket.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty()
    }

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
                .widthIn(max = 680.dp)
                .padding(vertical = 12.dp)
                .testTag("admin_ticket_detail_dialog")
        ) {
            Column(Modifier.fillMaxWidth()) {
                Surface(color = MokDeepNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = if (isEditing) "ویرایش تیکت • ${JalaliCalendar.toPersianDigits(codeLabel)}"
                                else "جزئیات تیکت • ${JalaliCalendar.toPersianDigits(codeLabel)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            MokText(
                                text = "${ticket.userName.ifBlank { "کاربر" }} (${JalaliCalendar.toPersianDigits(ticket.phone.ifBlank { "—" })})",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("admin_ticket_detail_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن پنجره تیکت",
                                tint = GoldLight
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isEditing && canEdit) {
                        OutlinedTextField(
                            value = subjectDraft,
                            onValueChange = { subjectDraft = it },
                            label = { MokText("موضوع تیکت") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_ticket_edit_subject_input")
                        )
                        MokStandardDropdown(
                            label = "دسته‌بندی",
                            options = listOf("GENERAL", "ORG", "TECH", "MEMBERSHIP", "BILLING").map { cat ->
                                MokDropdownOption(
                                    value = cat,
                                    label = formatTicketCategoryFa(cat),
                                    testTag = "admin_ticket_edit_cat_$cat"
                                )
                            },
                            selectedValue = categoryDraft,
                            onSelect = { categoryDraft = it },
                            testTag = "admin_ticket_edit_cat_dropdown"
                        )
                        val normalizedDraftStatus = if (statusDraft.equals("NEW", ignoreCase = true)) "OPEN" else statusDraft.uppercase()
                        MokStandardDropdown(
                            label = "وضعیت",
                            options = listOf("OPEN", "PENDING", "IN_PROGRESS", "ANSWERED", "CLOSED").map { st ->
                                MokDropdownOption(
                                    value = st,
                                    label = formatTicketStatusFa(st),
                                    testTag = "admin_ticket_edit_status_$st"
                                )
                            },
                            selectedValue = normalizedDraftStatus,
                            onSelect = { statusDraft = it },
                            testTag = "admin_ticket_edit_status_dropdown"
                        )
                        MokStandardDropdown(
                            label = "اولویت",
                            options = listOf("LOW", "NORMAL", "HIGH", "URGENT").map { pr ->
                                MokDropdownOption(
                                    value = pr,
                                    label = formatTicketPriorityFa(pr),
                                    testTag = "admin_ticket_edit_prio_$pr"
                                )
                            },
                            selectedValue = priorityDraft,
                            onSelect = { priorityDraft = it },
                            testTag = "admin_ticket_edit_prio_dropdown"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val clean = subjectDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        onSaveEdit(clean, categoryDraft, statusDraft, priorityDraft)
                                        isEditing = false
                                    }
                                },
                                enabled = subjectDraft.trim().isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_ticket_edit_save_btn")
                            ) {
                                MokText("ذخیره تغییرات", fontWeight = FontWeight.Normal)
                            }
                            TextButton(
                                onClick = {
                                    subjectDraft = ticket.subject
                                    categoryDraft = ticket.category.ifBlank { "GENERAL" }.uppercase()
                                    statusDraft = ticket.status.ifBlank { "OPEN" }.uppercase()
                                    priorityDraft = ticket.priority.ifBlank { "NORMAL" }.uppercase()
                                    isEditing = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                MokText("انصراف", color = TextPrimary)
                            }
                        }
                    } else {
                        MokText(
                            text = ticket.subject,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        DetailKeyValueLine("کد تیکت", JalaliCalendar.toPersianDigits(codeLabel))
                        DetailKeyValueLine("وضعیت", formatTicketStatusFa(ticket.status))
                        DetailKeyValueLine("اولویت", formatTicketPriorityFa(ticket.priority))
                        DetailKeyValueLine("دسته‌بندی", formatTicketCategoryFa(ticket.category))
                        if (createdLabel.isNotBlank()) {
                            DetailKeyValueLine("تاریخ ثبت", createdLabel)
                        }
                        if (ticket.assignedAdminTitle.isNotBlank() || ticket.assignedAdminUsername.isNotBlank()) {
                            DetailKeyValueLine(
                                "مدیر مسئول",
                                ticket.assignedAdminTitle.ifBlank { ticket.assignedAdminUsername }
                            )
                        }
                    }

                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                    MokText(
                        text = "پیام‌ها و مکاتبات (${JalaliCalendar.toPersianDigits(messages.size.toString())})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    if (messages.isEmpty()) {
                        MokText(
                            text = "پیامی برای این تیکت ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.7f)
                        )
                    } else {
                        messages.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (m.isAdmin) TraditionalJade.copy(alpha = 0.1f) else CreamBg,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (m.isAdmin) TraditionalJade.copy(alpha = 0.45f) else GoldAccent.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    MokText(
                                        text = if (m.isAdmin) "پشتیبانی (${m.senderName})" else m.senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (m.isAdmin) TraditionalJade else DeepGold,
                                        fontWeight = FontWeight.Normal
                                    )
                                    if (m.isVoiceMessage && m.audioUrl.isNotBlank()) {
                                        VoiceMessagePlayerRow(
                                            audioUrl = m.audioUrl,
                                            durationSec = m.durationSec,
                                            title = if (m.isAdmin) "پاسخ صوتی پشتیبانی" else "پیام صوتی کاربر",
                                            authToken = authToken
                                        )
                                    }
                                    if (m.body.isNotBlank()) {
                                        MokText(m.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }

                    if (ticket.internalNotes.isNotEmpty()) {
                        HorizontalDivider(color = StageBurgundy.copy(alpha = 0.3f))
                        MokText(
                            text = "یادداشت‌های داخلی (${JalaliCalendar.toPersianDigits(ticket.internalNotes.size.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            color = StageBurgundy,
                            fontWeight = FontWeight.Normal
                        )
                        ticket.internalNotes.forEach { note ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StageBurgundy.copy(alpha = 0.06f),
                                border = BorderStroke(0.7.dp, StageBurgundy.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    MokText(
                                        text = note.authorTitle.ifBlank { note.authorUsername },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StageBurgundy,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(note.note, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canEdit && !isEditing) {
                            OutlinedButton(
                                onClick = { isEditing = true },
                                enabled = !isDeleting,
                                border = BorderStroke(1.dp, GoldAccent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_ticket_detail_edit_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                MokText("ویرایش", fontWeight = FontWeight.Normal)
                            }
                        }
                        if (canDelete) {
                            Button(
                                onClick = onDelete,
                                enabled = !isDeleting,
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_ticket_detail_delete_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                MokText("حذف تیکت", fontWeight = FontWeight.Normal)
                            }
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            MokText("بستن", color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun DetailKeyValueLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        MokText(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = DeepGold,
            fontWeight = FontWeight.Normal
        )
        Spacer(Modifier.width(8.dp))
        MokText(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun formatTicketStatusFa(status: String): String = when (status.uppercase()) {
    "OPEN", "NEW" -> "باز / جدید"
    "PENDING", "WAITING" -> "در انتظار"
    "IN_PROGRESS", "INPROGRESS", "REVIEWING" -> "در حال بررسی"
    "ANSWERED", "REPLIED" -> "پاسخ‌داده‌شده"
    "CLOSED", "RESOLVED" -> "بسته‌شده"
    else -> status
}

private fun formatTicketPriorityFa(priority: String): String = when (priority.uppercase()) {
    "URGENT" -> "اضطراری"
    "HIGH" -> "فوری"
    "LOW" -> "کم"
    else -> "معمول"
}

private fun formatTicketCategoryFa(category: String): String = when (category.uppercase()) {
    "ORG" -> "تشکل‌ها"
    "TECH" -> "فنی"
    "MEMBERSHIP" -> "عضویت"
    "BILLING" -> "مالی و اشتراک"
    else -> "عمومی"
}
