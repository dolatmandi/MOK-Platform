package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AdminAuthClient
import com.example.data.model.AccessCheckResult
import com.example.data.model.AuthAudience
import com.example.data.model.MokAccessPolicy
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProfilePhotoItem
import com.example.data.model.ProfilePhotoUploadState
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.data.repository.PreferencesRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.BetmoTheme
import com.example.util.IdentityValidators
import com.example.util.ProfileImageProcessor
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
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
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IdentityAndProfileGalleryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun identityValidators_enforcesIranianNationalIdChecksumAndMobile() {
        assertEquals("09123456789", IdentityValidators.normalizeIranianMobile("+98 ۹۱۲۳۴۵۶۷۸۹"))
        assertTrue(IdentityValidators.isValidIranianMobile("۰۹۱۸۱۲۳۴۵۶۷"))
        assertFalse(IdentityValidators.isValidIranianMobile("02112345678"))
        assertFalse(IdentityValidators.isValidIranianMobile("0912345"))

        assertTrue(IdentityValidators.isValidIranianNationalId("1234567891"))
        assertTrue(IdentityValidators.isValidIranianNationalId("۰۰۱۲۳۴۵۶۷۹"))
        assertTrue(IdentityValidators.isValidIranianNationalId("3259876545"))
        assertFalse(IdentityValidators.isValidIranianNationalId("1234567890"))
        assertFalse(IdentityValidators.isValidIranianNationalId("1111111111"))
        assertFalse(IdentityValidators.isValidIranianNationalId("0000000000"))
        assertFalse(IdentityValidators.isValidIranianNationalId("12345"))

        assertEquals("123****891", IdentityValidators.maskNationalId("1234567891"))
        val missing = IdentityValidators.computeMissingIdentityFields(
            firstName = "علی",
            lastName = "",
            phone = "0912345",
            nationalId = "1234567890"
        )
        assertEquals(listOf("lastName", "phone", "nationalId"), missing)
    }

    @Test
    fun profileImageProcessor_compressesLargeBitmapToFullAndThumb() {
        val src = Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888)
        val rawBytes = ByteArrayOutputStream().use { out ->
            src.compress(Bitmap.CompressFormat.JPEG, 95, out)
            out.toByteArray()
        }
        val result = ProfileImageProcessor.processFromBytes(rawBytes)
        assertTrue(result.isSuccess)
        val processed = result.getOrThrow()
        assertTrue(processed.fullBytes.isNotEmpty())
        assertTrue(processed.thumbBytes.isNotEmpty())
        assertEquals("image/jpeg", processed.mimeType)
        assertTrue(processed.fullDataUri.startsWith("data:image/jpeg;base64,"))
        assertTrue(processed.thumbBase64.isNotEmpty())
    }

    @Test
    fun preferencesRepository_persistsNationalIdAndFivePhotosWithoutExposingInProfileMeta() {
        val primary = ProfilePhotoItem(
            id = "ph_1",
            imageUrl = "https://cdn.example.com/u1/full_1.jpg",
            thumbnailUrl = "https://cdn.example.com/u1/thumb_1.jpg",
            isPrimary = true,
            sortOrder = 0
        )
        val secondary = ProfilePhotoItem(
            id = "ph_2",
            imageUrl = "https://cdn.example.com/u1/full_2.jpg",
            thumbnailUrl = "https://cdn.example.com/u1/thumb_2.jpg",
            isPrimary = false,
            sortOrder = 1
        )
        val session = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "u_persist_1",
            firstName = "نگین",
            lastName = "کریمی",
            displayName = "نگین کریمی",
            phone = "09123456789",
            token = "jwt_persist_1",
            nationalId = "1234567891",
            identityComplete = true,
            profileMeta = mapOf("nationalId" to "1234567891", "city" to "کرمانشاه"),
            profilePhotos = listOf(primary, secondary)
        )
        val encoded = PreferencesRepository.encodePortalSession(session)
        assertFalse(JSONObject(encoded).getJSONObject("profileMeta").has("nationalId"))

        val decoded = PreferencesRepository.decodePortalSession(encoded)
        assertNotNull(decoded)
        requireNotNull(decoded)
        assertEquals("1234567891", decoded.nationalId)
        assertTrue(decoded.identityComplete)
        assertFalse(decoded.profileMeta.containsKey("nationalId"))
        assertEquals("کرمانشاه", decoded.profileMeta["city"])
        assertEquals(2, decoded.profilePhotos.size)
        assertEquals("https://cdn.example.com/u1/full_1.jpg", decoded.resolvedAvatarUrl)
    }

    @Test
    fun adminAuthClient_handlesProfilePhotosLifecycleAgainstServer() = runBlocking {
        val photosArray = JSONArray()
            .put(JSONObject().put("id", "p1").put("imageUrl", "/api/media/u1_1.jpg").put("thumbnailUrl", "/api/media/u1_1_t.jpg").put("isPrimary", true).put("sortOrder", 0))
            .put(JSONObject().put("id", "p2").put("imageUrl", "/api/media/u1_2.jpg").put("thumbnailUrl", "/api/media/u1_2_t.jpg").put("isPrimary", false).put("sortOrder", 1))

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/users/me/profile-photos") { ex ->
            val path = ex.requestURI.path
            when {
                path.endsWith("/primary") -> {
                    photosArray.getJSONObject(0).put("isPrimary", false)
                    photosArray.getJSONObject(1).put("isPrimary", true)
                }
                ex.requestMethod.equals("DELETE", ignoreCase = true) -> {
                    photosArray.remove(0)
                    photosArray.getJSONObject(0).put("isPrimary", true)
                }
            }
            val body = JSONObject()
                .put("ok", true)
                .put("avatarUrl", photosArray.getJSONObject(0).getString("imageUrl"))
                .put("photos", photosArray)
                .toString()
                .toByteArray()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val primaryRes = AdminAuthClient.setPrimaryProfilePhoto(
                token = "jwt_test",
                photoId = "p2",
                overrideBaseUrl = baseUrl
            )
            assertTrue(primaryRes.isSuccess)
            assertEquals(2, primaryRes.getOrThrow().photos.size)
            assertTrue(primaryRes.getOrThrow().photos[1].isPrimary)

            val deleteRes = AdminAuthClient.deleteProfilePhoto(
                token = "jwt_test",
                photoId = "p1",
                overrideBaseUrl = baseUrl
            )
            assertTrue(deleteRes.isSuccess)
            assertEquals(1, deleteRes.getOrThrow().photos.size)
            assertTrue(deleteRes.getOrThrow().photos[0].isPrimary)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun authScreen_registerValidatesMandatoryNationalIdAndMobile() {
        var registerRequestCount = 0
        var lastSubmittedNationalId = ""
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/auth/register") { ex ->
            registerRequestCount += 1
            val reqText = ex.requestBody.bufferedReader().readText()
            val reqJson = JSONObject(reqText)
            lastSubmittedNationalId = reqJson.optString("nationalId")
            val resp = JSONObject()
                .put("ok", true)
                .put("token", "user_jwt_reg")
                .put(
                    "user",
                    JSONObject()
                        .put("id", "u_new_1")
                        .put("firstName", reqJson.optString("firstName"))
                        .put("lastName", reqJson.optString("lastName"))
                        .put("displayName", "${reqJson.optString("firstName")} ${reqJson.optString("lastName")}")
                        .put("phone", reqJson.optString("phone"))
                        .put("nationalId", lastSubmittedNationalId)
                        .put("identityComplete", true)
                        .put("role", "USER")
                )
                .toString()
                .toByteArray()
            ex.sendResponseHeaders(201, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            var authenticatedSession: PortalAuthSession? = null

            composeRule.setContent {
                BetmoTheme(reduceMotion = true) {
                    AuthScreen(
                        overrideBaseUrl = baseUrl,
                        organizations = SeedData.defaultOrganizations,
                        initialRegisterMode = true,
                        onAuthenticated = { authenticatedSession = it },
                        onContinueAsVisitor = {}
                    )
                }
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("register_first_name_input").performScrollTo().performTextInput("آرمان")
            composeRule.onNodeWithTag("register_last_name_input").performScrollTo().performTextInput("رضایی")
            composeRule.onNodeWithTag("user_phone_input").performScrollTo().performTextInput("09123456789")
            composeRule.onNodeWithTag("register_national_id_input").performScrollTo().performTextInput("1234567890")
            composeRule.onNodeWithTag("user_password_input").performScrollTo().performTextInput("Secret123")
            composeRule.onNodeWithTag("register_confirm_password_input").performScrollTo().performTextInput("Secret123")
            composeRule.onNodeWithTag("user_auth_submit_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Invalid mod-11 National ID must block registration locally before network submission
            assertEquals(0, registerRequestCount)
            assertNull(authenticatedSession)

            // Replace with valid mod-11 National ID -> submits to backend and authenticates
            composeRule.onNodeWithTag("register_national_id_input").performScrollTo().performTextClearance()
            composeRule.onNodeWithTag("register_national_id_input").performTextInput("1234567891")
            composeRule.onNodeWithTag("user_auth_submit_button").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) { authenticatedSession != null }

            assertEquals(1, registerRequestCount)
            assertEquals("1234567891", lastSubmittedNationalId)
            assertEquals("1234567891", authenticatedSession?.nationalId)
            assertTrue(authenticatedSession?.hasCompleteIdentity == true)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun profileScreen_rendersGalleryLimitMaskedNationalIdAndIncompleteBanner() {
        val fivePhotos = (1..5).map { idx ->
            ProfilePhotoItem(
                id = "ph_$idx",
                imageUrl = "https://cdn.example.com/p$idx.jpg",
                thumbnailUrl = "https://cdn.example.com/t$idx.jpg",
                isPrimary = idx == 1,
                sortOrder = idx - 1
            )
        }
        val sessionState = mutableStateOf(
            PortalAuthSession(
                authenticated = true,
                userId = "u_gallery",
                username = "sepehr_mok",
                publicUsername = "sepehr_mok",
                firstName = "سپهر",
                lastName = "اکبری",
                displayName = "سپهر اکبری",
                phone = "09123456789",
                nationalId = "1234567891",
                identityComplete = true,
                avatarUrl = "data:image/png;base64,iVBORw0KGgo=",
                profilePhotos = fivePhotos
            )
        )
        val uploadState = mutableStateOf<ProfilePhotoUploadState>(ProfilePhotoUploadState.Idle)
        var retried = false
        var deletedAvatar = false

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                ProfileScreen(
                    portalSession = sessionState.value,
                    organizations = SeedData.defaultOrganizations,
                    contactSettings = SeedData.defaultContactSettings,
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
                    profilePhotoUploadState = uploadState.value,
                    onSetSingleAvatarUri = {},
                    onDeleteSingleAvatar = { deletedAvatar = true },
                    onUpdatePublicUsername = { _, done -> done(true, null) },
                    onRetryProfilePhotoUpload = { retried = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Complete identity -> incomplete banner hidden; National ID masked; @username displayed; internal ID hidden from ordinary users
        assertEquals(0, composeRule.onAllNodesWithTag("profile_incomplete_identity_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("profile_photos_gallery_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("u_gallery", substring = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("profile_public_username_badge").assertIsDisplayed()
        composeRule.onAllNodesWithText("@sepehr_mok").apply {
            assertTrue(fetchSemanticsNodes().isNotEmpty())
        }
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_public_username_value"))
        composeRule.onNodeWithTag("profile_public_username_value").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_national_id_value"))
        composeRule.onNodeWithText("123****891").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_national_id_toggle_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1234567891").assertIsDisplayed()

        // Tap avatar -> Telegram-style avatar options dialog with View, Change, Save, Share, Delete
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_avatar_box"))
        composeRule.onNodeWithTag("profile_avatar_box").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_avatar_options_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_action_view").assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_action_change").assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_action_save").assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_action_share").assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_action_delete").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("avatar_action_delete_confirm").performClick()
        composeRule.waitForIdle()
        assertTrue(deletedAvatar)

        // Show upload error & retry trigger
        uploadState.value = ProfilePhotoUploadState.Error("خطا در آپلود", canRetry = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_photo_retry_btn"))
        composeRule.onNodeWithTag("profile_photo_retry_btn").performClick()
        assertTrue(retried)

        // Incomplete identity session shows alert banner
        sessionState.value = sessionState.value.copy(
            nationalId = "",
            identityComplete = false
        )
        uploadState.value = ProfilePhotoUploadState.Idle
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_screen_list").performScrollToNode(hasTestTag("profile_incomplete_identity_banner"))
        composeRule.onNodeWithTag("profile_incomplete_identity_banner").assertIsDisplayed()
    }

    @Test
    fun domainRegression_organizationsForumAccessAdminRevocationAndManifestPlayPolicy() {
        // 1. Exactly 4 consolidated organization categories and musician alias normalization + showcase video config intact
        val sectorKeys = SeedData.defaultOrganizations.map { it.resolvedSectorKey() }.toSet()
        assertEquals(setOf("STUDENT_SCHOOL", "UNIVERSITY", "CIVIC", "MUSICIANS"), sectorKeys)
        assertEquals(
            "MUSICIANS",
            OrganizationItem(id = "org_independent", sectorKey = "INDEPENDENT").resolvedSectorKey()
        )
        assertTrue(SeedData.defaultBtmoShowcaseConfig.introVideoTitle.isNotBlank())

        // 2. Private team forum gating
        val ordinaryUser = PortalAuthSession(
            authenticated = true,
            userId = "u_plain",
            role = UserRole.USER
        )
        assertTrue(MokAccessPolicy.canAccessTeamForum(ordinaryUser, emptySet()) is AccessCheckResult.Denied)
        assertTrue(MokAccessPolicy.canAccessTeamForum(ordinaryUser, setOf("u_plain")) is AccessCheckResult.Allowed)

        // 3. Admin session fail-close on revoked/invalid token state
        val revokedJson = PreferencesRepository.encodePortalSession(
            PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.ADMIN,
                userId = "adm_revoked",
                role = UserRole.ADMIN,
                token = ""
            )
        )
        val restored = PreferencesRepository.decodePortalSession(revokedJson)
        assertTrue(restored == null || !restored.isAdminSession)

        // 4. Play Creator Track Policy: no broad storage permissions in AndroidManifest.xml
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(requested.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(requested.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(requested.contains("android.permission.READ_MEDIA_VIDEO"))
    }
}
