package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AuthAudience
import com.example.data.model.ContactSettings
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.data.repository.BetmoRepository
import com.example.data.repository.PreferencesRepository
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoTopBar
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.theme.BetmoTheme
import com.example.ui.theme.LocalMokCardThemeConfig
import com.example.ui.theme.MokAppColorRegistry
import com.example.ui.theme.MokCardColorOverride
import com.example.ui.theme.MokCardThemeConfig
import com.example.ui.theme.MokColorPalettes
import com.example.ui.theme.MokColorResolutionScope
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.resolveMokCardColors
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
class MokFullColorSystemAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun fullProjectColorRegistry_coversAllCategoriesRoutesAndUniqueComponents() {
        val categories = MokAppColorRegistry.categories
        val entries = MokAppColorRegistry.entries

        assertEquals(12, categories.size)
        assertTrue("Expected at least 100 discovered customizable items, got ${entries.size}", entries.size >= 100)

        val categoryIds = categories.map { it.id }.toSet()
        assertEquals("Category IDs must be unique", categories.size, categoryIds.size)

        val componentIds = entries.map { it.componentId }
        assertEquals("Component IDs must be unique", componentIds.size, componentIds.toSet().size)

        entries.forEach { entry ->
            assertTrue("Missing category ${entry.categoryId} for ${entry.componentId}", entry.categoryId in categoryIds)
            assertTrue("Missing supportedRoles for ${entry.componentId}", entry.supportedRoles.isNotEmpty())
            assertTrue("Blank titleFa for ${entry.componentId}", entry.titleFa.isNotBlank())
        }

