package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight

/**
 * Lightweight, silent, looping background video component with center-crop scaling,
 * lifecycle pause/resume/release, instant poster fallback, and contrast scrim overlay.
 */
@Composable
fun LoopingVideoBackground(
    @RawRes videoResId: Int,
    @DrawableRes fallbackImageRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    scrimBrush: Brush = Brush.verticalGradient(
        colors = listOf(
            MokMidnight.copy(alpha = 0.62f),
            MokDeepNavy.copy(alpha = 0.56f),
            MokMidnight.copy(alpha = 0.84f)
        )
    ),
    videoAlpha: Float = 0.88f,
    testTagName: String = "video_background_layer",
    content: @Composable BoxScope.() -> Unit = {}
) {
    val isInPreviewOrRobolectric = LocalInspectionMode.current ||
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    var videoReady by remember(videoResId) { mutableStateOf(false) }
    var videoFailed by remember(videoResId) { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeMediaPlayer by remember(videoResId) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(lifecycleOwner, videoResId) {
        val observer = LifecycleEventObserver { _, event ->
            val mp = activeMediaPlayer ?: return@LifecycleEventObserver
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
                activeMediaPlayer?.stop()
                activeMediaPlayer?.release()
            }
            activeMediaPlayer = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MokMidnight)
            .testTag(testTagName)
    ) {
        // 1. Static poster / fallback image stays underneath until video draws cleanly
        Image(
            painter = painterResource(id = fallbackImageRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Hardware-backed silent looping TextureView player on Android runtime
        if (!isInPreviewOrRobolectric && !videoFailed) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        val textureView = this
                        alpha = videoAlpha
                        isOpaque = false
                        var videoWidth = 0
                        var videoHeight = 0

                        fun updateCenterCropTransform(viewW: Int, viewH: Int) {
                            if (viewW <= 0 || viewH <= 0 || videoWidth <= 0 || videoHeight <= 0) return
                            val sx = viewW.toFloat() / videoWidth.toFloat()
                            val sy = viewH.toFloat() / videoHeight.toFloat()
                            val maxScale = maxOf(sx, sy)
                            val scaledW = maxScale * videoWidth
                            val scaledH = maxScale * videoHeight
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

                            override fun onSurfaceTextureAvailable(
                                surfaceTexture: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                runCatching {
                                    val surface = Surface(surfaceTexture)
                                    activeSurface = surface
                                    val afd = ctx.resources.openRawResourceFd(videoResId)
                                    val mp = MediaPlayer().apply {
                                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                        afd.close()
                                        setSurface(surface)
                                        isLooping = true
                                        setVolume(0f, 0f)
                                        setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                                        setOnVideoSizeChangedListener { _, vw, vh ->
                                            videoWidth = vw
                                            videoHeight = vh
                                            updateCenterCropTransform(textureView.width, textureView.height)
                                        }
                                        setOnPreparedListener { prepared ->
                                            videoWidth = prepared.videoWidth
                                            videoHeight = prepared.videoHeight
                                            updateCenterCropTransform(textureView.width, textureView.height)
                                            prepared.start()
                                            videoReady = true
                                        }
                                        setOnErrorListener { _, _, _ ->
                                            videoFailed = true
                                            true
                                        }
                                        prepareAsync()
                                    }
                                    activeMediaPlayer = mp
                                }.onFailure {
                                    videoFailed = true
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(
                                surface: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                updateCenterCropTransform(width, height)
                            }

                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                runCatching {
                                    activeMediaPlayer?.stop()
                                    activeMediaPlayer?.release()
                                }
                                activeMediaPlayer = null
                                runCatching { activeSurface?.release() }
                                activeSurface = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                        }
                    }
                }
            )
        }

        // 3. Contrast & readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush)
        )

        // 4. Foreground screen content
        content()
    }
}
