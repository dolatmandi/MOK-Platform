package com.example.ui.halls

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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.ByteArrayInputStream

private const val MOK_SIGNATURE_ASSET_URL = "file:///android_asset/queen_of_the_night.html"
private val SIGNATURE_WEBGL_PROBE_JS = """
    (function() {
      try {
        var c = document.createElement('canvas');
        return !!(window.WebGLRenderingContext && (c.getContext('webgl') || c.getContext('experimental-webgl')));
      } catch (e) {
        return false;
      }
    })();
""".trimIndent()

/**
 * Hardened offline WebView host for the bundled `queen_of_the_night.html` ("MOK Signature") theme.
 *
 * Security & Performance guarantees:
 * - Loads `app/src/main/assets/queen_of_the_night.html` verbatim (author's `#sig` integrity preserved).
 * - Blocks all external network URLs, universal/file access, and JS bridges (`addJavascriptInterface`).
 * - Pauses rendering on ON_PAUSE/ON_STOP and destroys immediately on dispose/ON_DESTROY to protect battery & GPU.
 * - Falls back smoothly to a low-power native Compose ambient bloom if WebGL is unavailable or renderer dies.
 * - Intended for hall preview / public page only — never mounted concurrently with LiveKit video streams.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MokSignatureThemeBackground(
    modifier: Modifier = Modifier,
    respectSystemBars: Boolean = false
) {
    var useFallback by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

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
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> runCatching { webViewRef?.onPause() }
                Lifecycle.Event.ON_RESUME -> runCatching { webViewRef?.onResume() }
                Lifecycle.Event.ON_DESTROY -> releaseWebView()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            releaseWebView()
        }
    }

    Box(
        modifier = modifier
            .background(Color(0xFF05070B))
            .testTag("mok_signature_theme_surface")
    ) {
        if (!useFallback) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(AndroidColor.rgb(5, 7, 11))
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
                                return if (reqUrl == MOK_SIGNATURE_ASSET_URL) {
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
                                view?.evaluateJavascript(SIGNATURE_WEBGL_PROBE_JS) { result ->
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
                        loadUrl(MOK_SIGNATURE_ASSET_URL)
                    }
                },
                modifier = if (respectSystemBars) {
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                } else {
                    Modifier.fillMaxSize()
                }
            )
        } else {
            SignatureFallbackCanvas(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun SignatureFallbackCanvas(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "mok_sig_fallback")
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sig_pulse"
    )
    Canvas(modifier = modifier.background(Color(0xFF05070B))) {
        val c = Offset(size.width * 0.5f, size.height * 0.45f)
        val r = minOf(size.width, size.height) * 0.48f * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44E6D096), Color(0x289AE6C2), Color.Transparent),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
    }
}
