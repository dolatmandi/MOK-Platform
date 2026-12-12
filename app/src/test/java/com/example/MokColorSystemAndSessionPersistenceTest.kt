package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.robolectric.Shadows
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AdminAuthClient
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AuthAudience
import com.example.data.model.ContactSettings
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.repository.BetmoRepository
import com.example.data.repository.PreferencesRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.theme.BetmoTheme
import com.example.ui.theme.MokCardColorOverride
import com.example.ui.theme.MokCardThemeConfig
import com.example.ui.theme.MokColorPalettes
import com.example.ui.theme.MokColorResolutionScope
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.normalizeHexColor
import com.example.ui.theme.resolveMokCardColors
import com.example.ui.viewmodel.BetmoViewModel
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MokColorSystemAndSessionPersistenceTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allTenColorPalettes_matchExactSixHexShadesAndMaintainWcagReadability() {
        val expectedPalettes = listOf(
            "Midnight Emerald" to listOf("#071D16", "#0E3B2E", "#174D38", "#2E7D5B", "#5EBE97", "#D6F7E8"),
            "Sunset Coral" to listOf("#351016", "#A52E36", "#E25454", "#FF806A", "#FFB29D", "#FFE5DE"),
            "Arctic Ice" to listOf("#0B2A3D", "#104E6F", "#1E7EA0", "#4DB6D6", "#A9E4F7", "#E6F8FF"),
            "Royal Sapphire" to listOf("#091747", "#0D2C8E", "#1746A2", "#3B82F6", "#7DB2FF", "#E6F0FF"),
            "Champagne Gold" to listOf("#2E1A05", "#5C3311", "#A66B2E", "#D1A450", "#F2D7A4", "#FFF5E1"),
            "Dusty Rose" to listOf("#381A27", "#6E2D40", "#98546D", "#C27C92", "#E7A9BA", "#F7E4E9"),
            "Cyber Lime" to listOf("#0B1405", "#1F3D0D", "#4A7C0E", "#8FD728", "#C7F45B", "#EAFED6"),
            "Teal Ocean" to listOf("#062C30", "#0B6B6E", "#0FA3A8", "#2ED4C7", "#82ECE4", "#D9FAF6"),
            "Amethyst" to listOf("#24103D", "#4B1E7A", "#7038A5", "#A56DE2", "#D6B6F5", "#F3E8FF"),
            "Burnt Copper" to listOf("#3B1F0E", "#6A2E14", "#A14E22", "#D2693C", "#E8A067", "#FCE9D8")
        )

        assertEquals(10, MokColorPalettes.all.size)
        expectedPalettes.forEachIndexed { idx, (nameEn, expectedShades) ->
            val palette = MokColorPalettes.all[idx]
            assertEquals(nameEn, palette.nameEn)
            assertEquals(expectedShades, palette.hexShades)

            // Every single shade across all 10 palettes must automatically yield readable WCAG contrast >= 4.5:1
            palette.hexShades.forEachIndexed { shadeIdx, hex ->
                val cfg = MokCardThemeConfig(
                    globalOverride = MokCardColorOverride.fromPalette(palette.id, shadeIdx)
                )
                val resolved = resolveMokCardColors(cfg, sectionId = MokThemeSections.NEWS)
                assertTrue(
                    "Contrast for ${palette.nameEn}[$shadeIdx] ($hex) was ${resolved.contrastRatio}",
                    resolved.contrastRatio >= 4.5
                )
                assertEquals(hex, resolved.resolvedHex)
            }

            // Darkest shade (#0) selects light ink; lightest shade (#5) selects dark ink
            val darkest = resolveMokCardColors(
                MokCardThemeConfig(globalOverride = MokCardColorOverride.fromPalette(palette.id, 0))
            )
            val lightest = resolveMokCardColors(
                MokCardThemeConfig(globalOverride = MokCardColorOverride.fromPalette(palette.id, 5))
            )
            assertTrue("${palette.nameEn} darkest must be dark surface", darkest.isDarkSurface)
            assertFalse("${palette.nameEn} lightest must be light surface", lightest.isDarkSurface)
        }
    }

    @Test
    fun layeredResolution_supportsGlobalSectionCardPrecedenceBlueToRedSwitchAndGranularReset() {
        // Start with Royal Sapphire global + Arctic Ice section + blue card on org_intro_student
        var config = MokCardThemeConfig()
            .withGlobalOverride(MokCardColorOverride.fromPalette(MokColorPalettes.royalSapphire.id, 3)) // #3B82F6
            .withSectionOverride(
                MokThemeSections.ORGANIZATIONS,
                MokCardColorOverride.fromPalette(MokColorPalettes.arcticIce.id, 2) // #1E7EA0
            )
            .withCardOverride(
                "org_intro_student",
                MokCardColorOverride.fromPalette(MokColorPalettes.royalSapphire.id, 2) // #1746A2 (blue)
            )

        // Verify precedence: Card > Section > Global > Default
        val studentCardBlue = resolveMokCardColors(config, MokThemeSections.ORGANIZATIONS, "org_intro_student")
        assertEquals(MokColorResolutionScope.CARD, studentCardBlue.scope)
        assertEquals("#1746A2", studentCardBlue.resolvedHex)

        val siblingOrgCard = resolveMokCardColors(config, MokThemeSections.ORGANIZATIONS, "org_intro_university")
        assertEquals(MokColorResolutionScope.SECTION, siblingOrgCard.scope)
        assertEquals("#1E7EA0", siblingOrgCard.resolvedHex)

        val newsCard = resolveMokCardColors(config, MokThemeSections.NEWS, "news_featured_card")
        assertEquals(MokColorResolutionScope.GLOBAL, newsCard.scope)
        assertEquals("#3B82F6", newsCard.resolvedHex)

        // Switch ONLY org_intro_student from blue to red (Sunset Coral #E25454)
        config = config.withCardOverride(
            "org_intro_student",
            MokCardColorOverride.fromPalette(MokColorPalettes.sunsetCoral.id, 2)
        )
        val studentCardRed = resolveMokCardColors(config, MokThemeSections.ORGANIZATIONS, "org_intro_student")
        assertEquals("#E25454", studentCardRed.resolvedHex)
        // Sibling card in same section remains untouched
        assertEquals(
            "#1E7EA0",
            resolveMokCardColors(config, MokThemeSections.ORGANIZATIONS, "org_intro_university").resolvedHex
        )

        // Custom hex validation & application
        assertNull(normalizeHexColor("not-a-color"))
        assertNull(normalizeHexColor("#12345"))
        assertEquals("#FF3366", normalizeHexColor("ff3366"))
        config = config.withCardOverride("news_featured_card", MokCardColorOverride.fromCustomHex("#ff3366"))
        assertEquals("#FF3366", resolveMokCardColors(config, MokThemeSections.NEWS, "news_featured_card").resolvedHex)

        // JSON serialization & PortalConfigBundle parsing (both dedicated key & embedded showcase fallback)
        val serialized = config.toJson()
        val restored = MokCardThemeConfig.fromJson(serialized)
        assertNotNull(restored)
        assertEquals("#E25454", resolveMokCardColors(restored!!, MokThemeSections.ORGANIZATIONS, "org_intro_student").resolvedHex)
        assertEquals("#FF3366", resolveMokCardColors(restored, MokThemeSections.NEWS, "news_featured_card").resolvedHex)

        val bundleFromEmbedded = AdminAuthClient.parsePortalConfigBundle(
            JSONObject().put("mok_btmo_showcase", JSONObject().put("cardThemeConfig", serialized))
        )
        assertNotNull(bundleFromEmbedded.cardThemeConfig)
        assertEquals("#E25454", bundleFromEmbedded.cardThemeConfig!!.cardOverrides["org_intro_student"]?.resolveHex())

        // Reset single card -> falls back to Section override
        config = config.resetCard("org_intro_student")
        val afterCardReset = resolveMokCardColors(config, MokThemeSections.ORGANIZATIONS, "org_intro_student")
        assertEquals(MokColorResolutionScope.SECTION, afterCardReset.scope)
        assertEquals("#1E7EA0", afterCardReset.resolvedHex)

        // Reset section -> falls back to Global override
        config = config.resetSection(MokThemeSections.ORGANIZATIONS)
        val afterSecReset = resolveMokCardColors(config, MokThemeSections.ORGANIZATIONS, "org_intro_student")
        assertEquals(MokColorResolutionScope.GLOBAL, afterSecReset.scope)
        assertEquals("#3B82F6", afterSecReset.resolvedHex)

        // Reset all -> reverts cleanly to Default MOK theme
        config = config.resetAll()
        val afterResetAll = resolveMokCardColors(config, MokThemeSections.ORGANIZATIONS, "org_intro_student")
        assertEquals(MokColorResolutionScope.DEFAULT, afterResetAll.scope)
        assertFalse(afterResetAll.isCustomized)
    }

    @Test
    fun adminColorThemeStudio_rendersAllTenPalettesAppliesChangesAndBlocksNormalUsers() {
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

        // Open "رنگ کادرها و پالت‌ها" tile in Admin Dashboard
        composeRule.onNodeWithTag("admin_menu_grid").performScrollToNode(hasTestTag("admin_grid_tile_CARD_COLOR_THEME"))
        composeRule.onNodeWithTag("admin_grid_tile_CARD_COLOR_THEME").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_card_color_theme_studio").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_live_preview_card").assertIsDisplayed()

        // Switch to Card mode, scroll to Sunset Coral palette, select red swatch, scroll to Save button and apply
        composeRule.onNodeWithTag("theme_mode_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_palette_card_sunset_coral"))
        composeRule.onNodeWithTag("theme_swatch_sunset_coral_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_section_list")
            .performScrollToNode(hasTestTag("theme_save_apply_btn"))
        composeRule.onNodeWithTag("theme_save_apply_btn").performClick()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            vm.cardThemeConfig.value.cardOverrides["hero_banner"]?.resolveHex() == "#E25454"
        }
        val savedCfg = vm.cardThemeConfig.value
        assertEquals("#E25454", savedCfg.cardOverrides["hero_banner"]?.resolveHex())

        // Verify normal user cannot mutate card theme config in repository or ViewModel
        val normalUserSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "usr_regular",
            phone = "09120001122",
            phoneVerified = true,
            role = UserRole.USER,
            token = "tok_regular"
        )
        runBlocking {
            val res = repo.community.saveCardThemeConfig(normalUserSession, MokCardThemeConfig())
            assertTrue("Regular user must be rejected from modifying card colors", res.isFailure)
        }
    }

    @Test
    fun singleLoginPersistence_restoresUserAdminOwnerSessionsAndSurvivesPeriodicSyncFailures() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        prefs.clearSessionJson()

        // Test persistence & restoration across User, Admin (09183596901), and Owner (09189282867)
        val sessionsToVerify = listOf(
            PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.USER,
                userId = "usr_regular_1",
                firstName = "علی",
                lastName = "کرمی",
                displayName = "علی کرمی",
                phone = "09181112233",
                phoneVerified = true,
                role = UserRole.USER,
                position = UserPosition.PUBLIC,
                token = "tok_user_persistent"
            ),
            PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.ADMIN,
                userId = "usr_admin_1",
                firstName = "زهرا",
                lastName = "آرام",
                displayName = "زهرا آرام",
                phone = "09183596901",
                phoneVerified = true,
                username = "09183596901",
                role = UserRole.ADMIN,
                permissions = listOf("PAGES", "EVENTS"),
                token = "tok_admin_persistent"
            ),
            PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.ADMIN,
                userId = "usr_owner_1",
                firstName = "سهیل",
                lastName = "دولتمندی",
                displayName = "سهیل دولتمندی",
                phone = "09189282867",
                phoneVerified = true,
                username = "09189282867",
                role = UserRole.OWNER,
                permissions = listOf("ALL"),
                token = "tok_owner_persistent"
            )
        )

        for (expected in sessionsToVerify) {
            prefs.saveSessionJson(expected)
            val storedRaw = prefs.savedSessionJson.first()
            val decoded = PreferencesRepository.decodePortalSession(storedRaw)
            assertNotNull("Session for ${expected.role} must persist", decoded)
            assertEquals(expected.userId, decoded!!.userId)
            assertEquals(expected.role, decoded.role)
            assertEquals(expected.phone, decoded.phone)
            assertEquals(expected.token, decoded.token)

            // Cold launch simulation: new BetmoViewModel restores persisted session without re-login
            val freshRepo = BetmoRepository(db = null, cacheDirectory = context.cacheDir)
            val restoredVm = BetmoViewModel(
                repository = freshRepo,
                initialSession = PortalAuthSession(),
                preferencesRepository = prefs,
                appContext = context
            )
            var attempts = 0
            while (!restoredVm.portalSession.value.authenticated && attempts < 40) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(50)
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                attempts++
            }
            assertTrue("Role ${expected.role} must auto-restore on launch", restoredVm.portalSession.value.authenticated)
            assertEquals(expected.role, restoredVm.portalSession.value.role)
            assertEquals(expected.phone, restoredVm.portalSession.value.phone)
        }

        // Mock HTTP server verifying sync behavior:
        // 1) Transient 500 or non-revocation 401 (TOKEN_EXPIRED) MUST NOT clear active session!
        // 2) Explicit 401/403 SESSION_REVOKED MUST invalidate session!
        var sessionHttpStatus = 500
        var sessionJsonBody = """{"error":"SERVER_BUSY","message":"خطای موقت"}"""

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/auth/session") { exchange ->
            val bytes = sessionJsonBody.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(sessionHttpStatus, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.createContext("/api/portal/sync") { exchange ->
            val payload = """{"serverNowMs":${System.currentTimeMillis()},"portalConfig":{},"collections":{}}"""
            val bytes = payload.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val ownerSession = sessionsToVerify.last()
            val repo = BetmoRepository(db = null, cacheDirectory = context.cacheDir)

            // Case 1: Server returns 500 on /api/auth/session while /api/portal/sync succeeds
            val res500 = repo.synchronizeWithBackend(ownerSession, overrideBaseUrl = baseUrl)
            assertTrue(res500.synced)
            assertFalse("Transient 500 must NEVER invalidate active session", res500.sessionInvalidated)

            // Case 2: Server returns 401 TOKEN_EXPIRED (e.g. old server restart) -> must NOT kick out user during routine sync
            sessionHttpStatus = 401
            sessionJsonBody = """{"error":"TOKEN_EXPIRED","message":"منقضی شده"}"""
            val resExpired = repo.synchronizeWithBackend(ownerSession, overrideBaseUrl = baseUrl)
            assertTrue(resExpired.synced)
            assertFalse("Non-revocation 401 must NEVER kick out active session during background sync", resExpired.sessionInvalidated)

            // Case 3: Server returns 200 with phone-based Owner payload -> preserves userId, role, phoneVerified
            sessionHttpStatus = 200
            sessionJsonBody = """{"authenticated":true,"audience":"admin","userId":"usr_owner_1","phone":"09189282867","phoneVerified":true,"role":"Owner","permissions":["ALL"],"token":"tok_owner_persistent"}"""
            val resOk = repo.synchronizeWithBackend(ownerSession, overrideBaseUrl = baseUrl)
            assertTrue(resOk.synced)
            assertFalse(resOk.sessionInvalidated)
            assertNotNull(resOk.refreshedSession)
            val refreshed = requireNotNull(resOk.refreshedSession)
            assertEquals("usr_owner_1", refreshed.userId)
            assertEquals(UserRole.OWNER, refreshed.role)

            // Case 4: Server explicitly revokes session (401 SESSION_REVOKED) -> invalidates cleanly
            sessionHttpStatus = 401
            sessionJsonBody = """{"error":"SESSION_REVOKED","message":"نشست لغو شده است."}"""
            val resRevoked = repo.synchronizeWithBackend(ownerSession, overrideBaseUrl = baseUrl)
            assertTrue("Explicit SESSION_REVOKED must invalidate session", resRevoked.sessionInvalidated)
        } finally {
            server.stop(0)
        }

        // Clean up prefs
        prefs.clearSessionJson()
        assertEquals("", prefs.savedSessionJson.first())
    }
}
