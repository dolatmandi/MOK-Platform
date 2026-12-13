package com.example.data.supabase

import com.example.data.model.AngelsStatus
import com.example.data.model.AuthAudience
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.util.IdentityValidators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object SupabaseAuthClient {

    fun normalizePhoneDigits(raw: String): String {
        val ascii = raw.trim().map { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                else -> ch
            }
        }.joinToString("")
        val digits = ascii.filter { it.isDigit() }
        return when {
            digits.length == 11 && digits.startsWith("09") -> "98" + digits.drop(1)
            digits.length == 10 && digits.startsWith("9") -> "98$digits"
            else -> digits
        }
    }

    fun phoneToSyntheticEmail(phoneOrEmail: String): String {
        val clean = phoneOrEmail.trim()
        if (clean.contains("@")) return clean.lowercase()
        val digits = normalizePhoneDigits(clean)
        if (digits.length < 10) return ""
        return "mok_$digits@users.mok.ir"
    }

    fun decodeJwtClaims(jwt: String): JSONObject? {
        val parts = jwt.trim().split('.')
        if (parts.size != 3 || parts[1].isBlank()) return null
        return runCatching {
            val bytes = decodeBase64Url(parts[1])
            JSONObject(String(bytes, Charsets.UTF_8))
        }.getOrNull()
    }

    private fun decodeBase64Url(input: String): ByteArray {
        val clean = input.replace('-', '+').replace('_', '/').let { s ->
            val mod = s.length % 4
            if (mod == 0) s else s + "=".repeat(4 - mod)
        }
        val table = IntArray(256) { -1 }
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".forEachIndexed { i, c ->
            table[c.code] = i
        }
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            if (ch == '=') break
            val code = ch.code
            if (code >= 256) continue
            val value = table[code]
            if (value < 0) continue
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer shr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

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
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val fullName = "$cleanFirst $cleanLast".trim()
        if (cleanFirst.length < 2 || cleanLast.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("نام و نام خانوادگی معتبر وارد کنید."))
        }
        val normalizedMobile = IdentityValidators.normalizeIranianMobile(phone)
        if (normalizedMobile == null) {
            return@withContext Result.failure(IllegalArgumentException("شماره موبایل معتبر وارد کنید (مثال: 09123456789)."))
        }
        val cleanNationalId = IdentityValidators.normalizeNationalId(
            nationalId.ifBlank { profileMeta["nationalId"].orEmpty() }
        )
        if (!IdentityValidators.isValidIranianNationalId(cleanNationalId)) {
            return@withContext Result.failure(IllegalArgumentException("کد ملی معتبر ۱۰ رقمی الزامی است."))
        }
        if (password.length < 8) {
            return@withContext Result.failure(IllegalArgumentException("رمز عبور باید حداقل ۸ کاراکتر باشد."))
        }
        if (password != confirmPassword) {
            return@withContext Result.failure(IllegalArgumentException("رمز عبور و تکرار آن مطابقت ندارند."))
        }
        val email = phoneToSyntheticEmail(normalizedMobile)
        if (email.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("شماره موبایل یا ایمیل معتبر وارد کنید."))
        }
        val phoneDigits = normalizePhoneDigits(normalizedMobile).ifBlank { normalizedMobile }.take(20)
        if (phoneDigits.length < 10) {
            return@withContext Result.failure(IllegalArgumentException("شماره موبایل باید حداقل ۱۰ رقم باشد."))
        }

        val payload = JSONObject().apply {
            put("email", email)
            put("password", password)
            put("data", JSONObject().apply {
                put("first_name", cleanFirst.take(80))
                put("last_name", cleanLast.take(80))
                put("full_name", fullName.take(160))
                put("phone", phoneDigits)
            })
        }

        val authJson = postGoTrue(
            path = "/auth/v1/signup",
            payload = payload,
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).getOrElse { return@withContext Result.failure(it) }

        val accessToken = authJson.optString("access_token", "").trim()
        if (!SupabaseConfig.isValidJwt(accessToken)) {
            return@withContext Result.failure(
                IllegalStateException(
                    "ثبت‌نام در Supabase انجام شد، اما گزینه Confirm email در تنظیمات Auth فعال است و توکن نشست صادر نشد. لطفاً Confirm email را در داشبورد Supabase غیرفعال کنید یا سرویس admin-auth-backend را متصل نمایید."
                )
            )
        }

        val userObj = authJson.optJSONObject("user") ?: authJson
        val claims = decodeJwtClaims(accessToken)
        val uid = userObj.optString("id").ifBlank { claims?.optString("sub").orEmpty() }.trim()
        if (uid.isBlank()) {
            return@withContext Result.failure(IllegalStateException("شناسه کاربری از Supabase دریافت نشد."))
        }

        val selfAssignedRole = if (role.trim().equals("STUDENT", ignoreCase = true)) UserRole.STUDENT else UserRole.USER
        val sanitizedMeta = profileMeta.filterKeys {
            !it.equals("nationalId", ignoreCase = true) && !it.equals("national_id", ignoreCase = true)
        }
        val userRow = JSONObject().apply {
            put("id", uid)
            put("first_name", cleanFirst.take(80))
            put("last_name", cleanLast.take(80))
            put("full_name", fullName.take(160))
            put("phone", normalizedMobile)
            put("national_id", cleanNationalId)
            put("role", selfAssignedRole.backendValue)
            put("student_verified", selfAssignedRole == UserRole.STUDENT)
            put("angels_status", "NONE")
            put("position", "PUBLIC")
            if (organizationId.trim().isNotBlank()) put("organization_id", organizationId.trim())
            put("chat_rules_accepted", false)
            put("age_group", ageGroup.trim().take(80))
            put("primary_instrument", primaryInstrument.trim().take(120))
            put("goal_summary", goalSummary.trim().take(400))
            put("profile_meta", JSONObject(sanitizedMeta))
        }

        SupabaseRestClient.insertRow(
            table = "btmo_users",
            row = userRow,
            jwt = accessToken,
            upsertConflictColumn = "id",
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).onFailure { err ->
            return@withContext Result.failure(err)
        }

        val cleanOrgId = organizationId.trim()
        val requestedTrack = UserPosition.fromRaw(position).key
        if (cleanOrgId.isNotBlank()) {
            val memRow = JSONObject().apply {
                put("id", "mem_${uid}_${cleanOrgId}_$requestedTrack")
                put("user_id", uid)
                put("organization_id", cleanOrgId)
                put("track_key", requestedTrack)
                put("sub_unit", "")
                put("status", "PENDING")
            }
            SupabaseRestClient.insertRow(
                table = "user_organization_memberships",
                row = memRow,
                jwt = accessToken,
                upsertConflictColumn = "id",
                overrideBaseUrl = overrideBaseUrl,
                overridePublishableKey = overridePublishableKey
            )
        }

        Result.success(
            PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.USER,
                userId = uid,
                displayName = fullName,
                firstName = cleanFirst,
                lastName = cleanLast,
                phone = normalizedMobile,
                phoneVerified = false,
                username = "",
                role = selfAssignedRole,
                roleLabel = selfAssignedRole.persianLabel,
                angelsStatus = AngelsStatus.NONE,
                studentVerified = selfAssignedRole == UserRole.STUDENT,
                organizationId = cleanOrgId,
                position = UserPosition.PUBLIC,
                chatRulesAccepted = false,
                permissions = emptyList(),
                mustChangePassword = false,
                token = "",
                tokenVersion = 1L,
                supabaseJwt = accessToken,
                ageGroup = ageGroup.trim(),
                primaryInstrument = primaryInstrument.trim(),
                goalSummary = goalSummary.trim(),
                profileMeta = sanitizedMeta,
                nationalId = cleanNationalId,
                identityComplete = true
            )
        )
    }

    suspend fun loginUser(
        phoneOrEmail: String,
        password: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val email = phoneToSyntheticEmail(phoneOrEmail)
        if (email.isBlank() || password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("شماره موبایل و رمز عبور معتبر وارد کنید."))
        }
        val payload = JSONObject().apply {
            put("email", email)
            put("password", password)
        }
        val authJson = postGoTrue(
            path = "/auth/v1/token?grant_type=password",
            payload = payload,
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).getOrElse { return@withContext Result.failure(it) }

        val accessToken = authJson.optString("access_token", "").trim()
        if (!SupabaseConfig.isValidJwt(accessToken)) {
            return@withContext Result.failure(IllegalStateException("توکن معتبر از Supabase Auth دریافت نشد."))
        }

        val userObj = authJson.optJSONObject("user") ?: JSONObject()
        val claims = decodeJwtClaims(accessToken)
        val uid = userObj.optString("id").ifBlank { claims?.optString("sub").orEmpty() }.trim()
        if (uid.isBlank()) {
            return@withContext Result.failure(IllegalStateException("شناسه کاربری معتبر در پاسخ Supabase یافت نشد."))
        }

        val profileArr = SupabaseRestClient.fetchTable(
            table = "btmo_users",
            selectQuery = "?select=*&id=eq.${URLEncoder.encode(uid, "UTF-8")}&limit=1",
            jwt = accessToken,
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).getOrElse { JSONArray() }

        val meta = userObj.optJSONObject("user_metadata") ?: JSONObject()
        val profileObj = profileArr.optJSONObject(0) ?: run {
            val fallbackFirst = meta.optString("first_name", "کاربر").ifBlank { "کاربر" }.take(80)
            val fallbackLast = meta.optString("last_name", "MOK").ifBlank { "MOK" }.take(80)
            val fallbackPhone = meta.optString("phone", normalizePhoneDigits(phoneOrEmail))
                .ifBlank { "980000000000" }
                .take(20)
            val seedRow = JSONObject().apply {
                put("id", uid)
                put("first_name", fallbackFirst)
                put("last_name", fallbackLast)
                put("full_name", meta.optString("full_name", "$fallbackFirst $fallbackLast").trim().take(160))
                put("phone", fallbackPhone)
                put("role", "USER")
                put("angels_status", "NONE")
                put("position", "PUBLIC")
                put("chat_rules_accepted", false)
            }
            SupabaseRestClient.insertRow(
                table = "btmo_users",
                row = seedRow,
                jwt = accessToken,
                upsertConflictColumn = "id",
                overrideBaseUrl = overrideBaseUrl,
                overridePublishableKey = overridePublishableKey
            ).getOrNull() ?: seedRow
        }

        Result.success(
            mapProfileToSession(
                uid = uid,
                profileObj = profileObj,
                claims = claims,
                accessToken = accessToken,
                audience = AuthAudience.USER
            )
        )
    }

    suspend fun loginAdminWithSupabase(
        email: String,
        password: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<PortalAuthSession> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || password.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("برای ورود مستقیم مدیر از طریق Supabase Auth، ایمیل معتبر مدیر و رمز عبور وارد کنید.")
            )
        }
        val payload = JSONObject().apply {
            put("email", cleanEmail)
            put("password", password)
        }
        val authJson = postGoTrue(
            path = "/auth/v1/token?grant_type=password",
            payload = payload,
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).getOrElse { return@withContext Result.failure(it) }

        val accessToken = authJson.optString("access_token", "").trim()
        if (!SupabaseConfig.isValidJwt(accessToken)) {
            return@withContext Result.failure(IllegalStateException("توکن معتبر از Supabase Auth دریافت نشد."))
        }
        val claims = decodeJwtClaims(accessToken)
        val appMeta = claims?.optJSONObject("app_metadata")
        val rawRole = claims?.optString("btmo_role").orEmpty()
            .ifBlank { appMeta?.optString("btmo_role").orEmpty() }
            .trim()
        val parsedRole = UserRole.fromRaw(rawRole)
        if (!parsedRole.isManagementRole) {
            return@withContext Result.failure(
                IllegalStateException(
                    "حساب واردشده فاقد نقش مدیریتی در Supabase (app_metadata.btmo_role) است. برای ورود با نام کاربری مدیریت باید سرور admin-auth-backend متصل شود."
                )
            )
        }

        if (appMeta?.optBoolean("is_revoked", false) == true) {
            return@withContext Result.failure(
                IllegalStateException("دسترسی این حساب مدیریتی توسط مالک لغو شده است.")
            )
        }
        val userObj = authJson.optJSONObject("user") ?: JSONObject()
        val uid = userObj.optString("id").ifBlank { claims?.optString("sub").orEmpty() }.trim()
        val permsArr = appMeta?.optJSONArray("permissions")
        val perms = buildList {
            if (permsArr != null) {
                for (i in 0 until permsArr.length()) {
                    permsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            if (isEmpty() && parsedRole == UserRole.OWNER) add("ALL")
        }
        val managedOrgId = appMeta?.optString("managed_organization_id").orEmpty()
        val displayTitle = appMeta?.optString("display_title").orEmpty()
        Result.success(
            PortalAuthSession(
                authenticated = true,
                audience = AuthAudience.ADMIN,
                userId = uid.ifBlank { "admin:$cleanEmail" },
                displayName = displayTitle.ifBlank {
                    userObj.optJSONObject("user_metadata")?.optString("full_name").orEmpty().ifBlank { cleanEmail }
                },
                phoneVerified = true,
                username = cleanEmail,
                role = parsedRole,
                roleLabel = parsedRole.persianLabel,
                angelsStatus = AngelsStatus.APPROVED,
                organizationId = managedOrgId,
                position = UserPosition.SPECIALIZED,
                chatRulesAccepted = true,
                permissions = perms,
                mustChangePassword = false,
                token = "",
                tokenVersion = 1L,
                supabaseJwt = accessToken,
                managedOrganizationId = managedOrgId,
                displayTitle = displayTitle,
                isRevoked = false
            )
        )
    }

    suspend fun updateOwnProfile(
        session: PortalAuthSession,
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
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<PortalAuthSession> {
        if (!session.authenticated || session.userId.isBlank() || !SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            return Result.failure(IllegalStateException("نشست معتبر Supabase برای ویرایش پروفایل موجود نیست."))
        }
        val cleanFirst = firstName.trim().ifBlank { session.firstName }.take(80)
        val cleanLast = lastName.trim().ifBlank { session.lastName }.take(80)
        val cleanFull = "$cleanFirst $cleanLast".trim().ifBlank { session.displayName }.take(160)
        val cleanMeta = session.profileMeta.toMutableMap().apply {
            putAll(profileMeta)
            remove("nationalId")
            remove("national_id")
        }
        val cleanNationalId = IdentityValidators.normalizeNationalId(
            nationalId ?: session.resolvedNationalId
        )
        if (!session.isAdminSession && !IdentityValidators.isValidIranianNationalId(cleanNationalId)) {
            return Result.failure(IllegalArgumentException("کد ملی معتبر ۱۰ رقمی الزامی است."))
        }
        val cleanPhone = phone?.let { IdentityValidators.normalizeIranianMobile(it) }
            ?: IdentityValidators.normalizeIranianMobile(session.phone)
            ?: session.phone
        if (!session.isAdminSession && IdentityValidators.normalizeIranianMobile(cleanPhone) == null) {
            return Result.failure(IllegalArgumentException("شماره موبایل معتبر ۱۱ رقمی (با 09) الزامی است."))
        }
        val cleanPosition = position?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
            ?.let { UserPosition.fromRaw(it) } ?: session.position
        val cleanOrgId = organizationId?.trim() ?: session.organizationId
        val patch = JSONObject().apply {
            if (cleanFirst.isNotBlank()) put("first_name", cleanFirst)
            if (cleanLast.isNotBlank()) put("last_name", cleanLast)
            if (cleanFull.isNotBlank()) put("full_name", cleanFull)
            if (cleanPhone.isNotBlank()) put("phone", cleanPhone)
            if (cleanNationalId.isNotBlank()) put("national_id", cleanNationalId)
            if (position != null) put("position", cleanPosition.key)
            if (organizationId != null) put("organization_id", cleanOrgId)
            put("age_group", ageGroup.trim().take(80))
            put("primary_instrument", primaryInstrument.trim().take(120))
            put("goal_summary", goalSummary.trim().take(400))
            put("profile_meta", JSONObject(cleanMeta))
        }
        val filter = "?id=eq.${URLEncoder.encode(session.userId, "UTF-8")}"
        val missing = IdentityValidators.computeMissingIdentityFields(
            firstName = cleanFirst,
            lastName = cleanLast,
            phone = cleanPhone,
            nationalId = cleanNationalId,
            isAdminSession = session.isAdminSession
        )
        return SupabaseRestClient.patchRows(
            table = "btmo_users",
            filterQuery = filter,
            patch = patch,
            jwt = session.supabaseJwt,
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).map {
            session.copy(
                firstName = cleanFirst,
                lastName = cleanLast,
                displayName = cleanFull,
                phone = cleanPhone,
                position = cleanPosition,
                organizationId = cleanOrgId,
                ageGroup = ageGroup.trim(),
                primaryInstrument = primaryInstrument.trim(),
                goalSummary = goalSummary.trim(),
                profileMeta = cleanMeta,
                nationalId = cleanNationalId,
                identityComplete = missing.isEmpty(),
                missingIdentityFields = missing
            )
        }
    }

    private fun mapProfileToSession(
        uid: String,
        profileObj: JSONObject,
        claims: JSONObject?,
        accessToken: String,
        audience: AuthAudience
    ): PortalAuthSession {
        val firstName = profileObj.optString("first_name", "")
        val lastName = profileObj.optString("last_name", "")
        val fullName = profileObj.optString("full_name", "$firstName $lastName".trim()).ifBlank { "کاربر MOK" }
        val rawClaimRole = claims?.optJSONObject("app_metadata")?.optString("btmo_role").orEmpty()
        val rawDbRole = profileObj.optString("role", "USER")
        val role = UserRole.fromRaw(rawClaimRole.ifBlank { rawDbRole })
        val angelsStatus = AngelsStatus.fromRaw(profileObj.optString("angels_status", "NONE"))
        val position = UserPosition.fromRaw(profileObj.optString("position", "PUBLIC"))
        val metaObj = profileObj.optJSONObject("profile_meta")
        val metaMap = buildMap<String, String> {
            if (metaObj != null) {
                val keys = metaObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (!k.equals("nationalId", ignoreCase = true) && !k.equals("national_id", ignoreCase = true)) {
                        put(k, metaObj.optString(k, ""))
                    }
                }
            }
        }
        val rawNationalId = profileObj.optString("national_id", profileObj.optString("nationalId", ""))
            .ifBlank { metaObj?.optString("nationalId", "").orEmpty() }
        val phone = profileObj.optString("phone", "")
        val missing = IdentityValidators.computeMissingIdentityFields(
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            nationalId = rawNationalId,
            isAdminSession = audience == AuthAudience.ADMIN
        )
        val permsRaw = profileObj.optString("permissions", "")
        val permsList = permsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return PortalAuthSession(
            authenticated = true,
            audience = audience,
            userId = uid,
            displayName = fullName,
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            phoneVerified = false,
            username = "",
            role = role,
            roleLabel = role.persianLabel,
            angelsStatus = angelsStatus,
            studentVerified = profileObj.optBoolean("student_verified", role == UserRole.STUDENT),
            organizationId = profileObj.optString("organization_id", ""),
            position = position,
            chatRulesAccepted = profileObj.optBoolean("chat_rules_accepted", false),
            permissions = permsList,
            mustChangePassword = false,
            token = "",
            tokenVersion = 1L,
            supabaseJwt = accessToken,
            ageGroup = profileObj.optString("age_group", ""),
            primaryInstrument = profileObj.optString("primary_instrument", ""),
            goalSummary = profileObj.optString("goal_summary", ""),
            profileMeta = metaMap,
            managedOrganizationId = profileObj.optString("managed_organization_id", ""),
            displayTitle = profileObj.optString("display_title", ""),
            isRevoked = profileObj.optBoolean("is_revoked", false),
            avatarUrl = profileObj.optString("avatar_url", metaMap["avatarUrl"].orEmpty()),
            nationalId = rawNationalId,
            identityComplete = missing.isEmpty(),
            missingIdentityFields = missing
        )
    }

    private fun postGoTrue(
        path: String,
        payload: JSONObject,
        overrideBaseUrl: String?,
        overridePublishableKey: String?
    ): Result<JSONObject> {
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val apiKey = SupabaseConfig.publishableKeyOrNull(overridePublishableKey)
            ?: return Result.failure(IllegalStateException("کلید عمومی Supabase تنظیم نشده است."))
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("apikey", apiKey)
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
            }.orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: JSONObject()
            if (code in 200..299) {
                Result.success(json)
            } else {
                val rawErr = json.optString("msg")
                    .ifBlank { json.optString("error_description") }
                    .ifBlank { json.optString("message") }
                    .ifBlank { json.optString("error") }
                val friendly = mapGoTrueError(code, rawErr)
                Result.failure(IllegalStateException(friendly))
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("ارتباط با Supabase برقرار نشد: ${e.localizedMessage ?: "خطای شبکه"}")
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun mapGoTrueError(code: Int, rawError: String): String {
        val lower = rawError.lowercase()
        return when {
            lower.contains("invalid login credentials") ->
                "شماره موبایل/ایمیل یا رمز عبور نادرست است."
            lower.contains("already registered") || lower.contains("already exists") ->
                "این شماره موبایل قبلاً در سیستم ثبت شده است. لطفاً وارد شوید."
            lower.contains("email not confirmed") ->
                "ایمیل یا حساب کاربری در Supabase هنوز تأیید نشده است (Confirm email را بررسی کنید)."
            lower.contains("password") && lower.contains("short") ->
                "رمز عبور باید حداقل ۸ کاراکتر باشد."
            rawError.isNotBlank() ->
                "خطای احراز هویت Supabase (کد $code): $rawError"
            else ->
                "خطای احراز هویت Supabase (کد $code)"
        }
    }
}
