package com.example.ui.components

import com.example.ui.cms.MokText

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PureWhite
import com.example.util.UrlUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppBrowserDialog(
    title: String,
    url: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }

    val browserColors = com.example.ui.theme.rememberMokResolvedColors(
        componentId = "dialog_in_app_browser",
        sectionId = com.example.ui.theme.MokThemeSections.ACCESS,
        defaultContainerColor = NavyBlue,
        defaultBackgroundColor = PureWhite,
        defaultTitleColor = PureWhite,
        defaultIconColor = GoldAccent,
        defaultTextColor = PureWhite
    )
    val topBarContainer = if (browserColors.hasSurfaceOverride) browserColors.containerColor else NavyBlue
    val topBarTitle = if (browserColors.hasTitleOverride || browserColors.hasSurfaceOverride) browserColors.titleColor else PureWhite
    val topBarIcon = if (browserColors.hasIconOverride) browserColors.iconTintColor else GoldAccent
    val bodyBg = if (browserColors.hasBackgroundOverride) browserColors.backgroundColor else androidx.compose.material3.MaterialTheme.colorScheme.background

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(scrimAlpha = 0f, backdropColor = topBarContainer) {
        Scaffold(
            containerColor = bodyBg,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topBarContainer,
                        titleContentColor = topBarTitle,
                        navigationIconContentColor = topBarTitle,
                        actionIconContentColor = topBarIcon
                    ),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "بستن")
                        }
                    },
                    title = {
                        MokText(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { UrlUtils.openExternalBrowser(context, url) },
                            modifier = Modifier.testTag("in_app_open_external")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = stringResource(R.string.btmo_open_browser)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (!UrlUtils.isSafeWebUrl(url) || hasError) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MokText(
                                text = "امکان نمایش مستقیم این صفحه در محیط داخلی وجود ندارد.",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyBlue
                            )
                            MokText(
                                text = "برخی سامانه‌ها یا ویدئوها نمایش داخلی را محدود می‌کنند. می‌توانید صفحه را در مرورگر اصلی باز کنید.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { UrlUtils.openExternalBrowser(context, url) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                MokText(stringResource(R.string.btmo_open_browser))
                            }
                        }
                    }
                } else {
                    SafeWebView(
                        url = url,
                        onPageStarted = { isLoading = true; hasError = false },
                        onPageFinished = { isLoading = false },
                        onPageError = { isLoading = false; hasError = true },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SafeWebView(
    url: String,
    onPageStarted: () -> Unit = {},
    onPageFinished: () -> Unit = {},
    onPageError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        onPageStarted()
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        onPageFinished()
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            onPageError()
                        }
                    }
                }
                if (UrlUtils.isSafeWebUrl(url)) {
                    loadUrl(url)
                }
            }
        },
        update = { webView ->
            if (UrlUtils.isSafeWebUrl(url) && webView.url != url) {
                webView.loadUrl(url)
            }
        }
    )
}
