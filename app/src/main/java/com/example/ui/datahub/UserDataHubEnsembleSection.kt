package com.example.ui.datahub

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText

private val CanonicalPillarOrder = listOf(
    BandPillarId.WATER,
    BandPillarId.CRUST,
    BandPillarId.MANTLE,
    BandPillarId.CORE
)

private fun pillarIcon(pillarId: String): ImageVector = when (pillarId.uppercase()) {
    "WATER" -> Icons.Default.WaterDrop
    "CRUST" -> Icons.Default.Layers
    "MANTLE" -> Icons.Default.Whatshot
    "CORE" -> Icons.Default.Public
    else -> Icons.Default.MusicNote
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
 * Computes hierarchy statistics from the current items using BandCatalog as a fallback
 * when connected to an older backend that does not yet return `ensembleHierarchy`.
 * Records without a deterministic `pillarId` stay strictly inside `unassigned*`.
 */
private fun resolveEnsembleStats(page: UserDataHubSectionPage?): UserDataHubEnsembleStats {
    page?.ensembleHierarchy?.let { serverStats ->
        if (serverStats.pillars.isNotEmpty()) return serverStats
    }
    val allItems = page?.items.orEmpty()
    fun ageCounts(list: List<UserDataHubSectionItem>) = UserDataHubEnsembleAgeCounts(
        child = list.count { it.ageGroupKey.equals("CHILD", true) },
        teen = list.count { it.ageGroupKey.equals("TEEN", true) },
        adult = list.count { it.ageGroupKey.equals("ADULT", true) }
    )
    fun uniqueUsers(list: List<UserDataHubSectionItem>) =
        list.map { it.userId }.filter { it.isNotBlank() }.toSet().size

    val pillars = BandCatalog.pillars.map { pNode ->
        val pKey = pNode.id.name
        val pItems = allItems.filter { it.pillarId.equals(pKey, true) }
        val cats = pNode.categories.map { cNode ->
            val cItems = pItems.filter { it.categoryId.equals(cNode.id, true) }
            val subs = cNode.subCategories.map { sNode ->
                val sItems = cItems.filter { it.subCategoryId.equals(sNode.id, true) }
                UserDataHubEnsembleSubCategorySummary(
                    id = sNode.id,
                    titleFa = sNode.title,
                    totalCount = sItems.size,
                    pendingCount = sItems.count { isPendingEnsembleStatus(it.status) },
                    activeCount = sItems.count { isActiveEnsembleStatus(it.status) },
                    uniqueUsersCount = uniqueUsers(sItems),
                    ageCounts = ageCounts(sItems)
                )
            }
            UserDataHubEnsembleCategorySummary(
                id = cNode.id,
                titleFa = cNode.title,
                totalCount = cItems.size,
                pendingCount = cItems.count { isPendingEnsembleStatus(it.status) },
                activeCount = cItems.count { isActiveEnsembleStatus(it.status) },
                uniqueUsersCount = uniqueUsers(cItems),
                ageCounts = ageCounts(cItems),
                subCategories = subs
            )
        }
        UserDataHubEnsemblePillarSummary(
            id = pKey,
            title = pNode.title,
            subtitleFa = pNode.subtitleFa,
            totalCount = pItems.size,
            pendingCount = pItems.count { isPendingEnsembleStatus(it.status) },
            activeCount = pItems.count { isActiveEnsembleStatus(it.status) },
            uniqueUsersCount = uniqueUsers(pItems),
            categories = cats
        )
    }

    val unassigned = allItems.filter { it.pillarId.isBlank() }
    return UserDataHubEnsembleStats(
        totalCount = allItems.size,
        pendingCount = allItems.count { isPendingEnsembleStatus(it.status) },
        activeCount = allItems.count { isActiveEnsembleStatus(it.status) },
        uniqueUsersCount = uniqueUsers(allItems),
        unassignedCount = unassigned.size,
        unassignedPendingCount = unassigned.count { isPendingEnsembleStatus(it.status) },
        unassignedActiveCount = unassigned.count { isActiveEnsembleStatus(it.status) },
        unassignedUniqueUsersCount = uniqueUsers(unassigned),
        pillars = pillars
    )
}

@Composable
internal fun UserDataHubEnsembleContent(
    page: UserDataHubSectionPage?,
    selectedPillarFilter: String,
    isLoading: Boolean,
    onSelectPillarFilter: (String) -> Unit,
    onOpenDossier: (String) -> Unit,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = remember(page) { resolveEnsembleStats(page) }
    val items = page?.items.orEmpty()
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

    val unassignedItems = remember(items) { items.filter { it.pillarId.isBlank() } }
    val showUnassignedCard = (selectedPillarFilter == "ALL" || selectedPillarFilter == "UNASSIGNED") &&
        (stats.unassignedCount > 0 || unassignedItems.isNotEmpty())

    Column(modifier = modifier.fillMaxSize()) {
        // Filter chips: ALL, Water, Crust, Mantle, Core, and UNASSIGNED (only if present)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item {
                EnsembleFilterChip(
                    label = "همه شاخه‌ها (${stats.totalCount})",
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

        Spacer(Modifier.height(8.dp))

        // Summary KPI Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EnsembleStatBadge("کل رکوردها", stats.totalCount, Modifier.weight(1f))
            EnsembleStatBadge("در حال بررسی", stats.pendingCount, Modifier.weight(1f), highlight = stats.pendingCount > 0)
            EnsembleStatBadge("فعال", stats.activeCount, Modifier.weight(1f))
            EnsembleStatBadge("کاربران یکتا", stats.uniqueUsersCount, Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))

        if (isLoading && page == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = HubWhite)
            }
            return
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .testTag("hub_ensemble_hierarchy_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(visiblePillars, key = { it.id }) { pillar ->
                val pillarItems = items.filter { it.pillarId.equals(pillar.id, ignoreCase = true) }
                val isExpanded = expandedPillars[pillar.id] ?: (selectedPillarFilter.equals(pillar.id, true))
                val catalogSubtitle = BandPillarId.entries
                    .firstOrNull { it.name.equals(pillar.id, true) }
                    ?.subtitleFa.orEmpty()
                EnsemblePillarCard(
                    pillar = pillar,
                    subtitleFa = catalogSubtitle.ifBlank { pillar.subtitleFa },
                    items = pillarItems,
                    isExpanded = isExpanded,
                    onToggle = { expandedPillars[pillar.id] = !isExpanded },
                    expandedCategories = expandedCategories,
                    expandedSubCategories = expandedSubCategories,
                    onOpenDossier = onOpenDossier
                )
            }

            if (showUnassignedCard) {
                item(key = "UNASSIGNED") {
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
            }

            if (page != null && page.totalPages > 1) {
                item {
                    PaginationRow(
                        currentPage = page.page,
                        totalPages = page.totalPages,
                        onPage = onPageChange
                    )
                }
            }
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
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                cmsEditable = false
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = HubDeepNavy,
            selectedContainerColor = HubNavyElevated,
            selectedLabelColor = HubWhite,
            labelColor = HubMutedText
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = HubBorderNavy,
            selectedBorderColor = HubWhite.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .height(48.dp)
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
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) HubNavyElevated else HubNavySurface,
        border = BorderStroke(1.dp, if (highlight) HubWhite.copy(alpha = 0.55f) else HubBorderNavy)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            MokText(
                value.toString(),
                color = HubWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                cmsEditable = false
            )
            MokText(
                label,
                color = if (highlight) HubSoftWhite else HubMutedText,
                fontSize = 10.sp,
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
        shape = RoundedCornerShape(14.dp),
        color = HubNavySurface,
        shadowElevation = if (isExpanded) 4.dp else 2.dp,
        border = BorderStroke(1.dp, if (isExpanded || pillar.pendingCount > 0) HubWhite.copy(alpha = 0.55f) else HubBorderNavy)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HubNavyElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = pillarIcon(pillar.id),
                        contentDescription = pillar.title,
                        tint = HubWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(
                            pillar.title,
                            color = HubWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            cmsEditable = false
                        )
                        if (pillar.pendingCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(HubBadgeRed)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                MokText(
                                    "${pillar.pendingCount} جدید",
                                    color = HubWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    cmsEditable = false
                                )
                            }
                        }
                    }
                    if (subtitleFa.isNotBlank()) {
                        MokText(
                            subtitleFa,
                            color = HubMutedText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            cmsEditable = false
                        )
                    }
                    MokText(
                        "${pillar.totalCount} رکورد • ${pillar.activeCount} فعال • ${pillar.uniqueUsersCount} کاربر یکتا",
                        color = HubSoftWhite,
                        fontSize = 10.5.sp,
                        cmsEditable = false
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "بستن" else "باز کردن",
                    tint = HubWhite
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HubDeepNavy.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pillar.categories.isEmpty()) {
                        MokText(
                            "دسته‌بندی ثبت‌شده‌ای وجود ندارد.",
                            color = HubMutedText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        pillar.categories.forEach { cat ->
                            val catKey = "${pillar.id}_${cat.id}"
                            val catItems = items.filter { it.categoryId.equals(cat.id, true) }
                            val catExpanded = expandedCategories[catKey] ?: false
                            EnsembleCategoryCard(
                                catKey = catKey,
                                category = cat,
                                items = catItems,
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
    category: UserDataHubEnsembleCategorySummary,
    items: List<UserDataHubSectionItem>,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    expandedSubCategories: MutableMap<String, Boolean>,
    onOpenDossier: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_ensemble_cat_$catKey"),
        shape = RoundedCornerShape(12.dp),
        color = HubNavyElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, if (isExpanded) HubWhite.copy(alpha = 0.35f) else HubBorderNavy)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokText(
                            category.titleFa,
                            color = HubWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            cmsEditable = false
                        )
                        if (category.subCategories.isNotEmpty()) {
                            MokText(
                                "(${category.subCategories.size} زیرشاخه)",
                                color = HubMutedText,
                                fontSize = 10.sp,
                                cmsEditable = false
                            )
                        }
                    }
                    MokText(
                        "${category.totalCount} رکورد • ${category.activeCount} فعال • ${category.uniqueUsersCount} کاربر",
                        color = HubMutedText,
                        fontSize = 10.5.sp,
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
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            MokText(
                                category.pendingCount.toString(),
                                color = HubWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                cmsEditable = false
                            )
                        }
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "بستن" else "باز کردن",
                        tint = HubSoftWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HubObsidianBlack.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AgeBreakdownRow(category.ageCounts)

                    if (category.subCategories.isNotEmpty()) {
                        category.subCategories.forEach { sub ->
                            val subKey = "${catKey}_${sub.id}"
                            val subItems = items.filter { it.subCategoryId.equals(sub.id, true) }
                            val subExpanded = expandedSubCategories[subKey] ?: false
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hub_ensemble_sub_$subKey"),
                                shape = RoundedCornerShape(10.dp),
                                color = HubNavySurface,
                                border = BorderStroke(1.dp, HubBorderNavy)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { expandedSubCategories[subKey] = !subExpanded }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            MokText(
                                                sub.titleFa,
                                                color = HubSoftWhite,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp,
                                                cmsEditable = false
                                            )
                                            MokText(
                                                "${sub.totalCount} رکورد • ${sub.pendingCount} بررسی • ${sub.uniqueUsersCount} کاربر",
                                                color = HubMutedText,
                                                fontSize = 10.sp,
                                                cmsEditable = false
                                            )
                                        }
                                        Icon(
                                            imageVector = if (subExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (subExpanded) "بستن" else "باز کردن",
                                            tint = HubMutedText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = subExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AgeBreakdownRow(sub.ageCounts)
                                            if (subItems.isEmpty()) {
                                                MokText(
                                                    "هنوز رکوردی در این زیرشاخه ثبت نشده است.",
                                                    color = HubMutedText,
                                                    fontSize = 11.sp,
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

                        val directCatItems = items.filter { it.subCategoryId.isBlank() }
                        if (directCatItems.isNotEmpty()) {
                            MokText(
                                "سایر رکوردهای مستقیم این سبک (${directCatItems.size})",
                                color = HubMutedText,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            directCatItems.forEach { rec -> EnsembleRecordRow(rec, onOpenDossier) }
                        }
                    } else {
                        if (items.isEmpty()) {
                            MokText(
                                "هنوز رکوردی در این سبک ثبت نشده است.",
                                color = HubMutedText,
                                fontSize = 11.sp,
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
        shape = RoundedCornerShape(8.dp),
        color = HubDeepNavy,
        border = BorderStroke(1.dp, HubBorderNavy)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MokText(label, color = HubMutedText, fontSize = 10.sp, cmsEditable = false)
            MokText(count.toString(), color = HubWhite, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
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
        shape = RoundedCornerShape(14.dp),
        color = HubDeepNavy,
        border = BorderStroke(1.dp, HubBorderNavy)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HubNavyElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "سوابق قدیمی",
                        tint = HubMutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(
                        "بدون شاخه مشخص (سوابق قدیمی / عمومی)",
                        color = HubSoftWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        cmsEditable = false
                    )
                    MokText(
                        "$totalCount رکورد • $pendingCount در حال بررسی • $activeCount فعال • $uniqueUsersCount کاربر",
                        color = HubMutedText,
                        fontSize = 10.5.sp,
                        cmsEditable = false
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "بستن" else "باز کردن",
                    tint = HubMutedText
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MokText(
                        "این رکوردها بدون فیلد شاخه (Water / Crust / Mantle / Core) ثبت شده‌اند و برای جلوگیری از طبقه‌بندی نادرست، جداگانه نگهداری می‌شوند.",
                        color = HubMutedText,
                        fontSize = 10.5.sp,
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
        shape = RoundedCornerShape(10.dp),
        color = HubDeepNavy,
        border = BorderStroke(1.dp, HubBorderNavy)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    cmsEditable = false
                )
                MokText(
                    userDataHubStatusLabelFa(item.status),
                    color = if (isActiveEnsembleStatus(item.status)) HubStatusGreen else HubSoftWhite,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    cmsEditable = false
                )
            }
            MokText(
                "${item.userName.ifBlank { "—" }} • ${item.phone.ifBlank { "—" }} • ${item.city.ifBlank { "—" }}",
                color = HubMutedText,
                fontSize = 10.5.sp,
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
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    cmsEditable = false
                )
            }
        }
    }
}
