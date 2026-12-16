package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.example.data.model.BandCatalog
import com.example.data.model.ContactSettings
import com.example.data.model.EventCountdownTimer
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.LocalMokGlobalBannerData
import com.example.ui.components.LocalOpenNewsAction
import com.example.ui.components.MokGlobalBannerData
import com.example.ui.screens.BandExplorerScreen
import com.example.ui.screens.BandPathDetailScreen
import com.example.ui.theme.BetmoTheme
import com.example.util.ServerClock
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class BandFooterCountdownTest {

    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() {
        ServerClock.resetForTest()
    }

    @Test
    fun bandExplorerScreen_showsNewsAndCountdownSideBySide_matchingReferenceFooter() {
        val baseNow = 1_800_000_000_000L
        ServerClock.syncFromServerEpoch(baseNow)
        val timer = EventCountdownTimer(
            id = "timer_kermanshah_nights",
            title = "جشنواره شب‌های موسیقی کرمانشاه",
            displayTitle = "جشنواره شب‌های موسیقی کرمانشاه",
            eventDateText = "پنجشنبه ۲۲ خرداد",
            campaignId = "camp_nights",
            targetEpochMs = baseNow + 2L * 86_400_000L + 3_600_000L,
            active = true,
            sortOrder = 1L
        )
        val showReference = mutableStateOf(false)
        var newsClicks = 0
        var openedCampaignId = ""
        var openAllCampaignsClicks = 0

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalOpenNewsAction provides { newsClicks++ },
                    LocalMokGlobalBannerData provides MokGlobalBannerData(
                        eventTimers = listOf(timer),
                        onOpenCampaign = { openedCampaignId = it },
                        onOpenAllCampaigns = { openAllCampaignsClicks++ }
                    )
                ) {
                    if (showReference.value) {
                        Box(
                            modifier = Modifier
                                .width(411.dp)
                                .padding(16.dp)
                        ) {
                            BetmoContactFooter(
                                contactSettings = ContactSettings(),
                                onOpenContactPage = {}
                            )
                        }
                    } else {
                        BandExplorerScreen(
                            selectedPath = null,
                            contactSettings = ContactSettings(),
                            onSelectPath = {},
                            onOpenPathDetail = {},
                            onOpenContact = {},
                            eventTimers = listOf(timer)
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("band_explorer_list")
            .performScrollToNode(hasTestTag("global_lower_news_event_row"))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("global_lower_news_event_row").assertIsDisplayed()
        composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("relocated_event_banner_title", useUnmergedTree = true)
            .assertTextEquals("جشنواره شب‌های موسیقی کرمانشاه")
        composeRule.onNodeWithTag("relocated_event_banner_index", useUnmergedTree = true)
            .assertTextEquals("1/1")

        val bandNewsBounds = composeRule.onNodeWithTag("global_mok_news_banner").getBoundsInRoot()
        val bandCountdownBounds = composeRule.onNodeWithTag("relocated_event_countdown_banner").getBoundsInRoot()

        // Side-by-side (RTL: MOK News on right, countdown on left), not stacked
        assertTrue("Expected news banner height >= 76dp, was ${bandNewsBounds.height}", bandNewsBounds.height >= 76.dp)
        assertTrue("Expected countdown banner height >= 76dp, was ${bandCountdownBounds.height}", bandCountdownBounds.height >= 76.dp)
        assertTrue(
            "Expected cards on same horizontal row: news=$bandNewsBounds countdown=$bandCountdownBounds",
            bandNewsBounds.top < bandCountdownBounds.bottom && bandCountdownBounds.top < bandNewsBounds.bottom
        )
        assertTrue(
            "Expected RTL side-by-side order (countdown left of news): news=$bandNewsBounds countdown=$bandCountdownBounds",
            bandCountdownBounds.right <= bandNewsBounds.left + 0.5.dp
        )

        // Click behaviors remain intact
        composeRule.onNodeWithTag("global_mok_news_banner").performClick()
        assertEquals(1, newsClicks)
        composeRule.onNodeWithTag("relocated_event_countdown_banner").performClick()
        assertEquals("camp_nights", openedCampaignId)
        assertEquals(0, openAllCampaignsClicks)

        // Compare exact geometry & order against standalone reference BetmoContactFooter
        showReference.value = true
        composeRule.waitForIdle()
        val refNewsBounds = composeRule.onNodeWithTag("global_mok_news_banner").getBoundsInRoot()
        val refCountdownBounds = composeRule.onNodeWithTag("relocated_event_countdown_banner").getBoundsInRoot()

        assertTrue(
            "Expected identical news card width: band=${bandNewsBounds.width} ref=${refNewsBounds.width}",
            abs(bandNewsBounds.width.value - refNewsBounds.width.value) <= 1f
        )
        assertTrue(
            "Expected identical countdown card width: band=${bandCountdownBounds.width} ref=${refCountdownBounds.width}",
            abs(bandCountdownBounds.width.value - refCountdownBounds.width.value) <= 1f
        )
        assertTrue(
            "Expected identical news card height: band=${bandNewsBounds.height} ref=${refNewsBounds.height}",
            abs(bandNewsBounds.height.value - refNewsBounds.height.value) <= 1f
        )
        assertTrue(
            "Expected identical countdown card height: band=${bandCountdownBounds.height} ref=${refCountdownBounds.height}",
            abs(bandCountdownBounds.height.value - refCountdownBounds.height.value) <= 1f
        )
        assertEquals(refCountdownBounds.right <= refNewsBounds.left, bandCountdownBounds.right <= bandNewsBounds.left)
    }

    @Test
    fun bandPathDetailScreen_showsNewsAndCountdownSideBySide() {
        val baseNow = 1_800_000_000_000L
        ServerClock.syncFromServerEpoch(baseNow)
        val timer = EventCountdownTimer(
            id = "timer_detail",
            title = "شب موسیقی گروه‌نوازی",
            campaignId = "",
            targetEpochMs = baseNow + 86_400_000L,
            active = true,
            sortOrder = 1L
        )
        var openAllClicks = 0

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalMokGlobalBannerData provides MokGlobalBannerData(
                        eventTimers = listOf(timer),
                        onOpenAllCampaigns = { openAllClicks++ }
                    )
                ) {
                    BandPathDetailScreen(
                        path = BandCatalog.allPaths.first(),
                        contactSettings = ContactSettings(),
                        organizations = emptyList(),
                        clubs = emptyList(),
                        events = emptyList(),
                        workshops = emptyList(),
                        mediaItems = emptyList(),
                        session = PortalAuthSession(),
                        onSubmitRequest = { _, _, _, _, _ -> },
                        onOpenOrganization = {},
                        onOpenPrograms = {},
                        onOpenVideo = {},
                        onOpenContact = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_lower_news_event_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertIsDisplayed()

        val newsBounds = composeRule.onNodeWithTag("global_mok_news_banner").getBoundsInRoot()
        val countdownBounds = composeRule.onNodeWithTag("relocated_event_countdown_banner").getBoundsInRoot()
        assertTrue(newsBounds.top < countdownBounds.bottom && countdownBounds.top < newsBounds.bottom)
        assertTrue(countdownBounds.right <= newsBounds.left + 0.5.dp)

        composeRule.onNodeWithTag("relocated_event_countdown_banner").performClick()
        assertEquals(1, openAllClicks)
    }

    @Test
    fun bandExplorerScreen_countdownTicksUpdatesReactivelyAndRotatesMultipleTimers() {
        val t0 = 1_800_000_000_000L
        ServerClock.syncFromServerEpoch(t0)

        val timerOne = EventCountdownTimer(
            id = "timer_one",
            title = "رویداد اول",
            targetEpochMs = t0 + 3_665_900L, // 01:01:05 with buffer
            active = true,
            sortOrder = 2L
        )
        val timerTwo = EventCountdownTimer(
            id = "timer_two",
            title = "رویداد جدید فوری",
            targetEpochMs = t0 + 7_200_900L,
            active = true,
            sortOrder = 1L
        )
        val timersState = mutableStateOf(listOf(timerOne))

        composeRule.setContent {
            val currentTimers = timersState.value
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalMokGlobalBannerData provides MokGlobalBannerData(
                        eventTimers = currentTimers
                    )
                ) {
                    BandExplorerScreen(
                        selectedPath = null,
                        contactSettings = ContactSettings(),
                        onSelectPath = {},
                        onOpenPathDetail = {},
                        onOpenContact = {},
                        eventTimers = currentTimers
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("band_explorer_list")
            .performScrollToNode(hasTestTag("global_lower_news_event_row"))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("relocated_event_banner_title", useUnmergedTree = true)
            .assertTextEquals("رویداد اول")
        fun readText(tag: String): String =
            composeRule.onNodeWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNode()
                .config[SemanticsProperties.Text]
                .joinToString("") { it.text }

        fun readClockSeconds(): Int {
            val text = readText("relocated_event_countdown_clock")
            val parts = text.split(":")
            assertEquals("Expected HH:MM:SS clock format, got '$text'", 3, parts.size)
            return parts[0].toInt() * 3600 + parts[1].toInt() * 60 + parts[2].toInt()
        }
        val initialSeconds = readClockSeconds()
        assertTrue("Expected initial countdown near 1h01m, got ${initialSeconds}s", initialSeconds in 3_500..3_666)

        // Advance server clock by 120 seconds relative to current synced clock and wake the 1-second ticker loop
        ServerClock.syncFromServerEpoch(ServerClock.nowMs() + 120_000L)
        composeRule.mainClock.advanceTimeBy(1_100L)
        composeRule.waitForIdle()
        val afterTickSeconds = readClockSeconds()
        val deltaSeconds = initialSeconds - afterTickSeconds
        assertTrue(
            "Expected countdown to tick down by ~120s, before=${initialSeconds}s after=${afterTickSeconds}s delta=${deltaSeconds}s",
            deltaSeconds in 110..130
        )

        // Update timers list reactively (sortOrder puts timerTwo first)
        timersState.value = listOf(timerOne, timerTwo)
        composeRule.waitForIdle()
        assertEquals(
            "Expected updated banner count 1/2 (title=${readText("relocated_event_banner_title")})",
            "1/2",
            readText("relocated_event_banner_index")
        )
        assertEquals("رویداد جدید فوری", readText("relocated_event_banner_title"))

        // Advance past the 5.5-second carousel rotation interval
        composeRule.mainClock.advanceTimeBy(5_600L)
        composeRule.waitForIdle()
        assertEquals("2/2", readText("relocated_event_banner_index"))
        assertEquals("رویداد اول", readText("relocated_event_banner_title"))

        // Clearing timers hides countdown cleanly and keeps full-width MOK News card
        val dualNewsWidth = composeRule.onNodeWithTag("global_mok_news_banner").getBoundsInRoot().width
        timersState.value = emptyList()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertDoesNotExist()
        composeRule.onNodeWithTag("global_lower_news_event_row").assertDoesNotExist()
        composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
        val soloNewsWidth = composeRule.onNodeWithTag("global_mok_news_banner").getBoundsInRoot().width
        assertTrue(
            "Expected MOK News card to expand when countdown is absent: solo=$soloNewsWidth dual=$dualNewsWidth",
            soloNewsWidth > dualNewsWidth + 100.dp
        )
    }

    @Test
    fun bandExplorerScreen_hidesCountdownCleanlyWhenInactiveOrExpired() {
        val baseNow = 1_800_000_000_000L
        ServerClock.syncFromServerEpoch(baseNow)
        val timersState = mutableStateOf(
            listOf(
                EventCountdownTimer(
                    id = "inactive_timer",
                    title = "رویداد غیرفعال",
                    targetEpochMs = baseNow + 86_400_000L,
                    active = false
                )
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalMokGlobalBannerData provides MokGlobalBannerData(
                        eventTimers = timersState.value
                    )
                ) {
                    BandExplorerScreen(
                        selectedPath = null,
                        contactSettings = ContactSettings(),
                        onSelectPath = {},
                        onOpenPathDetail = {},
                        onOpenContact = {},
                        eventTimers = timersState.value
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("band_explorer_list")
            .performScrollToNode(hasTestTag("global_mok_news_banner"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertDoesNotExist()

        timersState.value = listOf(
            EventCountdownTimer(
                id = "expired_timer",
                title = "رویداد منقضی",
                targetEpochMs = baseNow - 5_000L,
                active = true
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h1280dp")
    fun bandExplorerScreen_dualFooterLayoutFitsAcrossScreenSizes() {
        val baseNow = 1_800_000_000_000L
        ServerClock.syncFromServerEpoch(baseNow)
        val timer = EventCountdownTimer(
            id = "timer_responsive",
            title = "جشنواره شب‌های موسیقی کرمانشاه",
            eventDateText = "پنجشنبه ۲۲ خرداد",
            targetEpochMs = baseNow + 14L * 86_400_000L,
            active = true,
            sortOrder = 1L
        )
        val viewportWidth = mutableStateOf(320.dp)

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalMokGlobalBannerData provides MokGlobalBannerData(
                        eventTimers = listOf(timer)
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .width(viewportWidth.value)
                            .height(800.dp)
                            .testTag("band_viewport")
                    ) {
                        BandExplorerScreen(
                            selectedPath = null,
                            contactSettings = ContactSettings(),
                            onSelectPath = {},
                            onOpenPathDetail = {},
                            onOpenContact = {},
                            eventTimers = listOf(timer)
                        )
                    }
                }
            }
        }

        listOf(320.dp, 360.dp, 411.dp, 600.dp, 840.dp).forEach { targetWidth ->
            viewportWidth.value = targetWidth
            composeRule.waitForIdle()
            if (targetWidth >= 840.dp) {
                composeRule.onNodeWithTag("band_explorer_list")
                    .performScrollToNode(hasTestTag("band_four_column_grid"))
                composeRule.onNodeWithTag("band_four_column_grid").assertExists()
            }
            composeRule.onNodeWithTag("band_explorer_list")
                .performScrollToNode(hasTestTag("global_lower_news_event_row"))
            composeRule.waitForIdle()

            val container = composeRule.onNodeWithTag("band_viewport").getBoundsInRoot()
            val news = composeRule.onNodeWithTag("global_mok_news_banner").assertIsDisplayed().getBoundsInRoot()
            val countdown = composeRule.onNodeWithTag("relocated_event_countdown_banner").assertIsDisplayed().getBoundsInRoot()
            val clock = composeRule.onNodeWithTag("relocated_event_countdown_clock", useUnmergedTree = true)
                .assertIsDisplayed()
                .getBoundsInRoot()

            assertTrue("[$targetWidth] news width > 0: $news", news.width > 0.dp)
            assertTrue("[$targetWidth] countdown width > 0: $countdown", countdown.width > 0.dp)
            assertTrue("[$targetWidth] news inside viewport: $news vs $container", news.right <= container.right + 0.5.dp && news.left >= container.left - 0.5.dp)
            assertTrue("[$targetWidth] countdown inside viewport: $countdown vs $container", countdown.right <= container.right + 0.5.dp && countdown.left >= container.left - 0.5.dp)
            assertTrue("[$targetWidth] side-by-side without horizontal overlap: countdown=$countdown news=$news", countdown.right <= news.left + 0.5.dp)
            assertTrue("[$targetWidth] same horizontal row: countdown=$countdown news=$news", countdown.top < news.bottom && news.top < countdown.bottom)
            assertTrue("[$targetWidth] clock stays inside countdown banner: clock=$clock countdown=$countdown", clock.left >= countdown.left - 0.5.dp && clock.right <= countdown.right + 0.5.dp)
        }
    }

    @Test
    fun bandExplorerScreen_existingSearchAndPillarAccordionRemainFunctional() {
        val baseNow = 1_800_000_000_000L
        ServerClock.syncFromServerEpoch(baseNow)
        val timer = EventCountdownTimer(
            id = "timer_kermanshah_nights",
            title = "جشنواره شب‌های موسیقی کرمانشاه",
            targetEpochMs = baseNow + 86_400_000L,
            active = true
        )
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalMokGlobalBannerData provides MokGlobalBannerData(eventTimers = listOf(timer))
                ) {
                    BandExplorerScreen(
                        selectedPath = null,
                        contactSettings = ContactSettings(),
                        onSelectPath = {},
                        onOpenPathDetail = {},
                        onOpenContact = {},
                        eventTimers = listOf(timer)
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("band_explorer_list")
            .performScrollToNode(hasTestTag("band_pillar_header_water"))
        composeRule.onNodeWithTag("band_pillar_header_water").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("band_cat_header_water_classic").assertExists()

        composeRule.onNodeWithTag("band_explorer_list")
            .performScrollToNode(hasTestTag("band_search_input"))
        composeRule.onNodeWithTag("band_search_input").performTextInput("عبارت-ناموجود-تست")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("موردی مطابق جستجوی شما در ساختار گروه‌نوازی یافت نشد.").assertIsDisplayed()

        composeRule.onNodeWithTag("band_explorer_list")
            .performScrollToNode(hasTestTag("global_lower_news_event_row"))
        composeRule.onNodeWithTag("relocated_event_countdown_banner").assertIsDisplayed()
    }
}
