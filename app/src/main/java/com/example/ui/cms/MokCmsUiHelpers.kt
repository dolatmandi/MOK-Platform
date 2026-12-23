package com.example.ui.cms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.WarmWhite

@Composable
fun mokCmsText(textKey: String, defaultText: String): String =
    LocalMokCmsConfig.current.resolveText(textKey, defaultText)

@Composable
fun mokCmsComponentVisibleForCurrentUser(componentId: String): Boolean {
    val cms = LocalMokCmsConfig.current
    val editor = LocalMokCmsAdminEditor.current
    val hidden = cms.isHidden(componentId)
    return !hidden || editor.canEditCms
}

@Composable
fun MokCmsVisibilityBox(
    componentId: String,
    titleFa: String = "",
    modifier: Modifier = Modifier,
    editableTarget: MokCmsEditableTarget? = MokAppCmsRegistry.editableTargetForComponent(componentId),
    content: @Composable BoxScope.(isHiddenForUsers: Boolean) -> Unit
) {
    val cms = LocalMokCmsConfig.current
    val editor = LocalMokCmsAdminEditor.current
    val isProtected = cms.isProtectedComponent(componentId)
    val isHidden = !isProtected && cms.isHidden(componentId)

    // Non-admins must never see hidden components in the UI.
    if (isHidden && !editor.canEditCms) {
        return
    }

    val showControls = editor.canEditCms && (isHidden || editor.inlineEditMode)
    val resolvedTitle = titleFa.ifBlank {
        editableTarget?.titleFa ?: componentId
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showControls) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isHidden) ErrorRed.copy(alpha = 0.12f) else LuxuryBlack.copy(alpha = 0.06f),
                border = BorderStroke(
                    1.dp,
                    if (isHidden) ErrorRed.copy(alpha = 0.45f) else GoldAccent.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .testTag("cms_admin_bar_$componentId")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isHidden) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = "مخفی از کاربران عادی",
                                tint = ErrorRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$resolvedTitle • مخفی از کاربران عادی",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed,
                                fontWeight = FontWeight.Normal
                            )
                        } else {
                            Text(
                                text = resolvedTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (editableTarget != null) {
                            IconButton(
                                onClick = { editor.onOpenTextEditor(editableTarget) },
                                modifier = Modifier.testTag("cms_inline_pencil_$componentId")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "ویرایش متن «$resolvedTitle»",
                                    tint = DeepGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (!isProtected) {
                            IconButton(
                                onClick = { editor.onToggleVisibility(componentId, resolvedTitle) },
                                modifier = Modifier.testTag("cms_inline_eye_$componentId")
                            ) {
                                Icon(
                                    imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (isHidden) {
                                        "بازگردانی نمایش «$resolvedTitle»"
                                    } else {
                                        "مخفی کردن «$resolvedTitle»"
                                    },
                                    tint = if (isHidden) ErrorRed else DarkBrown,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "بخش سیستمی محافظت‌شده",
                                tint = DeepGold,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isHidden) 0.45f else 1f)
                .then(
                    if (isHidden) Modifier.testTag("cms_dimmed_container_$componentId") else Modifier
                )
        ) {
            content(isHidden)
        }
    }
}

@Composable
fun MokCmsEyeIconButton(
    isHidden: Boolean,
    titleFa: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    isProtected: Boolean = false,
    testTagName: String = ""
) {
    if (isProtected) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "سیستمی و غیرقابل مخفی‌سازی",
            tint = DeepGold,
            modifier = modifier
                .padding(12.dp)
                .size(20.dp)
                .then(if (testTagName.isNotBlank()) Modifier.testTag(testTagName) else Modifier)
        )
        return
    }
    IconButton(
        onClick = onToggle,
        modifier = modifier.then(if (testTagName.isNotBlank()) Modifier.testTag(testTagName) else Modifier)
    ) {
        Icon(
            imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = if (isHidden) "نمایان کردن «$titleFa»" else "مخفی کردن «$titleFa»",
            tint = if (isHidden) ErrorRed else DarkBrown
        )
    }
}

@Composable
fun MokCmsEditPencilButton(
    titleFa: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = ""
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.then(if (testTagName.isNotBlank()) Modifier.testTag(testTagName) else Modifier)
    ) {
        Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = "ویرایش متن «$titleFa»",
            tint = DeepGold
        )
    }
}

@Composable
fun MokCmsHiddenStatusPill(
    modifier: Modifier = Modifier,
    label: String = "مخفی از کاربران عادی"
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ErrorRed.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.VisibilityOff,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

fun buildSingleTextTarget(
    entry: MokCmsTextEntry
): MokCmsEditableTarget = MokCmsEditableTarget(
    componentId = entry.componentId,
    titleFa = entry.titleFa,
    fields = listOf(
        MokCmsEditableFieldSpec(
            textKey = entry.textKey,
            role = entry.role,
            labelFa = entry.role.editorActionLabelFa,
            defaultText = entry.defaultText,
            multiline = entry.multiline
        )
    ),
    supportsVisibility = entry.componentId !in MokCmsConfig.PROTECTED_COMPONENT_IDS,
    isProtected = entry.componentId in MokCmsConfig.PROTECTED_COMPONENT_IDS,
    scope = MokCmsScopeResolver.resolve(
        componentId = entry.componentId,
        textKey = entry.textKey,
        role = entry.role
    )
)

@Composable
fun MokCmsAdminQuickHeaderTag(
    label: String = "حالت ویرایش سراسری فعال است — روی هر متن، مداد یا چشم بزنید",
    pendingCount: Int = 0,
    isSaving: Boolean = false,
    onSaveAll: () -> Unit = {},
    onCancel: () -> Unit = {},
    onOpenScreenInspector: () -> Unit = {},
    onClickTurnOff: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(0.dp),
        color = LuxuryBlack,
        border = BorderStroke(0.8.dp, GoldAccent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cms_inline_mode_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (pendingCount > 0) {
                        "$label ($pendingCount تغییر صف‌شده)"
                    } else {
                        label
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onOpenScreenInspector,
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cms_global_edit_inspector_btn")
                ) {
                    Text(
                        text = "فهرست متون صفحه",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent
                    )
                }
                if (pendingCount > 0) {
                    androidx.compose.material3.Button(
                        onClick = onSaveAll,
                        enabled = !isSaving,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = com.example.ui.theme.TraditionalJade,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cms_global_edit_save_btn")
                    ) {
                        Text(
                            text = if (isSaving) "در حال ذخیره..." else "ذخیره صف ($pendingCount)",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = if (pendingCount > 0) onCancel else onClickTurnOff,
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, GoldAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(0.65f)
                        .heightIn(min = 48.dp)
                        .testTag("cms_global_edit_cancel_btn")
                ) {
                    Text(
                        text = if (pendingCount > 0) "انصراف" else "خروج",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent
                    )
                }
            }
        }
    }
}
