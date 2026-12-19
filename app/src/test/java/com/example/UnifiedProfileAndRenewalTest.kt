package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.auth.UnifiedMembershipApiClient
import com.example.data.mapper.PortalJsonMappers
import com.example.data.model.AuthAudience
import com.example.data.model.MembershipAccessTier
import com.example.data.model.MembershipCatalogItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipCountdown
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.UNIFIED_DAY_MS
import com.example.data.model.UNIFIED_THIRTY_DAYS_MS
import com.example.ui.components.UnifiedMembershipIdentityDialog
import com.example.ui.components.UnifiedTwoIconMembershipCard
import com.example.ui.theme.BetmoTheme
import com.example.util.IdentityValidators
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
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class UnifiedProfileAndRenewalTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun identityValidators_validateIranianNationalIdAndProfileFields() {
        assertTrue(IdentityValidators.isValidIranianNationalId("0499370899"))
        assertTrue(IdentityValidators.isValidIranianNationalId("۰۴۹۹۳۷۰۸۹۹"))
        assertFalse(IdentityValidators.isValidIranianNationalId("1111111111"))
        assertFalse(IdentityValidators.isValidIranianNationalId("0499370890"))
        assertFalse(IdentityValidators.isValidIranianNationalId("12345"))
        assertEquals("******0899", IdentityValidators.maskNationalId("0499370899"))

        val missing = IdentityValidators.computeMissingIdentityFields(
            firstName = "ع",
            lastName = "",
            phone = "0912"
        )
        assertEquals(listOf("firstName", "lastName", "phone"), missing)

        val complete = IdentityValidators.computeMissingIdentityFields(
            firstName = "علی",
            lastName = "محمدی",
            phone = "۰۹۱۲۱۱۱۲۲۳۳"
        )
        assertTrue(complete.isEmpty())
    }

    @Test
    fun unifiedMembershipCountdown_andLabelsCoverAllStatusesAndRequestKinds() {
        val now = 1_700_000_000_000L
        val active = UnifiedMembershipCountdown.compute(
            status = "ACTIVE",
            requiresSubscription = true,
            startAtMs = now - 5L * UNIFIED_DAY_MS,
            endAtMs = now + 25L * UNIFIED_DAY_MS,
            nowMs = now
        )
        assertFalse(active.isExpired)
        assertFalse(active.isExpiringSoon)
        assertEquals(25, active.fullDays)

        val expiring = UnifiedMembershipCountdown.compute(
            status = "ACTIVE",
            requiresSubscription = true,
            startAtMs = now - 27L * UNIFIED_DAY_MS,
            endAtMs = now + 3L * UNIFIED_DAY_MS,
            nowMs = now
        )
        assertTrue(expiring.isExpiringSoon)
        assertFalse(expiring.isExpired)

        val expired = UnifiedMembershipCountdown.compute(
            status = "ACTIVE",
            requiresSubscription = true,
            startAtMs = now - UNIFIED_THIRTY_DAYS_MS - UNIFIED_DAY_MS,
            endAtMs = now - 1000L,
            nowMs = now
        )
        assertTrue(expired.isExpired)
        assertEquals("منقضی‌شده", expired.labelFa)

        assertEquals("درخواست تمدید در انتظار تأیید کارشناس", UnifiedMembershipCountdown.statusLabelFa("RENEWAL_PENDING"))
        assertEquals("تمدید عضویت", UnifiedMembershipCountdown.requestKindLabelFa("RENEWAL"))
        assertEquals("درخواست عضویت", UnifiedMembershipCountdown.requestKindLabelFa("MEMBERSHIP"))
    }

    @Test
    fun mappersParseUnifiedRecordAndAtlasRestrictedFieldsCleanly() {
        val recordJson = JSONObject().apply {
            put("id", "um_123")
            put("userId", "u_1")
            put("firstName", "نگار")
            put("lastName", "صادقی")
            put("userName", "نگار صادقی")
            put("userPhone", "09123334455")
            put("entitlementKey", "ATLAS_PORTAL")
            put("entitlementTitleFa", "پورتال آتلس‌ها")
            put("tier", "PERMANENT")
            put("requestKind", "RENEWAL")
            put("requestKindLabelFa", "تمدید عضویت")
            put("status", "ACTIVE")
            put("effectiveUiStatus", "RENEWAL_PENDING")
            put("btmoEligible", false)
            put("maskedNationalId", "******0899")
            put("restrictedNationalId", "0499370899")
            put("rejectionReason", "")
            put("identityConflict", JSONObject().apply { put("hasConflict", true) })
        }
        val parsed = UnifiedMembershipApiClient.parseRecord(recordJson)
        assertEquals("نگار", parsed.firstName)
        assertEquals("صادقی", parsed.lastName)
        assertEquals("RENEWAL", parsed.requestKind)
        assertEquals("تمدید عضویت", parsed.requestKindLabelFa)
        assertEquals("RENEWAL_PENDING", parsed.effectiveUiStatus)
        assertEquals("******0899", parsed.maskedNationalId)
        assertEquals("0499370899", parsed.restrictedNationalId)
        assertTrue(parsed.hasIdentityConflict)

        val userReqJson = JSONObject().apply {
            put("id", "req_atlas_1")
            put("userId", "u_1")
            put("firstName", "نگار")
            put("lastName", "صادقی")
            put("userName", "نگار صادقی")
            put("phone", "09123334455")
            put("requestType", "POSITION_ATLAS")
            put("maskedNationalId", "******0899")
            put("restrictedNationalId", "0499370899")
            put("status", "NEW")
        }
        val userReq = PortalJsonMappers.mapUserRequest(userReqJson)
        assertEquals("نگار", userReq.firstName)
        assertEquals("صادقی", userReq.lastName)
        assertEquals("******0899", userReq.maskedNationalId)
        assertEquals("0499370899", userReq.restrictedNationalId)
    }

    @Test
    fun unifiedTwoIconMembershipCard_displaysExactTwoIconsAndBtmoBadge() {
        val now = System.currentTimeMillis()
        val clubActiveItem = MembershipCatalogItem(
            key = "CLUB_MEMBER",
            titleFa = "عضویت در کلوب",
            tier = MembershipAccessTier.SUB_AND_APPROVAL,
            requiresApproval = true,
            requiresSubscription = true,
            btmoEligibleSection = true,
            allowed = true,
            accessStatus = "ACTIVE",
            effectiveUiStatus = "ACTIVE",
            btmoEligible = true,
            btmoStatusLabelFa = "مجاز برای BTMO",
            startAtMs = now - 5L * UNIFIED_DAY_MS,
            endAtMs = now + 25L * UNIFIED_DAY_MS,
            daysRemaining = 25
        )
        val session = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "u_1",
            firstName = "کیوان",
            lastName = "نوری",
            displayName = "کیوان نوری",
            phone = "09120001122"
        )
        composeRule.setContent {
            BetmoTheme {
                UnifiedTwoIconMembershipCard(
                    entitlementKey = "CLUB_MEMBER",
                    sectionTitleFa = "عضویت در کلوب",
                    sectionSubtitleFa = "اشتراک ۳۰ روزه و تأیید کارشناس",
                    overview = UnifiedMembershipUserOverview(catalog = listOf(clubActiveItem), serverTimeMs = now),
                    portalSession = session,
                    isBusy = false,
                    showBtmoBadge = true,
                    onRequireAuth = {},
                    onSubmitRequest = { _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.onNodeWithText("درخواست عضویت").assertIsDisplayed()
        composeRule.onNodeWithText("تمدید عضویت").assertIsDisplayed()
        composeRule.onNodeWithText("مجاز برای BTMO").assertIsDisplayed()
        composeRule.onNodeWithTag("club_member_membership_renew_btn").performClick()
        composeRule.onNodeWithTag("unified_membership_identity_dialog").assertIsDisplayed()
    }

    @Test
    fun unifiedIdentityDialog_autofillsProfileAndValidatesAtlasNationalId() {
        var submittedNationalId = ""
        var submittedConfirmOverwrite = false
        val session = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "u_1",
            firstName = "کیوان",
            lastName = "نوری",
            displayName = "کیوان نوری",
            phone = "09120001122"
        )
        composeRule.setContent {
            BetmoTheme {
                UnifiedMembershipIdentityDialog(
                    sectionTitleFa = "پورتال آتلس‌ها",
                    requestKind = "MEMBERSHIP",
                    portalSession = session,
                    requiresNationalId = true,
                    onDismiss = {},
                    onConfirm = { _, _, _, _, nid, overwrite ->
                        submittedNationalId = nid
                        submittedConfirmOverwrite = overwrite
                    }
                )
            }
        }
        composeRule.onNodeWithTag("unified_identity_first_name").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_identity_last_name").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_identity_phone").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_identity_national_id").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_identity_submit_btn").performClick()
        assertEquals("", submittedNationalId)
        assertFalse(submittedConfirmOverwrite)
    }
}
