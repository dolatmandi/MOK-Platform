package com.example.video.modular

import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Clean abstraction for video catalog, detail, signed playback URL resolution, and progress sync.
 */
interface VideoRepository {
    suspend fun getVideos(
        sectionKey: String? = null,
        locale: String = VideoModuleConfig.DEFAULT_LOCALE,
        forceRefresh: Boolean = false
    ): VideoFetchResult<List<VideoItem>>

    suspend fun getVideoDetail(
        videoId: String,
        locale: String = VideoModuleConfig.DEFAULT_LOCALE,
        forceRefresh: Boolean = false
    ): VideoFetchResult<VideoItem?>

    suspend fun resolvePlaybackSource(
        videoId: String,
        locale: String = VideoModuleConfig.DEFAULT_LOCALE,
        forceRefresh: Boolean = false
    ): VideoFetchResult<PlaybackSource?>

    suspend fun reportProgress(progress: VideoProgress): Result<Unit>

    fun invalidateCache(videoId: String? = null)
}

data class VideoHttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap()
) {
    fun headerIgnoreCase(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
}

interface VideoHttpTransport {
    suspend fun get(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int
    ): VideoHttpResponse

    suspend fun postJson(
        url: String,
        jsonBody: String,
        headers: Map<String, String>,
        timeoutMs: Int
    ): VideoHttpResponse
}

/**
 * Production OkHttp transport.
 * Security invariant: never logs Authorization headers, cookies, tokens, or signed URLs.
 */
class OkHttpVideoTransport(
    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
) : VideoHttpTransport {

    private fun clientWithTimeout(timeoutMs: Int): OkHttpClient {
        val safeMs = timeoutMs.coerceIn(3_000, 60_000).toLong()
        return baseClient.newBuilder()
            .connectTimeout(safeMs, TimeUnit.MILLISECONDS)
            .readTimeout(safeMs, TimeUnit.MILLISECONDS)
            .writeTimeout(safeMs, TimeUnit.MILLISECONDS)
            .build()
    }

    override suspend fun get(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int
    ): VideoHttpResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .get()
            .apply {
                headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) addHeader(k, v) }
            }
            .build()
        clientWithTimeout(timeoutMs).newCall(request).execute().use { resp ->
            val headerMap = buildMap {
                resp.headers.names().forEach { name ->
                    resp.header(name)?.let { put(name, it) }
                }
            }
            VideoHttpResponse(
                statusCode = resp.code,
                body = resp.body?.string().orEmpty(),
                headers = headerMap
            )
        }
    }

    override suspend fun postJson(
        url: String,
        jsonBody: String,
        headers: Map<String, String>,
        timeoutMs: Int
    ): VideoHttpResponse = withContext(Dispatchers.IO) {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody(mediaType))
            .apply {
                headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) addHeader(k, v) }
            }
            .build()
        clientWithTimeout(timeoutMs).newCall(request).execute().use { resp ->
            val headerMap = buildMap {
                resp.headers.names().forEach { name ->
                    resp.header(name)?.let { put(name, it) }
                }
            }
            VideoHttpResponse(
                statusCode = resp.code,
                body = resp.body?.string().orEmpty(),
                headers = headerMap
            )
        }
    }
}

sealed class RemoteVideoResult<out T> {
    data class Success<T>(val data: T) : RemoteVideoResult<T>()
    data class Failure(val error: VideoPlaybackError) : RemoteVideoResult<Nothing>()
}

/**
 * Remote video API data source.
 * Strictly inert while [VideoModuleConfigSnapshot.useRemoteVideos] is `false` or `apiBaseUrl` is blank.
 * Supports Authorization, Accept-Language, X-Request-Id, Retry-After (429), and structured HTTP errors.
 */
