package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ActiveEnsembleItem
import com.example.data.model.ActiveEnsemblesConfig
import com.example.data.model.AuthAudience
import com.example.data.model.BandAgeGroup
import com.example.data.model.BandCatalog
import com.example.data.model.BandPillarId
import com.example.data.model.BandSelectionPath
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.data.repository.PreferencesRepository
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.example.ui.screens.ActiveEnsemblesScreen
import com.example.ui.screens.BandExplorerScreen
import com.example.ui.screens.QuickAccessHubScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BetmoTheme
import com.example.ui.theme.CreamBg
import com.example.ui.theme.LocalMokCardThemeConfig
import com.example.ui.theme.MokCardColorOverride
import com.example.ui.theme.MokCardThemeConfig
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.MokThemedScreenContainer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class MokActiveEnsemblesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun defaultFiveActiveEnsembles_resolveToExactBandCatalogPaths() {
        val defaults = ActiveEnsemblesConfig.defaultConfig()
        assertEquals(5, defaults.items.size)

        // 1. تلفیقی گروه‌نوازی کودک -> گروه‌نوازی > core > تلفیقی > گروه‌نوازی > کودک
        val item1 = defaults.items[0]
        assertEquals("تلفیقی گروه‌نوازی کودک", item1.title)
        assertEquals("band_core_fusion_group_performance_child", item1.resolvedPrimaryPathId)
        assertNotNull(BandCatalog.findByPathId(item1.resolvedPrimaryPathId))

        // 2. پاپ بزرگسال (Crust) -> گروه‌نوازی > crust > پاپ > بزرگسال
        val item2 = defaults.items[1]
        assertEquals("پاپ بزرگسال", item2.title)
        assertEquals("band_crust_pop_adult", item2.resolvedPrimaryPathId)
        assertNotNull(BandCatalog.findByPathId(item2.resolvedPrimaryPathId))

        // 3. پاپ بزرگسال (Water) -> گروه‌نوازی > water > پاپ > بزرگسال
        val item3 = defaults.items[2]
        assertEquals("پاپ بزرگسال", item3.title)
        assertEquals("band_water_pop_adult", item3.resolvedPrimaryPathId)
        assertNotNull(BandCatalog.findByPathId(item3.resolvedPrimaryPathId))

        // 4. کوارتت بزرگسال -> گروه‌نوازی > mantle > کلاسیک > کوارتت > بزرگسال
        val item4 = defaults.items[3]
        assertEquals("کوارتت بزرگسال", item4.title)
        assertEquals("band_mantle_classic_quartet_adult", item4.resolvedPrimaryPathId)
        assertNotNull(BandCatalog.findByPathId(item4.resolvedPrimaryPathId))

        // 5. ارکستر کوبه‌ای -> گروه‌نوازی > crust > کلاسیک > ارکستر کوبه‌ای (کودک، نوجوان، بزرگسال)
        val item5 = defaults.items[4]
        assertEquals("ارکستر کوبه‌ای", item5.title)
        val percussionPaths = item5.resolvedActivePaths()
        assertEquals(3, percussionPaths.size)
        assertEquals(
            listOf(
                "band_crust_classic_percussion_orchestra_child",
                "band_crust_classic_percussion_orchestra_teen",
                "band_crust_classic_percussion_orchestra_adult"
            ),
            percussionPaths.map { it.pathId }
        )
        percussionPaths.forEach { p ->
            assertNotNull(BandCatalog.findByPathId(p.pathId))
        }
    }

    @Test
    fun homeScreens_displayActiveEnsemblesCardDirectlyBelowClubsCardAndNavigate() {
        val navigatedTargets = mutableListOf<String>()
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SplashScreen(
                    onNavigateQuickTarget = { navigatedTargets.add(it) }
                )
            }
        }
        composeRule.waitForIdle()

        val clubsBounds = composeRule.onNodeWithTag("splash_clubs_card").performScrollTo().getBoundsInRoot()
        val ensemblesBounds = composeRule.onNodeWithTag("splash_active_ensembles_card").performScrollTo().getBoundsInRoot()
        assertTrue(
            "Active Ensembles card must sit directly below Clubs card",
            ensemblesBounds.top.value >= clubsBounds.bottom.value
        )
        composeRule.onNodeWithText("گروه‌نوازی‌های فعال").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("splash_active_ensembles_card").performClick()
        assertEquals(listOf("ACTIVE_ENSEMBLES"), navigatedTargets)
    }

    @Test
    fun quickAccessHubScreen_displaysActiveEnsemblesCardDirectlyBelowClubsCard() {
        var openedActiveEnsembles = false
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                QuickAccessHubScreen(
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenClubs = {},
                    onOpenBand = {},
                    onOpenMainSection = {},
                    onOpenPaykarha = {},
                    onOpenClinicMusic = {},
                    onOpenContact = {},
                    onOpenActiveEnsembles = { openedActiveEnsembles = true }
                )
            }
        }
        composeRule.waitForIdle()

        val clubsBounds = composeRule.onNodeWithTag("home_clubs_featured_btn").getBoundsInRoot()
        val ensemblesBounds = composeRule.onNodeWithTag("home_active_ensembles_featured_btn").getBoundsInRoot()
        assertTrue(
            "Active Ensembles card must sit directly below Clubs card in QuickAccessHubScreen",
            ensemblesBounds.top.value >= clubsBounds.bottom.value
        )
        composeRule.onNodeWithTag("home_active_ensembles_featured_btn").performClick()
        assertTrue(openedActiveEnsembles)
    }

    @Test
    fun regularUser_seesDefaultsAndDirectNavigation_withoutAdminControls() {
        val openedPaths = mutableListOf<BandSelectionPath>()
        val cfg = ActiveEnsemblesConfig.defaultConfig()

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                ActiveEnsemblesScreen(
                    config = cfg,
                    canManage = false,
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenBandPath = { openedPaths.add(it) },
                    onOpenBandExplorer = {},
                    onUpsertItem = {},
                    onDeleteItem = {},
                    onToggleEnabled = {},
                    onToggleAgeGroup = { _, _ -> },
                    onMoveOrder = { _, _ -> },
                    onResetToDefault = {},
                    onOpenContact = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Admin add button & card edit/delete controls MUST NOT exist for regular users
        assertEquals(0, composeRule.onAllNodesWithTag("active_ensembles_add_btn").fetchSemanticsNodes().size)
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("active_ensemble_edit_ensemble_core_fusion_group_child").fetchSemanticsNodes().size
        )

        // Tap first default item -> navigates directly to band_core_fusion_group_performance_child
        composeRule.onNodeWithTag("active_ensembles_list")
            .performScrollToNode(hasTestTag("active_ensemble_card_ensemble_core_fusion_group_child"))
        composeRule.onNodeWithTag("active_ensemble_card_ensemble_core_fusion_group_child").performClick()

        // Tap 'نوجوان' age group button inside ارکستر کوبه‌ای -> navigates directly to percussion orchestra teen
        composeRule.onNodeWithTag("active_ensembles_list")
            .performScrollToNode(hasTestTag("active_ensemble_age_nav_ensemble_crust_percussion_orchestra_teen"))
        composeRule.onNodeWithTag("active_ensemble_age_nav_ensemble_crust_percussion_orchestra_teen").performClick()

        assertEquals(
            listOf(
                "band_core_fusion_group_performance_child",
                "band_crust_classic_percussion_orchestra_teen"
            ),
            openedPaths.map { it.pathId }
        )
    }

    @Test
    fun authorizedAdmin_canAddNewOptionAndManageAgeGroups() {
        var currentConfig = ActiveEnsemblesConfig.defaultConfig()
        val capturedItems = mutableListOf<ActiveEnsembleItem>()

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                ActiveEnsemblesScreen(
                    config = currentConfig,
                    canManage = true,
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenBandPath = {},
                    onOpenBandExplorer = {},
                    onUpsertItem = { item ->
                        capturedItems.add(item)
                        currentConfig = currentConfig.upsertItem(item, actor = "Owner", nowMs = 1_760_200_000_000L)
                    },
                    onDeleteItem = { id ->
                        currentConfig = currentConfig.deleteItem(id, actor = "Owner", nowMs = 1_760_200_000_100L)
                    },
                    onToggleEnabled = { id ->
                        currentConfig = currentConfig.toggleItemEnabled(id, actor = "Owner", nowMs = 1_760_200_000_200L)
                    },
                    onToggleAgeGroup = { id, age ->
                        currentConfig = currentConfig.toggleAgeGroup(id, age, actor = "Owner", nowMs = 1_760_200_000_300L)
                    },
                    onMoveOrder = { id, delta ->
                        currentConfig = currentConfig.moveItem(id, delta, actor = "Owner", nowMs = 1_760_200_000_400L)
                    },
                    onResetToDefault = {},
                    onOpenContact = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Admin clicks '+ افزودن گزینه'
        composeRule.onNodeWithTag("active_ensembles_add_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Fill title, select Water -> تلفیقی -> سرود -> نوجوان -> Save
        composeRule.onNodeWithTag("active_ensemble_editor_title").performTextReplacement("سرود تلفیقی نوجوان")
        composeRule.onNodeWithTag("active_ensemble_pillar_water").performScrollTo().performClick()
        composeRule.onNodeWithTag("active_ensemble_category_fusion").performScrollTo().performClick()
        composeRule.onNodeWithTag("active_ensemble_subcategory_chorus_anthem").performScrollTo().performClick()
        // Deselect default adult and select teen
        composeRule.onNodeWithTag("active_ensemble_age_teen").performScrollTo().performClick()
        composeRule.onNodeWithTag("active_ensemble_age_adult").performScrollTo().performClick()
        composeRule.onNodeWithTag("active_ensemble_editor_save").performClick()
        composeRule.waitForIdle()

        assertEquals(1, capturedItems.size)
        val created = capturedItems.first()
        assertEquals("سرود تلفیقی نوجوان", created.title)
        assertEquals(BandPillarId.WATER, created.resolvedPillar)
        assertEquals("fusion", created.categoryId)
        assertEquals("chorus_anthem", created.subCategoryId)
        assertEquals("band_water_fusion_chorus_anthem_teen", created.resolvedPrimaryPathId)
        assertEquals(6, currentConfig.items.size)

        // Toggle teen off for ارکستر کوبه‌ای & reorder newly added item up
        val afterAgeToggle = currentConfig.toggleAgeGroup(
            itemId = "ensemble_crust_percussion_orchestra",
            ageGroup = BandAgeGroup.TEEN,
            actor = "Owner",
            nowMs = 1_760_200_000_500L
        )
        val percussion = afterAgeToggle.items.first { it.id == "ensemble_crust_percussion_orchestra" }
        assertEquals(listOf("child", "adult"), percussion.enabledAgeGroups)

        val reordered = afterAgeToggle.moveItem(created.id, delta = -1, actor = "Owner", nowMs = 1_760_200_000_600L)
        assertEquals(created.id, reordered.items[4].id)
    }

    @Test
    fun dataStore_persistsAddedOptionAgeGroupTogglesAndOrder() = runBlocking {
        val defaults = ActiveEnsemblesConfig.defaultConfig()
        val added = ActiveEnsembleItem(
            id = "ensemble_water_fusion_chorus_anthem_teen",
            title = "سرود تلفیقی نوجوان",
            pillarId = BandPillarId.WATER.key,
            categoryId = "fusion",
            subCategoryId = "chorus_anthem",
            primaryAgeGroup = BandAgeGroup.TEEN.key,
            enabledAgeGroups = listOf(BandAgeGroup.TEEN.key),
            enabled = true
        )
        val updated = defaults
            .upsertItem(added, actor = "Owner", nowMs = 1_760_200_000_100L)
            .toggleAgeGroup("ensemble_crust_percussion_orchestra", BandAgeGroup.TEEN, actor = "Owner", nowMs = 1_760_200_000_200L)
            .moveItem(added.id, delta = -1, actor = "Owner", nowMs = 1_760_200_000_300L)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        prefs.saveActiveEnsemblesConfig(updated)
        val raw = prefs.savedActiveEnsemblesConfigJson.first()
        val restored = ActiveEnsemblesConfig.fromRawJson(raw)
        assertNotNull(restored)
        assertEquals(6, restored!!.items.size)
        assertEquals(added.id, restored.items[4].id)
        assertEquals(
            listOf("child", "adult"),
            restored.items.first { it.id == "ensemble_crust_percussion_orchestra" }.enabledAgeGroups
        )
    }

    @Test
    fun rbacHelper_checksOwnerAdminAndPagesOnly() {
        val owner = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            role = UserRole.OWNER,
            permissions = listOf("ALL"),
            token = "tok_owner"
        )
        val pagesAdmin = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            role = UserRole.EDITOR,
            permissions = listOf("PAGES"),
            token = "tok_pages"
        )
        val eventsAdmin = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            role = UserRole.EDITOR,
            permissions = listOf("EVENTS"),
            token = "tok_events"
        )
        val user = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            role = UserRole.USER,
            token = "tok_user"
        )

        assertTrue(owner.isAdminSession && !owner.mustChangePassword && !owner.isRevoked)
        assertTrue(pagesAdmin.hasPermission("PAGES"))
        assertTrue(!eventsAdmin.hasPermission("PAGES"))
        assertTrue(!user.isAdminSession)
    }

    @Test
    fun bandExplorer_ignoresSectionCardOverrideOnScreenCanvasAndKeepsSearchReadable() {
        val liveServerConfig = MokCardThemeConfig(
            sectionOverrides = mapOf(
                MokThemeSections.GROUP_PERFORMANCE to MokCardColorOverride(
                    shadeIndex = 0,
                    customHex = "#2E7D5B"
                )
            )
        )
        var observedSurface: Color? = null
        var observedContent: Color? = null
        var observedExplicitBgSurface: Color? = null

        val explicitScreenConfig = MokCardThemeConfig(
            cardOverrides = mapOf(
                "screen_band" to MokCardColorOverride(customHex = "#1E3A5F")
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalMokCardThemeConfig provides liveServerConfig) {
                    MokThemedScreenContainer(
                        componentId = "screen_band",
                        sectionId = MokThemeSections.GROUP_PERFORMANCE,
                        defaultBackgroundColor = CreamBg
                    ) {
                        observedSurface = MaterialTheme.colorScheme.surface
                        observedContent = LocalContentColor.current
                        BandExplorerScreen(
                            selectedPath = null,
                            contactSettings = SeedData.defaultContactSettings,
                            onSelectPath = {},
                            onOpenPathDetail = {},
                            onOpenContact = {}
                        )
                    }
                }
                CompositionLocalProvider(LocalMokCardThemeConfig provides explicitScreenConfig) {
                    MokThemedScreenContainer(
                        componentId = "screen_band",
                        sectionId = MokThemeSections.GROUP_PERFORMANCE,
                        defaultBackgroundColor = CreamBg
                    ) {
                        observedExplicitBgSurface = MaterialTheme.colorScheme.surface
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Section-level card color (#2E7D5B) MUST NOT hijack the screen surface or flip content ink to white
        assertTrue(
            "Expected screen surface not to become #2E7D5B, got $observedSurface",
            observedSurface != Color(0xFF2E7D5B)
        )
        assertTrue(
            "Expected content color not to flip to pure white from section card override, got $observedContent",
            observedContent != Color.White
        )
        // Explicit screen-component override MUST still apply as designed
        assertEquals(Color(0xFF1E3A5F), observedExplicitBgSurface)

        // Banner, search bar placeholder, and all 4 pillars must be displayed
        composeRule.onNodeWithTag("band_header_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("band_search_input").assertIsDisplayed()
        composeRule.onNodeWithText("جستجو در ساختار گروه‌نوازی", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("band_pillar_water").assertIsDisplayed()
        composeRule.onNodeWithTag("band_pillar_crust").assertIsDisplayed()
        composeRule.onNodeWithTag("band_pillar_mantle").assertIsDisplayed()
        composeRule.onNodeWithTag("band_pillar_core").assertIsDisplayed()
    }
}
