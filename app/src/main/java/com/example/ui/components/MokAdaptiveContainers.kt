package com.example.ui.components

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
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
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.ui.cms.MokText
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.WarmWhite

/**
 * Configures an edge-to-edge Compose Dialog window reliably across API 24–36 and OEM ROMs:
 * - Removes opaque/framed platform dialog background so content never gets clipped or inset twice.
 * - Disables double window dimming (we render our own scrim cleanly in Compose).
 * - Forces MATCH_PARENT + ADJUST_RESIZE + transparent system bars + explicit applyInsets request.
 */
@Composable
fun ConfigureMokDialogWindow() {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        window.setDimAmount(0f)
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        @Suppress("DEPRECATION")
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        ViewCompat.requestApplyInsets(view)
    }
}

/**
 * Reads safe drawing insets (systemBars + displayCutout + ime) directly via ViewCompat as well
 * as guaranteeing Compose receives live updates inside Dialog windows on real Android devices
 * where a freshly attached Dialog window can briefly report zero insets for navigationBars/IME.
 */
@Composable
fun rememberMokSafeInsetsPadding(): PaddingValues {
    val view: View = LocalView.current
    val density = LocalDensity.current
    var insetsPadding by remember { mutableStateOf(PaddingValues(0.dp)) }

    DisposableEffect(view, density) {
        fun updateFromCompat(compat: WindowInsetsCompat) {
            val mask = WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime()
            val insets = compat.getInsets(mask)
            insetsPadding = with(density) {
                PaddingValues(
                    start = insets.left.toDp(),
                    top = insets.top.toDp(),
                    end = insets.right.toDp(),
                    bottom = insets.bottom.toDp()
                )
            }
        }

        ViewCompat.getRootWindowInsets(view)?.let(::updateFromCompat)

        val listener = androidx.core.view.OnApplyWindowInsetsListener { _, windowInsets ->
            updateFromCompat(windowInsets)
            windowInsets
        }
        ViewCompat.setOnApplyWindowInsetsListener(view, listener)
        ViewCompat.requestApplyInsets(view)

        onDispose {
            ViewCompat.setOnApplyWindowInsetsListener(view, null)
        }
    }

    return insetsPadding
}

/**
 * Single source of truth for full-screen or embedded scrollable forms in MOK.
 * Keeps optional header pinned at the top, form body vertically scrollable within real available
 * viewport height, and optional action footer permanently pinned above navigation bars & IME.
 */
