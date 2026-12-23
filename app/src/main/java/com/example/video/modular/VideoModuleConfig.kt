package com.example.video.modular

/**
 * Single centralized configuration point for the MOK modular video architecture.
 *
 * Flip [USE_REMOTE_VIDEOS] to `true` and supply [API_BASE_URL] (or pass a custom
 * [VideoModuleConfigSnapshot]) once the backend video API endpoints are live.
 * While [USE_REMOTE_VIDEOS] is `false`, no network call is issued by [RemoteVideoDataSource]
 * and the repository serves real local catalog records tagged with [VideoSourceOrigin.LOCAL_FALLBACK].
 */
object VideoModuleConfig {
    const val USE_REMOTE_VIDEOS: Boolean = false
    const val API_BASE_URL: String = ""
    const val VIDEO_LIST_ENDPOINT: String = "/api/v1/videos"
    const val VIDEO_DETAIL_ENDPOINT: String = "/api/v1/videos/{id}"
    const val VIDEO_PLAYBACK_ENDPOINT: String = "/api/v1/videos/{id}/playback"
    const val VIDEO_PROGRESS_ENDPOINT: String = "/api/v1/videos/{id}/progress"
    const val DEFAULT_LOCALE: String = "fa"
    const val CACHE_TTL_MS: Long = 5L * 60L * 1000L
    const val REQUEST_TIMEOUT_MS: Int = 15_000
    const val PLAYBACK_URL_REFRESH_MARGIN_MS: Long = 60_000L
    const val TELEMETRY_ENABLED: Boolean = true

    fun defaultSnapshot(
        useRemoteVideos: Boolean = USE_REMOTE_VIDEOS,
        apiBaseUrl: String = API_BASE_URL,
        defaultLocale: String = DEFAULT_LOCALE,
        cacheTtlMs: Long = CACHE_TTL_MS,
        requestTimeoutMs: Int = REQUEST_TIMEOUT_MS,
        playbackUrlRefreshMarginMs: Long = PLAYBACK_URL_REFRESH_MARGIN_MS,
        telemetryEnabled: Boolean = TELEMETRY_ENABLED
    ): VideoModuleConfigSnapshot = VideoModuleConfigSnapshot(
        useRemoteVideos = useRemoteVideos,
        apiBaseUrl = apiBaseUrl.trimEnd('/'),
        videoListEndpoint = VIDEO_LIST_ENDPOINT,
        videoDetailEndpoint = VIDEO_DETAIL_ENDPOINT,
        videoPlaybackEndpoint = VIDEO_PLAYBACK_ENDPOINT,
        videoProgressEndpoint = VIDEO_PROGRESS_ENDPOINT,
        defaultLocale = defaultLocale,
        cacheTtlMs = cacheTtlMs,
        requestTimeoutMs = requestTimeoutMs,
        playbackUrlRefreshMarginMs = playbackUrlRefreshMarginMs,
        telemetryEnabled = telemetryEnabled
    )
}

data class VideoModuleConfigSnapshot(
    val useRemoteVideos: Boolean = VideoModuleConfig.USE_REMOTE_VIDEOS,
    val apiBaseUrl: String = VideoModuleConfig.API_BASE_URL,
    val videoListEndpoint: String = VideoModuleConfig.VIDEO_LIST_ENDPOINT,
    val videoDetailEndpoint: String = VideoModuleConfig.VIDEO_DETAIL_ENDPOINT,
    val videoPlaybackEndpoint: String = VideoModuleConfig.VIDEO_PLAYBACK_ENDPOINT,
    val videoProgressEndpoint: String = VideoModuleConfig.VIDEO_PROGRESS_ENDPOINT,
    val defaultLocale: String = VideoModuleConfig.DEFAULT_LOCALE,
    val cacheTtlMs: Long = VideoModuleConfig.CACHE_TTL_MS,
    val requestTimeoutMs: Int = VideoModuleConfig.REQUEST_TIMEOUT_MS,
    val playbackUrlRefreshMarginMs: Long = VideoModuleConfig.PLAYBACK_URL_REFRESH_MARGIN_MS,
    val telemetryEnabled: Boolean = VideoModuleConfig.TELEMETRY_ENABLED
) {
    fun buildListUrl(sectionKey: String? = null, locale: String = defaultLocale): String {
        val base = apiBaseUrl.trimEnd('/')
        val query = buildList {
            if (locale.isNotBlank()) add("locale=${java.net.URLEncoder.encode(locale, "UTF-8")}")
            if (!sectionKey.isNullOrBlank()) add("section=${java.net.URLEncoder.encode(sectionKey, "UTF-8")}")
        }.joinToString("&")
        return if (query.isEmpty()) "$base$videoListEndpoint" else "$base$videoListEndpoint?$query"
    }

    fun buildDetailUrl(videoId: String, locale: String = defaultLocale): String {
        val encodedId = java.net.URLEncoder.encode(videoId, "UTF-8")
        val path = videoDetailEndpoint.replace("{id}", encodedId)
        val base = apiBaseUrl.trimEnd('/')
        return if (locale.isNotBlank()) {
            "$base$path?locale=${java.net.URLEncoder.encode(locale, "UTF-8")}"
        } else {
            "$base$path"
        }
    }

    fun buildPlaybackUrl(videoId: String, locale: String = defaultLocale): String {
        val encodedId = java.net.URLEncoder.encode(videoId, "UTF-8")
        val path = videoPlaybackEndpoint.replace("{id}", encodedId)
        val base = apiBaseUrl.trimEnd('/')
        return if (locale.isNotBlank()) {
            "$base$path?locale=${java.net.URLEncoder.encode(locale, "UTF-8")}"
        } else {
            "$base$path"
        }
    }

    fun buildProgressUrl(videoId: String): String {
        val encodedId = java.net.URLEncoder.encode(videoId, "UTF-8")
        val path = videoProgressEndpoint.replace("{id}", encodedId)
        return "${apiBaseUrl.trimEnd('/')}$path"
    }
}
