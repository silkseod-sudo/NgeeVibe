package com.example.webview

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import com.example.BuildConfig

object WebViewConfigurator {

    @SuppressLint("SetJavaScriptEnabled")
    fun applySecureSettings(webView: WebView) {
        // Strict release policy: WebView remote debugging enabled only in debug builds
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)

        webView.setBackgroundColor(Color.parseColor("#07090D"))
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        webView.isVerticalScrollBarEnabled = true
        webView.isHorizontalScrollBarEnabled = false
        webView.scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY

        webView.settings.apply {
            // Core functionality required by NGEEVIBE web platform
            javaScriptEnabled = true
            domStorageEnabled = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(true)

            // Hardened file & origin isolation
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false

            // Security: HTTPS only, never allow mixed HTTP content, Safe Browsing on API 26+
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            safeBrowsingEnabled = true

            // Layout & usability
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            setSupportZoom(false)
            textZoom = 100
            mediaPlaybackRequiresUserGesture = true
            cacheMode = WebSettings.LOAD_DEFAULT

            // Keep standard mobile UA plus subtle app marker (without exposing sensitive data)
            val baseUa = userAgentString ?: ""
            userAgentString = "$baseUa NgeeVibeAndroid/${BuildConfig.VERSION_NAME}".trim()
        }

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        // Required for Firebase Auth & embedded live preview subdomains
        cookieManager.setAcceptThirdPartyCookies(webView, true)
    }

    fun flushCookies() {
        runCatching { CookieManager.getInstance().flush() }
    }
}
