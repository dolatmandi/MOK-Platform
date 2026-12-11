package com.example.data.supabase

import com.example.data.model.AdminAuditLog
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.Artist
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.BlockedUser
import com.example.data.model.Campaign
import com.example.data.model.CategoryNode
import com.example.data.model.ChairRegistration
import com.example.data.model.ChatMessage
import com.example.data.model.ChatReport
import com.example.data.model.ChatRoom
import com.example.data.model.ClubPublicProgram
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.ElevatorFloor
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.ExternalLink
import com.example.data.model.FreeThinkingChair
import com.example.data.model.GenreClub
import com.example.data.model.GroupProductionRequest
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.MediaItem
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.MusicEvent
import com.example.data.model.NewsComment
import com.example.data.model.NewsPost
import com.example.data.model.NotableMember
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OunBaManConfig
import com.example.data.model.PositionConfig
import com.example.data.model.ProductItem
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.SocialLinkItem
import com.example.data.model.Store
import com.example.data.model.SuggestionItem
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.UserRequest
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.util.ServerClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class SupabaseCatalogSnapshot(
    val organizations: List<OrganizationItem> = emptyList(),
    val houses: List<InstrumentHouse> = emptyList(),
    val clubs: List<GenreClub> = emptyList(),
    val floors: List<ElevatorFloor> = emptyList(),
    val positions: List<PositionConfig> = emptyList(),
    val socialLinks: List<SocialLinkItem> = emptyList(),
    val categories: List<CategoryNode> = emptyList(),
    val pages: List<CmsPage> = emptyList(),
    val mediaItems: List<MediaItem> = emptyList(),
    val externalLinks: List<ExternalLink> = emptyList(),
    val events: List<MusicEvent> = emptyList(),
    val workshops: List<Workshop> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val venues: List<Venue> = emptyList(),
    val campaigns: List<Campaign> = emptyList(),
    val stores: List<Store> = emptyList(),
    val products: List<ProductItem> = emptyList(),
    val chatRooms: List<ChatRoom> = emptyList(),
    val newsPosts: List<NewsPost> = emptyList(),
    val newsComments: List<NewsComment> = emptyList(),
    val internalBanners: List<InternalBanner> = emptyList(),
    val bargRizanEntries: List<BargRizanMonthlyEntry> = emptyList(),
    val bargRizanComments: List<BargRizanComment> = emptyList(),
    val contactSettings: ContactSettings? = null,
    val ounBaManConfig: OunBaManConfig? = null,
    val registrationFormConfig: RegistrationFormConfig? = null,
    val notableMembers: List<NotableMember> = emptyList(),
    val publicSuggestions: List<SuggestionItem> = emptyList(),
    val eventCountdownTimers: List<EventCountdownTimer> = emptyList(),
    val freeThinkingChairs: List<FreeThinkingChair> = emptyList(),
    val eventCategories: List<EventCategory> = emptyList(),
    val homeEventsDisplayConfig: HomeEventsDisplayConfig? = null,
    val clubPublicPrograms: List<ClubPublicProgram> = emptyList(),
    val clinicProblems: List<MusicClinicProblemAxis> = emptyList(),
    val houseSubscriptionConfigs: List<com.example.data.model.HouseSubscriptionConfig> = emptyList(),
    val clubSubscriptionConfigs: List<com.example.data.model.ClubSubscriptionConfig> = emptyList(),
    val spaceMemberships: List<com.example.data.model.SpaceSubscriptionMember> = emptyList(),
    val clubExecutiveRequests: List<com.example.data.model.ClubExecutiveRequest> = emptyList(),
    val managedHallBanners: List<com.example.data.model.ManagedHallBanner> = emptyList(),
    val btmoShowcaseConfig: com.example.data.model.BtmoShowcaseConfig? = null,
    val bargRizanArchiveVideos: List<com.example.data.model.BargRizanArchiveVideo> = emptyList(),
    val chairMetaConfigs: List<com.example.data.model.ChairMetaConfig> = emptyList(),
    val eventBannerConfigs: List<com.example.data.model.EventBannerConfig>? = null,
    val eventCalendarEntries: List<com.example.data.model.EventCalendarEntry>? = null,
    val debateTopicConfig: com.example.data.model.DebateTopicConfig? = null,
    val debateParticipants: List<com.example.data.model.DebateParticipantRecord>? = null,
    val ounBaManViewpoints: List<com.example.data.model.OunBaManViewpoint>? = null,
    val ounBaManNeeds: List<com.example.data.model.OunBaManNeedItem>? = null,
    val eventRegistrations: List<com.example.data.model.EventRegistrationApplication>? = null
)

