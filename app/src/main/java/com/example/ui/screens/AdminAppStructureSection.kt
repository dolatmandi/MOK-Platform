package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SubdirectoryArrowLeft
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAppStructureState
import com.example.data.model.AppStructureDefaults
import com.example.data.model.AppStructureFeatureFlags
import com.example.data.model.AppStructureNode
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

class AdminAppStructureUiState {
    var editingNode by mutableStateOf<AppStructureNode?>(null)
    var isCreatingNew by mutableStateOf(false)
    var showPublishDialog by mutableStateOf(false)
    var showHistoryDialog by mutableStateOf(false)
    var showPreviewDialog by mutableStateOf(false)
}

@Composable
fun rememberAdminAppStructureUiState(): AdminAppStructureUiState = remember { AdminAppStructureUiState() }

fun LazyListScope.adminAppStructureSection(
    uiState: AdminAppStructureUiState,
    state: AdminAppStructureState?,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onSaveDraft: (List<AppStructureNode>, AppStructureFeatureFlags) -> Unit,
    onDeleteNode: (String) -> Unit,
    onOpenCreate: (parentId: String) -> Unit
) {
    item {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MokMidnight,
            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_app_structure_header")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            text = "مدیریت ساختار برنامه (Server-Driven)",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                        val verText = if (state != null) {
                            "نسخه منتشرشده: v${state.publishedVersion} • ${if (state.hasUnpublishedChanges) "تغییرات منتشرنشده" else "همگام با نسخه زنده"}"
                        } else {
                            "در حال دریافت ساختار از سرور..."
                        }
                        MokText(
                            text = verText,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmWhite.copy(alpha = 0.88f)
                        )
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_structure_refresh_btn")) {
                        Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی ساختار", tint = GoldLight)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { onOpenCreate("") },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_structure_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("بخش جدید", fontWeight = FontWeight.Normal)
                    }
                    Button(
                        onClick = { uiState.showPublishDialog = true },
                        enabled = !isBusy && state != null,
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_structure_publish_btn")
                    ) {
                        Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("انتشار نسخه", fontWeight = FontWeight.Normal)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { uiState.showPreviewDialog = true },
                        enabled = state != null,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_structure_preview_btn")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("پیش‌نمایش", color = GoldLight)
                    }
                    OutlinedButton(
                        onClick = { uiState.showHistoryDialog = true },
                        enabled = state != null,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_structure_history_btn")
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("نسخه‌ها (${state?.history?.size ?: 0})", color = GoldLight)
                    }
                }
            }
        }
    }

    if (state != null) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, GoldHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MokText("کلیدهای کنترل قابلیت (Feature Flags)", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        MokText("منوهای پویای سروری", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(
                            checked = state.featureFlags.dynamicMenusEnabled,
                            onCheckedChange = { checked ->
                                onSaveDraft(state.draftNodes, state.featureFlags.copy(dynamicMenusEnabled = checked))
                            }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        MokText("نمایش بخش کارگاه‌ها", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(
                            checked = state.featureFlags.workshopsEnabled,
                            onCheckedChange = { checked ->
                                onSaveDraft(state.draftNodes, state.featureFlags.copy(workshopsEnabled = checked))
                            }
                        )
                    }
                }
            }
        }

        val orderedNodes = state.draftNodes.sortedWith(compareBy<AppStructureNode> { it.parentId }.thenBy { it.sortOrder }.thenBy { it.id })
        itemsIndexed(orderedNodes, key = { _, n -> "struct_${n.id}" }) { idx, node ->
            val isChild = node.parentId.isNotBlank()
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (node.enabled) WarmWhite else WarmWhite.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, if (node.enabled) GoldHairline else ErrorRed.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (isChild) 18.dp else 0.dp)
                    .testTag("admin_structure_node_${node.id}")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = AppStructureDefaults.resolveIcon(node.iconKey),
                            contentDescription = node.title,
                            tint = if (node.enabled) MokDeepNavy else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = node.title + if (!node.enabled) " (مخفی)" else "",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (node.enabled) DarkBrown else TextSecondary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "${node.placement} • ${node.targetType} • دسترسی: ${node.visibleToRoles.joinToString(",")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = state.draftNodes.map { if (it.id == node.id) it.copy(enabled = !it.enabled) else it }
                                onSaveDraft(next, state.featureFlags)
                            }
                        ) {
                            Icon(
                                imageVector = if (node.enabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (node.enabled) "غیرفعال کردن بخش" else "فعال کردن بخش",
                                tint = if (node.enabled) SuccessGreen else ErrorRed
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row {
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val prev = orderedNodes[idx - 1]
                                        val next = state.draftNodes.map {
                                            when (it.id) {
                                                node.id -> it.copy(sortOrder = (prev.sortOrder - 1).coerceAtLeast(0))
                                                prev.id -> it.copy(sortOrder = node.sortOrder + 1)
                                                else -> it
                                            }
                                        }
                                        onSaveDraft(next, state.featureFlags)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "بالاتر", tint = ClassicalNavy, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < orderedNodes.lastIndex) {
                                        val nextItem = orderedNodes[idx + 1]
                                        val next = state.draftNodes.map {
                                            when (it.id) {
                                                node.id -> it.copy(sortOrder = nextItem.sortOrder + 1)
                                                nextItem.id -> it.copy(sortOrder = (node.sortOrder - 1).coerceAtLeast(0))
                                                else -> it
                                            }
                                        }
                                        onSaveDraft(next, state.featureFlags)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "پایین‌تر", tint = ClassicalNavy, modifier = Modifier.size(18.dp))
                            }
                        }
                        Row {
                            IconButton(onClick = { onOpenCreate(node.id) }) {
                                Icon(Icons.Default.SubdirectoryArrowLeft, contentDescription = "افزودن زیرمجموعه", tint = TraditionalJade, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                uiState.isCreatingNew = false
                                uiState.editingNode = node
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش بخش", tint = DarkBrown, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteNode(node.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف بخش", tint = ErrorRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAppStructureDialogs(
    uiState: AdminAppStructureUiState,
    state: AdminAppStructureState?,
    onUpsertNode: (AppStructureNode) -> Unit,
    onPublish: (note: String) -> Unit,
    onRollback: (version: Int) -> Unit
) {
    uiState.editingNode?.let { initial ->
        var id by remember(initial.id) { mutableStateOf(initial.id) }
        var title by remember(initial.id) { mutableStateOf(initial.title) }
        var subtitle by remember(initial.id) { mutableStateOf(initial.subtitle) }
        var description by remember(initial.id) { mutableStateOf(initial.description) }
        var parentId by remember(initial.id) { mutableStateOf(initial.parentId) }
        var placement by remember(initial.id) { mutableStateOf(initial.placement) }
        var targetType by remember(initial.id) { mutableStateOf(initial.targetType) }
        var targetRoute by remember(initial.id) { mutableStateOf(initial.targetRoute) }
        var iconKey by remember(initial.id) { mutableStateOf(initial.iconKey) }
        var imageUrl by remember(initial.id) { mutableStateOf(initial.imageUrl) }
        var enabled by remember(initial.id) { mutableStateOf(initial.enabled) }
        var selectedRoles by remember(initial.id) { mutableStateOf(initial.visibleToRoles.toSet()) }

        AlertDialog(
            onDismissRequest = { uiState.editingNode = null },
            title = { MokText(if (uiState.isCreatingNew) "افزودن بخش جدید" else "ویرایش بخش ساختار") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = id,
                        onValueChange = { if (uiState.isCreatingNew) id = it },
                        enabled = uiState.isCreatingNew,
                        label = { MokText("شناسه پایدار (انگلیسی)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("structure_node_id_input")
                    )
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان بخش") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("structure_node_title_input"))
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { MokText("زیرعنوان (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات / متن صفحه پویا") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = parentId, onValueChange = { parentId = it }, label = { MokText("شناسه والد (خالی = سطح اصلی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    MokText("محل نمایش:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppStructureDefaults.allowedPlacements.forEach { (key, label) ->
                            FilterChip(selected = placement == key, onClick = { placement = key }, label = { MokText(label) })
                        }
                    }
                    MokText("نوع مقصد:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppStructureDefaults.allowedTargetTypes.forEach { (key, label) ->
                            FilterChip(selected = targetType == key, onClick = { targetType = key }, label = { MokText(label) })
                        }
                    }
                    OutlinedTextField(value = targetRoute, onValueChange = { targetRoute = it }, label = { MokText("مسیر داخلی یا نشانی HTTPS") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = iconKey, onValueChange = { iconKey = it }, label = { MokText("کلید آیکون (مثلاً star, event, hub)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { MokText("نشانی تصویر/بنر (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    MokText("سطح دسترسی:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppStructureDefaults.allowedRoles.forEach { (roleKey, label) ->
                            val isSelected = roleKey in selectedRoles
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedRoles = if (isSelected && selectedRoles.size > 1) selectedRoles - roleKey else selectedRoles + roleKey
                                },
                                label = { MokText(label) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        MokText("فعال و قابل نمایش")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onUpsertNode(
                                initial.copy(
                                    id = id.trim().ifBlank { "node_${System.currentTimeMillis()}" },
                                    title = title.trim(),
                                    subtitle = subtitle.trim(),
                                    description = description.trim(),
                                    parentId = parentId.trim(),
                                    placement = placement,
                                    targetType = targetType,
                                    targetRoute = targetRoute.trim(),
                                    iconKey = iconKey.trim().lowercase().ifBlank { "folder" },
                                    imageUrl = imageUrl.trim(),
                                    enabled = enabled,
                                    visibleToRoles = selectedRoles.toList().ifEmpty { listOf("ALL") }
                                )
                            )
                            uiState.editingNode = null
                        }
                    },
                    modifier = Modifier.testTag("structure_node_save_btn")
                ) { MokText("ذخیره در پیش‌نویس") }
            },
            dismissButton = {
                TextButton(onClick = { uiState.editingNode = null }) { MokText("انصراف") }
            }
        )
    }

    if (uiState.showPublishDialog) {
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { uiState.showPublishDialog = false },
            title = { MokText("انتشار نسخه جدید ساختار برنامه") },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText("با انتشار، تغییرات بدون نیاز به APK جدید برای تمام کاربران ارسال می‌شود.")
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { MokText("توضیح نسخه (اختیاری)") }, modifier = Modifier.fillMaxWidth())
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPublish(note)
                        uiState.showPublishDialog = false
                    },
                    modifier = Modifier.testTag("structure_confirm_publish_btn")
                ) { MokText("انتشار نهایی") }
            },
            dismissButton = {
                TextButton(onClick = { uiState.showPublishDialog = false }) { MokText("انصراف") }
            }
        )
    }

    if (uiState.showPreviewDialog && state != null) {
        AlertDialog(
            onDismissRequest = { uiState.showPreviewDialog = false },
            title = { MokText("پیش‌نمایش پیش‌نویس (${state.draftNodes.count { it.enabled }} بخش فعال)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.draftNodes.filter { it.enabled }.sortedBy { it.sortOrder }.forEach { n ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = if (n.parentId.isNotBlank()) 16.dp else 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppStructureDefaults.resolveIcon(n.iconKey), contentDescription = null, modifier = Modifier.size(16.dp), tint = DeepGold)
                            MokText("${n.title} (${n.placement})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { uiState.showPreviewDialog = false }) { MokText("بستن") } }
        )
    }

    if (uiState.showHistoryDialog && state != null) {
        AlertDialog(
            onDismissRequest = { uiState.showHistoryDialog = false },
            title = { MokText("تاریخچه نسخه‌ها و بازگشت (Rollback)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.history.isEmpty()) {
                        MokText("هنوز نسخه قبلی ثبت نشده است.")
                    } else {
                        state.history.forEach { rev ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = WarmWhite,
                                border = BorderStroke(1.dp, GoldHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        MokText("نسخه ${rev.version} (${rev.nodeCount} بخش)", fontWeight = FontWeight.Normal, style = MaterialTheme.typography.bodySmall)
                                        if (rev.note.isNotBlank()) MokText(rev.note, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    TextButton(onClick = {
                                        onRollback(rev.version)
                                        uiState.showHistoryDialog = false
                                    }) { MokText("بازگشت") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { uiState.showHistoryDialog = false }) { MokText("بستن") } }
        )
    }
}
