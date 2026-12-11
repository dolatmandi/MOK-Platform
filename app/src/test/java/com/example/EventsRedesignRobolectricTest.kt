package com.example

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AuthAudience
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventParticipationRole
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.EventsRedesignSeedData
import com.example.data.model.MokEventKey
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.repository.BtmoCommunityRepository
import com.example.ui.screens.AdminEventsSubView
import com.example.ui.screens.FreeThinkingDebateEventScreen
import com.example.ui.screens.MusicNightsEventScreen
import com.example.ui.screens.NoWinnerContestScreen
import com.example.ui.screens.OrgMusicEventsScreen
import com.example.ui.screens.OunBaManEventScreen
import com.example.ui.screens.PanjerehEventScreen
import com.example.ui.screens.ProgramsScreen
import com.example.ui.screens.adminEventsModuleSection
import com.example.ui.theme.BetmoTheme
import com.example.util.JalaliCalendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EventsRedesignRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun testAdminSession(): PortalAuthSession = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        userId = "owner_1",
        username = "owner",
        displayName = "مدیر کل تشکل",
        role = UserRole.OWNER,
        roleLabel = UserRole.OWNER.persianLabel,
        position = UserPosition.SPECIALIZED
    )

    private fun testMemberSession(): PortalAuthSession = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.USER,
        userId = "member_99",
        username = "navazande",
        displayName = "کیوان مرادی",
        phone = "09181234567",
        role = UserRole.USER,
        roleLabel = UserRole.USER.persianLabel,
        position = UserPosition.SPECIALIZED
    )

    @Test
    fun programsScreenEventsHub_showsAllSixEventsWithExactTitlesAndZeroOunTypo() {
        val opened = mutableListOf<MokEventKey>()

        composeRule.setContent {
            BetmoTheme {
                ProgramsScreen(
                    events = SeedData.defaultEvents,
                    workshops = SeedData.defaultWorkshops,
                    campaigns = emptyList(),
                    pages = emptyList(),
                    contactSettings = SeedData.defaultContactSettings,
                    currentUserName = "مهمان MOK",
                    isEditor = false,
                    onOpenCampaign = {},
                    onOpenInAppUrl = { _, _ -> },
                    onSubmitRequest = { _, _, _, _, _ -> },
                    onOpenContact = {},
                    onOpenAdmin = {},
                    onOpenSixEvent = { opened.add(it) }
                )
            }
        }
        composeRule.waitForIdle()

        // Ensure mandatory "اون با من" spelling is preserved and "آن با من" never appears
        assertEquals(0, composeRule.onAllNodesWithText("آن با من", substring = true).fetchSemanticsNodes().size)

        // Unrequested ORG_MUSIC_EVENTS banner must be absent from the hub
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("hub_event_card_${MokEventKey.ORG_MUSIC_EVENTS.key}")
                .fetchSemanticsNodes().size
        )

        MokEventKey.entries.filter { it != MokEventKey.ORG_MUSIC_EVENTS }.forEach { key ->
            composeRule.onNodeWithTag("programs_list")
                .performScrollToNode(hasTestTag("hub_event_card_${key.key}"))
            composeRule.onNodeWithTag("hub_event_card_${key.key}").assertIsDisplayed()
            composeRule.onNodeWithTag("programs_list")
                .performScrollToNode(hasText(key.titleFa))
            composeRule.onNodeWithText(key.titleFa).assertIsDisplayed()
        }

        composeRule.onNodeWithTag("programs_list")
            .performScrollToNode(hasTestTag("hub_event_card_${MokEventKey.PANJEREH.key}"))
        composeRule.onNodeWithTag("hub_event_card_${MokEventKey.PANJEREH.key}").performClick()
        assertEquals(listOf(MokEventKey.PANJEREH), opened)
    }

    @Test
    fun orgMusicEventsScreen_showsExactCopyAndSubmitsAllThreeRoles() {
        val submittedApps = mutableStateListOf<EventRegistrationApplication>()
        val listTag = "screen_${MokEventKey.ORG_MUSIC_EVENTS.key}"

        composeRule.setContent {
            BetmoTheme {
                OrgMusicEventsScreen(
                    banner = EventsRedesignSeedData.defaultBannerConfigs.first { it.eventKey == MokEventKey.ORG_MUSIC_EVENTS.key },
                    applications = submittedApps,
                    session = testMemberSession(),
                    contactSettings = SeedData.defaultContactSettings,
                    onSubmitApplication = { app, onDone ->
                        submittedApps.add(app.copy(id = "app_${submittedApps.size + 1}"))
                        onDone()
                    },
                    onOpenContact = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(MokEventKey.ORG_MUSIC_EVENTS.defaultDescriptionFa, substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasText("بخش اول: نوازندگان و گروه‌های اجرایی"))
        composeRule.onNodeWithText("بخش اول: نوازندگان و گروه‌های اجرایی").assertIsDisplayed()
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasText("بخش دوم: تماشاگران علاقه‌مند"))
        composeRule.onNodeWithText("بخش دوم: تماشاگران علاقه‌مند").assertIsDisplayed()

        // 1) Musician role card
        composeRule.onNodeWithTag(listTag)
            .performScrollToNode(hasTestTag("org_music_role_card_${EventParticipationRole.MUSICIAN.key}"))
        composeRule.onNodeWithTag("org_music_role_btn_${EventParticipationRole.MUSICIAN.key}").performClick()
        composeRule.onNodeWithTag("six_event_reg_instrument_input").performTextInput("تار و سه‌تار")
        composeRule.onNodeWithTag("six_event_reg_submit_btn").performClick()

        // 2) Ensemble role card
        composeRule.onNodeWithTag(listTag)
            .performScrollToNode(hasTestTag("org_music_role_card_${EventParticipationRole.ENSEMBLE.key}"))
        composeRule.onNodeWithTag("org_music_role_btn_${EventParticipationRole.ENSEMBLE.key}").performClick()
        composeRule.onNodeWithTag("six_event_reg_ensemble_name_input").performTextInput("گروه نواهای زاگرس")
        composeRule.onNodeWithTag("six_event_reg_submit_btn").performClick()

        // 3) Interested Spectator role card
        composeRule.onNodeWithTag(listTag)
            .performScrollToNode(hasTestTag("org_music_role_card_${EventParticipationRole.INTERESTED_SPECTATOR.key}"))
        composeRule.onNodeWithTag("org_music_role_btn_${EventParticipationRole.INTERESTED_SPECTATOR.key}").performClick()
        composeRule.onNodeWithTag("six_event_reg_submit_btn").performClick()

        assertEquals(3, submittedApps.size)
        assertEquals(EventParticipationRole.MUSICIAN.key, submittedApps[0].participationRoleKey)
        assertEquals(EventParticipationRole.ENSEMBLE.key, submittedApps[1].participationRoleKey)
        assertEquals("گروه نواهای زاگرس", submittedApps[1].ensembleName)
        assertEquals(EventParticipationRole.INTERESTED_SPECTATOR.key, submittedApps[2].participationRoleKey)
    }

    @Test
    fun freeThinkingDebateScreen_rendersFourSeparateButtonsTeamsViewpointAndWinner() {
        val participants = mutableStateListOf<DebateParticipantRecord>()
        var topic by mutableStateOf(EventsRedesignSeedData.defaultDebateTopic)
        var currentVote by mutableStateOf<String?>(null)
        var agreeVotes by mutableStateOf(0)
        var disagreeVotes by mutableStateOf(0)
        val listTag = "screen_${MokEventKey.FREE_THINKING_CHAIRS.key}"

        composeRule.setContent {
            BetmoTheme {
                FreeThinkingDebateEventScreen(
                    banner = null,
                    topicConfig = topic,
                    participants = participants,
                    applications = emptyList(),
                    session = testMemberSession(),
                    contactSettings = SeedData.defaultContactSettings,
                    currentPollVote = currentVote,
                    pollAgreeCount = agreeVotes,
                    pollDisagreeCount = disagreeVotes,
                    onVotePoll = { voteAgree ->
                        val next = if (voteAgree) "AGREE" else "DISAGREE"
                        if (currentVote != next) {
                            if (currentVote == "AGREE" && agreeVotes > 0) agreeVotes--
                            if (currentVote == "DISAGREE" && disagreeVotes > 0) disagreeVotes--
                            if (voteAgree) agreeVotes++ else disagreeVotes++
                            currentVote = next
                        }
                    },
                    onSubmitDebateParticipation = { chairId, fullName, phone, side, kind, subRole, statement, onDone ->
                        participants.add(
                            DebateParticipantRecord(
                                id = "dp_${participants.size + 1}",
                                chairId = chairId,
                                fullName = fullName,
                                phone = phone,
                                side = side,
                                participationKind = kind,
                                debaterSubRole = subRole,
                                teamName = if (side == "AGREE") "تیم موافق" else "تیم مخالف",
                                statement = statement
                            )
                        )
                        onDone()
                    },
                    onOpenLegacyChairs = {},
                    onOpenContact = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Exact description preserved while unapproved «محل قرارگیری دیدگاه» card is removed
        composeRule.onNodeWithText(MokEventKey.FREE_THINKING_CHAIRS.defaultDescriptionFa, substring = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("debate_viewpoint_section").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("محل قرارگیری دیدگاه").fetchSemanticsNodes().size)

        // Two strict poll buttons («رای موافق», «رای مخالف») + two debater registration buttons
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("debate_btn_VOTE_AGREE"))
        composeRule.onNodeWithTag("debate_btn_VOTE_AGREE").assertIsDisplayed()
        composeRule.onNodeWithText("رای موافق").assertIsDisplayed()
        composeRule.onNodeWithText("رای مخالف").assertIsDisplayed()
        composeRule.onNodeWithText("درخواست شرکت به عنوان مناظره کننده موافق").assertIsDisplayed()
        composeRule.onNodeWithText("درخواست شرکت به عنوان مناظره کننده مخالف").assertIsDisplayed()

        // Clicking «رای موافق» increments poll count directly without opening registration modal
        composeRule.onNodeWithTag("debate_btn_VOTE_AGREE").performClick()
        assertEquals("AGREE", currentVote)
        assertEquals(1, agreeVotes)
        assertEquals(0, composeRule.onAllNodesWithTag("debate_modal_submit_btn").fetchSemanticsNodes().size)

        // Switching to «رای مخالف» decrements agree and increments disagree
        composeRule.onNodeWithTag("debate_btn_VOTE_DISAGREE").performClick()
        assertEquals("DISAGREE", currentVote)
        assertEquals(0, agreeVotes)
        assertEquals(1, disagreeVotes)

        // Submit as debater (محقق) on OPPOSE side
        composeRule.onNodeWithTag("debate_btn_DEBATER_OPPOSE").performClick()
        composeRule.onNodeWithTag("debate_subrole_researcher").performClick()
        composeRule.onNodeWithTag("debate_modal_statement_input").performTextInput("پیشنهاد کارگروه نظارت تخصصی")
        composeRule.onNodeWithTag("debate_modal_submit_btn").performClick()

        assertEquals(1, participants.size)
        assertEquals("RESEARCHER", participants[0].debaterSubRole)
        assertEquals("OPPOSE", participants[0].side)

        // Declare winner and confirm completion banner appears
        topic = topic.copy(
            winnerSide = "AGREE",
            status = "COMPLETED",
            finalResultText = "با رأی هیئت داوران، تیم موافق برنده مناظره اعلام شد."
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("debate_winner_banner"))
        composeRule.onNodeWithTag("debate_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithText("برنده مناظره:", substring = true).assertIsDisplayed()
    }

    @Test
    fun ounBaManScreen_preservesExactSpellingConnectsToBandAndCommitsNeed() {
        var navigatedToBand = false
        val needs = mutableStateListOf<OunBaManNeedItem>().apply {
            addAll(EventsRedesignSeedData.defaultOunBaManNeeds)
        }
        val viewpoints = mutableStateListOf<OunBaManViewpoint>().apply {
            addAll(EventsRedesignSeedData.defaultOunBaManViewpoints)
        }
        val listTag = "screen_${MokEventKey.OUN_BA_MAN.key}"

        composeRule.setContent {
            BetmoTheme {
                OunBaManEventScreen(
                    banner = null,
                    viewpoints = viewpoints,
                    needs = needs,
                    applications = emptyList(),
                    session = testMemberSession(),
                    contactSettings = SeedData.defaultContactSettings,
                    onSubmitViewpoint = { authorName, authorPhone, title, statement, onDone ->
                        viewpoints.add(
                            OunBaManViewpoint(
                                id = "vp_${viewpoints.size + 1}",
                                authorName = authorName,
                                authorPhone = authorPhone,
                                title = title,
                                statement = statement
                            )
                        )
                        onDone()
                    },
                    onSubmitLocalShortcoming = { authorName, _, title, description, requiredSkills, isBandRequirement, onDone ->
                        needs.add(
                            0,
                            OunBaManNeedItem(
                                id = "user_need_${needs.size + 1}",
                                title = title,
                                description = description,
                                requiredSkills = requiredSkills.ifBlank { "همکاری داوطلبانه" },
                                participationRequirements = "ثبت‌شده از دید کاربر: $authorName",
                                isBandRequirement = isBandRequirement,
                                statusKey = OunBaManNeedStatus.OPEN.key
                            )
                        )
                        onDone()
                    },
                    onAcceptResponsibility = { needId, fullName, phone, skillOrPlan, _, onDone ->
                        val idx = needs.indexOfFirst { it.id == needId }
                        if (idx >= 0) {
                            needs[idx] = needs[idx].copy(
                                responsibleName = fullName,
                                responsiblePhone = phone,
                                statusKey = OunBaManNeedStatus.ACCEPTED.key,
                                adminNotes = skillOrPlan
                            )
                        }
                        onDone()
                    },
                    onNavigateToBand = { navigatedToBand = true },
                    onOpenContact = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Must NEVER contain "آن با من"
        assertEquals(0, composeRule.onAllNodesWithText("آن با من", substring = true).fetchSemanticsNodes().size)

        // Entry icon button
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_enter_campaign_btn"))
        composeRule.onNodeWithText("ورود به پویش اون با من").assertIsDisplayed()

        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_band_connection_card"))
        composeRule.onNodeWithTag("oun_ba_man_connect_band_btn").assertIsDisplayed()
        composeRule.onNodeWithText("اتصال به گروه‌نوازی").assertIsDisplayed()
        composeRule.onNodeWithTag("oun_ba_man_connect_band_btn").performClick()
        assertTrue(navigatedToBand)

        // Initially no fabricated needs are shown
        assertEquals(0, needs.size)
        assertEquals(0, viewpoints.size)

        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_viewpoint_section"))
        composeRule.onNodeWithText("دیدگاه‌های مشارکت‌کنندگان").assertIsDisplayed()

        // Add viewpoint
        composeRule.onNodeWithTag("oun_ba_man_add_viewpoint_btn").performClick()
        composeRule.onNodeWithTag("obm_vp_title_input").performTextInput("کمبود پلاتو تمرین استاندارد")
        composeRule.onNodeWithTag("obm_vp_statement_input").performTextInput("نیاز به سالن تمرین آکوستیک برای گروه‌های شهر کرمانشاه")
        composeRule.onNodeWithTag("obm_vp_submit_btn").performClick()
        assertEquals(EventsRedesignSeedData.defaultOunBaManViewpoints.size + 1, viewpoints.size)

        // User submits a perceived city music shortcoming in «محل قرار دادن کاستی موسیقی شهر از دید شما»
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_local_shortcoming_section"))
        composeRule.onNodeWithText("محل قرار دادن کاستی موسیقی شهر از دید شما").assertIsDisplayed()
        composeRule.onNodeWithTag("oun_ba_man_add_shortcoming_btn").performClick()
        composeRule.onNodeWithTag("obm_shortcoming_title_input").performTextInput("نیاز به پایه نت استاندارد برای آنسامبل‌ها")
        composeRule.onNodeWithTag("obm_shortcoming_desc_input").performTextInput("در سالن تمرین مرکزی حداقل ۱۰ پایه نت و چراغ پایه نیاز است.")
        composeRule.onNodeWithTag("obm_shortcoming_band_checkbox").performClick()
        composeRule.onNodeWithTag("obm_shortcoming_submit_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(EventsRedesignSeedData.defaultOunBaManNeeds.size + 1, needs.size)

        // Click "اون با من" on the newly submitted local shortcoming and accept responsibility
        val submittedNeed = needs.first()
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("oun_ba_man_need_card_${submittedNeed.id}"))
        composeRule.onNodeWithTag("oun_ba_man_accept_btn_${submittedNeed.id}").performClick()
        composeRule.onNodeWithTag("six_event_reg_instrument_input").performTextInput("تأمین ۱۲ عدد پایه نت فلزی")
        composeRule.onNodeWithTag("six_event_reg_submit_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(OunBaManNeedStatus.ACCEPTED.key, needs.first().statusKey)
    }

    @Test
    fun panjerehScreen_startsWithZeroFictionalDatesUpdatesWithAdminDateAndHasSuspendRole() {
        var entries by mutableStateOf<List<EventCalendarEntry>>(emptyList())
        val submitted = mutableListOf<EventRegistrationApplication>()
        val listTag = "screen_${MokEventKey.PANJEREH.key}"

        composeRule.setContent {
            BetmoTheme {
                PanjerehEventScreen(
                    banner = null,
                    calendarEntries = entries,
                    applications = emptyList(),
                    session = testMemberSession(),
                    contactSettings = SeedData.defaultContactSettings,
                    onSubmitApplication = { app, onDone ->
                        submitted.add(app)
                        onDone()
                    },
                    onOpenContact = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Exact Panjereh description & zero fictional dates initially
        composeRule.onNodeWithText(MokEventKey.PANJEREH.defaultDescriptionFa, substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(listTag)
            .performScrollToNode(hasTestTag("jalali_calendar_card_${MokEventKey.PANJEREH.key}"))
        composeRule.onNodeWithText("تقویم برنامه").assertIsDisplayed()
        composeRule.onNodeWithText("مدیریت موک", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("panjereh_btn_SUSPEND"))
        composeRule.onNodeWithTag("cal_empty_notice_${MokEventKey.PANJEREH.key}").assertIsDisplayed()

        composeRule.onNodeWithTag("panjereh_btn_SUSPEND").assertIsDisplayed()
        composeRule.onNodeWithText("درخواست شرکت به عنوان اجراکننده").assertIsDisplayed()
        composeRule.onNodeWithText("درخواست شرکت به عنوان تماشاگر").assertIsDisplayed()
        composeRule.onNodeWithText("درخواست شرکت به عنوان ساسپند").assertIsDisplayed()

        // Admin adds a Jalali date for Panjereh
        val today = JalaliCalendar.epochMsToJalaliParts(System.currentTimeMillis())
        entries = listOf(
            EventCalendarEntry(
                id = "panjereh_cal_1",
                eventKey = MokEventKey.PANJEREH.key,
                jalaliYear = today.year,
                jalaliMonth = today.month,
                jalaliDay = 15,
                title = "اجرای آزاد پنجره اول",
                timeText = "۱۹:۳۰",
                location = "تالار حافظ کرمانشاه"
            )
        )
        composeRule.waitForIdle()

        // Empty notice disappears and admin date entry appears
        composeRule.onNodeWithTag(listTag)
            .performScrollToNode(hasTestTag("jalali_calendar_card_${MokEventKey.PANJEREH.key}"))
        composeRule.onAllNodesWithTag("cal_empty_notice_${MokEventKey.PANJEREH.key}").assertCountEquals(0)
        composeRule.onNodeWithTag("cal_entry_card_panjereh_cal_1").assertIsDisplayed()

        // Select the added day and register as ساسپند
        composeRule.onNodeWithTag("cal_day_${MokEventKey.PANJEREH.key}_${today.year}_${today.month}_15")
            .performClick()
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag("panjereh_btn_SUSPEND"))
        composeRule.onNodeWithTag("panjereh_btn_SUSPEND").performClick()
        composeRule.onNodeWithTag("six_event_reg_instrument_input").performTextInput("نورپردازی و هماهنگی صحنه")
        composeRule.onNodeWithTag("six_event_reg_submit_btn").performClick()

        assertEquals(1, submitted.size)
        assertEquals(EventParticipationRole.SUSPEND.key, submitted.first().participationRoleKey)
        assertTrue(submitted.first().selectedDateLabel.contains("۱۴") || submitted.first().selectedDateLabel.contains(today.year.toString()))
    }

    @Test
    fun noWinnerAndMusicNightsScreens_displayJalaliCalendarsAndSubmitRoles() {
        val submitted = mutableListOf<EventRegistrationApplication>()
        var showMusicNights by mutableStateOf(false)

        composeRule.setContent {
            BetmoTheme {
                if (!showMusicNights) {
                    NoWinnerContestScreen(
                        banner = null,
                        calendarEntries = EventsRedesignSeedData.defaultCalendarEntries,
                        applications = emptyList(),
                        session = testMemberSession(),
                        contactSettings = SeedData.defaultContactSettings,
                        onSubmitApplication = { app, onDone -> submitted.add(app); onDone() },
                        onOpenContact = {}
                    )
                } else {
                    MusicNightsEventScreen(
                        banner = null,
                        calendarEntries = EventsRedesignSeedData.defaultCalendarEntries,
                        linkedKermanshahEvent = SeedData.defaultEvents.firstOrNull { it.id == "event_kermanshah_nights" },
                        eventTimers = SeedData.defaultEventCountdownTimers,
                        applications = emptyList(),
                        session = testMemberSession(),
                        contactSettings = SeedData.defaultContactSettings,
                        onSubmitApplication = { app, onDone -> submitted.add(app); onDone() },
                        onOpenInAppUrl = { _, _ -> },
                        onOpenContact = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val noWinnerListTag = "screen_${MokEventKey.NO_WINNER_CONTEST.key}"
        composeRule.onNodeWithTag(noWinnerListTag)
            .performScrollToNode(hasTestTag("no_winner_banner_calendar_heading"))
        composeRule.onNodeWithText("بنر تبلیغ و تقویم برنامه").assertIsDisplayed()
        composeRule.onNodeWithTag(noWinnerListTag)
            .performScrollToNode(hasTestTag("no_winner_info_card"))
        composeRule.onNodeWithTag("no_winner_info_card").assertIsDisplayed()
        composeRule.onNodeWithText(MokEventKey.NO_WINNER_CONTEST.defaultDescriptionFa, substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("jalali_calendar_card_${MokEventKey.NO_WINNER_CONTEST.key}").assertIsDisplayed()
        composeRule.onNodeWithTag(noWinnerListTag).performScrollToNode(hasTestTag("no_winner_btn_PERFORMER"))
        composeRule.onNodeWithText("درخواست شرکت به عنوان اجراکننده").assertIsDisplayed()
        composeRule.onNodeWithText("درخواست شرکت به عنوان تماشاگر").assertIsDisplayed()
        composeRule.onNodeWithTag("no_winner_btn_PERFORMER").performClick()
        composeRule.onNodeWithTag("six_event_reg_submit_btn").performClick()

        showMusicNights = true
        composeRule.waitForIdle()

        val musicNightsListTag = "screen_${MokEventKey.MUSIC_NIGHTS.key}"
        composeRule.onNodeWithText(MokEventKey.MUSIC_NIGHTS.defaultDescriptionFa, substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(musicNightsListTag).performScrollToNode(hasTestTag("music_nights_linked_event_card"))
        composeRule.onNodeWithTag("music_nights_linked_event_card").assertIsDisplayed()
        composeRule.onNodeWithTag(musicNightsListTag)
            .performScrollToNode(hasTestTag("music_nights_banner_calendar_heading"))
        composeRule.onNodeWithText("بنر تبلیغ و تقویم برنامه").assertIsDisplayed()
        composeRule.onNodeWithTag(musicNightsListTag)
            .performScrollToNode(hasTestTag("jalali_calendar_card_${MokEventKey.MUSIC_NIGHTS.key}"))
        composeRule.onNodeWithTag("jalali_calendar_card_${MokEventKey.MUSIC_NIGHTS.key}").assertIsDisplayed()
        composeRule.onNodeWithTag(musicNightsListTag).performScrollToNode(hasTestTag("music_nights_btn_SPECTATOR"))
        composeRule.onNodeWithText("تیم موک", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("music_nights_btn_SPECTATOR").performClick()
        composeRule.onNodeWithTag("six_event_reg_submit_btn").performClick()

        assertEquals(2, submitted.size)
        assertEquals(MokEventKey.NO_WINNER_CONTEST.key, submitted[0].eventKey)
        assertEquals(EventParticipationRole.PERFORMER.key, submitted[0].participationRoleKey)
        assertEquals(MokEventKey.MUSIC_NIGHTS.key, submitted[1].eventKey)
        assertEquals(EventParticipationRole.SPECTATOR.key, submitted[1].participationRoleKey)
    }

    @Test
    fun adminEventsApplicationsSubView_allowsStatusTransitionsAcrossAllFourStatuses() {
        val apps = mutableStateListOf(
            EventRegistrationApplication(
                id = "app_test_1",
                eventKey = MokEventKey.PANJEREH.key,
                eventTitle = MokEventKey.PANJEREH.titleFa,
                participationRoleKey = EventParticipationRole.SUSPEND.key,
                participationRoleLabel = EventParticipationRole.SUSPEND.actionLabelFa,
                applicantName = "سهراب شریفی",
                phone = "09185554433",
                statusKey = EventApplicationStatus.PENDING.key
            )
        )

        composeRule.setContent {
            BetmoTheme {
                LazyColumn(modifier = Modifier.testTag("admin_apps_test_list")) {
                    adminEventsModuleSection(
                        portalSession = testAdminSession(),
                        activeSubView = AdminEventsSubView.APPLICATIONS,
                        onSelectSubView = {},
                        events = emptyList(),
                        workshops = emptyList(),
                        timers = emptyList(),
                        eventCategories = SeedData.defaultEventCategories,
                        organizations = emptyList(),
                        homeConfig = SeedData.defaultHomeEventsDisplayConfig,
                        auditLogs = emptyList(),
                        searchQuery = "",
                        onSearchQueryChange = {},
                        selectedCategoryFilter = "ALL",
                        onCategoryFilterChange = {},
                        selectedTimeFilter = "ALL",
                        onTimeFilterChange = {},
                        selectedStatusFilter = "ALL",
                        onStatusFilterChange = {},
                        onOpenCreateEvent = {},
                        onEditEvent = {},
                        onCloneEvent = {},
                        onUpdateEventStatus = { _, _ -> },
                        onReorderEvents = {},
                        onDeleteEvent = {},
                        onOpenCreateWorkshop = {},
                        onEditWorkshop = {},
                        onDeleteWorkshop = {},
                        onOpenCreateTimer = {},
                        onEditTimer = {},
                        onSaveTimer = {},
                        onDeleteTimer = {},
                        onUpdateEventPoster = { _, _ -> },
                        onUploadEventPosterBytes = { _, _, _, _, _, _ -> },
                        onSaveEvent = {},
                        onSaveHomeConfig = {},
                        onSaveCategory = {},
                        onToggleCategoryActive = { _, _ -> },
                        onRefreshAuditLogs = {},
                        eventRegistrations = apps,
                        onUpdateEventRegistrationStatus = { id, newStatus, _ ->
                            val idx = apps.indexOfFirst { it.id == id }
                            if (idx >= 0) apps[idx] = apps[idx].copy(statusKey = newStatus)
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_apps_test_list").performScrollToNode(hasTestTag("admin_app_card_app_test_1"))
        EventApplicationStatus.entries.forEach { st ->
            composeRule.onNodeWithTag("admin_app_status_app_test_1_${st.key}").performClick()
            assertEquals(st.key, apps.first().statusKey)
        }
    }

    @Test
    fun repositoryRbac_blocksNonAdminMutationsAndPersistsPanjerehCalendarAndWinner() = runBlocking {
        val repo = BtmoCommunityRepository(db = null)
        val member = testMemberSession()
        val owner = testAdminSession()

        // Panjereh starts with zero default calendar entries
        assertEquals(0, repo.observeEventCalendarEntries(true).first().count { it.eventKey == MokEventKey.PANJEREH.key })

        // Non-admin blocked from adding calendar entry or declaring debate winner
        val memberCalResult = repo.saveEventCalendarEntry(
            member,
            EventCalendarEntry(eventKey = MokEventKey.PANJEREH.key, jalaliYear = 1405, jalaliMonth = 4, jalaliDay = 10, title = "غیرمجاز")
        )
        assertTrue(memberCalResult.isFailure)

        val memberWinnerResult = repo.declareDebateWinner(member, "AGREE", "غیرمجاز")
        assertTrue(memberWinnerResult.isFailure)

        // Owner allowed to add Panjereh calendar entry and declare winner
        val ownerCalResult = repo.saveEventCalendarEntry(
            owner,
            EventCalendarEntry(
                id = "repo_panjereh_1",
                eventKey = MokEventKey.PANJEREH.key,
                jalaliYear = 1405,
                jalaliMonth = 4,
                jalaliDay = 12,
                title = "اجرای آزمایشی پنجره"
            )
        )
        assertTrue(ownerCalResult.isSuccess)
        assertEquals(1, repo.observeEventCalendarEntries(true).first().count { it.eventKey == MokEventKey.PANJEREH.key })

        val winnerResult = repo.declareDebateWinner(owner, "OPPOSE", "رأی نهایی داوران با تیم مخالف")
        assertTrue(winnerResult.isSuccess)
        val updatedTopic = repo.observeDebateTopicConfig().first()
        assertEquals("COMPLETED", updatedTopic.status)
        assertEquals("OPPOSE", updatedTopic.winnerSide)

        // Oun Ba Man starts with zero fabricated default needs
        assertEquals(0, repo.observeOunBaManNeeds(true).first().size)

        // Member submits a perceived Kermanshah music shortcoming in Oun Ba Man
        val localShortcomingRes = repo.submitOunBaManLocalShortcoming(
            session = member,
            authorName = member.displayName,
            authorPhone = member.phone,
            title = "کاستی نورپردازی صحنه تمرین",
            description = "پلاتوهای تمرینی نیاز به نور استاندارد و سیستم مانیتورینگ دارند.",
            requiredSkills = "تجهیزات صحنه",
            isBandRequirement = true
        )
        assertTrue(localShortcomingRes.isSuccess)
        val allNeeds = repo.observeOunBaManNeeds(true).first()
        assertEquals(1, allNeeds.size)

        // Member can accept Oun Ba Man responsibility on the submitted need, generating both ACCEPTED need and ADMIN application
        val targetNeed = allNeeds.first()
        val acceptRes = repo.acceptOunBaManNeedResponsibility(
            session = member,
            needId = targetNeed.id,
            fullName = member.displayName,
            phone = member.phone,
            skillOrPlan = "تأمین تجهیزات صوتی",
            note = "آماده همکاری هستم"
        )
        assertTrue(acceptRes.isSuccess)
        assertEquals(
            OunBaManNeedStatus.ACCEPTED.key,
            repo.observeOunBaManNeeds(true).first().first { it.id == targetNeed.id }.statusKey
        )
        assertFalse(repo.observeEventRegistrations(owner).first().isEmpty())
    }
}
