package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.model.BtmoAdminWorkspaceBundle
import com.example.data.model.BtmoCenterItem
import com.example.data.model.BtmoDisplayItem
import com.example.data.model.BtmoIndividualMember
import com.example.data.model.BtmoRequestStatus
import com.example.data.model.BtmoSubscriptionRecord
import com.example.data.model.BtmoSubscriptionStatus
import com.example.ui.components.MokAdminStatusBadge
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun LazyListScope.adminBtmoManagementSection(
    workspace: BtmoAdminWorkspaceBundle,
    isLoading: Boolean,
    isSubmitting: Boolean,
    canManageCatalog: Boolean,
    canManageIndividuals: Boolean,
    canReviewRequests: Boolean,
    canCorrectSubscriptions: Boolean,
    onRefreshWorkspace: () -> Unit,
    onSaveCenter: (BtmoCenterItem) -> Unit,
    onMoveCenter: (centerId: String, delta: Int) -> Unit,
    onDeleteCenter: (centerId: String, reason: String) -> Unit,
    onSaveIndividual: (BtmoIndividualMember, clearDeleteRequest: Boolean) -> Unit,
    onDeleteIndividual: (individualId: String, reason: String) -> Unit,
    onReviewRequest: (requestId: String, status: String, note: String) -> Unit,
    onManageSubscription: (subscriptionId: String, action: String, reason: String, status: String) -> Unit,
    onSaveDisplayItems: (List<BtmoDisplayItem>) -> Unit,
    onDeleteDisplayItem: (String) -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit,
    performerApplications: List<com.example.data.model.EventPerformerApplicationRecord> = emptyList(),
    syncLogs: List<com.example.data.model.BtmoSyncLogRecord> = emptyList(),
    onRefreshPerformerApplications: () -> Unit = {},
    onReviewPerformerApplication: (applicationId: String, status: String, reviewerNotes: String, rejectionReason: String) -> Unit = { _, _, _, _ -> },
    onRefreshSyncLogs: () -> Unit = {},
    onRetrySyncLog: (String) -> Unit = {}
) {
    item {
        AdminBtmoManagementContent(
            workspace = workspace,
            isLoading = isLoading,
            isSubmitting = isSubmitting,
            canManageCatalog = canManageCatalog,
            canManageIndividuals = canManageIndividuals,
            canReviewRequests = canReviewRequests,
            canCorrectSubscriptions = canCorrectSubscriptions,
            onRefreshWorkspace = onRefreshWorkspace,
            onSaveCenter = onSaveCenter,
            onMoveCenter = onMoveCenter,
            onDeleteCenter = onDeleteCenter,
            onSaveIndividual = onSaveIndividual,
            onDeleteIndividual = onDeleteIndividual,
            onReviewRequest = onReviewRequest,
            onManageSubscription = onManageSubscription,
            onSaveDisplayItems = onSaveDisplayItems,
            onDeleteDisplayItem = onDeleteDisplayItem,
            onUploadMediaFile = onUploadMediaFile,
            performerApplications = performerApplications,
            syncLogs = syncLogs,
            onRefreshPerformerApplications = onRefreshPerformerApplications,
            onReviewPerformerApplication = onReviewPerformerApplication,
            onRefreshSyncLogs = onRefreshSyncLogs,
            onRetrySyncLog = onRetrySyncLog
        )
    }
}

