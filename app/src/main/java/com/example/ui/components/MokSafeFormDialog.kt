package com.example.ui.components

import com.example.ui.cms.MokText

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
 * Keeps the header pinned at the top and places the form body together with its action footer
 * inside the scrollable content by default ([footerInsideScroll] = true) so action buttons
 * (e.g. "ثبت و ارسال ویدیو" and "انصراف") are always reachable via natural scrolling and never
 * clipped behind system navigation bars or the soft keyboard (IME) on real phones.
 * Compact confirmation dialogs may explicitly pass [footerInsideScroll] = false.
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
    footerInsideScroll: Boolean = true,
    headerTextColor: Color = WarmWhite,
    closeIconTint: Color = WarmWhite,
    dialogBorderBrush: Brush = MetallicGoldBrush,
    dialogBorderWidth: Dp = 1.2.dp,
    headerBottomDividerColor: Color? = null,
    footerContent: @Composable RowScope.() -> Unit,
    bodyContent: @Composable ColumnScope.() -> Unit
) {
    MokAdaptiveDialog(
        onDismissRequest = { if (dismissEnabled) onDismiss() },
        dismissOnClickOutside = false,
        dismissOnBackPress = dismissEnabled,
        maxWidth = 580.dp,
        horizontalPadding = 12.dp,
        verticalPadding = 14.dp,
        contentAlignment = Alignment.Center
    ) { safeMaxHeight ->
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = containerColor,
            border = BorderStroke(dialogBorderWidth, dialogBorderBrush),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = safeMaxHeight)
                .testTag(dialogTestTag)
        ) {
            AdaptiveScrollableForm(
                containerColor = containerColor,
                applySafeDrawingInsets = false,
                footerInsideScroll = footerInsideScroll,
                footerTopSpacing = 18.dp,
                footerBottomSpacing = 24.dp,
                footerHorizontalSpacing = 12.dp,
                bodyTestTag = bodyTestTag,
                headerContent = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(headerColor)
                                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = headerTextColor,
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
                                    tint = closeIconTint
                                )
                            }
                        }
                        if (headerBottomDividerColor != null) {
                            HorizontalDivider(
                                thickness = 0.8.dp,
                                color = headerBottomDividerColor
                            )
                        }
                    }
                },
                footerContent = footerContent,
                bodyContent = bodyContent
            )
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
    submitTestTag: String = "mok_form_submit_btn",
    cancelTextColor: Color = DeepGold,
    submitContentColor: Color = WarmWhite,
    submitBorder: BorderStroke? = null
) {
    TextButton(
        onClick = { if (!isSubmitting) onCancel() },
        enabled = !isSubmitting,
        modifier = Modifier
            .weight(0.75f)
            .heightIn(min = 48.dp)
            .testTag(cancelTestTag)
    ) {
        MokText(
            text = cancelLabel,
            color = cancelTextColor,
            maxLines = 2
        )
    }
    Button(
        onClick = { if (!isSubmitting && submitEnabled) onSubmit() },
        enabled = !isSubmitting && submitEnabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = submitContentColor
        ),
        border = submitBorder,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .weight(1.35f)
            .heightIn(min = 48.dp)
            .testTag(submitTestTag)
    ) {
        if (isSubmitting) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = submitContentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            MokText("در حال ثبت...")
        } else {
            MokText(
                text = submitLabel,
                maxLines = 2
            )
        }
    }
}

tailrec fun Context.findMokActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findMokActivity()
    else -> null
}
