package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.example.data.model.AuthAudience
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatBackgroundPresets
import com.example.data.model.ChatConnectionStatus
import com.example.data.model.ChatLinkPreview
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPendingUploadTask
import com.example.data.model.ChatRoom
import com.example.data.model.ChatThemeMode
import com.example.data.model.ChatTypingIndicator
import com.example.data.model.ChatUploadTaskStatus
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.repository.BtmoCommunityRepository
import com.example.ui.components.chat.ChatSettingsScreenDialog
import com.example.ui.screens.BtmoChatHubScreen
import com.example.ui.theme.BetmoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MokTelegramMessagingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun testUser(): PortalAuthSession = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.USER,
        userId = "u_kermanshah_1",
        publicUsername = "arman_tar",
        displayName = "آرمان محمدی",
        role = UserRole.USER,
        position = UserPosition.SPECIALIZED,
        chatRulesAccepted = true
    )

    @Test
    fun chatAppearanceSettings_displaysPersianTitleModesPresetsAndAppliesChanges() {
        var appliedPrefs: ChatAppearancePreferences? = null

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                ChatSettingsScreenDialog(
                    currentPreferences = ChatAppearancePreferences(
                        themeMode = ChatThemeMode.AUTO,
                        backgroundId = ChatBackgroundPresets.DEFAULT_ID,
                        patternEnabled = true,
                        dimAmount = 0.15f
                    ),
                    onApplyPreferences = { appliedPrefs = it },
                    onUploadCustomBackground = { _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithText("ظاهر و پس‌زمینه گفتگو").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_appearance_live_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_theme_mode_LIGHT").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_theme_mode_DARK").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_theme_mode_AUTO").assertIsDisplayed()

        // Switch to Dark mode + AI Midnight wallpaper + Apply
        composeRule.onNodeWithTag("chat_theme_mode_DARK").performClick()
        composeRule.onNodeWithTag("chat_bg_preset_ai_midnight_stars").performScrollTo().performClick()
        composeRule.onNodeWithTag("chat_settings_apply_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(ChatThemeMode.DARK, appliedPrefs?.themeMode)
        assertEquals("ai_midnight_stars", appliedPrefs?.backgroundId)

        // Ensure no prohibited trademarked branding appears
        composeRule.onAllNodesWithText("تلگرام", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Telegram", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    @Test
    fun chatComposer_morphsMicToSendOnTextInputAndShowsMultiUploadQueue() {
        val user = testUser()
        var postedText = ""

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BtmoChatHubScreen(
                    portalSession = user,
                    chatRooms = listOf(
                        ChatRoom(id = "room_general_test", title = "تالار تمرین", roomType = "GROUP")
                    ),
                    chatMessages = emptyList(),
                    blockedUsers = emptyList(),
                    organizations = SeedData.defaultOrganizations,
                    groupProductions = emptyList(),
                    initialRoomId = "room_general_test",
                    onOpenAuth = {},
                    onAcceptChatRules = {},
                    onCreateRoom = { _, _, _ -> },
                    onPostMessage = { _, _, text, _ -> postedText = text },
                    onReportViolation = { _, _, _, _, _ -> },
                    onBlockUser = { _, _ -> },
                    onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> },
                    pendingChatUploads = listOf(
                        ChatPendingUploadTask(
                            id = "task_1",
                            roomId = "room_general_test",
                            fileName = "concert_stage.jpg",
                            mimeType = "image/jpeg",
                            sizeBytes = 420_000L,
                            mediaType = "IMAGE",
                            progress = 0.45f,
                            status = ChatUploadTaskStatus.UPLOADING
                        )
                    ),
                    stagedChatAttachments = listOf(
                        ChatAttachmentItem(
                            url = "https://cdn.mok.ir/media/note.jpg",
                            name = "note.jpg",
                            mimeType = "image/jpeg",
                            sizeBytes = 120_000L
                        )
                    ),
                    typingIndicatorsByRoom = mapOf(
                        "room_general_test" to listOf(
                            ChatTypingIndicator(roomId = "room_general_test", displayName = "سارا کمانچه‌نواز")
                        )
                    )
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_typing_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_upload_task_progress_task_1").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_staged_attachments_tray").assertIsDisplayed()

        // Because staged attachments exist, send button is visible; test text entry + send
        composeRule.onNodeWithTag("chat_message_input").performTextInput("سلام دوستان، نت جدید ارسال شد")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_send_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals("سلام دوستان، نت جدید ارسال شد", postedText)

        // Check emoji drawer opens cleanly
        composeRule.onNodeWithTag("chat_emoji_picker_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_emoji_drawer").assertIsDisplayed()
    }

    @Test
    fun chatBubble_displaysRepliesEditedIndicatorLinkPreviewContextMenuEditDeleteAndForward() {
        val user = testUser()
        var editedMsgId = ""
        var editedText = ""
        var deletedMsgId = ""
        var forwardedToRoomId = ""

        val nowMs = 1_760_000_000_000L
        val messages = listOf(
            ChatMessage(
                id = "m_other_1",
                roomId = "room_1",
                senderId = "u_sara",
                senderName = "سارا بهرامی",
                senderUsername = "sara_kamancheh",
                isMine = false,
                messageType = "TEXT",
                text = "لینک برنامه کنسرت هفته آینده: https://mok.ir/concert",
                linkPreview = ChatLinkPreview(
                    url = "https://mok.ir/concert",
                    domain = "mok.ir",
                    title = "کنسرت بزرگ موسیقی کرمانشاه",
                    description = "اجرای گروهی خانه‌های ساز"
                ),
                reactions = mapOf("❤️" to listOf("u_kermanshah_1")),
                createdAtEpochMs = nowMs - 120_000L
            ),
            ChatMessage(
                id = "m_mine_2",
                roomId = "room_1",
                senderId = user.userId,
                senderName = user.displayName,
                senderUsername = user.publicUsername,
                isMine = true,
                isEdited = true,
                isReadByOthers = true,
                deliveryStatus = "READ",
                messageType = "TEXT",
                text = "متن اولیه پیام من",
                replyToId = "m_other_1",
                replyToSenderName = "سارا بهرامی",
                replyPreview = "لینک برنامه کنسرت هفته آینده",
                createdAtEpochMs = nowMs
            )
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                BtmoChatHubScreen(
                    portalSession = user,
                    chatRooms = listOf(
                        ChatRoom(id = "room_1", title = "اتاق تار", roomType = "GROUP"),
                        ChatRoom(id = "room_2", title = "اتاق کمانچه", roomType = "GROUP")
                    ),
                    chatMessages = messages,
                    blockedUsers = emptyList(),
                    organizations = SeedData.defaultOrganizations,
                    groupProductions = emptyList(),
                    initialRoomId = "room_1",
                    onOpenAuth = {},
                    onAcceptChatRules = {},
                    onCreateRoom = { _, _, _ -> },
                    onPostMessage = { _, _, _, _ -> },
                    onReportViolation = { _, _, _, _, _ -> },
                    onBlockUser = { _, _ -> },
                    onSubmitGroupProduction = { _, _, _, _, _, _, _, _, _ -> },
                    chatConnectionStatus = ChatConnectionStatus.CONNECTED,
                    onEditMessage = { id, txt ->
                        editedMsgId = id
                        editedText = txt
                    },
                    onDeleteMessage = { _, id ->
                        deletedMsgId = id
                    },
                    onForwardMessages = { msgs, targetRoom ->
                        if (msgs.isNotEmpty()) forwardedToRoomId = targetRoom
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_messages_list").performScrollToNode(hasTestTag("chat_msg_card_m_mine_2"))
        composeRule.onNodeWithText("ویرایش‌شده", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("کنسرت بزرگ موسیقی کرمانشاه").assertIsDisplayed()
        composeRule.onNodeWithTag("msg_react_m_other_1_❤️").assertIsDisplayed()

        // Long-press own message -> opens Telegram-style context menu -> Edit message
        composeRule.onNodeWithTag("chat_msg_card_m_mine_2").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("message_context_menu_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_msg_m_mine_2").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_edit_mode_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_message_input").performTextInput(" (تکمیل‌شده)")
        composeRule.onNodeWithTag("chat_send_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("m_mine_2", editedMsgId)
        assertTrue(editedText.contains("متن اولیه پیام من"))
        assertTrue(editedText.contains("(تکمیل‌شده)"))

        // Long-press again -> Multi-select mode -> Forward
        composeRule.onNodeWithTag("chat_msg_card_m_mine_2").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("select_msg_m_mine_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_multiselect_toolbar").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_multiselect_forward_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("forward_target_room_room_2").performClick()
        composeRule.waitForIdle()

        assertEquals("room_2", forwardedToRoomId)

        // Open context menu again -> Delete own message
        composeRule.onNodeWithTag("chat_msg_card_m_mine_2").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_delete_msg_m_mine_2").performClick()
        composeRule.waitForIdle()
        assertEquals("m_mine_2", deletedMsgId)
    }

    @Test
    fun repository_deduplicatesByClientMessageIdAndSortsChronologically() = runBlocking {
        val repo = BtmoCommunityRepository(db = null)
        val session = PortalAuthSession(
            authenticated = true,
            userId = "u1",
            role = UserRole.USER,
            displayName = "کاربر آزمایشی",
            publicUsername = "test_u1"
        )
        val pending = ChatMessage(
            id = "temp_c1",
            clientMessageId = "c_uuid_1",
            roomId = "room_x",
            senderId = "u1",
            text = "پیام آزمایشی",
            deliveryStatus = "PENDING",
            createdAtEpochMs = 2000L
        )
        val older = ChatMessage(
            id = "srv_0",
            clientMessageId = "c_uuid_0",
            roomId = "room_x",
            senderId = "u2",
            text = "پیام قدیمی‌تر",
            deliveryStatus = "SENT",
            createdAtEpochMs = 1000L
        )
        repo.applyIncomingChatMessage(pending, session)
        repo.applyIncomingChatMessage(older, session)
        // Server echo arrives with real server id and matching clientMessageId
        val serverEcho = pending.copy(id = "srv_1", deliveryStatus = "SENT", createdAtEpochMs = 2000L)
        repo.applyIncomingChatMessage(serverEcho, session)

        val list = repo.observeChatMessages(session).first().filter { it.roomId == "room_x" }
        assertEquals(2, list.size)
        assertEquals("srv_0", list[0].id)
        assertEquals("srv_1", list[1].id)
        assertEquals("SENT", list[1].deliveryStatus)
    }
}
