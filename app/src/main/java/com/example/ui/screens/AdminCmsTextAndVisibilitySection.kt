package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.cms.LocalMokCmsAdminEditor
import com.example.ui.cms.MokAppCmsRegistry
import com.example.ui.cms.MokCmsConfig
import com.example.ui.cms.MokCmsEditableTarget
import com.example.ui.cms.MokCmsHiddenStatusPill
import com.example.ui.cms.MokCmsTextEntry
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokCmsVisibilityEntry
import com.example.ui.cms.MokUniversalTextEditorDialog
import com.example.ui.cms.buildSingleTextTarget
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

import com.example.ui.cms.MokCmsAuditLogEntry

enum class CmsStudioAuditTab(val key: String, val labelFa: String) {
    ALL_TEXTS("ALL_TEXTS", "همه متن‌ها"),
    TITLES_DESC("TITLES_DESC", "عنوان و توضیحات"),
    VISIBILITY("VISIBILITY", "کنترل نمایش (چشم)"),
    HIDDEN("HIDDEN", "عناصر مخفی‌شده"),
    PROTECTED("PROTECTED", "اجزای سیستمی محافظت‌شده"),
    AUDIT_LOG("AUDIT_LOG", "تاریخچه تغییرات")
}

@Stable
class AdminCmsStudioState {
    var activeTab by mutableStateOf(CmsStudioAuditTab.ALL_TEXTS)
    var searchQuery by mutableStateOf("")
    var selectedCategoryId by mutableStateOf("ALL")
    var editingTarget by mutableStateOf<MokCmsEditableTarget?>(null)
    var confirmResetAll by mutableStateOf(false)
    var auditLogs by mutableStateOf<List<MokCmsAuditLogEntry>>(emptyList())
    var auditLoading by mutableStateOf(false)
    var auditError by mutableStateOf<String?>(null)
}

@Composable
fun rememberAdminCmsStudioState(): AdminCmsStudioState = remember { AdminCmsStudioState() }

