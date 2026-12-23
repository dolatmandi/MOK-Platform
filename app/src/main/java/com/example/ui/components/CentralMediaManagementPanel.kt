package com.example.ui.components

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PublicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.CentralMediaApiClient
import com.example.auth.CentralMediaAuditLog
import com.example.auth.CentralMediaItem
import com.example.auth.CentralMediaModuleSpec
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.launch

private val StatusLabelsFa = mapOf(
    "ALL" to "همه",
    "pending" to "در انتظار بررسی",
    "approved" to "تأییدشده",
    "published" to "منتشرشده",
    "rejected" to "ردشده",
    "archived" to "آرشیو"
)

private fun statusColor(status: String): Color = when (status.lowercase()) {
    "published" -> Color(0xFF1B8E3E)
    "approved" -> ClassicalNavy
    "pending" -> FestivalAmber
    "rejected" -> ErrorRed
    else -> TextSecondary
}

/**
 * Dedicated centralized Media Management workspace inside the MOK Admin Panel.
 * Supports module/section/subsection isolation, separate APPROVE vs PUBLISH actions,
 * rejection with mandatory reason, metadata editing, archive/delete, and audit trail.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CentralMediaManagementCard(
    token: String,
    isSuperAdmin: Boolean,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<CentralMediaItem>>(emptyList()) }
    var modules by remember { mutableStateOf<List<CentralMediaModuleSpec>>(emptyList()) }
    var statusCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var selectedSection by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }

    var rejectingTarget by remember { mutableStateOf<CentralMediaItem?>(null) }
    var editingTarget by remember { mutableStateOf<CentralMediaItem?>(null) }
    var historyTarget by remember { mutableStateOf<Pair<CentralMediaItem, List<CentralMediaAuditLog>>?>(null) }

    fun reload() {
        if (token.isBlank()) return
        scope.launch {
            isLoading = true
            errorMsg = null
            CentralMediaApiClient.fetchAdminCatalog(
                token = token,
                sectionId = selectedSection,
                status = selectedStatus,
                query = searchQuery
            ).fold(
                onSuccess = { res ->
                    items = res.items
                    statusCounts = res.statusCounts
                    if (res.modules.isNotEmpty()) modules = res.modules
                },
                onFailure = { err ->
                    errorMsg = err.localizedMessage ?: "خطا در بارگذاری رسانه‌ها"
                }
            )
            isLoading = false
        }
    }

    fun act(item: CentralMediaItem, action: String, reason: String = "") {
        scope.launch {
            isLoading = true
            errorMsg = null
            feedbackMsg = null
            CentralMediaApiClient.performModerationAction(
                token = token,
                mediaId = item.mediaId,
                action = action,
                reason = reason
            ).fold(
                onSuccess = {
                    feedbackMsg = "عملیات انجام شد: ${item.title}"
                    reload()
                },
                onFailure = { err ->
                    errorMsg = err.localizedMessage ?: "عملیات ناموفق بود"
                    isLoading = false
                }
            )
        }
    }

    LaunchedEffect(token, selectedSection, selectedStatus) { reload() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("central_media_management_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MokAdminPalette.Navy900,
            border = BorderStroke(1.dp, MokAdminPalette.Navy700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = MokAdminPalette.TextOnNavy)
                    Spacer(Modifier.width(8.dp))
                    MokText(
                        text = "مدیریت متمرکز رسانه‌های MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = MokAdminPalette.TextOnNavy,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = ::reload, modifier = Modifier.testTag("central_media_refresh_btn")) {
                        Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی", tint = MokAdminPalette.TextOnNavy)
                    }
                }
                MokText(
                    text = "ایزوله‌سازی دائمی رسانه بر اساس ماژول/بخش/زیربخش با تفکیک مرحلهٔ «تأیید» و «انتشار»، ثبت دلیل رد و تاریخچهٔ تغییرات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MokAdminPalette.TextOnNavyMuted
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "pending", "approved", "published", "rejected", "archived").forEach { key ->
                        val count = if (key == "ALL") statusCounts.values.sum() else statusCounts[key] ?: 0
                        FilterChip(
                            selected = selectedStatus == key,
                            onClick = { selectedStatus = key },
                            label = { MokText("${StatusLabelsFa[key]} ($count)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (modules.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(
                    selected = selectedSection.isBlank(),
                    onClick = { selectedSection = "" },
                    label = { MokText("همه بخش‌ها") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                modules.distinctBy { it.sectionId }.forEach { spec ->
                    FilterChip(
                        selected = selectedSection == spec.sectionId,
                        onClick = { selectedSection = spec.sectionId },
                        label = { MokText(spec.labelFa.ifBlank { spec.sectionId }) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { MokText("جست‌وجو در عنوان، برچسب یا نام آپلودکننده") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.weight(1f)
            )
            Button(onClick = ::reload, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("اعمال")
            }
        }

        feedbackMsg?.let { msg ->
            Surface(shape = RoundedCornerShape(10.dp), color = TraditionalJade.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                MokText(msg, color = TraditionalJade, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
        errorMsg?.let { msg ->
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                MokText(msg, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        if (isLoading && items.isEmpty()) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else if (items.isEmpty()) {
            Surface(shape = RoundedCornerShape(12.dp), color = WarmWhite, modifier = Modifier.fillMaxWidth()) {
                MokText("رسانه‌ای با این فیلتر یافت نشد.", color = TextSecondary, modifier = Modifier.padding(16.dp))
            }
        } else {
            items.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, statusColor(item.status).copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("central_media_card_${item.mediaId}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                MokText(
                                    text = "${item.moduleId}/${item.sectionId}/${item.subsectionId} • آپلود: ${item.uploaderName.ifBlank { item.uploaderId }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = statusColor(item.status).copy(alpha = 0.14f)
                            ) {
                                MokText(
                                    text = StatusLabelsFa[item.status] ?: item.status,
                                    color = statusColor(item.status),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (item.description.isNotBlank()) {
                            MokText(item.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (item.rejectionReason.isNotBlank()) {
                            MokText("دلیل رد: ${item.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (item.status == "pending" || item.status == "rejected") {
                                OutlinedButton(onClick = { act(item, "APPROVE") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("تأیید")
                                }
                            }
                            if (item.status == "approved" || (isSuperAdmin && item.status == "pending")) {
                                Button(
                                    onClick = { act(item, "PUBLISH") },
                                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("انتشار")
                                }
                            }
                            if (item.status == "published") {
                                OutlinedButton(onClick = { act(item, "UNPUBLISH") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Icon(Icons.Default.PublicOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("عدم انتشار")
                                }
                            }
                            if (item.status != "rejected") {
                                OutlinedButton(onClick = { rejectingTarget = item }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("رد با دلیل", color = ErrorRed)
                                }
                            }
                            IconButton(onClick = { editingTarget = item }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش")
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    CentralMediaApiClient.fetchAuditHistory(token, item.mediaId).onSuccess { logs ->
                                        historyTarget = item to logs
                                    }
                                }
                            }) {
                                Icon(Icons.Default.History, contentDescription = "تاریخچه")
                            }
                            IconButton(onClick = { act(item, "ARCHIVE") }) {
                                Icon(Icons.Default.Archive, contentDescription = "آرشیو")
                            }
                            if (isSuperAdmin) {
                                IconButton(onClick = { act(item, "DELETE", "حذف از پنل مدیریت رسانه") }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    rejectingTarget?.let { target ->
        var reason by remember(target.mediaId) { mutableStateOf("") }
        var err by remember(target.mediaId) { mutableStateOf<String?>(null) }
        MokSafeFormDialog(
            title = "رد رسانه: ${target.title}",
            headerColor = ErrorRed,
            onDismiss = { rejectingTarget = null },
            footerContent = {
                MokFormActionFooter(
                    cancelLabel = "انصراف",
                    submitLabel = "ثبت رد رسانه",
                    accentColor = ErrorRed,
                    isSubmitting = false,
                    onCancel = { rejectingTarget = null },
                    onSubmit = {
                        if (reason.trim().length < 3) {
                            err = "درج دلیل رد الزامی است."
                        } else {
                            val t = target
                            rejectingTarget = null
                            act(t, "REJECT", reason.trim())
                        }
                    }
                )
            }
        ) {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it; err = null },
                label = { MokText("دلیل رد (الزامی)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            err?.let { MokText(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
        }
    }

    editingTarget?.let { target ->
        var title by remember(target.mediaId) { mutableStateOf(target.title) }
        var desc by remember(target.mediaId) { mutableStateOf(target.description) }
        var tagsText by remember(target.mediaId) { mutableStateOf(target.tags.joinToString(", ")) }
        MokSafeFormDialog(
            title = "ویرایش مشخصات رسانه",
            headerColor = ClassicalNavy,
            onDismiss = { editingTarget = null },
            footerContent = {
                MokFormActionFooter(
                    cancelLabel = "انصراف",
                    submitLabel = "ذخیره تغییرات",
                    accentColor = ClassicalNavy,
                    isSubmitting = false,
                    onCancel = { editingTarget = null },
                    onSubmit = {
                        val t = target
                        editingTarget = null
                        scope.launch {
                            CentralMediaApiClient.performModerationAction(
                                token = token,
                                mediaId = t.mediaId,
                                action = "EDIT",
                                title = title.trim(),
                                description = desc.trim(),
                                tags = tagsText.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
                            ).onSuccess {
                                feedbackMsg = "ویرایش ذخیره شد."
                                reload()
                            }.onFailure { err ->
                                errorMsg = err.localizedMessage
                            }
                        }
                    }
                )
            }
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { MokText("توضیحات") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { MokText("برچسب‌ها (با کاما)") }, modifier = Modifier.fillMaxWidth())
        }
    }

    historyTarget?.let { (target, logs) ->
        MokSafeFormDialog(
            title = "تاریخچه تغییرات: ${target.title}",
            headerColor = DeepGold,
            onDismiss = { historyTarget = null },
            footerContent = {
                Button(onClick = { historyTarget = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    MokText("بستن")
                }
            }
        ) {
            if (logs.isEmpty()) {
                MokText("تاریخچه‌ای ثبت نشده است.", color = TextSecondary)
            } else {
                logs.forEach { l ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MokText("${l.action} • ${l.actorUsername}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        MokText("${l.previousStatus} → ${l.newStatus} • ${l.createdAt}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        if (l.note.isNotBlank()) MokText(l.note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        }
    }
}
