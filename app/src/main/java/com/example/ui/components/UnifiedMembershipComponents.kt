package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MembershipAccessTier
import com.example.data.model.PortalAuthSession
import com.example.data.model.SUBSCRIPTION_EXPIRY_WARNING_TEXT
import com.example.data.model.UnifiedMembershipCountdown
import com.example.data.model.UnifiedMembershipRecord
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.IdentityValidators
import com.example.util.JalaliCalendar
import kotlinx.coroutines.delay

@Composable
fun SubscriptionCountdownBadge(
    status: String,
    requiresSubscription: Boolean,
    startAtMs: Long,
    endAtMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val upperStatus = status.trim().uppercase()
    val snapshot = remember(upperStatus, requiresSubscription, startAtMs, endAtMs, nowMs) {
        UnifiedMembershipCountdown.compute(
            status = upperStatus,
            requiresSubscription = requiresSubscription,
            startAtMs = startAtMs,
            endAtMs = endAtMs,
            nowMs = nowMs
        )
    }
    val (bg, fg, border) = when {
        snapshot.isExpired -> Triple(ErrorRed.copy(alpha = 0.12f), ErrorRed, ErrorRed.copy(alpha = 0.35f))
        upperStatus == "REJECTED" -> Triple(ErrorRed.copy(alpha = 0.12f), ErrorRed, ErrorRed.copy(alpha = 0.35f))
        upperStatus == "RENEWAL_PENDING" -> Triple(FestivalAmber.copy(alpha = 0.16f), FestivalAmber, FestivalAmber.copy(alpha = 0.45f))
        snapshot.isExpiringSoon -> Triple(FestivalAmber.copy(alpha = 0.14f), FestivalAmber, FestivalAmber.copy(alpha = 0.45f))
        (upperStatus == "ACTIVE" || upperStatus == "APPROVED") && requiresSubscription -> Triple(TraditionalJade.copy(alpha = 0.12f), TraditionalJade, TraditionalJade.copy(alpha = 0.35f))
        upperStatus == "ACTIVE" || upperStatus == "APPROVED" -> Triple(SuccessGreen.copy(alpha = 0.12f), SuccessGreen, SuccessGreen.copy(alpha = 0.32f))
        upperStatus == "PENDING" -> Triple(DeepGold.copy(alpha = 0.12f), DeepGold, GoldAccent.copy(alpha = 0.4f))
        upperStatus == "BTMO_REQUIRED" -> Triple(ErrorRed.copy(alpha = 0.10f), ErrorRed, ErrorRed.copy(alpha = 0.35f))
        else -> Triple(ParchmentCream, TextSecondary, GoldHairline)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = if (compact) 2.dp else 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = when {
                    snapshot.isExpired -> Icons.Default.Warning
                    upperStatus == "REJECTED" -> Icons.Default.Cancel
                    upperStatus == "RENEWAL_PENDING" -> Icons.Default.Autorenew
                    snapshot.isExpiringSoon -> Icons.Default.NotificationsActive
                    requiresSubscription && (upperStatus == "ACTIVE" || upperStatus == "APPROVED") -> Icons.Default.Timer
                    upperStatus == "ACTIVE" || upperStatus == "APPROVED" -> Icons.Default.Verified
                    upperStatus == "PENDING" -> Icons.Default.HourglassTop
                    else -> Icons.Default.Lock
                },
                contentDescription = snapshot.labelFa,
                tint = fg,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = snapshot.labelFa,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileUnifiedMembershipCard(
    overview: UnifiedMembershipUserOverview,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenTickets: () -> Unit,
    onRequestEntitlement: (entitlementKey: String, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var liveNowMs by remember(overview.serverTimeMs) {
        mutableLongStateOf(if (overview.serverTimeMs > 0L) overview.serverTimeMs else System.currentTimeMillis())
    }
    LaunchedEffect(overview.serverTimeMs) {
        val baseServer = if (overview.serverTimeMs > 0L) overview.serverTimeMs else System.currentTimeMillis()
        val baseLocal = System.currentTimeMillis()
        while (true) {
            liveNowMs = baseServer + (System.currentTimeMillis() - baseLocal)
            delay(60_000L)
        }
    }

    val expiringWarning = remember(overview, liveNowMs) {
        overview.activeSubscriptions.any { rec ->
            UnifiedMembershipCountdown.compute(
                status = rec.status,
                requiresSubscription = rec.requiresSubscription,
                startAtMs = rec.startAtMs,
                endAtMs = rec.endAtMs,
                nowMs = liveNowMs
            ).isExpiringSoon
        } || overview.warningText.isNotBlank()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_unified_membership_card"),
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = WarmWhite),
        border = BorderStroke(1.dp, GoldHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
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
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = "وضعیت عضویت و اشتراک",
                        tint = DeepGold,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "وضعیت عضویت و اشتراک ۳۰ روزه",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("profile_membership_refresh_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DeepGold)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "به‌روزرسانی وضعیت اشتراک",
                            tint = DarkBrown
                        )
                    }
                }
            }

            if (expiringWarning) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FestivalAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_subscription_expiry_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "هشدار پایان اعتبار",
                                tint = FestivalAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = overview.warningText.ifBlank { SUBSCRIPTION_EXPIRY_WARNING_TEXT },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenTickets,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profile_subscription_renew_ticket_button"),
                            border = BorderStroke(1.dp, FestivalAmber)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SupportAgent,
                                contentDescription = null,
                                tint = FestivalAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("ثبت تیکت پشتیبانی برای تمدید", color = FestivalAmber)
                        }
                    }
                }
            }

            val subscriptionRecords = remember(overview.records) {
                overview.records.filter { it.requiresSubscription }
            }
            val permanentRecords = remember(overview.records) {
                overview.records.filter { !it.requiresSubscription && it.tier == MembershipAccessTier.PERMANENT }
            }

            if (subscriptionRecords.isEmpty() && permanentRecords.isEmpty()) {
                Text(
                    text = "هنوز عضویت اختصاصی یا اشتراک فعالی برای حساب شما ثبت نشده است. دسترسی‌های آزاد مانند باشگاه عمومی، برگ‌ریزان، نمایشگاه موسیقی، تالار و تماشای رویدادها بدون محدودیت برای شما باز است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (subscriptionRecords.isNotEmpty()) {
                Text(
                    text = "اشتراک‌های ۳۰ روزه",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                subscriptionRecords.forEach { rec ->
                    ProfileSubscriptionRow(record = rec, nowMs = liveNowMs)
                }
            }

            if (permanentRecords.isNotEmpty()) {
                HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))
                Text(
                    text = "عضویت‌های دائمی و در انتظار تأیید کارشناس",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                permanentRecords.forEach { rec ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.entitlementTitleFa,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = rec.categoryFa.ifBlank { rec.tier.labelFa },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        SubscriptionCountdownBadge(
                            status = rec.status,
                            requiresSubscription = false,
                            startAtMs = rec.startAtMs,
                            endAtMs = rec.endAtMs,
                            nowMs = liveNowMs,
                            compact = true
                        )
                    }
                }
            }

            // Quick self-service request chips for popular gated sections not yet requested
            val requestedKeys = remember(overview.records) {
                overview.records
                    .filter { it.status == "ACTIVE" || it.status == "PENDING" }
                    .map { it.entitlementKey }
                    .toSet()
            }
            val quickOptions = remember(requestedKeys) {
                listOf(
                    "ORGANIZATION_MEMBER" to "عضویت دائمی تشکل‌ها",
                    "CLUB_MEMBER" to "عضویت کلوب (۳۰ روزه)",
                    "ENSEMBLE_SUBSCRIPTION" to "گروه‌نوازی (۳۰ روزه)",
                    "HOUSE_MEMBER" to "خانه نوازنده‌ها (۳۰ روزه)",
                    "AMBASSADOR_PORTAL" to "پورتال سفیران (۳۰ روزه)",
                    "GOLDEN_ANGELS_PORTAL" to "سفیران گلدن آنجلز (۳۰ روزه)",
                    "ATLAS_PORTAL" to "پورتال آتلس‌ها (۳۰ روزه)"
                ).filterNot { it.first in requestedKeys }
            }
            if (quickOptions.isNotEmpty()) {
                HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))
                Text(
                    text = "ارسال درخواست جدید عضویت یا اشتراک:",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickOptions.forEach { (key, label) ->
                        OutlinedButton(
                            onClick = { onRequestEntitlement(key, "") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profile_request_$key"),
                            border = BorderStroke(1.dp, GoldHairline),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSubscriptionRow(
    record: UnifiedMembershipRecord,
    nowMs: Long
) {
    val snapshot = remember(record, nowMs) {
        UnifiedMembershipCountdown.compute(
            status = record.status,
            requiresSubscription = true,
            startAtMs = record.startAtMs,
            endAtMs = record.endAtMs,
            nowMs = nowMs
        )
    }
    val progressColor = when {
        snapshot.isExpired -> ErrorRed
        snapshot.isExpiringSoon -> FestivalAmber
        else -> TraditionalJade
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ParchmentCream.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, GoldHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_sub_row_${record.entitlementKey}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.entitlementTitleFa,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                SubscriptionCountdownBadge(
                    status = record.status,
                    requiresSubscription = true,
                    startAtMs = record.startAtMs,
                    endAtMs = record.endAtMs,
                    nowMs = nowMs,
                    compact = true
                )
            }
            if (record.startAtMs > 0L || record.endAtMs > 0L) {
                LinearProgressIndicator(
                    progress = { snapshot.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = progressColor,
                    trackColor = Color.White
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (record.startAtMs > 0L) {
                            "شروع: ${JalaliCalendar.formatEpochJalaliDate(record.startAtMs)}"
                        } else {
                            "شروع: ثبت نشده"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (record.endAtMs > 0L) {
                            "پایان: ${JalaliCalendar.formatEpochJalaliDate(record.endAtMs)}"
                        } else {
                            "پایان: ثبت نشده"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (snapshot.isExpired || snapshot.isExpiringSoon) progressColor else TextSecondary,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
            val hasPendingRenewal = record.effectiveUiStatus.equals("RENEWAL_PENDING", ignoreCase = true) ||
                (record.status == "PENDING" && record.requestKind.equals("RENEWAL", ignoreCase = true))
            if (hasPendingRenewal) {
                Text(
                    text = "درخواست تمدید ۳۰ روزه ثبت شده و در انتظار تأیید کارشناس است (اعتبار فعلی حفظ می‌شود).",
                    style = MaterialTheme.typography.labelSmall,
                    color = FestivalAmber,
                    fontWeight = FontWeight.Normal
                )
            }
            if (record.btmoEligible && record.status == "ACTIVE") {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = TraditionalJade.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = record.btmoStatusLabelFa.ifBlank { "مجاز برای BTMO" },
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (record.status == "REJECTED" && record.rejectionReason.isNotBlank()) {
                Text(
                    text = "علت رد کارشناس: ${record.rejectionReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ErrorRed,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun MusicClinicMembershipRequestsCard(
    overview: UnifiedMembershipUserOverview,
    isAuthenticated: Boolean,
    isBusy: Boolean,
    onRequireAuth: () -> Unit,
    onSubmitClinicRequest: (entitlementKey: String, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var noteDraft by remember { mutableStateOf("") }
    var selectedKey by remember { mutableStateOf("") }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("music_clinic_membership_requests_card"),
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = WarmWhite),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = "درخواست‌های رسمی کلینیک موسیقی",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = "درخواست‌های زیر پس از ثبت، به‌صورت متمرکز در پنل مدیریت (مدیریت شماره‌ها) بررسی و توسط کارشناس تأیید یا فعال‌سازی می‌شوند.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            UnifiedMembershipCountdown.defaultClinicRequests.forEach { (clinicKey, title, subtitle) ->
                val targetKey = when (clinicKey) {
                    "CLINIC_BTMO_REGISTRATION" -> "BTMO_SUBSCRIPTION"
                    "CLINIC_CHAIR_SPEAKER" -> "CHAIR_SPEAKER"
                    "CLINIC_MUSIC_NIGHTS_PERFORMER" -> "MUSIC_NIGHTS_PERFORMER"
                    else -> clinicKey
                }
                val existing = overview.records.firstOrNull {
                    it.entitlementKey == targetKey && it.status in setOf("ACTIVE", "PENDING", "EXPIRED", "REJECTED")
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ParchmentCream.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clinic_request_card_$clinicKey")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (existing != null) {
                                Spacer(Modifier.width(8.dp))
                                SubscriptionCountdownBadge(
                                    status = existing.status,
                                    requiresSubscription = existing.requiresSubscription,
                                    startAtMs = existing.startAtMs,
                                    endAtMs = existing.endAtMs,
                                    compact = true
                                )
                            }
                        }
                        if (selectedKey == clinicKey && isAuthenticated) {
                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = { noteDraft = it },
                                label = { Text("توضیحات تکمیلی برای کارشناس (اختیاری)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clinic_request_note_$clinicKey"),
                                minLines = 2,
                                maxLines = 4
                            )
                        }
                        val alreadyOpen = existing != null && (existing.status == "PENDING" || existing.status == "ACTIVE")
                        if (!alreadyOpen) {
                            Button(
                                onClick = {
                                    if (!isAuthenticated) {
                                        onRequireAuth()
                                    } else if (selectedKey != clinicKey) {
                                        selectedKey = clinicKey
                                    } else {
                                        onSubmitClinicRequest(clinicKey, noteDraft.trim())
                                        noteDraft = ""
                                        selectedKey = ""
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("clinic_request_submit_$clinicKey"),
                                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite)
                            ) {
                                if (isBusy && selectedKey == clinicKey) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = WarmWhite)
                                } else {
                                    Text(
                                        text = when {
                                            !isAuthenticated -> "ورود به حساب و ثبت درخواست"
                                            selectedKey == clinicKey -> "تأیید و ارسال درخواست به کارشناس"
                                            else -> "ثبت درخواست"
                                        }
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (existing?.status == "ACTIVE") SuccessGreen else DeepGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (existing?.status == "ACTIVE") "این بخش برای حساب شما فعال است." else "درخواست شما در صف بررسی کارشناس قرار دارد.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (existing?.status == "ACTIVE") SuccessGreen else DeepGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Unified 30-day membership & renewal action card with TWO distinct icons:
 * 1) «درخواست عضویت» (Icons.Default.PersonAdd)
 * 2) «تمدید عضویت» (Icons.Default.Autorenew)
 * Includes status badge, start/end dates, countdown, optional «مجاز برای BTMO» badge,
 * auto-filled profile identity dialog (plus restricted National ID for Atlas), and non-destructive overwrite check.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedTwoIconMembershipCard(
    entitlementKey: String,
    sectionTitleFa: String,
    sectionSubtitleFa: String,
    overview: UnifiedMembershipUserOverview,
    portalSession: PortalAuthSession,
    isBusy: Boolean,
    requiresNationalId: Boolean = false,
    showBtmoBadge: Boolean = false,
    onRequireAuth: () -> Unit,
    onSubmitRequest: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = entitlementKey.lowercase()
) {
    val record = remember(overview.records, entitlementKey) {
        val matching = overview.records.filter {
            it.entitlementKey.equals(entitlementKey, ignoreCase = true)
        }
        matching.firstOrNull { it.status == "ACTIVE" }
            ?: matching.firstOrNull { it.status == "PENDING" }
            ?: matching.firstOrNull { it.status == "EXPIRED" }
            ?: matching.firstOrNull()
    }
    val catalogItem = remember(overview.catalog, entitlementKey) {
        overview.catalog.firstOrNull { it.key.equals(entitlementKey, ignoreCase = true) }
    }
    var activeDialogKind by remember(entitlementKey) { mutableStateOf<String?>(null) }
    val nowMs = if (overview.serverTimeMs > 0L) overview.serverTimeMs else System.currentTimeMillis()
    val effectiveStatus = catalogItem?.effectiveUiStatus?.ifBlank { record?.effectiveUiStatus ?: "NONE" }
        ?: record?.effectiveUiStatus?.ifBlank { record.status } ?: "NONE"
    val isActive = (record != null && (record.status == "ACTIVE" || effectiveStatus == "ACTIVE" || effectiveStatus == "RENEWAL_PENDING")) ||
        catalogItem?.allowed == true
    val isRenewalPending = catalogItem?.hasPendingRenewal == true ||
        effectiveStatus.equals("RENEWAL_PENDING", ignoreCase = true) ||
        (record?.status == "PENDING" && record.requestKind.equals("RENEWAL", ignoreCase = true))
    val isInitialPending = record?.status == "PENDING" && !isRenewalPending
    val isRejected = record?.status == "REJECTED" && !isActive
    val isBtmoEligible = catalogItem?.btmoEligible == true || record?.btmoEligible == true || (showBtmoBadge && isActive)

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}_two_icon_membership_card"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sectionTitleFa,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
                        text = sectionSubtitleFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Normal
                    )
                }
                Spacer(Modifier.width(8.dp))
                SubscriptionCountdownBadge(
                    status = effectiveStatus,
                    requiresSubscription = record?.requiresSubscription ?: true,
                    startAtMs = record?.startAtMs ?: 0L,
                    endAtMs = record?.endAtMs ?: 0L,
                    nowMs = nowMs,
                    compact = true,
                    modifier = Modifier.testTag("${tagPrefix}_status_badge")
                )
            }

            if (isBtmoEligible) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = TraditionalJade.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("${tagPrefix}_btmo_eligible_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "مجاز برای BTMO",
                            tint = TraditionalJade,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = record?.btmoStatusLabelFa?.ifBlank { "مجاز برای BTMO" } ?: "مجاز برای BTMO",
                            style = MaterialTheme.typography.labelMedium,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            if (effectiveStatus.equals("BTMO_REQUIRED", ignoreCase = true)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${tagPrefix}_btmo_required_notice")
                ) {
                    Text(
                        text = "عضویت و تمدید این بخش ویژه اعضای دارای عضویت و اشتراک معتبر BTMO است. لطفاً ابتدا اشتراک BTMO خود را فعال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (record != null && (record.startAtMs > 0L || record.endAtMs > 0L)) {
                val snap = UnifiedMembershipCountdown.compute(
                    status = record.status,
                    requiresSubscription = true,
                    startAtMs = record.startAtMs,
                    endAtMs = record.endAtMs,
                    nowMs = nowMs
                )
                LinearProgressIndicator(
                    progress = { snap.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = when {
                        snap.isExpired -> ErrorRed
                        snap.isExpiringSoon -> FestivalAmber
                        else -> TraditionalJade
                    },
                    trackColor = CreamBg
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (record.startAtMs > 0L) "شروع: ${JalaliCalendar.formatEpochJalaliDate(record.startAtMs)}" else "شروع: —",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (record.endAtMs > 0L) "پایان: ${JalaliCalendar.formatEpochJalaliDate(record.endAtMs)}" else "پایان: —",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            if (isInitialPending) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FestivalAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "درخواست عضویت شما ثبت شده و پس از تأیید کارشناس، اشتراک ۳۰ روزه فعال خواهد شد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (isRenewalPending) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FestivalAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "درخواست تمدید ۳۰ روزه شما ثبت شده و در انتظار تأیید کارشناس است؛ تا زمان تأیید، اشتراک فعلی شما معتبر می‌ماند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (isRejected && record != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (record.rejectionReason.isNotBlank()) {
                            "درخواست قبلی رد شده است: ${record.rejectionReason}"
                        } else {
                            "درخواست قبلی شما توسط کارشناس تأیید نشد؛ می‌توانید درخواست جدید ثبت کنید."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Two distinct side-by-side icons & labels: «درخواست عضویت» and «تمدید عضویت»
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (!portalSession.authenticated) onRequireAuth()
                        else activeDialogKind = "NEW"
                    },
                    enabled = !isBusy && !isInitialPending && !isActive,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuxuryBlack,
                        contentColor = GoldLight,
                        disabledContainerColor = ParchmentCream,
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${tagPrefix}_membership_request_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "درخواست عضویت",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "درخواست عضویت",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!portalSession.authenticated) onRequireAuth()
                        else activeDialogKind = "RENEWAL"
                    },
                    enabled = !isBusy && !isRenewalPending && !isInitialPending,
                    border = BorderStroke(
                        1.2.dp,
                        if (!isRenewalPending && !isInitialPending) TraditionalJade else GoldHairline
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${tagPrefix}_membership_renew_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Autorenew,
                        contentDescription = "تمدید عضویت",
                        tint = if (!isRenewalPending && !isInitialPending) TraditionalJade else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "تمدید عضویت",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!isRenewalPending && !isInitialPending) TraditionalJade else TextSecondary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    activeDialogKind?.let { reqKind ->
        UnifiedMembershipIdentityDialog(
            sectionTitleFa = sectionTitleFa,
            requestKind = reqKind,
            portalSession = portalSession,
            requiresNationalId = requiresNationalId,
            onDismiss = { activeDialogKind = null },
            onConfirm = { first, last, ph, note, natId, confirmOverwrite ->
                activeDialogKind = null
                onSubmitRequest(reqKind, first, last, ph, note, natId, confirmOverwrite)
            }
        )
    }
}

/**
 * Compact dual-icon row for ensemble cards (e.g. Quick Access Hub & Lobby cards).
 */
@Composable
fun CompactTwoIconMembershipRow(
    entitlementKey: String,
    sectionTitleFa: String,
    overview: UnifiedMembershipUserOverview,
    portalSession: PortalAuthSession,
    requiresNationalId: Boolean = false,
    onRequireAuth: () -> Unit,
    onSubmitRequest: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = entitlementKey.lowercase()
) {
    val record = remember(overview.records, entitlementKey) {
        overview.records.firstOrNull { it.entitlementKey.equals(entitlementKey, true) && it.status == "ACTIVE" }
            ?: overview.records.firstOrNull { it.entitlementKey.equals(entitlementKey, true) }
    }
    val catalogItem = remember(overview.catalog, entitlementKey) {
        overview.catalog.firstOrNull { it.key.equals(entitlementKey, ignoreCase = true) }
    }
    var activeDialogKind by remember(entitlementKey) { mutableStateOf<String?>(null) }
    val effectiveStatus = catalogItem?.effectiveUiStatus?.ifBlank { record?.effectiveUiStatus ?: "NONE" }
        ?: record?.effectiveUiStatus?.ifBlank { record.status } ?: "NONE"
    val isActive = (record != null && (record.status == "ACTIVE" || effectiveStatus == "ACTIVE" || effectiveStatus == "RENEWAL_PENDING")) ||
        catalogItem?.allowed == true
    val isRenewalPending = catalogItem?.hasPendingRenewal == true ||
        effectiveStatus.equals("RENEWAL_PENDING", ignoreCase = true) ||
        (record?.status == "PENDING" && record.requestKind.equals("RENEWAL", ignoreCase = true))
    val isInitialPending = record?.status == "PENDING" && !isRenewalPending

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = {
                if (!portalSession.authenticated) onRequireAuth()
                else activeDialogKind = "NEW"
            },
            enabled = !isInitialPending && !isActive,
            border = BorderStroke(1.dp, GoldAccent),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("${tagPrefix}_compact_request_btn")
        ) {
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = "درخواست عضویت",
                tint = DeepGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "درخواست عضویت",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        OutlinedButton(
            onClick = {
                if (!portalSession.authenticated) onRequireAuth()
                else activeDialogKind = "RENEWAL"
            },
            enabled = !isRenewalPending && !isInitialPending,
            border = BorderStroke(1.dp, TraditionalJade),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("${tagPrefix}_compact_renew_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Autorenew,
                contentDescription = "تمدید عضویت",
                tint = TraditionalJade,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "تمدید عضویت",
                style = MaterialTheme.typography.labelMedium,
                color = TraditionalJade,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    activeDialogKind?.let { reqKind ->
        UnifiedMembershipIdentityDialog(
            sectionTitleFa = sectionTitleFa,
            requestKind = reqKind,
            portalSession = portalSession,
            requiresNationalId = requiresNationalId,
            onDismiss = { activeDialogKind = null },
            onConfirm = { first, last, ph, note, natId, confirmOverwrite ->
                activeDialogKind = null
                onSubmitRequest(reqKind, first, last, ph, note, natId, confirmOverwrite)
            }
        )
    }
}

@Composable
fun UnifiedMembershipIdentityDialog(
    sectionTitleFa: String,
    requestKind: String,
    portalSession: PortalAuthSession,
    requiresNationalId: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit
) {
    val fallbackSplit = remember(portalSession.displayName) {
        val parts = portalSession.displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size >= 2) parts.first() to parts.drop(1).joinToString(" ")
        else (parts.firstOrNull().orEmpty()) to ""
    }
    val baselineFirst = portalSession.firstName.ifBlank { fallbackSplit.first }.trim()
    val baselineLast = portalSession.lastName.ifBlank { fallbackSplit.second }.trim()
    val baselinePhone = portalSession.phone.trim()

    var firstName by remember(portalSession.userId, requestKind) { mutableStateOf(baselineFirst) }
    var lastName by remember(portalSession.userId, requestKind) { mutableStateOf(baselineLast) }
    var phone by remember(portalSession.userId, requestKind) { mutableStateOf(baselinePhone) }
    var nationalId by remember(portalSession.userId, requestKind) { mutableStateOf("") }
    var note by remember(portalSession.userId, requestKind) { mutableStateOf("") }
    var confirmOverwrite by remember(portalSession.userId, requestKind) { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val hasDifferingExistingProfile =
        (baselineFirst.isNotBlank() && firstName.trim() != baselineFirst) ||
            (baselineLast.isNotBlank() && lastName.trim() != baselineLast) ||
            (baselinePhone.isNotBlank() && IdentityValidators.normalizeDigits(phone.trim()) != IdentityValidators.normalizeDigits(baselinePhone))

    val isRenewal = requestKind.equals("RENEWAL", ignoreCase = true)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.3.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .testTag("unified_membership_identity_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isRenewal) Icons.Default.Autorenew else Icons.Default.PersonAdd,
                                contentDescription = if (isRenewal) "تمدید عضویت" else "درخواست عضویت",
                                tint = if (isRenewal) TraditionalJade else DeepGold
                            )
                            Column {
                                Text(
                                    text = if (isRenewal) "تمدید عضویت — $sectionTitleFa" else "درخواست عضویت — $sectionTitleFa",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
                                    text = "اشتراک ۳۰ روزه پس از بررسی و تأیید کارشناس فعال می‌گردد.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = TextPrimary)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ParchmentCream,
                        border = BorderStroke(1.dp, GoldHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (baselineFirst.isNotBlank() && baselineLast.isNotBlank() && baselinePhone.isNotBlank()) {
                                "اطلاعات هویتی به‌صورت خودکار از پروفایل اصلی حساب شما دریافت شد."
                            } else {
                                "با ثبت این فرم، فیلدهای خالی پروفایل اصلی شما نیز به‌صورت خودکار تکمیل می‌شود."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it; validationError = null },
                            label = { Text("نام") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("unified_identity_first_name")
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it; validationError = null },
                            label = { Text("نام خانوادگی") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("unified_identity_last_name")
                        )
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; validationError = null },
                        label = { Text("شماره تماس") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unified_identity_phone")
                    )

                    if (requiresNationalId) {
                        OutlinedTextField(
                            value = nationalId,
                            onValueChange = { nationalId = it; validationError = null },
                            label = { Text("کد ملی (۱۰ رقمی — الزامی)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unified_identity_national_id")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "حفاظت کد ملی",
                                tint = ClassicalNavy,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "کد ملی با سطح دسترسی محدود ذخیره می‌شود و صرفاً برای کارشناس مجاز آتلس و سفیران Golden Jazz قابل مشاهده است.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it; validationError = null },
                        label = { Text("توضیحات تکمیلی برای کارشناس (اختیاری)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unified_identity_note")
                    )

                    if (hasDifferingExistingProfile) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = confirmOverwrite,
                                onCheckedChange = { confirmOverwrite = it; validationError = null },
                                modifier = Modifier.testTag("unified_identity_confirm_overwrite")
                            )
                            Text(
                                text = "تغییر اطلاعات ثبت‌شده قبلی در پروفایل اصلی را تأیید می‌کنم.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(0.8f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("انصراف", color = DeepGold, fontWeight = FontWeight.Normal)
                        }
                        Button(
                            onClick = {
                                val f = firstName.trim()
                                val l = lastName.trim()
                                val p = IdentityValidators.normalizeDigits(phone.trim())
                                val nid = IdentityValidators.normalizeNationalIdDigits(nationalId)
                                when {
                                    f.length < 2 -> validationError = "نام معتبر وارد کنید."
                                    l.length < 2 -> validationError = "نام خانوادگی معتبر وارد کنید."
                                    p.length < 8 -> validationError = "شماره تماس معتبر وارد کنید."
                                    requiresNationalId && !IdentityValidators.isValidIranianNationalId(nid) ->
                                        validationError = "کد ملی ۱۰ رقمی معتبر وارد کنید."
                                    hasDifferingExistingProfile && !confirmOverwrite ->
                                        validationError = "برای جایگزینی اطلاعات قبلی پروفایل، گزینه تأیید را علامت بزنید."
                                    else -> {
                                        onConfirm(f, l, p, note.trim(), nid, confirmOverwrite)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRenewal) TraditionalJade else LuxuryBlack,
                                contentColor = if (isRenewal) WarmWhite else GoldLight
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("unified_identity_submit_btn")
                        ) {
                            Icon(
                                imageVector = if (isRenewal) Icons.Default.Autorenew else Icons.Default.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isRenewal) "ارسال درخواست تمدید" else "ارسال درخواست عضویت",
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
