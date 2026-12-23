package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.BtmoGateMembershipStatus
import com.example.data.model.BtmoMembershipGateState
import com.example.data.model.EventPerformerApplicationRecord
import com.example.ui.theme.DeepGold
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

@Composable
fun BtmoMembershipGateCard(
    eventKey: String,
    eventTitleFa: String,
    lockedMessage: String,
    lockedButtonLabel: String,
    isAuthenticated: Boolean,
    gateState: BtmoMembershipGateState,
    existingApplication: EventPerformerApplicationRecord? = null,
    unlockedActionLabel: String = "ثبت درخواست اجراکننده",
    onOpenBtmo: () -> Unit,
    onRetryCheck: () -> Unit,
    onOpenPerformerForm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = when {
        gateState.isLoading -> MokDeepNavy
        gateState.errorMessage.isNotBlank() -> StageBurgundy
        !isAuthenticated -> MokDeepNavy
        gateState.canApplyForPerformance -> TraditionalJade
        gateState.status == BtmoGateMembershipStatus.PENDING -> DeepGold
        gateState.status == BtmoGateMembershipStatus.REJECTED ||
            gateState.status == BtmoGateMembershipStatus.SUSPENDED -> StageBurgundy
        else -> MokDeepNavy
    }

    val icon = when {
        gateState.errorMessage.isNotBlank() -> Icons.Default.ErrorOutline
        gateState.canApplyForPerformance -> Icons.Default.VerifiedUser
        gateState.status == BtmoGateMembershipStatus.PENDING -> Icons.Default.HourglassTop
        gateState.status == BtmoGateMembershipStatus.SUSPENDED -> Icons.Default.Block
        else -> Icons.Default.Lock
    }

    val statusTitle = when {
        gateState.isLoading -> "در حال بررسی وضعیت عضویت BTMO"
        gateState.errorMessage.isNotBlank() -> "خطا در بررسی وضعیت عضویت BTMO"
        !isAuthenticated -> "ثبت درخواست اجراکنندگی قفل است"
        gateState.canApplyForPerformance -> "عضویت BTMO شما تأیید شده است"
        gateState.status == BtmoGateMembershipStatus.PENDING -> "عضویت BTMO در انتظار بررسی"
        gateState.status == BtmoGateMembershipStatus.REJECTED -> "عضویت BTMO تأیید نشده است"
        gateState.status == BtmoGateMembershipStatus.SUSPENDED -> "عضویت BTMO غیرفعال / منقضی است"
        else -> "ثبت درخواست اجراکنندگی قفل است"
    }

    val bodyText = when {
        gateState.isLoading -> "لطفاً صبر کنید؛ در حال استعلام مستقیم وضعیت عضویت BTMO از سرور هستیم."
        gateState.errorMessage.isNotBlank() -> gateState.errorMessage
        !isAuthenticated -> lockedMessage
        gateState.canApplyForPerformance -> {
            val name = gateState.verifiedProfile.fullName.ifBlank { "عضو گرامی" }
            val role = gateState.membershipRole.ifBlank { "عضو رسمی BTMO" }
            "هویت شما ($name — $role) در BTMO تأیید شده و ثبت درخواست اجراکنندگی در «$eventTitleFa» برای شما فعال است."
        }
        gateState.status == BtmoGateMembershipStatus.PENDING ->
            "درخواست عضویت شما در BTMO ثبت شده و در انتظار بررسی کارشناس است."
        gateState.status == BtmoGateMembershipStatus.REJECTED -> {
            val reason = gateState.rejectionReason.trim()
            if (reason.isNotBlank()) {
                "درخواست عضویت شما در BTMO تأیید نشده است.\nدلیل: $reason"
            } else {
                "درخواست عضویت شما در BTMO تأیید نشده است."
            }
        }
        gateState.status == BtmoGateMembershipStatus.SUSPENDED ->
            gateState.deactivationReason.ifBlank {
                "عضویت BTMO شما در حال حاضر تعلیق یا منقضی شده است. برای فعال‌سازی مجدد به BTMO مراجعه کنید."
            }
        else -> lockedMessage
    }

    val tagPrefix = "btmo_gate_${eventKey.lowercase()}"

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WarmWhite,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.28f)),
            shadowElevation = 2.dp,
            modifier = modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (gateState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.2.dp,
                                color = accentColor
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = statusTitle,
                                tint = accentColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MokText(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("${tagPrefix}_title")
                        )
                        MokText(
                            text = "سامانه احراز عضویت BTMO",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                }

                MokText(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.testTag("${tagPrefix}_message")
                )

                if (gateState.canApplyForPerformance && existingApplication != null && existingApplication.isActive) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TraditionalJade.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${tagPrefix}_existing_app")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "وضعیت درخواست اجراکننده",
                                tint = TraditionalJade,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(
                                    text = "درخواست اجراکنندگی شما: ${existingApplication.status.titleFa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                if (existingApplication.reviewerNotes.isNotBlank()) {
                                    MokText(
                                        text = existingApplication.reviewerNotes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    gateState.isLoading -> Unit

                    gateState.errorMessage.isNotBlank() -> {
                        OutlinedButton(
                            onClick = onRetryCheck,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("${tagPrefix}_retry_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            MokText("بررسی مجدد وضعیت BTMO")
                        }
                    }

                    gateState.canApplyForPerformance -> {
                        val hasActive = existingApplication != null && existingApplication.isActive
                        if (!hasActive) {
                            Button(
                                onClick = onOpenPerformerForm,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TraditionalJade,
                                    contentColor = WarmWhite
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${tagPrefix}_apply_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                MokText(unlockedActionLabel)
                            }
                        }
                    }

                    else -> {
                        val primaryLabel = when {
                            !isAuthenticated -> lockedButtonLabel
                            gateState.status == BtmoGateMembershipStatus.PENDING -> "مشاهده وضعیت درخواست در BTMO"
                            gateState.status == BtmoGateMembershipStatus.REJECTED -> "پیگیری یا ثبت مجدد در BTMO"
                            gateState.status == BtmoGateMembershipStatus.SUSPENDED -> "تمدید یا فعال‌سازی در BTMO"
                            else -> lockedButtonLabel
                        }
                        val btnColor: Color = if (gateState.status == BtmoGateMembershipStatus.REJECTED ||
                            gateState.status == BtmoGateMembershipStatus.SUSPENDED
                        ) {
                            StageBurgundy
                        } else {
                            MokDeepNavy
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenBtmo,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnColor,
                                    contentColor = WarmWhite
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${tagPrefix}_open_btmo_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                MokText(primaryLabel)
                            }
                            if (isAuthenticated) {
                                OutlinedButton(
                                    onClick = onRetryCheck,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("${tagPrefix}_refresh_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    MokText("استعلام مجدد از BTMO")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
