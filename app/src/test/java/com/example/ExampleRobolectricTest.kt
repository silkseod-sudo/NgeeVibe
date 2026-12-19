package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.NgeeVibeViewModel
import com.example.ui.WebPageStatus
import com.example.webview.UrlAction
import com.example.webview.UrlSecurityPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches NGEEVIBE`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("NGEEVIBE", context.getString(R.string.app_name))
    }

    @Test
    fun `url policy allows primary HTTPS domain internally`() {
        assertEquals(UrlAction.LoadInternal, UrlSecurityPolicy.classifyUrl("https://ngeevibe.web.id"))
        assertEquals(
            UrlAction.LoadInternal,
            UrlSecurityPolicy.classifyUrl("https://ngeevibe.web.id/login?tab=register"),
        )
        assertEquals(
            UrlAction.LoadInternal,
            UrlSecurityPolicy.classifyUrl("https://preview.ngeevibe.web.id/app"),
        )
    }

    @Test
    fun `url policy blocks dangerous schemes and routes external links`() {
        assertTrue(UrlSecurityPolicy.classifyUrl("javascript:alert(1)") is UrlAction.BlockUntrusted)
        assertTrue(UrlSecurityPolicy.classifyUrl("file:///etc/passwd") is UrlAction.BlockUntrusted)
        assertTrue(UrlSecurityPolicy.classifyUrl("data:text/html,<script></script>") is UrlAction.BlockUntrusted)
        assertTrue(UrlSecurityPolicy.classifyUrl("intent://scan/#Intent;end") is UrlAction.BlockUntrusted)

        val wa = UrlSecurityPolicy.classifyUrl("https://wa.me/628212465484")
        assertTrue(wa is UrlAction.OpenExternal)

        val upgraded = UrlSecurityPolicy.classifyUrl("http://ngeevibe.web.id/login")
        assertTrue(upgraded is UrlAction.OpenExternal)
        assertEquals("https", (upgraded as UrlAction.OpenExternal).uri.scheme)
    }

    @Test
    fun `auth popup allowlist accepts only verified auth hosts`() {
        assertTrue(UrlSecurityPolicy.isTrustedAuthPopupUrl("https://emart-9a88d.firebaseapp.com/__/auth/handler"))
        assertTrue(UrlSecurityPolicy.isTrustedAuthPopupUrl("https://accounts.google.com/o/oauth2/auth"))
        assertFalse(UrlSecurityPolicy.isTrustedAuthPopupUrl("http://accounts.google.com/o/oauth2/auth"))
        assertFalse(UrlSecurityPolicy.isTrustedAuthPopupUrl("https://evil.example.com/phish"))
    }

    @Test
    fun `download filename sanitization removes traversal`() {
        val safe = UrlSecurityPolicy.sanitizeDownloadFilename("../../evil\nname?.apk")
        assertFalse(safe.contains(".."))
        assertFalse(safe.contains("/"))
        assertFalse(safe.contains("\n"))
        assertTrue(safe.endsWith(".apk"))
    }

    @Test
    fun `viewmodel handles ssl, 404, offline, and retry states`() {
        val vm = NgeeVibeViewModel()
        vm.onPageFinished("https://ngeevibe.web.id/landing", canGoBack = false)
        assertEquals(WebPageStatus.Loaded, vm.uiState.value.pageStatus)
        assertFalse(vm.uiState.value.showSplash)

        vm.onSslError("SSL_3", "https://ngeevibe.web.id")
        val ssl = vm.uiState.value.pageStatus as WebPageStatus.Error
        assertTrue(ssl.isSslError)

        vm.onRetryStarted()
        assertEquals(WebPageStatus.Loading, vm.uiState.value.pageStatus)

        vm.onHttpError(404, "https://ngeevibe.web.id/tidak-ada")
        val notFound = vm.uiState.value.pageStatus as WebPageStatus.Error
        assertTrue(notFound.isNotFound)

        vm.onMainFrameError("-2", "https://ngeevibe.web.id", isOffline = true)
        assertEquals(WebPageStatus.Offline, vm.uiState.value.pageStatus)
    }
}