fun LazyListScope.adminCmsTextAndVisibilitySection(
    state: AdminCmsStudioState,
    config: MokCmsConfig,
    onSaveConfig: (MokCmsConfig) -> Unit,
    onToggleVisibility: (componentId: String, titleFa: String) -> Unit,
    onResetAll: () -> Unit,
    onRefreshAuditLogs: (() -> Unit)? = null
) {
    item(key = "cms_studio_header") {
        val editor = LocalMokCmsAdminEditor.current
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(18.dp),
            cardId = "admin_cms_studio_header",
            modifier = Modifier.testTag("cms_studio_header_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        MokText(
                            text = "مدیریت هوشمند متن‌ها و نمایش اجزا (CMS)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "${MokAppCmsRegistry.textEntries.size} کلید متن • ${MokAppCmsRegistry.visibilityEntries.size} جزء تحت کنترل چشم • ${MokAppCmsRegistry.protectedEntries().size} جزء سیستمی محافظت‌شده",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CmsSummaryPill(
                        label = "متن‌های ویرایش‌شده: ${config.customizedTextCount}",
                        tint = ClassicalNavy,
                        modifier = Modifier.weight(1f)
                    )
                    CmsSummaryPill(
                        label = "مخفی‌شده (چشم): ${config.hiddenComponentCount}",
                        tint = if (config.hiddenComponentCount > 0) ErrorRed else TraditionalJade,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            MokText(
                                text = "نمایش آیکون مداد و چشم روی صفحات واقعی",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "با فعال‌سازی، روی کارت‌ها و بخش‌های برنامه آیکون مداد و چشم ظاهر می‌شود.",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.72f)
                            )
                        }
                        Switch(
                            checked = editor.inlineEditMode,
                            onCheckedChange = { editor.onToggleInlineEditMode() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = GoldLight,
                                checkedTrackColor = LuxuryBlack
                            ),
                            modifier = Modifier.testTag("cms_inline_edit_switch")
                        )
                    }
                }

                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { state.searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DeepGold) },
                    label = { MokText("جستجو در کلیدها، متن‌ها یا شناسه بخش‌ها...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cms_studio_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CmsStudioAuditTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab
                        val countLabel = when (tab) {
                            CmsStudioAuditTab.ALL_TEXTS -> MokAppCmsRegistry.textEntries.size
                            CmsStudioAuditTab.TITLES_DESC -> MokAppCmsRegistry.titleAndDescriptionEntries().size
                            CmsStudioAuditTab.VISIBILITY -> MokAppCmsRegistry.visibilityEntries.count { !it.isProtected }
                            CmsStudioAuditTab.HIDDEN -> config.hiddenComponentCount
                            CmsStudioAuditTab.PROTECTED -> MokAppCmsRegistry.protectedEntries().size
                            CmsStudioAuditTab.AUDIT_LOG -> state.auditLogs.size
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                state.activeTab = tab
                                if (tab == CmsStudioAuditTab.AUDIT_LOG) {
                                    onRefreshAuditLogs?.invoke()
                                }
                            },
                            label = {
                                MokText(
                                    text = "${tab.labelFa} ($countLabel)",
                                    fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LuxuryBlack,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cms_studio_tab_${tab.key}")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = state.selectedCategoryId == "ALL",
                        onClick = { state.selectedCategoryId = "ALL" },
                        label = { MokText("همه بخش‌ها") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    MokAppCmsRegistry.categories.forEach { cat ->
                        FilterChip(
                            selected = state.selectedCategoryId == cat.id,
                            onClick = { state.selectedCategoryId = cat.id },
                            label = { MokText(cat.titleFa) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (config.hasAnyCustomization) {
                    OutlinedButton(
                        onClick = { state.confirmResetAll = true },
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("cms_studio_reset_all_btn")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        MokText("بازگردانی کامل تمام متن‌ها و نمایش اجزا به پیش‌فرض MOK", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }

    val query = state.searchQuery.trim().lowercase()
    val categoryFilter = state.selectedCategoryId

    when (state.activeTab) {
        CmsStudioAuditTab.ALL_TEXTS, CmsStudioAuditTab.TITLES_DESC -> {
            val baseList = if (state.activeTab == CmsStudioAuditTab.TITLES_DESC) {
                MokAppCmsRegistry.titleAndDescriptionEntries()
            } else {
                MokAppCmsRegistry.textEntries
            }
            val filtered = baseList.filter { entry ->
                val catOk = categoryFilter == "ALL" || entry.categoryId == categoryFilter
                val resolved = config.resolveText(entry.textKey, entry.defaultText).lowercase()
                val queryOk = query.isEmpty() ||
                    entry.titleFa.lowercase().contains(query) ||
                    entry.textKey.lowercase().contains(query) ||
                    entry.componentId.lowercase().contains(query) ||
                    entry.defaultText.lowercase().contains(query) ||
                    resolved.contains(query)
                catOk && queryOk
            }
            if (filtered.isEmpty()) {
                item(key = "cms_empty_texts") {
                    CmsEmptyCard("متنی مطابق جستجوی شما یافت نشد.")
                }
            } else {
                items(filtered, key = { "cms_txt_${it.textKey}" }) { entry ->
                    CmsTextRegistryRow(
                        entry = entry,
                        config = config,
                        onOpenEditor = { state.editingTarget = buildSingleTextTarget(entry) },
                        onOpenComponentEditor = {
                            state.editingTarget = MokAppCmsRegistry.editableTargetForComponent(entry.componentId)
                                ?: buildSingleTextTarget(entry)
                        },
                        onRestoreSingle = {
                            onSaveConfig(config.restoreTextKey(entry.textKey))
                        },
                        onToggleVisibility = {
                            if (entry.componentId !in MokCmsConfig.PROTECTED_COMPONENT_IDS) {
                                onToggleVisibility(entry.componentId, entry.titleFa)
                            }
                        }
                    )
                }
            }
        }

        CmsStudioAuditTab.VISIBILITY -> {
            val filtered = MokAppCmsRegistry.visibilityEntries.filter { entry ->
                val catOk = categoryFilter == "ALL" || entry.categoryId == categoryFilter
                val queryOk = query.isEmpty() ||
                    entry.titleFa.lowercase().contains(query) ||
                    entry.componentId.lowercase().contains(query) ||
                    entry.descriptionFa.lowercase().contains(query)
                catOk && queryOk
            }
            items(filtered, key = { "cms_vis_${it.componentId}" }) { entry ->
                CmsVisibilityRegistryRow(
                    entry = entry,
                    isHidden = config.isHidden(entry.componentId),
                    onToggleVisibility = { onToggleVisibility(entry.componentId, entry.titleFa) },
                    onEditComponentText = {
                        MokAppCmsRegistry.editableTargetForComponent(entry.componentId)?.let { target ->
                            state.editingTarget = target
                        }
                    }
                )
            }
        }

        CmsStudioAuditTab.HIDDEN -> {
            val hiddenEntries = config.visibilityOverrides.entries
                .filter { (id, v) -> !config.isProtectedComponent(id) && v.isHidden }
                .map { (id, v) ->
                    val reg = MokAppCmsRegistry.visibilityEntries.firstOrNull { it.componentId == id }
                    val title = reg?.titleFa ?: id
                    val desc = reg?.descriptionFa ?: "وضعیت: ${v.visibilityStatus.key}"
                    MokCmsVisibilityEntry(
                        componentId = id,
                        categoryId = reg?.categoryId ?: "custom",
                        titleFa = title,
                        descriptionFa = desc,
                        isProtected = false,
                        convertedFromDeleteIcon = reg?.convertedFromDeleteIcon ?: false,
                        conversionNoteFa = reg?.conversionNoteFa.orEmpty()
                    )
                }
                .filter { entry ->
                    query.isEmpty() ||
                        entry.titleFa.lowercase().contains(query) ||
                        entry.componentId.lowercase().contains(query)
                }

            if (hiddenEntries.isEmpty()) {
                item(key = "cms_no_hidden") {
                    CmsEmptyCard("در حال حاضر هیچ بخشی با آیکون چشم مخفی نشده است. تمام اجزای قابل‌نمایش برای کاربران عادی فعال هستند.")
                }
            } else {
                items(hiddenEntries, key = { "cms_hid_${it.componentId}" }) { entry ->
                    CmsVisibilityRegistryRow(
                        entry = entry,
                        isHidden = true,
                        onToggleVisibility = { onToggleVisibility(entry.componentId, entry.titleFa) },
                        onEditComponentText = {
                            MokAppCmsRegistry.editableTargetForComponent(entry.componentId)?.let { target ->
                                state.editingTarget = target
                            }
                        }
                    )
                }
            }
        }

        CmsStudioAuditTab.PROTECTED -> {
            val protectedList = MokAppCmsRegistry.protectedEntries().filter { entry ->
                query.isEmpty() ||
                    entry.titleFa.lowercase().contains(query) ||
                    entry.componentId.lowercase().contains(query)
            }
            items(protectedList, key = { "cms_prot_${it.componentId}" }) { entry ->
                CmsVisibilityRegistryRow(
                    entry = entry,
                    isHidden = false,
                    onToggleVisibility = { onToggleVisibility(entry.componentId, entry.titleFa) },
                    onEditComponentText = {
                        MokAppCmsRegistry.editableTargetForComponent(entry.componentId)?.let { target ->
                            state.editingTarget = target
                        }
                    }
                )
            }
        }

        CmsStudioAuditTab.AUDIT_LOG -> {
            item(key = "cms_audit_refresh") {
                OutlinedButton(
                    onClick = { onRefreshAuditLogs?.invoke() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cms_audit_refresh_btn")
                ) {
                    MokText(if (state.auditLoading) "در حال دریافت تاریخچه..." else "به‌روزرسانی تاریخچه تغییرات سرور")
                }
            }
            if (!state.auditError.isNullOrBlank()) {
                item(key = "cms_audit_error") {
                    CmsEmptyCard(state.auditError.orEmpty())
                }
            } else if (state.auditLogs.isEmpty()) {
                item(key = "cms_audit_empty") {
                    CmsEmptyCard(
                        if (state.auditLoading) "در حال بارگذاری گزارش تغییرات..."
                        else "هنوز تغییری در تاریخچه ثبت نشده است."
                    )
                }
            } else {
                items(state.auditLogs, key = { "cms_audit_${it.id}" }) { log ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    text = "${log.actorDisplayName.ifBlank { log.actorUsername }} (${log.actorRole})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ClassicalNavy,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = log.action,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold
                                )
                            }
                            MokText(
                                text = "مسیر: ${log.moduleId}/${log.sectionId}/${log.subsectionId} • جزء: ${log.elementId}${if (log.textKey.isNotBlank()) " • کلید: ${log.textKey}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.78f)
                            )
                            if (log.previousValue != null || log.newValue != null) {
                                MokText(
                                    text = "متن: «${log.previousValue ?: "پیش‌فرض"}» ← «${log.newValue ?: "پیش‌فرض"}»",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                            if (log.newVisibility != null) {
                                MokText(
                                    text = "نمایش: ${log.previousVisibility ?: "VISIBLE"} ← ${log.newVisibility}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (log.newVisibility == "HIDDEN") ErrorRed else TraditionalJade
                                )
                            }
                            MokText(
                                text = log.createdAt.take(19).replace("T", " "),
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCmsStudioDialogs(
    state: AdminCmsStudioState,
    config: MokCmsConfig,
    onSaveConfig: (MokCmsConfig) -> Unit,
    onResetAll: () -> Unit,
    onSaveElementServer: ((
        target: MokCmsEditableTarget,
        fieldValues: Map<String, String>,
        isHidden: Boolean?,
        restoreAll: Boolean,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit)? = null,
    onLoadAuditLogs: ((
        elementId: String,
        sectionId: String,
        onResult: (Result<List<MokCmsAuditLogEntry>>) -> Unit
    ) -> Unit)? = null,
    onRollbackText: ((
        contentKey: String,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit)? = null,
    onSaveElementServerWithRestore: ((
        target: MokCmsEditableTarget,
        fieldValues: Map<String, String>,
        isHidden: Boolean?,
        restoreAll: Boolean,
        explicitRestoreKeys: Set<String>,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit)? = null
) {
    state.editingTarget?.let { target ->
        MokUniversalTextEditorDialog(
            target = target,
            currentConfig = config,
            onSave = { updated ->
                onSaveConfig(updated)
                state.editingTarget = null
            },
            onDismiss = { state.editingTarget = null },
            onSaveElementServer = onSaveElementServer,
            onLoadAuditLogs = onLoadAuditLogs,
            onRollbackText = onRollbackText,
            onSaveElementServerWithRestore = onSaveElementServerWithRestore
        )
    }

    if (state.confirmResetAll) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { state.confirmResetAll = false },
            containerColor = WarmWhite,
            title = {
                MokText(
                    text = "بازگردانی پیش‌فرض CMS",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                MokText(
                    text = "آیا تمام متن‌های ویرایش‌شده و وضعیت چشم (مخفی/نمایش) به حالت پیش‌فرض اولیه MOK بازگردانده شوند؟",
                    color = TextPrimary
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        onResetAll()
                        state.confirmResetAll = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cms_studio_reset_confirm_btn")
                ) {
                    MokText("بازگردانی کامل", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { state.confirmResetAll = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    MokText("انصراف", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun CmsSummaryPill(
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        MokText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun CmsTextRegistryRow(
    entry: MokCmsTextEntry,
    config: MokCmsConfig,
    onOpenEditor: () -> Unit,
    onOpenComponentEditor: () -> Unit,
    onRestoreSingle: () -> Unit,
    onToggleVisibility: () -> Unit
) {
    val resolved = config.resolveText(entry.textKey, entry.defaultText)
    val isCustomized = config.hasTextOverride(entry.textKey)
    val meta = config.metaForText(entry.textKey)
    val isProtected = config.isProtectedComponent(entry.componentId)
    val isHidden = !isProtected && config.isHidden(entry.componentId)
    val lastUpdatedStamp = meta?.updatedAtEpochMs?.takeIf { it > 0L }
        ?: if (isCustomized) config.updatedAtEpochMs else 0L
    val lastUpdatedBy = meta?.updatedBy?.ifBlank { "" }
        ?: if (isCustomized) config.updatedBy else ""

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isHidden) 0.62f else 1f)
            .testTag("cms_text_row_${entry.textKey}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(
                        text = entry.titleFa,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "${entry.role.titleFa} • کلید: ${entry.textKey}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    if (isHidden) {
                        MokCmsHiddenStatusPill(label = "مخفی از کاربران (بدون حذف)")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isProtected) {
                        IconButton(
                            onClick = onToggleVisibility,
                            modifier = Modifier.testTag("cms_studio_eye_${entry.textKey}")
                        ) {
                            Icon(
                                imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isHidden) "نمایان کردن" else "مخفی کردن بدون حذف",
                                tint = if (isHidden) ErrorRed else TraditionalJade
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "سیستمی و غیرقابل مخفی‌سازی",
                            tint = DeepGold,
                            modifier = Modifier.padding(horizontal = 8.dp).size(18.dp)
                        )
                    }
                    if (isCustomized) {
                        IconButton(
                            onClick = onRestoreSingle,
                            modifier = Modifier.testTag("cms_studio_restore_${entry.textKey}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = "بازگردانی متن پیش‌فرض",
                                tint = ErrorRed
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenEditor,
                        modifier = Modifier.testTag("cms_studio_pencil_${entry.textKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "ویرایش «${entry.titleFa}»",
                            tint = DeepGold
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isCustomized) TraditionalJade.copy(alpha = 0.08f) else WarmWhite,
                border = BorderStroke(
                    1.dp,
                    if (isCustomized) TraditionalJade.copy(alpha = 0.45f) else GoldAccent.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(
                        text = if (isCustomized && resolved.isEmpty()) "«متن خالی (ذخیره‌شده)»" else resolved,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isCustomized) {
                        MokText(
                            text = "متن پیش‌فرض: ${entry.defaultText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (entry.descriptionFa.isNotBlank()) {
                MokText(
                    text = "محل نمایش: ${entry.descriptionFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (lastUpdatedStamp > 0L || lastUpdatedBy.isNotBlank()) {
                val datePart = if (lastUpdatedStamp > 0L) {
                    com.example.util.JalaliCalendar.formatEpochJalaliDate(lastUpdatedStamp)
                } else ""
                val actorPart = if (lastUpdatedBy.isNotBlank()) "توسط $lastUpdatedBy" else ""
                val metaLine = listOf("آخرین ویرایش:", datePart, actorPart).filter { it.isNotBlank() }.joinToString(" ")
                MokText(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = ClassicalNavy
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = "بخش: ${entry.componentId} • وضعیت: ${if (isHidden) "مخفی" else "نمایش"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown.copy(alpha = 0.65f)
                )
                if (MokAppCmsRegistry.textEntries.count { it.componentId == entry.componentId } > 1) {
                    OutlinedButton(
                        onClick = onOpenComponentEditor,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        MokText("ویرایش کل بخش", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CmsVisibilityRegistryRow(
    entry: MokCmsVisibilityEntry,
    isHidden: Boolean,
    onToggleVisibility: () -> Unit,
    onEditComponentText: () -> Unit
) {
    val hasTexts = MokAppCmsRegistry.editableTargetForComponent(entry.componentId) != null

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isHidden) 0.55f else 1f)
            .testTag("cms_vis_row_${entry.componentId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MokText(
                        text = entry.titleFa,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
                if (isHidden) {
                    MokCmsHiddenStatusPill()
                }
                MokText(
                    text = entry.descriptionFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.78f)
                )
                if (entry.convertedFromDeleteIcon && entry.conversionNoteFa.isNotBlank()) {
                    MokText(
                        text = entry.conversionNoteFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.Normal
                    )
                }
                MokText(
                    text = "شناسه: ${entry.componentId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )
            }
            if (hasTexts) {
                IconButton(
                    onClick = onEditComponentText,
                    modifier = Modifier.testTag("cms_vis_pencil_${entry.componentId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "ویرایش متن «${entry.titleFa}»",
                        tint = DeepGold
                    )
                }
            }
            if (entry.isProtected) {
                IconButton(
                    onClick = onToggleVisibility,
                    modifier = Modifier.testTag("cms_vis_lock_${entry.componentId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "محافظت‌شده سیستمی",
                        tint = DeepGold
                    )
                }
            } else {
                IconButton(
                    onClick = onToggleVisibility,
                    modifier = Modifier.testTag("cms_vis_eye_${entry.componentId}")
                ) {
                    Icon(
                        imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isHidden) "نمایان کردن «${entry.titleFa}»" else "مخفی کردن «${entry.titleFa}»",
                        tint = if (isHidden) ErrorRed else DarkBrown
                    )
                }
            }
        }
    }
}

@Composable
private fun CmsEmptyCard(message: String) {
    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
            Spacer(Modifier.size(8.dp))
            MokText(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        }
    }
}
