package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppUser
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OrganizationMembershipStatus
import com.example.data.model.RequestStatusHistoryEntry
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokTypography
import com.example.util.JalaliCalendar

/**
 * Compact single-line request row showing ONLY applicant full name,
 * phone number, and status indicator badge.
 */
@Composable
fun CompactAdminRequestRow(
    applicantName: String,
    phoneNumber: String,
    statusLabel: String,
    rawStatus: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    zebraAlt: Boolean = false
) {
    val bg = if (zebraAlt) MokAdminPalette.SurfaceAlt else MokAdminPalette.Surface
    Surface(
        color = bg,
        shape = RoundedCornerShape(0.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(MokAdminPalette.Navy50, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MokAdminPalette.Navy700,
                        modifier = Modifier.size(16.dp)
                    )
                }
                MokText(
                    text = applicantName.ifBlank { "بدون نام" },
                    style = MokTypography.bodySecondary,
                    fontWeight = FontWeight.Normal,
                    color = MokAdminPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    MokText(
                        text = JalaliCalendar.toPersianDigits(phoneNumber.ifBlank { "—" }),
                        style = MokTypography.tableCell,
                        fontWeight = FontWeight.Normal,
                        color = MokAdminPalette.TextSecondary,
                        maxLines = 1
                    )
                }
                MokAdminStatusBadge(
                    label = statusLabel,
                    rawStatus = rawStatus
                )
            }
            HorizontalDivider(color = MokAdminPalette.GridLine, thickness = 0.7.dp)
        }
    }
}

@Composable
fun CompactRequestsListHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MokAdminPalette.Navy900)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(Modifier.width(28.dp))
        MokText(
            text = "نام و نام خانوادگی متقاضی",
            style = MokTypography.tableHeader,
            color = MokAdminPalette.TextOnNavy,
            modifier = Modifier.weight(1f)
        )
        MokText(
            text = "شماره تماس",
            style = MokTypography.tableHeader,
            color = MokAdminPalette.TextOnNavy,
            modifier = Modifier.width(102.dp)
        )
        MokText(
            text = "وضعیت",
            style = MokTypography.tableHeader,
            color = MokAdminPalette.TextOnNavy,
            modifier = Modifier.width(84.dp)
        )
    }
}

