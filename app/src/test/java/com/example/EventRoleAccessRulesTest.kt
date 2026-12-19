package com.example

import com.example.data.model.AccessCheckResult
import com.example.data.model.AuthAudience
import com.example.data.model.ChatRoom
import com.example.data.model.EventParticipationRole
import com.example.data.model.EventRoleAccessRules
import com.example.data.model.EventRoleAccessStatus
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MokEventKey
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipRecord
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventRoleAccessRulesTest {

    private val nowMs = 1_797_681_600_000L

    private fun userSession(userId: String = "user_1"): PortalAuthSession = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.USER,
        token = "tok_123",
        userId = userId,
        username = "member",
        displayName = "کاربر آزمایشی",
        role = UserRole.USER
    )

    private fun adminSession(): PortalAuthSession = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        token = "tok_admin",
        userId = "admin_1",
        username = "admin",
        displayName = "مدیر",
        role = UserRole.ADMIN
    )

    @Test
    fun openSectionsAndSixOpenEventRolesAllowGuests() {
        val guest = PortalAuthSession()
        val openKeys = listOf(
            "GENERAL_CLUB",
            "STORE",
            "HALL",
            "EVENTS_OPEN",
            "WORKSHOP_VIEWER",
            "CHAIR_VOTER",
            "BIBARANDEH_VIEWER",
            "PANJEREH_VIEWER",
            "MUSIC_NIGHTS_VIEWER",
            "PANJEREH_BUILDER"
        )
        openKeys.forEach { key ->
            if (key in EventRoleAccessRules.OPEN_EVENT_ROLE_KEYS) {
                assertTrue("Expected $key to be open", EventRoleAccessRules.isOpenRole(key))
            }
            val state = EventRoleAccessRules.resolve(key, guest, UnifiedMembershipUserOverview(), nowMs)
            assertEquals(EventRoleAccessStatus.OPEN_DIRECT, state.status)
            assertTrue(state.allowed)
        }
        assertEquals(AccessCheckResult.Allowed, MokAccessPolicy.canJoinEventAsSpectator(guest))
    }

    @Test
    fun approvalRequiredRolesFollowPendingApprovedRejectedLifecycle() {
        val guest = PortalAuthSession()
        val member = userSession()
        val admin = adminSession()
        val approvalRoles = listOf(
            "CHAIR_AMBASSADOR",
            "CHAIR_RESEARCHER",
            "MUSIC_NIGHTS_PERFORMER",
            "BIBARANDEH_PERFORMER",
            "PANJEREH_PERFORMER"
        )

        approvalRoles.forEach { key ->
            assertTrue(EventRoleAccessRules.requiresExpertApproval(key))
            assertFalse(EventRoleAccessRules.isOpenRole(key))

            val guestState = EventRoleAccessRules.resolve(key, guest, UnifiedMembershipUserOverview(), nowMs)
            assertEquals(EventRoleAccessStatus.REQUIRES_LOGIN, guestState.status)
            assertFalse(guestState.allowed)

            val freshMemberState = EventRoleAccessRules.resolve(key, member, UnifiedMembershipUserOverview(), nowMs)
            assertEquals(EventRoleAccessStatus.NOT_REQUESTED, freshMemberState.status)
            assertFalse(freshMemberState.allowed)

            val pendingOverview = UnifiedMembershipUserOverview(
                records = listOf(
                    UnifiedMembershipRecord(
                        id = "um_p_$key",
                        userId = member.userId,
                        entitlementKey = key,
                        status = "PENDING"
                    )
                )
            )
            val pendingState = EventRoleAccessRules.resolve(key, member, pendingOverview, nowMs)
            assertEquals(EventRoleAccessStatus.PENDING, pendingState.status)
            assertFalse(pendingState.allowed)

            val approvedOverview = UnifiedMembershipUserOverview(
                records = listOf(
                    UnifiedMembershipRecord(
                        id = "um_a_$key",
                        userId = member.userId,
                        entitlementKey = key,
                        status = "ACTIVE",
                        requiresApproval = true
                    )
                )
            )
            val approvedState = EventRoleAccessRules.resolve(key, member, approvedOverview, nowMs)
            assertEquals(EventRoleAccessStatus.APPROVED, approvedState.status)
            assertTrue(approvedState.allowed)

            val rejectedOverview = UnifiedMembershipUserOverview(
                records = listOf(
                    UnifiedMembershipRecord(
                        id = "um_r_$key",
                        userId = member.userId,
                        entitlementKey = key,
                        status = "REJECTED",
                        adminNote = "نیاز به بررسی بیشتر"
                    )
                )
            )
            val rejectedState = EventRoleAccessRules.resolve(key, member, rejectedOverview, nowMs)
            assertEquals(EventRoleAccessStatus.REJECTED, rejectedState.status)
            assertFalse(rejectedState.allowed)
            assertEquals("نیاز به بررسی بیشتر", rejectedState.adminNote)

            val adminState = EventRoleAccessRules.resolve(key, admin, UnifiedMembershipUserOverview(), nowMs)
            assertEquals(EventRoleAccessStatus.APPROVED, adminState.status)
            assertTrue(adminState.allowed)
        }
    }

    @Test
    fun entitlementKeyForAndParticipantPolicyMatchSpecification() {
        assertEquals(
            "CHAIR_AMBASSADOR",
            EventParticipationRole.entitlementKeyFor(MokEventKey.FREE_THINKING_CHAIRS, EventParticipationRole.DEBATER_AMBASSADOR)
        )
        assertEquals(
            "CHAIR_RESEARCHER",
            EventParticipationRole.entitlementKeyFor(MokEventKey.FREE_THINKING_CHAIRS, EventParticipationRole.DEBATER_RESEARCHER)
        )
        assertEquals(
            "PANJEREH_BUILDER",
            EventParticipationRole.entitlementKeyFor(MokEventKey.PANJEREH, EventParticipationRole.PANJEREH_BUILDER)
        )
        assertEquals(
            "PANJEREH_PERFORMER",
            EventParticipationRole.entitlementKeyFor(MokEventKey.PANJEREH, EventParticipationRole.PERFORMER)
        )
        assertEquals(
            "BIBARANDEH_VIEWER",
            EventParticipationRole.entitlementKeyFor(MokEventKey.NO_WINNER_CONTEST, EventParticipationRole.SPECTATOR)
        )
        assertEquals(
            "MUSIC_NIGHTS_PERFORMER",
            EventParticipationRole.entitlementKeyFor(MokEventKey.MUSIC_NIGHTS, EventParticipationRole.PERFORMER)
        )

        val member = userSession()
        assertTrue(MokAccessPolicy.canJoinEventAsParticipant(member, hasExpertApprovedRole = false) is AccessCheckResult.Denied)
        assertEquals(AccessCheckResult.Allowed, MokAccessPolicy.canJoinEventAsParticipant(member, hasExpertApprovedRole = true))
        assertEquals(AccessCheckResult.Allowed, MokAccessPolicy.canJoinEventAsParticipant(adminSession(), hasExpertApprovedRole = false))
    }

    @Test
    fun generalPublicClubChatIsAccessibleWithoutClubMembershipApproval() {
        val member = userSession()
        val publicClubRoom = ChatRoom(
            id = "room_club_public",
            title = "باشگاه عمومی",
            roomType = "CLUB",
            scopeKey = "club_public"
        )
        val privateClubRoom = ChatRoom(
            id = "room_club_private",
            title = "کلوب تخصصی",
            roomType = "CLUB",
            scopeKey = "club_jazz"
        )
        assertEquals(
            AccessCheckResult.Allowed,
            MokAccessPolicy.canAccessSubscribedSpaceChat(member, publicClubRoom, emptyList(), nowMs)
        )
        assertTrue(
            MokAccessPolicy.canAccessSubscribedSpaceChat(member, privateClubRoom, emptyList(), nowMs) is AccessCheckResult.Denied
        )
    }
}
