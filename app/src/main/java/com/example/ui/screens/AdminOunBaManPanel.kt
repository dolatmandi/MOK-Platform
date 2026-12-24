package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManContentType
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManParticipationRequest
import com.example.data.model.OunBaManParticipationStatus
import com.example.data.model.OunBaManPublicationStatus
import com.example.data.model.OunBaManUrgencyLevel
import com.example.data.model.OunBaManVideoItem
import com.example.data.model.OunBaManViewpoint
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOunBaManManagementDialog(
    needs: List<OunBaManNeedItem>,
    videos: List<OunBaManVideoItem>,
    comments: List<OunBaManViewpoint>,
    participations: List<OunBaManParticipationRequest>,
    submittedNeeds: List<com.example.data.model.OunBaManSubmittedNeedItem> = emptyList(),
    onDismiss: () -> Unit,
    onSaveNeed: (OunBaManNeedItem, onResult: (Boolean, String) -> Unit) -> Unit,
    onPatchNeed: (needId: String, statusKey: String?, totalCapacity: Int?) -> Unit,
    onDeleteNeed: (String) -> Unit,
    onSaveVideo: (OunBaManVideoItem, onResult: (Boolean, String) -> Unit) -> Unit,
    onPatchVideo: (videoId: String, statusKey: String?, totalCapacity: Int?) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onModerateComment: (commentId: String, action: String, replyText: String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onUpdateParticipation: (participationId: String, statusKey: String, adminNotes: String) -> Unit,
    onDeleteParticipation: (String) -> Unit,
    onRefreshCityNeeds: () -> Unit = {},
    onUpdateCityNeed: (needId: String, statusKey: String, adminNotes: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(true, "") },
    onUploadMediaBytes: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (Result<String>) -> Unit) -> Unit)? = null
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingNeed by remember { mutableStateOf<OunBaManNeedItem?>(null) }
    var editingVideo by remember { mutableStateOf<OunBaManVideoItem?>(null) }
    var replyingComment by remember { mutableStateOf<OunBaManViewpoint?>(null) }
    var showCampaignStatusFilter by remember { mutableStateOf(false) }
    var campaignStatusFilter by remember { mutableStateOf("ALL") }
    val tabTitles = listOf("نیازها و فرصت‌ها", "نیازمندی‌های ثبت‌شده", "مشارکت‌ها")

    LaunchedEffect(selectedTab) {
        if (selectedTab == 1) {
            onRefreshCityNeeds()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss
        ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = WarmWhite,
            border = BorderStroke(1.2.dp, GoldAccent),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 24.dp)
                .testTag("admin_obm_management_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText(
                        text = "مدیریت جامع پویش «اون با من»",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "بستن", tint = TextSecondary)
                    }
                }

                TabRow(selectedTabIndex = selectedTab, containerColor = CreamBg, contentColor = MokDeepNavy) {
                    tabTitles.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { MokText(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { editingNeed = OunBaManNeedItem() },
                                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_obm_add_need_btn")
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    MokText("ثبت آگهی / فرصت جدید", fontWeight = FontWeight.Normal)
                                }
                                OutlinedButton(
                                    onClick = { showCampaignStatusFilter = !showCampaignStatusFilter },
                                    border = BorderStroke(1.dp, if (campaignStatusFilter != "ALL") TraditionalJade else GoldHairline),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_obm_toggle_status_filter_btn")
                                ) {
                                    MokText(
                                        if (showCampaignStatusFilter) "بستن فیلتر" else "فیلتر وضعیت",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (campaignStatusFilter != "ALL") TraditionalJade else TextPrimary
                                    )
                                }
                            }
                            if (showCampaignStatusFilter) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = campaignStatusFilter == "ALL",
                                        onClick = { campaignStatusFilter = "ALL" },
                                        label = { MokText("همه", style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                    OunBaManCampaignStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = campaignStatusFilter == st.key,
                                            onClick = { campaignStatusFilter = st.key },
                                            label = { MokText(st.labelFa, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                            val displayedNeeds = remember(needs, campaignStatusFilter) {
                                needs.filter { campaignStatusFilter == "ALL" || it.parsedCampaignStatus.key == campaignStatusFilter }
                            }
                            val displayedVideos = remember(videos, campaignStatusFilter) {
                                videos.filter { campaignStatusFilter == "ALL" || it.parsedStatus.key == campaignStatusFilter }
                            }
                            if (displayedNeeds.isEmpty() && displayedVideos.isEmpty()) {
                                MokText(
                                    "موردی برای نمایش در بخش «نیازها و فرصت‌ها» یافت نشد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            displayedNeeds.forEach { need ->
                                AdminNeedRow(
                                    need = need,
                                    onEdit = { editingNeed = need },
                                    onPatch = { st, cap -> onPatchNeed(need.id, st, cap) },
                                    onDelete = { onDeleteNeed(need.id) }
                                )
                            }
                            displayedVideos.forEach { video ->
                                AdminVideoRow(
                                    video = video,
                                    onEdit = { editingVideo = video },
                                    onPatch = { st, cap -> onPatchVideo(video.id, st, cap) },
                                    onDelete = { onDeleteVideo(video.id) }
                                )
                            }
                        }
                        1 -> {
                            AdminOunBaManCityNeedsSection(
                                submittedNeeds = submittedNeeds,
                                onRefresh = onRefreshCityNeeds,
                                onUpdateStatus = onUpdateCityNeed
                            )
                        }
                        2 -> {
                            if (participations.isEmpty()) {
                                MokText("هنوز درخواست مشارکتی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            participations.forEach { part ->
                                AdminParticipationRow(
                                    part = part,
                                    onStatusChange = { st -> onUpdateParticipation(part.id, st, part.adminNotes) },
                                    onDelete = { onDeleteParticipation(part.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    editingNeed?.let { base ->
        com.example.ui.components.OunBaManAdEditorDialog(
            initial = base,
            availableNeeds = needs,
            onUploadMediaBytes = onUploadMediaBytes,
            onDismiss = { editingNeed = null },
            onSave = { item, cb ->
                onSaveNeed(item) { ok, msg ->
                    if (ok) editingNeed = null
                    cb(ok, msg)
                }
            }
        )
    }

    editingVideo?.let { base ->
        AdminVideoEditorDialog(
            initial = base,
            needs = needs,
            onUploadMediaBytes = onUploadMediaBytes,
            onDismiss = { editingVideo = null },
            onSave = { item, cb ->
                onSaveVideo(item) { ok, msg ->
                    if (ok) editingVideo = null
                    cb(ok, msg)
                }
            }
        )
    }

    replyingComment?.let { comment ->
        var replyText by remember(comment) { mutableStateOf(comment.adminReply?.text.orEmpty()) }
        AlertDialog(
            onDismissRequest = { replyingComment = null },
            containerColor = WarmWhite,
            title = { MokText("پاسخ مدیر به دیدگاه ${comment.authorName}", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { MokText("متن پاسخ مدیریت") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (replyText.trim().length >= 2) {
                            val action = if (comment.adminReply == null) "reply" else "edit_reply"
                            onModerateComment(comment.id, action, replyText.trim())
                            replyingComment = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("ذخیره پاسخ") }
            },
            dismissButton = {
                TextButton(onClick = { replyingComment = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminNeedRow(
    need: OunBaManNeedItem,
    onEdit: () -> Unit,
    onPatch: (statusKey: String?, totalCapacity: Int?) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBg,
        border = BorderStroke(1.dp, GoldHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(need.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, cmsEditable = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TraditionalJade.copy(alpha = 0.14f)
                        ) {
                            MokText(
                                need.parsedContentType.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = TraditionalJade,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        if (need.linkedNeedTitle.isNotBlank()) {
                            MokText(
                                "متصل به: ${need.linkedNeedTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold,
                                cmsEditable = false
                            )
                        }
                    }
                }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MokDeepNavy) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = ErrorRed) }
            }
            OunBaManCapacityBar(need.totalCapacity, need.registeredCount, need.parsedCampaignStatus)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = { onPatch(null, (need.totalCapacity + 1).coerceAtLeast(1)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("+۱ ظرفیت", style = MaterialTheme.typography.labelSmall) }
                OutlinedButton(
                    onClick = { onPatch(null, (need.totalCapacity - 1).coerceAtLeast(0)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("-۱ ظرفیت", style = MaterialTheme.typography.labelSmall) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OunBaManCampaignStatus.entries.forEach { st ->
                    FilterChip(
                        selected = need.parsedCampaignStatus == st,
                        onClick = { onPatch(st.key, null) },
                        label = { MokText(st.labelFa, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminVideoRow(
    video: OunBaManVideoItem,
    onEdit: () -> Unit,
    onPatch: (statusKey: String?, totalCapacity: Int?) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBg,
        border = BorderStroke(1.dp, GoldHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(video.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, cmsEditable = false)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MokDeepNavy.copy(alpha = 0.12f)
                    ) {
                        MokText(
                            "ویدئویی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokDeepNavy,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "ویرایش ویدیو", tint = MokDeepNavy) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "حذف ویدیو", tint = ErrorRed) }
            }
            OunBaManCapacityBar(video.resolvedCapacity, video.resolvedRegistered, video.parsedEffectiveStatus)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OunBaManCampaignStatus.entries.forEach { st ->
                    FilterChip(
                        selected = video.parsedStatus == st,
                        onClick = { onPatch(st.key, null) },
                        label = { MokText(st.labelFa, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminParticipationRow(
    part: OunBaManParticipationRequest,
    onStatusChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBg,
        border = BorderStroke(1.dp, GoldHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    "${part.applicantName} (${JalaliCalendar.toPersianDigits(part.phone)})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "حذف درخواست", tint = ErrorRed) }
            }
            if (part.videoTitle.isNotBlank()) MokText("ویدیو: ${part.videoTitle}", style = MaterialTheme.typography.labelSmall, color = MokDeepNavy)
            if (part.needTitle.isNotBlank()) MokText("نیازمندی: ${part.needTitle}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
            if (part.skillOrPlan.isNotBlank()) MokText("توانمندی: ${part.skillOrPlan}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            if (part.message.isNotBlank()) MokText(part.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            HorizontalDivider(color = GoldHairline.copy(alpha = 0.6f))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OunBaManParticipationStatus.entries.forEach { st ->
                    FilterChip(
                        selected = part.parsedStatus == st,
                        onClick = { onStatusChange(st.key) },
                        label = { MokText(st.labelFa, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminNeedEditorDialog(
    initial: OunBaManNeedItem,
    onDismiss: () -> Unit,
    onSave: (OunBaManNeedItem, (Boolean, String) -> Unit) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial.title) }
    var shortDescription by remember(initial) { mutableStateOf(initial.shortDescription) }
    var city by remember(initial) { mutableStateOf(initial.city.ifBlank { "کرمانشاه" }) }
    var category by remember(initial) { mutableStateOf(initial.category) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var skills by remember(initial) { mutableStateOf(initial.requiredSkills) }
    var equipment by remember(initial) { mutableStateOf(initial.requiredEquipment) }
    var opportunities by remember(initial) { mutableStateOf(initial.opportunities) }
    var additionalInfo by remember(initial) { mutableStateOf(initial.additionalInfo) }
    var contactPhone by remember(initial) { mutableStateOf(initial.contactPhone) }
    var externalLink by remember(initial) { mutableStateOf(initial.externalLink) }
    var coverImageUrl by remember(initial) { mutableStateOf(initial.coverImageUrl) }
    var videoUrl by remember(initial) { mutableStateOf(initial.videoUrl) }
    var capacityText by remember(initial) { mutableStateOf(initial.totalCapacity.toString()) }
    var isBand by remember(initial) { mutableStateOf(initial.isBandRequirement) }
    var statusKey by remember(initial) { mutableStateOf(initial.parsedCampaignStatus.key) }
    var contentType by remember(initial) { mutableStateOf(initial.parsedContentType) }
    var urgencyLevel by remember(initial) { mutableStateOf(initial.parsedUrgencyLevel) }
    var publicationStatus by remember(initial) { mutableStateOf(initial.parsedPublicationStatus) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    MokSafeFormDialog(
        title = "ثبت / ویرایش فرصت و نیازمندی پویش",
        headerColor = TraditionalJade,
        onDismiss = onDismiss,
        dialogTestTag = "obm_admin_need_editor_dialog",
        bodyTestTag = "obm_admin_need_editor_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره فرصت",
                accentColor = TraditionalJade,
                isSubmitting = false,
                onCancel = onDismiss,
                onSubmit = {
                    if (title.trim().length < 3) {
                        errorMsg = "عنوان باید حداقل ۳ کاراکتر باشد."
                        return@MokFormActionFooter
                    }
                    if (contentType == OunBaManContentType.VIDEO && videoUrl.trim().isBlank()) {
                        errorMsg = "برای نوع محتوای ویدیویی، وارد کردن نشانی ویدیو الزامی است."
                        return@MokFormActionFooter
                    }
                    if ((contentType == OunBaManContentType.IMAGE || contentType == OunBaManContentType.GALLERY) && coverImageUrl.trim().isBlank() && initial.mediaItems.isEmpty()) {
                        errorMsg = "برای محتوای تصویری/گالری، وارد کردن نشانی تصویر کاور الزامی است."
                        return@MokFormActionFooter
                    }
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            shortDescription = shortDescription.trim(),
                            city = city.trim().ifBlank { "کرمانشاه" },
                            category = category.trim(),
                            description = description.trim(),
                            requiredSkills = skills.trim(),
                            requiredEquipment = equipment.trim(),
                            opportunities = opportunities.trim(),
                            additionalInfo = additionalInfo.trim(),
                            contactPhone = contactPhone.trim(),
                            externalLink = externalLink.trim(),
                            coverImageUrl = coverImageUrl.trim(),
                            videoUrl = videoUrl.trim(),
                            totalCapacity = capacityText.toIntOrNull() ?: 0,
                            isBandRequirement = isBand,
                            campaignStatusKey = statusKey,
                            contentType = contentType.key,
                            urgencyLevel = urgencyLevel.key,
                            publicationStatus = publicationStatus.key,
                            active = statusKey != OunBaManCampaignStatus.HIDDEN.key && publicationStatus == OunBaManPublicationStatus.PUBLISHED
                        )
                    ) { ok, msg -> if (!ok) errorMsg = msg }
                },
                cancelTestTag = "obm_admin_need_cancel_btn",
                submitTestTag = "obm_admin_need_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it; errorMsg = null }, label = { MokText("عنوان فرصت یا نیازمندی") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = shortDescription, onValueChange = { shortDescription = it }, label = { MokText("خلاصه کوتاه برای کارت لیست") }, modifier = Modifier.fillMaxWidth())
        MokText("نوع محتوای نیازمندی:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OunBaManContentType.entries.forEach { ct ->
                FilterChip(
                    selected = contentType == ct,
                    onClick = { contentType = ct; errorMsg = null },
                    label = { MokText(ct.labelFa, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        MokText("سطح فوریت:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OunBaManUrgencyLevel.entries.forEach { ul ->
                FilterChip(
                    selected = urgencyLevel == ul,
                    onClick = { urgencyLevel = ul },
                    label = { MokText(ul.labelFa, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        MokText("وضعیت انتشار:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OunBaManPublicationStatus.entries.forEach { ps ->
                FilterChip(
                    selected = publicationStatus == ps,
                    onClick = { publicationStatus = ps },
                    label = { MokText(ps.labelFa, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { MokText("شهر یا محل") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { MokText("دسته‌بندی") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("شرح کامل نیاز") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { MokText("مهارت‌ها / توانمندی‌های مورد نیاز") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { MokText("تجهیزات یا منابع مورد نیاز") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = opportunities, onValueChange = { opportunities = it }, label = { MokText("فرصت‌ها و مزایای مشارکت") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = additionalInfo, onValueChange = { additionalInfo = it }, label = { MokText("اطلاعات تکمیلی (اختیاری)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { MokText("شماره تماس هماهنگی (اختیاری)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = externalLink, onValueChange = { externalLink = it }, label = { MokText("لینک خارجی (اختیاری)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = coverImageUrl, onValueChange = { coverImageUrl = it; errorMsg = null }, label = { MokText("نشانی تصویر کاور") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it; errorMsg = null }, label = { MokText("لینک ویدیو (فقط برای نوع ویدیویی)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = capacityText, onValueChange = { capacityText = it.filter { ch -> ch.isDigit() } }, label = { MokText("ظرفیت کل (۰ = نامحدود)") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isBand, onCheckedChange = { isBand = it })
            MokText("مرتبط با نیازمندی گروه‌نوازی کرمانشاه", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
        }
        errorMsg?.let { MokText(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminVideoEditorDialog(
    initial: OunBaManVideoItem,
    needs: List<OunBaManNeedItem>,
    onUploadMediaBytes: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (Result<String>) -> Unit) -> Unit)?,
    onDismiss: () -> Unit,
    onSave: (OunBaManVideoItem, (Boolean, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(initial) { mutableStateOf(initial.title) }
    var videoUrl by remember(initial) { mutableStateOf(initial.videoUrl) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var explanatoryText by remember(initial) { mutableStateOf(initial.explanatoryText) }
    var promoText by remember(initial) { mutableStateOf(initial.promoText) }
    var contactPhone by remember(initial) { mutableStateOf(initial.contactPhone) }
    var externalLink by remember(initial) { mutableStateOf(initial.externalLink) }
    var linkedNeedId by remember(initial) { mutableStateOf(initial.linkedNeedId) }
    var capacityText by remember(initial) { mutableStateOf(initial.totalCapacity.toString()) }
    var statusText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var isSubmitting by remember(initial) { mutableStateOf(false) }

    fun resetAndDismiss() {
        if (isSubmitting) return
        title = initial.title
        videoUrl = initial.videoUrl
        description = initial.description
        explanatoryText = initial.explanatoryText
        promoText = initial.promoText
        contactPhone = initial.contactPhone
        externalLink = initial.externalLink
        linkedNeedId = initial.linkedNeedId
        capacityText = initial.totalCapacity.toString()
        statusText = ""
        errorMsg = null
        onDismiss()
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && onUploadMediaBytes != null && !isSubmitting) {
            scope.launch {
                statusText = "در حال بارگذاری ویدیو..."
                val loaded = withContext(Dispatchers.IO) {
                    val mime = context.contentResolver.getType(uri) ?: "video/mp4"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    bytes?.let { Triple("obm_${System.currentTimeMillis()}.mp4", it, mime) }
                }
                if (loaded == null) {
                    statusText = ""
                    errorMsg = "خواندن فایل ویدیو ناموفق بود."
                } else {
                    onUploadMediaBytes("mok/events/oun-ba-man/videos", loaded.first, loaded.second, loaded.third) { res ->
                        res.fold(
                            onSuccess = { url ->
                                videoUrl = url
                                statusText = "ویدیو بارگذاری شد."
                            },
                            onFailure = { err ->
                                statusText = ""
                                errorMsg = err.localizedMessage ?: "بارگذاری ویدیو ناموفق بود."
                            }
                        )
                    }
                }
            }
        }
    }

    com.example.ui.components.MokSafeFormDialog(
        title = "انتشار / ویرایش ویدیوی پویش اون با من",
        headerColor = MokDeepNavy,
        onDismiss = ::resetAndDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "oun_ba_man_video_dialog",
        bodyTestTag = "oun_ba_man_video_body",
        footerInsideScroll = true,
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ثبت و انتشار ویدیو",
                accentColor = MokDeepNavy,
                isSubmitting = isSubmitting,
                onCancel = ::resetAndDismiss,
                onSubmit = {
                    when {
                        title.trim().length < 2 -> errorMsg = "عنوان ویدیو الزامی است."
                        videoUrl.trim().isBlank() -> errorMsg = "نشانی یا فایل ویدیو الزامی است."
                        else -> {
                            isSubmitting = true
                            errorMsg = null
                            onSave(
                                initial.copy(
                                    title = title.trim(),
                                    videoUrl = videoUrl.trim(),
                                    description = description.trim(),
                                    explanatoryText = explanatoryText.trim(),
                                    promoText = promoText.trim(),
                                    contactPhone = contactPhone.trim(),
                                    externalLink = externalLink.trim(),
                                    linkedNeedId = linkedNeedId,
                                    totalCapacity = capacityText.toIntOrNull() ?: 0
                                )
                            ) { ok, msg ->
                                isSubmitting = false
                                if (!ok) errorMsg = msg
                            }
                        }
                    }
                },
                cancelTestTag = "oun_ba_man_video_cancel_btn",
                submitTestTag = "oun_ba_man_video_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it; errorMsg = null }, enabled = !isSubmitting, label = { MokText("عنوان ویدیو") }, modifier = Modifier.fillMaxWidth())
        if (onUploadMediaBytes != null) {
            OutlinedButton(
                onClick = { videoPicker.launch("video/*") },
                enabled = !isSubmitting,
                border = BorderStroke(1.dp, DeepGold),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.VideoFile, null, tint = DeepGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                MokText("انتخاب و بارگذاری ویدیو از دستگاه", color = DeepGold)
            }
        }
        if (statusText.isNotBlank()) MokText(statusText, style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
        OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it; errorMsg = null }, enabled = !isSubmitting, label = { MokText("نشانی ویدیو (URL)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, enabled = !isSubmitting, label = { MokText("توضیحات کامل فارسی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = explanatoryText, onValueChange = { explanatoryText = it }, enabled = !isSubmitting, label = { MokText("متن توضیحی زیر ویدیو") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = promoText, onValueChange = { promoText = it }, enabled = !isSubmitting, label = { MokText("متن تبلیغاتی / معرفی فرصت") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, enabled = !isSubmitting, label = { MokText("شماره تماس (اختیاری)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = externalLink, onValueChange = { externalLink = it }, enabled = !isSubmitting, label = { MokText("لینک مرتبط (اختیاری)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = capacityText, onValueChange = { capacityText = it.filter { ch -> ch.isDigit() } }, enabled = !isSubmitting, label = { MokText("ظرفیت اختصاصی ویدیو (۰ = نامحدود یا پیرو نیازمندی)") }, modifier = Modifier.fillMaxWidth())
        if (needs.isNotEmpty()) {
            MokText("اتصال به نیازمندی (اختیاری):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(selected = linkedNeedId.isBlank(), onClick = { if (!isSubmitting) linkedNeedId = "" }, label = { MokText("بدون اتصال") }, modifier = Modifier.heightIn(min = 48.dp))
                needs.forEach { n ->
                    FilterChip(selected = linkedNeedId == n.id, onClick = { if (!isSubmitting) linkedNeedId = n.id }, label = { MokText(n.title) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
        }
        errorMsg?.let { MokText(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
    }
}
