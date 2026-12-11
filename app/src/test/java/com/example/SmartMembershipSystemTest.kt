package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PortalAuthSession
import com.example.data.model.SmartAccessEngine
import com.example.data.model.SmartAccessSection
import com.example.data.model.SmartMembershipCategory
import com.example.data.model.SmartMembershipDemographics
import com.example.data.model.SmartMembershipSubmission
import com.example.data.repository.BetmoRepository
import com.example.ui.screens.SmartMembershipScreen
import com.example.ui.theme.BetmoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class SmartMembershipSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun smartAccessEngine_evaluatesEverySingleQuestionIndependentlyWithoutLeakage() {
        assertEquals(13, SmartAccessEngine.questions.size)
        assertEquals("آیا تاکنون موسیقی کار کرده‌اید؟", SmartAccessEngine.questions[0].textFa)
        assertEquals("آیا به موسیقی علاقه دارید؟", SmartAccessEngine.questions[1].textFa)
        assertEquals("آیا در موسیقی سبک خاصی را دنبال می‌کنید؟", SmartAccessEngine.questions[2].textFa)
        assertEquals("آیا به یادگیری ساز علاقه دارید؟", SmartAccessEngine.questions[3].textFa)
        assertEquals("آیا می‌ترسید یادگیری ساز را آغاز کنید؟", SmartAccessEngine.questions[4].textFa)
        assertEquals("آیا تمایل دارید به‌عنوان فعال غیرموزیسین با تشکل همکاری کنید؟", SmartAccessEngine.questions[5].textFa)
        assertEquals("لطفاً نام ساز و سبک موسیقی خود را بنویسید.", SmartAccessEngine.questions[6].textFa)
        assertEquals("آیا علاقه‌مند به شرکت در فعالیت‌های موسیقی تشکل هستید؟", SmartAccessEngine.questions[7].textFa)
        assertEquals("آیا دوست دارید در موسیقی به شهرت برسید؟", SmartAccessEngine.questions[8].textFa)
        assertEquals("آیا تمایل دارید آموزش موسیقی خود را در اینجا آغاز کنید؟", SmartAccessEngine.questions[9].textFa)
        assertEquals("آیا دوست دارید به‌عنوان نوازنده یا خواننده در تشکل فعالیت کنید؟", SmartAccessEngine.questions[10].textFa)
        assertEquals("دوست دارید اخبار هر روز فعالیت‌های تشکل را دنبال کنید؟", SmartAccessEngine.questions[11].textFa)
        assertEquals("دوست دارید با سایر نوازندگان تشکل آشنا شوید و هم‌نوازی کنید؟", SmartAccessEngine.questions[12].textFa)

        val allNo = SmartAccessEngine.booleanQuestionKeys.associateWith { false }
        assertTrue(SmartAccessEngine.evaluate(allNo).activatedSections.isEmpty())

        val expectedByQuestion: Map<String, Set<SmartAccessSection>> = mapOf(
            "q1" to setOf(SmartAccessSection.ATLAS_MEMBERSHIP),
            "q2" to setOf(SmartAccessSection.GENERAL_CLUB),
            "q3" to setOf(SmartAccessSection.SPECIALIZED_CLUB),
            "q4" to setOf(SmartAccessSection.WORKSHOPS, SmartAccessSection.BTMO_INTRO),
            "q5" to setOf(SmartAccessSection.EVENT_WINDOW),
            "q6" to setOf(
                SmartAccessSection.AMBASSADOR_PORTAL,
                SmartAccessSection.GOLDEN_ANGELS_PORTAL,
                SmartAccessSection.SUGGESTIONS
            ),
            "q8" to setOf(
                SmartAccessSection.ATLAS_MEMBERSHIP,
                SmartAccessSection.GROUP_PLAYING,
                SmartAccessSection.CONTEST,
                SmartAccessSection.FREE_THINKING_CHAIRS
            ),
            "q9" to setOf(
                SmartAccessSection.MUSIC_CLINIC,
                SmartAccessSection.ART_MUSIC,
                SmartAccessSection.KERMANSHAH_MUSIC_NIGHTS
            ),
            "q10" to setOf(SmartAccessSection.MUSIC_CLINIC, SmartAccessSection.BTMO_INTRO),
            "q11" to setOf(SmartAccessSection.GROUP_PLAYING),
            "q12" to setOf(SmartAccessSection.NEWS),
            "q13" to setOf(
                SmartAccessSection.HALL,
                SmartAccessSection.CLUBS,
                SmartAccessSection.SARAYE_NAVAZANDEGAN
            )
        )

        expectedByQuestion.forEach { (qKey, expectedSections) ->
            val singleYes = allNo + (qKey to true)
            val eval = SmartAccessEngine.evaluate(singleYes)
            assertEquals(
                "Mismatch for $qKey",
                expectedSections,
                eval.activatedSections.toSet()
            )
        }
    }

    @Test
    fun smartAccessEngine_preservesSharedPermissionsWhenOneGrantingQuestionChangesToNo() {
        // All 4 shared-permission pairs: (q1, q8)->ATLAS, (q4, q10)->BTMO, (q8, q11)->GROUP_PLAYING, (q9, q10)->MUSIC_CLINIC
        var answers: Map<String, Boolean> = mapOf(
            "q1" to true,
            "q4" to true,
            "q8" to true,
            "q9" to true,
            "q10" to true,
            "q11" to true
        )
        var eval = SmartAccessEngine.evaluate(answers)
        assertTrue(eval.hasAccess(SmartAccessSection.ATLAS_MEMBERSHIP))
        assertTrue(eval.hasAccess(SmartAccessSection.BTMO_INTRO))
        assertTrue(eval.hasAccess(SmartAccessSection.GROUP_PLAYING))
        assertTrue(eval.hasAccess(SmartAccessSection.MUSIC_CLINIC))

        // Turn Q1 from YES -> NO: ATLAS must stay active because Q8 is still YES
        SmartAccessEngine.updateAnswer(answers, "q1", false).let { (next, nextEval) ->
            answers = next
            eval = nextEval
        }
        assertTrue(eval.hasAccess(SmartAccessSection.ATLAS_MEMBERSHIP))
        assertEquals(listOf(8), eval.grantingQuestionsBySection[SmartAccessSection.ATLAS_MEMBERSHIP])

        // Turn Q8 from YES -> NO: ATLAS becomes inactive, GROUP_PLAYING stays active because Q11 is YES
        SmartAccessEngine.updateAnswer(answers, "q8", false).let { (next, nextEval) ->
            answers = next
            eval = nextEval
        }
        assertFalse(eval.hasAccess(SmartAccessSection.ATLAS_MEMBERSHIP))
        assertTrue(eval.hasAccess(SmartAccessSection.GROUP_PLAYING))
        assertEquals(listOf(11), eval.grantingQuestionsBySection[SmartAccessSection.GROUP_PLAYING])

        // Turn Q11 -> NO: GROUP_PLAYING becomes inactive
        SmartAccessEngine.updateAnswer(answers, "q11", false).let { (next, nextEval) ->
            answers = next
            eval = nextEval
        }
        assertFalse(eval.hasAccess(SmartAccessSection.GROUP_PLAYING))

        // Turn Q4 -> NO: WORKSHOPS becomes inactive, BTMO_INTRO stays active because Q10 is YES
        SmartAccessEngine.updateAnswer(answers, "q4", false).let { (next, nextEval) ->
            answers = next
            eval = nextEval
        }
        assertFalse(eval.hasAccess(SmartAccessSection.WORKSHOPS))
        assertTrue(eval.hasAccess(SmartAccessSection.BTMO_INTRO))

        // Turn Q10 -> NO: BTMO_INTRO becomes inactive, MUSIC_CLINIC stays active because Q9 is YES
        SmartAccessEngine.updateAnswer(answers, "q10", false).let { (next, nextEval) ->
            answers = next
            eval = nextEval
        }
        assertFalse(eval.hasAccess(SmartAccessSection.BTMO_INTRO))
        assertTrue(eval.hasAccess(SmartAccessSection.MUSIC_CLINIC))

        // Turn Q9 -> NO: MUSIC_CLINIC becomes inactive
        SmartAccessEngine.updateAnswer(answers, "q9", false).let { (next, nextEval) ->
            answers = next
            eval = nextEval
        }
        assertFalse(eval.hasAccess(SmartAccessSection.MUSIC_CLINIC))
        assertTrue(eval.activatedSections.isEmpty())
    }

    @Test
    fun smartMembershipDemographics_validatesAllFourCategoriesProperly() {
        val studentValid = SmartMembershipDemographics(
            firstName = "آرش",
            lastName = "کرمی",
            phone = "۰۹۱۸۱۲۳۴۵۶۷",
            age = "۱۵",
            gender = "مرد",
            schoolGrade = "نهم"
        )
        assertNull(studentValid.validateForCategory(SmartMembershipCategory.STUDENT))
        assertNotNull(studentValid.copy(schoolGrade = "").validateForCategory(SmartMembershipCategory.STUDENT))

        val universityValid = SmartMembershipDemographics(
            firstName = "سارا",
            lastName = "مرادی",
            phone = "09187654321",
            age = "22",
            gender = "زن",
            degreeLevel = "کارشناسی",
            studyMajor = "موسیقی",
            universityName = "دانشگاه رازی کرمانشاه"
        )
        assertNull(universityValid.validateForCategory(SmartMembershipCategory.UNIVERSITY))
        assertNotNull(universityValid.copy(universityName = "").validateForCategory(SmartMembershipCategory.UNIVERSITY))
        assertNotNull(universityValid.copy(studyMajor = "").validateForCategory(SmartMembershipCategory.UNIVERSITY))
        assertNotNull(universityValid.copy(degreeLevel = "").validateForCategory(SmartMembershipCategory.UNIVERSITY))

        val citizenValid = SmartMembershipDemographics(
            firstName = "رضا",
            lastName = "احمدی",
            phone = "09183334455",
            age = "34",
            gender = "مرد",
            educationLevel = "کارشناسی ارشد"
        )
        assertNull(citizenValid.validateForCategory(SmartMembershipCategory.FREE_CITIZEN))
        assertNull(citizenValid.validateForCategory(SmartMembershipCategory.EXTERNAL_MUSICIAN))
        assertNotNull(citizenValid.copy(educationLevel = "").validateForCategory(SmartMembershipCategory.FREE_CITIZEN))
        assertNotNull(citizenValid.copy(educationLevel = "").validateForCategory(SmartMembershipCategory.EXTERNAL_MUSICIAN))
        assertNotNull(citizenValid.copy(phone = "12345").validateForCategory(SmartMembershipCategory.EXTERNAL_MUSICIAN))
    }

    @Test
    fun smartMembershipPersistence_savesRestoresAndDeliversToManagementTeam() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = BetmoRepository(context)
        val userSession = PortalAuthSession(
            authenticated = false,
            userId = "user_ext_01",
            displayName = "کیوان شریفی",
            phone = "09189990011"
        )
        val submission = SmartMembershipSubmission(
            userId = userSession.userId,
            category = SmartMembershipCategory.EXTERNAL_MUSICIAN,
            demographics = SmartMembershipDemographics(
                firstName = "کیوان",
                lastName = "شریفی",
                phone = "09189990011",
                age = "29",
                gender = "مرد",
                educationLevel = "کارشناسی"
            ),
            answers = mapOf(
                "q1" to true,
                "q2" to false,
                "q3" to true,
                "q4" to false,
                "q5" to false,
                "q6" to false,
                "q8" to true,
                "q9" to true,
                "q10" to false,
                "q11" to true,
                "q12" to true,
                "q13" to true
            ),
            instrumentName = "تنبور",
            musicStyle = "مقامی"
        )

        val result = repo.submitSmartMembership(userSession, submission)
        assertTrue(result.isSuccess)
        val (updatedSession, saved) = result.getOrThrow()

        // Restored losslessly from backend profileMeta
        val restored = SmartAccessEngine.fromProfileMeta(updatedSession.profileMeta, updatedSession.userId)
        assertNotNull(restored)
        assertEquals(SmartMembershipCategory.EXTERNAL_MUSICIAN, restored!!.category)
        assertEquals("کیوان شریفی", restored.demographics.fullName)
        assertEquals("تنبور", restored.instrumentName)
        assertEquals("مقامی", restored.musicStyle)
        assertEquals(saved.activatedSections, restored.activatedSections)
        assertTrue(SmartAccessSection.SPECIALIZED_CLUB in restored.activatedSections)
        assertTrue(SmartAccessSection.SARAYE_NAVAZANDEGAN in restored.activatedSections)
        assertFalse(SmartAccessSection.GENERAL_CLUB in restored.activatedSections)

        // Management team receives complete submission record in user_requests
        val adminSession = PortalAuthSession(
            authenticated = true,
            audience = com.example.data.model.AuthAudience.ADMIN,
            userId = "admin_1",
            username = "admin",
            role = com.example.data.model.UserRole.ADMIN
        )
        val adminRequests = repo.observeRequests(adminSession).first()
        val smartReq = adminRequests.firstOrNull { it.requestType == "SMART_MEMBERSHIP" && it.phone == "09189990011" }
        assertNotNull(smartReq)
        assertTrue(smartReq!!.targetTitle.contains("تشکل نوازندگان و موزیسین‌های خارج از مجموعه"))
        assertTrue(smartReq.description.contains("تنبور"))
        assertTrue(smartReq.description.contains("مقامی"))
        assertTrue(smartReq.description.contains("باشگاه تخصصی"))
        assertTrue(smartReq.description.contains("سرای نوازندگان"))
    }

    @Test
    fun smartMembershipScreen_completesUniversityFlowAndNavigatesActivatedSections() {
        val clickedSections = mutableListOf<SmartAccessSection>()
        var latestSaved: SmartMembershipSubmission? = null

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                SmartMembershipScreen(
                    portalSession = PortalAuthSession(userId = "u_uni_1"),
                    savedSubmission = null,
                    initialCategoryKey = null,
                    onSubmitSmartMembership = { submission, onSaved ->
                        val saved = submission.copy(submittedAtText = "۱۴۰۵/۰۹/۲۰")
                        latestSaved = saved
                        onSaved(saved)
                    },
                    onOpenSection = { section -> clickedSections += section },
                    onOpenLegacyStudentQuestionnaire = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Title & all 4 categories displayed
        composeRule.onNodeWithText("پروفایل هوشمند عضویت در تشکل‌های MOK").assertIsDisplayed()
        composeRule.onNodeWithTag("smart_membership_screen").performScrollToNode(hasTestTag("smart_cat_STUDENT"))
        composeRule.onNodeWithTag("smart_cat_STUDENT").assertIsDisplayed()
        composeRule.onNodeWithTag("smart_cat_UNIVERSITY").assertIsDisplayed()
        composeRule.onNodeWithTag("smart_cat_FREE_CITIZEN").assertIsDisplayed()
        composeRule.onNodeWithTag("smart_cat_EXTERNAL_MUSICIAN").assertIsDisplayed()

        // Select University category and continue
        composeRule.onNodeWithTag("smart_cat_UNIVERSITY").performClick()
        composeRule.onNodeWithTag("smart_cat_continue_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Fill University demographic form
        composeRule.onNodeWithTag("smart_field_first_name").performScrollTo().performTextInput("مهسا")
        composeRule.onNodeWithTag("smart_field_last_name").performScrollTo().performTextInput("کریمی")
        composeRule.onNodeWithTag("smart_field_phone").performScrollTo().performTextInput("09184445566")
        composeRule.onNodeWithTag("smart_field_age").performScrollTo().performTextInput("21")
        composeRule.onNodeWithTag("smart_gender_زن").performScrollTo().performClick()
        composeRule.onNodeWithTag("smart_degree_chip_کارشناسی").performScrollTo().performClick()
        composeRule.onNodeWithTag("smart_field_study_major").performScrollTo().performTextInput("موسیقی")
        composeRule.onNodeWithTag("smart_field_university_name").performScrollTo().performTextInput("دانشگاه رازی")
        composeRule.onNodeWithTag("smart_personal_next_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Answer all 13 questions: YES on Q1, Q2, Q3, Q6, Q9, Q12, Q13; text on Q7; NO on Q4, Q5, Q8, Q10, Q11
        val yesNumbers = setOf(1, 2, 3, 6, 9, 12, 13)
        for (qNum in 1..13) {
            composeRule.onNodeWithTag("smart_question_card_$qNum").assertIsDisplayed()
            if (qNum == 7) {
                composeRule.onNodeWithTag("smart_q7_instrument_input").performScrollTo().performTextInput("پیانو")
                composeRule.onNodeWithTag("smart_q7_style_input").performScrollTo().performTextInput("کلاسیک")
            } else if (qNum in yesNumbers) {
                composeRule.onNodeWithTag("smart_q${qNum}_yes_btn").performScrollTo().performClick()
            } else {
                composeRule.onNodeWithTag("smart_q${qNum}_no_btn").performScrollTo().performClick()
            }
            val nextTag = if (qNum == 13) "smart_submit_questionnaire_btn" else "smart_question_next_btn"
            composeRule.onNodeWithTag(nextTag).performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        // Verify results page title and activated sections
        assertNotNull(latestSaved)
        assertEquals("پیانو", latestSaved!!.instrumentName)
        assertEquals("کلاسیک", latestSaved!!.musicStyle)
        composeRule.onNodeWithTag("smart_results_title").assertIsDisplayed()
        composeRule.onNodeWithText("دسترسی‌های فعال‌شده شما").assertIsDisplayed()

        // Activated cards exist and clicking «ورود به بخش» triggers exact section navigation
        composeRule.onNodeWithTag("smart_access_enter_btn_GENERAL_CLUB").performScrollTo().performClick()
        composeRule.onNodeWithTag("smart_access_enter_btn_SPECIALIZED_CLUB").performScrollTo().performClick()
        composeRule.onNodeWithTag("smart_access_enter_btn_AMBASSADOR_PORTAL").performScrollTo().performClick()
        composeRule.onNodeWithTag("smart_access_enter_btn_SARAYE_NAVAZANDEGAN").performScrollTo().performClick()
        assertEquals(
            listOf(
                SmartAccessSection.GENERAL_CLUB,
                SmartAccessSection.SPECIALIZED_CLUB,
                SmartAccessSection.AMBASSADOR_PORTAL,
                SmartAccessSection.SARAYE_NAVAZANDEGAN
            ),
            clickedSections
        )

        // Inactive sections (Q4=NO, Q5=NO, Q8=NO, Q11=NO) are NOT shown
        assertEquals(0, composeRule.onAllNodesWithTag("smart_access_card_WORKSHOPS").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("smart_access_card_EVENT_WINDOW").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("smart_access_card_GROUP_PLAYING").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("smart_access_card_CONTEST").fetchSemanticsNodes().size)
    }
}
