package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRequestCategories
import com.example.data.model.AppUser
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OrganizationMembershipStatus
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokTypography
import com.example.util.JalaliCalendar

private sealed interface UnifiedCategoryEntry {
    val sortKey: String
    val isPendingOrNew: Boolean
    val searchText: String
    val isSmartProfile: Boolean

    data class RequestEntry(
        val request: UserRequest,
        val classification: AdminRequestCategories.Classification
    ) : UnifiedCategoryEntry {
        override val sortKey: String get() = request.createdAt?.toDate()?.time?.toString().orEmpty()
        override val isPendingOrNew: Boolean get() = request.status.equals(UserRequestStatus.NEW, ignoreCase = true)
        override val searchText: String get() = "${request.userName} ${request.phone} ${request.targetTitle} ${request.specialty} ${request.description} ${request.requestType}".lowercase()
        override val isSmartProfile: Boolean get() = classification.subtype == AdminRequestCategories.SUBTYPE_SMART_PROFILE
    }

    data class OrgMembershipEntry(
        val membership: OrganizationMembershipItem,
        val categoryId: String,
        val applicantName: String,
        val phone: String,
        val orgTitle: String
    ) : UnifiedCategoryEntry {
        override val sortKey: String get() = membership.createdAt?.toDate()?.time?.toString().orEmpty()
        override val isPendingOrNew: Boolean get() = membership.status.equals(OrganizationMembershipStatus.PENDING, ignoreCase = true)
        override val searchText: String get() = "$applicantName $phone $orgTitle ${membership.trackKey} ${membership.subUnit}".lowercase()
        override val isSmartProfile: Boolean get() = false
    }
}

private fun groupIcon(groupId: String): ImageVector = when (groupId) {
    AdminRequestCategories.GROUP_MEMBERSHIP -> Icons.Default.Groups
    AdminRequestCategories.GROUP_EVENTS -> Icons.Default.Event
    AdminRequestCategories.GROUP_ORGS_VENUES -> Icons.Default.AccountTree
    else -> Icons.Default.Inbox
}

private fun matchesStatusFilter(entry: UnifiedCategoryEntry, filter: String): Boolean {
    if (filter == "ALL") return true
    return when (entry) {
        is UnifiedCategoryEntry.RequestEntry -> {
            if (filter == UserRequestStatus.REVIEWING) {
                entry.request.status.equals(UserRequestStatus.REVIEWING, true) ||
                    entry.request.status.equals(UserRequestStatus.REVIEWED, true)
            } else {
                entry.request.status.equals(filter, true)
            }
        }
        is UnifiedCategoryEntry.OrgMembershipEntry -> {
            when (filter) {
                UserRequestStatus.NEW -> entry.membership.status.equals(OrganizationMembershipStatus.PENDING, true)
                UserRequestStatus.APPROVED -> entry.membership.status.equals(OrganizationMembershipStatus.APPROVED, true)
                UserRequestStatus.REJECTED -> entry.membership.status.equals(OrganizationMembershipStatus.REJECTED, true)
                UserRequestStatus.SUSPENDED -> entry.membership.status.equals(OrganizationMembershipStatus.SUSPENDED, true)
                else -> entry.membership.status.equals(filter, true)
            }
        }
    }
}

/**
 * Structured hierarchical Requests tab for the MOK Admin Panel.
 * Separates all requests deterministically into A/B/C/D groups without mixing
 * Student, University, Citizen, or External Musician memberships.
 */
