package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.mapper.SocialSpaceJsonMappers
import com.example.data.model.CommunityRole
import com.example.data.model.PortalAuthSession
import com.example.data.model.SocialSpaceActivityStatus
import com.example.data.model.SocialSpaceIdUtils
import com.example.data.model.SocialSpaceMyMembership
import com.example.data.model.SocialSpaceOverview
import com.example.data.model.SocialSpacePermissions
import com.example.data.model.SocialSpaceStaffSummary
import com.example.data.model.SocialSpaceTab
import com.example.data.model.SocialSpaceUiState
import com.example.ui.screens.SocialSpaceScreen
import com.example.ui.theme.BetmoTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class Phase4SocialSpacesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tabs_haveExactNinePersianLabelsInOrder() {
        val expected = listOf(
            "گفتگوی عمومی",
            "گفتگوی مدیران",
            "اطلاعیه‌ها",
            "اعضا",
            "تصاویر و ویدئوها",
            "فایل‌ها و اسناد",
            "رویدادها و برنامه‌ها",
            "معرفی مجموعه",
            "محتوای اختصاصی"
        )
        assertEquals(expected, SocialSpaceTab.entries.map { it.labelFa })
    }

    @Test
    fun communityRoles_havePersianLabelsAndStrictRankOrder() {
        assertEquals("مدیر اصلی", CommunityRole.MAIN_ADMIN.labelFa)
        assertEquals("مدیر مجموعه", CommunityRole.COMMUNITY_MANAGER.labelFa)
        assertEquals("مدیر گفتگو", CommunityRole.CHAT_MODERATOR.labelFa)
        assertEquals("عضو عادی", CommunityRole.MEMBER.labelFa)
        assertTrue(CommunityRole.MAIN_ADMIN.rank > CommunityRole.COMMUNITY_MANAGER.rank)
        assertTrue(CommunityRole.COMMUNITY_MANAGER.rank > CommunityRole.CHAT_MODERATOR.rank)
        assertTrue(CommunityRole.CHAT_MODERATOR.rank > CommunityRole.MEMBER.rank)
        assertTrue(CommunityRole.MEMBER.rank > CommunityRole.NONE.rank)

        val mainPerms = SocialSpacePermissions(role = CommunityRole.MAIN_ADMIN)
        val mgrPerms = SocialSpacePermissions(role = CommunityRole.COMMUNITY_MANAGER)
        val modPerms = SocialSpacePermissions(role = CommunityRole.CHAT_MODERATOR)
        assertFalse(mainPerms.canActOn(CommunityRole.MAIN_ADMIN))
        assertTrue(mainPerms.canActOn(CommunityRole.COMMUNITY_MANAGER))
        assertTrue(mgrPerms.canActOn(CommunityRole.CHAT_MODERATOR))
        assertFalse(mgrPerms.canActOn(CommunityRole.COMMUNITY_MANAGER))
        assertTrue(modPerms.canActOn(CommunityRole.MEMBER))
        assertFalse(modPerms.canActOn(CommunityRole.CHAT_MODERATOR))
    }

    @Test
    fun idUtils_preservesLegacyRoomIdsAndSeparatesManagerRoom() {
        assertEquals("room_house_violin", SocialSpaceIdUtils.publicRoomIdForSpace("HOUSE", "house_violin"))
        assertEquals("room_club_pop", SocialSpaceIdUtils.publicRoomIdForSpace("CLUB", "venue_club_pop"))
        assertEquals("room_club_public", SocialSpaceIdUtils.publicRoomIdForSpace("CLUB", "club_general"))
        assertEquals("room_hall_hall_main", SocialSpaceIdUtils.publicRoomIdForSpace("HALL", "hall_main"))
        assertEquals("room_space_mgmt_club_club_pop", SocialSpaceIdUtils.managerRoomIdForSpace("CLUB", "venue_club_pop"))
    }

    @Test
    fun jsonMappers_resolvesRelativeUrlsAndRejectsUnsafeSchemes() {
        val base = "https://mok.example.com/"
        assertEquals(
            "https://mok.example.com/api/portal/media/abc.png",
            SocialSpaceJsonMappers.resolveSafeMediaUrl("/api/portal/media/abc.png", base)
        )
        assertEquals(
            "https://cdn.example.com/img.jpg",
            SocialSpaceJsonMappers.resolveSafeMediaUrl("https://cdn.example.com/img.jpg", base)
        )
        assertEquals("", SocialSpaceJsonMappers.resolveSafeMediaUrl("javascript:alert(1)", base))
        assertEquals("", SocialSpaceJsonMappers.resolveSafeMediaUrl("data:text/html,<script>", base))
        assertEquals("", SocialSpaceJsonMappers.resolveSafeMediaUrl("file:///etc/passwd", base))
        assertEquals("", SocialSpaceJsonMappers.resolveSafeMediaUrl("intent://foo", base))
        assertEquals("", SocialSpaceJsonMappers.resolveSafeMediaUrl("//evil.example.com/x.png", base))

        val payload = JSONObject().apply {
            put("spaceKey", "CLUB:club_pop")
            put("sectionType", "CLUB")
            put("sectionId", "club_pop")
            put("name", "کلوب پاپ کرمانشاه")
            put("description", "فضای تخصصی نوازندگان پاپ")
            put("logoUrl", "/api/portal/media/logo.png")
            put("bannerUrl", "javascript:evil()")
            put("activityStatus", "ACTIVE")
            put("memberCount", 42)
            put("publicRoomId", "room_club_pop")
            put("managerRoomId", "room_space_mgmt_club_club_pop")
            put("pinnedPublicMessageIds", JSONArray(listOf("msg_1")))
            put("managers", JSONArray().put(JSONObject().apply {
                put("displayName", "سارا محمدی")
                put("role", "COMMUNITY_MANAGER")
                put("avatarUrl", "/api/portal/media/sara.png")
            }))
            put("permissions", JSONObject().apply {
                put("role", "MEMBER")
                put("canReadPublicChat", true)
                put("canPostPublicChat", true)
                put("canAccessManagerChat", false)
            })
        }
        val mapped = SocialSpaceJsonMappers.mapOverview(payload, base)
        assertEquals("کلوب پاپ کرمانشاه", mapped.name)
        assertEquals(42, mapped.memberCount)
        assertEquals("https://mok.example.com/api/portal/media/logo.png", mapped.logoUrl)
        assertEquals("", mapped.bannerUrl)
        assertEquals(CommunityRole.MEMBER, mapped.permissions.role)
        assertFalse(mapped.permissions.canAccessManagerChat)
        assertEquals(listOf("msg_1"), mapped.pinnedPublicMessageIds)
        assertEquals(1, mapped.managers.size)
        assertEquals("https://mok.example.com/api/portal/media/sara.png", mapped.managers.first().avatarUrl)
    }

    @Test
    fun socialSpaceScreen_rendersHeaderTabsAndLocksManagerChatForMember() {
        val overview = SocialSpaceOverview(
            spaceKey = "CLUB:club_pop",
            sectionType = "CLUB",
            sectionId = "club_pop",
            name = "کلوب پاپ",
            description = "انجمن تخصصی هنرمندان و خوانندگان سبک پاپ",
            activityStatus = SocialSpaceActivityStatus.ACTIVE,
            activityStatusLabelFa = "فعال",
            memberCount = 15,
            publicRoomId = "room_club_pop",
            managerRoomId = "room_space_mgmt_club_club_pop",
            managers = listOf(
                SocialSpaceStaffSummary(
                    displayName = "علی رضایی",
                    role = CommunityRole.COMMUNITY_MANAGER,
                    roleLabelFa = "مدیر مجموعه"
                )
            ),
            myMembership = SocialSpaceMyMembership(status = "ACTIVE", isActive = true),
            permissions = SocialSpacePermissions(
                role = CommunityRole.MEMBER,
                canReadPublicChat = true,
                canPostPublicChat = true,
                canAccessManagerChat = false
            )
        )
        val session = PortalAuthSession(
            authenticated = true,
            userId = "usr_1",
            displayName = "کاربر نمونه",
            chatRulesAccepted = true
        )

        composeRule.setContent {
            BetmoTheme {
                SocialSpaceScreen(
                    sectionType = "CLUB",
                    sectionId = "club_pop",
                    uiState = SocialSpaceUiState(activeSpaceKey = "CLUB:club_pop", overview = overview),
                    portalSession = session,
                    fallbackBackdropRes = R.drawable.img_hero_music_world
                )
            }
        }

        composeRule.onNodeWithTag("social_space_name").assertTextContains("کلوب پاپ")
        composeRule.onNodeWithText("فعال").assertIsDisplayed()
        composeRule.onNodeWithText("علی رضایی").assertIsDisplayed()
        composeRule.onNodeWithTag("social_space_membership_btn").assertTextContains("خروج از مجموعه")
        composeRule.onNodeWithTag("social_space_more_menu_btn").assertIsDisplayed()

        // Switch to manager chat tab and confirm locked for regular member
        composeRule.onNodeWithTag("social_space_tab_MANAGER_CHAT").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("social_space_manager_chat_locked").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun socialSpaceScreen_membershipButtonReflectsPendingBlockedNoneAndRtl() {
        val baseOverview = SocialSpaceOverview(
            spaceKey = "HOUSE:house_violin",
            sectionType = "HOUSE",
            sectionId = "house_violin",
            name = "خانه ویولن"
        )
        val session = PortalAuthSession(authenticated = true, userId = "usr_2", displayName = "مریم")
        val statusState = androidx.compose.runtime.mutableStateOf("PENDING")
        var observedDirection: androidx.compose.ui.unit.LayoutDirection? = null

        composeRule.setContent {
            BetmoTheme {
                val status = statusState.value
                SocialSpaceScreen(
                    sectionType = "HOUSE",
                    sectionId = "house_violin",
                    uiState = SocialSpaceUiState(
                        activeSpaceKey = "HOUSE:house_violin",
                        overview = baseOverview.copy(
                            myMembership = when (status) {
                                "BLOCKED" -> SocialSpaceMyMembership(status = "BLOCKED", isBlocked = true)
                                "PENDING" -> SocialSpaceMyMembership(status = "PENDING", isActive = false)
                                else -> SocialSpaceMyMembership(status = "NONE", isActive = false)
                            }
                        )
                    ),
                    portalSession = session,
                    fallbackBackdropRes = R.drawable.img_inst_violin,
                    initialTab = SocialSpaceTab.ABOUT,
                    extraAboutContent = {
                        observedDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                    }
                )
            }
        }

        assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, observedDirection)
        composeRule.onNodeWithTag("social_space_membership_btn").assertTextContains("در انتظار تأیید")

        composeRule.runOnIdle { statusState.value = "BLOCKED" }
        composeRule.onNodeWithTag("social_space_membership_btn").assertTextContains("مسدودشده")

        composeRule.runOnIdle { statusState.value = "NONE" }
        composeRule.onNodeWithTag("social_space_membership_btn").assertTextContains("عضویت در مجموعه")
    }
}
