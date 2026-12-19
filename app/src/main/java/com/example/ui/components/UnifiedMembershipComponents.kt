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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MembershipAccessTier
import com.example.data.model.SUBSCRIPTION_EXPIRY_WARNING_TEXT
import com.example.data.model.UnifiedMembershipCountdown
import com.example.data.model.UnifiedMembershipRecord
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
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
    val snapshot = remember(status, requiresSubscription, startAtMs, endAtMs, nowMs) {
        UnifiedMembershipCountdown.compute(
            status = status,
            requiresSubscription = requiresSubscription,
            startAtMs = startAtMs,
            endAtMs = endAtMs,
            nowMs = nowMs
        )
    }
    val (bg, fg, border) = when {
        snapshot.isExpired -> Triple(ErrorRed.copy(alpha = 0.12f), ErrorRed, ErrorRed.copy(alpha = 0.35f))
        snapshot.isExpiringSoon -> Triple(FestivalAmber.copy(alpha = 0.14f), FestivalAmber, FestivalAmber.copy(alpha = 0.45f))
        status.equals("ACTIVE", ignoreCase = true) && requiresSubscription -> Triple(TraditionalJade.copy(alpha = 0.12f), TraditionalJade, TraditionalJade.copy(alpha = 0.35f))
        status.equals("ACTIVE", ignoreCase = true) -> Triple(SuccessGreen.copy(alpha = 0.12f), SuccessGreen, SuccessGreen.copy(alpha = 0.32f))
        status.equals("PENDING", ignoreCase = true) -> Triple(DeepGold.copy(alpha = 0.12f), DeepGold, GoldAccent.copy(alpha = 0.4f))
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
                    snapshot.isExpiringSoon -> Icons.Default.NotificationsActive
                    requiresSubscription && status.equals("ACTIVE", ignoreCase = true) -> Icons.Default.Timer
                    status.equals("ACTIVE", ignoreCase = true) -> Icons.Default.Verified
                    status.equals("PENDING", ignoreCase = true) -> Icons.Default.HourglassTop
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
                        color = DarkBrown,
                        fontWeight = FontWeight.Medium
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
                                color = DarkBrown,
                                fontWeight = FontWeight.Medium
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
                    text = "هنوز عضویت اختصاصی یا اشتراک فعالی برای حساب شما ثبت نشده است. دسترسی‌های آزاد مانند باشگاه عمومی، برگ‌ریزان، فروشگاه، تالار و تماشای رویدادها بدون محدودیت برای شما باز است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (subscriptionRecords.isNotEmpty()) {
                Text(
                    text = "اشتراک‌های ۳۰ روزه",
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkBrown,
                    fontWeight = FontWeight.Medium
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
                    color = DarkBrown,
                    fontWeight = FontWeight.Medium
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
                                color = DarkBrown,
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
                    "GOLDEN_ANGELS_PORTAL" to "سفیران گلدن آنجلز"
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
                            Text(label, style = MaterialTheme.typography.labelMedium, color = DarkBrown)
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
                    color = DarkBrown,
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
                        fontWeight = if (snapshot.isExpired || snapshot.isExpiringSoon) FontWeight.Normal else FontWeight.Normal
                    )
                }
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
                color = DarkBrown,
                fontWeight = FontWeight.Medium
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
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Medium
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
