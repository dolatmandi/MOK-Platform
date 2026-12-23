package com.example.auth

import com.example.data.model.AlbumMediaItem
import com.example.data.model.CommentsPageResult
import com.example.data.model.ContentEngagementSummary
import com.example.data.model.QUICK_REACTION_EMOJIS
import com.example.data.model.QuickReactionSummary
import com.example.data.model.UniversalCommentItem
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
 * Unified HTTP client for MOK Social Interactions API (/api/portal/social/ endpoints).
 * Matches existing MusicHallsApiClient HttpURLConnection + Dispatchers.IO pattern.
 */
object SocialInteractionsApiClient {

    private fun baseUrl(): String =
        (AdminAuthClient.baseUrlOrNull() ?: AdminAuthClient.DEFAULT_PRIMARY_BACKEND_URL)
            .trimEnd('/')

    private fun execJson(
        path: String,
        method: String,
        bearerToken: String = "",
        body: JSONObject? = null
    ): JSONObject {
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
        if (body != null) {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        val raw = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        if (code !in 200..299) {
            throw IllegalStateException(json.optString("message").ifBlank { "خطای سرور (کد $code)" })
        }
        return json
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    suspend fun getEngagement(
        contentType: String,
        contentId: String,
        bearerToken: String = ""
    ): Result<ContentEngagementSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val json = execJson(
                "/api/portal/social/engagement?content_type=${enc(contentType)}&content_id=${enc(contentId)}",
                "GET",
                bearerToken
            )
            ContentEngagementSummary(
                contentType = json.optString("content_type", contentType),
                contentId = json.optString("content_id", contentId),
                likesCount = json.optInt("likes_count", 0),
                isLiked = json.optBoolean("is_liked", false),
                commentsCount = json.optInt("comments_count", 0),
                commentsEnabled = json.optBoolean("comments_enabled", true),
                myReaction = json.optString("my_reaction"),
                totalReactions = json.optInt("total_reactions", 0),
                reactions = parseReactions(json.optJSONArray("reactions"))
            )
        }
    }

