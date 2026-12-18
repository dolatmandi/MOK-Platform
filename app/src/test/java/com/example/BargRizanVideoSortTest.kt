package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.auth.BargRizanVideoApiClient
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.BargRizanVideoSorter
import com.example.data.model.MediaItem
import com.example.ui.components.BargRizanSortFilterButton
import com.example.ui.components.BargRizanVideoEngagementBar
import com.example.ui.theme.BetmoTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class BargRizanVideoSortTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sortArchiveVideos_supportsAllFiveModesCorrectly() {
        val v1 = BargRizanArchiveVideo(id = "v1", title = "اول", publishedAtMs = 1_000L, viewCount = 10, likesCount = 5, commentsCount = 1)
        val v2 = BargRizanArchiveVideo(id = "v2", title = "دوم", publishedAtMs = 3_000L, viewCount = 30, likesCount = 2, commentsCount = 9)
        val v3 = BargRizanArchiveVideo(id = "v3", title = "سوم", publishedAtMs = 2_000L, viewCount = 20, likesCount = 15, commentsCount = 4)
        val input = listOf(v1, v2, v3)

        assertEquals(listOf("v2", "v3", "v1"), BargRizanVideoSorter.sortArchiveVideos(input, BargRizanVideoSort.NEWEST).map { it.id })
        assertEquals(listOf("v1", "v3", "v2"), BargRizanVideoSorter.sortArchiveVideos(input, BargRizanVideoSort.OLDEST).map { it.id })
        assertEquals(listOf("v2", "v3", "v1"), BargRizanVideoSorter.sortArchiveVideos(input, BargRizanVideoSort.MOST_VIEWED).map { it.id })
        assertEquals(listOf("v3", "v1", "v2"), BargRizanVideoSorter.sortArchiveVideos(input, BargRizanVideoSort.MOST_LIKED).map { it.id })
        assertEquals(listOf("v2", "v3", "v1"), BargRizanVideoSorter.sortArchiveVideos(input, BargRizanVideoSort.MOST_COMMENTED).map { it.id })
    }

    @Test
    fun sortMediaItems_defaultsNewestFirstUsingPublishedTimestamp() {
        val items = (1..10).map { i ->
            MediaItem(id = "media_$i", title = "ویدیو $i", publishedAtMs = i * 60_000L, viewCount = (11 - i).toLong())
        }
        val newest = BargRizanVideoSorter.sortMediaItems(items, BargRizanVideoSort.NEWEST)
        assertEquals("media_10", newest.first().id)
        assertEquals("media_1", newest.last().id)

        val oldest = BargRizanVideoSorter.sortMediaItems(items, BargRizanVideoSort.OLDEST)
        assertEquals("media_1", oldest.first().id)
        assertEquals("media_10", oldest.last().id)
    }

    @Test
    fun parseIsoEpochMs_and_parseVideoPage_workOnApi24() {
        val epoch = BargRizanVideoSorter.parseIsoEpochMs("2026-12-18T10:00:00.000Z")
        assertTrue(epoch > 1_700_000_000_000L)

        val pageObj = JSONObject()
            .put("total", 2)
            .put("page", 1)
            .put("pageSize", 20)
            .put("hasMore", false)
            .put("sort", "most_viewed")
            .put(
                "items",
                JSONArray().put(
                    JSONObject()
                        .put("id", "br_1")
                        .put("videoType", "ARCHIVE")
                        .put("title", "اجرای شبانه")
                        .put("viewCount", 42)
                        .put("likesCount", 7)
                        .put("commentsCount", 3)
                        .put("likedByMe", true)
                        .put("publishedAtMs", 1_766_000_000_000L)
                )
            )
        val parsed = BargRizanVideoApiClient.parseVideoPage(pageObj)
        assertEquals(BargRizanVideoSort.MOST_VIEWED, parsed.sort)
        assertEquals(1, parsed.items.size)
        assertEquals(42L, parsed.items.first().viewCount)
        assertEquals(7, parsed.items.first().likesCount)
        assertEquals(3, parsed.items.first().commentsCount)
        assertTrue(parsed.items.first().likedByMe)
    }

    @Test
    fun filterButton_opensCompactMenuAndSelectsSortOption() {
        var selected: BargRizanVideoSort? = null
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BargRizanSortFilterButton(
                    selectedSort = BargRizanVideoSort.NEWEST,
                    onSelectSort = { selected = it }
                )
            }
        }
        composeRule.onNodeWithTag("barg_rizan_filter_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("barg_rizan_sort_option_most_viewed").assertIsDisplayed().performClick()
        assertEquals(BargRizanVideoSort.MOST_VIEWED, selected)
    }

    @Test
    fun engagementBar_displaysPersianCountsAndTriggersLike() {
        var likedClicks = 0
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BargRizanVideoEngagementBar(
                    viewCount = 128,
                    likesCount = 24,
                    commentsCount = 6,
                    likedByMe = false,
                    onToggleLike = { likedClicks++ }
                )
            }
        }
        composeRule.onNodeWithText("۱۲۸ بازدید").assertIsDisplayed()
        composeRule.onNodeWithTag("barg_video_like_button").performClick()
        assertEquals(1, likedClicks)
    }
}
