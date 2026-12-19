package com.example.webview

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.URLUtil
import com.example.R
import java.io.File
import java.io.FileOutputStream

object FileDownloadHelper {
    private const val MAX_DATA_URL_BYTES = 25 * 1024 * 1024 // 25 MB safety limit

    fun enqueueDownload(
        context: Context,
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        onNotify: (String) -> Unit,
    ) {
        if (url.startsWith("data:", ignoreCase = true)) {
            saveDataUrl(context, url, mimeType, onNotify)
            return
        }

        val uri = runCatching { Uri.parse(url) }.getOrNull()
        if (uri == null || uri.scheme?.lowercase() != "https") {
            onNotify(context.getString(R.string.download_blocked))
            return
        }

        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val safeName = UrlSecurityPolicy.sanitizeDownloadFilename(guessedName)

        try {
            val request = DownloadManager.Request(uri).apply {
                setTitle(safeName)
                setDescription(context.getString(R.string.app_name))
                setMimeType(mimeType)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
                allowScanningByMediaScanner()

                if (!userAgent.isNullOrBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }

                // Strictly attach session cookies only for trusted ngeevibe.web.id host
                if (UrlSecurityPolicy.isPrimaryDownloadCookieAllowed(url)) {
                    val cookie = CookieManager.getInstance().getCookie(url)
                    if (!cookie.isNullOrBlank()) {
                        addRequestHeader("Cookie", cookie)
                    }
                }
            }

            val downloadManager =
                context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                    ?: return
            downloadManager.enqueue(request)
            onNotify(context.getString(R.string.download_started, safeName))
        } catch (_: Exception) {
            onNotify(context.getString(R.string.download_failed))
        }
    }

    private fun saveDataUrl(
        context: Context,
        dataUrl: String,
        fallbackMime: String?,
        onNotify: (String) -> Unit,
    ) {
        try {
            val commaIndex = dataUrl.indexOf(',')
            if (commaIndex == -1) {
                onNotify(context.getString(R.string.download_failed))
                return
            }
            val meta = dataUrl.substring(5, commaIndex)
            val isBase64 = meta.endsWith(";base64", ignoreCase = true)
            if (!isBase64) {
                onNotify(context.getString(R.string.download_failed))
                return
            }
            val detectedMime = meta.substringBefore(';').ifBlank { fallbackMime ?: "application/octet-stream" }
            val payload = dataUrl.substring(commaIndex + 1)
            if (payload.length > (MAX_DATA_URL_BYTES * 4L) / 3L) {
                onNotify(context.getString(R.string.download_failed))
                return
            }
            val bytes = Base64.decode(payload, Base64.DEFAULT)
            if (bytes.size > MAX_DATA_URL_BYTES) {
                onNotify(context.getString(R.string.download_failed))
                return
            }
            val ext = extensionForMime(detectedMime)
            val safeName = UrlSecurityPolicy.sanitizeDownloadFilename(
                "ngeevibe_${System.currentTimeMillis()}.$ext"
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, detectedMime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("MediaStore insert failed")
                resolver.openOutputStream(itemUri)?.use { out ->
                    out.write(bytes)
                }
            } else {
                val downloadsDir =
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val target = File(downloadsDir, safeName)
                FileOutputStream(target).use { out ->
                    out.write(bytes)
                }
            }
            onNotify(context.getString(R.string.download_saved, safeName))
        } catch (_: Exception) {
            onNotify(context.getString(R.string.download_failed))
        }
    }

    private fun extensionForMime(mime: String): String {
        return when (mime.lowercase()) {
            "application/pdf" -> "pdf"
            "application/zip" -> "zip"
            "application/json" -> "json"
            "text/html" -> "html"
            "text/plain" -> "txt"
            "text/csv" -> "csv"
            "image/png" -> "png"
            "image/jpeg", "image/jpg" -> "jpg"
            "image/webp" -> "webp"
            else -> "bin"
        }
    }
}