@Composable
private fun AdminBtmoManagementContent(
    workspace: BtmoAdminWorkspaceBundle,
    isLoading: Boolean,
    isSubmitting: Boolean,
    canManageCatalog: Boolean,
    canManageIndividuals: Boolean,
    canReviewRequests: Boolean,
    canCorrectSubscriptions: Boolean,
    onRefreshWorkspace: () -> Unit,
    onSaveCenter: (BtmoCenterItem) -> Unit,
    onMoveCenter: (centerId: String, delta: Int) -> Unit,
    onDeleteCenter: (centerId: String, reason: String) -> Unit,
    onSaveIndividual: (BtmoIndividualMember, clearDeleteRequest: Boolean) -> Unit,
    onDeleteIndividual: (individualId: String, reason: String) -> Unit,
    onReviewRequest: (requestId: String, status: String, note: String) -> Unit,
    onManageSubscription: (subscriptionId: String, action: String, reason: String, status: String) -> Unit,
    onSaveDisplayItems: (List<BtmoDisplayItem>) -> Unit,
    onDeleteDisplayItem: (String) -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit,
    performerApplications: List<com.example.data.model.EventPerformerApplicationRecord> = emptyList(),
    syncLogs: List<com.example.data.model.BtmoSyncLogRecord> = emptyList(),
    onRefreshPerformerApplications: () -> Unit = {},
    onReviewPerformerApplication: (applicationId: String, status: String, reviewerNotes: String, rejectionReason: String) -> Unit = { _, _, _, _ -> },
    onRefreshSyncLogs: () -> Unit = {},
    onRetrySyncLog: (String) -> Unit = {}
) {
    var activeTab by rememberSaveable { mutableStateOf("CENTERS") }

    LaunchedEffect(Unit) {
        onRefreshWorkspace()
        onRefreshPerformerApplications()
        onRefreshSyncLogs()
    }

    val pendingReqCount = remember(workspace.requests) {
        workspace.requests.count { it.status == BtmoRequestStatus.NEW || it.status == BtmoRequestStatus.IN_REVIEW }
    }
    val activeSubCount = remember(workspace.subscriptions) {
        workspace.subscriptions.count { it.status == BtmoSubscriptionStatus.ACTIVE }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_btmo_management_root"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, MokAdminPalette.Navy100),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Hub, contentDescription = null, tint = MokAdminPalette.Navy800)
                        Column {
                            MokText(
                                text = "مرکز مدیریت یکپارچه شبکه BTMO",
                                style = MaterialTheme.typography.titleMedium,
                                color = MokAdminPalette.Navy900,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "آموزشگاه‌ها، هنرجویان و متقاضیان، درخواست‌ها، اشتراک‌های ۳۰ روزه و آیکون‌های نمایش",
                                style = MaterialTheme.typography.bodySmall,
                                color = MokAdminPalette.Navy700
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefreshWorkspace,
                        enabled = !isLoading,
                        modifier = Modifier.testTag("btmo_admin_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی داده‌های BTMO")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BtmoKpiChip("مراکز", workspace.centers.size.toString(), Modifier.weight(1f))
                    BtmoKpiChip("هنرجو/متقاضی", workspace.individuals.size.toString(), Modifier.weight(1f))
                    BtmoKpiChip("درخواست باز", pendingReqCount.toString(), Modifier.weight(1f))
                    BtmoKpiChip("اشتراک فعال", activeSubCount.toString(), Modifier.weight(1f))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "CENTERS" to "۱. آموزشگاه‌ها و مراکز",
                "INDIVIDUALS" to "۲. هنرجویان و متقاضیان",
                "REQUESTS" to "۳. درخواست‌ها ($pendingReqCount)",
                "SUBSCRIPTIONS" to "۴. اشتراک‌های ۳۰ روزه",
                "DISPLAY_ICONS" to "۵. آیکون‌ها و بخش‌ها",
                "PERFORMERS" to "۶. اجراکنندگان رویداد (${performerApplications.size})",
                "SYNC_LOGS" to "۷. لاگ همگام‌سازی (${syncLogs.count { it.status.equals("FAILED", ignoreCase = true) }})"
            ).forEach { (key, title) ->
                FilterChip(
                    selected = activeTab == key,
                    onClick = { activeTab = key },
                    label = { MokText(title, fontWeight = FontWeight.Normal) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btmo_admin_tab_$key")
                )
            }
        }

        when (activeTab) {
            "CENTERS" -> AdminBtmoCentersTab(
                centers = workspace.centers,
                canManage = canManageCatalog,
                isSubmitting = isSubmitting,
                onSaveCenter = onSaveCenter,
                onMoveCenter = onMoveCenter,
                onDeleteCenter = onDeleteCenter,
                onUploadMediaFile = onUploadMediaFile
            )
            "INDIVIDUALS" -> AdminBtmoIndividualsTab(
                individuals = workspace.individuals,
                subscriptions = workspace.subscriptions,
                canManage = canManageIndividuals,
                isSubmitting = isSubmitting,
                onSaveIndividual = onSaveIndividual,
                onDeleteIndividual = onDeleteIndividual
            )
            "REQUESTS" -> AdminBtmoRequestsTab(
                requests = workspace.requests,
                canReview = canReviewRequests,
                isSubmitting = isSubmitting,
                onReviewRequest = onReviewRequest
            )
            "SUBSCRIPTIONS" -> AdminBtmoSubscriptionsTab(
                subscriptions = workspace.subscriptions,
                canManage = canReviewRequests || canCorrectSubscriptions,
                canCorrect = canCorrectSubscriptions,
                isSubmitting = isSubmitting,
                onManageSubscription = onManageSubscription
            )
            "DISPLAY_ICONS" -> AdminBtmoDisplayIconsTab(
                items = workspace.displayConfig.items,
                canManage = canManageCatalog,
                isSubmitting = isSubmitting,
                onUploadMediaFile = onUploadMediaFile,
                onSaveDisplayItems = onSaveDisplayItems,
                onDeleteDisplayItem = onDeleteDisplayItem
            )
            "PERFORMERS" -> AdminBtmoPerformerApplicationsTab(
                applications = performerApplications,
                canReview = canReviewRequests,
                isSubmitting = isSubmitting,
                onRefresh = onRefreshPerformerApplications,
                onReviewApplication = onReviewPerformerApplication
            )
            "SYNC_LOGS" -> AdminBtmoSyncLogsTab(
                logs = syncLogs,
                canRetry = canReviewRequests || canCorrectSubscriptions,
                onRefresh = onRefreshSyncLogs,
                onRetryLog = onRetrySyncLog
            )
        }
    }
}

@Composable
private fun BtmoKpiChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MokAdminPalette.Navy50,
        border = BorderStroke(0.8.dp, MokAdminPalette.Navy100),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MokText(
                text = JalaliCalendar.toPersianDigits(value),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Normal,
                color = MokAdminPalette.Navy900
            )
            MokText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MokAdminPalette.Navy700
            )
        }
    }
}

