package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AuthAudience
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.data.repository.BtmoCommunityRepository
import com.example.ui.screens.StudentSchoolSectorScreen
import com.example.ui.screens.UniversitySectorScreen
import com.example.ui.theme.BetmoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StudentOrgAtlasAngelsAccessTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun nodeText(tag: String): String {
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config.getOrNull(SemanticsProperties.Text)
            ?.joinToString(" ") { it.text }
            .orEmpty()
    }

    private fun regularUserSession() = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.USER,
        userId = "usr_regular_1",
        displayName = "کاربر عادی نمونه",
        phone = "09181112233",
        phoneVerified = true,
        role = UserRole.USER
    )

    private fun adminSession(permissions: List<String> = listOf("ALL")) = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        userId = "owner_primary_admin",
        displayName = "مدیر سامانه MOK",
        username = "admin",
        phoneVerified = true,
        role = UserRole.OWNER,
        permissions = permissions,
        mustChangePassword = false
    )

    @Test
    fun studentAndUniversityOrganizations_regularUserSeesBannerCardsAndEmptyStatesWithoutManagementControls() {
        val sampleAtlas = NotableMember(
            id = "nm_std_atlas_1",
            fullName = "نیما محمدی",
            titleOrRole = "اتلس (Atlas)",
            sector = NotableMemberSector.ATLAS.key,
            organizationOrGroup = "تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
            instrumentOrSpecialty = "تار",
            story = "عضو فعال دانش‌آموزی",
            published = true
        )
        val useUniversity = mutableStateOf(false)
        val membersState = mutableStateOf(listOf(sampleAtlas))

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                if (!useUniversity.value) {
                    StudentSchoolSectorScreen(
                        session = regularUserSession(),
                        organizations = SeedData.defaultOrganizations,
                        memberships = emptyList(),
                        contactSettings = SeedData.defaultContactSettings,
                        onRequestMembership = { _, _, _ -> },
                        onRequireAuth = {},
                        onOpenPosition = {},
                        onOpenOrganization = {},
                        onOpenPrograms = {},
                        onOpenBargRizan = {},
                        onOpenContact = {},
                        notableMembers = membersState.value
                    )
                } else {
                    UniversitySectorScreen(
                        session = regularUserSession(),
                        organizations = SeedData.defaultOrganizations,
                        memberships = emptyList(),
                        events = emptyList(),
                        stores = emptyList(),
                        venues = emptyList(),
                        mediaItems = emptyList(),
                        contactSettings = SeedData.defaultContactSettings,
                        onOpenAzadKanoon = {},
                        onOpenOrganization = {},
                        onRequestMembership = { _, _, _ -> },
                        onRequireAuth = {},
                        onOpenPrograms = {},
                        onOpenStores = {},
                        onOpenPerformances = {},
                        onOpenVideo = {},
                        onOpenContact = {},
                        notableMembers = membersState.value
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Student sector: banner and existing Atlas card visible, zero management controls
        composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("org_atlas_angels_section"))
        composeRule.onNodeWithTag("org_gazette_member_card_nm_std_atlas_1").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithTag("org_gazette_toggle_form_btn").assertCountEquals(0)
        composeRule.onAllNodesWithTag("org_gazette_edit_card_nm_std_atlas_1").assertCountEquals(0)
        composeRule.onAllNodesWithTag("org_gazette_delete_card_nm_std_atlas_1").assertCountEquals(0)
        composeRule.onAllNodesWithTag("org_gazette_form").assertCountEquals(0)
        composeRule.onAllNodesWithTag("org_gazette_pick_photo_btn").assertCountEquals(0)

        // Angels empty state for regular user
        composeRule.onNodeWithTag("org_gazette_tab_angels").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("org_gazette_empty_notice").performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText("هنوز عضوی در بخش انجلز این تشکل ثبت نشده است.", substring = true))
            .performScrollTo()
            .assertIsDisplayed()

        // Atlas empty state when Atlas list is empty
        membersState.value = emptyList()
        composeRule.onNodeWithTag("org_gazette_tab_atlas").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("org_gazette_empty_notice").performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText("هنوز عضوی در بخش اتلس این تشکل ثبت نشده است.", substring = true))
            .performScrollTo()
            .assertIsDisplayed()

        // University sector: same strict read-only hiding for regular user
        useUniversity.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("university_sector_list").performScrollToNode(hasTestTag("org_atlas_angels_section"))
        composeRule.onNodeWithTag("org_gazette_empty_notice").performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText("هنوز عضوی در بخش اتلس این تشکل ثبت نشده است.", substring = true))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onAllNodesWithTag("org_gazette_toggle_form_btn").assertCountEquals(0)
    }

    @Test
    fun studentOrganization_authenticatedAdminCanAddEditDeleteCardsAndSwitchBetweenAtlasAndAngels() {
        val savedList = mutableListOf<NotableMember>()
        val deletedIds = mutableListOf<String>()

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                var members by remember {
                    mutableStateOf(
                        listOf(
                            NotableMember(
                                id = "nm_existing_atlas",
                                fullName = "سهراب رحیمی",
                                titleOrRole = "اتلس (Atlas)",
                                sector = NotableMemberSector.ATLAS.key,
                                organizationOrGroup = "تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
                                instrumentOrSpecialty = "کمانچه",
                                story = "سابقه اجرایی",
                                published = true
                            )
                        )
                    )
                }
                StudentSchoolSectorScreen(
                    session = adminSession(),
                    organizations = SeedData.defaultOrganizations,
                    memberships = emptyList(),
                    contactSettings = SeedData.defaultContactSettings,
                    onRequestMembership = { _, _, _ -> },
                    onRequireAuth = {},
                    onOpenPosition = {},
                    onOpenOrganization = {},
                    onOpenPrograms = {},
                    onOpenBargRizan = {},
                    onOpenContact = {},
                    notableMembers = members,
                    onSaveNotableMember = { m ->
                        val withId = if (m.id.isBlank()) m.copy(id = "nm_new_${members.size + 1}") else m
                        savedList += withId
                        members = members.filterNot { it.id == withId.id } + withId
                    },
                    onDeleteNotableMember = { id ->
                        deletedIds += id
                        members = members.filterNot { it.id == id }
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Scroll to Atlas & Angels section and check exact Atlas add button text (no registration text)
        composeRule.onNodeWithTag("student_sector_list").performScrollToNode(hasTestTag("org_atlas_angels_section"))
        composeRule.onNodeWithTag("org_gazette_toggle_form_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("افزودن کارت در اتلس")
        val atlasToggleText = nodeText("org_gazette_toggle_form_btn")
        assertFalse(atlasToggleText.contains("ثبت‌نام"))
        assertFalse(atlasToggleText.contains("عضویت"))

        // Switch to Angels tab -> verify exact Angels button text and empty state
        composeRule.onNodeWithTag("org_gazette_tab_angels").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("هنوز عضوی در بخش انجلز این تشکل ثبت نشده است.", substring = true))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("org_gazette_toggle_form_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("افزودن کارت در انجلز")
        val angelsToggleText = nodeText("org_gazette_toggle_form_btn")
        assertFalse(angelsToggleText.contains("ثبت‌نام"))
        assertFalse(angelsToggleText.contains("عضویت"))

        // Add card in Angels (and verify photo picker button + non-registration submit button)
        composeRule.onNodeWithTag("org_gazette_toggle_form_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("org_gazette_pick_photo_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("org_gazette_submit_btn").performScrollTo().assertIsDisplayed()
        val submitBtnText = nodeText("org_gazette_submit_btn")
        assertFalse(submitBtnText.contains("ثبت‌نام"))
        assertTrue(submitBtnText.contains("کارت"))
        composeRule.onNodeWithTag("org_gazette_first_name").performScrollTo().performTextInput("پریسا")
        composeRule.onNodeWithTag("org_gazette_last_name").performScrollTo().performTextInput("کریمی")
        composeRule.onNodeWithTag("org_gazette_instrument").performScrollTo().performTextInput("قانون")
        composeRule.onNodeWithTag("org_gazette_notes").performScrollTo().performTextInput("همکار بخش انجلز")
        composeRule.onNodeWithTag("org_gazette_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(savedList.any { it.fullName == "پریسا کریمی" && it.sector == NotableMemberSector.GOLDEN_ANGELS.key })

        // Switch back to Atlas, edit existing card, and delete card
        composeRule.onNodeWithTag("org_gazette_tab_atlas").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("org_gazette_edit_card_nm_existing_atlas").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("org_gazette_instrument").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("org_gazette_instrument").performScrollTo().performTextInput("ویولن کلاسیک")
        composeRule.onNodeWithTag("org_gazette_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(savedList.any { it.id == "nm_existing_atlas" && it.instrumentOrSpecialty == "ویولن کلاسیک" })

        composeRule.onNodeWithTag("org_gazette_delete_card_nm_existing_atlas").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("org_gazette_confirm_delete_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(deletedIds.contains("nm_existing_atlas"))
    }

    @Test
    fun repositoryMemberCardMethods_enforceAdminRbacAndPropagateImmediatelyToPublicUsers() = runBlocking {
        val repo = BtmoCommunityRepository(db = null)
        val regular = regularUserSession()
        val restrictedAdmin = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "adm_events",
            username = "events_mgr",
            role = UserRole.ADMIN,
            permissions = listOf("EVENTS"),
            mustChangePassword = false
        )
        val owner = adminSession()
        val card = NotableMember(
            id = "nm_repo_1",
            fullName = "آوا سهرابی",
            titleOrRole = "اتلس (Atlas)",
            sector = NotableMemberSector.ATLAS.key,
            organizationOrGroup = "تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
            instrumentOrSpecialty = "تنبور",
            photoUrl = "https://mok.ir/media/nm_repo_1.jpg",
            published = true
        )

        // Regular user & restricted admin rejected across save, delete, photo upload, and legacy gazette path
        assertTrue(repo.saveNotableMember(regular, card).isFailure)
        assertTrue(repo.deleteNotableMember(regular, "nm_repo_1").isFailure)
        assertTrue(repo.uploadPublicMemberPhoto(regular, "a.jpg", byteArrayOf(1, 2, 3), "image/jpeg").isFailure)
        assertTrue(repo.registerOrgMemberInGazette(regular, "آوا", "سهرابی", "تنبور", "", "تشکل", "ATLAS", "").isFailure)
        assertTrue(repo.saveNotableMember(restrictedAdmin, card).isFailure)
        assertTrue(repo.uploadNotableMemberPhoto(restrictedAdmin, "a.jpg", byteArrayOf(1, 2, 3), "image/jpeg").isFailure)

        // Authorized MOK admin saves card -> immediately visible in public observer flow
        assertTrue(repo.saveNotableMember(owner, card).isSuccess)
        val publicVisible = repo.observeNotableMembers(isEditor = false).first()
        assertTrue(publicVisible.any { it.id == "nm_repo_1" && it.photoUrl == "https://mok.ir/media/nm_repo_1.jpg" })

        assertFalse(regular.canManageNotableMemberCards)
        assertFalse(restrictedAdmin.canManageNotableMemberCards)
        assertTrue(owner.canManageNotableMemberCards)
    }
}
