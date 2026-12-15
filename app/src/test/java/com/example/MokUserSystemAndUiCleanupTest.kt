package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AuthAudience
import com.example.data.model.ChatMessage
import com.example.data.model.OnlinePresenceUser
import com.example.data.model.PortalAuthSession
import com.example.data.model.PublicMemberProfile
import com.example.data.model.SeedData
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.ui.components.PublicMemberProfileDialog
import com.example.ui.components.PublicUsernameEditDialog
import com.example.ui.screens.BtmoChatHubScreen
import com.example.ui.theme.BetmoTheme
import com.example.ui.viewmodel.BetmoViewModel
import com.example.util.IdentityValidators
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
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MokUserSystemAndUiCleanupTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun publicUsernameValidator_enforcesFormatAndReservedWords() {
        assertEquals("soheil_mok", IdentityValidators.normalizePublicUsername("  @Soheil_MOK "))

        val valid = IdentityValidators.validatePublicUsername("@soheil_mok")
        assertEquals("soheil_mok", valid.first)
        assertNull(valid.second)
        assertTrue(IdentityValidators.isValidPublicUsername("soheil_mok_2"))

        // Too short (< 3 chars)
        val tooShort = IdentityValidators.validatePublicUsername("ab")
        assertNull(tooShort.first)
        assertNotNull(tooShort.second)

        // Starts with digit
        val startsDigit = IdentityValidators.validatePublicUsername("1soheil")
        assertNull(startsDigit.first)
        assertNotNull(startsDigit.second)

        // Consecutive underscores
        val doubleUnderscore = IdentityValidators.validatePublicUsername("soheil__mok")
        assertNull(doubleUnderscore.first)
        assertNotNull(doubleUnderscore.second)

        // Trailing underscore
        val trailingUnderscore = IdentityValidators.validatePublicUsername("soheil_")
        assertNull(trailingUnderscore.first)
        assertNotNull(trailingUnderscore.second)

        // Non-ASCII / Persian characters
        val persianChars = IdentityValidators.validatePublicUsername("سهیل_موک")
        assertNull(persianChars.first)
        assertNotNull(persianChars.second)

        // Reserved usernames
        listOf("admin", "owner", "system", "mok").forEach { reserved ->
            val res = IdentityValidators.validatePublicUsername(reserved)
            assertNull("Expected reserved username $reserved to be rejected", res.first)
            assertNotNull(res.second)
        }
    }

    @Test
    fun publicUsernameEditDialog_rejectsInvalidInputAndSubmitsValidNormalizedUsername() {
        var savedUsername = ""
        composeRule.setContent {
            BetmoTheme {
                PublicUsernameEditDialog(
                    currentUsername = "old_user",
                    onSaveUsername = { newUsername, onDone ->
                        savedUsername = newUsername
                        onDone(true, null)
                    },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("public_username_edit_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("public_username_input").performTextClearance()
        composeRule.onNodeWithTag("public_username_input").performTextInput("1bad__")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("public_username_save_btn").assertIsNotEnabled()

        composeRule.onNodeWithTag("public_username_input").performTextClearance()
        composeRule.onNodeWithTag("public_username_input").performTextInput("soheil_mok")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("public_username_save_btn").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals("soheil_mok", savedUsername)
    }

    @Test
    fun publicMemberProfileDialog_hidesInternalIdForRegularUsersAndShowsForAdminOrOwner() {
        val sampleProfile = PublicMemberProfile(
            identifier = "usr-secret-999",
            publicUsername = "soheil_mok",
            displayName = "سهیل موک",
            role = "USER",
            roleLabel = "نوازنده تخصصی",
            primaryInstrument = "تار و سه‌تار",
            ageGroup = "بزرگسال",
            goalSummary = "همکاری در آنسامبل موسیقی مقامی کرمانشاه",
            positionLabel = "جایگاه تخصصی",
            internalUserId = "usr-secret-999"
        )

        // Regular viewer: must NOT see internalUserId
        composeRule.setContent {
            BetmoTheme {
                PublicMemberProfileDialog(
                    state = BetmoViewModel.PublicMemberProfileUiState(
                        loading = false,
                        profile = sampleProfile
                    ),
                    viewerIsAdminOrOwner = false,
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("public_member_profile_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("public_member_display_name").assertIsDisplayed()
        composeRule.onNodeWithTag("public_member_username").assertIsDisplayed()
        composeRule.onNodeWithText("@soheil_mok").assertIsDisplayed()
        composeRule.onNodeWithText("تار و سه‌تار").assertIsDisplayed()
        composeRule.onAllNodesWithText("usr-secret-999", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("شناسه داخلی سیستم", substring = true).assertCountEquals(0)
    }

    @Test
    fun publicMemberProfileDialog_revealsInternalIdWhenViewerIsAdminOrOwner() {
        val sampleProfile = PublicMemberProfile(
            identifier = "usr-secret-999",
            publicUsername = "soheil_mok",
            displayName = "سهیل موک",
            role = "USER",
            roleLabel = "نوازنده تخصصی",
            primaryInstrument = "تار",
            internalUserId = "usr-secret-999"
        )

        composeRule.setContent {
            BetmoTheme {
                PublicMemberProfileDialog(
                    state = BetmoViewModel.PublicMemberProfileUiState(
                        loading = false,
                        profile = sampleProfile
                    ),
                    viewerIsAdminOrOwner = true,
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("usr-secret-999").assertIsDisplayed()
        composeRule.onNodeWithText("شناسه داخلی سیستم (مدیریت)").assertIsDisplayed()
    }

    @Test
    fun btmoChatHubScreen_displaysSenderAvatarAndUsernameAndOpensPublicProfileOnClick() {
        val viewer = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "viewer_1",
            publicUsername = "viewer_mok",
            displayName = "کاربر بیننده",
            role = UserRole.USER,
            position = UserPosition.SPECIALIZED,
            chatRulesAccepted = true
        )
        val msg = ChatMessage(
            id = "msg_101",
            roomId = "room_house_piano",
            senderId = "",
            senderName = "سهیل رحیمی",
            senderUsername = "soheil_mok",
            senderAvatarUrl = "",
            senderRole = "USER",
            isMine = false,
            text = "سلام به همه اعضای موسیقی کرمانشاه",
            createdAtText = "12:30"
        )
        var clickedIdentifier = ""
        var clickedDisplayName = ""
        var clickedUsername = ""

        composeRule.setContent {
            BetmoTheme {
                BtmoChatHubScreen(
                    portalSession = viewer,
                    chatRooms = SeedData.defaultChatRooms,
                    chatMessages = listOf(msg),
                    blockedUsers = emptyList(),
                    organizations = SeedData.defaultOrganizations,
                    groupProductions = emptyList(),
                    initialRoomId = "room_house_piano",
                    onlinePresenceUsers = listOf(
                        OnlinePresenceUser(
                            userId = "",
                            displayName = "سهیل رحیمی",
                            publicUsername = "soheil_mok",
                            roomId = "room_house_piano"
                        )
                    ),
                    onOpenAuth = {},
                    onAcceptChatRules = {},
                    onCreateRoom = { _, _, _ -> },
                    onPostMessage = { _, _, _, _ -> },
                    onReportViolation = { _, _, _, _, _ -> },
                    onBlockUser = { _, _ -> },
                    onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> },
                    onOpenMemberProfile = { identifier, displayName, username, _, _ ->
                        clickedIdentifier = identifier
                        clickedDisplayName = displayName
                        clickedUsername = username
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_msg_avatar_msg_101").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_msg_sender_msg_101").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_msg_username_msg_101").assertIsDisplayed()
        composeRule.onNodeWithText("@soheil_mok").assertIsDisplayed()

        composeRule.onNodeWithTag("chat_msg_avatar_msg_101").performClick()
        composeRule.waitForIdle()

        assertEquals("soheil_mok", clickedIdentifier)
        assertEquals("سهیل رحیمی", clickedDisplayName)
        assertEquals("soheil_mok", clickedUsername)
    }
}
