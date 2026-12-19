package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.AppStructureDefaults
import com.example.data.model.AppStructureNode
import com.example.data.model.AppStructurePayload
import com.example.data.model.SeedData
import com.example.data.repository.BetmoRepository
import com.example.data.repository.PortalOfflineCacheStore
import com.example.ui.screens.DynamicStructureScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BetmoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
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
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
class ServerDrivenArchitectureTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun legacyWorkshops_removedFromSeedAndClearedOnEmptyServerSync() = runBlocking {
        // 1. No legacy workshops bundled in SeedData
        assertTrue(SeedData.defaultWorkshops.isEmpty())

        // 2. Empty workshops array from server clears repository & persists cleanly in offline cache
        val tmpDir = createTempDirectory("mok_sdui_cache").toFile()
        try {
            val repo = BetmoRepository(db = null, cacheDirectory = tmpDir)
            val syncPayload = JSONObject().apply {
                put("serverNowMs", 1_760_300_000_000L)
                put("syncEtag", "\"mok-sync-v2-abc\"")
                put("collections", JSONObject().apply {
                    put("workshops", JSONArray())
                })
                put("appStructure", JSONObject().apply {
                    put("schemaVersion", 1)
                    put("version", 2)
                    put("etag", "\"mok-sdui-v2-def\"")
                    put("nodes", JSONArray().apply {
                        put(JSONObject().apply {
                            put("id", "live_menu_1")
                            put("title", "بخش جدید بدون APK")
                            put("subtitle", "منتشرشده از پنل مدیریت")
                            put("iconKey", "auto_awesome")
                            put("placement", "HOME_FEATURED")
                            put("targetType", "SUBMENU")
                            put("targetRoute", "submenu:live_menu_1")
                            put("enabled", true)
                            put("isSystem", false)
                        })
                    })
                })
            }

            repo.applyPortalSyncPayload(syncPayload)
            assertTrue(repo.observeWorkshops(isEditor = false).first().isEmpty())
            assertEquals(2, repo.observeAppStructure().value.version)
            assertEquals("بخش جدید بدون APK", repo.observeAppStructure().value.nodes.first().title)

            // Offline cache persists payload + ETag across restart
            val store = PortalOfflineCacheStore.forDirectory(tmpDir)
            assertTrue(store.writeSnapshot(syncPayload, 1_760_300_000_000L, "\"mok-sync-v2-abc\""))
            val restoredRepo = BetmoRepository(db = null, cacheDirectory = tmpDir)
            val (hydrated, _) = restoredRepo.hydrateFromOfflineCache()
            assertTrue(hydrated)
            assertEquals("\"mok-sync-v2-abc\"", store.readSnapshot()?.etag)
            assertTrue(restoredRepo.observeWorkshops(isEditor = false).first().isEmpty())
            assertEquals("live_menu_1", restoredRepo.observeAppStructure().value.nodes.first().id)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun validator_blocksCyclesAndUnsafeUrls() {
        val cyclic = listOf(
            AppStructureNode(id = "a", parentId = "b", title = "A"),
            AppStructureNode(id = "b", parentId = "a", title = "B")
        )
        assertNull(AppStructureDefaults.validateNodesOrNull(cyclic))

        val parsedUnsafe = AppStructureDefaults.parseNode(
            JSONObject().apply {
                put("id", "bad_link")
                put("title", "لینک ناامن")
                put("targetType", "EXTERNAL_URL")
                put("targetRoute", "javascript:alert(1)")
                put("imageUrl", "data:text/html,evil")
            }
        )
        assertNotNull(parsedUnsafe)
        assertEquals("", parsedUnsafe?.targetRoute)
        assertEquals("", parsedUnsafe?.imageUrl)
        assertFalse(AppStructureDefaults.isSafeUrl("javascript:alert(1)"))
    }

    @Test
    fun splashScreen_and_dynamicSubmenu_renderServerDrivenMenuAndSubmenu() {
        val menuNode = AppStructureNode(
            id = "custom_festival",
            title = "جشنواره پاییزی",
            subtitle = "اضافه‌شده از سرور",
            iconKey = "star",
            placement = "HOME_FEATURED",
            targetType = "SUBMENU",
            enabled = true,
            isSystem = false
        )
        val childNode = AppStructureNode(
            id = "custom_festival_rules",
            parentId = "custom_festival",
            title = "آیین‌نامه جشنواره",
            subtitle = "متن کامل و شرایط شرکت",
            iconKey = "article",
            placement = "SUBMENU",
            targetType = "DYNAMIC_PAGE",
            description = "این صفحه مستقیماً از سرور بارگذاری شده است.",
            enabled = true,
            isSystem = false
        )
        val payload = AppStructurePayload(version = 3, nodes = listOf(menuNode, childNode))

        var openedNode: AppStructureNode? = null
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SplashScreen(
                    appStructure = payload,
                    onOpenDynamicNode = { openedNode = it }
                )
            }
        }

        composeRule.onNodeWithTag("splash_dynamic_node_custom_festival").assertIsDisplayed()
        composeRule.onNodeWithText("جشنواره پاییزی").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_dynamic_node_custom_festival").performClick()
        assertEquals("custom_festival", openedNode?.id)
    }

    @Test
    fun dynamicStructureScreen_displaysChildrenAndHandlesNavigation() {
        val parent = AppStructureNode(
            id = "parent_menu",
            title = "منوی پویا",
            subtitle = "نمایش سلسله‌مراتبی",
            description = "توضیحات این منو از سرور آمده است.",
            targetType = "SUBMENU",
            enabled = true
        )
        val child = AppStructureNode(
            id = "child_item",
            parentId = "parent_menu",
            title = "زیرمنوی اول",
            subtitle = "گزینه فرزند",
            targetType = "DYNAMIC_PAGE",
            enabled = true
        )
        val structure = AppStructurePayload(version = 4, nodes = listOf(parent, child))
        var clickedChild: String? = null

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                DynamicStructureScreen(
                    node = parent,
                    structure = structure,
                    onBack = {},
                    onOpenChildNode = { clickedChild = it.id },
                    onOpenExternalUrl = { _, _ -> },
                    onOpenInternalRoute = {}
                )
            }
        }

        composeRule.onNodeWithText("منوی پویا").assertIsDisplayed()
        composeRule.onNodeWithText("توضیحات این منو از سرور آمده است.").assertIsDisplayed()
        composeRule.onNodeWithTag("dynamic_child_card_child_item").assertIsDisplayed().performClick()
        assertEquals("child_item", clickedChild)
    }
}
