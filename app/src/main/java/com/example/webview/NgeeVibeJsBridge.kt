package com.example.webview

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.example.BuildConfig
import com.example.R

/**
 * Tightly scoped JavaScript bridge exposed to trusted https://ngeevibe.web.id pages only.
 * Every action validates the active WebView origin on the main thread before execution.
 */
class NgeeVibeJsBridge(
    private val context: Context,
    private val webViewProvider: () -> WebView?,
    private val onNotify: (String) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun getAppVersion(): String {
        return BuildConfig.VERSION_NAME
    }

    @JavascriptInterface
    fun share(title: String?, text: String?, url: String?) {
        mainHandler.post {
            val webView = webViewProvider() ?: return@post
            if (!UrlSecurityPolicy.isTrustedPrimaryUrl(webView.url)) return@post

            val safeTitle = title?.take(120)?.trim().orEmpty()
            val safeText = text?.take(1000)?.trim().orEmpty()
            val safeUrl = url?.trim()?.takeIf { UrlSecurityPolicy.isSafeShareUrl(it) }

            val combined = buildString {
                if (safeText.isNotEmpty()) append(safeText)
                if (!safeUrl.isNullOrEmpty()) {
                    if (isNotEmpty()) append("\n\n")
                    append(safeUrl)
                }
            }.ifBlank { UrlSecurityPolicy.BASE_URL }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                if (safeTitle.isNotEmpty()) putExtra(Intent.EXTRA_SUBJECT, safeTitle)
                putExtra(Intent.EXTRA_TEXT, combined)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(
                shareIntent,
                context.getString(R.string.share_chooser_title),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(chooser) }
        }
    }

    @JavascriptInterface
    fun copyToClipboard(text: String?) {
        mainHandler.post {
            val webView = webViewProvider() ?: return@post
            if (!UrlSecurityPolicy.isTrustedPrimaryUrl(webView.url)) return@post

            val safeText = text?.take(MAX_CLIPBOARD_LENGTH) ?: return@post
            if (safeText.isEmpty()) return@post

            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return@post
            clipboard.setPrimaryClip(ClipData.newPlainText("NGEEVIBE", safeText))
            onNotify(context.getString(R.string.copied_to_clipboard))
        }
    }

    companion object {
        const val INTERFACE_NAME = "NgeeVibeNative"
        private const val MAX_CLIPBOARD_LENGTH = 50_000
    }
}
