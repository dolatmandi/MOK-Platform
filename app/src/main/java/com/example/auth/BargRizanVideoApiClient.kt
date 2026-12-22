package com.example.auth

import android.net.Uri
import com.example.data.model.BargRizanCommentsResult
import com.example.data.model.BargRizanLikeToggleResult
import com.example.data.model.BargRizanSaveToggleResult
import com.example.data.model.BargRizanShareRecordResult
import com.example.data.model.BargRizanUnifiedVideo
import com.example.data.model.BargRizanVideoCommentItem
import com.example.data.model.BargRizanVideoPageResult
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.BargRizanViewRecordResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BargRizanVideoApiClient {

    suspend fun fetchVideos(
        sort: BargRizanVideoSort = BargRizanVideoSort.NEWEST,
        page: Int = 1,
        pageSize: Int = 20,
        videoType: String = "",
        q: String = "",
        scope: String = "ALL",
        clubId: String = "",
        eventKey: String = "",
        genreTag: String = "",
        mediaType: String = "",
        includeUnpublished: Boolean = false,
        token: String? = null,
        guestId: String? = null,
        overrideBaseUrl: String? = null
    ): Result<BargRizanVideoPageResult> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val query = buildString {
            append("?sort=").append(Uri.encode(sort.apiKey))
            append("&page=").append(page.coerceAtLeast(1))
            append("&pageSize=").append(pageSize.coerceIn(1, 100))
            if (videoType.isNotBlank()) append("&videoType=").append(Uri.encode(videoType))
            if (q.isNotBlank()) append("&q=").append(Uri.encode(q.trim()))
            if (scope.isNotBlank() && !scope.equals("ALL", ignoreCase = true)) append("&scope=").append(Uri.encode(scope.trim()))
            if (clubId.isNotBlank()) append("&clubId=").append(Uri.encode(clubId.trim()))
            if (eventKey.isNotBlank()) append("&eventKey=").append(Uri.encode(eventKey.trim()))
            if (genreTag.isNotBlank() && !genreTag.equals("ALL", ignoreCase = true)) append("&genreTag=").append(Uri.encode(genreTag.trim()))
            if (mediaType.isNotBlank() && !mediaType.equals("ALL", ignoreCase = true)) append("&mediaType=").append(Uri.encode(mediaType.trim()))
            if (!guestId.isNullOrBlank()) append("&guestId=").append(Uri.encode(guestId.trim()))
            if (includeUnpublished) append("&includeUnpublished=true")
        }
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "$baseUrl/api/portal/barg-rizan/videos$query",
            payload = null,
            token = token?.takeIf { it.isNotBlank() }
        ).map { obj -> parseVideoPage(obj) }
    }

    suspend fun recordView(
        token: String,
        videoId: String,
        videoType: String,
        watchedMs: Long,
        durationMs: Long,
        percentWatched: Double,
        guestId: String = "",
        overrideBaseUrl: String? = null
    ): Result<BargRizanViewRecordResult> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedId = Uri.encode(videoId.trim())
        val payload = JSONObject().apply {
            put("videoType", videoType)
            put("watchedMs", watchedMs.coerceAtLeast(0L))
            put("durationMs", durationMs.coerceAtLeast(0L))
            put("percentWatched", percentWatched.coerceIn(0.0, 100.0))
            if (guestId.isNotBlank()) put("guestId", guestId.trim())
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/portal/barg-rizan/videos/$encodedId/view",
            payload = payload,
            token = token.takeIf { it.isNotBlank() }
        ).map { obj ->
            BargRizanViewRecordResult(
                counted = obj.optBoolean("counted", false),
                reason = obj.optString("reason", ""),
                videoKey = obj.optString("videoKey", ""),
                videoType = obj.optString("videoType", videoType),
                videoId = obj.optString("videoId", videoId),
                viewCount = obj.optLong("viewCount", 0L).coerceAtLeast(0L)
            )
        }
    }

    suspend fun toggleLike(
        token: String,
        videoId: String,
        videoType: String,
        action: String = "toggle",
        guestId: String = "",
        overrideBaseUrl: String? = null
    ): Result<BargRizanLikeToggleResult> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedId = Uri.encode(videoId.trim())
        val payload = JSONObject().apply {
            put("videoType", videoType)
            put("action", action)
            if (guestId.isNotBlank()) put("guestId", guestId.trim())
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/portal/barg-rizan/videos/$encodedId/like",
            payload = payload,
            token = token.takeIf { it.isNotBlank() }
        ).map { obj ->
            BargRizanLikeToggleResult(
                videoKey = obj.optString("videoKey", ""),
                videoType = obj.optString("videoType", videoType),
                videoId = obj.optString("videoId", videoId),
                likedByMe = obj.optBoolean("likedByMe", false),
                likesCount = obj.optInt("likesCount", 0).coerceAtLeast(0)
            )
        }
    }

    suspend fun toggleSave(
        token: String,
        videoId: String,
        videoType: String,
        action: String = "toggle",
        guestId: String = "",
        overrideBaseUrl: String? = null
    ): Result<BargRizanSaveToggleResult> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedId = Uri.encode(videoId.trim())
        val payload = JSONObject().apply {
            put("videoType", videoType)
            put("action", action)
            if (guestId.isNotBlank()) put("guestId", guestId.trim())
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/portal/barg-rizan/videos/$encodedId/save",
            payload = payload,
            token = token.takeIf { it.isNotBlank() }
        ).map { obj ->
            BargRizanSaveToggleResult(
                videoKey = obj.optString("videoKey", ""),
                videoType = obj.optString("videoType", videoType),
                videoId = obj.optString("videoId", videoId),
                savedByMe = obj.optBoolean("savedByMe", false),
                savesCount = obj.optInt("savesCount", 0).coerceAtLeast(0)
            )
        }
    }

    suspend fun recordShare(
        videoId: String,
        videoType: String,
        overrideBaseUrl: String? = null
    ): Result<BargRizanShareRecordResult> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedId = Uri.encode(videoId.trim())
        val payload = JSONObject().apply {
            put("videoType", videoType)
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/portal/barg-rizan/videos/$encodedId/share",
            payload = payload,
            token = null
        ).map { obj ->
            BargRizanShareRecordResult(
                videoKey = obj.optString("videoKey", ""),
                videoType = obj.optString("videoType", videoType),
                videoId = obj.optString("videoId", videoId),
                sharesCount = obj.optInt("sharesCount", 0).coerceAtLeast(0)
            )
        }
    }

    suspend fun listComments(
        videoId: String,
        videoType: String,
        token: String? = null,
        overrideBaseUrl: String? = null
    ): Result<BargRizanCommentsResult> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedId = Uri.encode(videoId.trim())
        val typeQuery = if (videoType.isNotBlank()) "?videoType=${Uri.encode(videoType)}" else ""
        AdminAuthClient.requestJson(
            method = "GET",
            endpoint = "$baseUrl/api/portal/barg-rizan/videos/$encodedId/comments$typeQuery",
            payload = null,
            token = token?.takeIf { it.isNotBlank() }
        ).map { rawObj ->
            val obj = rawObj.optJSONObject("data")?.takeIf {
                !rawObj.has("comments") && !rawObj.has("items")
            } ?: rawObj
            val arr = obj.optJSONArray("comments")
                ?: obj.optJSONArray("items")
                ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(parseComment(o))
                }
            }
            BargRizanCommentsResult(
                videoKey = obj.optString("videoKey", obj.optString("video_key", "")),
                videoType = obj.optString("videoType", obj.optString("video_type", videoType)),
                videoId = obj.optString("videoId", obj.optString("video_id", videoId)),
                comments = list,
                commentsCount = obj.optInt("commentsCount", obj.optInt("comments_count", list.size)).coerceAtLeast(0)
            )
        }
    }

    suspend fun addComment(
        token: String,
        videoId: String,
        videoType: String,
        body: String,
        parentCommentId: String = "",
        overrideBaseUrl: String? = null
    ): Result<Pair<BargRizanVideoCommentItem, Int>> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedId = Uri.encode(videoId.trim())
        val payload = JSONObject().apply {
            put("videoType", videoType)
            put("body", body.trim())
            if (parentCommentId.isNotBlank()) put("parentCommentId", parentCommentId.trim())
        }
        AdminAuthClient.requestJson(
            method = "POST",
            endpoint = "$baseUrl/api/portal/barg-rizan/videos/$encodedId/comments",
            payload = payload,
            token = token
        ).map { obj ->
            val commentObj = obj.optJSONObject("comment") ?: JSONObject()
            parseComment(commentObj) to obj.optInt("commentsCount", 0).coerceAtLeast(0)
        }
    }

    suspend fun deleteComment(
        token: String,
        videoId: String,
        videoType: String,
        commentId: String,
        overrideBaseUrl: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
            ?: return@withContext Result.failure(IllegalStateException("نشانی سرور تنظیم نشده است."))
        val encodedId = Uri.encode(videoId.trim())
        val encodedCommentId = Uri.encode(commentId.trim())
        val typeQuery = if (videoType.isNotBlank()) "?videoType=${Uri.encode(videoType)}" else ""
        AdminAuthClient.requestJson(
            method = "DELETE",
            endpoint = "$baseUrl/api/portal/barg-rizan/videos/$encodedId/comments/$encodedCommentId$typeQuery",
            payload = null,
            token = token
        ).map { obj -> obj.optInt("commentsCount", 0).coerceAtLeast(0) }
    }

    internal fun parseVideoPage(obj: JSONObject): BargRizanVideoPageResult {
        val arr = obj.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    BargRizanUnifiedVideo(
                        id = o.optString("id", "").trim(),
                        videoKey = o.optString("videoKey", ""),
                        videoType = o.optString("videoType", "ARCHIVE"),
                        title = o.optString("title", ""),
                        description = o.optString("description", ""),
                        videoUrl = o.optString("videoUrl", ""),
                        embedUrl = o.optString("embedUrl", ""),
                        coverUrl = o.optString("coverUrl", ""),
                        duration = o.optString("duration", ""),
                        instrumentTag = o.optString("instrumentTag", ""),
                        genreTag = o.optString("genreTag", ""),
                        mediaType = o.optString("mediaType", "VIDEO"),
                        published = o.optBoolean("published", true),
                        publishedAtMs = o.optLong("publishedAtMs", 0L).coerceAtLeast(0L),
                        createdAtText = o.optString("createdAtText", ""),
                        sortOrder = o.optLong("sortOrder", 0L),
                        viewCount = o.optLong("viewCount", 0L).coerceAtLeast(0L),
                        likesCount = o.optInt("likesCount", 0).coerceAtLeast(0),
                        commentsCount = o.optInt("commentsCount", 0).coerceAtLeast(0),
                        likedByMe = o.optBoolean("likedByMe", false),
                        savesCount = o.optInt("savesCount", 0).coerceAtLeast(0),
                        savedByMe = o.optBoolean("savedByMe", false),
                        sharesCount = o.optInt("sharesCount", 0).coerceAtLeast(0),
                        shareUrl = o.optString("shareUrl", "")
                    )
                )
            }
        }
        return BargRizanVideoPageResult(
            items = items,
            total = obj.optInt("total", items.size).coerceAtLeast(0),
            page = obj.optInt("page", 1).coerceAtLeast(1),
            pageSize = obj.optInt("pageSize", 20).coerceAtLeast(1),
            hasMore = obj.optBoolean("hasMore", false),
            sort = BargRizanVideoSort.fromApiKey(obj.optString("sort", "newest"))
        )
    }

    private fun parseComment(o: JSONObject): BargRizanVideoCommentItem = BargRizanVideoCommentItem(
        id = o.optString("id", ""),
        videoKey = o.optString("videoKey", o.optString("video_key", "")),
        videoType = o.optString("videoType", o.optString("video_type", "")),
        videoId = o.optString("videoId", o.optString("video_id", "")),
        parentCommentId = o.optString("parentCommentId", o.optString("parent_comment_id", "")),
        userId = o.optString("userId", o.optString("user_id", "")),
        userName = o.optString("userName", o.optString("user_name", "عضو MOK")).ifBlank { "عضو MOK" },
        body = o.optString("body", ""),
        createdAtMs = o.optLong("createdAtMs", o.optLong("created_at_ms", 0L)).coerceAtLeast(0L),
        createdAtIso = o.optString("createdAtIso", o.optString("created_at_iso", "")),
        canDelete = o.optBoolean("canDelete", o.optBoolean("can_delete", false))
    )
}
