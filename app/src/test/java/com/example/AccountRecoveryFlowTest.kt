package com.example

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.model.RecoveryVerificationBundle
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.BetmoTheme
import com.sun.net.httpserver.HttpServer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountRecoveryFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var server: HttpServer
    private lateinit var baseUrl: String
    private var scenarioMode: String = "NORMAL"

    @Before
    fun setupServer() {
        scenarioMode = "NORMAL"
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/auth/recovery/verify-identity") { exchange ->
            val raw = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
            val body = JSONObject(raw)
            val stepUp = body.optString("stepUpFullName", "")

            when {
                scenarioMode == "LOCKOUT" -> {
                    val resp = JSONObject().apply {
                        put("ok", false)
                        put("error", "RECOVERY_TEMP_BLOCKED")
                        put("message", "تعداد تلاش‌های بازیابی بیش از حد مجاز است. لطفاً ۶۰۰ ثانیه صبر کنید.")
                        put("retryAfterSeconds", 600)
                    }.toString().toByteArray(Charsets.UTF_8)
                    exchange.responseHeaders.add("Content-Type", "application/json")
                    exchange.sendResponseHeaders(429, resp.size.toLong())
                    exchange.responseBody.use { it.write(resp) }
                }
                scenarioMode == "STEP_UP" && stepUp.isBlank() -> {
                    val resp = JSONObject().apply {
                        put("ok", false)
                        put("error", "STEP_UP_REQUIRED")
                        put("requiresStepUp", true)
                        put("challengeType", "FULL_NAME")
                        put("message", "لطفاً نام و نام خانوادگی ثبت‌شده خود را وارد کنید.")
                    }.toString().toByteArray(Charsets.UTF_8)
                    exchange.responseHeaders.add("Content-Type", "application/json")
                    exchange.sendResponseHeaders(428, resp.size.toLong())
                    exchange.responseBody.use { it.write(resp) }
                }
                else -> {
                    val resp = JSONObject().apply {
                        put("ok", true)
                        put("authenticated", true)
                        put("token", "rec_jwt_token_123")
                        put("user", JSONObject().apply {
                            put("id", "u_original_42")
                            put("userId", "u_original_42")
                            put("username", "09123456789")
                            put("firstName", "سارا")
                            put("lastName", "کریمی")
                            put("fullName", "سارا کریمی")
                            put("displayName", "سارا کریمی")
                            put("phone", "09123456789")
                            put("phoneVerified", true)
                            put("role", "USER")
                            put("avatarUrl", "https://cdn.example.com/sara.jpg")
                        })
                        put("restoredSectionMemberships", JSONArray().apply {
                            put(JSONObject().apply {
                                put("id", "sec_club_a")
                                put("userId", "u_original_42")
                                put("sectionType", "CLUB")
                                put("sectionId", "club_a")
                                put("sectionTitle", "باشگاه الف")
                                put("status", "ACTIVE")
                            })
                            put(JSONObject().apply {
                                put("id", "sec_org_b")
                                put("userId", "u_original_42")
                                put("sectionType", "ORGANIZATION")
                                put("sectionId", "org_b")
                                put("sectionTitle", "تشکل ب")
                                put("status", "PENDING")
                            })
                            put(JSONObject().apply {
                                put("id", "sec_house_d")
                                put("userId", "u_original_42")
                                put("sectionType", "HOUSE")
                                put("sectionId", "house_d")
                                put("sectionTitle", "خانه د")
                                put("status", "SUSPENDED")
                            })
                        })
                    }.toString().toByteArray(Charsets.UTF_8)
                    exchange.responseHeaders.add("Content-Type", "application/json")
                    exchange.sendResponseHeaders(200, resp.size.toLong())
                    exchange.responseBody.use { it.write(resp) }
                }
            }
        }
        server.createContext("/api/auth/recovery/identity-change-request") { exchange ->
            val raw = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
            val body = JSONObject(raw)
            val resp = JSONObject().apply {
                put("ok", true)
                put("id", "idchg_99")
                put("oldPhone", body.optString("oldPhone"))
                put("newPhone", body.optString("newPhone"))
                put("requestedFirstName", body.optString("firstName"))
                put("requestedLastName", body.optString("lastName"))
                put("claimedFullName", "${body.optString("firstName")} ${body.optString("lastName")}".trim())
                put("reason", body.optString("reason"))
                put("status", "PENDING")
            }.toString().toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(201, resp.size.toLong())
            exchange.responseBody.use { it.write(resp) }
        }
        server.start()
        baseUrl = "http://127.0.0.1:${server.address.port}"
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    @Test
    fun passwordlessRecovery_preservesOriginalUserId_restoresSections_andNeverExposesNationalId() {
        var recovered: RecoveryVerificationBundle? = null

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AuthScreen(
                    overrideBaseUrl = baseUrl,
                    organizations = SeedData.defaultOrganizations,
                    onAuthenticated = {},
                    onRecoveredBundle = { recovered = it },
                    onContinueAsVisitor = {}
                )
            }
        }

        composeRule.onNodeWithTag("forgot_password_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("recovery_phone_input").performTextInput("09123456789")
        composeRule.onNodeWithTag("recovery_national_id_input").performTextInput("1234567891")
        composeRule.onNodeWithTag("recovery_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) { recovered != null }
        val bundle = recovered!!
        assertEquals("u_original_42", bundle.session.userId)
        assertEquals("سارا کریمی", bundle.session.displayName)
        assertEquals("", bundle.session.nationalId)
        assertEquals(3, bundle.restoredSectionMemberships.size)
        assertEquals(SectionType.CLUB, bundle.restoredSectionMemberships[0].sectionType)
        assertEquals(SectionMembershipStatus.ACTIVE, bundle.restoredSectionMemberships[0].status)
        assertEquals(SectionMembershipStatus.PENDING, bundle.restoredSectionMemberships[1].status)
        assertEquals(SectionMembershipStatus.SUSPENDED, bundle.restoredSectionMemberships[2].status)

        composeRule.onAllNodesWithText("1234567891", substring = true).fetchSemanticsNodes().let {
            assertTrue("National ID must never be rendered in recovery confirmation text", it.isEmpty())
        }
    }

    @Test
    fun recoveryStepUpChallenge_andLockoutBanner_behaveSafely() {
        scenarioMode = "STEP_UP"
        var recovered: RecoveryVerificationBundle? = null

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AuthScreen(
                    overrideBaseUrl = baseUrl,
                    organizations = SeedData.defaultOrganizations,
                    onAuthenticated = {},
                    onRecoveredBundle = { recovered = it },
                    onContinueAsVisitor = {}
                )
            }
        }

        composeRule.onNodeWithTag("forgot_password_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("recovery_phone_input").performTextInput("09123456789")
        composeRule.onNodeWithTag("recovery_national_id_input").performTextInput("1234567891")
        composeRule.onNodeWithTag("recovery_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("recovery_step_up_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("recovery_step_up_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recovery_step_up_input").performScrollTo().performTextInput("سارا کریمی")
        composeRule.onNodeWithTag("recovery_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) { recovered != null }
        assertNotNull(recovered)
        assertEquals("u_original_42", recovered!!.session.userId)
    }

    @Test
    fun recoveryRateLimitLockout_showsLockoutBannerAndNeverExposesNationalId() {
        scenarioMode = "LOCKOUT"

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AuthScreen(
                    overrideBaseUrl = baseUrl,
                    organizations = SeedData.defaultOrganizations,
                    onAuthenticated = {},
                    onContinueAsVisitor = {}
                )
            }
        }

        composeRule.onNodeWithTag("forgot_password_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("recovery_phone_input").performTextInput("09123456789")
        composeRule.onNodeWithTag("recovery_national_id_input").performTextInput("1234567891")
        composeRule.onNodeWithTag("recovery_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("recovery_lockout_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("recovery_lockout_banner").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("1234567891", substring = true).fetchSemanticsNodes().let { nodes ->
            val nonInputLeaks = nodes.filter { !it.config.contains(SemanticsProperties.EditableText) }
            assertTrue("National ID must never be leaked on error/lockout text", nonInputLeaks.isEmpty())
        }
    }

    @Test
    fun identityChangeTab_submitsAdminReviewRequest() {
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AuthScreen(
                    overrideBaseUrl = baseUrl,
                    organizations = SeedData.defaultOrganizations,
                    onAuthenticated = {},
                    onContinueAsVisitor = {}
                )
            }
        }

        composeRule.onNodeWithTag("forgot_password_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("recovery_tab_identity_change").performClick()
        composeRule.onNodeWithTag("identity_change_old_phone_input").performScrollTo().performTextInput("09120000001")
        composeRule.onNodeWithTag("identity_change_new_phone_input").performScrollTo().performTextInput("09120000002")
        composeRule.onNodeWithTag("identity_change_first_name_input").performScrollTo().performTextInput("امیر")
        composeRule.onNodeWithTag("identity_change_last_name_input").performScrollTo().performTextInput("رضایی")
        composeRule.onNodeWithTag("identity_change_national_id_input").performScrollTo().performTextInput("1234567891")
        composeRule.onNodeWithTag("identity_change_reason_input").performScrollTo().performTextInput("تعویض سیم‌کارت")
        composeRule.onNodeWithTag("identity_change_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("idchg_99", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("identity_change_result_text").performScrollTo().assertIsDisplayed()
    }
}
