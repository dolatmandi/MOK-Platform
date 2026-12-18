package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CrmFilterQuery
import com.example.data.model.CrmMemberRecord
import com.example.data.model.CrmMembersPage
import com.example.data.model.DuplicatePhoneGroup
import com.example.data.model.DuplicatePhoneScanResult
import com.example.data.model.XlsxExportDataset
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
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
    byUserCountdown: Map<String, com.example.data.model.UnifiedUserSubscriptionCountdown> = emptyMap(),
    serverTimeMs: Long = 0L
) {
    item(key = "crm_header_kpis") {
        var showDuplicateDialog by remember { mutableStateOf(false) }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "تمامی کاربران MOK",
                        style = MaterialTheme.typography.titleLarge,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("crm_section_title")
                    )
                    Text(
                        text = "بانک جامع کاربران، اعضا، مدیران RBAC و کاربران عادی — هر کاربر یک‌بار با پرونده یکپارچه",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(48.dp).testTag("crm_refresh_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DeepGold)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی فهرست کاربران", tint = DarkBrown)
                    }
                }
            }

            // KPI Summary Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CrmKpiChip(
                    label = "کل کاربران",
                    count = page.summary.totalUsers,
                    accent = MokRoyalNavy,
                    selected = query.accountCategory == "ALL" && query.accountStatus == "ALL" && query.membershipStatus == "ALL",
                    tag = "crm_kpi_total",
                    onClick = { onQueryChange { CrmFilterQuery(includeAdmins = true, pageSize = it.pageSize) } }
                )
                CrmKpiChip(
                    label = "اعضای فعال",
                    count = page.summary.activeMemberships,
                    accent = SuccessGreen,
                    selected = query.accountCategory == "ACTIVE_MEMBERS",
                    tag = "crm_kpi_active_members",
                    onClick = { onQueryChange { it.copy(accountCategory = if (it.accountCategory == "ACTIVE_MEMBERS") "ALL" else "ACTIVE_MEMBERS", page = 1) } }
                )
                CrmKpiChip(
                    label = "مدیران RBAC",
                    count = page.summary.adminsCount,
                    accent = DeepGold,
                    selected = query.accountCategory == "ADMINS",
                    tag = "crm_kpi_admins",
                    onClick = { onQueryChange { it.copy(accountCategory = if (it.accountCategory == "ADMINS") "ALL" else "ADMINS", includeAdmins = true, page = 1) } }
                )
                CrmKpiChip(
                    label = "کاربران عادی",
                    count = page.summary.ordinaryUsers,
                    accent = TraditionalJade,
                    selected = query.accountCategory == "ORDINARY_USERS",
                    tag = "crm_kpi_ordinary_users",
                    onClick = { onQueryChange { it.copy(accountCategory = if (it.accountCategory == "ORDINARY_USERS") "ALL" else "ORDINARY_USERS", page = 1) } }
                )
                CrmKpiChip(
                    label = "عضویت در انتظار",
                    count = page.summary.pendingMemberships,
                    accent = FestivalAmber,
                    selected = query.membershipStatus == "PENDING",
                    tag = "crm_kpi_pending_memberships",
                    onClick = { onQueryChange { it.copy(membershipStatus = if (it.membershipStatus == "PENDING") "ALL" else "PENDING", page = 1) } }
                )
                CrmKpiChip(
                    label = "شماره تکراری",
                    count = duplicateScan.totalDuplicatePhones.coerceAtLeast(page.summary.duplicatePhoneGroupsCount),
                    accent = StageBurgundy,
                    selected = query.accountCategory == "DUPLICATE_PHONE",
                    tag = "crm_kpi_duplicate_phones",
                    onClick = { onQueryChange { it.copy(accountCategory = if (it.accountCategory == "DUPLICATE_PHONE") "ALL" else "DUPLICATE_PHONE", includeAdmins = true, page = 1) } }
                )
                CrmKpiChip(
                    label = "حساب معلق",
                    count = page.summary.suspendedAccounts,
                    accent = ErrorRed,
                    selected = query.accountStatus == "SUSPENDED",
                    tag = "crm_kpi_suspended_accounts",
                    onClick = { onQueryChange { it.copy(accountStatus = if (it.accountStatus == "SUSPENDED") "ALL" else "SUSPENDED", page = 1) } }
                )
            }

            // Export + Duplicate Phone Manual Review Strip
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onExportXlsx(XlsxExportDataset.USERS) },
                    border = BorderStroke(1.dp, TraditionalJade),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_export_users_xlsx_btn")
                ) {
                    Icon(Icons.Default.TableView, contentDescription = "خروجی اکسل کاربران", tint = TraditionalJade, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("خروجی Excel کاربران", color = TraditionalJade, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onExportXlsx(XlsxExportDataset.ADMINS) },
                    border = BorderStroke(1.dp, DeepGold),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_export_admins_xlsx_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = "خروجی اکسل مدیران", tint = DeepGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("خروجی Excel مدیران", color = DarkBrown, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                if (duplicateScan.totalDuplicatePhones > 0 && canManageUsers) {
                    Button(
                        onClick = { showDuplicateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_review_duplicates_btn")
                    ) {
                        Icon(Icons.Default.MergeType, contentDescription = "بررسی و ادغام دستی شماره‌های تکراری", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "بررسی ${JalaliCalendar.toPersianDigits(duplicateScan.totalDuplicatePhones.toString())} شماره تکراری (ادغام دستی)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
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

@Composable
private fun CrmKpiChip(
    label: String,
    count: Int,
    accent: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else WarmWhite,
        border = BorderStroke(1.dp, accent.copy(alpha = if (selected) 1f else 0.45f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = JalaliCalendar.toPersianDigits(count.toString()),
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) GoldLight else accent,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) WarmWhite else DarkBrown,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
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
    var filtersExpanded by remember { mutableStateOf(true) }
    var showCommunityMenu by remember { mutableStateOf(false) }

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

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(16.dp),
        sectionId = "ADMIN",
        cardId = "admin_crm_card"
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchDraft,
                    onValueChange = {
                        searchDraft = it
                        onQueryChange { cur -> cur.copy(q = it, page = 1) }
                    },
                    label = { Text("جستجو با نام، شماره موبایل یا بخش...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجوی عضو", tint = DeepGold) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("crm_search_input")
                )
                OutlinedButton(
                    onClick = { filtersExpanded = !filtersExpanded },
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_toggle_filters_btn")
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = "فیلترهای پیشرفته", tint = DeepGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (filtersExpanded) "بستن فیلتر" else "فیلترها", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                }
            }

            if (filtersExpanded) {
                Text("نوع حساب و نقش MOK:", style = MaterialTheme.typography.labelSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    it.copy(
                                        accountCategory = catKey,
                                        includeAdmins = true,
                                        page = 1
                                    )
                                }
                            },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("crm_filter_category_$catKey")
                        )
                    }
                }

                // Section category filter
                Text("دسته‌بندی بخش MOK:", style = MaterialTheme.typography.labelSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "ALL" to "همه بخش‌ها",
                        "ORGANIZATION" to "تشکل‌ها",
                        "HOUSE" to "خانه‌ها",
                        "CLUB" to "کلوب‌ها/باشگاه‌ها",
                        "HALL" to "تالارها",
                        "SMART_MEMBERSHIP" to "عضویت هوشمند"
                    ).forEach { (key, lbl) ->
                        FilterChip(
                            selected = query.sectionType == key,
                            onClick = { onQueryChange { it.copy(sectionType = key, sectionId = "", page = 1) } },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("crm_filter_section_type_$key")
                        )
                    }
                }

                // Specific community dropdown
                if (communityOptions.isNotEmpty()) {
                    Box {
                        OutlinedButton(
                            onClick = { showCommunityMenu = true },
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("crm_filter_community_dropdown")
                        ) {
                            Text("مقصد / جامعه انتخابی: $selectedCommunityTitle", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                        }
                        DropdownMenu(
                            expanded = showCommunityMenu,
                            onDismissRequest = { showCommunityMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("همه مقصدها / جوامع") },
                                onClick = {
                                    showCommunityMenu = false
                                    onQueryChange { it.copy(sectionId = "", page = 1) }
                                }
                            )
                            communityOptions.distinctBy { it.id }.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.title) },
                                    onClick = {
                                        showCommunityMenu = false
                                        onQueryChange { it.copy(sectionId = opt.id, page = 1) }
                                    }
                                )
                            }
                        }
                    }
                }

                // Membership status + Account activity status + Subscription status
                Text("وضعیت عضویت و حساب:", style = MaterialTheme.typography.labelSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "ALL" to "همه عضویت‌ها",
                        "ACTIVE" to "عضو فعال",
                        "PENDING" to "در انتظار",
                        "SUSPENDED" to "معلق",
                        "REJECTED" to "ردشده"
                    ).forEach { (st, lbl) ->
                        FilterChip(
                            selected = query.membershipStatus == st,
                            onClick = { onQueryChange { it.copy(membershipStatus = st, page = 1) } },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("crm_filter_membership_$st")
                        )
                    }
                    listOf(
                        "INACTIVE" to "کاربر کم‌فعال",
                        "SUSPENDED" to "حساب مسدود"
                    ).forEach { (st, lbl) ->
                        FilterChip(
                            selected = query.accountStatus == st,
                            onClick = { onQueryChange { it.copy(accountStatus = if (it.accountStatus == st) "ALL" else st, page = 1) } },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("crm_filter_account_$st")
                        )
                    }
                }

                Text("تاریخ ثبت‌نام و فعالیت:", style = MaterialTheme.typography.labelSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = query.registeredFrom.isNotBlank(),
                        onClick = {
                            val sevenDaysAgoIso = isoDateDaysAgo(7)
                            onQueryChange {
                                it.copy(
                                    registeredFrom = if (it.registeredFrom.isBlank()) sevenDaysAgoIso else "",
                                    page = 1
                                )
                            }
                        },
                        label = { Text("ثبت‌نام ۷ روز اخیر", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("crm_filter_reg_7d")
                    )
                    FilterChip(
                        selected = query.inactiveDaysMin == "30",
                        onClick = {
                            onQueryChange {
                                it.copy(inactiveDaysMin = if (it.inactiveDaysMin == "30") "" else "30", page = 1)
                            }
                        },
                        label = { Text("غیرفعال >=۳۰ روز", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("crm_filter_inactive_30d")
                    )
                    TextButton(
                        onClick = {
                            searchDraft = ""
                            onQueryChange { CrmFilterQuery(pageSize = it.pageSize) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_reset_filters_btn")
                    ) {
                        Text("پاک‌کردن فیلترها", color = ErrorRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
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
        shape = RoundedCornerShape(14.dp),
        color = MokDeepNavy,
        border = BorderStroke(1.2.dp, GoldAccent),
        modifier = Modifier.fillMaxWidth().testTag("crm_bulk_bar")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${JalaliCalendar.toPersianDigits(selectedCount.toString())} عضو انتخاب شده است",
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onClearSelection,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("لغو انتخاب", color = WarmWhite, style = MaterialTheme.typography.labelSmall)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canManageUsers) {
                    Button(
                        onClick = {
                            pendingConfirm = PendingBulkConfirm(
                                action = "ACTIVATE_USERS",
                                title = "تأیید فعال‌سازی گروهی",
                                message = "حساب کاربری ${selectedCount} عضو انتخاب‌شده فعال شود؟"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = WarmWhite),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_bulk_activate_users_btn")
                    ) { Text("فعال‌سازی حساب‌ها", style = MaterialTheme.typography.labelSmall) }
                    Button(
                        onClick = {
                            pendingConfirm = PendingBulkConfirm(
                                action = "SUSPEND_USERS",
                                title = "تأیید تعلیق گروهی",
                                message = "حساب کاربری ${selectedCount} عضو انتخاب‌شده معلق و مسدود شود؟ این اقدام در گزارش ممیزی ثبت می‌شود."
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_bulk_suspend_users_btn")
                    ) { Text("تعلیق حساب‌ها", style = MaterialTheme.typography.labelSmall) }
                }
                if (canManageMemberships) {
                    Button(
                        onClick = {
                            pendingConfirm = PendingBulkConfirm(
                                action = "APPROVE_PENDING_MEMBERSHIPS",
                                title = "تأیید گروهی عضویت‌های معلق",
                                message = "تمامی درخواست‌های عضویت معلق مربوط به ${selectedCount} عضو انتخاب‌شده تأیید شوند؟"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_bulk_approve_memberships_btn")
                    ) { Text("تأیید عضویت‌های معلق", style = MaterialTheme.typography.labelSmall) }
                }
                if (canSendNotifications) {
                    Button(
                        onClick = onSendTargetedNotif,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldLight, contentColor = MokDeepNavy),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crm_bulk_notify_btn")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ارسال اعلان هدفمند به منتخبین", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    pendingConfirm?.let { confirm ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = WarmWhite,
            title = {
                Text(
                    confirm.title,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("crm_bulk_confirm_dialog")
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(confirm.message, color = DarkBrown, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "نمونه منتخبین: ${selectedMembers.take(3).joinToString("، ") { it.fullName }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    OutlinedTextField(
                        value = bulkNote,
                        onValueChange = { bulkNote = it },
                        label = { Text("علت یا یادداشت اقدام (ثبت در لاگ ممیزی)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirm = null
                        onExecuteBulkAction(confirm.action, confirm.durationDays, bulkNote)
                        bulkNote = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.testTag("crm_bulk_confirm_execute_btn")
                ) { Text("تأیید و اجرای عملیات", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { Text("انصراف", color = DarkBrown) }
            }
        )
    }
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
    byUserCountdown: Map<String, com.example.data.model.UnifiedUserSubscriptionCountdown> = emptyMap(),
    serverTimeMs: Long = 0L
) {
    val allVisibleSelected = page.members.isNotEmpty() && page.members.all { it.userId in selectedUserIds }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(16.dp),
        sectionId = "ADMIN",
        cardId = "admin_crm_card",
        borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        modifier = Modifier.testTag("crm_spreadsheet_table")
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Horizontal-scrollable Spreadsheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(MokDeepNavy)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                        Checkbox(
                            checked = allVisibleSelected,
                            onCheckedChange = { onToggleSelectAllVisible(it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = GoldAccent,
                                uncheckedColor = GoldLight,
                                checkmarkColor = MokDeepNavy
                            ),
                            modifier = Modifier.testTag("crm_select_all_checkbox")
                        )
                    }
                    CrmSortHeaderCell("کاربر و نقش", "fullName", 195.dp, query, onToggleSort)
                    CrmSortHeaderCell("شماره تماس / اعتبار ۳۰ روزه", "phone", 220.dp, query, onToggleSort)
                    CrmHeaderCell("ساختارها و عضویت‌ها", 210.dp)
                    CrmSortHeaderCell("تاریخ ثبت‌نام / عضویت", "createdAt", 150.dp, query, onToggleSort)
                    CrmSortHeaderCell("وضعیت عضویت", "membershipStatus", 120.dp, query, onToggleSort)
                    CrmSortHeaderCell("وضعیت فعالیت حساب", "accountStatus", 130.dp, query, onToggleSort)
                    CrmHeaderCell("آخرین فعالیت", 145.dp)
                }

                if (page.members.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .width(960.dp)
                            .padding(24.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "هیچ عضوی مطابق با فیلترهای انتخابی یافت نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DeepGold
                        )
                    }
                } else {
                    page.members.forEachIndexed { idx, member ->
                        val rowBg = if (idx % 2 == 0) WarmWhite else CreamBg
                        val isSelected = member.userId in selectedUserIds
                        val (memLbl, memClr) = crmMembershipStatusLabel(member.membershipStatusSummary)
                        val (accLbl, accClr) = crmAccountStatusLabel(member.accountActivityStatus)

                        Row(
                            modifier = Modifier
                                .background(if (isSelected) GoldLight.copy(alpha = 0.25f) else rowBg)
                                .clickable { onRowClick(member) }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("crm_member_row_${member.userId}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleSelectUser(member.userId) },
                                    modifier = Modifier.testTag("crm_row_checkbox_${member.userId}")
                                )
                            }

                            // 1. Full name + avatar initials + username + RBAC/Ordinary badge + duplicate flag
                            Row(
                                modifier = Modifier.width(195.dp).padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (member.isAdminAccount) MokDeepNavy else GoldLight.copy(alpha = 0.35f),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = member.fullName.trim().take(1).ifBlank { "ک" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (member.isAdminAccount) GoldLight else DarkBrown,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = member.fullName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            val uname = member.publicUsername.ifBlank { member.adminUsername }
                                            if (uname.isNotBlank()) append("@$uname • ")
                                            append(if (member.isOrdinaryUser) "کاربر عادی" else member.roleLabel)
                                            if (member.membershipCount > 0) {
                                                append(" • ${JalaliCalendar.toPersianDigits(member.membershipCount.toString())} عضویت")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (member.hasDuplicatePhone) {
                                        Text(
                                            text = "شماره تکراری",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StageBurgundy,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // 2. Mobile number + 30-day subscription countdown directly beside it
                            Row(
                                modifier = Modifier.width(220.dp).padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = JalaliCalendar.toPersianDigits(member.phone.ifBlank { "—" }),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    maxLines = 1
                                )
                                val countdown = byUserCountdown[member.userId]
                                if (countdown != null) {
                                    com.example.ui.components.SubscriptionCountdownBadge(
                                        status = countdown.status,
                                        requiresSubscription = true,
                                        startAtMs = countdown.startAtMs,
                                        endAtMs = countdown.endAtMs,
                                        nowMs = if (serverTimeMs > 0L) serverTimeMs else System.currentTimeMillis(),
                                        compact = true,
                                        modifier = Modifier.testTag("crm_phone_countdown_${member.userId}")
                                    )
                                }
                            }

                            // 3. Membership category & destination
                            Column(modifier = Modifier.width(210.dp).padding(end = 6.dp)) {
                                Text(
                                    text = member.categoriesSummary.ifBlank { "ثبت‌نام عمومی MOK" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClassicalNavy,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = member.destinationsSummary.ifBlank { "بدون مقصد تخصصی" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // 4. Registration & first membership dates
                            Column(modifier = Modifier.width(150.dp).padding(end = 6.dp)) {
                                Text(
                                    text = formatCrmDate(member.registrationDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (member.firstMembershipDate.isNotBlank()) {
                                    Text(
                                        text = "عضویت: ${formatCrmDate(member.firstMembershipDate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // 5. Membership status
                            Box(modifier = Modifier.width(120.dp)) {
                                CrmStatusPill(memLbl, memClr)
                            }

                            // 6. Account activity status
                            Box(modifier = Modifier.width(130.dp)) {
                                CrmStatusPill(accLbl, accClr)
                            }

                            // 10. Last activity date
                            Column(modifier = Modifier.width(145.dp)) {
                                Text(
                                    text = formatCrmDate(member.lastActiveAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (member.inactiveDays > 0) {
                                    Text(
                                        text = "${JalaliCalendar.toPersianDigits(member.inactiveDays.toString())} روز قبل",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepGold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.22f))
                    }
                }
            }

            // Pagination Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(com.example.ui.theme.mokScreenBackgroundFallback())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onPageChange((page.page - 1).coerceAtLeast(1)) },
                    enabled = page.page > 1,
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_prev_page_btn")
                ) {
                    Text("صفحه قبلی", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                }
                Text(
                    text = "صفحه ${JalaliCalendar.toPersianDigits(page.page.toString())} از ${JalaliCalendar.toPersianDigits(page.totalPages.toString())} • کل نتایج: ${JalaliCalendar.toPersianDigits(page.total.toString())} عضو",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = { onPageChange((page.page + 1).coerceAtMost(page.totalPages)) },
                    enabled = page.page < page.totalPages,
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("crm_next_page_btn")
                ) {
                    Text("صفحه بعدی", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun CrmHeaderCell(title: String, width: Dp) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = GoldLight,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(end = 6.dp)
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
            .clickable { onToggleSort(sortKey) }
            .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
            .testTag("crm_sort_$sortKey"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) GoldAccent else GoldLight,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (active) {
            Icon(
                imageVector = if (query.sortDir == "asc") Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = "مرتب‌سازی بر اساس $title",
                tint = GoldAccent,
                modifier = Modifier.size(14.dp)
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
        containerColor = WarmWhite,
        modifier = Modifier.testTag("crm_duplicate_merge_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.WarningAmber, contentDescription = "هشدار شماره تکراری", tint = StageBurgundy)
                Text("بررسی شماره‌های تکراری و ادغام دستی", color = DarkBrown, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ادغام خودکار هرگز انجام نمی‌شود. تنها با انتخاب صریح حساب اصلی، ذکر دلیل و تأیید مدیر مجاز و ثبت در گزارش ممیزی انجام می‌گیرد.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StageBurgundy
                )
                if (activeGroup == null) {
                    Text("شماره تکراری یافت نشد.", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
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
                                label = { Text("${JalaliCalendar.toPersianDigits(grp.normalizedPhone)} (${grp.duplicateCount})") }
                            )
                        }
                    }
                    if (userAccounts.size < 2) {
                        Text(
                            text = "حداقل دو حساب کاربری غیرمدیر با این شماره برای ادغام لازم است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                    } else {
                        Text("انتخاب حساب اصلی (نگهدارنده سوابق):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = DarkBrown)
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
                                    Text("${acc.fullName} (${acc.userId})", style = MaterialTheme.typography.labelMedium, color = DarkBrown)
                                    Text("${acc.roleLabel} • ${acc.membershipCount} عضویت", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                }
                            }
                        }
                        Text("حساب ثانویه برای انتقال عضویت‌ها و مسدودسازی: $secondaryId", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy)
                        OutlinedTextField(
                            value = resolvedPhone,
                            onValueChange = { resolvedPhone = it },
                            label = { Text("شماره تماس نهایی حساب") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mergeReason,
                            onValueChange = { mergeReason = it },
                            label = { Text("دلیل ادغام (ثبت الزامی در ممیزی) *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("crm_merge_reason_input")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { confirmChecked = !confirmChecked }) {
                            Checkbox(
                                checked = confirmChecked,
                                onCheckedChange = { confirmChecked = it },
                                modifier = Modifier.testTag("crm_merge_confirm_checkbox")
                            )
                            Text("انتقال عضویت‌ها و غیرفعال‌سازی حساب ثانویه را تأیید می‌کنم.", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmMerge(primaryId, secondaryId, resolvedPhone.trim(), mergeReason.trim()) },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                modifier = Modifier.heightIn(min = 48.dp).testTag("crm_merge_confirm_btn")
            ) { Text("اجرای ادغام دستی") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = DarkBrown)
            }
        }
    )
}
