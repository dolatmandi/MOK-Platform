package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AdminCenterCategoryKey
import com.example.data.model.AdminCenterNavDestination
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.UserRole
import com.example.data.model.UnifiedStructureItem
import com.example.data.model.XlsxExportDataset
import com.example.ui.components.AdminEnsembleFilterState
import com.example.ui.components.AdminPhoneSubscriptionPanel
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.UnifiedAdminBreadcrumbBar
import com.example.ui.components.UnifiedAdminMenuPanel
import com.example.ui.components.buildAdminCenterMenuTree
import com.example.ui.components.sectionMembershipManagementSection
import com.example.ui.halls.AdminLiveHallsEditorDialog
import com.example.ui.halls.MusicHall
import com.example.ui.halls.adminLiveHallsSection
import com.example.ui.halls.rememberAdminLiveHallsState
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.BetmoViewModel
import com.example.util.MembershipXlsxExporter
import kotlinx.coroutines.launch

@Composable
fun UnifiedAdminCenterWorkspace(
    portalSession: PortalAuthSession,
    viewModel: BetmoViewModel,
    initialDestination: AdminCenterNavDestination? = null,
    onExitCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val unifiedStructures by viewModel.unifiedStructures.collectAsStateWithLifecycle()
    val hierarchicalTree by viewModel.hierarchicalFilterTree.collectAsStateWithLifecycle()
    val unifiedRows by viewModel.unifiedMembershipRows.collectAsStateWithLifecycle()
    val unifiedQuery by viewModel.unifiedMembershipsQuery.collectAsStateWithLifecycle()
    val analyticsReport by viewModel.unifiedAnalyticsReport.collectAsStateWithLifecycle()
    val selectedDossier by viewModel.selectedMembershipDossier.collectAsStateWithLifecycle()
    val dossierLoading by viewModel.dossierLoading.collectAsStateWithLifecycle()
    val selectedStructureDetail by viewModel.selectedStructureDetail.collectAsStateWithLifecycle()

    val sectionMemberships by viewModel.sectionMemberships.collectAsStateWithLifecycle()
    val sectionMembershipCounts by viewModel.sectionMembershipCounts.collectAsStateWithLifecycle()
    val sectionAuditLogs by viewModel.sectionMembershipAuditLogs.collectAsStateWithLifecycle()
    val managedUsers by viewModel.managedUsers.collectAsStateWithLifecycle()
    val execRequests by viewModel.clubExecutiveRequests.collectAsStateWithLifecycle()
    val pieceProposals by viewModel.pieceProposals.collectAsStateWithLifecycle()
    val archiveComments by viewModel.archiveComments.collectAsStateWithLifecycle()
    val bargRizanVideos by viewModel.bargRizanVideos.collectAsStateWithLifecycle()
    val mediaItems by viewModel.mediaItems.collectAsStateWithLifecycle()
    val managedHallBanners by viewModel.managedHallBanners.collectAsStateWithLifecycle()

    val crmMembersPage by viewModel.crmMembersPage.collectAsStateWithLifecycle()
    val adminUnifiedMemberships by viewModel.adminUnifiedMemberships.collectAsStateWithLifecycle()
    val unifiedMembershipLoading by viewModel.unifiedMembershipLoading.collectAsStateWithLifecycle()
    val crmFilterQuery by viewModel.crmFilterQuery.collectAsStateWithLifecycle()
    val crmLoading by viewModel.crmLoading.collectAsStateWithLifecycle()
    val selectedCrmDetail by viewModel.selectedCrmMemberDetail.collectAsStateWithLifecycle()
    val crmDetailLoading by viewModel.crmDetailLoading.collectAsStateWithLifecycle()
    val duplicatePhoneScan by viewModel.duplicatePhoneScanResult.collectAsStateWithLifecycle()

    var currentDestination by remember {
        mutableStateOf(
            initialDestination ?: AdminCenterNavDestination(
                routeId = "CENTER_OVERVIEW",
                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                title = "مرکز مدیریت ساختارها و اعضای MOK",
                parentTitle = "مرکز مدیریت ساختارها و اعضای MOK"
            )
        )
    }
    val backStack = remember { mutableStateListOf<AdminCenterNavDestination>() }

    // Preserved filter state across screens inside Unified Admin Center
    var membershipSearch by remember { mutableStateOf("") }
    var membershipSubTab by remember { mutableStateOf("LISTS") }
    var showSuspendedList by remember { mutableStateOf(false) }
    var selectedSectionFilter by remember { mutableStateOf<SectionType?>(null) }
    var capacitySectionFilter by remember { mutableStateOf<SectionType?>(null) }
    var capacitySearch by remember { mutableStateOf("") }
    var toolsSearch by remember { mutableStateOf("") }
    var toolsExecStageFilter by remember { mutableStateOf("ALL") }
    var selectedXlsxDataset by remember { mutableStateOf(XlsxExportDataset.USERS) }
    var selectedCrmUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeCrmDetailRecordId by remember { mutableStateOf<String?>(null) }
    var pendingXlsxToSave by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }
    var editingCapacityStructure by remember { mutableStateOf<UnifiedStructureItem?>(null) }
    var showCreateUserProfileDialog by remember { mutableStateOf(false) }
    var centerFeedback by remember { mutableStateOf("") }
    var unifiedFilterCategory by remember { mutableStateOf("ALL") }
    var unifiedSearchQuery by remember { mutableStateOf("") }
    var unifiedEnsembleFilters by remember { mutableStateOf(AdminEnsembleFilterState()) }
    val liveHallsBearerToken = portalSession.token.takeIf { portalSession.authenticated }.orEmpty()
    val liveHallsAdminController = rememberAdminLiveHallsState(liveHallsBearerToken)

    val xlsxCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { targetUri ->
        val pending = pendingXlsxToSave
        if (targetUri != null && pending != null) {
            MembershipXlsxExporter.writeXlsxToUri(context, targetUri, pending.second).fold(
                onSuccess = { centerFeedback = "فایل خروجی اکسل (${pending.first}) با موفقیت ذخیره شد." },
                onFailure = { centerFeedback = it.localizedMessage ?: "خطا در ذخیره فایل اکسل" }
            )
        }
        pendingXlsxToSave = null
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSectionMemberships()
        viewModel.refreshSectionMembershipAuditLogs()
        viewModel.refreshUnifiedAdminCenter()
        viewModel.refreshCrmMembers()
        viewModel.refreshDuplicatePhoneGroups()
        viewModel.refreshAdminUnifiedMemberships(category = unifiedFilterCategory, query = unifiedSearchQuery)
    }

    LaunchedEffect(currentDestination.sectionType, currentDestination.sectionId) {
        val stType = currentDestination.sectionType
        val stId = currentDestination.sectionId
        if (stType != null && stId.isNotBlank()) {
            viewModel.loadStructureDetail(stType, stId)
        } else {
            viewModel.clearStructureDetail()
        }
    }

    fun navigateTo(next: AdminCenterNavDestination) {
        if (next.routeId != currentDestination.routeId || next.sectionId != currentDestination.sectionId) {
            backStack.add(currentDestination)
        }
        currentDestination = next
        if (next.category == AdminCenterCategoryKey.CAPACITY_MGMT) {
            capacitySectionFilter = next.sectionType
        }
        if (next.auditMode) {
            membershipSubTab = "AUDIT"
        } else if (next.routeId.startsWith("MEMBERSHIPS_")) {
            membershipSubTab = "LISTS"
        }
        viewModel.updateUnifiedMembershipsQuery { q ->
            q.copy(
                filterKey = if (next.sectionId.isNotBlank() && next.sectionType != null) {
                    "${next.sectionType.wireValue}:${next.sectionId}"
                } else if (next.sectionType != null) {
                    "TYPE:${next.sectionType.wireValue}"
                } else {
                    q.filterKey
                },
                statusBucket = next.membershipFilterStatus
            )
        }
    }

    fun navigateBack() {
        if (backStack.isNotEmpty()) {
            currentDestination = backStack.removeAt(backStack.lastIndex)
        } else if (currentDestination.routeId != "CENTER_OVERVIEW") {
            currentDestination = AdminCenterNavDestination(
                routeId = "CENTER_OVERVIEW",
                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                title = "مرکز مدیریت ساختارها و اعضای MOK"
            )
        } else {
            onExitCenter()
        }
    }

    BackHandler { navigateBack() }

    val isOwnerOrAdmin = portalSession.role == UserRole.OWNER || portalSession.role == UserRole.ADMIN
    val canManageUsers = isOwnerOrAdmin || portalSession.hasPermission("USERS")
    val canManageStructures = isOwnerOrAdmin || portalSession.hasPermission("PAGES") || portalSession.hasPermission("ARTISTS")
    val canManageContent = isOwnerOrAdmin || portalSession.hasPermission("REQUESTS") || portalSession.hasPermission("PAGES")

    val clubArchiveMedia = remember(mediaItems) {
        mediaItems.filter {
            it.sourceSection.equals("CLUB_ARCHIVE", ignoreCase = true) ||
                it.id.startsWith("club_arch_")
        }
    }

    val menuTree = remember(
        unifiedStructures,
        analyticsReport,
        managedUsers.size,
        sectionAuditLogs.size,
        execRequests.size,
        pieceProposals.size,
        archiveComments.size,
        managedHallBanners.size,
        bargRizanVideos.size,
        canManageUsers,
        canManageStructures,
        canManageContent
    ) {
        buildAdminCenterMenuTree(
            structures = unifiedStructures,
            analytics = analyticsReport,
            totalUsersCount = analyticsReport.totalUnifiedAccounts.coerceAtLeast(analyticsReport.totalUsers.coerceAtLeast(managedUsers.size)),
            auditLogsCount = sectionAuditLogs.size,
            execRequestsCount = execRequests.size,
            pieceProposalsCount = pieceProposals.size,
            commentsCount = archiveComments.size,
            archiveCount = execRequests.count {
                it.status.equals("ARCHIVED", ignoreCase = true) ||
                    it.status.equals("COMPLETED", ignoreCase = true) ||
                    it.status.equals("FILMED_PUBLISHED", ignoreCase = true) ||
                    it.publishedVideoUrl.isNotBlank()
            },
            canManageUsers = canManageUsers,
            canManageStructures = canManageStructures,
            canManageContent = canManageContent,
            hallBannersCount = managedHallBanners.size,
            bargRizanVideosCount = bargRizanVideos.size
        )
    }

    fun exportUnifiedXlsx(dataset: XlsxExportDataset, saveToDevice: Boolean) {
        val activeSearch = when {
            currentDestination.routeId == "CRM_USERS" -> crmFilterQuery.q
            currentDestination.category == AdminCenterCategoryKey.CAPACITY_MGMT -> capacitySearch
            else -> unifiedQuery.searchQuery
        }
        viewModel.exportUnifiedXlsxBytes(
            dataset = dataset,
            searchQuery = activeSearch
        ) { res ->
            res.fold(
                onSuccess = { (fileName, bytes) ->
                    if (saveToDevice) {
                        pendingXlsxToSave = fileName to bytes
                        xlsxCreateLauncher.launch(fileName)
                    } else {
                        MembershipXlsxExporter.exportToCacheAndShareIntent(
                            context = context,
                            xlsxBytes = bytes,
                            fileNamePrefix = fileName.removeSuffix(".xlsx")
                        ).fold(
                            onSuccess = { intent ->
                                runCatching { context.startActivity(intent) }
                                    .onFailure { centerFeedback = "برنامه‌ای برای اشتراک‌گذاری فایل XLSX یافت نشد." }
                            },
                            onFailure = { centerFeedback = it.localizedMessage ?: "خطا در آماده‌سازی فایل خروجی XLSX" }
                        )
                    }
                },
                onFailure = { centerFeedback = it.localizedMessage ?: "خطا در تولید خروجی اکسل" }
            )
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MokAdminPalette.Canvas)
            .testTag("unified_admin_center_workspace")
    ) {
        val isCompact = maxWidth < 840.dp

        val mainContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxSize()) {
                UnifiedAdminBreadcrumbBar(
                    destination = currentDestination,
                    isCompactLayout = isCompact,
                    onOpenToolsMenu = { scope.launch { drawerState.open() } },
                    onNavigateRootCenter = {
                        backStack.clear()
                        currentDestination = AdminCenterNavDestination(
                            routeId = "CENTER_OVERVIEW",
                            category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                            title = "مرکز مدیریت ساختارها و اعضای MOK"
                        )
                    },
                    onNavigateBack = { navigateBack() }
                )

                if (centerFeedback.isNotBlank()) {
                    Surface(
                        color = MokAdminPalette.Navy50,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, MokAdminPalette.Navy700.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        MokText(
                            text = centerFeedback,
                            color = MokAdminPalette.Navy900,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("unified_center_content_list"),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when {
                        currentDestination.routeId == "CENTER_OVERVIEW" -> {
                            unifiedAdminCenterOverviewSection(
                                analytics = analyticsReport,
                                structures = unifiedStructures,
                                onNavigate = ::navigateTo,
                                onExportExcel = { exportUnifiedXlsx(XlsxExportDataset.ACTIVE_MEMBERS, false) }
                            )
                        }
                        currentDestination.routeId == "CRM_USERS" -> {
                            adminMemberCrmSection(
                                page = crmMembersPage,
                                query = crmFilterQuery,
                                isLoading = crmLoading,
                                selectedUserIds = selectedCrmUserIds,
                                canManageUsers = canManageUsers,
                                canManageMemberships = isOwnerOrAdmin || portalSession.hasPermission("REQUESTS"),
                                canSendNotifications = isOwnerOrAdmin || portalSession.hasPermission("PAGES"),
                                onQueryChange = { viewModel.updateCrmQuery(it) },
                                onRefresh = {
                                    viewModel.refreshCrmMembers()
                                    viewModel.refreshDuplicatePhoneGroups()
                                    viewModel.refreshAdminUnifiedMemberships(
                                        category = unifiedFilterCategory,
                                        query = unifiedSearchQuery
                                    )
                                },
                                onToggleSelectUser = { uid ->
                                    selectedCrmUserIds = if (uid in selectedCrmUserIds) selectedCrmUserIds - uid else selectedCrmUserIds + uid
                                },
                                onSelectAllVisible = { checked ->
                                    selectedCrmUserIds = if (checked) crmMembersPage.members.map { it.userId }.toSet() else emptySet()
                                },
                                onClearSelection = { selectedCrmUserIds = emptySet() },
                                onOpenMemberDetail = { rec ->
                                    activeCrmDetailRecordId = rec.userId
                                    viewModel.loadCrmMemberDetail(rec.userId)
                                },
                                onExecuteBulkAction = { ids, action, days, note ->
                                    viewModel.executeBulkCrmAction(ids, action, days, note)
                                },
                                onSendTargetedNotifToSelected = {
                                    centerFeedback = "برای ارسال اعلان هدفمند، از بخش «تیکت‌ها و اعلان‌ها» استفاده کنید."
                                },
                                duplicateScan = duplicatePhoneScan,
                                onMergeDuplicateUsers = { primaryId, secondaryId, resolvedPhone, reason ->
                                    viewModel.mergeDuplicateUsers(
                                        primaryUserId = primaryId,
                                        secondaryUserId = secondaryId,
                                        resolvedPhone = resolvedPhone,
                                        reason = reason
                                    ) { res ->
                                        res.fold(
                                            onSuccess = {
                                                centerFeedback = "ادغام دستی حساب‌ها با موفقیت انجام شد (${it.primaryUserId} ← ${it.secondaryUserId})."
                                            },
                                            onFailure = {
                                                centerFeedback = it.localizedMessage ?: "خطا در ادغام دستی حساب‌ها"
                                            }
                                        )
                                    }
                                },
                                onExportXlsx = { ds -> exportUnifiedXlsx(ds, false) },
                                byUserCountdown = adminUnifiedMemberships.byUserCountdown,
                                serverTimeMs = adminUnifiedMemberships.serverTimeMs,
                                onOpenCreateUserDialog = if (canManageUsers) {
                                    { showCreateUserProfileDialog = true }
                                } else null
                            )
                            item(key = "admin_unified_membership_panel") {
                                AdminPhoneSubscriptionPanel(
                                    overview = adminUnifiedMemberships,
                                    isLoading = unifiedMembershipLoading,
                                    canManage = isOwnerOrAdmin || canManageUsers || portalSession.hasPermission("REQUESTS"),
                                    activeCategory = unifiedFilterCategory,
                                    searchQuery = unifiedSearchQuery,
                                    ensembleFilters = unifiedEnsembleFilters,
                                    onEnsembleFiltersChange = { next ->
                                        unifiedEnsembleFilters = next
                                        viewModel.refreshAdminUnifiedMemberships(
                                            category = unifiedFilterCategory,
                                            status = next.status,
                                            query = unifiedSearchQuery,
                                            pillarId = next.pillarId,
                                            categoryId = next.categoryId,
                                            subCategoryId = next.subCategoryId,
                                            ageGroupKey = next.ageGroupKey,
                                            requestKind = next.requestKind,
                                            sortBy = next.sortBy
                                        )
                                    },
                                    onCategoryChange = { cat ->
                                        unifiedFilterCategory = cat
                                        val nextEns = if (cat != "ENSEMBLES") AdminEnsembleFilterState() else unifiedEnsembleFilters
                                        unifiedEnsembleFilters = nextEns
                                        viewModel.refreshAdminUnifiedMemberships(
                                            category = cat,
                                            status = nextEns.status,
                                            query = unifiedSearchQuery,
                                            pillarId = nextEns.pillarId,
                                            categoryId = nextEns.categoryId,
                                            subCategoryId = nextEns.subCategoryId,
                                            ageGroupKey = nextEns.ageGroupKey,
                                            requestKind = nextEns.requestKind,
                                            sortBy = nextEns.sortBy
                                        )
                                    },
                                    onSearchChange = { q ->
                                        unifiedSearchQuery = q
                                        viewModel.refreshAdminUnifiedMemberships(
                                            category = unifiedFilterCategory,
                                            status = unifiedEnsembleFilters.status,
                                            query = q,
                                            pillarId = unifiedEnsembleFilters.pillarId,
                                            categoryId = unifiedEnsembleFilters.categoryId,
                                            subCategoryId = unifiedEnsembleFilters.subCategoryId,
                                            ageGroupKey = unifiedEnsembleFilters.ageGroupKey,
                                            requestKind = unifiedEnsembleFilters.requestKind,
                                            sortBy = unifiedEnsembleFilters.sortBy
                                        )
                                    },
                                    onRefresh = {
                                        viewModel.refreshAdminUnifiedMemberships(
                                            category = unifiedFilterCategory,
                                            status = unifiedEnsembleFilters.status,
                                            query = unifiedSearchQuery,
                                            pillarId = unifiedEnsembleFilters.pillarId,
                                            categoryId = unifiedEnsembleFilters.categoryId,
                                            subCategoryId = unifiedEnsembleFilters.subCategoryId,
                                            ageGroupKey = unifiedEnsembleFilters.ageGroupKey,
                                            requestKind = unifiedEnsembleFilters.requestKind,
                                            sortBy = unifiedEnsembleFilters.sortBy
                                        )
                                    },
                                    onRunExpirySweep = {
                                        viewModel.triggerUnifiedMembershipSweep(
                                            category = unifiedFilterCategory,
                                            query = unifiedSearchQuery
                                        )
                                    },
                                    onPerformAction = { recordId, action, note ->
                                        viewModel.performAdminUnifiedMembershipAction(
                                            recordId = recordId,
                                            action = action,
                                            note = note,
                                            category = unifiedFilterCategory,
                                            query = unifiedSearchQuery
                                        )
                                    }
                                )
                            }
                        }
                        currentDestination.category == AdminCenterCategoryKey.CAPACITY_MGMT -> {
                            unifiedCapacityManagementSection(
                                structures = unifiedStructures,
                                analytics = analyticsReport,
                                selectedSectionFilter = capacitySectionFilter ?: currentDestination.sectionType,
                                canEditCapacity = canManageStructures,
                                searchQuery = capacitySearch,
                                onSearchQueryChange = { capacitySearch = it },
                                onSelectSectionFilter = { secType -> capacitySectionFilter = secType },
                                onOpenStructureDetail = { st ->
                                    val destCat = when (st.sectionType) {
                                        SectionType.HOUSE -> AdminCenterCategoryKey.HOUSES
                                        SectionType.CLUB -> AdminCenterCategoryKey.CLUBS
                                        SectionType.HALL -> AdminCenterCategoryKey.HALLS
                                        SectionType.ORGANIZATION -> AdminCenterCategoryKey.ORGANIZATIONS
                                    }
                                    navigateTo(
                                        AdminCenterNavDestination(
                                            routeId = "${st.sectionType.wireValue}_UNIT_${st.id}",
                                            category = destCat,
                                            title = st.title,
                                            sectionType = st.sectionType,
                                            sectionId = st.id,
                                            subCategoryKey = st.subCategoryKey,
                                            orgSectorKey = st.sectorKey
                                        )
                                    )
                                },
                                onEditCapacity = { st -> editingCapacityStructure = st },
                                onSaveCapacitySettings = { upd ->
                                    viewModel.updateUnifiedStructureSettings(upd)
                                    centerFeedback = "تنظیمات ظرفیت «${upd.title}» ذخیره و همگام‌سازی شد."
                                }
                            )
                        }
                        currentDestination.routeId.startsWith("MEMBERSHIPS_") -> {
                            val filteredByRoute = when (currentDestination.membershipFilterStatus) {
                                "PENDING" -> unifiedRows.filter { it.status.isPendingBucket }
                                "ACTIVE" -> unifiedRows.filter { it.status == SectionMembershipStatus.ACTIVE || it.status == SectionMembershipStatus.EXPIRED }
                                "REJECTED" -> unifiedRows.filter { it.status == SectionMembershipStatus.REJECTED }
                                "REVOKED_EXPIRED" -> unifiedRows.filter {
                                    it.status == SectionMembershipStatus.REVOKED ||
                                        it.status == SectionMembershipStatus.EXPIRED ||
                                        it.status == SectionMembershipStatus.SUSPENDED
                                }
                                else -> unifiedRows
                            }
                            if (currentDestination.routeId == "MEMBERSHIPS_REJECTED" || currentDestination.routeId == "MEMBERSHIPS_REVOKED_EXPIRED") {
                                item {
                                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                                        MokText(
                                            text = "${currentDestination.title}: ${filteredByRoute.size} رکورد",
                                            color = TextPrimary,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                            sectionMembershipManagementSection(
                                memberships = sectionMemberships,
                                counts = sectionMembershipCounts,
                                auditLogs = sectionAuditLogs,
                                selectedSectionFilter = selectedSectionFilter,
                                onSelectSectionFilter = { selectedSectionFilter = it },
                                searchQuery = membershipSearch,
                                onSearchQueryChange = { membershipSearch = it },
                                activeSubTab = membershipSubTab,
                                onSelectSubTab = { membershipSubTab = it },
                                showSuspendedList = showSuspendedList || currentDestination.routeId in setOf("MEMBERSHIPS_REJECTED", "MEMBERSHIPS_REVOKED_EXPIRED"),
                                onToggleSuspendedList = { showSuspendedList = !showSuspendedList },
                                onRefresh = {
                                    viewModel.refreshSectionMemberships()
                                    viewModel.refreshSectionMembershipAuditLogs()
                                    viewModel.refreshUnifiedAdminCenter()
                                },
                                onPerformAction = { item, action, note ->
                                    viewModel.performSectionMembershipAction(item.id, action, note)
                                },
                                hierarchicalNodes = hierarchicalTree,
                                selectedHierarchyKey = unifiedQuery.filterKey,
                                onSelectHierarchyKey = { newKey ->
                                    viewModel.updateUnifiedMembershipsQuery { q -> q.copy(filterKey = newKey, page = 1) }
                                },
                                unifiedRows = filteredByRoute,
                                structures = unifiedStructures,
                                onRenewMembership = { row, days, reason ->
                                    viewModel.renewSectionMembership(row.id, days, reason, row.version)
                                },
                                onOpenDossier = { row -> viewModel.loadMembershipDossier(row.id) },
                                onBulkAction = { ids, action, note ->
                                    viewModel.performBulkSectionMembershipAction(ids, action, note)
                                },
                                onExportCsv = {
                                    val ds = if (currentDestination.membershipFilterStatus == "ACTIVE") {
                                        XlsxExportDataset.ACTIVE_MEMBERS
                                    } else {
                                        XlsxExportDataset.APPLICATIONS
                                    }
                                    exportUnifiedXlsx(ds, false)
                                },
                                onOpenUserCrmProfile = { uid ->
                                    activeCrmDetailRecordId = uid
                                    viewModel.loadCrmMemberDetail(uid)
                                },
                                selectedDossier = selectedDossier,
                                dossierLoading = dossierLoading,
                                onDismissDossier = { viewModel.clearMembershipDossier() }
                            )
                        }
                        currentDestination.sectionId.isNotBlank() && selectedStructureDetail != null -> {
                            val currentStructureDetail = selectedStructureDetail ?: return@LazyColumn
                            unifiedStructureDetailSection(
                                detail = currentStructureDetail,
                                auditLogs = sectionAuditLogs,
                                onPerformMembershipAction = { row, act, note ->
                                    viewModel.performSectionMembershipAction(row.id, act, note) { ok ->
                                        if (ok) viewModel.loadStructureDetail(currentDestination.sectionType!!, currentDestination.sectionId)
                                    }
                                },
                                onRenewMembership = { row, days, reason ->
                                    viewModel.renewSectionMembership(row.id, days, reason, row.version) { ok ->
                                        if (ok) viewModel.loadStructureDetail(currentDestination.sectionType!!, currentDestination.sectionId)
                                    }
                                },
                                onSaveSettings = { upd ->
                                    viewModel.updateUnifiedStructureSettings(upd)
                                },
                                onOpenDossier = { row -> viewModel.loadMembershipDossier(row.id) }
                            )
                        }
                        currentDestination.routeId == "HALLS_LIVE_V2" -> {
                            adminLiveHallsSection(
                                bearerToken = liveHallsBearerToken,
                                halls = liveHallsAdminController.halls,
                                themeConfig = liveHallsAdminController.themeConfig,
                                isLoading = liveHallsAdminController.isLoading,
                                isSavingTheme = liveHallsAdminController.isSavingTheme,
                                feedback = liveHallsAdminController.feedback,
                                selectedMonitoringHallId = liveHallsAdminController.selectedMonitoringHallId,
                                monitoringInfo = liveHallsAdminController.monitoringInfo,
                                analyticsInfo = liveHallsAdminController.analyticsInfo,
                                activeTabKey = liveHallsAdminController.activeTabKey,
                                onSelectTab = { liveHallsAdminController.activeTabKey = it },
                                onRefresh = { liveHallsAdminController.refreshAll() },
                                onCreateHall = { liveHallsAdminController.editingHall = MusicHall() },
                                onEditHall = { liveHallsAdminController.editingHall = it },
                                onLifecycleAction = { hall, action -> liveHallsAdminController.runLifecycle(hall, action) },
                                onSelectMonitoringHall = { liveHallsAdminController.loadMonitoring(it) },
                                onDeleteComment = { hId, cId -> liveHallsAdminController.deleteComment(hId, cId) },
                                onUnblockActor = { hId, key -> liveHallsAdminController.unblockActor(hId, key) },
                                onSaveTheme = { liveHallsAdminController.saveTheme(it) }
                            )
                        }
                        currentDestination.sectionType != null -> {
                            unifiedStructureDirectorySection(
                                destination = currentDestination,
                                structures = unifiedStructures,
                                onOpenStructureDetail = { st ->
                                    navigateTo(
                                        AdminCenterNavDestination(
                                            routeId = "${st.sectionType.wireValue}_UNIT_${st.id}",
                                            category = currentDestination.category,
                                            title = st.title,
                                            sectionType = st.sectionType,
                                            sectionId = st.id,
                                            subCategoryKey = st.subCategoryKey,
                                            orgSectorKey = st.sectorKey
                                        )
                                    )
                                },
                                onFilterSubCategory = ::navigateTo
                            )
                        }
                        currentDestination.category == AdminCenterCategoryKey.ACTIVITIES_CONTENT -> {
                            unifiedActivitiesContentSection(
                                activeTabKey = currentDestination.activityTabKey,
                                execRequests = execRequests,
                                pieceProposals = pieceProposals,
                                archiveComments = archiveComments,
                                onSelectTab = { tab ->
                                    navigateTo(
                                        currentDestination.copy(
                                            routeId = "ACT_$tab",
                                            activityTabKey = tab
                                        )
                                    )
                                },
                                onUpdateExecRequestStatus = { id, st, note ->
                                    viewModel.updateClubExecutiveRequestStatus(id, st, note)
                                },
                                onDeletePieceProposal = { viewModel.deletePieceProposal(it) },
                                onDeleteArchiveComment = { viewModel.deleteArchiveComment(it) },
                                bargRizanVideos = bargRizanVideos,
                                clubArchiveMedia = clubArchiveMedia,
                                managedHallBanners = managedHallBanners,
                                searchQuery = toolsSearch,
                                onSearchQueryChange = { toolsSearch = it },
                                execStageFilter = toolsExecStageFilter,
                                onExecStageFilterChange = { toolsExecStageFilter = it },
                                onUpdateExecRequestWorkflow = viewModel::updateClubExecutionRequestWorkflow,
                                onPublishExecRequestVideo = viewModel::publishClubExecutionVideoToArchive,
                                onSaveManagedHallBanner = viewModel::saveManagedHallBanner,
                                onDeleteManagedHallBanner = viewModel::deleteManagedHallBanner,
                                onNavigateToRealHallsCapacity = {
                                    navigateTo(
                                        AdminCenterNavDestination(
                                            routeId = "CAPACITY_HALLS",
                                            category = AdminCenterCategoryKey.CAPACITY_MGMT,
                                            title = "ظرفیت تالارها",
                                            sectionType = SectionType.HALL
                                        )
                                    )
                                }
                            )
                        }
                        currentDestination.category == AdminCenterCategoryKey.REPORTS_STATS -> {
                            unifiedReportsAnalyticsSection(
                                activeReportTab = currentDestination.reportTabKey,
                                report = analyticsReport,
                                onSelectReportTab = { tab ->
                                    navigateTo(
                                        currentDestination.copy(
                                            routeId = "REP_$tab",
                                            reportTabKey = tab
                                        )
                                    )
                                },
                                onShareExcelCsv = { exportUnifiedXlsx(selectedXlsxDataset, false) },
                                onSaveExcelCsvToDevice = { exportUnifiedXlsx(selectedXlsxDataset, true) },
                                selectedXlsxDataset = selectedXlsxDataset,
                                onSelectXlsxDataset = { selectedXlsxDataset = it },
                                onExportXlsx = { ds, saveToDevice -> exportUnifiedXlsx(ds, saveToDevice) }
                            )
                        }
                        else -> {
                            unifiedAdminCenterOverviewSection(
                                analytics = analyticsReport,
                                structures = unifiedStructures,
                                onNavigate = ::navigateTo,
                                onExportExcel = { exportUnifiedXlsx(XlsxExportDataset.ACTIVE_MEMBERS, false) }
                            )
                        }
                    }
                }
            }
        }

        if (isCompact) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MokAdminPalette.Surface,
                        modifier = Modifier.width(305.dp)
                    ) {
                        UnifiedAdminMenuPanel(
                            categories = menuTree,
                            activeDestination = currentDestination,
                            onSelectDestination = { dest ->
                                navigateTo(dest)
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                }
            ) {
                mainContent()
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                UnifiedAdminMenuPanel(
                    categories = menuTree,
                    activeDestination = currentDestination,
                    onSelectDestination = ::navigateTo,
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                )
                VerticalDivider(color = MokAdminPalette.Border)
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainContent()
                }
            }
        }
    }

    // Linked CRM Member Detail Dialog
    val targetCrmId = activeCrmDetailRecordId
    if (targetCrmId != null) {
        val summaryRec = crmMembersPage.members.firstOrNull { it.userId == targetCrmId }
            ?: selectedCrmDetail?.member
        if (summaryRec != null) {
            CrmMemberDetailDialog(
                member = summaryRec,
                detail = selectedCrmDetail,
                isLoading = crmDetailLoading,
                canManageUsers = isOwnerOrAdmin || portalSession.hasPermission("USERS"),
                canManageMemberships = isOwnerOrAdmin || portalSession.hasPermission("REQUESTS"),
                canSendNotifications = isOwnerOrAdmin || portalSession.hasPermission("PAGES"),
                onDismiss = {
                    activeCrmDetailRecordId = null
                    viewModel.clearCrmMemberDetail()
                },
                onReviewMembership = { source, recordId, action, adminNote, extendDays ->
                    viewModel.reviewCrmMembership(source, recordId, action, adminNote, extendDays)
                },
                onBulkUserAction = { ids, action, days, note ->
                    viewModel.executeBulkCrmAction(ids, action, days, note)
                },
                onSendNotificationToMember = {
                    activeCrmDetailRecordId = null
                    centerFeedback = "ارسال پیام به عضو از بخش تیکت‌ها و اعلان‌ها در دسترس است."
                },
                onUpdateMemberProfile = { form, done ->
                    viewModel.adminUpdateUserProfile(
                        targetUserIdOrPhone = form.targetUserIdOrPhone,
                        firstName = form.firstName,
                        lastName = form.lastName,
                        phone = form.phone.takeIf { it.isNotBlank() },
                        position = form.position,
                        role = form.role,
                        angelsStatus = form.angelsStatus,
                        primaryInstrument = form.primaryInstrument,
                        goalSummary = form.goalSummary,
                        city = form.city,
                        specialty = form.specialty,
                        bio = form.bio,
                        publicUsername = form.publicUsername.takeIf { it.isNotBlank() },
                        onComplete = { ok ->
                            if (ok) {
                                viewModel.loadCrmMemberDetail(targetCrmId)
                                viewModel.refreshCrmMembers()
                                centerFeedback = "پروفایل کاربر با موفقیت ذخیره و همگام‌سازی شد."
                            }
                            done(ok)
                        }
                    )
                }
            )
        }
    }

    if (showCreateUserProfileDialog) {
        AdminCreateUserProfileDialog(
            allowOrgManagerRole = portalSession.role == com.example.data.model.UserRole.OWNER,
            onDismiss = { showCreateUserProfileDialog = false },
            onSubmit = { form, onResult ->
                viewModel.adminCreateUserProfile(
                    phone = form.phone,
                    firstName = form.firstName,
                    lastName = form.lastName,
                    publicUsername = form.publicUsername,
                    password = form.password,
                    position = form.position,
                    role = form.role,
                    angelsStatus = form.angelsStatus,
                    primaryInstrument = form.primaryInstrument,
                    goalSummary = form.goalSummary,
                    city = form.city,
                    specialty = form.specialty,
                    bio = form.bio,
                    attachToExisting = form.attachToExisting,
                    onResult = { res ->
                        res.fold(
                            onSuccess = { created ->
                                centerFeedback = created.message.ifBlank {
                                    if (created.attachedToExisting) {
                                        "پروفایل برای کاربر موجود ثبت و همگام‌سازی شد."
                                    } else {
                                        "کاربر و پروفایل جدید با موفقیت ایجاد شد."
                                    }
                                }
                                onResult(Result.success(centerFeedback.orEmpty()))
                            },
                            onFailure = { err ->
                                onResult(Result.failure(err))
                            }
                        )
                    }
                )
            }
        )
    }

    val editingTarget = editingCapacityStructure
    if (editingTarget != null) {
        CapacityEditDialog(
            structure = editingTarget,
            onDismiss = { editingCapacityStructure = null },
            onSave = { upd ->
                viewModel.updateUnifiedStructureSettings(upd)
                centerFeedback = "تنظیمات ظرفیت «${upd.title}» ذخیره و همگام‌سازی شد."
                editingCapacityStructure = null
            }
        )
    }

    val editingLiveHall = liveHallsAdminController.editingHall
    if (editingLiveHall != null) {
        AdminLiveHallsEditorDialog(
            initial = editingLiveHall,
            isSubmitting = liveHallsAdminController.isSubmittingHall,
            onDismiss = { liveHallsAdminController.editingHall = null },
            onSave = { updated -> liveHallsAdminController.saveHall(updated) }
        )
    }
}
