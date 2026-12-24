package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import com.example.ui.cms.ProvideMokScreenScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.delay
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicInteger

enum class LiveTransitionMode(
    val minDurationMs: Long,
    val fadeOutMs: Int
) {
    ENTRY(minDurationMs = 4500L, fadeOutMs = 650),
    EXIT(minDurationMs = 3800L, fadeOutMs = 700)
}

private enum class TransitionPhase {
    PLAYING,
    WAITING_CONNECTION,
    FADING_OUT
}

private const val PEONY_ASSET_URL = "file:///android_asset/glow_garden_peonies.html"
private val WEBGL_PROBE_JS = """
    (function() {
      try {
        var c = document.createElement('canvas');
        return !!(window.WebGLRenderingContext && (c.getContext('webgl') || c.getContext('experimental-webgl')));
      } catch (e) {
        return false;
      }
    })();
""".trimIndent()

private val activeTransitionWebViews = AtomicInteger(0)

/**
 * Full-screen local-asset WebGL transition overlay for Live Room entry & exit.
 *
 * Security & Integrity notes:
 * - Renders bundled `app/src/main/assets/glow_garden_peonies.html` verbatim (zero modifications).
 * - Blocks all external network URLs, universal/file access, and JS bridges (`addJavascriptInterface`).
 * - Keeps WebView inside status/navigation bar safe insets at full alpha=1f during playback so the
 *   HTML's built-in `#sig` integrity check stays fully visible and unobstructed.
 * - Any subtle waiting indicator or action button is strictly anchored at the bottom center.
 * - Cleans up and destroys the WebView immediately upon completion, error, cancel, or lifecycle stop.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveRoomTransitionOverlay(
    mode: LiveTransitionMode,
    hallName: String = "",
    showMokBrandOverlay: Boolean = true,
    isConnectionReady: Boolean = true,
    hasConnectionError: Boolean = false,
    onCompleted: () -> Unit,
    onCancelled: () -> Unit = onCompleted,
    onErrorExit: () -> Unit = onCancelled,
    modifier: Modifier = Modifier
) {
    val currentOnCompleted by rememberUpdatedState(onCompleted)
    val currentOnCancelled by rememberUpdatedState(onCancelled)
    val currentOnErrorExit by rememberUpdatedState(onErrorExit)
    val currentReady by rememberUpdatedState(isConnectionReady)
    val currentError by rememberUpdatedState(hasConnectionError)

    var phase by remember(mode) { mutableStateOf(TransitionPhase.PLAYING) }
    var minDurationElapsed by remember(mode) { mutableStateOf(false) }
    var useFallback by remember(mode) { mutableStateOf(false) }
    var completedDispatched by remember(mode) { mutableStateOf(false) }
    var webViewRef by remember(mode) { mutableStateOf<WebView?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun safeDispatchComplete(action: () -> Unit) {
        if (!completedDispatched) {
            completedDispatched = true
            action()
        }
    }

    fun releaseWebView() {
        val wv = webViewRef ?: return
        webViewRef = null
        runCatching {
            wv.stopLoading()
            wv.onPause()
            wv.loadUrl("about:blank")
            wv.clearHistory()
            wv.removeAllViews()
            wv.destroy()
        }
        activeTransitionWebViews.updateAndGet { if (it > 0) it - 1 else 0 }
    }

    // Enforce single active transition WebView instance.
    val allowWebViewMount = remember(mode) {
        val count = activeTransitionWebViews.incrementAndGet()
        if (count == 1) {
            true
        } else {
            activeTransitionWebViews.decrementAndGet()
            false
        }
    }

    LaunchedEffect(allowWebViewMount) {
        if (!allowWebViewMount) {
            useFallback = true
        }
    }

    // Pause/resume WebView cleanly across backgrounding; destroy on ON_DESTROY or dispose.
    DisposableEffect(lifecycleOwner, mode) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> runCatching { webViewRef?.onPause() }
                Lifecycle.Event.ON_RESUME -> runCatching { webViewRef?.onResume() }
                Lifecycle.Event.ON_DESTROY -> releaseWebView()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (webViewRef != null) {
                releaseWebView()
            } else if (allowWebViewMount && !useFallback) {
                activeTransitionWebViews.updateAndGet { if (it > 0) it - 1 else 0 }
            }
        }
    }

    // Back button behavior: cancel entry cleanly or finish exit promptly.
    BackHandler(enabled = true) {
        releaseWebView()
        if (mode == LiveTransitionMode.ENTRY) {
            safeDispatchComplete { currentOnCancelled() }
        } else {
            safeDispatchComplete { currentOnCompleted() }
        }
    }

    // Minimum natural animation playback window.
    LaunchedEffect(mode) {
        delay(mode.minDurationMs)
        minDurationElapsed = true
    }

    // Exit immediately if connection failed or session invalidated during ENTRY.
    LaunchedEffect(mode, currentError) {
        if (mode == LiveTransitionMode.ENTRY && currentError) {
            releaseWebView()
            safeDispatchComplete { currentOnErrorExit() }
        }
    }

    // Advance phase once minimum animation window elapsed.
    LaunchedEffect(mode, minDurationElapsed, currentReady, currentError) {
        if (completedDispatched) return@LaunchedEffect
        if (mode == LiveTransitionMode.ENTRY && currentError) return@LaunchedEffect
        if (!minDurationElapsed) return@LaunchedEffect

        if (mode == LiveTransitionMode.EXIT || currentReady) {
            phase = TransitionPhase.FADING_OUT
        } else {
            phase = TransitionPhase.WAITING_CONNECTION
        }
    }

    val targetAlpha = if (phase == TransitionPhase.FADING_OUT) 0f else 1f
    val overlayAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = mode.fadeOutMs, easing = FastOutSlowInEasing),
        label = "live_room_transition_alpha"
    )

    // Complete and tear down WebView right after fade-out completes.
    LaunchedEffect(phase) {
        if (phase == TransitionPhase.FADING_OUT) {
            delay(mode.fadeOutMs.toLong() + 40L)
            releaseWebView()
            safeDispatchComplete { currentOnCompleted() }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { alpha = overlayAlpha }
                .background(Color.Black)
                // Swallow stray taps so users do not interact with hidden room chrome during transition.
                .pointerInput(Unit) {}
                .testTag(
                    if (mode == LiveTransitionMode.ENTRY) "live_room_entry_transition"
                    else "live_room_exit_transition"
                )
        ) {
            if (!useFallback && allowWebViewMount) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(AndroidColor.BLACK)
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            isVerticalScrollBarEnabled = false
                            isHorizontalScrollBarEnabled = false
                            overScrollMode = View.OVER_SCROLL_NEVER

                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = false
                                databaseEnabled = false
                                allowFileAccess = false
                                allowContentAccess = false
                                @Suppress("DEPRECATION")
                                allowFileAccessFromFileURLs = false
                                @Suppress("DEPRECATION")
                                allowUniversalAccessFromFileURLs = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                cacheMode = WebSettings.LOAD_NO_CACHE
                                mediaPlaybackRequiresUserGesture = true
                                setSupportZoom(false)
                                builtInZoomControls = false
                                displayZoomControls = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean = true

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val reqUrl = request?.url?.toString().orEmpty()
                                    return if (reqUrl == PEONY_ASSET_URL) {
                                        null
                                    } else {
                                        WebResourceResponse(
                                            "text/plain",
                                            "utf-8",
                                            403,
                                            "Blocked",
                                            emptyMap(),
                                            ByteArrayInputStream(ByteArray(0))
                                        )
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.evaluateJavascript(WEBGL_PROBE_JS) { result ->
                                        if (result == null || !result.equals("true", ignoreCase = true)) {
                                            useFallback = true
                                            releaseWebView()
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        useFallback = true
                                        releaseWebView()
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    useFallback = true
                                    releaseWebView()
                                    return true
                                }
                            }

                            webViewRef = this
                            loadUrl(PEONY_ASSET_URL)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            } else {
                PeonyNightFallbackCanvas(modifier = Modifier.fillMaxSize())
            }

            // Native Compose MOK brand & hall welcome overlay during ENTRY (does NOT affect WebView DOM `#sig` check)
            if (mode == LiveTransitionMode.ENTRY && showMokBrandOverlay) {
                ProvideMokScreenScope("halls_live") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.58f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 36.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MokText(
                            text = "MOK",
                            color = GoldLight,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 48.sp,
                            letterSpacing = 6.sp,
                            cmsEditable = false,
                            modifier = Modifier.testTag("live_entry_mok_logo")
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 30.dp)
                            .testTag("live_entry_welcome_block"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(
                            text = "به تالار خوش آمدید",
                            color = WarmWhite,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            cmsRole = MokCmsTextRole.TITLE
                        )
                        if (hallName.isNotBlank()) {
                            MokText(
                                text = hallName,
                                color = GoldAccent,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                cmsEditable = false
                            )
                        }
                        MokText(
                            text = if (phase == TransitionPhase.WAITING_CONNECTION) {
                                "در حال آماده‌سازی اتصال به پخش زنده..."
                            } else {
                                "در حال اتصال به پخش زنده"
                            },
                            color = GoldLight.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                        CircularProgressIndicator(
                            color = GoldAccent,
                            trackColor = GoldLight.copy(alpha = 0.16f),
                            strokeWidth = 2.5.dp,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(34.dp)
                        )
                        if (phase == TransitionPhase.WAITING_CONNECTION) {
                            TextButton(
                                onClick = {
                                    releaseWebView()
                                    safeDispatchComplete { currentOnCancelled() }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("live_transition_cancel_btn")
                            ) {
                                MokText(
                                    "انصراف",
                                    color = GoldLight,
                                    style = MaterialTheme.typography.labelMedium,
                                    cmsRole = MokCmsTextRole.BUTTON_LABEL
                                )
                            }
                        }
                    }
                }
            } else if (mode == LiveTransitionMode.EXIT && phase == TransitionPhase.PLAYING) {
                ProvideMokScreenScope("halls_live") {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 24.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                            MokText(
                                text = "پخش زنده به پایان رسید • در حال بازگشت...",
                                color = WarmWhite.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fallback night-bloom glow when a device lacks WebGL support or WebView renderer crashes.
 */
@Composable
private fun PeonyNightFallbackCanvas(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "peony_fallback_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_radius"
    )
    Canvas(modifier = modifier.background(Color(0xFF030508))) {
        val center = Offset(size.width / 2f, size.height * 0.48f)
        val baseRadius = minOf(size.width, size.height) * 0.42f * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x55F2A8C2),
                    Color(0x281B3328),
                    Color.Transparent
                ),
                center = center,
                radius = baseRadius
            ),
            radius = baseRadius,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x66E8D29C),
                    Color.Transparent
                ),
                center = center,
                radius = baseRadius * 0.34f
            ),
            radius = baseRadius * 0.34f,
            center = center
        )
    }
}
