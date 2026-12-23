package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HierarchicalFilterNode
import com.example.data.model.MembershipDetailDossier
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipCounts
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.UnifiedMembershipRow
import com.example.data.model.UnifiedStructureItem
import com.example.data.repository.UnifiedAdminProjectionHelper
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

private val ApproveGreen = Color(0xFF1B8E3E)
private val RejectRed = Color(0xFFC62828)
private val ReviewBlue = Color(0xFF1565C0)

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.sectionMembershipManagementSection(
    memberships: List<SectionMembershipItem>,
    counts: SectionMembershipCounts,
    auditLogs: List<SectionMembershipAuditLog>,
    selectedSectionFilter: SectionType?,
    onSelectSectionFilter: (SectionType?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeSubTab: String,
    onSelectSubTab: (String) -> Unit,
    showSuspendedList: Boolean,
    onToggleSuspendedList: () -> Unit,
    onRefresh: () -> Unit,
    onPerformAction: (
        membership: SectionMembershipItem,
        action: SectionManagementAction,
        adminNote: String
    ) -> Unit,
    hierarchicalNodes: List<HierarchicalFilterNode> = emptyList(),
    selectedHierarchyKey: String = selectedSectionFilter?.let { "TYPE:${it.wireValue}" } ?: "ALL",
    onSelectHierarchyKey: ((String) -> Unit)? = null,
    unifiedRows: List<UnifiedMembershipRow> = emptyList(),
    structures: List<UnifiedStructureItem> = emptyList(),
    onRenewMembership: ((UnifiedMembershipRow, Int, String) -> Unit)? = null,
    onOpenDossier: ((UnifiedMembershipRow) -> Unit)? = null,
    onBulkAction: ((List<String>, SectionManagementAction, String) -> Unit)? = null,
    onExportCsv: ((List<UnifiedMembershipRow>) -> Unit)? = null,
    onOpenUserCrmProfile: ((String) -> Unit)? = null,
    selectedDossier: MembershipDetailDossier? = null,
    dossierLoading: Boolean = false,
    onDismissDossier: (() -> Unit)? = null
) {
    val effectiveCatalog = structures.ifEmpty {
        UnifiedAdminProjectionHelper.buildDynamicStructureCatalog(memberships = memberships)
    }
    val effectiveTree = hierarchicalNodes.ifEmpty {
        UnifiedAdminProjectionHelper.buildHierarchicalFilterTree(
            structures = effectiveCatalog,
            memberships = memberships
        )
    }
    val effectiveUnifiedRows = unifiedRows.ifEmpty {
        UnifiedAdminProjectionHelper.toUnifiedRows(
            memberships = memberships,
            users = emptyList(),
            structures = effectiveCatalog,
            session = PortalAuthSession(
                authenticated = true,
                audience = com.example.data.model.AuthAudience.ADMIN,
                role = com.example.data.model.UserRole.OWNER
            )
        )
    }

    val cleanQuery = searchQuery.trim().lowercase()
    val effectiveHierarchyKey = if (onSelectHierarchyKey != null) {
        selectedHierarchyKey
    } else {
        selectedSectionFilter?.let { "TYPE:${it.wireValue}" } ?: "ALL"
    }

    val filteredRows = effectiveUnifiedRows.filter { row ->
        val matchesHierarchy = UnifiedAdminProjectionHelper.matchesHierarchicalFilter(
            row = row,
            filterKey = effectiveHierarchyKey,
            structures = effectiveCatalog
        ) && (selectedSectionFilter == null || effectiveHierarchyKey != "ALL" || row.sectionType == selectedSectionFilter)
        val matchesQuery = cleanQuery.isBlank() ||
            row.userName.lowercase().contains(cleanQuery) ||
            row.userPhone.lowercase().contains(cleanQuery) ||
            row.sectionTitle.lowercase().contains(cleanQuery) ||
            row.sectionId.lowercase().contains(cleanQuery) ||
            row.userId.lowercase().contains(cleanQuery) ||
            row.mainCategoryLabel.lowercase().contains(cleanQuery) ||
            row.subCategoryLabel.lowercase().contains(cleanQuery)
        matchesHierarchy && matchesQuery
    }

    val filteredLegacyItems = filteredRows.map { it.toSectionMembershipItem() }
    val pendingRows = filteredRows.filter { it.status.isPendingBucket }
    val activeAndExpiringRows = filteredRows.filter {
        it.status == SectionMembershipStatus.ACTIVE || it.status == SectionMembershipStatus.EXPIRED
    }
    val activeOnlyRows = filteredRows.filter { it.status == SectionMembershipStatus.ACTIVE }
    val expiringSoonRows = activeOnlyRows.filter { it.isExpiringSoon }
    val restrictedRows = filteredRows.filter {
        it.status == SectionMembershipStatus.SUSPENDED ||
            it.status == SectionMembershipStatus.REJECTED ||
            it.status == SectionMembershipStatus.REVOKED ||
            it.status == SectionMembershipStatus.EXPIRED
    }

    item {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MokAdminPalette.Navy900,
            border = BorderStroke(1.dp, MokAdminPalette.Navy700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_membership_header_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MokAdminPalette.TextOnNavy)
                        MokText(
                            text = "مدیریت تأیید عضویت و اعتبار ۳۰ روزه MOK",
                            style = MaterialTheme.typography.titleMedium,
                            color = MokAdminPalette.TextOnNavy,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("section_membership_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی فهرست عضویت", tint = MokAdminPalette.TextOnNavy)
                    }
                }
                MokText(
                    text = "تأیید هر عضویت به‌صورت مستقل و برای بازه ۳۰ روزه ثبت می‌شود. پس از اتمام مهلت ۳۰ روزه، دسترسی به‌صورت خودکار منقضی شده و نیازمند تمدید یا بررسی مدیر است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MokAdminPalette.TextOnNavyMuted
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountPill(
                        label = "در انتظار بررسی",
                        count = pendingRows.size,
                        totalHint = counts.pending,
                        color = FestivalAmber,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_pending_count_badge")
                    )
                    CountPill(
                        label = "فعال و تأییدشده",
                        count = activeOnlyRows.size,
                        totalHint = counts.active,
                        color = ApproveGreen,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_active_count_badge")
                    )
                    CountPill(
                        label = "نزدیک انقضا",
                        count = expiringSoonRows.size,
                        totalHint = counts.expiringSoon,
                        color = DeepGold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_expiring_count_badge")
                    )
                    CountPill(
                        label = "معلق / منقضی / لغو",
                        count = restrictedRows.size,
                        totalHint = counts.suspended + counts.revoked + counts.rejected + counts.expired,
                        color = ReviewBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_restricted_count_badge")
                    )
                }
            }
        }
    }

    item {
        var useTableView by remember(unifiedRows.isNotEmpty()) { mutableStateOf(unifiedRows.isNotEmpty()) }
        var expiringSoonOnly by remember { mutableStateOf(false) }
        var sortBy by remember { mutableStateOf("createdAt") }
        var sortDir by remember { mutableStateOf("desc") }
        val selectedPendingIds = remember { mutableStateListOf<String>() }

        var localDossierRow by remember { mutableStateOf<UnifiedMembershipRow?>(null) }
        var rejectTargetRow by remember { mutableStateOf<UnifiedMembershipRow?>(null) }
        var revokeTargetRow by remember { mutableStateOf<UnifiedMembershipRow?>(null) }
        var renewTargetRow by remember { mutableStateOf<UnifiedMembershipRow?>(null) }
        var historyTargetRow by remember { mutableStateOf<UnifiedMembershipRow?>(null) }
        var bulkDialogAction by remember { mutableStateOf<SectionManagementAction?>(null) }
        var approveTargetRow by remember { mutableStateOf<UnifiedMembershipRow?>(null) }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = activeSubTab == "LISTS",
                    onClick = { onSelectSubTab("LISTS") },
                    leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
                    label = { MokText("فهرست‌های عضویت") },
                    modifier = Modifier.testTag("section_subtab_lists")
                )
                FilterChip(
                    selected = activeSubTab == "AUDIT",
                    onClick = { onSelectSubTab("AUDIT") },
                    leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { MokText("تاریخچه ممیزی (${auditLogs.size})") },
                    modifier = Modifier.testTag("section_subtab_audit")
                )
                if (activeSubTab == "LISTS") {
                    FilterChip(
                        selected = useTableView,
                        onClick = { useTableView = !useTableView },
                        leadingIcon = {
                            Icon(
                                imageVector = if (useTableView) Icons.Default.TableView else Icons.Default.ViewAgenda,
                                contentDescription = null
                            )
                        },
                        label = { MokText(if (useTableView) "نمای جدول CRM" else "نمای کارت‌ها") },
                        modifier = Modifier.testTag("section_view_mode_toggle")
                    )
                }
            }

            HierarchicalCategoryDropdown(
                nodes = effectiveTree,
                selectedKey = effectiveHierarchyKey,
                onSelectKey = { newKey ->
                    if (onSelectHierarchyKey != null) {
                        onSelectHierarchyKey(newKey)
                    } else {
                        val cleanKey = newKey.removePrefix("UNIT:")
                        val mappedType = when {
                            cleanKey == "ALL" -> null
                            cleanKey.startsWith("TYPE:") -> SectionType.fromRaw(cleanKey.removePrefix("TYPE:"))
                            cleanKey.startsWith("SECTION_TYPE:") -> SectionType.fromRaw(cleanKey.removePrefix("SECTION_TYPE:"))
                            cleanKey.startsWith("CLUB_SUB:") -> SectionType.CLUB
                            cleanKey.startsWith("ORG_SECTOR:") -> SectionType.ORGANIZATION
                            cleanKey.startsWith("SUBGROUP:") -> {
                                val parts = cleanKey.removePrefix("SUBGROUP:").split(":")
                                SectionType.fromRaw(parts.firstOrNull().orEmpty())
                            }
                            cleanKey.contains(":") -> {
                                val parts = cleanKey.split(":")
                                SectionType.fromRaw(parts.firstOrNull().orEmpty())
                            }
                            else -> null
                        }
                        onSelectSectionFilter(mappedType)
                    }
                },
                testTag = "section_filter_dropdown"
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = { MokText("جستجو بر اساس نام عضو، شماره تماس یا نام ساختار") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_membership_search_input")
            )

            if (activeSubTab == "LISTS" && useTableView) {
                // Pending section header (exact title without الف)
                PendingSectionHeaderCard(count = pendingRows.size)
                if (pendingRows.isEmpty()) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        MokText(
                            text = "درخواست عضویت در انتظار بررسی برای این فیلتر وجود ندارد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    val sortedPending = remember(pendingRows, sortBy, sortDir) {
                        sortUnifiedRows(pendingRows, sortBy, sortDir)
                    }
                    MembershipRequestsCrmTable(
                        rows = sortedPending,
                        selectedIds = selectedPendingIds.toSet(),
                        onToggleSelect = { id ->
                            if (id in selectedPendingIds) selectedPendingIds.remove(id)
                            else selectedPendingIds.add(id)
                        },
                        onSelectAll = { checked ->
                            selectedPendingIds.clear()
                            if (checked) selectedPendingIds.addAll(sortedPending.map { it.id })
                        },
                        sortBy = sortBy,
                        sortDir = sortDir,
                        onChangeSort = { col ->
                            if (sortBy == col) sortDir = if (sortDir == "asc") "desc" else "asc"
                            else {
                                sortBy = col
                                sortDir = "asc"
                            }
                        },
                        onOpenDossier = { row ->
                            localDossierRow = row
                            onOpenDossier?.invoke(row)
                        },
                        onApprove = { row -> approveTargetRow = row },
                        onReject = { row -> rejectTargetRow = row },
                        onReview = { row ->
                            onPerformAction(row.toSectionMembershipItem(), SectionManagementAction.REVIEW, "ارجاع به بررسی تکمیلی")
                        },
                        onBulkAction = { act -> bulkDialogAction = act }
                    )
                }

                Spacer(Modifier.height(6.dp))
                ActiveSectionHeaderCard(count = activeOnlyRows.size)
                val displayedActive = remember(activeAndExpiringRows, expiringSoonOnly) {
                    if (expiringSoonOnly) activeAndExpiringRows.filter { it.isExpiringSoon || it.status == SectionMembershipStatus.EXPIRED }
                    else activeAndExpiringRows
                }
                if (displayedActive.isEmpty()) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        MokText(
                            text = if (expiringSoonOnly) "عضویت نزدیک به انقضایی یافت نشد." else "هنوز عضو فعال و تأییدشده‌ای در این ساختار ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    ActiveMembersValidityTable(
                        rows = displayedActive,
                        expiringSoonOnly = expiringSoonOnly,
                        expiringSoonCount = expiringSoonRows.size,
                        onToggleExpiringSoon = { expiringSoonOnly = !expiringSoonOnly },
                        onExportCsv = { onExportCsv?.invoke(displayedActive) },
                        onOpenDossier = { row ->
                            localDossierRow = row
                            onOpenDossier?.invoke(row)
                        },
                        onRenew = { row -> renewTargetRow = row },
                        onRevoke = { row -> revokeTargetRow = row },
                        onShowHistory = { row -> historyTargetRow = row }
                    )
                }
            }
        }

        // Dialogs for CRM table actions
        approveTargetRow?.let { row ->
            AlertDialog(
                onDismissRequest = { approveTargetRow = null },
                containerColor = WarmWhite,
                modifier = Modifier.testTag("section_action_confirm_dialog"),
                title = {
                    MokText(
                        text = "تأیید عضویت ۳۰ روزه • ${row.userName.ifBlank { row.userId }}",
                        color = ApproveGreen,
                        fontWeight = FontWeight.Normal
                    )
                },
                text = {
                    MokText(
                        text = "آیا مطمئن هستید که عضویت در «${row.sectionTitle}» را برای مدت ۳۰ روز آینده تأیید و فعال می‌کنید؟",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onPerformAction(row.toSectionMembershipItem(), SectionManagementAction.APPROVE, "تأیید عضویت ۳۰ روزه")
                            approveTargetRow = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ApproveGreen, contentColor = Color.White),
                        modifier = Modifier.testTag("section_action_confirm_btn")
                    ) {
                        MokText("تأیید و فعال‌سازی ۳۰ روزه", fontWeight = FontWeight.Normal)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { approveTargetRow = null }) { MokText("انصراف", color = TextPrimary) }
                }
            )
        }

        rejectTargetRow?.let { row ->
            MembershipRejectReasonDialog(
                userName = row.userName.ifBlank { row.userId },
                sectionTitle = row.sectionTitle.ifBlank { row.sectionId },
                onDismiss = { rejectTargetRow = null },
                onConfirm = { reason ->
                    onPerformAction(row.toSectionMembershipItem(), SectionManagementAction.REJECT, reason)
                    rejectTargetRow = null
                }
            )
        }

        revokeTargetRow?.let { row ->
            MembershipRevokeReasonDialog(
                userName = row.userName.ifBlank { row.userId },
                sectionTitle = row.sectionTitle.ifBlank { row.sectionId },
                onDismiss = { revokeTargetRow = null },
                onConfirm = { reason ->
                    onPerformAction(row.toSectionMembershipItem(), SectionManagementAction.REVOKE, reason)
                    revokeTargetRow = null
                }
            )
        }

        renewTargetRow?.let { row ->
            MembershipRenewDialog(
                row = row,
                onDismiss = { renewTargetRow = null },
                onConfirm = { days, reason ->
                    if (onRenewMembership != null) {
                        onRenewMembership(row, days, reason)
                    } else {
                        onPerformAction(row.toSectionMembershipItem(), SectionManagementAction.RENEW, reason)
                    }
                    renewTargetRow = null
                }
            )
        }

        historyTargetRow?.let { row ->
            MembershipHistoryDialog(
                row = row,
                auditLogs = auditLogs,
                onDismiss = { historyTargetRow = null }
            )
        }

        bulkDialogAction?.let { act ->
            BulkMembershipActionDialog(
                selectedCount = selectedPendingIds.size,
                action = act,
                onDismiss = { bulkDialogAction = null },
                onConfirm = { note ->
                    val ids = selectedPendingIds.toList()
                    if (onBulkAction != null) {
                        onBulkAction(ids, act, note)
                    } else {
                        ids.forEach { targetId ->
                            filteredLegacyItems.firstOrNull { it.id == targetId }?.let { item ->
                                onPerformAction(item, act, note)
                            }
                        }
                    }
                    selectedPendingIds.clear()
                    bulkDialogAction = null
                }
            )
        }

        localDossierRow?.let { row ->
            MembershipDossierDialog(
                row = row,
                dossier = selectedDossier,
                isLoading = dossierLoading,
                onDismiss = {
                    localDossierRow = null
                    onDismissDossier?.invoke()
                },
                onOpenUserCrmProfile = onOpenUserCrmProfile,
                onApprove = {
                    localDossierRow = null
                    approveTargetRow = row
                },
                onReject = {
                    localDossierRow = null
                    rejectTargetRow = row
                },
                onRenew = {
                    localDossierRow = null
                    renewTargetRow = row
                },
                onRevoke = {
                    localDossierRow = null
                    revokeTargetRow = row
                }
            )
        }
    }

    if (activeSubTab == "AUDIT") {
        val visibleLogs = auditLogs.filter {
            selectedSectionFilter == null || it.sectionType == selectedSectionFilter
        }
        if (visibleLogs.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    MokText(
                        text = "هنوز رویداد ممیزی برای این فیلتر ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(visibleLogs, key = { "sec_audit_${it.id}" }) { log ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MokText(
                            text = "${log.action} • ${log.sectionType.persianLabel} (${log.sectionId})",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "وضعیت: ${log.previousStatus.ifBlank { "—" }} ← ${log.newStatus} • کاربر: ${log.userId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                        if (log.note.isNotBlank()) {
                            MokText("یادداشت: ${log.note}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        MokText(
                            text = "اقدام‌کننده: ${log.actorUsername} (${log.actorRole}) • ${JalaliCalendar.formatIsoDateTimeJalali(log.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        return
    }

    // Legacy Card Mode fallback (preserved 100% for existing unit tests calling sectionMembershipManagementSection without unifiedRows)
    val renderCardsFallback = unifiedRows.isEmpty()
    if (renderCardsFallback) {
        val pendingList = filteredLegacyItems.filter { it.status.isPendingBucket }
        val activeList = filteredLegacyItems.filter { it.status == SectionMembershipStatus.ACTIVE }

        item { PendingSectionHeaderCard(count = pendingList.size) }

        if (pendingList.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    MokText(
                        text = "درخواست عضویت در انتظار بررسی برای این بخش وجود ندارد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(pendingList, key = { "sec_pend_${it.id}" }) { item ->
                SectionMembershipRowCard(
                    item = item,
                    onPerformAction = onPerformAction,
                    cardTestTag = "section_pending_item_${item.id}"
                )
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            ActiveSectionHeaderCard(count = activeList.size)
        }

        if (activeList.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    MokText(
                        text = "هنوز عضو فعال و تأییدشده‌ای در این بخش ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(activeList, key = { "sec_act_${it.id}" }) { item ->
                SectionMembershipRowCard(
                    item = item,
                    onPerformAction = onPerformAction,
                    cardTestTag = "section_active_item_${item.id}"
                )
            }
        }
    }

    // --- LIST C: SUSPENDED / REVOKED / REJECTED / EXPIRED ---
    if (restrictedRows.isNotEmpty()) {
        item {
            OutlinedButton(
                onClick = onToggleSuspendedList,
                border = BorderStroke(1.dp, ReviewBlue.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("section_toggle_restricted_btn")
            ) {
                MokText(
                    text = if (showSuspendedList) {
                        "بستن فهرست معلق / ردشده / لغوشده / منقضی (${restrictedRows.size})"
                    } else {
                        "نمایش سوابق معلق / ردشده / لغوشده / منقضی (${restrictedRows.size})"
                    },
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
        }
        if (showSuspendedList) {
            items(restrictedRows, key = { "sec_rest_${it.id}" }) { row ->
                SectionMembershipRowCard(
                    item = row.toSectionMembershipItem(),
                    onPerformAction = onPerformAction,
                    onRenew = if (row.status == SectionMembershipStatus.EXPIRED || row.status == SectionMembershipStatus.REVOKED) {
                        { item, note ->
                            if (onRenewMembership != null) onRenewMembership(row, 30, note)
                            else onPerformAction(item, SectionManagementAction.RENEW, note)
                        }
                    } else null,
                    cardTestTag = "section_restricted_item_${row.id}"
                )
            }
        }
    }
}

@Composable
private fun PendingSectionHeaderCard(count: Int) {
    Surface(
        color = FestivalAmber.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("section_pending_list_header")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.HourglassTop, contentDescription = null, tint = DarkBrown)
                MokText(
                    text = "درخواست‌های عضویت در انتظار بررسی",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            Surface(
                color = FestivalAmber,
                shape = RoundedCornerShape(999.dp)
            ) {
                MokText(
                    text = "${JalaliCalendar.toPersianDigits(count.toString())} مورد",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveSectionHeaderCard(count: Int) {
    Surface(
        color = ApproveGreen.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ApproveGreen.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("section_active_list_header")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ApproveGreen)
                MokText(
                    text = "اعضای فعال و تأییدشده",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            Surface(
                color = ApproveGreen,
                shape = RoundedCornerShape(999.dp)
            ) {
                MokText(
                    text = "${JalaliCalendar.toPersianDigits(count.toString())} عضو فعال",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

private fun sortUnifiedRows(
    rows: List<UnifiedMembershipRow>,
    sortBy: String,
    sortDir: String
): List<UnifiedMembershipRow> {
    val comparator = when (sortBy) {
        "userName" -> compareBy<UnifiedMembershipRow> { it.userName }
        "sectionTitle" -> compareBy { it.sectionTitle }
        "status" -> compareBy { it.status.persianLabel }
        else -> compareBy { it.createdAt }
    }
    val sorted = rows.sortedWith(comparator)
    return if (sortDir == "asc") sorted else sorted.reversed()
}

@Composable
private fun CountPill(
    label: String,
    count: Int,
    totalHint: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MokText(
                text = JalaliCalendar.toPersianDigits(count.toString()),
                style = MaterialTheme.typography.titleMedium,
                color = GoldLight,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = if (totalHint != count && totalHint > 0) "$label (کل: $totalHint)" else label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmWhite.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun SectionMembershipRowCard(
    item: SectionMembershipItem,
    onPerformAction: (SectionMembershipItem, SectionManagementAction, String) -> Unit,
    onRenew: ((SectionMembershipItem, String) -> Unit)? = null,
    cardTestTag: String
) {
    var pendingConfirmAction by remember(item.id) { mutableStateOf<SectionManagementAction?>(null) }
    var noteInput by remember(item.id) { mutableStateOf(item.adminNote) }
    var rejectReasonError by remember(item.id) { mutableStateOf(false) }

    val statusColor = when (item.effectiveStatus()) {
        SectionMembershipStatus.ACTIVE -> ApproveGreen
        SectionMembershipStatus.PENDING -> FestivalAmber
        SectionMembershipStatus.UNDER_REVIEW -> ReviewBlue
        SectionMembershipStatus.SUSPENDED -> ReviewBlue
        SectionMembershipStatus.EXPIRED -> FestivalAmber
        SectionMembershipStatus.REJECTED, SectionMembershipStatus.REVOKED -> RejectRed
    }

    val redAction = if (item.status == SectionMembershipStatus.ACTIVE) {
        SectionManagementAction.REVOKE
    } else {
        SectionManagementAction.REJECT
    }
    val blueAction = if (item.status == SectionMembershipStatus.ACTIVE) {
        SectionManagementAction.SUSPEND
    } else {
        SectionManagementAction.REVIEW
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(16.dp),
        borderStroke = BorderStroke(1.1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    MokText(
                        text = item.userName.ifBlank { item.userId },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "${item.sectionType.persianLabel}: ${item.sectionTitle.ifBlank { item.sectionId }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold,
                        fontWeight = FontWeight.Normal
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    MokText(
                        text = item.effectiveStatus().persianLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (item.endAtMs > 0L) {
                val endLabel = JalaliCalendar.epochMsToJalaliParts(item.endAtMs).formattedDate()
                MokText(
                    text = "اعتبار ۳۰ روزه تا $endLabel (${JalaliCalendar.toPersianDigits(item.remainingDaysAt().toString())} روز باقیمانده)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraditionalJade,
                    fontWeight = FontWeight.Normal
                )
            }

            if (item.userPhone.isNotBlank() || item.trackKey.isNotBlank()) {
                MokText(
                    text = buildString {
                        if (item.userPhone.isNotBlank()) append("تماس: ${item.userPhone}")
                        if (item.trackKey.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append("مسیر: ${item.trackKey}")
                        }
                        if (item.subUnit.isNotBlank()) append(" (${item.subUnit})")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.requestNote.isNotBlank()) {
                MokText(
                    text = "توضیح درخواست‌کننده: ${item.requestNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
            if (item.adminNote.isNotBlank()) {
                MokText(
                    text = "یادداشت مدیر: ${item.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onRenew != null) {
                    Button(
                        onClick = { pendingConfirmAction = SectionManagementAction.RENEW },
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Autorenew, contentDescription = "تمدید عضویت")
                        Spacer(Modifier.width(4.dp))
                        MokText("تمدید", fontWeight = FontWeight.Normal, style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Button(
                        onClick = { pendingConfirmAction = SectionManagementAction.APPROVE },
                        enabled = item.status != SectionMembershipStatus.ACTIVE,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ApproveGreen,
                            contentColor = Color.White,
                            disabledContainerColor = ApproveGreen.copy(alpha = 0.3f),
                            disabledContentColor = Color.White.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("section_approve_btn_${item.id}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "تأیید عضویت")
                        Spacer(Modifier.width(4.dp))
                        MokText("تأیید", fontWeight = FontWeight.Normal, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Button(
                    onClick = { pendingConfirmAction = redAction },
                    enabled = item.status != SectionMembershipStatus.REJECTED && item.status != SectionMembershipStatus.REVOKED,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RejectRed,
                        contentColor = Color.White,
                        disabledContainerColor = RejectRed.copy(alpha = 0.3f),
                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("section_reject_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = if (redAction == SectionManagementAction.REVOKE) Icons.Default.Block else Icons.Default.Close,
                        contentDescription = redAction.buttonLabel
                    )
                    Spacer(Modifier.width(4.dp))
                    MokText(
                        text = if (redAction == SectionManagementAction.REVOKE) "لغو" else "رد",
                        fontWeight = FontWeight.Normal,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Button(
                    onClick = { pendingConfirmAction = blueAction },
                    enabled = !(blueAction == SectionManagementAction.REVIEW && item.status == SectionMembershipStatus.UNDER_REVIEW) &&
                        !(blueAction == SectionManagementAction.SUSPEND && item.status == SectionMembershipStatus.SUSPENDED),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ReviewBlue,
                        contentColor = Color.White,
                        disabledContainerColor = ReviewBlue.copy(alpha = 0.3f),
                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("section_review_suspend_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = if (blueAction == SectionManagementAction.SUSPEND) Icons.Default.PauseCircle else Icons.Default.FactCheck,
                        contentDescription = blueAction.buttonLabel
                    )
                    Spacer(Modifier.width(4.dp))
                    MokText(
                        text = if (blueAction == SectionManagementAction.SUSPEND) "تعلیق" else "بررسی",
                        fontWeight = FontWeight.Normal,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    pendingConfirmAction?.let { action ->
        val actionColor = when (action) {
            SectionManagementAction.APPROVE, SectionManagementAction.RENEW -> ApproveGreen
            SectionManagementAction.REJECT, SectionManagementAction.REVOKE -> RejectRed
            SectionManagementAction.REVIEW, SectionManagementAction.SUSPEND -> ReviewBlue
        }
        val requiresNote = action == SectionManagementAction.REJECT
        AlertDialog(
            onDismissRequest = {
                pendingConfirmAction = null
                rejectReasonError = false
            },
            containerColor = WarmWhite,
            modifier = Modifier.testTag("section_action_confirm_dialog"),
            title = {
                MokText(
                    text = "${action.buttonLabel} • ${item.userName.ifBlank { item.userId }}",
                    color = actionColor,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                val promptMessage = when (action) {
                    SectionManagementAction.APPROVE -> "آیا مطمئن هستید که می‌خواهید عضویت این کاربر را به مدت ۳۰ روز در این بخش تأیید و فعال کنید؟"
                    SectionManagementAction.REJECT -> "آیا مطمئن هستید که می‌خواهید این درخواست عضویت را رد کنید؟ ذکر دلیل رد الزامی است."
                    SectionManagementAction.REVOKE -> "آیا مطمئن هستید که می‌خواهید عضویت فعال این کاربر را لغو و دسترسی او را به همین بخش قطع کنید؟"
                    SectionManagementAction.REVIEW -> "آیا می‌خواهید این درخواست را در وضعیت بررسی تکمیلی قرار دهید؟"
                    SectionManagementAction.SUSPEND -> "با تعلیق موقت، سوابق کاربر حفظ می‌شود اما دسترسی او به این بخش مسدود خواهد شد."
                    SectionManagementAction.RENEW -> "اعتبار عضویت برای ۳۰ روز دیگر تمدید خواهد شد."
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(
                        text = "$promptMessage\n\nبخش: ${item.sectionType.persianLabel} «${item.sectionTitle.ifBlank { item.sectionId }}»",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = {
                            noteInput = it
                            if (it.trim().isNotBlank()) rejectReasonError = false
                        },
                        isError = rejectReasonError,
                        label = { MokText(if (requiresNote) "دلیل رد درخواست (الزامی)" else "یادداشت یا دلیل مدیر (اختیاری)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("section_action_note_input")
                    )
                    if (rejectReasonError) {
                        MokText(
                            text = "لطفاً دلیل رد درخواست را وارد کنید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = RejectRed
                        )
                    }
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (requiresNote && noteInput.trim().isBlank()) {
                            rejectReasonError = true
                        } else if (action == SectionManagementAction.RENEW && onRenew != null) {
                            onRenew(item, noteInput)
                            pendingConfirmAction = null
                        } else {
                            onPerformAction(item, action, noteInput)
                            pendingConfirmAction = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = actionColor, contentColor = Color.White),
                    modifier = Modifier.testTag("section_action_confirm_btn")
                ) {
                    MokText("تأیید عملیات: ${action.buttonLabel}", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingConfirmAction = null
                    rejectReasonError = false
                }) {
                    MokText("انصراف", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
fun SectionMembershipUserCard(
    sectionType: SectionType,
    sectionId: String,
    sectionTitle: String,
    portalSession: PortalAuthSession,
    membership: SectionMembershipItem?,
    onRequireAuth: () -> Unit,
    onRequestMembership: (note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRequestDialog by remember { mutableStateOf(false) }
    var noteInput by remember { mutableStateOf("") }

    val status = membership?.effectiveStatus()
    val statusColor = when (status) {
        SectionMembershipStatus.ACTIVE -> ApproveGreen
        SectionMembershipStatus.PENDING, SectionMembershipStatus.EXPIRED -> FestivalAmber
        SectionMembershipStatus.UNDER_REVIEW, SectionMembershipStatus.SUSPENDED -> ReviewBlue
        SectionMembershipStatus.REJECTED, SectionMembershipStatus.REVOKED -> RejectRed
        null -> DeepGold
    }

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("section_user_card_${sectionType.wireValue}_$sectionId"),
        cardId = "section_membership_panel",
        sectionId = com.example.ui.theme.MokThemeSections.ORGANIZATIONS,
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.1.dp, statusColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    MokText(
                        text = "وضعیت عضویت مستقل در ${sectionType.persianLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = sectionTitle.ifBlank { sectionId },
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepGold
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    MokText(
                        text = status?.persianLabel ?: "عضویت ثبت نشده",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("section_user_status_${sectionType.wireValue}_$sectionId")
                    )
                }
            }

            when (status) {
                SectionMembershipStatus.ACTIVE -> {
                    val rem = membership?.remainingDaysAt() ?: 30
                    val endTxt = membership?.endAtMs?.takeIf { it > 0L }?.let {
                        " تا ${JalaliCalendar.epochMsToJalaliParts(it).formattedDate()} ($rem روز باقیمانده)"
                    }.orEmpty()
                    MokText(
                        text = "عضویت شما در این ${sectionType.persianLabel} فعال$endTxt و دسترسی به اتاق‌های صوتی خصوصی و امکانات اعضا برقرار است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TraditionalJade
                    )
                }
                SectionMembershipStatus.EXPIRED -> {
                    Surface(
                        color = FestivalAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = "اعتبار ۳۰ روزه عضویت شما در این ${sectionType.persianLabel} به پایان رسیده است. می‌توانید مجدداً درخواست تمدید یا عضویت ثبت کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                SectionMembershipStatus.SUSPENDED -> {
                    Surface(
                        color = ReviewBlue.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ReviewBlue.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = "عضویت شما در این ${sectionType.persianLabel} موقتاً معلق شده است؛ سوابق شما محفوظ بوده اما تا رفع تعلیق امکان استفاده از دسترسی‌های اختصاصی این بخش وجود ندارد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ReviewBlue,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                SectionMembershipStatus.REVOKED, SectionMembershipStatus.REJECTED -> {
                    Surface(
                        color = RejectRed.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RejectRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = if (status == SectionMembershipStatus.REVOKED) {
                                "عضویت شما در این ${sectionType.persianLabel} لغو شده است. در صورت نیاز می‌توانید درخواست بررسی مجدد ارسال کنید."
                            } else {
                                "درخواست عضویت قبلی شما در این ${sectionType.persianLabel} رد شده است."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = RejectRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                SectionMembershipStatus.PENDING, SectionMembershipStatus.UNDER_REVIEW -> {
                    MokText(
                        text = "درخواست عضویت شما فقط برای همین ${sectionType.persianLabel} ثبت شده و در انتظار تصمیم مستقل مدیر این بخش است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
                null -> {
                    MokText(
                        text = "عضویت در هر بخش کاملاً مستقل است؛ درخواست عضویت در «$sectionTitle» فقط برای همین بخش بررسی و ذخیره می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                }
            }

            if (membership != null && membership.adminNote.isNotBlank()) {
                MokText(
                    text = "پاسخ مدیریت: ${membership.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }

            if (status == null || status == SectionMembershipStatus.REJECTED || status == SectionMembershipStatus.REVOKED || status == SectionMembershipStatus.EXPIRED) {
                Button(
                    onClick = {
                        if (!portalSession.authenticated) {
                            onRequireAuth()
                        } else {
                            showRequestDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("section_membership_request_btn_${sectionType.wireValue}_$sectionId")
                ) {
                    MokText(
                        text = if (status == null) {
                            "درخواست عضویت در $sectionTitle"
                        } else {
                            "ثبت مجدد درخواست عضویت در $sectionTitle"
                        },
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }

    if (showRequestDialog) {
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            containerColor = WarmWhite,
            title = {
                MokText(
                    text = "درخواست عضویت در ${sectionType.persianLabel}: $sectionTitle",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                val summaryContact = buildString {
                    if (portalSession.displayName.isNotBlank()) append(portalSession.displayName)
                    if (portalSession.phone.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(JalaliCalendar.toPersianDigits(portalSession.phone))
                    }
                    if (portalSession.resolvedCity.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(portalSession.resolvedCity)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(
                        text = "این درخواست فقط برای بخش «$sectionTitle» ثبت می‌شود و عضویت سایر بخش‌ها را تغییر نمی‌دهد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    if (summaryContact.isNotBlank()) {
                        Surface(
                            color = com.example.ui.theme.CreamBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = "مشخصات ارسالی با درخواست (اسنپ‌شات مستقل): $summaryContact",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { MokText("توضیح یا معرفی کوتاه (اختیاری)") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("section_membership_request_note_input")
                    )
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestMembership(noteInput)
                        noteInput = ""
                        showRequestDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.testTag("section_membership_request_confirm_btn")
                ) {
                    MokText("ارسال درخواست", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) {
                    MokText("انصراف", color = TextPrimary)
                }
            }
        )
    }
}
