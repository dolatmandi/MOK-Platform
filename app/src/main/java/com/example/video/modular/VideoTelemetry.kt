package com.example.video.modular

/**
 * Lightweight, toggleable video telemetry.
 *
 * Security invariant: telemetry records ONLY non-PII diagnostic fields.
 * Signed URLs, query strings, bearer tokens, Authorization headers, and user identifiers
 * are strictly excluded / sanitized before dispatch.
 */
data class VideoTelemetryEvent(
    val eventName: String,
    val videoId: String,
    val sourceType: String,
    val playbackState: String,
    val errorCode: String? = null,
    val retryable: Boolean? = null,
    val firstFrameTimeMs: Long? = null,
    val bufferingDurationMs: Long? = null,
    val playbackStartTimeMs: Long? = null,
    val quality: String? = null,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

interface VideoTelemetrySink {
    fun record(event: VideoTelemetryEvent)
}

object NoOpVideoTelemetrySink : VideoTelemetrySink {
    override fun record(event: VideoTelemetryEvent) = Unit
}

class InMemoryVideoTelemetrySink(
    private val maxEvents: Int = 200
) : VideoTelemetrySink {
    private val lock = Any()
    private val buffer = ArrayDeque<VideoTelemetryEvent>()

    override fun record(event: VideoTelemetryEvent) {
        synchronized(lock) {
            if (buffer.size >= maxEvents) {
                buffer.removeFirst()
            }
            buffer.addLast(event)
        }
    }

    fun snapshot(): List<VideoTelemetryEvent> = synchronized(lock) { buffer.toList() }

    fun clear() = synchronized(lock) { buffer.clear() }
}

class VideoTelemetry(
    @Volatile var enabled: Boolean = VideoModuleConfig.TELEMETRY_ENABLED,
    @Volatile var sink: VideoTelemetrySink = NoOpVideoTelemetrySink
) {
    private val urlOrQueryRegex = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val bearerRegex = Regex("""Bearer\s+[A-Za-z0-9\-._~+/=]+""", RegexOption.IGNORE_CASE)
    private val tokenParamRegex = Regex("""(token|sig|signature|auth|key|expires)=[^&\s]+""", RegexOption.IGNORE_CASE)

    fun recordState(
        videoId: String,
        origin: VideoSourceOrigin,
        state: PlaybackState,
        firstFrameTimeMs: Long? = null,
        bufferingDurationMs: Long? = null,
        playbackStartTimeMs: Long? = null,
        quality: String? = null
    ) {
        if (!enabled) return
        val stateName = when (state) {
            PlaybackState.Idle -> "idle"
            is PlaybackState.Loading -> "loading"
            is PlaybackState.Buffering -> "buffering"
            is PlaybackState.Ready -> "ready"
            is PlaybackState.Playing -> "playing"
            is PlaybackState.Paused -> "paused"
            is PlaybackState.Ended -> "ended"
            is PlaybackState.Error -> "error"
        }
        val errCode = (state as? PlaybackState.Error)?.errorCode?.let(::sanitizeField)
        val retryable = (state as? PlaybackState.Error)?.retryable
        sink.record(
            VideoTelemetryEvent(
                eventName = "video_playback_state",
                videoId = sanitizeField(videoId),
                sourceType = origin.name.lowercase(),
                playbackState = stateName,
                errorCode = errCode,
                retryable = retryable,
                firstFrameTimeMs = firstFrameTimeMs?.takeIf { it >= 0L },
                bufferingDurationMs = bufferingDurationMs?.takeIf { it >= 0L },
                playbackStartTimeMs = playbackStartTimeMs?.takeIf { it >= 0L },
                quality = quality?.let(::sanitizeField)
            )
        )
    }

    /**
     * Strips URLs, signed query strings, bearer tokens, and auth parameters from any text
     * before storing in telemetry or diagnostic summaries.
     */
    fun sanitizeField(raw: String): String {
        val noUrls = urlOrQueryRegex.replace(raw, "[redacted_url]")
        val noBearer = bearerRegex.replace(noUrls, "Bearer [redacted]")
        return tokenParamRegex.replace(noBearer) { m -> "${m.groupValues[1]}=[redacted]" }
            .take(120)
    }
}
