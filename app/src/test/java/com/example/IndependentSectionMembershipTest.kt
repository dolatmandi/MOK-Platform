package com.example

import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipCounts
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.ui.components.SectionMembershipUserCard
import com.example.ui.components.sectionMembershipManagementSection
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IndependentSectionMembershipTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleMemberships(): List<SectionMembershipItem> = listOf(
        SectionMembershipItem(
            id = "m_org_b",
            userId = "u_multi",
            userName = "نیما فرهادی",
            userPhone = "09121112233",
            sectionType = SectionType.ORGANIZATION,
            sectionId = "org_b",
            sectionTitle = "تشکل ب",
            status = SectionMembershipStatus.PENDING
        ),
        SectionMembershipItem(
            id = "m_club_a",
            userId = "u_multi",
            userName = "نیما فرهادی",
            userPhone = "09121112233",
            sectionType = SectionType.CLUB,
            sectionId = "club_a",
            sectionTitle = "باشگاه الف",
            status = SectionMembershipStatus.ACTIVE
        ),
        SectionMembershipItem(
            id = "m_hall_c",
            userId = "u_multi",
            userName = "نیما فرهادی",
            userPhone = "09121112233",
            sectionType = SectionType.HALL,
            sectionId = "hall_c",
            sectionTitle = "تالار ج",
            status = SectionMembershipStatus.ACTIVE
        ),
        SectionMembershipItem(
            id = "m_house_d",
            userId = "u_multi",
            userName = "نیما فرهادی",
            userPhone = "09121112233",
            sectionType = SectionType.HOUSE,
            sectionId = "house_d",
            sectionTitle = "خانه د",
            status = SectionMembershipStatus.SUSPENDED
        )
    )

    @Test
    fun separatedPendingAndActiveLists_andIndependentApproveOnlyAffectsTargetSection() {
        val initial = sampleMemberships()
        val recordedActions = mutableListOf<Pair<String, SectionManagementAction>>()

        composeRule.setContent {
            var list by remember { mutableStateOf(initial) }
            var selectedFilter by remember { mutableStateOf<SectionType?>(null) }
            var searchQuery by remember { mutableStateOf("") }
            var subTab by remember { mutableStateOf("LISTS") }
            var showSuspended by remember { mutableStateOf(false) }

            val counts = SectionMembershipCounts(
                total = list.size,
                pending = list.count { it.status.isPendingBucket },
                pendingOnly = list.count { it.status == SectionMembershipStatus.PENDING },
                active = list.count { it.status == SectionMembershipStatus.ACTIVE },
                suspended = list.count { it.status == SectionMembershipStatus.SUSPENDED }
            )

            BetmoTheme {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("section_mgmt_lazy_list")
                ) {
                    sectionMembershipManagementSection(
                        memberships = list,
                        counts = counts,
                        auditLogs = emptyList(),
                        selectedSectionFilter = selectedFilter,
                        onSelectSectionFilter = { selectedFilter = it },
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        activeSubTab = subTab,
                        onSelectSubTab = { subTab = it },
                        showSuspendedList = showSuspended,
                        onToggleSuspendedList = { showSuspended = !showSuspended },
                        onRefresh = {},
                        onPerformAction = { item, action, note, allowResubmit ->
                            recordedActions.add(item.id to action)
                            val nextStatus = when (action) {
                                SectionManagementAction.APPROVE -> SectionMembershipStatus.ACTIVE
                                SectionManagementAction.REJECT -> SectionMembershipStatus.REJECTED
                                SectionManagementAction.REVOKE -> SectionMembershipStatus.REVOKED
                                SectionManagementAction.REVIEW -> SectionMembershipStatus.UNDER_REVIEW
                                SectionManagementAction.SUSPEND -> SectionMembershipStatus.SUSPENDED
                            }
                            list = list.map {
                                if (it.id == item.id) {
                                    it.copy(
                                        status = nextStatus,
                                        adminNote = note,
                                        allowResubmit = if (nextStatus == SectionMembershipStatus.REJECTED) allowResubmit else false
                                    )
                                } else it
                            }
                        }
                    )
                }
            }
        }

        // Verify separated lists and initial counts: 1 pending (org_b), 2 active (club_a, hall_c)
        composeRule.onNodeWithTag("section_mgmt_lazy_list")
            .performScrollToNode(hasTestTag("section_pending_list_header"))
        composeRule.onNodeWithTag("section_pending_list_header").assertIsDisplayed()

        composeRule.onNodeWithTag("section_mgmt_lazy_list")
            .performScrollToNode(hasTestTag("section_pending_item_m_org_b"))
        composeRule.onNodeWithTag("section_pending_item_m_org_b").assertIsDisplayed()

        composeRule.onNodeWithTag("section_mgmt_lazy_list")
            .performScrollToNode(hasTestTag("section_active_list_header"))
        composeRule.onNodeWithTag("section_active_list_header").assertIsDisplayed()

        composeRule.onNodeWithTag("section_mgmt_lazy_list")
            .performScrollToNode(hasTestTag("section_active_item_m_club_a"))
        composeRule.onNodeWithTag("section_active_item_m_club_a").assertIsDisplayed()

        // Approve pending org_b using Green button + confirmation dialog
        composeRule.onNodeWithTag("section_mgmt_lazy_list")
            .performScrollToNode(hasTestTag("section_pending_item_m_org_b"))
        composeRule.onNodeWithTag("section_approve_btn_m_org_b").performClick()
        composeRule.onNodeWithTag("section_action_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("section_action_confirm_btn").performClick()

        // org_b moved from pending to active; house_d stayed suspended
        composeRule.onAllNodesWithTag("section_pending_item_m_org_b").fetchSemanticsNodes().let {
            assertTrue(it.isEmpty())
        }
        composeRule.onNodeWithTag("section_mgmt_lazy_list")
            .performScrollToNode(hasTestTag("section_active_item_m_org_b"))
        composeRule.onNodeWithTag("section_active_item_m_org_b").assertIsDisplayed()
        assertEquals(listOf("m_org_b" to SectionManagementAction.APPROVE), recordedActions)

        // Suspend active club_a via Blue button + confirmation
        composeRule.onNodeWithTag("section_mgmt_lazy_list")
            .performScrollToNode(hasTestTag("section_active_item_m_club_a"))
        composeRule.onNodeWithTag("section_review_suspend_btn_m_club_a").performClick()
        composeRule.onNodeWithTag("section_action_confirm_btn").performClick()
        composeRule.onAllNodesWithTag("section_active_item_m_club_a").fetchSemanticsNodes().let {
            assertTrue(it.isEmpty())
        }
        assertEquals(SectionManagementAction.SUSPEND, recordedActions.last().second)
    }

    @Test
    fun sectionMembershipUserCard_displaysPerSectionIndependentStatuses() {
        val list = sampleMemberships()
        val session = PortalAuthSession(
            authenticated = true,
            userId = "u_multi",
            displayName = "نیما فرهادی"
        )

        composeRule.setContent {
            BetmoTheme {
                LazyColumn {
                    item {
                        SectionMembershipUserCard(
                            sectionType = SectionType.CLUB,
                            sectionId = "club_a",
                            sectionTitle = "باشگاه الف",
                            portalSession = session,
                            membership = list.first { it.id == "m_club_a" },
                            onRequireAuth = {},
                            onRequestMembership = {}
                        )
                    }
                    item {
                        SectionMembershipUserCard(
                            sectionType = SectionType.HOUSE,
                            sectionId = "house_d",
                            sectionTitle = "خانه د",
                            portalSession = session,
                            membership = list.first { it.id == "m_house_d" },
                            onRequireAuth = {},
                            onRequestMembership = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("section_user_status_CLUB_club_a").assertTextContains("عضو فعال", substring = true)
        composeRule.onNodeWithTag("section_user_status_HOUSE_house_d").assertTextContains("معلق", substring = true)
    }
}
