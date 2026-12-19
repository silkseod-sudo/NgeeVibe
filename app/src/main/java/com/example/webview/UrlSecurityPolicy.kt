package com.example.webview

import android.net.Uri
import java.util.Locale

sealed interface UrlAction {
    data object LoadInternal : UrlAction
    data class OpenExternal(val uri: Uri) : UrlAction
    data class BlockUntrusted(val reason: String) : UrlAction
}

object UrlSecurityPolicy {
    const val BASE_URL = "https://ngeevibe.web.id"
    const val PRIMARY_HOST = "ngeevibe.web.id"

    private val allowedAuthHosts = setOf(
        "emart-9a88d.firebaseapp.com",
        "accounts.google.com",
        "apis.google.com",
        "ssl.gstatic.com",
        "www.googleapis.com",
        "identitytoolkit.googleapis.com",
        "securetoken.googleapis.com",
        "content.googleapis.com",
        "lh3.googleusercontent.com",
    )

    private val allowedExternalSchemes = setOf(
        "https",
        "http",
        "mailto",
        "tel",
        "whatsapp",
    )

    fun isTrustedPrimaryHost(host: String?): Boolean {
        val normalized = host?.trim()?.lowercase(Locale.ROOT) ?: return false
        return normalized == PRIMARY_HOST || normalized.endsWith(".$PRIMARY_HOST")
    }

    fun isTrustedPrimaryUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        return uri.scheme?.lowercase(Locale.ROOT) == "https" && isTrustedPrimaryHost(uri.host)
    }

    fun isTrustedAuthPopupUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.trim()?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "https") return false
        return isTrustedPrimaryHost(host) || host in allowedAuthHosts
    }

    fun classifyUrl(url: String?): UrlAction {
        if (url.isNullOrBlank()) {
            return UrlAction.BlockUntrusted("Empty URL")
        }
        val uri = runCatching { Uri.parse(url) }.getOrNull()
            ?: return UrlAction.BlockUntrusted("Malformed URL")

        val scheme = uri.scheme?.lowercase(Locale.ROOT)
            ?: return UrlAction.BlockUntrusted("Missing URL scheme")

        // Strictly reject dangerous schemes
        if (scheme in setOf("javascript", "file", "content", "data", "intent", "vbscript", "blob")) {
            return UrlAction.BlockUntrusted("Disallowed scheme: $scheme")
        }

        if (scheme == "https" && isTrustedPrimaryHost(uri.host)) {
            return UrlAction.LoadInternal
        }

        // Firebase auth redirect helpers sometimes stay in HTTPS
        if (scheme == "https" && uri.host?.lowercase(Locale.ROOT) == "emart-9a88d.firebaseapp.com") {
            return UrlAction.LoadInternal
        }

        if (scheme == "http" && isTrustedPrimaryHost(uri.host)) {
            // Upgrade insecure primary-domain requests to HTTPS rather than allowing cleartext
            val upgraded = uri.buildUpon().scheme("https").build()
            return UrlAction.OpenExternal(upgraded)
        }

        if (scheme in allowedExternalSchemes) {
            return UrlAction.OpenExternal(uri)
        }

        return UrlAction.BlockUntrusted("Unsupported scheme: $scheme")
    }

    fun isSafeShareUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        return scheme == "https" && !uri.host.isNullOrBlank()
    }

    fun sanitizeDownloadFilename(rawName: String?, fallback: String = "ngeevibe_download"): String {
        val cleaned = (rawName ?: fallback)
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\r\\n\\t\\x00-\\x1F\\x7F]"), "")
            .replace(Regex("[^a-zA-Z0-9._()\\- ]"), "_")
            .trim()
            .trimStart('.')

        if (cleaned.isBlank() || cleaned == "." || cleaned == "..") {
            return fallback
        }
        return cleaned.take(120)
    }

    fun isPrimaryDownloadCookieAllowed(url: String?): Boolean {
        return isTrustedPrimaryUrl(url)
    }
}
