package com.example.ui.components

import com.example.ui.cms.MokText

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppReleaseManifest
import com.example.data.model.ReleaseDownloadPhase
import com.example.data.model.ReleaseDownloadProgressState
import com.example.data.model.UpdateAudioSettings
import com.example.data.model.UpdateDisplayMode
import com.example.data.model.UpdateScreenCopy
import com.example.data.model.UpdateVideoSettings
import com.example.data.model.UpdateVideoSourceType
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.util.AppReleaseDownloader
import com.example.util.UrlUtils

enum class MokUpdatePreviewViewport(val labelFa: String) {
    MOBILE("نمای موبایل"),
    DESKTOP("نمای دسکتاپ")
}

enum class MokUpdateScreenPhase {
    IDLE,
    DOWNLOADING,
    SUCCESS,
    ERROR
}

fun resolveFullUpdateMediaUrl(rawUrl: String): String {
    val clean = rawUrl.trim()
    if (clean.isBlank()) return ""
    if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
        return clean
    }
    if (clean.startsWith("/")) {
        val base = com.example.auth.AdminAuthClient.baseUrlOrNull()
        if (!base.isNullOrBlank()) return "$base$clean"
    }
    return clean
}

@Composable
fun MokUpdateMediaBackground(
    video: UpdateVideoSettings,
    isDesktopViewport: Boolean,
    modifier: Modifier = Modifier
) {
    val isInPreviewOrRobolectric = LocalInspectionMode.current ||
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    val displayMode = if (isDesktopViewport) video.parsedDesktopMode else video.parsedMobileMode
    val contentScale = if (displayMode == UpdateDisplayMode.CONTAIN) ContentScale.Fit else ContentScale.Crop
    val rawResId = when (video.parsedSourceType) {
        UpdateVideoSourceType.BUILTIN_AUTUMN -> R.raw.bg_autumn_forest_mok
        else -> R.raw.bg_piano_mok
    }
    val remoteUrl = remember(video.sourceType, video.url) {
        when (video.parsedSourceType) {
            UpdateVideoSourceType.BUILTIN_ATTACHED,
            UpdateVideoSourceType.UPLOADED_URL -> resolveFullUpdateMediaUrl(video.url)
            else -> ""
        }
    }
    val posterUrl = remember(video.posterUrl) { resolveFullUpdateMediaUrl(video.posterUrl) }
    val sourceKey = remember(video.sourceType, remoteUrl, displayMode) { "${video.sourceType}|$remoteUrl|${displayMode.key}" }

    var videoReady by remember(sourceKey) { mutableStateOf(false) }
    var videoFailed by remember(sourceKey) { mutableStateOf(false) }
    var activePlayer by remember(sourceKey) { mutableStateOf<MediaPlayer?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, sourceKey) {
        val observer = LifecycleEventObserver { _, event ->
            val mp = activePlayer ?: return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> if (mp.isPlaying) mp.pause()
                    Lifecycle.Event.ON_RESUME -> if (videoReady && !mp.isPlaying) mp.start()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                activePlayer?.stop()
                activePlayer?.release()
            }
            activePlayer = null
        }
    }

    val scrimAlpha = video.scrimOpacity.coerceIn(0f, 0.92f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MokMidnight)
    ) {
        if (posterUrl.isNotBlank()) {
            AsyncImage(
                model = posterUrl,
                contentDescription = "تصویر پس‌زمینه به‌روزرسانی MOK",
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val fallbackPoster = if (video.parsedSourceType == UpdateVideoSourceType.BUILTIN_AUTUMN) {
                R.drawable.bg_autumn_forest_mok_poster
            } else {
                R.drawable.bg_piano_mok_poster
            }
            Image(
                painter = painterResource(id = fallbackPoster),
                contentDescription = "پس‌زمینه به‌روزرسانی MOK",
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isInPreviewOrRobolectric && !videoFailed) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        val tv = this
                        isOpaque = false
                        var vw = 0
                        var vh = 0
                        fun applyScale(viewW: Int, viewH: Int) {
                            if (viewW <= 0 || viewH <= 0 || vw <= 0 || vh <= 0) return
                            val sx = viewW.toFloat() / vw.toFloat()
                            val sy = viewH.toFloat() / vh.toFloat()
                            val scale = if (displayMode == UpdateDisplayMode.CONTAIN) minOf(sx, sy) else maxOf(sx, sy)
                            val scaledW = scale * vw
                            val scaledH = scale * vh
                            val dx = (viewW - scaledW) / 2f
                            val dy = (viewH - scaledH) / 2f
                            val matrix = Matrix().apply {
                                setScale(scaledW / viewW.toFloat(), scaledH / viewH.toFloat())
                                postTranslate(dx, dy)
                            }
                            setTransform(matrix)
                        }
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            private var activeSurface: Surface? = null
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                runCatching {
                                    val surface = Surface(st)
                                    activeSurface = surface
                                    val mp = MediaPlayer().apply {
                                        if (remoteUrl.isNotBlank()) {
                                            setDataSource(remoteUrl)
                                        } else {
                                            val afd = ctx.resources.openRawResourceFd(rawResId)
                                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                            afd.close()
                                        }
                                        setSurface(surface)
                                        isLooping = true
                                        setVolume(0f, 0f)
                                        setOnVideoSizeChangedListener { _, width, height ->
                                            vw = width
                                            vh = height
                                            applyScale(tv.width, tv.height)
                                        }
                                        setOnPreparedListener { prepared ->
                                            vw = prepared.videoWidth
                                            vh = prepared.videoHeight
                                            applyScale(tv.width, tv.height)
                                            prepared.start()
                                            videoReady = true
                                        }
                                        setOnErrorListener { _, _, _ ->
                                            videoFailed = true
                                            true
                                        }
                                        prepareAsync()
                                    }
                                    activePlayer = mp
                                }.onFailure {
                                    videoFailed = true
                                }
                            }
                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                                applyScale(w, h)
                            }
                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                runCatching {
                                    activePlayer?.stop()
                                    activePlayer?.release()
                                }
                                activePlayer = null
                                runCatching { activeSurface?.release() }
                                activeSurface = null
                                return true
                            }
                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                        }
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MokMidnight.copy(alpha = (scrimAlpha + 0.08f).coerceAtMost(0.95f)),
                            MokDeepNavy.copy(alpha = scrimAlpha),
                            MokMidnight.copy(alpha = (scrimAlpha + 0.16f).coerceAtMost(0.96f))
                        )
                    )
                )
        )
    }
}

