package com.example.ui.screens

import com.example.ui.cms.MokText

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.model.BtmoDisplayItem
import com.example.data.model.BtmoNetworkRequest
import com.example.data.model.BtmoRequestStatus
import com.example.data.model.BtmoServiceType
import com.example.data.model.BtmoSubscriptionRecord
import com.example.data.model.BtmoSubscriptionStatus
import com.example.data.model.BtmoTrackType
import com.example.ui.components.MokAdminStatusBadge
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AdminBtmoRequestsTab(
    requests: List<BtmoNetworkRequest>,
    canReview: Boolean,
    isSubmitting: Boolean,
    onReviewRequest: (requestId: String, status: String, note: String) -> Unit
) {
    val context = LocalContext.current
    var categoryFilter by remember { mutableStateOf("ALL") } // ALL, ACADEMY, INDIVIDUAL, RENEW, CONSULTATION
    var statusFilter by remember { mutableStateOf("ALL") }   // ALL, NEW, IN_REVIEW, APPROVED, REJECTED
    var reviewTarget by remember { mutableStateOf<Pair<BtmoNetworkRequest, String>?>(null) }
    var reviewNote by remember { mutableStateOf("") }

    val filtered = remember(requests, categoryFilter, statusFilter) {
        requests.filter { req ->
            val catOk = when (categoryFilter) {
                "ACADEMY" -> req.trackType == BtmoTrackType.ACADEMY && req.serviceType == BtmoServiceType.JOIN
                "INDIVIDUAL" -> req.trackType == BtmoTrackType.INDIVIDUAL && req.serviceType == BtmoServiceType.JOIN
                "RENEW" -> req.serviceType == BtmoServiceType.RENEW
                "CONSULTATION" -> req.serviceType == BtmoServiceType.CONSULTATION
                else -> true
            }
            val stOk = statusFilter == "ALL" || req.status.wireValue == statusFilter
            catOk && stOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ALL" to "همه دسته‌ها",
                "ACADEMY" to "آموزشگاه‌ها",
                "INDIVIDUAL" to "هنرجو و متقاضی",
                "RENEW" to "تمدیدها",
                "CONSULTATION" to "مشاوره‌ها"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = categoryFilter == key,
                    onClick = { categoryFilter = key },
                    label = { MokText(label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btmo_admin_req_cat_$key")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ALL" to "همه وضعیت‌ها",
                "NEW" to "جدید",
                "IN_REVIEW" to "در حال بررسی",
                "APPROVED" to "تأیید شده",
                "REJECTED" to "رد شده"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { statusFilter = key },
                    label = { MokText(label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btmo_admin_req_st_$key")
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = "درخواستی با این فیلتر یافت نشد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MokAdminPalette.Navy700,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        filtered.forEach { req ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btmo_admin_req_card_${req.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText(
                            text = req.categoryLabelFa,
                            style = MaterialTheme.typography.titleSmall,
                            color = MokAdminPalette.Navy900,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        MokAdminStatusBadge(
                            label = req.status.titleFa,
                            rawStatus = when (req.status) {
                                BtmoRequestStatus.APPROVED -> "APPROVED"
                                BtmoRequestStatus.REJECTED -> "REJECTED"
                                BtmoRequestStatus.IN_REVIEW -> "REVIEWING"
                                BtmoRequestStatus.NEW -> "NEW"
                            }
                        )
                    }
                    val displayName = listOf(
                        req.centerName.takeIf { it.isNotBlank() },
                        req.applicantName.takeIf { it.isNotBlank() },
                        "${req.firstName} ${req.lastName}".trim().takeIf { it.isNotBlank() }
                    ).distinct().joinToString(" — ")
                    if (displayName.isNotBlank()) {
                        MokText(
                            text = "متقاضی / مرکز: $displayName",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Normal,
                            color = MokAdminPalette.Navy900
                        )
                    }
                    if (req.phone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MokText(
                                text = "شماره تماس: ${JalaliCalendar.toPersianDigits(req.phone)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MokAdminPalette.Navy800,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${req.phone.trim()}"))
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_admin_req_call_${req.id}")
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "تماس با متقاضی", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تماس")
                            }
                        }
                    }
                    val extra = listOfNotNull(
                        req.roleTitle.takeIf { it.isNotBlank() }?.let { "جایگاه: $it" },
                        req.instrumentOrField.takeIf { it.isNotBlank() }?.let { "رشته/ساز: $it" },
                        req.city.takeIf { it.isNotBlank() }?.let { "شهر: $it" },
                        req.address.takeIf { it.isNotBlank() }?.let { "نشانی: $it" }
                    ).joinToString(" • ")
                    if (extra.isNotBlank()) {
                        MokText(text = extra, style = MaterialTheme.typography.bodySmall, color = MokAdminPalette.Navy700)
                    }
                    if (req.details.isNotBlank()) {
                        MokText(
                            text = "توضیحات فرم: ${req.details}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MokAdminPalette.Navy800
                        )
                    }
                    if (req.createdAtMs > 0L) {
                        MokText(
                            text = "تاریخ ثبت: ${JalaliCalendar.formatEpochJalaliDate(req.createdAtMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.Navy600
                        )
                    }
                    if (req.reviewerName.isNotBlank()) {
                        MokText(
                            text = "کارشناس بررسی‌کننده: ${req.reviewerName} (${req.reviewerRole})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    if (req.adminNote.isNotBlank()) {
                        MokText(
                            text = "یادداشت کارشناس: ${req.adminNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.Navy700
                        )
                    }
                    if (req.reviewHistory.isNotEmpty()) {
                        val lastTwo = req.reviewHistory.take(2).joinToString(" ← ") {
                            "${it.reviewerName}: ${BtmoRequestStatus.fromWire(it.status).titleFa}"
                        }
                        MokText(
                            text = "سوابق بررسی: $lastTwo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.Navy600
                        )
                    }

                    if (canReview) {
                        HorizontalDivider(color = MokAdminPalette.Navy100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    reviewNote = ""
                                    reviewTarget = req to "IN_REVIEW"
                                },
                                enabled = !isSubmitting && req.status == BtmoRequestStatus.NEW,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_admin_req_inreview_${req.id}")
                            ) {
                                Icon(Icons.Default.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("بررسی")
                            }
                            Button(
                                onClick = {
                                    reviewNote = ""
                                    reviewTarget = req to "APPROVED"
                                },
                                enabled = !isSubmitting && req.status != BtmoRequestStatus.APPROVED,
                                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_admin_req_approve_${req.id}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تأیید")
                            }
                            Button(
                                onClick = {
                                    reviewNote = ""
                                    reviewTarget = req to "REJECTED"
                                },
                                enabled = !isSubmitting && req.status != BtmoRequestStatus.REJECTED,
                                colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_admin_req_reject_${req.id}")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("رد")
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingReview = reviewTarget
    if (pendingReview != null) {
        val (req, targetStatus) = pendingReview
        val title = when (targetStatus) {
            "APPROVED" -> if (req.serviceType == BtmoServiceType.RENEW) {
                "تأیید تمدید (+۳۰ روز با حفظ باقی‌مانده)"
            } else if (req.serviceType == BtmoServiceType.JOIN) {
                "تأیید عضویت و فعال‌سازی اشتراک ۳۰ روزه"
            } else {
                "تأیید رسیدگی به مشاوره"
            }
            "REJECTED" -> "رد درخواست BTMO"
            else -> "قرار دادن در حال بررسی"
        }
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { MokText(title, fontWeight = FontWeight.Normal) },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(
                        text = "این تغییر ثبت می‌شود و اعلان اختصاصی برای متقاضی ارسال خواهد شد.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reviewNote,
                        onValueChange = { reviewNote = it },
                        label = { MokText("توضیح کارشناس برای متقاضی (اختیاری)") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_admin_req_review_note_input")
                    )
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewRequest(req.id, targetStatus, reviewNote.trim())
                        reviewTarget = null
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btmo_admin_req_review_confirm_btn")
                ) {
                    MokText("ثبت نهایی")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { reviewTarget = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    MokText("انصراف")
                }
            }
        )
    }
}

@Composable
internal fun AdminBtmoSubscriptionsTab(
    subscriptions: List<BtmoSubscriptionRecord>,
    canManage: Boolean,
    canCorrect: Boolean,
    isSubmitting: Boolean,
    onManageSubscription: (
        subscriptionId: String,
        action: String,
        reason: String,
        status: String
    ) -> Unit
) {
    var trackFilter by remember { mutableStateOf("ALL") }  // ALL, ACADEMY, INDIVIDUAL
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, EXPIRED, PENDING_APPROVAL, DEACTIVATED
    var actionTarget by remember { mutableStateOf<Pair<BtmoSubscriptionRecord, String>?>(null) }
    var actionReason by remember { mutableStateOf("") }
    var correctStatus by remember { mutableStateOf("ACTIVE") }
    var expandedHistoryId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(subscriptions, trackFilter, statusFilter) {
        subscriptions.filter { sub ->
            val trackOk = trackFilter == "ALL" || sub.trackType.wireValue == trackFilter
            val stOk = statusFilter == "ALL" || sub.status.wireValue == statusFilter
            trackOk && stOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ALL" to "همه مسیرها",
                "ACADEMY" to "آموزشگاه‌ها",
                "INDIVIDUAL" to "هنرجو و متقاضی"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = trackFilter == key,
                    onClick = { trackFilter = key },
                    label = { MokText(label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btmo_admin_sub_track_$key")
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ALL" to "همه",
                "ACTIVE" to "فعال",
                "EXPIRED" to "منقضی‌شده",
                "PENDING_APPROVAL" to "در انتظار تأیید",
                "DEACTIVATED" to "غیرفعال"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { statusFilter = key },
                    label = { MokText(label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btmo_admin_sub_st_$key")
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = "اشتراکی با این فیلتر ثبت نشده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MokAdminPalette.Navy700,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        filtered.forEach { sub ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btmo_admin_sub_card_${sub.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = sub.entityTitle.ifBlank { "عضویت BTMO" },
                                style = MaterialTheme.typography.titleSmall,
                                color = MokAdminPalette.Navy900,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "${sub.trackType.titleFa} • ${JalaliCalendar.toPersianDigits(sub.phone)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MokAdminPalette.Navy700
                            )
                        }
                        MokAdminStatusBadge(
                            label = sub.status.titleFa,
                            rawStatus = when (sub.status) {
                                BtmoSubscriptionStatus.ACTIVE -> "ACTIVE"
                                BtmoSubscriptionStatus.PENDING_APPROVAL -> "PENDING"
                                BtmoSubscriptionStatus.EXPIRED, BtmoSubscriptionStatus.DEACTIVATED -> "EXPIRED"
                                BtmoSubscriptionStatus.NONE -> "NEUTRAL"
                            }
                        )
                    }

                    if (sub.startAtMs > 0L && sub.endAtMs > 0L) {
                        MokText(
                            text = "شروع: ${JalaliCalendar.formatEpochJalaliDate(sub.startAtMs)}  •  پایان: ${JalaliCalendar.formatEpochJalaliDate(sub.endAtMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MokAdminPalette.Navy800
                        )
                    }
                    if (sub.status == BtmoSubscriptionStatus.ACTIVE) {
                        MokText(
                            text = "باقی‌مانده: ${JalaliCalendar.toPersianDigits(sub.daysRemaining.toString())} روز (${JalaliCalendar.toPersianDigits(sub.renewalCount.toString())} بار تمدید)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sub.isExpiringSoon) StageBurgundy else TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    if (sub.deactivationReason.isNotBlank()) {
                        MokText(
                            text = "دلیل غیرفعال‌سازی: ${sub.deactivationReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StageBurgundy
                        )
                    }

                    if (sub.renewalHistory.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                expandedHistoryId = if (expandedHistoryId == sub.id) null else sub.id
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText(
                                if (expandedHistoryId == sub.id) {
                                    "بستن تاریخچه اشتراک (${JalaliCalendar.toPersianDigits(sub.renewalHistory.size.toString())})"
                                } else {
                                    "مشاهده تاریخچه تمدید و تغییرات (${JalaliCalendar.toPersianDigits(sub.renewalHistory.size.toString())})"
                                }
                            )
                        }
                        if (expandedHistoryId == sub.id) {
                            sub.renewalHistory.take(8).forEach { h ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MokAdminPalette.Navy50,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        MokText(
                                            text = "${h.action} (${h.previousStatus} ← ${h.newStatus}) • ${h.actorUsername}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Normal,
                                            color = MokAdminPalette.Navy900
                                        )
                                        if (h.preservedRemainingDays) {
                                            MokText(
                                                text = "روزهای باقی‌مانده حفظ شد (+${JalaliCalendar.toPersianDigits(h.addedDays.toString())} روز)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TraditionalJade
                                            )
                                        }
                                        if (h.reason.isNotBlank()) {
                                            MokText(
                                                text = h.reason,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MokAdminPalette.Navy700
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (canManage) {
                        HorizontalDivider(color = MokAdminPalette.Navy100)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    actionReason = "تمدید ۳۰ روزه با حفظ روزهای باقی‌مانده"
                                    actionTarget = sub to "RENEW_30D"
                                },
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_admin_sub_renew_${sub.id}")
                            ) {
                                Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تمدید +۳۰ روز")
                            }
                            if (sub.status != BtmoSubscriptionStatus.ACTIVE) {
                                OutlinedButton(
                                    onClick = {
                                        actionReason = "فعال‌سازی ۳۰ روزه"
                                        actionTarget = sub to "ACTIVATE_30D"
                                    },
                                    enabled = !isSubmitting,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btmo_admin_sub_activate_${sub.id}")
                                ) {
                                    MokText("فعال‌سازی ۳۰ روزه")
                                }
                            }
                            if (sub.status != BtmoSubscriptionStatus.DEACTIVATED) {
                                OutlinedButton(
                                    onClick = {
                                        actionReason = ""
                                        actionTarget = sub to "DEACTIVATE"
                                    },
                                    enabled = !isSubmitting,
                                    border = BorderStroke(1.dp, StageBurgundy),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btmo_admin_sub_deactivate_${sub.id}")
                                ) {
                                    Icon(Icons.Default.Block, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("غیرفعال‌سازی", color = StageBurgundy)
                                }
                            }
                            if (canCorrect) {
                                OutlinedButton(
                                    onClick = {
                                        actionReason = ""
                                        correctStatus = sub.status.wireValue
                                        actionTarget = sub to "CORRECT"
                                    },
                                    enabled = !isSubmitting,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btmo_admin_sub_correct_${sub.id}")
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("اصلاح اشتباه")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingAction = actionTarget
    if (pendingAction != null) {
        val (sub, act) = pendingAction
        val requiresReason = act == "DEACTIVATE" || act == "CORRECT"
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = {
                MokText(
                    text = when (act) {
                        "RENEW_30D" -> "تمدید ۳۰ روزه اشتراک"
                        "ACTIVATE_30D" -> "فعال‌سازی ۳۰ روزه اشتراک"
                        "DEACTIVATE" -> "غیرفعال‌سازی اشتراک BTMO"
                        else -> "اصلاح دستی اشتراک (مدیریت اصلی)"
                    },
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(
                        text = "${sub.entityTitle} (${sub.trackType.titleFa})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Normal
                    )
                    if (act == "CORRECT") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BtmoSubscriptionStatus.entries
                                .filter { it != BtmoSubscriptionStatus.NONE }
                                .forEach { st ->
                                    FilterChip(
                                        selected = correctStatus == st.wireValue,
                                        onClick = { correctStatus = st.wireValue },
                                        label = { MokText(st.titleFa) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                        }
                    }
                    OutlinedTextField(
                        value = actionReason,
                        onValueChange = { actionReason = it },
                        label = {
                            MokText(
                                if (requiresReason) "دلیل تغییر / اصلاح (الزامی) *" else "توضیح عملیات (اختیاری)"
                            )
                        },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_admin_sub_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (requiresReason && actionReason.trim().isBlank()) return@Button
                        onManageSubscription(sub.id, act, actionReason.trim(), correctStatus)
                        actionTarget = null
                    },
                    enabled = !requiresReason || actionReason.trim().isNotBlank(),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btmo_admin_sub_confirm_btn")
                ) {
                    MokText("ثبت عملیات")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { actionTarget = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    MokText("انصراف")
                }
            }
        )
    }
}

@Composable
internal fun AdminBtmoDisplayIconsTab(
    items: List<BtmoDisplayItem>,
    canManage: Boolean,
    isSubmitting: Boolean,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit,
    onSaveDisplayItems: (List<BtmoDisplayItem>) -> Unit,
    onDeleteDisplayItem: (String) -> Unit
) {
    var editingItem by remember { mutableStateOf<BtmoDisplayItem?>(null) }
    var deleteConfirmFirst by remember { mutableStateOf<BtmoDisplayItem?>(null) }
    var deleteConfirmSecond by remember { mutableStateOf<BtmoDisplayItem?>(null) }
    val sorted = remember(items) { items.sortedBy { it.sortOrder } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MokAdminPalette.Navy50,
            border = BorderStroke(1.dp, MokAdminPalette.Navy100),
            modifier = Modifier.fillMaxWidth()
        ) {
            MokText(
                text = "عنوان، توضیح، آیکون، تصویر، ترتیب، فعال/غیرفعال‌سازی و مخفی‌سازی آیکون‌های BTMO را می‌توانید بدون تغییر کد مدیریت کنید. با مخفی یا حذف یک بخش نمایشی، درخواست‌های ثبت‌شده قبلی محفوظ می‌مانند.",
                style = MaterialTheme.typography.bodySmall,
                color = MokAdminPalette.Navy800,
                modifier = Modifier.padding(12.dp)
            )
        }

        if (canManage) {
            Button(
                onClick = {
                    val maxOrder = sorted.maxOfOrNull { it.sortOrder } ?: 0
                    editingItem = BtmoDisplayItem(
                        id = "btmo_custom_${System.currentTimeMillis()}",
                        itemKind = "CUSTOM_SECTION",
                        trackScope = "ALL",
                        actionKey = "CUSTOM_INFO",
                        title = "",
                        description = "",
                        iconKey = "STAR",
                        enabled = true,
                        hidden = false,
                        sortOrder = maxOrder + 1,
                        isBuiltIn = false
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Navy800, contentColor = WarmWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btmo_admin_display_add_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                MokText("افزودن بخش نمایشی جدید BTMO", fontWeight = FontWeight.Normal)
            }
        }

        sorted.forEachIndexed { idx, item ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btmo_admin_display_card_${item.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (item.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                imageVector = resolveBtmoDisplayIcon(item.iconKey),
                                contentDescription = item.title,
                                tint = MokAdminPalette.Navy800,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MokAdminPalette.Navy900,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "نوع: ${item.itemKind} • ترتیب: ${JalaliCalendar.toPersianDigits(item.sortOrder.toString())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MokAdminPalette.Navy600
                            )
                        }
                        if (item.hidden) {
                            MokAdminStatusBadge(label = "مخفی", rawStatus = "REJECTED")
                        } else if (!item.enabled) {
                            MokAdminStatusBadge(label = "غیرفعال", rawStatus = "INACTIVE")
                        } else {
                            MokAdminStatusBadge(label = "نمایش فعال", rawStatus = "ACTIVE")
                        }
                    }

                    if (item.description.isNotBlank()) {
                        MokText(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MokAdminPalette.Navy700
                        )
                    }

                    if (canManage) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val mutable = sorted.toMutableList()
                                        val moved = mutable.removeAt(idx)
                                        mutable.add(idx - 1, moved)
                                        onSaveDisplayItems(mutable.mapIndexed { i, it -> it.copy(sortOrder = i + 1) })
                                    }
                                },
                                enabled = idx > 0 && !isSubmitting,
                                modifier = Modifier.testTag("btmo_admin_display_up_${item.id}")
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "انتقال به بالا")
                            }
                            IconButton(
                                onClick = {
                                    if (idx < sorted.lastIndex) {
                                        val mutable = sorted.toMutableList()
                                        val moved = mutable.removeAt(idx)
                                        mutable.add(idx + 1, moved)
                                        onSaveDisplayItems(mutable.mapIndexed { i, it -> it.copy(sortOrder = i + 1) })
                                    }
                                },
                                enabled = idx < sorted.lastIndex && !isSubmitting,
                                modifier = Modifier.testTag("btmo_admin_display_down_${item.id}")
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "انتقال به پایین")
                            }
                            IconButton(
                                onClick = {
                                    onSaveDisplayItems(
                                        sorted.map {
                                            if (it.id == item.id) it.copy(hidden = !it.hidden) else it
                                        }
                                    )
                                },
                                enabled = !isSubmitting,
                                modifier = Modifier.testTag("btmo_admin_display_hide_${item.id}")
                            ) {
                                Icon(
                                    imageVector = if (item.hidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (item.hidden) "نمایش در برنامه" else "مخفی‌سازی در برنامه"
                                )
                            }
                            OutlinedButton(
                                onClick = { editingItem = item },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_admin_display_edit_${item.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("ویرایش")
                            }
                            IconButton(
                                onClick = { deleteConfirmFirst = item },
                                enabled = !isSubmitting,
                                modifier = Modifier.testTag("btmo_admin_display_delete_${item.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف بخش", tint = StageBurgundy)
                            }
                        }
                    }
                }
            }
        }
    }

    val draftItem = editingItem
    if (draftItem != null) {
        AdminBtmoDisplayItemEditorDialog(
            initial = draftItem,
            onUploadMediaFile = onUploadMediaFile,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                val exists = items.any { it.id == updated.id }
                val nextList = if (exists) {
                    items.map { if (it.id == updated.id) updated else it }
                } else {
                    items + updated
                }
                onSaveDisplayItems(nextList)
                editingItem = null
            }
        )
    }

    val firstDel = deleteConfirmFirst
    if (firstDel != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmFirst = null },
            title = { MokText("تأیید مرحله اول حذف بخش") },
            text = {
                MokText("آیا می‌خواهید بخش «${firstDel.title}» را حذف کنید؟ درخواست‌های قبلی ثبت‌شده کاربران حفظ خواهند شد.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmFirst = null
                        deleteConfirmSecond = firstDel
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    MokText("ادامه و تأیید نهایی")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmFirst = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    MokText("انصراف")
                }
            }
        )
    }

    val secondDel = deleteConfirmSecond
    if (secondDel != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmSecond = null },
            title = { MokText("تأیید نهایی حذف بخش نمایشی", fontWeight = FontWeight.Normal) },
            text = { MokText("حذف نهایی بخش «${secondDel.title}» انجام شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDisplayItem(secondDel.id)
                        deleteConfirmSecond = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btmo_admin_display_delete_confirm2_btn")
                ) {
                    MokText("حذف نهایی")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmSecond = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    MokText("لغو")
                }
            }
        )
    }
}

@Composable
private fun AdminBtmoDisplayItemEditorDialog(
    initial: BtmoDisplayItem,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit,
    onSave: (BtmoDisplayItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var iconKey by remember { mutableStateOf(initial.iconKey) }
    var imageUrl by remember { mutableStateOf(initial.imageUrl) }
    var enabled by remember { mutableStateOf(initial.enabled) }
    var hidden by remember { mutableStateOf(initial.hidden) }
    var uploadStatus by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val name = runCatching {
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) c.getString(0) else null
                        }
                    }.getOrNull().orEmpty().ifBlank { "btmo_icon_${System.currentTimeMillis()}.jpg" }
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    if (bytes != null) Triple(name, bytes, mime) else null
                }
                if (loaded != null) {
                    uploadStatus = "در حال بارگذاری تصویر..."
                    onUploadMediaFile("btmo", loaded.first, loaded.second, loaded.third) { url ->
                        if (url.isNotBlank()) {
                            imageUrl = url
                            uploadStatus = "تصویر آیکون بارگذاری شد."
                        } else {
                            uploadStatus = "بارگذاری تصویر آیکون ناموفق بود."
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            com.example.ui.components.MokSafeDialogInsetsFrame(
                scrimAlpha = 0.50f,
                onDismissRequest = onDismiss,
                outerHorizontalPadding = 16.dp,
                outerVerticalPadding = 12.dp
            ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MokText(
                        text = if (initial.title.isBlank()) "افزودن بخش نمایشی BTMO" else "ویرایش آیکون / بخش BTMO",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Normal
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { MokText("عنوان بخش / آیکون *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_admin_display_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { MokText("توضیحات") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_admin_display_desc_input")
                    )
                    MokText("انتخاب آیکون:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("SCHOOL", "PERSON", "HOW_TO_REG", "AUTORENEW", "SUPPORT_AGENT", "BUSINESS", "MUSIC_NOTE", "STAR")
                            .forEach { key ->
                                FilterChip(
                                    selected = iconKey == key,
                                    onClick = { iconKey = key },
                                    label = { Icon(resolveBtmoDisplayIcon(key), contentDescription = key, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = imageUrl,
                            onValueChange = { imageUrl = it },
                            label = { MokText("نشانی تصویر سفارشی (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "انتخاب تصویر آیکون")
                        }
                    }
                    if (uploadStatus.isNotBlank()) {
                        MokText(uploadStatus, style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText("فعال بودن خدمت/بخش")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText("مخفی‌سازی از صفحه کاربران")
                        Switch(checked = hidden, onCheckedChange = { hidden = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            MokText("انصراف")
                        }
                        Button(
                            onClick = {
                                if (title.trim().length >= 2) {
                                    onSave(
                                        initial.copy(
                                            title = title.trim(),
                                            description = description.trim(),
                                            iconKey = iconKey,
                                            imageUrl = imageUrl.trim(),
                                            enabled = enabled,
                                            hidden = hidden
                                        )
                                    )
                                }
                            },
                            enabled = title.trim().length >= 2,
                            modifier = Modifier
                                .weight(1.3f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btmo_admin_display_save_btn")
                        ) {
                            MokText("ذخیره", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
    }
        }
    }
}
