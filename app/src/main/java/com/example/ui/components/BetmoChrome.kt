package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.IdentityValidators
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.example.R
import com.example.data.model.BackendSyncState
import com.example.data.model.BreadcrumbEntry
import com.example.data.model.ContactSettings
import com.example.data.model.ExternalLink
import com.example.data.model.InternalBanner
import com.example.data.model.OrganizationItem
import com.example.data.model.SyncConnectionStatus
import com.example.data.model.UserPosition
import com.example.ui.cms.LocalMokCmsAdminEditor
import com.example.ui.cms.LocalMokCmsConfig
import com.example.ui.cms.MokAppCmsRegistry
import com.example.ui.cms.mokCmsComponentVisibleForCurrentUser
import com.example.ui.cms.mokCmsText
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalMokResolvedCardColors
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.mokAdaptedColorScheme
import com.example.ui.theme.rememberMokResolvedColors
import com.example.ui.theme.TextPrimary
import com.example.util.UrlUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BetmoTopBar(
    title: String,
    onOpenDrawer: () -> Unit,
    onOpenElevator: () -> Unit,
    onOpenSearch: () -> Unit,
    showBtmoAccent: Boolean = false,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: (() -> Unit)? = null,
    syncState: BackendSyncState? = null,
    onRetrySync: (() -> Unit)? = null
) {
    val resolved = rememberMokResolvedColors(
        componentId = "chrome_top_bar",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = LuxuryBlack,
        defaultAccentColor = GoldAccent,
        defaultTitleColor = WarmWhite,
        defaultSubtitleColor = GoldLight,
        defaultTextColor = WarmWhite,
        defaultIconColor = GoldLight,
        defaultBorderColor = GoldAccent
    )
    val barGrad = if (resolved.hasCustomGradient) resolved.surfaceGradientBrush() else null
    val barContainer = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else LuxuryBlack
    val barTitleColor = if (resolved.hasTitleOverride || resolved.hasTextOverride || resolved.hasSurfaceOverride) resolved.titleColor else WarmWhite
    val barSubtitleColor = if (resolved.hasSubtitleOverride || resolved.hasSurfaceOverride) resolved.subtitleColor else GoldLight
    val barIconColor = if (resolved.hasIconOverride || resolved.hasSurfaceOverride) resolved.iconTintColor else GoldLight

    BoxWithConstraints {
        val isCompactBar = maxWidth < 430.dp
        Column(modifier = if (barGrad != null) Modifier.background(barGrad) else Modifier) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (barGrad != null) Color.Transparent else barContainer,
                    titleContentColor = barTitleColor,
                    navigationIconContentColor = barIconColor,
                    actionIconContentColor = barIconColor
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("top_bar_menu")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "منوی اصلی"
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactBar) 5.dp else 10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (resolved.hasBorderOverride) Brush.linearGradient(listOf(resolved.borderColor, resolved.borderColor)) else MetallicGoldBrush
                            ),
                            color = barContainer,
                            modifier = Modifier
                                .size(if (isCompactBar) 30.dp else 34.dp)
                                .testTag("top_bar_logo")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mok_logo),
                                contentDescription = "نشان رسمی MOK",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = title,
                                style = if (isCompactBar) {
                                    com.example.ui.theme.MokTypography.topBarTitleCompact
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = barTitleColor
                            )
                            Text(
                                text = mokCmsText(
                                    "chrome.topbar.brand_subtitle",
                                    if (showBtmoAccent) "مرکز تخصصی MOK" else "MOK | موسیقی کرمانشاه"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = barSubtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    val cmsEditor = LocalMokCmsAdminEditor.current
                    if (cmsEditor.inlineEditMode) {
                        val topBarTarget = MokAppCmsRegistry.editableTargetForComponent("chrome_top_bar")
                        if (topBarTarget != null) {
                            IconButton(
                                onClick = { cmsEditor.onOpenTextEditor(topBarTarget) },
                                modifier = Modifier.testTag("cms_inline_pencil_chrome_top_bar")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "ویرایش عنوان نوار بالا",
                                    tint = GoldLight
                                )
                            }
                        }
                    }
                    if (syncState != null && onRetrySync != null) {
                        BackendConnectionStatusBar(
                            syncState = syncState,
                            onRetry = onRetrySync,
                            compact = isCompactBar,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenElevator)
                            .padding(horizontal = 2.dp)
                            .testTag("top_bar_elevator"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (resolved.hasButtonOverride) resolved.buttonColor else GoldAccent.copy(alpha = 0.14f),
                            border = BorderStroke(
                                0.9.dp,
                                if (resolved.hasBorderOverride) resolved.borderColor else GoldAccent.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = if (isCompactBar) 5.dp else 9.dp,
                                    vertical = if (isCompactBar) 4.dp else 5.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactBar) 3.dp else 5.dp)
                            ) {
                                val chipInk = if (resolved.hasButtonOverride) resolved.buttonContentColor else barIconColor
                                Icon(
                                    imageVector = Icons.Default.Apartment,
                                    contentDescription = null,
                                    tint = chipInk,
                                    modifier = Modifier.size(if (isCompactBar) 15.dp else 18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.top_bar_floors_elevator),
                                    style = com.example.ui.theme.MokTypography.badge,
                                    fontWeight = FontWeight.Normal,
                                    color = chipInk,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("top_bar_elevator_label")
                                )
                            }
                        }
                    }
                    if (onOpenNotifications != null) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("top_bar_notifications")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge(
                                            containerColor = ErrorRed,
                                            contentColor = WarmWhite,
                                            modifier = Modifier.testTag("top_bar_notifications_badge")
                                        ) {
                                            Text(
                                                text = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString(),
                                                fontWeight = FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = "اعلان‌ها")
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("top_bar_search")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "جستجو")
                    }
                }
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        if (resolved.hasBorderOverride) {
                            Brush.horizontalGradient(listOf(resolved.borderColor, resolved.borderColor))
                        } else {
                            MetallicGoldBrush
                        }
                    )
            )
        }
    }
}

@Composable
fun BackendConnectionStatusBar(
    syncState: BackendSyncState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isConnected = when (syncState.status) {
        SyncConnectionStatus.ONLINE -> true
        SyncConnectionStatus.SYNCING -> syncState.isNetworkAvailable && syncState.lastSyncedEpochMs > 0L
        SyncConnectionStatus.OFFLINE, SyncConnectionStatus.ERROR -> false
    }
    val defaultBg = if (isConnected) TraditionalJade else ErrorRed
    val resolved = rememberMokResolvedColors(
        componentId = "chrome_sync_status_pill",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = defaultBg,
        defaultTextColor = WarmWhite
    )
    val containerColor = if (isConnected && (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride)) {
        resolved.containerColor
    } else {
        defaultBg
    }
    val contentColor = if (isConnected && (resolved.hasTextOverride || resolved.hasSurfaceOverride)) {
        resolved.primaryTextColor
    } else {
        WarmWhite
    }
    val label = if (isConnected) "آنلاین" else "آفلاین"

    Surface(
        onClick = onRetry,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        border = if (resolved.hasBorderOverride) BorderStroke(1.dp, resolved.borderColor) else null,
        shadowElevation = 0.dp,
        modifier = modifier.testTag("backend_sync_status_bar")
    ) {
        Text(
            text = label,
            style = com.example.ui.theme.MokTypography.badge,
            fontWeight = FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        )
    }
}

