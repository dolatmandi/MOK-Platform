package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EventRoleAccessState
import com.example.data.model.EventRoleAccessStatus
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

/**
 * Shared access status row for Event roles (6 open guest-accessible roles vs
 * 5 expert-approval-required roles). Keeps delicate Normal (400) typography.
 */
@Composable
fun EventRoleAccessCard(
    roleState: EventRoleAccessState,
    accentColor: Color = MokRoyalNavy,
    openButtonLabel: String = "ورود و استفاده آزاد",
    requestButtonLabel: String = "ثبت درخواست برای تأیید کارشناس",
    approvedButtonLabel: String = "ورود به امکانات اختصاصی",
    allowGuestRequest: Boolean = false,
    guestRequestButtonLabel: String = "ارسال درخواست",
    guestMessageOverride: String = "",
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (roleState.status) {
        EventRoleAccessStatus.OPEN_DIRECT,
        EventRoleAccessStatus.APPROVED -> TraditionalJade
        EventRoleAccessStatus.PENDING -> FestivalAmber
        EventRoleAccessStatus.REJECTED,
        EventRoleAccessStatus.EXPIRED_OR_INACTIVE -> ErrorRed
        EventRoleAccessStatus.REQUIRES_LOGIN,
        EventRoleAccessStatus.NOT_REQUESTED -> accentColor
    }
    val statusIcon = when (roleState.status) {
        EventRoleAccessStatus.OPEN_DIRECT -> Icons.Default.LockOpen
        EventRoleAccessStatus.APPROVED -> Icons.Default.CheckCircle
        EventRoleAccessStatus.PENDING -> Icons.Default.HourglassTop
        EventRoleAccessStatus.REJECTED,
        EventRoleAccessStatus.EXPIRED_OR_INACTIVE -> Icons.Default.ReportProblem
        EventRoleAccessStatus.REQUIRES_LOGIN,
        EventRoleAccessStatus.NOT_REQUESTED -> Icons.Default.Lock
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (roleState.allowed) WarmWhite else ParchmentCream.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (roleState.allowed) badgeColor.copy(alpha = 0.45f) else GoldHairline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_role_card_${roleState.entitlementKey}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = roleState.status.labelFa,
                        tint = badgeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    MokText(
                        text = roleState.titleFa,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
                Spacer(Modifier.width(8.dp))
                val badgeLabel = if (allowGuestRequest && roleState.status == EventRoleAccessStatus.REQUIRES_LOGIN) {
                    "ثبت درخواست آزاد"
                } else {
                    roleState.status.labelFa
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.12f),
                    modifier = Modifier.testTag("event_role_status_${roleState.entitlementKey}")
                ) {
                    MokText(
                        text = badgeLabel,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            MokText(
                text = if (allowGuestRequest && roleState.status == EventRoleAccessStatus.REQUIRES_LOGIN && guestMessageOverride.isNotBlank()) {
                    guestMessageOverride
                } else {
                    roleState.messageFa
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                fontWeight = FontWeight.Normal
            )

            if (roleState.adminNote.isNotBlank()) {
                MokText(
                    text = "توضیح کارشناس: ${roleState.adminNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }

            when (roleState.status) {
                EventRoleAccessStatus.OPEN_DIRECT -> {
                    OutlinedButton(
                        onClick = onActionClick,
                        border = BorderStroke(1.2.dp, TraditionalJade),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("event_role_action_${roleState.entitlementKey}")
                    ) {
                        MokText(openButtonLabel, color = TraditionalJade, fontWeight = FontWeight.Normal)
                    }
                }
                EventRoleAccessStatus.APPROVED -> {
                    Button(
                        onClick = onActionClick,
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("event_role_action_${roleState.entitlementKey}")
                    ) {
                        MokText(approvedButtonLabel, fontWeight = FontWeight.Normal)
                    }
                }
                EventRoleAccessStatus.PENDING -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("event_role_action_${roleState.entitlementKey}")
                    ) {
                        MokText("در انتظار بررسی کارشناس (قفل تا زمان تأیید)", color = FestivalAmber, fontWeight = FontWeight.Normal)
                    }
                }
                EventRoleAccessStatus.REQUIRES_LOGIN -> {
                    Button(
                        onClick = onActionClick,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = WarmWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("event_role_action_${roleState.entitlementKey}")
                    ) {
                        MokText(
                            text = if (allowGuestRequest) guestRequestButtonLabel else "ورود به حساب و ارسال درخواست",
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                EventRoleAccessStatus.NOT_REQUESTED,
                EventRoleAccessStatus.REJECTED,
                EventRoleAccessStatus.EXPIRED_OR_INACTIVE -> {
                    Button(
                        onClick = onActionClick,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = WarmWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("event_role_action_${roleState.entitlementKey}")
                    ) {
                        MokText(
                            text = if (roleState.status == EventRoleAccessStatus.REJECTED) "ارسال مجدد درخواست به کارشناس"
                            else requestButtonLabel,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
