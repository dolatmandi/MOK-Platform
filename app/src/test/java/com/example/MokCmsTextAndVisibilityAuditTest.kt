package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AuthAudience
import com.example.data.model.ContactSettings
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.data.repository.BetmoRepository
import com.example.data.repository.PreferencesRepository
import com.example.ui.cms.LocalMokCmsAdminEditor
import com.example.ui.cms.LocalMokCmsConfig
import com.example.ui.cms.MokAppCmsRegistry
import com.example.ui.cms.MokCmsAdminEditorController
import com.example.ui.cms.MokCmsConfig
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BetmoTheme
import com.example.ui.viewmodel.BetmoViewModel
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MokCmsTextAndVisibilityAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun ownerSession() = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        userId = "usr_owner_cms",
        displayName = "سهیل دولتمندی",
        phone = "09189282867",
        phoneVerified = true,
        username = "09189282867",
        role = UserRole.OWNER,
        permissions = listOf("ALL"),
        token = "tok_owner_cms"
    )

    @Test
    fun registryAudit_coversAllCategoriesUniqueKeysAndProtectsCoreComponents() {
        val categories = MokAppCmsRegistry.categories
        val textEntries = MokAppCmsRegistry.textEntries
        val visibilityEntries = MokAppCmsRegistry.visibilityEntries

        assertEquals(11, categories.size)
        assertTrue("Expected at least 75 registered text keys, got ${textEntries.size}", textEntries.size >= 75)

        val textKeys = textEntries.map { it.textKey }
        assertEquals("CMS textKeys must be unique", textKeys.size, textKeys.toSet().size)
        val catIds = categories.map { it.id }.toSet()
        textEntries.forEach { entry ->
            assertTrue("Blank textKey", entry.textKey.isNotBlank())
            assertTrue("Blank defaultText for ${entry.textKey}", entry.defaultText.isNotBlank())
            assertTrue("Unknown category ${entry.categoryId} on ${entry.textKey}", entry.categoryId in catIds)
        }

        // All 8 protected component IDs must be registered and never hideable
        val visIds = visibilityEntries.map { it.componentId }.toSet()
        MokCmsConfig.PROTECTED_COMPONENT_IDS.forEach { protectedId ->
            assertTrue("Protected ID $protectedId missing in visibilityEntries", protectedId in visIds)
            val updated = MokCmsConfig().withVisibility(protectedId, hidden = true, updatedBy = "Owner")
            assertFalse("Protected component $protectedId must refuse hiding", updated.isHidden(protectedId))
            assertEquals(0, updated.hiddenComponentCount)
        }

        // Verify Delete-to-Hide audit entries are present
        val converted = MokAppCmsRegistry.deleteToHideAuditEntries()
        assertTrue("Expected converted Delete-to-Hide entries >= 10, got ${converted.size}", converted.size >= 10)
    }

    @Test
    fun dataStorePersistence_cmsTextAndVisibilitySurviveColdJsonRoundTripAndRestore() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)

        val custom = MokCmsConfig()
            .withTextOverride("home.hero.title", "باشگاه‌های منتخب کرمانشاه", updatedBy = "Owner", nowMs = 1_760_000_000_000L)
            .withTextOverride("chrome.topbar.brand_title", "MOK • صدای ماندگار", updatedBy = "Owner", nowMs = 1_760_000_000_100L)
            .withVisibility("home_hero_card", hidden = true, updatedBy = "Owner", nowMs = 1_760_000_000_200L)
            // Protected component attempt should be ignored cleanly
            .withVisibility("chrome_top_bar", hidden = true, updatedBy = "Owner", nowMs = 1_760_000_000_300L)

        prefs.saveCmsConfig(custom)
        val raw = prefs.savedCmsConfigJson.first()
        val restored = MokCmsConfig.fromRawJson(raw)

        assertNotNull(restored)
        assertEquals("باشگاه‌های منتخب کرمانشاه", restored!!.resolveText("home.hero.title", "باشگاه‌ها"))
        assertEquals("MOK • صدای ماندگار", restored.resolveText("chrome.topbar.brand_title", "MOK • بیت‌مو"))
        assertTrue(restored.isHidden("home_hero_card"))
        assertFalse(restored.isHidden("chrome_top_bar"))
        assertEquals(2, restored.customizedTextCount)
        assertEquals(1, restored.hiddenComponentCount)

        // Restore all clears overrides and persists cleanly
        val clean = restored.restoreAll(updatedBy = "Owner", nowMs = 1_760_000_001_000L)
        prefs.saveCmsConfig(clean)
        val afterRestore = MokCmsConfig.fromRawJson(prefs.savedCmsConfigJson.first())
        assertNotNull(afterRestore)
        assertFalse(afterRestore!!.hasAnyCustomization)
        assertEquals("باشگاه‌ها", afterRestore.resolveText("home.hero.title", "باشگاه‌ها"))
    }

    @Test
    fun adminCmsStudio_universalTextEditorPreviewSaveAndSingleRestoreWorkEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        val repo = BetmoRepository(db = null, cacheDirectory = context.cacheDir)
        val session = ownerSession()
        val vm = BetmoViewModel(
            repository = repo,
            initialSession = session,
            preferencesRepository = prefs,
            appContext = context
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalMokCmsConfig provides MokCmsConfig()) {
                    AdminDashboardScreen(
                        portalSession = session,
                        adminSession = AdminSecuritySession(backendConfigured = true, authenticated = true, username = "09189282867"),
                        backendAdmins = emptyList(),
                        categories = SeedData.allInitialCategories,
                        pages = emptyList(),
                        mediaItems = emptyList(),
                        events = SeedData.defaultEvents,
                        workshops = SeedData.defaultWorkshops,
                        artists = emptyList(),
                        venues = emptyList(),
                        stores = emptyList(),
                        campaigns = emptyList(),
                        externalLinks = emptyList(),
                        requests = emptyList(),
                        contactSettings = ContactSettings(),
                        onSignOutAdmin = {},
                        viewModel = vm
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Open CMS Text & Visibility Studio
        composeRule.onNodeWithTag("admin_menu_grid")
            .performScrollToNode(hasTestTag("admin_grid_tile_CMS_TEXT_VISIBILITY"))
        composeRule.onNodeWithTag("admin_grid_tile_CMS_TEXT_VISIBILITY").performClick()
        composeRule.waitForIdle()

        // 2. Search for "home.hero.title" and open Universal Text Editor via Edit Pencil
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("cms_studio_search_input"))
        composeRule.onNodeWithTag("cms_studio_search_input").performTextInput("home.hero.title")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("cms_studio_pencil_home.hero.title"))
        composeRule.onNodeWithTag("cms_studio_pencil_home.hero.title").performClick()
        composeRule.waitForIdle()

        // 3. Edit text, preview live inside dialog, and save changes
        val customTitle = "تالار و باشگاه‌های برگزیده MOK"
        composeRule.onNodeWithTag("cms_editor_primary_input").performTextReplacement(customTitle)
        composeRule.onNodeWithTag("cms_editor_preview_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cms_editor_preview_card").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText(customTitle).assertCountEquals(2)

        composeRule.onNodeWithTag("cms_editor_save_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            vm.cmsConfig.value.resolveText("home.hero.title", "باشگاه‌ها") == customTitle
        }

        // 4. Restore default single text key directly via studio restore button
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("cms_studio_restore_home.hero.title"))
        composeRule.onNodeWithTag("cms_studio_restore_home.hero.title").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            vm.cmsConfig.value.resolveText("home.hero.title", "باشگاه‌ها") == "باشگاه‌ها"
        }

        // 5. Switch to Visibility tab -> toggle non-protected home_hero_card & verify protected chrome_top_bar stays unhidden
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("cms_studio_tab_VISIBILITY"))
        composeRule.onNodeWithTag("cms_studio_tab_VISIBILITY").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cms_studio_search_input").performTextReplacement("")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("cms_vis_eye_home_hero_card"))
        composeRule.onNodeWithTag("cms_vis_eye_home_hero_card").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            vm.cmsConfig.value.isHidden("home_hero_card")
        }

        // Protected component displays lock icon instead of eye and cannot be hidden
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("cms_vis_lock_chrome_top_bar"))
        composeRule.onNodeWithTag("cms_vis_lock_chrome_top_bar").assertIsDisplayed()
        assertFalse(vm.cmsConfig.value.isHidden("chrome_top_bar"))
    }

    @Test
    fun liveUiVisibility_hiddenComponentDisappearsForRegularUsersAndDimsWithRestoreEyeForAdmins() {
        val hiddenConfig = MokCmsConfig()
            .withTextOverride("home.hero.title", "باشگاه‌های سفارشی", updatedBy = "Owner")
            .withVisibility("home_hero_card", hidden = true, updatedBy = "Owner")

        // Regular user: hidden component is completely removed; NO admin pencil/eye chrome appears
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalMokCmsConfig provides hiddenConfig,
                    LocalMokCmsAdminEditor provides MokCmsAdminEditorController(canEditCms = false)
                ) {
                    SplashScreen()
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("splash_clubs_card").assertDoesNotExist()
        composeRule.onNodeWithTag("cms_admin_bar_home_hero_card").assertDoesNotExist()
        composeRule.onNodeWithTag("cms_inline_eye_home_hero_card").assertDoesNotExist()
        composeRule.onNodeWithTag("cms_inline_pencil_home_hero_card").assertDoesNotExist()
    }

    @Test
    fun liveUiVisibility_adminSeesDimmedContainerWithClosedEyeAndEditedTextAndCanRestoreVisibility() {
        var currentConfig = MokCmsConfig()
            .withTextOverride("home.hero.title", "باشگاه‌های ویرایش‌شده ادمین", updatedBy = "Owner")
            .withVisibility("home_hero_card", hidden = true, updatedBy = "Owner")

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalMokCmsConfig provides currentConfig,
                    LocalMokCmsAdminEditor provides MokCmsAdminEditorController(
                        canEditCms = true,
                        inlineEditMode = false,
                        onToggleVisibility = { id, _ ->
                            currentConfig = currentConfig.toggleVisibility(id, updatedBy = "Owner")
                        }
                    )
                ) {
                    SplashScreen()
                }
            }
        }
        composeRule.waitForIdle()

        // Admin sees the dimmed card, "مخفی از کاربران عادی" pill, edited text, and restore eye button
        composeRule.onNodeWithTag("cms_admin_bar_home_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("cms_dimmed_container_home_hero_card").assertExists()
        composeRule.onNodeWithTag("cms_inline_eye_home_hero_card").assertIsDisplayed()
        composeRule.onNodeWithText("باشگاه‌های ویرایش‌شده ادمین").assertExists()

        // Tapping the Closed Eye restores visibility cleanly
        composeRule.onNodeWithTag("cms_inline_eye_home_hero_card").performClick()
        assertFalse("Tapping closed eye should restore component visibility", currentConfig.isHidden("home_hero_card"))
    }
}