@Composable
fun GlobalAdminStatusPill(
    roleLabel: String,
    onOpenAdminPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = rememberMokResolvedColors(
        componentId = "chrome_admin_status_pill",
        sectionId = MokThemeSections.ADMIN,
        defaultContainerColor = LuxuryBlack,
        defaultTextColor = GoldLight,
        defaultIconColor = GoldAccent,
        defaultBorderColor = GoldAccent.copy(alpha = 0.7f)
    )
    val bg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else LuxuryBlack
    val fg = if (resolved.hasTextOverride || resolved.hasSurfaceOverride) resolved.primaryTextColor else GoldLight
    val iconTint = if (resolved.hasIconOverride || resolved.hasSurfaceOverride) resolved.iconTintColor else GoldAccent
    val border = if (resolved.hasBorderOverride || resolved.hasSurfaceOverride) resolved.borderColor else GoldAccent.copy(alpha = 0.7f)

    Surface(
        onClick = onOpenAdminPanel,
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, border),
        shadowElevation = 2.dp,
        modifier = modifier.testTag("global_admin_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AdminPanelSettings,
                contentDescription = "حالت مدیریت فعال",
                tint = iconTint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "حالت مدیریت • $roleLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Normal,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlobalAdminAddButton(
    label: String,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = rememberMokResolvedColors(
        componentId = "chrome_admin_add_bar",
        sectionId = MokThemeSections.ADMIN,
        defaultContainerColor = LuxuryBlack,
        defaultTitleColor = GoldLight,
        defaultTextColor = GoldLight,
        defaultIconColor = GoldAccent,
        defaultBorderColor = GoldAccent.copy(alpha = 0.7f),
        defaultButtonColor = GoldAccent,
        defaultButtonContentColor = TextPrimary
    )
    val grad = if (resolved.hasCustomGradient) resolved.surfaceGradientBrush() else null
    val bg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else LuxuryBlack
    val fg = if (resolved.hasTitleOverride || resolved.hasTextOverride || resolved.hasSurfaceOverride) resolved.titleColor else GoldLight
    val iconTint = if (resolved.hasIconOverride || resolved.hasSurfaceOverride) resolved.iconTintColor else GoldAccent
    val border = if (resolved.hasBorderOverride || resolved.hasSurfaceOverride) resolved.borderColor else GoldAccent.copy(alpha = 0.7f)
    val btnBg = if (resolved.hasButtonOverride) resolved.buttonColor else GoldAccent
    val btnFg = if (resolved.hasButtonOverride || resolved.hasTextOverride) resolved.buttonContentColor else LuxuryBlack

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (grad != null) Color.Transparent else bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (grad != null) Modifier.background(grad) else Modifier)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "مدیریت محتوا",
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = fg,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnBg,
                    contentColor = btnFg
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTagName)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("افزودن", fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
fun GlobalAdminCardActionsRow(
    onEdit: () -> Unit,
    onDelete: (() -> Unit)? = null,
    editTag: String,
    deleteTag: String = "",
    editContentDescription: String = "ویرایش",
    deleteContentDescription: String = "حذف",
    visibilityComponentId: String? = null,
    visibilityTitleFa: String = "",
    visibilityTag: String = "",
    cmsEditableTarget: com.example.ui.cms.MokCmsEditableTarget? = null,
    cmsEditTag: String = "",
    modifier: Modifier = Modifier
) {
    val cms = com.example.ui.cms.LocalMokCmsConfig.current
    val cmsEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
    val targetVisId = visibilityComponentId?.trim().orEmpty()
    val supportsVisEye = targetVisId.isNotBlank() && cmsEditor.canEditCms && !cms.isProtectedComponent(targetVisId)
    val isHidden = supportsVisEye && cms.isHidden(targetVisId)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (cmsEditableTarget != null && cmsEditor.canEditCms) {
            TextButton(
                onClick = { cmsEditor.onOpenTextEditor(cmsEditableTarget) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .then(if (cmsEditTag.isNotBlank()) Modifier.testTag(cmsEditTag) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "ویرایش متن «${cmsEditableTarget.titleFa}»",
                    tint = DeepGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("متن", color = TextPrimary, fontWeight = FontWeight.Normal)
            }
        }
        TextButton(
            onClick = onEdit,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(editTag)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = editContentDescription,
                tint = DeepGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text("ویرایش", color = TextPrimary, fontWeight = FontWeight.Normal)
        }
        if (supportsVisEye) {
            TextButton(
                onClick = { cmsEditor.onToggleVisibility(targetVisId, visibilityTitleFa) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .then(if (visibilityTag.isNotBlank()) Modifier.testTag(visibilityTag) else Modifier)
            ) {
                Icon(
                    imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (isHidden) "نمایان کردن «$visibilityTitleFa»" else "مخفی کردن «$visibilityTitleFa»",
                    tint = if (isHidden) ErrorRed else DarkBrown,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHidden) "مخفی (بازگردانی)" else "مخفی کردن",
                    color = if (isHidden) ErrorRed else DarkBrown,
                    fontWeight = FontWeight.Normal
                )
            }
        } else if (onDelete != null) {
            TextButton(
                onClick = onDelete,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .then(if (deleteTag.isNotBlank()) Modifier.testTag(deleteTag) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = deleteContentDescription,
                    tint = ErrorRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("حذف", color = ErrorRed, fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
fun GlobalAdminDeleteConfirmDialog(
    itemTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmTag: String = "global_admin_delete_confirm_btn"
) {
    val resolved = rememberMokResolvedColors(
        componentId = "dialog_admin_delete_confirm",
        sectionId = MokThemeSections.ADMIN,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultTextColor = TextPrimary,
        defaultButtonColor = ErrorRed,
        defaultButtonContentColor = WarmWhite
    )
    val bg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else WarmWhite
    val titleFg = if (resolved.hasTitleOverride || resolved.hasSurfaceOverride) resolved.titleColor else DarkBrown
    val bodyFg = if (resolved.hasTextOverride || resolved.hasSurfaceOverride) resolved.primaryTextColor else DarkBrown
    val confirmBg = if (resolved.hasButtonOverride) resolved.buttonColor else ErrorRed
    val confirmFg = if (resolved.hasButtonOverride) resolved.buttonContentColor else WarmWhite

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = bg,
        title = { Text(mokCmsText("dialog.delete_confirm.title", "تأیید حذف"), color = titleFg, fontWeight = FontWeight.Normal) },
        text = { Text("آیا از حذف «$itemTitle» اطمینان دارید؟", color = bodyFg) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = confirmBg, contentColor = confirmFg),
                modifier = Modifier.heightIn(min = 48.dp).testTag(confirmTag)
            ) { Text("حذف") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(mokCmsText("dialog.delete_confirm.btn_cancel", "انصراف"), color = bodyFg) }
        }
    )
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun BtmoBreadcrumbBar(
    breadcrumbs: List<BreadcrumbEntry>,
    onNavigateBreadcrumb: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Hidden per UI/UX specification: occupies no visible layout space.
}

@Composable
fun PersistentSupportFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = rememberMokResolvedColors(
        componentId = "chrome_support_fab",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = LuxuryBlack,
        defaultButtonColor = LuxuryBlack,
        defaultButtonContentColor = GoldLight,
        defaultTextColor = GoldLight,
        defaultIconColor = GoldAccent
    )
    val grad = if (resolved.hasCustomGradient) resolved.surfaceGradientBrush() else null
    val bg = when {
        resolved.hasButtonOverride -> resolved.buttonColor
        resolved.hasSurfaceOverride || resolved.hasBackgroundOverride -> resolved.containerColor
        else -> LuxuryBlack
    }
    val fg = when {
        resolved.hasTextOverride || resolved.hasButtonOverride -> resolved.buttonContentColor
        resolved.hasSurfaceOverride -> resolved.primaryTextColor
        else -> GoldLight
    }
    val iconTint = if (resolved.hasIconOverride || resolved.hasSurfaceOverride || resolved.hasButtonOverride) resolved.iconTintColor else GoldAccent
    val borderBrush = if (resolved.hasBorderOverride) {
        Brush.linearGradient(listOf(resolved.borderColor, resolved.borderColor))
    } else {
        MetallicGoldBrush
    }

    if (!mokCmsComponentVisibleForCurrentUser("chrome_support_fab")) {
        return
    }
    val fabHidden = LocalMokCmsConfig.current.isHidden("chrome_support_fab")
    val fabLabel = mokCmsText("chrome.support_fab.label", "پشتیبانی")
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (fabHidden) 0.45f else 1f)
            .then(if (fabHidden) Modifier.testTag("cms_dimmed_container_chrome_support_fab") else Modifier)
            .testTag("persistent_support_fab"),
        shape = RoundedCornerShape(24.dp),
        color = if (grad != null) Color.Transparent else bg,
        contentColor = fg,
        border = BorderStroke(1.2.dp, borderBrush),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .then(if (grad != null) Modifier.background(grad) else Modifier)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SupportAgent,
                contentDescription = fabLabel,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = fabLabel,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("persistent_support_fab_label")
            )
        }
    }
}

@Composable
fun QuickAccessFloatingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = rememberMokResolvedColors(
        componentId = "chrome_quick_access_fab",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = LuxuryBlack,
        defaultButtonColor = LuxuryBlack,
        defaultButtonContentColor = GoldLight,
        defaultTextColor = GoldLight,
        defaultIconColor = GoldAccent
    )
    val grad = if (resolved.hasCustomGradient) resolved.surfaceGradientBrush() else null
    val bg = when {
        resolved.hasButtonOverride -> resolved.buttonColor
        resolved.hasSurfaceOverride || resolved.hasBackgroundOverride -> resolved.containerColor
        else -> LuxuryBlack
    }
    val fg = when {
        resolved.hasTextOverride || resolved.hasButtonOverride -> resolved.buttonContentColor
        resolved.hasSurfaceOverride -> resolved.primaryTextColor
        else -> GoldLight
    }
    val iconTint = if (resolved.hasIconOverride || resolved.hasSurfaceOverride || resolved.hasButtonOverride) resolved.iconTintColor else GoldAccent
    val borderBrush = if (resolved.hasBorderOverride) {
        Brush.linearGradient(listOf(resolved.borderColor, resolved.borderColor))
    } else {
        MetallicGoldBrush
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .size(64.dp)
            .testTag("quick_access_floating_button"),
        shape = CircleShape,
        color = if (grad != null) Color.Transparent else bg,
        contentColor = fg,
        border = BorderStroke(1.2.dp, borderBrush),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (grad != null) Modifier.background(grad) else Modifier)
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.GridView,
                contentDescription = "دسترسی سریع صفحه نخست MOK",
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "دسترسی",
                style = com.example.ui.theme.MokTypography.badge,
                color = fg,
                fontWeight = FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SupportHelpDialog(
    contactSettings: ContactSettings,
    onDismiss: () -> Unit,
    onOpenContactPage: () -> Unit,
    onOpenCrispChat: (() -> Unit)? = null,
    onOpenSupportTickets: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val resolved = rememberMokResolvedColors(
        componentId = "dialog_support_help",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultSubtitleColor = DeepGold,
        defaultTextColor = TextPrimary,
        defaultIconColor = DeepGold,
        defaultButtonColor = DarkBrown,
        defaultButtonContentColor = WarmWhite
    )
    val bg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else WarmWhite
    val titleColor = if (resolved.hasTitleOverride || resolved.hasSurfaceOverride) resolved.titleColor else DarkBrown
    val subtitleColor = if (resolved.hasSubtitleOverride || resolved.hasSurfaceOverride) resolved.subtitleColor else DeepGold
    val bodyColor = if (resolved.hasTextOverride || resolved.hasSurfaceOverride) resolved.primaryTextColor else DarkBrown
    val iconColor = if (resolved.hasIconOverride || resolved.hasSurfaceOverride) resolved.iconTintColor else DeepGold

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = bg,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.SupportAgent, contentDescription = null, tint = iconColor)
                Text(
                    text = mokCmsText("support.dialog.title", "پشتیبانی و راهنمایی MOK"),
                    style = MaterialTheme.typography.titleLarge,
                    color = titleColor,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            CompositionLocalProvider(LocalMokResolvedCardColors provides resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (onOpenCrispChat != null) {
                            "ابتدا از راهنمای پاسخگویی، گفتگوی آنلاین یا تیکت استفاده کنید؛ در صورت نیاز تماس مستقیم هم در پایان همین بخش در دسترس است."
                        } else {
                            "برای دریافت راهنمایی و پشتیبانی می‌توانید از بخش تیکت پشتیبانی یا تماس مستقیم زیر استفاده کنید."
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = subtitleColor,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
                        text = contactSettings.supportText.ifBlank {
                            "هرجا سؤال یا مشکلی داشتید، با ما تماس بگیرید."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = bodyColor
                    )
                    if (onOpenCrispChat != null) {
                        LuxuryGoldButton(
                            onClick = {
                                onDismiss()
                                onOpenCrispChat()
                            },
                            darkStyle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_dialog_crisp_btn")
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null, tint = GoldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("گفتگوی آنلاین پشتیبانی (Crisp)", fontWeight = FontWeight.Normal)
                        }
                    }
                    if (onOpenSupportTickets != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenSupportTickets()
                            },
                            border = BorderStroke(1.2.dp, if (resolved.hasBorderOverride) resolved.borderColor else DeepGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("support_dialog_tickets_btn")
                        ) {
                            Text("ارسال و پیگیری تیکت پشتیبانی", color = bodyColor, fontWeight = FontWeight.Normal)
                        }
                    }
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LuxuryBlack,
                        border = BorderStroke(1.dp, MetallicGoldBrush),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "شماره تماس مستقیم پشتیبانی تشکل‌های موسیقی کرمانشاه",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldLight
                            )
                            Button(
                                onClick = { UrlUtils.dialPhone(context, contactSettings.primaryPhone) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("support_dialog_call_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(contactSettings.primaryPhone, fontWeight = FontWeight.Normal)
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
                    onDismiss()
                    onOpenContactPage()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (resolved.hasButtonOverride) resolved.buttonColor else DarkBrown,
                    contentColor = if (resolved.hasButtonOverride) resolved.buttonContentColor else WarmWhite
                ),
                modifier = Modifier.testTag("support_dialog_contact_page_btn")
            ) {
                Text("صفحه ارتباط با ما و پیام")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = subtitleColor)
            }
        }
    )
}

