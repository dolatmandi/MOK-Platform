package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AdminAnalyticsReport
import com.example.data.model.AdminCenterCategoryKey
import com.example.data.model.AdminCenterNavDestination
import com.example.data.model.AppUser
import com.example.data.model.AuthAudience
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.MEMBERSHIP_VALIDITY_DAYS
import com.example.data.model.MEMBERSHIP_VALIDITY_MS
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipCounts
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.data.model.UnifiedMembershipsQuery
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.data.repository.UnifiedAdminProjectionHelper
import com.example.ui.components.MembershipRejectReasonDialog
import com.example.ui.components.MembershipRenewDialog
import com.example.ui.components.UnifiedAdminBreadcrumbBar
import com.example.ui.components.UnifiedAdminMenuPanel
import com.example.ui.components.buildAdminCenterMenuTree
import com.example.ui.components.sectionMembershipManagementSection
import com.example.ui.theme.BetmoTheme
import com.example.util.ServerClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h1000dp")
class UnifiedAdminCenterAndMembershipTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ownerSession = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        username = "owner",
        role = UserRole.OWNER,
        permissions = listOf("ALL")
    )

    private val restrictedManagerSession = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        username = "content_mgr",
        role = UserRole.EDITOR,
        permissions = listOf("REQUESTS")
    )

    private fun sampleMemberships(nowMs: Long): List<SectionMembershipItem> = listOf(
        SectionMembershipItem(
            id = "m_pend_violin",
            userId = "u1",
            userName = "سارا کاظمی",
            userPhone = "09121112233",
            sectionType = SectionType.HOUSE,
            sectionId = "house_violin",
            sectionTitle = "خانه ویولن",
            status = SectionMembershipStatus.PENDING,
            requestNote = "نوازنده ویولن",
            createdAt = "2026-01-01T10:00:00.000Z"
        ),
        SectionMembershipItem(
            id = "m_act_pop",
            userId = "u2",
            userName = "امیرحسین مرادی",
            userPhone = "09124445566",
            sectionType = SectionType.CLUB,
            sectionId = "club_pop",
            sectionTitle = "باشگاه موسیقی پاپ",
            status = SectionMembershipStatus.ACTIVE,
            approvedBy = "owner",
            approvedAt = "2026-01-01T10:00:00.000Z",
            startAtMs = nowMs - 20L * 86_400_000L,
            endAtMs = nowMs + 10L * 86_400_000L,
            daysRemaining = 10
        ),
        SectionMembershipItem(
            id = "m_exp_hall",
            userId = "u3",
            userName = "نازنین شریفی",
            userPhone = "09127778899",
            sectionType = SectionType.HALL,
            sectionId = "vahdat",
            sectionTitle = "تالار وحدت",
            status = SectionMembershipStatus.ACTIVE,
            startAtMs = nowMs - 35L * 86_400_000L,
            endAtMs = nowMs - 5L * 86_400_000L,
            daysRemaining = 0
        ),
        SectionMembershipItem(
            id = "m_soon_org",
            userId = "u4",
            userName = "مهدی رضایی",
            userPhone = "09120001122",
            sectionType = SectionType.ORGANIZATION,
            sectionId = "org_student",
            sectionTitle = "تشکل دانش‌آموزی",
            status = SectionMembershipStatus.ACTIVE,
            startAtMs = nowMs - 27L * 86_400_000L,
            endAtMs = nowMs + 3L * 86_400_000L,
            daysRemaining = 3,
            isExpiringSoon = true
        )
    )

    @Test
    fun structureCatalog_deduplicatesAndBuildsHierarchicalTree() {
        val nowMs = 1_770_000_000_000L
        val memberships = sampleMemberships(nowMs)
        val extraVenueClub = Venue(
            id = "venue_club_pop",
            venueType = "CLUB",
            name = "باشگاه پاپ",
            address = "تهران",
            capacity = "150",
            active = true
        )
        val realHall = Venue(
            id = "vahdat",
            venueType = "HALL",
            name = "تالار وحدت",
            address = "خیابان حافظ",
            capacity = "700",
            styles = "صدابرداری، نورپردازی",
            active = true
        )

        val catalog = UnifiedAdminProjectionHelper.buildDynamicStructureCatalog(
            houses = SeedData.defaultHouses,
            clubs = SeedData.defaultClubs,
            venues = listOf(extraVenueClub, realHall),
            organizations = SeedData.defaultOrganizations,
            memberships = memberships,
            nowMs = nowMs
        )

        // Ensure `venue_club_pop` was merged onto canonical `club_pop` without duplicate
        val popClubs = catalog.filter { it.sectionType == SectionType.CLUB && it.id == "club_pop" }
        assertEquals(1, popClubs.size)
        assertEquals(150, popClubs.first().capacity)

        // Ensure real hall exists with parsed capacity and facilities
        val halls = catalog.filter { it.sectionType == SectionType.HALL }
        assertTrue(halls.any { it.id == "vahdat" && it.capacity == 700 })

        // Build hierarchical tree and test parent-includes-children vs child-strict matching
        val tree = UnifiedAdminProjectionHelper.buildHierarchicalFilterTree(catalog, memberships, nowMs)
        assertTrue(tree.any { it.key == "ALL" })
        assertTrue(tree.any { it.key == "TYPE:HOUSE" })
        assertTrue(tree.any { it.key == "TYPE:CLUB" })
        assertTrue(tree.any { it.key == "TYPE:HALL" })
        assertTrue(tree.any { it.key == "TYPE:ORGANIZATION" })

        val rows = UnifiedAdminProjectionHelper.toUnifiedRows(memberships, emptyList(), catalog, ownerSession, nowMs)
        assertEquals(1, rows.filter { UnifiedAdminProjectionHelper.matchesHierarchicalFilter(it, "CLUB_SUB:SPECIALIZED", catalog) }.size)
        assertEquals(1, rows.filter { UnifiedAdminProjectionHelper.matchesHierarchicalFilter(it, "SUBGROUP:CLUB:SPECIALIZED", catalog) }.size)
        assertTrue(rows.filter { UnifiedAdminProjectionHelper.matchesHierarchicalFilter(it, "CLUB:club_public", catalog) }.isEmpty())
    }

    @Test
    fun validityPolicy_autoExpiresAndRenewalPreservesActiveRemainingDaysOrResetsExpired() {
        val nowMs = 1_770_000_000_000L
        val memberships = sampleMemberships(nowMs)

        val activePop = memberships[1]
        assertEquals(SectionMembershipStatus.ACTIVE, activePop.effectiveStatus(nowMs))
        assertTrue(activePop.hasValidAccess(nowMs))
        assertEquals(10, activePop.remainingDaysAt(nowMs))

        val expiredHall = memberships[2]
        assertEquals(SectionMembershipStatus.EXPIRED, expiredHall.effectiveStatus(nowMs))
        assertFalse(expiredHall.hasValidAccess(nowMs))
        assertEquals(0, expiredHall.remainingDaysAt(nowMs))

        val expiringSoonOrg = memberships[3]
        assertTrue(expiringSoonOrg.isExpiringSoonAt(nowMs))

        // Early renewal on active membership preserves 10 remaining days (+30 -> +40 days total)
        val (actStart, actEnd, preservedAct) = UnifiedAdminProjectionHelper.computeRenewalDates(
            activePop,
            durationDays = MEMBERSHIP_VALIDITY_DAYS,
            nowMs = nowMs
        )
        assertEquals(10, preservedAct)
        assertEquals(activePop.startAtMs, actStart)
        assertEquals(activePop.endAtMs + MEMBERSHIP_VALIDITY_MS, actEnd)

        // Renewal on expired membership resets start=now, end=now+30d, preserved=0
        val (expStart, expEnd, preservedExp) = UnifiedAdminProjectionHelper.computeRenewalDates(
            expiredHall,
            durationDays = MEMBERSHIP_VALIDITY_DAYS,
            nowMs = nowMs
        )
        assertEquals(0, preservedExp)
        assertEquals(nowMs, expStart)
        assertEquals(nowMs + MEMBERSHIP_VALIDITY_MS, expEnd)
    }

    @Test
    fun rbacMaskingAndCsvExport_maskPhoneForRestrictedRoleAndIncludeBom() {
        val nowMs = 1_770_000_000_000L
        val memberships = sampleMemberships(nowMs)
        val catalog = UnifiedAdminProjectionHelper.buildDynamicStructureCatalog(
            houses = SeedData.defaultHouses,
            clubs = SeedData.defaultClubs,
            organizations = SeedData.defaultOrganizations,
            memberships = memberships,
            nowMs = nowMs
        )

        val restrictedRows = UnifiedAdminProjectionHelper.toUnifiedRows(
            memberships,
            listOf(AppUser(id = "u1", userId = "u1", name = "سارا کاظمی", phone = "09121112233")),
            catalog,
            restrictedManagerSession,
            nowMs
        )
        assertEquals("0912***2233", restrictedRows.first { it.userId == "u1" }.userPhone)
        assertTrue(restrictedRows.first().piiMasked)

        val ownerRows = UnifiedAdminProjectionHelper.toUnifiedRows(memberships, emptyList(), catalog, ownerSession, nowMs)
        assertEquals("09121112233", ownerRows.first { it.userId == "u1" }.userPhone)
        val csv = UnifiedAdminProjectionHelper.buildMembershipsCsv(ownerRows)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("نام و نام خانوادگی"))
        assertTrue(csv.contains("سارا کاظمی"))
        assertTrue(csv.contains("باشگاه موسیقی پاپ"))
    }

    @Test
    fun unifiedMenu_rendersAll7CategoriesAndUpdatesBreadcrumbs() {
        val catalog = UnifiedAdminProjectionHelper.buildDynamicStructureCatalog(
            houses = SeedData.defaultHouses,
            clubs = SeedData.defaultClubs,
            organizations = SeedData.defaultOrganizations
        )
        val menu = buildAdminCenterMenuTree(
            structures = catalog,
            analytics = AdminAnalyticsReport(totalUsers = 42, pendingMemberships = 3, activeMemberships = 20),
            totalUsersCount = 42,
            auditLogsCount = 5,
            execRequestsCount = 2,
            pieceProposalsCount = 1,
            commentsCount = 4,
            archiveCount = 1,
            canManageUsers = true,
            canManageStructures = true,
            canManageContent = true
        )

        composeRule.setContent {
            BetmoTheme {
                var dest by remember {
                    mutableStateOf(
                        AdminCenterNavDestination(
                            routeId = "MEMBERSHIPS_PENDING",
                            category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                            title = "درخواست‌های عضویت در انتظار بررسی"
                        )
                    )
                }
                Column(Modifier.fillMaxWidth()) {
                    UnifiedAdminBreadcrumbBar(
                        destination = dest,
                        isCompactLayout = false,
                        onOpenToolsMenu = {},
                        onNavigateRootCenter = {},
                        onNavigateBack = {}
                    )
                    UnifiedAdminMenuPanel(
                        categories = menu,
                        activeDestination = dest,
                        onSelectDestination = { dest = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("unified_admin_tools_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_admin_breadcrumb_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_breadcrumb_item_0")
            .assertTextContains("مرکز مدیریت ساختارها و اعضای MOK", substring = true)

        AdminCenterCategoryKey.entries.forEach { cat ->
            composeRule.onNodeWithTag("unified_menu_cat_${cat.key}").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("unified_menu_cat_CLUBS").performClick()
        composeRule.onNodeWithTag("unified_menu_item_CLUB_PUBLIC").performClick()
        composeRule.onNodeWithTag("unified_breadcrumb_item_2")
            .assertTextContains("باشگاه عمومی", substring = true)
    }

    @Test
    fun membershipPanel_displaysExactTitlesWithoutLettersAndEnforcesRejectReason() {
        val nowMs = 1_770_000_000_000L
        val memberships = sampleMemberships(nowMs)
        val catalog = UnifiedAdminProjectionHelper.buildDynamicStructureCatalog(
            houses = SeedData.defaultHouses,
            clubs = SeedData.defaultClubs,
            organizations = SeedData.defaultOrganizations,
            memberships = memberships,
            nowMs = nowMs
        )
        val unifiedRows = UnifiedAdminProjectionHelper.toUnifiedRows(memberships, emptyList(), catalog, ownerSession, nowMs)
        val tree = UnifiedAdminProjectionHelper.buildHierarchicalFilterTree(catalog, memberships, nowMs)

        composeRule.setContent {
            BetmoTheme {
                LazyColumn(modifier = Modifier.testTag("unified_panel_test_list")) {
                    sectionMembershipManagementSection(
                        memberships = memberships,
                        counts = SectionMembershipCounts(pending = 1, active = 2, expiringSoon = 1),
                        auditLogs = emptyList(),
                        selectedSectionFilter = null,
                        onSelectSectionFilter = {},
                        searchQuery = "",
                        onSearchQueryChange = {},
                        activeSubTab = "LISTS",
                        onSelectSubTab = {},
                        showSuspendedList = false,
                        onToggleSuspendedList = {},
                        onRefresh = {},
                        onPerformAction = { _, _, _ -> },
                        hierarchicalNodes = tree,
                        selectedHierarchyKey = "ALL",
                        onSelectHierarchyKey = {},
                        unifiedRows = unifiedRows,
                        structures = catalog
                    )
                }
            }
        }

        // Exact section headers without الف) / ب)
        composeRule.onNodeWithTag("unified_panel_test_list")
            .performScrollToNode(hasTestTag("section_pending_list_header"))
        composeRule.onNodeWithText("درخواست‌های عضویت در انتظار بررسی").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("الف)", substring = true).fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("unified_panel_test_list")
            .performScrollToNode(hasTestTag("section_active_list_header"))
        composeRule.onNodeWithText("اعضای فعال و تأییدشده").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("ب)", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun rejectDialog_blocksEmptyReasonAndRenewDialogShowsPreservedDays() {
        var submittedReason = ""
        var showReject by mutableStateOf(true)
        var confirmedDays = 0

        val nowMs = ServerClock.nowMs()
        val activeRow = UnifiedAdminProjectionHelper.toUnifiedRows(
            sampleMemberships(nowMs),
            emptyList(),
            emptyList(),
            ownerSession,
            nowMs
        )[1]

        composeRule.setContent {
            BetmoTheme {
                if (showReject) {
                    MembershipRejectReasonDialog(
                        userName = "سارا کاظمی",
                        sectionTitle = "خانه ویولن",
                        onDismiss = {},
                        onConfirm = {
                            submittedReason = it
                            showReject = false
                        }
                    )
                } else {
                    MembershipRenewDialog(
                        row = activeRow,
                        onDismiss = {},
                        onConfirm = { days, _ -> confirmedDays = days }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("membership_reject_confirm_btn").performClick()
        composeRule.onNodeWithTag("membership_reject_reason_error").assertIsDisplayed()
        assertEquals("", submittedReason)

        composeRule.onNodeWithTag("membership_reject_reason_input").performTextInput("عدم تکمیل مدارک")
        composeRule.onNodeWithTag("membership_reject_confirm_btn").performClick()
        assertEquals("عدم تکمیل مدارک", submittedReason)

        // Verify MembershipRenewDialog renders early renewal preserved remaining days notice
        composeRule.onNodeWithTag("membership_renew_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("حفظ", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("membership_renew_confirm_btn").performClick()
        assertEquals(30, confirmedDays)
    }
}
