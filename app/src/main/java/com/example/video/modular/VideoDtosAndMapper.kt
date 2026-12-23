package com.example.video.modular

import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanUnifiedVideo
import com.example.data.model.MediaItem
import org.json.JSONArray
import org.json.JSONObject

data class VideoQualityDto(
    val id: String? = null,
    val label: String? = null,
    val url: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val bitrateBps: Long? = null,
    val mimeType: String? = null
)

data class VideoSubtitleDto(
    val languageCode: String? = null,
    val label: String? = null,
    val url: String? = null,
    val mimeType: String? = null,
    val isDefault: Boolean? = null
)

data class VideoMetadataDto(
    val sectionKey: String? = null,
    val category: String? = null,
    val tags: List<String>? = null,
    val performer: String? = null,
    val publishedAtEpochMs: Long? = null,
    val viewCount: Long? = null,
    val likeCount: Long? = null,
    val sortOrder: Long? = null,
    val extra: Map<String, String>? = null
)

data class VideoApiDto(
    val id: String? = null,
    val mediaKey: String? = null,
    val titleKey: String? = null,
    val title: String? = null,
    val descriptionKey: String? = null,
    val description: String? = null,
    val posterUrl: String? = null,
    val durationSec: Long? = null,
    val isLive: Boolean? = null,
    val accessLevel: String? = null,
    val requiresSignedUrl: Boolean? = null,
    val streamUrl: String? = null,
    val metadata: VideoMetadataDto? = null
)

data class VideoDetailDto(
    val video: VideoApiDto? = null,
    val playback: VideoPlaybackSourceDto? = null
)

data class VideoPlaybackSourceDto(
    val videoId: String? = null,
    val streamUrl: String? = null,
    val mimeType: String? = null,
    val headers: Map<String, String>? = null,
    val expiresAtEpochMs: Long? = null,
    val isLive: Boolean? = null,
    val subtitles: List<VideoSubtitleDto>? = null,
    val qualities: List<VideoQualityDto>? = null
)

data class VideoProgressDto(
    val videoId: String,
    val positionMs: Long,
    val durationMs: Long,
    val watchedPercent: Double,
    val completed: Boolean,
    val updatedAtEpochMs: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("video_id", videoId)
        put("position_ms", positionMs.coerceAtLeast(0L))
        put("duration_ms", durationMs.coerceAtLeast(0L))
        put("watched_percent", watchedPercent.coerceIn(0.0, 100.0))
        put("completed", completed)
        put("updated_at_epoch_ms", updatedAtEpochMs)
    }
}

/**
 * Isolated null-safe mapping layer between network DTOs, legacy app models, and video domain models.
 * Handles backend field alias evolution (e.g. `url` vs `stream_url`, `expiresAtEpochMs` vs `expires_at`)
 * so UI and ViewModel never depend directly on backend JSON schemas.
 */
object VideoMapper {

