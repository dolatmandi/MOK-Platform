package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.auth.AdminAuthClient
import com.example.data.model.SmartTrebleClefConfig
import com.example.data.model.TrebleClefDestination
import com.example.ui.components.SmartTrebleClefButton
import com.example.ui.components.SmartTrebleClefControlDialog
import com.example.ui.components.SmartTrebleClefNoticeDialog
import com.example.ui.theme.BetmoTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class SmartTrebleClefTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun destinations_mergeCampaignNeedsAndOunBaManIntoNineSections() {
        val titles = TrebleClefDestination.entries.map { it.titleFa }
        assertEquals(9, titles.size)
        assertEquals(
            listOf(
                "کرسی آزاداندیشی",
                "نیازمندی‌های پویش اون با من",
                "مسابقه بی‌برنده",
                "شب‌های موسیقی",
                "رویداد",
                "پنجره",
                "کارگاه‌ها",
                "برگ‌ریزان",
                "تالار"
            ),
            titles
        )
        assertFalse(titles.contains("نیازمندی‌های پویش"))
        assertFalse(titles.contains("با من"))
    }

    @Test
    fun legacyCampaignNeedsKey_mapsToMergedOunBaManDestination() {
        assertEquals(TrebleClefDestination.OUN_BA_MAN, TrebleClefDestination.fromKey("CAMPAIGN_NEEDS"))
        assertEquals(TrebleClefDestination.OUN_BA_MAN, TrebleClefDestination.fromKey("campaign_needs"))

        val legacyConfig = SmartTrebleClefConfig(
            enabled = true,
            targetKey = "CAMPAIGN_NEEDS"
        ).sanitized()
        assertEquals(TrebleClefDestination.OUN_BA_MAN.key, legacyConfig.targetKey)
        assertEquals(TrebleClefDestination.OUN_BA_MAN, legacyConfig.resolvedDestination())
    }

    @Test
    fun parsePortalConfigBundle_readsEmbeddedMirrorAndPrefersNewerTimestamp() {
        val olderDedicated = SmartTrebleClefConfig(
            enabled = false,
            targetKey = TrebleClefDestination.HALL.key,
            updatedAtEpochMs = 1000L
        ).toJson()
        val newerEmbedded = SmartTrebleClefConfig(
            enabled = true,
            targetKey = TrebleClefDestination.OUN_BA_MAN.key,
            announcementText = "فعال‌شده از آینه تنظیمات",
            updatedAtEpochMs = 2000L
        ).toJson()

        val bundleEmbeddedOnly = AdminAuthClient.parsePortalConfigBundle(
            JSONObject().put(
                "mok_btmo_showcase",
                JSONObject().put("smartTrebleClefConfig", newerEmbedded)
            )
        )
        assertEquals(true, bundleEmbeddedOnly.smartTrebleClefConfig?.enabled)
        assertEquals(TrebleClefDestination.OUN_BA_MAN.key, bundleEmbeddedOnly.smartTrebleClefConfig?.targetKey)

        val bundlePrefersNewerEmbedded = AdminAuthClient.parsePortalConfigBundle(
            JSONObject()
                .put("mok_smart_treble_clef_config", olderDedicated)
                .put("mok_btmo_showcase", JSONObject().put("smartTrebleClefConfig", newerEmbedded))
        )
        assertEquals(true, bundlePrefersNewerEmbedded.smartTrebleClefConfig?.enabled)
        assertEquals(2000L, bundlePrefersNewerEmbedded.smartTrebleClefConfig?.updatedAtEpochMs)

        val newestDedicated = SmartTrebleClefConfig(
            enabled = true,
            targetKey = TrebleClefDestination.BARG_RIZAN.key,
            updatedAtEpochMs = 3000L
        ).toJson()
        val bundlePrefersNewerDedicated = AdminAuthClient.parsePortalConfigBundle(
            JSONObject()
                .put("mok_smart_treble_clef_config", newestDedicated)
                .put("mok_btmo_showcase", JSONObject().put("smartTrebleClefConfig", newerEmbedded))
        )
        assertEquals(TrebleClefDestination.BARG_RIZAN.key, bundlePrefersNewerDedicated.smartTrebleClefConfig?.targetKey)
        assertEquals(3000L, bundlePrefersNewerDedicated.smartTrebleClefConfig?.updatedAtEpochMs)
    }

    @Test
    fun configJson_roundTripsAndSanitizesUnknownTarget() {
        val original = SmartTrebleClefConfig(
            enabled = true,
            targetKey = TrebleClefDestination.MUSIC_NIGHTS.key,
            announcementText = "اجرای ویژه امشب",
            updatedAtEpochMs = 1766000000000L,
            updatedBy = "مدیر کل"
        )
        val decoded = SmartTrebleClefConfig.fromJson(original.toJson())
        assertEquals(original, decoded)
        assertEquals(TrebleClefDestination.MUSIC_NIGHTS, decoded?.resolvedDestination())

        val invalidTarget = SmartTrebleClefConfig(
            enabled = true,
            targetKey = "NON_EXISTENT_ROUTE"
        ).sanitized()
        assertEquals("", invalidTarget.targetKey)
        assertNull(invalidTarget.resolvedDestination())
    }

    @Test
    fun inactiveButton_hiddenForPublicUsers_visibleDimmedForManagement() {
        val inactiveConfig = SmartTrebleClefConfig(enabled = false)

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SmartTrebleClefButton(
                    config = inactiveConfig,
                    canManage = false,
                    reduceMotion = true,
                    onClick = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("smart_treble_clef_button").fetchSemanticsNodes().size)

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SmartTrebleClefButton(
                    config = inactiveConfig,
                    canManage = true,
                    reduceMotion = true,
                    onClick = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("smart_treble_clef_button").assertIsDisplayed()
        composeRule.onNodeWithTag("smart_treble_clef_inactive_badge").assertIsDisplayed()
    }

    @Test
    fun activeButton_visibleForPublicUsersWithoutInactiveBadge() {
        val activeConfig = SmartTrebleClefConfig(
            enabled = true,
            targetKey = TrebleClefDestination.BARG_RIZAN.key
        )
        var clicked = false

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SmartTrebleClefButton(
                    config = activeConfig,
                    canManage = false,
                    reduceMotion = true,
                    onClick = { clicked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("smart_treble_clef_button").assertIsDisplayed().performClick()
        assertTrue(clicked)
        assertEquals(0, composeRule.onAllNodesWithTag("smart_treble_clef_inactive_badge").fetchSemanticsNodes().size)
    }

    @Test
    fun controlDialog_allowsTogglingAndSelectingTarget() {
        var savedEnabled = false
        var savedTarget = ""
        var savedNote = ""

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SmartTrebleClefControlDialog(
                    config = SmartTrebleClefConfig(enabled = false, targetKey = ""),
                    onDismiss = {},
                    onSave = { enabled, targetKey, note ->
                        savedEnabled = enabled
                        savedTarget = targetKey
                        savedNote = note
                    },
                    onOpenDestination = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("treble_clef_enable_switch").performClick()
        composeRule.onNodeWithTag("treble_clef_target_HALL").performScrollTo().performClick()
        composeRule.onNodeWithTag("treble_clef_save_btn").performClick()
        assertTrue(savedEnabled)
        assertEquals(TrebleClefDestination.HALL.key, savedTarget)
        assertFalse(savedNote.isNotEmpty())
    }

    @Test
    fun noticeDialog_displaysSafelyWhenTargetIsUnset() {
        var dismissed = false
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SmartTrebleClefNoticeDialog(
                    announcementText = "",
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("smart_treble_clef_notice_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("treble_clef_notice_ok_btn").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun controlDialog_showsInlineErrorMessageWhenSaveFails() {
        val sampleError = "عدم اتصال به سرور برای فعال‌سازی کلید سل"
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SmartTrebleClefControlDialog(
                    config = SmartTrebleClefConfig(enabled = false, targetKey = ""),
                    errorMessage = sampleError,
                    onDismiss = {},
                    onSave = { _, _, _ -> },
                    onOpenDestination = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("treble_clef_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText(sampleError).assertIsDisplayed()
    }
}