object SupabaseRestClient {

    private val disallowedVideoExtensions = setOf("mp4", "mov", "mkv", "webm", "avi", "flv", "wmv", "m4v")

    suspend fun fetchTable(
        table: String,
        selectQuery: String = "*",
        jwt: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<JSONArray> = withContext(Dispatchers.IO) {
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val apiKey = SupabaseConfig.publishableKeyOrNull(overridePublishableKey)
            ?: return@withContext Result.failure(IllegalStateException("کلید عمومی Supabase تنظیم نشده است."))

        val cleanTable = table.trim().replace(Regex("[^a-zA-Z0-9_]"), "")
        if (cleanTable.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("نام جدول نامعتبر است."))
        }
        val querySuffix = if (selectQuery.startsWith("?")) selectQuery else "?select=${URLEncoder.encode(selectQuery, "UTF-8")}"
        val endpoint = "$baseUrl/rest/v1/$cleanTable$querySuffix"

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("apikey", apiKey)
                if (SupabaseConfig.isValidJwt(jwt)) {
                    setRequestProperty("Authorization", "Bearer ${jwt!!.trim()}")
                }
            }
            val code = connection.responseCode
            ServerClock.syncFromHttpDateHeader(connection.getHeaderField("Date"))
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
            }.orEmpty()
            if (code in 200..299) {
                val arr = runCatching { JSONArray(body) }.getOrElse { JSONArray() }
                Result.success(arr)
            } else {
                Result.failure(IllegalStateException("خطای Supabase (کد $code): ${body.take(200)}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private val nullableFkColumns = setOf(
        "organization_id", "managed_organization_id", "category_id", "ambassador_id",
        "primary_house_id", "target_user_id", "chair_id", "event_id"
    )

    fun mapCollectionToSqlTable(collection: String): String = when (collection.trim().lowercase()) {
        "media", "media_items" -> "media_items"
        "requests", "user_requests" -> "user_requests"
        else -> collection.trim().replace(Regex("[^a-zA-Z0-9_]"), "")
    }

    fun camelToSnakeKey(key: String): String = buildString {
        key.forEachIndexed { idx, ch ->
            if (ch.isUpperCase()) {
                if (idx > 0 && key[idx - 1] != '_') append('_')
                append(ch.lowercaseChar())
            } else {
                append(ch)
            }
        }
    }

    fun toSnakeCaseRow(docId: String?, fields: Map<String, Any?>): JSONObject = JSONObject().apply {
        if (!docId.isNullOrBlank()) put("id", docId.trim())
        fields.forEach { (rawKey, value) ->
            val key = camelToSnakeKey(rawKey)
            when (value) {
                null -> Unit
                is String -> {
                    val trimmed = value.trim()
                    if (key in nullableFkColumns && trimmed.isBlank()) {
                        // Omit blank nullable FK columns so PostgreSQL FK checks do not reject ""
                    } else {
                        put(key, value)
                    }
                }
                is List<*> -> put(key, JSONArray(value))
                is Map<*, *> -> put(key, JSONObject(value))
                else -> put(key, value)
            }
        }
    }

    private val restOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private suspend fun executeRestWrite(
        method: String,
        endpoint: String,
        body: String?,
        jwt: String?,
        preferHeader: String,
        overrideBaseUrl: String?,
        overridePublishableKey: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = SupabaseConfig.publishableKeyOrNull(overridePublishableKey)
            ?: return@withContext Result.failure(IllegalStateException("کلید عمومی Supabase تنظیم نشده است."))
        if (SupabaseConfig.baseUrlOrNull(overrideBaseUrl) == null) {
            return@withContext Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        }
        try {
            val requestBody = body?.toRequestBody("application/json; charset=utf-8".toMediaType())
            val reqBuilder = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/json")
                .header("apikey", apiKey)
                .method(method, requestBody)
            if (SupabaseConfig.isValidJwt(jwt)) {
                reqBuilder.header("Authorization", "Bearer ${jwt!!.trim()}")
            }
            if (preferHeader.isNotBlank()) {
                reqBuilder.header("Prefer", preferHeader)
            }
            restOkHttpClient.newCall(reqBuilder.build()).execute().use { response ->
                val resp = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    Result.success(resp)
                } else {
                    Result.failure(IllegalStateException("خطای Supabase (کد ${response.code}): ${resp.take(240)}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun insertRow(
        table: String,
        row: JSONObject,
        jwt: String? = null,
        upsertConflictColumn: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<JSONObject> {
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val cleanTable = mapCollectionToSqlTable(table)
        if (cleanTable.isBlank()) {
            return Result.failure(IllegalArgumentException("نام جدول نامعتبر است."))
        }
        val query = if (!upsertConflictColumn.isNullOrBlank()) {
            "?on_conflict=${URLEncoder.encode(upsertConflictColumn.trim(), "UTF-8")}"
        } else ""
        val prefer = if (!upsertConflictColumn.isNullOrBlank()) {
            "resolution=merge-duplicates,return=representation"
        } else {
            "return=representation"
        }
        return executeRestWrite(
            method = "POST",
            endpoint = "$baseUrl/rest/v1/$cleanTable$query",
            body = row.toString(),
            jwt = jwt,
            preferHeader = prefer,
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).map { resp ->
            val trimmed = resp.trim()
            when {
                trimmed.startsWith("[") -> JSONArray(trimmed).optJSONObject(0) ?: row
                trimmed.startsWith("{") -> JSONObject(trimmed)
                else -> row
            }
        }
    }

    suspend fun patchRows(
        table: String,
        filterQuery: String,
        patch: JSONObject,
        jwt: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<JSONArray> {
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val cleanTable = mapCollectionToSqlTable(table)
        if (cleanTable.isBlank()) {
            return Result.failure(IllegalArgumentException("نام جدول نامعتبر است."))
        }
        val suffix = if (filterQuery.startsWith("?")) filterQuery else "?$filterQuery"
        return executeRestWrite(
            method = "PATCH",
            endpoint = "$baseUrl/rest/v1/$cleanTable$suffix",
            body = patch.toString(),
            jwt = jwt,
            preferHeader = "return=representation",
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).map { resp ->
            runCatching { JSONArray(resp) }.getOrElse { JSONArray() }
        }
    }

    suspend fun deleteRows(
        table: String,
        filterQuery: String,
        jwt: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<Unit> {
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val cleanTable = mapCollectionToSqlTable(table)
        if (cleanTable.isBlank()) {
            return Result.failure(IllegalArgumentException("نام جدول نامعتبر است."))
        }
        val suffix = if (filterQuery.startsWith("?")) filterQuery else "?$filterQuery"
        return executeRestWrite(
            method = "DELETE",
            endpoint = "$baseUrl/rest/v1/$cleanTable$suffix",
            body = null,
            jwt = jwt,
            preferHeader = "",
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        ).map { }
    }

    suspend fun callRpc(
        fnName: String,
        body: JSONObject,
        jwt: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<String> {
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val cleanFn = fnName.trim().replace(Regex("[^a-zA-Z0-9_]"), "")
        if (cleanFn.isBlank()) {
            return Result.failure(IllegalArgumentException("نام تابع RPC نامعتبر است."))
        }
        return executeRestWrite(
            method = "POST",
            endpoint = "$baseUrl/rest/v1/rpc/$cleanFn",
            body = body.toString(),
            jwt = jwt,
            preferHeader = "",
            overrideBaseUrl = overrideBaseUrl,
            overridePublishableKey = overridePublishableKey
        )
    }

    suspend fun fetchServerTime(
        jwt: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<Long> = callRpc(
        fnName = "mok_server_time",
        body = JSONObject(),
        jwt = jwt,
        overrideBaseUrl = overrideBaseUrl,
        overridePublishableKey = overridePublishableKey
    ).mapCatching { raw ->
        val cleaned = raw.trim().removeSurrounding("\"")
        val epochMs = cleaned.toLongOrNull() ?: 0L
        if (epochMs > 0L) ServerClock.syncFromServerEpoch(epochMs)
        epochMs
    }

    suspend fun fetchAllPublicCatalogs(
        jwt: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<SupabaseCatalogSnapshot> {
        if (!SupabaseConfig.isSupabaseConfigured(overrideBaseUrl, overridePublishableKey)) {
            return Result.failure(IllegalStateException("Supabase پیکربندی نشده است."))
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val configArr = fetchTable(
                    "btmo_system_state",
                    "?select=key,value&key=in.(oun_ba_man_config,registration_form_config,mok_notable_members,mok_suggestions_public,mok_events_display_config,mok_event_categories,mok_club_public_programs,mok_clinic_problems,mok_house_subscriptions,mok_club_subscriptions,mok_space_memberships,mok_club_executive_requests,mok_managed_halls,mok_btmo_showcase,mok_barg_rizan_videos,mok_chairs_meta,mok_events_banners,mok_event_calendar_entries,mok_debate_topic_config,mok_debate_participants,mok_oun_ba_man_viewpoints,mok_oun_ba_man_needs,mok_event_registrations)",
                    jwt,
                    overrideBaseUrl,
                    overridePublishableKey
                ).getOrElse { JSONArray() }
                var ounCfg: OunBaManConfig? = null
                var regCfg: RegistrationFormConfig? = null
                var homeDisplayCfg: HomeEventsDisplayConfig? = null
                var btmoShowcaseCfg: com.example.data.model.BtmoShowcaseConfig? = null
                var configEventCategories: List<EventCategory> = emptyList()
                var stateNotableMembers: List<NotableMember> = emptyList()
                var statePublicSuggestions: List<SuggestionItem> = emptyList()
                var stateClubPublicPrograms: List<ClubPublicProgram> = emptyList()
                var stateClinicProblems: List<MusicClinicProblemAxis> = emptyList()
                var stateHouseSubscriptions: List<com.example.data.model.HouseSubscriptionConfig> = emptyList()
                var stateClubSubscriptions: List<com.example.data.model.ClubSubscriptionConfig> = emptyList()
                var stateSpaceMemberships: List<com.example.data.model.SpaceSubscriptionMember> = emptyList()
                var stateClubExecutiveRequests: List<com.example.data.model.ClubExecutiveRequest> = emptyList()
                var stateManagedHallBanners: List<com.example.data.model.ManagedHallBanner> = emptyList()
                var stateBargRizanVideos: List<com.example.data.model.BargRizanArchiveVideo> = emptyList()
                var stateChairMetaConfigs: List<com.example.data.model.ChairMetaConfig> = emptyList()
                var stateEventBanners: List<com.example.data.model.EventBannerConfig>? = null
                var stateEventCalendarEntries: List<com.example.data.model.EventCalendarEntry>? = null
                var stateDebateTopicConfig: com.example.data.model.DebateTopicConfig? = null
                var stateDebateParticipants: List<com.example.data.model.DebateParticipantRecord>? = null
                var stateOunBaManViewpoints: List<com.example.data.model.OunBaManViewpoint>? = null
                var stateOunBaManNeeds: List<com.example.data.model.OunBaManNeedItem>? = null
                var stateEventRegistrations: List<com.example.data.model.EventRegistrationApplication>? = null
                for (i in 0 until configArr.length()) {
                    val item = configArr.optJSONObject(i) ?: continue
                    val k = item.optString("key")
                    val v = item.optJSONObject("value")
                    if (k == "oun_ba_man_config") ounCfg = SupabaseMappers.mapOunBaManConfig(v)
                    if (k == "registration_form_config") regCfg = SupabaseMappers.mapRegistrationFormConfig(v)
                    if (k == "mok_events_display_config") homeDisplayCfg = SupabaseMappers.mapHomeEventsDisplayConfig(v)
                    if (k == "mok_event_categories") configEventCategories = SupabaseMappers.mapEventCategoriesFromConfig(v)
                    if (k == "mok_notable_members") stateNotableMembers = SupabaseMappers.mapNotableMembers(v)
                    if (k == "mok_suggestions_public") statePublicSuggestions = SupabaseMappers.mapSuggestions(v)
                    if (k == "mok_club_public_programs") stateClubPublicPrograms = SupabaseMappers.mapClubPublicPrograms(v)
                    if (k == "mok_clinic_problems") stateClinicProblems = SupabaseMappers.mapMusicClinicProblems(v)
                    if (k == "mok_house_subscriptions") stateHouseSubscriptions = SupabaseMappers.mapHouseSubscriptionConfigs(v)
                    if (k == "mok_club_subscriptions") stateClubSubscriptions = SupabaseMappers.mapClubSubscriptionConfigs(v)
                    if (k == "mok_space_memberships") stateSpaceMemberships = SupabaseMappers.mapSpaceMemberships(v)
                    if (k == "mok_club_executive_requests") stateClubExecutiveRequests = SupabaseMappers.mapClubExecutiveRequests(v)
                    if (k == "mok_managed_halls") stateManagedHallBanners = SupabaseMappers.mapManagedHallBanners(v)
                    if (k == "mok_btmo_showcase") btmoShowcaseCfg = SupabaseMappers.mapBtmoShowcaseConfig(v)
                    if (k == "mok_barg_rizan_videos") stateBargRizanVideos = SupabaseMappers.mapBargRizanArchiveVideos(v)
                    if (k == "mok_chairs_meta") stateChairMetaConfigs = SupabaseMappers.mapChairMetaConfigs(v)
                    if (k == "mok_events_banners") stateEventBanners = SupabaseMappers.mapEventBannerConfigs(v)
                    if (k == "mok_event_calendar_entries") stateEventCalendarEntries = SupabaseMappers.mapEventCalendarEntries(v)
                    if (k == "mok_debate_topic_config") stateDebateTopicConfig = SupabaseMappers.mapDebateTopicConfig(v)
                    if (k == "mok_debate_participants") stateDebateParticipants = SupabaseMappers.mapDebateParticipants(v)
                    if (k == "mok_oun_ba_man_viewpoints") stateOunBaManViewpoints = SupabaseMappers.mapOunBaManViewpoints(v)
                    if (k == "mok_oun_ba_man_needs") stateOunBaManNeeds = SupabaseMappers.mapOunBaManNeeds(v)
                    if (k == "mok_event_registrations") stateEventRegistrations = SupabaseMappers.mapEventRegistrations(v)
                }

                val tableNotableMembers = SupabaseMappers.mapNotableMembersTable(
                    fetchTable("notable_members", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey)
                        .getOrElse { JSONArray() }
                )
                val tablePublicSuggestions = SupabaseMappers.mapSuggestionsTable(
                    fetchTable("suggestions", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey)
                        .getOrElse { JSONArray() }
                )
                val tableEventCategories = SupabaseMappers.mapEventCategories(
                    fetchTable("event_categories", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey)
                        .getOrElse { JSONArray() }
                )

                SupabaseCatalogSnapshot(
                    organizations = SupabaseMappers.mapOrganizations(
                        fetchTable("organizations", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    houses = SupabaseMappers.mapHouses(
                        fetchTable("houses", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    clubs = SupabaseMappers.mapClubs(
                        fetchTable("clubs", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    floors = SupabaseMappers.mapFloors(
                        fetchTable("floors", "?select=*&order=floor_number.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    positions = SupabaseMappers.mapPositions(
                        fetchTable("positions_config", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    socialLinks = SupabaseMappers.mapSocialLinks(
                        fetchTable("social_links", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    categories = SupabaseMappers.mapCategories(
                        fetchTable("categories", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    pages = SupabaseMappers.mapPages(
                        fetchTable("pages", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    mediaItems = SupabaseMappers.mapMediaItems(
                        fetchTable("media_items", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    externalLinks = SupabaseMappers.mapExternalLinks(
                        fetchTable("external_links", "?select=*", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    events = SupabaseMappers.mapEvents(
                        fetchTable("events", "?select=*", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    workshops = SupabaseMappers.mapWorkshops(
                        fetchTable("workshops", "?select=*", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    artists = SupabaseMappers.mapArtists(
                        fetchTable("artists", "?select=*", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    venues = SupabaseMappers.mapVenues(
                        fetchTable("venues", "?select=*", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    campaigns = SupabaseMappers.mapCampaigns(
                        fetchTable("campaigns", "?select=*", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    stores = SupabaseMappers.mapStores(
                        fetchTable("stores", "?select=*", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    products = SupabaseMappers.mapProducts(
                        fetchTable("products", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    chatRooms = SupabaseMappers.mapChatRooms(
                        fetchTable("chat_rooms", "?select=*&active=eq.true", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    newsPosts = SupabaseMappers.mapNewsPosts(
                        fetchTable("news_posts", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    newsComments = SupabaseMappers.mapNewsComments(
                        fetchTable("news_comments", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    internalBanners = SupabaseMappers.mapInternalBanners(
                        fetchTable("internal_banners", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    bargRizanEntries = SupabaseMappers.mapBargRizanEntries(
                        fetchTable("barg_rizan_entries", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    bargRizanComments = SupabaseMappers.mapBargRizanComments(
                        fetchTable("barg_rizan_comments", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    contactSettings = SupabaseMappers.mapContactSettings(
                        fetchTable("contact_settings", "?select=*&limit=1", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    ounBaManConfig = ounCfg,
                    registrationFormConfig = regCfg,
                    notableMembers = if (tableNotableMembers.isNotEmpty()) tableNotableMembers else stateNotableMembers,
                    publicSuggestions = if (tablePublicSuggestions.isNotEmpty()) tablePublicSuggestions else statePublicSuggestions,
                    eventCountdownTimers = SupabaseMappers.mapEventCountdownTimers(
                        fetchTable("event_countdown_timers", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    freeThinkingChairs = SupabaseMappers.mapFreeThinkingChairs(
                        fetchTable("free_thinking_chairs", "?select=*&order=sort_order.asc", jwt, overrideBaseUrl, overridePublishableKey).getOrElse { JSONArray() }
                    ),
                    eventCategories = if (tableEventCategories.isNotEmpty()) tableEventCategories else configEventCategories,
                    homeEventsDisplayConfig = homeDisplayCfg,
                    clubPublicPrograms = stateClubPublicPrograms,
                    clinicProblems = stateClinicProblems,
                    houseSubscriptionConfigs = stateHouseSubscriptions,
                    clubSubscriptionConfigs = stateClubSubscriptions,
                    spaceMemberships = stateSpaceMemberships,
                    clubExecutiveRequests = stateClubExecutiveRequests,
                    managedHallBanners = stateManagedHallBanners,
                    btmoShowcaseConfig = btmoShowcaseCfg,
                    bargRizanArchiveVideos = stateBargRizanVideos,
                    chairMetaConfigs = stateChairMetaConfigs,
                    eventBannerConfigs = stateEventBanners,
                    eventCalendarEntries = stateEventCalendarEntries,
                    debateTopicConfig = stateDebateTopicConfig,
                    debateParticipants = stateDebateParticipants,
                    ounBaManViewpoints = stateOunBaManViewpoints,
                    ounBaManNeeds = stateOunBaManNeeds,
                    eventRegistrations = stateEventRegistrations
                )
            }
        }
    }

    suspend fun fetchMemberships(
        jwt: String,
        userId: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<OrganizationMembershipItem>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase برای دریافت عضویت‌ها موجود نیست."))
        }
        val query = if (!userId.isNullOrBlank()) {
            "?select=*&user_id=eq.${URLEncoder.encode(userId, "UTF-8")}"
        } else {
            "?select=*"
        }
        return fetchTable("user_organization_memberships", query, jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapMemberships(it) }
    }

    suspend fun fetchUserRequests(
        jwt: String,
        userId: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<UserRequest>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase برای دریافت درخواست‌ها موجود نیست."))
        }
        val query = if (!userId.isNullOrBlank()) {
            "?select=*&user_id=eq.${URLEncoder.encode(userId, "UTF-8")}&order=created_at.desc"
        } else {
            "?select=*&order=created_at.desc"
        }
        return fetchTable("user_requests", query, jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapUserRequests(it) }
    }

    suspend fun fetchChatMessages(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<ChatMessage>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase برای دریافت پیام‌های گفتگو موجود نیست."))
        }
        return fetchTable("chat_messages", "?select=*&order=created_at.asc", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapChatMessages(it) }
    }

    suspend fun fetchChatReports(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<ChatReport>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase برای دریافت گزارش‌ها موجود نیست."))
        }
        return fetchTable("chat_reports", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapChatReports(it) }
    }

    suspend fun fetchBlockedUsers(
        jwt: String,
        blockerId: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<BlockedUser>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        val query = if (!blockerId.isNullOrBlank()) {
            "?select=*&blocker_id=eq.${URLEncoder.encode(blockerId, "UTF-8")}"
        } else {
            "?select=*"
        }
        return fetchTable("blocked_users", query, jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapBlockedUsers(it) }
    }

    suspend fun fetchGroupProductions(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<GroupProductionRequest>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        return fetchTable("group_productions", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapGroupProductions(it) }
    }

    suspend fun fetchSupportTickets(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<SupportTicket>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        return fetchTable("support_tickets", "?select=*&order=updated_at.desc", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapTickets(it) }
    }

    suspend fun fetchSupportTicketMessages(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<SupportTicketMessage>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        return fetchTable("support_ticket_messages", "?select=*&order=created_at.asc", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapTicketMessages(it) }
    }

    suspend fun fetchNotifications(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<AppNotification>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        return fetchTable("notifications", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapNotifications(it) }
    }

    suspend fun fetchSuggestionsForSession(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<SuggestionItem>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        return fetchTable("suggestions", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapSuggestionsTable(it) }
    }

    suspend fun fetchManagedUsers(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<AppUser>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        return fetchTable("btmo_users", "?select=*&order=created_at.desc", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapManagedUsers(it) }
    }

    suspend fun fetchChairRegistrations(
        jwt: String,
        chairId: String? = null,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<ChairRegistration>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        val query = if (!chairId.isNullOrBlank()) {
            "?select=*&chair_id=eq.${URLEncoder.encode(chairId, "UTF-8")}&order=created_at.desc"
        } else {
            "?select=*&order=created_at.desc"
        }
        return fetchTable("chair_registrations", query, jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapChairRegistrations(it) }
    }

    suspend fun fetchAdminAuditLogs(
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<List<AdminAuditLog>> {
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return Result.failure(IllegalStateException("توکن معتبر Supabase موجود نیست."))
        }
        return fetchTable("admin_audit_logs", "?select=*&order=created_at.desc&limit=100", jwt, overrideBaseUrl, overridePublishableKey)
            .map { SupabaseMappers.mapAuditLogs(it) }
    }

    /**
     * Uploads only images/PDFs/audio files to btmo-media Storage bucket.
     * Videos are explicitly blocked and must be hosted on Aparat.
     */
    suspend fun uploadDocumentOrImage(
        objectPath: String,
        bytes: ByteArray,
        mimeType: String,
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanMime = mimeType.trim().lowercase()
        val ext = objectPath.substringAfterLast('.', "").trim().lowercase()
        if (cleanMime.startsWith("video/") || ext in disallowedVideoExtensions) {
            return@withContext Result.failure(
                IllegalArgumentException("بارگذاری ویدئو در فضای ذخیره‌سازی مجاز نیست؛ لطفاً ویدئوها را از طریق آپارات ثبت کنید.")
            )
        }
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val apiKey = SupabaseConfig.publishableKeyOrNull(overridePublishableKey)
            ?: return@withContext Result.failure(IllegalStateException("کلید عمومی Supabase تنظیم نشده است."))
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return@withContext Result.failure(IllegalStateException("برای بارگذاری فایل باید وارد حساب کاربری خود شوید."))
        }

        val cleanPath = objectPath.trim().trimStart('/').replace("..", "")
        val endpoint = "$baseUrl/storage/v1/object/btmo-media/$cleanPath"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer ${jwt.trim()}")
                setRequestProperty("Content-Type", mimeType)
                setRequestProperty("x-upsert", "true")
            }
            connection.outputStream.use { os ->
                os.write(bytes)
                os.flush()
            }
            val code = connection.responseCode
            if (code in 200..299) {
                Result.success("$baseUrl/storage/v1/object/public/btmo-media/$cleanPath")
            } else {
                val err = connection.errorStream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
                }.orEmpty()
                Result.failure(IllegalStateException("خطا در بارگذاری فایل (کد $code): ${err.take(180)}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Admin media uploader supporting both images (<= 10MB) and videos (<= 50MB)
     * for BTMO showcase and Barg-Rizan archive video CMS.
     */
    suspend fun uploadAdminMediaFile(
        objectPath: String,
        bytes: ByteArray,
        mimeType: String,
        jwt: String,
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanMime = mimeType.trim().lowercase()
        val isVideo = cleanMime.startsWith("video/")
        val isImage = cleanMime.startsWith("image/")
        if (!isVideo && !isImage) {
            return@withContext Result.failure(IllegalArgumentException("فقط فایل تصویری یا ویدئویی پشتیبانی می‌شود."))
        }
        val maxBytes = if (isVideo) 52_428_800L else 10_485_760L
        if (bytes.isEmpty() || bytes.size.toLong() > maxBytes) {
            return@withContext Result.failure(
                IllegalArgumentException(if (isVideo) "حجم ویدئو نباید بیش از ۵۰ مگابایت باشد." else "حجم تصویر نباید بیش از ۱۰ مگابایت باشد.")
            )
        }
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val apiKey = SupabaseConfig.publishableKeyOrNull(overridePublishableKey)
            ?: return@withContext Result.failure(IllegalStateException("کلید عمومی Supabase تنظیم نشده است."))
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return@withContext Result.failure(IllegalStateException("برای بارگذاری مستقیم فایل در فضای ابری، نشست Supabase لازم است؛ می‌توانید نشانی مستقیم (URL) را نیز ثبت کنید."))
        }

        val cleanPath = objectPath.trim().trimStart('/').replace("..", "")
        val endpoint = "$baseUrl/storage/v1/object/btmo-media/$cleanPath"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20_000
                readTimeout = 45_000
                setFixedLengthStreamingMode(bytes.size)
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer ${jwt.trim()}")
                setRequestProperty("Content-Type", mimeType.ifBlank { "application/octet-stream" })
                setRequestProperty("x-upsert", "true")
            }
            connection.outputStream.use { os ->
                os.write(bytes)
                os.flush()
            }
            val code = connection.responseCode
            if (code in 200..299) {
                Result.success("$baseUrl/storage/v1/object/public/btmo-media/$cleanPath")
            } else {
                val err = connection.errorStream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
                }.orEmpty()
                Result.failure(IllegalStateException("خطا در بارگذاری فایل (کد $code): ${err.take(180)}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    const val MAX_CHAT_UPLOAD_BYTES: Long = 52_428_800L // 50 MB

    private val blockedChatExtensions = setOf(
        "exe", "apk", "sh", "bat", "cmd", "msi", "js", "mjs", "php", "py", "rb", "dex", "jar", "so", "dll", "vbs"
    )

    private val allowedChatMimePrefixes = listOf("image/", "audio/", "application/pdf", "text/plain", "application/zip")

    fun validateChatUploadFile(
        fileName: String,
        sizeBytes: Long,
        mimeType: String
    ): Result<Unit> {
        if (sizeBytes <= 0L) {
            return Result.failure(IllegalArgumentException("فایل انتخاب‌شده خالی یا نامعتبر است."))
        }
        if (sizeBytes > MAX_CHAT_UPLOAD_BYTES) {
            return Result.failure(IllegalArgumentException("حجم فایل انتخاب‌شده بیش از حد مجاز ۵۰ مگابایت است."))
        }
        val cleanName = fileName.trim().lowercase()
        val ext = cleanName.substringAfterLast('.', "")
        if (ext in blockedChatExtensions) {
            return Result.failure(IllegalArgumentException("ارسال فایل‌های اجرایی یا اسکریپتی (.$ext) به دلایل امنیتی مجاز نیست."))
        }
        val cleanMime = mimeType.trim().lowercase()
        val mimeAllowed = cleanMime.isBlank() ||
            allowedChatMimePrefixes.any { cleanMime.startsWith(it) } ||
            cleanMime == "application/octet-stream"
        if (!mimeAllowed) {
            return Result.failure(IllegalArgumentException("نوع فایل ($cleanMime) پشتیبانی نمی‌شود. تصویر، فایل صوتی، PDF، متن یا ZIP مجاز است."))
        }
        return Result.success(Unit)
    }

    suspend fun uploadChatAttachment(
        roomId: String,
        fileName: String,
        sizeBytes: Long,
        mimeType: String,
        openStream: () -> InputStream?,
        jwt: String,
        onProgress: (Float) -> Unit = {},
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        validateChatUploadFile(fileName, sizeBytes, mimeType).onFailure { return@withContext Result.failure(it) }
        val baseUrl = SupabaseConfig.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی Supabase تنظیم نشده است."))
        val apiKey = SupabaseConfig.publishableKeyOrNull(overridePublishableKey)
            ?: return@withContext Result.failure(IllegalStateException("کلید عمومی Supabase تنظیم نشده است."))
        if (!SupabaseConfig.isValidJwt(jwt)) {
            return@withContext Result.failure(IllegalStateException("برای ارسال فایل در گفتگو باید نشست معتبر کاربری داشته باشید."))
        }

        val safeRoom = roomId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "general" }
        val safeName = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "attachment.bin" }
        val objectPath = "$safeRoom/${System.currentTimeMillis()}_$safeName"
        val endpoint = "$baseUrl/storage/v1/object/btmo-chat-files/$objectPath"
        var connection: HttpURLConnection? = null
        try {
            val stream = openStream()
                ?: return@withContext Result.failure(IllegalStateException("خواندن فایل انتخاب‌شده امکان‌پذیر نیست."))
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20_000
                readTimeout = 30_000
                if (sizeBytes > 0) setFixedLengthStreamingMode(sizeBytes)
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer ${jwt.trim()}")
                setRequestProperty("Content-Type", mimeType.ifBlank { "application/octet-stream" })
                setRequestProperty("x-upsert", "true")
            }
            stream.use { input ->
                connection.outputStream.use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var sent = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        sent += read
                        onProgress((sent.toFloat() / sizeBytes.toFloat()).coerceIn(0f, 0.99f))
                    }
                    output.flush()
                }
            }
            val code = connection.responseCode
            if (code in 200..299) {
                onProgress(1f)
                Result.success("$baseUrl/storage/v1/object/btmo-chat-files/$objectPath")
            } else {
                val err = connection.errorStream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
                }.orEmpty()
                Result.failure(IllegalStateException("خطا در بارگذاری فایل (کد $code): ${err.take(180)}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}
