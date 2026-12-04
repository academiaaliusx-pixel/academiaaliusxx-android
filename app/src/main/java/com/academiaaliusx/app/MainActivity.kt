package com.academiaaliusx.app

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat

private const val AAX_URL = "https://academiaaliusx.com/"
private const val AAX_HOST = "academiaaliusx.com"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.rgb(5, 22, 29)
        window.navigationBarColor = Color.rgb(5, 22, 29)
        window.setNavigationBarContrastEnforced(false)
        window.setStatusBarContrastEnforced(false)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) { OfficialWebExperience() }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OfficialWebExperience() {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var generation by remember { mutableIntStateOf(0) }

    BackHandler(enabled = true) {
        val current = webView
        if (current != null && current.canGoBack()) current.goBack()
        else if (current?.url != AAX_URL) current?.loadUrl(AAX_URL)
    }

    key(generation) {
        AndroidView(
            modifier = Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .testTag("official-webview"),
            factory = { context ->
                WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        loadsImagesAutomatically = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        mediaPlaybackRequiresUserGesture = true
                        javaScriptCanOpenWindowsAutomatically = false
                        setGeolocationEnabled(false)
                        allowFileAccess = false
                        allowContentAccess = true
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val uri = request.url
                            val host = uri.host?.lowercase() ?: return true
                            val isAax = host == AAX_HOST || host.endsWith(".$AAX_HOST")
                            return !isAax || uri.scheme != "https"
                        }
                        override fun onPageFinished(view: WebView, url: String?) {
                            CookieManager.getInstance().flush()
                        }
                        override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                            view.stopLoading()
                            view.destroy()
                            webView = null
                            generation += 1
                            return true
                        }
                    }
                    webChromeClient = WebChromeClient()
                    loadUrl(AAX_URL)
                    webView = this
                }
            },
            update = { view -> webView = view }
        )
    }
}