@Composable
private fun AdminBtmoCentersTab(
    centers: List<BtmoCenterItem>,
    canManage: Boolean,
    isSubmitting: Boolean,
    onSaveCenter: (BtmoCenterItem) -> Unit,
    onMoveCenter: (centerId: String, delta: Int) -> Unit,
    onDeleteCenter: (centerId: String, reason: String) -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit
) {
    var editingCenter by remember { mutableStateOf<BtmoCenterItem?>(null) }
    var deleteStep1 by remember { mutableStateOf<BtmoCenterItem?>(null) }
    var deleteStep2 by remember { mutableStateOf<BtmoCenterItem?>(null) }
    var deleteReason by remember { mutableStateOf("") }
    val sorted = remember(centers) { centers.sortedBy { it.sortOrder } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (canManage) {
            Button(
                onClick = {
                    val nextOrder = (sorted.maxOfOrNull { it.sortOrder } ?: 0) + 1
                    editingCenter = BtmoCenterItem(
                        id = "",
                        city = "کرمانشاه",
                        membershipStatus = "ACTIVE",
                        sortOrder = nextOrder
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Navy800, contentColor = WarmWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btmo_admin_add_center_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                MokText("افزودن آموزشگاه یا مرکز آموزشی جدید", fontWeight = FontWeight.Normal)
            }
        }

        sorted.forEachIndexed { idx, center ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btmo_admin_center_card_${center.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (center.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = center.logoUrl,
                                contentDescription = center.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(Icons.Default.School, contentDescription = null, tint = MokAdminPalette.Navy800)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = "${center.name} ${center.certNote}".trim(),
                                style = MaterialTheme.typography.titleSmall,
                                color = MokAdminPalette.Navy900,
                                fontWeight = FontWeight.Normal
                            )
                            val subInfo = listOfNotNull(
                                center.city.takeIf { it.isNotBlank() },
                                center.managerName.takeIf { it.isNotBlank() }?.let { "مدیر: $it" },
                                center.phone.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (subInfo.isNotBlank()) {
                                MokText(text = subInfo, style = MaterialTheme.typography.bodySmall, color = MokAdminPalette.Navy700)
                            }
                        }
                        MokAdminStatusBadge(
                            label = if (center.hidden) "مخفی" else "نمایش فعال",
                            rawStatus = if (center.hidden) "REJECTED" else "ACTIVE"
                        )
                    }

                    if (center.description.isNotBlank()) {
                        MokText(
                            text = center.description,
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
                                onClick = { onMoveCenter(center.id, -1) },
                                enabled = idx > 0 && !isSubmitting,
                                modifier = Modifier.testTag("btmo_admin_center_up_${center.id}")
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "بالا بردن مرکز")
                            }
                            IconButton(
                                onClick = { onMoveCenter(center.id, 1) },
                                enabled = idx < sorted.lastIndex && !isSubmitting,
                                modifier = Modifier.testTag("btmo_admin_center_down_${center.id}")
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "پایین بردن مرکز")
                            }
                            IconButton(
                                onClick = { onSaveCenter(center.copy(hidden = !center.hidden)) },
                                enabled = !isSubmitting,
                                modifier = Modifier.testTag("btmo_admin_center_hide_${center.id}")
                            ) {
                                Icon(
                                    imageVector = if (center.hidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (center.hidden) "نمایش عمومی" else "مخفی کردن از فهرست عمومی"
                                )
                            }
                            OutlinedButton(
                                onClick = { editingCenter = center },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_admin_center_edit_${center.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("ویرایش")
                            }
                            IconButton(
                                onClick = { deleteStep1 = center },
                                enabled = !isSubmitting,
                                modifier = Modifier.testTag("btmo_admin_center_delete_${center.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف مرکز", tint = StageBurgundy)
                            }
                        }
                    }
                }
            }
        }
    }

    val draft = editingCenter
    if (draft != null) {
        AdminBtmoCenterEditorDialog(
            initial = draft,
            onUploadMediaFile = onUploadMediaFile,
            onDismiss = { editingCenter = null },
            onSave = { updated ->
                onSaveCenter(updated)
                editingCenter = null
            }
        )
    }

    val del1 = deleteStep1
    if (del1 != null) {
        AlertDialog(
            onDismissRequest = { deleteStep1 = null },
            title = { MokText("تأیید مرحله اول حذف مرکز") },
            text = {
                MokText("آیا مطمئن هستید که می‌خواهید مرکز «${del1.name}» از فهرست نمایش BTMO حذف شود؟ تمام سوابق درخواست‌ها و اشتراک‌های مرتبط با این مرکز در سیستم حفظ خواهد شد.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteStep1 = null
                        deleteReason = ""
                        deleteStep2 = del1
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btmo_admin_center_del_step1_confirm")
                ) {
                    MokText("مرحله بعد (تأیید نهایی)")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteStep1 = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    MokText("انصراف")
                }
            }
        )
    }

    val del2 = deleteStep2
    if (del2 != null) {
        AlertDialog(
            onDismissRequest = { deleteStep2 = null },
            title = { MokText("تأیید مجدد و نهایی حذف نرم", fontWeight = FontWeight.Normal) },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText("با تأیید نهایی، مرکز «${del2.name}» با حذف نرم از فهرست عمومی خارج می‌شود اما تاریخچه مالی و درخواست‌های آن محفوظ می‌ماند.")
                    OutlinedTextField(
                        value = deleteReason,
                        onValueChange = { deleteReason = it },
                        label = { MokText("علت حذف (اختیاری)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCenter(del2.id, deleteReason.trim())
                        deleteStep2 = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btmo_admin_center_del_step2_confirm")
                ) {
                    MokText("حذف نهایی مرکز")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteStep2 = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    MokText("لغو")
                }
            }
        )
    }
}

