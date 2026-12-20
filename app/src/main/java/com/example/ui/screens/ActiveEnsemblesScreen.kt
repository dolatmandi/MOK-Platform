package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ActiveEnsembleItem
import com.example.data.model.ActiveEnsemblesConfig
import com.example.data.model.BandAgeGroup
import com.example.data.model.BandCatalog
import com.example.data.model.BandPillarId
import com.example.data.model.BandSelectionPath
import com.example.data.model.ContactSettings
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.LocalPortalSession
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.UnifiedTwoIconMembershipCard
import com.example.ui.components.bandAgeGroupColor
import com.example.ui.components.bandPaletteFor
import com.example.ui.theme.BandInkDark
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveEnsemblesScreen(
    config: ActiveEnsemblesConfig,
    canManage: Boolean,
    contactSettings: ContactSettings,
    onOpenBandPath: (BandSelectionPath) -> Unit,
    onOpenBandExplorer: () -> Unit,
    onUpsertItem: (ActiveEnsembleItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onToggleEnabled: (String) -> Unit,
    onToggleAgeGroup: (String, BandAgeGroup) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    onResetToDefault: () -> Unit,
    onOpenContact: () -> Unit,
    portalSession: PortalAuthSession = LocalPortalSession.current,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitEnsembleMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    var showDisabledForAdmin by rememberSaveable { mutableStateOf(true) }
    var editingItem by remember { mutableStateOf<ActiveEnsembleItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<ActiveEnsembleItem?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val allOrderedItems = remember(config) {
        config.items.sortedBy { it.sortOrder }
    }
    val visibleItems = remember(allOrderedItems, canManage, showDisabledForAdmin) {
        if (canManage && showDisabledForAdmin) {
            allOrderedItems
        } else {
            allOrderedItems.filter { it.enabled && it.resolvedActivePaths().isNotEmpty() }
        }
    }
    val activeCount = remember(allOrderedItems) {
        allOrderedItems.count { it.enabled }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .testTag("active_ensembles_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("active_ensembles_list"),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MokDeepNavy,
                        border = BorderStroke(1.3.dp, MetallicGoldBrush),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = GoldAccent,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.LibraryMusic,
                                            contentDescription = "گروه‌نوازی‌های فعال",
                                            tint = MokMidnight,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "گروه‌نوازی‌های فعال",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = GoldLight,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Text(
                                        text = "دسترسی سریع و مستقیم به گروه‌ها و ارکسترهای فعال در ساختار گروه‌نوازی MOK",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmWhite.copy(alpha = 0.90f)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = GoldAccent.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = "$activeCount فعال",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldLight,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenBandExplorer,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.75f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("active_ensembles_open_band_catalog_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Explore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("ساختار کامل گروه‌نوازی")
                                }

                                if (canManage) {
                                    Button(
                                        onClick = { showAddDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldAccent,
                                            contentColor = MokMidnight
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("active_ensembles_add_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("افزودن گزینه", fontWeight = FontWeight.Normal)
                                    }
                                }
                            }

                            if (canManage) {
                                HorizontalDivider(color = GoldAccent.copy(alpha = 0.28f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FilterChip(
                                        selected = showDisabledForAdmin,
                                        onClick = { showDisabledForAdmin = !showDisabledForAdmin },
                                        label = {
                                            Text(
                                                text = if (showDisabledForAdmin) "نمایش همه (فعال و غیرفعال)" else "فقط گزینه‌های فعال",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (showDisabledForAdmin) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MokMidnight.copy(alpha = 0.7f),
                                            selectedContainerColor = GoldAccent.copy(alpha = 0.22f),
                                            labelColor = WarmWhite,
                                            selectedLabelColor = GoldLight,
                                            iconColor = GoldLight,
                                            selectedLeadingIconColor = GoldLight
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("active_ensembles_show_disabled_toggle")
                                    )
                                    TextButton(
                                        onClick = { showResetConfirm = true },
                                        colors = ButtonDefaults.textButtonColors(contentColor = GoldLight),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("active_ensembles_reset_defaults_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("بازگردانی پیش‌فرض")
                                    }
                                }
                            }
                        }
                    }
                }

                // Dedicated standalone 30-day Ensemble Membership & Renewal card (moved out of Home overlap)
                item(key = "active_ensembles_30_day_membership_card") {
                    UnifiedTwoIconMembershipCard(
                        entitlementKey = "ENSEMBLE_SUBSCRIPTION",
                        sectionTitleFa = "عضویت و تمدید گروه‌نوازی ۳۰ روزه",
                        sectionSubtitleFa = "ثبت درخواست عضویت جدید یا تمدید ۳۰ روزه گروه‌نوازی و ارکسترهای فعال MOK (با پر شدن خودکار مشخصات پروفایل)",
                        overview = unifiedMembershipOverview,
                        portalSession = portalSession,
                        isBusy = isMembershipBusy,
                        onRequireAuth = onRequireAuthForMembership,
                        onSubmitRequest = onSubmitEnsembleMembership,
                        tagPrefix = "active_ensembles_30d"
                    )
                }

                if (visibleItems.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = WarmWhite,
                            border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_ensembles_empty")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = DeepGold,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "در حال حاضر گروه‌نوازی فعالی برای نمایش ثبت نشده است.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
                                    text = if (canManage) {
                                        "از دکمه «افزودن گزینه» برای ایجاد مسیرهای جدید استفاده کنید."
                                    } else {
                                        "می‌توانید از ساختار کامل گروه‌نوازی استفاده کنید."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(visibleItems, key = { _, item -> item.id }) { index, item ->
                        ActiveEnsembleCard(
                            item = item,
                            index = index,
                            totalCount = visibleItems.size,
                            canManage = canManage,
                            onOpenBandPath = onOpenBandPath,
                            onEdit = { editingItem = item },
                            onDelete = { pendingDeleteItem = item },
                            onToggleEnabled = { onToggleEnabled(item.id) },
                            onToggleAgeGroup = { age -> onToggleAgeGroup(item.id, age) },
                            onMoveUp = { onMoveOrder(item.id, -1) },
                            onMoveDown = { onMoveOrder(item.id, 1) }
                        )
                    }
                }

                item {
                    BetmoContactFooter(
                        contactSettings = contactSettings,
                        onOpenContactPage = onOpenContact
                    )
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddDialog || editingItem != null) {
        ActiveEnsembleEditorDialog(
            initialItem = editingItem,
            onDismiss = {
                showAddDialog = false
                editingItem = null
            },
            onSave = { savedItem ->
                onUpsertItem(savedItem)
                showAddDialog = false
                editingItem = null
            }
        )
    }

    pendingDeleteItem?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = { Text("حذف گزینه گروه‌نوازی", fontWeight = FontWeight.Normal) },
            text = {
                Text("آیا از حذف «${target.title}» از فهرست گروه‌نوازی‌های فعال مطمئن هستید؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItem(target.id)
                        pendingDeleteItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("active_ensemble_confirm_delete_btn")
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteItem = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("بازگردانی گزینه‌های پیش‌فرض", fontWeight = FontWeight.Normal) },
            text = {
                Text("با تأیید، فهرست گروه‌نوازی‌های فعال به ۵ گزینه پیش‌فرض اولیه بازمی‌گردد.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetToDefault()
                        showResetConfirm = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بازگردانی")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveEnsembleCard(
    item: ActiveEnsembleItem,
    index: Int,
    totalCount: Int,
    canManage: Boolean,
    onOpenBandPath: (BandSelectionPath) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleEnabled: () -> Unit,
    onToggleAgeGroup: (BandAgeGroup) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val palette = bandPaletteFor(item.resolvedPillar)
    val activePaths = remember(item) { item.resolvedActivePaths() }
    val primaryPath = remember(item) { item.resolvePathForAge(item.resolvedPrimaryAgeGroup) ?: activePaths.firstOrNull() }
    val showMultiAgeButtons = item.supportsMultiAgeSelection || activePaths.size > 1

    Surface(
        onClick = {
            primaryPath?.let(onOpenBandPath)
        },
        shape = RoundedCornerShape(14.dp),
        color = if (item.enabled) WarmWhite else CreamBg.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.3.dp,
            color = if (item.enabled) palette.borderColor.copy(alpha = 0.72f) else TextSecondary.copy(alpha = 0.35f)
        ),
        shadowElevation = if (item.enabled) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.enabled) 1f else 0.78f)
            .testTag("active_ensemble_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.primary,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = item.resolvedPillar.title.take(1),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.level2Bg
                        ) {
                            Text(
                                text = item.resolvedPillar.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkColor,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (!item.enabled) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = "غیرفعال",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = item.pathBreadcrumbFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.borderColor,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!showMultiAgeButtons) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "ورود به ${item.title}",
                        tint = DarkBrown
                    )
                }
            }

            if (showMultiAgeButtons) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "انتخاب رده سنی و ورود مستقیم:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activePaths.forEach { agePath ->
                            val ageColor = bandAgeGroupColor(agePath.ageGroup)
                            Surface(
                                onClick = { onOpenBandPath(agePath) },
                                shape = RoundedCornerShape(12.dp),
                                color = ageColor.copy(alpha = 0.22f),
                                border = BorderStroke(1.2.dp, ageColor),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("active_ensemble_age_nav_${item.id}_${agePath.ageGroup.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = agePath.ageGroup.titleFa,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BandInkDark,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "ورود به رده سنی ${agePath.ageGroup.titleFa}",
                                        tint = BandInkDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (activePaths.size == 1) {
                val singleAge = activePaths.first().ageGroup
                val ageColor = bandAgeGroupColor(singleAge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ageColor.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, ageColor)
                    ) {
                        Text(
                            text = "رده سنی: ${singleAge.titleFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BandInkDark,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "ورود مستقیم",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.borderColor,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            if (canManage) {
                HorizontalDivider(color = DeepGold.copy(alpha = 0.22f))

                if (item.supportsMultiAgeSelection) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "مدیریت فعال‌سازی گروه‌های سنی:",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Normal
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BandAgeGroup.entries.forEach { age ->
                                val isAgeActive = age in item.normalizedEnabledAgeGroups
                                FilterChip(
                                    selected = isAgeActive,
                                    onClick = { onToggleAgeGroup(age) },
                                    label = {
                                        Text(
                                            text = age.titleFa,
                                            fontWeight = FontWeight.Normal
                                        )
                                    },
                                    leadingIcon = if (isAgeActive) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("active_ensemble_admin_age_toggle_${item.id}_${age.key}")
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Switch(
                            checked = item.enabled,
                            onCheckedChange = { onToggleEnabled() },
                            modifier = Modifier.testTag("active_ensemble_toggle_enabled_${item.id}")
                        )
                        Text(
                            text = if (item.enabled) "فعال" else "غیرفعال",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = index > 0,
                            modifier = Modifier.testTag("active_ensemble_move_up_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "انتقال به بالا"
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = index < totalCount - 1,
                            modifier = Modifier.testTag("active_ensemble_move_down_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = "انتقال به پایین"
                            )
                        }
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("active_ensemble_edit_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "ویرایش گزینه"
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("active_ensemble_delete_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "حذف گزینه",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveEnsembleEditorDialog(
    initialItem: ActiveEnsembleItem?,
    onDismiss: () -> Unit,
    onSave: (ActiveEnsembleItem) -> Unit
) {
    val isEdit = initialItem != null
    var title by remember(initialItem) { mutableStateOf(initialItem?.title ?: "") }
    var subtitle by remember(initialItem) { mutableStateOf(initialItem?.subtitle ?: "") }
    var selectedPillar by remember(initialItem) {
        mutableStateOf(initialItem?.resolvedPillar ?: BandPillarId.CORE)
    }
    val pillarNode = remember(selectedPillar) {
        BandCatalog.pillars.first { it.id == selectedPillar }
    }
    var selectedCategoryId by remember(initialItem) {
        mutableStateOf(initialItem?.categoryId ?: "fusion")
    }
    val categoryNode = remember(pillarNode, selectedCategoryId) {
        pillarNode.categories.firstOrNull { it.id == selectedCategoryId } ?: pillarNode.categories.first()
    }
    var selectedSubCategoryId by remember(initialItem) {
        mutableStateOf(initialItem?.subCategoryId ?: "")
    }
    val subCategoryNode = remember(categoryNode, selectedSubCategoryId) {
        if (categoryNode.subCategories.isEmpty()) {
            null
        } else {
            categoryNode.subCategories.firstOrNull { it.id == selectedSubCategoryId }
                ?: categoryNode.subCategories.first()
        }
    }
    var selectedAges by remember(initialItem) {
        mutableStateOf(
            initialItem?.normalizedEnabledAgeGroups?.toSet() ?: setOf(BandAgeGroup.ADULT)
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val orderedSelectedAges = remember(selectedAges) {
        BandAgeGroup.entries.filter { it in selectedAges }
    }
    val previewPath = remember(selectedPillar, categoryNode, subCategoryNode, orderedSelectedAges) {
        val targetAge = orderedSelectedAges.firstOrNull() ?: BandAgeGroup.ADULT
        val pathId = BandCatalog.buildPathId(
            pillarId = selectedPillar,
            categoryId = categoryNode.id,
            subCategoryId = subCategoryNode?.id,
            ageGroup = targetAge
        )
        BandCatalog.findByPathId(pathId)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = WarmWhite,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.2.dp, DeepGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .widthIn(max = 560.dp)
                    .testTag("active_ensemble_editor_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isEdit) "ویرایش گزینه گروه‌نوازی فعال" else "افزودن گزینه جدید گروه‌نوازی فعال",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 430.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                validationError = null
                            },
                            label = { Text("عنوان گزینه *") },
                            placeholder = { Text("مثلاً: تلفیقی سرود نوجوان") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_ensemble_editor_title")
                        )

                        OutlinedTextField(
                            value = subtitle,
                            onValueChange = { subtitle = it },
                            label = { Text("توضیح کوتاه (اختیاری)") },
                            placeholder = { Text("توضیح نمایش داده‌شده زیر عنوان") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_ensemble_editor_subtitle")
                        )

                        Text(
                            text = "۱. انتخاب شاخه اصلی گروه‌نوازی:",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BandPillarId.entries.forEach { pillar ->
                                val selected = selectedPillar == pillar
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedPillar = pillar },
                                    label = { Text(pillar.title, fontWeight = FontWeight.Normal) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("active_ensemble_pillar_${pillar.key}")
                                )
                            }
                        }

                        Text(
                            text = "۲. انتخاب زیرمجموعه / سبک:",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pillarNode.categories.forEach { cat ->
                                val selected = categoryNode.id == cat.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        selectedSubCategoryId = cat.subCategories.firstOrNull()?.id.orEmpty()
                                    },
                                    label = { Text(cat.title) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("active_ensemble_category_${cat.id}")
                                )
                            }
                        }

                        if (categoryNode.subCategories.isNotEmpty()) {
                            Text(
                                text = "۳. انتخاب شاخه تخصصی (${categoryNode.title}):",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                categoryNode.subCategories.forEach { sub ->
                                    val selected = subCategoryNode?.id == sub.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedSubCategoryId = sub.id },
                                        label = { Text(sub.title) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("active_ensemble_subcategory_${sub.id}")
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (categoryNode.subCategories.isNotEmpty()) {
                                "۴. انتخاب رده سنی هدف (تک‌انتخابی یا چندانتخابی):"
                            } else {
                                "۳. انتخاب رده سنی هدف (تک‌انتخابی یا چندانتخابی):"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BandAgeGroup.entries.forEach { age ->
                                val selected = age in selectedAges
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = selectedAges.toMutableSet()
                                        if (selected) {
                                            if (next.size > 1) {
                                                next.remove(age)
                                            }
                                        } else {
                                            next.add(age)
                                        }
                                        selectedAges = next
                                        validationError = null
                                    },
                                    label = { Text(age.titleFa, fontWeight = FontWeight.Normal) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("active_ensemble_age_${age.key}")
                                )
                            }
                        }

                        previewPath?.let {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bandPaletteFor(selectedPillar).level2Bg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "مسیر اتصال مستقیم:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            "گروه‌نوازی",
                                            selectedPillar.title,
                                            categoryNode.title,
                                            subCategoryNode?.title,
                                            orderedSelectedAges.joinToString(" / ") { it.titleFa }
                                        ).joinToString(" > "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }

                        validationError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("انصراف")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val cleanTitle = title.trim()
                                if (cleanTitle.isEmpty()) {
                                    validationError = "لطفاً عنوان گزینه را وارد کنید."
                                    return@Button
                                }
                                val finalAges = BandAgeGroup.entries.filter { it in selectedAges }
                                if (finalAges.isEmpty()) {
                                    validationError = "حداقل یک رده سنی باید انتخاب شود."
                                    return@Button
                                }
                                val generatedId = initialItem?.id ?: listOfNotNull(
                                    "ensemble",
                                    selectedPillar.key,
                                    categoryNode.id,
                                    subCategoryNode?.id,
                                    finalAges.joinToString("_") { it.key },
                                    System.currentTimeMillis().toString().takeLast(5)
                                ).joinToString("_")
                                onSave(
                                    ActiveEnsembleItem(
                                        id = generatedId,
                                        title = cleanTitle,
                                        subtitle = subtitle.trim(),
                                        pillarId = selectedPillar.key,
                                        categoryId = categoryNode.id,
                                        subCategoryId = subCategoryNode?.id.orEmpty(),
                                        primaryAgeGroup = initialItem?.primaryAgeGroup
                                            ?.takeIf { prev -> finalAges.any { it.key == prev } }
                                            ?: finalAges.first().key,
                                        enabledAgeGroups = finalAges.map { it.key },
                                        enabled = initialItem?.enabled ?: true,
                                        sortOrder = initialItem?.sortOrder ?: 0
                                    ).sanitized(initialItem?.sortOrder ?: 0)
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("active_ensemble_editor_save")
                        ) {
                            Text(if (isEdit) "ذخیره تغییرات" else "افزودن گزینه")
                        }
                    }
                }
            }
        }
    }
}
