package com.example.ui.datahub

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BandCatalog
import com.example.data.model.BandPillarId
import com.example.data.model.UserDataHubEnsembleAgeCounts
import com.example.data.model.UserDataHubEnsembleCategorySummary
import com.example.data.model.UserDataHubEnsemblePillarSummary
import com.example.data.model.UserDataHubEnsembleStats
import com.example.data.model.UserDataHubEnsembleSubCategorySummary
import com.example.data.model.UserDataHubSectionItem
import com.example.data.model.UserDataHubSectionPage
import com.example.data.model.userDataHubStatusLabelFa
import com.example.ui.cms.MokText

private val CanonicalPillarOrder = listOf(
    BandPillarId.WATER,
    BandPillarId.CRUST,
    BandPillarId.MANTLE,
    BandPillarId.CORE
)

private fun pillarIcon(pillarId: String): ImageVector = when (pillarId.uppercase()) {
    "WATER" -> Icons.Outlined.WaterDrop
    "CRUST" -> Icons.Outlined.Layers
    "MANTLE" -> Icons.Outlined.Whatshot
    "CORE" -> Icons.Outlined.Public
    else -> Icons.Outlined.MusicNote
}

private fun isPendingEnsembleStatus(statusRaw: String): Boolean {
    val s = statusRaw.trim().uppercase()
    return s.isEmpty() || s in setOf("NEW", "PENDING", "PENDING_REVIEW", "PENDING_APPROVAL", "OPEN", "REVIEWING", "UNDER_REVIEW")
}

private fun isActiveEnsembleStatus(statusRaw: String): Boolean {
    val s = statusRaw.trim().uppercase()
    return s == "ACTIVE" || s == "APPROVED"
}

/**
 * Compact hierarchical Group Playing (Water / Crust / Mantle / Core) view rendered
 * inside the expanded ENSEMBLE category card. Uses a non-nested Column so the parent
 * LazyColumn scrolls smoothly on mobile screens without nested-scroll crashes.
 */
@Composable
internal fun UserDataHubEnsembleContent(
    page: UserDataHubSectionPage?,
    selectedPillarFilter: String,
    isLoading: Boolean,
    onSelectPillarFilter: (String) -> Unit,
    onOpenDossier: (String) -> Unit,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    precomputed: UserDataHubEnsemblePrecomputed? = null
) {
    val resolved = remember(page, precomputed) {
        precomputed ?: computeEnsemblePrecomputed(page)
    }
    val stats = resolved.stats
    val expandedPillars = remember { mutableStateMapOf<String, Boolean>() }
    val expandedCategories = remember { mutableStateMapOf<String, Boolean>() }
    val expandedSubCategories = remember { mutableStateMapOf<String, Boolean>() }
    val unassignedExpanded = remember { mutableStateMapOf("UNASSIGNED" to false) }

    val pillarById = remember(stats.pillars) { stats.pillars.associateBy { it.id.uppercase() } }
    val visiblePillars = remember(selectedPillarFilter, pillarById) {
        val ordered = CanonicalPillarOrder.map { pId ->
            pillarById[pId.name] ?: UserDataHubEnsemblePillarSummary(
                id = pId.name,
                title = pId.title,
                subtitleFa = pId.subtitleFa
            )
        }
        when {
            selectedPillarFilter == "ALL" -> ordered
            selectedPillarFilter == "UNASSIGNED" -> emptyList()
            else -> ordered.filter { it.id.equals(selectedPillarFilter, ignoreCase = true) }
        }
    }

    val unassignedItems = resolved.unassignedItems
    val showUnassignedCard = (selectedPillarFilter == "ALL" || selectedPillarFilter == "UNASSIGNED") &&
        (stats.unassignedCount > 0 || unassignedItems.isNotEmpty())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hub_ensemble_hierarchy_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact pillar filter chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item {
                EnsembleFilterChip(
                    label = "همه (${stats.totalCount})",
                    selected = selectedPillarFilter == "ALL",
                    tag = "hub_ensemble_filter_ALL",
                    onClick = { onSelectPillarFilter("ALL") }
                )
            }
            items(CanonicalPillarOrder, key = { it.name }) { pId ->
                val pCount = pillarById[pId.name]?.totalCount ?: 0
                EnsembleFilterChip(
                    label = "${pId.title} ($pCount)",
                    selected = selectedPillarFilter.equals(pId.name, ignoreCase = true),
                    tag = "hub_ensemble_filter_${pId.name}",
                    onClick = { onSelectPillarFilter(pId.name) }
                )
            }
            if (stats.unassignedCount > 0) {
                item {
                    EnsembleFilterChip(
                        label = "بدون شاخه (${stats.unassignedCount})",
                        selected = selectedPillarFilter == "UNASSIGNED",
                        tag = "hub_ensemble_filter_UNASSIGNED",
                        onClick = { onSelectPillarFilter("UNASSIGNED") }
                    )
                }
            }
        }

        // Compact 4-stat summary strip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EnsembleStatBadge("کل", stats.totalCount, Modifier.weight(1f))
            EnsembleStatBadge("بررسی", stats.pendingCount, Modifier.weight(1f), highlight = stats.pendingCount > 0)
            EnsembleStatBadge("فعال", stats.activeCount, Modifier.weight(1f))
            EnsembleStatBadge("کاربر یکتا", stats.uniqueUsersCount, Modifier.weight(1f))
        }

        if (isLoading && page == null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = HubGoldAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp)
                )
            }
            return@Column
        }

        visiblePillars.forEach { pillar ->
            val pKey = pillar.id.trim().uppercase()
            val pillarItems = resolved.itemsByPillar[pKey].orEmpty()
            val isExpanded = expandedPillars[pillar.id] ?: selectedPillarFilter.equals(pillar.id, true)
            val catalogSubtitle = BandPillarId.entries
                .firstOrNull { it.name.equals(pillar.id, true) }
                ?.subtitleFa.orEmpty()
            EnsemblePillarCard(
                pillar = pillar,
                subtitleFa = catalogSubtitle.ifBlank { pillar.subtitleFa },
                items = pillarItems,
                precomputed = resolved,
                isExpanded = isExpanded,
                onToggle = { expandedPillars[pillar.id] = !isExpanded },
                expandedCategories = expandedCategories,
                expandedSubCategories = expandedSubCategories,
                onOpenDossier = onOpenDossier
            )
        }

        if (showUnassignedCard) {
            val isExpanded = unassignedExpanded["UNASSIGNED"] ?: (selectedPillarFilter == "UNASSIGNED")
            UnassignedEnsembleCard(
                totalCount = maxOf(stats.unassignedCount, unassignedItems.size),
                pendingCount = stats.unassignedPendingCount,
                activeCount = stats.unassignedActiveCount,
                uniqueUsersCount = stats.unassignedUniqueUsersCount,
                items = unassignedItems,
                isExpanded = isExpanded,
                onToggle = { unassignedExpanded["UNASSIGNED"] = !isExpanded },
                onOpenDossier = onOpenDossier
            )
        }

        if (page != null && page.totalPages > 1) {
            PaginationRow(
                currentPage = page.page,
                totalPages = page.totalPages,
                onPage = onPageChange
            )
        }
    }
}

