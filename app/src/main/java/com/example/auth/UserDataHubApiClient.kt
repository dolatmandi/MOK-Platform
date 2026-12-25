package com.example.auth

import android.net.Uri
import android.util.Base64
import com.example.data.model.UserDataHubAuditItem
import com.example.data.model.UserDataHubDashboard
import com.example.data.model.UserDataHubDossier
import com.example.data.model.UserDataHubDossierRecord
import com.example.data.model.UserDataHubDossierSubscription
import com.example.data.model.UserDataHubDossierSummary
import com.example.data.model.UserDataHubEnsembleAgeCounts
import com.example.data.model.UserDataHubEnsembleCategorySummary
import com.example.data.model.UserDataHubEnsemblePillarSummary
import com.example.data.model.UserDataHubEnsembleStats
import com.example.data.model.UserDataHubEnsembleSubCategorySummary
import com.example.data.model.UserDataHubGrowthPoint
import com.example.data.model.UserDataHubKpis
import com.example.data.model.UserDataHubModuleBreakdown
import com.example.data.model.UserDataHubPdfDataset
import com.example.data.model.UserDataHubSectionItem
import com.example.data.model.UserDataHubSectionPage
import com.example.data.model.UserDataHubUserRow
import com.example.data.model.UserDataHubUsersPage
import com.example.data.model.UserDataHubUsersQuery
import com.example.data.model.UserDataHubXlsxBinary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * API client for the unified User Data at a Glance Hub.
 * Server enforces strict Owner/Admin RBAC and strips all financial data.
 */
object UserDataHubApiClient {

    private fun buildQueryString(params: Map<String, String>): String =
        params.entries
            .filter { it.value.isNotBlank() }
            .joinToString("&") { (k, v) -> "${Uri.encode(k)}=${Uri.encode(v)}" }

