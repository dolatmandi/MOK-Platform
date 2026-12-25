package com.example.auth

import android.content.Context
import com.example.ui.halls.HallExternalLink
import com.example.ui.halls.HallLiveJoinPayload
import com.example.ui.halls.HallLiveMonitoringInfo
import com.example.ui.halls.LiveHallsThemeConfig
import com.example.ui.halls.LiveHallsThemeHolder
import com.example.ui.halls.MusicHall
import com.example.ui.halls.MusicHallAnalytics
import com.example.ui.halls.MusicHallAuditItem
import com.example.ui.halls.MusicHallBlockItem
import com.example.ui.halls.MusicHallComment
import com.example.ui.halls.MusicHallDetailPayload
import com.example.ui.halls.MusicHallEvent
import com.example.ui.halls.MusicHallGuestIdentity
import com.example.ui.halls.MusicHallLiveSession
import com.example.ui.halls.MusicHallLiveSummary
import com.example.ui.halls.MusicHallReportItem
import com.example.ui.halls.MusicHallSchedule
import com.example.ui.halls.MusicHallSfuInfo
import com.example.ui.halls.MusicHallVideo
import com.example.ui.halls.MusicHallsListPayload
import com.example.ui.halls.toHexRgb
import com.example.video.MokWebRtcDiagnostics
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

object MusicHallsGuestStore {
    private const val PREF_NAME = "mok_hall_guest_identity"
    private const val KEY_TOKEN = "guest_token"
    private const val KEY_ID = "guest_id"
    private const val KEY_NAME = "display_name"
    private const val KEY_PHONE_MASKED = "phone_masked"

    fun load(context: Context): MusicHallGuestIdentity? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val token = prefs.getString(KEY_TOKEN, "").orEmpty()
        val id = prefs.getString(KEY_ID, "").orEmpty()
        if (token.isBlank() || id.isBlank()) return null
        return MusicHallGuestIdentity(
            guestId = id,
            displayName = prefs.getString(KEY_NAME, "").orEmpty(),
            phoneMasked = prefs.getString(KEY_PHONE_MASKED, "").orEmpty(),
            guestToken = token
        )
    }

    fun save(context: Context, identity: MusicHallGuestIdentity) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TOKEN, identity.guestToken)
            .putString(KEY_ID, identity.guestId)
            .putString(KEY_NAME, identity.displayName)
            .putString(KEY_PHONE_MASKED, identity.phoneMasked)
            .apply()
    }
}

class HallApiException(
    val statusCode: Int,
    val endpointPath: String,
    message: String
) : IllegalStateException(message)

object MusicHallsApiClient {

    fun baseUrl(): String =
        (AdminAuthClient.baseUrlOrNull() ?: AdminAuthClient.DEFAULT_PRIMARY_BACKEND_URL)
            .trimEnd('/')