@Composable
private fun EnsembleFilterChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            MokText(
                label,
                fontSize = 11.sp,
                color = if (selected) HubOnNavyWhite else HubSoftWhite,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                cmsEditable = false
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = HubNavySurface,
            selectedContainerColor = HubNavyElevated,
            selectedLabelColor = HubOnNavyWhite,
            labelColor = HubSoftWhite
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = HubBorderNavyStrong.copy(alpha = 0.5f),
            selectedBorderColor = HubGoldAccent,
            borderWidth = 0.8.dp,
            selectedBorderWidth = 1.dp
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    )
}

@Composable
private fun EnsembleStatBadge(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(9.dp),
        color = HubNavySurface,
        shadowElevation = 0.5.dp,
        border = BorderStroke(
            width = if (highlight) 1.dp else 0.8.dp,
            color = if (highlight) HubGoldAccent else HubBorderNavyStrong.copy(alpha = 0.22f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            MokText(
                value.toString(),
                color = if (highlight) HubGoldText else HubTitleNavy,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                cmsEditable = false
            )
            MokText(
                label,
                color = HubMutedText,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EnsemblePillarCard(
    pillar: UserDataHubEnsemblePillarSummary,
    subtitleFa: String,
    items: List<UserDataHubSectionItem>,
    precomputed: UserDataHubEnsemblePrecomputed,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    expandedCategories: MutableMap<String, Boolean>,
    expandedSubCategories: MutableMap<String, Boolean>,
    onOpenDossier: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_ensemble_pillar_${pillar.id}"),
        shape = RoundedCornerShape(11.dp),
        color = HubNavySurface,
        shadowElevation = 1.dp,
        border = BorderStroke(
            width = if (isExpanded) 1.dp else 0.8.dp,
            color = if (isExpanded) HubGoldAccent else HubBorderNavyStrong.copy(alpha = 0.24f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HubDeepNavy)
                        .border(0.6.dp, HubGoldAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = pillarIcon(pillar.id),
                        contentDescription = pillar.title,
                        tint = HubGoldText,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokText(
                            pillar.title,
                            color = HubTitleNavy,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            cmsEditable = false
                        )
                        if (pillar.pendingCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(HubBadgeRed)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                MokText(
                                    "${pillar.pendingCount} جدید",
                                    color = HubOnNavyWhite,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    cmsEditable = false
                                )
                            }
                        }
                    }
                    MokText(
                        "${pillar.totalCount} رکورد • ${pillar.activeCount} فعال • ${pillar.uniqueUsersCount} کاربر",
                        color = HubMutedText,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        cmsEditable = false
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "بستن" else "باز کردن",
                    tint = if (isExpanded) HubGoldText else HubSoftWhite,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HubDeepNavy)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (subtitleFa.isNotBlank()) {
                        MokText(
                            subtitleFa,
                            color = HubMutedText,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp),
                            cmsEditable = false
                        )
                    }
                    if (pillar.categories.isEmpty()) {
                        MokText(
                            "دسته‌بندی ثبت‌شده‌ای وجود ندارد.",
                            color = HubMutedText,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(6.dp)
                        )
                    } else {
                        pillar.categories.forEach { cat ->
                            val catKey = "${pillar.id}_${cat.id}"
                            val pcLookup = "${pillar.id.trim().uppercase()}_${cat.id.trim().uppercase()}"
                            val catItems = precomputed.itemsByPillarCategory[pcLookup].orEmpty()
                            val catExpanded = expandedCategories[catKey] ?: false
                            EnsembleCategoryCard(
                                catKey = catKey,
                                pcLookup = pcLookup,
                                category = cat,
                                items = catItems,
                                precomputed = precomputed,
                                isExpanded = catExpanded,
                                onToggle = { expandedCategories[catKey] = !catExpanded },
                                expandedSubCategories = expandedSubCategories,
                                onOpenDossier = onOpenDossier
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnsembleCategoryCard(
    catKey: String,
    pcLookup: String,
    category: UserDataHubEnsembleCategorySummary,
    items: List<UserDataHubSectionItem>,
    precomputed: UserDataHubEnsemblePrecomputed,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    expandedSubCategories: MutableMap<String, Boolean>,
    onOpenDossier: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_ensemble_cat_$catKey"),
        shape = RoundedCornerShape(10.dp),
        color = HubNavySurface,
        border = BorderStroke(
            width = if (isExpanded) 0.9.dp else 0.7.dp,
            color = if (isExpanded) HubGoldAccent else HubBorderNavy
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokText(
                            category.titleFa,
                            color = HubTitleNavy,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            cmsEditable = false
                        )
                        if (category.subCategories.isNotEmpty()) {
                            MokText(
                                "(${category.subCategories.size})",
                                color = HubMutedText,
                                fontSize = 10.sp,
                                cmsEditable = false
                            )
                        }
                    }
                    MokText(
                        "${category.totalCount} رکورد • ${category.activeCount} فعال • ${category.uniqueUsersCount} کاربر",
                        color = HubMutedText,
                        fontSize = 10.sp,
                        cmsEditable = false
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (category.pendingCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(HubBadgeRed)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            MokText(
                                category.pendingCount.toString(),
                                color = HubOnNavyWhite,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                cmsEditable = false
                            )
                        }
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "بستن" else "باز کردن",
                        tint = if (isExpanded) HubGoldText else HubSoftWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HubDeepNavy)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AgeBreakdownRow(category.ageCounts)

                    if (category.subCategories.isNotEmpty()) {
                        category.subCategories.forEach { sub ->
                            val subKey = "${catKey}_${sub.id}"
                            val subItems = precomputed.itemsByPillarCategorySub["${pcLookup}_${sub.id.trim().uppercase()}"].orEmpty()
                            val subExpanded = expandedSubCategories[subKey] ?: false
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hub_ensemble_sub_$subKey"),
                                shape = RoundedCornerShape(9.dp),
                                color = HubNavySurface,
                                border = BorderStroke(0.7.dp, if (subExpanded) HubGoldAccent else HubBorderNavy)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { expandedSubCategories[subKey] = !subExpanded }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            MokText(
                                                sub.titleFa,
                                                color = HubTitleNavy,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.5.sp,
                                                cmsEditable = false
                                            )
                                            MokText(
                                                "${sub.totalCount} رکورد • ${sub.pendingCount} بررسی • ${sub.uniqueUsersCount} کاربر",
                                                color = HubMutedText,
                                                fontSize = 9.5.sp,
                                                cmsEditable = false
                                            )
                                        }
                                        Icon(
                                            imageVector = if (subExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (subExpanded) "بستن" else "باز کردن",
                                            tint = if (subExpanded) HubGoldText else HubSoftWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = subExpanded,
                                        enter = expandVertically(tween(160)) + fadeIn(tween(140)),
                                        exit = shrinkVertically(tween(140)) + fadeOut(tween(100))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            AgeBreakdownRow(sub.ageCounts)
                                            if (subItems.isEmpty()) {
                                                MokText(
                                                    "هنوز رکوردی در این زیرشاخه ثبت نشده است.",
                                                    color = HubMutedText,
                                                    fontSize = 10.5.sp,
                                                    modifier = Modifier.padding(4.dp)
                                                )
                                            } else {
                                                subItems.forEach { rec ->
                                                    EnsembleRecordRow(rec, onOpenDossier)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val directCatItems = precomputed.directItemsByPillarCategory[pcLookup].orEmpty()
                        if (directCatItems.isNotEmpty()) {
                            MokText(
                                "سایر رکوردهای مستقیم این سبک (${directCatItems.size})",
                                color = HubMutedText,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                            directCatItems.forEach { rec -> EnsembleRecordRow(rec, onOpenDossier) }
                        }
                    } else {
                        if (items.isEmpty()) {
                            MokText(
                                "هنوز رکوردی در این سبک ثبت نشده است.",
                                color = HubMutedText,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(4.dp)
                            )
                        } else {
                            items.forEach { rec -> EnsembleRecordRow(rec, onOpenDossier) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgeBreakdownRow(ageCounts: UserDataHubEnsembleAgeCounts) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        AgeCountTag("کودک", ageCounts.child, Modifier.weight(1f))
        AgeCountTag("نوجوان", ageCounts.teen, Modifier.weight(1f))
        AgeCountTag("بزرگسال", ageCounts.adult, Modifier.weight(1f))
    }
}

@Composable
private fun AgeCountTag(label: String, count: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = HubNavySurface,
        border = BorderStroke(0.6.dp, HubBorderNavy)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MokText(label, color = HubMutedText, fontSize = 9.5.sp, cmsEditable = false)
            MokText(count.toString(), color = HubTitleNavy, fontSize = 10.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
        }
    }
}

@Composable
private fun UnassignedEnsembleCard(
    totalCount: Int,
    pendingCount: Int,
    activeCount: Int,
    uniqueUsersCount: Int,
    items: List<UserDataHubSectionItem>,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onOpenDossier: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_ensemble_unassigned_card"),
        shape = RoundedCornerShape(11.dp),
        color = HubNavySurface,
        border = BorderStroke(0.8.dp, if (isExpanded) HubGoldAccent else HubBorderNavy)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HubDeepNavy)
                        .border(0.6.dp, HubBorderNavy, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "سوابق قدیمی",
                        tint = HubSoftWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    MokText(
                        "بدون شاخه مشخص (سوابق قدیمی / عمومی)",
                        color = HubTitleNavy,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        cmsEditable = false
                    )
                    MokText(
                        "$totalCount رکورد • $pendingCount بررسی • $activeCount فعال • $uniqueUsersCount کاربر",
                        color = HubMutedText,
                        fontSize = 10.sp,
                        cmsEditable = false
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "بستن" else "باز کردن",
                    tint = HubSoftWhite,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    MokText(
                        "این رکوردها بدون فیلد شاخه (Water / Crust / Mantle / Core) ثبت شده‌اند و برای جلوگیری از طبقه‌بندی نادرست، جداگانه نگهداری می‌شوند.",
                        color = HubMutedText,
                        fontSize = 10.sp,
                        cmsEditable = false
                    )
                    items.forEach { rec ->
                        EnsembleRecordRow(rec, onOpenDossier)
                    }
                }
            }
        }
    }
}

@Composable
private fun EnsembleRecordRow(
    item: UserDataHubSectionItem,
    onOpenDossier: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = item.userId.isNotBlank()) { onOpenDossier(item.userId) }
            .testTag("hub_ensemble_item_${item.id}"),
        shape = RoundedCornerShape(9.dp),
        color = HubNavySurface,
        border = BorderStroke(0.6.dp, HubBorderNavy)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    item.title,
                    color = HubWhite,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    cmsEditable = false
                )
                Spacer(Modifier.size(6.dp))
                MokText(
                    userDataHubStatusLabelFa(item.status),
                    color = if (isActiveEnsembleStatus(item.status)) HubStatusGreen else HubGoldText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    cmsEditable = false
                )
            }
            MokText(
                "${item.userName.ifBlank { "—" }} • ${item.phone.ifBlank { "—" }} • ${item.city.ifBlank { "—" }}",
                color = HubMutedText,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                cmsEditable = false
            )
            val meta = buildList {
                if (item.ageGroupTitleFa.isNotBlank()) add("رده سنی: ${item.ageGroupTitleFa}")
                if (item.subtitle.isNotBlank()) add(item.subtitle)
            }.joinToString(" • ")
            if (meta.isNotBlank()) {
                MokText(
                    meta,
                    color = HubMutedText,
                    fontSize = 9.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    cmsEditable = false
                )
            }
        }
    }
}
