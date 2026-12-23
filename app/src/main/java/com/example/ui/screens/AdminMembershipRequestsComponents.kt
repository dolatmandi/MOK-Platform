package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUser
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OrganizationMembershipStatus
import com.example.data.model.RequestStatusHistoryEntry
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

private val ApproveGreen = Color(0xFF1B7A43)
private val RejectRed = Color(0xFFC62828)
private val SuspendBlue = Color(0xFF1565C0)
private val NeutralBorder = Color(0xFFD6C7B2)

sealed interface PendingRejectTarget {
    val displayTitle: String
    val phoneNumber: String

    data class OrgMembership(
        val membership: OrganizationMembershipItem,
        val orgName: String,
        val resolvedPhone: String
    ) : PendingRejectTarget {
        override val displayTitle: String = orgName
        override val phoneNumber: String = resolvedPhone
    }

    data class GeneralRequest(
        val request: UserRequest
    ) : PendingRejectTarget {
        override val displayTitle: String = request.userName.ifBlank { request.targetTitle }
        override val phoneNumber: String = request.phone
    }
}

@Composable
fun FixedPhoneActionButtonsRow(
    phoneText: String,
    secondarySubtitle: String = "",
    currentStatus: String,
    tagPrefix: String,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    onSuspendClick: () -> Unit
) {
    val normalized = currentStatus.trim().uppercase()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CreamBg,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = DeepGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MokText(
                            text = phoneText.ifBlank { "شماره ثبت‌نشده" },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        if (secondarySubtitle.isNotBlank()) {
                            MokText(
                                text = secondarySubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                // سه دکمه عملیاتی ثابت کنار شماره موبایل: سبز (تأیید)، قرمز (رد)، آبی (معلق)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusSquareActionButton(
                        icon = Icons.Default.Check,
                        contentDescription = "تأیید درخواست",
                        activeColor = ApproveGreen,
                        isSelected = normalized == "APPROVED",
                        tag = "${tagPrefix}_APPROVED",
                        onClick = onApproveClick
                    )
                    StatusSquareActionButton(
                        icon = Icons.Default.Close,
                        contentDescription = "رد درخواست",
                        activeColor = RejectRed,
                        isSelected = normalized == "REJECTED",
                        tag = "${tagPrefix}_REJECTED",
                        onClick = onRejectClick
                    )
                    StatusSquareActionButton(
                        icon = Icons.Default.Pause,
                        contentDescription = "معلق کردن درخواست",
                        activeColor = SuspendBlue,
                        isSelected = normalized == "SUSPENDED",
                        tag = "${tagPrefix}_SUSPENDED",
                        onClick = onSuspendClick
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusSquareActionButton(
    icon: ImageVector,
    contentDescription: String,
    activeColor: Color,
    isSelected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) activeColor else activeColor.copy(alpha = 0.12f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.2.dp,
            color = if (isSelected) activeColor else activeColor.copy(alpha = 0.55f)
        ),
        shadowElevation = if (isSelected) 4.dp else 0.dp,
        modifier = Modifier
            .size(48.dp)
            .semantics { selected = isSelected }
            .testTag(tag)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isSelected) WarmWhite else activeColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun RequestStatusBadgePill(
    statusLabelFa: String,
    rawStatus: String
) {
    val norm = rawStatus.trim().uppercase()
    val tint = when (norm) {
        "APPROVED" -> ApproveGreen
        "REJECTED" -> RejectRed
        "SUSPENDED" -> SuspendBlue
        else -> DeepGold
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f))
    ) {
        MokText(
            text = "وضعیت فعلی: $statusLabelFa",
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ApprovalCodeAndHistoryBlock(
    rawStatus: String,
    oneTimeCode: String,
    codeUsedAt: String,
    reviewedByAdminId: String,
    statusHistory: List<RequestStatusHistoryEntry>,
    codeTestTag: String
) {
    var showHistory by remember { mutableStateOf(false) }
    val norm = rawStatus.trim().uppercase()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (norm == "APPROVED" && oneTimeCode.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ApproveGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, ApproveGreen.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(codeTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = "کد یک‌بارمصرف تأیید",
                            tint = ApproveGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        MokText(
                            text = "کد ۶ رقمی یک‌بارمصرف: $oneTimeCode" +
                                if (codeUsedAt.isNotBlank()) " (استفاده‌شده)" else " (فعال)",
                            style = MaterialTheme.typography.labelLarge,
                            color = ApproveGreen,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            } else if (norm == "SUSPENDED") {
                MokText(
                    text = "این درخواست معلق شده و بدون تولید کد است؛ در هر زمان می‌توانید آن را تأیید یا رد کنید.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuspendBlue,
                    fontWeight = FontWeight.Normal
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = if (reviewedByAdminId.isNotBlank()) {
                        "آخرین بررسی توسط مدیر: $reviewedByAdminId"
                    } else {
                        "هنوز توسط مدیر بررسی نشده است"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown.copy(alpha = 0.78f)
                )
                if (statusHistory.isNotEmpty()) {
                    TextButton(
                        onClick = { showHistory = !showHistory },
                        modifier = Modifier.testTag("${codeTestTag}_history_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "سوابق تغییر وضعیت",
                            tint = DeepGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        MokText(
                            text = if (showHistory) "بستن سوابق (${statusHistory.size})" else "سوابق (${statusHistory.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            if (showHistory && statusHistory.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, NeutralBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = "تاریخچه تغییرات وضعیت",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        statusHistory.asReversed().forEach { entry ->
                            val fromLabel = if (entry.fromStatus.isBlank()) "ثبت اولیه" else UserRequestStatus.labelFa(entry.fromStatus)
                            val toLabel = UserRequestStatus.labelFa(entry.toStatus)
                            MokText(
                                text = "• از «$fromLabel» به «$toLabel» | مدیر: ${entry.adminId.ifBlank { "سیستم" }}" +
                                    (if (entry.codeGenerated) " | صدور کد ۶ رقمی" else "") +
                                    (if (entry.timestamp.isNotBlank()) " | ${entry.timestamp.take(19).replace('T', ' ')}" else ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminOrgMembershipRequestCard(
    membership: OrganizationMembershipItem,
    organizations: List<OrganizationItem>,
    managedUsers: List<AppUser>,
    onApprove: () -> Unit,
    onRequestRejectConfirmation: (PendingRejectTarget.OrgMembership) -> Unit,
    onSuspend: () -> Unit
) {
    val orgName = organizations.firstOrNull { it.id == membership.organizationId }?.name ?: membership.organizationId
    val matchedUser = managedUsers.firstOrNull { it.userId == membership.userId || it.id == membership.userId }
    val resolvedName = membership.userName.ifBlank { matchedUser?.name.orEmpty() }.ifBlank { membership.userId }
    val resolvedPhone = membership.userPhone.ifBlank { matchedUser?.phone.orEmpty() }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_org_mem_card_${membership.id}")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText(
                        text = "$orgName • ${membership.trackKey}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    RequestStatusBadgePill(
                        statusLabelFa = OrganizationMembershipStatus.labelFa(membership.status),
                        rawStatus = membership.status
                    )
                }

                FixedPhoneActionButtonsRow(
                    phoneText = resolvedPhone.ifBlank { "شناسه: ${membership.userId}" },
                    secondarySubtitle = buildString {
                        append("متقاضی: $resolvedName")
                        if (membership.subUnit.isNotBlank()) append(" • زیرمجموعه: ${membership.subUnit}")
                    },
                    currentStatus = membership.status,
                    tagPrefix = "admin_org_mem_${membership.id}",
                    onApproveClick = onApprove,
                    onRejectClick = {
                        onRequestRejectConfirmation(
                            PendingRejectTarget.OrgMembership(
                                membership = membership,
                                orgName = "$resolvedName ($orgName)",
                                resolvedPhone = resolvedPhone.ifBlank { membership.userId }
                            )
                        )
                    },
                    onSuspendClick = onSuspend
                )

                ApprovalCodeAndHistoryBlock(
                    rawStatus = membership.status,
                    oneTimeCode = membership.oneTimeCode,
                    codeUsedAt = membership.codeUsedAt,
                    reviewedByAdminId = membership.reviewedByAdminId,
                    statusHistory = membership.statusHistory,
                    codeTestTag = "admin_org_mem_${membership.id}_code"
                )
            }
        }
    }
}

@Composable
fun AdminGeneralMembershipRequestCard(
    request: UserRequest,
    onApprove: () -> Unit,
    onRequestRejectConfirmation: (PendingRejectTarget.GeneralRequest) -> Unit,
    onSuspend: () -> Unit,
    onOpenReviewDialog: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_req_card_${request.id}")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText(
                        text = "${request.userName} (${request.phone})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    RequestStatusBadgePill(
                        statusLabelFa = UserRequestStatus.labelFa(request.status),
                        rawStatus = request.status
                    )
                }

                FixedPhoneActionButtonsRow(
                    phoneText = request.phone,
                    secondarySubtitle = "${request.requestType} • ${request.targetTitle}",
                    currentStatus = request.status,
                    tagPrefix = "admin_req_${request.id}",
                    onApproveClick = onApprove,
                    onRejectClick = {
                        onRequestRejectConfirmation(PendingRejectTarget.GeneralRequest(request))
                    },
                    onSuspendClick = onSuspend
                )

                MokText(
                    text = "${request.requestType} • ${request.targetTitle} • ${JalaliCalendar.formatTimestamp(request.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )

                if (request.participantRole.isNotBlank() || request.instrument.isNotBlank()) {
                    MokText(
                        text = "نقش: ${request.participantRole} • ساز: ${request.instrument}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }

                MokText(request.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)

                if (request.reviewNotes.isNotBlank() || request.assignedTo.isNotBlank()) {
                    MokText(
                        text = buildString {
                            if (request.assignedTo.isNotBlank()) append("مسئول بررسی: ${request.assignedTo}  ")
                            if (request.reviewNotes.isNotBlank()) append("یادداشت بررسی: ${request.reviewNotes}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                }

                ApprovalCodeAndHistoryBlock(
                    rawStatus = request.status,
                    oneTimeCode = request.oneTimeCode,
                    codeUsedAt = request.codeUsedAt,
                    reviewedByAdminId = request.reviewedByAdminId,
                    statusHistory = request.statusHistory,
                    codeTestTag = "admin_req_${request.id}_code"
                )

                OutlinedButton(
                    onClick = onOpenReviewDialog,
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_req_review_btn_${request.id}")
                ) {
                    MokText("ثبت یادداشت / ارجاع بررسی", color = TextPrimary, fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
fun ConfirmRejectRequestDialog(
    target: PendingRejectTarget,
    onDismiss: () -> Unit,
    onConfirmReject: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                MokText(
                    text = "تأیید نهایی رد درخواست",
                    style = MaterialTheme.typography.titleMedium,
                    color = RejectRed,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(
                        text = "آیا از رد درخواست «${target.displayTitle}» با شماره موبایل ${target.phoneNumber} اطمینان دارید؟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    MokText(
                        text = "• پس از رد، وضعیت درخواست به‌صورت دائمی در سوابق و گزارش ممیزی ثبت می‌شود (درخواست حذف نخواهد شد) و هر کد تأیید صادرشده غیرفعال می‌گردد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.8f)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmReject,
                    colors = ButtonDefaults.buttonColors(containerColor = RejectRed, contentColor = WarmWhite),
                    modifier = Modifier.testTag("admin_confirm_reject_btn")
                ) {
                    MokText("تأیید نهایی و رد درخواست", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("admin_cancel_reject_btn")
                ) {
                    MokText("انصراف", color = TextPrimary)
                }
            }
        )
    }
}
