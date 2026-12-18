package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.screens.CapacityEditDialog
import com.example.ui.screens.unifiedCapacityManagementSection
import com.example.ui.screens.unifiedReportsAnalyticsSection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AdminAnalyticsReport
import com.example.data.model.AdminCenterCategoryKey
import com.example.data.model.AppUser
import com.example.data.model.AuthAudience
import com.example.data.model.BackendAdminAccount
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.CrmFilterQuery
import com.example.data.model.CrmMemberRecord
import com.example.data.model.CrmMembersPage
import com.example.data.model.CrmSummaryCounters
import com.example.data.model.DuplicatePhoneAccountItem
import com.example.data.model.DuplicatePhoneGroup
import com.example.data.model.DuplicatePhoneScanResult
import com.example.data.model.ManagedHallBanner
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.data.model.SpaceArchiveComment
import com.example.data.model.SpacePieceProposal
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.StructureSettingsUpdate
import com.example.data.model.UnifiedStructureItem
import com.example.data.model.UserRole
import com.example.data.model.XlsxExportDataset
import com.example.data.repository.AdminCrmProjectionHelper
import com.example.data.repository.BtmoCommunityRepository
import com.example.data.repository.UnifiedAdminProjectionHelper
import com.example.ui.components.buildAdminCenterMenuTree
import com.example.ui.screens.adminMemberCrmSection
import com.example.ui.screens.unifiedActivitiesContentSection
import com.example.ui.screens.unifiedCapacityManagementSection
import com.example.ui.screens.unifiedReportsAnalyticsSection
import com.example.ui.theme.BetmoTheme
import com.example.util.MembershipXlsxExporter
import com.example.util.ServerClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp")
class Part2AdminCenterIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ownerSession = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        userId = com.example.data.model.PRIMARY_OWNER_STABLE_ID,
        username = com.example.data.model.PRIMARY_OWNER_USERNAME,
        displayName = "مالک پلتفرم",
        role = UserRole.OWNER,
        permissions = listOf("ALL"),
        isPrimaryOwner = true
    )

    private fun readZipEntries(bytes: ByteArray): Map<String, String> {
        val out = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    out[entry.name] = zis.readBytes().toString(StandardCharsets.UTF_8)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return out
    }

    @Test
    fun xlsxExporter_producesRealOoxmlZipWithRtlTextFormattingAndLeadingZeroPreservation() {
        val rows = listOf(
            UnifiedAdminProjectionHelper.toUnifiedRows(
                memberships = listOf(
                    SectionMembershipItem(
                        id = "mem_1",
                        userId = "usr_01",
                        userName = "نیما فرهادی",
                        userPhone = "09120001122",
                        sectionType = SectionType.CLUB,
                        sectionId = "club_pop",
                        sectionTitle = "کلوب پاپ",
                        status = SectionMembershipStatus.ACTIVE,
                        startAt = "2026-04-01T10:00:00Z",
                        endAt = "2026-05-01T10:00:00Z",
                        createdAt = "2026-04-01T09:00:00Z"
                    )
                ),
                users = emptyList(),
                structures = listOf(
                    UnifiedStructureItem(
                        id = "club_pop",
                        sectionType = SectionType.CLUB,
                        title = "کلوب پاپ",
                        capacity = 40,
                        activeMembersCount = 1,
                        remainingCapacity = 39,
                        utilizationPercent = 2.5,
                        isUnlimited = false,
                        capacityStatus = "AVAILABLE"
                    )
                ),
                session = ownerSession
            )
        ).flatten()

        val structures = listOf(
            UnifiedStructureItem(
                id = "club_pop",
                sectionType = SectionType.CLUB,
                title = "کلوب پاپ",
                capacity = 40,
                activeMembersCount = 1,
                remainingCapacity = 39,
                utilizationPercent = 2.5,
                isUnlimited = false,
                capacityStatus = "AVAILABLE"
            ),
            UnifiedStructureItem(
                id = "house_tar_setar",
                sectionType = SectionType.HOUSE,
                title = "خانه تار و سه‌تار",
                capacity = 0,
                activeMembersCount = 2,
                remainingCapacity = -1,
                isUnlimited = true,
                capacityStatus = "UNLIMITED"
            )
        )
        val users = listOf(
            CrmMemberRecord(
                userId = "usr_01",
                publicUsername = "nima_music",
                fullName = "نیما فرهادی",
                phone = "09120001122",
                role = "USER",
                roleLabel = "کاربر عادی",
                isOrdinaryUser = false,
                activeMembershipCount = 1,
                membershipCount = 1,
                registrationDate = "2026-04-01T09:00:00Z"
            )
        )
        val admins = listOf(
            BackendAdminAccount(
                username = "mgr_music",
                role = "ADMIN",
                permissions = listOf("USERS", "REQUESTS"),
                mustChangePassword = false,
                firstName = "مریم",
                lastName = "کاظمی",
                phone = "09129998877",
                createdAt = "2026-03-10T08:00:00Z"
            )
        )

        XlsxExportDataset.entries.forEach { ds ->
            val bytes = MembershipXlsxExporter.buildDatasetWorkbookBytes(
                dataset = ds,
                memberships = rows,
                structures = structures,
                users = users,
                admins = admins
            )
            assertTrue("Missing ZIP PK header for ${ds.wireKey}", bytes.size > 120 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte())
            val entries = readZipEntries(bytes)
            assertTrue(entries.containsKey("[Content_Types].xml"))
            assertTrue(entries.containsKey("xl/workbook.xml"))
            assertTrue(entries.containsKey("xl/styles.xml"))
            val sheetXml = entries["xl/worksheets/sheet1.xml"]
            assertNotNull(sheetXml)
            assertTrue(sheetXml!!.contains("""rightToLeft="1""""))
            assertTrue(entries["xl/styles.xml"]!!.contains("""numFmtId="49""""))
            if (ds == XlsxExportDataset.USERS || ds == XlsxExportDataset.ACTIVE_MEMBERS || ds == XlsxExportDataset.APPLICATIONS) {
                assertTrue("Expected inlineStr preserving leading zero", sheetXml.contains("09120001122"))
            }
        }
    }

    @Test
    fun capacityAndAnalytics_enforceValidityUnlimitedAndRealDatabaseCounts() {
        val nowMs = 1_780_000_000_000L
        val unlimited = UnifiedAdminProjectionHelper.computeCapacityMetrics(0, 12)
        assertTrue(unlimited.isUnlimited)
        assertEquals("UNLIMITED", unlimited.capacityStatus)
        assertEquals(-1, unlimited.remainingCapacity)

        val limitedBefore = UnifiedAdminProjectionHelper.computeCapacityMetrics(10, 8)
        assertFalse(limitedBefore.isUnlimited)
        assertEquals(2, limitedBefore.remainingCapacity)
        assertEquals("NEAR_FULL", limitedBefore.capacityStatus)

        val structures = UnifiedAdminProjectionHelper.buildDynamicStructureCatalog(
            houses = SeedData.defaultHouses.take(1),
            clubs = SeedData.defaultClubs.take(2),
            venues = SeedData.defaultVenues.take(1),
            managedHalls = emptyList(),
            organizations = emptyList(),
            houseConfigs = emptyList(),
            clubConfigs = emptyList(),
            memberships = listOf(
                SectionMembershipItem(
                    id = "m_active",
                    userId = "u_1",
                    sectionType = SectionType.HOUSE,
                    sectionId = SeedData.defaultHouses.first().id,
                    status = SectionMembershipStatus.ACTIVE,
                    startAtMs = nowMs - 2_000L,
                    endAtMs = nowMs + 86_400_000L
                ),
                SectionMembershipItem(
                    id = "m_pending_does_not_occupy",
                    userId = "u_2",
                    sectionType = SectionType.HOUSE,
                    sectionId = SeedData.defaultHouses.first().id,
                    status = SectionMembershipStatus.PENDING
                ),
                SectionMembershipItem(
                    id = "m_expired",
                    userId = "u_3",
                    sectionType = SectionType.HOUSE,
                    sectionId = SeedData.defaultHouses.first().id,
                    status = SectionMembershipStatus.ACTIVE,
                    startAtMs = nowMs - 40L * 86_400_000L,
                    endAtMs = nowMs - 10L * 86_400_000L
                ),
                SectionMembershipItem(
                    id = "m_revoked",
                    userId = "u_4",
                    sectionType = SectionType.HOUSE,
                    sectionId = SeedData.defaultHouses.first().id,
                    status = SectionMembershipStatus.REVOKED
                )
            ),
            nowMs = nowMs
        )

        val houseSummary = structures.first { it.sectionType == SectionType.HOUSE }
        assertEquals(1, houseSummary.activeMembersCount)
        assertEquals(1, houseSummary.pendingRequestsCount)
        assertEquals(1, houseSummary.expiredCount)
        assertEquals(1, houseSummary.revokedCount)

        val report = UnifiedAdminProjectionHelper.buildAnalyticsReport(
            users = listOf(
                AppUser(id = "u_1", userId = "u_1", name = "سارا", phone = "09121111111", role = "USER"),
                AppUser(id = "u_2", userId = "u_2", name = "مهدی", phone = "09122222222", role = "USER")
            ),
            structures = structures,
            memberships = listOf(
                SectionMembershipItem(
                    id = "m_active",
                    userId = "u_1",
                    sectionType = SectionType.HOUSE,
                    sectionId = SeedData.defaultHouses.first().id,
                    status = SectionMembershipStatus.ACTIVE,
                    startAtMs = nowMs - 2_000L,
                    endAtMs = nowMs + 86_400_000L,
                    createdAt = "2026-04-01T10:00:00Z"
                ),
                SectionMembershipItem(
                    id = "m_pending_does_not_occupy",
                    userId = "u_2",
                    sectionType = SectionType.HOUSE,
                    sectionId = SeedData.defaultHouses.first().id,
                    status = SectionMembershipStatus.PENDING,
                    createdAt = "2026-04-02T10:00:00Z"
                )
            ),
            auditLogs = listOf(
                SectionMembershipAuditLog(
                    id = "aud_1",
                    membershipId = "m_active",
                    userId = "u_1",
                    sectionType = SectionType.HOUSE,
                    sectionId = SeedData.defaultHouses.first().id,
                    actorUsername = "owner",
                    actorRole = "OWNER",
                    action = "APPROVE",
                    createdAt = "2026-04-01T11:00:00Z"
                )
            ),
            session = ownerSession,
            admins = listOf(
                BackendAdminAccount(username = "owner", role = "OWNER", permissions = listOf("ALL"), mustChangePassword = false)
            ),
            nowMs = nowMs
        )
        assertEquals(1, report.totalAdmins)
        assertEquals(1, report.ordinaryUsersCount)
        assertEquals(1, report.activeMemberships)
        assertEquals(1, report.pendingMemberships)
        assertEquals(1, report.managerPerformance.size)
    }

    @Test
    fun crmProjectionAndManualMerge_deduplicatesAndRequiresExplicitAuditReason() = runBlocking {
        val repo = BtmoCommunityRepository(db = null)
        repo.seedUserSnapshotForOfflineManagement(
            PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.USER,
                userId = "u_dup_1",
                displayName = "علی رضا",
                phone = "09123334455",
                role = UserRole.USER
            )
        )
        repo.seedUserSnapshotForOfflineManagement(
            PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.USER,
                userId = "u_dup_2",
                displayName = "علی رضایی (تکراری)",
                phone = "+989123334455",
                role = UserRole.USER
            )
        )
        val users = repo.observeManagedUsers(true).first()
        val scan = AdminCrmProjectionHelper.findDuplicatePhoneGroupsFromLocalState(
            users = users,
            admins = listOf(
                BackendAdminAccount(
                    username = "admin_1",
                    role = "ADMIN",
                    permissions = listOf("USERS"),
                    mustChangePassword = false,
                    phone = "09128889900"
                )
            )
        )
        assertEquals(1, scan.totalDuplicatePhones)
        assertEquals(2, scan.totalAffectedAccounts)

        val crmWithAdmins = AdminCrmProjectionHelper.buildMembersPageFromLocalState(
            query = CrmFilterQuery(includeAdmins = true),
            users = users,
            sectionMemberships = emptyList(),
            orgMemberships = emptyList(),
            spaceMemberships = emptyList(),
            requests = emptyList(),
            tickets = emptyList(),
            organizations = emptyList(),
            houses = emptyList(),
            clubs = emptyList(),
            venues = emptyList(),
            managedHalls = emptyList(),
            admins = listOf(
                BackendAdminAccount(
                    username = "admin_1",
                    role = "ADMIN",
                    permissions = listOf("USERS"),
                    mustChangePassword = false,
                    phone = "09128889900"
                )
            )
        )
        assertTrue(crmWithAdmins.members.any { it.isAdminAccount && it.adminUsername == "admin_1" })

        val badMerge = repo.mergeLocalUsers(ownerSession, "u_dup_1", "u_dup_2", reason = "")
        assertTrue(badMerge.isFailure)

        val okMerge = repo.mergeLocalUsers(
            session = ownerSession,
            primaryUserId = "u_dup_1",
            secondaryUserId = "u_dup_2",
            resolvedPhone = "09123334455",
            reason = "تایید تماس تلفنی کاربر برای ادغام دو حساب تکراری"
        )
        assertTrue(okMerge.isSuccess)
        val logs = repo.observeAuditLogs(ownerSession).first()
        assertTrue(logs.any { it.actionType == "CRM_MANUAL_USER_MERGE" })
    }

    @Test
    fun capacityAndToolsUi_mobileViewport_rendersCapacityEditWorkflowAndExportTools() {
        var savedCapUpdate: StructureSettingsUpdate? = null
        var exportedDataset: XlsxExportDataset? = null
        val structures = listOf(
            UnifiedStructureItem(
                id = "club_pop",
                sectionType = SectionType.CLUB,
                title = "کلوب پاپ",
                capacity = 40,
                activeMembersCount = 12,
                remainingCapacity = 28,
                utilizationPercent = 30.0,
                isUnlimited = false,
                capacityStatus = "AVAILABLE",
                pendingRequestsCount = 3
            ),
            UnifiedStructureItem(
                id = "house_tar_setar",
                sectionType = SectionType.HOUSE,
                title = "خانه تار و سه‌تار",
                capacity = 0,
                activeMembersCount = 5,
                remainingCapacity = -1,
                isUnlimited = true,
                capacityStatus = "UNLIMITED"
            )
        )
        val menuTree = buildAdminCenterMenuTree(
            structures = structures,
            analytics = AdminAnalyticsReport(totalUsers = 5, totalUnifiedAccounts = 6),
            totalUsersCount = 6,
            auditLogsCount = 1,
            execRequestsCount = 1,
            pieceProposalsCount = 1,
            commentsCount = 1,
            archiveCount = 1,
            canManageUsers = true,
            canManageStructures = true,
            canManageContent = true,
            hallBannersCount = 1,
            bargRizanVideosCount = 1
        )
        assertTrue(menuTree.any { it.category == AdminCenterCategoryKey.CAPACITY_MGMT })
        assertTrue(menuTree.any { it.category == AdminCenterCategoryKey.ACTIVITIES_CONTENT && it.items.any { leaf -> leaf.routeId == "ACT_HALLS_INFRA" } })

        composeRule.setContent {
            var search by remember { mutableStateOf("") }
            var selectedDataset by remember { mutableStateOf(XlsxExportDataset.USERS) }
            var editingTarget by remember { mutableStateOf<UnifiedStructureItem?>(null) }
            BetmoTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(modifier = Modifier.testTag("test_part2_list")) {
                        unifiedCapacityManagementSection(
                            structures = structures,
                            analytics = AdminAnalyticsReport(totalCapacityAllStructures = 40, totalOccupiedSlots = 12, overallUtilizationPercent = 30.0),
                            selectedSectionFilter = null,
                            canEditCapacity = true,
                            searchQuery = search,
                            onSearchQueryChange = { search = it },
                            onSelectSectionFilter = {},
                            onOpenStructureDetail = {},
                            onEditCapacity = { editingTarget = it },
                            onSaveCapacitySettings = { savedCapUpdate = it }
                        )
                        unifiedReportsAnalyticsSection(
                            activeReportTab = "EXCEL",
                            report = AdminAnalyticsReport(totalUsers = 5, totalAdmins = 1, ordinaryUsersCount = 3),
                            onSelectReportTab = {},
                            onShareExcelCsv = {},
                            onSaveExcelCsvToDevice = {},
                            selectedXlsxDataset = selectedDataset,
                            onSelectXlsxDataset = { selectedDataset = it },
                            onExportXlsx = { ds, _ -> exportedDataset = ds }
                        )
                    }
                    editingTarget?.let { target ->
                        CapacityEditDialog(
                            structure = target,
                            onDismiss = { editingTarget = null },
                            onSave = { upd ->
                                savedCapUpdate = upd
                                editingTarget = null
                            }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("unified_capacity_header").assertIsDisplayed()
        composeRule.onNodeWithTag("test_part2_list").performScrollToKey("cap_CLUB_club_pop")
        composeRule.onNodeWithTag("capacity_edit_btn_club_pop").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("capacity_edit_dialog_club_pop").assertIsDisplayed()
        composeRule.onNodeWithTag("capacity_count_input").performTextClearance()
        composeRule.onNodeWithTag("capacity_count_input").performTextInput("65")
        composeRule.onNodeWithTag("capacity_save_confirm_btn").performClick()
        assertEquals(65, savedCapUpdate?.capacity)

        composeRule.onNodeWithTag("test_part2_list").performScrollToNode(hasTestTag("xlsx_dataset_chip_CAPACITIES"))
        composeRule.onNodeWithTag("xlsx_dataset_chip_CAPACITIES").performClick()
        composeRule.onNodeWithTag("report_excel_share_btn").performClick()
        assertEquals(XlsxExportDataset.CAPACITIES, exportedDataset)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h800dp")
    fun crmAndToolsUi_tabletViewport_enforcesManualMergeGateAndWorkflowTools() {
        var mergedCalled = false
        var workflowCalled = false
        val scan = DuplicatePhoneScanResult(
            totalDuplicatePhones = 1,
            totalAffectedAccounts = 2,
            groups = listOf(
                DuplicatePhoneGroup(
                    normalizedPhone = "09123334455",
                    duplicateCount = 2,
                    accounts = listOf(
                        DuplicatePhoneAccountItem(userId = "u_1", fullName = "سارا الف", phone = "09123334455", membershipCount = 2, activeMembershipCount = 1),
                        DuplicatePhoneAccountItem(userId = "u_2", fullName = "سارا ب", phone = "09123334455", membershipCount = 0, activeMembershipCount = 0)
                    )
                )
            )
        )
        val crmPage = CrmMembersPage(
            members = listOf(
                CrmMemberRecord(
                    userId = "u_1",
                    publicUsername = "sara_tar",
                    fullName = "سارا الف",
                    phone = "09123334455",
                    role = "USER",
                    roleLabel = "کاربر عادی",
                    hasDuplicatePhone = true,
                    activeMembershipCount = 1,
                    membershipCount = 2
                )
            ),
            total = 1,
            summary = CrmSummaryCounters(totalUsers = 1, activeMemberships = 1, duplicatePhoneGroupsCount = 1)
        )

        composeRule.setContent {
            var q by remember { mutableStateOf(CrmFilterQuery(includeAdmins = true)) }
            BetmoTheme {
                LazyColumn(modifier = Modifier.testTag("test_tablet_crm_tools")) {
                    adminMemberCrmSection(
                        page = crmPage,
                        query = q,
                        isLoading = false,
                        selectedUserIds = emptySet(),
                        canManageUsers = true,
                        canManageMemberships = true,
                        canSendNotifications = true,
                        onQueryChange = { t -> q = t(q) },
                        onRefresh = {},
                        onToggleSelectUser = {},
                        onSelectAllVisible = {},
                        onClearSelection = {},
                        onOpenMemberDetail = {},
                        onExecuteBulkAction = { _, _, _, _ -> },
                        onSendTargetedNotifToSelected = {},
                        duplicateScan = scan,
                        onMergeDuplicateUsers = { _, _, _, _ -> mergedCalled = true },
                        onExportXlsx = {}
                    )
                    unifiedActivitiesContentSection(
                        activeTabKey = "EXEC_REQUESTS",
                        execRequests = listOf(
                            ClubExecutiveRequest(
                                id = "exec_1",
                                clubId = "club_classical",
                                clubTitle = "کلوب کلاسیک",
                                userName = "سارا",
                                title = "تکنوازی شبانه",
                                status = "IN_REVIEW"
                            )
                        ),
                        pieceProposals = listOf(
                            SpacePieceProposal(id = "prop_1", pieceTitle = "بهار دلنشین", proposerName = "امیر", spaceTitle = "خانه سنتور")
                        ),
                        archiveComments = listOf(
                            SpaceArchiveComment(id = "cmt_1", userName = "رضا", body = "بسیار عالی")
                        ),
                        onSelectTab = {},
                        onUpdateExecRequestStatus = { _, _, _ -> },
                        onDeletePieceProposal = {},
                        onDeleteArchiveComment = {},
                        bargRizanVideos = listOf(BargRizanArchiveVideo(id = "vid_1", title = "آرشیو پاییزی")),
                        managedHallBanners = listOf(ManagedHallBanner(id = "hall_1", title = "تالار اصلی")),
                        onUpdateExecRequestWorkflow = { _, _, _, _, _, _, _ -> workflowCalled = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("crm_section_title").assertIsDisplayed()
        composeRule.onNodeWithTag("crm_review_duplicates_btn").performClick()
        composeRule.onNodeWithTag("crm_duplicate_merge_dialog").assertIsDisplayed()
        // Without confirmation checkbox & reason, merge button stays disabled (auto-merge prohibited)
        composeRule.onNodeWithTag("crm_merge_confirm_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("crm_merge_reason_input").performScrollTo().performTextInput("تأیید مالکیت هر دو حساب با تماس مستقیم")
        composeRule.onNodeWithTag("crm_merge_confirm_checkbox").performScrollTo().performClick()
        composeRule.onNodeWithTag("crm_merge_confirm_btn").assertIsEnabled()
        composeRule.onNodeWithTag("crm_merge_confirm_btn").performClick()
        assertTrue(mergedCalled)

        composeRule.onNodeWithTag("test_tablet_crm_tools").performScrollToKey("exec_exec_1")
        composeRule.onNodeWithTag("tools_exec_workflow_btn_exec_1").performClick()
        composeRule.onNodeWithTag("tools_exec_workflow_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("tools_exec_workflow_save_btn").performClick()
        assertTrue(workflowCalled)
    }
}