    fun toDomain(dto: VideoApiDto, origin: VideoSourceOrigin = VideoSourceOrigin.REMOTE): VideoItem? {
        val safeId = dto.id?.trim().orEmpty()
        if (safeId.isEmpty()) return null
        val access = VideoAccessLevel.fromRaw(dto.accessLevel)
        val meta = dto.metadata
        return VideoItem(
            id = safeId,
            mediaKey = dto.mediaKey?.trim().orEmpty().ifBlank { safeId },
            titleKey = dto.titleKey?.trim().orEmpty().ifBlank { "video.$safeId.title" },
            descriptionKey = dto.descriptionKey?.trim().orEmpty().ifBlank { "video.$safeId.description" },
            posterUrl = dto.posterUrl?.trim().orEmpty(),
            durationSec = (dto.durationSec ?: 0L).coerceAtLeast(0L),
            isLive = dto.isLive == true,
            accessLevel = access,
            accessPolicy = VideoAccessPolicy(
                accessLevel = access,
                requiresSignedUrl = dto.requiresSignedUrl == true
            ),
            metadata = VideoMetadata(
                sectionKey = meta?.sectionKey?.trim().orEmpty(),
                category = meta?.category?.trim().orEmpty(),
                tags = meta?.tags.orEmpty().mapNotNull { it.trim().takeIf(String::isNotEmpty) },
                performer = meta?.performer?.trim().orEmpty(),
                publishedAtEpochMs = (meta?.publishedAtEpochMs ?: 0L).coerceAtLeast(0L),
                viewCount = (meta?.viewCount ?: 0L).coerceAtLeast(0L),
                likeCount = (meta?.likeCount ?: 0L).coerceAtLeast(0L),
                sortOrder = meta?.sortOrder ?: 0L,
                extra = meta?.extra.orEmpty()
            ),
            fallbackTitle = dto.title?.trim().orEmpty(),
            fallbackDescription = dto.description?.trim().orEmpty(),
            directPlaybackUrl = dto.streamUrl?.trim().orEmpty(),
            origin = origin
        )
    }

    fun toDomain(dto: VideoDetailDto, origin: VideoSourceOrigin = VideoSourceOrigin.REMOTE): Pair<VideoItem, PlaybackSource?>? {
        val item = dto.video?.let { toDomain(it, origin) } ?: return null
        val playback = dto.playback?.let { toDomain(it, origin, defaultVideoId = item.id) }
        return item to playback
    }

    fun toDomain(
        dto: VideoPlaybackSourceDto,
        origin: VideoSourceOrigin = VideoSourceOrigin.REMOTE,
        defaultVideoId: String = ""
    ): PlaybackSource? {
        val safeUrl = dto.streamUrl?.trim().orEmpty()
        val safeId = dto.videoId?.trim().orEmpty().ifBlank { defaultVideoId }
        if (safeId.isEmpty() || safeUrl.isEmpty()) return null
        val mappedSubtitles = dto.subtitles.orEmpty().mapNotNull { sub ->
            val subUrl = sub.url?.trim().orEmpty()
            if (subUrl.isEmpty()) null
            else VideoSubtitle(
                languageCode = sub.languageCode?.trim().orEmpty().ifBlank { "fa" },
                label = sub.label?.trim().orEmpty().ifBlank { "فارسی" },
                url = subUrl,
                mimeType = sub.mimeType?.trim().orEmpty().ifBlank { "text/vtt" },
                isDefault = sub.isDefault == true
            )
        }
        val mappedQualities = dto.qualities.orEmpty().mapIndexedNotNull { idx, q ->
            val qUrl = q.url?.trim().orEmpty()
            if (qUrl.isEmpty()) null
            else VideoQuality(
                id = q.id?.trim().orEmpty().ifBlank { "q_$idx" },
                label = q.label?.trim().orEmpty().ifBlank { if ((q.height ?: 0) > 0) "${q.height}p" else "Auto" },
                streamUrl = qUrl,
                width = (q.width ?: 0).coerceAtLeast(0),
                height = (q.height ?: 0).coerceAtLeast(0),
                bitrateBps = (q.bitrateBps ?: 0L).coerceAtLeast(0L),
                mimeType = q.mimeType?.trim().orEmpty()
            )
        }
        return PlaybackSource(
            videoId = safeId,
            streamUrl = safeUrl,
            mimeType = dto.mimeType?.trim().orEmpty().ifBlank { inferMimeType(safeUrl) },
            headers = dto.headers.orEmpty().filterKeys { it.isNotBlank() },
            expiresAtEpochMs = dto.expiresAtEpochMs?.takeIf { it > 0L },
            subtitles = mappedSubtitles,
            qualities = mappedQualities,
            isLive = dto.isLive == true,
            origin = origin
        )
    }

