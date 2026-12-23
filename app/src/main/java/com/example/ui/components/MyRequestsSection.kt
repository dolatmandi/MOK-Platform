package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import org.json.JSONObject
import androidx.compose.foundation.verticalScroll

private fun sourceModuleLabelFa(raw: String, fallbackType: String): String {
    val key = raw.trim().uppercase().ifBlank { fallbackType.trim().uppercase() }
    return when {
        key.contains("AMBASSADOR") -> "سفیران و رابطین"
        key.contains("ANGEL") -> "فرشتگان طلایی"
        key.contains("ATLAS") -> "پورتال آتلس‌ها"
        key.contains("WORKSHOP") -> "کارگاه‌ها"
        key.contains("ARC_MUSIC") || key.contains("ART_MUSIC") || key.contains("TALENT") -> "آرک موزیک"
        key.contains("CLINIC") -> "کلینیک موسیقی"
        key.contains("BAND") || key.contains("ENSEMBLE") -> "گروه‌نوازی"
        key.contains("CITY_NEED") -> "نیاز محله / شهر"
        key.contains("OUN_BA_MAN") || key.contains("CAMPAIGN") -> "پویش‌ها"
        key.contains("CHAIR") || key.contains("RESEARCHER") -> "کرسی آزاداندیشی"
        key.contains("NO_WINNER") || key.contains("BIBARANDEH") -> "مسابقه بی‌برنده"
        key.contains("EVENT") || key.contains("PANJEREH") || key.contains("MUSIC_NIGHTS") -> "رویدادها"
        key.contains("CLUB") || key.contains("ORG") -> "کلوب و تشکل‌ها"
        key.contains("MEMBERSHIP") -> "عضویت"
        key.contains("SUGGESTION") -> "پیشنهاد"
        key.contains("CRITICISM") -> "انتقاد"
        else -> "عمومی / تماس"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyRequestsAndTicketsCard(
    requests: List<UserRequest>,
    isLoading: Boolean,
    isAuthenticated: Boolean,
    errorMessage: String? = null,
    onRefresh: () -> Unit,
    onOpenTickets: () -> Unit,
    onUpdateRequest: (requestId: String, action: String, description: String?, onResult: (Boolean, String) -> Unit) -> Unit,
    onTrackByCode: (trackingCode: String, phone: String, onResult: (Boolean, JSONObject?, String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedStatus by remember { mutableStateOf("ALL") }
    var editingRequest by remember { mutableStateOf<UserRequest?>(null) }
    var cancellingRequest by remember { mutableStateOf<UserRequest?>(null) }
    var showTrackDialog by remember { mutableStateOf(false) }

    val filteredRequests = remember(requests, selectedStatus) {
        if (selectedStatus == "ALL") requests
        else requests.filter { it.status.equals(selectedStatus, ignoreCase = true) }
    }

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_my_requests_card"),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = "درخواست‌ها و تیکت‌های من (${requests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("my_requests_refresh_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DeepGold)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی درخواست‌ها", tint = DeepGold)
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_requests_error_banner")
                ) {
                    MokText(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            // Quick Actions: Support Tickets + Guest Tracking / Claim
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenTickets,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("my_requests_open_tickets_btn"),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(18.dp), tint = DeepGold)
                    Spacer(Modifier.width(6.dp))
                    MokText("تیکت‌های پشتیبانی", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = { showTrackDialog = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("my_requests_track_guest_btn"),
                    border = BorderStroke(1.dp, GoldHairline)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = DarkBrown)
                    Spacer(Modifier.width(6.dp))
                    MokText(
                        if (isAuthenticated) "پیگیری / اتصال درخواست مهمان" else "پیگیری با کد پیگیری",
                        color = TextPrimary
                    )
                }
            }

            if (isAuthenticated) {
                val quickFilters = listOf(
                    "ALL" to "همه",
                    UserRequestStatus.NEW to "در انتظار",
                    UserRequestStatus.REVIEWING to "در حال بررسی",
                    UserRequestStatus.NEEDS_REVISION to "نیاز به اصلاح",
                    UserRequestStatus.APPROVED to "تأیید شده",
                    UserRequestStatus.CANCELLED to "لغو شده"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickFilters.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedStatus == code,
                            onClick = { selectedStatus = code },
                            label = { MokText(label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("my_requests_filter_$code")
                        )
                    }
                }
            }

            if (filteredRequests.isEmpty()) {
                MokText(
                    text = if (isAuthenticated) {
                        "درخواستی در این وضعیت ثبت نشده است."
                    } else {
                        "اگر بدون ورود به حساب درخواستی ثبت کرده‌اید، با دکمه «پیگیری با کد پیگیری» وضعیت آن را ببینید."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                filteredRequests.forEach { req ->
                    val statusUpper = req.status.trim().uppercase()
                    val canEdit = statusUpper in UserRequestStatus.editableByUserStatuses
                    val canCancel = statusUpper in UserRequestStatus.cancellableByUserStatuses
                    val visibleReply = req.publicResponse.ifBlank { req.reviewNotes }
                    val displayCode = req.trackingCode.ifBlank { req.id }
                    val statusColor = when (statusUpper) {
                        UserRequestStatus.APPROVED, UserRequestStatus.COMPLETED, UserRequestStatus.RESOLVED -> SuccessGreen
                        UserRequestStatus.REJECTED, UserRequestStatus.CANCELLED -> ErrorRed
                        else -> DeepGold
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_request_item_${req.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    text = req.targetTitle.ifBlank { req.requestType },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                MokText(
                                    text = UserRequestStatus.labelFa(req.status),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MokText(
                                    text = "کد پیگیری: $displayCode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown
                                )
                                MokText(
                                    text = "بخش: ${sourceModuleLabelFa(req.sourceModule, req.requestType)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                if (req.attachments.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.AttachFile,
                                            contentDescription = "تعداد پیوست‌ها",
                                            modifier = Modifier.size(14.dp),
                                            tint = TextSecondary
                                        )
                                        MokText(
                                            text = "${req.attachments.size} پیوست",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                            if (req.status.equals("APPROVED", ignoreCase = true) && req.oneTimeCode.isNotBlank()) {
                                MokText(
                                    text = "کد ۶ رقمی یک‌بارمصرف: ${req.oneTimeCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            if (visibleReply.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TraditionalJade.copy(alpha = 0.08f),
                                    border = BorderStroke(0.8.dp, TraditionalJade.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MokText(
                                        text = "پاسخ کارشناس: $visibleReply",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TraditionalJade,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            if (isAuthenticated && (canEdit || canCancel)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (canEdit) {
                                        OutlinedButton(
                                            onClick = { editingRequest = req },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("my_request_edit_${req.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            MokText(
                                                if (statusUpper == UserRequestStatus.NEEDS_REVISION || statusUpper == UserRequestStatus.NEEDS_INFO)
                                                    "تکمیل و ارسال اصلاحیه"
                                                else
                                                    "ویرایش توضیحات"
                                            )
                                        }
                                    }
                                    if (canCancel) {
                                        TextButton(
                                            onClick = { cancellingRequest = req },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("my_request_cancel_${req.id}")
                                        ) {
                                            Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp), tint = ErrorRed)
                                            Spacer(Modifier.width(4.dp))
                                            MokText("لغو", color = ErrorRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingRequest?.let { req ->
        var editedDesc by remember(req.id) { mutableStateOf(req.description) }
        var saving by remember { mutableStateOf(false) }
        var errMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!saving) editingRequest = null },
            containerColor = ParchmentCream,
            title = { MokText("ویرایش / تکمیل درخواست") },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MokText(req.targetTitle.ifBlank { req.requestType }, style = MaterialTheme.typography.labelMedium, color = DeepGold)
                        OutlinedTextField(
                            value = editedDesc,
                            onValueChange = { editedDesc = it },
                            label = { MokText("شرح درخواست / توضیحات اصلاحیه") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("my_request_edit_input")
                        )
                        if (errMsg != null) {
                            MokText(errMsg!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        saving = true
                        errMsg = null
                        onUpdateRequest(req.id, "UPDATE", editedDesc) { ok, msg ->
                            saving = false
                            if (ok) editingRequest = null else errMsg = msg
                        }
                    },
                    enabled = !saving && editedDesc.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("my_request_edit_confirm")
                ) {
                    MokText(if (saving) "در حال ذخیره..." else "ثبت تغییرات")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingRequest = null },
                    enabled = !saving,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("انصراف") }
            }
        )
    }

    cancellingRequest?.let { req ->
        var busy by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!busy) cancellingRequest = null },
            containerColor = ParchmentCream,
            title = { MokText("لغو درخواست") },
            text = { MokText("آیا مطمئن هستید که می‌خواهید درخواست «${req.targetTitle.ifBlank { req.trackingCode }}» را لغو کنید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        busy = true
                        onUpdateRequest(req.id, "CANCEL", null) { _, _ ->
                            busy = false
                            cancellingRequest = null
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("my_request_cancel_confirm")
                ) { MokText(if (busy) "در حال لغو..." else "بله، لغو شود") }
            },
            dismissButton = {
                TextButton(
                    onClick = { cancellingRequest = null },
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("بازگشت") }
            }
        )
    }

    if (showTrackDialog) {
        GuestTrackDialog(
            onDismiss = { showTrackDialog = false },
            onTrackByCode = onTrackByCode
        )
    }
}

@Composable
private fun GuestTrackDialog(
    onDismiss: () -> Unit,
    onTrackByCode: (String, String, (Boolean, JSONObject?, String) -> Unit) -> Unit
) {
    var trackingCode by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var trackedResult by remember { mutableStateOf<JSONObject?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = ParchmentCream,
        title = { MokText("پیگیری وضعیت درخواست") },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = trackingCode,
                        onValueChange = { trackingCode = it.uppercase() },
                        label = { MokText("کد پیگیری (مثلاً MOK-XXXXXXXX)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("track_dialog_code_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { MokText("شماره تماس ثبت‌شده") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("track_dialog_phone_input")
                    )
                    MokText(
                        text = "پیگیری با کد تنها خلاصه وضعیت و پاسخ عمومی را نمایش می‌دهد و اطلاعات خصوصی یا مالکیت درخواست با شماره تماس منتقل نمی‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    if (trackedResult != null) {
                        val obj = trackedResult!!
                        val st = obj.optString("status", "NEW")
                        val reply = obj.optString("publicResponse")
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                MokText(
                                    obj.optString("targetTitle").ifBlank { obj.optString("requestType") },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                                MokText("وضعیت: ${UserRequestStatus.labelFa(st)}", color = DeepGold, style = MaterialTheme.typography.bodySmall)
                                if (reply.isNotBlank()) {
                                    MokText("پاسخ کارشناس: $reply", color = TraditionalJade, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    if (statusMessage != null) {
                        MokText(statusMessage!!, color = SuccessGreen, style = MaterialTheme.typography.bodySmall)
                    }
                    if (errorMessage != null) {
                        MokText(errorMessage!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    busy = true
                    errorMessage = null
                    statusMessage = null
                    onTrackByCode(trackingCode, phone) { ok, json, msg ->
                        busy = false
                        if (ok) {
                            trackedResult = json
                            statusMessage = msg
                        } else {
                            trackedResult = null
                            errorMessage = msg
                        }
                    }
                },
                enabled = !busy && trackingCode.trim().isNotEmpty() && phone.trim().length >= 5,
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("track_dialog_submit_btn")
            ) { MokText(if (busy) "در حال جستجو..." else "استعلام وضعیت") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { MokText("بستن") }
        }
    )
}
