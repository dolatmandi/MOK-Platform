package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.AppUpdateCenterState
import com.example.data.model.AppUpdateConfig
import com.example.data.model.AppUpdateLifecycleState
import com.example.data.model.DEFAULT_MOK_UPDATE_MAIN_MESSAGE
import com.example.data.model.UpdateDraftConfig
import com.example.data.model.UpdateScreenCopy
import com.example.ui.screens.MokUpdateCenterPanel
import com.example.ui.theme.MokAdminTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MokUpdateCenterTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun defaultCopy_matchesExactRequiredPersianMessage() {
        val copy = UpdateScreenCopy()
        assertEquals(DEFAULT_MOK_UPDATE_MAIN_MESSAGE, copy.mainMessage)
        assertTrue(copy.mainMessage.contains("داریم یه سری تغییرات خوب روی برنامه انجام می‌دیم"))
    }

    @Test
    fun updateCenter_previewDoesNotTriggerLiveUpdate_andStartRequiresConfirmation() {
        var startCalled = false
        var draftSaved = false
        val state = AppUpdateCenterState(
            published = AppUpdateConfig(lifecycleState = AppUpdateLifecycleState.IDLE.key),
            draft = UpdateDraftConfig(latestVersionCode = 5, latestVersionName = "1.4"),
            lifecycleState = AppUpdateLifecycleState.IDLE,
            isServerLoaded = true
        )

        composeTestRule.setContent {
            MokAdminTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        MokUpdateCenterPanel(
                            fallbackConfig = state.published,
                            centerState = state,
                            isBusy = false,
                            onRefreshCenter = {},
                            onSaveDraft = { _, cb ->
                                draftSaved = true
                                cb(Result.success(state))
                            },
                            onPublishCenterConfig = { _, _, cb -> cb(Result.success(state)) },
                            onStartRollout = { confirmStart, _, _, _, _, cb ->
                                if (confirmStart) startCalled = true
                                cb(Result.success(state))
                            },
                            onPauseRollout = { it(Result.success(state)) },
                            onCancelRollout = { _, it -> it(Result.success(state)) },
                            onRollbackVersion = { _, _, _, it -> it(Result.success(state)) },
                            onUploadMedia = null
                        )
                    }
                }
            }
        }

        // Exact header and default telemetry message displayed
        composeTestRule.onNodeWithText("مدیریت به‌روزرسانی برنامه").assertIsDisplayed()

        // Open Live Preview -> toggle Mobile/Desktop -> close -> must NOT trigger start or draft
        composeTestRule.onNodeWithTag("open_update_preview_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("mok_update_preview_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mok_preview_desktop_chip").performClick()
        composeTestRule.onNodeWithTag("mok_preview_mobile_chip").performClick()
        composeTestRule.onNodeWithTag("mok_preview_close_button").performClick()
        assertFalse(startCalled)
        assertFalse(draftSaved)

        // Click Save Draft -> independent from start
        composeTestRule.onNodeWithTag("save_update_draft_button").performScrollTo().performClick()
        assertTrue(draftSaved)
        assertFalse(startCalled)

        // Click Start Update -> must show confirmation dialog first, NOT start immediately
        composeTestRule.onNodeWithTag("start_app_update_button").performScrollTo().performClick()
        composeTestRule.onNodeWithText("تأیید شروع به‌روزرسانی برنامه").assertIsDisplayed()
        assertFalse(startCalled)

        // Confirm start -> now triggers real rollout callback
        composeTestRule.onNodeWithTag("confirm_start_update_button").performClick()
        assertTrue(startCalled)
    }
}