@Composable
private fun AdminBtmoCenterEditorDialog(
    initial: BtmoCenterItem,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit,
    onSave: (BtmoCenterItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial.name) }
    var city by remember { mutableStateOf(initial.city) }
    var address by remember { mutableStateOf(initial.address) }
    var phone by remember { mutableStateOf(initial.phone) }
    var managerName by remember { mutableStateOf(initial.managerName) }
    var certNote by remember { mutableStateOf(initial.certNote) }
    var noteIsDiploma by remember { mutableStateOf(initial.noteIsDiploma) }
    var description by remember { mutableStateOf(initial.description) }
    var logoUrl by remember { mutableStateOf(initial.logoUrl) }
    var hidden by remember { mutableStateOf(initial.hidden) }
    var uploadStatus by remember { mutableStateOf("") }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val fname = runCatching {
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) c.getString(0) else null
                        }
                    }.getOrNull().orEmpty().ifBlank { "btmo_center_${System.currentTimeMillis()}.jpg" }
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    if (bytes != null) Triple(fname, bytes, mime) else null
                }
                if (loaded != null) {
                    uploadStatus = "در حال بارگذاری تصویر لوگو..."
                    onUploadMediaFile("btmo", loaded.first, loaded.second, loaded.third) { url ->
                        logoUrl = url
                        uploadStatus = "تصویر/لوگو بارگذاری شد."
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
                        text = if (initial.id.isBlank()) "افزودن آموزشگاه/مرکز BTMO" else "ویرایش مشخصات مرکز BTMO",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Normal
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { MokText("نام آموزشگاه یا مرکز *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_admin_center_name_input")
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { MokText("شهر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { MokText("نشانی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { MokText("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = managerName,
                        onValueChange = { managerName = it },
                        label = { MokText("نام مدیر / مسئول") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = certNote,
                        onValueChange = { certNote = it },
                        label = { MokText("یادداشت مدرک (مثلاً ایتای مدرک / صدور مدرک دیپلم)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { MokText("توضیحات مرکز") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = logoUrl,
                            onValueChange = { logoUrl = it },
                            label = { MokText("نشانی تصویر / لوگو") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "انتخاب لوگو")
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
                        MokText("نشان دیپلم (سبز)")
                        Switch(checked = noteIsDiploma, onCheckedChange = { noteIsDiploma = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText("مخفی‌سازی از نمایش عمومی")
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
                                if (name.trim().length >= 2) {
                                    onSave(
                                        initial.copy(
                                            name = name.trim(),
                                            city = city.trim(),
                                            address = address.trim(),
                                            phone = phone.trim(),
                                            managerName = managerName.trim(),
                                            certNote = certNote.trim(),
                                            noteIsDiploma = noteIsDiploma,
                                            description = description.trim(),
                                            logoUrl = logoUrl.trim(),
                                            hidden = hidden
                                        )
                                    )
                                }
                            },
                            enabled = name.trim().length >= 2,
                            modifier = Modifier
                                .weight(1.3f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btmo_admin_center_save_btn")
                        ) {
                            MokText("ذخیره مرکز", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
    }
        }
    }
}

@Composable
private fun AdminBtmoIndividualsTab(
    individuals: List<BtmoIndividualMember>,
    subscriptions: List<BtmoSubscriptionRecord>,
    canManage: Boolean,
    isSubmitting: Boolean,
    onSaveIndividual: (BtmoIndividualMember, clearDeleteRequest: Boolean) -> Unit,
    onDeleteIndividual: (individualId: String, reason: String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var editingMember by remember { mutableStateOf<BtmoIndividualMember?>(null) }
    var deleteConfirmMember by remember { mutableStateOf<BtmoIndividualMember?>(null) }

    val filtered = remember(individuals, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) individuals else individuals.filter {
            it.resolvedName.lowercase().contains(q) ||
                it.phone.contains(q) ||
                it.instrumentOrField.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { MokText("جست‌وجوی هنرجو / متقاضی فردی (نام، شماره، رشته)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btmo_admin_ind_search_input")
        )
        if (canManage) {
            Button(
                onClick = { editingMember = BtmoIndividualMember(city = "کرمانشاه", active = true) },
                colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Navy800, contentColor = WarmWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btmo_admin_add_ind_btn")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                MokText("افزودن عضو فردی / هنرجو", fontWeight = FontWeight.Normal)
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
                    text = "عضو فردی ثبت نشده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MokAdminPalette.Navy700,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        filtered.forEach { member ->
            val linkedSub = subscriptions.firstOrNull {
                it.id == member.subscriptionId || (member.userId.isNotBlank() && it.userId == member.userId && it.trackType.wireValue == "INDIVIDUAL")
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, MokAdminPalette.Navy100),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btmo_admin_ind_card_${member.id}")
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
                                text = member.resolvedName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MokAdminPalette.Navy900,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = listOfNotNull(
                                    member.roleTitle.takeIf { it.isNotBlank() },
                                    member.instrumentOrField.takeIf { it.isNotBlank() },
                                    member.phone.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MokAdminPalette.Navy700
                            )
                        }
                        MokAdminStatusBadge(
                            label = when {
                                member.hidden -> "مخفی"
                                member.active -> "فعال"
                                else -> "غیرفعال"
                            },
                            rawStatus = if (member.active && !member.hidden) "ACTIVE" else "REJECTED"
                        )
                    }
                    if (linkedSub != null) {
                        MokText(
                            text = "وضعیت اشتراک: ${linkedSub.status.titleFa}" +
                                if (linkedSub.status == BtmoSubscriptionStatus.ACTIVE) {
                                    " (${JalaliCalendar.toPersianDigits(linkedSub.daysRemaining.toString())} روز باقی‌مانده)"
                                } else {
                                    ""
                                },
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.Navy800
                        )
                    }
                    if (member.deleteRequested) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StageBurgundy.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = "درخواست حذف عضویت توسط متقاضی: ${member.deleteRequestReason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StageBurgundy,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    if (canManage) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { editingMember = member },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                MokText("ویرایش")
                            }
                            OutlinedButton(
                                onClick = { onSaveIndividual(member.copy(active = !member.active), false) },
                                enabled = !isSubmitting,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                MokText(if (member.active) "غیرفعال کردن" else "فعال کردن")
                            }
                            OutlinedButton(
                                onClick = { onSaveIndividual(member.copy(hidden = !member.hidden), false) },
                                enabled = !isSubmitting,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                MokText(if (member.hidden) "نمایش" else "مخفی‌سازی")
                            }
                            if (member.deleteRequested) {
                                OutlinedButton(
                                    onClick = { onSaveIndividual(member, true) },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    MokText("رد درخواست حذف")
                                }
                            }
                            OutlinedButton(
                                onClick = { deleteConfirmMember = member },
                                enabled = !isSubmitting,
                                border = BorderStroke(1.dp, StageBurgundy),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                MokText("حذف عضو", color = StageBurgundy)
                            }
                        }
                    }
                }
            }
        }
    }

    val draftMember = editingMember
    if (draftMember != null) {
        var firstName by remember { mutableStateOf(draftMember.firstName.ifBlank { draftMember.resolvedName }) }
        var lastName by remember { mutableStateOf(draftMember.lastName) }
        var phone by remember { mutableStateOf(draftMember.phone) }
        var roleTitle by remember { mutableStateOf(draftMember.roleTitle.ifBlank { "هنرجو" }) }
        var field by remember { mutableStateOf(draftMember.instrumentOrField) }
        var city by remember { mutableStateOf(draftMember.city.ifBlank { "کرمانشاه" }) }
        var notes by remember { mutableStateOf(draftMember.notes) }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Dialog(onDismissRequest = { editingMember = null }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
                com.example.ui.components.MokSafeDialogInsetsFrame(
                    scrimAlpha = 0.50f,
                    onDismissRequest = { editingMember = null },
                    outerHorizontalPadding = 16.dp,
                    outerVerticalPadding = 12.dp
                ) {
                Surface(shape = RoundedCornerShape(18.dp), color = WarmWhite, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .padding(18.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(
                            text = if (draftMember.id.isBlank()) "افزودن عضو فردی" else "ویرایش عضو فردی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal
                        )
                        OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { MokText("نام *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { MokText("نام خانوادگی") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { MokText("شماره تماس") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { MokText("جایگاه / نقش") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = field, onValueChange = { field = it }, label = { MokText("ساز / رشته") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { MokText("شهر") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { MokText("یادداشت مدیریتی") }, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { editingMember = null }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) {
                                MokText("انصراف")
                            }
                            Button(
                                onClick = {
                                    if (firstName.trim().length >= 2) {
                                        onSaveIndividual(
                                            draftMember.copy(
                                                firstName = firstName.trim(),
                                                lastName = lastName.trim(),
                                                fullName = "${firstName.trim()} ${lastName.trim()}".trim(),
                                                phone = phone.trim(),
                                                roleTitle = roleTitle.trim().ifBlank { "هنرجو" },
                                                instrumentOrField = field.trim(),
                                                city = city.trim(),
                                                notes = notes.trim()
                                            ),
                                            false
                                        )
                                        editingMember = null
                                    }
                                },
                                enabled = firstName.trim().length >= 2,
                                modifier = Modifier.weight(1.3f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                MokText("ذخیره")
                            }
                        }
                    }
                }
    }
            }
        }
    }

    val delMember = deleteConfirmMember
    if (delMember != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmMember = null },
            title = { MokText("تأیید حذف نرم عضو فردی") },
            text = { MokText("عضو «${delMember.resolvedName}» حذف نرم می‌شود و سوابق اشتراک قبلی او محفوظ خواهد ماند.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteIndividual(delMember.id, "حذف نرم توسط مدیریت BTMO")
                        deleteConfirmMember = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    MokText("حذف نهایی")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmMember = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    MokText("انصراف")
                }
            }
        )
    }
}
