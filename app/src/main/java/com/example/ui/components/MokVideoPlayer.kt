package com.example.ui.components

import com.example.ui.cms.MokText

import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.ui.cms.LocalMokCmsConfig
import com.example.ui.cms.resolveCmsDisplayText
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.video.modular.VideoPlaybackController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Provides the single shared [VideoPlaybackController] down the Compose hierarchy so
 * simultaneous playback across screens/tabs is prevented automatically.
 */
val LocalMokVideoPlaybackController = staticCompositionLocalOf<VideoPlaybackController?> { null }

private val sharedVideoOkHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
}

private fun formatVideoTime(ms: Long): String {
    val safeSec = (ms.coerceAtLeast(0L) / 1000L)
    val hrs = safeSec / 3600L
    val mins = (safeSec % 3600L) / 60L
    val secs = safeSec % 60L
    val raw = if (hrs > 0L) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
    return JalaliCalendar.toPersianDigits(raw)
}

/**
 * Professional progressive-streaming video player powered by AndroidX Media3 ExoPlayer:
 * - Starts playback immediately once ~1.5s is buffered (never waits for 100% download)
 * - Supports HTTP Range / 206 seeking via OkHttpDataSource with scoped auth headers
 * - Preserves natural portrait and landscape aspect ratios via RESIZE_MODE_FIT
 * - Always renders a sleek horizontal control bar that auto-hides during playback
 * - Supports volume/mute, -10s/+10s seek, live timeline scrubber, and seamless fullscreen
 */
