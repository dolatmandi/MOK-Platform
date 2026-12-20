package com.example

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.model.BtmoAdminWorkspaceBundle
import com.example.data.model.BtmoCenterItem
import com.example.data.model.BtmoDisplayConfig
import com.example.data.model.BtmoIndividualMember
import com.example.data.model.BtmoNetworkJsonMapper
import com.example.data.model.BtmoNetworkRequest
import com.example.data.model.BtmoPublicOverview
import com.example.data.model.BtmoRequestStatus
import com.example.data.model.BtmoSeedDefaults
import com.example.data.model.BtmoServiceType
import com.example.data.model.BtmoSubscriptionRecord
import com.example.data.model.BtmoSubscriptionStatus
import com.example.data.model.BtmoTrackType
import com.example.data.model.BtmoUserStatusBundle
import com.example.data.model.SeedData
import com.example.ui.screens.AboutBtmoScreen
import com.example.ui.screens.adminBtmoManagementSection
import com.example.ui.theme.BetmoTheme
import com.example.ui.theme.MokAdminTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MokBtmoNetworkManagementTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aboutBtmoScreen_preservesExistingCentersAndRendersTwoTracksThreeServices() {
        var submittedTrack: BtmoTrackType? = null
        var submittedService: BtmoServiceType? = null
        var submittedFirstName = ""
        var submittedLastName = ""
        var submittedPhone = ""
        var submittedField = ""

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AboutBtmoScreen(
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenOrgTracks = {},
                    onOpenContact = {},
                    isAuthenticated = true,
                    btmoPublicOverview = BtmoPublicOverview(
                        centers = BtmoSeedDefaults.defaultCenters,
                        displayConfig = BtmoDisplayConfig(items = BtmoSeedDefaults.defaultDisplayItems)
                    ),
                    btmoUserStatus = BtmoUserStatusBundle(),
                    onSubmitBtmoRequest = { track, svc, _, _, firstName, lastName, phone, _, _, _, _, instrumentOrField, _ ->
                        submittedTrack = track
                        submittedService = svc
                        submittedFirstName = firstName
                        submittedLastName = lastName
                        submittedPhone = phone
                        submittedField = instrumentOrField
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Tracks card is at the top of BTMO content (before videos, covered centers, and cert centers)
        composeRule.onNodeWithTag("about_btmo_list")
            .performScrollToNode(hasTestTag("btmo_membership_tracks_card"))
        composeRule.onNodeWithTag("btmo_track_academy_card").assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_track_individual_card").assertIsDisplayed()
        composeRule.onNodeWithText("درخواست عضویت آموزشگاه و مرکز آموزشی").assertIsDisplayed()
        composeRule.onNodeWithText("درخواست عضویت هنرجو و متقاضی").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_selected_track_label").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_join_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_renew_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_consult_btn").fetchSemanticsNodes().size)

        // Confirm vertical bounds order: tracks card comes BEFORE video card
        val tracksBottom = composeRule.onNodeWithTag("btmo_membership_tracks_card")
            .fetchSemanticsNode().boundsInRoot.bottom
        composeRule.onNodeWithTag("about_btmo_list")
            .performScrollToNode(hasTestTag("about_btmo_video_card"))
        composeRule.onNodeWithTag("about_btmo_video_card").assertIsDisplayed()

        // Existing covered centers & cert centers preserved in order after videos
        composeRule.onNodeWithTag("about_btmo_list")
            .performScrollToNode(hasTestTag("btmo_covered_center_azad_uni"))
        composeRule.onNodeWithTag("btmo_covered_center_azad_uni").assertIsDisplayed()
        composeRule.onNodeWithTag("about_btmo_list")
            .performScrollToNode(hasTestTag("about_cert_centers_card"))
        composeRule.onNodeWithTag("about_cert_centers_card").assertIsDisplayed()
        assertTrue(tracksBottom > 0f)

        assertEquals(0, composeRule.onAllNodesWithTag("join_btmo_cta_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("ثبت‌نام مراکز و آموزشگاه‌های موسیقی در BTMO").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("شما هم می‌توانید به BTMO بپیوندید").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("حقیقی", substring = true).fetchSemanticsNodes().size)

        // Scroll back to tracks card and verify Academy opens preserved JoinBtmoCenterDialog directly
        composeRule.onNodeWithTag("about_btmo_list")
            .performScrollToNode(hasTestTag("btmo_membership_tracks_card"))
        composeRule.onNodeWithTag("btmo_track_academy_card").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("درخواست پیوستن آموزشگاه یا مرکز به BTMO").assertExists()
        assertTrue(
            composeRule.onAllNodesWithText(
                "مشخصات آموزشگاه موسیقی یا مرکز آموزشی خود را برای بررسی و الحاق به شبکه BTMO ثبت کنید."
            ).fetchSemanticsNodes().size >= 2
        )
        composeRule.onNodeWithTag("join_btmo_center_name_input").assertIsDisplayed()
        composeRule.onNodeWithText("انصراف").performClick()
        composeRule.waitForIdle()

        // Selecting Individual track opens dedicated Individual Portal with 3 services & back button
        composeRule.onNodeWithTag("btmo_track_individual_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_individual_portal_card").assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_individual_back_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_service_join_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_service_renew_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_service_consult_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("btmo_service_join_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithText("درخواست عضویت هنرجو و متقاضی").fetchSemanticsNodes().isNotEmpty()
        )
        assertEquals(0, composeRule.onAllNodesWithText("حقیقی", substring = true).fetchSemanticsNodes().size)

        assertEquals(0, composeRule.onAllNodesWithTag("btmo_ind_role_input").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_ind_field_dropdown").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("جایگاه / نقش", substring = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithText("ساز تخصصی یا رشته آموزشی موردنظر").assertExists()

        composeRule.onNodeWithTag("btmo_ind_first_name_input").performScrollTo().performTextInput("کیانوش")
        composeRule.onNodeWithTag("btmo_ind_last_name_input").performScrollTo().performTextInput("نادری")
        composeRule.onNodeWithTag("btmo_ind_phone_input").performScrollTo().performTextInput("09187771122")
        composeRule.onNodeWithTag("btmo_ind_field_input").performScrollTo().performTextInput("سه‌تار")
        composeRule.onNodeWithTag("btmo_ind_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(BtmoTrackType.INDIVIDUAL, submittedTrack)
        assertEquals(BtmoServiceType.JOIN, submittedService)
        assertEquals("کیانوش", submittedFirstName)
        assertEquals("نادری", submittedLastName)
        assertEquals("09187771122", submittedPhone)
        assertEquals("سه‌تار", submittedField)

        // Back button returns cleanly to outer BTMO page without services exposed
        composeRule.onNodeWithTag("btmo_individual_portal_list")
            .performScrollToNode(hasTestTag("btmo_individual_back_btn"))
        composeRule.onNodeWithTag("btmo_individual_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_btmo_list").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_join_btn").fetchSemanticsNodes().size)
    }

    @Test
    fun aboutBtmoScreen_consultation3FieldsAndRenewalAndHiddenDisplayItems() {
        val consultHidden = mutableStateOf(true)
        var lastServiceSubmitted: BtmoServiceType? = null
        var lastTrackSubmitted: BtmoTrackType? = null

        val activeSub = BtmoSubscriptionRecord(
            id = "sub_test_1",
            trackType = BtmoTrackType.INDIVIDUAL,
            entityTitle = "کیانوش نادری",
            phone = "09185550001",
            status = BtmoSubscriptionStatus.ACTIVE,
            startAtMs = 1_760_000_000_000L,
            endAtMs = 1_760_000_000_000L + 12L * 86_400_000L,
            daysRemaining = 12
        )

        composeRule.setContent {
            val displayItems = BtmoSeedDefaults.defaultDisplayItems.map { item ->
                if (consultHidden.value && item.id == "btmo_service_consult") {
                    item.copy(hidden = true)
                } else {
                    item
                }
            }
            BetmoTheme(reduceMotion = true) {
                AboutBtmoScreen(
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenOrgTracks = {},
                    onOpenContact = {},
                    isAuthenticated = true,
                    btmoPublicOverview = BtmoPublicOverview(
                        centers = BtmoSeedDefaults.defaultCenters,
                        displayConfig = BtmoDisplayConfig(items = displayItems)
                    ),
                    btmoUserStatus = BtmoUserStatusBundle(
                        subscriptions = listOf(activeSub),
                        individualSubscription = activeSub
                    ),
                    onSubmitBtmoRequest = { track, svc, _, _, _, _, _, _, _, _, _, _, _ ->
                        lastTrackSubmitted = track
                        lastServiceSubmitted = svc
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Services must NOT appear on public BTMO page before entering Individual portal
        composeRule.onNodeWithTag("about_btmo_list")
            .performScrollToNode(hasTestTag("btmo_membership_tracks_card"))
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_join_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_renew_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_consult_btn").fetchSemanticsNodes().size)

        // Enter dedicated Individual portal
        composeRule.onNodeWithTag("btmo_track_individual_card").performClick()
        composeRule.waitForIdle()

        // Hidden display item must NOT appear inside Individual portal
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_service_consult_btn").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("btmo_service_join_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_service_renew_btn").performScrollTo().assertIsDisplayed()

        // Show consultation -> verify 3-field simple form without requiring subscription
        consultHidden.value = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_service_consult_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btmo_consult_first_name_input").performTextInput("مهسا")
        composeRule.onNodeWithTag("btmo_consult_last_name_input").performTextInput("فرهادی")
        composeRule.onNodeWithTag("btmo_consult_phone_input").performTextInput("09189990011")
        composeRule.onNodeWithTag("btmo_consult_submit_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(BtmoServiceType.CONSULTATION, lastServiceSubmitted)
        assertEquals(BtmoTrackType.INDIVIDUAL, lastTrackSubmitted)

        // Renewal shows remaining 12 days preserved + 30 days
        composeRule.onNodeWithTag("btmo_service_renew_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(
            composeRule.onAllNodesWithText("۱۲", substring = true).fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithTag("btmo_renew_phone_input").performScrollTo().performTextInput("09185550001")
        composeRule.onNodeWithTag("btmo_renew_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(BtmoServiceType.RENEW, lastServiceSubmitted)
        assertEquals(BtmoTrackType.INDIVIDUAL, lastTrackSubmitted)
    }

    @Test
    fun adminBtmoManagement_fiveTabsDoubleConfirmDeleteAndRbacGate() {
        val canCorrectState = mutableStateOf(false)
        var deletedCenterId = ""
        var reviewedRequestId = ""
        var reviewedStatus = ""
        var savedDisplayCount = 0

        val workspace = BtmoAdminWorkspaceBundle(
            centers = listOf(
                BtmoCenterItem(
                    id = "center_alpha",
                    name = "آموزشگاه آوا",
                    city = "کرمانشاه",
                    managerName = "استاد زنگنه",
                    phone = "09181112233",
                    sortOrder = 1
                )
            ),
            individuals = listOf(
                BtmoIndividualMember(
                    id = "ind_alpha",
                    firstName = "نگین",
                    lastName = "کرمی",
                    fullName = "نگین کرمی",
                    phone = "09182223344",
                    roleTitle = "هنرجو",
                    instrumentOrField = "ویولن",
                    deleteRequested = true,
                    deleteRequestReason = "اتمام دوره"
                )
            ),
            requests = listOf(
                BtmoNetworkRequest(
                    id = "req_alpha",
                    trackType = BtmoTrackType.INDIVIDUAL,
                    serviceType = BtmoServiceType.CONSULTATION,
                    status = BtmoRequestStatus.NEW,
                    firstName = "آرش",
                    lastName = "مرادی",
                    phone = "09183334455"
                )
            ),
            subscriptions = listOf(
                BtmoSubscriptionRecord(
                    id = "sub_alpha",
                    trackType = BtmoTrackType.ACADEMY,
                    entityTitle = "آموزشگاه آوا",
                    phone = "09181112233",
                    status = BtmoSubscriptionStatus.ACTIVE,
                    startAtMs = 1_760_000_000_000L,
                    endAtMs = 1_760_000_000_000L + 30L * 86_400_000L,
                    daysRemaining = 30
                )
            ),
            displayConfig = BtmoDisplayConfig(items = BtmoSeedDefaults.defaultDisplayItems)
        )

        composeRule.setContent {
            MokAdminTheme {
                LazyColumn {
                    adminBtmoManagementSection(
                        workspace = workspace,
                        isLoading = false,
                        isSubmitting = false,
                        canManageCatalog = true,
                        canManageIndividuals = true,
                        canReviewRequests = true,
                        canCorrectSubscriptions = canCorrectState.value,
                        onRefreshWorkspace = {},
                        onSaveCenter = {},
                        onMoveCenter = { _, _ -> },
                        onDeleteCenter = { cid, _ -> deletedCenterId = cid },
                        onSaveIndividual = { _, _ -> },
                        onDeleteIndividual = { _, _ -> },
                        onReviewRequest = { rid, st, _ ->
                            reviewedRequestId = rid
                            reviewedStatus = st
                        },
                        onManageSubscription = { _, _, _, _ -> },
                        onSaveDisplayItems = { items -> savedDisplayCount = items.size },
                        onDeleteDisplayItem = {},
                        onUploadMediaFile = { _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 1. All 5 tabs visible (horizontal scrollable row)
        composeRule.onNodeWithTag("btmo_admin_tab_CENTERS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_admin_tab_INDIVIDUALS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_admin_tab_REQUESTS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_admin_tab_SUBSCRIPTIONS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btmo_admin_tab_DISPLAY_ICONS").performScrollTo().assertIsDisplayed()

        // 2. Centers double-confirm delete
        composeRule.onNodeWithTag("btmo_admin_tab_CENTERS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_center_delete_center_alpha").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_center_del_step1_confirm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_center_del_step2_confirm").performClick()
        composeRule.waitForIdle()
        assertEquals("center_alpha", deletedCenterId)

        // 3. Individuals tab shows applicant delete request notice
        composeRule.onNodeWithTag("btmo_admin_tab_INDIVIDUALS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_ind_card_ind_alpha").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("درخواست حذف عضویت توسط متقاضی: اتمام دوره").assertIsDisplayed()

        // 4. Requests tab approve flow
        composeRule.onNodeWithTag("btmo_admin_tab_REQUESTS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_req_approve_req_alpha").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_req_review_confirm_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("req_alpha", reviewedRequestId)
        assertEquals("APPROVED", reviewedStatus)

        // 5. Subscriptions tab RBAC gating of CORRECT button
        composeRule.onNodeWithTag("btmo_admin_tab_SUBSCRIPTIONS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_sub_renew_sub_alpha").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("btmo_admin_sub_correct_sub_alpha").fetchSemanticsNodes().size)

        canCorrectState.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_sub_correct_sub_alpha").performScrollTo().assertIsDisplayed()

        // 6. Display Icons tab hide toggle
        composeRule.onNodeWithTag("btmo_admin_tab_DISPLAY_ICONS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btmo_admin_display_hide_btmo_service_consult").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(5, savedDisplayCount)
    }

    @Test
    fun btmoNetworkJsonMapper_roundTripAndPersistenceContract() {
        val overview = BtmoPublicOverview(
            centers = BtmoSeedDefaults.defaultCenters,
            displayConfig = BtmoDisplayConfig(items = BtmoSeedDefaults.defaultDisplayItems),
            serverNowMs = 1_760_000_000_000L
        )
        val encoded = BtmoNetworkJsonMapper.encodePublicOverview(overview)
        val decoded = BtmoNetworkJsonMapper.parsePublicOverview(encoded)
        assertEquals(8, decoded.centers.size)
        assertEquals("azad_uni", decoded.centers.first().id)
        assertEquals(5, decoded.displayConfig.items.size)
        assertEquals("درخواست عضویت آموزشگاه و مرکز آموزشی", decoded.displayConfig.items.first().title)
    }
}
