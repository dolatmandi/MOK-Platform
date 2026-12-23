package com.example

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.ui.components.AdaptiveScrollableForm
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.theme.MokDeepNavy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MokFormButtonsScrollTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mokSafeFormDialog_placesActionButtonsInsideScrollableBodyAndAllowsScrollAndClick() {
        var cancelClicks = 0
        var submitClicks = 0

        composeRule.setContent {
            MaterialTheme {
                MokSafeFormDialog(
                    title = "بارگذاری ویدیو",
                    headerColor = MokDeepNavy,
                    onDismiss = { cancelClicks++ },
                    dialogTestTag = "test_video_dialog",
                    bodyTestTag = "test_video_body",
                    footerInsideScroll = true,
                    footerContent = {
                        MokFormActionFooter(
                            cancelLabel = "انصراف",
                            submitLabel = "ثبت و ارسال ویدیو",
                            accentColor = MokDeepNavy,
                            isSubmitting = false,
                            onCancel = { cancelClicks++ },
                            onSubmit = { submitClicks++ },
                            cancelTestTag = "test_cancel_btn",
                            submitTestTag = "test_submit_btn"
                        )
                    }
                ) {
                    repeat(16) { idx ->
                        OutlinedTextField(
                            value = "مقدار $idx",
                            onValueChange = {},
                            label = { Text("فیلد شماره $idx") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        // Inline footer lives inside the scrollable body tag.
        composeRule.onNodeWithTag("test_video_body_inline_footer").assertExists()
        // Scrolling to the terminal action buttons must bring both cleanly into view.
        composeRule.onNodeWithTag("test_submit_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("test_cancel_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, submitClicks)
        assertEquals(1, cancelClicks)
    }

    @Test
    fun adaptiveScrollableForm_pinnedFooterMode_keepsFooterOutsideScrollBody() {
        var submitCount by mutableIntStateOf(0)
        composeRule.setContent {
            MaterialTheme {
                AdaptiveScrollableForm(
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    footerInsideScroll = false,
                    bodyTestTag = "pinned_body",
                    footerContent = {
                        MokFormActionFooter(
                            cancelLabel = "انصراف",
                            submitLabel = "تأیید",
                            accentColor = MokDeepNavy,
                            isSubmitting = false,
                            onCancel = {},
                            onSubmit = { submitCount++ },
                            cancelTestTag = "pinned_cancel",
                            submitTestTag = "pinned_submit"
                        )
                    }
                ) {
                    repeat(8) { idx ->
                        Text("آیتم $idx", modifier = Modifier.height(60.dp))
                    }
                }
            }
        }

        composeRule.waitForIdle()
        val inlineNodes = composeRule.onAllNodes(hasTestTag("pinned_body_inline_footer")).fetchSemanticsNodes()
        assertTrue("Pinned mode must not render inline footer inside scroll", inlineNodes.isEmpty())
        composeRule.onNodeWithTag("pinned_submit").assertIsDisplayed().performClick()
        assertEquals(1, submitCount)
    }
}
