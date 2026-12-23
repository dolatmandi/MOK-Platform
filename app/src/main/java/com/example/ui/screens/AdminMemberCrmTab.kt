package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.CrmFilterQuery
import com.example.data.model.CrmMemberRecord
import com.example.data.model.CrmMembersPage
import com.example.data.model.DuplicatePhoneGroup
import com.example.data.model.DuplicatePhoneScanResult
import com.example.data.model.UNIFIED_DAY_MS
import com.example.data.model.UnifiedUserSubscriptionCountdown
import com.example.data.model.XlsxExportDataset
import com.example.ui.components.MokAdminAccordionSection
import com.example.ui.components.MokAdminKpiTile
import com.example.ui.components.MokAdminStatusBadge
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokTypography
import com.example.util.JalaliCalendar
import com.example.util.ServerClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class PendingBulkConfirm(
    val action: String,
    val title: String,
    val message: String,
    val durationDays: Int = 30
)

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminMemberCrmSection(
    page: CrmMembersPage,
    query: CrmFilterQuery,
    isLoading: Boolean,
    selectedUserIds: Set<String>,
    canManageUsers: Boolean,
    canManageMemberships: Boolean,
    canSendNotifications: Boolean,
    onQueryChange: ((CrmFilterQuery) -> CrmFilterQuery) -> Unit,
    onRefresh: () -> Unit,
    onToggleSelectUser: (String) -> Unit,
    onSelectAllVisible: (Boolean) -> Unit,
    onClearSelection: () -> Unit,
    onOpenMemberDetail: (CrmMemberRecord) -> Unit,
    onExecuteBulkAction: (userIds: List<String>, action: String, durationDays: Int, note: String) -> Unit,
    onSendTargetedNotifToSelected: (List<CrmMemberRecord>) -> Unit,
    duplicateScan: DuplicatePhoneScanResult = DuplicatePhoneScanResult(),
    onMergeDuplicateUsers: (
        primaryUserId: String,
        secondaryUserId: String,
        resolvedPhone: String,
        reason: String
    ) -> Unit = { _, _, _, _ -> },
    onExportXlsx: (XlsxExportDataset) -> Unit = {},
    byUserCountdown: Map<String, UnifiedUserSubscriptionCountdown> = emptyMap(),
    serverTimeMs: Long = 0L,
    onOpenCreateUserDialog: (() -> Unit)? = null
) {
    item(key = "crm_header_kpis") {
        var showDuplicateDialog by remember { mutableStateOf(false) }
        var toolsExpanded by remember { mutableStateOf(false) }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MokAdminPalette.Surface,
                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            MokText(
                                text = "تمامی کاربران MOK",
                                style = MokTypography.cardTitle,
                                color = MokAdminPalette.Navy900,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("crm_section_title")
                            )
                            val matchedDisplay = if (page.summary.matchedCount > 0 || page.total > 0) {
                                val m = if (page.summary.matchedCount > 0) page.summary.matchedCount else page.total
                                "نتیجه منطبق: ${JalaliCalendar.toPersianDigits(m.toString())} از ${JalaliCalendar.toPersianDigits(page.summary.totalUsers.coerceAtLeast(m).toString())} کاربر"
                            } else {
                                "جدول فشرده کاربران، شماره‌ها، پروفایل و اشتراک‌ها"
                            }
                            MokText(
                                text = matchedDisplay,
                                style = MokTypography.bodySupporting,
                                color = MokAdminPalette.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("crm_matched_count_label")
                            )
                        }
                        if (duplicateScan.totalDuplicatePhones > 0 && canManageUsers) {
                            OutlinedButton(
                                onClick = { showDuplicateDialog = true },
                                border = BorderStroke(1.dp, MokAdminPalette.Danger.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .padding(end = 4.dp)
                                    .testTag("crm_review_duplicates_btn")
                            ) {
                                Icon(
                                    Icons.Default.MergeType,
                                    contentDescription = "بررسی شماره‌های تکراری",
                                    tint = MokAdminPalette.Danger,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                MokText(
                                    text = "${JalaliCalendar.toPersianDigits(duplicateScan.totalDuplicatePhones.toString())} تکراری",
                                    color = MokAdminPalette.Danger,
                                    style = MokTypography.buttonSecondary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("crm_refresh_btn")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MokAdminPalette.Navy700
                                )
                            } else {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "بروزرسانی فهرست کاربران",
                                    tint = MokAdminPalette.Navy800
                                )
                            }
                        }
                    }

                    if (canManageUsers && onOpenCreateUserDialog != null) {
                        Button(
                            onClick = onOpenCreateUserDialog,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MokAdminPalette.Navy800,
                                contentColor = MokAdminPalette.TextOnNavy
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("crm_create_user_profile_btn")
                        ) {
                            Icon(
                                Icons.Default.PersonAdd,
                                contentDescription = "ایجاد کاربر یا پروفایل",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            MokText(
                                text = "ایجاد کاربر / تشکیل پروفایل جدید",
                                style = MokTypography.buttonSecondary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // Compact White & Navy KPI Summary Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MokAdminKpiTile(
                    label = "کل کاربران",
                    count = page.summary.totalUsers,
                    accent = MokAdminPalette.Navy800,
                    selected = query.accountCategory == "ALL" && query.accountStatus == "ALL" && query.membershipStatus == "ALL",
                    tag = "crm_kpi_total",
                    onClick = { onQueryChange { CrmFilterQuery(includeAdmins = true, pageSize = it.pageSize) } }
                )
                MokAdminKpiTile(
                    label = "اعضای فعال",
                    count = page.summary.activeMemberships,
                    accent = MokAdminPalette.Success,
                    selected = query.accountCategory == "ACTIVE_MEMBERS",
                    tag = "crm_kpi_active_members",
                    onClick = { onQueryChange { it.copy(accountCategory = if (it.accountCategory == "ACTIVE_MEMBERS") "ALL" else "ACTIVE_MEMBERS", page = 1) } }
                )
                MokAdminKpiTile(
                    label = "مدیران RBAC",
                    count = page.summary.adminsCount,
                    accent = MokAdminPalette.Navy700,
                    selected = query.accountCategory == "ADMINS",
                    tag = "crm_kpi_admins",
                    onClick = { onQueryChange { it.copy(accountCategory = if (it.accountCategory == "ADMINS") "ALL" else "ADMINS", includeAdmins = true, page = 1) } }
                )
                MokAdminKpiTile(
                    label = "کاربران عادی",
                    count = page.summary.ordinaryUsers,
                    accent = MokAdminPalette.TextSecondary,
                    selected = query.accountCategory == "ORDINARY_USERS",
                    tag = "crm_kpi_ordinary_users",
                    onClick = { onQueryChange { it.copy(accountCategory = if (it.accountCategory == "ORDINARY_USERS") "ALL" else "ORDINARY_USERS", page = 1) } }
                )
                MokAdminKpiTile(
                    label = "در انتظار",
                    count = page.summary.pendingMemberships,
                    accent = MokAdminPalette.Warning,
                    selected = query.membershipStatus == "PENDING",
                    tag = "crm_kpi_pending_memberships",
                    onClick = { onQueryChange { it.copy(membershipStatus = if (it.membershipStatus == "PENDING") "ALL" else "PENDING", page = 1) } }
                )
                MokAdminKpiTile(
                    label = "شماره تکراری",
                    count = duplicateScan.totalDuplicatePhones.coerceAtLeast(page.summary.duplicatePhoneGroupsCount),
                    accent = MokAdminPalette.Danger,
                    selected = query.accountCategory == "DUPLICATE_PHONE",
                    tag = "crm_kpi_duplicate_phones",
                    onClick = { onQueryChange { it.copy(accountCategory = if (it.accountCategory == "DUPLICATE_PHONE") "ALL" else "DUPLICATE_PHONE", includeAdmins = true, page = 1) } }
                )
                MokAdminKpiTile(
                    label = "حساب معلق",
                    count = page.summary.suspendedAccounts,
                    accent = MokAdminPalette.Info,
                    selected = query.accountStatus == "SUSPENDED",
                    tag = "crm_kpi_suspended_accounts",
                    onClick = { onQueryChange { it.copy(accountStatus = if (it.accountStatus == "SUSPENDED") "ALL" else "SUSPENDED", page = 1) } }
                )
            }

            // Collapsible Tools & Export Accordion (default collapsed)
            MokAdminAccordionSection(
                title = "ابزارهای خروجی Excel و بررسی شماره‌های تکراری",
                expanded = toolsExpanded,
                onToggle = { toolsExpanded = !toolsExpanded },
                icon = Icons.Default.TableView,
                alertBadgeCount = if (canManageUsers) duplicateScan.totalDuplicatePhones else 0,
                headerTag = "crm_tools_accordion_header",
                contentPaddingDp = 10
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onExportXlsx(XlsxExportDataset.USERS) },
                        border = BorderStroke(1.dp, MokAdminPalette.Success),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_export_users_xlsx_btn")
                    ) {
                        Icon(Icons.Default.TableView, contentDescription = "خروجی اکسل کاربران", tint = MokAdminPalette.Success, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("خروجی Excel کاربران", color = MokAdminPalette.Success, style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                    }
                    OutlinedButton(
                        onClick = { onExportXlsx(XlsxExportDataset.ADMINS) },
                        border = BorderStroke(1.dp, MokAdminPalette.Navy700),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_export_admins_xlsx_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "خروجی اکسل مدیران", tint = MokAdminPalette.Navy700, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("خروجی Excel مدیران", color = MokAdminPalette.Navy700, style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                    }
                    if (duplicateScan.totalDuplicatePhones > 0 && canManageUsers) {
                        Button(
                            onClick = { showDuplicateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger, contentColor = MokAdminPalette.TextOnNavy),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.MergeType, contentDescription = "بررسی و ادغام دستی شماره‌های تکراری", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            MokText(
                                "بررسی ${JalaliCalendar.toPersianDigits(duplicateScan.totalDuplicatePhones.toString())} شماره تکراری",
                                style = MokTypography.buttonSecondary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        if (showDuplicateDialog) {
            DuplicatePhoneManualMergeDialog(
                scan = duplicateScan,
                onDismiss = { showDuplicateDialog = false },
                onConfirmMerge = { primaryId, secondaryId, phone, reason ->
                    onMergeDuplicateUsers(primaryId, secondaryId, phone, reason)
                    showDuplicateDialog = false
                }
            )
        }
    }

    item(key = "crm_search_and_filters") {
        CrmSearchAndFiltersCard(
            query = query,
            page = page,
            onQueryChange = onQueryChange
        )
    }

    if (selectedUserIds.isNotEmpty()) {
        item(key = "crm_bulk_actions") {
            CrmBulkActionsBar(
                selectedMembers = page.members.filter { it.userId in selectedUserIds },
                selectedCount = selectedUserIds.size,
                canManageUsers = canManageUsers,
                canManageMemberships = canManageMemberships,
                canSendNotifications = canSendNotifications,
                onClearSelection = onClearSelection,
                onExecuteBulkAction = { action, days, note ->
                    onExecuteBulkAction(selectedUserIds.toList(), action, days, note)
                },
                onSendTargetedNotif = {
                    val matched = page.members.filter { it.userId in selectedUserIds }
                    onSendTargetedNotifToSelected(matched)
                }
            )
        }
    }

    item(key = "crm_spreadsheet_table_card") {
        CrmSpreadsheetTableCard(
            page = page,
            query = query,
            selectedUserIds = selectedUserIds,
            onToggleSort = { col ->
                onQueryChange { cur ->
                    val nextDir = if (cur.sortBy == col && cur.sortDir == "asc") "desc" else "asc"
                    cur.copy(sortBy = col, sortDir = nextDir, page = 1)
                }
            },
            onToggleSelectAllVisible = onSelectAllVisible,
            onToggleSelectUser = onToggleSelectUser,
            onRowClick = onOpenMemberDetail,
            onPageChange = { newPage -> onQueryChange { it.copy(page = newPage) } },
            byUserCountdown = byUserCountdown,
            serverTimeMs = serverTimeMs
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrmSearchAndFiltersCard(
    query: CrmFilterQuery,
    page: CrmMembersPage,
    onQueryChange: ((CrmFilterQuery) -> CrmFilterQuery) -> Unit
) {
    var searchDraft by remember(query.q) { mutableStateOf(query.q) }
    // Collapsible by default to keep admin workspace clean and compact
    var filtersExpanded by remember { mutableStateOf(false) }
    var showCommunityMenu by remember { mutableStateOf(false) }

    val activeFilterCount = remember(query) {
        var c = 0
        if (query.accountCategory != "ALL") c++
        if (query.sectionType != "ALL") c++
        if (query.sectionId.isNotBlank()) c++
        if (query.membershipStatus != "ALL") c++
        if (query.accountStatus != "ALL") c++
        if (query.subscriptionFilter != "ALL") c++
        if (query.profileStatusFilter != "ALL") c++
        if (query.registeredFrom.isNotBlank()) c++
        if (query.inactiveDaysMin.isNotBlank()) c++
        c
    }

    val communityOptions = remember(query.sectionType, page.facets) {
        when (query.sectionType.uppercase()) {
            "ORGANIZATION" -> page.facets.organizations
            "HOUSE" -> page.facets.houses
            "CLUB" -> page.facets.clubs
            "HALL" -> page.facets.halls
            else -> page.facets.organizations + page.facets.houses + page.facets.clubs + page.facets.halls
        }
    }
    val selectedCommunityTitle = communityOptions.firstOrNull { it.id == query.sectionId }?.title ?: "همه مقصدها / جوامع"

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = searchDraft,
            onValueChange = {
                searchDraft = it
                onQueryChange { cur -> cur.copy(q = it, page = 1) }
            },
            placeholder = { MokText("جست‌وجو بر اساس نام، نام خانوادگی، شماره تماس، نام کاربری، شهر یا ساز...", style = MokTypography.bodySecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجوی عضو", tint = MokAdminPalette.Navy700, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MokAdminPalette.Surface, RoundedCornerShape(8.dp))
                .testTag("crm_search_input")
        )

        // Quick Sort Preset Strip (server-side sorting across entire user set)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple("JOIN_NEWEST", "desc", "جدیدترین عضویت"),
                Triple("JOIN_OLDEST", "asc", "قدیمی‌ترین عضویت"),
                Triple("ALPHABETICAL_ASC", "asc", "الف ← ی"),
                Triple("ALPHABETICAL_DESC", "desc", "ی ← الف"),
                Triple("EXPIRY_NEAREST", "asc", "نزدیک‌ترین انقضا"),
                Triple("EXPIRY_RECENTLY_EXPIRED", "desc", "تازه‌منقضی‌شده"),
                Triple("LAST_ACTIVITY_DESC", "desc", "آخرین فعالیت")
            ).forEach { (sortKey, sortDir, lbl) ->
                val isSelected = query.sortBy == sortKey ||
                    (sortKey == "ALPHABETICAL_ASC" && query.sortBy == "fullName" && query.sortDir == "asc") ||
                    (sortKey == "ALPHABETICAL_DESC" && query.sortBy == "fullName" && query.sortDir == "desc") ||
                    (sortKey == "JOIN_NEWEST" && query.sortBy == "createdAt" && query.sortDir == "desc") ||
                    (sortKey == "JOIN_OLDEST" && query.sortBy == "createdAt" && query.sortDir == "asc")
                FilterChip(
                    selected = isSelected,
                    onClick = { onQueryChange { it.copy(sortBy = sortKey, sortDir = sortDir, page = 1) } },
                    label = { MokText(lbl, style = MokTypography.chipLabel) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("crm_sort_preset_$sortKey")
                )
            }
            if (activeFilterCount > 0 || query.q.isNotBlank()) {
                TextButton(
                    onClick = {
                        searchDraft = ""
                        onQueryChange { CrmFilterQuery(pageSize = it.pageSize) }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("crm_quick_reset_filters_btn")
                ) {
                    MokText("پاک‌کردن فیلترها", color = MokAdminPalette.Danger, style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                }
            }
        }

        MokAdminAccordionSection(
            title = "فیلترهای پیشرفته کاربران، پروفایل و انقضای اشتراک",
            expanded = filtersExpanded,
            onToggle = { filtersExpanded = !filtersExpanded },
            icon = Icons.Default.FilterList,
            countBadge = activeFilterCount.takeIf { it > 0 },
            headerTag = "crm_toggle_filters_btn",
            contentPaddingDp = 10
        ) {
            MokText("وضعیت اشتراک و انقضا:", style = MokTypography.adminLabel, color = MokAdminPalette.Navy900, fontWeight = FontWeight.Normal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "ALL" to "همه اشتراک‌ها",
                    "ACTIVE" to "اشتراک فعال",
                    "EXPIRING_7" to "تا ۷ روز آینده (${JalaliCalendar.toPersianDigits(page.summary.expiring7Count.toString())})",
                    "EXPIRING_15" to "تا ۱۵ روز آینده (${JalaliCalendar.toPersianDigits(page.summary.expiring15Count.toString())})",
                    "EXPIRING_30" to "تا ۳۰ روز آینده (${JalaliCalendar.toPersianDigits(page.summary.expiring30Count.toString())})",
                    "EXPIRED" to "منقضی‌شده (${JalaliCalendar.toPersianDigits(page.summary.expiredSubscriptionCount.toString())})",
                    "NO_SUBSCRIPTION" to "بدون اشتراک"
                ).forEach { (subKey, lbl) ->
                    FilterChip(
                        selected = query.subscriptionFilter == subKey,
                        onClick = { onQueryChange { it.copy(subscriptionFilter = subKey, page = 1) } },
                        label = { MokText(lbl, style = MokTypography.chipLabel) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("crm_filter_subscription_$subKey")
                    )
                }
            }

            MokText("وضعیت تشکیل پروفایل:", style = MokTypography.adminLabel, color = MokAdminPalette.Navy900, fontWeight = FontWeight.Normal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "ALL" to "همه کاربران",
                    "CREATED" to "دارای پروفایل (${JalaliCalendar.toPersianDigits(page.summary.profileCreatedCount.toString())})",
                    "NOT_CREATED" to "بدون پروفایل (${JalaliCalendar.toPersianDigits(page.summary.profileMissingCount.toString())})"
                ).forEach { (profKey, lbl) ->
                    FilterChip(
                        selected = query.profileStatusFilter == profKey,
                        onClick = { onQueryChange { it.copy(profileStatusFilter = profKey, page = 1) } },
                        label = { MokText(lbl, style = MokTypography.chipLabel) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("crm_filter_profile_$profKey")
                    )
                }
            }

            MokText("نوع عضویت و حساب:", style = MokTypography.adminLabel, color = MokAdminPalette.Navy900, fontWeight = FontWeight.Normal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "ALL" to "همه کاربران",
                    "ACTIVE_MEMBERS" to "اعضای فعال",
                    "ORDINARY_USERS" to "کاربران عادی",
                    "ADMINS" to "مدیران RBAC",
                    "PENDING_OR_EXPIRED" to "در انتظار/منقضی/لغو",
                    "DUPLICATE_PHONE" to "شماره تکراری"
                ).forEach { (catKey, lbl) ->
                    FilterChip(
                        selected = query.accountCategory == catKey,
                        onClick = {
                            onQueryChange {
                                it.copy(accountCategory = catKey, includeAdmins = true, page = 1)
                            }
                        },
                        label = { MokText(lbl, style = MokTypography.chipLabel) },
                        modifier = Modifier.testTag("crm_filter_category_$catKey")
                    )
                }
            }

            MokText("دسته‌بندی بخش MOK:", style = MokTypography.adminLabel, color = MokAdminPalette.Navy900, fontWeight = FontWeight.Normal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "ALL" to "همه بخش‌ها",
                    "ORGANIZATION" to "تشکل‌ها",
                    "HOUSE" to "خانه‌ها",
                    "CLUB" to "کلوب‌ها",
                    "HALL" to "تالارها",
                    "SMART_MEMBERSHIP" to "عضویت هوشمند"
                ).forEach { (key, lbl) ->
                    FilterChip(
                        selected = query.sectionType == key,
                        onClick = { onQueryChange { it.copy(sectionType = key, sectionId = "", page = 1) } },
                        label = { MokText(lbl, style = MokTypography.chipLabel) },
                        modifier = Modifier.testTag("crm_filter_section_type_$key")
                    )
                }
            }

            if (communityOptions.isNotEmpty()) {
                Box {
                    OutlinedButton(
                        onClick = { showCommunityMenu = true },
                        border = BorderStroke(0.8.dp, MokAdminPalette.BorderStrong),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("crm_filter_community_dropdown")
                    ) {
                        MokText("مقصد انتخابی: $selectedCommunityTitle", color = MokAdminPalette.TextPrimary, style = MokTypography.buttonSecondary)
                    }
                    DropdownMenu(
                        expanded = showCommunityMenu,
                        onDismissRequest = { showCommunityMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { MokText("همه مقصدها / جوامع") },
                            onClick = {
                                showCommunityMenu = false
                                onQueryChange { it.copy(sectionId = "", page = 1) }
                            }
                        )
                        communityOptions.distinctBy { it.id }.forEach { opt ->
                            DropdownMenuItem(
                                text = { MokText(opt.title) },
                                onClick = {
                                    showCommunityMenu = false
                                    onQueryChange { it.copy(sectionId = opt.id, page = 1) }
                                }
                            )
                        }
                    }
                }
            }

            MokText("وضعیت تأیید کارشناسی و حساب:", style = MokTypography.adminLabel, color = MokAdminPalette.Navy900, fontWeight = FontWeight.Normal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "ALL" to "همه عضویت‌ها",
                    "ACTIVE" to "تأییدشده/فعال",
                    "PENDING" to "در انتظار",
                    "SUSPENDED" to "معلق",
                    "REJECTED" to "ردشده"
                ).forEach { (st, lbl) ->
                    FilterChip(
                        selected = query.membershipStatus == st,
                        onClick = { onQueryChange { it.copy(membershipStatus = st, page = 1) } },
                        label = { MokText(lbl, style = MokTypography.chipLabel) },
                        modifier = Modifier.testTag("crm_filter_membership_$st")
                    )
                }
                listOf(
                    "INACTIVE" to "کم‌فعال",
                    "SUSPENDED" to "حساب مسدود"
                ).forEach { (st, lbl) ->
                    FilterChip(
                        selected = query.accountStatus == st,
                        onClick = { onQueryChange { it.copy(accountStatus = if (it.accountStatus == st) "ALL" else st, page = 1) } },
                        label = { MokText(lbl, style = MokTypography.chipLabel) },
                        modifier = Modifier.testTag("crm_filter_account_$st")
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(
                    selected = query.registeredFrom.isNotBlank(),
                    onClick = {
                        val sevenDaysAgoIso = isoDateDaysAgo(7)
                        onQueryChange {
                            it.copy(registeredFrom = if (it.registeredFrom.isBlank()) sevenDaysAgoIso else "", page = 1)
                        }
                    },
                    label = { MokText("ثبت‌نام ۷ روز اخیر", style = MokTypography.chipLabel) },
                    modifier = Modifier.testTag("crm_filter_reg_7d")
                )
                FilterChip(
                    selected = query.inactiveDaysMin == "30",
                    onClick = {
                        onQueryChange {
                            it.copy(inactiveDaysMin = if (it.inactiveDaysMin == "30") "" else "30", page = 1)
                        }
                    },
                    label = { MokText("غیرفعال >=۳۰ روز", style = MokTypography.chipLabel) },
                    modifier = Modifier.testTag("crm_filter_inactive_30d")
                )
                TextButton(
                    onClick = {
                        searchDraft = ""
                        onQueryChange { CrmFilterQuery(pageSize = it.pageSize) }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_reset_filters_btn")
                ) {
                    MokText("پاک‌کردن فیلترها", color = MokAdminPalette.Danger, style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrmBulkActionsBar(
    selectedMembers: List<CrmMemberRecord>,
    selectedCount: Int,
    canManageUsers: Boolean,
    canManageMemberships: Boolean,
    canSendNotifications: Boolean,
    onClearSelection: () -> Unit,
    onExecuteBulkAction: (action: String, durationDays: Int, note: String) -> Unit,
    onSendTargetedNotif: () -> Unit
) {
    var pendingConfirm by remember { mutableStateOf<PendingBulkConfirm?>(null) }
    var bulkNote by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MokAdminPalette.Navy900,
        border = BorderStroke(1.dp, MokAdminPalette.Navy600),
        modifier = Modifier.fillMaxWidth().testTag("crm_bulk_bar")
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = "${JalaliCalendar.toPersianDigits(selectedCount.toString())} کاربر انتخاب شده است",
                    style = MokTypography.adminSectionTitle,
                    color = MokAdminPalette.TextOnNavy
                )
                TextButton(
                    onClick = onClearSelection,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    MokText("لغو انتخاب", color = MokAdminPalette.TextOnNavyMuted, style = MokTypography.buttonSecondary)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canManageUsers) {
                    Button(
                        onClick = {
                            pendingConfirm = PendingBulkConfirm(
                                action = "ACTIVATE_USERS",
                                title = "تأیید فعال‌سازی گروهی",
                                message = "حساب کاربری $selectedCount عضو انتخاب‌شده فعال شود؟"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Success, contentColor = MokAdminPalette.TextOnNavy),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_bulk_activate_users_btn")
                    ) { MokText("فعال‌سازی حساب‌ها", style = MokTypography.buttonSecondary) }
                    Button(
                        onClick = {
                            pendingConfirm = PendingBulkConfirm(
                                action = "SUSPEND_USERS",
                                title = "تأیید تعلیق گروهی",
                                message = "حساب کاربری $selectedCount عضو انتخاب‌شده معلق شود؟ این اقدام در گزارش ممیزی ثبت می‌شود."
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger, contentColor = MokAdminPalette.TextOnNavy),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_bulk_suspend_users_btn")
                    ) { MokText("تعلیق حساب‌ها", style = MokTypography.buttonSecondary) }
                }
                if (canManageMemberships) {
                    Button(
                        onClick = {
                            pendingConfirm = PendingBulkConfirm(
                                action = "APPROVE_PENDING_MEMBERSHIPS",
                                title = "تأیید گروهی عضویت‌های معلق",
                                message = "تمامی درخواست‌های عضویت معلق مربوط به $selectedCount عضو انتخاب‌شده تأیید شوند؟"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Info, contentColor = MokAdminPalette.TextOnNavy),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_bulk_approve_memberships_btn")
                    ) { MokText("تأیید عضویت‌های معلق", style = MokTypography.buttonSecondary) }
                }
                if (canSendNotifications) {
                    OutlinedButton(
                        onClick = onSendTargetedNotif,
                        border = BorderStroke(1.dp, MokAdminPalette.TextOnNavyMuted),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_bulk_notify_btn")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MokAdminPalette.TextOnNavy, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("اعلان هدفمند", color = MokAdminPalette.TextOnNavy, style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }

    pendingConfirm?.let { confirm ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = MokAdminPalette.Surface,
            title = {
                MokText(
                    confirm.title,
                    color = MokAdminPalette.Navy900,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.testTag("crm_bulk_confirm_dialog")
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(confirm.message, color = MokAdminPalette.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    MokText(
                        text = "نمونه منتخبین: ${selectedMembers.take(3).joinToString("، ") { it.fullName }}",
                        style = MokTypography.bodySupporting,
                        color = MokAdminPalette.Navy700
                    )
                    OutlinedTextField(
                        value = bulkNote,
                        onValueChange = { bulkNote = it },
                        label = { MokText("علت یا یادداشت اقدام (ثبت در لاگ ممیزی)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirm = null
                        onExecuteBulkAction(confirm.action, confirm.durationDays, bulkNote)
                        bulkNote = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Navy800, contentColor = MokAdminPalette.TextOnNavy),
                    modifier = Modifier.testTag("crm_bulk_confirm_execute_btn")
                ) { MokText("تأیید و اجرا", fontWeight = FontWeight.Normal) }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { MokText("انصراف", color = MokAdminPalette.TextSecondary) }
            }
        )
    }
}

private data class ResolvedSubscriptionColumns(
    val membershipTypeLabel: String,
    val startDateText: String,
    val endDateText: String,
    val remainingDaysText: String,
    val remainingDaysStatus: String
)

private fun resolveSubscriptionColumns(
    member: CrmMemberRecord,
    countdown: UnifiedUserSubscriptionCountdown?,
    nowMs: Long
): ResolvedSubscriptionColumns {
    val latestMem = member.memberships
        .sortedWith(compareByDescending<com.example.data.model.CrmMembershipEntry> { it.status.equals("ACTIVE", true) }.thenByDescending { it.endAtMs })
        .firstOrNull()

    val startMs = member.subscriptionStartAtMs.takeIf { it > 0L }
        ?: countdown?.startAtMs?.takeIf { it > 0L }
        ?: latestMem?.startAtMs ?: 0L
    val endMs = member.subscriptionEndAtMs.takeIf { it > 0L }
        ?: countdown?.endAtMs?.takeIf { it > 0L }
        ?: latestMem?.endAtMs ?: 0L

    val startText = when {
        startMs > 0L -> JalaliCalendar.formatEpochJalaliDate(startMs)
        member.subscriptionStartAt.isNotBlank() -> formatCrmDate(member.subscriptionStartAt)
        latestMem?.startAt?.isNotBlank() == true -> formatCrmDate(latestMem.startAt)
        else -> "—"
    }
    val endText = when {
        endMs > 0L -> JalaliCalendar.formatEpochJalaliDate(endMs)
        member.subscriptionEndAt.isNotBlank() -> formatCrmDate(member.subscriptionEndAt)
        latestMem?.endAt?.isNotBlank() == true -> formatCrmDate(latestMem.endAt)
        else -> "—"
    }

    val effectiveNow = if (nowMs > 0L) nowMs else System.currentTimeMillis()
    val daysRem: Int? = when {
        member.subscriptionStatus == "EXPIRED" -> 0
        member.subscriptionEndAtMs > 0L -> ((member.subscriptionEndAtMs - effectiveNow) / UNIFIED_DAY_MS).toInt()
        member.subscriptionDaysRemaining > 0 -> member.subscriptionDaysRemaining
        countdown != null && endMs > 0L -> ((endMs - effectiveNow) / UNIFIED_DAY_MS).toInt()
        countdown != null && countdown.daysRemaining != 0 -> countdown.daysRemaining
        latestMem != null && endMs > 0L -> ((endMs - effectiveNow) / UNIFIED_DAY_MS).toInt()
        latestMem != null && latestMem.daysRemaining > 0 -> latestMem.daysRemaining
        else -> null
    }

    val (remText, remStatus) = when {
        daysRem == null -> if (member.membershipStatusSummary.equals("ACTIVE", true)) "دائمی" to "ACTIVE" else "—" to "NONE"
        daysRem <= 0 -> "منقضی" to "EXPIRED"
        daysRem <= 7 -> "${JalaliCalendar.toPersianDigits(daysRem.toString())} روز" to "EXPIRING_SOON"
        else -> "${JalaliCalendar.toPersianDigits(daysRem.toString())} روز" to "ACTIVE"
    }

    val memType = when {
        member.isAdminAccount -> member.roleLabel
        member.subscriptionTitle.isNotBlank() -> member.subscriptionTitle
        countdown != null && countdown.entitlementTitleFa.isNotBlank() -> countdown.entitlementTitleFa
        endMs > 0L || latestMem?.trackKey?.contains("30", true) == true -> "اشتراک ۳۰ روزه"
        member.activeMembershipCount > 0 -> "عضویت فعال"
        member.isOrdinaryUser -> "کاربر عادی"
        else -> member.roleLabel
    }

    return ResolvedSubscriptionColumns(
        membershipTypeLabel = memType,
        startDateText = startText,
        endDateText = endText,
        remainingDaysText = remText,
        remainingDaysStatus = remStatus
    )
}

@Composable
private fun CrmSpreadsheetTableCard(
    page: CrmMembersPage,
    query: CrmFilterQuery,
    selectedUserIds: Set<String>,
    onToggleSort: (String) -> Unit,
    onToggleSelectAllVisible: (Boolean) -> Unit,
    onToggleSelectUser: (String) -> Unit,
    onRowClick: (CrmMemberRecord) -> Unit,
    onPageChange: (Int) -> Unit,
    byUserCountdown: Map<String, UnifiedUserSubscriptionCountdown> = emptyMap(),
    serverTimeMs: Long = 0L
) {
    val allVisibleSelected = page.members.isNotEmpty() && page.members.all { it.userId in selectedUserIds }
    var compactCardMode by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.9.dp, MokAdminPalette.BorderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("crm_spreadsheet_table")
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Compact Table Toolbar (View Toggle + Horizontal Scroll Hint)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MokAdminPalette.SurfaceAlt)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = if (compactCardMode) {
                        "نمای فشرده موبایل • ${JalaliCalendar.toPersianDigits(page.members.size.toString())} ردیف"
                    } else {
                        "جدول اکسل (${JalaliCalendar.toPersianDigits(page.members.size.toString())} ردیف) • برای همه ستون‌ها افقی بکشید ↔"
                    },
                    style = MokTypography.bodySupporting,
                    color = MokAdminPalette.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { compactCardMode = !compactCardMode },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_table_view_toggle")
                ) {
                    Icon(
                        imageVector = if (compactCardMode) Icons.Default.TableView else Icons.Default.ViewAgenda,
                        contentDescription = null,
                        tint = MokAdminPalette.Navy700,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    MokText(
                        text = if (compactCardMode) "جدول اکسل" else "نمای کارتی",
                        style = MokTypography.badge,
                        fontWeight = FontWeight.Normal,
                        color = MokAdminPalette.Navy700
                    )
                }
            }
            HorizontalDivider(color = MokAdminPalette.Border, thickness = 0.7.dp)

            if (compactCardMode) {
                // Ultra-compact mobile card view fallback
                if (page.members.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        MokText("هیچ کاربری مطابق فیلترهای انتخابی یافت نشد.", style = MokTypography.bodySecondary, color = MokAdminPalette.TextMuted)
                    }
                } else {
                    page.members.forEachIndexed { idx, member ->
                        val isSelected = member.userId in selectedUserIds
                        val subCols = resolveSubscriptionColumns(member, byUserCountdown[member.userId], serverTimeMs)
                        val (memLbl, _) = crmMembershipStatusLabel(member.membershipStatusSummary)
                        val (accLbl, _) = crmAccountStatusLabel(member.accountActivityStatus)
                        Surface(
                            color = if (isSelected) MokAdminPalette.SurfaceSelected else if (idx % 2 == 0) MokAdminPalette.Surface else MokAdminPalette.SurfaceAlt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRowClick(member) }
                                .testTag("crm_member_row_${member.userId}")
                        ) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { onToggleSelectUser(member.userId) },
                                        modifier = Modifier.testTag("crm_row_checkbox_${member.userId}")
                                    )
                                    MokText(
                                        text = member.fullName.ifBlank { "—" },
                                        style = MokTypography.bodySecondary,
                                        fontWeight = FontWeight.Normal,
                                        color = MokAdminPalette.TextPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    MokAdminStatusBadge(memLbl, member.membershipStatusSummary)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        MokText(JalaliCalendar.toPersianDigits(member.phone.ifBlank { "—" }), style = MokTypography.bodySupporting, color = MokAdminPalette.TextSecondary)
                                    }
                                    MokText(subCols.membershipTypeLabel, style = MokTypography.bodySupporting, color = MokAdminPalette.Navy700, fontWeight = FontWeight.Normal)
                                    MokText(subCols.remainingDaysText, style = MokTypography.bodySupporting, color = MokAdminPalette.TextSecondary)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MokText(member.categoriesSummary.ifBlank { "عمومی" }, style = MokTypography.bodySupporting, color = MokAdminPalette.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    MokText(accLbl, style = MokTypography.bodySupporting, color = MokAdminPalette.TextSecondary)
                                }
                            }
                        }
                        HorizontalDivider(color = MokAdminPalette.GridLine, thickness = 0.7.dp)
                    }
                }
            } else {
                // True Excel-like 12-column dense spreadsheet with horizontal scroll & crisp cell grid lines
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    // Header Row (Navy 900)
                    Row(
                        modifier = Modifier
                            .background(MokAdminPalette.Navy900)
                            .heightIn(min = 42.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                            Checkbox(
                                checked = allVisibleSelected,
                                onCheckedChange = { onToggleSelectAllVisible(it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MokAdminPalette.Navy100,
                                    uncheckedColor = MokAdminPalette.TextOnNavyMuted,
                                    checkmarkColor = MokAdminPalette.Navy900
                                ),
                                modifier = Modifier.testTag("crm_select_all_checkbox")
                            )
                        }
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmSortHeaderCell("نام و نام خانوادگی", "fullName", 156.dp, query, onToggleSort)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmSortHeaderCell("شماره تماس", "phone", 122.dp, query, onToggleSort)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmHeaderCell("نام کاربری", 112.dp)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmSortHeaderCell("تاریخ عضویت", "createdAt", 108.dp, query, onToggleSort)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmHeaderCell("نوع عضویت", 116.dp)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmHeaderCell("شروع اشتراک", 104.dp)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmHeaderCell("پایان اشتراک", 104.dp)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmHeaderCell("روز باقی‌مانده", 100.dp)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmHeaderCell("بخش‌ها و دسترسی‌ها", 164.dp)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmSortHeaderCell("تأیید کارشناسی", "membershipStatus", 114.dp, query, onToggleSort)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmSortHeaderCell("وضعیت حساب", "accountStatus", 104.dp, query, onToggleSort)
                        ExcelVerticalDivider(MokAdminPalette.Navy700)
                        CrmHeaderCell("مدیریت", 64.dp)
                    }

                    if (page.members.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .width(640.dp)
                                .padding(20.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            MokText(
                                text = "هیچ کاربری مطابق با فیلترهای انتخابی یافت نشد.",
                                style = MokTypography.bodySecondary,
                                color = MokAdminPalette.TextMuted
                            )
                        }
                    } else {
                        page.members.forEachIndexed { idx, member ->
                            val rowBg = when {
                                member.userId in selectedUserIds -> MokAdminPalette.SurfaceSelected
                                idx % 2 == 0 -> MokAdminPalette.Surface
                                else -> MokAdminPalette.SurfaceAlt
                            }
                            val (memLbl, _) = crmMembershipStatusLabel(member.membershipStatusSummary)
                            val (accLbl, _) = crmAccountStatusLabel(member.accountActivityStatus)
                            val subCols = resolveSubscriptionColumns(member, byUserCountdown[member.userId], serverTimeMs)
                            val usernameText = member.publicUsername.ifBlank { member.adminUsername }.let {
                                if (it.isNotBlank()) "@$it" else "—"
                            }
                            val sectionsText = buildString {
                                if (member.categoriesSummary.isNotBlank()) append(member.categoriesSummary)
                                if (member.destinationsSummary.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(member.destinationsSummary)
                                }
                                if (isEmpty()) append("عمومی MOK")
                            }

                            Row(
                                modifier = Modifier
                                    .background(rowBg)
                                    .heightIn(min = 48.dp)
                                    .clickable { onRowClick(member) }
                                    .testTag("crm_member_row_${member.userId}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                                    Checkbox(
                                        checked = member.userId in selectedUserIds,
                                        onCheckedChange = { onToggleSelectUser(member.userId) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = MokAdminPalette.Navy800,
                                            uncheckedColor = MokAdminPalette.BorderStrong
                                        ),
                                        modifier = Modifier.testTag("crm_row_checkbox_${member.userId}")
                                    )
                                }
                                ExcelVerticalDivider()

                                // 1. نام و نام خانوادگی
                                Column(
                                    modifier = Modifier.width(156.dp).padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    MokText(
                                        text = member.fullName.ifBlank { "بدون نام" },
                                        style = MokTypography.tableCell,
                                        fontWeight = FontWeight.Normal,
                                        color = MokAdminPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val profileStatusCaption = when {
                                        !member.isProfileCreated -> "بدون پروفایل"
                                        member.profileCompletedBy.equals("ADMIN", true) -> "پروفایل: ادمین"
                                        else -> "پروفایل: کاربر"
                                    }
                                    MokText(
                                        text = if (member.hasDuplicatePhone) "$profileStatusCaption • شماره تکراری" else profileStatusCaption,
                                        style = MokTypography.badge,
                                        color = when {
                                            member.hasDuplicatePhone -> MokAdminPalette.Danger
                                            member.isProfileCreated -> MokAdminPalette.Success
                                            else -> MokAdminPalette.Warning
                                        },
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                                ExcelVerticalDivider()

                                // 2. شماره تماس
                                Box(modifier = Modifier.width(122.dp).padding(horizontal = 6.dp)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        MokText(
                                            text = JalaliCalendar.toPersianDigits(member.phone.ifBlank { "—" }),
                                            style = MokTypography.tableCell,
                                            color = MokAdminPalette.TextPrimary,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    }
                                }
                                ExcelVerticalDivider()

                                // 3. نام کاربری
                                ExcelTextCell(usernameText, 112.dp, MokAdminPalette.TextSecondary)
                                ExcelVerticalDivider()

                                // 4. تاریخ عضویت
                                ExcelTextCell(
                                    formatCrmDate(member.firstMembershipDate.ifBlank { member.registrationDate }),
                                    108.dp,
                                    MokAdminPalette.TextPrimary
                                )
                                ExcelVerticalDivider()

                                // 5. نوع عضویت
                                ExcelTextCell(subCols.membershipTypeLabel, 116.dp, MokAdminPalette.Navy700, bold = true)
                                ExcelVerticalDivider()

                                // 6. شروع اشتراک
                                ExcelTextCell(subCols.startDateText, 104.dp, MokAdminPalette.TextSecondary)
                                ExcelVerticalDivider()

                                // 7. پایان اشتراک
                                ExcelTextCell(subCols.endDateText, 104.dp, MokAdminPalette.TextSecondary)
                                ExcelVerticalDivider()

                                // 8. روز باقی‌مانده
                                Box(
                                    modifier = Modifier.width(100.dp).padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (subCols.remainingDaysText == "—") {
                                        MokText("—", style = MokTypography.tableCell, color = MokAdminPalette.TextMuted, modifier = Modifier.padding(start = 4.dp))
                                    } else {
                                        MokAdminStatusBadge(
                                            label = subCols.remainingDaysText,
                                            rawStatus = subCols.remainingDaysStatus,
                                            modifier = Modifier.testTag("crm_phone_countdown_${member.userId}")
                                        )
                                    }
                                }
                                ExcelVerticalDivider()

                                // 9. بخش‌ها و دسترسی‌های فعال
                                ExcelTextCell(sectionsText, 164.dp, MokAdminPalette.TextPrimary)
                                ExcelVerticalDivider()

                                // 10. وضعیت تأیید کارشناسی
                                Box(
                                    modifier = Modifier.width(114.dp).padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    MokAdminStatusBadge(memLbl, member.membershipStatusSummary)
                                }
                                ExcelVerticalDivider()

                                // 11. وضعیت حساب کاربری
                                Box(
                                    modifier = Modifier.width(104.dp).padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    MokAdminStatusBadge(accLbl, member.accountActivityStatus)
                                }
                                ExcelVerticalDivider()

                                // 12. مدیریت / ویرایش
                                Box(modifier = Modifier.width(64.dp), contentAlignment = Alignment.Center) {
                                    IconButton(
                                        onClick = { onRowClick(member) },
                                        modifier = Modifier.testTag("crm_edit_row_${member.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "مشاهده و مدیریت ${member.fullName}",
                                            tint = MokAdminPalette.Navy700,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MokAdminPalette.GridLine, thickness = 0.7.dp)
                        }
                    }
                }
            }

            // Compact Pagination Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MokAdminPalette.SurfaceAlt)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onPageChange((page.page - 1).coerceAtLeast(1)) },
                    enabled = page.page > 1,
                    border = BorderStroke(0.8.dp, MokAdminPalette.BorderStrong),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_prev_page_btn")
                ) {
                    MokText("قبلی", color = MokAdminPalette.Navy800, style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                }
                MokText(
                    text = "صفحه ${JalaliCalendar.toPersianDigits(page.page.toString())}/${JalaliCalendar.toPersianDigits(page.totalPages.toString())} • ${JalaliCalendar.toPersianDigits(page.total.toString())} کاربر",
                    style = MokTypography.bodySupporting,
                    color = MokAdminPalette.TextPrimary,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = { onPageChange((page.page + 1).coerceAtMost(page.totalPages)) },
                    enabled = page.page < page.totalPages,
                    border = BorderStroke(0.8.dp, MokAdminPalette.BorderStrong),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_next_page_btn")
                ) {
                    MokText("بعدی", color = MokAdminPalette.Navy800, style = MokTypography.buttonSecondary, fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
private fun ExcelVerticalDivider(color: Color = MokAdminPalette.GridLine) {
    Box(
        modifier = Modifier
            .width(0.7.dp)
            .height(42.dp)
            .background(color)
    )
}

@Composable
private fun ExcelTextCell(
    text: String,
    width: Dp,
    color: Color,
    bold: Boolean = false
) {
    MokText(
        text = text.ifBlank { "—" },
        style = MokTypography.tableCell,
        fontWeight = if (bold) FontWeight.Normal else FontWeight.Normal,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 6.dp)
    )
}

@Composable
private fun CrmHeaderCell(title: String, width: Dp) {
    MokText(
        text = title,
        style = MokTypography.tableHeader,
        color = MokAdminPalette.TextOnNavy,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 6.dp)
    )
}

@Composable
private fun CrmSortHeaderCell(
    title: String,
    sortKey: String,
    width: Dp,
    query: CrmFilterQuery,
    onToggleSort: (String) -> Unit
) {
    val active = query.sortBy == sortKey
    Row(
        modifier = Modifier
            .width(width)
            .heightIn(min = 44.dp)
            .clickable { onToggleSort(sortKey) }
            .padding(horizontal = 6.dp)
            .testTag("crm_sort_$sortKey"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        MokText(
            text = title,
            style = MokTypography.tableHeader,
            color = if (active) Color(0xFF93C5FD) else MokAdminPalette.TextOnNavy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (active) {
            Icon(
                imageVector = if (query.sortDir == "asc") Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = "مرتب‌سازی بر اساس $title",
                tint = Color(0xFF93C5FD),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

private fun isoDateDaysAgo(days: Int): String {
    val ms = ServerClock.nowMs() - days * 24L * 60L * 60L * 1000L
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(ms))
}

@Composable
private fun DuplicatePhoneManualMergeDialog(
    scan: DuplicatePhoneScanResult,
    onDismiss: () -> Unit,
    onConfirmMerge: (primaryUserId: String, secondaryUserId: String, resolvedPhone: String, reason: String) -> Unit
) {
    var selectedGroupIndex by remember(scan.groups.size) { mutableStateOf(0) }
    val activeGroup: DuplicatePhoneGroup? = scan.groups.getOrNull(selectedGroupIndex)
    val userAccounts = activeGroup?.accounts?.filter { it.accountKind != "ADMIN" }.orEmpty()
    var primaryId by remember(activeGroup?.normalizedPhone) { mutableStateOf(userAccounts.firstOrNull()?.userId.orEmpty()) }
    var secondaryId by remember(activeGroup?.normalizedPhone) { mutableStateOf(userAccounts.getOrNull(1)?.userId.orEmpty()) }
    var resolvedPhone by remember(activeGroup?.normalizedPhone) { mutableStateOf(activeGroup?.accounts?.firstOrNull()?.phone.orEmpty()) }
    var mergeReason by remember { mutableStateOf("") }
    var confirmChecked by remember { mutableStateOf(false) }

    val canSubmit = primaryId.isNotBlank() &&
        secondaryId.isNotBlank() &&
        primaryId != secondaryId &&
        mergeReason.trim().length >= 3 &&
        confirmChecked

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MokAdminPalette.Surface,
        modifier = Modifier.testTag("crm_duplicate_merge_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.WarningAmber, contentDescription = "هشدار شماره تکراری", tint = MokAdminPalette.Danger)
                MokText("بررسی شماره‌های تکراری و ادغام دستی", color = MokAdminPalette.Navy900, fontWeight = FontWeight.Normal)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokText(
                    text = "ادغام خودکار هرگز انجام نمی‌شود. تنها با انتخاب صریح حساب اصلی، ذکر دلیل و تأیید مدیر مجاز و ثبت در گزارش ممیزی انجام می‌گیرد.",
                    style = MokTypography.bodySupporting,
                    color = MokAdminPalette.Danger
                )
                if (activeGroup == null) {
                    MokText("شماره تکراری یافت نشد.", style = MaterialTheme.typography.bodySmall, color = MokAdminPalette.TextPrimary)
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        scan.groups.forEachIndexed { idx, grp ->
                            FilterChip(
                                selected = idx == selectedGroupIndex,
                                onClick = {
                                    selectedGroupIndex = idx
                                    confirmChecked = false
                                },
                                label = { MokText("${JalaliCalendar.toPersianDigits(grp.normalizedPhone)} (${grp.duplicateCount})") }
                            )
                        }
                    }
                    if (userAccounts.size < 2) {
                        MokText(
                            text = "حداقل دو حساب کاربری غیرمدیر با این شماره برای ادغام لازم است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MokAdminPalette.Warning
                        )
                    } else {
                        MokText("انتخاب حساب اصلی (نگهدارنده سوابق):", style = MokTypography.adminLabel, fontWeight = FontWeight.Normal, color = MokAdminPalette.Navy900)
                        userAccounts.forEach { acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        primaryId = acc.userId
                                        if (secondaryId == acc.userId) {
                                            secondaryId = userAccounts.firstOrNull { it.userId != acc.userId }?.userId.orEmpty()
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = primaryId == acc.userId, onClick = {
                                    primaryId = acc.userId
                                    if (secondaryId == acc.userId) {
                                        secondaryId = userAccounts.firstOrNull { it.userId != acc.userId }?.userId.orEmpty()
                                    }
                                })
                                Column(Modifier.weight(1f)) {
                                    MokText("${acc.fullName} (${acc.userId})", style = MokTypography.bodySecondary, color = MokAdminPalette.TextPrimary, fontWeight = FontWeight.Normal)
                                    MokText("${acc.roleLabel} • ${acc.membershipCount} عضویت", style = MokTypography.bodySupporting, color = MokAdminPalette.TextMuted)
                                }
                            }
                        }
                        MokText("حساب ثانویه برای انتقال عضویت‌ها و مسدودسازی: $secondaryId", style = MokTypography.bodySupporting, color = MokAdminPalette.Navy700)
                        OutlinedTextField(
                            value = resolvedPhone,
                            onValueChange = { resolvedPhone = it },
                            label = { MokText("شماره تماس نهایی حساب") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mergeReason,
                            onValueChange = { mergeReason = it },
                            label = { MokText("دلیل ادغام (ثبت الزامی در ممیزی) *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("crm_merge_reason_input")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { confirmChecked = !confirmChecked }) {
                            Checkbox(
                                checked = confirmChecked,
                                onCheckedChange = { confirmChecked = it },
                                modifier = Modifier.testTag("crm_merge_confirm_checkbox")
                            )
                            MokText("انتقال عضویت‌ها و غیرفعال‌سازی حساب ثانویه را تأیید می‌کنم.", style = MokTypography.bodySecondary, color = MokAdminPalette.TextPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmMerge(primaryId, secondaryId, resolvedPhone.trim(), mergeReason.trim()) },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger, contentColor = MokAdminPalette.TextOnNavy),
                modifier = Modifier.heightIn(min = 48.dp).testTag("crm_merge_confirm_btn")
            ) { MokText("اجرای ادغام دستی") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("انصراف", color = MokAdminPalette.TextSecondary)
            }
        }
    )
}
