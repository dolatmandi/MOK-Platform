package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.EventCountdownTimer
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.SocialEventDetailPayload
import com.example.data.model.SocialEventRsvpStatus
import com.example.data.model.SocialEventRsvpSummary
import com.example.ui.components.socialspace.SocialSpaceEventsPane
import com.example.ui.components.socialspace.rememberSocialSpacePalette
import com.example.ui.screens.EventDetailScreen
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class SocialEventsCalendarTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun socialSpaceEventsPane_switchesBetweenUpcomingPastAndJalaliCalendar() {
        val nowMs = 1_780_000_000_000L
        val upcomingEvent = MusicEvent(
            id = "ev_up_1",
            title = "کنسرت آینده کلوب",
            location = "تالار انتظار",
            organizer = "کلوب پاپ",
            startEpochMs = nowMs + 2L * 24L * 60L * 60L * 1000L,
            endEpochMs = nowMs + 2L * 24L * 60L * 60L * 1000L + 7_200_000L,
            maxCapacity = 50
        )
        val pastEvent = MusicEvent(
            id = "ev_past_1",
            title = "نشست گذشته کلوب",
            location = "خانه موسیقی",
            organizer = "کلوب پاپ",
            startEpochMs = nowMs - 5L * 24L * 60L * 60L * 1000L,
            endEpochMs = nowMs - 5L * 24L * 60L * 60L * 1000L + 7_200_000L
        )
        val timer = EventCountdownTimer(
            id = "timer_ev_up_1",
            eventId = "ev_up_1",
            title = "کنسرت آینده کلوب",
            targetEpochMs = upcomingEvent.startEpochMs
        )

        composeRule.setContent {
            BetmoTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val palette = rememberSocialSpacePalette()
                    SocialSpaceEventsPane(
                        events = listOf(upcomingEvent, pastEvent),
                        workshops = emptyList(),
                        programs = emptyList(),
                        palette = palette,
                        onOpenEvent = {},
                        onOpenWorkshop = {},
                        eventTimers = listOf(timer),
                        eventDetailsById = mapOf(
                            "ev_up_1" to SocialEventDetailPayload(
                                event = upcomingEvent,
                                linkedTimer = timer,
                                rsvpSummary = SocialEventRsvpSummary(goingCount = 12, maxCapacity = 50, remainingCapacity = 38),
                                myRsvpStatus = "GOING"
                            )
                        ),
                        canCreateEvent = true,
                        onCreateEventClick = {},
                        overrideNowMs = nowMs
                    )
                }
            }
        }

        composeRule.onNodeWithTag("social_space_create_event_button").assertIsDisplayed()
        composeRule.onNodeWithText("کنسرت آینده کلوب").assertIsDisplayed()
        composeRule.onNodeWithTag("events_bucket_past").performClick()
        composeRule.onNodeWithText("نشست گذشته کلوب").assertIsDisplayed()
        composeRule.onNodeWithTag("events_bucket_calendar").performClick()
        composeRule.onNodeWithTag("social_events_calendar_view").assertIsDisplayed()
    }

    @Test
    fun eventDetailScreen_rendersLinkedCountdownRsvpCapacityAndManagerControls() {
        val nowMs = com.example.util.ServerClock.nowMs()
        val ev = MusicEvent(
            id = "ev_soc_detail",
            title = "کارگاه اجتماعی موسیقی",
            description = "تمرین جمعی و هم‌نوازی",
            location = "سالن رودکی",
            organizer = "کلوب سنتی",
            startEpochMs = nowMs + 3L * 24L * 60L * 60L * 1000L,
            endEpochMs = nowMs + 3L * 24L * 60L * 60L * 1000L + 7_200_000L,
            maxCapacity = 20,
            membersOnly = true
        )
        var pickedRsvp: SocialEventRsvpStatus? = null
        val detail = SocialEventDetailPayload(
            event = ev,
            rsvpSummary = SocialEventRsvpSummary(goingCount = 5, maybeCount = 2, maxCapacity = 20, remainingCapacity = 15),
            myRsvpStatus = "",
            canManage = true
        )

        composeRule.setContent {
            BetmoTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    EventDetailScreen(
                        event = ev,
                        workshops = emptyList(),
                        products = emptyList(),
                        contactSettings = com.example.data.model.ContactSettings(),
                        currentUserName = "مریم",
                        onOpenInAppUrl = { _, _ -> },
                        onOpenWorkshop = {},
                        onOpenProduct = {},
                        onSubmitRegistration = { _, _, _, _, _, _, _ -> },
                        onOpenContact = {},
                        portalSession = PortalAuthSession(authenticated = true, userId = "u1", displayName = "مریم"),
                        socialEventDetail = detail,
                        onRsvpSocialEvent = { pickedRsvp = it },
                        onUpdateSocialEvent = {},
                        onCancelSocialEvent = { _, _ -> },
                        onLoadSocialEventAttendees = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("event_detail_rsvp_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("event_detail_manage_edit_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("event_detail_manage_attendees_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("event_detail_manage_cancel_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("rsvp_chip_going").performClick()
        assertEquals(SocialEventRsvpStatus.GOING, pickedRsvp)
    }
}