    suspend fun listComments(
        contentType: String,
        contentId: String,
        parentCommentId: String = "",
        limit: Int = 30,
        offset: Int = 0,
        bearerToken: String = ""
    ): Result<CommentsPageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val pQuery = if (parentCommentId.isNotBlank()) "&parent_comment_id=${enc(parentCommentId)}" else ""
            val json = execJson(
                "/api/portal/social/comments?content_type=${enc(contentType)}&content_id=${enc(contentId)}$pQuery&limit=$limit&offset=$offset",
                "GET",
                bearerToken
            )
            val arr = json.optJSONArray("comments") ?: JSONArray()
            CommentsPageResult(
                total = json.optInt("total", 0),
                topLevelTotal = json.optInt("top_level_total", 0),
                hasMore = json.optBoolean("has_more", false),
                nextOffset = if (json.isNull("next_offset")) null else json.optInt("next_offset"),
                commentsEnabled = json.optBoolean("comments_enabled", true),
                myReaction = json.optString("my_reaction"),
                totalReactions = json.optInt("total_reactions", 0),
                reactions = parseReactions(json.optJSONArray("reactions")),
                comments = (0 until arr.length()).mapNotNull { parseComment(arr.optJSONObject(it)) }
            )
        }
    }

    suspend fun postComment(
        contentType: String,
        contentId: String,
        bodyText: String,
        parentCommentId: String = "",
        bearerToken: String
    ): Result<Pair<UniversalCommentItem, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("content_type", contentType)
                put("content_id", contentId)
                put("body", bodyText)
                if (parentCommentId.isNotBlank()) put("parent_comment_id", parentCommentId)
            }
            val json = execJson("/api/portal/social/comments", "POST", bearerToken, body)
            val item = parseComment(json.optJSONObject("comment")) ?: error("ثبت دیدگاه ناموفق بود.")
            item to json.optInt("comments_count", 0)
        }
    }

    suspend fun deleteComment(
        commentId: String,
        contentType: String = "",
        contentId: String = "",
        bearerToken: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val q = buildList {
                if (contentType.isNotBlank()) add("content_type=${enc(contentType)}")
                if (contentId.isNotBlank()) add("content_id=${enc(contentId)}")
            }.joinToString("&")
            val suffix = if (q.isNotBlank()) "?$q" else ""
            val json = execJson("/api/portal/social/comments/${enc(commentId)}$suffix", "DELETE", bearerToken)
            json.optInt("comments_count", 0)
        }
    }

    suspend fun toggleLike(
        contentType: String,
        contentId: String,
        action: String = "toggle",
        bearerToken: String
    ): Result<Pair<Boolean, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("content_type", contentType)
                put("content_id", contentId)
                put("action", action)
            }
            val json = execJson("/api/portal/social/likes", "POST", bearerToken, body)
            json.optBoolean("liked", false) to json.optInt("likes_count", 0)
        }
    }

    suspend fun toggleReaction(
        contentType: String,
        contentId: String,
        emoji: String,
        bearerToken: String
    ): Result<Pair<String, List<QuickReactionSummary>>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("content_type", contentType)
                put("content_id", contentId)
                put("emoji", emoji)
            }
            val json = execJson("/api/portal/social/reactions", "POST", bearerToken, body)
            json.optString("my_reaction") to parseReactions(json.optJSONArray("reactions"))
        }
    }

    suspend fun getAlbum(
        contentType: String,
        contentId: String
    ): Result<List<AlbumMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val json = execJson(
                "/api/portal/social/albums?content_type=${enc(contentType)}&content_id=${enc(contentId)}",
                "GET"
            )
            val arr = json.optJSONArray("items") ?: JSONArray()
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let {
                    val url = it.optString("media_url")
                    if (url.isBlank()) null else AlbumMediaItem(
                        mediaId = it.optString("media_id"),
                        mediaUrl = url,
                        sortOrder = it.optInt("sort_order", i),
                        isCover = it.optBoolean("is_cover", i == 0),
                        mimeType = it.optString("mime_type", "image/jpeg"),
                        sizeBytes = it.optLong("size_bytes", 0L)
                    )
                }
            }
        }
    }

    suspend fun saveAlbum(
        contentType: String,
        contentId: String,
        items: List<AlbumMediaItem>,
        bearerToken: String
    ): Result<List<AlbumMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONArray()
            items.forEachIndexed { idx, item ->
                arr.put(
                    JSONObject().apply {
                        if (item.mediaId.isNotBlank()) put("media_id", item.mediaId)
                        put("media_url", item.mediaUrl)
                        put("sort_order", idx)
                        put("is_cover", idx == 0)
                        put("mime_type", item.mimeType)
                        put("size_bytes", item.sizeBytes)
                    }
                )
            }
            val body = JSONObject().apply {
                put("content_type", contentType)
                put("content_id", contentId)
                put("items", arr)
            }
            val json = execJson("/api/portal/social/albums", "POST", bearerToken, body)
            val outArr = json.optJSONArray("items") ?: JSONArray()
            (0 until outArr.length()).mapNotNull { i ->
                outArr.optJSONObject(i)?.let {
                    val url = it.optString("media_url")
                    if (url.isBlank()) null else AlbumMediaItem(
                        mediaId = it.optString("media_id"),
                        mediaUrl = url,
                        sortOrder = it.optInt("sort_order", i),
                        isCover = it.optBoolean("is_cover", i == 0),
                        mimeType = it.optString("mime_type", "image/jpeg"),
                        sizeBytes = it.optLong("size_bytes", 0L)
                    )
                }
            }
        }
    }

    private fun parseReactions(arr: JSONArray?): List<QuickReactionSummary> {
        if (arr == null || arr.length() == 0) {
            return QUICK_REACTION_EMOJIS.map { QuickReactionSummary(it) }
        }
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let {
                val emoji = it.optString("emoji")
                if (emoji.isBlank()) null else QuickReactionSummary(
                    emoji = emoji,
                    count = it.optInt("count", 0),
                    selected = it.optBoolean("selected", false)
                )
            }
        }
    }

    private fun parseComment(o: JSONObject?): UniversalCommentItem? {
        if (o == null) return null
        val id = o.optString("comment_id").ifBlank { return null }
        val repliesArr = o.optJSONArray("replies")
        val replies = if (repliesArr == null) {
            emptyList()
        } else {
            (0 until repliesArr.length()).mapNotNull { parseComment(repliesArr.optJSONObject(it)) }
        }
        return UniversalCommentItem(
            commentId = id,
            contentType = o.optString("content_type"),
            contentId = o.optString("content_id"),
            parentCommentId = o.optString("parent_comment_id"),
            replyToUserId = o.optString("reply_to_user_id"),
            replyToName = o.optString("reply_to_name"),
            authorName = o.optString("author_name", "کاربر MOK"),
            authorAvatarUrl = o.optString("author_avatar_url"),
            isRegisteredUser = o.optBoolean("is_registered_user", false),
            isVerified = o.optBoolean("is_verified", false),
            isAdminReply = o.optBoolean("is_admin_reply", false),
            isOwnComment = o.optBoolean("is_own_comment", false),
            body = o.optString("body"),
            likesCount = o.optInt("likes_count", 0),
            isLiked = o.optBoolean("is_liked", false),
            replyCount = o.optInt("reply_count", replies.size),
            replies = replies,
            createdAt = o.optString("created_at"),
            createdAtEpochMs = o.optLong("created_at_epoch_ms", 0L)
        )
    }
}
