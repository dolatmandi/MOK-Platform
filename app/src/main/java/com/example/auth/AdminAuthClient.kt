package com.example.auth

import com.example.BuildConfig
import com.example.data.mapper.AdminCrmJsonMappers
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AdminTicketDetail
import com.example.data.model.AdminTicketsPage
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.AudioModerationAction
import com.example.data.model.AudioParticipantRole
import com.example.data.model.AudioRoomAccessLevel
import com.example.data.model.AudioRoomItem
import com.example.data.model.AudioRoomJoinBundle
import com.example.data.model.AudioRoomParticipant
import com.example.data.model.AudioRoomStatus
import com.example.data.model.AuthAudience
import com.example.data.model.BackendAdminAccount
import com.example.data.model.ChairRegistration
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.CrmFilterQuery
import com.example.data.model.CrmMemberDetail
import com.example.data.model.CrmMembersPage
import com.example.data.model.EventCategory
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.IdentityChangeRequestItem
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OunBaManConfig
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProfilePhotoItem
import com.example.data.model.RecoveryAuditLogItem
import com.example.data.model.RecoveryVerificationBundle
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipBundle
import com.example.data.model.SectionMembershipCounts
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SfuIceServerConfig
import com.example.data.model.SfuJoinCredentials
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TicketFilterQuery
import com.example.data.model.UserPosition
import com.example.data.model.UserRequest
import com.example.data.model.UserRole
import com.example.data.mapper.PortalJsonMappers
import com.example.util.IdentityValidators
import com.example.util.ServerClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder

class BackendHttpException(
    val statusCode: Int,
    val errorCode: String = "",
    message: String,
    val requiresStepUp: Boolean = false,
    val challengeType: String = "",
    val retryAfterSeconds: Int = 0
) : IllegalStateException(message)

object AdminAuthClient {

    const val DEFAULT_PRIMARY_BACKEND_URL = "http://5.160.203.192:8080"
    private const val PRIMARY_BACKEND_HOST = "5.160.203.192"

    fun baseUrlOrNull(overrideBaseUrl: String? = null): String? {
        val rawCandidate = (overrideBaseUrl ?: BuildConfig.ADMIN_AUTH_URL).trim().trimEnd('/')
        val resolvedRaw = if (overrideBaseUrl == null &&
            (rawCandidate.isBlank() || rawCandidate.equals("NOT_CONFIGURED", ignoreCase = true))
        ) {
            DEFAULT_PRIMARY_BACKEND_URL
        } else {
            rawCandidate
        }
        if (resolvedRaw.isBlank() || resolvedRaw.equals("NOT_CONFIGURED", ignoreCase = true)) return null
        val uri = runCatching { URI(resolvedRaw) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val isPrimaryBackendHost = scheme == "http" && host == PRIMARY_BACKEND_HOST
        val isLocalDebugHost = BuildConfig.DEBUG &&
            scheme == "http" &&
            (host == "10.0.2.2" || host == "localhost" || host == "127.0.0.1")
        return if (scheme == "https" || isPrimaryBackendHost || isLocalDebugHost) resolvedRaw else null
    }

    fun isConfigured(overrideBaseUrl: String? = null): Boolean = baseUrlOrNull(overrideBaseUrl) != null

    // --- REGULAR USER & AMBASSADOR ENDPOINTS ---

    suspend fun registerUser(
        firstName: String,
        lastName: String,
        phone: String,
        password: String,
        confirmPassword: String,
        organizationId: String = "",
        position: String = "PUBLIC",
        ageGroup: String = "",
        primaryInstrument: String = "",
        goalSummary: String = "",
        profileMeta: Map<String, String> = emptyMap(),
        role: String = "USER",
        nationalId: String = "",
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(
                IllegalStateException("نشانی سرور احراز هویت ثبت نشده است. لطفاً ADMIN_AUTH_URL را در Secrets تنظیم کنید.")
            )
        val normalizedPhone = IdentityValidators.normalizeIranianMobile(phone) ?: phone.trim()
        val normalizedNid = IdentityValidators.normalizeNationalId(
            nationalId.ifBlank { profileMeta["nationalId"].orEmpty() }
        )
        val cleanMeta = profileMeta.filterKeys {
            !it.equals("nationalId", ignoreCase = true) && !it.equals("national_id", ignoreCase = true)
        }
        val body = JSONObject().apply {
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            put("phone", normalizedPhone)
            if (normalizedNid.isNotBlank()) put("nationalId", normalizedNid)
            put("password", password)
            put("confirmPassword", confirmPassword)
            if (role.isNotBlank()) put("role", role.trim())
            if (organizationId.isNotBlank()) put("organizationId", organizationId.trim())
            if (position.isNotBlank()) put("position", position.trim())
            if (ageGroup.isNotBlank()) put("ageGroup", ageGroup.trim())
            if (primaryInstrument.isNotBlank()) put("primaryInstrument", primaryInstrument.trim())
            if (goalSummary.isNotBlank()) put("goalSummary", goalSummary.trim())
            if (cleanMeta.isNotEmpty()) put("profileMeta", JSONObject(cleanMeta))
        }
        requestJson("POST", "$baseUrl/api/auth/register", body, token = null).map { json ->
            parseUserSession(json, baseUrl = baseUrl)
        }
    }

    suspend fun updateOwnProfile(
        token: String,
        firstName: String,
        lastName: String,
        ageGroup: String,
        primaryInstrument: String,
        goalSummary: String,
        profileMeta: Map<String, String> = emptyMap(),
        phone: String? = null,
        nationalId: String? = null,
        position: String? = null,
        organizationId: String? = null,
        role: String? = null,
        angelsStatus: String? = null,
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            put("ageGroup", ageGroup.trim())
            put("primaryInstrument", primaryInstrument.trim())
            put("goalSummary", goalSummary.trim())
            put("profileMeta", JSONObject(profileMeta))
            if (phone != null) put("phone", phone.trim())
            if (nationalId != null) put("nationalId", nationalId.trim())
            if (position != null) put("position", position.trim())
            if (organizationId != null) put("organizationId", organizationId.trim())
            if (role != null) put("role", role.trim())
            if (angelsStatus != null) put("angelsStatus", angelsStatus.trim())
        }
        requestJson("PATCH", "$baseUrl/api/users/me/profile", body, token = token).map { json ->
            if (json.optString("audience").equals("admin", ignoreCase = true) ||
                (json.optString("username").isNotBlank() && json.optString("id").isBlank())
            ) {
                parseAdminSession(json, fallbackUsername = json.optString("username", ""), baseUrl = baseUrl).let { parsed ->
                    if (parsed.token.isBlank()) parsed.copy(token = token) else parsed
                }
            } else {
                parseUserSession(json, fallbackToken = token, baseUrl = baseUrl)
            }
        }
    }