        // Verify every route maps cleanly to a registered screen componentId
        val coreRoutes = listOf(
            "splash",
            "welcome",
            "auth",
            "home",
            "access",
            "community",
            "organizations",
            "performances",
            "programs",
            "news",
            "barg_rizan",
            "band",
            "clubs",
            "saraye_navazandegan",
            "chat_hub?roomId=house_guitar",
            "support_tickets",
            "notifications",
            "profile",
            "admin",
            "clinic_music",
            "chairs",
            "suggestions",
            "notable_members",
            "oun_ba_man",
            "talent_plan",
            "smart_membership",
            "search",
            "contact",
            "about_us",
            "about_btmo",
            "positions",
            "paykarha",
            "stores",
            "music_services",
            "arc_music",
            "campaigns",
            "ambassador_portal",
            "atlas_portal",
            "colorful_portals",
            "golden_angels_portal",
            "angels_skill_center",
            "sector_student",
            "sector_university",
            "azad_kanoon",
            "sector_civic",
            "sector_musicians",
            "sector_independent",
            "student_onboarding",
            "org/org_1",
            "house/house_1",
            "event/ev_1",
            "workshop/ws_1",
            "venue/v_1",
            "artist/a_1",
            "product/p_1",
            "store/s_1",
            "video/m_1",
            "campaign/c_1",
            "band_detail/b_1",
            "position/pos_1",
            "community_group/g_1",
            "custom_category/cc_1",
            "instrument/inst_1",
            "event_hub/hub_1",
            "arc_core/core_1",
            "arc_sub/sub_1",
            "btmo_subpage/sp_1"
        )
        coreRoutes.forEach { route ->
            val mappedId = MokAppColorRegistry.screenComponentIdForRoute(route)
            assertNotNull("Route $route has no mapped screen componentId", mappedId)
            assertNotNull("Mapped ID $mappedId for route $route is not registered in MokAppColorRegistry", MokAppColorRegistry.findEntry(mappedId))
        }
    }

    @Test
    fun perPropertyIndependence_13RolesGradientAndDataStorePersistence_workWithoutSiblingLeakage() = runBlocking {
        val multiRoleOverride = MokCardColorOverride(
            paletteId = MokColorPalettes.royalSapphire.id,
            shadeIndex = 1,
            customHex = "#0D2C8E",
            backgroundHex = "#081433",
            surfaceHex = "#0F2557",
            textHex = "#F8FAFC",
            titleHex = "#FFFFFF",
            subtitleHex = "#CBD5E1",
            borderHex = "#F59E0B",
            iconHex = "#FDE047",
            buttonHex = "#2563EB",
            buttonTextHex = "#FFFFFF",
            selectedHex = "#38BDF8",
            unselectedHex = "#64748B",
            pressedHex = "#1E40AF",
            gradientColors = listOf("#091747", "#1746A2", "#3B82F6"),
            gradientAngleDeg = 135
        )

        val config = MokCardThemeConfig(
            sectionOverrides = mapOf(
                MokThemeSections.NEWS to MokCardColorOverride(surfaceHex = "#174D38")
            ),
            cardOverrides = mapOf(
                "chrome_top_bar" to multiRoleOverride,
                "control_primary_button" to MokCardColorOverride(
                    buttonHex = "#991B1B",
                    buttonTextHex = "#FEF2F2"
                )
            ),
            updatedAtEpochMs = 1_750_000_000_000L,
            updatedBy = "TestOwner"
        )

        // Independent per-role resolution check on chrome_top_bar
        val topBar = resolveMokCardColors(config, MokThemeSections.ACCESS, "chrome_top_bar")
        assertEquals(MokColorResolutionScope.CARD, topBar.scope)
        assertTrue(topBar.hasBackgroundOverride)
        assertTrue(topBar.hasSurfaceOverride)
        assertTrue(topBar.hasBorderOverride)
        assertTrue(topBar.hasButtonOverride)
        assertTrue(topBar.hasCustomGradient)
        assertEquals(3, topBar.gradientColors.size)
        assertEquals(135, topBar.gradientAngleDeg)
        assertEquals(Color(0xFF081433), topBar.backgroundColor)
        assertEquals(Color(0xFF0F2557), topBar.containerColor)
        assertEquals(Color(0xFFFFFFFF), topBar.titleColor)
        assertEquals(Color(0xFFCBD5E1), topBar.subtitleColor)
        assertEquals(Color(0xFFF59E0B), topBar.borderColor)
        assertEquals(Color(0xFFFDE047), topBar.iconTintColor)
        assertEquals(Color(0xFF2563EB), topBar.buttonColor)
        assertEquals(Color(0xFF38BDF8), topBar.selectedColor)
        assertEquals(Color(0xFF64748B), topBar.unselectedColor)
        assertEquals(Color(0xFF1E40AF), topBar.pressedColor)

        // Sibling bar chrome_bottom_bar must NOT inherit chrome_top_bar overrides
        val bottomBar = resolveMokCardColors(config, MokThemeSections.ACCESS, "chrome_bottom_bar")
        assertEquals(MokColorResolutionScope.DEFAULT, bottomBar.scope)
        assertFalse(bottomBar.isCustomized)

        // Button override must not leak into news cards, while news card inherits NEWS section override
        val newsCard = resolveMokCardColors(config, MokThemeSections.NEWS, "news_featured_card")
        assertEquals(MokColorResolutionScope.SECTION, newsCard.scope)
        assertEquals(Color(0xFF174D38), newsCard.containerColor)

        // Save via DataStore PreferencesRepository & restore from cold JSON
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        prefs.saveCardThemeConfig(config)
        val raw = prefs.savedCardThemeConfigJson.first()
        val restored = MokCardThemeConfig.fromRawJson(raw)
        assertNotNull(restored)
        assertEquals(listOf("#091747", "#1746A2", "#3B82F6"), restored!!.cardOverrides["chrome_top_bar"]?.gradientColors)
        assertEquals(135, restored.cardOverrides["chrome_top_bar"]?.gradientAngleDeg)
        assertEquals("#991B1B", restored.cardOverrides["control_primary_button"]?.buttonHex)

        // Explicit reset persists cleanly as empty overrides with valid timestamp
        val resetConfig = config.resetAll(updatedBy = "TestOwner", nowMs = 1_750_000_010_000L)
        prefs.saveCardThemeConfig(resetConfig)
        val afterReset = MokCardThemeConfig.fromRawJson(prefs.savedCardThemeConfigJson.first())
        assertNotNull(afterReset)
        assertFalse(afterReset!!.hasAnyCustomization)
        assertEquals(1_750_000_010_000L, afterReset.updatedAtEpochMs)
    }

    @Test
    fun adminColorStudio_searchExpandWheelHexGradientAndLiveComponentsRenderCorrectly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        val repo = BetmoRepository(db = null, cacheDirectory = context.cacheDir)
        val ownerSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "usr_owner",
            displayName = "سهیل دولتمندی",
            phone = "09189282867",
            phoneVerified = true,
            username = "09189282867",
            role = UserRole.OWNER,
            permissions = listOf("ALL"),
            token = "tok_owner_valid"
        )
        val vm = BetmoViewModel(
            repository = repo,
            initialSession = ownerSession,
            preferencesRepository = prefs,
            appContext = context
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AdminDashboardScreen(
                    portalSession = ownerSession,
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
        composeRule.waitForIdle()

        // Navigate into Color Management Studio
        composeRule.onNodeWithTag("admin_menu_grid").performScrollToNode(hasTestTag("admin_grid_tile_CARD_COLOR_THEME"))
        composeRule.onNodeWithTag("admin_grid_tile_CARD_COLOR_THEME").performClick()
        composeRule.waitForIdle()

        // Switch to per-component mode and search dynamic collapsible registry for "آسانسور"
        composeRule.onNodeWithTag("theme_mode_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_registry_search_input"))
        composeRule.onNodeWithTag("theme_registry_search_input").performTextInput("آسانسور")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_registry_item_chrome_elevator_modal"))
        composeRule.onNodeWithTag("theme_registry_item_chrome_elevator_modal").performClick()
        composeRule.waitForIdle()

        // Select Border role chip & interact with circular HSV wheel + gradient editor + custom HEX input
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_role_chip_border"))
        composeRule.onNodeWithTag("theme_role_chip_border").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_color_wheel_canvas"))
        composeRule.onNodeWithTag("theme_color_wheel_canvas").performTouchInput { click() }
        composeRule.waitForIdle()

        // Apply custom HEX directly on Border role
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_custom_hex_input"))
        composeRule.onNodeWithTag("theme_custom_hex_input").performTextReplacement("#1E40AF")
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_apply_custom_hex_btn"))
        composeRule.onNodeWithTag("theme_apply_custom_hex_btn").performClick()
        composeRule.waitForIdle()

        // Switch back to Surface role and apply a multi-stop Gradient
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_role_chip_surface"))
        composeRule.onNodeWithTag("theme_role_chip_surface").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_fill_mode_gradient"))
        composeRule.onNodeWithTag("theme_fill_mode_gradient").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_gradient_add_stop_btn"))
        composeRule.onNodeWithTag("theme_gradient_add_stop_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_gradient_apply_btn"))
        composeRule.onNodeWithTag("theme_gradient_apply_btn").performClick()
        composeRule.waitForIdle()

        // Save and assert both border HEX & multi-stop gradient persisted onto ONLY chrome_elevator_modal
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_save_apply_btn"))
        composeRule.onNodeWithTag("theme_save_apply_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            vm.cardThemeConfig.value.cardOverrides["chrome_elevator_modal"]?.borderHex == "#1E40AF"
        }

        val elevatorOverride = vm.cardThemeConfig.value.cardOverrides["chrome_elevator_modal"]
        assertNotNull(elevatorOverride)
        assertEquals("#1E40AF", elevatorOverride!!.borderHex)
        assertTrue("Expected multi-stop gradient on chrome_elevator_modal", elevatorOverride.gradientColors.size >= 2)
        // Confirm unrelated chrome component remains unmodified
        assertEquals(null, vm.cardThemeConfig.value.cardOverrides["chrome_top_bar"])
    }

    @Test
    fun liveComponents_renderCustomIndependentColorsWithoutBreakingSiblings() {
        val cfg = MokCardThemeConfig(
            cardOverrides = mapOf(
                "chrome_top_bar" to MokCardColorOverride(
                    surfaceHex = "#0F172A",
                    titleHex = "#F8FAFC",
                    iconHex = "#FDE047"
                ),
                "hero_banner" to MokCardColorOverride(
                    surfaceHex = "#7F1D1D",
                    borderHex = "#FBBF24",
                    textHex = "#FFFBEB"
                )
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalMokCardThemeConfig provides cfg) {
                    Column {
                        BetmoTopBar(
                            title = "نوار سفارشی",
                            onOpenDrawer = {},
                            onOpenElevator = {},
                            onOpenSearch = {}
                        )
                        BetmoLuxuryGlassCard(
                            sectionId = MokThemeSections.ORGANIZATIONS,
                            cardId = "hero_banner"
                        ) {
                            Text("کارت اختصاصی قهرمان")
                        }
                        BetmoLuxuryGlassCard(
                            sectionId = MokThemeSections.ORGANIZATIONS,
                            cardId = "promo_banner"
                        ) {
                            Text("کارت پیش‌فرض بدون تغییر")
                        }
                        LuxuryGoldButton(onClick = {}) {
                            Text("دکمه نمونه")
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        // Verify contrast on customized components stays accessible
        val topResolved = resolveMokCardColors(cfg, MokThemeSections.ACCESS, "chrome_top_bar")
        val heroResolved = resolveMokCardColors(cfg, MokThemeSections.ORGANIZATIONS, "hero_banner")
        val promoResolved = resolveMokCardColors(cfg, MokThemeSections.ORGANIZATIONS, "promo_banner")
        assertTrue(topResolved.contrastRatio >= 4.5)
        assertTrue(heroResolved.contrastRatio >= 4.5)
        assertFalse(promoResolved.isCustomized)
    }
}