@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminRequestsHierarchySection(
    requests: List<UserRequest>,
    orgMemberships: List<OrganizationMembershipItem>,
    organizations: List<OrganizationItem>,
    managedUsers: List<AppUser>,
    selectedStatusFilter: String,
    onSelectStatusFilter: (String) -> Unit,
    onOpenRequestDetail: (UserRequest) -> Unit,
    onOpenOrgMembershipDetail: (OrganizationMembershipItem) -> Unit
) {
    val orgsById = organizations.associateBy { it.id }

    val classifiedRequests = requests.map { req ->
        UnifiedCategoryEntry.RequestEntry(
            request = req,
            classification = AdminRequestCategories.classify(req, orgsById)
        )
    }

    val classifiedOrgMemberships = orgMemberships.map { mem ->
        val matchedUser = managedUsers.firstOrNull {
            it.id == mem.userId || (mem.userPhone.isNotBlank() && it.phone == mem.userPhone)
        }
        val applicantName = mem.userName.ifBlank { matchedUser?.name.orEmpty() }.ifBlank { mem.userId }
        val phone = mem.userPhone.ifBlank { matchedUser?.phone.orEmpty() }
        val orgTitle = orgsById[mem.organizationId]?.name ?: mem.organizationId
        UnifiedCategoryEntry.OrgMembershipEntry(
            membership = mem,
            categoryId = AdminRequestCategories.classifyOrgMembership(mem, orgsById),
            applicantName = applicantName,
            phone = phone,
            orgTitle = orgTitle
        )
    }

    val allEntries: List<UnifiedCategoryEntry> = classifiedRequests + classifiedOrgMemberships
    val totalCount = allEntries.size
    val newCount = allEntries.count { it.isPendingOrNew }
    val reviewingCount = classifiedRequests.count {
        it.request.status.equals(UserRequestStatus.REVIEWING, true) ||
            it.request.status.equals(UserRequestStatus.REVIEWED, true)
    }
    val approvedCount = classifiedRequests.count { it.request.status.equals(UserRequestStatus.APPROVED, true) } +
        classifiedOrgMemberships.count { it.membership.status.equals(OrganizationMembershipStatus.APPROVED, true) }
    val rejectedCount = classifiedRequests.count { it.request.status.equals(UserRequestStatus.REJECTED, true) } +
        classifiedOrgMemberships.count { it.membership.status.equals(OrganizationMembershipStatus.REJECTED, true) }
    val suspendedCount = classifiedRequests.count { it.request.status.equals(UserRequestStatus.SUSPENDED, true) } +
        classifiedOrgMemberships.count { it.membership.status.equals(OrganizationMembershipStatus.SUSPENDED, true) }

    item(key = "req_hierarchy_kpi_strip") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MokAdminKpiTile(
                label = "همه",
                count = totalCount,
                accent = MokAdminPalette.Navy900,
                selected = selectedStatusFilter == "ALL",
                tag = "admin_req_kpi_ALL",
                onClick = { onSelectStatusFilter("ALL") },
                modifier = Modifier.weight(1f)
            )
            MokAdminKpiTile(
                label = "جدید",
                count = newCount,
                accent = MokAdminPalette.Warning,
                selected = selectedStatusFilter == UserRequestStatus.NEW,
                tag = "admin_req_kpi_NEW",
                onClick = { onSelectStatusFilter(UserRequestStatus.NEW) },
                modifier = Modifier.weight(1f)
            )
            MokAdminKpiTile(
                label = "در بررسی",
                count = reviewingCount,
                accent = MokAdminPalette.Warning,
                selected = selectedStatusFilter == UserRequestStatus.REVIEWING,
                tag = "admin_req_kpi_REVIEWING",
                onClick = { onSelectStatusFilter(UserRequestStatus.REVIEWING) },
                modifier = Modifier.weight(1f)
            )
            MokAdminKpiTile(
                label = "تأییدشده",
                count = approvedCount,
                accent = MokAdminPalette.Success,
                selected = selectedStatusFilter == UserRequestStatus.APPROVED,
                tag = "admin_req_kpi_APPROVED",
                onClick = { onSelectStatusFilter(UserRequestStatus.APPROVED) },
                modifier = Modifier.weight(1f)
            )
            MokAdminKpiTile(
                label = "ردشده",
                count = rejectedCount,
                accent = MokAdminPalette.Danger,
                selected = selectedStatusFilter == UserRequestStatus.REJECTED,
                tag = "admin_req_kpi_REJECTED",
                onClick = { onSelectStatusFilter(UserRequestStatus.REJECTED) },
                modifier = Modifier.weight(1f)
            )
            MokAdminKpiTile(
                label = "معلق",
                count = suspendedCount,
                accent = MokAdminPalette.Info,
                selected = selectedStatusFilter == UserRequestStatus.SUSPENDED,
                tag = "admin_req_kpi_SUSPENDED",
                onClick = { onSelectStatusFilter(UserRequestStatus.SUSPENDED) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    item(key = "req_hierarchy_body") {
        var selectedGroupFilter by remember { mutableStateOf("ALL") }
        var searchQuery by remember { mutableStateOf("") }
        var filterExpanded by remember { mutableStateOf(false) }
        val expandedCategories = remember { mutableStateMapOf<String, Boolean>() }
        val membershipKindFilter = remember { mutableStateMapOf<String, String>() }

        val normQuery = searchQuery.trim().lowercase()
        val filteredAll = allEntries.filter { entry ->
            matchesStatusFilter(entry, selectedStatusFilter) &&
                (normQuery.isEmpty() || entry.searchText.contains(normQuery))
        }

        val entriesByCategory: Map<String, List<UnifiedCategoryEntry>> = filteredAll.groupBy { entry ->
            when (entry) {
                is UnifiedCategoryEntry.RequestEntry -> entry.classification.categoryId
                is UnifiedCategoryEntry.OrgMembershipEntry -> entry.categoryId
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { MokText("جستجو با نام متقاضی، شماره تماس یا عنوان درخواست...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "پاک کردن جستجو")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_req_search_input")
            )

            // Status filter accordion
            MokAdminAccordionSection(
                title = "فیلتر وضعیت درخواست‌ها",
                subtitle = "وضعیت فعال: ${if (selectedStatusFilter == "ALL") "همه درخواست‌ها" else UserRequestStatus.labelFa(selectedStatusFilter)}",
                expanded = filterExpanded,
                onToggle = { filterExpanded = !filterExpanded },
                icon = Icons.Default.FilterList,
                headerTag = "admin_req_filter_accordion_header",
                contentPaddingDp = 10
            ) {
                val requestFilterOptions = UserRequestStatus.filterStatuses.map { (code, labelFa) ->
                    val cnt = allEntries.count { matchesStatusFilter(it, code) }
                    MokDropdownOption(
                        value = code,
                        label = labelFa,
                        count = cnt,
                        badgeColor = MokAdminPalette.Navy700,
                        testTag = "admin_req_filter_$code"
                    )
                }
                MokStandardDropdown(
                    label = "فیلتر وضعیت درخواست‌ها",
                    options = requestFilterOptions,
                    selectedValue = selectedStatusFilter,
                    onSelect = onSelectStatusFilter,
                    testTag = "admin_req_filter_dropdown"
                )
            }

            // Group filter chips (A / B / C / D)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedGroupFilter == "ALL",
                    onClick = { selectedGroupFilter = "ALL" },
                    label = { MokText("همه دسته‌ها (${JalaliCalendar.toPersianDigits(filteredAll.size.toString())})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MokAdminPalette.Navy900,
                        selectedLabelColor = MokAdminPalette.TextOnNavy
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_req_group_ALL")
                )
                AdminRequestCategories.groups.forEach { group ->
                    val groupCatIds = group.categories.map { it.id }.toSet()
                    val groupCount = groupCatIds.sumOf { entriesByCategory[it]?.size ?: 0 }
                    FilterChip(
                        selected = selectedGroupFilter == group.id,
                        onClick = { selectedGroupFilter = group.id },
                        label = { MokText("${group.titleFa} (${JalaliCalendar.toPersianDigits(groupCount.toString())})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MokAdminPalette.Navy900,
                            selectedLabelColor = MokAdminPalette.TextOnNavy
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_req_group_${group.id}")
                    )
                }
            }

            val visibleGroups = AdminRequestCategories.groups.filter {
                selectedGroupFilter == "ALL" || it.id == selectedGroupFilter
            }

            visibleGroups.forEach { group ->
                val groupEntriesCount = group.categories.sumOf { entriesByCategory[it.id]?.size ?: 0 }
                val groupNewCount = group.categories.sumOf { cat ->
                    entriesByCategory[cat.id]?.count { it.isPendingOrNew } ?: 0
                }
                val isGroupExpanded = expandedCategories[group.id] ?: (groupEntriesCount > 0 || selectedGroupFilter != "ALL")

                MokAdminAccordionSection(
                    title = group.titleFa,
                    subtitle = "${JalaliCalendar.toPersianDigits(group.categories.size.toString())} زیرمجموعه • ${JalaliCalendar.toPersianDigits(groupEntriesCount.toString())} درخواست",
                    expanded = isGroupExpanded,
                    onToggle = { expandedCategories[group.id] = !isGroupExpanded },
                    icon = groupIcon(group.id),
                    countBadge = groupEntriesCount,
                    alertBadgeCount = groupNewCount,
                    headerTag = "admin_req_group_header_${group.id}",
                    contentPaddingDp = 8
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.categories.forEach { cat ->
                            val catEntries = entriesByCategory[cat.id].orEmpty()
                            val catNewCount = catEntries.count { it.isPendingOrNew }
                            val isCatExpanded = expandedCategories[cat.id] ?: (catEntries.isNotEmpty() && group.id == AdminRequestCategories.GROUP_MEMBERSHIP)

                            HierarchicalCategoryCard(
                                category = cat,
                                entries = catEntries,
                                newCount = catNewCount,
                                expanded = isCatExpanded,
                                onToggle = { expandedCategories[cat.id] = !isCatExpanded },
                                activeDualKindFilter = membershipKindFilter[cat.id] ?: "ALL",
                                onSelectDualKindFilter = { membershipKindFilter[cat.id] = it },
                                onOpenRequestDetail = onOpenRequestDetail,
                                onOpenOrgMembershipDetail = onOpenOrgMembershipDetail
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
private fun HierarchicalCategoryCard(
    category: AdminRequestCategories.CategorySpec,
    entries: List<UnifiedCategoryEntry>,
    newCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    activeDualKindFilter: String,
    onSelectDualKindFilter: (String) -> Unit,
    onOpenRequestDetail: (UserRequest) -> Unit,
    onOpenOrgMembershipDetail: (OrganizationMembershipItem) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(1.dp, if (expanded) MokAdminPalette.Navy700.copy(alpha = 0.4f) else MokAdminPalette.Border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_req_cat_card_${category.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(MokAdminPalette.SurfaceAlt)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    MokText(
                        text = category.titleFa,
                        style = MokTypography.adminSectionTitle,
                        color = MokAdminPalette.Navy900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (category.supportsDualKinds) {
                        val smartCnt = entries.count { it.isSmartProfile }
                        val directCnt = entries.size - smartCnt
                        MokText(
                            text = "پروفایل هوشمند: ${JalaliCalendar.toPersianDigits(smartCnt.toString())} • عضویت مستقیم: ${JalaliCalendar.toPersianDigits(directCnt.toString())}",
                            style = MokTypography.bodySupporting,
                            color = MokAdminPalette.TextMuted
                        )
                    }
                }
                if (newCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MokAdminPalette.WarningBg,
                        border = BorderStroke(0.7.dp, MokAdminPalette.WarningBorder)
                    ) {
                        MokText(
                            text = "${JalaliCalendar.toPersianDigits(newCount.toString())} جدید",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.Warning,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MokAdminPalette.Navy50
                ) {
                    MokText(
                        text = JalaliCalendar.toPersianDigits(entries.size.toString()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MokAdminPalette.Navy900,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "بستن دسته" else "باز کردن دسته",
                    tint = MokAdminPalette.Navy700
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MokAdminPalette.Border, thickness = 0.7.dp)

                    if (category.supportsDualKinds) {
                        val smartCount = entries.count { it.isSmartProfile }
                        val directCount = entries.size - smartCount
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = activeDualKindFilter == "ALL",
                                onClick = { onSelectDualKindFilter("ALL") },
                                label = { MokText("همه (${JalaliCalendar.toPersianDigits(entries.size.toString())})") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = activeDualKindFilter == AdminRequestCategories.SUBTYPE_SMART_PROFILE,
                                onClick = { onSelectDualKindFilter(AdminRequestCategories.SUBTYPE_SMART_PROFILE) },
                                label = { MokText("تکمیل پروفایل هوشمند (${JalaliCalendar.toPersianDigits(smartCount.toString())})") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_req_kind_smart_${category.id}")
                            )
                            FilterChip(
                                selected = activeDualKindFilter == AdminRequestCategories.SUBTYPE_DIRECT_MEMBERSHIP,
                                onClick = { onSelectDualKindFilter(AdminRequestCategories.SUBTYPE_DIRECT_MEMBERSHIP) },
                                label = { MokText("درخواست مستقیم عضویت (${JalaliCalendar.toPersianDigits(directCount.toString())})") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_req_kind_direct_${category.id}")
                            )
                        }
                        val filteredDual = entries.filter { entry ->
                            when (activeDualKindFilter) {
                                AdminRequestCategories.SUBTYPE_SMART_PROFILE -> entry.isSmartProfile
                                AdminRequestCategories.SUBTYPE_DIRECT_MEMBERSHIP -> !entry.isSmartProfile
                                else -> true
                            }
                        }
                        CategoryEntriesList(
                            entries = filteredDual,
                            emptyMessage = "درخواستی در این بخش ثبت نشده است.",
                            onOpenRequestDetail = onOpenRequestDetail,
                            onOpenOrgMembershipDetail = onOpenOrgMembershipDetail,
                            showKindLabel = true
                        )
                    } else if (category.subcategories.size > 1) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            category.subcategories.forEach { sub ->
                                val subEntries = entries.filter { entry ->
                                    entry is UnifiedCategoryEntry.RequestEntry &&
                                        entry.classification.subcategoryId == sub.id
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MokAdminPalette.SurfaceAlt,
                                    border = BorderStroke(0.7.dp, MokAdminPalette.Border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            MokText(
                                                text = sub.titleFa,
                                                style = MokTypography.adminLabel,
                                                color = MokAdminPalette.Navy800
                                            )
                                            MokText(
                                                text = "${JalaliCalendar.toPersianDigits(subEntries.size.toString())} مورد",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MokAdminPalette.TextMuted
                                            )
                                        }
                                        CategoryEntriesList(
                                            entries = subEntries,
                                            emptyMessage = "هنوز درخواستی در زیربخش «${sub.titleFa}» ثبت نشده است.",
                                            onOpenRequestDetail = onOpenRequestDetail,
                                            onOpenOrgMembershipDetail = onOpenOrgMembershipDetail
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        CategoryEntriesList(
                            entries = entries,
                            emptyMessage = "هنوز درخواستی در دسته «${category.titleFa}» ثبت نشده است.",
                            onOpenRequestDetail = onOpenRequestDetail,
                            onOpenOrgMembershipDetail = onOpenOrgMembershipDetail
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryEntriesList(
    entries: List<UnifiedCategoryEntry>,
    emptyMessage: String,
    onOpenRequestDetail: (UserRequest) -> Unit,
    onOpenOrgMembershipDetail: (OrganizationMembershipItem) -> Unit,
    showKindLabel: Boolean = false
) {
    if (entries.isEmpty()) {
        MokText(
            text = emptyMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MokAdminPalette.TextMuted,
            modifier = Modifier.padding(12.dp)
        )
        return
    }
    CompactRequestsListHeader()
    entries.forEachIndexed { idx, entry ->
        when (entry) {
            is UnifiedCategoryEntry.RequestEntry -> {
                val req = entry.request
                val displayName = if (showKindLabel) {
                    val kindTag = if (entry.isSmartProfile) "[پروفایل هوشمند]" else "[عضویت مستقیم]"
                    "${req.userName.ifBlank { "بدون نام" }} $kindTag"
                } else {
                    req.userName
                }
                CompactAdminRequestRow(
                    applicantName = displayName,
                    phoneNumber = req.phone,
                    statusLabel = UserRequestStatus.labelFa(req.status),
                    rawStatus = req.status,
                    zebraAlt = idx % 2 == 1,
                    onClick = { onOpenRequestDetail(req) },
                    modifier = Modifier.testTag("admin_req_row_${req.id.trim().ifBlank { idx.toString() }}")
                )
            }
            is UnifiedCategoryEntry.OrgMembershipEntry -> {
                val mem = entry.membership
                val displayName = if (showKindLabel) {
                    "${entry.applicantName} [عضویت مستقیم]"
                } else {
                    entry.applicantName
                }
                CompactAdminRequestRow(
                    applicantName = displayName,
                    phoneNumber = entry.phone,
                    statusLabel = OrganizationMembershipStatus.labelFa(mem.status),
                    rawStatus = mem.status,
                    zebraAlt = idx % 2 == 1,
                    onClick = { onOpenOrgMembershipDetail(mem) },
                    modifier = Modifier.testTag("admin_org_mem_row_${mem.id}")
                )
            }
        }
    }
}