/**
 * Spacious management review dialog for general / smart membership requests.
 * Shows full applicant details, target section, submission timestamp, notes,
 * prior requests by same user, status change audit trail, and expert decisions:
 * تأیید (Approve) / رد (Reject with reason) / معلق (Suspend pending review).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminRequestDetailDialog(
    request: UserRequest,
    matchedUser: AppUser?,
    previousRequests: List<UserRequest>,
    onDismiss: () -> Unit,
    onSaveDecision: (status: String, reviewNotes: String, assignedTo: String) -> Unit
) {
    var noteText by remember(request.id) { mutableStateOf(request.reviewNotes) }
    var assigneeText by remember(request.id) { mutableStateOf(request.assignedTo) }
    var selectedDecision by remember(request.id) { mutableStateOf(request.status.uppercase()) }
    var showRejectReasonPrompt by remember(request.id) { mutableStateOf(false) }
    var showAuditHistory by remember(request.id) { mutableStateOf(false) }

    val resolvedUsername = matchedUser?.publicUsername?.ifBlank { matchedUser.userId }
        ?: request.userId.takeIf { it.isNotBlank() }.orEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MokAdminPalette.Surface,
                border = BorderStroke(1.dp, MokAdminPalette.BorderStrong),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 700.dp)
                    .padding(vertical = 14.dp)
                    .testTag("admin_request_detail_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Navy Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MokAdminPalette.Navy900)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = "بررسی درخواست: ${request.userName.ifBlank { "متقاضی" }}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MokAdminPalette.TextOnNavy,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            MokText(
                                text = "${request.requestType} • ${request.targetTitle.ifBlank { "عمومی" }}",
                                style = MokTypography.bodySupporting,
                                color = MokAdminPalette.TextOnNavyMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        MokAdminStatusBadge(
                            label = UserRequestStatus.labelFa(request.status),
                            rawStatus = request.status
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن پنجره",
                                tint = MokAdminPalette.TextOnNavy
                            )
                        }
                    }

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Profile & Request Details Card
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MokAdminPalette.SurfaceAlt,
                            border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                MokText(
                                    text = "مشخصات متقاضی و درخواست",
                                    style = MokTypography.adminSectionTitle,
                                    color = MokAdminPalette.Navy800,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                HorizontalDivider(color = MokAdminPalette.Border, thickness = 0.7.dp)
                                MokAdminInfoRow("نام و نام خانوادگی", request.userName)
                                if (request.firstName.isNotBlank()) MokAdminInfoRow("نام", request.firstName)
                                if (request.lastName.isNotBlank()) MokAdminInfoRow("نام خانوادگی", request.lastName)
                                MokAdminInfoRow("شماره تماس", JalaliCalendar.toPersianDigits(request.phone))
                                MokAdminInfoRow(
                                    "نوع متقاضی",
                                    if (request.isGuest || request.userId.startsWith("guest:")) "متقاضی مهمان (ثبت بدون حساب کاربری)" else "کاربر دارای حساب"
                                )
                                if (!request.isGuest && !request.userId.startsWith("guest:")) {
                                    MokAdminInfoRow("نام کاربری", resolvedUsername.ifBlank { "ثبت‌نشده" })
                                }
                                MokAdminInfoRow("بخش / مجموعه هدف", request.targetTitle.ifBlank { request.organizationId.ifBlank { "عمومی" } })
                                MokAdminInfoRow("نوع عضویت / دسترسی", request.requestType)
                                if (request.specialty.isNotBlank()) {
                                    MokAdminInfoRow("موضوع / زمینه تخصصی", request.specialty)
                                }
                                if (request.participantRole.isNotBlank()) {
                                    MokAdminInfoRow("نقش درخواستی", request.participantRole)
                                }
                                if (request.instrument.isNotBlank()) {
                                    MokAdminInfoRow("ساز / تخصص", request.instrument)
                                }
                                MokAdminInfoRow(
                                    "تاریخ و ساعت ثبت",
                                    JalaliCalendar.formatTimestamp(request.createdAt)
                                )
                                if (request.reviewedByAdminId.isNotBlank()) {
                                    MokAdminInfoRow("آخرین کارشناس بررسی", request.reviewedByAdminId)
                                }
                            }
                        }

                        // User Description & Notes
                        if (request.description.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.Surface,
                                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MokText(
                                        text = "توضیحات و اطلاعات تکمیلی متقاضی",
                                        style = MokTypography.adminSectionTitle,
                                        color = MokAdminPalette.Navy800
                                    )
                                    MokText(
                                        text = request.description,
                                        style = MokTypography.bodySecondary,
                                        color = MokAdminPalette.TextPrimary
                                    )
                                }
                            }
                        }

                        if (request.resumeText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.Surface,
                                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MokText(
                                        text = "رزومه و سوابق علمی و پژوهشی",
                                        style = MokTypography.adminSectionTitle,
                                        color = MokAdminPalette.Navy800
                                    )
                                    MokText(
                                        text = request.resumeText,
                                        style = MokTypography.bodySecondary,
                                        color = MokAdminPalette.TextPrimary
                                    )
                                }
                            }
                        }

                        if (request.attachments.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.SurfaceAlt,
                                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MokText(
                                        text = "فایل‌ها و مدارک پیوست (${JalaliCalendar.toPersianDigits(request.attachments.size.toString())})",
                                        style = MokTypography.adminSectionTitle,
                                        color = MokAdminPalette.Navy800
                                    )
                                    request.attachments.forEach { att ->
                                        val sizeKb = ((att.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                                        val kindLabel = when (att.kind.uppercase()) {
                                            "RESUME" -> "رزومه"
                                            "DOCUMENTS", "DOCUMENT" -> "مدرک"
                                            else -> "پیوست"
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MokAdminPalette.Surface,
                                            border = BorderStroke(0.6.dp, MokAdminPalette.Border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    MokText(
                                                        text = att.name.ifBlank { "فایل پیوست" },
                                                        style = MokTypography.bodySecondary,
                                                        color = MokAdminPalette.TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    MokText(
                                                        text = "$kindLabel • ${JalaliCalendar.toPersianDigits(sizeKb.toString())} کیلوبایت",
                                                        style = MokTypography.bodySupporting,
                                                        color = MokAdminPalette.TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // One-time code display when approved
                        if (request.status.equals("APPROVED", true) && request.oneTimeCode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.SuccessBg,
                                border = BorderStroke(1.dp, MokAdminPalette.SuccessBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = MokAdminPalette.Success, modifier = Modifier.size(18.dp))
                                    MokText(
                                        text = "کد ۶ رقمی یک‌بارمصرف: ${request.oneTimeCode}" +
                                            if (request.codeUsedAt.isNotBlank()) " (استفاده‌شده)" else " (فعال)",
                                        style = MokTypography.bodySecondary,
                                        fontWeight = FontWeight.Normal,
                                        color = MokAdminPalette.Success
                                    )
                                }
                            }
                        }

                        // Previous Requests by same user (if any)
                        if (previousRequests.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.SurfaceAlt,
                                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MokText(
                                        text = "سوابق درخواست‌های قبلی کاربر (${JalaliCalendar.toPersianDigits(previousRequests.size.toString())})",
                                        style = MokTypography.adminLabel,
                                        color = MokAdminPalette.Navy800
                                    )
                                    previousRequests.take(5).forEach { prev ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MokText(
                                                text = "${prev.requestType} • ${prev.targetTitle.ifBlank { "عمومی" }}",
                                                style = MokTypography.bodySupporting,
                                                color = MokAdminPalette.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            MokAdminStatusBadge(
                                                label = UserRequestStatus.labelFa(prev.status),
                                                rawStatus = prev.status
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Collapsible Status Audit Trail
                        if (request.statusHistory.isNotEmpty()) {
                            MokAdminAccordionSection(
                                title = "سوابق تغییر وضعیت و ثبت مدیریتی",
                                expanded = showAuditHistory,
                                onToggle = { showAuditHistory = !showAuditHistory },
                                icon = Icons.Default.History,
                                countBadge = request.statusHistory.size,
                                contentPaddingDp = 10
                            ) {
                                AuditHistoryEntriesList(request.statusHistory)
                            }
                        }

                        // Expert Notes & Assignee
                        OutlinedTextField(
                            value = assigneeText,
                            onValueChange = { assigneeText = it },
                            label = { MokText("مسئول پیگیری (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_req_assignee_input")
                        )
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = {
                                MokText(
                                    if (showRejectReasonPrompt || selectedDecision == UserRequestStatus.REJECTED)
                                        "علت رد درخواست / توضیح کارشناس"
                                    else
                                        "یادداشت کارشناس / توضیح تصمیم"
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_req_notes_input")
                        )

                        // Expert 3-Action Decision Panel
                        MokText(
                            text = "تصمیم‌گیری کارشناس",
                            style = MokTypography.adminSectionTitle,
                            color = MokAdminPalette.Navy800
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSaveDecision(UserRequestStatus.APPROVED, noteText.trim(), assigneeText.trim())
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MokAdminPalette.Success,
                                    contentColor = MokAdminPalette.TextOnNavy
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_req_decision_approve_btn")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تأیید", style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                            }
                            Button(
                                onClick = {
                                    selectedDecision = UserRequestStatus.REJECTED
                                    showRejectReasonPrompt = true
                                    if (noteText.trim().isNotEmpty()) {
                                        onSaveDecision(UserRequestStatus.REJECTED, noteText.trim(), assigneeText.trim())
                                        onDismiss()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MokAdminPalette.Danger,
                                    contentColor = MokAdminPalette.TextOnNavy
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_req_decision_reject_btn")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("رد", style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveDecision(UserRequestStatus.SUSPENDED, noteText.trim(), assigneeText.trim())
                                    onDismiss()
                                },
                                border = BorderStroke(1.2.dp, MokAdminPalette.Info),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_req_decision_suspend_btn")
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = null, tint = MokAdminPalette.Info, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("معلق", style = MokTypography.buttonSecondary, color = MokAdminPalette.Info, fontWeight = FontWeight.Normal)
                            }
                        }
                        if (showRejectReasonPrompt && noteText.trim().isEmpty()) {
                            MokText(
                                text = "لطفاً دلیل رد درخواست را در کادر بالا وارد کنید و دوباره روی دکمه «رد» بزنید (یا با «ذخیره تغییرات» ثبت کنید).",
                                style = MokTypography.bodySupporting,
                                color = MokAdminPalette.Danger,
                                fontWeight = FontWeight.Normal
                            )
                        }

                        // Save note / selected status without changing via quick buttons
                        Button(
                            onClick = {
                                onSaveDecision(selectedDecision.ifBlank { request.status }, noteText.trim(), assigneeText.trim())
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MokAdminPalette.Navy800,
                                contentColor = MokAdminPalette.TextOnNavy
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_req_review_save_btn")
                        ) {
                            MokText("ثبت تغییرات و یادداشت", style = MokTypography.buttonPrimary, fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * Spacious management review dialog for organization membership requests.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOrgMembershipDetailDialog(
    membership: OrganizationMembershipItem,
    organizations: List<OrganizationItem>,
    matchedUser: AppUser?,
    onDismiss: () -> Unit,
    onSelectStatus: (status: String) -> Unit
) {
    val orgName = organizations.firstOrNull { it.id == membership.organizationId }?.name ?: membership.organizationId
    val resolvedName = membership.userName.ifBlank { matchedUser?.name.orEmpty() }.ifBlank { membership.userId }
    val resolvedPhone = membership.userPhone.ifBlank { matchedUser?.phone.orEmpty() }
    val resolvedUsername = matchedUser?.publicUsername?.ifBlank { matchedUser.userId } ?: membership.userId
    var showAuditHistory by remember(membership.id) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MokAdminPalette.Surface,
                border = BorderStroke(1.dp, MokAdminPalette.BorderStrong),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 660.dp)
                    .padding(vertical = 14.dp)
                    .testTag("admin_org_mem_detail_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MokAdminPalette.Navy900)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = "عضویت در تشکل: $resolvedName",
                                style = MaterialTheme.typography.titleMedium,
                                color = MokAdminPalette.TextOnNavy,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            MokText(
                                text = "$orgName • ${membership.trackKey}",
                                style = MokTypography.bodySupporting,
                                color = MokAdminPalette.TextOnNavyMuted
                            )
                        }
                        MokAdminStatusBadge(
                            label = OrganizationMembershipStatus.labelFa(membership.status),
                            rawStatus = membership.status
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پنجره", tint = MokAdminPalette.TextOnNavy)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MokAdminPalette.SurfaceAlt,
                            border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MokAdminInfoRow("نام و نام خانوادگی", resolvedName)
                                MokAdminInfoRow("شماره تماس", JalaliCalendar.toPersianDigits(resolvedPhone.ifBlank { "ثبت‌نشده" }))
                                MokAdminInfoRow("نام کاربری", resolvedUsername)
                                MokAdminInfoRow("تشکل", orgName)
                                MokAdminInfoRow("نوع عضویت / مسیر", membership.trackKey)
                                if (membership.subUnit.isNotBlank()) {
                                    MokAdminInfoRow("زیرمجموعه", membership.subUnit)
                                }
                                if (membership.reviewedByAdminId.isNotBlank()) {
                                    MokAdminInfoRow("آخرین کارشناس", membership.reviewedByAdminId)
                                }
                            }
                        }

                        if (membership.status.equals("APPROVED", true) && membership.oneTimeCode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.SuccessBg,
                                border = BorderStroke(1.dp, MokAdminPalette.SuccessBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = MokAdminPalette.Success, modifier = Modifier.size(18.dp))
                                    MokText(
                                        text = "کد ۶ رقمی یک‌بارمصرف: ${membership.oneTimeCode}",
                                        style = MokTypography.bodySecondary,
                                        fontWeight = FontWeight.Normal,
                                        color = MokAdminPalette.Success
                                    )
                                }
                            }
                        }

                        if (membership.statusHistory.isNotEmpty()) {
                            MokAdminAccordionSection(
                                title = "سوابق تغییر وضعیت",
                                expanded = showAuditHistory,
                                onToggle = { showAuditHistory = !showAuditHistory },
                                icon = Icons.Default.History,
                                countBadge = membership.statusHistory.size,
                                contentPaddingDp = 10
                            ) {
                                AuditHistoryEntriesList(membership.statusHistory)
                            }
                        }

                        MokText(
                            text = "تصمیم‌گیری کارشناس",
                            style = MokTypography.adminSectionTitle,
                            color = MokAdminPalette.Navy800
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSelectStatus(OrganizationMembershipStatus.APPROVED)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Success, contentColor = MokAdminPalette.TextOnNavy),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_org_mem_${membership.id}_APPROVED")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تأیید", style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                            }
                            Button(
                                onClick = {
                                    onSelectStatus(OrganizationMembershipStatus.REJECTED)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger, contentColor = MokAdminPalette.TextOnNavy),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_org_mem_${membership.id}_REJECTED")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("رد", style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSelectStatus(OrganizationMembershipStatus.SUSPENDED)
                                    onDismiss()
                                },
                                border = BorderStroke(1.2.dp, MokAdminPalette.Info),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_org_mem_${membership.id}_SUSPENDED")
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = null, tint = MokAdminPalette.Info, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("معلق", style = MokTypography.buttonSecondary, color = MokAdminPalette.Info, fontWeight = FontWeight.Normal)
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
private fun AuditHistoryEntriesList(entries: List<RequestStatusHistoryEntry>) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        entries.asReversed().forEach { entry ->
            val fromLabel = if (entry.fromStatus.isBlank()) "ثبت اولیه" else UserRequestStatus.labelFa(entry.fromStatus)
            val toLabel = UserRequestStatus.labelFa(entry.toStatus)
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MokAdminPalette.SurfaceAlt,
                border = BorderStroke(0.6.dp, MokAdminPalette.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = "• از «$fromLabel» به «$toLabel» | کارشناس: ${entry.adminId.ifBlank { "سیستم" }}" +
                        (if (entry.codeGenerated) " | صدور کد" else "") +
                        (if (entry.timestamp.isNotBlank()) " | ${entry.timestamp.take(19).replace('T', ' ')}" else ""),
                    style = MokTypography.bodySupporting,
                    color = MokAdminPalette.TextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}