    suspend fun adminUpdateUserProfile(
        token: String,
        targetUserIdOrPhone: String,
        firstName: String,
        lastName: String,
        phone: String? = null,
        nationalId: String? = null,
        position: String? = null,
        organizationId: String? = null,
        role: String? = null,
        angelsStatus: String? = null,
        ageGroup: String? = null,
        primaryInstrument: String? = null,
        goalSummary: String? = null,
        profileMeta: Map<String, String> = emptyMap(),
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            if (phone != null) put("phone", phone.trim())
            if (nationalId != null) put("nationalId", nationalId.trim())
            if (position != null) put("position", position.trim())
            if (organizationId != null) put("organizationId", organizationId.trim())
            if (role != null) put("role", role.trim())
            if (angelsStatus != null) put("angelsStatus", angelsStatus.trim())
            if (ageGroup != null) put("ageGroup", ageGroup.trim())
            if (primaryInstrument != null) put("primaryInstrument", primaryInstrument.trim())
            if (goalSummary != null) put("goalSummary", goalSummary.trim())
            if (profileMeta.isNotEmpty()) put("profileMeta", JSONObject(profileMeta))
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/users/${URLEncoder.encode(targetUserIdOrPhone.trim(), "UTF-8")}/profile",
            body,
            token = token
        ).map { json ->
            parseUserSession(json, baseUrl = baseUrl)
        }
    }

    suspend fun loginUser(
        phone: String,
        password: String,
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(
                IllegalStateException("نشانی سرور احراز هویت ثبت نشده است. لطفاً ADMIN_AUTH_URL را در Secrets تنظیم کنید.")
            )
        val body = JSONObject().apply {
            put("phone", phone.trim())
            put("password", password)
        }
        requestJson("POST", "$baseUrl/api/auth/login", body, token = null).map { json ->
            parseUserSession(json, baseUrl = baseUrl)
        }
    }

    suspend fun requestPasswordRecovery(
        phone: String,
        overrideBaseUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(
                IllegalStateException("نشانی سرور بازیابی رمز عبور ثبت نشده است (ADMIN_AUTH_URL). لطفاً از پشتیبانی MOK کمک بگیرید.")
            )
        val body = JSONObject().put("phone", phone.trim())
        requestJson("POST", "$baseUrl/api/auth/password-recovery/request", body, token = null).map { json ->
            json.optString("message").ifBlank {
                "درخواست بازیابی رمز عبور در سرور ثبت شد."
            }
        }
    }

    // --- ADMIN / OWNER SEPARATED AUTH ENDPOINTS ---

    suspend fun loginAdmin(
        username: String,
        password: String,
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(
                IllegalStateException("نشانی سرور احراز هویت مدیر در تنظیمات برنامه ثبت نشده است.")
            )
        val body = JSONObject().apply {
            put("username", username.trim())
            put("password", password)
        }
        requestJson("POST", "$baseUrl/api/admin/login", body, token = null).map { json ->
            parseAdminSession(json, fallbackUsername = username.trim(), baseUrl = baseUrl)
        }
    }

    suspend fun changePassword(
        token: String,
        newPassword: String,
        confirmPassword: String,
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val body = JSONObject().apply {
            put("newPassword", newPassword)
            put("confirmPassword", confirmPassword)
        }
        requestJson("POST", "$baseUrl/api/admin/change-password", body, token = token).map { json ->
            parseAdminSession(json, fallbackUsername = json.optString("username", ""), baseUrl = baseUrl)
        }
    }

    suspend fun logoutAllSessions(
        token: String,
        currentSession: PortalAuthSession,
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        requestJson("POST", "$baseUrl/api/admin/logout-all", JSONObject(), token = token).map { json ->
            currentSession.copy(
                token = json.optString("token", currentSession.token),
                tokenVersion = json.optLong("tokenVersion", currentSession.tokenVersion + 1L)
            )
        }
    }

    suspend fun listAdmins(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<List<BackendAdminAccount>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        requestJson("GET", "$baseUrl/api/admin/admins", payload = null, token = token).map { json ->
            val arr = json.optJSONArray("admins") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val permsArr = obj.optJSONArray("permissions") ?: JSONArray()
                    val perms = buildList {
                        for (j in 0 until permsArr.length()) {
                            permsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                    add(
                        BackendAdminAccount(
                            username = obj.optString("username"),
                            role = obj.optString("role", "Content Manager"),
                            permissions = perms,
                            mustChangePassword = obj.optBoolean("mustChangePassword", false),
                            createdAt = obj.optString("createdAt"),
                            managedOrganizationId = obj.optString("managedOrganizationId", obj.optString("managed_organization_id", "")),
                            displayTitle = obj.optString("displayTitle", obj.optString("display_title", "")),
                            firstName = obj.optString("firstName", ""),
                            lastName = obj.optString("lastName", ""),
                            phone = obj.optString("phone", ""),
                            nationalCode = obj.optString("nationalCode", ""),
                            membershipCategory = obj.optString("membershipCategory", ""),
                            userLevel = obj.optString("userLevel", ""),
                            membershipStatus = obj.optString("membershipStatus", "ACTIVE"),
                            notes = obj.optString("notes", ""),
                            linkedUserId = obj.optString("linkedUserId", ""),
                            accountSource = obj.optString("accountSource", "ADMIN_ACCOUNT"),
                            isRevoked = obj.optBoolean("isRevoked", obj.optBoolean("is_revoked", false))
                        )
                    )
                }
            }
        }
    }

    suspend fun createAdmin(
        token: String,
        username: String,
        password: String,
        role: String,
        permissions: List<String>,
        managedOrganizationId: String = "",
        displayTitle: String = "",
        firstName: String = "",
        lastName: String = "",
        phone: String = "",
        nationalCode: String = "",
        membershipCategory: String = "",
        userLevel: String = "",
        membershipStatus: String = "ACTIVE",
        notes: String = "",
        overrideBaseUrl: String? = null
    ): Result<BackendAdminAccount> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val body = JSONObject().apply {
            put("username", username.trim())
            put("password", password)
            put("role", role)
            put("permissions", JSONArray(permissions))
            if (managedOrganizationId.isNotBlank()) put("managedOrganizationId", managedOrganizationId.trim())
            if (displayTitle.isNotBlank()) put("displayTitle", displayTitle.trim())
            if (firstName.isNotBlank()) put("firstName", firstName.trim())
            if (lastName.isNotBlank()) put("lastName", lastName.trim())
            if (phone.isNotBlank()) put("phone", phone.trim())
            if (nationalCode.isNotBlank()) put("nationalCode", nationalCode.trim())
            if (membershipCategory.isNotBlank()) put("membershipCategory", membershipCategory.trim())
            if (userLevel.isNotBlank()) put("userLevel", userLevel.trim())
            if (membershipStatus.isNotBlank()) put("membershipStatus", membershipStatus.trim())
            if (notes.isNotBlank()) put("notes", notes.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/admins", body, token = token).map { obj ->
            val permsArr = obj.optJSONArray("permissions") ?: JSONArray()
            val perms = buildList {
                for (j in 0 until permsArr.length()) {
                    permsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            BackendAdminAccount(
                username = obj.optString("username", username.trim()),
                role = obj.optString("role", role),
                permissions = perms,
                mustChangePassword = obj.optBoolean("mustChangePassword", true),
                managedOrganizationId = obj.optString("managedOrganizationId", managedOrganizationId),
                displayTitle = obj.optString("displayTitle", displayTitle),
                firstName = obj.optString("firstName", firstName),
                lastName = obj.optString("lastName", lastName),
                phone = obj.optString("phone", phone),
                nationalCode = obj.optString("nationalCode", nationalCode),
                membershipCategory = obj.optString("membershipCategory", membershipCategory),
                userLevel = obj.optString("userLevel", userLevel),
                membershipStatus = obj.optString("membershipStatus", membershipStatus),
                notes = obj.optString("notes", notes),
                isRevoked = obj.optBoolean("isRevoked", false)
            )
        }
    }

    suspend fun updateAdminRole(
        token: String,
        targetUsername: String,
        newRole: String,
        permissions: List<String>? = null,
        managedOrganizationId: String? = null,
        displayTitle: String? = null,
        isRevoked: Boolean? = null,
        firstName: String? = null,
        lastName: String? = null,
        phone: String? = null,
        nationalCode: String? = null,
        membershipCategory: String? = null,
        userLevel: String? = null,
        membershipStatus: String? = null,
        notes: String? = null,
        overrideBaseUrl: String? = null
    ): Result<BackendAdminAccount> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val body = JSONObject().apply {
            put("role", newRole)
            if (permissions != null) put("permissions", JSONArray(permissions))
            if (managedOrganizationId != null) put("managedOrganizationId", managedOrganizationId.trim())
            if (displayTitle != null) put("displayTitle", displayTitle.trim())
            if (isRevoked != null) put("isRevoked", isRevoked)
            if (firstName != null) put("firstName", firstName.trim())
            if (lastName != null) put("lastName", lastName.trim())
            if (phone != null) put("phone", phone.trim())
            if (nationalCode != null) put("nationalCode", nationalCode.trim())
            if (membershipCategory != null) put("membershipCategory", membershipCategory.trim())
            if (userLevel != null) put("userLevel", userLevel.trim())
            if (membershipStatus != null) put("membershipStatus", membershipStatus.trim())
            if (notes != null) put("notes", notes.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/admins/${URLEncoder.encode(targetUsername.trim(), "UTF-8")}",
            body,
            token = token
        ).map { obj ->
            val permsArr = obj.optJSONArray("permissions") ?: JSONArray()
            val perms = buildList {
                for (j in 0 until permsArr.length()) {
                    permsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            BackendAdminAccount(
                username = obj.optString("username", targetUsername),
                role = obj.optString("role", newRole),
                permissions = perms,
                mustChangePassword = false,
                managedOrganizationId = obj.optString("managedOrganizationId", managedOrganizationId.orEmpty()),
                displayTitle = obj.optString("displayTitle", displayTitle.orEmpty()),
                firstName = obj.optString("firstName", firstName.orEmpty()),
                lastName = obj.optString("lastName", lastName.orEmpty()),
                phone = obj.optString("phone", phone.orEmpty()),
                nationalCode = obj.optString("nationalCode", nationalCode.orEmpty()),
                membershipCategory = obj.optString("membershipCategory", membershipCategory.orEmpty()),
                userLevel = obj.optString("userLevel", userLevel.orEmpty()),
                membershipStatus = obj.optString("membershipStatus", membershipStatus ?: "ACTIVE"),
                notes = obj.optString("notes", notes.orEmpty()),
                isRevoked = obj.optBoolean("isRevoked", isRevoked ?: false)
            )
        }
    }

    suspend fun removeAdmin(
        token: String,
        targetUsername: String,
        preserveUserAccount: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val encoded = URLEncoder.encode(targetUsername.trim(), "UTF-8")
        requestJson(
            "DELETE",
            "$baseUrl/api/admin/admins/$encoded?preserveUser=$preserveUserAccount",
            payload = null,
            token = token
        )
    }

    suspend fun updateOwnAdminProfile(
        token: String,
        displayTitle: String,
        firstName: String,
        lastName: String,
        phone: String,
        nationalCode: String,
        membershipCategory: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val body = JSONObject().apply {
            put("displayTitle", displayTitle.trim())
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            put("phone", phone.trim())
            put("nationalCode", nationalCode.trim())
            put("membershipCategory", membershipCategory.trim())
        }
        requestJson("PATCH", "$baseUrl/api/admin/me/profile", body, token = token)
    }

    suspend fun listUsers(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<List<AppUser>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور ثبت نشده است."))
        requestJson("GET", "$baseUrl/api/admin/users", payload = null, token = token).map { json ->
            val arr = json.optJSONArray("users") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val uid = obj.optString("userId").ifBlank { obj.optString("id") }
                    add(
                        AppUser(
                            id = uid,
                            userId = uid,
                            name = obj.optString("fullName", obj.optString("name", "")),
                            phone = obj.optString("phone", ""),
                            role = obj.optString("role", "USER"),
                            angelsStatus = obj.optString("angelsStatus", "NONE"),
                            angelsColorGroup = obj.optString("angelsColorGroup", "NONE"),
                            organizationId = obj.optString("organizationId", ""),
                            position = obj.optString("position", "PUBLIC"),
                            permissions = obj.optString("permissions", ""),
                            managedOrganizationId = obj.optString("managedOrganizationId", ""),
                            displayTitle = obj.optString("displayTitle", ""),
                            isRevoked = obj.optBoolean("isRevoked", false)
                        )
                    )
                }
            }
        }
    }

    suspend fun setUserRole(
        token: String,
        userId: String,
        role: String,
        managedOrganizationId: String = "",
        displayTitle: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور ثبت نشده است."))
        val body = JSONObject().apply {
            put("role", role)
            if (managedOrganizationId.isNotBlank()) put("managedOrganizationId", managedOrganizationId.trim())
            if (displayTitle.isNotBlank()) put("displayTitle", displayTitle.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/users/${URLEncoder.encode(userId.trim(), "UTF-8")}/role",
            body,
            token = token
        )
    }

    suspend fun setUserAngelsStatus(
        token: String,
        userId: String,
        angelsStatus: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور ثبت نشده است."))
        val body = JSONObject().put("angelsStatus", angelsStatus)
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/users/${URLEncoder.encode(userId.trim(), "UTF-8")}/angels",
            body,
            token = token
        )
    }

    suspend fun attemptUnauthorizedRoleEscalation(
        userToken: String,
        targetRole: String = "Owner",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("role", targetRole) }
        requestJson("POST", "$baseUrl/api/users/me/role", body, token = userToken)
    }

    suspend fun submitPortalRequest(
        token: String,
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        organizationId: String = "",
        participantRole: String = "",
        instrument: String = "",
        overrideBaseUrl: String? = null
    ): Result<UserRequest> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("userName", userName.trim())
            put("phone", phone.trim())
            put("requestType", requestType)
            put("targetTitle", targetTitle.trim())
            put("description", description.trim())
            if (organizationId.isNotBlank()) put("organizationId", organizationId.trim())
            if (participantRole.isNotBlank()) put("participantRole", participantRole.trim())
            if (instrument.isNotBlank()) put("instrument", instrument.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/requests", body, token = token).map { obj ->
            UserRequest(
                id = obj.optString("id"),
                userId = obj.optString("userId"),
                userName = obj.optString("userName", userName),
                phone = obj.optString("phone", phone),
                requestType = obj.optString("requestType", requestType),
                targetTitle = obj.optString("targetTitle", targetTitle),
                description = obj.optString("description", description),
                organizationId = obj.optString("organizationId", organizationId),
                participantRole = obj.optString("participantRole", participantRole),
                instrument = obj.optString("instrument", instrument),
                status = obj.optString("status", "NEW")
            )
        }
    }

    suspend fun listRequests(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<List<UserRequest>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/portal/requests", payload = null, token = token).map { json ->
            PortalJsonMappers.mapUserRequests(json.optJSONArray("requests") ?: JSONArray())
        }
    }

    suspend fun updateRequestStatus(
        token: String,
        requestId: String,
        status: String,
        reviewNotes: String = "",
        assignedTo: String = "",
        overrideBaseUrl: String? = null
    ): Result<UserRequest> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("status", status.trim())
            if (reviewNotes.isNotBlank()) put("reviewNotes", reviewNotes.trim())
            if (assignedTo.isNotBlank()) put("assignedTo", assignedTo.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/requests/${URLEncoder.encode(requestId.trim(), "UTF-8")}",
            body,
            token = token
        ).map { obj ->
            PortalJsonMappers.mapUserRequest(obj)
        }
    }

    suspend fun submitAmbassadorReferral(
        token: String,
        candidateName: String,
        candidatePhone: String,
        organizationId: String,
        instrument: String,
        notes: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("candidateName", candidateName.trim())
            put("candidatePhone", candidatePhone.trim())
            put("organizationId", organizationId.trim())
            put("instrument", instrument.trim())
            put("notes", notes.trim())
        }
        requestJson("POST", "$baseUrl/api/ambassador/requests", body, token = token)
    }

    suspend fun acceptChatRules(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("POST", "$baseUrl/api/portal/chat/accept-rules", JSONObject(), token = token)
    }

    suspend fun postChatMessage(
        token: String,
        roomId: String,
        messageType: String,
        text: String,
        attachmentUrl: String = "",
        replyToId: String = "",
        replyPreview: String = "",
        attachmentName: String = "",
        attachmentSizeBytes: Long = 0L,
        attachmentMime: String = "",
        durationSec: Int = 0,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("roomId", roomId.trim())
            put("messageType", messageType)
            put("text", text.trim())
            if (attachmentUrl.isNotBlank()) put("attachmentUrl", attachmentUrl.trim())
            if (replyToId.isNotBlank()) put("replyToId", replyToId.trim())
            if (replyPreview.isNotBlank()) put("replyPreview", replyPreview.trim())
            if (attachmentName.isNotBlank()) put("attachmentName", attachmentName.trim())
            if (attachmentSizeBytes > 0L) put("attachmentSizeBytes", attachmentSizeBytes)
            if (attachmentMime.isNotBlank()) put("attachmentMime", attachmentMime.trim())
            if (durationSec > 0) put("durationSec", durationSec)
        }
        requestJson("POST", "$baseUrl/api/portal/chat/messages", body, token = token)
    }

    data class ProfilePhotosResult(
        val photos: List<ProfilePhotoItem>,
        val avatarUrl: String
    )

    private fun resolveServerMediaUrl(rawUrl: String, baseUrl: String?): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("/") && !baseUrl.isNullOrBlank()) {
            "${baseUrl.trimEnd('/')}$trimmed"
        } else {
            trimmed
        }
    }

    private fun parseProfilePhotos(arr: JSONArray?, baseUrl: String? = null): List<ProfilePhotoItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val po = arr.optJSONObject(i) ?: continue
                val imgUrl = resolveServerMediaUrl(po.optString("imageUrl", po.optString("image_url", "")), baseUrl)
                if (imgUrl.isBlank()) continue
                val thumbRaw = po.optString("thumbnailUrl", po.optString("thumbnail_url", ""))
                val thumbUrl = resolveServerMediaUrl(thumbRaw.ifBlank { imgUrl }, baseUrl)
                add(
                    ProfilePhotoItem(
                        id = po.optString("id", ""),
                        userId = po.optString("userId", po.optString("user_id", "")),
                        imageUrl = imgUrl,
                        thumbnailUrl = thumbUrl.ifBlank { imgUrl },
                        mimeType = po.optString("mimeType", po.optString("mime_type", "image/jpeg")),
                        width = po.optInt("width", 0),
                        height = po.optInt("height", 0),
                        sizeBytes = po.optLong("sizeBytes", po.optLong("size_bytes", 0L)),
                        sortOrder = po.optInt("sortOrder", po.optInt("sort_order", i)),
                        isPrimary = po.optBoolean("isPrimary", po.optBoolean("is_primary", false)),
                        createdAt = po.optString("createdAt", po.optString("created_at", ""))
                    )
                )
            }
        }.sortedBy { it.sortOrder }
    }

    suspend fun fetchProfilePhotos(
        token: String,
        userIdOrMe: String = "me",
        overrideBaseUrl: String? = null
    ): Result<ProfilePhotosResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val targetPath = if (userIdOrMe.isBlank() || userIdOrMe == "me") {
            "$baseUrl/api/users/me/profile-photos"
        } else {
            "$baseUrl/api/users/${URLEncoder.encode(userIdOrMe.trim(), "UTF-8")}/profile-photos"
        }
        requestJson("GET", targetPath, payload = null, token = token).map { obj ->
            val photos = parseProfilePhotos(obj.optJSONArray("photos"), baseUrl)
            val avatar = resolveServerMediaUrl(obj.optString("avatarUrl", ""), baseUrl)
                .ifBlank { photos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            ProfilePhotosResult(photos = photos, avatarUrl = avatar)
        }
    }

    suspend fun addProfilePhoto(
        token: String,
        fileName: String,
        mimeType: String,
        fullBase64: String,
        thumbBase64: String = "",
        thumbMimeType: String = mimeType,
        width: Int = 0,
        height: Int = 0,
        setAsPrimary: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<ProfilePhotosResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("fileName", fileName.trim().ifBlank { "profile_photo.jpg" })
            put("mimeType", mimeType.trim().ifBlank { "image/jpeg" })
            put("base64Data", fullBase64)
            if (thumbBase64.isNotBlank()) put("thumbBase64Data", thumbBase64)
            if (thumbMimeType.isNotBlank()) put("thumbMimeType", thumbMimeType)
            if (width > 0) put("width", width)
            if (height > 0) put("height", height)
            put("setAsPrimary", setAsPrimary)
        }
        requestJson("POST", "$baseUrl/api/users/me/profile-photos", body, token = token).map { obj ->
            val photos = parseProfilePhotos(obj.optJSONArray("photos"), baseUrl)
            val avatar = resolveServerMediaUrl(obj.optString("avatarUrl", ""), baseUrl)
                .ifBlank { photos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            ProfilePhotosResult(photos = photos, avatarUrl = avatar)
        }
    }

    suspend fun replaceProfilePhoto(
        token: String,
        photoId: String,
        fileName: String,
        mimeType: String,
        fullBase64: String,
        thumbBase64: String = "",
        thumbMimeType: String = mimeType,
        width: Int = 0,
        height: Int = 0,
        overrideBaseUrl: String? = null
    ): Result<ProfilePhotosResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("fileName", fileName.trim().ifBlank { "profile_photo.jpg" })
            put("mimeType", mimeType.trim().ifBlank { "image/jpeg" })
            put("base64Data", fullBase64)
            if (thumbBase64.isNotBlank()) put("thumbBase64Data", thumbBase64)
            if (thumbMimeType.isNotBlank()) put("thumbMimeType", thumbMimeType)
            if (width > 0) put("width", width)
            if (height > 0) put("height", height)
        }
        requestJson(
            "PUT",
            "$baseUrl/api/users/me/profile-photos/${URLEncoder.encode(photoId.trim(), "UTF-8")}/replace",
            body,
            token = token
        ).map { obj ->
            val photos = parseProfilePhotos(obj.optJSONArray("photos"), baseUrl)
            val avatar = resolveServerMediaUrl(obj.optString("avatarUrl", ""), baseUrl)
                .ifBlank { photos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            ProfilePhotosResult(photos = photos, avatarUrl = avatar)
        }
    }

    suspend fun setPrimaryProfilePhoto(
        token: String,
        photoId: String,
        overrideBaseUrl: String? = null
    ): Result<ProfilePhotosResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "PATCH",
            "$baseUrl/api/users/me/profile-photos/${URLEncoder.encode(photoId.trim(), "UTF-8")}/primary",
            JSONObject(),
            token = token
        ).map { obj ->
            val photos = parseProfilePhotos(obj.optJSONArray("photos"), baseUrl)
            val avatar = resolveServerMediaUrl(obj.optString("avatarUrl", ""), baseUrl)
                .ifBlank { photos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            ProfilePhotosResult(photos = photos, avatarUrl = avatar)
        }
    }

    suspend fun deleteProfilePhoto(
        token: String,
        photoId: String,
        overrideBaseUrl: String? = null
    ): Result<ProfilePhotosResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "DELETE",
            "$baseUrl/api/users/me/profile-photos/${URLEncoder.encode(photoId.trim(), "UTF-8")}",
            payload = null,
            token = token
        ).map { obj ->
            val photos = parseProfilePhotos(obj.optJSONArray("photos"), baseUrl)
            val avatar = resolveServerMediaUrl(obj.optString("avatarUrl", ""), baseUrl)
                .ifBlank { photos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            ProfilePhotosResult(photos = photos, avatarUrl = avatar)
        }
    }

    suspend fun uploadPortalMedia(
        token: String,
        folder: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        roomId: String = "",
        ticketId: String = "",
        overrideBaseUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        val body = JSONObject().apply {
            put("folder", folder.trim().ifBlank { "chat" })
            put("fileName", fileName.trim().ifBlank { "media.bin" })
            put("mimeType", mimeType.trim().ifBlank { "application/octet-stream" })
            put("base64Data", encoded)
            if (roomId.isNotBlank()) put("roomId", roomId.trim())
            if (ticketId.isNotBlank()) put("ticketId", ticketId.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/media/upload", body, token = token).map { obj ->
            val rawUrl = obj.optString("url", "")
            resolveServerMediaUrl(rawUrl, baseUrl)
        }
    }

    suspend fun deletePortalMedia(
        token: String,
        mediaUrlOrId: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val marker = "/api/portal/media/"
        val rawId = when {
            mediaUrlOrId.contains(marker) -> mediaUrlOrId.substringAfter(marker).substringBefore("?").substringBefore("#").trim()
            else -> mediaUrlOrId.trim()
        }
        if (rawId.isBlank() || rawId.contains("/") || rawId.contains("..")) {
            return@withContext Result.failure(IllegalArgumentException("شناسه فایل رسانه معتبر نیست."))
        }
        requestJson(
            "DELETE",
            "$baseUrl/api/portal/media/${URLEncoder.encode(rawId, "UTF-8")}",
            payload = null,
            token = token
        )
    }

    suspend fun sendPresenceHeartbeat(
        token: String,
        roomId: String = "",
        overrideBaseUrl: String? = null
    ): Result<List<com.example.data.model.OnlinePresenceUser>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().put("roomId", roomId.trim())
        requestJson("POST", "$baseUrl/api/portal/presence/heartbeat", body, token = token).map { json ->
            parseOnlineUsers(json.optJSONArray("users") ?: JSONArray())
        }
    }

    suspend fun getOnlinePresence(
        token: String? = null,
        roomId: String = "",
        overrideBaseUrl: String? = null
    ): Result<List<com.example.data.model.OnlinePresenceUser>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val suffix = if (roomId.isNotBlank()) "?roomId=${URLEncoder.encode(roomId.trim(), "UTF-8")}" else ""
        requestJson("GET", "$baseUrl/api/portal/presence$suffix", payload = null, token = token).map { json ->
            parseOnlineUsers(json.optJSONArray("users") ?: JSONArray())
        }
    }

    suspend fun toggleChatMessageReaction(
        token: String,
        messageId: String,
        reactionKey: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().put("reactionKey", reactionKey.trim().uppercase())
        requestJson(
            "POST",
            "$baseUrl/api/portal/chat/messages/${URLEncoder.encode(messageId.trim(), "UTF-8")}/react",
            body,
            token = token
        )
    }

    suspend fun adminSetChatRoomStatus(
        token: String,
        roomId: String,
        active: Boolean,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/chat/rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}",
            JSONObject().put("active", active),
            token = token
        )
    }

    suspend fun adminUpsertChatBan(
        token: String,
        roomId: String,
        userId: String,
        userName: String = "",
        banned: Boolean = false,
        muted: Boolean = false,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("userId", userId.trim())
            put("userName", userName.trim())
            put("banned", banned)
            put("muted", muted)
            put("reason", reason.trim())
        }
        requestJson(
            "POST",
            "$baseUrl/api/admin/chat/rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}/bans",
            body,
            token = token
        )
    }

    suspend fun adminDeleteChatMessage(
        token: String,
        messageId: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "DELETE",
            "$baseUrl/api/admin/chat/messages/${URLEncoder.encode(messageId.trim(), "UTF-8")}",
            payload = null,
            token = token
        )
    }

    suspend fun getAdminChatOversight(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/chat/oversight", payload = null, token = token)
    }

    private fun parseOnlineUsers(arr: JSONArray): List<com.example.data.model.OnlinePresenceUser> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val uid = o.optString("userId", "").trim()
            if (uid.isBlank()) continue
            add(
                com.example.data.model.OnlinePresenceUser(
                    userId = uid,
                    displayName = o.optString("displayName", uid),
                    role = o.optString("role", "USER"),
                    roomId = o.optString("roomId", ""),
                    lastSeenMs = o.optLong("lastSeenMs", 0L)
                )
            )
        }
    }

    suspend fun createChatRoom(
        token: String,
        title: String,
        roomType: String,
        scopeKey: String,
        memberIds: List<String> = emptyList(),
        description: String = "",
        overrideBaseUrl: String? = null
    ): Result<ChatRoom> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("title", title.trim())
            put("roomType", roomType)
            put("scopeKey", scopeKey.trim())
            put("memberIds", JSONArray(memberIds))
            if (description.isNotBlank()) put("description", description.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/chat/rooms", body, token = token).map { obj ->
            ChatRoom(
                id = obj.optString("id"),
                title = obj.optString("title", title),
                roomType = obj.optString("room_type", obj.optString("roomType", roomType)),
                scopeKey = obj.optString("scope_key", obj.optString("scopeKey", scopeKey)),
                description = obj.optString("description", description),
                createdBy = obj.optString("created_by", obj.optString("createdBy", ""))
            )
        }
    }

    suspend fun manageChatRoomMembers(
        token: String,
        roomId: String,
        addUserId: String = "",
        removeUserId: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (addUserId.isNotBlank()) put("addUserId", addUserId.trim())
            if (removeUserId.isNotBlank()) put("removeUserId", removeUserId.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/portal/chat/rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}/members",
            body,
            token = token
        )
    }

    suspend fun markChatMessagesRead(
        token: String,
        roomId: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("PATCH", "$baseUrl/api/portal/chat/messages/read", JSONObject().put("roomId", roomId.trim()), token = token)
    }

    suspend fun reportChatViolation(
        token: String,
        roomId: String,
        messageId: String,
        reportedUserId: String,
        reason: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("roomId", roomId.trim())
            put("messageId", messageId.trim())
            put("reportedUserId", reportedUserId.trim())
            put("reason", reason.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/chat/reports", body, token = token)
    }

    suspend fun submitGroupProduction(
        token: String,
        title: String,
        membersSummary: String,
        organizationId: String,
        organizationTitle: String,
        activityType: String,
        genre: String,
        neededInstruments: String,
        projectDetails: String,
        rehearsalVenue: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("title", title.trim())
            put("membersSummary", membersSummary.trim())
            put("organizationId", organizationId.trim())
            put("organizationTitle", organizationTitle.trim())
            put("activityType", activityType.trim())
            put("genre", genre.trim())
            put("neededInstruments", neededInstruments.trim())
            put("projectDetails", projectDetails.trim())
            put("rehearsalVenue", rehearsalVenue.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/group-productions", body, token = token)
    }

    suspend fun listMemberships(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<List<OrganizationMembershipItem>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/portal/memberships", payload = null, token = token).map { json ->
            val arr = json.optJSONArray("memberships") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        OrganizationMembershipItem(
                            id = obj.optString("id"),
                            userId = obj.optString("userId", obj.optString("user_id", "")),
                            userName = obj.optString("userName", obj.optString("user_name", "")),
                            userPhone = obj.optString("userPhone", obj.optString("user_phone", "")),
                            organizationId = obj.optString("organizationId", obj.optString("organization_id", "")),
                            trackKey = obj.optString("trackKey", obj.optString("track_key", "PUBLIC")),
                            subUnit = obj.optString("subUnit", obj.optString("sub_unit", "")),
                            status = obj.optString("status", "PENDING")
                        )
                    )
                }
            }
        }
    }

    suspend fun requestOrgMembership(
        token: String,
        organizationId: String,
        trackKey: String = "PUBLIC",
        subUnit: String = "",
        overrideBaseUrl: String? = null
    ): Result<OrganizationMembershipItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("organizationId", organizationId.trim())
            put("trackKey", trackKey.trim().ifBlank { "PUBLIC" })
            if (subUnit.isNotBlank()) put("subUnit", subUnit.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/memberships", body, token = token).map { obj ->
            OrganizationMembershipItem(
                id = obj.optString("id"),
                userId = obj.optString("userId", obj.optString("user_id", "")),
                organizationId = obj.optString("organizationId", obj.optString("organization_id", organizationId)),
                trackKey = obj.optString("trackKey", obj.optString("track_key", trackKey)),
                subUnit = obj.optString("subUnit", obj.optString("sub_unit", subUnit)),
                status = obj.optString("status", "PENDING")
            )
        }
    }

    suspend fun updateMembershipStatus(
        token: String,
        membershipId: String,
        status: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().put("status", status)
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/memberships/${URLEncoder.encode(membershipId.trim(), "UTF-8")}",
            body,
            token = token
        )
    }

    suspend fun upsertCmsItem(
        token: String,
        collection: String,
        item: JSONObject,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("POST", "$baseUrl/api/portal/cms/$collection", item, token = token)
    }

    suspend fun deleteCmsItem(
        token: String,
        collection: String,
        id: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "DELETE",
            "$baseUrl/api/portal/cms/${URLEncoder.encode(collection.trim(), "UTF-8")}/${URLEncoder.encode(id.trim(), "UTF-8")}",
            payload = null,
            token = token
        )
    }

    suspend fun fetchCurrentSession(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        if (token.isBlank()) {
            return@withContext Result.failure(BackendHttpException(401, "AUTH_REQUIRED", "نشست فعالی وجود ندارد."))
        }
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/auth/session", payload = null, token = token).map { json ->
            val userObj = json.optJSONObject("user")
            val rawUserId = userObj?.optString("id", "").orEmpty().ifBlank { json.optString("userId", "") }
            val hasPhoneIdentity = userObj?.optString("phone", "").orEmpty().isNotBlank() ||
                json.optString("phone", "").isNotBlank()
            val isUsernameOnlyAdmin = json.optString("audience").equals("admin", ignoreCase = true) &&
                (rawUserId.startsWith("admin:") || (!hasPhoneIdentity && userObj == null))
            if (isUsernameOnlyAdmin) {
                parseAdminSession(json, fallbackUsername = json.optString("username", json.optString("phone", "")), baseUrl = baseUrl).let { parsed ->
                    if (parsed.token.isBlank()) parsed.copy(token = token) else parsed
                }
            } else {
                parseUserSession(json, fallbackToken = token, baseUrl = baseUrl)
            }
        }
    }

    suspend fun fetchPortalSync(
        token: String? = null,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/portal/sync", payload = null, token = token?.takeIf { it.isNotBlank() })
    }

    private fun parseProfileMeta(vararg sources: JSONObject?): Map<String, String> {
        val metaObj = sources.firstNotNullOfOrNull { src ->
            src?.optJSONObject("profileMeta") ?: src?.optJSONObject("profile_meta")
        } ?: return emptyMap()
        return buildMap {
            val keys = metaObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k.equals("nationalId", ignoreCase = true) || k.equals("national_id", ignoreCase = true)) {
                    continue
                }
                val v = metaObj.optString(k, "")
                if (v.isNotBlank() && !v.equals("null", ignoreCase = true)) {
                    put(k, v)
                }
            }
        }
    }

    private fun parseUserSession(
        json: JSONObject,
        fallbackToken: String = "",
        baseUrl: String? = null
    ): PortalAuthSession {
        val userObj = json.optJSONObject("user") ?: json
        val firstName = userObj.optString("firstName", json.optString("firstName", ""))
        val lastName = userObj.optString("lastName", json.optString("lastName", ""))
        val fullName = userObj.optString(
            "fullName",
            json.optString("fullName", "$firstName $lastName".trim())
        ).ifBlank { "کاربر MOK" }
        val rawRoleStr = userObj.optString("role", json.optString("role", "USER"))
        val rawRole = UserRole.fromRaw(rawRoleStr)
        val phoneVerified = userObj.optBoolean("phoneVerified", json.optBoolean("phoneVerified", false))
        val isRevoked = userObj.optBoolean("isRevoked", json.optBoolean("isRevoked", false))
        val serverAudience = json.optString("audience", userObj.optString("audience", "user"))
        val grantedAdminAudience = serverAudience.equals("admin", ignoreCase = true) &&
            rawRole.isManagementRole &&
            phoneVerified &&
            !isRevoked
        // Fail-closed: never elevate regular/unverified accounts to management role on client.
        val effectiveRole = if (rawRole.isManagementRole && !grantedAdminAudience) {
            UserRole.USER
        } else {
            rawRole
        }
        val effectiveAudience = if (grantedAdminAudience) AuthAudience.ADMIN else AuthAudience.USER
        val permsArr = json.optJSONArray("permissions") ?: userObj.optJSONArray("permissions") ?: JSONArray()
        val perms = if (grantedAdminAudience) {
            buildList {
                for (i in 0 until permsArr.length()) {
                    permsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        } else {
            emptyList()
        }
        val angelsStatus = AngelsStatus.fromRaw(userObj.optString("angelsStatus", json.optString("angelsStatus", "NONE")))
        val angelsColor = AngelsColorGroup.fromRaw(userObj.optString("angelsColorGroup", json.optString("angelsColorGroup", "NONE")))
        val position = UserPosition.fromRaw(userObj.optString("position", json.optString("position", "PUBLIC")))
        val phone = userObj.optString("phone", json.optString("phone", ""))
        val managedOrgId = userObj.optString("managedOrganizationId", json.optString("managedOrganizationId", ""))
        val displayTitle = userObj.optString("displayTitle", json.optString("displayTitle", ""))
        val profileMeta = parseProfileMeta(userObj, json)
        val rawNationalId = userObj.optString("nationalId", json.optString("nationalId", ""))
            .ifBlank { userObj.optString("national_id", json.optString("national_id", "")) }
            .ifBlank { userObj.optJSONObject("profileMeta")?.optString("nationalId").orEmpty() }
            .ifBlank { json.optJSONObject("profileMeta")?.optString("nationalId").orEmpty() }
        val profilePhotos = parseProfilePhotos(
            userObj.optJSONArray("profilePhotos") ?: json.optJSONArray("profilePhotos"),
            baseUrl = baseUrl
        )
        val rawAvatar = userObj.optString("avatarUrl", json.optString("avatarUrl", profileMeta["avatarUrl"].orEmpty()))
        val resolvedAvatar = resolveServerMediaUrl(rawAvatar, baseUrl)
            .ifBlank { profilePhotos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            .ifBlank { profilePhotos.firstOrNull()?.imageUrl.orEmpty() }
        val serverMissingArr = userObj.optJSONArray("missingIdentityFields") ?: json.optJSONArray("missingIdentityFields")
        val missingFields = if (serverMissingArr != null) {
            buildList {
                for (i in 0 until serverMissingArr.length()) {
                    serverMissingArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        } else {
            IdentityValidators.computeMissingIdentityFields(
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                nationalId = rawNationalId,
                isAdminSession = grantedAdminAudience
            )
        }
        val identityComplete = if (userObj.has("identityComplete") || json.has("identityComplete")) {
            userObj.optBoolean("identityComplete", json.optBoolean("identityComplete", missingFields.isEmpty()))
        } else {
            missingFields.isEmpty()
        }
        return PortalAuthSession(
            authenticated = true,
            audience = effectiveAudience,
            userId = userObj.optString("id", userObj.optString("userId", json.optString("userId", ""))),
            displayName = displayTitle.ifBlank { fullName },
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            phoneVerified = phoneVerified,
            username = if (grantedAdminAudience) json.optString("username", phone) else "",
            role = effectiveRole,
            roleLabel = effectiveRole.persianLabel,
            angelsStatus = angelsStatus,
            angelsColorGroup = angelsColor,
            studentVerified = userObj.optBoolean("studentVerified", json.optBoolean("studentVerified", effectiveRole == UserRole.STUDENT)),
            membershipApplied = userObj.optBoolean("membershipApplied", json.optBoolean("membershipApplied", false)),
            organizationId = userObj.optString("organizationId", managedOrgId),
            position = position,
            chatRulesAccepted = userObj.optBoolean("chatRulesAccepted", grantedAdminAudience),
            permissions = perms,
            mustChangePassword = json.optBoolean("mustChangePassword", false),
            token = json.optString("token", "").ifBlank { fallbackToken },
            tokenVersion = json.optLong("tokenVersion", 1L),
            managedOrganizationId = managedOrgId,
            displayTitle = displayTitle,
            isRevoked = isRevoked,
            ageGroup = userObj.optString("ageGroup", json.optString("ageGroup", "")),
            primaryInstrument = userObj.optString("primaryInstrument", json.optString("primaryInstrument", "")),
            goalSummary = userObj.optString("goalSummary", json.optString("goalSummary", "")),
            profileMeta = profileMeta,
            avatarUrl = resolvedAvatar,
            nationalId = rawNationalId,
            identityComplete = identityComplete,
            missingIdentityFields = missingFields,
            profilePhotos = profilePhotos
        )
    }

    data class PortalConfigBundle(
        val ounBaMan: OunBaManConfig? = null,
        val registrationForm: RegistrationFormConfig? = null,
        val homeEventsDisplayConfig: HomeEventsDisplayConfig? = null,
        val eventCategories: List<EventCategory>? = null,
        val clubPublicPrograms: List<com.example.data.model.ClubPublicProgram>? = null,
        val clinicProblems: List<com.example.data.model.MusicClinicProblemAxis>? = null,
        val houseSubscriptionConfigs: List<com.example.data.model.HouseSubscriptionConfig>? = null,
        val clubSubscriptionConfigs: List<com.example.data.model.ClubSubscriptionConfig>? = null,
        val spaceMemberships: List<com.example.data.model.SpaceSubscriptionMember>? = null,
        val clubExecutiveRequests: List<com.example.data.model.ClubExecutiveRequest>? = null,
        val managedHallBanners: List<com.example.data.model.ManagedHallBanner>? = null,
        val btmoShowcaseConfig: com.example.data.model.BtmoShowcaseConfig? = null,
        val bargRizanArchiveVideos: List<com.example.data.model.BargRizanArchiveVideo>? = null,
        val chairMetaConfigs: List<com.example.data.model.ChairMetaConfig>? = null,
        val eventBannerConfigs: List<com.example.data.model.EventBannerConfig>? = null,
        val eventCalendarEntries: List<com.example.data.model.EventCalendarEntry>? = null,
        val debateTopicConfig: com.example.data.model.DebateTopicConfig? = null,
        val debateParticipants: List<com.example.data.model.DebateParticipantRecord>? = null,
        val ounBaManViewpoints: List<com.example.data.model.OunBaManViewpoint>? = null,
        val ounBaManNeeds: List<com.example.data.model.OunBaManNeedItem>? = null,
        val eventRegistrations: List<com.example.data.model.EventRegistrationApplication>? = null,
        val cardThemeConfig: com.example.ui.theme.MokCardThemeConfig? = null
    )

    suspend fun fetchServerTime(overrideBaseUrl: String? = null): Result<Long> =
        withContext(Dispatchers.IO) {
            val baseUrl = baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            requestJson("GET", "$baseUrl/api/time", payload = null, token = null).map { json ->
                val serverMs = json.optLong("serverEpochMs", 0L)
                    .takeIf { it > 0L } ?: json.optLong("serverNowMs", 0L)
                if (serverMs > 0L) ServerClock.syncFromServerEpoch(serverMs)
                serverMs
            }
        }

    fun parsePortalConfigBundle(obj: JSONObject): PortalConfigBundle {
        val serverNow = obj.optLong("serverNowMs", 0L)
        if (serverNow > 0L) ServerClock.syncFromServerEpoch(serverNow)
        return PortalConfigBundle(
            ounBaMan = PortalJsonMappers.mapOunBaManConfig(obj.optJSONObject("oun_ba_man_config")),
            registrationForm = PortalJsonMappers.mapRegistrationFormConfig(obj.optJSONObject("registration_form_config")),
            homeEventsDisplayConfig = PortalJsonMappers.mapHomeEventsDisplayConfig(obj.optJSONObject("mok_events_display_config")),
            eventCategories = PortalJsonMappers.mapEventCategoriesFromConfig(obj.optJSONObject("mok_event_categories"))
                .takeIf { it.isNotEmpty() },
            clubPublicPrograms = obj.optJSONObject("mok_club_public_programs")?.let {
                PortalJsonMappers.mapClubPublicPrograms(it)
            },
            clinicProblems = obj.optJSONObject("mok_clinic_problems")?.let {
                PortalJsonMappers.mapMusicClinicProblems(it)
            }?.takeIf { it.isNotEmpty() },
            houseSubscriptionConfigs = obj.optJSONObject("mok_house_subscriptions")?.let {
                PortalJsonMappers.mapHouseSubscriptionConfigs(it)
            },
            clubSubscriptionConfigs = obj.optJSONObject("mok_club_subscriptions")?.let {
                PortalJsonMappers.mapClubSubscriptionConfigs(it)
            },
            spaceMemberships = obj.optJSONObject("mok_space_memberships")?.let {
                PortalJsonMappers.mapSpaceMemberships(it)
            },
            clubExecutiveRequests = obj.optJSONObject("mok_club_executive_requests")?.let {
                PortalJsonMappers.mapClubExecutiveRequests(it)
            },
            managedHallBanners = obj.optJSONObject("mok_managed_halls")?.let {
                PortalJsonMappers.mapManagedHallBanners(it)
            },
            btmoShowcaseConfig = PortalJsonMappers.mapBtmoShowcaseConfig(obj.optJSONObject("mok_btmo_showcase")),
            bargRizanArchiveVideos = obj.optJSONObject("mok_barg_rizan_videos")?.let {
                PortalJsonMappers.mapBargRizanArchiveVideos(it)
            },
            chairMetaConfigs = obj.optJSONObject("mok_chairs_meta")?.let {
                PortalJsonMappers.mapChairMetaConfigs(it)
            },
            eventBannerConfigs = obj.optJSONObject("mok_events_banners")?.let {
                PortalJsonMappers.mapEventBannerConfigs(it)
            },
            eventCalendarEntries = obj.optJSONObject("mok_event_calendar_entries")?.let {
                PortalJsonMappers.mapEventCalendarEntries(it)
            },
            debateTopicConfig = PortalJsonMappers.mapDebateTopicConfig(obj.optJSONObject("mok_debate_topic_config")),
            debateParticipants = obj.optJSONObject("mok_debate_participants")?.let {
                PortalJsonMappers.mapDebateParticipants(it)
            },
            ounBaManViewpoints = obj.optJSONObject("mok_oun_ba_man_viewpoints")?.let {
                PortalJsonMappers.mapOunBaManViewpoints(it)
            },
            ounBaManNeeds = obj.optJSONObject("mok_oun_ba_man_needs")?.let {
                PortalJsonMappers.mapOunBaManNeeds(it)
            },
            eventRegistrations = obj.optJSONObject("mok_event_registrations")?.let {
                PortalJsonMappers.mapEventRegistrations(it)
            },
            cardThemeConfig = run {
                val dedicated = com.example.ui.theme.MokCardThemeConfig.fromJson(
                    obj.optJSONObject("mok_card_theme_config")
                )
                val embedded = com.example.ui.theme.MokCardThemeConfig.fromJson(
                    obj.optJSONObject("mok_btmo_showcase")?.optJSONObject("cardThemeConfig")
                )
                when {
                    dedicated == null -> embedded
                    embedded == null -> dedicated
                    dedicated.updatedAtEpochMs >= embedded.updatedAtEpochMs -> dedicated
                    else -> embedded
                }
            }
        )
    }

    suspend fun fetchFullPortalConfig(overrideBaseUrl: String? = null): Result<PortalConfigBundle> =
        withContext(Dispatchers.IO) {
            val baseUrl = baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            requestJson("GET", "$baseUrl/api/portal/config", payload = null, token = null).map { obj ->
                parsePortalConfigBundle(obj)
            }
        }

    suspend fun fetchPortalConfig(overrideBaseUrl: String? = null): Result<Pair<OunBaManConfig?, RegistrationFormConfig?>> =
        fetchFullPortalConfig(overrideBaseUrl).map { it.ounBaMan to it.registrationForm }

    suspend fun savePortalConfig(
        token: String,
        key: String,
        value: JSONObject,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("key", key)
            put("value", value)
        }
        requestJson("POST", "$baseUrl/api/portal/config", body, token = token)
    }

    suspend fun listTickets(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<Pair<List<SupportTicket>, List<SupportTicketMessage>>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/portal/tickets", payload = null, token = token).map { obj ->
            val tickets = PortalJsonMappers.mapTickets(obj.optJSONArray("tickets") ?: JSONArray())
            val messages = PortalJsonMappers.mapTicketMessages(obj.optJSONArray("messages") ?: JSONArray())
            tickets to messages
        }
    }

    suspend fun createTicket(
        token: String,
        subject: String,
        category: String,
        priority: String,
        initialMessage: String,
        messageType: String = "TEXT",
        audioUrl: String = "",
        audioFileName: String = "",
        audioMime: String = "",
        audioSizeBytes: Long = 0L,
        durationSec: Int = 0,
        overrideBaseUrl: String? = null
    ): Result<Pair<SupportTicket, SupportTicketMessage>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("subject", subject.trim())
            put("category", category)
            put("priority", priority)
            put("initialMessage", initialMessage.trim())
            put("messageType", messageType)
            if (audioUrl.isNotBlank()) {
                put("audioUrl", audioUrl.trim())
                put("audioFileName", audioFileName.ifBlank { "voice_ticket.m4a" })
                put("audioMime", audioMime.ifBlank { "audio/mp4" })
                put("audioSizeBytes", audioSizeBytes)
                put("durationSec", durationSec)
            }
        }
        requestJson("POST", "$baseUrl/api/portal/tickets", body, token = token).map { obj ->
            val t = obj.optJSONObject("ticket") ?: JSONObject()
            val m = obj.optJSONObject("message") ?: JSONObject()
            val ticket = PortalJsonMappers.mapTickets(JSONArray().put(t)).firstOrNull() ?: SupportTicket(subject = subject)
            val msg = PortalJsonMappers.mapTicketMessages(JSONArray().put(m)).firstOrNull() ?: SupportTicketMessage(
                body = initialMessage,
                messageType = messageType,
                audioUrl = audioUrl,
                audioFileName = audioFileName,
                audioMime = audioMime,
                audioSizeBytes = audioSizeBytes,
                durationSec = durationSec
            )
            ticket to msg
        }
    }

    suspend fun uploadTicketVoice(
        token: String,
        ticketId: String,
        fileName: String,
        mimeType: String,
        base64Data: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("fileName", fileName)
            put("mimeType", mimeType)
            put("base64Data", base64Data)
        }
        requestJson(
            "POST",
            "$baseUrl/api/portal/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}/voice",
            body,
            token = token
        ).map { obj ->
            val rawUrl = obj.optString("url", "")
            val resolvedUrl = if (rawUrl.startsWith("/")) "$baseUrl$rawUrl" else rawUrl
            JSONObject(obj.toString()).put("url", resolvedUrl)
        }
    }

    suspend fun replyTicket(
        token: String,
        ticketId: String,
        bodyText: String,
        messageType: String = "TEXT",
        audioUrl: String = "",
        audioFileName: String = "",
        audioMime: String = "",
        audioSizeBytes: Long = 0L,
        durationSec: Int = 0,
        overrideBaseUrl: String? = null
    ): Result<SupportTicketMessage> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("body", bodyText.trim())
            put("messageType", messageType)
            if (audioUrl.isNotBlank()) {
                put("audioUrl", audioUrl.trim())
                put("audioFileName", audioFileName.ifBlank { "voice_reply.m4a" })
                put("audioMime", audioMime.ifBlank { "audio/mp4" })
                put("audioSizeBytes", audioSizeBytes)
                put("durationSec", durationSec)
            }
        }
        requestJson(
            "POST",
            "$baseUrl/api/portal/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}/messages",
            body,
            token = token
        ).map { obj ->
            PortalJsonMappers.mapTicketMessages(JSONArray().put(obj)).firstOrNull()
                ?: SupportTicketMessage(
                    ticketId = ticketId,
                    body = bodyText,
                    messageType = messageType,
                    audioUrl = audioUrl,
                    audioFileName = audioFileName,
                    audioMime = audioMime,
                    audioSizeBytes = audioSizeBytes,
                    durationSec = durationSec
                )
        }
    }

    suspend fun updateTicketStatus(
        token: String,
        ticketId: String,
        status: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}",
            JSONObject().put("status", status),
            token = token
        )
    }

    suspend fun registerPushToken(
        token: String,
        deviceToken: String,
        deviceId: String,
        platform: String = "ANDROID",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("deviceToken", deviceToken.trim())
            put("deviceId", deviceId.trim())
            put("platform", platform)
        }
        requestJson("POST", "$baseUrl/api/portal/push-tokens", body, token = token)
    }

    suspend fun unregisterPushToken(
        token: String,
        deviceToken: String = "",
        deviceId: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val query = buildList {
            if (deviceToken.isNotBlank()) add("deviceToken=${URLEncoder.encode(deviceToken.trim(), "UTF-8")}")
            if (deviceId.isNotBlank()) add("deviceId=${URLEncoder.encode(deviceId.trim(), "UTF-8")}")
        }.joinToString("&")
        val url = if (query.isNotBlank()) "$baseUrl/api/portal/push-tokens?$query" else "$baseUrl/api/portal/push-tokens"
        requestJson("DELETE", url, payload = null, token = token)
    }

    suspend fun listNotifications(
        token: String,
        limit: Int = 50,
        offset: Int = 0,
        overrideBaseUrl: String? = null
    ): Result<List<AppNotification>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "GET",
            "$baseUrl/api/portal/notifications?limit=$limit&offset=$offset",
            payload = null,
            token = token
        ).map { obj ->
            PortalJsonMappers.mapNotifications(obj.optJSONArray("notifications") ?: JSONArray())
        }
    }

    suspend fun sendNotification(
        token: String,
        title: String,
        bodyText: String,
        category: String,
        routeKey: String,
        targetUserId: String = "",
        targetUserIds: List<String> = emptyList(),
        targetRole: String = "",
        targetOrganizationId: String = "",
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
        targetSubscriptionStatus: String = "",
        expiringWithinDays: Int = 7,
        audienceMode: String = "ALL",
        targetSummary: String = "",
        imageUrl: String = "",
        status: String = "PUBLISHED",
        scheduledAt: String = "",
        dedupKey: String = "",
        targetVersionCode: Int = 0,
        targetVersionName: String = "",
        downloadUrl: String = "",
        actionLabel: String = "",
        overrideBaseUrl: String? = null
    ): Result<AppNotification> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val cleanDownload = downloadUrl.trim()
        if (cleanDownload.isNotBlank() && !com.example.util.UrlUtils.isSafeUpdateDownloadUrl(cleanDownload)) {
            return@withContext Result.failure(IllegalArgumentException("نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است)."))
        }
        val body = JSONObject().apply {
            put("title", title.trim())
            put("body", bodyText.trim())
            put("category", category)
            put("routeKey", routeKey)
            if (targetUserId.isNotBlank()) put("targetUserId", targetUserId.trim())
            if (targetUserIds.isNotEmpty()) put("targetUserIds", JSONArray(targetUserIds.distinct()))
            if (targetRole.isNotBlank()) put("targetRole", targetRole.trim())
            if (targetOrganizationId.isNotBlank()) put("targetOrganizationId", targetOrganizationId.trim())
            if (targetSectionType.isNotBlank()) put("targetSectionType", targetSectionType.trim())
            if (targetSectionId.isNotBlank()) put("targetSectionId", targetSectionId.trim())
            if (targetMembershipStatus.isNotBlank()) put("targetMembershipStatus", targetMembershipStatus.trim())
            if (targetSubscriptionStatus.isNotBlank()) put("targetSubscriptionStatus", targetSubscriptionStatus.trim())
            if (expiringWithinDays > 0) put("expiringWithinDays", expiringWithinDays)
            if (audienceMode.isNotBlank()) put("audienceMode", audienceMode.trim())
            if (targetSummary.isNotBlank()) put("targetSummary", targetSummary.trim())
            if (imageUrl.isNotBlank()) put("imageUrl", imageUrl.trim())
            if (status.isNotBlank()) put("status", status.trim())
            if (scheduledAt.isNotBlank()) put("scheduledAt", scheduledAt.trim())
            if (dedupKey.isNotBlank()) put("dedupKey", dedupKey.trim())
            if (targetVersionCode > 0) put("targetVersionCode", targetVersionCode)
            if (targetVersionName.isNotBlank()) put("targetVersionName", targetVersionName.trim())
            if (cleanDownload.isNotBlank()) put("downloadUrl", cleanDownload)
            if (actionLabel.isNotBlank()) put("actionLabel", actionLabel.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/notifications", body, token = token).map { obj ->
            PortalJsonMappers.mapNotifications(JSONArray().put(obj)).firstOrNull()
                ?: AppNotification(
                    title = title,
                    body = bodyText,
                    category = category,
                    routeKey = routeKey,
                    targetVersionCode = targetVersionCode,
                    targetVersionName = targetVersionName.trim(),
                    downloadUrl = cleanDownload,
                    actionLabel = actionLabel.trim()
                )
        }
    }

    suspend fun updateNotification(
        token: String,
        notificationId: String,
        title: String,
        bodyText: String,
        category: String,
        routeKey: String,
        targetUserId: String = "",
        targetUserIds: List<String> = emptyList(),
        targetRole: String = "",
        targetOrganizationId: String = "",
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
        targetSubscriptionStatus: String = "",
        expiringWithinDays: Int = 7,
        audienceMode: String = "ALL",
        targetSummary: String = "",
        imageUrl: String = "",
        status: String = "PUBLISHED",
        scheduledAt: String = "",
        targetVersionCode: Int = 0,
        targetVersionName: String = "",
        downloadUrl: String = "",
        actionLabel: String = "",
        overrideBaseUrl: String? = null
    ): Result<AppNotification> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val cleanDownload = downloadUrl.trim()
        if (cleanDownload.isNotBlank() && !com.example.util.UrlUtils.isSafeUpdateDownloadUrl(cleanDownload)) {
            return@withContext Result.failure(IllegalArgumentException("نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است)."))
        }
        val body = JSONObject().apply {
            put("title", title.trim())
            put("body", bodyText.trim())
            put("category", category)
            put("routeKey", routeKey)
            put("targetUserId", targetUserId.trim())
            put("targetUserIds", JSONArray(targetUserIds.distinct()))
            put("targetRole", targetRole.trim())
            put("targetOrganizationId", targetOrganizationId.trim())
            put("targetSectionType", targetSectionType.trim())
            put("targetSectionId", targetSectionId.trim())
            put("targetMembershipStatus", targetMembershipStatus.trim())
            put("targetSubscriptionStatus", targetSubscriptionStatus.trim())
            put("expiringWithinDays", expiringWithinDays)
            put("audienceMode", audienceMode.trim())
            put("targetSummary", targetSummary.trim())
            put("imageUrl", imageUrl.trim())
            put("status", status.trim())
            put("scheduledAt", scheduledAt.trim())
            put("targetVersionCode", targetVersionCode.coerceAtLeast(0))
            put("targetVersionName", targetVersionName.trim())
            put("downloadUrl", cleanDownload)
            put("actionLabel", actionLabel.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/notifications/${URLEncoder.encode(notificationId.trim(), "UTF-8")}",
            body,
            token = token
        ).map { obj ->
            PortalJsonMappers.mapNotifications(JSONArray().put(obj)).firstOrNull()
                ?: AppNotification(
                    id = notificationId,
                    title = title,
                    body = bodyText,
                    category = category,
                    targetVersionCode = targetVersionCode.coerceAtLeast(0),
                    targetVersionName = targetVersionName.trim(),
                    downloadUrl = cleanDownload,
                    actionLabel = actionLabel.trim()
                )
        }
    }

    suspend fun markNotificationRead(
        token: String,
        notificationId: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "PATCH",
            "$baseUrl/api/portal/notifications/${URLEncoder.encode(notificationId.trim(), "UTF-8")}/read",
            JSONObject(),
            token = token
        )
    }

    suspend fun markAllNotificationsRead(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "POST",
            "$baseUrl/api/portal/notifications/read-all",
            JSONObject(),
            token = token
        )
    }

    suspend fun fetchAdminStats(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<AdminDashboardStats> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/stats", payload = null, token = token).map { o ->
            AdminDashboardStats(
                usersCount = o.optInt("usersCount"),
                organizationsCount = o.optInt("organizationsCount"),
                productsCount = o.optInt("productsCount"),
                eventsCount = o.optInt("eventsCount"),
                workshopsCount = o.optInt("workshopsCount"),
                membershipsCount = o.optInt("membershipsCount"),
                pendingMembershipsCount = o.optInt("pendingMembershipsCount"),
                requestsCount = o.optInt("requestsCount"),
                newRequestsCount = o.optInt("newRequestsCount"),
                chatRoomsCount = o.optInt("chatRoomsCount"),
                directOrGroupRoomsCount = o.optInt("directOrGroupRoomsCount"),
                ticketsCount = o.optInt("ticketsCount"),
                unansweredTicketsCount = o.optInt("unansweredTicketsCount")
            )
        }
    }

    suspend fun listAuditLogs(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<List<AdminAuditLog>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/audit-logs", payload = null, token = token).map { json ->
            PortalJsonMappers.mapAuditLogs(json.optJSONArray("logs") ?: JSONArray())
        }
    }

    suspend fun listChairRegistrations(
        token: String,
        chairId: String = "",
        overrideBaseUrl: String? = null
    ): Result<List<ChairRegistration>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val suffix = if (chairId.isNotBlank()) "?chairId=${URLEncoder.encode(chairId.trim(), "UTF-8")}" else ""
        requestJson("GET", "$baseUrl/api/portal/chairs/registrations$suffix", payload = null, token = token).map { json ->
            PortalJsonMappers.mapChairRegistrations(json.optJSONArray("registrations") ?: JSONArray())
        }
    }

    suspend fun submitChairRegistration(
        token: String,
        chairId: String,
        chairTitle: String,
        fullName: String,
        phone: String,
        registrationKind: String,
        proposedTopic: String = "",
        notes: String = "",
        overrideBaseUrl: String? = null
    ): Result<ChairRegistration> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("chairId", chairId.trim())
            put("chairTitle", chairTitle.trim())
            put("fullName", fullName.trim())
            put("phone", phone.trim())
            put("registrationKind", registrationKind.trim())
            if (proposedTopic.isNotBlank()) put("proposedTopic", proposedTopic.trim())
            if (notes.isNotBlank()) put("notes", notes.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/chairs/registrations", body, token = token).map { obj ->
            PortalJsonMappers.mapChairRegistrations(JSONArray().put(obj)).firstOrNull()
                ?: ChairRegistration(chairId = chairId, chairTitle = chairTitle, fullName = fullName, phone = phone, registrationKind = registrationKind)
        }
    }

    suspend fun updateChairRegistrationStatus(
        token: String,
        registrationId: String,
        status: String,
        adminNote: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("status", status.trim())
            if (adminNote.isNotBlank()) put("adminNote", adminNote.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/chairs/registrations/${URLEncoder.encode(registrationId.trim(), "UTF-8")}",
            body,
            token = token
        )
    }

    data class TeamForumAccessInfo(
        val canAccess: Boolean = false,
        val authorizedUserIds: Set<String> = emptySet()
    )

    data class ChatMessagesPage(
        val messages: List<ChatMessage> = emptyList(),
        val hasMore: Boolean = false,
        val nextBeforeId: String = ""
    )

    suspend fun fetchTeamForumAccess(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<TeamForumAccessInfo> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/portal/team-forum/access", payload = null, token = token).map { obj ->
            val idsArr = obj.optJSONArray("authorizedUserIds") ?: JSONArray()
            val ids = buildSet {
                for (i in 0 until idsArr.length()) {
                    idsArr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            TeamForumAccessInfo(
                canAccess = obj.optBoolean("canAccess", false),
                authorizedUserIds = ids
            )
        }
    }

    suspend fun updateTeamForumAccess(
        token: String,
        userId: String,
        grant: Boolean,
        overrideBaseUrl: String? = null
    ): Result<Set<String>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("userId", userId.trim())
            put("grant", grant)
        }
        requestJson("PUT", "$baseUrl/api/admin/team-forum/access", body, token = token).map { obj ->
            val idsArr = obj.optJSONArray("authorizedUserIds") ?: JSONArray()
            buildSet {
                for (i in 0 until idsArr.length()) {
                    idsArr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }
    }

    suspend fun fetchChatMessagesPage(
        token: String,
        roomId: String,
        limit: Int = 30,
        beforeId: String = "",
        overrideBaseUrl: String? = null
    ): Result<ChatMessagesPage> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val qRoom = URLEncoder.encode(roomId.trim(), "UTF-8")
        val qBefore = if (beforeId.isNotBlank()) "&beforeId=${URLEncoder.encode(beforeId.trim(), "UTF-8")}" else ""
        val url = "$baseUrl/api/portal/chat/messages?roomId=$qRoom&limit=${limit.coerceIn(1, 100)}$qBefore"
        requestJson("GET", url, payload = null, token = token).map { obj ->
            val arr = obj.optJSONArray("messages") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    val readArr = m.optJSONArray("readBy") ?: m.optJSONArray("read_by") ?: JSONArray()
                    val readBy = buildList {
                        for (j in 0 until readArr.length()) {
                            readArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                    add(
                        ChatMessage(
                            id = m.optString("id"),
                            roomId = m.optString("roomId", m.optString("room_id", roomId)),
                            senderId = m.optString("senderId", m.optString("sender_id", "")),
                            senderName = m.optString("senderName", m.optString("sender_name", "")),
                            senderRole = m.optString("senderRole", m.optString("sender_role", "USER")),
                            messageType = m.optString("messageType", m.optString("message_type", m.optString("mediaType", "TEXT"))),
                            text = m.optString("text", ""),
                            attachmentUrl = m.optString("attachmentUrl", m.optString("attachment_url", m.optString("mediaUrl", ""))),
                            replyToId = m.optString("replyToId", m.optString("reply_to_id", "")),
                            replyPreview = m.optString("replyPreview", m.optString("reply_preview", "")),
                            attachmentName = m.optString("attachmentName", m.optString("attachment_name", "")),
                            attachmentSizeBytes = m.optLong("attachmentSizeBytes", m.optLong("attachment_size_bytes", 0L)),
                            attachmentMime = m.optString("attachmentMime", m.optString("attachment_mime", "")),
                            readBy = readBy,
                            durationSec = m.optInt("durationSec", m.optInt("duration_sec", 0)),
                            deliveryStatus = m.optString("deliveryStatus", "DELIVERED")
                        )
                    )
                }
            }
            ChatMessagesPage(
                messages = list,
                hasMore = obj.optBoolean("hasMore", false),
                nextBeforeId = obj.optString("nextBeforeId", "")
            )
        }
    }

    private fun parseAdminSession(
        json: JSONObject,
        fallbackUsername: String,
        baseUrl: String? = null
    ): PortalAuthSession {
        val rawRole = json.optString("role", "Owner")
        val parsedRole = UserRole.fromRaw(rawRole)
        val permsArr = json.optJSONArray("permissions") ?: JSONArray()
        val perms = buildList {
            for (i in 0 until permsArr.length()) {
                permsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
        val username = json.optString("username", fallbackUsername).ifBlank { fallbackUsername }
        val managedOrgId = json.optString("managedOrganizationId", json.optString("managed_organization_id", ""))
        val organizationId = json.optString("organizationId", managedOrgId).ifBlank { managedOrgId }
        val displayTitle = json.optString("displayTitle", json.optString("display_title", ""))
        val firstName = json.optString("firstName", "")
        val lastName = json.optString("lastName", "")
        val phone = json.optString("phone", "")
        val nationalId = json.optString("nationalId", json.optString("nationalCode", ""))
        val isRevoked = json.optBoolean("isRevoked", json.optBoolean("is_revoked", false))
        val phoneVerified = json.optBoolean("phoneVerified", !isRevoked)
        val meta = parseProfileMeta(json)
        val profilePhotos = parseProfilePhotos(json.optJSONArray("profilePhotos"), baseUrl = baseUrl)
        val rawAvatar = json.optString("avatarUrl", meta["avatarUrl"].orEmpty())
        val resolvedAvatar = resolveServerMediaUrl(rawAvatar, baseUrl)
            .ifBlank { profilePhotos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            .ifBlank { profilePhotos.firstOrNull()?.imageUrl.orEmpty() }
        return PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "admin:$username",
            displayName = displayTitle.ifBlank { username },
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            phoneVerified = phoneVerified,
            username = username,
            role = parsedRole,
            roleLabel = parsedRole.persianLabel,
            angelsStatus = AngelsStatus.APPROVED,
            organizationId = organizationId,
            position = UserPosition.fromRaw(json.optString("position", "SPECIALIZED")),
            chatRulesAccepted = true,
            permissions = perms,
            mustChangePassword = json.optBoolean("mustChangePassword", false),
            token = json.optString("token", ""),
            tokenVersion = json.optLong("tokenVersion", 1L),
            ageGroup = json.optString("ageGroup", ""),
            primaryInstrument = json.optString("primaryInstrument", ""),
            goalSummary = json.optString("goalSummary", ""),
            profileMeta = meta,
            managedOrganizationId = managedOrgId,
            displayTitle = displayTitle,
            isRevoked = isRevoked,
            avatarUrl = resolvedAvatar,
            nationalId = nationalId,
            identityComplete = json.optBoolean("identityComplete", true),
            profilePhotos = profilePhotos
        )
    }

    private fun requestJson(
        method: String,
        endpoint: String,
        payload: JSONObject?,
        token: String?
    ): Result<JSONObject> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                try {
                    requestMethod = method
                } catch (_: java.net.ProtocolException) {
                    requestMethod = "POST"
                    setRequestProperty("X-HTTP-Method-Override", method)
                }
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (payload != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            if (payload != null) {
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }
            }
            val statusCode = connection.responseCode
            val serverEpochHeader = connection.getHeaderField("X-Server-Epoch-Ms")?.toLongOrNull()
            if (serverEpochHeader != null && serverEpochHeader > 0L) {
                ServerClock.syncFromServerEpoch(serverEpochHeader)
            } else {
                ServerClock.syncFromHttpDateHeader(connection.getHeaderField("Date"))
            }
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val rawResponse = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
            }.orEmpty()
            val json = runCatching { JSONObject(rawResponse) }.getOrNull() ?: JSONObject()
            if (statusCode in 200..299) {
                val bodyServerNow = json.optLong("serverNowMs", json.optLong("serverEpochMs", 0L))
                if (bodyServerNow > 0L) {
                    ServerClock.syncFromServerEpoch(bodyServerNow)
                }
                Result.success(json)
            } else {
                val rawErrorField = json.optString("error", "").trim()
                val rawMessageField = json.optString("message", "").trim()
                val rawCodeField = json.optString("code", "").trim()
                val code = rawCodeField.ifBlank {
                    if (rawErrorField.matches(Regex("^[A-Z0-9_]{3,64}$"))) rawErrorField else ""
                }
                val msg = rawMessageField.ifBlank {
                    rawErrorField.ifBlank {
                        "خطای سرور احراز هویت (کد $statusCode)"
                    }
                }
                Result.failure(
                    BackendHttpException(
                        statusCode = statusCode,
                        errorCode = code,
                        message = msg,
                        requiresStepUp = json.optBoolean("requiresStepUp", false),
                        challengeType = json.optString("challengeType", ""),
                        retryAfterSeconds = json.optInt("retryAfterSeconds", 0)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "ارتباط با سرور احراز هویت برقرار نشد: ${e.localizedMessage ?: "خطای شبکه"}"
                )
            )
        } finally {
            connection?.disconnect()
        }
    }

    // --- SECTION 2: PASSWORDLESS IDENTITY-BASED ACCOUNT RECOVERY ---

    suspend fun verifyIdentityRecovery(
        phone: String,
        nationalId: String,
        newPassword: String = "",
        confirmPassword: String = "",
        stepUpFullName: String = "",
        deviceHint: String = "android",
        overrideBaseUrl: String? = null
    ): Result<RecoveryVerificationBundle> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val normalizedPhone = IdentityValidators.normalizeIranianMobile(phone) ?: phone.trim()
        val normalizedNid = IdentityValidators.normalizeNationalId(nationalId)
        val body = JSONObject().apply {
            put("phone", normalizedPhone)
            put("nationalId", normalizedNid)
            if (newPassword.isNotBlank()) {
                put("newPassword", newPassword)
                put("confirmPassword", confirmPassword)
            }
            if (stepUpFullName.isNotBlank()) put("stepUpFullName", stepUpFullName.trim())
            if (deviceHint.isNotBlank()) put("deviceHint", deviceHint.trim())
        }
        requestJson("POST", "$baseUrl/api/auth/recovery/verify-identity", body, token = null).map { obj ->
            val sessionJson = obj.optJSONObject("session") ?: obj
            // Never retain sensitive nationalId returned or echoed during recovery payload parsing
            val parsedSession = parseUserSession(sessionJson, baseUrl = baseUrl).copy(nationalId = "")
            val orgArr = obj.optJSONArray("restoredMemberships") ?: JSONArray()
            val restoredOrg = buildList {
                for (i in 0 until orgArr.length()) {
                    val m = orgArr.optJSONObject(i) ?: continue
                    add(
                        OrganizationMembershipItem(
                            id = m.optString("id"),
                            userId = m.optString("userId", m.optString("user_id", parsedSession.userId)),
                            userName = m.optString("userName", m.optString("user_name", "")),
                            userPhone = m.optString("userPhone", m.optString("user_phone", "")),
                            organizationId = m.optString("organizationId", m.optString("organization_id", "")),
                            trackKey = m.optString("trackKey", m.optString("track_key", "PUBLIC")),
                            subUnit = m.optString("subUnit", m.optString("sub_unit", "")),
                            status = m.optString("status", "PENDING")
                        )
                    )
                }
            }
            val secArr = obj.optJSONArray("restoredSectionMemberships") ?: JSONArray()
            val restoredSec = buildList {
                for (i in 0 until secArr.length()) {
                    secArr.optJSONObject(i)?.let { add(parseSectionMembershipItem(it)) }
                }
            }
            val spaceArr = obj.optJSONArray("restoredSpaceMemberships") ?: JSONArray()
            val restoredSpace = PortalJsonMappers.mapSpaceMemberships(JSONObject().put("items", spaceArr))
            val reqArr = obj.optJSONArray("restoredRequests") ?: JSONArray()
            val restoredReqs = buildList {
                for (i in 0 until reqArr.length()) {
                    reqArr.optJSONObject(i)?.let { add(PortalJsonMappers.mapUserRequest(it)) }
                }
            }
            RecoveryVerificationBundle(
                session = parsedSession,
                restoredMemberships = restoredOrg,
                restoredSectionMemberships = restoredSec,
                restoredSpaceMemberships = restoredSpace,
                restoredRequests = restoredReqs,
                passwordUpdated = obj.optBoolean("passwordUpdated", false)
            )
        }
    }

    suspend fun submitIdentityChangeRequest(
        oldPhone: String = "",
        newPhone: String,
        firstName: String,
        lastName: String,
        nationalId: String,
        reason: String,
        note: String = "",
        overrideBaseUrl: String? = null
    ): Result<IdentityChangeRequestItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (oldPhone.isNotBlank()) put("oldPhone", IdentityValidators.normalizeIranianMobile(oldPhone) ?: oldPhone.trim())
            put("newPhone", IdentityValidators.normalizeIranianMobile(newPhone) ?: newPhone.trim())
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            put("nationalId", IdentityValidators.normalizeNationalId(nationalId))
            put("reason", reason.trim())
            if (note.isNotBlank()) put("note", note.trim())
        }
        requestJson("POST", "$baseUrl/api/auth/recovery/identity-change-request", body, token = null).map {
            parseIdentityChangeRequest(it)
        }
    }

    suspend fun listIdentityChangeRequests(
        token: String,
        status: String = "",
        overrideBaseUrl: String? = null
    ): Result<List<IdentityChangeRequestItem>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val q = if (status.isNotBlank()) "?status=${URLEncoder.encode(status.trim(), "UTF-8")}" else ""
        requestJson("GET", "$baseUrl/api/admin/recovery/identity-change-requests$q", null, token = token).map { obj ->
            val arr = obj.optJSONArray("requests") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(parseIdentityChangeRequest(it)) }
                }
            }
        }
    }

    suspend fun reviewIdentityChangeRequest(
        token: String,
        requestId: String,
        status: String,
        adminNote: String = "",
        overrideBaseUrl: String? = null
    ): Result<IdentityChangeRequestItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("status", status.trim().uppercase())
            if (adminNote.isNotBlank()) put("adminNote", adminNote.trim())
        }
        val path = "/api/admin/recovery/identity-change-requests/${URLEncoder.encode(requestId.trim(), "UTF-8")}"
        requestJson("PATCH", "$baseUrl$path", body, token = token).map { parseIdentityChangeRequest(it) }
    }

    suspend fun listRecoveryAuditLogs(
        token: String,
        limit: Int = 100,
        overrideBaseUrl: String? = null
    ): Result<List<RecoveryAuditLogItem>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/recovery/audit-logs?limit=$limit", null, token = token).map { obj ->
            val arr = obj.optJSONArray("logs") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        RecoveryAuditLogItem(
                            id = item.optString("id"),
                            userId = item.optString("userId", item.optString("user_id", "")),
                            phone = item.optString("phone", ""),
                            eventType = item.optString("eventType", item.optString("event_type", "")),
                            clientIp = item.optString("clientIp", item.optString("client_ip", "")),
                            deviceHint = item.optString("deviceHint", item.optString("device_hint", "")),
                            createdAt = item.optString("createdAt", item.optString("created_at", ""))
                        )
                    )
                }
            }
        }
    }

    // --- SECTION 3: INDEPENDENT SECTION MEMBERSHIP APPROVAL SYSTEM ---

    suspend fun listSectionMemberships(
        token: String,
        sectionType: SectionType? = null,
        sectionId: String = "",
        status: SectionMembershipStatus? = null,
        overrideBaseUrl: String? = null
    ): Result<SectionMembershipBundle> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            if (sectionType != null) add("sectionType=${URLEncoder.encode(sectionType.wireValue, "UTF-8")}")
            if (sectionId.isNotBlank()) add("sectionId=${URLEncoder.encode(sectionId.trim(), "UTF-8")}")
            if (status != null) add("status=${URLEncoder.encode(status.wireValue, "UTF-8")}")
        }.joinToString("&")
        val q = if (params.isNotBlank()) "?$params" else ""
        requestJson("GET", "$baseUrl/api/portal/section-memberships$q", null, token = token).map { obj ->
            parseSectionMembershipBundle(obj)
        }
    }

    suspend fun requestSectionMembership(
        token: String,
        sectionType: SectionType,
        sectionId: String,
        sectionTitle: String = "",
        trackKey: String = "PUBLIC",
        subUnit: String = "",
        requestNote: String = "",
        overrideBaseUrl: String? = null
    ): Result<SectionMembershipItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("sectionType", sectionType.wireValue)
            put("sectionId", sectionId.trim())
            if (sectionTitle.isNotBlank()) put("sectionTitle", sectionTitle.trim())
            put("trackKey", trackKey.trim().ifBlank { "PUBLIC" })
            if (subUnit.isNotBlank()) put("subUnit", subUnit.trim())
            if (requestNote.isNotBlank()) put("requestNote", requestNote.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/section-memberships", body, token = token).map {
            parseSectionMembershipItem(it)
        }
    }

    suspend fun updateSectionMembershipAction(
        token: String,
        membershipId: String,
        action: SectionManagementAction,
        adminNote: String = "",
        allowResubmit: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<SectionMembershipItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("action", action.wireValue)
            if (adminNote.isNotBlank()) put("adminNote", adminNote.trim())
            if (action == SectionManagementAction.REJECT) put("allowResubmit", allowResubmit)
        }
        val path = "/api/admin/section-memberships/${URLEncoder.encode(membershipId.trim(), "UTF-8")}"
        requestJson("PATCH", "$baseUrl$path", body, token = token).map { obj ->
            val mObj = obj.optJSONObject("membership") ?: obj
            parseSectionMembershipItem(mObj)
        }
    }

    suspend fun listSectionMembershipAuditLogs(
        token: String,
        sectionType: SectionType? = null,
        sectionId: String = "",
        limit: Int = 100,
        overrideBaseUrl: String? = null
    ): Result<List<SectionMembershipAuditLog>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            if (sectionType != null) add("sectionType=${URLEncoder.encode(sectionType.wireValue, "UTF-8")}")
            if (sectionId.isNotBlank()) add("sectionId=${URLEncoder.encode(sectionId.trim(), "UTF-8")}")
            add("limit=$limit")
        }.joinToString("&")
        requestJson("GET", "$baseUrl/api/admin/section-memberships/audit-logs?$params", null, token = token).map { obj ->
            val arr = obj.optJSONArray("logs") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val l = arr.optJSONObject(i) ?: continue
                    add(
                        SectionMembershipAuditLog(
                            id = l.optString("id"),
                            membershipId = l.optString("membershipId", l.optString("membership_id", "")),
                            userId = l.optString("userId", l.optString("user_id", "")),
                            sectionType = SectionType.fromRaw(l.optString("sectionType", l.optString("section_type", ""))),
                            sectionId = l.optString("sectionId", l.optString("section_id", "")),
                            actorUsername = l.optString("actorUsername", l.optString("actor_username", "")),
                            actorRole = l.optString("actorRole", l.optString("actor_role", "")),
                            action = l.optString("action"),
                            previousStatus = l.optString("previousStatus", l.optString("previous_status", "")),
                            newStatus = l.optString("newStatus", l.optString("new_status", "")),
                            note = l.optString("note", ""),
                            createdAt = l.optString("createdAt", l.optString("created_at", ""))
                        )
                    )
                }
            }
        }
    }

    // --- SECTION 4: LIVE AUDIO CONFERENCE ROOMS (WEBRTC + SFU) ---

    suspend fun listAudioRooms(
        token: String,
        sectionType: SectionType? = null,
        sectionId: String = "",
        includeEnded: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<List<AudioRoomItem>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            if (sectionType != null) add("sectionType=${URLEncoder.encode(sectionType.wireValue, "UTF-8")}")
            if (sectionId.isNotBlank()) add("sectionId=${URLEncoder.encode(sectionId.trim(), "UTF-8")}")
            if (includeEnded) add("includeEnded=true")
        }.joinToString("&")
        val q = if (params.isNotBlank()) "?$params" else ""
        requestJson("GET", "$baseUrl/api/audio-rooms$q", null, token = token).map { obj ->
            val arr = obj.optJSONArray("rooms") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(parseAudioRoom(it)) }
                }
            }
        }
    }

    suspend fun getAudioRoomDetails(
        token: String,
        roomId: String,
        overrideBaseUrl: String? = null
    ): Result<AudioRoomItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "GET",
            "$baseUrl/api/audio-rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}",
            null,
            token = token
        ).map { obj ->
            parseAudioRoom(obj.optJSONObject("room") ?: obj)
        }
    }

    suspend fun createAudioRoom(
        token: String,
        title: String,
        description: String = "",
        sectionType: SectionType,
        sectionId: String = "",
        sectionTitle: String = "",
        accessLevel: AudioRoomAccessLevel = AudioRoomAccessLevel.PUBLIC,
        overrideBaseUrl: String? = null
    ): Result<AudioRoomJoinBundle> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("title", title.trim())
            if (description.isNotBlank()) put("description", description.trim())
            put("sectionType", sectionType.wireValue)
            if (sectionId.isNotBlank()) put("sectionId", sectionId.trim())
            if (sectionTitle.isNotBlank()) put("sectionTitle", sectionTitle.trim())
            put("accessLevel", accessLevel.wireValue)
        }
        requestJson("POST", "$baseUrl/api/audio-rooms", body, token = token).map { parseAudioRoomJoinBundle(it) }
    }

    suspend fun joinAudioRoom(
        token: String,
        roomId: String,
        overrideBaseUrl: String? = null
    ): Result<AudioRoomJoinBundle> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "POST",
            "$baseUrl/api/audio-rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}/join",
            JSONObject(),
            token = token
        ).map { parseAudioRoomJoinBundle(it) }
    }

    suspend fun leaveAudioRoom(
        token: String,
        roomId: String,
        overrideBaseUrl: String? = null
    ): Result<AudioRoomItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "POST",
            "$baseUrl/api/audio-rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}/leave",
            JSONObject(),
            token = token
        ).map { obj ->
            parseAudioRoom(obj.optJSONObject("room") ?: obj)
        }
    }

    suspend fun requestToSpeakInAudioRoom(
        token: String,
        roomId: String,
        raised: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<AudioRoomItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().put("raised", raised)
        requestJson(
            "POST",
            "$baseUrl/api/audio-rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}/hand-raise",
            body,
            token = token
        ).map { obj -> parseAudioRoom(obj.optJSONObject("room") ?: obj) }
    }

    suspend fun updateAudioRoomMicState(
        token: String,
        roomId: String,
        micOn: Boolean,
        overrideBaseUrl: String? = null
    ): Result<AudioRoomItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().put("micOn", micOn)
        requestJson(
            "POST",
            "$baseUrl/api/audio-rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}/mic-state",
            body,
            token = token
        ).map { obj -> parseAudioRoom(obj.optJSONObject("room") ?: obj) }
    }

    suspend fun moderateAudioRoomParticipant(
        token: String,
        roomId: String,
        targetUserId: String = "",
        action: AudioModerationAction,
        overrideBaseUrl: String? = null
    ): Result<AudioRoomItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (targetUserId.isNotBlank()) put("targetUserId", targetUserId.trim())
            put("action", action.wireValue)
        }
        requestJson(
            "POST",
            "$baseUrl/api/audio-rooms/${URLEncoder.encode(roomId.trim(), "UTF-8")}/moderate",
            body,
            token = token
        ).map { obj -> parseAudioRoom(obj.optJSONObject("room") ?: obj) }
    }

    private fun parseIdentityChangeRequest(obj: JSONObject): IdentityChangeRequestItem {
        return IdentityChangeRequestItem(
            id = obj.optString("id"),
            userId = obj.optString("userId", obj.optString("resolvedUserId", "")),
            oldPhone = obj.optString("oldPhone", obj.optString("current_phone", "")),
            newPhone = obj.optString("newPhone", obj.optString("new_phone", "")),
            requestedFirstName = obj.optString("requestedFirstName", ""),
            requestedLastName = obj.optString("requestedLastName", ""),
            claimedFullName = obj.optString("claimedFullName", obj.optString("claimed_full_name", "")),
            reason = obj.optString("reason", ""),
            evidenceNote = obj.optString("evidenceNote", obj.optString("evidence_note", "")),
            status = obj.optString("status", "PENDING").uppercase(),
            reviewedBy = obj.optString("reviewedBy", obj.optString("reviewed_by", "")),
            adminNote = obj.optString("adminNote", obj.optString("admin_note", "")),
            reviewedAt = obj.optString("reviewedAt", obj.optString("reviewed_at", "")),
            createdAt = obj.optString("createdAt", obj.optString("created_at", ""))
        )
    }

    fun parseSectionMembershipItem(obj: JSONObject): SectionMembershipItem {
        return SectionMembershipItem(
            id = obj.optString("id"),
            userId = obj.optString("userId", obj.optString("user_id", "")),
            userName = obj.optString("userName", obj.optString("user_name", "")),
            userPhone = obj.optString("userPhone", obj.optString("user_phone", "")),
            sectionType = SectionType.fromRaw(obj.optString("sectionType", obj.optString("section_type", ""))),
            sectionId = obj.optString("sectionId", obj.optString("section_id", "")),
            sectionTitle = obj.optString("sectionTitle", obj.optString("section_title", "")),
            trackKey = obj.optString("trackKey", obj.optString("track_key", "PUBLIC")),
            subUnit = obj.optString("subUnit", obj.optString("sub_unit", "")),
            status = SectionMembershipStatus.fromRaw(obj.optString("status", "PENDING")),
            requestNote = obj.optString("requestNote", obj.optString("request_note", "")),
            adminNote = obj.optString("adminNote", obj.optString("admin_note", "")),
            allowResubmit = obj.optBoolean("allowResubmit", obj.optBoolean("allow_resubmit", false)),
            reviewedBy = obj.optString("reviewedBy", obj.optString("reviewed_by", "")),
            reviewedAt = obj.optString("reviewedAt", obj.optString("reviewed_at", "")),
            createdAt = obj.optString("createdAt", obj.optString("created_at", "")),
            updatedAt = obj.optString("updatedAt", obj.optString("updated_at", ""))
        )
    }

    private fun parseSectionMembershipList(arr: JSONArray?): List<SectionMembershipItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(parseSectionMembershipItem(it)) }
            }
        }
    }

    private fun parseSectionMembershipBundle(obj: JSONObject): SectionMembershipBundle {
        val all = parseSectionMembershipList(obj.optJSONArray("memberships"))
        val pending = if (obj.has("pendingRequests")) {
            parseSectionMembershipList(obj.optJSONArray("pendingRequests"))
        } else {
            all.filter { it.status.isPendingBucket }
        }
        val active = if (obj.has("activeMembers")) {
            parseSectionMembershipList(obj.optJSONArray("activeMembers"))
        } else {
            all.filter { it.status == SectionMembershipStatus.ACTIVE }
        }
        val suspended = if (obj.has("suspendedMembers")) {
            parseSectionMembershipList(obj.optJSONArray("suspendedMembers"))
        } else {
            all.filter { it.status == SectionMembershipStatus.SUSPENDED }
        }
        val revoked = if (obj.has("revokedOrRejected")) {
            parseSectionMembershipList(obj.optJSONArray("revokedOrRejected"))
        } else {
            all.filter { it.status == SectionMembershipStatus.REJECTED || it.status == SectionMembershipStatus.REVOKED }
        }
        val cObj = obj.optJSONObject("counts")
        val counts = if (cObj != null) {
            SectionMembershipCounts(
                total = cObj.optInt("total", all.size),
                pending = cObj.optInt("pending", pending.size),
                pendingOnly = cObj.optInt("pendingOnly", all.count { it.status == SectionMembershipStatus.PENDING }),
                underReview = cObj.optInt("underReview", all.count { it.status == SectionMembershipStatus.UNDER_REVIEW }),
                active = cObj.optInt("active", active.size),
                suspended = cObj.optInt("suspended", suspended.size),
                rejected = cObj.optInt("rejected", all.count { it.status == SectionMembershipStatus.REJECTED }),
                revoked = cObj.optInt("revoked", all.count { it.status == SectionMembershipStatus.REVOKED })
            )
        } else {
            SectionMembershipCounts(
                total = all.size,
                pending = pending.size,
                pendingOnly = all.count { it.status == SectionMembershipStatus.PENDING },
                underReview = all.count { it.status == SectionMembershipStatus.UNDER_REVIEW },
                active = active.size,
                suspended = suspended.size,
                rejected = all.count { it.status == SectionMembershipStatus.REJECTED },
                revoked = all.count { it.status == SectionMembershipStatus.REVOKED }
            )
        }
        return SectionMembershipBundle(
            memberships = all,
            pendingRequests = pending,
            activeMembers = active,
            suspendedMembers = suspended,
            revokedOrRejected = revoked,
            counts = counts
        )
    }

    fun parseAudioParticipant(obj: JSONObject): AudioRoomParticipant {
        val canSpeak = obj.optBoolean("canSpeak", obj.optBoolean("can_speak", false))
        val isServerMuted = obj.optBoolean("isServerMuted", obj.optBoolean("is_server_muted", false))
        val rawMicOn = obj.optBoolean("isMicOn", obj.optBoolean("is_mic_on", false))
        return AudioRoomParticipant(
            id = obj.optString("id"),
            roomId = obj.optString("roomId", obj.optString("room_id", "")),
            userId = obj.optString("userId", obj.optString("user_id", "")),
            displayName = obj.optString("displayName", obj.optString("display_name", "")),
            userRole = obj.optString("userRole", obj.optString("user_role", "USER")),
            roomRole = AudioParticipantRole.fromRaw(obj.optString("roomRole", obj.optString("room_role", "LISTENER"))),
            canSpeak = canSpeak,
            isMicOn = canSpeak && !isServerMuted && rawMicOn,
            isServerMuted = isServerMuted,
            handRaised = obj.optBoolean("handRaised", obj.optBoolean("hand_raised", false)),
            handRaisedAt = obj.optString("handRaisedAt", obj.optString("hand_raised_at", "")),
            isKicked = obj.optBoolean("isKicked", obj.optBoolean("is_kicked", false)),
            connectionState = obj.optString("connectionState", obj.optString("connection_state", "CONNECTED")),
            joinedAt = obj.optString("joinedAt", obj.optString("joined_at", ""))
        )
    }

    fun parseAudioRoom(obj: JSONObject): AudioRoomItem {
        val pArr = obj.optJSONArray("participants") ?: JSONArray()
        val participants = buildList {
            for (i in 0 until pArr.length()) {
                pArr.optJSONObject(i)?.let { add(parseAudioParticipant(it)) }
            }
        }
        return AudioRoomItem(
            id = obj.optString("id"),
            title = obj.optString("title"),
            description = obj.optString("description", ""),
            sectionType = SectionType.fromRaw(obj.optString("sectionType", obj.optString("section_type", "HALL"))),
            sectionId = obj.optString("sectionId", obj.optString("section_id", "")),
            sectionTitle = obj.optString("sectionTitle", obj.optString("section_title", "")),
            accessLevel = AudioRoomAccessLevel.fromRaw(obj.optString("accessLevel", obj.optString("access_level", "PUBLIC"))),
            status = AudioRoomStatus.fromRaw(obj.optString("status", "ACTIVE")),
            ownerUserId = obj.optString("ownerUserId", obj.optString("owner_user_id", "")),
            ownerName = obj.optString("ownerName", obj.optString("owner_name", "")),
            sfuRoomName = obj.optString("sfuRoomName", obj.optString("sfu_room_name", obj.optString("id"))),
            createdAt = obj.optString("createdAt", obj.optString("created_at", "")),
            endedAt = obj.optString("endedAt", obj.optString("ended_at", "")),
            participants = participants,
            speakersCount = obj.optInt("speakersCount", participants.count { it.canSpeak && !it.isKicked }),
            listenersCount = obj.optInt("listenersCount", participants.count { !it.canSpeak && !it.isKicked }),
            speakQueueCount = obj.optInt("speakQueueCount", participants.count { it.handRaised && !it.canSpeak && !it.isKicked })
        )
    }

    private fun parseAudioRoomJoinBundle(obj: JSONObject): AudioRoomJoinBundle {
        val roomObj = obj.optJSONObject("room") ?: JSONObject()
        val participantObj = obj.optJSONObject("participant") ?: JSONObject()
        val sfuObj = obj.optJSONObject("sfu") ?: JSONObject()
        val iceArr = sfuObj.optJSONArray("iceServers") ?: JSONArray()
        val iceServers = buildList {
            for (i in 0 until iceArr.length()) {
                val s = iceArr.optJSONObject(i) ?: continue
                val urlsArr = s.optJSONArray("urls")
                val urls = buildList {
                    if (urlsArr != null) {
                        for (j in 0 until urlsArr.length()) {
                            urlsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    } else {
                        s.optString("url").takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                if (urls.isNotEmpty()) {
                    add(
                        SfuIceServerConfig(
                            urls = urls,
                            username = s.optString("username", ""),
                            credential = s.optString("credential", "")
                        )
                    )
                }
            }
        }
        return AudioRoomJoinBundle(
            room = parseAudioRoom(roomObj),
            participant = parseAudioParticipant(participantObj),
            sfu = SfuJoinCredentials(
                sfuMode = sfuObj.optString("sfuMode", "WEBRTC_SFU_SIGNALING"),
                sfuUrl = sfuObj.optString("sfuUrl", ""),
                sfuRoomName = sfuObj.optString("sfuRoomName", roomObj.optString("id")),
                sfuToken = sfuObj.optString("sfuToken", ""),
                canPublish = sfuObj.optBoolean("canPublish", false),
                iceServers = iceServers,
                signalingPath = sfuObj.optString("signalingPath", "/ws/audio-rooms")
            )
        )
    }

    // --- CENTRALIZED ADMIN CRM, TARGETED NOTIFICATIONS & TICKET DASHBOARD ---

    suspend fun fetchCrmMembers(
        token: String,
        query: CrmFilterQuery,
        overrideBaseUrl: String? = null
    ): Result<CrmMembersPage> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            if (query.q.isNotBlank()) add("q=${URLEncoder.encode(query.q.trim(), "UTF-8")}")
            if (query.sectionType.isNotBlank() && query.sectionType != "ALL") add("sectionType=${URLEncoder.encode(query.sectionType, "UTF-8")}")
            if (query.sectionId.isNotBlank()) add("sectionId=${URLEncoder.encode(query.sectionId, "UTF-8")}")
            if (query.membershipStatus.isNotBlank() && query.membershipStatus != "ALL") add("membershipStatus=${URLEncoder.encode(query.membershipStatus, "UTF-8")}")
            if (query.accountStatus.isNotBlank() && query.accountStatus != "ALL") add("accountStatus=${URLEncoder.encode(query.accountStatus, "UTF-8")}")
            if (query.subscriptionStatus.isNotBlank() && query.subscriptionStatus != "ALL") add("subscriptionStatus=${URLEncoder.encode(query.subscriptionStatus, "UTF-8")}")
            if (query.expiringWithinDays.isNotBlank()) add("expiringWithinDays=${URLEncoder.encode(query.expiringWithinDays, "UTF-8")}")
            if (query.role.isNotBlank() && query.role != "ALL") add("role=${URLEncoder.encode(query.role, "UTF-8")}")
            if (query.registeredFrom.isNotBlank()) add("registeredFrom=${URLEncoder.encode(query.registeredFrom, "UTF-8")}")
            if (query.registeredTo.isNotBlank()) add("registeredTo=${URLEncoder.encode(query.registeredTo, "UTF-8")}")
            if (query.lastActiveFrom.isNotBlank()) add("lastActiveFrom=${URLEncoder.encode(query.lastActiveFrom, "UTF-8")}")
            if (query.lastActiveTo.isNotBlank()) add("lastActiveTo=${URLEncoder.encode(query.lastActiveTo, "UTF-8")}")
            if (query.inactiveDaysMin.isNotBlank()) add("inactiveDaysMin=${URLEncoder.encode(query.inactiveDaysMin, "UTF-8")}")
            add("sortBy=${URLEncoder.encode(query.sortBy, "UTF-8")}")
            add("sortDir=${URLEncoder.encode(query.sortDir, "UTF-8")}")
            add("page=${query.page}")
            add("pageSize=${query.pageSize}")
        }.joinToString("&")
        requestJson("GET", "$baseUrl/api/admin/crm/members?$params", payload = null, token = token).map { obj ->
            AdminCrmJsonMappers.mapCrmMembersPage(obj)
        }
    }

    suspend fun fetchCrmMemberDetail(
        token: String,
        userId: String,
        overrideBaseUrl: String? = null
    ): Result<CrmMemberDetail> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "GET",
            "$baseUrl/api/admin/crm/members/${URLEncoder.encode(userId.trim(), "UTF-8")}",
            payload = null,
            token = token
        ).map { obj -> AdminCrmJsonMappers.mapCrmMemberDetail(obj) }
    }

    suspend fun reviewCrmMembership(
        token: String,
        source: String,
        recordId: String,
        action: String,
        adminNote: String = "",
        extendDays: Int = 0,
        allowResubmit: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("action", action)
            if (adminNote.isNotBlank()) put("adminNote", adminNote.trim())
            if (extendDays > 0) put("extendDays", extendDays)
            put("allowResubmit", allowResubmit)
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/crm/memberships/${URLEncoder.encode(source.trim(), "UTF-8")}/${URLEncoder.encode(recordId.trim(), "UTF-8")}",
            body,
            token = token
        )
    }

    suspend fun bulkCrmAction(
        token: String,
        userIds: List<String>,
        action: String,
        sectionType: String = "",
        sectionId: String = "",
        sectionTitle: String = "",
        durationDays: Int = 30,
        adminNote: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("userIds", JSONArray(userIds.distinct()))
            put("action", action)
            if (sectionType.isNotBlank()) put("sectionType", sectionType)
            if (sectionId.isNotBlank()) put("sectionId", sectionId)
            if (sectionTitle.isNotBlank()) put("sectionTitle", sectionTitle)
            if (durationDays > 0) put("durationDays", durationDays)
            if (adminNote.isNotBlank()) put("adminNote", adminNote.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/crm/members/bulk-action", body, token = token)
    }

    suspend fun previewNotificationAudience(
        token: String,
        targetUserId: String = "",
        targetUserIds: List<String> = emptyList(),
        targetRole: String = "",
        targetOrganizationId: String = "",
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
        targetSubscriptionStatus: String = "",
        expiringWithinDays: Int = 7,
        overrideBaseUrl: String? = null
    ): Result<NotificationAudiencePreview> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (targetUserId.isNotBlank()) put("targetUserId", targetUserId.trim())
            if (targetUserIds.isNotEmpty()) put("targetUserIds", JSONArray(targetUserIds.distinct()))
            if (targetRole.isNotBlank()) put("targetRole", targetRole.trim())
            if (targetOrganizationId.isNotBlank()) put("targetOrganizationId", targetOrganizationId.trim())
            if (targetSectionType.isNotBlank()) put("targetSectionType", targetSectionType.trim())
            if (targetSectionId.isNotBlank()) put("targetSectionId", targetSectionId.trim())
            if (targetMembershipStatus.isNotBlank()) put("targetMembershipStatus", targetMembershipStatus.trim())
            if (targetSubscriptionStatus.isNotBlank()) put("targetSubscriptionStatus", targetSubscriptionStatus.trim())
            if (expiringWithinDays > 0) put("expiringWithinDays", expiringWithinDays)
        }
        requestJson("POST", "$baseUrl/api/admin/notifications/preview-audience", body, token = token).map { obj ->
            AdminCrmJsonMappers.mapNotificationAudiencePreview(obj)
        }
    }

    suspend fun fetchNotificationHistoryAdmin(
        token: String,
        limit: Int = 50,
        offset: Int = 0,
        overrideBaseUrl: String? = null
    ): Result<Pair<List<AppNotification>, List<NotificationDeliveryLog>>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "GET",
            "$baseUrl/api/admin/notifications/history?limit=$limit&offset=$offset",
            payload = null,
            token = token
        ).map { obj ->
            val notifs = PortalJsonMappers.mapNotifications(obj.optJSONArray("notifications") ?: JSONArray())
            val logs = AdminCrmJsonMappers.mapNotificationDeliveryLogs(obj.optJSONArray("deliveryLogs") ?: JSONArray())
            notifs to logs
        }
    }

    suspend fun fetchAdminTickets(
        token: String,
        query: TicketFilterQuery,
        overrideBaseUrl: String? = null
    ): Result<AdminTicketsPage> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            if (query.q.isNotBlank()) add("q=${URLEncoder.encode(query.q.trim(), "UTF-8")}")
            if (query.status.isNotBlank() && query.status != "ALL") add("status=${URLEncoder.encode(query.status, "UTF-8")}")
            if (query.category.isNotBlank() && query.category != "ALL") add("category=${URLEncoder.encode(query.category, "UTF-8")}")
            if (query.priority.isNotBlank() && query.priority != "ALL") add("priority=${URLEncoder.encode(query.priority, "UTF-8")}")
            if (query.assignedAdmin.isNotBlank() && query.assignedAdmin != "ALL") add("assignedAdmin=${URLEncoder.encode(query.assignedAdmin, "UTF-8")}")
            if (query.dateFrom.isNotBlank()) add("dateFrom=${URLEncoder.encode(query.dateFrom, "UTF-8")}")
            if (query.dateTo.isNotBlank()) add("dateTo=${URLEncoder.encode(query.dateTo, "UTF-8")}")
            add("sortBy=${URLEncoder.encode(query.sortBy, "UTF-8")}")
            add("sortDir=${URLEncoder.encode(query.sortDir, "UTF-8")}")
            add("page=${query.page}")
            add("pageSize=${query.pageSize}")
        }.joinToString("&")
        requestJson("GET", "$baseUrl/api/admin/tickets?$params", payload = null, token = token).map { obj ->
            AdminCrmJsonMappers.mapAdminTicketsPage(obj)
        }
    }

    suspend fun fetchAdminTicketDetail(
        token: String,
        ticketId: String,
        overrideBaseUrl: String? = null
    ): Result<AdminTicketDetail> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "GET",
            "$baseUrl/api/admin/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}",
            payload = null,
            token = token
        ).map { obj -> AdminCrmJsonMappers.mapAdminTicketDetail(obj) }
    }

    suspend fun updateAdminTicket(
        token: String,
        ticketId: String,
        status: String? = null,
        priority: String? = null,
        assignedAdminUsername: String? = null,
        category: String? = null,
        overrideBaseUrl: String? = null
    ): Result<SupportTicket> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (status != null) put("status", status)
            if (priority != null) put("priority", priority)
            if (assignedAdminUsername != null) put("assignedAdminUsername", assignedAdminUsername)
            if (category != null) put("category", category)
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}",
            body,
            token = token
        ).map { obj ->
            PortalJsonMappers.mapTickets(JSONArray().put(obj)).firstOrNull()
                ?: SupportTicket(id = ticketId, status = status ?: "OPEN")
        }
    }

    suspend fun addTicketInternalNote(
        token: String,
        ticketId: String,
        note: String,
        overrideBaseUrl: String? = null
    ): Result<SupportTicket> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "POST",
            "$baseUrl/api/admin/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}/internal-notes",
            JSONObject().put("note", note.trim()),
            token = token
        ).map { obj ->
            val tObj = obj.optJSONObject("ticket") ?: JSONObject()
            PortalJsonMappers.mapTickets(JSONArray().put(tObj)).firstOrNull()
                ?: SupportTicket(id = ticketId)
        }
    }
}