    fun toDto(progress: VideoProgress): VideoProgressDto = VideoProgressDto(
        videoId = progress.videoId,
        positionMs = progress.positionMs.coerceAtLeast(0L),
        durationMs = progress.durationMs.coerceAtLeast(0L),
        watchedPercent = progress.watchedPercent.coerceIn(0.0, 100.0),
        completed = progress.completed,
        updatedAtEpochMs = progress.updatedAtEpochMs
    )

    fun fromMediaItem(item: MediaItem): VideoItem {
        val rawUrl = item.embedUrl.ifBlank { item.sourceUrl }.trim()
        val tags = buildList {
            if (item.genreTag.isNotBlank()) add(item.genreTag.trim())
            if (item.instrumentTag.isNotBlank()) add(item.instrumentTag.trim())
        }.distinct()
        return VideoItem(
            id = item.id,
            mediaKey = item.id,
            titleKey = "video.${item.id}.title",
            descriptionKey = "video.${item.id}.description",
            posterUrl = item.thumbnailUrl.trim(),
            durationSec = 0L,
            isLive = item.mediaType.equals("LIVE", ignoreCase = true) ||
                (rawUrl.contains("live", ignoreCase = true) && rawUrl.endsWith(".m3u8", ignoreCase = true)),
            accessLevel = VideoAccessLevel.PUBLIC,
            accessPolicy = VideoAccessPolicy(VideoAccessLevel.PUBLIC, requiresSignedUrl = false),
            metadata = VideoMetadata(
                sectionKey = item.sourceSection.ifBlank { item.categoryId },
                category = item.genreTag,
                tags = tags,
                performer = "",
                publishedAtEpochMs = item.publishedAtMs,
                viewCount = item.viewCount,
                likeCount = item.likesCount.toLong(),
                sortOrder = item.sortOrder
            ),
            fallbackTitle = item.title,
            fallbackDescription = item.description,
            directPlaybackUrl = rawUrl,
            origin = VideoSourceOrigin.LOCAL_FALLBACK
        )
    }

    fun fromBargRizanArchive(video: BargRizanArchiveVideo): VideoItem = VideoItem(
        id = video.id,
        mediaKey = video.id,
        titleKey = "video.${video.id}.title",
        descriptionKey = "video.${video.id}.description",
        posterUrl = video.coverUrl.trim(),
        durationSec = 0L,
        isLive = false,
        accessLevel = VideoAccessLevel.PUBLIC,
        accessPolicy = VideoAccessPolicy(VideoAccessLevel.PUBLIC, requiresSignedUrl = false),
        metadata = VideoMetadata(
            sectionKey = "BARG_RIZAN",
            category = "آرشیو برگ‌ریزان",
            sortOrder = video.sortOrder,
            extra = if (video.createdAtText.isNotBlank()) mapOf("createdAtText" to video.createdAtText) else emptyMap()
        ),
        fallbackTitle = video.title,
        fallbackDescription = video.description,
        directPlaybackUrl = video.videoUrl.trim(),
        origin = VideoSourceOrigin.LOCAL_FALLBACK
    )

    fun fromBargRizanUnified(video: BargRizanUnifiedVideo): VideoItem {
        val tags = buildList {
            if (video.genreTag.isNotBlank()) add(video.genreTag.trim())
            if (video.instrumentTag.isNotBlank()) add(video.instrumentTag.trim())
        }.distinct()
        return VideoItem(
            id = video.id,
            mediaKey = video.videoKey.ifBlank { video.id },
            titleKey = "video.${video.id}.title",
            descriptionKey = "video.${video.id}.description",
            posterUrl = video.coverUrl.trim(),
            durationSec = 0L,
            isLive = video.mediaType.equals("LIVE", ignoreCase = true),
            accessLevel = VideoAccessLevel.PUBLIC,
            accessPolicy = VideoAccessPolicy(VideoAccessLevel.PUBLIC, requiresSignedUrl = false),
            metadata = VideoMetadata(
                sectionKey = "BARG_RIZAN",
                category = video.genreTag.ifBlank { "آرشیو برگ‌ریزان" },
                tags = tags,
                performer = "",
                publishedAtEpochMs = video.publishedAtMs,
                viewCount = video.viewCount,
                likeCount = video.likesCount.toLong(),
                sortOrder = video.sortOrder
            ),
            fallbackTitle = video.title,
            fallbackDescription = video.description,
            directPlaybackUrl = video.embedUrl.ifBlank { video.videoUrl }.trim(),
            origin = VideoSourceOrigin.LOCAL_FALLBACK
        )
    }