@Composable
fun CrispChatDialog(
    websiteId: String?,
    contactSettings: ContactSettings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resolved = rememberMokResolvedColors(
        componentId = "dialog_crisp_chat",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultSubtitleColor = DeepGold,
        defaultTextColor = TextPrimary,
        defaultIconColor = GoldLight,
        defaultButtonColor = DarkBrown,
        defaultButtonContentColor = GoldLight
    )
    val bg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else WarmWhite
    val titleColor = if (resolved.hasTitleOverride || resolved.hasSurfaceOverride) resolved.titleColor else DarkBrown
    val subtitleColor = if (resolved.hasSubtitleOverride || resolved.hasSurfaceOverride) resolved.subtitleColor else DeepGold
    val bodyColor = if (resolved.hasTextOverride || resolved.hasSurfaceOverride) resolved.primaryTextColor else DarkBrown
    val btnBg = if (resolved.hasButtonOverride) resolved.buttonColor else GoldAccent
    val btnFg = if (resolved.hasButtonOverride) resolved.buttonContentColor else LuxuryBlack
    val grad = resolved.surfaceGradientBrush()

    if (websiteId.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = bg,
            title = {
                Text(
                    text = "گفتگوی آنلاین پشتیبانی (Crisp)",
                    style = MaterialTheme.typography.titleLarge,
                    color = titleColor,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("crisp_unconfigured_notice")
                ) {
                    Text(
                        text = "شناسه Crisp Website ID هنوز در تنظیمات برنامه (CRISP_WEBSITE_ID در Secrets) ثبت نشده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = bodyColor
                    )
                    Text(
                        text = "تا زمان فعال‌سازی چت آنلاین، می‌توانید از تماس مستقیم با پشتیبانی استفاده کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor
                    )
                    Button(
                        onClick = { UrlUtils.dialPhone(context, contactSettings.primaryPhone) },
                        colors = ButtonDefaults.buttonColors(containerColor = btnBg, contentColor = btnFg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تماس مستقیم: ${contactSettings.primaryPhone}", fontWeight = FontWeight.Normal)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("بستن", color = titleColor)
                }
            }
        )
        return
    }

    val crispUrl = "https://go.crisp.chat/chat/embed/?website_id=$websiteId"
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    val headerBg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else LuxuryBlack
    val headerTitle = if (resolved.hasTitleOverride || resolved.hasSurfaceOverride) resolved.titleColor else WarmWhite
    val headerIcon = if (resolved.hasIconOverride || resolved.hasSurfaceOverride) resolved.iconTintColor else GoldLight
    val borderBrush = if (resolved.hasBorderOverride) SolidColor(resolved.borderColor) else MetallicGoldBrush

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 700.dp)
                .height(600.dp)
                .padding(16.dp)
                .testTag("crisp_webview_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = bg,
            border = BorderStroke(1.2.dp, borderBrush)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (grad != null) Modifier.background(grad) else Modifier.background(headerBg))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = null, tint = headerIcon)
                        Text(
                            text = "پشتیبانی آنلاین MOK",
                            style = MaterialTheme.typography.titleSmall,
                            color = headerTitle,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { UrlUtils.openExternalBrowser(context, crispUrl) }) {
                            Text("مرورگر", color = headerIcon)
                        }
                        TextButton(onClick = onDismiss) {
                            Text("بستن", color = headerTitle)
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (hasError) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                        ) {
                            Text(
                                text = "امکان بارگذاری پنجره گفتگوی آنلاین وجود ندارد.",
                                style = MaterialTheme.typography.titleSmall,
                                color = bodyColor,
                                fontWeight = FontWeight.Normal
                            )
                            Button(
                                onClick = { UrlUtils.openExternalBrowser(context, crispUrl) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (resolved.hasButtonOverride) resolved.buttonColor else DarkBrown,
                                    contentColor = if (resolved.hasButtonOverride) resolved.buttonContentColor else GoldLight
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("باز کردن گفتگو در مرورگر")
                            }
                            OutlinedButton(
                                onClick = { UrlUtils.dialPhone(context, contactSettings.primaryPhone) },
                                border = BorderStroke(1.dp, if (resolved.hasBorderOverride) resolved.borderColor else DeepGold),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("تماس مستقیم با پشتیبانی", color = bodyColor)
                            }
                        }
                    } else {
                        SafeWebView(
                            url = crispUrl,
                            onPageStarted = { isLoading = true },
                            onPageFinished = { isLoading = false },
                            onPageError = {
                                isLoading = false
                                hasError = true
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(bg.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = subtitleColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GuestAuthPromptDialog(
    onDismiss: () -> Unit,
    onGoRegister: () -> Unit,
    onGoLogin: () -> Unit
) {
    val resolved = rememberMokResolvedColors(
        componentId = "dialog_guest_auth_prompt",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultSubtitleColor = DeepGold,
        defaultTextColor = TextPrimary,
        defaultIconColor = DeepGold
    )
    val bg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else WarmWhite
    val titleFg = if (resolved.hasTitleOverride || resolved.hasSurfaceOverride) resolved.titleColor else DarkBrown
    val bodyFg = if (resolved.hasTextOverride || resolved.hasSurfaceOverride) resolved.primaryTextColor else DarkBrown
    val iconFg = if (resolved.hasIconOverride || resolved.hasSurfaceOverride) resolved.iconTintColor else DeepGold

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = bg,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = iconFg)
                Text(
                    text = mokCmsText("dialog.guest.title", "نیاز به حساب کاربری"),
                    style = MaterialTheme.typography.titleLarge,
                    color = titleFg,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            CompositionLocalProvider(LocalMokResolvedCardColors provides resolved) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("guest_auth_prompt_dialog")
                ) {
                    Text(
                        text = mokCmsText("dialog.guest.body", "برای استفاده از این امکان، لطفاً حساب کاربری خود را ایجاد کنید."),
                        style = MaterialTheme.typography.bodyLarge,
                        color = bodyFg,
                        fontWeight = FontWeight.Normal
                    )
                    LuxuryGoldButton(
                        onClick = {
                            onDismiss()
                            onGoRegister()
                        },
                        darkStyle = true,
                        modifier = Modifier.fillMaxWidth().testTag("guest_prompt_register_btn")
                    ) {
                        Text(mokCmsText("dialog.guest.btn_login", "ثبت‌نام و عضویت"), fontWeight = FontWeight.Normal)
                    }
                    LuxuryGoldButton(
                        onClick = {
                            onDismiss()
                            onGoLogin()
                        },
                        darkStyle = false,
                        modifier = Modifier.fillMaxWidth().testTag("guest_prompt_login_btn")
                    ) {
                        Text("ورود کاربران", fontWeight = FontWeight.Normal)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("guest_prompt_cancel_btn")
            ) {
                Text(mokCmsText("dialog.delete_confirm.btn_cancel", "انصراف"), color = if (resolved.hasSubtitleOverride || resolved.hasSurfaceOverride) resolved.subtitleColor else DeepGold)
            }
        }
    )
}

@Composable
fun PublicSpecializedRedirectDialog(
    onDismiss: () -> Unit,
    onGoPerformances: () -> Unit,
    onGoEvents: () -> Unit,
    onGoBargRizan: () -> Unit,
    onGoContact: () -> Unit,
    onChangePosition: () -> Unit
) {
    val resolved = rememberMokResolvedColors(
        componentId = "dialog_public_redirect",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultSubtitleColor = DeepGold,
        defaultTextColor = TextPrimary
    )
    val bg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else WarmWhite
    val titleFg = if (resolved.hasTitleOverride || resolved.hasSurfaceOverride) resolved.titleColor else DarkBrown
    val bodyFg = if (resolved.hasTextOverride || resolved.hasSurfaceOverride) resolved.primaryTextColor else DarkBrown
    val accentFg = if (resolved.hasSubtitleOverride || resolved.hasSurfaceOverride) resolved.subtitleColor else DeepGold

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = bg,
        title = {
            Text(
                text = "پیشنهاد مسیر مناسب‌تر",
                style = MaterialTheme.typography.titleLarge,
                color = titleFg,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            CompositionLocalProvider(LocalMokResolvedCardColors provides resolved) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("public_redirect_dialog")
                ) {
                    Text(
                        text = "به نظر می‌رسد بخش اجراها و رویدادها برای آشنایی شما با فعالیت‌های موسیقی مناسب‌تر باشد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = bodyFg
                    )
                    LuxuryGoldButton(
                        onClick = { onDismiss(); onGoPerformances() },
                        darkStyle = true,
                        modifier = Modifier.fillMaxWidth().testTag("redirect_performances_btn")
                    ) {
                        Text("مشاهده اجراها", fontWeight = FontWeight.Normal)
                    }
                    LuxuryGoldButton(
                        onClick = { onDismiss(); onGoEvents() },
                        darkStyle = false,
                        modifier = Modifier.fillMaxWidth().testTag("redirect_events_btn")
                    ) {
                        Text("رویدادها", fontWeight = FontWeight.Normal)
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onGoBargRizan() },
                        border = BorderStroke(1.dp, if (resolved.hasBorderOverride) resolved.borderColor else DeepGold),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("redirect_barg_rizan_btn")
                    ) {
                        Text("برگ\u200Cریزان", color = bodyFg, fontWeight = FontWeight.Normal)
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onGoContact() },
                        border = BorderStroke(1.dp, if (resolved.hasBorderOverride) resolved.borderColor else DeepGold),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("redirect_contact_btn")
                    ) {
                        Text("راه‌های ارتباطی", color = bodyFg, fontWeight = FontWeight.Normal)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onChangePosition() }) {
                Text("تغییر جایگاه به تخصصی", color = accentFg, fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = bodyFg)
            }
        }
    )
}

