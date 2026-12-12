package com.example.auth

import com.example.BuildConfig
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.AuthAudience
import com.example.data.model.BackendAdminAccount
import com.example.data.model.ChairRegistration
import com.example.data.model.ChatRoom
import com.example.data.model.EventCategory
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OunBaManConfig
import com.example.data.model.PortalAuthSession
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.UserPosition
import com.example.data.model.UserRequest
import com.example.data.model.UserRole
import com.example.data.supabase.SupabaseMappers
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
    message: String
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
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(
                IllegalStateException("نشانی سرور احراز هویت ثبت نشده است. لطفاً ADMIN_AUTH_URL را در Secrets تنظیم کنید.")
            )
        val body = JSONObject().apply {
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            put("phone", phone.trim())
            put("password", password)
            put("confirmPassword", confirmPassword)
            if (role.isNotBlank()) put("role", role.trim())
            if (organizationId.isNotBlank()) put("organizationId", organizationId.trim())
            if (position.isNotBlank()) put("position", position.trim())
            if (ageGroup.isNotBlank()) put("ageGroup", ageGroup.trim())
            if (primaryInstrument.isNotBlank()) put("primaryInstrument", primaryInstrument.trim())
            if (goalSummary.isNotBlank()) put("goalSummary", goalSummary.trim())
            if (profileMeta.isNotEmpty()) put("profileMeta", JSONObject(profileMeta))
        }
        requestJson("POST", "$baseUrl/api/auth/register", body, token = null).map { json ->
            parseUserSession(json)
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
                parseAdminSession(json, fallbackUsername = json.optString("username", "")).let { parsed ->
                    if (parsed.token.isBlank()) parsed.copy(token = token) else parsed
                }
            } else {
                parseUserSession(json, fallbackToken = token)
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
            parseUserSession(json)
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
            parseUserSession(json)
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
            parseAdminSession(json, fallbackUsername = username.trim())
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
            parseAdminSession(json, fallbackUsername = json.optString("username", ""))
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
                isRevoked = obj.optBoolean("isRevoked", isRevoked ?: false)
            )
        }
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
                    val uid = obj.optString("id")
                    add(
                        AppUser(
                            id = uid,
                            userId = uid,
                            name = obj.optString("fullName", ""),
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
            SupabaseMappers.mapUserRequests(json.optJSONArray("requests") ?: JSONArray())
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
            SupabaseMappers.mapUserRequest(obj)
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
        }
        requestJson("POST", "$baseUrl/api/portal/chat/messages", body, token = token)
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
                parseAdminSession(json, fallbackUsername = json.optString("username", json.optString("phone", ""))).let { parsed ->
                    if (parsed.token.isBlank()) parsed.copy(token = token) else parsed
                }
            } else {
                parseUserSession(json, fallbackToken = token)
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
                val v = metaObj.optString(k, "")
                if (v.isNotBlank() && !v.equals("null", ignoreCase = true)) {
                    put(k, v)
                }
            }
        }
    }

    private fun parseUserSession(json: JSONObject, fallbackToken: String = ""): PortalAuthSession {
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
            supabaseJwt = json.optString("supabaseJwt", ""),
            managedOrganizationId = managedOrgId,
            displayTitle = displayTitle,
            isRevoked = isRevoked,
            ageGroup = userObj.optString("ageGroup", json.optString("ageGroup", "")),
            primaryInstrument = userObj.optString("primaryInstrument", json.optString("primaryInstrument", "")),
            goalSummary = userObj.optString("goalSummary", json.optString("goalSummary", "")),
            profileMeta = profileMeta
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
            ounBaMan = SupabaseMappers.mapOunBaManConfig(obj.optJSONObject("oun_ba_man_config")),
            registrationForm = SupabaseMappers.mapRegistrationFormConfig(obj.optJSONObject("registration_form_config")),
            homeEventsDisplayConfig = SupabaseMappers.mapHomeEventsDisplayConfig(obj.optJSONObject("mok_events_display_config")),
            eventCategories = SupabaseMappers.mapEventCategoriesFromConfig(obj.optJSONObject("mok_event_categories"))
                .takeIf { it.isNotEmpty() },
            clubPublicPrograms = obj.optJSONObject("mok_club_public_programs")?.let {
                SupabaseMappers.mapClubPublicPrograms(it)
            },
            clinicProblems = obj.optJSONObject("mok_clinic_problems")?.let {
                SupabaseMappers.mapMusicClinicProblems(it)
            }?.takeIf { it.isNotEmpty() },
            houseSubscriptionConfigs = obj.optJSONObject("mok_house_subscriptions")?.let {
                SupabaseMappers.mapHouseSubscriptionConfigs(it)
            },
            clubSubscriptionConfigs = obj.optJSONObject("mok_club_subscriptions")?.let {
                SupabaseMappers.mapClubSubscriptionConfigs(it)
            },
            spaceMemberships = obj.optJSONObject("mok_space_memberships")?.let {
                SupabaseMappers.mapSpaceMemberships(it)
            },
            clubExecutiveRequests = obj.optJSONObject("mok_club_executive_requests")?.let {
                SupabaseMappers.mapClubExecutiveRequests(it)
            },
            managedHallBanners = obj.optJSONObject("mok_managed_halls")?.let {
                SupabaseMappers.mapManagedHallBanners(it)
            },
            btmoShowcaseConfig = SupabaseMappers.mapBtmoShowcaseConfig(obj.optJSONObject("mok_btmo_showcase")),
            bargRizanArchiveVideos = obj.optJSONObject("mok_barg_rizan_videos")?.let {
                SupabaseMappers.mapBargRizanArchiveVideos(it)
            },
            chairMetaConfigs = obj.optJSONObject("mok_chairs_meta")?.let {
                SupabaseMappers.mapChairMetaConfigs(it)
            },
            eventBannerConfigs = obj.optJSONObject("mok_events_banners")?.let {
                SupabaseMappers.mapEventBannerConfigs(it)
            },
            eventCalendarEntries = obj.optJSONObject("mok_event_calendar_entries")?.let {
                SupabaseMappers.mapEventCalendarEntries(it)
            },
            debateTopicConfig = SupabaseMappers.mapDebateTopicConfig(obj.optJSONObject("mok_debate_topic_config")),
            debateParticipants = obj.optJSONObject("mok_debate_participants")?.let {
                SupabaseMappers.mapDebateParticipants(it)
            },
            ounBaManViewpoints = obj.optJSONObject("mok_oun_ba_man_viewpoints")?.let {
                SupabaseMappers.mapOunBaManViewpoints(it)
            },
            ounBaManNeeds = obj.optJSONObject("mok_oun_ba_man_needs")?.let {
                SupabaseMappers.mapOunBaManNeeds(it)
            },
            eventRegistrations = obj.optJSONObject("mok_event_registrations")?.let {
                SupabaseMappers.mapEventRegistrations(it)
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
            val tickets = SupabaseMappers.mapTickets(obj.optJSONArray("tickets") ?: JSONArray())
            val messages = SupabaseMappers.mapTicketMessages(obj.optJSONArray("messages") ?: JSONArray())
            tickets to messages
        }
    }

    suspend fun createTicket(
        token: String,
        subject: String,
        category: String,
        priority: String,
        initialMessage: String,
        overrideBaseUrl: String? = null
    ): Result<Pair<SupportTicket, SupportTicketMessage>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("subject", subject.trim())
            put("category", category)
            put("priority", priority)
            put("initialMessage", initialMessage.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/tickets", body, token = token).map { obj ->
            val t = obj.optJSONObject("ticket") ?: JSONObject()
            val m = obj.optJSONObject("message") ?: JSONObject()
            val ticket = SupabaseMappers.mapTickets(JSONArray().put(t)).firstOrNull() ?: SupportTicket(subject = subject)
            val msg = SupabaseMappers.mapTicketMessages(JSONArray().put(m)).firstOrNull() ?: SupportTicketMessage(body = initialMessage)
            ticket to msg
        }
    }

    suspend fun replyTicket(
        token: String,
        ticketId: String,
        bodyText: String,
        overrideBaseUrl: String? = null
    ): Result<SupportTicketMessage> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().put("body", bodyText.trim())
        requestJson(
            "POST",
            "$baseUrl/api/portal/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}/messages",
            body,
            token = token
        ).map { obj ->
            SupabaseMappers.mapTicketMessages(JSONArray().put(obj)).firstOrNull()
                ?: SupportTicketMessage(ticketId = ticketId, body = bodyText)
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

    suspend fun listNotifications(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<List<AppNotification>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/portal/notifications", payload = null, token = token).map { obj ->
            SupabaseMappers.mapNotifications(obj.optJSONArray("notifications") ?: JSONArray())
        }
    }

    suspend fun sendNotification(
        token: String,
        title: String,
        bodyText: String,
        category: String,
        routeKey: String,
        targetUserId: String = "",
        targetRole: String = "",
        overrideBaseUrl: String? = null
    ): Result<AppNotification> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("title", title.trim())
            put("body", bodyText.trim())
            put("category", category)
            put("routeKey", routeKey)
            if (targetUserId.isNotBlank()) put("targetUserId", targetUserId.trim())
            if (targetRole.isNotBlank()) put("targetRole", targetRole.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/notifications", body, token = token).map { obj ->
            SupabaseMappers.mapNotifications(JSONArray().put(obj)).firstOrNull()
                ?: AppNotification(title = title, body = bodyText)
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
            SupabaseMappers.mapAuditLogs(json.optJSONArray("logs") ?: JSONArray())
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
            SupabaseMappers.mapChairRegistrations(json.optJSONArray("registrations") ?: JSONArray())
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
            SupabaseMappers.mapChairRegistrations(JSONArray().put(obj)).firstOrNull()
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

    private fun parseAdminSession(json: JSONObject, fallbackUsername: String): PortalAuthSession {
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
        val isRevoked = json.optBoolean("isRevoked", json.optBoolean("is_revoked", false))
        val phoneVerified = json.optBoolean("phoneVerified", !isRevoked)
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
            supabaseJwt = json.optString("supabaseJwt", ""),
            ageGroup = json.optString("ageGroup", ""),
            primaryInstrument = json.optString("primaryInstrument", ""),
            goalSummary = json.optString("goalSummary", ""),
            profileMeta = parseProfileMeta(json),
            managedOrganizationId = managedOrgId,
            displayTitle = displayTitle,
            isRevoked = isRevoked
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
                requestMethod = method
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
                Result.failure(BackendHttpException(statusCode = statusCode, errorCode = code, message = msg))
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
}
