package com.example.auth

import com.example.BuildConfig
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminDashboardStats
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
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatLinkPreview
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatUploadConfig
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
import com.example.data.model.RenewalHistoryEntry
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
import com.example.data.model.StructureCategoryStat
import com.example.data.model.StructureSettingsUpdate
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TeamForumAccessStatus
import com.example.data.model.TeamForumMemberRecord
import com.example.data.model.TeamForumMemberStatus
import com.example.data.model.TeamForumUserLookupResult
import com.example.data.model.AdminAnalyticsReport
import com.example.data.model.AnalyticsMembershipTrendPoint
import com.example.data.model.AnalyticsRegistrationTrendPoint
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.DuplicatePhoneScanResult
import com.example.data.model.HierarchicalFilterNode
import com.example.data.model.ManagerPerformanceStat
import com.example.data.model.MembershipDetailDossier
import com.example.data.model.MembershipDossierUserSummary
import com.example.data.model.UnifiedMembershipKpis
import com.example.data.model.UnifiedMembershipRow
import com.example.data.model.UnifiedMembershipsPage
import com.example.data.model.UnifiedMembershipsQuery
import com.example.data.model.UnifiedStructureDetail
import com.example.data.model.UnifiedStructureItem
import com.example.data.model.UserMergeResult
import com.example.data.model.UserPosition
import com.example.data.model.UserRequest
import com.example.data.model.UserRole
import com.example.data.model.XlsxExportDataset
import com.example.data.model.BtmoAdminWorkspaceBundle
import com.example.data.model.BtmoCenterItem
import com.example.data.model.BtmoDisplayConfig
import com.example.data.model.BtmoIndividualMember
import com.example.data.model.BtmoNetworkJsonMapper
import com.example.data.model.BtmoNetworkRequest
import com.example.data.model.BtmoPublicOverview
import com.example.data.model.BtmoServiceType
import com.example.data.model.BtmoSubscriptionRecord
import com.example.data.model.BtmoTrackType
import com.example.data.model.BtmoUserStatusBundle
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
) : IllegalStateException(message) {
    val isNotFoundError: Boolean
        get() = statusCode == 404 || errorCode.trim().uppercase() in setOf(
            "NOT_FOUND",
            "ADMIN_NOT_FOUND",
            "ACCOUNT_NOT_FOUND",
            "USER_NOT_FOUND"
        )
}

object AdminAuthClient {

    private fun encodePathSegment(raw: String): String =
        URLEncoder.encode(raw.trim(), "UTF-8").replace("+", "%20")

    const val DEFAULT_PRIMARY_BACKEND_URL = "http://5.160.203.192"
    private const val PRIMARY_BACKEND_HOST = "5.160.203.192"