@Composable
private fun UpdateAudioPlayerEffect(
    audio: UpdateAudioSettings,
    isMuted: Boolean
) {
    val isInPreviewOrRobolectric = LocalInspectionMode.current ||
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    val audioUrl = remember(audio.url) { resolveFullUpdateMediaUrl(audio.url) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var player by remember(audioUrl, audio.enabled) { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(player, isMuted, audio.defaultVolume) {
        val vol = if (isMuted) 0f else audio.defaultVolume.coerceIn(0f, 1f)
        runCatching { player?.setVolume(vol, vol) }
    }

    DisposableEffect(audioUrl, audio.enabled, lifecycleOwner) {
        if (!isInPreviewOrRobolectric && audio.enabled && audioUrl.isNotBlank()) {
            runCatching {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(audioUrl)
                    isLooping = true
                    val vol = if (isMuted) 0f else audio.defaultVolume.coerceIn(0f, 1f)
                    setVolume(vol, vol)
                    setOnPreparedListener { it.start() }
                    setOnErrorListener { _, _, _ -> true }
                    prepareAsync()
                }
                player = mp
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            val mp = player ?: return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> if (mp.isPlaying) mp.pause()
                    Lifecycle.Event.ON_RESUME -> if (!mp.isPlaying && audio.enabled) mp.start()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                player?.stop()
                player?.release()
            }
            player = null
        }
    }
}

@Composable
fun MokUpdateScreenContent(
    video: UpdateVideoSettings,
    audio: UpdateAudioSettings,
    copy: UpdateScreenCopy,
    versionLabel: String,
    downloadUrl: String,
    isMandatory: Boolean,
    isPreviewMode: Boolean = false,
    isDesktopViewport: Boolean = false,
    initialProgress: Float = 0.62f,
    phase: MokUpdateScreenPhase = MokUpdateScreenPhase.DOWNLOADING,
    onStartDownload: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    onDismissLater: (() -> Unit)? = null,
    onOpenAdminSettings: (() -> Unit)? = null,
    manifest: AppReleaseManifest? = null,
    downloadState: ReleaseDownloadProgressState = ReleaseDownloadProgressState(),
    onDownloadVerifiedRelease: (() -> Unit)? = null,
    onOpenDownloads: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isMuted by remember(audio.enabled) { mutableStateOf(!audio.enabled) }
    var progress by remember(isPreviewMode, initialProgress) {
        mutableFloatStateOf(if (isPreviewMode) initialProgress.coerceIn(0f, 1f) else 0f)
    }
    var localPhase by remember(phase) { mutableStateOf(phase) }

    UpdateAudioPlayerEffect(audio = audio, isMuted = isMuted)

    val transition = rememberInfiniteTransition(label = "mok_update_pulse")
    val shimmerAlpha by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_alpha"
    )
    val useRealDownloadState = !isPreviewMode && downloadState.phase != ReleaseDownloadPhase.IDLE
    val effectivePhase = if (useRealDownloadState) {
        when (downloadState.phase) {
            ReleaseDownloadPhase.DOWNLOADING,
            ReleaseDownloadPhase.VERIFYING -> MokUpdateScreenPhase.DOWNLOADING
            ReleaseDownloadPhase.VERIFIED_READY -> MokUpdateScreenPhase.SUCCESS
            ReleaseDownloadPhase.FAILED -> MokUpdateScreenPhase.ERROR
            ReleaseDownloadPhase.IDLE -> localPhase
        }
    } else {
        localPhase
    }
    val targetBarProgress = when {
        effectivePhase == MokUpdateScreenPhase.SUCCESS -> 1f
        useRealDownloadState -> downloadState.progressFraction.coerceIn(0f, 1f)
        effectivePhase == MokUpdateScreenPhase.IDLE && !isPreviewMode -> 0f
        else -> progress.coerceIn(0f, 1f)
    }
    val animatedBarProgress by animateFloatAsState(
        targetValue = targetBarProgress,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "mok_update_progress"
    )
    val percentInt = (animatedBarProgress * 100f).roundToInt().coerceIn(0, 100)

    Box(modifier = modifier.fillMaxSize()) {
        MokUpdateMediaBackground(
            video = video,
            isDesktopViewport = isDesktopViewport,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle sound control in top corner when audio is enabled and available
        if (audio.enabled && audio.url.isNotBlank()) {
            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MokMidnight.copy(alpha = 0.55f))
                    .testTag("mok_update_audio_toggle")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "پخش موسیقی پس‌زمینه" else "قطع موسیقی پس‌زمینه",
                    tint = GoldLight,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = if (isDesktopViewport) 540.dp else 390.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MokMidnight.copy(alpha = 0.52f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.58f * shimmerAlpha)),
                modifier = Modifier.size(if (isDesktopViewport) 88.dp else 76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.mok_logo),
                        contentDescription = "لوگوی MOK",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .clip(CircleShape)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MokText(
                    text = copy.title.ifBlank { "MOK" },
                    fontSize = if (isDesktopViewport) 26.sp else 23.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 2.sp,
                    color = GoldLight
                )
                if (versionLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GoldAccent.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.45f))
                    ) {
                        MokText(
                            text = "نسخه $versionLabel",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = GoldLight,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            MokText(
                text = copy.mainMessage,
                fontSize = if (isDesktopViewport) 16.sp else 14.5.sp,
                lineHeight = if (isDesktopViewport) 27.sp else 24.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = 0.94f),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("mok_update_main_message")
            )

            if (copy.description.isNotBlank()) {
                MokText(
                    text = copy.description,
                    fontSize = 12.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }

            // Minimal Luxury Progress Bar with real 4-stage status feedback
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MokMidnight.copy(alpha = 0.54f),
                border = BorderStroke(0.9.dp, GoldAccent.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mok_update_progress_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val activeStageIndex = when {
                        effectivePhase == MokUpdateScreenPhase.SUCCESS -> 3
                        useRealDownloadState && downloadState.phase == ReleaseDownloadPhase.VERIFYING -> 2
                        effectivePhase == MokUpdateScreenPhase.DOWNLOADING -> 1
                        else -> 0
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusLabel = when {
                            useRealDownloadState && downloadState.phase == ReleaseDownloadPhase.VERIFYING ->
                                "در حال بررسی و نصب..."
                            useRealDownloadState && downloadState.phase == ReleaseDownloadPhase.VERIFIED_READY ->
                                "تکمیل شد • آماده نصب"
                            useRealDownloadState && downloadState.phase == ReleaseDownloadPhase.FAILED ->
                                downloadState.errorMessage.ifBlank { copy.errorText }
                            effectivePhase == MokUpdateScreenPhase.DOWNLOADING ->
                                copy.downloadingText.ifBlank { "در حال دریافت..." }
                            effectivePhase == MokUpdateScreenPhase.SUCCESS ->
                                copy.successText.ifBlank { "تکمیل شد" }
                            effectivePhase == MokUpdateScreenPhase.ERROR -> copy.errorText
                            else -> "آماده‌سازی..."
                        }
                        MokText(
                            text = statusLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = when (effectivePhase) {
                                MokUpdateScreenPhase.ERROR -> Color(0xFFFCA5A5)
                                MokUpdateScreenPhase.SUCCESS -> Color(0xFF86EFAC)
                                else -> Color.White.copy(alpha = 0.92f)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when (effectivePhase) {
                                MokUpdateScreenPhase.ERROR -> Color(0xFF7F1D1D).copy(alpha = 0.65f)
                                MokUpdateScreenPhase.SUCCESS -> Color(0xFF14532D).copy(alpha = 0.7f)
                                else -> GoldAccent.copy(alpha = 0.2f)
                            },
                            border = BorderStroke(
                                0.8.dp,
                                when (effectivePhase) {
                                    MokUpdateScreenPhase.ERROR -> Color(0xFFFCA5A5).copy(alpha = 0.55f)
                                    MokUpdateScreenPhase.SUCCESS -> Color(0xFF86EFAC).copy(alpha = 0.55f)
                                    else -> GoldAccent.copy(alpha = 0.6f)
                                }
                            )
                        ) {
                            MokText(
                                text = "$percentInt٪",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                color = when (effectivePhase) {
                                    MokUpdateScreenPhase.ERROR -> Color(0xFFFECACA)
                                    MokUpdateScreenPhase.SUCCESS -> Color(0xFFBBF7D0)
                                    else -> GoldLight
                                },
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                                    .testTag("mok_update_progress_percent")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        val barFraction = animatedBarProgress.coerceIn(0f, 1f)
                        if (barFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(barFraction)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            when (effectivePhase) {
                                                MokUpdateScreenPhase.ERROR -> listOf(Color(0xFFEF4444), Color(0xFFFCA5A5))
                                                MokUpdateScreenPhase.SUCCESS -> listOf(Color(0xFF22C55E), Color(0xFF86EFAC))
                                                else -> listOf(GoldAccent, GoldLight)
                                            }
                                        )
                                    )
                            )
                        }
                    }
                    val stageLabels = listOf("آماده‌سازی", "در حال دریافت", "بررسی و نصب", "تکمیل شد")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stageLabels.forEachIndexed { idx, stageTitle ->
                            val reached = effectivePhase != MokUpdateScreenPhase.ERROR && idx <= activeStageIndex
                            val isCurrent = effectivePhase != MokUpdateScreenPhase.ERROR && idx == activeStageIndex
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            when {
                                                effectivePhase == MokUpdateScreenPhase.ERROR && idx == activeStageIndex -> Color(0xFFFCA5A5)
                                                isCurrent -> GoldLight
                                                reached -> GoldAccent.copy(alpha = 0.72f)
                                                else -> Color.White.copy(alpha = 0.14f)
                                            }
                                        )
                                )
                                MokText(
                                    text = stageTitle,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = when {
                                        isCurrent -> GoldLight
                                        reached -> Color.White.copy(alpha = 0.82f)
                                        else -> Color.White.copy(alpha = 0.42f)
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (!isPreviewMode && (useRealDownloadState || manifest != null)) {
                        val metaLine = when {
                            useRealDownloadState && downloadState.phase == ReleaseDownloadPhase.DOWNLOADING && downloadState.totalBytes > 0L -> {
                                val doneMb = String.format(java.util.Locale.US, "%.1f", downloadState.bytesDownloaded / (1024.0 * 1024.0))
                                val totalMb = String.format(java.util.Locale.US, "%.1f", downloadState.totalBytes / (1024.0 * 1024.0))
                                "$doneMb از $totalMb مگابایت"
                            }
                            useRealDownloadState && downloadState.phase == ReleaseDownloadPhase.VERIFIED_READY ->
                                "امضای SHA-256 تأیید شد • ${downloadState.savedFileLabel}"
                            manifest != null && manifest.sha256.isNotBlank() ->
                                "حجم: ${manifest.sizeLabelFa} • SHA-256: ${manifest.shortSha256}"
                            else -> ""
                        }
                        if (metaLine.isNotBlank()) {
                            MokText(
                                text = metaLine,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mok_update_integrity_meta")
                            )
                        }
                    }
                    if (isPreviewMode) {
                        Slider(
                            value = progress,
                            onValueChange = { progress = it },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = GoldLight,
                                activeTrackColor = GoldAccent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isDownloadingOrVerifying = useRealDownloadState &&
                    (downloadState.phase == ReleaseDownloadPhase.DOWNLOADING || downloadState.phase == ReleaseDownloadPhase.VERIFYING)
                val isVerifiedReady = useRealDownloadState && downloadState.phase == ReleaseDownloadPhase.VERIFIED_READY

                Button(
                    onClick = {
                        if (isPreviewMode) {
                            localPhase = MokUpdateScreenPhase.DOWNLOADING
                            progress = if (progress >= 0.96f) 0.2f else (progress + 0.18f).coerceAtMost(1f)
                        } else if (isVerifiedReady) {
                            onOpenDownloads?.invoke() ?: AppReleaseDownloader.openSystemDownloads(context)
                        } else if (onDownloadVerifiedRelease != null && downloadUrl.isNotBlank()) {
                            onStartDownload?.invoke()
                            onDownloadVerifiedRelease()
                        } else {
                            localPhase = MokUpdateScreenPhase.DOWNLOADING
                            onStartDownload?.invoke()
                            if (downloadUrl.isNotBlank()) {
                                if (!UrlUtils.isSafeUpdateDownloadUrl(downloadUrl)) {
                                    localPhase = MokUpdateScreenPhase.ERROR
                                } else {
                                    runCatching {
                                        UrlUtils.downloadAppUpdate(
                                            context = context,
                                            rawUrl = downloadUrl,
                                            title = copy.title.ifBlank { "MOK" },
                                            versionName = versionLabel.ifBlank { "new" }
                                        )
                                    }.onFailure {
                                        localPhase = MokUpdateScreenPhase.ERROR
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isDownloadingOrVerifying,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVerifiedReady) Color(0xFF1F6F5B) else GoldAccent,
                        contentColor = if (isVerifiedReady) Color.White else MokMidnight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mok_update_primary_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    MokText(
                        text = when {
                            isVerifiedReady -> "باز کردن پوشه دانلودها"
                            downloadState.phase == ReleaseDownloadPhase.VERIFYING -> "در حال تأیید فایل..."
                            downloadState.phase == ReleaseDownloadPhase.DOWNLOADING -> "در حال دریافت ($percentInt٪)..."
                            effectivePhase == MokUpdateScreenPhase.ERROR -> copy.retryButtonText
                            else -> copy.primaryButtonText
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                if (onRetry != null && !isPreviewMode) {
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mok_update_recheck_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        MokText("بررسی مجدد وضعیت سرور", fontSize = 13.sp, fontWeight = FontWeight.Normal)
                    }
                }

                if (!isMandatory && onDismissLater != null && !isPreviewMode) {
                    OutlinedButton(
                        onClick = onDismissLater,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mok_update_later_button")
                    ) {
                        MokText(copy.laterButtonText, fontSize = 13.sp, fontWeight = FontWeight.Normal)
                    }
                }

                if (onOpenAdminSettings != null && !isPreviewMode) {
                    OutlinedButton(
                        onClick = onOpenAdminSettings,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.8.dp, GoldLight.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mok_update_admin_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        MokText("ورود به مرکز مدیریت به‌روزرسانی", fontSize = 12.5.sp, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
fun MokUpdateLivePreviewOverlay(
    video: UpdateVideoSettings,
    audio: UpdateAudioSettings,
    copy: UpdateScreenCopy,
    versionLabel: String,
    downloadUrl: String,
    onClose: () -> Unit
) {
    var viewport by remember { mutableStateOf(MokUpdatePreviewViewport.MOBILE) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060E1B))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("mok_update_preview_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Preview Toolbar (clearly indicates preview-only, zero impact on live users)
            Surface(
                color = MokDeepNavy,
                border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = viewport == MokUpdatePreviewViewport.MOBILE,
                            onClick = { viewport = MokUpdatePreviewViewport.MOBILE },
                            label = { MokText("موبایل", fontSize = 12.sp, fontWeight = FontWeight.Normal) },
                            leadingIcon = { Icon(Icons.Default.Smartphone, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldAccent,
                                selectedLabelColor = MokMidnight,
                                selectedLeadingIconColor = MokMidnight,
                                labelColor = Color.White,
                                iconColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mok_preview_mobile_chip")
                        )
                        FilterChip(
                            selected = viewport == MokUpdatePreviewViewport.DESKTOP,
                            onClick = { viewport = MokUpdatePreviewViewport.DESKTOP },
                            label = { MokText("دسکتاپ", fontSize = 12.sp, fontWeight = FontWeight.Normal) },
                            leadingIcon = { Icon(Icons.Default.Computer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldAccent,
                                selectedLabelColor = MokMidnight,
                                selectedLeadingIconColor = MokMidnight,
                                labelColor = Color.White,
                                iconColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mok_preview_desktop_chip")
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mok_preview_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "بستن پیش‌نمایش", tint = GoldLight)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(if (viewport == MokUpdatePreviewViewport.DESKTOP) 16.dp else 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val frameModifier = if (viewport == MokUpdatePreviewViewport.MOBILE) {
                    Modifier
                        .widthIn(max = 390.dp)
                        .fillMaxHeight()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                }
                Surface(
                    shape = RoundedCornerShape(if (viewport == MokUpdatePreviewViewport.MOBILE) 28.dp else 18.dp),
                    border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.45f)),
                    color = MokMidnight,
                    modifier = frameModifier
                ) {
                    MokUpdateScreenContent(
                        video = video,
                        audio = audio,
                        copy = copy,
                        versionLabel = versionLabel,
                        downloadUrl = downloadUrl,
                        isMandatory = false,
                        isPreviewMode = true,
                        isDesktopViewport = viewport == MokUpdatePreviewViewport.DESKTOP,
                        phase = MokUpdateScreenPhase.DOWNLOADING
                    )
                }
            }

            Surface(
                color = MokMidnight.copy(alpha = 0.92f),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = "حالت پیش‌نمایش آزمایشی — هیچ تغییری برای کاربران فعال نمی‌شود.",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = GoldLight.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 16.dp)
                )
            }
        }
    }
}
