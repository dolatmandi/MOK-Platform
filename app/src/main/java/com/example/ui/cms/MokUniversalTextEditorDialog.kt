package com.example.ui.cms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun MokUniversalTextEditorDialog(
    target: MokCmsEditableTarget,
    currentConfig: MokCmsConfig,
    onSave: (MokCmsConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val fieldDrafts = remember(target.componentId, target.fields, currentConfig) {
        mutableStateMapOf<String, String>().apply {
            target.fields.forEach { field ->
                put(field.textKey, currentConfig.resolveText(field.textKey, field.defaultText))
            }
        }
    }
    var draftHidden by remember(target.componentId, currentConfig) {
        mutableStateOf(!target.isProtected && currentConfig.isHidden(target.componentId))
    }
    var showPreview by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = DeepGold)
                Column {
                    Text(
                        text = "ویرایشگر هوشمند متن MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
                        text = target.titleFa,
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepGold,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LuxuryBlack.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "شناسه جزء: ${target.componentId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown.copy(alpha = 0.78f)
                        )
                        if (target.isProtected) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = DeepGold, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "جزء سیستمی محافظت‌شده (متن قابل ویرایش است؛ مخفی‌سازی غیرمجاز)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        } else if (target.supportsVisibility) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (draftHidden) "وضعیت: مخفی از کاربران عادی" else "وضعیت: نمایش عمومی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (draftHidden) ErrorRed else TraditionalJade,
                                    fontWeight = FontWeight.Normal
                                )
                                OutlinedButton(
                                    onClick = { draftHidden = !draftHidden },
                                    border = BorderStroke(1.dp, if (draftHidden) ErrorRed else GoldAccent),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cms_editor_visibility_btn")
                                ) {
                                    Icon(
                                        imageVector = if (draftHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (draftHidden) "نمایان کردن" else "مخفی کردن",
                                        tint = if (draftHidden) ErrorRed else DarkBrown,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (draftHidden) "بازگردانی نمایش" else "مخفی از کاربران",
                                        color = if (draftHidden) ErrorRed else DarkBrown
                                    )
                                }
                            }
                        }
                    }
                }

                target.fields.forEachIndexed { idx, field ->
                    val currentVal = fieldDrafts[field.textKey] ?: field.defaultText
                    val isCustomized = currentVal.trim() != field.defaultText.trim()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${field.role.editorActionLabelFa} • ${field.labelFa}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            if (isCustomized) {
                                TextButton(
                                    onClick = { fieldDrafts[field.textKey] = field.defaultText },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cms_editor_restore_field_${field.textKey}")
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("پیش‌فرض", color = DeepGold)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = currentVal,
                            onValueChange = { fieldDrafts[field.textKey] = it },
                            label = { Text(field.role.titleFa) },
                            placeholder = { Text(field.defaultText) },
                            minLines = if (field.multiline) 3 else 1,
                            maxLines = if (field.multiline) 6 else 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(if (idx == 0) "cms_editor_primary_input" else "cms_editor_input_${field.textKey}")
                        )
                        Text(
                            text = "کلید: ${field.textKey} | پیش‌فرض: ${field.defaultText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown.copy(alpha = 0.62f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showPreview = !showPreview },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cms_editor_preview_btn")
                    ) {
                        Icon(Icons.Default.Preview, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showPreview) "بستن پیش‌نمایش" else "پیش‌نمایش تغییرات", color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            target.fields.forEach { f -> fieldDrafts[f.textKey] = f.defaultText }
                            draftHidden = false
                        },
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cms_editor_restore_btn")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("بازگردانی پیش‌فرض", color = ErrorRed)
                    }
                }

                if (showPreview) {
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.4f))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.5.dp, GoldAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cms_editor_preview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "پیش‌نمایش زنده (${if (draftHidden) "مخفی برای کاربران عادی" else "نمایان برای همه"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (draftHidden) ErrorRed else TraditionalJade,
                                fontWeight = FontWeight.Normal
                            )
                            target.fields.forEach { field ->
                                val previewVal = (fieldDrafts[field.textKey] ?: field.defaultText)
                                    .ifBlank { field.defaultText }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LuxuryBlack.copy(alpha = 0.04f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(8.dp)) {
                                        Text(
                                            text = field.role.titleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold
                                        )
                                        Text(
                                            text = previewVal,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            fontWeight = if (field.role == MokCmsTextRole.TITLE || field.role == MokCmsTextRole.BUTTON_LABEL) FontWeight.Normal else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val textUpdates = buildMap<String, String?> {
                        target.fields.forEach { field ->
                            val entered = (fieldDrafts[field.textKey] ?: "").trimEnd()
                            if (entered.isBlank() || entered == field.defaultText.trimEnd()) {
                                put(field.textKey, null)
                            } else {
                                put(field.textKey, entered)
                            }
                        }
                    }
                    var updated = currentConfig.withTextOverrides(textUpdates)
                    if (!target.isProtected && target.supportsVisibility) {
                        updated = updated.withVisibility(target.componentId, hidden = draftHidden)
                    }
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuxuryBlack, contentColor = GoldLight),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cms_editor_save_btn")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ذخیره تغییرات", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cms_editor_cancel_btn")
            ) {
                Text("انصراف", color = TextPrimary)
            }
        }
    )
}