    suspend fun fetchDashboard(
        token: String,
        timeframe: String = "30d",
        overrideBaseUrl: String? = null
    ): Result<UserDataHubDashboard> {
        val rawRes = withContext(Dispatchers.IO) {
            val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val qs = buildQueryString(mapOf("timeframe" to timeframe))
            AdminAuthClient.requestJson(
                method = "GET",
                endpoint = "$baseUrl/api/admin/user-data-hub/dashboard?$qs",
                payload = null,
                token = token
            )
        }
        val obj = rawRes.getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.Default) {
            ensureActive()
            Result.success(parseDashboard(obj))
        }
    }

    suspend fun fetchUsers(
        token: String,
        query: UserDataHubUsersQuery,
        overrideBaseUrl: String? = null
    ): Result<UserDataHubUsersPage> {
        val rawRes = withContext(Dispatchers.IO) {
            val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val qs = buildQueryString(queryToParams(query))
            AdminAuthClient.requestJson(
                method = "GET",
                endpoint = "$baseUrl/api/admin/user-data-hub/users?$qs",
                payload = null,
                token = token
            )
        }
        val obj = rawRes.getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.Default) {
            ensureActive()
            Result.success(parseUsersPage(obj))
        }
    }

    suspend fun fetchSection(
        token: String,
        sectionKey: String,
        search: String = "",
        status: String = "ALL",
        page: Int = 1,
        pageSize: Int = 30,
        pillarId: String = "ALL",
        categoryId: String = "ALL",
        subCategoryId: String = "ALL",
        ageGroupKey: String = "ALL",
        overrideBaseUrl: String? = null
    ): Result<UserDataHubSectionPage> {
        val rawRes = withContext(Dispatchers.IO) {
            val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val params = buildMap {
                put("q", search.trim())
                put("status", status)
                put("page", page.toString())
                put("pageSize", pageSize.toString())
                if (pillarId.isNotBlank() && !pillarId.equals("ALL", ignoreCase = true)) put("pillarId", pillarId.trim())
                if (categoryId.isNotBlank() && !categoryId.equals("ALL", ignoreCase = true)) put("categoryId", categoryId.trim())
                if (subCategoryId.isNotBlank() && !subCategoryId.equals("ALL", ignoreCase = true)) put("subCategoryId", subCategoryId.trim())
                if (ageGroupKey.isNotBlank() && !ageGroupKey.equals("ALL", ignoreCase = true)) put("ageGroupKey", ageGroupKey.trim())
            }
            val qs = buildQueryString(params)
            AdminAuthClient.requestJson(
                method = "GET",
                endpoint = "$baseUrl/api/admin/user-data-hub/sections/${Uri.encode(sectionKey)}?$qs",
                payload = null,
                token = token
            )
        }
        val obj = rawRes.getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.Default) {
            ensureActive()
            Result.success(parseSectionPage(obj, sectionKey))
        }
    }

    suspend fun fetchDossier(
        token: String,
        userId: String,
        overrideBaseUrl: String? = null
    ): Result<UserDataHubDossier> {
        val rawRes = withContext(Dispatchers.IO) {
            val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            AdminAuthClient.requestJson(
                method = "GET",
                endpoint = "$baseUrl/api/admin/user-data-hub/users/${Uri.encode(userId)}/dossier",
                payload = null,
                token = token
            )
        }
        val obj = rawRes.getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.Default) {
            ensureActive()
            Result.success(parseDossier(obj))
        }
    }

    suspend fun exportXlsx(
        token: String,
        scope: String = "USERS",
        sectionKey: String = "",
        userId: String = "",
        query: UserDataHubUsersQuery = UserDataHubUsersQuery(),
        sectionSearch: String = "",
        sectionStatus: String = "ALL",
        sectionPillarId: String = "ALL",
        overrideBaseUrl: String? = null
    ): Result<UserDataHubXlsxBinary> {
        val rawRes = withContext(Dispatchers.IO) {
            val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val params = buildMap {
                put("scope", scope)
                put("format", "json")
                if (sectionKey.isNotBlank()) put("sectionKey", sectionKey)
                if (userId.isNotBlank()) put("userId", userId)
                when (scope.uppercase()) {
                    "SECTION" -> {
                        if (sectionSearch.isNotBlank()) put("q", sectionSearch.trim())
                        if (sectionStatus.isNotBlank() && sectionStatus != "ALL") put("status", sectionStatus)
                        if (sectionPillarId.isNotBlank() && !sectionPillarId.equals("ALL", ignoreCase = true)) put("pillarId", sectionPillarId.trim())
                    }
                    "USERS" -> putAll(queryToParams(query.copy(page = 1, pageSize = 2000)))
                }
            }
            val qs = buildQueryString(params)
            AdminAuthClient.requestJson(
                method = "GET",
                endpoint = "$baseUrl/api/admin/user-data-hub/export/xlsx?$qs",
                payload = null,
                token = token
            )
        }
        val obj = rawRes.getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.Default) {
            ensureActive()
            runCatching {
                val b64 = obj.optString("base64", "")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                require(bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
                    "ساختار فایل اکسل دریافت‌شده معتبر نیست."
                }
                UserDataHubXlsxBinary(
                    filename = obj.optString("filename", "mok_user_data_hub.xlsx"),
                    sheetName = obj.optString("sheetName", "MOK"),
                    count = obj.optInt("count", 0),
                    bytes = bytes
                )
            }
        }
    }

    suspend fun fetchPdfData(
        token: String,
        scope: String = "USERS",
        sectionKey: String = "",
        userId: String = "",
        query: UserDataHubUsersQuery = UserDataHubUsersQuery(),
        sectionSearch: String = "",
        sectionStatus: String = "ALL",
        sectionPillarId: String = "ALL",
        overrideBaseUrl: String? = null
    ): Result<UserDataHubPdfDataset> {
        val rawRes = withContext(Dispatchers.IO) {
            val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            val endpoint = if (scope.equals("DOSSIER", true) && userId.isNotBlank()) {
                "$baseUrl/api/admin/user-data-hub/users/${Uri.encode(userId)}/dossier/export/pdf-data"
            } else {
                val params = buildMap {
                    put("scope", scope)
                    if (sectionKey.isNotBlank()) put("sectionKey", sectionKey)
                    if (userId.isNotBlank()) put("userId", userId)
                    when (scope.uppercase()) {
                        "SECTION" -> {
                            if (sectionSearch.isNotBlank()) put("q", sectionSearch.trim())
                            if (sectionStatus.isNotBlank() && sectionStatus != "ALL") put("status", sectionStatus)
                            if (sectionPillarId.isNotBlank() && !sectionPillarId.equals("ALL", ignoreCase = true)) put("pillarId", sectionPillarId.trim())
                        }
                        "USERS" -> putAll(queryToParams(query.copy(page = 1, pageSize = 2000)))
                    }
                }
                "$baseUrl/api/admin/user-data-hub/export/pdf-data?${buildQueryString(params)}"
            }
            AdminAuthClient.requestJson(
                method = "GET",
                endpoint = endpoint,
                payload = null,
                token = token
            )
        }
        val obj = rawRes.getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.Default) {
            ensureActive()
            Result.success(parsePdfDataset(obj))
        }
    }

    suspend fun fetchAuditLogs(
        token: String,
        limit: Int = 80,
        overrideBaseUrl: String? = null
    ): Result<List<UserDataHubAuditItem>> {
        val rawRes = withContext(Dispatchers.IO) {
            val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
                ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
            AdminAuthClient.requestJson(
                method = "GET",
                endpoint = "$baseUrl/api/admin/user-data-hub/audit-logs?limit=$limit",
                payload = null,
                token = token
            )
        }
        val obj = rawRes.getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.Default) {
            ensureActive()
            val arr = obj.optJSONArray("items") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        UserDataHubAuditItem(
                            id = o.optString("id", "log_$i"),
                            action = o.optString("action", ""),
                            actorName = o.optString("actorName", o.optString("adminName", "")),
                            actorRole = o.optString("actorRole", o.optString("adminRole", "")),
                            targetType = o.optString("targetType", ""),
                            targetId = o.optString("targetId", ""),
                            summary = o.optString("summary", o.optString("note", "")),
                            createdAtIso = o.optString("createdAt", o.optString("timestamp", ""))
                        )
                    )
                }
            }
            Result.success(list)
        }
    }

    private fun queryToParams(q: UserDataHubUsersQuery): Map<String, String> = buildMap {
        if (q.search.isNotBlank()) put("q", q.search.trim())
        if (q.sectionKey.isNotBlank() && q.sectionKey != "ALL") put("sectionKey", q.sectionKey)
        if (q.orgSubCategory.isNotBlank() && q.orgSubCategory != "ALL") put("orgSubCategory", q.orgSubCategory)
        if (q.accountStatus.isNotBlank() && q.accountStatus != "ALL") put("accountStatus", q.accountStatus)
        if (q.subscriptionStatus.isNotBlank() && q.subscriptionStatus != "ALL") put("subscriptionStatus", q.subscriptionStatus)
        if (q.requestStatus.isNotBlank() && q.requestStatus != "ALL") put("requestStatus", q.requestStatus)
        if (q.eventType.isNotBlank() && q.eventType != "ALL") put("eventType", q.eventType)
        if (q.city.isNotBlank()) put("city", q.city.trim())
        put("sortBy", q.sortBy.ifBlank { "newest" })
        put("page", q.page.coerceAtLeast(1).toString())
        put("pageSize", q.pageSize.coerceIn(1, 2000).toString())
    }

    private fun parseDashboard(obj: JSONObject): UserDataHubDashboard {
        val k = obj.optJSONObject("kpis") ?: JSONObject()
        val countersObj = obj.optJSONObject("sectionCounters") ?: JSONObject()
        val counters = buildMap {
            val keys = countersObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, countersObj.optInt(key, 0))
            }
        }
        val modulesArr = obj.optJSONArray("moduleBreakdown") ?: JSONArray()
        val modules = buildList {
            for (i in 0 until modulesArr.length()) {
                val m = modulesArr.optJSONObject(i) ?: continue
                val modKey = m.optString("key")
                val rawTitle = m.optString("titleFa")
                val rawSubtitle = m.optString("subtitleFa")
                val isGoldenAngels = modKey.equals("GOLDEN_ANGELS", ignoreCase = true)
                add(
                    UserDataHubModuleBreakdown(
                        key = modKey,
                        titleFa = if (isGoldenAngels) "Golden Angels" else normalizeGoldenAngelsLabel(rawTitle),
                        subtitleFa = if (isGoldenAngels) normalizeGoldenAngelsLabel(rawSubtitle) else rawSubtitle,
                        iconKey = m.optString("iconKey"),
                        usersCount = m.optInt("usersCount", 0),
                        unreadCount = m.optInt("unreadCount", 0)
                    )
                )
            }
        }
        val trendArr = obj.optJSONArray("growthTrend") ?: JSONArray()
        val trend = buildList {
            for (i in 0 until trendArr.length()) {
                val t = trendArr.optJSONObject(i) ?: continue
                add(
                    UserDataHubGrowthPoint(
                        label = t.optString("label"),
                        startMs = t.optLong("startMs", 0L),
                        endMs = t.optLong("endMs", 0L),
                        newUsers = t.optInt("newUsers", 0),
                        newRequests = t.optInt("newRequests", 0)
                    )
                )
            }
        }
        return UserDataHubDashboard(
            timeframe = obj.optString("timeframe", "30d"),
            generatedAtMs = obj.optLong("generatedAtMs", 0L),
            kpis = UserDataHubKpis(
                totalUsers = k.optInt("totalUsers", 0),
                activeUsers = k.optInt("activeUsers", 0),
                newUsersInRange = k.optInt("newUsersInRange", 0),
                activeSubscriptions = k.optInt("activeSubscriptions", 0),
                expiredSubscriptions = k.optInt("expiredSubscriptions", 0),
                orgMembers = k.optInt("orgMembers", 0),
                clubMembers = k.optInt("clubMembers", 0),
                ambassadors = k.optInt("ambassadors", 0),
                goldenAngels = k.optInt("goldenAngels", 0),
                atlasUsers = k.optInt("atlasUsers", 0),
                onBaManRequests = k.optInt("onBaManRequests", 0),
                newUnreviewedRequests = k.optInt("newUnreviewedRequests", 0),
                eventParticipations = k.optInt("eventParticipations", 0)
            ),
            sectionCounters = counters,
            moduleBreakdown = modules,
            growthTrend = trend
        )
    }

    private fun parseUsersPage(obj: JSONObject): UserDataHubUsersPage {
        val arr = obj.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val u = arr.optJSONObject(i) ?: continue
                add(
                    UserDataHubUserRow(
                        userId = u.optString("userId"),
                        username = u.optString("username"),
                        firstName = u.optString("firstName"),
                        lastName = u.optString("lastName"),
                        fullName = u.optString("fullName"),
                        phone = u.optString("phone"),
                        city = u.optString("city"),
                        primaryInstrument = u.optString("primaryInstrument"),
                        role = u.optString("role", "USER"),
                        roleLabel = u.optString("roleLabel", "کاربر عادی"),
                        accountStatus = u.optString("accountStatus", "INACTIVE"),
                        isRevoked = u.optBoolean("isRevoked", false),
                        subscriptionStatus = u.optString("subscriptionStatus", "NONE"),
                        subscriptionTitle = u.optString("subscriptionTitle"),
                        subscriptionEndAt = u.optString("subscriptionEndAt"),
                        angelsStatus = u.optString("angelsStatus", "NONE"),
                        organizationId = u.optString("organizationId"),
                        organizationTitle = u.optString("organizationTitle"),
                        orgSubCategories = u.optStringList("orgSubCategories"),
                        sections = u.optStringList("sections"),
                        eventTypes = u.optStringList("eventTypes"),
                        requestStatuses = u.optStringList("requestStatuses"),
                        membershipCount = u.optInt("membershipCount", 0),
                        activeMembershipCount = u.optInt("activeMembershipCount", 0),
                        onBaManRequestsCount = u.optInt("onBaManRequestsCount", 0),
                        eventsCount = u.optInt("eventsCount", 0),
                        openTicketsCount = u.optInt("openTicketsCount", 0),
                        createdAt = u.optString("createdAt"),
                        createdAtMs = u.optLong("createdAtMs", 0L),
                        lastActiveAt = u.optString("lastActiveAt"),
                        lastActiveAtMs = u.optLong("lastActiveAtMs", 0L)
                    )
                )
            }
        }
        return UserDataHubUsersPage(
            items = items,
            total = obj.optInt("total", items.size),
            page = obj.optInt("page", 1),
            pageSize = obj.optInt("pageSize", 25),
            totalPages = obj.optInt("totalPages", 1),
            availableCities = obj.optStringList("availableCities")
        )
    }

    private fun parseSectionPage(obj: JSONObject, fallbackKey: String): UserDataHubSectionPage {
        val arr = obj.optJSONArray("items") ?: JSONArray()
        val resolvedKey = obj.optString("sectionKey", fallbackKey)
        val isGoldenAngelsSection = resolvedKey.equals("GOLDEN_ANGELS", ignoreCase = true)
        val items = buildList {
            for (i in 0 until arr.length()) {
                val it = arr.optJSONObject(i) ?: continue
                val rawTitle = it.optString("title")
                val rawSubtitle = it.optString("subtitle")
                add(
                    UserDataHubSectionItem(
                        id = it.optString("id"),
                        kind = it.optString("kind"),
                        userId = it.optString("userId"),
                        title = if (isGoldenAngelsSection) normalizeGoldenAngelsLabel(rawTitle) else rawTitle,
                        userName = it.optString("userName"),
                        phone = it.optString("phone"),
                        city = it.optString("city"),
                        status = it.optString("status"),
                        createdAtMs = it.optLong("createdAtMs", 0L),
                        subtitle = if (isGoldenAngelsSection) normalizeGoldenAngelsLabel(rawSubtitle) else rawSubtitle,
                        sourceType = it.optString("sourceType"),
                        pillarId = it.optString("pillarId"),
                        pillarTitle = it.optString("pillarTitle"),
                        categoryId = it.optString("categoryId"),
                        categoryTitle = it.optString("categoryTitle"),
                        subCategoryId = it.optString("subCategoryId"),
                        subCategoryTitle = it.optString("subCategoryTitle"),
                        ageGroupKey = it.optString("ageGroupKey"),
                        ageGroupTitleFa = it.optString("ageGroupTitleFa"),
                        ensemblePathId = it.optString("ensemblePathId"),
                        pathBreadcrumbFa = it.optString("pathBreadcrumbFa")
                    )
                )
            }
        }
        val hierarchyObj = obj.optJSONObject("ensembleHierarchy")
        val ensembleHierarchy = hierarchyObj?.let { parseEnsembleHierarchy(it) }
        return UserDataHubSectionPage(
            sectionKey = resolvedKey,
            items = items,
            total = obj.optInt("total", items.size),
            page = obj.optInt("page", 1),
            pageSize = obj.optInt("pageSize", 25),
            totalPages = obj.optInt("totalPages", 1),
            ensembleHierarchy = ensembleHierarchy
        )
    }

    private fun parseAgeCounts(obj: JSONObject?): UserDataHubEnsembleAgeCounts {
        if (obj == null) return UserDataHubEnsembleAgeCounts()
        return UserDataHubEnsembleAgeCounts(
            child = obj.optInt("CHILD", 0),
            teen = obj.optInt("TEEN", 0),
            adult = obj.optInt("ADULT", 0)
        )
    }

    private fun parseEnsembleHierarchy(obj: JSONObject): UserDataHubEnsembleStats {
        val pillarsArr = obj.optJSONArray("pillars") ?: JSONArray()
        val pillars = buildList {
            for (i in 0 until pillarsArr.length()) {
                val p = pillarsArr.optJSONObject(i) ?: continue
                val catsArr = p.optJSONArray("categories") ?: JSONArray()
                val cats = buildList {
                    for (cIdx in 0 until catsArr.length()) {
                        val c = catsArr.optJSONObject(cIdx) ?: continue
                        val subsArr = c.optJSONArray("subCategories") ?: JSONArray()
                        val subs = buildList {
                            for (sIdx in 0 until subsArr.length()) {
                                val s = subsArr.optJSONObject(sIdx) ?: continue
                                add(
                                    UserDataHubEnsembleSubCategorySummary(
                                        id = s.optString("id"),
                                        titleFa = s.optString("titleFa"),
                                        totalCount = s.optInt("totalCount", 0),
                                        pendingCount = s.optInt("pendingCount", 0),
                                        activeCount = s.optInt("activeCount", 0),
                                        uniqueUsersCount = s.optInt("uniqueUsersCount", 0),
                                        ageCounts = parseAgeCounts(s.optJSONObject("ageCounts"))
                                    )
                                )
                            }
                        }
                        add(
                            UserDataHubEnsembleCategorySummary(
                                id = c.optString("id"),
                                titleFa = c.optString("titleFa"),
                                totalCount = c.optInt("totalCount", 0),
                                pendingCount = c.optInt("pendingCount", 0),
                                activeCount = c.optInt("activeCount", 0),
                                uniqueUsersCount = c.optInt("uniqueUsersCount", 0),
                                ageCounts = parseAgeCounts(c.optJSONObject("ageCounts")),
                                subCategories = subs
                            )
                        )
                    }
                }
                add(
                    UserDataHubEnsemblePillarSummary(
                        id = p.optString("id"),
                        title = p.optString("title"),
                        subtitleFa = p.optString("subtitleFa"),
                        totalCount = p.optInt("totalCount", 0),
                        pendingCount = p.optInt("pendingCount", 0),
                        activeCount = p.optInt("activeCount", 0),
                        uniqueUsersCount = p.optInt("uniqueUsersCount", 0),
                        categories = cats
                    )
                )
            }
        }
        return UserDataHubEnsembleStats(
            totalCount = obj.optInt("totalCount", 0),
            pendingCount = obj.optInt("pendingCount", 0),
            activeCount = obj.optInt("activeCount", 0),
            uniqueUsersCount = obj.optInt("uniqueUsersCount", 0),
            unassignedCount = obj.optInt("unassignedCount", 0),
            unassignedPendingCount = obj.optInt("unassignedPendingCount", 0),
            unassignedActiveCount = obj.optInt("unassignedActiveCount", 0),
            unassignedUniqueUsersCount = obj.optInt("unassignedUniqueUsersCount", 0),
            pillars = pillars
        )
    }

    private fun parseDossier(obj: JSONObject): UserDataHubDossier {
        val s = obj.optJSONObject("summary") ?: JSONObject()
        val subsArr = obj.optJSONArray("subscriptions") ?: JSONArray()
        val subs = buildList {
            for (i in 0 until subsArr.length()) {
                val o = subsArr.optJSONObject(i) ?: continue
                add(
                    UserDataHubDossierSubscription(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        categoryLabel = o.optString("categoryLabel"),
                        status = o.optString("status"),
                        startAt = o.optString("startAt"),
                        endAt = o.optString("endAt"),
                        daysRemaining = o.optInt("daysRemaining", -1),
                        renewalCount = o.optInt("renewalCount", 0)
                    )
                )
            }
        }
        val obm = obj.optJSONObject("onBaMan") ?: JSONObject()
        val atlas = obj.optJSONObject("atlas") ?: JSONObject()
        val angels = obj.optJSONObject("goldenAngels") ?: JSONObject()
        val halls = obj.optJSONObject("halls") ?: JSONObject()
        val other = obj.optJSONObject("otherActivities") ?: JSONObject()

        return UserDataHubDossier(
            summary = UserDataHubDossierSummary(
                userId = s.optString("userId"),
                username = s.optString("username"),
                firstName = s.optString("firstName"),
                lastName = s.optString("lastName"),
                fullName = s.optString("fullName"),
                phone = s.optString("phone"),
                city = s.optString("city"),
                primaryInstrument = s.optString("primaryInstrument"),
                specialty = s.optString("specialty"),
                roleLabel = s.optString("roleLabel", "کاربر عادی"),
                accountStatus = s.optString("accountStatus", "INACTIVE"),
                subscriptionStatus = s.optString("subscriptionStatus", "NONE"),
                angelsStatus = s.optString("angelsStatus", "NONE"),
                organizationTitle = s.optString("organizationTitle"),
                createdAt = s.optString("createdAt"),
                lastActiveAt = s.optString("lastActiveAt"),
                profileCompletionPercent = s.optInt("profileCompletionPercent", 0)
            ),
            subscriptions = subs,
            onBaManParticipations = parseRecordList(obm.optJSONArray("participations"), titleKeys = listOf("needTitle", "videoTitle"), detailKeys = listOf("skillOrPlan", "assignedSpecialistName")),
            onBaManCityNeeds = parseRecordList(obm.optJSONArray("cityNeeds"), titleKeys = listOf("title"), detailKeys = listOf("description", "city")),
            atlasCity = atlas.optString("city"),
            atlasInstrument = atlas.optString("primaryInstrument"),
            atlasRestrictedCount = atlas.optJSONArray("restrictedFlags")?.length() ?: 0,
            goldenAngelsStatus = angels.optString("status", "NONE"),
            goldenAngelsRecords = parseRecordList(
                angels.optJSONArray("records"),
                titleKeys = listOf("sectionTitle", "title"),
                detailKeys = listOf("categoryLabel")
            ).map { rec ->
                rec.copy(
                    title = normalizeGoldenAngelsLabel(rec.title),
                    detail = normalizeGoldenAngelsLabel(rec.detail)
                )
            },
            ambassadors = parseRecordList(obj.optJSONArray("ambassadors"), titleKeys = listOf("sectionTitle", "targetTitle", "requestType"), detailKeys = listOf("description", "categoryLabel")),
            organizations = parseRecordList(obj.optJSONArray("organizations"), titleKeys = listOf("sectionTitle", "title"), detailKeys = listOf("categoryLabel")),
            ensemble = parseRecordList(obj.optJSONArray("ensemble"), titleKeys = listOf("title", "name", "sectionTitle"), detailKeys = listOf("role", "genre", "description")),
            clubs = parseRecordList(obj.optJSONArray("clubs"), titleKeys = listOf("sectionTitle", "title"), detailKeys = listOf("categoryLabel")),
            events = parseRecordList(obj.optJSONArray("events"), titleKeys = listOf("eventTitle", "title", "stageName"), detailKeys = listOf("city", "instrument", "note")),
            followedHallsCount = halls.optJSONArray("followedHalls")?.length() ?: 0,
            guestHallsCount = halls.optJSONArray("guestEntries")?.length() ?: 0,
            hallCommentsCount = halls.optJSONArray("comments")?.length() ?: 0,
            requests = parseRecordList(other.optJSONArray("requests"), titleKeys = listOf("targetTitle", "requestType", "title"), detailKeys = listOf("description")),
            tickets = parseRecordList(other.optJSONArray("tickets"), titleKeys = listOf("subject", "title"), detailKeys = listOf("category", "message")),
            suggestions = parseRecordList(other.optJSONArray("suggestions"), titleKeys = listOf("title", "subject"), detailKeys = listOf("message", "body")),
            audioRoomVisits = other.optInt("audioRoomVisits", 0),
            liveVideoVisits = other.optInt("liveVideoVisits", 0),
            chatMessagesCount = other.optInt("chatMessagesCount", 0)
        )
    }

    private fun parseRecordList(
        arr: JSONArray?,
        titleKeys: List<String>,
        detailKeys: List<String>
    ): List<UserDataHubDossierRecord> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = titleKeys.firstNotNullOfOrNull { k -> o.optString(k).takeIf { it.isNotBlank() } }
                    ?: "رکورد #${i + 1}"
                val status = o.optString("statusKey", o.optString("status", ""))
                val detail = buildString {
                    detailKeys.forEach { k ->
                        val v = o.optString(k)
                        if (v.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(v)
                        }
                    }
                    val sub = o.optJSONObject("subCategory")?.optString("labelFa")
                    if (!sub.isNullOrBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(sub)
                    }
                    val evCat = o.optJSONObject("eventCategory")?.optString("labelFa")
                    if (!evCat.isNullOrBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(evCat)
                    }
                }
                val dateText = o.optString("createdAt", o.optString("updatedAt", ""))
                add(UserDataHubDossierRecord(title = title, status = status, detail = detail, dateText = dateText))
            }
        }
    }

    private fun parsePdfDataset(obj: JSONObject): UserDataHubPdfDataset {
        val headersArr = obj.optJSONArray("headers") ?: JSONArray()
        val headers = buildList {
            for (i in 0 until headersArr.length()) add(headersArr.optString(i))
        }
        val rowsArr = obj.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
            for (r in 0 until rowsArr.length()) {
                val rowArr = rowsArr.optJSONArray(r) ?: continue
                add(
                    buildList {
                        for (c in 0 until rowArr.length()) {
                            val cellObj = rowArr.optJSONObject(c)
                            val cellVal = if (cellObj != null && cellObj.has("value")) {
                                cellObj.opt("value")?.toString().orEmpty()
                            } else {
                                rowArr.opt(c)?.toString().orEmpty()
                            }
                            add(normalizeGoldenAngelsLabel(cellVal))
                        }
                    }
                )
            }
        }
        return UserDataHubPdfDataset(
            title = normalizeGoldenAngelsLabel(obj.optString("title", "گزارش رسمی MOK")),
            sheetName = normalizeGoldenAngelsLabel(obj.optString("sheetName")),
            filename = obj.optString("filename", "mok_hub_report.pdf").replace(".xlsx", ".pdf"),
            filterSummary = normalizeGoldenAngelsLabel(obj.optString("filterSummary")),
            headers = headers,
            rows = rows,
            count = obj.optInt("count", rows.size),
            generatedAtIso = obj.optString("generatedAtIso")
        )
    }

    private fun normalizeGoldenAngelsLabel(raw: String): String {
        if (raw.isBlank()) return raw
        return raw
            .replace("فرشتگان طلایی", "Golden Angels")
            .replace("فرشته طلایی", "Golden Angels")
            .replace("فرشتگان", "Golden Angels")
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optString(i)
                if (v.isNotBlank()) add(v)
            }
        }
    }
}
