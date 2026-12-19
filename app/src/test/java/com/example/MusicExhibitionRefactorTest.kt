package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AppStructureDefaults
import com.example.data.model.MainSection
import com.example.data.model.SeedData
import com.example.data.model.Store
import com.example.ui.cms.MokAppCmsRegistry
import com.example.ui.screens.StoreDetailScreen
import com.example.ui.screens.StoresScreen
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class MusicExhibitionRefactorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun musicExhibitionScreen_emptyState_showsCanonicalTitlesAndNoLegacyTerms() {
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                StoresScreen(
                    stores = emptyList(),
                    contactSettings = SeedData.defaultContactSettings,
                    isEditor = false,
                    onOpenStore = {},
                    onOpenContact = {},
                    onOpenAdmin = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("نمایشگاه موسیقی").assertIsDisplayed()
        composeRule.onNodeWithTag("exhibition_category_نمایشگاه‌های ساز").assertIsDisplayed()
        composeRule.onNodeWithTag("exhibition_category_نمایشگاه‌های کتاب").assertIsDisplayed()
        composeRule.onNodeWithTag("exhibition_category_نمایشگاه‌های اکسسوری مرتبط با موسیقی").assertIsDisplayed()
        composeRule.onNodeWithTag("exhibition_category_نمایشگاه نقاشی روی سازها").assertIsDisplayed()

        composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasText("هنوز نمایشگاهی ثبت و دایر نشده است"))
        composeRule.onNodeWithText("هنوز نمایشگاهی ثبت و دایر نشده است").assertIsDisplayed()

        composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasTestTag("stores_cross_links_card"))
        composeRule.onNodeWithText("ارتباط نمایشگاه‌ها با برنامه‌های تخصصی").assertIsDisplayed()

        // Verify zero forbidden legacy strings appear anywhere in the rendered UI
        val forbiddenTerms = listOf(
            "فروشگاه",
            "همه",
            "مراکز ارائه خدمات",
            "مراکز خدمات",
            "مراکز و فروشگاه",
            "سازفروشی",
            "کتاب‌فروشی",
            "سفارش اکسسوری",
            "ناخن‌کاری"
        )
        forbiddenTerms.forEach { term ->
            assertEquals(
                "Forbidden legacy text '$term' should not be rendered",
                0,
                composeRule.onAllNodesWithText(term, substring = true).fetchSemanticsNodes().size
            )
        }
    }

    @Test
    fun musicExhibitionScreen_preservesAndFiltersExistingRecordsByNewCategories() {
        val sampleExhibitions = listOf(
            Store(
                id = "ex_1",
                name = "گالری ساز سنتور و تار کرمانشاه",
                products = "سنتور و تار دست‌ساز",
                address = "کرمانشاه، خیابان فردوسی",
                active = true
            ),
            Store(
                id = "ex_2",
                name = "آتلیه نقاشی روی ساز نگار",
                products = "نقاشی روی سازهای چوبی",
                address = "کرمانشاه، نوبهار",
                active = true
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                StoresScreen(
                    stores = sampleExhibitions,
                    contactSettings = SeedData.defaultContactSettings,
                    isEditor = false,
                    onOpenStore = {},
                    onOpenContact = {},
                    onOpenAdmin = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Both records shown initially without requiring an "همه" category
        composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasTestTag("store_card_ex_1"))
        composeRule.onNodeWithTag("store_card_ex_1").assertIsDisplayed()
        composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasTestTag("store_card_ex_2"))
        composeRule.onNodeWithTag("store_card_ex_2").assertIsDisplayed()

        // Filter by نمایشگاه نقاشی روی سازها
        composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasTestTag("exhibition_category_نمایشگاه نقاشی روی سازها"))
        composeRule.onNodeWithTag("exhibition_category_نمایشگاه نقاشی روی سازها").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("store_card_ex_1").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasTestTag("store_card_ex_2"))
        composeRule.onNodeWithTag("store_card_ex_2").assertIsDisplayed()

        // Click again to clear filter and show all records again
        composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasTestTag("exhibition_category_نمایشگاه نقاشی روی سازها"))
        composeRule.onNodeWithTag("exhibition_category_نمایشگاه نقاشی روی سازها").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stores_screen").performScrollToNode(hasTestTag("store_card_ex_1"))
        composeRule.onNodeWithTag("store_card_ex_1").assertIsDisplayed()
    }

    @Test
    fun storeDetailScreen_usesExhibitionLabelsAndPreservesData() {
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                StoreDetailScreen(
                    store = Store(
                        id = "ex_detail",
                        name = "نمایشگاه ساز نوای غرب",
                        address = "بلوار شهید بهشتی",
                        products = "پیانو و ویولن",
                        services = "تنظیم و مشاوره تخصصی",
                        active = true
                    ),
                    contactSettings = SeedData.defaultContactSettings,
                    onOpenContact = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("نمایشگاه همکار MOK").assertIsDisplayed()
        composeRule.onNodeWithText("نمایشگاه ساز نوای غرب").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("فروشگاه", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun navigationModelsMenusAndCms_useMusicExhibitionAndExcludeServiceCenters() {
        assertEquals("نمایشگاه موسیقی", MainSection.STORES.titleFa)

        val storesMenu = SeedData.mainMenuCategories.firstOrNull { it.slug == "stores" }
        assertEquals("نمایشگاه موسیقی", storesMenu?.title)
        assertFalse(SeedData.mainMenuCategories.any { it.slug == "music-services" || it.id == "menu_music_services" })

        val floor9 = SeedData.defaultFloors.firstOrNull { it.routeKey == "STORES" }
        assertEquals("نمایشگاه موسیقی", floor9?.title)
        assertFalse((floor9?.title ?: "").contains("فروشگاه"))

        val gridStores = AppStructureDefaults.defaultPayload().nodes.firstOrNull { it.id == "grid_stores" }
        assertEquals("نمایشگاه موسیقی", gridStores?.title)

        val cmsStoresTitle = MokAppCmsRegistry.textEntries.firstOrNull { it.textKey == "stores.hub.title" }
        assertEquals("نمایشگاه موسیقی", cmsStoresTitle?.defaultText)
        assertTrue(MokAppCmsRegistry.textEntries.none { it.defaultText.contains("فروشگاه") })
    }
}