    fun baseUrlOrNull(overrideBaseUrl: String? = null): String? {
        val resolvedRaw = (overrideBaseUrl ?: DEFAULT_PRIMARY_BACKEND_URL).trim().trimEnd('/')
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
        firstName: String = "",
        lastName: String = "",
        phone: String,
        password: String,
        confirmPassword: String,
        organizationId: String = "",
        position: String = "PUBLIC",
        ageGroup: String = "",
        primaryInstrument: String = "",
        goalSummary: String = "",
        city: String = "",
        specialty: String = "",
        bio: String = "",
        profileMeta: Map<String, String> = emptyMap(),
        role: String = "USER",
        publicUsername: String = "",
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(
                IllegalStateException("نشانی سرور احراز هویت معتبر نیست. لطفاً اتصال خود را بررسی کنید.")
            )
        val normalizedPhone = IdentityValidators.normalizeIranianMobile(phone) ?: phone.trim()
        val normalizedPublicUsername = IdentityValidators.normalizePublicUsername(publicUsername)
        val cleanMeta = profileMeta.filterKeys { !IdentityValidators.isLegacyNationalIdKey(it) }
        val body = JSONObject().apply {
            if (firstName.isNotBlank()) put("firstName", firstName.trim())
            if (lastName.isNotBlank()) put("lastName", lastName.trim())
            put("phone", normalizedPhone)
            if (normalizedPublicUsername.isNotBlank()) put("publicUsername", normalizedPublicUsername)
            put("password", password)
            put("confirmPassword", confirmPassword)
            if (role.isNotBlank()) put("role", role.trim())
            if (organizationId.isNotBlank()) put("organizationId", organizationId.trim())
            if (position.isNotBlank()) put("position", position.trim())
            if (ageGroup.isNotBlank()) put("ageGroup", ageGroup.trim())
            if (primaryInstrument.isNotBlank()) put("primaryInstrument", primaryInstrument.trim())
            if (goalSummary.isNotBlank()) put("goalSummary", goalSummary.trim())
            if (city.isNotBlank()) put("city", city.trim())
            if (specialty.isNotBlank()) put("specialty", specialty.trim())
            if (bio.isNotBlank()) put("bio", bio.trim())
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
        position: String? = null,
        organizationId: String? = null,
        role: String? = null,
        angelsStatus: String? = null,
        city: String? = null,
        specialty: String? = null,
        bio: String? = null,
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
            if (city != null) put("city", city.trim())
            if (specialty != null) put("specialty", specialty.trim())
            if (bio != null) put("bio", bio.trim())
            put("profileMeta", JSONObject(profileMeta))
            if (phone != null) put("phone", phone.trim())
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

    data class AdminCreateUserProfileResult(
        val session: PortalAuthSession,
        val attachedToExisting: Boolean = false,
        val message: String = ""
    )

    suspend fun adminCreateUserProfile(
        token: String,
        phone: String,
        firstName: String = "",
        lastName: String = "",
        publicUsername: String = "",
        password: String = "",
        position: String = "PUBLIC",
        organizationId: String = "",
        role: String = "USER",
        angelsStatus: String = "NONE",
        ageGroup: String = "",
        primaryInstrument: String = "",
        goalSummary: String = "",
        city: String = "",
        specialty: String = "",
        bio: String = "",
        attachToExisting: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<AdminCreateUserProfileResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val normalizedPhone = IdentityValidators.normalizeIranianMobile(phone) ?: phone.trim()
        val normalizedPublicUsername = IdentityValidators.normalizePublicUsername(publicUsername)
        val body = JSONObject().apply {
            put("phone", normalizedPhone)
            if (firstName.isNotBlank()) put("firstName", firstName.trim())
            if (lastName.isNotBlank()) put("lastName", lastName.trim())
            if (normalizedPublicUsername.isNotBlank()) put("publicUsername", normalizedPublicUsername)
            if (password.isNotBlank()) put("password", password)
            if (position.isNotBlank()) put("position", position.trim())
            if (organizationId.isNotBlank()) put("organizationId", organizationId.trim())
            if (role.isNotBlank()) put("role", role.trim())
            if (angelsStatus.isNotBlank()) put("angelsStatus", angelsStatus.trim())
            if (ageGroup.isNotBlank()) put("ageGroup", ageGroup.trim())
            if (primaryInstrument.isNotBlank()) put("primaryInstrument", primaryInstrument.trim())
            if (goalSummary.isNotBlank()) put("goalSummary", goalSummary.trim())
            if (city.isNotBlank()) put("city", city.trim())
            if (specialty.isNotBlank()) put("specialty", specialty.trim())
            if (bio.isNotBlank()) put("bio", bio.trim())
            put("attachToExisting", attachToExisting)
        }
        requestJson("POST", "$baseUrl/api/admin/crm/users", body, token = token).map { json ->
            AdminCreateUserProfileResult(
                session = parseUserSession(json, baseUrl = baseUrl),
                attachedToExisting = json.optBoolean("attachedToExisting", false),
                message = json.optString("message", "")
            )
        }
    }

    suspend fun adminUpdateUserProfile(
        token: String,
        targetUserIdOrPhone: String,
        firstName: String,
        lastName: String,
        phone: String? = null,
        position: String? = null,
        organizationId: String? = null,
        role: String? = null,
        angelsStatus: String? = null,
        ageGroup: String? = null,
        primaryInstrument: String? = null,
        goalSummary: String? = null,
        city: String? = null,
        specialty: String? = null,
        bio: String? = null,
        publicUsername: String? = null,
        profileMeta: Map<String, String> = emptyMap(),
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            if (phone != null) put("phone", phone.trim())
            if (position != null) put("position", position.trim())
            if (organizationId != null) put("organizationId", organizationId.trim())
            if (role != null) put("role", role.trim())
            if (angelsStatus != null) put("angelsStatus", angelsStatus.trim())
            if (ageGroup != null) put("ageGroup", ageGroup.trim())
            if (primaryInstrument != null) put("primaryInstrument", primaryInstrument.trim())
            if (goalSummary != null) put("goalSummary", goalSummary.trim())
            if (city != null) put("city", city.trim())
            if (specialty != null) put("specialty", specialty.trim())
            if (bio != null) put("bio", bio.trim())
            if (publicUsername != null) {
                val normUser = IdentityValidators.normalizePublicUsername(publicUsername)
                if (normUser.isNotBlank()) put("publicUsername", normUser)
            }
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
                IllegalStateException("نشانی سرور احراز هویت معتبر نیست. لطفاً اتصال خود را بررسی کنید.")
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
                IllegalStateException("سرویس بازیابی رمز عبور در دسترس نیست. لطفاً از پشتیبانی MOK کمک بگیرید.")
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

    data class AdminDetailsPayload(
        val admin: BackendAdminAccount,
        val recentAuditLogs: List<AdminAuditLog> = emptyList(),
        val totalDependencies: Int = 0,
        val ticketsCount: Int = 0,
        val requestsCount: Int = 0,
        val messagesCount: Int = 0
    )

    private fun parseBackendAdminJson(obj: JSONObject): BackendAdminAccount {
        val permsArr = obj.optJSONArray("permissions") ?: JSONArray()
        val perms = buildList {
            for (j in 0 until permsArr.length()) {
                permsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
        val allowedArr = obj.optJSONArray("allowedActions") ?: JSONArray()
        val allowed = buildList {
            for (j in 0 until allowedArr.length()) {
                allowedArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
        return BackendAdminAccount(
            username = obj.optString("username"),
            publicUsername = obj.optString("publicUsername", obj.optString("username")),
            role = obj.optString("role", "Content Manager"),
            permissions = perms,
            mustChangePassword = obj.optBoolean("mustChangePassword", false),
            createdAt = obj.optString("createdAt"),
            managedOrganizationId = obj.optString("managedOrganizationId", obj.optString("managed_organization_id", "")),
            displayTitle = obj.optString("displayTitle", obj.optString("display_title", "")),
            firstName = obj.optString("firstName", ""),
            lastName = obj.optString("lastName", ""),
            phone = obj.optString("phone", ""),
            membershipCategory = obj.optString("membershipCategory", ""),
            userLevel = obj.optString("userLevel", ""),
            membershipStatus = obj.optString("membershipStatus", "ACTIVE"),
            notes = obj.optString("notes", ""),
            linkedUserId = obj.optString("linkedUserId", ""),
            accountSource = obj.optString("accountSource", "ADMIN_ACCOUNT"),
            isRevoked = obj.optBoolean("isRevoked", obj.optBoolean("is_revoked", false)),
            id = obj.optString("id", ""),
            isPrimaryOwner = obj.optBoolean("isPrimaryOwner", false),
            adminTier = obj.optInt("adminTier", 0),
            accountStatus = obj.optString("accountStatus", ""),
            revokedAt = obj.optString("revokedAt", ""),
            suspendedAt = obj.optString("suspendedAt", ""),
            suspendedReason = obj.optString("suspendedReason", ""),
            updatedAt = obj.optString("updatedAt", ""),
            canManage = if (obj.has("canManage")) obj.optBoolean("canManage") else null,
            allowedActions = allowed
        )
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
                    if (obj.optBoolean("isDeleted", false)) continue
                    add(parseBackendAdminJson(obj))
                }
            }
        }
    }

    suspend fun getAdminDetails(
        token: String,
        targetUsername: String,
        overrideBaseUrl: String? = null
    ): Result<AdminDetailsPayload> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val cleanTarget = targetUsername.trim()
        if (cleanTarget.isBlank()) {
            return@withContext Result.failure(BackendHttpException(400, "INVALID_IDENTIFIER", "شناسه یا نام کاربری مدیر نامعتبر است."))
        }
        val encoded = encodePathSegment(cleanTarget)
        requestJson("GET", "$baseUrl/api/admin/admins/$encoded", payload = null, token = token).map { json ->
            val adminObj = json.optJSONObject("admin") ?: json
            val depsObj = json.optJSONObject("dependencies")
            val logsArr = json.optJSONArray("recentAuditLogs") ?: JSONArray()
            AdminDetailsPayload(
                admin = parseBackendAdminJson(adminObj),
                recentAuditLogs = PortalJsonMappers.mapAuditLogs(logsArr),
                totalDependencies = depsObj?.optInt("total", 0) ?: 0,
                ticketsCount = depsObj?.optInt("tickets", 0) ?: 0,
                requestsCount = depsObj?.optInt("requests", 0) ?: 0,
                messagesCount = depsObj?.optInt("chatMessages", 0) ?: 0
            )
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
            if (membershipCategory.isNotBlank()) put("membershipCategory", membershipCategory.trim())
            if (userLevel.isNotBlank()) put("userLevel", userLevel.trim())
            if (membershipStatus.isNotBlank()) {
                put("membershipStatus", membershipStatus.trim())
                put("accountStatus", membershipStatus.trim())
            }
            if (notes.isNotBlank()) put("notes", notes.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/admins", body, token = token).map { obj ->
            parseBackendAdminJson(obj)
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
        membershipCategory: String? = null,
        userLevel: String? = null,
        membershipStatus: String? = null,
        notes: String? = null,
        newUsername: String? = null,
        accountStatus: String? = null,
        suspendedReason: String? = null,
        overrideBaseUrl: String? = null
    ): Result<BackendAdminAccount> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val cleanTarget = targetUsername.trim()
        if (cleanTarget.isBlank()) {
            return@withContext Result.failure(BackendHttpException(400, "INVALID_IDENTIFIER", "شناسه یا نام کاربری مدیر نامعتبر است."))
        }
        val body = JSONObject().apply {
            put("role", newRole)
            if (!newUsername.isNullOrBlank()) put("newUsername", newUsername.trim())
            if (permissions != null) put("permissions", JSONArray(permissions))
            if (managedOrganizationId != null) put("managedOrganizationId", managedOrganizationId.trim())
            if (displayTitle != null) put("displayTitle", displayTitle.trim())
            if (isRevoked != null) put("isRevoked", isRevoked)
            if (firstName != null) put("firstName", firstName.trim())
            if (lastName != null) put("lastName", lastName.trim())
            if (phone != null) put("phone", phone.trim())
            if (membershipCategory != null) put("membershipCategory", membershipCategory.trim())
            if (userLevel != null) put("userLevel", userLevel.trim())
            if (membershipStatus != null) put("membershipStatus", membershipStatus.trim())
            if (!accountStatus.isNullOrBlank()) put("accountStatus", accountStatus.trim())
            if (suspendedReason != null) put("suspendedReason", suspendedReason.trim())
            if (notes != null) put("notes", notes.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/admins/${encodePathSegment(cleanTarget)}",
            body,
            token = token
        ).map { obj ->
            parseBackendAdminJson(obj)
        }
    }

    suspend fun resetAdminPassword(
        token: String,
        targetUsername: String,
        newPassword: String,
        confirmPassword: String,
        requirePasswordChange: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val cleanTarget = targetUsername.trim()
        if (cleanTarget.isBlank()) {
            return@withContext Result.failure(BackendHttpException(400, "INVALID_IDENTIFIER", "شناسه یا نام کاربری مدیر نامعتبر است."))
        }
        val encoded = encodePathSegment(cleanTarget)
        val body = JSONObject().apply {
            put("newPassword", newPassword)
            put("confirmPassword", confirmPassword)
            put("requirePasswordChange", requirePasswordChange)
        }
        requestJson("POST", "$baseUrl/api/admin/admins/$encoded/password", body, token = token)
    }

    suspend fun setAdminAccountStatus(
        token: String,
        targetUsername: String,
        action: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<BackendAdminAccount> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val cleanTarget = targetUsername.trim()
        if (cleanTarget.isBlank()) {
            return@withContext Result.failure(BackendHttpException(400, "INVALID_IDENTIFIER", "شناسه یا نام کاربری مدیر نامعتبر است."))
        }
        val encoded = encodePathSegment(cleanTarget)
        val body = JSONObject().apply {
            put("action", action.trim().uppercase())
            if (reason.isNotBlank()) put("reason", reason.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/admins/$encoded/status", body, token = token).map { obj ->
            parseBackendAdminJson(obj)
        }
    }

    suspend fun removeAdmin(
        token: String,
        targetUsername: String,
        preserveUserAccount: Boolean = true,
        mode: String = "REMOVE",
        targetId: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور احراز هویت مدیر ثبت نشده است."))
        val cleanTarget = targetUsername.trim().ifBlank { targetId.trim() }
        if (cleanTarget.isBlank()) {
            return@withContext Result.failure(BackendHttpException(400, "INVALID_IDENTIFIER", "شناسه یا نام کاربری مدیر نامعتبر است."))
        }
        val encoded = encodePathSegment(cleanTarget)
        val resolvedTargetId = targetId.trim().ifBlank { cleanTarget }
        val url = "$baseUrl/api/admin/admins/$encoded" +
            "?preserveUser=$preserveUserAccount" +
            "&mode=${encodePathSegment(mode)}" +
            "&targetId=${encodePathSegment(resolvedTargetId)}"
        requestJson(
            "DELETE",
            url,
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
            val root = json.optJSONObject("data") ?: json
            val arr = root.optJSONArray("users")
                ?: json.optJSONArray("users")
                ?: root.optJSONArray("items")
                ?: json.optJSONArray("items")
                ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("isDeleted", obj.optBoolean("is_deleted", false))) continue
                    val uid = obj.optString("id", "")
                        .ifBlank { obj.optString("userId", "") }
                        .ifBlank { obj.optString("user_id", "") }
                    val rawPerms = obj.opt("permissions")
                    val permsStr = when (rawPerms) {
                        is JSONArray -> buildList {
                            for (p in 0 until rawPerms.length()) {
                                rawPerms.optString(p).trim().takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }.joinToString(",")
                        is String -> rawPerms
                        else -> ""
                    }
                    val firstName = obj.optString("firstName", obj.optString("first_name", "")).trim()
                    val lastName = obj.optString("lastName", obj.optString("last_name", "")).trim()
                    val fullName = obj.optString("fullName", obj.optString("full_name", obj.optString("name", "")))
                        .ifBlank { "$firstName $lastName".trim() }
                    val hasPin = obj.optBoolean("hasPin", obj.optBoolean("has_pin", obj.optBoolean("pinEnabled", obj.optBoolean("pin_enabled", false))))
                    add(
                        AppUser(
                            id = uid,
                            userId = uid,
                            name = fullName,
                            publicUsername = obj.optString("publicUsername", obj.optString("public_username", "")),
                            avatarUrl = resolveServerMediaUrl(obj.optString("avatarUrl", obj.optString("avatar_url", "")), baseUrl),
                            phone = obj.optString("phone", ""),
                            role = obj.optString("role", "USER"),
                            angelsStatus = obj.optString("angelsStatus", obj.optString("angels_status", "NONE")),
                            angelsColorGroup = obj.optString("angelsColorGroup", obj.optString("angels_color_group", "NONE")),
                            organizationId = obj.optString("organizationId", obj.optString("organization_id", "")),
                            position = obj.optString("position", "PUBLIC"),
                            permissions = permsStr,
                            managedOrganizationId = obj.optString("managedOrganizationId", obj.optString("managed_organization_id", "")),
                            displayTitle = obj.optString("displayTitle", obj.optString("display_title", "")),
                            isRevoked = obj.optBoolean("isRevoked", obj.optBoolean("is_revoked", false)),
                            hasPin = hasPin,
                            pinEnabled = obj.optBoolean("pinEnabled", obj.optBoolean("pin_enabled", hasPin)),
                            pinUpdatedAt = obj.optString("pinUpdatedAt", obj.optString("pin_updated_at", "")),
                            pinUpdatedBy = obj.optString("pinUpdatedBy", obj.optString("pin_updated_by", "")),
                            isPinLocked = obj.optBoolean("isPinLocked", obj.optBoolean("is_pin_locked", false))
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

    suspend fun uploadRequestAttachment(
        token: String = "",
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        kind: String = "DOCUMENT",
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.RequestAttachment> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        if (bytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("فایل انتخاب‌شده خالی است."))
        }
        if (bytes.size > 5 * 1024 * 1024) {
            return@withContext Result.failure(IllegalArgumentException("حداکثر حجم مجاز برای هر فایل پیوست ۵ مگابایت است."))
        }
        val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        val body = JSONObject().apply {
            put("fileName", fileName.trim().ifBlank { "attachment" })
            put("mimeType", mimeType.trim().lowercase())
            put("base64Data", b64)
            put("kind", kind.trim().uppercase().ifBlank { "DOCUMENT" })
        }
        requestJson("POST", "$baseUrl/api/portal/requests/attachments", body, token = token.trim()).map { obj ->
            com.example.data.model.RequestAttachment(
                id = obj.optString("id"),
                mediaId = obj.optString("mediaId"),
                name = obj.optString("name", fileName),
                mimeType = obj.optString("mimeType", mimeType),
                sizeBytes = obj.optLong("sizeBytes", bytes.size.toLong()),
                kind = obj.optString("kind", kind),
                url = obj.optString("url")
            )
        }
    }

    suspend fun submitPortalRequest(
        token: String = "",
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        organizationId: String = "",
        participantRole: String = "",
        instrument: String = "",
        firstName: String = "",
        lastName: String = "",
        specialty: String = "",
        resumeText: String = "",
        attachments: List<com.example.data.model.RequestAttachment> = emptyList(),
        liaisons: List<JSONObject> = emptyList(),
        idempotencyKey: String = "",
        sourceModule: String = "",
        confirmProfileOverwrite: Boolean = false,
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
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
            if (firstName.isNotBlank()) put("firstName", firstName.trim())
            if (lastName.isNotBlank()) put("lastName", lastName.trim())
            if (specialty.isNotBlank()) put("specialty", specialty.trim())
            if (resumeText.isNotBlank()) put("resumeText", resumeText.trim())
            if (idempotencyKey.isNotBlank()) put("idempotencyKey", idempotencyKey.trim())
            if (sourceModule.isNotBlank()) put("sourceModule", sourceModule.trim())
            if (liaisons.isNotEmpty()) {
                val liaArr = JSONArray()
                liaisons.forEach { liaArr.put(it) }
                put("liaisons", liaArr)
            }
            if (attachments.isNotEmpty()) {
                val arr = JSONArray()
                attachments.forEach { att ->
                    arr.put(
                        JSONObject().apply {
                            put("id", att.id)
                            put("mediaId", att.mediaId)
                            put("name", att.name)
                            put("mimeType", att.mimeType)
                            put("sizeBytes", att.sizeBytes)
                            put("kind", att.kind)
                            put("url", att.url)
                        }
                    )
                }
                put("attachments", arr)
            }
            if (confirmProfileOverwrite) put("confirmProfileOverwrite", true)
            if (organizationId.isNotBlank()) put("organizationId", organizationId.trim())
            if (participantRole.isNotBlank()) put("participantRole", participantRole.trim())
            if (instrument.isNotBlank()) put("instrument", instrument.trim())
            if (applicantProfileSnapshot != null) {
                put("applicantProfileSnapshot", applicantProfileSnapshot.toJsonObject())
            }
        }
        requestJson("POST", "$baseUrl/api/portal/requests", body, token = token.trim()).map { obj ->
            PortalJsonMappers.mapUserRequest(obj)
        }
    }

    suspend fun listMyRequests(
        token: String,
        status: String = "",
        requestType: String = "",
        overrideBaseUrl: String? = null
    ): Result<List<UserRequest>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val query = buildList {
            if (status.isNotBlank()) add("status=${URLEncoder.encode(status.trim(), "UTF-8")}")
            if (requestType.isNotBlank()) add("requestType=${URLEncoder.encode(requestType.trim(), "UTF-8")}")
        }.joinToString("&")
        val suffix = if (query.isNotBlank()) "?$query" else ""
        requestJson("GET", "$baseUrl/api/portal/my-requests$suffix", payload = null, token = token).map { json ->
            PortalJsonMappers.mapUserRequests(json.optJSONArray("requests") ?: JSONArray())
        }
    }

    suspend fun updateMyRequest(
        token: String,
        requestId: String,
        action: String = "UPDATE",
        description: String? = null,
        specialty: String? = null,
        resumeText: String? = null,
        overrideBaseUrl: String? = null
    ): Result<UserRequest> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("action", action.trim().uppercase())
            if (description != null) put("description", description.trim())
            if (specialty != null) put("specialty", specialty.trim())
            if (resumeText != null) put("resumeText", resumeText.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/portal/my-requests/${URLEncoder.encode(requestId.trim(), "UTF-8")}",
            body,
            token = token
        ).map { PortalJsonMappers.mapUserRequest(it) }
    }

    suspend fun trackGuestRequest(
        trackingCode: String,
        phone: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("trackingCode", trackingCode.trim().uppercase())
            put("phone", phone.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/requests/track", body, token = "")
    }

    suspend fun getOwnPinStatus(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/users/me/pin", payload = null, token = token)
    }

    suspend fun verifyOwnPin(
        token: String,
        pin: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("pin", pin.trim()) }
        requestJson("POST", "$baseUrl/api/users/me/pin/verify", body, token = token)
    }

    suspend fun setOrChangeOwnPin(
        token: String,
        newPin: String,
        currentPin: String = "",
        currentPassword: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("pin", newPin.trim())
            if (currentPin.isNotBlank()) put("currentPin", currentPin.trim())
            if (currentPassword.isNotBlank()) put("currentPassword", currentPassword)
        }
        requestJson("PUT", "$baseUrl/api/users/me/pin", body, token = token)
    }

    suspend fun disableOwnPin(
        token: String,
        currentPin: String = "",
        currentPassword: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (currentPin.isNotBlank()) put("currentPin", currentPin.trim())
            if (currentPassword.isNotBlank()) put("currentPassword", currentPassword)
        }
        requestJson("POST", "$baseUrl/api/users/me/pin/disable", body, token = token)
    }

    suspend fun adminGetUserPinStatus(
        token: String,
        targetUserIdOrPhone: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "GET",
            "$baseUrl/api/admin/users/${URLEncoder.encode(targetUserIdOrPhone.trim(), "UTF-8")}/pin",
            payload = null,
            token = token
        )
    }

    suspend fun adminSetOrResetUserPin(
        token: String,
        targetUserIdOrPhone: String,
        newPin: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("pin", newPin.trim()) }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/users/${URLEncoder.encode(targetUserIdOrPhone.trim(), "UTF-8")}/pin",
            body,
            token = token
        )
    }

    suspend fun adminDisableUserPin(
        token: String,
        targetUserIdOrPhone: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("action", "DISABLE") }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/users/${URLEncoder.encode(targetUserIdOrPhone.trim(), "UTF-8")}/pin",
            body,
            token = token
        )
    }

    suspend fun submitNoWinnerGuestRegistration(
        firstName: String,
        lastName: String,
        phone: String,
        idempotencyKey: String = "",
        overrideBaseUrl: String? = null
    ): Result<UserRequest> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("firstName", firstName.trim())
            put("lastName", lastName.trim())
            put("phone", phone.trim())
            if (idempotencyKey.isNotBlank()) put("idempotencyKey", idempotencyKey.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/no-winner/register", body, token = "")
            .map { PortalJsonMappers.mapUserRequest(it) }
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
        publicResponse: String = "",
        internalNote: String? = null,
        assignedTo: String = "",
        overrideBaseUrl: String? = null
    ): Result<UserRequest> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("status", status.trim())
            if (reviewNotes.isNotBlank()) put("reviewNotes", reviewNotes.trim())
            if (publicResponse.isNotBlank()) put("publicResponse", publicResponse.trim())
            if (internalNote != null) put("internalNote", internalNote.trim())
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
        overrideBaseUrl: String? = null,
        clientMessageId: String = "",
        replyToSenderName: String = "",
        forwardedFromName: String = "",
        linkPreview: ChatLinkPreview? = null,
        attachments: List<ChatAttachmentItem> = emptyList()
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
            if (replyToSenderName.isNotBlank()) put("replyToSenderName", replyToSenderName.trim())
            if (forwardedFromName.isNotBlank()) put("forwardedFromName", forwardedFromName.trim())
            if (attachmentName.isNotBlank()) put("attachmentName", attachmentName.trim())
            if (attachmentSizeBytes > 0L) put("attachmentSizeBytes", attachmentSizeBytes)
            if (attachmentMime.isNotBlank()) put("attachmentMime", attachmentMime.trim())
            if (durationSec > 0) put("durationSec", durationSec)
            if (clientMessageId.isNotBlank()) put("clientMessageId", clientMessageId.trim())
            if (linkPreview != null && linkPreview.url.isNotBlank()) {
                put("linkPreview", JSONObject().apply {
                    put("url", linkPreview.url)
                    put("domain", linkPreview.domain)
                    put("title", linkPreview.title)
                    put("description", linkPreview.description)
                    if (linkPreview.imageUrl.isNotBlank()) put("imageUrl", linkPreview.imageUrl)
                })
            }
            if (attachments.isNotEmpty()) {
                put("attachments", JSONArray().apply {
                    attachments.forEach { a ->
                        put(JSONObject().apply {
                            put("url", a.url)
                            put("name", a.name)
                            put("mimeType", a.mimeType)
                            put("sizeBytes", a.sizeBytes)
                        })
                    }
                })
            }
        }
        requestJson("POST", "$baseUrl/api/portal/chat/messages", body, token = token)
    }

    suspend fun editChatMessage(
        token: String,
        messageId: String,
        text: String,
        overrideBaseUrl: String? = null
    ): Result<ChatMessage> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().put("text", text.trim())
        requestJson(
            "PATCH",
            "$baseUrl/api/portal/chat/messages/${URLEncoder.encode(messageId.trim(), "UTF-8")}",
            body,
            token = token
        ).map { obj ->
            val msgObj = obj.optJSONObject("message") ?: obj
            PortalJsonMappers.mapChatMessage(msgObj, mediaBaseUrl = baseUrl)
        }
    }

    suspend fun deleteChatMessage(
        token: String,
        messageId: String,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "DELETE",
            "$baseUrl/api/portal/chat/messages/${URLEncoder.encode(messageId.trim(), "UTF-8")}",
            payload = null,
            token = token
        )
    }

    suspend fun forwardChatMessages(
        token: String,
        sourceMessageIds: List<String>,
        targetRoomId: String,
        overrideBaseUrl: String? = null
    ): Result<List<ChatMessage>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("sourceMessageIds", JSONArray(sourceMessageIds))
            put("targetRoomId", targetRoomId.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/chat/messages/forward", body, token = token).map { obj ->
            val arr = obj.optJSONArray("messages") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    add(PortalJsonMappers.mapChatMessage(m, targetRoomId, baseUrl))
                }
            }
        }
    }

    suspend fun fetchChatConfig(
        overrideBaseUrl: String? = null
    ): Result<ChatUploadConfig> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/portal/chat/config", payload = null, token = null).map { obj ->
            PortalJsonMappers.mapChatUploadConfig(obj)
        }
    }

    suspend fun fetchLinkPreview(
        token: String,
        rawUrl: String,
        overrideBaseUrl: String? = null
    ): Result<ChatLinkPreview> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val qUrl = URLEncoder.encode(rawUrl.trim(), "UTF-8")
        requestJson("GET", "$baseUrl/api/portal/chat/link-preview?url=$qUrl", payload = null, token = token).map { obj ->
            PortalJsonMappers.mapLinkPreview(obj, baseUrl)
                ?: ChatLinkPreview(url = rawUrl.trim(), domain = rawUrl.trim(), title = rawUrl.trim())
        }
    }

    suspend fun fetchChatAppearancePreferences(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<ChatAppearancePreferences> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/users/me/chat-preferences", payload = null, token = token).map { obj ->
            PortalJsonMappers.mapChatAppearancePreferences(obj, baseUrl)
        }
    }

    suspend fun saveChatAppearancePreferences(
        token: String,
        preferences: ChatAppearancePreferences,
        overrideBaseUrl: String? = null
    ): Result<ChatAppearancePreferences> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = PortalJsonMappers.encodeChatAppearancePreferences(preferences)
        requestJson("PUT", "$baseUrl/api/users/me/chat-preferences", body, token = token).map { obj ->
            PortalJsonMappers.mapChatAppearancePreferences(obj, baseUrl)
        }
    }

    data class ProfilePhotosResult(
        val photos: List<ProfilePhotoItem>,
        val avatarUrl: String
    )

    data class UsernameAvailabilityResult(
        val normalizedUsername: String,
        val available: Boolean,
        val reason: String? = null
    )

    suspend fun checkPublicUsername(
        username: String,
        token: String? = null,
        overrideBaseUrl: String? = null
    ): Result<UsernameAvailabilityResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = URLEncoder.encode(username.trim(), "UTF-8")
        requestJson(
            "GET",
            "$baseUrl/api/users/check-username?username=$encoded",
            payload = null,
            token = token?.takeIf { it.isNotBlank() }
        ).map { obj ->
            UsernameAvailabilityResult(
                normalizedUsername = obj.optString("username", IdentityValidators.normalizePublicUsername(username)),
                available = obj.optBoolean("available", false),
                reason = obj.optString("reason", "").takeIf { it.isNotBlank() }
            )
        }
    }

    suspend fun updateOwnPublicUsername(
        token: String,
        publicUsername: String,
        overrideBaseUrl: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val clean = IdentityValidators.normalizePublicUsername(publicUsername)
        val body = JSONObject().put("publicUsername", clean)
        requestJson("PATCH", "$baseUrl/api/users/me/username", body, token = token).map { json ->
            if (json.optString("audience").equals("admin", ignoreCase = true) ||
                (json.optString("username").isNotBlank() && json.optString("id").isBlank() && json.optJSONObject("user") == null)
            ) {
                parseAdminSession(json, fallbackUsername = json.optString("username", ""), baseUrl = baseUrl).let { parsed ->
                    if (parsed.token.isBlank()) parsed.copy(token = token) else parsed
                }
            } else {
                parseUserSession(json, fallbackToken = token, baseUrl = baseUrl)
            }
        }
    }

    suspend fun fetchPublicUserProfile(
        identifier: String,
        token: String? = null,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.PublicMemberProfile> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = URLEncoder.encode(identifier.trim().removePrefix("@"), "UTF-8")
        requestJson(
            "GET",
            "$baseUrl/api/users/public/$encoded",
            payload = null,
            token = token?.takeIf { it.isNotBlank() }
        ).map { obj ->
            val roleStr = obj.optString("role", "USER")
            val parsedRole = UserRole.fromRaw(roleStr)
            val parsedPos = UserPosition.fromRaw(obj.optString("position", "PUBLIC"))
            com.example.data.model.PublicMemberProfile(
                identifier = obj.optString("publicUsername", identifier),
                publicUsername = obj.optString("publicUsername", ""),
                displayName = obj.optString("displayName", "عضو موک"),
                role = roleStr,
                roleLabel = parsedRole.persianLabel,
                avatarUrl = resolveServerMediaUrl(obj.optString("avatarUrl", ""), baseUrl),
                primaryInstrument = obj.optString("primaryInstrument", ""),
                ageGroup = obj.optString("ageGroup", ""),
                goalSummary = obj.optString("goalSummary", ""),
                organizationId = obj.optString("organizationId", ""),
                positionLabel = parsedPos.titleFa,
                internalUserId = obj.optString("userId", "")
            )
        }
    }

    suspend fun setSingleProfileAvatar(
        token: String,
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
            put("fileName", fileName.trim().ifBlank { "profile_avatar.jpg" })
            put("mimeType", mimeType.trim().ifBlank { "image/jpeg" })
            put("base64Data", fullBase64)
            if (thumbBase64.isNotBlank()) put("thumbBase64Data", thumbBase64)
            if (thumbMimeType.isNotBlank()) put("thumbMimeType", thumbMimeType)
            if (width > 0) put("width", width)
            if (height > 0) put("height", height)
        }
        requestJson("PUT", "$baseUrl/api/users/me/avatar", body, token = token).map { obj ->
            val photos = parseProfilePhotos(obj.optJSONArray("photos"), baseUrl)
            val avatar = resolveServerMediaUrl(obj.optString("avatarUrl", ""), baseUrl)
                .ifBlank { photos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
                .ifBlank { photos.firstOrNull()?.imageUrl.orEmpty() }
            ProfilePhotosResult(photos = photos, avatarUrl = avatar)
        }
    }

    suspend fun deleteSingleProfileAvatar(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<ProfilePhotosResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("DELETE", "$baseUrl/api/users/me/avatar", payload = null, token = token).map { obj ->
            val photos = parseProfilePhotos(obj.optJSONArray("photos"), baseUrl)
            ProfilePhotosResult(
                photos = photos,
                avatarUrl = resolveServerMediaUrl(obj.optString("avatarUrl", ""), baseUrl)
            )
        }
    }

    fun resolveServerMediaUrl(rawUrl: String, baseUrl: String?): String {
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
        idempotencyKey: String = "",
        overrideBaseUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        if (bytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("محتوای فایل خالی است."))
        }
        val cleanName = fileName.trim().ifBlank { "media.bin" }
        val normalizedMime = com.example.util.ChatUploadValidator.normalizeMimeType(mimeType, cleanName)
        val cleanFolder = folder.trim().ifBlank { "chat" }
        val resolvedRoomId = roomId.trim().ifBlank {
            if (cleanFolder.startsWith("chat/", ignoreCase = true)) {
                cleanFolder.substringAfter('/').trim().takeIf { !it.equals("general", ignoreCase = true) }.orEmpty()
            } else ""
        }
        val sha256 = com.example.chat.ChatMediaUploadManager.sha256Hex(bytes)
        val resolvedIdemKey = idempotencyKey.trim().ifBlank {
            "${sha256.take(24)}_${bytes.size}_${resolvedRoomId.ifBlank { ticketId.trim().ifBlank { cleanFolder } }}"
        }
        val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        val body = JSONObject().apply {
            put("folder", cleanFolder)
            put("fileName", cleanName)
            put("mimeType", normalizedMime)
            put("base64Data", encoded)
            put("expectedSha256", sha256)
            put("idempotencyKey", resolvedIdemKey)
            if (resolvedRoomId.isNotBlank()) put("roomId", resolvedRoomId)
            if (ticketId.isNotBlank()) put("ticketId", ticketId.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/media/upload", body, token = token).map { obj ->
            val rawUrl = obj.optString("url", "")
            resolveServerMediaUrl(rawUrl, baseUrl)
        }
    }

    suspend fun issueAuthorizedMediaDownloadUrl(
        token: String,
        mediaUrlOrId: String,
        overrideBaseUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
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
            "POST",
            "$baseUrl/api/portal/media/${URLEncoder.encode(rawId, "UTF-8")}/download-url",
            payload = JSONObject(),
            token = token
        ).map { obj ->
            val signedPath = obj.optString("signedUrl", "").ifBlank { obj.optString("url", "") }
            resolveServerMediaUrl(signedPath, baseUrl)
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
            parseOnlineUsers(json.optJSONArray("users") ?: JSONArray(), baseUrl)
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
            parseOnlineUsers(json.optJSONArray("users") ?: JSONArray(), baseUrl)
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

    private fun parseOnlineUsers(arr: JSONArray, baseUrl: String? = null): List<com.example.data.model.OnlinePresenceUser> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val uid = o.optString("userId", "").trim()
            val uname = o.optString("publicUsername", "").trim()
            val disp = o.optString("displayName", uname.ifBlank { "عضو آنلاین" }).trim()
            if (uid.isBlank() && uname.isBlank() && disp.isBlank()) continue
            add(
                com.example.data.model.OnlinePresenceUser(
                    userId = uid,
                    displayName = disp,
                    publicUsername = uname,
                    avatarUrl = resolveServerMediaUrl(o.optString("avatarUrl", ""), baseUrl),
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
        overrideBaseUrl: String? = null,
        targetUsername: String = ""
    ): Result<ChatRoom> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("title", title.trim())
            put("roomType", roomType)
            put("scopeKey", scopeKey.trim())
            put("memberIds", JSONArray(memberIds))
            if (description.isNotBlank()) put("description", description.trim())
            if (targetUsername.isNotBlank()) put("targetUsername", targetUsername.trim())
        }
        requestJson("POST", "$baseUrl/api/portal/chat/rooms", body, token = token).map { obj ->
            val memArr = obj.optJSONArray("memberIds") ?: JSONArray()
            val members = buildList {
                for (i in 0 until memArr.length()) {
                    memArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            ChatRoom(
                id = obj.optString("id"),
                title = obj.optString("title", title),
                roomType = obj.optString("room_type", obj.optString("roomType", roomType)),
                scopeKey = obj.optString("scope_key", obj.optString("scopeKey", scopeKey)),
                description = obj.optString("description", description),
                memberIds = members,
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
        reportedUsername: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("roomId", roomId.trim())
            put("messageId", messageId.trim())
            if (reportedUserId.isNotBlank()) put("reportedUserId", reportedUserId.trim())
            if (reportedUsername.isNotBlank()) put("reportedUsername", reportedUsername.trim())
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
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
        confirmProfileOverwrite: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<OrganizationMembershipItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("organizationId", organizationId.trim())
            put("trackKey", trackKey.trim().ifBlank { "PUBLIC" })
            if (subUnit.isNotBlank()) put("subUnit", subUnit.trim())
            if (confirmProfileOverwrite) put("confirmProfileOverwrite", true)
            if (applicantProfileSnapshot != null) {
                put("applicantProfileSnapshot", applicantProfileSnapshot.toJsonObject())
                if (applicantProfileSnapshot.firstName.isNotBlank()) put("firstName", applicantProfileSnapshot.firstName)
                if (applicantProfileSnapshot.lastName.isNotBlank()) put("lastName", applicantProfileSnapshot.lastName)
                if (applicantProfileSnapshot.fullName.isNotBlank()) put("userName", applicantProfileSnapshot.fullName)
                if (applicantProfileSnapshot.phone.isNotBlank()) put("phone", applicantProfileSnapshot.phone)
            }
        }
        requestJson("POST", "$baseUrl/api/portal/memberships", body, token = token).map { obj ->
            OrganizationMembershipItem(
                id = obj.optString("id"),
                userId = obj.optString("userId", obj.optString("user_id", "")),
                userName = obj.optString("userName", obj.optString("user_name", "")),
                userPhone = obj.optString("userPhone", obj.optString("user_phone", "")),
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
        requestJson("GET", "$baseUrl/api/auth/session", payload = null, token = token).mapCatching { rawJson ->
            val json = rawJson.optJSONObject("data")?.takeIf {
                !rawJson.has("authenticated") && !rawJson.has("audience") && !rawJson.has("user") && !rawJson.has("userId")
            } ?: rawJson
            if (json.has("authenticated") && !json.optBoolean("authenticated", true)) {
                throw BackendHttpException(401, "SESSION_REVOKED", "نشست کاربری معتبر نیست یا منقضی شده است.")
            }
            val userObj = json.optJSONObject("user")
            val rawUserId = userObj?.optString("id", "").orEmpty()
                .ifBlank { userObj?.optString("userId", "").orEmpty() }
                .ifBlank { json.optString("userId", json.optString("user_id", "")) }
            val hasPhoneIdentity = userObj?.optString("phone", "").orEmpty().isNotBlank() ||
                json.optString("phone", "").isNotBlank()
            val hasUsername = json.optString("username", "").isNotBlank()
            if (rawUserId.isBlank() && !hasPhoneIdentity && !hasUsername && !json.has("authenticated")) {
                throw BackendHttpException(502, "INVALID_SESSION_PAYLOAD", "پاسخ نشست دریافتی از سرور ناقص است.")
            }
            val isAdminAudience = json.optString("audience").equals("admin", ignoreCase = true)
            val isUsernameOnlyAdmin = isAdminAudience &&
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

    data class ConditionalJsonResponse(
        val notModified: Boolean,
        val payload: JSONObject? = null,
        val etag: String = ""
    )

    internal fun requestJsonConditionalGet(
        endpoint: String,
        token: String?,
        ifNoneMatch: String?
    ): Result<ConditionalJsonResponse> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (!ifNoneMatch.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", ifNoneMatch)
                }
            }
            val statusCode = connection.responseCode
            val serverEpochHeader = connection.getHeaderField("X-Server-Epoch-Ms")?.toLongOrNull()
            if (serverEpochHeader != null && serverEpochHeader > 0L) {
                ServerClock.syncFromServerEpoch(serverEpochHeader)
            } else {
                ServerClock.syncFromHttpDateHeader(connection.getHeaderField("Date"))
            }
            val etag = connection.getHeaderField("ETag").orEmpty().trim()
            if (statusCode == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return Result.success(ConditionalJsonResponse(notModified = true, payload = null, etag = etag.ifBlank { ifNoneMatch.orEmpty() }))
            }
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val rawResponse = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
            }.orEmpty()
            val parsedJson = if (rawResponse.isBlank()) JSONObject() else runCatching { JSONObject(rawResponse) }.getOrNull()
            if (statusCode in 200..299) {
                val json = parsedJson ?: return Result.failure(
                    BackendHttpException(
                        statusCode = 502,
                        errorCode = "INVALID_JSON",
                        message = "پاسخ دریافتی از سرور قالب JSON معتبر ندارد."
                    )
                )
                val bodyServerNow = json.optLong("serverNowMs", json.optLong("serverEpochMs", 0L))
                if (bodyServerNow > 0L) ServerClock.syncFromServerEpoch(bodyServerNow)
                Result.success(ConditionalJsonResponse(notModified = false, payload = json, etag = etag.ifBlank { json.optString("syncEtag", json.optString("etag", "")) }))
            } else {
                val json = parsedJson ?: JSONObject()
                val rawErr = json.optString("error", "").trim()
                val code = json.optString("code", "").trim().ifBlank {
                    if (rawErr.matches(Regex("^[A-Z0-9_]{3,64}$"))) rawErr else ""
                }
                val msg = json.optString("message", "").trim().ifBlank {
                    defaultHttpErrorMessage(statusCode, rawErr, code)
                }
                Result.failure(
                    BackendHttpException(
                        statusCode = statusCode,
                        errorCode = code,
                        message = msg
                    )
                )
            }
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(IllegalStateException("زمان انتظار برای پاسخ سرور به پایان رسید (Timeout).", e))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("ارتباط با سرور برقرار نشد: ${e.localizedMessage ?: "خطای شبکه"}", e)
            )
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun fetchPortalSyncConditional(
        token: String? = null,
        ifNoneMatch: String? = null,
        overrideBaseUrl: String? = null
    ): Result<ConditionalJsonResponse> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJsonConditionalGet(
            endpoint = "$baseUrl/api/portal/sync",
            token = token?.takeIf { it.isNotBlank() },
            ifNoneMatch = ifNoneMatch
        )
    }

    suspend fun fetchAppStructureConditional(
        token: String? = null,
        ifNoneMatch: String? = null,
        overrideBaseUrl: String? = null
    ): Result<ConditionalJsonResponse> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJsonConditionalGet(
            endpoint = "$baseUrl/api/app/structure",
            token = token?.takeIf { it.isNotBlank() },
            ifNoneMatch = ifNoneMatch
        )
    }

    suspend fun fetchAdminAppStructure(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AdminAppStructureState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/app-structure", payload = null, token = token).mapCatching { json ->
            com.example.data.model.AppStructureDefaults.parseAdminState(json)
                ?: error("پاسخ ساختار برنامه نامعتبر است.")
        }
    }

    suspend fun saveAppStructureDraft(
        token: String,
        nodes: List<com.example.data.model.AppStructureNode>,
        featureFlags: com.example.data.model.AppStructureFeatureFlags? = null,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AdminAppStructureState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("nodes", org.json.JSONArray().apply { nodes.forEach { put(it.toJson()) } })
            if (featureFlags != null) put("featureFlags", featureFlags.toJson())
        }
        requestJson("PUT", "$baseUrl/api/admin/app-structure/draft", payload = body, token = token).mapCatching { json ->
            com.example.data.model.AppStructureDefaults.parseAdminState(json)
                ?: error("ذخیره پیش‌نویس ساختار برنامه ناموفق بود.")
        }
    }

    suspend fun upsertAppStructureNode(
        token: String,
        node: com.example.data.model.AppStructureNode,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AdminAppStructureState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("node", node.toJson()) }
        requestJson("POST", "$baseUrl/api/admin/app-structure/nodes", payload = body, token = token).mapCatching { json ->
            com.example.data.model.AppStructureDefaults.parseAdminState(json)
                ?: error("ذخیره بخش ساختار برنامه ناموفق بود.")
        }
    }

    suspend fun deleteAppStructureNode(
        token: String,
        nodeId: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AdminAppStructureState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = java.net.URLEncoder.encode(nodeId, "UTF-8")
        requestJson("DELETE", "$baseUrl/api/admin/app-structure/nodes/$encoded", payload = null, token = token).mapCatching { json ->
            com.example.data.model.AppStructureDefaults.parseAdminState(json)
                ?: error("حذف بخش ساختار برنامه ناموفق بود.")
        }
    }

    suspend fun publishAppStructure(
        token: String,
        note: String = "",
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AdminAppStructureState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("note", note.trim().take(240)) }
        requestJson("POST", "$baseUrl/api/admin/app-structure/publish", payload = body, token = token).mapCatching { json ->
            com.example.data.model.AppStructureDefaults.parseAdminState(json)
                ?: error("انتشار ساختار برنامه ناموفق بود.")
        }
    }

    suspend fun rollbackAppStructure(
        token: String,
        version: Int,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AdminAppStructureState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("version", version) }
        requestJson("POST", "$baseUrl/api/admin/app-structure/rollback", payload = body, token = token).mapCatching { json ->
            com.example.data.model.AppStructureDefaults.parseAdminState(json)
                ?: error("بازگشت به نسخه قبلی ناموفق بود.")
        }
    }

    private fun parseProfileMeta(vararg sources: JSONObject?): Map<String, String> {
        val metaObj = sources.firstNotNullOfOrNull { src ->
            src?.optJSONObject("profileMeta") ?: src?.optJSONObject("profile_meta")
        } ?: return emptyMap()
        return buildMap {
            val keys = metaObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (IdentityValidators.isLegacyNationalIdKey(k)) {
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
        val firstName = userObj.optString("firstName", userObj.optString("first_name", json.optString("firstName", json.optString("first_name", ""))))
        val lastName = userObj.optString("lastName", userObj.optString("last_name", json.optString("lastName", json.optString("last_name", ""))))
        val fullName = userObj.optString(
            "fullName",
            userObj.optString("full_name", json.optString("fullName", json.optString("full_name", "$firstName $lastName".trim())))
        ).ifBlank { "کاربر MOK" }
        val rawRoleStr = userObj.optString("role", json.optString("role", "USER"))
        val rawRole = UserRole.fromRaw(rawRoleStr)
        val phoneVerified = userObj.optBoolean(
            "phoneVerified",
            userObj.optBoolean("phone_verified", json.optBoolean("phoneVerified", json.optBoolean("phone_verified", false)))
        )
        val isRevoked = userObj.optBoolean(
            "isRevoked",
            userObj.optBoolean("is_revoked", json.optBoolean("isRevoked", json.optBoolean("is_revoked", false)))
        )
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
        val permsRaw = json.opt("permissions") ?: userObj.opt("permissions")
        val perms = if (grantedAdminAudience) {
            when (permsRaw) {
                is JSONArray -> buildList {
                    for (i in 0 until permsRaw.length()) {
                        permsRaw.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                is String -> permsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                else -> emptyList()
            }
        } else {
            emptyList()
        }
        val angelsStatus = AngelsStatus.fromRaw(userObj.optString("angelsStatus", userObj.optString("angels_status", json.optString("angelsStatus", "NONE"))))
        val angelsColor = AngelsColorGroup.fromRaw(userObj.optString("angelsColorGroup", userObj.optString("angels_color_group", json.optString("angelsColorGroup", "NONE"))))
        val position = UserPosition.fromRaw(userObj.optString("position", json.optString("position", "PUBLIC")))
        val phone = userObj.optString("phone", json.optString("phone", ""))
        val managedOrgId = userObj.optString("managedOrganizationId", userObj.optString("managed_organization_id", json.optString("managedOrganizationId", json.optString("managed_organization_id", ""))))
        val displayTitle = userObj.optString("displayTitle", userObj.optString("display_title", json.optString("displayTitle", json.optString("display_title", ""))))
        val profileMeta = parseProfileMeta(userObj, json)
        val profilePhotos = parseProfilePhotos(
            userObj.optJSONArray("profilePhotos") ?: json.optJSONArray("profilePhotos"),
            baseUrl = baseUrl
        )
        val rawAvatar = userObj.optString("avatarUrl", userObj.optString("avatar_url", json.optString("avatarUrl", json.optString("avatar_url", profileMeta["avatarUrl"].orEmpty()))))
        val resolvedAvatar = resolveServerMediaUrl(rawAvatar, baseUrl)
            .ifBlank { profilePhotos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            .ifBlank { profilePhotos.firstOrNull()?.imageUrl.orEmpty() }
        val serverMissingArr = userObj.optJSONArray("missingIdentityFields") ?: json.optJSONArray("missingIdentityFields")
        val missingFields = if (serverMissingArr != null) {
            buildList {
                for (i in 0 until serverMissingArr.length()) {
                    serverMissingArr.optString(i).takeIf { it.isNotBlank() && !IdentityValidators.isLegacyNationalIdKey(it) }?.let(::add)
                }
            }
        } else {
            IdentityValidators.computeMissingIdentityFields(
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                isAdminSession = grantedAdminAudience
            )
        }
        val identityComplete = if (userObj.has("identityComplete") || json.has("identityComplete")) {
            userObj.optBoolean("identityComplete", json.optBoolean("identityComplete", missingFields.isEmpty()))
        } else {
            missingFields.isEmpty()
        }
        val serverPublicUsername = IdentityValidators.normalizePublicUsername(
            userObj.optString("publicUsername", json.optString("publicUsername", profileMeta["publicUsername"].orEmpty()))
        )
        val parsedCity = userObj.optString("city", json.optString("city", profileMeta["city"].orEmpty()))
        val parsedSpecialty = userObj.optString("specialty", json.optString("specialty", profileMeta["specialty"].orEmpty()))
        val parsedBio = userObj.optString("bio", json.optString("bio", userObj.optString("goalSummary", json.optString("goalSummary", ""))))
        val hasProfileDefault = firstName.isNotBlank() || lastName.isNotBlank() || parsedCity.isNotBlank() || parsedSpecialty.isNotBlank() || parsedBio.isNotBlank()
        return PortalAuthSession(
            authenticated = true,
            audience = effectiveAudience,
            userId = userObj.optString("id", userObj.optString("userId", userObj.optString("user_id", json.optString("userId", json.optString("user_id", ""))))),
            displayName = displayTitle.ifBlank { fullName },
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            phoneVerified = phoneVerified,
            username = if (grantedAdminAudience) json.optString("username", phone) else "",
            publicUsername = serverPublicUsername,
            role = effectiveRole,
            roleLabel = effectiveRole.persianLabel,
            angelsStatus = angelsStatus,
            angelsColorGroup = angelsColor,
            studentVerified = userObj.optBoolean("studentVerified", json.optBoolean("studentVerified", effectiveRole == UserRole.STUDENT)),
            membershipApplied = userObj.optBoolean("membershipApplied", json.optBoolean("membershipApplied", false)),
            organizationId = userObj.optString("organizationId", userObj.optString("organization_id", managedOrgId)),
            position = position,
            chatRulesAccepted = userObj.optBoolean("chatRulesAccepted", grantedAdminAudience),
            permissions = perms,
            mustChangePassword = json.optBoolean("mustChangePassword", json.optBoolean("must_change_password", false)),
            token = json.optString("token", "").ifBlank { fallbackToken },
            tokenVersion = json.optLong("tokenVersion", json.optLong("token_version", 1L)),
            managedOrganizationId = managedOrgId,
            displayTitle = displayTitle,
            isRevoked = isRevoked,
            ageGroup = userObj.optString("ageGroup", json.optString("ageGroup", "")),
            primaryInstrument = userObj.optString("primaryInstrument", json.optString("primaryInstrument", "")),
            goalSummary = userObj.optString("goalSummary", json.optString("goalSummary", "")),
            profileMeta = profileMeta,
            avatarUrl = resolvedAvatar,
            identityComplete = identityComplete,
            missingIdentityFields = missingFields,
            profilePhotos = profilePhotos,
            isPrimaryOwner = userObj.optBoolean("isPrimaryOwner", userObj.optBoolean("is_primary_owner", json.optBoolean("isPrimaryOwner", json.optBoolean("is_primary_owner", false)))),
            adminTier = userObj.optInt("adminTier", userObj.optInt("admin_tier", json.optInt("adminTier", json.optInt("admin_tier", 0)))),
            accountStatus = userObj.optString("accountStatus", userObj.optString("account_status", json.optString("accountStatus", json.optString("account_status", "ACTIVE")))),
            city = parsedCity,
            specialty = parsedSpecialty,
            bio = parsedBio,
            isProfileCreated = userObj.optBoolean("isProfileCreated", json.optBoolean("isProfileCreated", hasProfileDefault)),
            isProfileComplete = userObj.optBoolean("isProfileComplete", json.optBoolean("isProfileComplete", identityComplete)),
            profileCompletedBy = userObj.optString("profileCompletedBy", json.optString("profileCompletedBy", if (hasProfileDefault) "USER" else "NONE")),
            profileCompletionPercent = userObj.optInt("profileCompletionPercent", json.optInt("profileCompletionPercent", 0)),
            profileCreatedAt = userObj.optString("profileCreatedAt", json.optString("profileCreatedAt", "")),
            profileUpdatedAt = userObj.optString("profileUpdatedAt", json.optString("profileUpdatedAt", "")),
            createdAt = userObj.optString("createdAt", json.optString("createdAt", ""))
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
        val cardThemeConfig: com.example.ui.theme.MokCardThemeConfig? = null,
        val cmsConfig: com.example.ui.cms.MokCmsConfig? = null,
        val smartTrebleClefConfig: com.example.data.model.SmartTrebleClefConfig? = null,
        val appUpdateConfig: com.example.data.model.AppUpdateConfig? = null,
        val activeEnsemblesConfig: com.example.data.model.ActiveEnsemblesConfig? = null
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
            eventBannerConfigs = (obj.optJSONObject("mok_events_banners") ?: obj.optJSONObject("mok_event_banners"))?.let {
                PortalJsonMappers.mapEventBannerConfigs(it)
            },
            eventCalendarEntries = (obj.optJSONObject("mok_event_calendar_entries") ?: obj.optJSONObject("mok_event_calendar"))?.let {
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
            },
            cmsConfig = run {
                val dedicated = com.example.ui.cms.MokCmsConfig.fromJson(
                    obj.optJSONObject("mok_cms_config")
                )
                val embedded = com.example.ui.cms.MokCmsConfig.fromJson(
                    obj.optJSONObject("mok_btmo_showcase")?.optJSONObject("cmsConfig")
                )
                when {
                    dedicated == null -> embedded
                    embedded == null -> dedicated
                    dedicated.updatedAtEpochMs >= embedded.updatedAtEpochMs -> dedicated
                    else -> embedded
                }
            },
            smartTrebleClefConfig = run {
                val dedicated = com.example.data.model.SmartTrebleClefConfig.fromJson(
                    obj.optJSONObject("mok_smart_treble_clef_config")
                )
                val embedded = com.example.data.model.SmartTrebleClefConfig.fromJson(
                    obj.optJSONObject("mok_btmo_showcase")?.optJSONObject("smartTrebleClefConfig")
                )
                when {
                    dedicated == null -> embedded
                    embedded == null -> dedicated
                    dedicated.updatedAtEpochMs >= embedded.updatedAtEpochMs -> dedicated
                    else -> embedded
                }
            },
            appUpdateConfig = run {
                val dedicated = com.example.data.model.AppUpdateConfig.fromJson(
                    obj.optJSONObject("mok_app_update_config")
                )
                val embedded = com.example.data.model.AppUpdateConfig.fromJson(
                    obj.optJSONObject("mok_btmo_showcase")?.optJSONObject("appUpdateConfig")
                )
                when {
                    dedicated == null -> embedded
                    embedded == null -> dedicated
                    dedicated.updatedAtEpochMs >= embedded.updatedAtEpochMs -> dedicated
                    else -> embedded
                }
            },
            activeEnsemblesConfig = run {
                val dedicated = com.example.data.model.ActiveEnsemblesConfig.fromJson(
                    obj.optJSONObject("mok_active_ensembles_config")
                )
                val embedded = com.example.data.model.ActiveEnsemblesConfig.fromJson(
                    obj.optJSONObject("mok_btmo_showcase")?.optJSONObject("activeEnsemblesConfig")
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

    suspend fun fetchAppUpdateStatus(
        installedVersionCode: Int,
        installedVersionName: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateConfig> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedVerName = URLEncoder.encode(installedVersionName.trim(), "UTF-8")
        val statusRes = requestJson(
            "GET",
            "$baseUrl/api/app/update-status?versionCode=${installedVersionCode.coerceAtLeast(0)}&versionName=$encodedVerName",
            payload = null,
            token = null
        )
        if (statusRes.isSuccess) {
            return@withContext statusRes.mapCatching { obj ->
                val serverNow = obj.optLong("serverNowMs", 0L)
                if (serverNow > 0L) ServerClock.syncFromServerEpoch(serverNow)
                com.example.data.model.AppUpdateConfig.fromJson(obj.optJSONObject("config"))
                    ?: com.example.data.model.AppUpdateConfig()
            }
        }
        // Fallback to full portal config if running against an older backend binary
        fetchFullPortalConfig(overrideBaseUrl).map { bundle ->
            bundle.appUpdateConfig ?: com.example.data.model.AppUpdateConfig()
        }
    }

    suspend fun saveAppUpdateConfig(
        token: String,
        config: com.example.data.model.AppUpdateConfig,
        confirmRollback: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateConfig> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val cleanUrl = config.downloadUrl.trim()
        if (cleanUrl.isNotBlank() && !com.example.util.UrlUtils.isSafeUpdateDownloadUrl(cleanUrl)) {
            return@withContext Result.failure(IllegalArgumentException("نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است)."))
        }
        val body = JSONObject().apply {
            put("config", config.toJson(confirmRollback = confirmRollback))
            put("confirmRollback", confirmRollback)
        }
        val dedicated = requestJson("POST", "$baseUrl/api/admin/app-update", body, token = token)
        if (dedicated.isSuccess) {
            return@withContext dedicated.map { obj ->
                com.example.data.model.AppUpdateConfig.fromJson(obj.optJSONObject("config")) ?: config.sanitized()
            }
        }
        val dedicatedErr = dedicated.exceptionOrNull()
        if (dedicatedErr != null && ((dedicatedErr as? BackendHttpException)?.isNotFoundError == true || dedicatedErr.message?.contains("NOT_FOUND", ignoreCase = true) == true)) {
            return@withContext savePortalConfig(
                token = token,
                key = "mok_app_update_config",
                value = config.toJson(confirmRollback = confirmRollback),
                overrideBaseUrl = overrideBaseUrl
            ).map { obj ->
                com.example.data.model.AppUpdateConfig.fromJson(obj.optJSONObject("value")) ?: config.sanitized()
            }
        }
        Result.failure(dedicatedErr ?: IllegalStateException("خطا در ذخیره تنظیمات به‌روزرسانی روی سرور"))
    }

    suspend fun fetchAppUpdateCenter(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateCenterState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/app-update/center", payload = null, token = token).map { obj ->
            val serverNow = obj.optLong("serverNowMs", 0L)
            if (serverNow > 0L) ServerClock.syncFromServerEpoch(serverNow)
            com.example.data.model.AppUpdateCenterState.fromJson(obj)
        }
    }

    suspend fun saveAppUpdateDraft(
        token: String,
        draft: com.example.data.model.UpdateDraftConfig,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateCenterState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("draft", draft.toJson()) }
        requestJson("POST", "$baseUrl/api/admin/app-update/draft", body, token = token).map { obj ->
            com.example.data.model.AppUpdateCenterState.fromJson(obj)
        }
    }

    suspend fun publishAppUpdateConfig(
        token: String,
        config: com.example.data.model.UpdateDraftConfig,
        confirmRollback: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateCenterState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("config", config.toJson())
            put("confirmRollback", confirmRollback)
        }
        requestJson("POST", "$baseUrl/api/admin/app-update/publish", body, token = token).map { obj ->
            com.example.data.model.AppUpdateCenterState.fromJson(obj)
        }
    }

    suspend fun startAppUpdateRollout(
        token: String,
        confirmStart: Boolean,
        confirmRollback: Boolean = false,
        scheduleMode: String = "IMMEDIATE",
        scheduledAtEpochMs: Long = 0L,
        fromDraft: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateCenterState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("confirmStart", confirmStart)
            put("confirmRollback", confirmRollback)
            put("scheduleMode", scheduleMode)
            put("scheduledAtEpochMs", scheduledAtEpochMs)
            put("fromDraft", fromDraft)
        }
        requestJson("POST", "$baseUrl/api/admin/app-update/start", body, token = token).map { obj ->
            com.example.data.model.AppUpdateCenterState.fromJson(obj)
        }
    }

    suspend fun pauseAppUpdateRollout(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateCenterState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("POST", "$baseUrl/api/admin/app-update/pause", JSONObject(), token = token).map { obj ->
            com.example.data.model.AppUpdateCenterState.fromJson(obj)
        }
    }

    suspend fun cancelAppUpdateRollout(
        token: String,
        restoreNormal: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateCenterState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply { put("restoreNormal", restoreNormal) }
        requestJson("POST", "$baseUrl/api/admin/app-update/cancel", body, token = token).map { obj ->
            com.example.data.model.AppUpdateCenterState.fromJson(obj)
        }
    }

    suspend fun rollbackAppUpdateVersion(
        token: String,
        versionCode: Int,
        versionName: String,
        confirmRollback: Boolean,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AppUpdateCenterState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("versionCode", versionCode)
            put("versionName", versionName)
            put("confirmRollback", confirmRollback)
        }
        requestJson("POST", "$baseUrl/api/admin/app-update/rollback", body, token = token).map { obj ->
            com.example.data.model.AppUpdateCenterState.fromJson(obj)
        }
    }

    suspend fun reportAppUpdateTelemetry(
        eventType: String,
        deviceId: String,
        targetVersionCode: Int,
        targetVersionName: String,
        installedVersionCode: Int,
        installedVersionName: String,
        errorMessage: String = "",
        overrideBaseUrl: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("eventType", eventType)
            put("deviceId", deviceId)
            put("versionCode", targetVersionCode)
            put("versionName", targetVersionName)
            put("installedVersionCode", installedVersionCode)
            put("installedVersionName", installedVersionName)
            if (errorMessage.isNotBlank()) put("errorMessage", errorMessage.take(220))
        }
        requestJson("POST", "$baseUrl/api/app/update-telemetry", body, token = null).map { true }
    }

    // === Central MOK Release Repository APIs ===

    suspend fun fetchLatestReleaseManifest(
        installedVersionCode: Int,
        installedVersionName: String,
        overrideBaseUrl: String? = null
    ): Result<Pair<com.example.data.model.AppUpdateConfig, com.example.data.model.AppReleaseManifest?>> =
        withContext(Dispatchers.IO) {
            val baseUrl = baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val encodedName = URLEncoder.encode(installedVersionName, Charsets.UTF_8.name())
            val res = requestJson(
                "GET",
                "$baseUrl/api/app/releases/latest?versionCode=$installedVersionCode&versionName=$encodedName",
                payload = null,
                token = null
            )
            if (res.isSuccess) {
                return@withContext res.map { obj ->
                    val serverNow = obj.optLong("serverNowMs", 0L)
                    if (serverNow > 0L) ServerClock.syncFromServerEpoch(serverNow)
                    val cfg = com.example.data.model.AppUpdateConfig.fromJson(obj.optJSONObject("config"))
                        ?: com.example.data.model.AppUpdateConfig()
                    val manifest = com.example.data.model.AppReleaseManifest.fromJson(obj.optJSONObject("manifest"))
                    cfg to manifest
                }
            }
            // Fallback to legacy update-status endpoint on older backend versions
            fetchAppUpdateStatus(
                installedVersionCode = installedVersionCode,
                installedVersionName = installedVersionName,
                overrideBaseUrl = overrideBaseUrl
            ).map { it to null }
        }

    suspend fun fetchReleaseRepository(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.ReleaseRepositorySnapshot> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/app-update/releases", payload = null, token = token).map { obj ->
            com.example.data.model.ReleaseRepositorySnapshot.fromJson(obj.optJSONObject("repository"))
        }
    }

    private fun postRawBytes(
        endpoint: String,
        bytes: ByteArray,
        offset: Int,
        length: Int,
        token: String
    ): Result<JSONObject> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "application/octet-stream")
                setRequestProperty("Authorization", "Bearer $token")
                setFixedLengthStreamingMode(length)
            }
            connection.outputStream.use { out ->
                out.write(bytes, offset, length)
                out.flush()
            }
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val rawResponse = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
            }.orEmpty()
            val json = runCatching { JSONObject(rawResponse) }.getOrNull() ?: JSONObject()
            if (statusCode in 200..299) {
                Result.success(json)
            } else {
                val errCode = json.optString("error", "").trim()
                val rawMsg = json.optString("message", "").trim()
                val msg = rawMsg.ifBlank {
                    when {
                        statusCode == 404 || errCode.equals("NOT_FOUND", ignoreCase = true) ->
                            "سرویس یا فایل مورد نظر در نسخه فعلی سرور یافت نشد (کد ۴۰۴)."
                        errCode.isNotBlank() -> errCode
                        else -> "خطا در ارسال بخش فایل (کد $statusCode)."
                    }
                }
                Result.failure(BackendHttpException(statusCode = statusCode, errorCode = errCode, message = msg))
            }
        } catch (err: Exception) {
            Result.failure(err)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun uploadReleasePackageChunked(
        token: String,
        fileName: String,
        bytes: ByteArray,
        versionCode: Int,
        versionName: String,
        minSupportedVersionCode: Int,
        updateMode: String,
        releaseNotes: String,
        expectedSha256: String,
        onProgress: (Float) -> Unit = {},
        overrideBaseUrl: String? = null
    ): Result<Pair<com.example.data.model.AppReleaseManifest, com.example.data.model.ReleaseRepositorySnapshot>> =
        withContext(Dispatchers.IO) {
            val baseUrl = baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            if (bytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("فایل انتخاب‌شده خالی است."))
            }
            val initBody = JSONObject().apply {
                put("fileName", fileName)
                put("versionCode", versionCode)
                put("versionName", versionName)
                put("minSupportedVersionCode", minSupportedVersionCode)
                put("updateMode", updateMode)
                put("releaseNotes", releaseNotes)
                put("expectedSizeBytes", bytes.size.toLong())
                if (expectedSha256.isNotBlank()) put("expectedSha256", expectedSha256.trim().lowercase())
            }
            val initRes = requestJson(
                "POST",
                "$baseUrl/api/admin/app-update/releases/upload/init",
                initBody,
                token = token
            ).getOrElse { return@withContext Result.failure(it) }
            val uploadId = initRes.optString("uploadId", "").trim()
            if (uploadId.isBlank()) {
                return@withContext Result.failure(IllegalStateException("شناسه بارگذاری از سرور دریافت نشد."))
            }
            val serverMaxChunk = initRes.optInt("maxChunkBytes", 4 * 1024 * 1024).coerceIn(256 * 1024, 8 * 1024 * 1024)
            val chunkSize = minOf(serverMaxChunk, 4 * 1024 * 1024)
            val encodedUploadId = URLEncoder.encode(uploadId, Charsets.UTF_8.name())

            var offset = 0
            while (offset < bytes.size) {
                val len = minOf(chunkSize, bytes.size - offset)
                val chunkRes = postRawBytes(
                    endpoint = "$baseUrl/api/admin/app-update/releases/upload/$encodedUploadId/chunk",
                    bytes = bytes,
                    offset = offset,
                    length = len,
                    token = token
                )
                chunkRes.getOrElse { return@withContext Result.failure(it) }
                offset += len
                onProgress((offset.toFloat() / bytes.size.toFloat()).coerceIn(0f, 0.96f))
            }

            val completeBody = JSONObject().apply {
                if (expectedSha256.isNotBlank()) put("expectedSha256", expectedSha256.trim().lowercase())
            }
            requestJson(
                "POST",
                "$baseUrl/api/admin/app-update/releases/upload/$encodedUploadId/complete",
                completeBody,
                token = token
            ).mapCatching { obj ->
                onProgress(1f)
                val manifest = com.example.data.model.AppReleaseManifest.fromJson(obj.optJSONObject("manifest"))
                    ?: error("اطلاعات نسخه بارگذاری‌شده از سرور دریافت نشد.")
                val repo = com.example.data.model.ReleaseRepositorySnapshot.fromJson(obj.optJSONObject("repository"))
                manifest to repo
            }
        }

    suspend fun verifyStagedRelease(
        token: String,
        releaseId: String,
        overrideBaseUrl: String? = null
    ): Result<Pair<com.example.data.model.AppReleaseManifest, com.example.data.model.ReleaseRepositorySnapshot>> =
        withContext(Dispatchers.IO) {
            val baseUrl = baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val encodedId = URLEncoder.encode(releaseId, Charsets.UTF_8.name())
            requestJson(
                "POST",
                "$baseUrl/api/admin/app-update/releases/$encodedId/verify",
                JSONObject(),
                token = token
            ).mapCatching { obj ->
                val manifest = com.example.data.model.AppReleaseManifest.fromJson(obj.optJSONObject("manifest"))
                    ?: error("پاسخ بررسی صحت فایل نامعتبر است.")
                val repo = com.example.data.model.ReleaseRepositorySnapshot.fromJson(obj.optJSONObject("repository"))
                manifest to repo
            }
        }

    suspend fun promoteCentralRelease(
        token: String,
        releaseId: String,
        confirmPublish: Boolean,
        confirmRollback: Boolean,
        updateMode: String,
        minSupportedVersionCode: Int,
        releaseNotes: String,
        scheduleMode: String,
        scheduledAtEpochMs: Long,
        overrideBaseUrl: String? = null
    ): Result<Triple<com.example.data.model.AppReleaseManifest, com.example.data.model.AppUpdateCenterState?, com.example.data.model.ReleaseRepositorySnapshot>> =
        withContext(Dispatchers.IO) {
            val baseUrl = baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val encodedId = URLEncoder.encode(releaseId, Charsets.UTF_8.name())
            val body = JSONObject().apply {
                put("confirmPublish", confirmPublish)
                put("confirmRollback", confirmRollback)
                put("updateMode", updateMode)
                put("minSupportedVersionCode", minSupportedVersionCode)
                put("releaseNotes", releaseNotes)
                put("scheduleMode", scheduleMode)
                put("scheduledAtEpochMs", scheduledAtEpochMs)
            }
            requestJson(
                "POST",
                "$baseUrl/api/admin/app-update/releases/$encodedId/promote",
                body,
                token = token
            ).mapCatching { obj ->
                val manifest = com.example.data.model.AppReleaseManifest.fromJson(obj.optJSONObject("manifest"))
                    ?: error("پاسخ انتشار نسخه نامعتبر است.")
                val center = obj.optJSONObject("center")?.let { com.example.data.model.AppUpdateCenterState.fromJson(it) }
                val repo = com.example.data.model.ReleaseRepositorySnapshot.fromJson(obj.optJSONObject("repository"))
                Triple(manifest, center, repo)
            }
        }

    suspend fun rollbackCentralRelease(
        token: String,
        releaseId: String,
        confirmRollback: Boolean,
        overrideBaseUrl: String? = null
    ): Result<Triple<com.example.data.model.AppReleaseManifest, com.example.data.model.AppUpdateCenterState?, com.example.data.model.ReleaseRepositorySnapshot>> =
        withContext(Dispatchers.IO) {
            val baseUrl = baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val encodedId = URLEncoder.encode(releaseId, Charsets.UTF_8.name())
            val body = JSONObject().apply {
                put("confirmRollback", confirmRollback)
            }
            requestJson(
                "POST",
                "$baseUrl/api/admin/app-update/releases/$encodedId/rollback",
                body,
                token = token
            ).mapCatching { obj ->
                val manifest = com.example.data.model.AppReleaseManifest.fromJson(obj.optJSONObject("manifest"))
                    ?: error("پاسخ بازگشت به نسخه قبلی نامعتبر است.")
                val center = obj.optJSONObject("center")?.let { com.example.data.model.AppUpdateCenterState.fromJson(it) }
                val repo = com.example.data.model.ReleaseRepositorySnapshot.fromJson(obj.optJSONObject("repository"))
                Triple(manifest, center, repo)
            }
        }

    suspend fun deleteStagedRelease(
        token: String,
        releaseId: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.ReleaseRepositorySnapshot> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedId = URLEncoder.encode(releaseId, Charsets.UTF_8.name())
        requestJson(
            "DELETE",
            "$baseUrl/api/admin/app-update/releases/$encodedId",
            payload = null,
            token = token
        ).map { obj ->
            com.example.data.model.ReleaseRepositorySnapshot.fromJson(obj.optJSONObject("repository"))
        }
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
        contactName: String = "",
        contactPhone: String = "",
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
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
            if (contactName.isNotBlank()) put("userName", contactName.trim())
            if (contactPhone.isNotBlank()) put("phone", contactPhone.trim())
            if (applicantProfileSnapshot != null) {
                put("applicantProfileSnapshot", applicantProfileSnapshot.toJsonObject())
            }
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

    suspend fun updateAdminTicket(
        token: String,
        ticketId: String,
        status: String? = null,
        priority: String? = null,
        category: String? = null,
        subject: String? = null,
        assignedAdminUsername: String? = null,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (!status.isNullOrBlank()) put("status", status.trim())
            if (!priority.isNullOrBlank()) put("priority", priority.trim())
            if (!category.isNullOrBlank()) put("category", category.trim())
            if (subject != null) put("subject", subject.trim())
            if (assignedAdminUsername != null) put("assignedAdminUsername", assignedAdminUsername.trim())
        }
        requestJson(
            "PATCH",
            "$baseUrl/api/admin/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}",
            body,
            token = token
        )
    }

    suspend fun deleteAdminTicket(
        token: String,
        ticketId: String,
        overrideBaseUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "DELETE",
            "$baseUrl/api/admin/tickets/${URLEncoder.encode(ticketId.trim(), "UTF-8")}",
            payload = null,
            token = token
        ).map { obj ->
            obj.optString("message", "").trim().ifBlank { "تیکت با موفقیت حذف شد." }
        }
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
        targetRole: String = "",
        targetOrganizationId: String = "",
        audienceMode: String = "ALL",
        targetUserIds: List<String> = emptyList(),
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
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
        val cleanMode = audienceMode.trim().uppercase().ifBlank { "ALL" }
        val cleanUserIds = targetUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val body = JSONObject().apply {
            put("title", title.trim())
            put("body", bodyText.trim())
            put("category", category)
            put("routeKey", routeKey)
            put("audienceMode", cleanMode)
            if (targetUserId.isNotBlank()) put("targetUserId", targetUserId.trim())
            if (cleanUserIds.isNotEmpty()) put("targetUserIds", JSONArray(cleanUserIds))
            if (targetRole.isNotBlank()) put("targetRole", targetRole.trim())
            if (targetOrganizationId.isNotBlank()) put("targetOrganizationId", targetOrganizationId.trim())
            if (targetSectionType.isNotBlank()) put("targetSectionType", targetSectionType.trim())
            if (targetSectionId.isNotBlank()) put("targetSectionId", targetSectionId.trim())
            if (targetMembershipStatus.isNotBlank()) put("targetMembershipStatus", targetMembershipStatus.trim())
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
                    audienceMode = cleanMode,
                    targetUserId = targetUserId.trim(),
                    targetUserIds = cleanUserIds,
                    targetRole = targetRole.trim(),
                    targetOrganizationId = targetOrganizationId.trim(),
                    targetSectionType = targetSectionType.trim(),
                    targetSectionId = targetSectionId.trim(),
                    targetMembershipStatus = targetMembershipStatus.trim(),
                    targetSummary = targetSummary.trim(),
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
        targetRole: String = "",
        targetOrganizationId: String = "",
        audienceMode: String = "ALL",
        targetUserIds: List<String> = emptyList(),
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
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
        val cleanMode = audienceMode.trim().uppercase().ifBlank { "ALL" }
        val cleanUserIds = targetUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val body = JSONObject().apply {
            put("title", title.trim())
            put("body", bodyText.trim())
            put("category", category)
            put("routeKey", routeKey)
            put("audienceMode", cleanMode)
            put("targetUserId", targetUserId.trim())
            put("targetUserIds", JSONArray(cleanUserIds))
            put("targetRole", targetRole.trim())
            put("targetOrganizationId", targetOrganizationId.trim())
            put("targetSectionType", targetSectionType.trim())
            put("targetSectionId", targetSectionId.trim())
            put("targetMembershipStatus", targetMembershipStatus.trim())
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
                    routeKey = routeKey,
                    audienceMode = cleanMode,
                    targetUserId = targetUserId.trim(),
                    targetUserIds = cleanUserIds,
                    targetRole = targetRole.trim(),
                    targetOrganizationId = targetOrganizationId.trim(),
                    targetSectionType = targetSectionType.trim(),
                    targetSectionId = targetSectionId.trim(),
                    targetMembershipStatus = targetMembershipStatus.trim(),
                    targetSummary = targetSummary.trim(),
                    targetVersionCode = targetVersionCode.coerceAtLeast(0),
                    targetVersionName = targetVersionName.trim(),
                    downloadUrl = cleanDownload,
                    actionLabel = actionLabel.trim()
                )
        }
    }

    suspend fun previewNotificationAudience(
        token: String,
        audienceMode: String = "ALL",
        targetUserId: String = "",
        targetUserIds: List<String> = emptyList(),
        targetRole: String = "",
        targetOrganizationId: String = "",
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
        overrideBaseUrl: String? = null
    ): Result<NotificationAudiencePreview> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("audienceMode", audienceMode.trim().uppercase().ifBlank { "ALL" })
            put("targetUserId", targetUserId.trim())
            put("targetUserIds", JSONArray(targetUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()))
            put("targetRole", targetRole.trim())
            put("targetOrganizationId", targetOrganizationId.trim())
            put("targetSectionType", targetSectionType.trim())
            put("targetSectionId", targetSectionId.trim())
            put("targetMembershipStatus", targetMembershipStatus.trim())
        }
        requestJson(
            "POST",
            "$baseUrl/api/admin/notifications/preview-audience",
            body,
            token = token
        ).map { obj ->
            com.example.data.mapper.AdminCrmJsonMappers.mapNotificationAudiencePreview(obj)
        }
    }

    suspend fun listNotificationDeliveryHistory(
        token: String,
        limit: Int = 50,
        overrideBaseUrl: String? = null
    ): Result<List<NotificationDeliveryLog>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "GET",
            "$baseUrl/api/admin/notifications/history?limit=${limit.coerceIn(1, 200)}",
            payload = null,
            token = token
        ).map { obj ->
            val arr = obj.optJSONArray("logs") ?: obj.optJSONArray("history") ?: JSONArray()
            com.example.data.mapper.AdminCrmJsonMappers.mapNotificationDeliveryLogs(arr)
        }
    }

    suspend fun deleteNotification(
        token: String,
        notificationId: String,
        overrideBaseUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "DELETE",
            "$baseUrl/api/admin/notifications/${URLEncoder.encode(notificationId.trim(), "UTF-8")}",
            payload = null,
            token = token
        ).map { obj ->
            obj.optString("message", "").trim().ifBlank { "اعلان با موفقیت حذف شد." }
        }
    }

    suspend fun listCrmMembers(
        token: String,
        query: com.example.data.model.CrmFilterQuery,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.CrmMembersPage> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            if (query.q.isNotBlank()) add("q=${URLEncoder.encode(query.q.trim(), "UTF-8")}")
            if (query.includeAdmins) add("includeAdmins=true")
            if (query.accountCategory.isNotBlank() && query.accountCategory != "ALL") add("accountCategory=${URLEncoder.encode(query.accountCategory, "UTF-8")}")
            if (query.sectionType.isNotBlank() && query.sectionType != "ALL") add("sectionType=${URLEncoder.encode(query.sectionType, "UTF-8")}")
            if (query.sectionId.isNotBlank()) add("sectionId=${URLEncoder.encode(query.sectionId.trim(), "UTF-8")}")
            if (query.membershipStatus.isNotBlank() && query.membershipStatus != "ALL") add("membershipStatus=${URLEncoder.encode(query.membershipStatus, "UTF-8")}")
            if (query.accountStatus.isNotBlank() && query.accountStatus != "ALL") add("accountStatus=${URLEncoder.encode(query.accountStatus, "UTF-8")}")
            if (query.role.isNotBlank() && query.role != "ALL") add("role=${URLEncoder.encode(query.role, "UTF-8")}")
            if (query.subscriptionFilter.isNotBlank() && query.subscriptionFilter != "ALL") {
                add("subscriptionFilter=${URLEncoder.encode(query.subscriptionFilter, "UTF-8")}")
            }
            if (query.profileStatusFilter.isNotBlank() && query.profileStatusFilter != "ALL") {
                add("profileStatusFilter=${URLEncoder.encode(query.profileStatusFilter, "UTF-8")}")
            }
            if (query.inactiveDaysMin.isNotBlank()) add("inactiveDaysMin=${URLEncoder.encode(query.inactiveDaysMin.trim(), "UTF-8")}")
            add("sortBy=${URLEncoder.encode(query.sortBy, "UTF-8")}")
            add("sortDir=${URLEncoder.encode(query.sortDir, "UTF-8")}")
            add("page=${query.page.coerceAtLeast(1)}")
            add("pageSize=${query.pageSize.coerceIn(5, 100)}")
        }.joinToString("&")
        requestJson("GET", "$baseUrl/api/admin/crm/members?$params", payload = null, token = token).map { obj ->
            com.example.data.mapper.AdminCrmJsonMappers.mapCrmMembersPage(obj)
        }
    }

    suspend fun getCrmDuplicatePhones(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<DuplicatePhoneScanResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/crm/duplicate-phones", payload = null, token = token).map { obj ->
            com.example.data.mapper.AdminCrmJsonMappers.mapDuplicatePhoneScanResult(obj)
        }
    }

    suspend fun mergeCrmDuplicateUsers(
        token: String,
        primaryUserId: String,
        secondaryUserId: String,
        resolvedPhone: String = "",
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<UserMergeResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("primaryUserId", primaryUserId.trim())
            put("secondaryUserId", secondaryUserId.trim())
            if (resolvedPhone.isNotBlank()) put("resolvedPhone", resolvedPhone.trim())
            put("confirmMerge", true)
            if (reason.isNotBlank()) put("reason", reason.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/crm/users/merge", body, token = token).map { obj ->
            com.example.data.mapper.AdminCrmJsonMappers.mapUserMergeResult(obj)
        }
    }

    suspend fun getCrmMemberDetail(
        token: String,
        userId: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.CrmMemberDetail> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson(
            "GET",
            "$baseUrl/api/admin/crm/members/${encodePathSegment(userId)}",
            payload = null,
            token = token
        ).map { obj ->
            com.example.data.mapper.AdminCrmJsonMappers.mapCrmMemberDetail(obj)
        }
    }

    suspend fun bulkCrmMemberAction(
        token: String,
        userIds: List<String>,
        action: String,
        durationDays: Int = 30,
        adminNote: String = "",
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("userIds", JSONArray(userIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()))
            put("action", action.trim().uppercase())
            put("durationDays", durationDays.coerceIn(0, 365))
            if (adminNote.isNotBlank()) {
                put("adminNote", adminNote.trim())
                put("reason", adminNote.trim())
            }
        }
        requestJson("POST", "$baseUrl/api/admin/crm/members/bulk-action", body, token = token)
    }

    suspend fun reviewCrmMembership(
        token: String,
        source: String,
        membershipId: String,
        action: String,
        adminNote: String = "",
        extendDays: Int = 30,
        overrideBaseUrl: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("action", action.trim().uppercase())
            if (adminNote.isNotBlank()) {
                put("adminNote", adminNote.trim())
                put("reason", adminNote.trim())
            }
            if (extendDays > 0) put("durationDays", extendDays.coerceIn(1, 365))
        }
        val cleanAction = action.trim().uppercase()
        val path = if (cleanAction == "RENEW" || cleanAction == "EXTEND") {
            "$baseUrl/api/admin/crm/memberships/${encodePathSegment(source)}/${encodePathSegment(membershipId)}/renew"
        } else {
            "$baseUrl/api/admin/crm/memberships/${encodePathSegment(source)}/${encodePathSegment(membershipId)}"
        }
        requestJson("PATCH", path, body, token = token)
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
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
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
            if (applicantProfileSnapshot != null) {
                put("applicantProfileSnapshot", applicantProfileSnapshot.toJsonObject())
            }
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
        val canManage: Boolean = false,
        val accessStatus: com.example.data.model.TeamForumAccessStatus = com.example.data.model.TeamForumAccessStatus.NONE,
        val reason: String = "",
        val grantedAtMs: Long = 0L,
        val authorizedUserIds: Set<String> = emptySet(),
        val members: List<com.example.data.model.TeamForumMemberRecord> = emptyList()
    )

    data class TeamForumMutationResult(
        val authorizedUserIds: Set<String> = emptySet(),
        val members: List<com.example.data.model.TeamForumMemberRecord> = emptyList(),
        val member: com.example.data.model.TeamForumMemberRecord? = null
    )

    data class ChatMessagesPage(
        val messages: List<ChatMessage> = emptyList(),
        val hasMore: Boolean = false,
        val nextBeforeId: String = ""
    )

    private fun parseTeamForumMember(m: JSONObject?): com.example.data.model.TeamForumMemberRecord? {
        if (m == null) return null
        val uid = m.optString("userId", "").trim()
        if (uid.isBlank()) return null
        return com.example.data.model.TeamForumMemberRecord(
            userId = uid,
            accountType = m.optString("accountType", "user").trim().ifBlank { "user" },
            fullName = m.optString("fullName", "").trim(),
            username = m.optString("username", "").trim(),
            phone = m.optString("phone", "").trim(),
            role = m.optString("role", "").trim(),
            status = com.example.data.model.TeamForumMemberStatus.fromRaw(m.optString("status", "ACTIVE")),
            grantedAtMs = m.optLong("grantedAtMs", 0L),
            grantedBy = m.optString("grantedBy", "").trim(),
            updatedAtMs = m.optLong("updatedAtMs", 0L),
            updatedBy = m.optString("updatedBy", "").trim(),
            disabledAtMs = if (m.isNull("disabledAtMs")) null else m.optLong("disabledAtMs", 0L).takeIf { it > 0L },
            revokedAtMs = if (m.isNull("revokedAtMs")) null else m.optLong("revokedAtMs", 0L).takeIf { it > 0L },
            reason = m.optString("reason", "").trim(),
            isPrimaryOwner = m.optBoolean("isPrimaryOwner", false),
            accountRevoked = m.optBoolean("accountRevoked", false),
            accountDeleted = m.optBoolean("accountDeleted", false)
        )
    }

    private fun parseTeamForumMembersArray(arr: JSONArray?): List<com.example.data.model.TeamForumMemberRecord> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                parseTeamForumMember(arr.optJSONObject(i))?.let(::add)
            }
        }
    }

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
            val canAccess = obj.optBoolean("canAccess", false)
            val rawStatus = obj.optString("accessStatus", "")
            val status = if (rawStatus.isNotBlank()) {
                com.example.data.model.TeamForumAccessStatus.fromRaw(rawStatus)
            } else if (canAccess) {
                com.example.data.model.TeamForumAccessStatus.GRANTED
            } else {
                com.example.data.model.TeamForumAccessStatus.NONE
            }
            TeamForumAccessInfo(
                canAccess = canAccess,
                canManage = obj.optBoolean("canManage", false),
                accessStatus = status,
                reason = obj.optString("reason", "").trim(),
                grantedAtMs = obj.optLong("grantedAtMs", 0L),
                authorizedUserIds = ids,
                members = parseTeamForumMembersArray(obj.optJSONArray("members"))
            )
        }
    }

    suspend fun lookupTeamForumUsers(
        token: String,
        query: String,
        overrideBaseUrl: String? = null
    ): Result<List<com.example.data.model.TeamForumUserLookupResult>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        requestJson("GET", "$baseUrl/api/admin/team-forum/users/lookup?q=$encoded", payload = null, token = token).map { obj ->
            val arr = obj.optJSONArray("users") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val u = arr.optJSONObject(i) ?: continue
                    val uid = u.optString("userId", "").trim()
                    if (uid.isBlank()) continue
                    add(
                        com.example.data.model.TeamForumUserLookupResult(
                            userId = uid,
                            accountType = u.optString("accountType", "user").trim(),
                            fullName = u.optString("fullName", "").trim(),
                            username = u.optString("username", "").trim(),
                            phone = u.optString("phone", "").trim(),
                            role = u.optString("role", "").trim(),
                            isRevoked = u.optBoolean("isRevoked", false),
                            isPrimaryOwner = u.optBoolean("isPrimaryOwner", false),
                            hasImplicitRoleAccess = u.optBoolean("hasImplicitRoleAccess", false),
                            currentForumStatus = u.optString("currentForumStatus", "NONE").trim()
                        )
                    )
                }
            }
        }
    }

    suspend fun changeTeamForumMemberAccess(
        token: String,
        userId: String,
        action: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<TeamForumMutationResult> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("userId", userId.trim())
            put("action", action.trim().uppercase())
            if (reason.isNotBlank()) put("reason", reason.trim())
        }
        requestJson("PUT", "$baseUrl/api/admin/team-forum/access", body, token = token).map { obj ->
            val idsArr = obj.optJSONArray("authorizedUserIds") ?: JSONArray()
            val ids = buildSet {
                for (i in 0 until idsArr.length()) {
                    idsArr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            TeamForumMutationResult(
                authorizedUserIds = ids,
                members = parseTeamForumMembersArray(obj.optJSONArray("members")),
                member = parseTeamForumMember(obj.optJSONObject("member"))
            )
        }
    }

    suspend fun updateTeamForumAccess(
        token: String,
        userId: String,
        grant: Boolean,
        overrideBaseUrl: String? = null
    ): Result<Set<String>> = changeTeamForumMemberAccess(
        token = token,
        userId = userId,
        action = if (grant) "GRANT" else "REVOKE",
        overrideBaseUrl = overrideBaseUrl
    ).map { it.authorizedUserIds }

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
                    add(PortalJsonMappers.mapChatMessage(m, roomId, baseUrl))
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
        val permsRaw = json.opt("permissions")
        val perms = when (permsRaw) {
            is JSONArray -> buildList {
                for (i in 0 until permsRaw.length()) {
                    permsRaw.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            is String -> permsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
            else -> emptyList()
        }
        val username = json.optString("username", fallbackUsername).ifBlank { fallbackUsername }
        val managedOrgId = json.optString("managedOrganizationId", json.optString("managed_organization_id", ""))
        val organizationId = json.optString("organizationId", json.optString("organization_id", managedOrgId)).ifBlank { managedOrgId }
        val displayTitle = json.optString("displayTitle", json.optString("display_title", ""))
        val firstName = json.optString("firstName", json.optString("first_name", ""))
        val lastName = json.optString("lastName", json.optString("last_name", ""))
        val phone = json.optString("phone", "")
        val isRevoked = json.optBoolean("isRevoked", json.optBoolean("is_revoked", false))
        val phoneVerified = json.optBoolean("phoneVerified", json.optBoolean("phone_verified", !isRevoked))
        val meta = parseProfileMeta(json)
        val profilePhotos = parseProfilePhotos(json.optJSONArray("profilePhotos"), baseUrl = baseUrl)
        val rawAvatar = json.optString("avatarUrl", json.optString("avatar_url", meta["avatarUrl"].orEmpty()))
        val resolvedAvatar = resolveServerMediaUrl(rawAvatar, baseUrl)
            .ifBlank { profilePhotos.firstOrNull { it.isPrimary }?.imageUrl.orEmpty() }
            .ifBlank { profilePhotos.firstOrNull()?.imageUrl.orEmpty() }
        val adminPublicUsername = IdentityValidators.normalizePublicUsername(
            json.optString("publicUsername", json.optString("public_username", meta["publicUsername"].orEmpty().ifBlank { username }))
        )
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
            publicUsername = adminPublicUsername,
            role = parsedRole,
            roleLabel = parsedRole.persianLabel,
            angelsStatus = AngelsStatus.APPROVED,
            organizationId = organizationId,
            position = UserPosition.fromRaw(json.optString("position", "SPECIALIZED")),
            chatRulesAccepted = true,
            permissions = perms,
            mustChangePassword = json.optBoolean("mustChangePassword", json.optBoolean("must_change_password", false)),
            token = json.optString("token", ""),
            tokenVersion = json.optLong("tokenVersion", json.optLong("token_version", 1L)),
            ageGroup = json.optString("ageGroup", ""),
            primaryInstrument = json.optString("primaryInstrument", ""),
            goalSummary = json.optString("goalSummary", ""),
            profileMeta = meta,
            managedOrganizationId = managedOrgId,
            displayTitle = displayTitle,
            isRevoked = isRevoked,
            avatarUrl = resolvedAvatar,
            identityComplete = json.optBoolean("identityComplete", true),
            profilePhotos = profilePhotos,
            isPrimaryOwner = json.optBoolean("isPrimaryOwner", json.optBoolean("is_primary_owner", false)),
            adminTier = json.optInt("adminTier", json.optInt("admin_tier", 0)),
            accountStatus = json.optString("accountStatus", json.optString("account_status", "ACTIVE")),
            city = json.optString("city", meta["city"].orEmpty()),
            specialty = json.optString("specialty", meta["specialty"].orEmpty()),
            bio = json.optString("bio", json.optString("goalSummary", "")),
            isProfileCreated = json.optBoolean("isProfileCreated", true),
            isProfileComplete = json.optBoolean("isProfileComplete", true),
            profileCompletedBy = json.optString("profileCompletedBy", "USER"),
            profileCompletionPercent = json.optInt("profileCompletionPercent", 100),
            createdAt = json.optString("createdAt", json.optString("created_at", ""))
        )
    }

    private fun defaultHttpErrorMessage(statusCode: Int, rawErrorField: String, code: String): String =
        when {
            statusCode == 400 -> "درخواست نامعتبر است (کد ۴۰۰)."
            statusCode == 401 -> "نشست کاربری معتبر نیست یا منقضی شده است. لطفاً دوباره وارد شوید."
            statusCode == 403 -> "شما مجوز دسترسی به این بخش را ندارید."
            statusCode == 404 || code.equals("NOT_FOUND", ignoreCase = true) ->
                "سرویس یا منبع مورد نظر در نسخه فعلی سرور یافت نشد (کد ۴۰۴)."
            statusCode == 409 -> "تعارض در داده‌ها رخ داده است. لطفاً صفحه را تازه‌سازی و دوباره تلاش کنید (کد ۴۰۹)."
            statusCode == 422 -> "داده‌های ارسالی معتبر نیستند (کد ۴۲۲)."
            statusCode in 500..599 -> "خطای داخلی سرور رخ داده است (کد $statusCode)."
            rawErrorField.isNotBlank() && !rawErrorField.matches(Regex("^[A-Z0-9_]{3,64}$")) ->
                rawErrorField
            else -> "خطای سرور (کد $statusCode)"
        }

    internal fun requestJson(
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
            val parsedJson = if (rawResponse.isBlank()) JSONObject() else runCatching { JSONObject(rawResponse) }.getOrNull()
            if (statusCode in 200..299) {
                val json = parsedJson ?: return Result.failure(
                    BackendHttpException(
                        statusCode = 502,
                        errorCode = "INVALID_JSON",
                        message = "پاسخ دریافتی از سرور قالب JSON معتبر ندارد."
                    )
                )
                val bodyServerNow = json.optLong("serverNowMs", json.optLong("serverEpochMs", 0L))
                if (bodyServerNow > 0L) {
                    ServerClock.syncFromServerEpoch(bodyServerNow)
                }
                Result.success(json)
            } else {
                val json = parsedJson ?: JSONObject()
                val rawErrorField = json.optString("error", "").trim()
                val rawMessageField = json.optString("message", "").trim()
                val rawCodeField = json.optString("code", "").trim()
                val code = rawCodeField.ifBlank {
                    if (rawErrorField.matches(Regex("^[A-Z0-9_]{3,64}$"))) rawErrorField else ""
                }
                val msg = rawMessageField.ifBlank {
                    defaultHttpErrorMessage(statusCode, rawErrorField, code)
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
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(
                IllegalStateException("زمان انتظار برای پاسخ سرور به پایان رسید (Timeout).", e)
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "ارتباط با سرور برقرار نشد: ${e.localizedMessage ?: "خطای شبکه"}",
                    e
                )
            )
        } finally {
            connection?.disconnect()
        }
    }

    // --- SECTION 2: PASSWORDLESS IDENTITY-BASED ACCOUNT RECOVERY ---

    suspend fun verifyIdentityRecovery(
        phone: String,
        fullName: String = "",
        newPassword: String = "",
        confirmPassword: String = "",
        stepUpFullName: String = "",
        deviceHint: String = "android",
        overrideBaseUrl: String? = null
    ): Result<RecoveryVerificationBundle> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val normalizedPhone = IdentityValidators.normalizeIranianMobile(phone) ?: phone.trim()
        val effectiveFullName = fullName.trim().ifBlank { stepUpFullName.trim() }
        val body = JSONObject().apply {
            put("phone", normalizedPhone)
            if (effectiveFullName.isNotBlank()) put("fullName", effectiveFullName)
            if (newPassword.isNotBlank()) {
                put("newPassword", newPassword)
                put("confirmPassword", confirmPassword)
            }
            if (stepUpFullName.isNotBlank()) put("stepUpFullName", stepUpFullName.trim())
            if (deviceHint.isNotBlank()) put("deviceHint", deviceHint.trim())
        }
        requestJson("POST", "$baseUrl/api/auth/recovery/verify-identity", body, token = null).map { obj ->
            val sessionJson = obj.optJSONObject("session") ?: obj
            val parsedSession = parseUserSession(sessionJson, baseUrl = baseUrl)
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
        contactName: String = "",
        contactPhone: String = "",
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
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
            if (contactName.isNotBlank()) put("userName", contactName.trim())
            if (contactPhone.isNotBlank()) put("phone", contactPhone.trim())
            if (applicantProfileSnapshot != null) {
                put("applicantProfileSnapshot", applicantProfileSnapshot.toJsonObject())
            }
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
        overrideBaseUrl: String? = null
    ): Result<SectionMembershipItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("action", action.wireValue)
            if (adminNote.isNotBlank()) put("adminNote", adminNote.trim())
        }
        val path = "/api/admin/section-memberships/${URLEncoder.encode(membershipId.trim(), "UTF-8")}"
        requestJson("PATCH", "$baseUrl$path", body, token = token).map { obj ->
            val mObj = obj.optJSONObject("membership") ?: obj
            parseSectionMembershipItem(mObj)
        }
    }

    suspend fun renewSectionMembership(
        token: String,
        membershipId: String,
        durationDays: Int = 30,
        reason: String = "",
        expectedVersion: Int? = null,
        overrideBaseUrl: String? = null
    ): Result<SectionMembershipItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("durationDays", durationDays.coerceIn(1, 365))
            if (reason.isNotBlank()) put("reason", reason.trim())
            if (expectedVersion != null && expectedVersion > 0) put("expectedVersion", expectedVersion)
        }
        val path = "/api/admin/section-memberships/${URLEncoder.encode(membershipId.trim(), "UTF-8")}/renew"
        requestJson("POST", "$baseUrl$path", body, token = token).map { obj ->
            val mObj = obj.optJSONObject("membership") ?: obj
            parseSectionMembershipItem(mObj)
        }
    }

    suspend fun bulkSectionMembershipAction(
        token: String,
        membershipIds: List<String>,
        action: SectionManagementAction,
        adminNote: String = "",
        durationDays: Int = 30,
        overrideBaseUrl: String? = null
    ): Result<List<SectionMembershipItem>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val cleanIds = membershipIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val body = JSONObject().apply {
            put("membershipIds", JSONArray(cleanIds))
            put("action", action.wireValue)
            if (adminNote.isNotBlank()) put("adminNote", adminNote.trim())
            put("durationDays", durationDays.coerceIn(1, 365))
        }
        requestJson("POST", "$baseUrl/api/admin/section-memberships/bulk-action", body, token = token).map { obj ->
            parseSectionMembershipList(obj.optJSONArray("updated"))
        }
    }

    suspend fun getUnifiedMembershipDossier(
        token: String,
        membershipId: String,
        overrideBaseUrl: String? = null
    ): Result<MembershipDetailDossier> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val path = "/api/admin/section-memberships/${URLEncoder.encode(membershipId.trim(), "UTF-8")}/detail"
        requestJson("GET", "$baseUrl$path", null, token = token).map { obj ->
            parseMembershipDetailDossier(obj)
        }
    }

    suspend fun getUnifiedStructureCatalog(
        token: String,
        sectionType: SectionType? = null,
        statusBucket: String = "ALL",
        overrideBaseUrl: String? = null
    ): Result<Pair<List<UnifiedStructureItem>, List<HierarchicalFilterNode>>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            if (sectionType != null) add("sectionType=${URLEncoder.encode(sectionType.wireValue, "UTF-8")}")
            if (statusBucket.isNotBlank() && statusBucket != "ALL") add("status=${URLEncoder.encode(statusBucket, "UTF-8")}")
        }.joinToString("&")
        val q = if (params.isNotBlank()) "?$params" else ""
        requestJson("GET", "$baseUrl/api/admin/unified/structures$q", null, token = token).map { obj ->
            val root = obj.optJSONObject("data") ?: obj
            val structures = buildList {
                val arr = root.optJSONArray("structures")
                    ?: obj.optJSONArray("structures")
                    ?: root.optJSONArray("items")
                    ?: obj.optJSONArray("items")
                    ?: JSONArray()
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(parseUnifiedStructureItem(it)) }
                }
            }
            val tree = parseHierarchicalFilterTree(root.optJSONArray("filterTree") ?: obj.optJSONArray("filterTree"))
            structures to tree
        }
    }

    suspend fun getUnifiedStructureDetail(
        token: String,
        sectionType: SectionType,
        sectionId: String,
        overrideBaseUrl: String? = null
    ): Result<UnifiedStructureDetail> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val path = "/api/admin/unified/structures/${encodePathSegment(sectionType.wireValue)}/${encodePathSegment(sectionId)}"
        requestJson("GET", "$baseUrl$path", null, token = token).map { obj ->
            val sObj = obj.optJSONObject("structure") ?: obj
            val activities = PortalJsonMappers.mapClubExecutiveRequests(
                JSONObject().put("items", obj.optJSONArray("recentActivities") ?: JSONArray())
            )
            UnifiedStructureDetail(
                structure = parseUnifiedStructureItem(sObj),
                activeMembers = parseUnifiedMembershipRowList(obj.optJSONArray("activeMembers")),
                pendingRequests = parseUnifiedMembershipRowList(obj.optJSONArray("pendingRequests")),
                expiredOrRevokedMembers = parseUnifiedMembershipRowList(obj.optJSONArray("expiredOrRevokedMembers")),
                auditLogs = parseSectionAuditLogList(obj.optJSONArray("auditLogs")),
                recentActivities = activities
            )
        }
    }

    suspend fun updateUnifiedStructureSettings(
        token: String,
        update: StructureSettingsUpdate,
        overrideBaseUrl: String? = null
    ): Result<UnifiedStructureItem> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (update.title.isNotBlank()) put("title", update.title.trim())
            put("city", update.city.trim())
            put("address", update.address.trim())
            put("description", update.description.trim())
            put("infrastructure", update.infrastructure.trim())
            put("equipment", update.equipment.trim())
            put("facilities", JSONArray(update.facilities))
            put("capacityCount", update.capacity.coerceAtLeast(0))
            put("capacity", update.capacity.coerceAtLeast(0))
            put("active", update.active)
            put("membershipEnabled", update.membershipEnabled)
            if (update.expectedVersion != null && update.expectedVersion > 0) {
                put("expectedVersion", update.expectedVersion)
            }
        }
        val path = "/api/admin/unified/structures/${encodePathSegment(update.sectionType.wireValue)}/${encodePathSegment(update.sectionId)}"
        requestJson("PATCH", "$baseUrl$path", body, token = token).map { obj ->
            parseUnifiedStructureItem(obj.optJSONObject("structure") ?: obj)
        }
    }

    suspend fun listUnifiedMemberships(
        token: String,
        query: UnifiedMembershipsQuery,
        overrideBaseUrl: String? = null
    ): Result<UnifiedMembershipsPage> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            add("filterKey=${URLEncoder.encode(query.filterKey, "UTF-8")}")
            add("status=${URLEncoder.encode(query.statusBucket, "UTF-8")}")
            if (query.searchQuery.isNotBlank()) add("q=${URLEncoder.encode(query.searchQuery.trim(), "UTF-8")}")
            add("sortBy=${URLEncoder.encode(query.sortBy, "UTF-8")}")
            add("sortDir=${URLEncoder.encode(query.sortDir, "UTF-8")}")
            add("page=${query.page.coerceAtLeast(1)}")
            add("pageSize=${query.pageSize.coerceIn(5, 100)}")
        }.joinToString("&")
        requestJson("GET", "$baseUrl/api/admin/unified/memberships?$params", null, token = token).map { obj ->
            val kObj = obj.optJSONObject("kpis") ?: JSONObject()
            UnifiedMembershipsPage(
                rows = parseUnifiedMembershipRowList(obj.optJSONArray("items") ?: obj.optJSONArray("rows")),
                total = obj.optInt("total", 0),
                page = obj.optInt("page", query.page),
                pageSize = obj.optInt("pageSize", query.pageSize),
                totalPages = obj.optInt("totalPages", 1).coerceAtLeast(1),
                kpis = UnifiedMembershipKpis(
                    total = kObj.optInt("total", 0),
                    pending = kObj.optInt("pending", 0),
                    pendingOnly = kObj.optInt("pendingOnly", 0),
                    underReview = kObj.optInt("underReview", 0),
                    active = kObj.optInt("active", 0),
                    expiringSoon = kObj.optInt("expiringSoon", 0),
                    expired = kObj.optInt("expired", 0),
                    rejected = kObj.optInt("rejected", 0),
                    revoked = kObj.optInt("revoked", 0),
                    suspended = kObj.optInt("suspended", 0),
                    newToday = kObj.optInt("newToday", 0)
                )
            )
        }
    }

    suspend fun getUnifiedAnalyticsReport(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<AdminAnalyticsReport> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/unified/reports", null, token = token).map { obj ->
            parseAdminAnalyticsReport(obj)
        }
    }

    suspend fun exportUnifiedMembershipsCsv(
        token: String,
        filterKey: String = "ALL",
        statusBucket: String = "ALL",
        searchQuery: String = "",
        overrideBaseUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            add("filterKey=${URLEncoder.encode(filterKey, "UTF-8")}")
            add("status=${URLEncoder.encode(statusBucket, "UTF-8")}")
            if (searchQuery.isNotBlank()) add("q=${URLEncoder.encode(searchQuery.trim(), "UTF-8")}")
        }.joinToString("&")
        requestText("GET", "$baseUrl/api/admin/unified/export.csv?$params", token = token)
    }

    suspend fun exportUnifiedXlsx(
        token: String,
        dataset: XlsxExportDataset,
        filterKey: String = "ALL",
        statusBucket: String = "ALL",
        searchQuery: String = "",
        sectionTypeFilter: String = "",
        accountCategory: String = "ALL",
        overrideBaseUrl: String? = null
    ): Result<Pair<String, ByteArray>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = buildList {
            add("dataset=${URLEncoder.encode(dataset.wireKey, "UTF-8")}")
            add("format=json")
            if (filterKey.isNotBlank() && filterKey != "ALL") add("filterKey=${URLEncoder.encode(filterKey, "UTF-8")}")
            if (statusBucket.isNotBlank() && statusBucket != "ALL") add("status=${URLEncoder.encode(statusBucket, "UTF-8")}")
            if (searchQuery.isNotBlank()) add("q=${URLEncoder.encode(searchQuery.trim(), "UTF-8")}")
            if (sectionTypeFilter.isNotBlank() && sectionTypeFilter != "ALL") add("sectionType=${URLEncoder.encode(sectionTypeFilter, "UTF-8")}")
            if (accountCategory.isNotBlank() && accountCategory != "ALL") add("accountCategory=${URLEncoder.encode(accountCategory, "UTF-8")}")
        }.joinToString("&")
        requestJson("GET", "$baseUrl/api/admin/unified/export.xlsx?$params", payload = null, token = token).map { obj ->
            val fname = obj.optString("filename", "${dataset.defaultFilenamePrefix}.xlsx")
            val b64 = obj.optString("base64", "")
            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
            fname to bytes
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
            parseSectionAuditLogList(obj.optJSONArray("logs"))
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

    private fun parseRenewalHistory(arr: JSONArray?): List<RenewalHistoryEntry> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                add(
                    RenewalHistoryEntry(
                        id = r.optString("id", ""),
                        renewedBy = r.optString("renewedBy", r.optString("renewed_by", "")),
                        actorRole = r.optString("actorRole", r.optString("actor_role", "")),
                        renewedAt = r.optString("renewedAt", r.optString("renewed_at", "")),
                        durationDays = r.optInt("durationDays", r.optInt("duration_days", 30)),
                        previousStatus = r.optString("previousStatus", r.optString("previous_status", "")),
                        previousEndAt = r.optString("previousEndAt", r.optString("previous_end_at", "")),
                        newStartAt = r.optString("newStartAt", r.optString("new_start_at", "")),
                        newEndAt = r.optString("newEndAt", r.optString("new_end_at", "")),
                        preservedRemainingDays = r.optInt("preservedRemainingDays", r.optInt("preserved_remaining_days", 0)),
                        reason = r.optString("reason", "")
                    )
                )
            }
        }
    }

    private fun parseSectionAuditLogList(arr: JSONArray?): List<SectionMembershipAuditLog> {
        if (arr == null) return emptyList()
        return buildList {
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

    fun parseSectionMembershipItem(obj: JSONObject): SectionMembershipItem {
        return SectionMembershipItem(
            id = obj.optString("id"),
            userId = obj.optString("userId", obj.optString("user_id", "")),
            userName = obj.optString("userName", obj.optString("user_name", "")),
            userPhone = obj.optString("userPhone", obj.optString("user_phone", "")),
            userAvatarUrl = obj.optString("userAvatarUrl", obj.optString("user_avatar_url", "")),
            sectionType = SectionType.fromRaw(obj.optString("sectionType", obj.optString("section_type", ""))),
            sectionId = obj.optString("sectionId", obj.optString("section_id", "")),
            sectionTitle = obj.optString("sectionTitle", obj.optString("section_title", "")),
            trackKey = obj.optString("trackKey", obj.optString("track_key", "PUBLIC")),
            subUnit = obj.optString("subUnit", obj.optString("sub_unit", "")),
            structureCategory = obj.optString("structureCategory", obj.optString("mainCategoryLabel", "")),
            structureSubCategory = obj.optString("structureSubCategory", obj.optString("subCategoryLabel", "")),
            status = SectionMembershipStatus.fromRaw(obj.optString("status", "PENDING")),
            requestNote = obj.optString("requestNote", obj.optString("request_note", "")),
            adminNote = obj.optString("adminNote", obj.optString("admin_note", "")),
            rejectionReason = obj.optString("rejectionReason", obj.optString("rejection_reason", "")),
            cancellationReason = obj.optString("cancellationReason", obj.optString("cancellation_reason", "")),
            reviewedBy = obj.optString("reviewedBy", obj.optString("reviewed_by", "")),
            reviewedAt = obj.optString("reviewedAt", obj.optString("reviewed_at", "")),
            approvedBy = obj.optString("approvedBy", obj.optString("approved_by", "")),
            approvedAt = obj.optString("approvedAt", obj.optString("approved_at", "")),
            startAt = obj.optString("startAt", obj.optString("start_at", "")),
            startAtMs = obj.optLong("startAtMs", obj.optLong("start_at_ms", 0L)),
            endAt = obj.optString("endAt", obj.optString("end_at", "")),
            endAtMs = obj.optLong("endAtMs", obj.optLong("end_at_ms", 0L)),
            expiredAt = obj.optString("expiredAt", obj.optString("expired_at", "")),
            daysRemaining = obj.optInt("daysRemaining", obj.optInt("days_remaining", 0)),
            isExpiringSoon = obj.optBoolean("isExpiringSoon", obj.optBoolean("is_expiring_soon", false)),
            renewalCount = obj.optInt("renewalCount", obj.optInt("renewal_count", 0)),
            renewalHistory = parseRenewalHistory(obj.optJSONArray("renewalHistory")),
            version = obj.optInt("version", 1).coerceAtLeast(1),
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
            all.filter {
                it.status == SectionMembershipStatus.REJECTED ||
                    it.status == SectionMembershipStatus.REVOKED ||
                    it.status == SectionMembershipStatus.EXPIRED
            }
        }
        val cObj = obj.optJSONObject("counts")
        val counts = if (cObj != null) {
            SectionMembershipCounts(
                total = cObj.optInt("total", all.size),
                pending = cObj.optInt("pending", pending.size),
                pendingOnly = cObj.optInt("pendingOnly", all.count { it.status == SectionMembershipStatus.PENDING }),
                underReview = cObj.optInt("underReview", all.count { it.status == SectionMembershipStatus.UNDER_REVIEW }),
                active = cObj.optInt("active", active.size),
                expiringSoon = cObj.optInt("expiringSoon", all.count { it.isExpiringSoon }),
                expired = cObj.optInt("expired", all.count { it.status == SectionMembershipStatus.EXPIRED }),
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
                expiringSoon = all.count { it.isExpiringSoon },
                expired = all.count { it.status == SectionMembershipStatus.EXPIRED },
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

    private fun parseUnifiedStructureItem(obj: JSONObject): UnifiedStructureItem {
        val rawFacilities = obj.opt("facilities")
        val facilities = when (rawFacilities) {
            is JSONArray -> buildList {
                for (i in 0 until rawFacilities.length()) {
                    rawFacilities.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            is String -> rawFacilities.split(",", "\n", "،").map { it.trim() }.filter { it.isNotBlank() }
            else -> emptyList()
        }
        val rawManagers = obj.opt("assignedManagers")
        val managers = when (rawManagers) {
            is JSONArray -> buildList {
                for (i in 0 until rawManagers.length()) {
                    rawManagers.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            is String -> rawManagers.split(",", "\n").map { it.trim() }.filter { it.isNotBlank() }
            else -> emptyList()
        }
        val capVal = obj.optInt("capacityCount", obj.optInt("capacity", 0))
        val actVal = obj.optInt("activeCount", obj.optInt("activeMembersCount", 0))
        val isUnlim = if (obj.has("isUnlimited")) obj.optBoolean("isUnlimited", capVal <= 0) else capVal <= 0
        val remVal = if (obj.has("remainingCapacity")) {
            obj.optInt("remainingCapacity", -1)
        } else if (isUnlim) {
            -1
        } else {
            (capVal - actVal).coerceAtLeast(0)
        }
        val utilPct = obj.optDouble("utilizationPercent", if (!isUnlim && capVal > 0) kotlin.math.round((actVal * 1000.0) / capVal) / 10.0 else 0.0)
        return UnifiedStructureItem(
            id = obj.optString("id"),
            sectionType = SectionType.fromRaw(obj.optString("sectionType", "HOUSE")),
            title = obj.optString("title", obj.optString("name", "")),
            subCategoryKey = obj.optString("subGroup", obj.optString("subCategoryKey", "")),
            subCategoryLabel = obj.optString("subGroupLabel", obj.optString("subCategoryLabel", "")),
            sectorKey = obj.optString("sectorKey", obj.optString("subGroup", "")),
            city = obj.optString("city", ""),
            address = obj.optString("address", ""),
            description = obj.optString("description", ""),
            infrastructure = obj.optString("infrastructure", ""),
            equipment = obj.optString("equipment", ""),
            facilities = facilities,
            capacity = capVal,
            remainingCapacity = remVal,
            utilizationPercent = utilPct,
            isUnlimited = isUnlim,
            capacityStatus = obj.optString("capacityStatus", if (isUnlim) "UNLIMITED" else "AVAILABLE"),
            version = obj.optInt("version", 1).coerceAtLeast(1),
            active = obj.optBoolean("active", true),
            membershipEnabled = obj.optBoolean("membershipEnabled", obj.optBoolean("active", true)),
            statusLabel = obj.optString("statusLabel", if (obj.optBoolean("active", true)) "فعال" else "غیرفعال"),
            sourceKind = obj.optString("source", obj.optString("sourceKind", "CORE")),
            assignedManagers = managers,
            activeMembersCount = actVal,
            pendingRequestsCount = obj.optInt("pendingCount", obj.optInt("pendingRequestsCount", 0)),
            expiringSoonCount = obj.optInt("expiringSoonCount", 0),
            expiredCount = obj.optInt("expiredCount", 0),
            rejectedCount = obj.optInt("rejectedCount", 0),
            revokedCount = obj.optInt("revokedCount", 0),
            totalMembershipsCount = obj.optInt("totalRecordsCount", obj.optInt("totalMembershipsCount", 0))
        )
    }

    private fun parseHierarchicalFilterTree(arr: JSONArray?): List<HierarchicalFilterNode> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val n = arr.optJSONObject(i) ?: continue
                val secRaw = n.optString("sectionType", "")
                add(
                    HierarchicalFilterNode(
                        key = n.optString("key"),
                        label = n.optString("label"),
                        nodeType = n.optString("nodeType", "UNIT"),
                        sectionType = if (secRaw.isNotBlank()) SectionType.fromRaw(secRaw) else null,
                        subCategoryKey = n.optString("subCategoryKey", n.optString("subGroup", "")),
                        sectionId = n.optString("sectionId", ""),
                        totalCount = n.optInt("totalCount", 0),
                        pendingCount = n.optInt("pendingCount", 0),
                        activeCount = n.optInt("activeCount", 0),
                        expiringSoonCount = n.optInt("expiringSoonCount", 0),
                        children = parseHierarchicalFilterTree(n.optJSONArray("children"))
                    )
                )
            }
        }
    }

    private fun parseUnifiedMembershipRow(obj: JSONObject): UnifiedMembershipRow {
        val secType = SectionType.fromRaw(obj.optString("sectionType", "HOUSE"))
        return UnifiedMembershipRow(
            id = obj.optString("id"),
            userId = obj.optString("userId", obj.optString("user_id", "")),
            userName = obj.optString("userName", obj.optString("user_name", "")),
            userPhone = obj.optString("userPhone", obj.optString("user_phone", "")),
            userAvatarUrl = obj.optString("userAvatarUrl", obj.optString("user_avatar_url", "")),
            userRole = obj.optString("userRole", "USER"),
            sectionType = secType,
            sectionTypeLabel = obj.optString("sectionTypeLabel", secType.persianLabel),
            sectionId = obj.optString("sectionId", obj.optString("section_id", "")),
            sectionTitle = obj.optString("sectionTitle", obj.optString("section_title", "")),
            mainCategoryLabel = obj.optString("mainCategoryLabel", secType.pluralLabel),
            subCategoryLabel = obj.optString("subCategoryLabel", ""),
            subUnit = obj.optString("subUnit", obj.optString("sub_unit", "")),
            trackKey = obj.optString("trackKey", "PUBLIC"),
            status = SectionMembershipStatus.fromRaw(obj.optString("status", "PENDING")),
            rawStatus = obj.optString("rawStatus", obj.optString("status", "PENDING")),
            requestNote = obj.optString("requestNote", ""),
            adminNote = obj.optString("adminNote", ""),
            rejectionReason = obj.optString("rejectionReason", ""),
            cancellationReason = obj.optString("cancellationReason", ""),
            createdAt = obj.optString("createdAt", ""),
            updatedAt = obj.optString("updatedAt", ""),
            reviewedAt = obj.optString("reviewedAt", ""),
            reviewedBy = obj.optString("reviewedBy", ""),
            approvedAt = obj.optString("approvedAt", ""),
            approvedBy = obj.optString("approvedBy", ""),
            startAt = obj.optString("startAt", ""),
            startAtMs = obj.optLong("startAtMs", 0L),
            endAt = obj.optString("endAt", ""),
            endAtMs = obj.optLong("endAtMs", 0L),
            expiredAt = obj.optString("expiredAt", ""),
            daysRemaining = obj.optInt("daysRemaining", 0),
            isExpiringSoon = obj.optBoolean("isExpiringSoon", false),
            elapsedTimeLabel = obj.optString("elapsedTimeLabel", "—"),
            renewalCount = obj.optInt("renewalCount", 0),
            renewalHistory = parseRenewalHistory(obj.optJSONArray("renewalHistory")),
            version = obj.optInt("version", 1).coerceAtLeast(1),
            piiMasked = obj.optBoolean("piiMasked", false)
        )
    }

    private fun parseUnifiedMembershipRowList(arr: JSONArray?): List<UnifiedMembershipRow> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(parseUnifiedMembershipRow(it)) }
            }
        }
    }

    private fun parseMembershipDetailDossier(obj: JSONObject): MembershipDetailDossier {
        val mObj = obj.optJSONObject("membership")
        val uObj = obj.optJSONObject("userProfile")
        val sObj = obj.optJSONObject("structure")
        return MembershipDetailDossier(
            membership = mObj?.let(::parseUnifiedMembershipRow),
            userProfile = uObj?.let {
                MembershipDossierUserSummary(
                    userId = it.optString("userId", ""),
                    fullName = it.optString("fullName", ""),
                    phone = it.optString("phone", ""),
                    avatarUrl = it.optString("avatarUrl", ""),
                    role = it.optString("role", "USER"),
                    accountStatus = it.optString("accountStatus", "ACTIVE"),
                    registrationDate = it.optString("registrationDate", "")
                )
            },
            priorMemberships = parseUnifiedMembershipRowList(obj.optJSONArray("priorMemberships")),
            auditLogs = parseSectionAuditLogList(obj.optJSONArray("auditLogs")),
            structure = sObj?.let(::parseUnifiedStructureItem)
        )
    }

    private fun parseAdminAnalyticsReport(rawObj: JSONObject): AdminAnalyticsReport {
        val obj = rawObj.optJSONObject("data")?.takeIf {
            !rawObj.has("userStats") && !rawObj.has("categoryBreakdown") && !rawObj.has("structures")
        } ?: rawObj
        val uStats = obj.optJSONObject("userStats")
        val catArr = obj.optJSONArray("categoryBreakdown") ?: obj.optJSONArray("categoryStats") ?: JSONArray()
        val categories = buildList {
            for (i in 0 until catArr.length()) {
                val c = catArr.optJSONObject(i) ?: continue
                add(
                    StructureCategoryStat(
                        categoryKey = c.optString("sectionType", c.optString("categoryKey")),
                        categoryLabel = c.optString("label", c.optString("categoryLabel")),
                        structuresCount = c.optInt("structuresCount", 0),
                        totalCapacity = c.optInt("totalCapacity", 0),
                        activeMembers = c.optInt("activeCount", c.optInt("activeMembers", 0)),
                        pendingRequests = c.optInt("pendingCount", c.optInt("pendingRequests", 0)),
                        expiringSoon = c.optInt("expiringSoonCount", c.optInt("expiringSoon", 0)),
                        expiredMembers = c.optInt("expiredCount", c.optInt("expiredMembers", 0)),
                        rejectedCount = c.optInt("rejectedCount", 0),
                        revokedCount = c.optInt("revokedCount", 0)
                    )
                )
            }
        }
        val mgrArr = obj.optJSONArray("managerPerformance") ?: JSONArray()
        val managers = buildList {
            for (i in 0 until mgrArr.length()) {
                val m = mgrArr.optJSONObject(i) ?: continue
                add(
                    ManagerPerformanceStat(
                        username = m.optString("actorUsername", m.optString("username")),
                        role = m.optString("actorRole", m.optString("role", "")),
                        approvedCount = m.optInt("approvals", m.optInt("approvedCount", 0)),
                        rejectedCount = m.optInt("rejections", m.optInt("rejectedCount", 0)),
                        revokedCount = m.optInt("revocations", m.optInt("revokedCount", 0)),
                        renewedCount = m.optInt("renewals", m.optInt("renewedCount", 0)),
                        totalActions = m.optInt("totalActions", 0),
                        lastActionAt = m.optString("lastActionAt", "")
                    )
                )
            }
        }
        val regTrendArr = obj.optJSONArray("registrationTrend") ?: JSONArray()
        val regTrend = buildList {
            for (i in 0 until regTrendArr.length()) {
                val t = regTrendArr.optJSONObject(i) ?: continue
                add(AnalyticsRegistrationTrendPoint(date = t.optString("date"), count = t.optInt("count", 0)))
            }
        }
        val memTrendArr = obj.optJSONArray("membershipTrend") ?: JSONArray()
        val memTrend = buildList {
            for (i in 0 until memTrendArr.length()) {
                val t = memTrendArr.optJSONObject(i) ?: continue
                add(
                    AnalyticsMembershipTrendPoint(
                        date = t.optString("date"),
                        total = t.optInt("total", 0),
                        active = t.optInt("active", 0),
                        pending = t.optInt("pending", 0),
                        expired = t.optInt("expired", 0)
                    )
                )
            }
        }
        val structArr = obj.optJSONArray("structures")
        val topArr = obj.optJSONArray("topStructuresByOccupancy") ?: structArr ?: JSONArray()
        val topStructures = buildList {
            for (i in 0 until topArr.length()) {
                topArr.optJSONObject(i)?.let { add(parseUnifiedStructureItem(it)) }
            }
        }
        val totAct = uStats?.optInt("activeMembershipsCount", 0) ?: obj.optInt("activeMemberships", 0)
        val totRej = uStats?.optInt("rejectedCount", 0) ?: obj.optInt("rejectedMemberships", 0)
        val totRev = uStats?.optInt("revokedCount", 0) ?: obj.optInt("revokedMemberships", 0)
        val reviewedSum = totAct + totRej + totRev
        val computedRate = if (reviewedSum > 0) ((totAct * 100.0) / reviewedSum).toInt() else obj.optInt("approvalRatePercent", 0)

        return AdminAnalyticsReport(
            totalUsers = uStats?.optInt("totalUsers", 0) ?: obj.optInt("totalUsers", 0),
            totalUnifiedAccounts = uStats?.optInt("totalUnifiedAccounts", uStats.optInt("totalUsers", 0)) ?: obj.optInt("totalUnifiedAccounts", 0),
            totalAdmins = uStats?.optInt("totalAdmins", 0) ?: obj.optInt("totalAdmins", 0),
            activeAdminsCount = uStats?.optInt("activeAdminsCount", 0) ?: obj.optInt("activeAdminsCount", 0),
            ordinaryUsersCount = uStats?.optInt("ordinaryUsersCount", 0) ?: obj.optInt("ordinaryUsersCount", 0),
            activeUserAccounts = uStats?.optInt("activeStructureMembersUsers", 0) ?: obj.optInt("activeUserAccounts", 0),
            suspendedUserAccounts = obj.optInt("suspendedUserAccounts", 0),
            totalMemberships = uStats?.optInt("totalMembershipRecords", 0) ?: obj.optInt("totalMemberships", 0),
            pendingMemberships = uStats?.optInt("pendingRequestsCount", 0) ?: obj.optInt("pendingMemberships", 0),
            activeMemberships = totAct,
            expiringSoonMemberships = uStats?.optInt("expiringSoonCount", 0) ?: obj.optInt("expiringSoonMemberships", 0),
            expiredMemberships = uStats?.optInt("expiredCount", 0) ?: obj.optInt("expiredMemberships", 0),
            rejectedMemberships = totRej,
            revokedMemberships = totRev,
            renewalTotalCount = obj.optInt("renewalTotalCount", managers.sumOf { it.renewedCount }),
            totalStructures = topStructures.size.takeIf { it > 0 } ?: obj.optInt("totalStructures", categories.sumOf { it.structuresCount }),
            housesCount = categories.firstOrNull { it.categoryKey == "HOUSE" }?.structuresCount ?: obj.optInt("housesCount", 0),
            clubsCount = categories.firstOrNull { it.categoryKey == "CLUB" }?.structuresCount ?: obj.optInt("clubsCount", 0),
            hallsCount = categories.firstOrNull { it.categoryKey == "HALL" }?.structuresCount ?: obj.optInt("hallsCount", 0),
            organizationsCount = categories.firstOrNull { it.categoryKey == "ORGANIZATION" }?.structuresCount ?: obj.optInt("organizationsCount", 0),
            totalCapacityAllStructures = uStats?.optInt("totalCapacityAllStructures", 0) ?: obj.optInt("totalCapacityAllStructures", 0),
            totalOccupiedSlots = uStats?.optInt("totalOccupiedSlots", 0) ?: obj.optInt("totalOccupiedSlots", 0),
            overallUtilizationPercent = uStats?.optDouble("overallUtilizationPercent", 0.0) ?: obj.optDouble("overallUtilizationPercent", 0.0),
            approvalRatePercent = computedRate,
            categoryStats = categories,
            managerPerformance = managers,
            registrationTrend = regTrend,
            membershipTrend = memTrend,
            expiringSoonMembers = parseUnifiedMembershipRowList(obj.optJSONArray("expiringSoonMembers")),
            topStructuresByOccupancy = topStructures.sortedByDescending { it.activeMembersCount + it.pendingRequestsCount }.take(12)
        )
    }

    private fun requestText(
        method: String,
        endpoint: String,
        token: String?
    ): Result<String> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "text/csv, text/plain, application/json")
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val rawResponse = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
            }.orEmpty()
            if (statusCode in 200..299) {
                Result.success(rawResponse)
            } else {
                val json = runCatching { JSONObject(rawResponse) }.getOrNull() ?: JSONObject()
                val rawErr = json.optString("error", "").trim()
                val code = json.optString("code", "").trim().ifBlank {
                    if (rawErr.matches(Regex("^[A-Z0-9_]{3,64}$"))) rawErr else ""
                }
                val msg = json.optString("message", "").trim().ifBlank {
                    defaultHttpErrorMessage(statusCode, rawErr, code)
                }
                Result.failure(BackendHttpException(statusCode = statusCode, errorCode = code, message = msg))
            }
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(IllegalStateException("زمان انتظار برای دریافت خروجی از سرور به پایان رسید (Timeout).", e))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("ارتباط با سرور برای دریافت خروجی برقرار نشد: ${e.localizedMessage ?: "خطای شبکه"}", e)
            )
        } finally {
            connection?.disconnect()
        }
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
                val urls = buildList {
                    when (val rawUrls = s.opt("urls")) {
                        is JSONArray -> {
                            for (j in 0 until rawUrls.length()) {
                                rawUrls.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                        is String -> rawUrls.takeIf { it.isNotBlank() && !it.startsWith("[") }?.let(::add)
                        else -> s.optString("url").takeIf { it.isNotBlank() }?.let(::add)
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
                sfuMode = if (sfuObj.has("sfuMode") && !sfuObj.isNull("sfuMode")) {
                    sfuObj.optString("sfuMode", "").trim()
                } else {
                    ""
                },
                sfuUrl = sfuObj.optString("sfuUrl", ""),
                sfuRoomName = sfuObj.optString("sfuRoomName", roomObj.optString("id")),
                sfuToken = sfuObj.optString("sfuToken", ""),
                canPublish = sfuObj.optBoolean("canPublish", false),
                iceServers = iceServers,
                signalingPath = sfuObj.optString("signalingPath", "/ws/audio-rooms"),
                iceTransportPolicy = sfuObj.optString("iceTransportPolicy", "all").ifBlank { "all" },
                iceConfigSource = sfuObj.optString("iceConfigSource", ""),
                turnConfigured = sfuObj.optBoolean("turnConfigured", false),
                turnExpiresAt = sfuObj.optLong("turnExpiresAt", 0L)
            )
        )
    }

    // --- BTMO NETWORK (TRACKS, CENTERS, INDIVIDUALS, REQUESTS, SUBSCRIPTIONS, DISPLAY CONFIG) ---

    suspend fun fetchBtmoPublicOverview(
        overrideBaseUrl: String? = null
    ): Result<BtmoPublicOverview> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/btmo/overview", payload = null, token = null).map { json ->
            BtmoNetworkJsonMapper.parsePublicOverview(json)
        }
    }

    suspend fun fetchMyBtmoStatus(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<BtmoUserStatusBundle> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/btmo/my-status", payload = null, token = token).map { json ->
            BtmoNetworkJsonMapper.parseUserStatusBundle(json)
        }
    }

    suspend fun submitBtmoRequest(
        token: String,
        trackType: BtmoTrackType,
        serviceType: BtmoServiceType,
        centerName: String = "",
        applicantName: String = "",
        firstName: String = "",
        lastName: String = "",
        phone: String = "",
        centerId: String = "",
        city: String = "",
        address: String = "",
        roleTitle: String = "",
        instrumentOrField: String = "",
        details: String = "",
        clientRequestId: String = "",
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
        overrideBaseUrl: String? = null
    ): Result<Pair<BtmoNetworkRequest?, BtmoSubscriptionRecord?>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("trackType", trackType.wireValue)
            put("serviceType", serviceType.wireValue)
            if (centerName.isNotBlank()) put("centerName", centerName.trim())
            if (applicantName.isNotBlank()) put("applicantName", applicantName.trim())
            if (firstName.isNotBlank()) put("firstName", firstName.trim())
            if (lastName.isNotBlank()) put("lastName", lastName.trim())
            if (phone.isNotBlank()) put("phone", phone.trim())
            if (centerId.isNotBlank()) put("centerId", centerId.trim())
            if (city.isNotBlank()) put("city", city.trim())
            if (address.isNotBlank()) put("address", address.trim())
            if (roleTitle.isNotBlank()) put("roleTitle", roleTitle.trim())
            if (instrumentOrField.isNotBlank()) put("instrumentOrField", instrumentOrField.trim())
            if (details.isNotBlank()) put("details", details.trim())
            if (clientRequestId.isNotBlank()) put("clientRequestId", clientRequestId.trim())
            if (applicantProfileSnapshot != null) {
                put("applicantProfileSnapshot", applicantProfileSnapshot.toJsonObject())
            }
        }
        requestJson("POST", "$baseUrl/api/btmo/requests", body, token = token).map { json ->
            val req = BtmoNetworkJsonMapper.parseRequest(json.optJSONObject("request"))
            val sub = BtmoNetworkJsonMapper.parseSubscription(json.optJSONObject("subscription"))
            req to sub
        }
    }

    suspend fun requestBtmoIndividualDeletion(
        token: String,
        individualId: String = "",
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<BtmoIndividualMember?> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (individualId.isNotBlank()) put("individualId", individualId)
            put("reason", reason.trim())
        }
        requestJson("POST", "$baseUrl/api/btmo/individual/request-delete", body, token = token).map { json ->
            BtmoNetworkJsonMapper.parseIndividual(json)
        }
    }

    suspend fun fetchAdminBtmoWorkspace(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<BtmoAdminWorkspaceBundle> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/btmo/workspace", payload = null, token = token).map { json ->
            BtmoNetworkJsonMapper.parseAdminWorkspaceBundle(json)
        }
    }

    suspend fun saveBtmoCenter(
        token: String,
        center: BtmoCenterItem,
        overrideBaseUrl: String? = null
    ): Result<BtmoCenterItem?> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (center.id.isNotBlank()) put("id", center.id)
            put("name", center.name.trim())
            put("city", center.city.trim())
            put("address", center.address.trim())
            put("phone", center.phone.trim())
            put("managerName", center.managerName.trim())
            put("description", center.description.trim())
            put("certNote", center.certNote.trim())
            put("noteIsDiploma", center.noteIsDiploma)
            put("logoUrl", center.logoUrl.trim())
            put("membershipStatus", center.membershipStatus)
            put("subscriptionId", center.subscriptionId)
            put("hidden", center.hidden)
            put("sortOrder", center.sortOrder)
        }
        requestJson("POST", "$baseUrl/api/admin/btmo/centers", body, token = token).map { json ->
            BtmoNetworkJsonMapper.parseCenter(json)
        }
    }

    suspend fun reorderBtmoCenters(
        token: String,
        orderedIds: List<String>,
        overrideBaseUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("orderedIds", JSONArray(orderedIds))
        }
        requestJson("POST", "$baseUrl/api/admin/btmo/centers/reorder", body, token = token).map { }
    }

    suspend fun deleteBtmoCenter(
        token: String,
        centerId: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = encodePathSegment(centerId)
        val body = JSONObject().apply {
            put("confirmDelete", true)
            put("reason", reason.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/btmo/centers/$encoded/delete", body, token = token).map { json ->
            json.optString("message", "مرکز با موفقیت حذف شد.")
        }
    }

    suspend fun saveBtmoIndividual(
        token: String,
        member: BtmoIndividualMember,
        clearDeleteRequest: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<BtmoIndividualMember?> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            if (member.id.isNotBlank()) put("id", member.id)
            if (member.userId.isNotBlank()) put("userId", member.userId)
            put("firstName", member.firstName.trim())
            put("lastName", member.lastName.trim())
            put("fullName", member.resolvedName)
            put("phone", member.phone.trim())
            put("roleTitle", member.roleTitle.trim())
            put("instrumentOrField", member.instrumentOrField.trim())
            put("city", member.city.trim())
            put("notes", member.notes.trim())
            put("active", member.active)
            put("hidden", member.hidden)
            if (clearDeleteRequest) put("clearDeleteRequest", true)
        }
        requestJson("POST", "$baseUrl/api/admin/btmo/individuals", body, token = token).map { json ->
            BtmoNetworkJsonMapper.parseIndividual(json)
        }
    }

    suspend fun deleteBtmoIndividual(
        token: String,
        individualId: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = encodePathSegment(individualId)
        val body = JSONObject().apply {
            put("confirmDelete", true)
            put("reason", reason.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/btmo/individuals/$encoded/delete", body, token = token).map { }
    }

    suspend fun reviewBtmoRequest(
        token: String,
        requestId: String,
        status: String,
        note: String = "",
        overrideBaseUrl: String? = null
    ): Result<Pair<BtmoNetworkRequest?, BtmoSubscriptionRecord?>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = encodePathSegment(requestId)
        val body = JSONObject().apply {
            put("status", status)
            put("note", note.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/btmo/requests/$encoded/review", body, token = token).map { json ->
            BtmoNetworkJsonMapper.parseRequest(json.optJSONObject("request")) to
                BtmoNetworkJsonMapper.parseSubscription(json.optJSONObject("subscription"))
        }
    }

    suspend fun manageBtmoSubscription(
        token: String,
        subscriptionId: String,
        action: String,
        reason: String = "",
        status: String = "",
        startAtMs: Long = 0L,
        endAtMs: Long = 0L,
        days: Int = 30,
        overrideBaseUrl: String? = null
    ): Result<BtmoSubscriptionRecord?> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = encodePathSegment(subscriptionId)
        val body = JSONObject().apply {
            put("action", action)
            put("reason", reason.trim())
            if (status.isNotBlank()) put("status", status)
            if (startAtMs > 0L) put("startAtMs", startAtMs)
            if (endAtMs > 0L) put("endAtMs", endAtMs)
            put("days", days)
        }
        requestJson("POST", "$baseUrl/api/admin/btmo/subscriptions/$encoded/action", body, token = token).map { json ->
            BtmoNetworkJsonMapper.parseSubscription(json.optJSONObject("subscription"))
        }
    }

    suspend fun saveBtmoDisplayConfig(
        token: String,
        displayConfig: BtmoDisplayConfig,
        overrideBaseUrl: String? = null
    ): Result<BtmoDisplayConfig> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val body = JSONObject().apply {
            put("displayConfig", BtmoNetworkJsonMapper.encodeDisplayConfig(displayConfig))
        }
        requestJson("POST", "$baseUrl/api/admin/btmo/display-config", body, token = token).map { json ->
            BtmoNetworkJsonMapper.parseDisplayConfig(json)
        }
    }

    suspend fun deleteBtmoDisplayItem(
        token: String,
        itemId: String,
        overrideBaseUrl: String? = null
    ): Result<BtmoDisplayConfig> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = encodePathSegment(itemId)
        val body = JSONObject().apply { put("confirmDelete", true) }
        requestJson("POST", "$baseUrl/api/admin/btmo/display-config/$encoded/delete", body, token = token).map { json ->
            BtmoNetworkJsonMapper.parseDisplayConfig(json)
        }
    }

    // --- BTMO <-> MOK MEMBERSHIP GATE & PERFORMER APPLICATIONS ---

    suspend fun fetchMyBtmoMembershipStatus(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.BtmoMembershipGateState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/portal/btmo/membership-status", payload = null, token = token).map { json ->
            com.example.data.model.BtmoEventGateJsonMapper.parseGateState(json)
        }
    }

    suspend fun fetchMyPerformerApplications(
        token: String,
        eventKey: String = "",
        overrideBaseUrl: String? = null
    ): Result<List<com.example.data.model.EventPerformerApplicationRecord>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val query = if (eventKey.isNotBlank()) "?eventKey=${encodePathSegment(eventKey)}" else ""
        requestJson("GET", "$baseUrl/api/portal/events/performer-applications/my$query", payload = null, token = token).map { json ->
            com.example.data.model.BtmoEventGateJsonMapper.parsePerformerApplicationList(json.optJSONArray("applications"))
        }
    }

    suspend fun submitEventPerformerApplication(
        token: String,
        eventKey: String,
        performanceTitle: String = "",
        genreOrStyle: String = "",
        instrumentOrSkill: String = "",
        experience: String = "",
        notes: String = "",
        preferredSlot: String = "",
        durationMinutes: Int = 0,
        groupSize: Int = 1,
        portfolioUrl: String = "",
        city: String = "",
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.EventPerformerApplicationRecord?> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val form = JSONObject().apply {
            if (performanceTitle.isNotBlank()) put("performanceTitle", performanceTitle.trim())
            if (genreOrStyle.isNotBlank()) put("genreOrStyle", genreOrStyle.trim())
            if (instrumentOrSkill.isNotBlank()) put("instrumentOrSkill", instrumentOrSkill.trim())
            if (experience.isNotBlank()) put("experience", experience.trim())
            if (notes.isNotBlank()) put("notes", notes.trim())
            if (preferredSlot.isNotBlank()) put("preferredSlot", preferredSlot.trim())
            if (durationMinutes > 0) put("durationMinutes", durationMinutes)
            if (groupSize > 0) put("groupSize", groupSize)
            if (portfolioUrl.isNotBlank()) put("portfolioUrl", portfolioUrl.trim())
            if (city.isNotBlank()) put("city", city.trim())
        }
        val body = JSONObject().apply {
            put("eventKey", eventKey.trim().uppercase())
            put("formData", form)
        }
        requestJson("POST", "$baseUrl/api/portal/events/performer-applications", body, token = token).map { json ->
            com.example.data.model.BtmoEventGateJsonMapper.parsePerformerApplication(json.optJSONObject("application"))
        }
    }

    suspend fun fetchAdminPerformerApplications(
        token: String,
        eventKey: String = "",
        status: String = "",
        overrideBaseUrl: String? = null
    ): Result<List<com.example.data.model.EventPerformerApplicationRecord>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val params = mutableListOf<String>()
        if (eventKey.isNotBlank() && eventKey != "ALL") params.add("eventKey=${encodePathSegment(eventKey)}")
        if (status.isNotBlank() && status != "ALL") params.add("status=${encodePathSegment(status)}")
        val query = if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""
        requestJson("GET", "$baseUrl/api/admin/events/performer-applications$query", payload = null, token = token).map { json ->
            com.example.data.model.BtmoEventGateJsonMapper.parsePerformerApplicationList(json.optJSONArray("applications"))
        }
    }

    suspend fun reviewEventPerformerApplication(
        token: String,
        applicationId: String,
        status: String,
        reviewerNotes: String = "",
        rejectionReason: String = "",
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.EventPerformerApplicationRecord?> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = encodePathSegment(applicationId)
        val body = JSONObject().apply {
            put("status", status.trim().uppercase())
            if (reviewerNotes.isNotBlank()) put("reviewerNotes", reviewerNotes.trim())
            if (rejectionReason.isNotBlank()) put("rejectionReason", rejectionReason.trim())
        }
        requestJson("POST", "$baseUrl/api/admin/events/performer-applications/$encoded/review", body, token = token).map { json ->
            com.example.data.model.BtmoEventGateJsonMapper.parsePerformerApplication(json.optJSONObject("application"))
        }
    }

    suspend fun fetchBtmoSyncLogs(
        token: String,
        status: String = "",
        overrideBaseUrl: String? = null
    ): Result<List<com.example.data.model.BtmoSyncLogRecord>> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val query = if (status.isNotBlank() && status != "ALL") "?status=${encodePathSegment(status)}" else ""
        requestJson("GET", "$baseUrl/api/admin/btmo/sync-logs$query", payload = null, token = token).map { json ->
            com.example.data.model.BtmoEventGateJsonMapper.parseSyncLogList(json.optJSONArray("logs"))
        }
    }

    suspend fun retryBtmoSyncLog(
        token: String,
        syncLogId: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.BtmoSyncLogRecord?> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = encodePathSegment(syncLogId)
        requestJson("POST", "$baseUrl/api/admin/btmo/sync-logs/$encoded/retry", JSONObject(), token = token).map { json ->
            com.example.data.model.BtmoEventGateJsonMapper.parseSyncLog(json.optJSONObject("syncLog"))
        }
    }

    suspend fun fetchAdminMembersDirectory(
        token: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AdminMembersDirectoryState> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        requestJson("GET", "$baseUrl/api/admin/btmo/members-directory", payload = null, token = token).map { json ->
            com.example.data.model.AdminMembersDirectoryJsonMapper.parseDirectory(json)
        }
    }

    suspend fun fetchAdminMemberDossier(
        token: String,
        userId: String,
        overrideBaseUrl: String? = null
    ): Result<com.example.data.model.AdminMemberDossier> = withContext(Dispatchers.IO) {
        val baseUrl = baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encoded = encodePathSegment(userId)
        requestJson("GET", "$baseUrl/api/admin/btmo/members-directory/$encoded", payload = null, token = token).map { json ->
            com.example.data.model.AdminMembersDirectoryJsonMapper.parseDossier(json)
        }
    }
}
