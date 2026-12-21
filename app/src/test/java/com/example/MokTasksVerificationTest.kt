package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.ActiveAccountMode
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.ContactSettings
import com.example.data.model.MokEventKey
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BargRizanSortFilterButton
import com.example.ui.components.defaultVideoSortForEvent
import com.example.ui.components.resolveVideoStreamHeaders
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MokTasksVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun activeAccountMode_fromRaw_parsesSafelyAndDefaultsToMain() {
        assertEquals(ActiveAccountMode.MAIN, ActiveAccountMode.fromRaw("MAIN"))
        assertEquals(ActiveAccountMode.MAIN, ActiveAccountMode.fromRaw("main"))
        assertEquals(ActiveAccountMode.GUEST, ActiveAccountMode.fromRaw("GUEST"))
        assertEquals(ActiveAccountMode.GUEST, ActiveAccountMode.fromRaw("guest"))
        assertEquals(ActiveAccountMode.MAIN, ActiveAccountMode.fromRaw(null))
        assertEquals(ActiveAccountMode.MAIN, ActiveAccountMode.fromRaw(""))
        assertEquals(ActiveAccountMode.MAIN, ActiveAccountMode.fromRaw("unknown"))
    }

    @Test
    fun profileScreen_switchAccountDialog_switchesToGuestAndProtectsMainPrivacy() {
        var switchedTo: ActiveAccountMode? = null
        val mainSession = PortalAuthSession(
            authenticated = true,
            userId = "usr_123",
            firstName = "سارا",
            lastName = "محمدی",
            phone = "09123456789",
            token = "tok_secret"
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                ProfileScreen(
                    portalSession = mainSession,
                    organizations = emptyList(),
                    contactSettings = ContactSettings(),
                    reduceMotion = true,
                    unreadNotificationsCount = 0,
                    onToggleReduceMotion = {},
                    onUpdateProfile = { _, _, _, _, _ -> },
                    onOpenAuth = {},
                    onSignOut = {},
                    onOpenNotifications = {},
                    onOpenTickets = {},
                    onOpenAdmin = {},
                    onOpenContact = {},
                    activeAccountMode = ActiveAccountMode.MAIN,
                    hasSavedMainAccount = true,
                    onSwitchAccountMode = { switchedTo = it }
                )
            }
        }

        composeRule.onNodeWithTag("profile_switch_account_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("account_switcher_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("account_switcher_option_main").assertIsDisplayed()
        composeRule.onNodeWithTag("account_switcher_option_guest")
            .assertIsDisplayed()
            .performClick()

        assertEquals(ActiveAccountMode.GUEST, switchedTo)
    }

    @Test
    fun profileScreen_guestMode_doesNotLeakMainAccountDetailsInSwitcher() {
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                ProfileScreen(
                    portalSession = PortalAuthSession(), // Guest session
                    organizations = emptyList(),
                    contactSettings = ContactSettings(),
                    reduceMotion = true,
                    unreadNotificationsCount = 0,
                    onToggleReduceMotion = {},
                    onUpdateProfile = { _, _, _, _, _ -> },
                    onOpenAuth = {},
                    onSignOut = {},
                    onOpenNotifications = {},
                    onOpenTickets = {},
                    onOpenAdmin = {},
                    onOpenContact = {},
                    activeAccountMode = ActiveAccountMode.GUEST,
                    hasSavedMainAccount = true,
                    onSwitchAccountMode = {}
                )
            }
        }

        composeRule.onNodeWithTag("profile_switch_account_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("account_switcher_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("account_switcher_option_main").assertIsDisplayed()
        composeRule.onNodeWithText("حساب اصلی").assertIsDisplayed()
        // Guest dialog copy stays generic when Main Account is backgrounded
        val phoneMatches = composeRule.onAllNodes(
            androidx.compose.ui.test.hasText("09123456789", substring = true)
        ).fetchSemanticsNodes()
        assertTrue(phoneMatches.isEmpty())
    }

    @Test
    fun resolveVideoStreamHeaders_attachesBearerOnlyForProtectedMediaEndpoint() {
        val protectedUrl = "http://5.160.203.192:8080/api/portal/media/vid_123"
        val headers = resolveVideoStreamHeaders(protectedUrl, "jwt_abc")
        assertEquals(mapOf("Authorization" to "Bearer jwt_abc"), headers)

        assertNull(resolveVideoStreamHeaders(protectedUrl, ""))
        assertNull(resolveVideoStreamHeaders(protectedUrl, "   "))
        assertNull(resolveVideoStreamHeaders("https://example.com/public/video.mp4", "jwt_abc"))
    }

    @Test
    fun defaultVideoSortForEvent_appliesNewestToThreeRequestedSectionsOnly() {
        assertEquals(
            BargRizanVideoSort.NEWEST,
            defaultVideoSortForEvent(MokEventKey.FREE_THINKING_CHAIRS)
        )
        assertEquals(
            BargRizanVideoSort.NEWEST,
            defaultVideoSortForEvent(MokEventKey.PANJEREH)
        )
        assertEquals(
            BargRizanVideoSort.NEWEST,
            defaultVideoSortForEvent(MokEventKey.NO_WINNER_CONTEST)
        )
        assertEquals(
            BargRizanVideoSort.OLDEST,
            defaultVideoSortForEvent(MokEventKey.MUSIC_NIGHTS)
        )
    }

    @Test
    fun sortFilterButton_respectsCustomDefaultSortAndTogglesOldest() {
        var selected: BargRizanVideoSort? = null
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BargRizanSortFilterButton(
                    selectedSort = BargRizanVideoSort.OLDEST,
                    defaultSort = BargRizanVideoSort.OLDEST,
                    onSelectSort = { selected = it }
                )
            }
        }
        composeRule.onNodeWithTag("barg_rizan_filter_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("barg_rizan_sort_option_newest").assertIsDisplayed().performClick()
        assertEquals(BargRizanVideoSort.NEWEST, selected)
    }
}