@Composable
fun AdaptiveScrollableForm(
    modifier: Modifier = Modifier,
    containerColor: Color = WarmWhite,
    applySafeDrawingInsets: Boolean = false,
    footerInsideScroll: Boolean = false,
    footerTopSpacing: Dp = 16.dp,
    footerBottomSpacing: Dp = 20.dp,
    footerHorizontalSpacing: Dp = 12.dp,
    headerContent: (@Composable ColumnScope.() -> Unit)? = null,
    footerContent: (@Composable RowScope.() -> Unit)? = null,
    bodyPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    bodyVerticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    bodyTestTag: String = "",
    bodyContent: @Composable ColumnScope.() -> Unit
) {
    val insetModifier = if (applySafeDrawingInsets) {
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(insetModifier)
            .background(containerColor)
    ) {
        if (headerContent != null) {
            Column(modifier = Modifier.fillMaxWidth(), content = headerContent)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bodyPadding)
                .then(if (bodyTestTag.isNotBlank()) Modifier.testTag(bodyTestTag) else Modifier),
            verticalArrangement = bodyVerticalArrangement
        ) {
            bodyContent()
            if (footerContent != null && footerInsideScroll) {
                Spacer(modifier = Modifier.height(footerTopSpacing))
                HorizontalDivider(color = GoldHairline)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag(if (bodyTestTag.isNotBlank()) "${bodyTestTag}_inline_footer" else "mok_inline_form_footer"),
                    horizontalArrangement = Arrangement.spacedBy(footerHorizontalSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                    content = footerContent
                )
                Spacer(modifier = Modifier.height(footerBottomSpacing))
            } else {
                // Extra bottom breathing room so the last field stays comfortably visible above the footer/IME.
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (footerContent != null && !footerInsideScroll) {
            HorizontalDivider(color = GoldHairline)
            Surface(
                color = containerColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(footerHorizontalSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                    content = footerContent
                )
            }
        }
    }
}

/**
 * Edge-to-edge safe drop-in replacement for raw Compose Dialog(...) calls across MOK.
 * Ensures proper statusBar / navigationBar / displayCutout / IME handling, max height clamping
 * based on the real usable viewport, optional RTL direction, and outside scrim tap handling.
 */
@Composable
fun MokAdaptiveDialog(
    onDismissRequest: () -> Unit,
    dismissOnClickOutside: Boolean = true,
    dismissOnBackPress: Boolean = true,
    maxWidth: Dp = 580.dp,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 14.dp,
    scrimAlpha: Float = 0.56f,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.(maxUsableHeight: Dp) -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = dismissOnClickOutside,
            dismissOnBackPress = dismissOnBackPress
        )
    ) {
        ConfigureMokDialogWindow()
        val compatInsets = rememberMokSafeInsetsPadding()
        val composeInsets = WindowInsets.safeDrawing.asPaddingValues()
        val imeInsets = WindowInsets.ime.asPaddingValues()
        val topPad = maxOf(compatInsets.calculateTopPadding(), composeInsets.calculateTopPadding())
        val bottomPad = maxOf(
            compatInsets.calculateBottomPadding(),
            composeInsets.calculateBottomPadding(),
            imeInsets.calculateBottomPadding()
        )
        val startPad = maxOf(
            compatInsets.calculateLeftPadding(LayoutDirection.Ltr),
            composeInsets.calculateLeftPadding(LayoutDirection.Ltr)
        )
        val endPad = maxOf(
            compatInsets.calculateRightPadding(LayoutDirection.Ltr),
            composeInsets.calculateRightPadding(LayoutDirection.Ltr)
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = dismissOnClickOutside,
                        onClick = onDismissRequest
                    )
                    .padding(
                        start = startPad + horizontalPadding,
                        top = topPad + verticalPadding,
                        end = endPad + horizontalPadding,
                        bottom = bottomPad + verticalPadding
                    ),
                contentAlignment = contentAlignment
            ) {
                val safeMaxHeight = maxHeight.coerceAtLeast(180.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxWidth)
                        .heightIn(max = safeMaxHeight)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    content(safeMaxHeight)
                }
            }
        }
    }
}

/**
 * Edge-to-edge safe bottom-anchored sheet-style Dialog (used for Account Switcher and similar
 * selection/action sheets). Guarantees content and bottom-most options always clear the Android
 * gesture / 3-button navigation bar and soft keyboard, and become smoothly scrollable on small screens.
 */
@Composable
fun MokAdaptiveSheetDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "",
    subtitle: String = "",
    dismissLabel: String = "بستن",
    dismissOnClickOutside: Boolean = true,
    containerColor: Color = WarmWhite,
    border: BorderStroke? = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
    shape: Shape = RoundedCornerShape(24.dp),
    maxWidth: Dp = 560.dp,
    sheetTestTag: String = "mok_adaptive_sheet_dialog",
    footerInsideScroll: Boolean = false,
    footerContent: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    MokAdaptiveDialog(
        onDismissRequest = onDismiss,
        dismissOnClickOutside = dismissOnClickOutside,
        maxWidth = maxWidth,
        horizontalPadding = 14.dp,
        verticalPadding = 12.dp,
        contentAlignment = Alignment.BottomCenter
    ) { safeMaxHeight ->
        Surface(
            shape = shape,
            color = containerColor,
            border = border,
            shadowElevation = 10.dp,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = (safeMaxHeight * 0.94f).coerceAtLeast(220.dp))
                .testTag(sheetTestTag)
        ) {
            AdaptiveScrollableForm(
                containerColor = containerColor,
                applySafeDrawingInsets = false,
                footerInsideScroll = footerInsideScroll,
                bodyPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                bodyVerticalArrangement = Arrangement.spacedBy(12.dp),
                headerContent = if (title.isNotBlank()) {
                    {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                MokText(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Normal
                                )
                                if (subtitle.isNotBlank()) {
                                    MokText(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (dismissLabel.isNotBlank()) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("${sheetTestTag}_close_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = dismissLabel
                                    )
                                }
                            }
                        }
                    }
                } else null,
                footerContent = footerContent,
                bodyContent = content
            )
        }
    }
}

