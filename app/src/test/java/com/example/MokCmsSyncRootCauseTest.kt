package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.auth.MokCmsApiClient
import com.example.data.repository.PreferencesRepository
import com.example.ui.cms.LocalMokCmsAdminEditor
import com.example.ui.cms.LocalMokCmsConfig
import com.example.ui.cms.MokCmsActiveTextRegistry
import com.example.ui.cms.MokCmsAdminEditorController
import com.example.ui.cms.MokCmsConfig
import com.example.ui.cms.MokCmsEditableFieldSpec
import com.example.ui.cms.MokCmsEditableTarget
import com.example.ui.cms.MokCmsElementScope
import com.example.ui.cms.MokCmsScreenInspectorSheet
import com.example.ui.cms.MokCmsStore
import com.example.ui.cms.MokCmsSyncState
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import com.example.ui.cms.MokUniversalTextEditorDialog
import com.example.ui.cms.ProvideMokScreenScope
import com.example.ui.cms.resolveCmsDisplayText
import com.example.ui.theme.BetmoTheme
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MokCmsSyncRootCauseTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun resolveCmsDisplayText_distinguishesMissingEmptyAndExplicitRestoreDefault() {
        val cfg = MokCmsConfig(
            textOverrides = mapOf(
                "home.hero.title" to "عنوان جدید",
                "home.hero.empty" to ""
            )
        )

        // Present key with non-empty value
        assertEquals("عنوان جدید", resolveCmsDisplayText(cfg, "home.hero.title", "پیش‌فرض"))
        // Trimmed key lookup matches exact canonical key
        assertEquals("عنوان جدید", resolveCmsDisplayText(cfg, "  home.hero.title  ", "پیش‌فرض"))
        // Present key with empty string MUST resolve to "" (not default)
        assertEquals("", resolveCmsDisplayText(cfg, "home.hero.empty", "پیش‌فرض خالی"))
        // Missing key resolves to default
        assertEquals("پیش‌فرض", resolveCmsDisplayText(cfg, "home.hero.missing", "پیش‌فرض"))
        // Explicit restoreDefault overrides stored CMS value
        assertEquals(
            "پیش‌فرض",
            resolveCmsDisplayText(cfg, "home.hero.title", "پیش‌فرض", restoreDefault = true)
        )
    }

    @Test
    fun configJsonRoundTrip_preservesEmptyStringAndLocale() {
        val original = MokCmsConfig(locale = "en")
            .withTextOverride("home.hero.title", "Clubs")
            .withTextOverride("home.hero.empty", "")
            .withVisibility("home_hero_card", hidden = true)

        val restored = MokCmsConfig.fromRawJson(original.toJson().toString())
        assertNotNull(restored)
        assertEquals("en", restored!!.locale)
        assertEquals("Clubs", restored.resolveText("home.hero.title", "باشگاه‌ها"))
        assertTrue(restored.hasTextOverride("home.hero.empty"))
        assertEquals("", restored.resolveText("home.hero.empty", "پیش‌فرض"))
        assertEquals(2, restored.customizedTextCount)
        assertTrue(restored.isHidden("home_hero_card"))
    }

    @Test
    fun cmsStore_acceptsServerConfigRegardlessOfClientClockSkew() {
        val store = MokCmsStore()
        // Simulate local clock running ahead of server clock
        store.applyServerConfig(
            MokCmsConfig(
                textOverrides = mapOf("home.hero.title" to "قدیمی"),
                updatedAtEpochMs = 9_000_000_000_000L
            )
        )
        // Server returns newer content with earlier timestamp
        store.applyServerConfig(
            MokCmsConfig(
                textOverrides = mapOf("home.hero.title" to "جدید از سرور"),
                updatedAtEpochMs = 1_760_000_000_000L
            )
        )

        assertEquals(
            "جدید از سرور",
            resolveCmsDisplayText(store.currentConfig(), "home.hero.title", "باشگاه‌ها")
        )
    }

    @Test
    fun cmsStore_authoritativePublicGetReplacesKeysAndHandlesEmptyMap() {
        val store = MokCmsStore()
        store.applyServerConfig(
            MokCmsConfig(
                textOverrides = mapOf(
                    "home.hero.title" to "قدیمی",
                    "news.hub.title" to "اخبار قدیم"
                )
            ).withVisibility("home_hero_card", hidden = true)
        )

        // Authoritative GET returns only one key -> removed key must disappear
        val gen1 = store.nextGeneration("fa")
        store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = mapOf("home.hero.title" to "تازه"),
            serverUpdatedAtMs = 5000L,
            serverUpdatedBy = "admin",
            expectedGeneration = gen1
        )
        assertEquals("تازه", store.currentConfig().resolveText("home.hero.title", "باشگاه‌ها"))
        assertFalse(store.currentConfig().hasTextOverride("news.hub.title"))
        assertTrue(store.currentConfig().isHidden("home_hero_card"))

        // Authoritative GET returns empty {} -> clears all stale textOverrides
        val gen2 = store.nextGeneration("fa")
        store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = emptyMap(),
            serverUpdatedAtMs = 6000L,
            serverUpdatedBy = "admin",
            expectedGeneration = gen2
        )
        assertTrue(store.currentConfig().textOverrides.isEmpty())
        assertTrue(store.currentConfig().isHidden("home_hero_card"))
    }

    @Test
    fun cmsStore_generationGuardBlocksStaleHydrationAndStaleInFlightGet() {
        val store = MokCmsStore()
        val hydrationGen = store.currentGeneration("fa")
        val staleGetGen = store.nextGeneration("fa")

        // User saves new text while hydration & stale GET are in flight
        store.applySavedElementFallback(
            componentId = "home_hero_card",
            fieldValues = mapOf("home.hero.title" to "متن ذخیره‌شده تازه"),
            updatedBy = "admin",
            locale = "fa"
        )

        val appliedCache = store.applySeededCacheIfFresh(
            cached = MokCmsConfig(textOverrides = mapOf("home.hero.title" to "کش کهنه")),
            locale = "fa",
            expectedGeneration = hydrationGen
        )
        val appliedStaleGet = store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = mapOf("home.hero.title" to "پاسخ GET قدیمی"),
            expectedGeneration = staleGetGen
        )

        assertFalse(appliedCache)
        assertNull(appliedStaleGet)
        assertEquals("متن ذخیره‌شده تازه", store.currentConfig().resolveText("home.hero.title", "باشگاه‌ها"))
    }

    @Test
    fun cmsStoreAndPreferences_isolateLocalesWithoutLeakage() = runBlocking {
        val store = MokCmsStore("fa")
        store.applyServerConfig(
            MokCmsConfig(locale = "fa", textOverrides = mapOf("home.hero.title" to "باشگاه‌های فارس")),
            locale = "fa"
        )
        store.setLocale("en")
        assertFalse(store.currentConfig().hasTextOverride("home.hero.title"))
        store.applyServerConfig(
            MokCmsConfig(locale = "en", textOverrides = mapOf("home.hero.title" to "Clubs EN")),
            locale = "en"
        )
        assertEquals("Clubs EN", store.currentConfig().resolveText("home.hero.title", "Default"))

        store.setLocale("fa")
        assertEquals("باشگاه‌های فارس", store.currentConfig().resolveText("home.hero.title", "باشگاه‌ها"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        prefs.saveCmsConfig(store.currentConfig("fa"), "fa")
        prefs.saveCmsConfig(store.currentConfig("en"), "en")

        val faRestored = MokCmsConfig.fromRawJson(prefs.observeCmsConfigJson("fa").first())
        val enRestored = MokCmsConfig.fromRawJson(prefs.observeCmsConfigJson("en").first())
        assertEquals("باشگاه‌های فارس", faRestored?.resolveText("home.hero.title", "باشگاه‌ها"))
        assertEquals("Clubs EN", enRestored?.resolveText("home.hero.title", "Default"))
    }

    @Test
    fun apiClientParser_acceptsTotalOrCountAndPreservesEmptyStringsWhileSkippingNull() {
        val json = JSONObject()
            .put("ok", true)
            .put("locale", "fa")
            .put("total", 2)
            .put("updatedAtEpochMs", 123456L)
            .put("updatedBy", "owner")
            .put(
                "texts",
                JSONObject()
                    .put(" home.hero.title ", "جدید")
                    .put("home.hero.empty", "")
                    .put("home.hero.null_val", JSONObject.NULL)
            )
        val parsed = MokCmsApiClient.parsePublicTextsResponse(json, "fa")
        assertEquals("fa", parsed.locale)
        assertEquals(2, parsed.count)
        assertEquals(123456L, parsed.updatedAtEpochMs)
        assertEquals("owner", parsed.updatedBy)
        assertEquals("جدید", parsed.texts["home.hero.title"])
        assertTrue(parsed.texts.containsKey("home.hero.empty"))
        assertEquals("", parsed.texts["home.hero.empty"])
        assertFalse(parsed.texts.containsKey("home.hero.null_val"))
    }

    @Test
    fun activeTextRegistry_setScreenDoesNotWipeOtherScreensTargets() {
        MokCmsActiveTextRegistry.clearScreen("home")
        MokCmsActiveTextRegistry.clearScreen("news")

        val homeTarget = MokCmsEditableTarget(
            componentId = "home_hero_card",
            titleFa = "تیتر خانه",
            fields = listOf(
                MokCmsEditableFieldSpec("home.hero.title", MokCmsTextRole.TITLE, "عنوان", "باشگاه‌ها")
            ),
            scope = MokCmsElementScope(screenId = "home")
        )
        MokCmsActiveTextRegistry.register("home", homeTarget)
        MokCmsActiveTextRegistry.setScreen("news")

        assertEquals(1, MokCmsActiveTextRegistry.currentTargets("home").size)
        assertEquals(0, MokCmsActiveTextRegistry.currentTargets("news").size)
    }

    @Test
    fun compose_mokTextUpdatesImmediatelyOnSaveRollbackAndRestore() {
        val store = MokCmsStore()
        composeRule.setContent {
            val cfg by store.activeCmsConfig.collectAsState()
            BetmoTheme {
                CompositionLocalProvider(LocalMokCmsConfig provides cfg) {
                    ProvideMokScreenScope("home") {
                        MokText(text = "باشگاه‌ها", contentKey = "home.hero.title")
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("باشگاه‌ها").assertIsDisplayed()

        // Save new text
        store.applySavedElementFallback(
            componentId = "home_hero_card",
            fieldValues = mapOf("home.hero.title" to "نسخه اول")
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("نسخه اول").assertIsDisplayed()

        // Save second version
        store.applySavedElementFallback(
            componentId = "home_hero_card",
            fieldValues = mapOf("home.hero.title" to "نسخه دوم")
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("نسخه دوم").assertIsDisplayed()

        // Rollback to previous version (distinct from restore-default)
        store.applySavedElementFallback(
            componentId = "home_hero_card",
            fieldValues = mapOf("home.hero.title" to "نسخه اول")
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("نسخه اول").assertIsDisplayed()

        // Restore default
        store.invalidateKey("home.hero.title")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("باشگاه‌ها").assertIsDisplayed()
    }

    @Test
    fun compose_editorDialogPreservesUnsavedDraftOnBackgroundSyncAndShowsSavedValueOnReopen() {
        val target = MokCmsEditableTarget(
            componentId = "home_hero_card",
            titleFa = "تیتر خانه",
            fields = listOf(
                MokCmsEditableFieldSpec("home.hero.title", MokCmsTextRole.TITLE, "عنوان", "باشگاه‌ها")
            ),
            supportsVisibility = false,
            scope = MokCmsElementScope(screenId = "home")
        )
        var configState by mutableStateOf(MokCmsConfig())
        var dialogOpen by mutableStateOf(true)

        composeRule.setContent {
            BetmoTheme {
                if (dialogOpen) {
                    MokUniversalTextEditorDialog(
                        target = target,
                        currentConfig = configState,
                        onSave = { updated ->
                            configState = updated
                            dialogOpen = false
                        },
                        onDismiss = { dialogOpen = false }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cms_editor_field_home.hero.title")
            .performTextReplacement("متن در حال تایپ مدیر")
        composeRule.waitForIdle()

        // Background GET arrives while admin is typing -> draft MUST NOT be wiped
        configState = MokCmsConfig(textOverrides = mapOf("home.hero.title" to "مقدار همگام‌شده پس‌زمینه"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("متن در حال تایپ مدیر").assertIsDisplayed()

        // Save, close, and reopen dialog -> editor field must show newly saved value
        composeRule.onNodeWithTag("cms_editor_save_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("متن در حال تایپ مدیر", configState.resolveText("home.hero.title", "باشگاه‌ها"))

        dialogOpen = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("متن در حال تایپ مدیر").assertIsDisplayed()
    }

    @Test
    fun compose_inspectorSheetShowsUpdatedValueDefaultAndEmptyStatus() {
        MokCmsActiveTextRegistry.clearScreen("home")
        val target = MokCmsEditableTarget(
            componentId = "home_hero_card",
            titleFa = "تیتر خانه",
            fields = listOf(
                MokCmsEditableFieldSpec("home.hero.title", MokCmsTextRole.TITLE, "عنوان", "باشگاه‌ها")
            ),
            scope = MokCmsElementScope(screenId = "home")
        )
        MokCmsActiveTextRegistry.register("home", target)
        val cfg = MokCmsConfig(textOverrides = mapOf("home.hero.title" to "باشگاه‌های جدید"))

        composeRule.setContent {
            BetmoTheme {
                CompositionLocalProvider(
                    LocalMokCmsConfig provides cfg,
                    LocalMokCmsAdminEditor provides MokCmsAdminEditorController(
                        canEditCms = true,
                        inlineEditMode = true
                    )
                ) {
                    MokCmsScreenInspectorSheet(
                        screenId = "home",
                        cmsConfig = cfg,
                        onSelectTarget = {},
                        onDismiss = {},
                        syncState = MokCmsSyncState(hasPendingRetry = true, lastErrorMessage = "خطای آزمایشی"),
                        onRetrySync = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("باشگاه‌های جدید").assertIsDisplayed()
        composeRule.onNodeWithText("پیش‌فرض: باشگاه‌ها").assertIsDisplayed()
        composeRule.onNodeWithTag("cms_inspector_sync_retry_banner").assertIsDisplayed()
    }
}