@OptIn(UnstableApi::class)
@Composable
fun MokProgressiveVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
    authToken: String = "",
    isLiveStream: Boolean = false,
    autoPlay: Boolean = true,
    videoId: String = "",
    controller: VideoPlaybackController? = null,
    onWatchProgress: ((watchedMs: Long, durationMs: Long, percentWatched: Double) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val cmsConfig = LocalMokCmsConfig.current
    val activeController = controller ?: LocalMokVideoPlaybackController.current
    val resolvedVideoId = remember(videoId, videoUrl) {
        videoId.trim().ifBlank { "url_${videoUrl.trim().substringBefore('?').hashCode()}" }
    }

    val labelLoadingLive = resolveCmsDisplayText(cmsConfig, "video.player.loading_live", "در حال اتصال به پخش زنده...")
    val labelLoadingVod = resolveCmsDisplayText(cmsConfig, "video.player.loading_vod", "در حال آماده‌سازی پخش...")
    val labelErrorLive = resolveCmsDisplayText(
        cmsConfig,
        "video.player.error_live",
        "اتصال به جریان پخش زنده برقرار نشد. وضعیت شبکه را بررسی کرده و دوباره تلاش کنید."
    )
    val labelErrorVod = resolveCmsDisplayText(
        cmsConfig,
        "video.player.error_vod",
        "پخش آنلاین این ویدئو با وقفه مواجه شد. اتصال شبکه را بررسی کرده و دوباره تلاش کنید."
    )
    val labelRetry = resolveCmsDisplayText(cmsConfig, "video.player.retry", "تلاش مجدد")
    val labelResume = resolveCmsDisplayText(cmsConfig, "video.player.resume", "ادامه پخش")
    val labelPlay = resolveCmsDisplayText(cmsConfig, "video.player.play", "پخش")
    val labelPause = resolveCmsDisplayText(cmsConfig, "video.player.pause", "توقف")

    var effectiveVideoUrl by remember(videoUrl) { mutableStateOf(videoUrl.trim()) }
    var attemptedUrlRefresh by remember(videoUrl) { mutableStateOf(false) }
    var reloadKey by remember(videoUrl) { mutableIntStateOf(0) }
    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var isPlaying by remember(videoUrl) { mutableStateOf(autoPlay) }
    var isEnded by remember(videoUrl) { mutableStateOf(false) }
    var playbackError by remember(videoUrl) { mutableStateOf<String?>(null) }
    var currentPositionMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var durationMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var lastPositionMs by remember(videoUrl, resolvedVideoId, isLiveStream) {
        mutableLongStateOf(
            if (!isLiveStream) activeController?.getSavedPositionMs(resolvedVideoId) ?: 0L else 0L
        )
    }
    var bufferedPositionMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var isScrubbing by remember(videoUrl) { mutableStateOf(false) }
    var scrubFraction by remember(videoUrl) { mutableFloatStateOf(0f) }
    var volume by remember(videoUrl) { mutableFloatStateOf(1f) }
    var isMuted by remember(videoUrl) { mutableStateOf(false) }
    var showVolumeSlider by remember(videoUrl) { mutableStateOf(false) }
    var controlsVisible by remember(videoUrl) { mutableStateOf(true) }
    var controlsInteractionTick by remember(videoUrl) { mutableIntStateOf(0) }
    var isFullscreen by remember(videoUrl) { mutableStateOf(false) }
    var wasPlayingBeforePause by remember(videoUrl) { mutableStateOf(false) }
    var videoWidth by remember(videoUrl) { mutableIntStateOf(0) }
    var videoHeight by remember(videoUrl) { mutableIntStateOf(0) }

    val headers = remember(effectiveVideoUrl, authToken) {
        resolveVideoStreamHeaders(effectiveVideoUrl, authToken).orEmpty()
    }

    val exoPlayer = remember(context, effectiveVideoUrl, reloadKey, headers) {
        val httpFactory = OkHttpDataSource.Factory(sharedVideoOkHttpClient).apply {
            if (headers.isNotEmpty()) {
                setDefaultRequestProperties(headers)
            }
        }
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 5_000,
                /* maxBufferMs = */ 30_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 2_500
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .build()
            .apply {
                val uri = Uri.parse(effectiveVideoUrl.trim())
                val mediaItem = MediaItem.fromUri(uri)
                setMediaItem(mediaItem)
                this.volume = if (isMuted) 0f else volume
                if (!isLiveStream && lastPositionMs > 1_000L) {
                    seekTo(lastPositionMs)
                }
                playWhenReady = autoPlay
                prepare()
            }
    }

    // Player listener, single-active-video registration & disposal
    DisposableEffect(exoPlayer, activeController, resolvedVideoId) {
        activeController?.registerPlayerHandle(resolvedVideoId) {
            runCatching { exoPlayer.pause() }
        }
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        isBuffering = true
                        isEnded = false
                        activeController?.onBuffering(resolvedVideoId, exoPlayer.currentPosition)
                    }
                    Player.STATE_READY -> {
                        isBuffering = false
                        isEnded = false
                        val dur = exoPlayer.duration
                        if (dur != C.TIME_UNSET && dur > 0L) durationMs = dur
                        activeController?.onReady(resolvedVideoId, if (dur != C.TIME_UNSET) dur else 0L)
                    }
                    Player.STATE_ENDED -> {
                        isBuffering = false
                        isPlaying = false
                        isEnded = true
                        controlsVisible = true
                        activeController?.onEnded(resolvedVideoId, durationMs)
                    }
                    Player.STATE_IDLE -> Unit
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    playbackError = null
                    isBuffering = false
                    activeController?.onPlaying(resolvedVideoId, exoPlayer.currentPosition, durationMs)
                } else if (!isEnded && !isBuffering && playbackError == null) {
                    activeController?.onPaused(resolvedVideoId, exoPlayer.currentPosition, durationMs, isLiveStream)
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (pos > 0L) lastPositionMs = pos
                if (!attemptedUrlRefresh && activeController != null) {
                    attemptedUrlRefresh = true
                    coroutineScope.launch {
                        val refreshed = activeController.refreshExpiredSource(resolvedVideoId, cmsConfig.locale)
                        if (refreshed != null && refreshed.streamUrl.isNotBlank() && refreshed.streamUrl != effectiveVideoUrl) {
                            effectiveVideoUrl = refreshed.streamUrl
                            playbackError = null
                            isBuffering = true
                            reloadKey++
                            return@launch
                        }
                        isBuffering = false
                        isPlaying = false
                        controlsVisible = true
                        val errMsg = if (isLiveStream) labelErrorLive else labelErrorVod
                        playbackError = errMsg
                        activeController.onError(
                            videoId = resolvedVideoId,
                            errorCode = error.errorCodeName,
                            message = errMsg,
                            retryable = true,
                            positionMs = pos,
                            isLive = isLiveStream
                        )
                    }
                    return
                }
                isBuffering = false
                isPlaying = false
                controlsVisible = true
                val errMsg = if (isLiveStream) labelErrorLive else labelErrorVod
                playbackError = errMsg
                activeController?.onError(
                    videoId = resolvedVideoId,
                    errorCode = error.errorCodeName,
                    message = errMsg,
                    retryable = true,
                    positionMs = pos,
                    isLive = isLiveStream
                )
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = runCatching { exoPlayer.currentPosition }.getOrDefault(0L)
            if (pos > 0L) lastPositionMs = pos
            activeController?.onPlayerDisposed(resolvedVideoId, pos, isLiveStream)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Lifecycle pause/resume
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    wasPlayingBeforePause = exoPlayer.isPlaying
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    if (pos > 0L) lastPositionMs = pos
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (wasPlayingBeforePause && playbackError == null) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Sync position, buffered progress, and optional watch telemetry
    LaunchedEffect(exoPlayer, onWatchProgress != null) {
        val callback = onWatchProgress
        var accumulatedWatchedMs = 0L
        var lastTickPosMs = -1L
        while (true) {
            delay(400L)
            val pos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
            val dur = runCatching {
                val d = exoPlayer.duration
                if (d == C.TIME_UNSET || d < 0L) 0L else d
            }.getOrDefault(0L)
            val buf = runCatching { exoPlayer.bufferedPosition.coerceAtLeast(0L) }.getOrDefault(0L)
            if (!isScrubbing) currentPositionMs = pos
            if (dur > 0L) durationMs = dur
            bufferedPositionMs = buf
            if (pos > 0L) lastPositionMs = pos

            if (callback != null && exoPlayer.isPlaying) {
                val delta = if (lastTickPosMs in 0L until pos) {
                    (pos - lastTickPosMs).coerceAtMost(2_000L)
                } else {
                    400L
                }
                accumulatedWatchedMs += delta
                lastTickPosMs = pos
                val pct = if (dur > 0L) {
                    ((maxOf(accumulatedWatchedMs, pos).toDouble() / dur.toDouble()) * 100.0).coerceIn(0.0, 100.0)
                } else 0.0
                callback(accumulatedWatchedMs, dur, pct)
            } else {
                lastTickPosMs = -1L
            }
        }
    }

    // Auto-hide controls after 3.5s during active playback
    LaunchedEffect(controlsVisible, isPlaying, isScrubbing, showVolumeSlider, controlsInteractionTick) {
        if (controlsVisible && isPlaying && !isScrubbing && !showVolumeSlider && playbackError == null) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    val renderSurfaceAndControls: @Composable (Modifier, Boolean) -> Unit = { containerMod, fullMode ->
        Box(
            modifier = containerMod
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    controlsVisible = !controlsVisible
                    controlsInteractionTick++
                }
                .testTag(if (fullMode) "mok_video_player_fullscreen_box" else "mok_video_player_box"),
            contentAlignment = Alignment.Center
        ) {
            if (playbackError == null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.BLACK)
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            player = exoPlayer
                        }
                    },
                    update = { playerView ->
                        if (playerView.player !== exoPlayer) {
                            playerView.player = exoPlayer
                        }
                        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Clean progressive loading indicator (no misleading 100% buffering text)
            if (isBuffering && playbackError == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("video_player_buffering_indicator")
                ) {
                    CircularProgressIndicator(
                        color = GoldAccent,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(38.dp)
                    )
                    MokText(
                        text = if (isLiveStream) labelLoadingLive else labelLoadingVod,
                        color = WarmWhite,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Error state with resume/retry
            if (playbackError != null) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(34.dp)
                    )
                    MokText(
                        text = playbackError.orEmpty(),
                        color = WarmWhite,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            playbackError = null
                            isBuffering = true
                            reloadKey++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_player_retry_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        MokText(
                            text = if (!isLiveStream && lastPositionMs > 1_000L) labelResume else labelRetry,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            // Center Play/Pause overlay (visible when controls are shown and not buffering/error)
            AnimatedVisibility(
                visible = controlsVisible && playbackError == null && !isBuffering,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("video_player_center_play_pause_btn")
                ) {
                    IconButton(
                        onClick = {
                            controlsInteractionTick++
                            when {
                                isEnded -> {
                                    exoPlayer.seekTo(0L)
                                    exoPlayer.play()
                                }
                                exoPlayer.isPlaying -> exoPlayer.pause()
                                else -> exoPlayer.play()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) labelPause else labelPlay,
                            tint = GoldLight,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Always-horizontal bottom control bar (regardless of portrait/landscape video orientation)
            AnimatedVisibility(
                visible = controlsVisible && playbackError == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                                )
                            )
                            .then(if (fullMode) Modifier.safeDrawingPadding() else Modifier)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("video_player_controls_bar")
                    ) {
                        // Timeline slider (hidden for live streams with unknown duration)
                        if (!isLiveStream && durationMs > 0L) {
                            val currentFrac = if (isScrubbing) {
                                scrubFraction
                            } else {
                                (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            }
                            Slider(
                                value = currentFrac,
                                onValueChange = { frac ->
                                    isScrubbing = true
                                    scrubFraction = frac
                                    currentPositionMs = (frac * durationMs).toLong()
                                    controlsInteractionTick++
                                },
                                onValueChangeFinished = {
                                    val seekTarget = (scrubFraction * durationMs).toLong().coerceIn(0L, durationMs)
                                    exoPlayer.seekTo(seekTarget)
                                    lastPositionMs = seekTarget
                                    isScrubbing = false
                                    controlsInteractionTick++
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = GoldAccent,
                                    activeTrackColor = GoldAccent,
                                    inactiveTrackColor = WarmWhite.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .testTag("video_player_seek_slider")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        controlsInteractionTick++
                                        if (isEnded) {
                                            exoPlayer.seekTo(0L)
                                            exoPlayer.play()
                                        } else if (exoPlayer.isPlaying) {
                                            exoPlayer.pause()
                                        } else {
                                            exoPlayer.play()
                                        }
                                    },
                                    modifier = Modifier.testTag("video_player_play_pause_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) labelPause else labelPlay,
                                        tint = WarmWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                if (!isLiveStream) {
                                    IconButton(
                                        onClick = {
                                            controlsInteractionTick++
                                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                            exoPlayer.seekTo(target)
                                            currentPositionMs = target
                                        },
                                        modifier = Modifier.testTag("video_player_rewind_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Replay10,
                                            contentDescription = "۱۰ ثانیه عقب",
                                            tint = WarmWhite,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            controlsInteractionTick++
                                            val maxDur = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                                            val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                                            exoPlayer.seekTo(target)
                                            currentPositionMs = target
                                        },
                                        modifier = Modifier.testTag("video_player_forward_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Forward10,
                                            contentDescription = "۱۰ ثانیه جلو",
                                            tint = WarmWhite,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                val timeLabel = if (isLiveStream) {
                                    "زنده"
                                } else {
                                    "${formatVideoTime(currentPositionMs)} / ${formatVideoTime(durationMs)}"
                                }
                                MokText(
                                    text = timeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLiveStream) GoldLight else WarmWhite.copy(alpha = 0.92f),
                                    modifier = Modifier.padding(start = 2.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (showVolumeSlider) {
                                    Slider(
                                        value = if (isMuted) 0f else volume,
                                        onValueChange = { v ->
                                            volume = v
                                            isMuted = v <= 0.01f
                                            exoPlayer.volume = v
                                            controlsInteractionTick++
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = GoldLight,
                                            activeTrackColor = GoldLight,
                                            inactiveTrackColor = WarmWhite.copy(alpha = 0.3f)
                                        ),
                                        modifier = Modifier
                                            .width(68.dp)
                                            .height(24.dp)
                                            .testTag("video_player_volume_slider")
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        controlsInteractionTick++
                                        if (showVolumeSlider) {
                                            isMuted = !isMuted
                                            exoPlayer.volume = if (isMuted) 0f else volume.coerceAtLeast(0.2f)
                                        } else {
                                            isMuted = !isMuted
                                            exoPlayer.volume = if (isMuted) 0f else volume.coerceAtLeast(0.2f)
                                            showVolumeSlider = true
                                        }
                                    },
                                    modifier = Modifier.testTag("video_player_mute_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isMuted || volume <= 0.01f) {
                                            Icons.AutoMirrored.Filled.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = if (isMuted) "فعال کردن صدا" else "بی‌صدا کردن",
                                        tint = WarmWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        controlsInteractionTick++
                                        showVolumeSlider = false
                                        isFullscreen = !fullMode
                                    },
                                    modifier = Modifier.testTag("video_player_fullscreen_btn")
                                ) {
                                    Icon(
                                        imageVector = if (fullMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                        contentDescription = if (fullMode) "خروج از تمام‌صفحه" else "پخش تمام‌صفحه",
                                        tint = GoldLight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtle buffered indicator line when controls are hidden during buffering
            if (!isLiveStream && durationMs > 0L && bufferedPositionMs > 0L && !controlsVisible && playbackError == null) {
                val bufFrac = (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val posFrac = (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(WarmWhite.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(bufFrac)
                            .height(2.dp)
                            .background(WarmWhite.copy(alpha = 0.45f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(posFrac)
                            .height(2.dp)
                            .background(GoldAccent)
                    )
                }
            }
        }
    }

    if (!isFullscreen) {
        renderSurfaceAndControls(modifier, false)
    } else {
        // Placeholder keeps layout height steady while fullscreen Dialog owns the shared ExoPlayer
        Box(modifier = modifier.background(Color.Black))
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val dialogView = LocalView.current
            val hostActivity = remember(context) { context.findMokActivity() }
            DisposableEffect(dialogView, hostActivity) {
                val window = (dialogView.parent as? DialogWindowProvider)?.window
                val previousOrientation = hostActivity?.requestedOrientation
                val previousCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window?.attributes?.layoutInDisplayCutoutMode
                } else null
                if (window != null) {
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    window.setBackgroundDrawableResource(android.R.color.black)
                    @Suppress("DEPRECATION")
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val lp = window.attributes
                        lp.layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        window.attributes = lp
                    }
                    val controller = WindowInsetsControllerCompat(window, dialogView)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
                hostActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                onDispose {
                    if (window != null) {
                        WindowInsetsControllerCompat(window, dialogView)
                            .show(WindowInsetsCompat.Type.systemBars())
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && previousCutoutMode != null) {
                            val lp = window.attributes
                            lp.layoutInDisplayCutoutMode = previousCutoutMode
                            window.attributes = lp
                        }
                    }
                    if (hostActivity != null && previousOrientation != null) {
                        hostActivity.requestedOrientation = previousOrientation
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                renderSurfaceAndControls(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    true
                )
            }
        }
    }
}
