package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.MokEventKey
import com.example.data.model.OunBaManAdminReply
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManDashboardSnapshot
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManVideoItem
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserRole
import com.example.data.seed.SeedData
import com.example.ui.screens.OunBaManEventScreen
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OunBaManRedesignTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun memberSession() = PortalAuthSession(
        authenticated = true,
        token = "tok_test_member",
        userId = "user_1",
        displayName = "علی رضایی",
        username = "ali",
        phone = "09120001234",
        role = UserRole.USER
    )

    @Test
    fun ounBaManScreen_removesEntryButtonAndUserShortcomingForm() {
        val snapshot = OunBaManDashboardSnapshot(
            needs = listOf(
                OunBaManNeedItem(
                    id = "n1",
                    title = "نیاز به کمانچه",
                    description = "برای گروه شهری کرمانشاه",
                    city = "کرمانشاه",
                    totalCapacity = 3,
                    registeredCount = 1,
                    campaignStatusKey = OunBaManCampaignStatus.ACTIVE.key
                )
            ),
            comments = listOf(
                OunBaManViewpoint(
                    id = "c1",
                    authorName = "سارا محمدی",
                    title = "عنوان دیدگاه تستی",
                    statement = "متن کامل دیدگاه درباره موسیقی کرمانشاه",
                    createdAtText = "۱۴۰۵/۰۹/۲۹",
                    visibility = "VISIBLE",
                    adminReply = OunBaManAdminReply(
                        text = "سپاس از همراهی شما",
                        adminName = "مدیریت پویش"
                    )
                )
            ),
            updatedAtMs = 123456L
        )

        composeRule.setContent {
            BetmoTheme {
                OunBaManEventScreen(
                    banner = null,
                    viewpoints = emptyList(),
                    needs = emptyList(),
                    applications = emptyList(),
                    session = memberSession(),
                    contactSettings = SeedData.defaultContactSettings,
                    snapshot = snapshot,
                    onNavigateToBand = {},
                    onOpenContact = {}
                )
            }
        }

        val listTag = "screen_${MokEventKey.OUN_BA_MAN.key}"
        // Unnecessary entry button is completely removed
        assertTrue(composeRule.onAllNodesWithTag("oun_ba_man_entry_action_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("oun_ba_man_enter_campaign_btn").fetchSemanticsNodes().isEmpty())
        // Participant shortcoming form is completely removed (strict separation)
        assertTrue(composeRule.onAllNodesWithTag("oun_ba_man_local_shortcoming_section").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("oun_ba_man_add_shortcoming_btn").fetchSemanticsNodes().isEmpty())

        // Author name & admin reply render in the comments section
        composeRule.onNodeWithTag(listTag).performScrollToNode(
            androidx.compose.ui.test.hasTestTag("obm_comment_card_c1")
        )
        composeRule.onNodeWithText("سارا محمدی", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("عنوان دیدگاه تستی", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("سپاس از همراهی شما", substring = true).assertIsDisplayed()

        // Band section is moved toward the bottom and still present
        composeRule.onNodeWithTag(listTag).performScrollToNode(
            androidx.compose.ui.test.hasTestTag("oun_ba_man_band_connection_card")
        )
        composeRule.onNodeWithTag("oun_ba_man_connect_band_btn").assertIsDisplayed()
    }

    @Test
    fun ounBaManVideo_whenFull_keepsContentVisibleAndDisablesParticipation() {
        val snapshot = OunBaManDashboardSnapshot(
            videos = listOf(
                OunBaManVideoItem(
                    id = "v_full",
                    title = "ویدیوی ظرفیت تکمیل شده",
                    description = "توضیحات کامل ویدیو همچنان نمایش داده می‌شود",
                    explanatoryText = "متن توضیحی زیر ویدیو",
                    videoUrl = "",
                    totalCapacity = 2,
                    registeredCount = 2,
                    effectiveTotalCapacity = 2,
                    effectiveRegisteredCount = 2,
                    statusKey = OunBaManCampaignStatus.FULL.key,
                    effectiveStatusKey = OunBaManCampaignStatus.FULL.key
                )
            ),
            updatedAtMs = 999L
        )

        composeRule.setContent {
            BetmoTheme {
                OunBaManEventScreen(
                    banner = null,
                    viewpoints = emptyList(),
                    needs = emptyList(),
                    applications = emptyList(),
                    session = memberSession(),
                    contactSettings = SeedData.defaultContactSettings,
                    snapshot = snapshot,
                    onNavigateToBand = {},
                    onOpenContact = {}
                )
            }
        }

        val listTag = "screen_${MokEventKey.OUN_BA_MAN.key}"
        composeRule.onNodeWithTag(listTag).performScrollToNode(
            androidx.compose.ui.test.hasTestTag("obm_video_card_v_full")
        )
        composeRule.onNodeWithText("توضیحات کامل ویدیو همچنان نمایش داده می‌شود", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("obm_video_participate_btn_v_full").assertIsNotEnabled()
    }
}
