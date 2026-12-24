package com.example.auth

import com.example.data.model.CreateLiveRoomDraft
import com.example.data.model.LiveNetworkQuality
import com.example.data.model.LiveRoomIceServer
import com.example.data.model.LiveRoomItem
import com.example.data.model.LiveRoomJoinPayload
import com.example.data.model.LiveRoomParticipant
import com.example.data.model.LiveRoomSfuCredentials
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveVideoApiException
import com.example.data.model.LiveVideoQualityPreset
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

/**
 * REST client for `/api/live-rooms` re-using [AdminAuthClient] base URL and Bearer token.
 * Propagates exact backend error codes (`FORBIDDEN`, `SECTION_FORBIDDEN`, `CAMERA_NOT_ALLOWED`,
 * `ROOM_FULL_PUBLISHERS`, `INVALID_MEDIA_STATE`) without swallowing failures.
 */
object LiveVideoApiClient {

    fun baseUrl(): String =
        (AdminAuthClient.baseUrlOrNull() ?: AdminAuthClient.DEFAULT_PRIMARY_BACKEND_URL)
            .trimEnd('/')

    private fun openConn(path: String, method: String, bearerToken: String): HttpURLConnection {
        val conn = URL("${baseUrl()}$path").openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 12_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("Accept", "application/json")
        if (bearerToken.isNotBlank()) {
            conn.setRequestProperty("Authorization", "Bearer $bearerToken")
        }
        if (method == "POST" || method == "PUT" || method == "PATCH") {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        return conn
    }

    private fun executeJson(
        path: String,
        method: String,
        bearerToken: String,
        body: JSONObject? = null
    ): Result<JSONObject> = runCatching {
        val conn = openConn(path, method, bearerToken)
        try {
            if (body != null && conn.doOutput) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
            val json = if (raw.isNotBlank()) runCatching { JSONObject(raw) }.getOrElse { JSONObject() } else JSONObject()
            if (code !in 200..299) {
                val errCode = json.optString("error").ifBlank { "HTTP_$code" }
                val errMsg = json.optString("message").ifBlank { "خطای ارتباط با سرور (کد $code)" }
                throw LiveVideoApiException(statusCode = code, errorCode = errCode, message = errMsg)
            }
            json
        } finally {
            conn.disconnect()
        }
    }

    suspend fun listRooms(
        bearerToken: String = "",
        hallId: String = "",
        roomType: String = "",
        includeEnded: Boolean = false
    ): Result<List<LiveRoomItem>> = withContext(Dispatchers.IO) {
        val params = buildList {
            if (hallId.isNotBlank()) add("hallId=${URLEncoder.encode(hallId, "UTF-8")}")
            if (roomType.isNotBlank()) add("roomType=${URLEncoder.encode(roomType, "UTF-8")}")
            if (includeEnded) add("includeEnded=true")
        }.joinToString("&")
        val path = if (params.isNotBlank()) "/api/live-rooms?$params" else "/api/live-rooms"
        executeJson(path, "GET", bearerToken).map { json ->
            val arr = json.optJSONArray("rooms") ?: JSONArray()
            List(arr.length()) { i -> parseRoom(arr.optJSONObject(i) ?: JSONObject()) }
        }
    }

    suspend fun createRoom(
        bearerToken: String,
        draft: CreateLiveRoomDraft
    ): Result<LiveRoomItem> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("title", draft.title.trim())
            put("description", draft.description.trim())
            put("roomType", draft.roomType.key)
            put("hallId", draft.hallId.trim())
            put("sectionType", draft.sectionType.trim())
            put("sectionId", draft.sectionId.ifBlank { draft.hallId }.trim())
            put("sectionTitle", draft.sectionTitle.trim())
            put("accessLevel", draft.accessLevel)
            put("allowCamera", draft.roomType == LiveRoomType.VIDEO && draft.allowCamera)
            put("allowScreenShare", draft.roomType == LiveRoomType.VIDEO && draft.allowScreenShare)
            put("maxVideoPublishers", draft.maxVideoPublishers)
            put("videoQualityPreset", draft.videoQualityPreset.key)
            put("capacity", draft.capacity)
            if (draft.scheduledStartAt.isNotBlank()) put("scheduledStartAt", draft.scheduledStartAt.trim())
        }
        executeJson("/api/live-rooms", "POST", bearerToken, body)
            .map { parseRoom(it.optJSONObject("room") ?: JSONObject()) }
    }

    suspend fun getRoomDetail(
        bearerToken: String,
        roomId: String
    ): Result<Pair<LiveRoomItem, Boolean>> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(roomId, "UTF-8")
        executeJson("/api/live-rooms/$enc", "GET", bearerToken).map { json ->
            parseRoom(json.optJSONObject("room") ?: JSONObject()) to json.optBoolean("canManage", false)
        }
    }

    suspend fun joinRoom(
        bearerToken: String,
        roomId: String
    ): Result<LiveRoomJoinPayload> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(roomId, "UTF-8")
        executeJson("/api/live-rooms/$enc/join", "POST", bearerToken, JSONObject()).map { json ->
            LiveRoomJoinPayload(
                room = parseRoom(json.optJSONObject("room") ?: JSONObject()),
                participant = parseParticipant(json.optJSONObject("participant") ?: JSONObject()),
                canManage = json.optBoolean("canManage", false),
                sfu = parseSfu(json.optJSONObject("sfu") ?: JSONObject())
            )
        }
    }

    suspend fun leaveRoom(
        bearerToken: String,
        roomId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(roomId, "UTF-8")
        executeJson("/api/live-rooms/$enc/leave", "POST", bearerToken, JSONObject()).map { Unit }
    }

    suspend fun updateMediaState(
        bearerToken: String,
        roomId: String,
        micOn: Boolean? = null,
        cameraOn: Boolean? = null,
        screenShareOn: Boolean? = null,
        isSpeaking: Boolean? = null,
        networkQuality: LiveNetworkQuality? = null
    ): Result<Pair<LiveRoomParticipant, LiveRoomItem>> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(roomId, "UTF-8")
        val body = JSONObject().apply {
            micOn?.let { put("micOn", it) }
            cameraOn?.let { put("cameraOn", it) }
            screenShareOn?.let { put("screenShareOn", it) }
            isSpeaking?.let { put("isSpeaking", it) }
            networkQuality?.let { put("networkQuality", it.key) }
        }
        executeJson("/api/live-rooms/$enc/media-state", "POST", bearerToken, body).map { json ->
            parseParticipant(json.optJSONObject("participant") ?: JSONObject()) to
                parseRoom(json.optJSONObject("room") ?: JSONObject())
        }
    }

    suspend fun requestSpeak(
        bearerToken: String,
        roomId: String,
        raised: Boolean
    ): Result<Pair<LiveRoomParticipant, LiveRoomItem>> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(roomId, "UTF-8")
        val body = JSONObject().apply { put("raised", raised) }
        executeJson("/api/live-rooms/$enc/speak-request", "POST", bearerToken, body).map { json ->
            parseParticipant(json.optJSONObject("participant") ?: JSONObject()) to
                parseRoom(json.optJSONObject("room") ?: JSONObject())
        }
    }

    suspend fun moderateParticipant(
        bearerToken: String,
        roomId: String,
        targetUserId: String,
        action: String
    ): Result<LiveRoomItem> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(roomId, "UTF-8")
        val body = JSONObject().apply {
            put("targetUserId", targetUserId)
            put("action", action)
        }
        executeJson("/api/live-rooms/$enc/moderate", "POST", bearerToken, body)
            .map { parseRoom(it.optJSONObject("room") ?: JSONObject()) }
    }

    suspend fun endRoom(
        bearerToken: String,
        roomId: String
    ): Result<LiveRoomItem> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(roomId, "UTF-8")
        executeJson("/api/live-rooms/$enc/end", "POST", bearerToken, JSONObject())
            .map { parseRoom(it.optJSONObject("room") ?: JSONObject()) }
    }

    internal fun parseParticipant(j: JSONObject): LiveRoomParticipant = LiveRoomParticipant(
        id = j.optString("id"),
        roomId = j.optString("roomId"),
        userId = j.optString("userId"),
        displayName = j.optString("displayName"),
        userRole = j.optString("userRole", "USER"),
        roomRole = j.optString("roomRole", "VIEWER"),
        canPublish = j.optBoolean("canPublish", false),
        canScreenShare = j.optBoolean("canScreenShare", false),
        isMicOn = j.optBoolean("isMicOn", false),
        isCameraOn = j.optBoolean("isCameraOn", false),
        isScreenSharing = j.optBoolean("isScreenSharing", false),
        isServerMuted = j.optBoolean("isServerMuted", false),
        isCameraServerDisabled = j.optBoolean("isCameraServerDisabled", false),
        isSpeaking = j.optBoolean("isSpeaking", false),
        handRaised = j.optBoolean("handRaised", false),
        handRaisedAt = j.optString("handRaisedAt"),
        networkQuality = LiveNetworkQuality.fromKey(j.optString("networkQuality", "GOOD")),
        connectionState = j.optString("connectionState", "CONNECTED"),
        joinedAt = j.optString("joinedAt")
    )

    internal fun parseRoom(j: JSONObject): LiveRoomItem {
        val pArr = j.optJSONArray("participants") ?: JSONArray()
        val participants = List(pArr.length()) { i -> parseParticipant(pArr.optJSONObject(i) ?: JSONObject()) }
        return LiveRoomItem(
            id = j.optString("id"),
            title = j.optString("title"),
            description = j.optString("description"),
            roomType = LiveRoomType.fromKey(j.optString("roomType", "VIDEO")),
            hallId = j.optString("hallId"),
            sectionType = j.optString("sectionType", "HALL"),
            sectionId = j.optString("sectionId"),
            sectionTitle = j.optString("sectionTitle"),
            accessLevel = j.optString("accessLevel", "PUBLIC"),
            allowCamera = j.optBoolean("allowCamera", true),
            allowScreenShare = j.optBoolean("allowScreenShare", false),
            maxVideoPublishers = j.optInt("maxVideoPublishers", 6),
            videoQualityPreset = LiveVideoQualityPreset.fromKey(j.optString("videoQualityPreset", "720p30")),
            capacity = j.optInt("capacity", 200),
            status = j.optString("status", "ACTIVE"),
            ownerUserId = j.optString("ownerUserId"),
            ownerName = j.optString("ownerName"),
            sfuRoomName = j.optString("sfuRoomName"),
            scheduledStartAt = j.optString("scheduledStartAt"),
            startedAt = j.optString("startedAt"),
            endedAt = j.optString("endedAt"),
            createdAt = j.optString("createdAt"),
            participantsCount = j.optInt("participantsCount", participants.size),
            publishersCount = j.optInt("publishersCount", participants.count { it.canPublish }),
            speakQueueCount = j.optInt("speakQueueCount", participants.count { it.handRaised && !it.canPublish }),
            participants = participants
        )
    }

    internal fun parseSfu(j: JSONObject): LiveRoomSfuCredentials {
        val srcArr = j.optJSONArray("canPublishSources") ?: JSONArray()
        val sources = List(srcArr.length()) { i -> srcArr.optString(i) }.filter { it.isNotBlank() }
        val iceArr = j.optJSONArray("iceServers") ?: JSONArray()
        val iceServers = List(iceArr.length()) { i ->
            val obj = iceArr.optJSONObject(i) ?: JSONObject()
            val urlsList = when (val u = obj.opt("urls")) {
                is JSONArray -> List(u.length()) { idx -> u.optString(idx) }.filter { it.isNotBlank() }
                is String -> listOf(u).filter { it.isNotBlank() }
                else -> emptyList()
            }
            LiveRoomIceServer(
                urls = urlsList,
                username = obj.optString("username"),
                credential = obj.optString("credential")
            )
        }.filter { it.urls.isNotEmpty() }
        return LiveRoomSfuCredentials(
            sfuMode = j.optString("sfuMode"),
            sfuUrl = j.optString("sfuUrl"),
            sfuRoomName = j.optString("sfuRoomName"),
            sfuToken = j.optString("sfuToken"),
            canPublish = j.optBoolean("canPublish", false),
            canSubscribe = j.optBoolean("canSubscribe", true),
            canPublishData = j.optBoolean("canPublishData", true),
            canPublishSources = sources,
            signalingPath = j.optString("signalingPath", "/ws/live-rooms"),
            videoQualityPreset = LiveVideoQualityPreset.fromKey(j.optString("videoQualityPreset", "720p30")),
            iceServers = iceServers,
            iceTransportPolicy = j.optString("iceTransportPolicy", "all").ifBlank { "all" },
            iceConfigSource = j.optString("iceConfigSource"),
            turnConfigured = j.optBoolean("turnConfigured", false),
            turnExpiresAt = j.optLong("turnExpiresAt", 0L)
        )
    }
}
