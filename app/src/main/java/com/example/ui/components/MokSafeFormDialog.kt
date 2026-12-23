package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.WarmWhite

/**
 * Shared edge-to-edge safe dialog container for upload and edit forms across MOK.
 *
 * Keeps the header pinned at the top, body scrollable in the middle, and action footer
 * permanently pinned above the system navigation bar and soft keyboard (IME) so buttons
 * are never obscured on gesture or 3-button navigation devices.
 */
@Composable
fun MokSafeFormDialog(
    title: String,
    headerColor: Color,
    onDismiss: () -> Unit,
    dismissEnabled: Boolean = true,
    dialogTestTag: String = "mok_safe_form_dialog",
    bodyTestTag: String = "mok_safe_form_body",
    containerColor: Color = WarmWhite,
    footerContent: @Composable RowScope.() -> Unit,
    bodyContent: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = { if (dismissEnabled) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false
        )
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            @Suppress("DEPRECATION")
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val dialogMaxHeight = maxHeight
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = containerColor,
                    border = BorderStroke(1.2.dp, MetallicGoldBrush),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .heightIn(max = dialogMaxHeight)
                        .testTag(dialogTestTag)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Pinned header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(headerColor)
                                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmWhite,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { if (dismissEnabled) onDismiss() },
                                enabled = dismissEnabled,
                                modifier = Modifier.testTag("${dialogTestTag}_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "بستن",
                                    tint = WarmWhite
                                )
                            }
                        }

                        // Scrollable form body constrained so footer stays pinned in portrait
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag(bodyTestTag),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            content = bodyContent
                        )

                        // Pinned footer (single safeDrawing inset source on outer container avoids double padding)
                        HorizontalDivider(color = GoldHairline)
                        Surface(
                            color = containerColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                content = footerContent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RowScope.MokFormActionFooter(
    cancelLabel: String = "انصراف",
    submitLabel: String,
    accentColor: Color,
    isSubmitting: Boolean,
    submitEnabled: Boolean = true,
    onCancel: () -> Unit,
    onSubmit: () -> Unit,
    cancelTestTag: String = "mok_form_cancel_btn",
    submitTestTag: String = "mok_form_submit_btn"
) {
    TextButton(
        onClick = { if (!isSubmitting) onCancel() },
        enabled = !isSubmitting,
        modifier = Modifier
            .weight(0.75f)
            .heightIn(min = 48.dp)
            .testTag(cancelTestTag)
    ) {
        Text(cancelLabel, color = DeepGold)
    }
    Button(
        onClick = { if (!isSubmitting && submitEnabled) onSubmit() },
        enabled = !isSubmitting && submitEnabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = WarmWhite
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .weight(1.35f)
            .heightIn(min = 48.dp)
            .testTag(submitTestTag)
    ) {
        if (isSubmitting) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = WarmWhite,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("در حال ثبت...")
        } else {
            Text(submitLabel)
        }
    }
}

tailrec fun Context.findMokActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findMokActivity()
    else -> null
}