val LocalOpenNewsAction = compositionLocalOf<(() -> Unit)?> { null }

data class MokGlobalBannerData(
    val eventTimers: List<com.example.data.model.EventCountdownTimer> = emptyList(),
    val onOpenCampaign: (String) -> Unit = {},
    val onOpenAllCampaigns: () -> Unit = {}
)

val LocalMokGlobalBannerData = compositionLocalOf { MokGlobalBannerData() }

val LocalPortalSession = compositionLocalOf { com.example.data.model.PortalAuthSession() }

@Composable
fun BetmoContactFooter(
    contactSettings: ContactSettings,
    onOpenContactPage: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenNewsPage: (() -> Unit)? = null,
    showEventBanner: Boolean = true
) {
    @Suppress("UNUSED_VARIABLE")
    val ignoredSettings = contactSettings
    val localOpenNews = LocalOpenNewsAction.current
    val globalBannerData = LocalMokGlobalBannerData.current
    val handleOpenNews: () -> Unit = onOpenNewsPage ?: localOpenNews ?: onOpenContactPage

    var liveNowMs by remember { androidx.compose.runtime.mutableLongStateOf(com.example.util.ServerClock.nowMs()) }
    androidx.compose.runtime.LaunchedEffect(globalBannerData.eventTimers) {
        if (globalBannerData.eventTimers.isEmpty()) return@LaunchedEffect
        while (true) {
            liveNowMs = com.example.util.ServerClock.nowMs()
            kotlinx.coroutines.delay(1_000L)
        }
    }

    val activeTimers = remember(globalBannerData.eventTimers, liveNowMs) {
        globalBannerData.eventTimers
            .filter { it.active && !it.remainingAt(liveNowMs).isExpired }
            .sortedBy { it.sortOrder }
    }
    var activeBannerIdx by remember(activeTimers.size) { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(activeTimers.size) {
        if (activeTimers.size <= 1) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(5_500L)
            activeBannerIdx = (activeBannerIdx + 1) % activeTimers.size
        }
    }

    val bannerResolved = rememberMokResolvedColors(
        componentId = "banner_global_news_countdown",
        sectionId = MokThemeSections.NEWS,
        defaultContainerColor = LuxuryBlack,
        defaultTitleColor = GoldLight,
        defaultSubtitleColor = WarmWhite.copy(alpha = 0.78f),
        defaultTextColor = WarmWhite,
        defaultIconColor = GoldLight
    )
    val bannerGrad = if (bannerResolved.hasCustomGradient) bannerResolved.surfaceGradientBrush() else null
    val bannerSurface = if (bannerResolved.hasSurfaceOverride || bannerResolved.hasBackgroundOverride) bannerResolved.containerColor else LuxuryBlack
    val bannerTitleFg = if (bannerResolved.hasTitleOverride || bannerResolved.hasSurfaceOverride) bannerResolved.titleColor else GoldLight
    val bannerBorderBrush = if (bannerResolved.hasBorderOverride) {
        Brush.linearGradient(listOf(bannerResolved.borderColor, bannerResolved.borderColor))
    } else {
        MetallicGoldBrush
    }

    if (!showEventBanner || activeTimers.isEmpty()) {
        Surface(
            onClick = handleOpenNews,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .testTag("global_mok_news_banner"),
            shape = RoundedCornerShape(16.dp),
            color = if (bannerGrad != null) Color.Transparent else bannerSurface,
            border = BorderStroke(1.2.dp, bannerBorderBrush),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        bannerGrad
                            ?: if (bannerResolved.hasSurfaceOverride || bannerResolved.hasBackgroundOverride) {
                                Brush.verticalGradient(listOf(bannerResolved.containerColor, bannerResolved.containerSecondaryColor))
                            } else {
                                Brush.verticalGradient(listOf(DarkBrown, LuxuryBlack))
                            }
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, if (bannerResolved.hasBorderOverride) bannerResolved.borderColor else GoldAccent),
                    color = bannerSurface
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mok_logo),
                        contentDescription = "اخبار MOK",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(2.dp)
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }

                Text(
                    text = "اخبار MOK",
                    style = MaterialTheme.typography.titleLarge,
                    color = bannerTitleFg,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("global_mok_news_banner_title")
                )

                Surface(
                    shape = CircleShape,
                    color = GoldAccent.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.65f)),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "ورود به اخبار MOK",
                            tint = if (bannerResolved.hasIconOverride || bannerResolved.hasSurfaceOverride) bannerResolved.iconTintColor else GoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        return
    }

    val currentTimer = activeTimers[activeBannerIdx % activeTimers.size]
    val remaining = currentTimer.remainingAt(liveNowMs)
    val eventTitle = currentTimer.resolvedTitle().ifBlank { "جشنواره شب‌های موسیقی کرمانشاه" }

    // Coordinated lower horizontal section: «اخبار MOK» directly alongside the relocated active event banner
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_lower_news_event_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = handleOpenNews,
            modifier = Modifier
                .weight(0.92f)
                .heightIn(min = 76.dp)
                .testTag("global_mok_news_banner"),
            shape = RoundedCornerShape(18.dp),
            color = LuxuryBlack,
            border = BorderStroke(1.1.dp, MetallicGoldBrush),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(DarkBrown, LuxuryBlack)))
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, GoldAccent),
                    color = LuxuryBlack
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mok_logo),
                        contentDescription = "اخبار MOK",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(2.dp)
                            .size(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "اخبار MOK",
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("global_mok_news_banner_title")
                    )
                    Text(
                        text = "اطلاعیه‌ها و خبرها",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmWhite.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Surface(
            onClick = {
                val cid = currentTimer.campaignId.trim()
                if (cid.isNotBlank()) globalBannerData.onOpenCampaign(cid)
                else globalBannerData.onOpenAllCampaigns()
            },
            modifier = Modifier
                .weight(1.38f)
                .heightIn(min = 76.dp)
                .testTag("relocated_event_countdown_banner"),
            shape = RoundedCornerShape(18.dp),
            color = MokMidnight,
            border = BorderStroke(1.1.dp, GoldAccent.copy(alpha = 0.75f)),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(MokMidnight, MokDeepNavy)))
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = eventTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmWhite,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("relocated_event_banner_title")
                    )
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = GoldAccent.copy(alpha = 0.22f),
                        border = BorderStroke(0.7.dp, GoldAccent.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "${(activeBannerIdx % activeTimers.size) + 1}/${activeTimers.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                .testTag("relocated_event_banner_index")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = currentTimer.eventDateText.ifBlank { "شمارش معکوس رویداد" },
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.72f))
                        ) {
                            Text(
                                text = formatCompactClock(remaining),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("relocated_event_countdown_clock")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BetmoEmptyStateCard(
    title: String,
    subtitle: String,
    isEditor: Boolean,
    onOpenAdmin: () -> Unit,
    onContactSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        cardId = "control_empty_state_card"
    ) {
        val resolved = LocalMokResolvedCardColors.current
        val titleFg = if (resolved?.isCustomized == true) resolved.titleColor else DarkBrown
        val subFg = if (resolved?.isCustomized == true) resolved.subtitleColor else MaterialTheme.colorScheme.onSurfaceVariant
        val iconFg = if (resolved?.isCustomized == true) resolved.iconTintColor else DeepGold
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(GoldLight.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = iconFg,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleFg,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = subFg
            )
            if (isEditor) {
                LuxuryGoldButton(onClick = onOpenAdmin, darkStyle = true) {
                    Text("افزودن از پنل مدیریت")
                }
            } else {
                TextButton(
                    onClick = onContactSupport,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("ارتباط و راهنمایی از پشتیبانی", color = iconFg, fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
fun BetmoLinkActionCard(
    link: ExternalLink,
    onOpenLink: (ExternalLink) -> Unit,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("external_link_card_${link.id}"),
        shape = RoundedCornerShape(16.dp),
        cardId = "control_external_link_card",
        onClick = { onOpenLink(link) }
    ) {
        val resolved = LocalMokResolvedCardColors.current
        val titleFg = if (resolved?.isCustomized == true) resolved.titleColor else DarkBrown
        val subFg = if (resolved?.isCustomized == true) resolved.subtitleColor else MaterialTheme.colorScheme.onSurfaceVariant
        val iconFg = if (resolved?.isCustomized == true) resolved.iconTintColor else DeepGold
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldLight.copy(alpha = 0.30f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = iconFg
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = link.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = titleFg,
                    fontWeight = FontWeight.Normal
                )
                if (link.description.isNotBlank()) {
                    Text(
                        text = link.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = subFg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "باز کردن لینک",
                tint = iconFg
            )
        }
    }
}

@Composable
fun RequestSubmissionDialog(
    title: String,
    requestType: String,
    targetTitle: String,
    defaultName: String,
    defaultPhone: String = "",
    onDismiss: () -> Unit,
    onSubmit: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit
) {
    val session = LocalPortalSession.current
    val initialName = defaultName.ifBlank { session.displayName }
    val initialPhone = defaultPhone.ifBlank { session.phone }
    var name by remember(title, targetTitle, session.userId) { mutableStateOf(initialName) }
    var phone by remember(title, targetTitle, session.userId) { mutableStateOf(initialPhone) }
    var description by remember(title, targetTitle) { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(session.displayName, session.phone) {
        if (name.isBlank() && session.displayName.isNotBlank()) name = session.displayName
        if (phone.isBlank() && session.phone.isNotBlank()) phone = session.phone
    }

    val resolved = rememberMokResolvedColors(
        componentId = "dialog_request_submission",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultSubtitleColor = DeepGold,
        defaultTextColor = TextPrimary,
        defaultButtonColor = DarkBrown,
        defaultButtonContentColor = WarmWhite
    )
    val bg = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride) resolved.containerColor else WarmWhite
    val titleFg = if (resolved.hasTitleOverride || resolved.hasSurfaceOverride) resolved.titleColor else DarkBrown
    val subFg = if (resolved.hasSubtitleOverride || resolved.hasSurfaceOverride) resolved.subtitleColor else DeepGold

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = bg,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = titleFg, fontWeight = FontWeight.Normal)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "بخش مرتبط: $targetTitle",
                    style = MaterialTheme.typography.labelMedium,
                    color = subFg,
                    fontWeight = FontWeight.Normal
                )
                if (initialName.isNotBlank() || initialPhone.isNotBlank()) {
                    Text(
                        text = "اطلاعات موجود از پروفایل مرکزی پیش‌پر شد؛ فیلدهای ناقص پروفایل پس از ثبت تکمیل می‌شوند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = subFg.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Normal
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("request_dialog_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; validationError = null },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("request_dialog_phone")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; validationError = null },
                    label = { Text("توضیحات / پیام") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("request_dialog_description")
                )
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.trim().isEmpty() -> validationError = "لطفاً نام خود را وارد کنید."
                        phone.trim().length < 3 -> validationError = "شماره تماس معتبر وارد کنید."
                        description.trim().isEmpty() -> validationError = "متن پیام یا درخواست را بنویسید."
                        else -> {
                            onSubmit(name, phone, requestType, targetTitle, description)
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (resolved.hasButtonOverride) resolved.buttonColor else DarkBrown,
                    contentColor = if (resolved.hasButtonOverride) resolved.buttonContentColor else WarmWhite
                ),
                modifier = Modifier.testTag("submit_request_confirm")
            ) {
                Text("ثبت درخواست")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = subFg)
            }
        }
    )
}

@Composable
fun InternalBannerStrip(
    banners: List<InternalBanner>,
    placement: String,
    onOpenBannerRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cms = com.example.ui.cms.LocalMokCmsConfig.current
    val cmsEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
    val isStripHidden = cms.isHidden("internal_banner_strip")
    if (isStripHidden && !cmsEditor.canEditCms) return

    val visibleBanners = remember(banners, placement, cms, cmsEditor.canEditCms) {
        banners.filter {
            val routeOk = it.placement.equals("ALL", ignoreCase = true) ||
                it.placement.equals(placement, ignoreCase = true)
            val visId = "internal_banner_${it.id}"
            val itemHidden = cms.isHidden(visId) || !it.active
            routeOk && (!itemHidden || cmsEditor.canEditCms)
        }.sortedBy { it.sortOrder }
    }
    if (visibleBanners.isEmpty()) return

    val bannerResolved = rememberMokResolvedColors(
        componentId = "chrome_internal_banner_strip",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = LuxuryBlack,
        defaultTitleColor = GoldLight,
        defaultSubtitleColor = WarmWhite.copy(alpha = 0.86f),
        defaultButtonColor = GoldAccent,
        defaultButtonContentColor = TextPrimary
    )
    val stripGrad = if (bannerResolved.hasCustomGradient) bannerResolved.surfaceGradientBrush() else null
    val stripBg = if (bannerResolved.hasSurfaceOverride || bannerResolved.hasBackgroundOverride) bannerResolved.containerColor else LuxuryBlack
    val stripBorder = if (bannerResolved.hasBorderOverride) bannerResolved.borderColor else GoldAccent.copy(alpha = 0.72f)
    val stripTitle = if (bannerResolved.hasTitleOverride || bannerResolved.hasSurfaceOverride) bannerResolved.titleColor else GoldLight
    val stripSub = if (bannerResolved.hasSubtitleOverride || bannerResolved.hasSurfaceOverride) bannerResolved.subtitleColor else WarmWhite.copy(alpha = 0.86f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isStripHidden) 0.45f else 1f)
            .testTag("internal_banner_strip_$placement"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        visibleBanners.forEach { banner ->
            val bannerVisId = "internal_banner_${banner.id}"
            val isBannerHidden = cms.isHidden(bannerVisId) || !banner.active
            val accent = Color(banner.accentColorHex)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (stripGrad != null) Color.Transparent else stripBg,
                border = BorderStroke(1.2.dp, stripBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isBannerHidden) 0.45f else 1f)
                    .clickable { onOpenBannerRoute(banner.targetRouteKey) }
                    .testTag("internal_banner_${banner.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            stripGrad
                                ?: if (bannerResolved.hasSurfaceOverride || bannerResolved.hasBackgroundOverride) {
                                    Brush.horizontalGradient(listOf(stripBg, bannerResolved.containerSecondaryColor))
                                } else {
                                    Brush.horizontalGradient(listOf(accent.copy(alpha = 0.35f), LuxuryBlack))
                                }
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.55f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = null,
                                tint = GoldLight
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = banner.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = stripTitle,
                            fontWeight = FontWeight.Normal
                        )
                        if (banner.subtitle.isNotBlank()) {
                            Text(
                                text = banner.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = stripSub,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldAccent,
                        modifier = Modifier.padding(start = 2.dp)
                    ) {
                        Text(
                            text = banner.ctaLabel.ifBlank { "مشاهده" },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PositionApplicationDialog(
    position: UserPosition,
    targetTitle: String,
    organizations: List<OrganizationItem>,
    defaultName: String,
    defaultPhone: String = "",
    onDismiss: () -> Unit,
    onSubmit: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onSubmitWithIdentity: ((
        firstName: String,
        lastName: String,
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit)? = null
) {
    val session = LocalPortalSession.current
    val resolvedNameSeed = defaultName.ifBlank { session.displayName }
    val nameParts = remember(resolvedNameSeed) {
        val parts = resolvedNameSeed.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        (parts.firstOrNull() ?: "") to parts.drop(1).joinToString(" ")
    }
    val baselineFirst = session.firstName.ifBlank { nameParts.first }.trim()
    val baselineLast = session.lastName.ifBlank { nameParts.second }.trim()
    val baselinePhone = defaultPhone.ifBlank { session.phone }.trim()

    var firstName by remember(session.userId, position) { mutableStateOf(baselineFirst) }
    var lastName by remember(session.userId, position) { mutableStateOf(baselineLast) }
    var age by remember { mutableStateOf("") }
    var phone by remember(session.userId, position) { mutableStateOf(baselinePhone) }
    var nationalId by remember(position) { mutableStateOf("") }
    var confirmOverwrite by remember(session.userId, position) { mutableStateOf(false) }
    var selectedOrgTitle by remember(organizations) {
        mutableStateOf(organizations.firstOrNull { it.active }?.name ?: "انجمن موسیقی")
    }
    var orgDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(session.firstName, session.lastName, session.phone) {
        if (firstName.isBlank() && session.firstName.isNotBlank()) firstName = session.firstName
        if (lastName.isBlank() && session.lastName.isNotBlank()) lastName = session.lastName
        if (phone.isBlank() && session.phone.isNotBlank()) phone = session.phone
    }

    // SPECIALIZED (Students)
    var eduLevel by remember { mutableStateOf("متوسطه اول") }
    var gradeLevel by remember { mutableStateOf("") }
    var schoolName by remember { mutableStateOf("") }
    var schoolType by remember { mutableStateOf("دولتی / عادی") }
    var studyCity by remember { mutableStateOf("کرمانشاه") }

    // ATLAS (Outside BTMO)
    var primaryInstrument by remember { mutableStateOf("") }
    var otherInstruments by remember { mutableStateOf("") }
    var trainingDuration by remember { mutableStateOf("") }
    var trainingPlace by remember { mutableStateOf("") }
    var teacherOrCenter by remember { mutableStateOf("") }
    var destinationGroup by remember { mutableStateOf("اطلس هنرمندان MOK") }

    // ANGELS
    var musicHistory by remember { mutableStateOf("") }
    var angelsReviewInfo by remember { mutableStateOf("") }
    var colorPreferenceNote by remember { mutableStateOf("") }

    var validationError by remember { mutableStateOf<String?>(null) }

    val hasDifferingExistingProfile =
        (baselineFirst.isNotBlank() && firstName.trim() != baselineFirst) ||
            (baselineLast.isNotBlank() && lastName.trim() != baselineLast) ||
            (baselinePhone.isNotBlank() && IdentityValidators.normalizeDigits(phone.trim()) != IdentityValidators.normalizeDigits(baselinePhone))

    val requestType = when (position) {
        UserPosition.SPECIALIZED -> "POSITION_SPECIALIZED"
        UserPosition.ATLAS -> "POSITION_ATLAS"
        UserPosition.ANGELS -> "ANGELS"
        UserPosition.PUBLIC -> "POSITION_PUBLIC"
    }

    val dialogResolved = rememberMokResolvedColors(
        componentId = "dialog_position_application",
        sectionId = MokThemeSections.PAYKARHA,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultSubtitleColor = StageBurgundy,
        defaultTextColor = TextPrimary,
        defaultBorderColor = GoldAccent,
        defaultButtonColor = DarkBrown,
        defaultButtonContentColor = GoldLight
    )
    val dlgBg = if (dialogResolved.hasSurfaceOverride || dialogResolved.hasBackgroundOverride) dialogResolved.containerColor else WarmWhite
    val dlgBorder = if (dialogResolved.hasBorderOverride || dialogResolved.hasSurfaceOverride) dialogResolved.borderColor else GoldAccent
    val dlgTitleFg = if (dialogResolved.hasTitleOverride || dialogResolved.hasSurfaceOverride) dialogResolved.titleColor else DarkBrown
    val dlgSubFg = if (dialogResolved.hasSubtitleOverride || dialogResolved.hasSurfaceOverride) dialogResolved.subtitleColor else StageBurgundy

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .testTag("position_application_dialog_${position.key}"),
            shape = RoundedCornerShape(24.dp),
            color = dlgBg,
            border = BorderStroke(1.5.dp, dlgBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "فرم درخواست عضویت: ${position.titleFa}",
                            style = MaterialTheme.typography.titleMedium,
                            color = dlgTitleFg,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "ثبت فرم به‌معنای ارسال درخواست جهت بررسی است و تأیید نهایی توسط مدیریت انجام می‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = dlgSubFg
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "بستن", tint = dlgTitleFg)
                    }
                }

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it; validationError = null },
                        label = { Text("نام") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("pos_form_first_name")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it; validationError = null },
                        label = { Text("نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("pos_form_last_name")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = age,
                        onValueChange = { age = it; validationError = null },
                        label = { Text("سن") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f).testTag("pos_form_age")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; validationError = null },
                        label = { Text("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("pos_form_phone")
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = orgDropdownExpanded,
                    onExpandedChange = { orgDropdownExpanded = !orgDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedOrgTitle,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("تشکل / سازمان وابسته") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = orgDropdownExpanded,
                        onDismissRequest = { orgDropdownExpanded = false }
                    ) {
                        organizations.filter { it.active }.forEach { org ->
                            DropdownMenuItem(
                                text = { Text(org.name) },
                                onClick = {
                                    selectedOrgTitle = org.name
                                    orgDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                when (position) {
                    UserPosition.SPECIALIZED -> {
                        Text(
                            text = "مشخصات دانش‌آموزی (ویژه جامعه اختصاصی)",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("دبستان", "متوسطه اول", "متوسطه دوم").forEach { lvl ->
                                val selected = eduLevel == lvl
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) DarkBrown else CreamBg,
                                    border = BorderStroke(1.dp, if (selected) GoldAccent else DeepGold.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { eduLevel = lvl }
                                ) {
                                    Text(
                                        text = lvl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) GoldLight else DarkBrown,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = gradeLevel,
                                onValueChange = { gradeLevel = it; validationError = null },
                                label = { Text("پایه تحصیلی") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("pos_spec_grade")
                            )
                            OutlinedTextField(
                                value = studyCity,
                                onValueChange = { studyCity = it; validationError = null },
                                label = { Text("شهر محل تحصیل") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("pos_spec_city")
                            )
                        }
                        OutlinedTextField(
                            value = schoolName,
                            onValueChange = { schoolName = it; validationError = null },
                            label = { Text("نام مدرسه") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("pos_spec_school")
                        )
                        OutlinedTextField(
                            value = schoolType,
                            onValueChange = { schoolType = it },
                            label = { Text("نوع مدرسه / دوره") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    UserPosition.ATLAS -> {
                        Text(
                            text = "مشخصات آموزشی خارج از بتمو (اطلس هنرمندان)",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                        OutlinedTextField(
                            value = nationalId,
                            onValueChange = { nationalId = it; validationError = null },
                            label = { Text("کد ملی (۱۰ رقمی — دسترسی محدود کارشناس)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("pos_atlas_national_id")
                        )
                        OutlinedTextField(
                            value = primaryInstrument,
                            onValueChange = { primaryInstrument = it; validationError = null },
                            label = { Text("ساز تخصصی") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("pos_atlas_instrument")
                        )
                        OutlinedTextField(
                            value = otherInstruments,
                            onValueChange = { otherInstruments = it },
                            label = { Text("سازهای دیگر (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = trainingDuration,
                                onValueChange = { trainingDuration = it; validationError = null },
                                label = { Text("مدت زمان آموزش") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("pos_atlas_duration")
                            )
                            OutlinedTextField(
                                value = trainingPlace,
                                onValueChange = { trainingPlace = it; validationError = null },
                                label = { Text("محل آموزش") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("pos_atlas_place")
                            )
                        }
                        OutlinedTextField(
                            value = teacherOrCenter,
                            onValueChange = { teacherOrCenter = it },
                            label = { Text("نام استاد یا مرکز آموزشی (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = destinationGroup,
                            onValueChange = { destinationGroup = it },
                            label = { Text("تشکل یا مجموعه مقصد") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    UserPosition.ANGELS -> {
                        Text(
                            text = "پرونده تأیید و دسته‌بندی رنگی انجلسها (Angels)",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                        OutlinedTextField(
                            value = primaryInstrument,
                            onValueChange = { primaryInstrument = it; validationError = null },
                            label = { Text("ساز تخصصی") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("pos_angels_instrument")
                        )
                        OutlinedTextField(
                            value = musicHistory,
                            onValueChange = { musicHistory = it; validationError = null },
                            label = { Text("سابقه موسیقی و سوابق اجرایی در بتمو / تشکل‌ها") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("pos_angels_history")
                        )
                        OutlinedTextField(
                            value = angelsReviewInfo,
                            onValueChange = { angelsReviewInfo = it },
                            label = { Text("اطلاعات بررسی و تأیید انجلس") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = colorPreferenceNote,
                            onValueChange = { colorPreferenceNote = it },
                            label = { Text("اطلاعات تعیین دسته رنگی (طلایی، قرمز، آبی، سبز، تیره)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    UserPosition.PUBLIC -> {
                        OutlinedTextField(
                            value = primaryInstrument,
                            onValueChange = { primaryInstrument = it },
                            label = { Text("علاقه‌مندی یا ساز (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (hasDifferingExistingProfile) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = confirmOverwrite,
                            onCheckedChange = { confirmOverwrite = it; validationError = null },
                            modifier = Modifier.testTag("pos_confirm_overwrite_checkbox")
                        )
                        Text(
                            text = "تغییر اطلاعات ثبت‌شده قبلی در پروفایل اصلی را تأیید می‌کنم.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(0.8f)) {
                        Text("انصراف", color = DeepGold)
                    }
                    Button(
                        onClick = {
                            val cleanFirst = firstName.trim()
                            val cleanLast = lastName.trim()
                            val fullName = "$cleanFirst $cleanLast".trim()
                            val cleanPhone = IdentityValidators.normalizeDigits(phone.trim())
                            val cleanNationalId = IdentityValidators.normalizeNationalIdDigits(nationalId)
                            when {
                                cleanFirst.isEmpty() || cleanLast.isEmpty() ->
                                    validationError = "نام و نام خانوادگی را کامل وارد کنید."
                                age.trim().isEmpty() ->
                                    validationError = "سن خود را وارد کنید."
                                cleanPhone.length < 5 ->
                                    validationError = "شماره تماس معتبر وارد کنید."
                                hasDifferingExistingProfile && !confirmOverwrite ->
                                    validationError = "برای جایگزینی اطلاعات قبلی پروفایل، تیک تأیید را فعال کنید."
                                position == UserPosition.SPECIALIZED && (gradeLevel.isBlank() || schoolName.isBlank()) ->
                                    validationError = "پایه تحصیلی و نام مدرسه را وارد کنید."
                                position == UserPosition.ATLAS && !IdentityValidators.isValidIranianNationalId(cleanNationalId) ->
                                    validationError = "کد ملی ۱۰ رقمی معتبر وارد کنید."
                                position == UserPosition.ATLAS && (primaryInstrument.isBlank() || trainingDuration.isBlank() || trainingPlace.isBlank()) ->
                                    validationError = "ساز تخصصی، مدت آموزش و محل آموزش را وارد کنید."
                                position == UserPosition.ANGELS && (primaryInstrument.isBlank() || musicHistory.isBlank()) ->
                                    validationError = "ساز و سابقه موسیقی خود را وارد کنید."
                                else -> {
                                    val summary = buildString {
                                        appendLine("نوع عضویت درخواستی: ${position.titleFa}")
                                        appendLine("نام و نام خانوادگی: $fullName | سن: ${age.trim()}")
                                        appendLine("تشکل / سازمان وابسته: $selectedOrgTitle")
                                        when (position) {
                                            UserPosition.SPECIALIZED -> {
                                                appendLine("مقطع: $eduLevel | پایه: ${gradeLevel.trim()} | شهر: ${studyCity.trim()}")
                                                append("مدرسه: ${schoolName.trim()} (${schoolType.trim()})")
                                            }
                                            UserPosition.ATLAS -> {
                                                appendLine("ساز تخصصی: ${primaryInstrument.trim()} | سازهای دیگر: ${otherInstruments.ifBlank { "-" }}")
                                                appendLine("مدت آموزش: ${trainingDuration.trim()} | محل آموزش: ${trainingPlace.trim()}")
                                                append("استاد/مرکز: ${teacherOrCenter.ifBlank { "-" }} | مقصد: ${destinationGroup.trim()}")
                                            }
                                            UserPosition.ANGELS -> {
                                                appendLine("ساز: ${primaryInstrument.trim()} | سابقه: ${musicHistory.trim()}")
                                                appendLine("اطلاعات بررسی و تأیید انجلس: ${angelsReviewInfo.ifBlank { "آماده ارزیابی" }}")
                                                append("تعیین دسته رنگی: ${colorPreferenceNote.ifBlank { "در انتظار تعیین توسط مدیریت" }}")
                                            }
                                            UserPosition.PUBLIC -> append("علاقه‌مندی: ${primaryInstrument.ifBlank { "جامعه عمومی" }}")
                                        }
                                    }
                                    if (onSubmitWithIdentity != null) {
                                        onSubmitWithIdentity(
                                            cleanFirst,
                                            cleanLast,
                                            fullName,
                                            cleanPhone,
                                            requestType,
                                            targetTitle,
                                            summary,
                                            if (position == UserPosition.ATLAS) cleanNationalId else "",
                                            confirmOverwrite
                                        )
                                    } else {
                                        onSubmit(fullName, cleanPhone, requestType, targetTitle, summary)
                                    }
                                    onDismiss()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("submit_position_application_btn")
                    ) {
                        Text("ارسال درخواست برای بررسی", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }
}
