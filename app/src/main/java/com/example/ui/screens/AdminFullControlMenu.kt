package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FullAdminCategory
import com.example.data.model.FullAdminLiveStats
import com.example.data.model.FullAdminOverviewPayload
import com.example.data.model.FullAdminSubBranch
import com.example.data.model.PageCmsConfig
import com.example.data.model.PageCmsContentCard
import com.example.data.model.PageCmsFormField
import com.example.ui.theme.MokAdminPalette

private fun iconForFullCategory(iconKey: String): ImageVector = when (iconKey.uppercase()) {
    "EVENT" -> Icons.Default.Event
    "LIGHTBULB" -> Icons.Default.Lightbulb
    "APARTMENT" -> Icons.Default.Apartment
    "HUB" -> Icons.Default.Hub
    "STARS" -> Icons.Default.Stars
    "FORUM" -> Icons.Default.Forum
    "LIST_ALT" -> Icons.AutoMirrored.Filled.ListAlt
    else -> Icons.Default.Groups
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFullControlHomeCard(
    overview: FullAdminOverviewPayload,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onOpenAllRequests: () -> Unit,
    onSelectSubBranch: (FullAdminSubBranch) -> Unit,
    modifier: Modifier = Modifier
) {
    val expandedKeys = remember { mutableStateMapOf<String, Boolean>() }
    val stats = overview.stats

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(1.dp, MokAdminPalette.Border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_full_control_home_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    MokText(
                        text = "منوی جامع مدیریت MOK (۸ بخش اصلی)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MokAdminPalette.Navy900
                    )
                    MokText(
                        text = "آمار زنده پایگاه داده و دسترسی مستقیم به CMS و درخواست‌های هر زیرشاخه",
                        style = MaterialTheme.typography.bodySmall,
                        color = MokAdminPalette.TextMuted
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("full_control_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "به‌روزرسانی آمار جامع",
                        tint = MokAdminPalette.Navy800
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MokAdminPalette.Navy800,
                    trackColor = MokAdminPalette.Navy100
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MokAdminPalette.DangerBg,
                    border = BorderStroke(1.dp, MokAdminPalette.DangerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = errorMessage,
                        color = MokAdminPalette.Danger,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // Live DB KPI Strip
            FullControlLiveKpiStrip(
                stats = stats,
                onOpenAllRequests = onOpenAllRequests
            )

            OutlinedButton(
                onClick = onOpenAllRequests,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MokAdminPalette.Navy800),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_central_all_requests_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ListAlt,
                    contentDescription = null,
                    tint = MokAdminPalette.Navy800
                )
                Spacer(Modifier.width(8.dp))
                MokText(
                    text = "مدیریت مرکزی تمامی درخواست‌ها (All Requests: ${stats.totalRequests})",
                    color = MokAdminPalette.Navy800,
                    fontWeight = FontWeight.Bold
                )
            }

            if (overview.sections.isEmpty() && !isLoading) {
                MokText(
                    text = "در حال دریافت ساختار بخش‌های مجاز از سرور...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MokAdminPalette.TextMuted,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                overview.sections.forEach { category ->
                    val isExpanded = expandedKeys[category.key] ?: false
                    FullControlCategoryAccordion(
                        category = category,
                        stats = stats,
                        cmsConfigs = overview.pageCmsConfigs,
                        expanded = isExpanded,
                        onToggle = { expandedKeys[category.key] = !isExpanded },
                        onSelectSubBranch = { sub ->
                            if (sub.legacyTileKey == "CENTRAL_ALL_REQUESTS") {
                                onOpenAllRequests()
                            } else {
                                onSelectSubBranch(sub)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FullControlLiveKpiStrip(
    stats: FullAdminLiveStats,
    onOpenAllRequests: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactLiveStatBox("کل اعضا", stats.totalMembers, MokAdminPalette.Navy800, Modifier.weight(1f))
            CompactLiveStatBox("درخواست جدید", stats.newRequests, MokAdminPalette.Danger, Modifier.weight(1f), onOpenAllRequests)
            CompactLiveStatBox("در حال بررسی", stats.reviewingRequests, MokAdminPalette.Warning, Modifier.weight(1f), onOpenAllRequests)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactLiveStatBox("تأییدشده", stats.approvedRequests, MokAdminPalette.Success, Modifier.weight(1f), onOpenAllRequests)
            CompactLiveStatBox("ردشده", stats.rejectedRequests, MokAdminPalette.Danger, Modifier.weight(1f), onOpenAllRequests)
            CompactLiveStatBox("محتوای منتشر", stats.publishedContentCount, MokAdminPalette.Info, Modifier.weight(1f))
            CompactLiveStatBox("فعالیت فعال", stats.activeActivitiesCount, MokAdminPalette.Navy600, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CompactLiveStatBox(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MokAdminPalette.SurfaceAlt,
        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
        modifier = modifier
            .heightIn(min = 52.dp)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MokText(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            MokText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MokAdminPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullControlCategoryAccordion(
    category: FullAdminCategory,
    stats: FullAdminLiveStats,
    cmsConfigs: Map<String, PageCmsConfig>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelectSubBranch: (FullAdminSubBranch) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (expanded) MokAdminPalette.SurfaceSelected else MokAdminPalette.SurfaceAlt,
        border = BorderStroke(0.8.dp, if (expanded) MokAdminPalette.Navy600 else MokAdminPalette.Border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("full_control_cat_${category.key.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = iconForFullCategory(category.iconKey),
                        contentDescription = category.titleFa,
                        tint = MokAdminPalette.Navy800,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        MokText(
                            text = category.titleFa,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MokAdminPalette.Navy900
                        )
                        MokText(
                            text = "${category.subBranches.size} زیرشاخه مدیریتی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.TextMuted
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "بستن بخش" else "باز کردن بخش",
                    tint = MokAdminPalette.TextSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MokAdminPalette.Border)
                    val grouped = category.subBranches.groupBy { it.groupFa }
                    grouped.forEach { (groupTitle, items) ->
                        MokText(
                            text = groupTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MokAdminPalette.Navy700,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items.forEach { sub ->
                                val reqCount = stats.bySection[sub.sectionKey] ?: 0
                                val isDraft = cmsConfigs[sub.key]?.published == false
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MokAdminPalette.Surface,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (sub.isShared) MokAdminPalette.InfoBorder else MokAdminPalette.BorderStrong
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { onSelectSubBranch(sub) }
                                        .testTag("full_control_sub_${sub.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MokText(
                                            text = sub.titleFa,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MokAdminPalette.TextPrimary
                                        )
                                        if (isDraft) {
                                            MokText(
                                                text = "پیش‌نویس",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MokAdminPalette.Warning
                                            )
                                        }
                                        if (reqCount > 0 && sub.sectionKey != "ALL") {
                                            MokText(
                                                text = "($reqCount)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MokAdminPalette.Info,
                                                fontWeight = FontWeight.Bold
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
    }
}

private val DEFAULT_SECTION_BLOCKS = listOf(
    "hero" to "بنر و معرفی اصلی",
    "announcement" to "اطلاعیه بالای صفحه",
    "description" to "توضیحات تکمیلی",
    "cards" to "کارت‌های اطلاعاتی و محتوایی",
    "media" to "تصاویر و گالری رسانه",
    "form" to "فرم ثبت درخواست",
    "cta" to "دکمه‌های اقدام"
)

@Composable
fun AdminFullControlSectionWorkspace(
    subBranch: FullAdminSubBranch,
    existingConfig: PageCmsConfig?,
    canEdit: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onOpenScopedRequests: (sectionKey: String, subBranchKey: String) -> Unit,
    onOpenLegacyTile: (tileKey: String) -> Unit,
    onSaveConfig: (PageCmsConfig, onDone: (Boolean) -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)

    var pageTitle by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.pageTitle?.ifBlank { subBranch.titleFa } ?: subBranch.titleFa)
    }
    var subtitle by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.subtitle.orEmpty())
    }
    var description by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.description.orEmpty())
    }
    var announcementText by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.announcementText.orEmpty())
    }
    var imageUrl by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.imageUrl.orEmpty())
    }
    var pickedLocalMediaNote by remember(subBranch.key) { mutableStateOf("") }
    var published by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.published ?: true)
    }
    var active by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.active ?: true)
    }
    var primaryBtnLabel by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.buttonLabels?.get("primary").orEmpty())
    }
    var secondaryBtnLabel by remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateOf(existingConfig?.buttonLabels?.get("secondary").orEmpty())
    }

    val sectionOrder = remember(subBranch.key, existingConfig?.updatedAt) {
        val base = existingConfig?.sectionOrder?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_SECTION_BLOCKS.map { it.first }
        mutableStateListOf<String>().apply { addAll(base) }
    }
    val disabledSections = remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateListOf<String>().apply { addAll(existingConfig?.disabledSections.orEmpty()) }
    }
    val cards = remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateListOf<PageCmsContentCard>().apply { addAll(existingConfig?.cards.orEmpty()) }
    }
    val formFields = remember(subBranch.key, existingConfig?.updatedAt) {
        mutableStateListOf<PageCmsFormField>().apply { addAll(existingConfig?.formFields.orEmpty()) }
    }

    var saveSuccessBanner by remember(subBranch.key) { mutableStateOf(false) }

    LaunchedEffect(saveSuccessBanner) {
        if (saveSuccessBanner) {
            kotlinx.coroutines.delay(3500)
            saveSuccessBanner = false
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedLocalMediaNote = "تصویر انتخاب شد (${uri.lastPathSegment ?: "رسانه"}). برای انتشار عمومی، نشانی https:// یا مسیر سرور تصویر را در کادر بالا وارد کنید."
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Surface(
            color = MokAdminPalette.Surface,
            border = BorderStroke(0.8.dp, MokAdminPalette.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("full_control_section_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    Spacer(Modifier.width(4.dp))
                    MokText("بازگشت")
                }
                MokText(
                    text = subBranch.titleFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MokAdminPalette.Navy900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("full_control_cms_editor"),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quick actions card
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokAdminPalette.Surface,
                    border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(
                            text = if (subBranch.isShared) {
                                "منبع مشترک (Single Source of Truth) — هر تغییر اینجا در تمام منوهای مرتبط اعمال می‌شود."
                            } else {
                                "مدیریت محتوای کامل (CMS)، ساختار نمایش و درخواست‌های «${subBranch.titleFa}»"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (subBranch.isShared) MokAdminPalette.Info else MokAdminPalette.TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenScopedRequests(subBranch.sectionKey, subBranch.subFilter.ifBlank { subBranch.key }) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("section_open_requests_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("درخواست‌های این بخش", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (subBranch.legacyTileKey.isNotBlank() && subBranch.legacyTileKey != "CENTRAL_ALL_REQUESTS") {
                                OutlinedButton(
                                    onClick = { onOpenLegacyTile(subBranch.legacyTileKey) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("section_open_legacy_btn")
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("ماژول تخصصی", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MokAdminPalette.DangerBg,
                        border = BorderStroke(1.dp, MokAdminPalette.DangerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(errorMessage, color = MokAdminPalette.Danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            if (saveSuccessBanner) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MokAdminPalette.SuccessBg,
                        border = BorderStroke(1.dp, MokAdminPalette.SuccessBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText("تغییرات صفحه با موفقیت در پایگاه داده ذخیره شد.", color = MokAdminPalette.Success, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            // Core content fields
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokAdminPalette.Surface,
                    border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText("اطلاعات اصلی و انتشار صفحه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MokAdminPalette.Navy900)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText("فعال بودن بخش در برنامه", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = active, onCheckedChange = { if (canEdit) active = it }, enabled = canEdit)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText("منتشر شده (قابل مشاهده برای کاربران)", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = published, onCheckedChange = { if (canEdit) published = it }, enabled = canEdit)
                        }
                        OutlinedTextField(
                            value = pageTitle,
                            onValueChange = { pageTitle = it },
                            enabled = canEdit,
                            label = { MokText("عنوان صفحه") },
                            modifier = Modifier.fillMaxWidth().testTag("cms_page_title_input")
                        )
                        OutlinedTextField(
                            value = subtitle,
                            onValueChange = { subtitle = it },
                            enabled = canEdit,
                            label = { MokText("زیرعنوان / شعار کوتاه") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            enabled = canEdit,
                            minLines = 3,
                            label = { MokText("توضیحات اصلی و معرفی") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = announcementText,
                            onValueChange = { announcementText = it },
                            enabled = canEdit,
                            label = { MokText("متن اطلاعیه / پیام ویژه") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = imageUrl,
                                onValueChange = { imageUrl = it },
                                enabled = canEdit,
                                label = { MokText("نشانی تصویر کاور (https://...)") },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = canEdit,
                                modifier = Modifier.testTag("cms_pick_image_btn")
                            ) {
                                Icon(Icons.Default.Image, contentDescription = "انتخاب تصویر از گالری", tint = MokAdminPalette.Navy800)
                            }
                        }
                        if (pickedLocalMediaNote.isNotBlank()) {
                            MokText(pickedLocalMediaNote, style = MaterialTheme.typography.labelSmall, color = MokAdminPalette.Warning)
                        }
                        OutlinedTextField(
                            value = primaryBtnLabel,
                            onValueChange = { primaryBtnLabel = it },
                            enabled = canEdit,
                            label = { MokText("متن دکمه اقدام اصلی") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = secondaryBtnLabel,
                            onValueChange = { secondaryBtnLabel = it },
                            enabled = canEdit,
                            label = { MokText("متن دکمه فرعی") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Section order & enable/disable toggles
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokAdminPalette.Surface,
                    border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokText("ترتیب و فعال/غیرفعال‌سازی بخش‌های صفحه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MokAdminPalette.Navy900)
                        val labelMap = DEFAULT_SECTION_BLOCKS.toMap()
                        sectionOrder.forEachIndexed { idx, key ->
                            val isDisabled = disabledSections.contains(key)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Switch(
                                        checked = !isDisabled,
                                        enabled = canEdit,
                                        onCheckedChange = { on ->
                                            if (on) disabledSections.remove(key)
                                            else if (!disabledSections.contains(key)) disabledSections.add(key)
                                        }
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    MokText(labelMap[key] ?: key, style = MaterialTheme.typography.bodySmall)
                                }
                                Row {
                                    IconButton(
                                        enabled = canEdit && idx > 0,
                                        onClick = {
                                            val item = sectionOrder.removeAt(idx)
                                            sectionOrder.add(idx - 1, item)
                                        }
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "انتقال به بالا", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        enabled = canEdit && idx < sectionOrder.lastIndex,
                                        onClick = {
                                            val item = sectionOrder.removeAt(idx)
                                            sectionOrder.add(idx + 1, item)
                                        }
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "انتقال به پایین", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Custom content cards CRUD
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokAdminPalette.Surface,
                    border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText("کارت‌ها و کادرهای محتوایی (${cards.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MokAdminPalette.Navy900)
                            if (canEdit) {
                                TextButton(
                                    onClick = {
                                        cards.add(
                                            PageCmsContentCard(
                                                id = "card_${System.currentTimeMillis()}_${cards.size + 1}",
                                                title = "کارت جدید",
                                                order = cards.size,
                                                active = true
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("cms_add_card_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    MokText("افزودن کارت")
                                }
                            }
                        }
                        cards.forEachIndexed { idx, card ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.SurfaceAlt,
                                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MokText("کارت #${idx + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Row {
                                            Switch(
                                                checked = card.active,
                                                enabled = canEdit,
                                                onCheckedChange = { cards[idx] = card.copy(active = it) }
                                            )
                                            IconButton(
                                                enabled = canEdit,
                                                onClick = { cards.removeAt(idx) }
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف کارت", tint = MokAdminPalette.Danger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = card.title,
                                        onValueChange = { cards[idx] = card.copy(title = it) },
                                        enabled = canEdit,
                                        label = { MokText("عنوان کارت") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = card.body,
                                        onValueChange = { cards[idx] = card.copy(body = it) },
                                        enabled = canEdit,
                                        label = { MokText("متن کارت") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = card.actionLabel,
                                        onValueChange = { cards[idx] = card.copy(actionLabel = it) },
                                        enabled = canEdit,
                                        label = { MokText("متن دکمه کارت") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Form fields CRUD
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokAdminPalette.Surface,
                    border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText("فیلدهای فرم درخواست (${formFields.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MokAdminPalette.Navy900)
                            if (canEdit) {
                                TextButton(
                                    onClick = {
                                        formFields.add(
                                            PageCmsFormField(
                                                key = "field_${formFields.size + 1}",
                                                label = "فیلد جدید",
                                                fieldType = "TEXT",
                                                required = false,
                                                enabled = true,
                                                order = formFields.size
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("cms_add_field_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    MokText("افزودن فیلد")
                                }
                            }
                        }
                        formFields.forEachIndexed { idx, field ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MokAdminPalette.SurfaceAlt,
                                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MokText("فیلد #${idx + 1} (${field.fieldType})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        IconButton(
                                            enabled = canEdit,
                                            onClick = { formFields.removeAt(idx) }
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف فیلد", tint = MokAdminPalette.Danger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    OutlinedTextField(
                                        value = field.label,
                                        onValueChange = { formFields[idx] = field.copy(label = it) },
                                        enabled = canEdit,
                                        label = { MokText("عنوان فیلد") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("TEXT", "TEXTAREA", "PHONE", "SELECT").forEach { ft ->
                                            FilterChip(
                                                selected = field.fieldType == ft,
                                                enabled = canEdit,
                                                onClick = { formFields[idx] = field.copy(fieldType = ft) },
                                                label = { MokText(ft, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MokText("اجباری", style = MaterialTheme.typography.bodySmall)
                                        Switch(
                                            checked = field.required,
                                            enabled = canEdit,
                                            onCheckedChange = { formFields[idx] = field.copy(required = it) }
                                        )
                                        MokText("فعال", style = MaterialTheme.typography.bodySmall)
                                        Switch(
                                            checked = field.enabled,
                                            enabled = canEdit,
                                            onCheckedChange = { formFields[idx] = field.copy(enabled = it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Save action
            item {
                Button(
                    onClick = {
                        val buttons = buildMap {
                            if (primaryBtnLabel.isNotBlank()) put("primary", primaryBtnLabel.trim())
                            if (secondaryBtnLabel.isNotBlank()) put("secondary", secondaryBtnLabel.trim())
                        }
                        val cfg = PageCmsConfig(
                            pageKey = subBranch.key,
                            sectionKey = subBranch.sectionKey,
                            pageTitle = pageTitle.trim().ifBlank { subBranch.titleFa },
                            subtitle = subtitle.trim(),
                            description = description.trim(),
                            announcementText = announcementText.trim(),
                            imageUrl = imageUrl.trim(),
                            buttonLabels = buttons,
                            sectionOrder = sectionOrder.toList(),
                            disabledSections = disabledSections.toList(),
                            cards = cards.mapIndexed { i, c -> c.copy(order = i) },
                            formFields = formFields.mapIndexed { i, f -> f.copy(order = i) },
                            published = published,
                            active = active
                        )
                        onSaveConfig(cfg) { ok -> saveSuccessBanner = ok }
                    },
                    enabled = canEdit && !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Navy800),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("cms_save_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MokAdminPalette.TextOnNavy, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        MokText("ذخیره تنظیمات صفحه در سرور", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