    private fun openConn(
        path: String,
        method: String,
        bearerToken: String = "",
        guestToken: String = ""
    ): HttpURLConnection {
        val conn = URL("${baseUrl()}$path").openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 12_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("Accept", "application/json")
        if (bearerToken.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer $bearerToken")
        if (guestToken.isNotBlank()) conn.setRequestProperty("X-MOK-Guest-Token", guestToken)
        if (method == "POST" || method == "PUT" || method == "PATCH") {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        return conn
    }

    private fun execJson(
        path: String,
        method: String,
        bearerToken: String = "",
        guestToken: String = "",
        body: JSONObject? = null
    ): JSONObject {
        val conn = openConn(path, method, bearerToken, guestToken)
        if (body != null) {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        val raw = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        if (code !in 200..299) {
            throw HallApiException(
                statusCode = code,
                endpointPath = path.substringBefore('?'),
                message = json.optString("message").ifBlank { "خطای سرور (کد $code)" }
            )
        }
        return json
    }

    suspend fun listHallsWithTheme(
        token: String = "",
        guestToken: String = "",
        isAdmin: Boolean = false,
        query: String = ""
    ): Result<MusicHallsListPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val path = if (isAdmin) "/api/admin/halls" else "/api/portal/halls"
            val q = if (query.isNotBlank()) "?q=${URLEncoder.encode(query, "UTF-8")}" else ""
            val json = execJson("$path$q", "GET", token, guestToken)
            val arr = json.optJSONArray("items") ?: JSONArray()
            val items = (0 until arr.length()).mapNotNull { parseHall(arr.optJSONObject(it)) }
            val theme = LiveHallsThemeConfig.fromJson(json.optJSONObject("theme"))
            LiveHallsThemeHolder.current = theme
            MusicHallsListPayload(
                items = items,
                liveCount = json.optInt("live_count", items.count { it.isActuallyLive }),
                theme = theme,
                serverNowEpochMs = json.optLong("server_now_epoch_ms", System.currentTimeMillis())
            )
        }
    }

    suspend fun listHalls(
        token: String = "",
        guestToken: String = "",
        isAdmin: Boolean = false,
        query: String = ""
    ): Result<List<MusicHall>> = listHallsWithTheme(token, guestToken, isAdmin, query).map { it.items }

    /**
     * Authoritative live-only broadcast feed logically separated from the full hall catalog.
     */
    suspend fun listLiveHalls(
        token: String = "",
        guestToken: String = ""
    ): Result<List<MusicHall>> = withContext(Dispatchers.IO) {
        runCatching {
            val json = execJson("/api/portal/halls/live", "GET", token, guestToken)
            val arr = json.optJSONArray("items") ?: JSONArray()
            (0 until arr.length()).mapNotNull { parseHall(arr.optJSONObject(it)) }
                .filter { it.isActuallyLive }
        }
    }

    suspend fun fetchTheme(): Result<LiveHallsThemeConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val json = execJson("/api/portal/halls/theme", "GET")
            val theme = LiveHallsThemeConfig.fromJson(json.optJSONObject("theme"))
            LiveHallsThemeHolder.current = theme
            theme
        }
    }

    /**
     * Fetches the authoritative theme via the admin-protected endpoint.
     * Succeeds only if the server verifies management permissions for the bearer token.
     */
    suspend fun fetchAdminTheme(token: String): Result<LiveHallsThemeConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val json = execJson("/api/admin/halls/theme", "GET", token)
            val theme = LiveHallsThemeConfig.fromJson(json.optJSONObject("theme"))
            LiveHallsThemeHolder.current = theme
            theme
        }
    }

    suspend fun deleteHall(token: String, hallId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val enc = URLEncoder.encode(hallId, "UTF-8")
            execJson("/api/admin/halls/$enc", "DELETE", token)
            Unit
        }
    }

    suspend fun saveTheme(
        token: String,
        theme: LiveHallsThemeConfig,
        hallId: String = "",
        mokSignatureEnabled: Boolean? = null,
        revert: Boolean = false,
        resetToGlobal: Boolean = false
    ): Result<LiveHallsThemeConfig> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    if (hallId.isNotBlank()) put("hall_id", hallId)
                    if (revert) {
                        put("revert", true)
                    } else if (resetToGlobal) {
                        put("reset_to_global", true)
                    } else {
                        put("preset_key", theme.presetKey)
                        if (mokSignatureEnabled != null) {
                            put("mok_signature_enabled", mokSignatureEnabled)
                        }
                        if (theme.presetKey.equals(LiveHallsThemeConfig.PRESET_CUSTOM, ignoreCase = true)) {
                            val c = theme.colors
                            put(
                                "custom_colors",
                                JSONObject().apply {
                                    put("background", c.background.toHexRgb())
                                    put("background_secondary", c.backgroundSecondary.toHexRgb())
                                    put("surface", c.surface.toHexRgb())
                                    put("card_background", c.cardBackground.toHexRgb())
                                    put("border", c.border.toHexRgb())
                                    put("primary_accent", c.primaryAccent.toHexRgb())
                                    put("secondary_accent", c.secondaryAccent.toHexRgb())
                                    put("glow_accent", c.glowAccent.toHexRgb())
                                    put("text_primary", c.textPrimary.toHexRgb())
                                    put("text_secondary", c.textSecondary.toHexRgb())
                                    put("button_background", c.buttonBackground.toHexRgb())
                                    put("button_text", c.buttonText.toHexRgb())
                                    put("inactive_ring", c.inactiveRing.toHexRgb())
                                    put("scheduled_dot", c.scheduledDot.toHexRgb())
                                }
                            )
                        }
                    }
                }
                val json = execJson("/api/admin/halls/theme", "POST", token, body = body)
                val saved = LiveHallsThemeConfig.fromJson(json.optJSONObject("theme"))
                if (hallId.isBlank()) {
                    LiveHallsThemeHolder.current = saved
                }
                saved
            }
        }

    suspend fun transitionLifecycle(
        token: String,
        hallId: String,
        action: String,
        reason: String = "",
        scheduledStartEpochMs: Long? = null,
        eventDate: String = "",
        startTime: String = "",
        endTime: String = ""
    ): Result<MusicHall> = withContext(Dispatchers.IO) {
        runCatching {
            val enc = URLEncoder.encode(hallId, "UTF-8")
            val body = JSONObject().apply {
                put("action", action)
                if (reason.isNotBlank()) put("reason", reason)
                if (scheduledStartEpochMs != null && scheduledStartEpochMs > 0L) {
                    put("scheduled_start_epoch_ms", scheduledStartEpochMs)
                }
                if (eventDate.isNotBlank()) put("event_date", eventDate)
                if (startTime.isNotBlank()) put("start_time", startTime)
                if (endTime.isNotBlank()) put("end_time", endTime)
            }
            val json = execJson("/api/admin/halls/$enc/lifecycle", "POST", token, body = body)
            val hallObj = json.optJSONObject("hall")
            if (hallObj != null) {
                parseHall(hallObj) ?: error("انتقال وضعیت تالار ناموفق بود.")
            } else {
                // START_NOW delegates to startHallLive and returns live payload; fetch fresh detail
                getHallDetail(hallId, token = token, trackView = false).getOrThrow().hall
            }
        }
    }

    suspend fun fetchLiveMonitoring(token: String, hallId: String): Result<HallLiveMonitoringInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val enc = URLEncoder.encode(hallId, "UTF-8")
                val json = execJson("/api/admin/halls/$enc/monitoring", "GET", token)
                val audits = (json.optJSONArray("recent_moderation_events") ?: JSONArray()).let { a ->
                    (0 until a.length()).mapNotNull { i ->
                        a.optJSONObject(i)?.let {
                            MusicHallAuditItem(
                                it.optString("id"),
                                it.optString("actor_display_name"),
                                it.optString("action"),
                                it.optString("summary"),
                                it.optString("created_at")
                            )
                        }
                    }
                }
                HallLiveMonitoringInfo(
                    hallId = json.optString("hall_id", hallId),
                    hallStatus = json.optString("hall_status", "INACTIVE"),
                    hasActiveLive = json.optBoolean("has_active_live", false),
                    activeLive = parseLive(json.optJSONObject("active_live")),
                    broadcasterConnected = json.optBoolean("broadcaster_connected", false),
                    viewerCount = json.optInt("viewer_count", 0),
                    activeSockets = json.optInt("active_sockets", 0),
                    liveKitConfigured = json.optBoolean("livekit_configured", false),
                    openReportsCount = json.optInt("open_reports_count", 0),
                    blockedUsersCount = json.optInt("blocked_users_count", 0),
                    recentModerationEvents = audits,
                    serverNowEpochMs = json.optLong("server_now_epoch_ms", System.currentTimeMillis())
                )
            }
        }

    suspend fun getHallDetail(
        hallId: String,
        token: String = "",
        guestToken: String = "",
        trackView: Boolean = true
    ): Result<MusicHallDetailPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val enc = URLEncoder.encode(hallId, "UTF-8")
            val json = execJson("/api/portal/halls/$enc?trackView=${if (trackView) 1 else 0}", "GET", token, guestToken)
            val hall = parseHall(json.optJSONObject("hall")) ?: error("اطلاعات تالار نامعتبر است.")
            val events = (json.optJSONArray("events") ?: JSONArray()).let { a -> (0 until a.length()).mapNotNull { parseEvent(a.optJSONObject(it)) } }
            val videos = (json.optJSONArray("videos") ?: JSONArray()).let { a -> (0 until a.length()).mapNotNull { parseVideo(a.optJSONObject(it)) } }
            val lives = (json.optJSONArray("livestreams") ?: JSONArray()).let { a -> (0 until a.length()).mapNotNull { parseLive(a.optJSONObject(it)) } }
            val schedules = (json.optJSONArray("schedules") ?: JSONArray()).let { a -> (0 until a.length()).mapNotNull { parseSchedule(a.optJSONObject(it)) } }
            MusicHallDetailPayload(
                hall = hall,
                events = events,
                videos = videos,
                livestreams = lives,
                schedules = schedules,
                canManage = json.optBoolean("can_manage", false),
                serverNowEpochMs = json.optLong("server_now_epoch_ms", System.currentTimeMillis())
            )
        }
    }

    suspend fun saveHall(token: String, hall: MusicHall): Result<MusicHall> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                if (hall.hallId.isNotBlank()) put("hall_id", hall.hallId)
                put("name", hall.name)
                put("intro_title", hall.introTitle)
                put("history", hall.history)
                put("activity_type", hall.activityType)
                put("event_type", hall.eventType)
                put("location", hall.location)
                put("address", hall.address)
                if (hall.latitude != null) put("latitude", hall.latitude)
                if (hall.longitude != null) put("longitude", hall.longitude)
                put("event_date", hall.eventDate)
                put("start_time", hall.startTime)
                put("end_time", hall.endTime)
                put("performer_name", hall.performerName)
                put("performer_image_url", hall.performerImageUrl)
                put(
                    "external_links",
                    JSONArray().apply {
                        hall.externalLinks.forEach { link ->
                            put(JSONObject().put("label", link.label).put("url", link.url))
                        }
                    }
                )
                if (hall.scheduledStartEpochMs > 0L) put("scheduled_start_epoch_ms", hall.scheduledStartEpochMs)
                put("phone", hall.phone)
                put("capacity", hall.capacity)
                put("music_genres", JSONArray(hall.musicGenres))
                put("full_description", hall.fullDescription)
                put("cover_image_url", hall.coverImageUrl)
                put("gallery_urls", JSONArray(hall.galleryUrls))
                put("status", hall.status)
                put("closed_message", hall.closedMessage)
                put("manager_name", hall.managerName)
                put("manager_phone", hall.managerPhone)
                put("manager_user_id", hall.managerUserId)
                put("organization_id", hall.organizationId)
            }
            val json = execJson("/api/admin/halls", "POST", token, body = body)
            parseHall(json.optJSONObject("hall")) ?: error("ذخیره تالار ناموفق بود.")
        }
    }

    suspend fun setHallStatus(token: String, hallId: String, status: String, closedMessage: String = ""): Result<MusicHall> =
        withContext(Dispatchers.IO) {
            runCatching {
                val enc = URLEncoder.encode(hallId, "UTF-8")
                val body = JSONObject().apply {
                    put("status", status)
                    put("closed_message", closedMessage)
                }
                val json = execJson("/api/admin/halls/$enc/status", "POST", token, body = body)
                parseHall(json.optJSONObject("hall")) ?: error("تغییر وضعیت ناموفق بود.")
            }
        }

    suspend fun saveEvent(token: String, hallId: String, event: MusicHallEvent): Result<MusicHallEvent> =
        withContext(Dispatchers.IO) {
            runCatching {
                val enc = URLEncoder.encode(hallId, "UTF-8")
                val body = JSONObject().apply {
                    if (event.eventId.isNotBlank()) put("event_id", event.eventId)
                    put("title", event.title)
                    put("description", event.description)
                    put("event_date", event.eventDate)
                    put("start_time", event.startTime)
                    put("end_time", event.endTime)
                    put("promo_image_url", event.promoImageUrl)
                    put("event_type", event.eventType)
                    put("status", event.status)
                    put("timezone", event.timezone)
                }
                val json = execJson("/api/admin/halls/$enc/events", "POST", token, body = body)
                parseEvent(json.optJSONObject("event")) ?: error("ثبت برنامه ناموفق بود.")
            }
        }

    suspend fun deleteEvent(token: String, hallId: String, eventId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                execJson("/api/admin/halls/${URLEncoder.encode(hallId, "UTF-8")}/events/${URLEncoder.encode(eventId, "UTF-8")}", "DELETE", token)
                Unit
            }
        }

    suspend fun publishVideo(token: String, hallId: String, video: MusicHallVideo): Result<MusicHallVideo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val enc = URLEncoder.encode(hallId, "UTF-8")
                val body = JSONObject().apply {
                    if (video.mediaId.isNotBlank()) put("media_id", video.mediaId)
                    put("title", video.title)
                    put("description", video.description)
                    put("video_url", video.videoUrl)
                    put("cover_url", video.coverUrl)
                    put("tags", JSONArray(video.tags))
                    put("status", video.status)
                }
                val json = execJson("/api/admin/halls/$enc/videos", "POST", token, body = body)
                parseVideo(json.optJSONObject("video")) ?: error("انتشار ویدیو ناموفق بود.")
            }
        }

    suspend fun trackVideoMetric(hallId: String, mediaId: String, metric: String) = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().put("metric", metric)
            execJson("/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/videos/${URLEncoder.encode(mediaId, "UTF-8")}/metric", "POST", body = body)
            Unit
        }
    }

    suspend fun registerGuest(firstName: String, lastName: String, phone: String): Result<MusicHallGuestIdentity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    put("first_name", firstName)
                    put("last_name", lastName)
                    put("phone", phone)
                    put("consent", true)
                }
                val json = execJson("/api/portal/halls/guest-identity", "POST", body = body)
                val g = json.optJSONObject("guest") ?: JSONObject()
                MusicHallGuestIdentity(
                    guestId = g.optString("guest_id"),
                    firstName = g.optString("first_name"),
                    lastName = g.optString("last_name"),
                    displayName = g.optString("display_name"),
                    phoneMasked = g.optString("phone_masked"),
                    guestToken = json.optString("guestToken")
                )
            }
        }

    suspend fun toggleLike(
        hallId: String,
        targetType: String,
        targetId: String,
        token: String = "",
        guestToken: String = ""
    ): Result<Pair<Boolean, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("target_type", targetType)
                put("target_id", targetId)
            }
            val json = execJson("/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/like", "POST", token, guestToken, body)
            json.optBoolean("liked", false) to json.optInt("likes_count", 0)
        }
    }

    suspend fun toggleFollow(hallId: String, token: String = "", guestToken: String = ""): Result<Pair<Boolean, Int>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = execJson("/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/follow", "POST", token, guestToken, JSONObject())
                json.optBoolean("following", false) to json.optInt("followers_count", 0)
            }
        }

    suspend fun setFollowNotifications(
        hallId: String,
        enabled: Boolean,
        token: String = "",
        guestToken: String = ""
    ): Result<Pair<Boolean, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().put("enabled", enabled)
            val json = execJson(
                "/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/follow/notifications",
                "POST",
                token,
                guestToken,
                body
            )
            json.optBoolean("following", false) to json.optBoolean("notifications_enabled", false)
        }
    }

    suspend fun listComments(
        hallId: String,
        targetType: String,
        targetId: String,
        token: String = "",
        guestToken: String = "",
        limit: Int = 100,
        offset: Int = 0
    ): Result<List<MusicHallComment>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = "?target_type=${URLEncoder.encode(targetType, "UTF-8")}&target_id=${URLEncoder.encode(targetId, "UTF-8")}&limit=$limit&offset=$offset"
            val json = execJson("/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/comments$q", "GET", token, guestToken)
            val arr = json.optJSONArray("comments") ?: JSONArray()
            (0 until arr.length()).mapNotNull { parseComment(arr.optJSONObject(it)) }
        }
    }

    suspend fun postComment(
        hallId: String,
        targetType: String,
        targetId: String,
        bodyText: String,
        parentCommentId: String = "",
        token: String = "",
        guestToken: String = ""
    ): Result<MusicHallComment> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("target_type", targetType)
                put("target_id", targetId)
                put("body", bodyText)
                if (parentCommentId.isNotBlank()) put("parent_comment_id", parentCommentId)
            }
            val json = execJson("/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/comments", "POST", token, guestToken, body)
            parseComment(json.optJSONObject("comment")) ?: error("ثبت دیدگاه ناموفق بود.")
        }
    }

    suspend fun deleteComment(token: String, hallId: String, commentId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                execJson("/api/admin/halls/${URLEncoder.encode(hallId, "UTF-8")}/comments/${URLEncoder.encode(commentId, "UTF-8")}", "DELETE", token)
                Unit
            }
        }

    suspend fun deleteOwnComment(
        hallId: String,
        commentId: String,
        token: String = "",
        guestToken: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            execJson("/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/comments/${URLEncoder.encode(commentId, "UTF-8")}", "DELETE", token, guestToken)
            Unit
        }
    }

    suspend fun reportComment(hallId: String, commentId: String, reason: String, token: String = "", guestToken: String = ""): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().put("reason", reason)
                execJson("/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/comments/${URLEncoder.encode(commentId, "UTF-8")}/report", "POST", token, guestToken, body)
                Unit
            }
        }

    suspend fun setBlock(token: String, hallId: String, actorKey: String = "", commentId: String = "", active: Boolean = true, reason: String = ""): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    if (actorKey.isNotBlank()) put("actor_key", actorKey)
                    if (commentId.isNotBlank()) put("comment_id", commentId)
                    put("active", active)
                    put("reason", reason)
                }
                execJson("/api/admin/halls/${URLEncoder.encode(hallId, "UTF-8")}/blocks", "POST", token, body = body)
                Unit
            }
        }

    suspend fun startLive(token: String, hallId: String, title: String, commentsEnabled: Boolean = true): Result<HallLiveJoinPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    put("title", title)
                    put("comments_enabled", commentsEnabled)
                }
                MokWebRtcDiagnostics.logBackend("api=startLive request hallId=$hallId commentsEnabled=$commentsEnabled")
                val json = execJson("/api/admin/halls/${URLEncoder.encode(hallId, "UTF-8")}/live/start", "POST", token, body = body)
                val live = parseLive(optSafeObject(json, "live")) ?: error("شروع لایو ناموفق بود.")
                val sfu = parseSfu(optSafeObject(json, "sfu"))
                MokWebRtcDiagnostics.logBackend(
                    "api=startLive result=ok hallId=$hallId liveId=${live.liveId} status=${live.status} " +
                        "room=${sfu.sfuRoomName.ifBlank { "<missing>" }} sfuMode=${sfu.sfuMode.ifBlank { "<missing>" }} " +
                        "url=${MokWebRtcDiagnostics.sanitizeEndpointHost(sfu.sfuUrl)} canPublish=${sfu.canPublish} " +
                        "canSubscribe=${sfu.canSubscribe} canPublishData=${sfu.canPublishData} " +
                        "sources=${sfu.canPublishSources} hasToken=${sfu.sfuToken.isNotBlank()}"
                )
                HallLiveJoinPayload(live, sfu, emptyList(), 0, false, System.currentTimeMillis())
            }.onFailure { err ->
                MokWebRtcDiagnostics.logBackendError("api=startLive result=fail hallId=$hallId", err)
            }
        }

    suspend fun controlLive(
        token: String,
        hallId: String,
        liveId: String,
        action: String,
        commentsEnabled: Boolean? = null,
        archiveAsVideo: Boolean = false,
        recordedVideoUrl: String = ""
    ): Result<MusicHallLiveSession> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("action", action)
                if (commentsEnabled != null) put("comments_enabled", commentsEnabled)
                if (archiveAsVideo) {
                    put("archive_as_video", true)
                    put("recorded_video_url", recordedVideoUrl)
                }
            }
            MokWebRtcDiagnostics.logBackend("api=controlLive request hallId=$hallId liveId=$liveId action=$action")
            val json = execJson("/api/admin/halls/${URLEncoder.encode(hallId, "UTF-8")}/live/${URLEncoder.encode(liveId, "UTF-8")}/control", "POST", token, body = body)
            val parsed = parseLive(optSafeObject(json, "live")) ?: error("به‌روزرسانی وضعیت لایو ناموفق بود.")
            MokWebRtcDiagnostics.logBackend("api=controlLive result=ok hallId=$hallId liveId=$liveId action=$action status=${parsed.status}")
            parsed
        }.onFailure { err ->
            MokWebRtcDiagnostics.logBackendError("api=controlLive result=fail hallId=$hallId liveId=$liveId action=$action", err)
        }
    }

    suspend fun joinLive(hallId: String, liveId: String, token: String = "", guestToken: String = ""): Result<HallLiveJoinPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                MokWebRtcDiagnostics.logBackend("api=joinLive request hallId=$hallId liveId=$liveId hasAuth=${token.isNotBlank()} hasGuest=${guestToken.isNotBlank()}")
                val json = execJson("/api/portal/halls/${URLEncoder.encode(hallId, "UTF-8")}/live/${URLEncoder.encode(liveId, "UTF-8")}/join", "POST", token, guestToken, JSONObject())
                val live = parseLive(optSafeObject(json, "live")) ?: error("لایو یافت نشد.")
                val directSfuObj = optSafeObject(json, "sfu")
                val dataObj = if (directSfuObj == null) optSafeObject(json, "data") else null
                val sfuObj = directSfuObj ?: optSafeObject(dataObj, "sfu")
                if (directSfuObj == null && sfuObj != null) {
                    MokWebRtcDiagnostics.logBackendWarn(
                        "api=joinLive used_nested_data_sfu hallId=$hallId liveId=$liveId"
                    )
                }
                if (sfuObj == null) {
                    val topKeys = json.keys().asSequence().toList().sorted().joinToString(",")
                    MokWebRtcDiagnostics.logBackendWarn(
                        "api=joinLive missing_sfu_object hallId=$hallId liveId=$liveId topKeys=[$topKeys]"
                    )
                }
                val sfu = parseSfu(sfuObj)
                if (!sfu.sfuMode.equals("LIVEKIT_SFU", ignoreCase = true) && sfuObj != null) {
                    val topKeys = json.keys().asSequence().toList().sorted().joinToString(",")
                    val sfuKeys = sfuObj.keys().asSequence().toList().sorted().joinToString(",")
                    MokWebRtcDiagnostics.logBackendWarn(
                        "api=joinLive unexpected_sfu_mode hallId=$hallId liveId=$liveId " +
                            "sfuMode=${sfu.sfuMode.ifBlank { "<missing>" }} topKeys=[$topKeys] sfuKeys=[$sfuKeys]"
                    )
                }
                MokWebRtcDiagnostics.logBackend(
                    "api=joinLive result=ok hallId=$hallId liveId=$liveId status=${live.status} " +
                        "room=${sfu.sfuRoomName.ifBlank { "<missing>" }} sfuMode=${sfu.sfuMode.ifBlank { "<missing>" }} " +
                        "url=${MokWebRtcDiagnostics.sanitizeEndpointHost(sfu.sfuUrl)} canPublish=${sfu.canPublish} " +
                        "canSubscribe=${sfu.canSubscribe} canPublishData=${sfu.canPublishData} " +
                        "sources=${sfu.canPublishSources} signalingPath=${sfu.signalingPath} " +
                        "hasToken=${sfu.sfuToken.isNotBlank()} iceSource=${sfu.iceConfigSource} " +
                        "icePolicy=${sfu.iceTransportPolicy} turnConfigured=${sfu.turnConfigured} iceCount=${sfu.iceServers.size}"
                )
                val commentsArr = optSafeArray(json, "comments")
                val comments = if (commentsArr != null) {
                    (0 until commentsArr.length()).mapNotNull { parseComment(commentsArr.opt(it) as? JSONObject) }
                } else {
                    emptyList()
                }
                HallLiveJoinPayload(
                    live = live,
                    sfu = sfu,
                    comments = comments,
                    likesCount = optSafeInt(json, "likes_count", live.likesCount),
                    isLiked = optSafeBoolean(json, "is_liked", false),
                    serverNowEpochMs = optSafeLong(json, "server_now_epoch_ms", System.currentTimeMillis()),
                    hall = parseHall(optSafeObject(json, "hall"))
                )
            }
        }

    suspend fun saveSchedule(token: String, hallId: String, schedule: MusicHallSchedule): Result<MusicHallSchedule> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    if (schedule.scheduleId.isNotBlank()) put("schedule_id", schedule.scheduleId)
                    put("open_date", schedule.openDate)
                    put("open_time", schedule.openTime)
                    put("timezone", schedule.timezone)
                    put("pre_open_message", schedule.preOpenMessage)
                    put("destination_type", schedule.destinationType)
                    put("destination_id", schedule.destinationId)
                    if (schedule.opensAtIso.isNotBlank()) put("opens_at_iso", schedule.opensAtIso)
                }
                val json = execJson("/api/admin/halls/${URLEncoder.encode(hallId, "UTF-8")}/schedule", "POST", token, body = body)
                parseSchedule(json.optJSONObject("schedule")) ?: error("ذخیره زمان‌بندی ناموفق بود.")
            }
        }

    suspend fun fetchAnalytics(token: String, hallId: String): Result<MusicHallAnalytics> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = execJson("/api/admin/halls/${URLEncoder.encode(hallId, "UTF-8")}/analytics", "GET", token)
                val st = json.optJSONObject("stats") ?: JSONObject()
                val reports = (json.optJSONArray("reports") ?: JSONArray()).let { a ->
                    (0 until a.length()).mapNotNull { i ->
                        a.optJSONObject(i)?.let {
                            MusicHallReportItem(it.optString("id"), it.optString("comment_id"), it.optString("comment_excerpt"), it.optString("author_name"), it.optString("reason"), it.optString("status"), it.optString("created_at"))
                        }
                    }
                }
                val blocks = (json.optJSONArray("blocks") ?: JSONArray()).let { a ->
                    (0 until a.length()).mapNotNull { i ->
                        a.optJSONObject(i)?.let {
                            MusicHallBlockItem(it.optString("id"), it.optString("actor_key"), it.optString("display_name"), it.optString("reason"), it.optBoolean("active", true), it.optString("created_at"))
                        }
                    }
                }
                val audits = (json.optJSONArray("audit_logs") ?: JSONArray()).let { a ->
                    (0 until a.length()).mapNotNull { i ->
                        a.optJSONObject(i)?.let {
                            MusicHallAuditItem(it.optString("id"), it.optString("actor_display_name"), it.optString("action"), it.optString("summary"), it.optString("created_at"))
                        }
                    }
                }
                val cmts = (json.optJSONArray("comments") ?: JSONArray()).let { a -> (0 until a.length()).mapNotNull { parseComment(a.optJSONObject(it)) } }
                MusicHallAnalytics(
                    hallViews = st.optLong("hall_views", 0L),
                    followersCount = st.optInt("followers_count", 0),
                    videosCount = st.optInt("videos_count", 0),
                    livesCount = st.optInt("lives_count", 0),
                    commentsCount = st.optInt("comments_count", 0),
                    likesCount = st.optInt("likes_count", 0),
                    sharesCount = st.optLong("shares_count", 0L),
                    peakLiveViewers = st.optInt("peak_live_viewers", 0),
                    openReportsCount = st.optInt("open_reports_count", 0),
                    blockedUsersCount = st.optInt("blocked_users_count", 0),
                    reports = reports,
                    blocks = blocks,
                    auditLogs = audits,
                    recentComments = cmts
                )
            }
        }

    private fun parseStringList(arr: JSONArray?): List<String> =
        if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }

    private fun parseSchedule(o: JSONObject?): MusicHallSchedule? {
        if (o == null) return null
        return MusicHallSchedule(
            scheduleId = o.optString("schedule_id"),
            hallId = o.optString("hall_id"),
            eventId = o.optString("event_id"),
            openDate = o.optString("open_date"),
            openTime = o.optString("open_time"),
            timezone = o.optString("timezone", "Asia/Tehran"),
            opensAtEpochMs = o.optLong("opens_at_epoch_ms", 0L),
            opensAtIso = o.optString("opens_at_iso"),
            preOpenMessage = o.optString("pre_open_message"),
            destinationType = o.optString("destination_type", "MUSIC_PAGE"),
            destinationId = o.optString("destination_id"),
            status = o.optString("status", "SCHEDULED"),
            remainingMs = o.optLong("remaining_ms", 0L),
            isUnlocked = o.optBoolean("is_unlocked", false),
            serverNowEpochMs = o.optLong("server_now_epoch_ms", 0L)
        )
    }

    private fun parseHall(o: JSONObject?): MusicHall? {
        if (o == null) return null
        val id = o.optString("hall_id").ifBlank { return null }
        val activeLiveObj = o.optJSONObject("active_live")
        return MusicHall(
            hallId = id,
            moduleId = o.optString("module_id", "mok"),
            sectionId = o.optString("section_id", "halls"),
            name = o.optString("name"),
            introTitle = o.optString("intro_title"),
            history = o.optString("history"),
            activityType = o.optString("activity_type", "اجرای زنده موسیقی"),
            eventType = o.optString("event_type"),
            location = o.optString("location"),
            address = o.optString("address"),
            latitude = if (o.has("latitude") && !o.isNull("latitude")) o.optDouble("latitude") else null,
            longitude = if (o.has("longitude") && !o.isNull("longitude")) o.optDouble("longitude") else null,
            eventDate = o.optString("event_date"),
            startTime = o.optString("start_time"),
            endTime = o.optString("end_time"),
            performerName = o.optString("performer_name"),
            performerImageUrl = o.optString("performer_image_url"),
            externalLinks = (o.optJSONArray("external_links") ?: JSONArray()).let { a ->
                (0 until a.length()).mapNotNull { i ->
                    a.optJSONObject(i)?.let {
                        val u = it.optString("url")
                        if (u.isBlank()) null else HallExternalLink(it.optString("label", "لینک"), u)
                    }
                }
            },
            scheduledStartEpochMs = o.optLong("scheduled_start_epoch_ms", 0L),
            remainingMs = o.optLong("remaining_ms", 0L),
            phone = o.optString("phone"),
            capacity = o.optInt("capacity", 0),
            musicGenres = parseStringList(o.optJSONArray("music_genres")),
            fullDescription = o.optString("full_description"),
            coverImageUrl = o.optString("cover_image_url"),
            galleryUrls = parseStringList(o.optJSONArray("gallery_urls")),
            status = o.optString("status", "INACTIVE"),
            closedMessage = o.optString("closed_message"),
            managerName = o.optString("manager_name"),
            managerPhone = o.optString("manager_phone"),
            managerUserId = o.optString("manager_user_id"),
            organizationId = o.optString("organization_id"),
            viewsCount = o.optLong("views_count", 0L),
            followersCount = o.optInt("followers_count", 0),
            isFollowing = o.optBoolean("is_following", false),
            notificationsEnabled = o.optBoolean("notifications_enabled", false),
            eventsCount = o.optInt("events_count", 0),
            videosCount = o.optInt("videos_count", 0),
            livesCount = o.optInt("lives_count", 0),
            createdAt = o.optString("created_at"),
            hasCustomTheme = o.optBoolean("has_custom_theme", false),
            mokSignatureEnabled = o.optBoolean("mok_signature_enabled", true),
            theme = o.optJSONObject("theme")?.let { LiveHallsThemeConfig.fromJson(it) },
            hasActiveLive = o.optBoolean("has_active_live", false),
            activeLive = activeLiveObj?.let {
                MusicHallLiveSummary(
                    liveId = it.optString("live_id"),
                    title = it.optString("title"),
                    status = it.optString("status", "LIVE"),
                    viewerCount = it.optInt("viewer_count", 0),
                    likesCount = it.optInt("likes_count", 0),
                    startedAt = it.optString("started_at")
                )
            },
            activeSchedule = parseSchedule(o.optJSONObject("active_schedule")),
            serverNowEpochMs = o.optLong("server_now_epoch_ms", System.currentTimeMillis())
        )
    }

    private fun parseEvent(o: JSONObject?): MusicHallEvent? {
        if (o == null) return null
        val id = o.optString("event_id").ifBlank { return null }
        return MusicHallEvent(
            eventId = id,
            hallId = o.optString("hall_id"),
            title = o.optString("title"),
            description = o.optString("description"),
            eventDate = o.optString("event_date"),
            startTime = o.optString("start_time"),
            endTime = o.optString("end_time"),
            promoImageUrl = o.optString("promo_image_url"),
            eventType = o.optString("event_type", "اجرای زنده"),
            status = o.optString("status", "UPCOMING"),
            timezone = o.optString("timezone", "Asia/Tehran"),
            opensAtEpochMs = o.optLong("opens_at_epoch_ms", 0L),
            opensAtIso = o.optString("opens_at_iso")
        )
    }

    private fun parseVideo(o: JSONObject?): MusicHallVideo? {
        if (o == null) return null
        val id = o.optString("media_id").ifBlank { return null }
        return MusicHallVideo(
            mediaId = id,
            catalogMediaId = o.optString("catalog_media_id"),
            hallId = o.optString("hall_id"),
            title = o.optString("title"),
            description = o.optString("description"),
            videoUrl = o.optString("video_url"),
            coverUrl = o.optString("cover_url"),
            tags = parseStringList(o.optJSONArray("tags")),
            status = o.optString("status", "PUBLISHED"),
            viewsCount = o.optLong("views_count", 0L),
            sharesCount = o.optLong("shares_count", 0L),
            likesCount = o.optInt("likes_count", 0),
            commentsCount = o.optInt("comments_count", 0),
            isLiked = o.optBoolean("is_liked", false),
            shareUrl = o.optString("share_url"),
            publishedAt = o.optString("published_at")
        )
    }

    private fun optSafeObject(o: JSONObject?, key: String): JSONObject? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        return o.opt(key) as? JSONObject
    }

    private fun optSafeArray(o: JSONObject?, key: String): JSONArray? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        return o.opt(key) as? JSONArray
    }

    private fun optSafeString(o: JSONObject?, key: String, default: String = ""): String {
        if (o == null || !o.has(key) || o.isNull(key)) return default
        val raw = o.opt(key) ?: return default
        if (raw === JSONObject.NULL) return default
        val parsed = when (raw) {
            is String -> raw.trim()
            is JSONObject, is JSONArray -> {
                MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_unexpected_type key=$key type=${raw.javaClass.simpleName} expected=String")
                return default
            }
            else -> raw.toString().trim()
        }
        return if (parsed.equals("null", ignoreCase = true)) default else parsed
    }

    private fun optSafeBoolean(o: JSONObject?, key: String, default: Boolean): Boolean {
        if (o == null || !o.has(key) || o.isNull(key)) return default
        val raw = o.opt(key) ?: return default
        if (raw === JSONObject.NULL) return default
        return when (raw) {
            is Boolean -> raw
            is String -> when (raw.trim().lowercase()) {
                "true", "1" -> true
                "false", "0" -> false
                else -> {
                    MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_unexpected_bool key=$key value_type=String")
                    default
                }
            }
            is Number -> {
                val n = raw.toInt()
                when (n) {
                    1 -> true
                    0 -> false
                    else -> {
                        MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_unexpected_bool key=$key value_type=Number")
                        default
                    }
                }
            }
            else -> {
                MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_unexpected_type key=$key type=${raw.javaClass.simpleName} expected=Boolean")
                default
            }
        }
    }

    private fun optSafeInt(o: JSONObject?, key: String, default: Int = 0): Int {
        if (o == null || !o.has(key) || o.isNull(key)) return default
        val raw = o.opt(key) ?: return default
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull() ?: default
            else -> default
        }
    }

    private fun optSafeLong(o: JSONObject?, key: String, default: Long = 0L): Long {
        if (o == null || !o.has(key) || o.isNull(key)) return default
        val raw = o.opt(key) ?: return default
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull() ?: default
            else -> default
        }
    }

    private fun optSafeStringList(o: JSONObject?, key: String): Pair<List<String>, Boolean> {
        if (o == null || !o.has(key) || o.isNull(key)) return emptyList<String>() to false
        val raw = o.opt(key) ?: return emptyList<String>() to false
        if (raw !is JSONArray) {
            MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_unexpected_type key=$key type=${raw.javaClass.simpleName} expected=JSONArray")
            return emptyList<String>() to true
        }
        val list = buildList {
            for (i in 0 until raw.length()) {
                val item = raw.opt(i)
                if (item is String) {
                    val trimmed = item.trim()
                    if (trimmed.isNotEmpty() && !trimmed.equals("null", ignoreCase = true)) {
                        add(trimmed)
                    }
                }
            }
        }
        return list to true
    }

    internal fun parseLive(o: JSONObject?): MusicHallLiveSession? {
        if (o == null) return null
        val id = optSafeString(o, "live_id")
        if (id.isBlank()) return null
        return MusicHallLiveSession(
            liveId = id,
            hallId = optSafeString(o, "hall_id"),
            sfuRoomName = optSafeString(o, "sfu_room_name"),
            title = optSafeString(o, "title"),
            status = optSafeString(o, "status", "LIVE").ifBlank { "LIVE" },
            hostDisplayName = optSafeString(o, "host_display_name"),
            commentsEnabled = optSafeBoolean(o, "comments_enabled", true),
            qualityProfile = optSafeString(o, "quality_profile", "AUTO_720P").ifBlank { "AUTO_720P" },
            viewerCount = optSafeInt(o, "viewer_count", 0).coerceAtLeast(0),
            peakViewerCount = optSafeInt(o, "peak_viewer_count", 0).coerceAtLeast(0),
            likesCount = optSafeInt(o, "likes_count", 0).coerceAtLeast(0),
            archivedMediaId = optSafeString(o, "archived_media_id"),
            startedAt = optSafeString(o, "started_at"),
            endedAt = optSafeString(o, "ended_at")
        )
    }

    internal fun parseSfu(o: JSONObject?): MusicHallSfuInfo {
        if (o == null) {
            MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_warning reason=null_sfu_object")
            return MusicHallSfuInfo()
        }
        val iceArrRaw = if (o.has("iceServers") && !o.isNull("iceServers")) o.opt("iceServers") else null
        if (iceArrRaw != null && iceArrRaw !is JSONArray) {
            MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_unexpected_type key=iceServers type=${iceArrRaw.javaClass.simpleName} expected=JSONArray")
        }
        val iceArr = iceArrRaw as? JSONArray
        val iceServers = buildList {
            if (iceArr != null) {
                for (i in 0 until iceArr.length()) {
                    val srv = iceArr.opt(i) as? JSONObject ?: continue
                    val rawUrls = if (srv.has("urls") && !srv.isNull("urls")) srv.opt("urls") else null
                    val urls = when (rawUrls) {
                        is JSONArray -> buildList {
                            for (idx in 0 until rawUrls.length()) {
                                val u = rawUrls.opt(idx)
                                if (u is String) {
                                    val clean = u.trim()
                                    if (clean.isNotEmpty() && !clean.equals("null", ignoreCase = true)) {
                                        add(clean)
                                    }
                                }
                            }
                        }
                        is String -> rawUrls.trim()
                            .takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) && !it.startsWith("[") }
                            ?.let { listOf(it) }
                            .orEmpty()
                        else -> optSafeString(srv, "url")
                            .takeIf { it.isNotBlank() }
                            ?.let { listOf(it) }
                            .orEmpty()
                    }
                    if (urls.isNotEmpty()) {
                        add(
                            com.example.data.model.LiveRoomIceServer(
                                urls = urls,
                                username = optSafeString(srv, "username"),
                                credential = optSafeString(srv, "credential")
                            )
                        )
                    }
                }
            }
        }
        val iceUrls = iceServers.flatMap { it.urls }.ifEmpty {
            listOf("stun:stun.l.google.com:19302")
        }
        val sfuMode = optSafeString(o, "sfuMode", "")
        val sfuUrl = optSafeString(o, "sfuUrl", "")
        val sfuRoomName = optSafeString(o, "sfuRoomName", "")
        val sfuToken = optSafeString(o, "sfuToken", "")
        val canPublish = optSafeBoolean(o, "canPublish", false)
        val canSubscribe = optSafeBoolean(o, "canSubscribe", true)
        val canPublishData = optSafeBoolean(o, "canPublishData", true)
        val (canPublishSources, canPublishSourcesPresent) = optSafeStringList(o, "canPublishSources")
        val rawSignalingPath = optSafeString(o, "signalingPath", "/ws/hall-live")
            .ifBlank { "/ws/hall-live" }
        val signalingPath = if (rawSignalingPath.startsWith("/")) rawSignalingPath else "/$rawSignalingPath"
        val iceTransportPolicy = optSafeString(o, "iceTransportPolicy", "all")
            .ifBlank { "all" }
            .lowercase()
        val iceConfigSource = optSafeString(o, "iceConfigSource", "")
        val turnConfigured = optSafeBoolean(o, "turnConfigured", false)
        val turnExpiresAt = optSafeLong(o, "turnExpiresAt", 0L).coerceAtLeast(0L)

        if (!sfuMode.equals("LIVEKIT_SFU", ignoreCase = true)) {
            MokWebRtcDiagnostics.logLiveKitWarn(
                "sfu_parse_warning reason=non_livekit_mode sfuMode=${sfuMode.ifBlank { "<missing>" }}"
            )
        }
        if (sfuUrl.isBlank()) {
            MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_warning reason=missing_sfuUrl")
        } else if (!sfuUrl.startsWith("ws://", ignoreCase = true) && !sfuUrl.startsWith("wss://", ignoreCase = true)) {
            MokWebRtcDiagnostics.logLiveKitWarn(
                "sfu_parse_warning reason=invalid_sfuUrl_scheme url=${MokWebRtcDiagnostics.sanitizeEndpointHost(sfuUrl)}"
            )
        }
        if (sfuToken.isBlank()) {
            MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_warning reason=missing_sfuToken")
        }
        if (sfuRoomName.isBlank()) {
            MokWebRtcDiagnostics.logLiveKitWarn("sfu_parse_warning reason=missing_sfuRoomName")
        }

        return MusicHallSfuInfo(
            sfuMode = sfuMode,
            sfuUrl = sfuUrl,
            sfuRoomName = sfuRoomName,
            sfuToken = sfuToken,
            canPublish = canPublish,
            canSubscribe = canSubscribe,
            canPublishData = canPublishData,
            canPublishSources = canPublishSources,
            signalingPath = signalingPath,
            iceUrls = iceUrls,
            iceServers = iceServers,
            iceTransportPolicy = iceTransportPolicy,
            iceConfigSource = iceConfigSource,
            turnConfigured = turnConfigured,
            turnExpiresAt = turnExpiresAt,
            canPublishSourcesPresent = canPublishSourcesPresent
        )
    }

    private fun parseComment(o: JSONObject?): MusicHallComment? {
        if (o == null) return null
        val id = o.optString("comment_id").ifBlank { return null }
        return MusicHallComment(
            commentId = id,
            hallId = o.optString("hall_id"),
            targetType = o.optString("target_type", "VIDEO"),
            targetId = o.optString("target_id"),
            parentCommentId = o.optString("parent_comment_id"),
            replyToName = o.optString("reply_to_name"),
            authorName = o.optString("author_name", "کاربر"),
            authorAvatarUrl = o.optString("author_avatar_url"),
            isRegisteredUser = o.optBoolean("is_registered_user", false),
            isVerified = o.optBoolean("is_verified", false),
            isAdminReply = o.optBoolean("is_admin_reply", false),
            isOwnComment = o.optBoolean("is_own_comment", false),
            body = o.optString("body"),
            likesCount = o.optInt("likes_count", 0),
            isLiked = o.optBoolean("is_liked", false),
            replyCount = o.optInt("reply_count", 0),
            createdAt = o.optString("created_at"),
            createdAtEpochMs = o.optLong("created_at_epoch_ms", 0L)
        )
    }
}
