package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.model.MokEventKey
import com.example.data.model.OunBaManApplicantContext
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManCityNeedHistoryItem
import com.example.data.model.OunBaManCityNeedStatus
import com.example.data.model.OunBaManDashboardSnapshot
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManSubmittedNeedItem
import com.example.data.model.OunBaManVideoItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserRole
import com.example.data.model.SeedData
import com.example.ui.screens.AdminOunBaManCityNeedsSection
import com.example.ui.screens.OunBaManEventScreen
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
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
        firstName = "علی",
        lastName = "رضایی",
        displayName = "علی رضایی",
        username = "ali",
        phone = "09120001234",
        role = UserRole.USER
    )

    private fun guestSession() = PortalAuthSession(
        authenticated = false,
        displayName = "مهمان MOK",
        role = UserRole.GUEST
    )

    @Test
    fun ounBaManScreen_removesOldCommentsShowsNewBannerAndHidesAdminPiiFromNonAdmins() {
        val secretNeed = OunBaManSubmittedNeedItem(
            id = "sn_secret_1",
            firstName = "زهرا",
            lastName = "کریمی",
            phone = "09189998877",
            title = "نیازمندی محرمانه کاربر",
            description = "این مورد نباید برای کاربر عادی نمایش داده شود.",
            statusKey = OunBaManCityNeedStatus.NEW.key,
            createdAtMs = 1_735_000_000_000L
        )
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
            submittedNeeds = listOf(secretNeed),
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
                    isAdmin = false,
                    onNavigateToBand = {},
                    onOpenContact = {}
                )
            }
        }

        val listTag = "screen_${MokEventKey.OUN_BA_MAN.key}"
        // Old comments section and texts are completely removed
        assertTrue(composeRule.onAllNodesWithText("دیدگاه‌های مشارکت‌کنندگان", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("هنوز دیدگاهی ثبت نشده است", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("oun_ba_man_viewpoint_section").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("obm_comment_card_c1").fetchSemanticsNodes().isEmpty())

        // Old entry/shortcoming cards are removed
        assertTrue(composeRule.onAllNodesWithTag("oun_ba_man_entry_action_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("oun_ba_man_local_shortcoming_section").fetchSemanticsNodes().isEmpty())

        // New dedicated banner + button are visible
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_city_need_banner"))
        composeRule.onNodeWithText("محل قرار دادن کاستی موسیقی شهر از دید شما").assertIsDisplayed()
        composeRule.onNodeWithTag("oun_ba_man_submit_need_btn").assertIsDisplayed()

        // Non-admin must NEVER see submitted needs or applicant phone/PII
        assertTrue(composeRule.onAllNodesWithText("09189998877", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("نیازمندی محرمانه کاربر", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("obm_admin_summary_card").fetchSemanticsNodes().isEmpty())

        // Band section stays near the bottom
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_band_connection_card"))
        composeRule.onNodeWithTag("oun_ba_man_connect_band_btn").assertIsDisplayed()
    }

    @Test
    fun cityNeedDialog_guestStartsBlankRejectsFakeNameAndAllowsOptionalSolution() {
        var submittedArgs: List<String>? = null
        val listTag = "screen_${MokEventKey.OUN_BA_MAN.key}"

        composeRule.setContent {
            BetmoTheme {
                OunBaManEventScreen(
                    banner = null,
                    viewpoints = emptyList(),
                    needs = emptyList(),
                    applications = emptyList(),
                    session = guestSession(),
                    contactSettings = SeedData.defaultContactSettings,
                    onSubmitCityNeed = { f, l, p, t, d, s, cb ->
                        submittedArgs = listOf(f, l, p, t, d, s)
                        cb(true, "نیازمندی شما با موفقیت ثبت شد.")
                    },
                    onNavigateToBand = {},
                    onOpenContact = {}
                )
            }
        }

        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_submit_need_btn"))
        composeRule.onNodeWithTag("oun_ba_man_submit_need_btn").performClick()

        // Must never prefill fake placeholder name "مهمان MOK"
        assertTrue(composeRule.onAllNodesWithText("مهمان MOK", substring = false).fetchSemanticsNodes().isEmpty())

        // Reject fake placeholder name on submit
        composeRule.onNodeWithTag("obm_city_need_first_name_input").performTextInput("مهمان MOK")
        composeRule.onNodeWithTag("obm_city_need_last_name_input").performTextInput("تستی")
        composeRule.onNodeWithTag("obm_city_need_phone_input").performTextInput("09183334455")
        composeRule.onNodeWithTag("obm_city_need_title_input").performTextInput("کمبود فضای تمرین")
        composeRule.onNodeWithTag("obm_city_need_description_input").performTextInput("نیاز به پلاتو تمرین استاندارد در شهر")
        composeRule.onNodeWithTag("obm_city_need_submit_btn").performClick()
        assertEquals(null, submittedArgs)
        composeRule.onNodeWithText("لطفاً نام واقعی خود را وارد کنید.").assertIsDisplayed()

        // Replace with real name; leave proposedSolution empty (optional)
        composeRule.onNodeWithTag("obm_city_need_first_name_input").performTextClearance()
        composeRule.onNodeWithTag("obm_city_need_first_name_input").performTextInput("مریم")
        composeRule.onNodeWithTag("obm_city_need_submit_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("مریم", "تستی", "09183334455", "کمبود فضای تمرین", "نیاز به پلاتو تمرین استاندارد در شهر", ""), submittedArgs)
        composeRule.onNodeWithTag("obm_city_need_success_view").assertIsDisplayed()
    }

    @Test
    fun cityNeedDialog_prefillsRealAuthenticatedUserData() {
        var submittedArgs: List<String>? = null
        val listTag = "screen_${MokEventKey.OUN_BA_MAN.key}"

        composeRule.setContent {
            BetmoTheme {
                OunBaManEventScreen(
                    banner = null,
                    viewpoints = emptyList(),
                    needs = emptyList(),
                    applications = emptyList(),
                    session = memberSession(),
                    contactSettings = SeedData.defaultContactSettings,
                    onSubmitCityNeed = { f, l, p, t, d, s, cb ->
                        submittedArgs = listOf(f, l, p, t, d, s)
                        cb(true, "نیازمندی شما ثبت شد.")
                    },
                    onNavigateToBand = {},
                    onOpenContact = {}
                )
            }
        }

        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_submit_need_btn"))
        composeRule.onNodeWithTag("oun_ba_man_submit_need_btn").performClick()

        composeRule.onNodeWithTag("obm_city_need_title_input").performTextInput("کمبود پایه نت")
        composeRule.onNodeWithTag("obm_city_need_description_input").performTextInput("در سالن تمرین حداقل ۱۰ پایه نت لازم است.")
        composeRule.onNodeWithTag("obm_city_need_solution_input").performTextInput("تأمین ۵ پایه نت از طرف گروه ما")
        composeRule.onNodeWithTag("obm_city_need_submit_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf("علی", "رضایی", "09120001234", "کمبود پایه نت", "در سالن تمرین حداقل ۱۰ پایه نت لازم است.", "تأمین ۵ پایه نت از طرف گروه ما"),
            submittedArgs
        )
    }

    @Test
    fun adminCityNeedsSection_listsExpandsShowsRealHistoryForMemberAndNoFakeHistoryForGuest() {
        val guestNeed = OunBaManSubmittedNeedItem(
            id = "sn_guest",
            firstName = "امیر",
            lastName = "حسینی",
            phone = "09187778899",
            title = "کمبود ساز کوبه‌ای",
            description = "دسترسی محدود هنرجویان به دف استاندارد",
            statusKey = OunBaManCityNeedStatus.NEW.key,
            isGuest = true,
            createdAtMs = 1_735_100_000_000L,
            applicantContext = OunBaManApplicantContext(hasAccount = false)
        )
        val memberNeed = OunBaManSubmittedNeedItem(
            id = "sn_member",
            firstName = "سارا",
            lastName = "احمدی",
            phone = "09121112233",
            userId = "usr_1",
            title = "نیاز به استودیو ضبط محلی",
            description = "برای ضبط آثار گروه‌های بومی استودیو نیاز است.",
            proposedSolution = "آماده همکاری در صدابرداری",
            statusKey = OunBaManCityNeedStatus.REVIEWED.key,
            isGuest = false,
            createdAtMs = 1_735_000_000_000L,
            applicantContext = OunBaManApplicantContext(
                hasAccount = true,
                city = "کرمانشاه",
                primaryInstrument = "تار",
                memberships = listOf(OunBaManCityNeedHistoryItem(id = "m1", title = "باشگاه سنتی", status = "ACTIVE")),
                previousRequests = listOf(OunBaManCityNeedHistoryItem(id = "r1", title = "پیشنهاد کارگاه آموزشی", status = "NEW"))
            )
        )

        var updatedStatus: Pair<String, String>? = null

        composeRule.setContent {
            BetmoTheme {
                AdminOunBaManCityNeedsSection(
                    submittedNeeds = listOf(guestNeed, memberNeed),
                    onUpdateStatus = { needId, statusKey, _, cb ->
                        updatedStatus = needId to statusKey
                        cb(true, "ذخیره شد.")
                    }
                )
            }
        }

        // Expand member card to inspect full details, time, and real DB history
        composeRule.onNodeWithTag("admin_obm_city_need_card_sn_member").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ساعت", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("usr_1", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("باشگاه سنتی", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("پیشنهاد کارگاه آموزشی", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("آماده همکاری در صدابرداری", substring = true).assertIsDisplayed()

        // Save status/note change
        composeRule.onNodeWithTag("admin_obm_city_need_save_sn_member").performClick()
        composeRule.waitForIdle()
        assertEquals("sn_member" to OunBaManCityNeedStatus.REVIEWED.key, updatedStatus)

        // Expand guest card: must state guest with no account history
        composeRule.onNodeWithTag("admin_obm_city_need_card_sn_guest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("بدون حساب کاربری (مهمان)", substring = true).assertIsDisplayed()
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
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("obm_video_card_v_full"))
        composeRule.onNodeWithText("توضیحات کامل ویدیو همچنان نمایش داده می‌شود", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("obm_video_participate_btn_v_full").assertIsNotEnabled()
    }
}