class RemoteVideoDataSource(
    private val configProvider: () -> VideoModuleConfigSnapshot = { VideoModuleConfig.defaultSnapshot() },
    private val authTokenProvider: () -> String = { "" },
    private val transport: VideoHttpTransport = OkHttpVideoTransport()
) {
    private fun isEnabled(config: VideoModuleConfigSnapshot): Boolean =
        config.useRemoteVideos && config.apiBaseUrl.isNotBlank()

    private fun buildHeaders(locale: String): Map<String, String> = buildMap {
        put("Accept", "application/json")
        put("Accept-Language", locale.ifBlank { VideoModuleConfig.DEFAULT_LOCALE })
        put("X-Request-Id", UUID.randomUUID().toString())
        val token = authTokenProvider().trim()
        if (token.isNotEmpty()) {
            put("Authorization", if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token")
        }
    }

    suspend fun fetchVideos(
        sectionKey: String? = null,
        locale: String = VideoModuleConfig.DEFAULT_LOCALE
    ): RemoteVideoResult<List<VideoItem>> {
        val config = configProvider()
        if (!isEnabled(config)) {
            return RemoteVideoResult.Failure(
                VideoPlaybackError(
                    errorCode = "REMOTE_VIDEOS_DISABLED",
                    message = "Remote video API is disabled.",
                    retryable = false
                )
            )
        }
        return executeGet(config.buildListUrl(sectionKey, locale), locale, config.requestTimeoutMs) { body ->
            VideoMapper.parseVideoListJson(body)
                .mapNotNull { VideoMapper.toDomain(it, VideoSourceOrigin.REMOTE) }
        }
    }

    suspend fun fetchVideoDetail(
        videoId: String,
        locale: String = VideoModuleConfig.DEFAULT_LOCALE
    ): RemoteVideoResult<Pair<VideoItem, PlaybackSource?>> {
        val config = configProvider()
        if (!isEnabled(config)) {
            return RemoteVideoResult.Failure(
                VideoPlaybackError(
                    errorCode = "REMOTE_VIDEOS_DISABLED",
                    message = "Remote video API is disabled.",
                    retryable = false
                )
            )
        }
        return executeGet(config.buildDetailUrl(videoId, locale), locale, config.requestTimeoutMs) { body ->
            val dto = VideoMapper.parseVideoDetailJson(body)
            dto?.let { VideoMapper.toDomain(it, VideoSourceOrigin.REMOTE) }
                ?: throw IllegalArgumentException("Empty or invalid video detail payload.")
        }
    }

    suspend fun fetchPlaybackSource(
        videoId: String,
        locale: String = VideoModuleConfig.DEFAULT_LOCALE
    ): RemoteVideoResult<PlaybackSource> {
        val config = configProvider()
        if (!isEnabled(config)) {
            return RemoteVideoResult.Failure(
                VideoPlaybackError(
                    errorCode = "REMOTE_VIDEOS_DISABLED",
                    message = "Remote video API is disabled.",
                    retryable = false
                )
            )
        }
        return executeGet(config.buildPlaybackUrl(videoId, locale), locale, config.requestTimeoutMs) { body ->
            val dto = VideoMapper.parsePlaybackSourceJson(body)
            dto?.let { VideoMapper.toDomain(it, VideoSourceOrigin.REMOTE, defaultVideoId = videoId) }
                ?: throw IllegalArgumentException("Empty or invalid playback source payload.")
        }
    }

    suspend fun postProgress(progress: VideoProgress): RemoteVideoResult<Unit> {
        val config = configProvider()
        if (!isEnabled(config)) {
            return RemoteVideoResult.Failure(
                VideoPlaybackError(
                    errorCode = "REMOTE_VIDEOS_DISABLED",
                    message = "Remote video API is disabled.",
                    retryable = false
                )
            )
        }
        return try {
            val payload = VideoMapper.toDto(progress).toJson().toString()
            val response = transport.postJson(
                url = config.buildProgressUrl(progress.videoId),
                jsonBody = payload,
                headers = buildHeaders(config.defaultLocale),
                timeoutMs = config.requestTimeoutMs
            )
            if (response.statusCode in 200..299) {
                RemoteVideoResult.Success(Unit)
            } else {
                RemoteVideoResult.Failure(mapHttpError(response))
            }
        } catch (e: SocketTimeoutException) {
            RemoteVideoResult.Failure(
                VideoPlaybackError("TIMEOUT", "Request timed out.", retryable = true)
            )
        } catch (e: IOException) {
            RemoteVideoResult.Failure(
                VideoPlaybackError("NETWORK_ERROR", "Network connection failed.", retryable = true)
            )
        }
    }

    private suspend fun <T> executeGet(
        url: String,
        locale: String,
        timeoutMs: Int,
        parser: (String) -> T
    ): RemoteVideoResult<T> {
        return try {
            val response = transport.get(
                url = url,
                headers = buildHeaders(locale),
                timeoutMs = timeoutMs
            )
            if (response.statusCode in 200..299) {
                runCatching { parser(response.body) }
                    .fold(
                        onSuccess = { RemoteVideoResult.Success(it) },
                        onFailure = {
                            RemoteVideoResult.Failure(
                                VideoPlaybackError(
                                    errorCode = "INVALID_PAYLOAD",
                                    message = "Invalid video response payload.",
                                    retryable = false,
                                    httpStatus = response.statusCode
                                )
                            )
                        }
                    )
            } else {
                RemoteVideoResult.Failure(mapHttpError(response))
            }
        } catch (e: SocketTimeoutException) {
            RemoteVideoResult.Failure(
                VideoPlaybackError("TIMEOUT", "Video server timed out.", retryable = true)
            )
        } catch (e: IOException) {
            RemoteVideoResult.Failure(
                VideoPlaybackError("NETWORK_ERROR", "Unable to reach video server.", retryable = true)
            )
        }
    }

    internal fun mapHttpError(response: VideoHttpResponse): VideoPlaybackError {
        val status = response.statusCode
        val retryAfterSeconds = response.headerIgnoreCase("Retry-After")?.trim()?.toLongOrNull()
        val retryAfterMs = retryAfterSeconds?.coerceAtLeast(0L)?.times(1_000L)
        return when (status) {
            401 -> VideoPlaybackError(
                errorCode = "HTTP_401_UNAUTHORIZED",
                message = "Authentication required to access this video.",
                retryable = false,
                httpStatus = 401,
                isAuthError = true
            )
            403 -> VideoPlaybackError(
                errorCode = "HTTP_403_FORBIDDEN",
                message = "You do not have permission to view this video.",
                retryable = false,
                httpStatus = 403,
                isAuthError = true
            )
            404 -> VideoPlaybackError(
                errorCode = "HTTP_404_NOT_FOUND",
                message = "Requested video was not found.",
                retryable = false,
                httpStatus = 404
            )
            429 -> VideoPlaybackError(
                errorCode = "HTTP_429_RATE_LIMITED",
                message = "Too many video requests. Please retry shortly.",
                retryable = true,
                httpStatus = 429,
                retryAfterMs = retryAfterMs
            )
            in 500..599 -> VideoPlaybackError(
                errorCode = "HTTP_${status}_SERVER_ERROR",
                message = "Video server encountered an error.",
                retryable = true,
                httpStatus = status
            )
            else -> VideoPlaybackError(
                errorCode = "HTTP_$status",
                message = "Unexpected video server error ($status).",
                retryable = status >= 500,
                httpStatus = status
            )
        }
    }
}

/**
 * Local fallback data source backed strictly by real in-app records synced from existing state.
 * Never fabricates fake remote server URLs; every emitted item/source is tagged [VideoSourceOrigin.LOCAL_FALLBACK].
 */
class LocalFallbackVideoDataSource(
    initialMediaItems: List<MediaItem> = emptyList(),
    initialArchiveVideos: List<BargRizanArchiveVideo> = emptyList()
) {
    private val mediaItemsRef = AtomicReference(initialMediaItems)
    private val archiveVideosRef = AtomicReference(initialArchiveVideos)

    fun updateCatalog(
        mediaItems: List<MediaItem>,
        archiveVideos: List<BargRizanArchiveVideo>
    ) {
        mediaItemsRef.set(mediaItems)
        archiveVideosRef.set(archiveVideos)
    }

    fun getVideos(sectionKey: String? = null): List<VideoItem> {
        val fromMedia = mediaItemsRef.get()
            .filter { it.active && it.approved }
            .map(VideoMapper::fromMediaItem)
        val fromArchive = archiveVideosRef.get()
            .filter { it.published }
            .map(VideoMapper::fromBargRizanArchive)
        val merged = (fromMedia + fromArchive).distinctBy { it.id }
        return if (sectionKey.isNullOrBlank() || sectionKey.equals("ALL", ignoreCase = true)) {
            merged
        } else {
            merged.filter { it.metadata.sectionKey.equals(sectionKey, ignoreCase = true) }
        }
    }

    fun getVideoDetail(videoId: String): VideoItem? =
        getVideos(sectionKey = null).firstOrNull { it.id == videoId }

    fun resolvePlaybackSource(videoId: String): PlaybackSource? {
        val item = getVideoDetail(videoId) ?: return null
        val url = item.directPlaybackUrl.trim()
        if (url.isEmpty()) return null
        return PlaybackSource(
            videoId = item.id,
            streamUrl = url,
            mimeType = VideoMapper.inferMimeType(url),
            headers = emptyMap(),
            expiresAtEpochMs = null,
            subtitles = emptyList(),
            qualities = emptyList(),
            isLive = item.isLive,
            origin = VideoSourceOrigin.LOCAL_FALLBACK
        )
    }
}
