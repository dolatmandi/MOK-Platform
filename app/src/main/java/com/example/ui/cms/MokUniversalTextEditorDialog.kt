package com.example.ui.cms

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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Unified edge-to-edge safe inline & central CMS element editor dialog.
 * Supports:
 * - Hierarchical scope metadata (module_id / section_id / subsection_id / screen_id / element_id / element_type)
 * - Edit text / title / description / labels
 * - Hide / Show element (never deletes data; protected components cannot be hidden)
 * - Per-field & full restore to app default
 * - Live preview
 * - Audit log viewer (when server callback provided)
 * - Duplicate-submit guard & error display
 */
@Composable
fun MokUniversalTextEditorDialog(
    target: MokCmsEditableTarget,
    currentConfig: MokCmsConfig,
    onSave: (MokCmsConfig) -> Unit,
    onDismiss: () -> Unit,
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
    // Key drafts on target identity and locale (NOT currentConfig) so background GET syncs
    // never overwrite unsaved text while the admin is actively typing.
    val fieldDrafts = remember(target.componentId, target.fields, currentConfig.locale) {
        mutableStateMapOf<String, String>().apply {
            target.fields.forEach { field ->
                put(field.textKey, resolveCmsDisplayText(currentConfig, field.textKey, field.defaultText))
            }
        }
    }
    var explicitRestoreKeys by remember(target.componentId, target.fields, currentConfig.locale) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var draftHidden by remember(target.componentId, currentConfig.locale) {
        mutableStateOf(!target.isProtected && currentConfig.isHidden(target.componentId))
    }
    var showPreview by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showAuditPanel by remember { mutableStateOf(false) }
    var isLoadingAudit by remember { mutableStateOf(false) }
    var auditEntries by remember { mutableStateOf<List<MokCmsAuditLogEntry>>(emptyList()) }
    var auditError by remember { mutableStateOf<String?>(null) }

    val primaryMeta = remember(target, currentConfig) {
        val firstKey = target.fields.firstOrNull()?.textKey
        val textMeta = firstKey?.let { currentConfig.textMetadata[it] }
        val visMeta = currentConfig.visibilityOverrides[target.componentId]
        val actor = textMeta?.updatedBy?.ifBlank { null }
            ?: visMeta?.updatedBy?.ifBlank { null }
            ?: currentConfig.updatedBy.ifBlank { "" }
        val stamp = maxOf(textMeta?.updatedAtEpochMs ?: 0L, visMeta?.updatedAtEpochMs ?: 0L, currentConfig.updatedAtEpochMs)
        actor to stamp
    }

    val formattedTime = remember(primaryMeta.second) {
        if (primaryMeta.second > 0L) {
            runCatching {
                SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(primaryMeta.second))
            }.getOrDefault("")
        } else ""
    }

    val hasAnyOverride = remember(target, currentConfig, fieldDrafts.toMap(), draftHidden) {
        target.fields.any { spec ->
            val draft = fieldDrafts[spec.textKey].orEmpty()
            draft.trimEnd() != spec.defaultText.trimEnd() || currentConfig.textOverrides.containsKey(spec.textKey)
        } || (!target.isProtected && (draftHidden || currentConfig.isHidden(target.componentId)))
    }

    MokSafeFormDialog(
        title = "ویرایش محتوا: ${target.titleFa}",
        headerColor = LuxuryBlack,
        onDismiss = onDismiss,
        dismissEnabled = !isSubmitting,
        dialogTestTag = "mok_cms_universal_editor_dialog",
        bodyTestTag = "mok_cms_universal_editor_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره تغییرات",
                accentColor = ClassicalNavy,
                isSubmitting = isSubmitting,
                onCancel = onDismiss,
                onSubmit = {
                    if (isSubmitting) return@MokFormActionFooter
                    errorMessage = null
                    val valuesMap = target.fields.associate { spec ->
                        spec.textKey to (fieldDrafts[spec.textKey] ?: spec.defaultText)
                    }
                    if (onSaveElementServerWithRestore != null) {
                        isSubmitting = true
                        onSaveElementServerWithRestore(
                            target,
                            valuesMap,
                            if (target.isProtected || !target.supportsVisibility) null else draftHidden,
                            false,
                            explicitRestoreKeys
                        ) { res ->
                            isSubmitting = false
                            res.fold(
                                onSuccess = { onDismiss() },
                                onFailure = { err ->
                                    errorMessage = err.localizedMessage ?: "ذخیره تغییرات با خطا مواجه شد."
                                }
                            )
                        }
                    } else if (onSaveElementServer != null) {
                        isSubmitting = true
                        onSaveElementServer(
                            target,
                            valuesMap,
                            if (target.isProtected || !target.supportsVisibility) null else draftHidden,
                            false
                        ) { res ->
                            isSubmitting = false
                            res.fold(
                                onSuccess = { onDismiss() },
                                onFailure = { err ->
                                    errorMessage = err.localizedMessage ?: "ذخیره تغییرات با خطا مواجه شد."
                                }
                            )
                        }
                    } else {
                        var next = currentConfig
                        target.fields.forEach { field ->
                            val draft = fieldDrafts[field.textKey] ?: field.defaultText
                            val shouldRestore = field.textKey in explicitRestoreKeys ||
                                (field.defaultText.isNotEmpty() && draft.trimEnd() == field.defaultText.trimEnd())
                            next = if (shouldRestore) {
                                next.restoreTextKey(field.textKey)
                            } else {
                                next.withTextOverride(field.textKey, draft)
                            }
                        }
                        if (!target.isProtected && target.supportsVisibility) {
                            next = next.withVisibility(target.componentId, hidden = draftHidden)
                        }
                        onSave(next)
                    }
                },
                cancelTestTag = "cms_editor_cancel_btn",
                submitTestTag = "cms_editor_save_btn"
            )
        }
    ) {
        // Scope & metadata card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = LuxuryBlack.copy(alpha = 0.05f),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مسیر: ${target.scope.pathLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClassicalNavy,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            target.isProtected -> DeepGold.copy(alpha = 0.16f)
                            draftHidden -> ErrorRed.copy(alpha = 0.14f)
                            else -> TraditionalJade.copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = when {
                                target.isProtected -> "محافظت‌شده"
                                draftHidden -> "مخفی"
                                else -> "نمایان"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                target.isProtected -> DeepGold
                                draftHidden -> ErrorRed
                                else -> TraditionalJade
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "شناسه: ${target.componentId} • نوع: ${target.scope.elementType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )
                if (primaryMeta.first.isNotBlank() || formattedTime.isNotBlank()) {
                    Text(
                        text = "آخرین تغییر: ${primaryMeta.first.ifBlank { "مدیر" }}${if (formattedTime.isNotBlank()) " • $formattedTime" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBrown.copy(alpha = 0.72f)
                    )
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ErrorRed.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cms_editor_error_banner")
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRed,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Visibility control row (non-destructive hide/show)
        if (target.supportsVisibility || target.isProtected) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (draftHidden) ErrorRed.copy(alpha = 0.08f) else TraditionalJade.copy(alpha = 0.08f),
                border = BorderStroke(
                    1.dp,
                    when {
                        target.isProtected -> GoldAccent.copy(alpha = 0.5f)
                        draftHidden -> ErrorRed.copy(alpha = 0.45f)
                        else -> TraditionalJade.copy(alpha = 0.4f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when {
                                target.isProtected -> Icons.Default.Lock
                                draftHidden -> Icons.Default.VisibilityOff
                                else -> Icons.Default.Visibility
                            },
                            contentDescription = null,
                            tint = when {
                                target.isProtected -> DeepGold
                                draftHidden -> ErrorRed
                                else -> TraditionalJade
                            }
                        )
                        Column {
                            Text(
                                text = when {
                                    target.isProtected -> "جزء سیستمی محافظت‌شده"
                                    draftHidden -> "مخفی از کاربران عادی"
                                    else -> "نمایان برای همه کاربران"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = if (target.isProtected) {
                                    "برای حفظ امنیت و ناوبری برنامه قابل مخفی‌سازی نیست."
                                } else {
                                    "با مخفی‌سازی، هیچ داده‌ای حذف نمی‌شود."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.72f)
                            )
                        }
                    }
                    if (!target.isProtected) {
                        OutlinedButton(
                            onClick = { draftHidden = !draftHidden },
                            border = BorderStroke(1.dp, if (draftHidden) TraditionalJade else ErrorRed),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cms_editor_visibility_toggle")
                        ) {
                            Text(
                                text = if (draftHidden) "نمایان کن" else "مخفی کن",
                                color = if (draftHidden) TraditionalJade else ErrorRed
                            )
                        }
                    }
                }
            }
        }

        // Editable text fields
        target.fields.forEach { field ->
            val currentVal = fieldDrafts[field.textKey].orEmpty()
            val isModified = currentVal.trimEnd() != field.defaultText.trimEnd()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = field.labelFa,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    if (isModified || currentConfig.hasTextOverride(field.textKey)) {
                        TextButton(
                            onClick = {
                                fieldDrafts[field.textKey] = field.defaultText
                                explicitRestoreKeys = explicitRestoreKeys + field.textKey
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cms_editor_reset_${field.textKey}")
                        ) {
                            Icon(
                                Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = DeepGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("پیش‌فرض", color = DeepGold)
                        }
                    }
                }
                OutlinedTextField(
                    value = currentVal,
                    onValueChange = {
                        fieldDrafts[field.textKey] = it
                        if (field.textKey in explicitRestoreKeys) {
                            explicitRestoreKeys = explicitRestoreKeys - field.textKey
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cms_editor_field_${field.textKey}"),
                    minLines = if (field.multiline || currentVal.length > 80 || currentVal.contains('\n')) 5 else 2,
                    maxLines = 14,
                    label = { Text(field.textKey, style = MaterialTheme.typography.labelSmall) }
                )
                Text(
                    text = "پیش‌فرض برنامه: ${field.defaultText.take(120)}${if (field.defaultText.length > 120) "…" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown.copy(alpha = 0.65f)
                )
            }
        }

        // Utility actions row: preview + restore all + audit log
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showPreview = !showPreview },
                border = BorderStroke(1.dp, GoldAccent),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("cms_editor_preview_toggle")
            ) {
                Icon(Icons.Default.Preview, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (showPreview) "بستن پیش‌نمایش" else "پیش‌نمایش", color = TextPrimary)
            }
            if (onLoadAuditLogs != null) {
                OutlinedButton(
                    onClick = {
                        val opening = !showAuditPanel
                        showAuditPanel = opening
                        if (opening && auditEntries.isEmpty() && !isLoadingAudit) {
                            isLoadingAudit = true
                            auditError = null
                            onLoadAuditLogs(target.componentId, target.scope.sectionId) { res ->
                                isLoadingAudit = false
                                res.fold(
                                    onSuccess = { auditEntries = it },
                                    onFailure = { auditError = it.localizedMessage ?: "خطا در دریافت تاریخچه" }
                                )
                            }
                        }
                    },
                    border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cms_editor_audit_toggle")
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = ClassicalNavy, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تاریخچه", color = ClassicalNavy)
                }
            }
        }

        if (hasAnyOverride) {
            if (onRollbackText != null && target.fields.size == 1) {
                val primaryKey = target.fields.first().textKey
                OutlinedButton(
                    onClick = {
                        if (isSubmitting) return@OutlinedButton
                        errorMessage = null
                        isSubmitting = true
                        onRollbackText(primaryKey) { res ->
                            isSubmitting = false
                            res.fold(
                                onSuccess = { onDismiss() },
                                onFailure = { err ->
                                    errorMessage = err.localizedMessage ?: "نسخه قبلی برای این متن یافت نشد."
                                }
                            )
                        }
                    },
                    enabled = !isSubmitting,
                    border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ClassicalNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cms_editor_rollback_btn")
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("بازگردانی به نسخه قبلی")
                }
            }
            OutlinedButton(
                onClick = {
                    if (isSubmitting) return@OutlinedButton
                    errorMessage = null
                    if (onSaveElementServerWithRestore != null) {
                        isSubmitting = true
                        onSaveElementServerWithRestore(
                            target,
                            emptyMap(),
                            if (target.isProtected) null else false,
                            true,
                            target.fields.mapTo(mutableSetOf()) { it.textKey }
                        ) { res ->
                            isSubmitting = false
                            res.fold(
                                onSuccess = { onDismiss() },
                                onFailure = { err ->
                                    errorMessage = err.localizedMessage ?: "خطا در بازگردانی پیش‌فرض."
                                }
                            )
                        }
                    } else if (onSaveElementServer != null) {
                        isSubmitting = true
                        onSaveElementServer(
                            target,
                            emptyMap(),
                            if (target.isProtected) null else false,
                            true
                        ) { res ->
                            isSubmitting = false
                            res.fold(
                                onSuccess = { onDismiss() },
                                onFailure = { err ->
                                    errorMessage = err.localizedMessage ?: "خطا در بازگردانی پیش‌فرض."
                                }
                            )
                        }
                    } else {
                        target.fields.forEach { field ->
                            fieldDrafts[field.textKey] = field.defaultText
                        }
                        explicitRestoreKeys = target.fields.mapTo(mutableSetOf()) { it.textKey }
                        draftHidden = false
                    }
                },
                enabled = !isSubmitting,
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("cms_editor_restore_all_btn")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("بازگردانی این جزء به متن و وضعیت پیش‌فرض")
            }
        }

        if (showPreview) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.dp, GoldLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (draftHidden) "پیش‌نمایش: مخفی از کاربران عادی" else "پیش‌نمایش زنده محتوا",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (draftHidden) ErrorRed else GoldLight
                    )
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                    target.fields.forEach { field ->
                        val previewText = when {
                            field.textKey in explicitRestoreKeys -> field.defaultText
                            fieldDrafts.containsKey(field.textKey) -> fieldDrafts[field.textKey].orEmpty()
                            else -> field.defaultText
                        }
                        Text(
                            text = previewText,
                            style = when (field.role) {
                                MokCmsTextRole.TITLE -> MaterialTheme.typography.titleMedium
                                MokCmsTextRole.SUBTITLE -> MaterialTheme.typography.titleSmall
                                MokCmsTextRole.DESCRIPTION -> MaterialTheme.typography.bodyMedium
                                else -> MaterialTheme.typography.labelLarge
                            },
                            color = WarmWhite
                        )
                    }
                }
            }
        }

        if (showAuditPanel) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "تاریخچه تغییرات این جزء",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClassicalNavy
                    )
                    when {
                        isLoadingAudit -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("در حال بارگذاری تاریخچه...", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        !auditError.isNullOrBlank() -> {
                            Text(auditError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                        }
                        auditEntries.isEmpty() -> {
                            Text("تغییر ثبت‌شده‌ای برای این جزء وجود ندارد.", style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.7f))
                        }
                        else -> {
                            auditEntries.take(8).forEach { entry ->
                                HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                                Text(
                                    text = "${entry.actorDisplayName.ifBlank { entry.actorUsername }} • ${entry.action} • ${entry.createdAt.take(16).replace("T", " ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClassicalNavy
                                )
                                if (entry.newValue != null || entry.previousValue != null) {
                                    Text(
                                        text = "قبلی: ${entry.previousValue ?: "پیش‌فرض"} ← جدید: ${entry.newValue ?: "پیش‌فرض"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown.copy(alpha = 0.8f)
                                    )
                                }
                                if (entry.newVisibility != null) {
                                    Text(
                                        text = "نمایش: ${entry.previousVisibility ?: "VISIBLE"} ← ${entry.newVisibility}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
