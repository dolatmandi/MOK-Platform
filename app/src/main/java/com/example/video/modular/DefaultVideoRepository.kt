package com.example.video.modular

import java.util.concurrent.ConcurrentHashMap

/**
 * Default implementation of [VideoRepository] uniting [RemoteVideoDataSource] and
 * [LocalFallbackVideoDataSource] with TWO strictly separated in-memory caches:
 *
 * 1. Metadata TTL cache ([listCache], [detailCache]) — expires after `config.cacheTtlMs`.
 * 2. Signed Playback URL cache ([playbackCache]) — never persisted to disk and automatically
 *    invalidated when `now >= expiresAtEpochMs - playbackUrlRefreshMarginMs`.
 *
 * Every response explicitly carries [VideoSourceOrigin] (`REMOTE` vs `LOCAL_FALLBACK`) and any
 * fallback [VideoPlaybackError] warning so callers never silently confuse fallback data with remote hits.
 */
class DefaultVideoRepository(
    private val remoteDataSource: RemoteVideoDataSource,
    private val localFallbackDataSource: LocalFallbackVideoDataSource,
    private val configProvider: () -> VideoModuleConfigSnapshot = { VideoModuleConfig.defaultSnapshot() },
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : VideoRepository {

    private data class CacheEntry<T>(
        val value: T,
        val origin: VideoSourceOrigin,
        val cachedAtEpochMs: Long
    )

    private val listCache = ConcurrentHashMap<String, CacheEntry<List<VideoItem>>>()
    private val detailCache = ConcurrentHashMap<String, CacheEntry<VideoItem>>()
    // Strictly separate expiring playback source cache (in-memory only — never persisted).
    private val playbackCache = ConcurrentHashMap<String, CacheEntry<PlaybackSource>>()
    private val progressHistory = ConcurrentHashMap<String, VideoProgress>()

    private fun listCacheKey(sectionKey: String?, locale: String): String =
        "${locale.ifBlank { VideoModuleConfig.DEFAULT_LOCALE }}|${sectionKey.orEmpty().uppercase()}"

    private fun detailCacheKey(videoId: String, locale: String): String =
        "${locale.ifBlank { VideoModuleConfig.DEFAULT_LOCALE }}|$videoId"

    private fun isMetadataFresh(entry: CacheEntry<*>, ttlMs: Long): Boolean {
        if (ttlMs <= 0L) return false
        return (clockMs() - entry.cachedAtEpochMs) < ttlMs
    }

    override suspend fun getVideos(
        sectionKey: String?,
        locale: String,
        forceRefresh: Boolean
    ): VideoFetchResult<List<VideoItem>> {
        val config = configProvider()
        val key = listCacheKey(sectionKey, locale)
        val now = clockMs()

        if (!forceRefresh) {
            listCache[key]?.takeIf { isMetadataFresh(it, config.cacheTtlMs) }?.let { cached ->
                return VideoFetchResult(
                    data = cached.value,
                    origin = cached.origin,
                    fetchedAtEpochMs = cached.cachedAtEpochMs,
                    fromCache = true
                )
            }
        }

        if (config.useRemoteVideos && config.apiBaseUrl.isNotBlank()) {
            when (val remote = remoteDataSource.fetchVideos(sectionKey, locale)) {
                is RemoteVideoResult.Success -> {
                    listCache[key] = CacheEntry(remote.data, VideoSourceOrigin.REMOTE, now)
                    return VideoFetchResult(
                        data = remote.data,
                        origin = VideoSourceOrigin.REMOTE,
                        fetchedAtEpochMs = now,
                        fromCache = false
                    )
                }
                is RemoteVideoResult.Failure -> {
                    val fallback = localFallbackDataSource.getVideos(sectionKey)
                    return VideoFetchResult(
                        data = fallback,
                        origin = VideoSourceOrigin.LOCAL_FALLBACK,
                        fetchedAtEpochMs = now,
                        fromCache = false,
                        warningError = remote.error
                    )
                }
            }
        }

        val fallback = localFallbackDataSource.getVideos(sectionKey)
        listCache[key] = CacheEntry(fallback, VideoSourceOrigin.LOCAL_FALLBACK, now)
        return VideoFetchResult(
            data = fallback,
            origin = VideoSourceOrigin.LOCAL_FALLBACK,
            fetchedAtEpochMs = now,
            fromCache = false
        )
    }

    override suspend fun getVideoDetail(
        videoId: String,
        locale: String,
        forceRefresh: Boolean
    ): VideoFetchResult<VideoItem?> {
        val config = configProvider()
        val key = detailCacheKey(videoId, locale)
        val now = clockMs()

        if (!forceRefresh) {
            detailCache[key]?.takeIf { isMetadataFresh(it, config.cacheTtlMs) }?.let { cached ->
                return VideoFetchResult(
                    data = cached.value,
                    origin = cached.origin,
                    fetchedAtEpochMs = cached.cachedAtEpochMs,
                    fromCache = true
                )
            }
        }

        if (config.useRemoteVideos && config.apiBaseUrl.isNotBlank()) {
            when (val remote = remoteDataSource.fetchVideoDetail(videoId, locale)) {
                is RemoteVideoResult.Success -> {
                    val (item, playback) = remote.data
                    detailCache[key] = CacheEntry(item, VideoSourceOrigin.REMOTE, now)
                    if (playback != null) {
                        playbackCache[videoId] = CacheEntry(playback, VideoSourceOrigin.REMOTE, now)
                    }
                    return VideoFetchResult(
                        data = item,
                        origin = VideoSourceOrigin.REMOTE,
                        fetchedAtEpochMs = now,
                        fromCache = false
                    )
                }
                is RemoteVideoResult.Failure -> {
                    val fallback = localFallbackDataSource.getVideoDetail(videoId)
                    return VideoFetchResult(
                        data = fallback,
                        origin = VideoSourceOrigin.LOCAL_FALLBACK,
                        fetchedAtEpochMs = now,
                        fromCache = false,
                        warningError = remote.error
                    )
                }
            }
        }

        val fallback = localFallbackDataSource.getVideoDetail(videoId)
        if (fallback != null) {
            detailCache[key] = CacheEntry(fallback, VideoSourceOrigin.LOCAL_FALLBACK, now)
        }
        return VideoFetchResult(
            data = fallback,
            origin = VideoSourceOrigin.LOCAL_FALLBACK,
            fetchedAtEpochMs = now,
            fromCache = false
        )
    }

    override suspend fun resolvePlaybackSource(
        videoId: String,
        locale: String,
        forceRefresh: Boolean
    ): VideoFetchResult<PlaybackSource?> {
        val config = configProvider()
        val now = clockMs()

        if (!forceRefresh) {
            playbackCache[videoId]?.let { cached ->
                val expired = cached.value.isExpired(now, config.playbackUrlRefreshMarginMs)
                if (!expired) {
                    return VideoFetchResult(
                        data = cached.value,
                        origin = cached.origin,
                        fetchedAtEpochMs = cached.cachedAtEpochMs,
                        fromCache = true
                    )
                } else {
                    playbackCache.remove(videoId)
                }
            }
        } else {
            playbackCache.remove(videoId)
        }

        if (config.useRemoteVideos && config.apiBaseUrl.isNotBlank()) {
            when (val remote = remoteDataSource.fetchPlaybackSource(videoId, locale)) {
                is RemoteVideoResult.Success -> {
                    playbackCache[videoId] = CacheEntry(remote.data, VideoSourceOrigin.REMOTE, now)
                    return VideoFetchResult(
                        data = remote.data,
                        origin = VideoSourceOrigin.REMOTE,
                        fetchedAtEpochMs = now,
                        fromCache = false
                    )
                }
                is RemoteVideoResult.Failure -> {
                    val fallback = if (remote.error.isAuthError) {
                        null
                    } else {
                        localFallbackDataSource.resolvePlaybackSource(videoId)
                    }
                    return VideoFetchResult(
                        data = fallback,
                        origin = VideoSourceOrigin.LOCAL_FALLBACK,
                        fetchedAtEpochMs = now,
                        fromCache = false,
                        warningError = remote.error
                    )
                }
            }
        }

        val fallback = localFallbackDataSource.resolvePlaybackSource(videoId)
        if (fallback != null) {
            playbackCache[videoId] = CacheEntry(fallback, VideoSourceOrigin.LOCAL_FALLBACK, now)
        }
        return VideoFetchResult(
            data = fallback,
            origin = VideoSourceOrigin.LOCAL_FALLBACK,
            fetchedAtEpochMs = now,
            fromCache = false
        )
    }

    override suspend fun reportProgress(progress: VideoProgress): Result<Unit> {
        progressHistory[progress.videoId] = progress
        val config = configProvider()
        if (!config.useRemoteVideos || config.apiBaseUrl.isBlank()) {
            return Result.success(Unit)
        }
        return when (val remote = remoteDataSource.postProgress(progress)) {
            is RemoteVideoResult.Success -> Result.success(Unit)
            is RemoteVideoResult.Failure -> Result.failure(IllegalStateException(remote.error.errorCode))
        }
    }

    fun getLastSavedProgress(videoId: String): VideoProgress? = progressHistory[videoId]

    /**
     * Clears metadata and playback caches (targeted by [videoId] or globally when null).
     * Never clears progress history so resume continues to work cleanly.
     */
    override fun invalidateCache(videoId: String?) {
        if (videoId.isNullOrBlank()) {
            listCache.clear()
            detailCache.clear()
            playbackCache.clear()
        } else {
            val suffix = "|$videoId"
            detailCache.keys.filter { it.endsWith(suffix) }.forEach { detailCache.remove(it) }
            playbackCache.remove(videoId)
        }
    }

    /**
     * Clears localized video metadata caches after CMS text save/rollback or locale switch
     * without disturbing active playback URLs.
     */
    fun invalidateLocalizedMetadata() {
        listCache.clear()
        detailCache.clear()
    }
}
