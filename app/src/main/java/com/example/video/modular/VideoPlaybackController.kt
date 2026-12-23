package com.example.video.modular

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Single centralized VOD playback controller for MOK.
 *
 * Responsibilities:
 * - Guarantees only ONE active video plays at a time across tabs/screens via [activeVideoId].
 * - Cancels stale in-flight resolution jobs on rapid video switching using a monotonic generation token.
 * - Preserves per-video playback position for VOD resume across exits/re-entries (never for live streams).
 * - Automatically refreshes expiring signed URLs via [VideoRepository.resolvePlaybackSource].
 * - Publishes standardized [PlaybackState] via [StateFlow] and sanitized [VideoTelemetry] events.
 * - Remains 100% independent of LiveKit (`LiveVideoRoomManager`).
 */
class VideoPlaybackController(
    private val repository: VideoRepository,
    private val telemetry: VideoTelemetry = VideoTelemetry(),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _activeVideoId = MutableStateFlow<String?>(null)
    val activeVideoId: StateFlow<String?> = _activeVideoId.asStateFlow()

    private val _activeSource = MutableStateFlow<PlaybackSource?>(null)
    val activeSource: StateFlow<PlaybackSource?> = _activeSource.asStateFlow()

    private val savedPositionsMs = ConcurrentHashMap<String, Long>()
    private val activePauseCallbacks = ConcurrentHashMap<String, () -> Unit>()
    private val generation = AtomicLong(0L)

    @Volatile
    private var resolveJob: Job? = null

    @Volatile
    private var activeOrigin: VideoSourceOrigin = VideoSourceOrigin.LOCAL_FALLBACK

    @Volatile
    private var loadStartedAtMs: Long = 0L

    @Volatile
    private var bufferingStartedAtMs: Long = 0L

    fun registerPlayerHandle(videoId: String, pauseAction: () -> Unit) {
        if (videoId.isBlank()) return
        // Ensure any other active player pauses immediately so audio never overlaps.
        val currentActive = _activeVideoId.value
        if (currentActive != null && currentActive != videoId) {
            pauseOtherPlayers(exceptVideoId = videoId)
        }
        activePauseCallbacks[videoId] = pauseAction
        _activeVideoId.value = videoId
    }

    fun unregisterPlayerHandle(videoId: String) {
        activePauseCallbacks.remove(videoId)
        if (_activeVideoId.value == videoId) {
            _activeVideoId.value = null
            _activeSource.value = null
            _playbackState.value = PlaybackState.Idle
        }
    }

    fun pauseOtherPlayers(exceptVideoId: String) {
        activePauseCallbacks.forEach { (id, pauseFn) ->
            if (id != exceptVideoId) {
                runCatching { pauseFn() }
            }
        }
    }

    fun getSavedPositionMs(videoId: String): Long =
        savedPositionsMs[videoId]?.coerceAtLeast(0L) ?: 0L

    fun savePosition(videoId: String, positionMs: Long, isLive: Boolean) {
        if (isLive || videoId.isBlank()) return
        if (positionMs > 0L) {
            savedPositionsMs[videoId] = positionMs
        }
    }

    /**
     * Resolves playback source for [videoId] while cancelling any prior in-flight switch.
     */
    fun selectAndLoad(
        scope: CoroutineScope,
        videoId: String,
        locale: String = VideoModuleConfig.DEFAULT_LOCALE,
        forceRefresh: Boolean = false
    ): Job {
        pauseOtherPlayers(exceptVideoId = videoId)
        resolveJob?.cancel()
        val reqGen = generation.incrementAndGet()
        _activeVideoId.value = videoId
        loadStartedAtMs = clockMs()
        transitionTo(videoId, PlaybackState.Loading(videoId))

        val job = scope.launch {
            try {
                val result = repository.resolvePlaybackSource(
                    videoId = videoId,
                    locale = locale,
                    forceRefresh = forceRefresh
                )
                // Guard against stale async completion after a rapid video switch.
                if (reqGen != generation.get()) return@launch

                activeOrigin = result.origin
                val source = result.data
                if (source != null) {
                    _activeSource.value = source
                    transitionTo(videoId, PlaybackState.Ready(videoId, origin = result.origin))
                } else {
                    val err = result.warningError ?: VideoPlaybackError(
                        errorCode = "SOURCE_UNAVAILABLE",
                        message = "Playback source is unavailable.",
                        retryable = true
                    )
                    transitionTo(
                        videoId,
                        PlaybackState.Error(
                            errorCode = err.errorCode,
                            message = err.message,
                            retryable = err.retryable
                        )
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                if (reqGen != generation.get()) return@launch
                transitionTo(
                    videoId,
                    PlaybackState.Error(
                        errorCode = "RESOLVE_FAILED",
                        message = "Unable to prepare video playback.",
                        retryable = true
                    )
                )
            }
        }
        resolveJob = job
        return job
    }

    /**
     * Re-resolves a fresh playback source bypassing cache (used when a signed URL expires mid-session).
     */
    suspend fun refreshExpiredSource(
        videoId: String,
        locale: String = VideoModuleConfig.DEFAULT_LOCALE
    ): PlaybackSource? {
        val result = repository.resolvePlaybackSource(
            videoId = videoId,
            locale = locale,
            forceRefresh = true
        )
        activeOrigin = result.origin
        val fresh = result.data
        if (fresh != null && _activeVideoId.value == videoId) {
            _activeSource.value = fresh
        }
        return fresh
    }

    fun pickQualityFallback(source: PlaybackSource, failedQualityId: String?): VideoQuality? =
        source.fallbackQualityAfter(failedQualityId)

    fun onBuffering(videoId: String, positionMs: Long = 0L) {
        if (_activeVideoId.value != videoId) return
        if (bufferingStartedAtMs == 0L) bufferingStartedAtMs = clockMs()
        transitionTo(videoId, PlaybackState.Buffering(videoId, positionMs.coerceAtLeast(0L)))
    }

    fun onReady(videoId: String, durationMs: Long = 0L, origin: VideoSourceOrigin = activeOrigin) {
        if (_activeVideoId.value != videoId) return
        activeOrigin = origin
        val bufferingDur = takeBufferingDurationMs()
        transitionTo(
            videoId = videoId,
            newState = PlaybackState.Ready(videoId, durationMs.coerceAtLeast(0L), origin),
            bufferingDurationMs = bufferingDur
        )
    }

    fun onPlaying(videoId: String, positionMs: Long = 0L, durationMs: Long = 0L, quality: String? = null) {
        if (_activeVideoId.value != videoId) return
        val firstFrameMs = if (loadStartedAtMs > 0L) {
            (clockMs() - loadStartedAtMs).coerceAtLeast(0L).also { loadStartedAtMs = 0L }
        } else null
        val bufferingDur = takeBufferingDurationMs()
        transitionTo(
            videoId = videoId,
            newState = PlaybackState.Playing(videoId, positionMs.coerceAtLeast(0L), durationMs.coerceAtLeast(0L)),
            firstFrameTimeMs = firstFrameMs,
            bufferingDurationMs = bufferingDur,
            playbackStartTimeMs = clockMs(),
            quality = quality
        )
    }

    fun onPaused(videoId: String, positionMs: Long, durationMs: Long, isLive: Boolean) {
        savePosition(videoId, positionMs, isLive)
        if (_activeVideoId.value != videoId) return
        transitionTo(videoId, PlaybackState.Paused(videoId, positionMs.coerceAtLeast(0L), durationMs.coerceAtLeast(0L)))
    }

    fun onEnded(videoId: String, durationMs: Long = 0L) {
        savedPositionsMs.remove(videoId)
        if (_activeVideoId.value != videoId) return
        transitionTo(videoId, PlaybackState.Ended(videoId, durationMs.coerceAtLeast(0L)))
    }

    fun onError(videoId: String, errorCode: String, message: String, retryable: Boolean, positionMs: Long = 0L, isLive: Boolean = false) {
        savePosition(videoId, positionMs, isLive)
        if (_activeVideoId.value != videoId) return
        transitionTo(
            videoId,
            PlaybackState.Error(
                errorCode = errorCode,
                message = message,
                retryable = retryable
            )
        )
    }

    fun onPlayerDisposed(videoId: String, positionMs: Long, isLive: Boolean) {
        savePosition(videoId, positionMs, isLive)
        unregisterPlayerHandle(videoId)
    }

    fun releaseActive() {
        resolveJob?.cancel()
        resolveJob = null
        generation.incrementAndGet()
        activePauseCallbacks.values.forEach { runCatching { it() } }
        activePauseCallbacks.clear()
        _activeVideoId.value = null
        _activeSource.value = null
        _playbackState.value = PlaybackState.Idle
    }

    private fun takeBufferingDurationMs(): Long? {
        val started = bufferingStartedAtMs
        if (started <= 0L) return null
        bufferingStartedAtMs = 0L
        return (clockMs() - started).coerceAtLeast(0L)
    }

    private fun transitionTo(
        videoId: String,
        newState: PlaybackState,
        firstFrameTimeMs: Long? = null,
        bufferingDurationMs: Long? = null,
        playbackStartTimeMs: Long? = null,
        quality: String? = null
    ) {
        _playbackState.value = newState
        telemetry.recordState(
            videoId = videoId,
            origin = activeOrigin,
            state = newState,
            firstFrameTimeMs = firstFrameTimeMs,
            bufferingDurationMs = bufferingDurationMs,
            playbackStartTimeMs = playbackStartTimeMs,
            quality = quality
        )
    }
}