/**
 * Edge-to-edge safe wrapper around Material3 ModalBottomSheet.
 * Disables internal double-padding via WindowInsets(0,0,0,0) and applies ONE unified safeDrawing
 * inset (navigationBars + displayCutout + ime) while clamping sheet height to the real viewport.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MokAdaptiveModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    containerColor: Color = WarmWhite,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    scrimColor: Color = Color.Black.copy(alpha = 0.54f),
    maxHeightFraction: Float = 0.90f,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.(maxContentHeight: Dp) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        scrimColor = scrimColor,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = if (showDragHandle) {
            {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 42.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(GoldAccent.copy(alpha = 0.55f))
                    )
                }
            }
        } else null,
        modifier = modifier
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                        )
                    )
            ) {
                val allowedHeight = (maxHeight * maxHeightFraction).coerceAtLeast(200.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = allowedHeight)
                ) {
                    content(allowedHeight)
                }
            }
        }
    }
}

/**
 * Lightweight universal edge-to-edge safety frame for existing Dialog() bodies across MOK.
 * Ensures the dialog window clears status bar, display cutout, gesture/3-button navigation bar,
 * and soft keyboard (IME) on real Android devices without duplicating padding or altering inner UI.
 *
 * When [onDismissRequest] is non-null, a full-bleed dim scrim is drawn behind the content and
 * tapping outside the inner content triggers dismissal cleanly even with MATCH_PARENT windows.
 * When [scrimAlpha] == 0f and [onDismissRequest] == null (e.g. full-screen viewers/screens),
 * the frame only applies safe system-bar/IME insets without changing backdrop or tap handling.
 */
@Composable
fun MokSafeDialogInsetsFrame(
    scrimAlpha: Float = 0.0f,
    scrimColor: Color = Color.Black,
    onDismissRequest: (() -> Unit)? = null,
    dismissOnClickOutside: Boolean = true,
    backdropColor: Color = Color.Transparent,
    outerHorizontalPadding: Dp = 0.dp,
    outerVerticalPadding: Dp = 0.dp,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    ConfigureMokDialogWindow()
    val compatInsets = rememberMokSafeInsetsPadding()
    val composeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val imeInsets = WindowInsets.ime.asPaddingValues()
    val topPad = maxOf(compatInsets.calculateTopPadding(), composeInsets.calculateTopPadding())
    val bottomPad = maxOf(
        compatInsets.calculateBottomPadding(),
        composeInsets.calculateBottomPadding(),
        imeInsets.calculateBottomPadding()
    )
    val startPad = maxOf(
        compatInsets.calculateLeftPadding(LayoutDirection.Ltr),
        composeInsets.calculateLeftPadding(LayoutDirection.Ltr)
    )
    val endPad = maxOf(
        compatInsets.calculateRightPadding(LayoutDirection.Ltr),
        composeInsets.calculateRightPadding(LayoutDirection.Ltr)
    )

    val outerClickable = if (onDismissRequest != null && dismissOnClickOutside) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismissRequest
        )
    } else {
        Modifier
    }

    val innerClickSwallow = if (onDismissRequest != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}
        )
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(if (backdropColor != Color.Transparent) Modifier.background(backdropColor) else Modifier)
            .then(if (scrimAlpha > 0f) Modifier.background(scrimColor.copy(alpha = scrimAlpha)) else Modifier)
            .then(outerClickable)
            .padding(
                start = startPad + outerHorizontalPadding,
                top = topPad + outerVerticalPadding,
                end = endPad + outerHorizontalPadding,
                bottom = bottomPad + outerVerticalPadding
            ),
        contentAlignment = contentAlignment
    ) {
        val safeHeight = maxHeight.coerceAtLeast(180.dp)
        val safeWidth = maxWidth.coerceAtLeast(240.dp)
        Box(
            modifier = Modifier
                .widthIn(max = safeWidth)
                .heightIn(max = safeHeight)
                .then(innerClickSwallow),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

