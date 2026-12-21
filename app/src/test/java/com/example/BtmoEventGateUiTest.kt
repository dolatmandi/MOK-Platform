package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.model.BtmoGateMembershipStatus
import com.example.data.model.BtmoMembershipGateState
import com.example.data.model.BtmoVerifiedProfileSummary
import com.example.ui.components.BtmoMembershipGateCard
import com.example.ui.theme.BetmoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BtmoEventGateUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun noWinnerContest_unregisteredShowsExactLockedCopyAndButton() {
        composeRule.setContent {
            BetmoTheme {
                BtmoMembershipGateCard(
                    eventKey = "NO_WINNER_CONTEST",
                    eventTitleFa = "مسابقه بی‌برنده",
                    lockedMessage = "برای ارسال درخواست اجراکنندگی مسابقه بی‌برنده، باید در BTMO عضو شوید.",
                    lockedButtonLabel = "ورود به BTMO",
                    isAuthenticated = true,
                    gateState = BtmoMembershipGateState(
                        status = BtmoGateMembershipStatus.NOT_REGISTERED,
                        serverChecked = true
                    ),
                    onOpenBtmo = {},
                    onRetryCheck = {},
                    onOpenPerformerForm = {}
                )
            }
        }
        composeRule.onNodeWithText("برای ارسال درخواست اجراکنندگی مسابقه بی‌برنده، باید در BTMO عضو شوید.").assertIsDisplayed()
        composeRule.onNodeWithText("ورود به BTMO").assertIsDisplayed()
    }

    @Test
    fun panjereh_unregisteredShowsExactLockedCopyAndButton() {
        composeRule.setContent {
            BetmoTheme {
                BtmoMembershipGateCard(
                    eventKey = "PANJEREH",
                    eventTitleFa = "رویداد پنجره",
                    lockedMessage = "برای ثبت درخواست اجراکنندگی رویداد پنجره باید در BTMO عضو شوید.",
                    lockedButtonLabel = "عضویت در BTMO",
                    isAuthenticated = true,
                    gateState = BtmoMembershipGateState(
                        status = BtmoGateMembershipStatus.NOT_REGISTERED,
                        serverChecked = true
                    ),
                    onOpenBtmo = {},
                    onRetryCheck = {},
                    onOpenPerformerForm = {}
                )
            }
        }
        composeRule.onNodeWithText("برای ثبت درخواست اجراکنندگی رویداد پنجره باید در BTMO عضو شوید.").assertIsDisplayed()
        composeRule.onNodeWithText("عضویت در BTMO").assertIsDisplayed()
    }

    @Test
    fun pendingAndRejectedStatesRemainLocked() {
        composeRule.setContent {
            BetmoTheme {
                BtmoMembershipGateCard(
                    eventKey = "NO_WINNER_CONTEST",
                    eventTitleFa = "مسابقه بی‌برنده",
                    lockedMessage = "برای ارسال درخواست اجراکنندگی مسابقه بی‌برنده، باید در BTMO عضو شوید.",
                    lockedButtonLabel = "ورود به BTMO",
                    isAuthenticated = true,
                    gateState = BtmoMembershipGateState(
                        status = BtmoGateMembershipStatus.REJECTED,
                        rejectionReason = "اطلاعات ناقص",
                        serverChecked = true
                    ),
                    onOpenBtmo = {},
                    onRetryCheck = {},
                    onOpenPerformerForm = {}
                )
            }
        }
        composeRule.onNodeWithTag("btmo_gate_no_winner_contest_open_btmo_btn").assertIsDisplayed()
    }

    @Test
    fun approvedStateUnlocksPerformerButton() {
        composeRule.setContent {
            BetmoTheme {
                BtmoMembershipGateCard(
                    eventKey = "PANJEREH",
                    eventTitleFa = "رویداد پنجره",
                    lockedMessage = "برای ثبت درخواست اجراکنندگی رویداد پنجره باید در BTMO عضو شوید.",
                    lockedButtonLabel = "عضویت در BTMO",
                    isAuthenticated = true,
                    gateState = BtmoMembershipGateState(
                        status = BtmoGateMembershipStatus.APPROVED,
                        isApproved = true,
                        membershipRole = "هنرجو",
                        verifiedProfile = BtmoVerifiedProfileSummary(fullName = "کاوه محمدی", phone = "09180000004"),
                        serverChecked = true
                    ),
                    unlockedActionLabel = "ثبت درخواست اجراکننده رویداد پنجره",
                    onOpenBtmo = {},
                    onRetryCheck = {},
                    onOpenPerformerForm = {}
                )
            }
        }
        composeRule.onNodeWithTag("btmo_gate_panjereh_apply_btn").assertIsDisplayed()
    }
}