    fun parseVideoListJson(rawJson: String): List<VideoApiDto> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val array = root.optJSONArray("videos")
            ?: root.optJSONArray("items")
            ?: root.optJSONArray("data")
            ?: return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                array.optJSONObject(i)?.let { add(parseVideoObject(it)) }
            }
        }
    }

    fun parseVideoDetailJson(rawJson: String): VideoDetailDto? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val videoObj = root.optJSONObject("video") ?: root.optJSONObject("data") ?: root
        val playbackObj = root.optJSONObject("playback") ?: root.optJSONObject("playback_source")
        val dto = parseVideoObject(videoObj)
        val playback = playbackObj?.let(::parsePlaybackObject)
        return VideoDetailDto(video = dto, playback = playback)
    }

    fun parsePlaybackSourceJson(rawJson: String): VideoPlaybackSourceDto? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val payload = root.optJSONObject("playback")
            ?: root.optJSONObject("source")
            ?: root.optJSONObject("data")
            ?: root
        return parsePlaybackObject(payload)
    }

    private fun parseVideoObject(obj: JSONObject): VideoApiDto {
        val metaObj = obj.optJSONObject("metadata")
        val tagsArray = metaObj?.optJSONArray("tags") ?: obj.optJSONArray("tags")
        val extraObj = metaObj?.optJSONObject("extra")
        return VideoApiDto(
            id = obj.firstNonBlank("id", "video_id", "videoId"),
            mediaKey = obj.firstNonBlank("media_key", "mediaKey"),
            titleKey = obj.firstNonBlank("title_key", "titleKey"),
            title = obj.firstNonBlank("title"),
            descriptionKey = obj.firstNonBlank("description_key", "descriptionKey"),
            description = obj.firstNonBlank("description"),
            posterUrl = obj.firstNonBlank("poster_url", "posterUrl", "thumbnail_url", "thumbnailUrl", "cover_url"),
            durationSec = obj.firstPositiveLong("duration_sec", "durationSec", "duration"),
            isLive = obj.firstNullableBool("is_live", "isLive"),
            accessLevel = obj.firstNonBlank("access_level", "accessLevel"),
            requiresSignedUrl = obj.firstNullableBool("requires_signed_url", "requiresSignedUrl"),
            streamUrl = obj.firstNonBlank("stream_url", "streamUrl", "url", "video_url", "videoUrl"),
            metadata = VideoMetadataDto(
                sectionKey = metaObj?.firstNonBlank("section_key", "sectionKey")
                    ?: obj.firstNonBlank("section_key", "source_section", "section"),
                category = metaObj?.firstNonBlank("category") ?: obj.firstNonBlank("category"),
                tags = tagsArray?.toStringList(),
                performer = metaObj?.firstNonBlank("performer", "artist_name") ?: obj.firstNonBlank("performer", "artist_name"),
                publishedAtEpochMs = metaObj?.firstPositiveLong("published_at_epoch_ms", "publishedAtMs")
                    ?: obj.firstPositiveLong("published_at_epoch_ms", "publishedAtMs"),
                viewCount = metaObj?.firstPositiveLong("view_count", "viewsCount") ?: obj.firstPositiveLong("view_count", "viewsCount"),
                likeCount = metaObj?.firstPositiveLong("like_count", "likesCount") ?: obj.firstPositiveLong("like_count", "likesCount"),
                sortOrder = metaObj?.optLong("sort_order", obj.optLong("sort_order", 0L)),
                extra = extraObj?.toStringMap()
            )
        )
    }

    private fun parsePlaybackObject(obj: JSONObject): VideoPlaybackSourceDto {
        val headersObj = obj.optJSONObject("headers")
        val subsArr = obj.optJSONArray("subtitles")
        val qualArr = obj.optJSONArray("qualities")
        return VideoPlaybackSourceDto(
            videoId = obj.firstNonBlank("video_id", "videoId", "id"),
            streamUrl = obj.firstNonBlank("stream_url", "streamUrl", "url", "playback_url"),
            mimeType = obj.firstNonBlank("mime_type", "mimeType"),
            headers = headersObj?.toStringMap(),
            expiresAtEpochMs = obj.firstPositiveLong("expires_at_epoch_ms", "expiresAtEpochMs", "expires_at"),
            isLive = obj.firstNullableBool("is_live", "isLive"),
            subtitles = subsArr?.let { arr ->
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optJSONObject(i) ?: continue
                        add(
                            VideoSubtitleDto(
                                languageCode = s.firstNonBlank("lang", "language_code", "languageCode"),
                                label = s.firstNonBlank("label", "title"),
                                url = s.firstNonBlank("url", "src"),
                                mimeType = s.firstNonBlank("mime_type", "mimeType"),
                                isDefault = s.firstNullableBool("is_default", "default")
                            )
                        )
                    }
                }
            },
            qualities = qualArr?.let { arr ->
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val q = arr.optJSONObject(i) ?: continue
                        add(
                            VideoQualityDto(
                                id = q.firstNonBlank("id", "quality_id"),
                                label = q.firstNonBlank("label", "name"),
                                url = q.firstNonBlank("url", "stream_url", "streamUrl"),
                                width = q.optInt("width", 0).takeIf { it > 0 },
                                height = q.optInt("height", 0).takeIf { it > 0 },
                                bitrateBps = q.firstPositiveLong("bitrate_bps", "bitrateBps", "bitrate"),
                                mimeType = q.firstNonBlank("mime_type", "mimeType")
                            )
                        )
                    }
                }
            }
        )
    }

    internal fun inferMimeType(url: String): String {
        val clean = url.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".m3u8") -> "application/x-mpegURL"
            clean.endsWith(".mpd") -> "application/dash+xml"
            clean.endsWith(".webm") -> "video/webm"
            clean.endsWith(".mov") -> "video/quicktime"
            clean.contains("aparat.com") -> "text/html"
            else -> "video/mp4"
        }
    }

    private fun JSONObject.firstNonBlank(vararg keys: String): String? {
        for (key in keys) {
            if (!has(key) || isNull(key)) continue
            val value = optString(key, "").trim()
            if (value.isNotEmpty() && !value.equals("null", ignoreCase = true)) return value
        }
        return null
    }

    private fun JSONObject.firstPositiveLong(vararg keys: String): Long? {
        for (key in keys) {
            if (!has(key) || isNull(key)) continue
            val value = optLong(key, -1L)
            if (value >= 0L) return value
        }
        return null
    }

    private fun JSONObject.firstNullableBool(vararg keys: String): Boolean? {
        for (key in keys) {
            if (!has(key) || isNull(key)) continue
            return optBoolean(key)
        }
        return null
    }

    private fun JSONArray.toStringList(): List<String> = buildList(length()) {
        for (i in 0 until length()) {
            val value = optString(i, "").trim()
            if (value.isNotEmpty()) add(value)
        }
    }

    private fun JSONObject.toStringMap(): Map<String, String> = buildMap {
        val it = keys()
        while (it.hasNext()) {
            val k = it.next()
            if (!isNull(k)) put(k, optString(k, ""))
        }
    }
}
