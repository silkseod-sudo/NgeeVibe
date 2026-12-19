package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.Message
import android.view.View
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.NgeeVibeViewModel
import com.example.ui.WebPageStatus
import com.example.ui.components.AuthPopupDialog
import com.example.ui.components.ErrorStateScreen
import com.example.ui.components.ExitConfirmDialog
import com.example.ui.components.FileSourceBottomSheet
import com.example.ui.components.PullToRefreshWebContainer
import com.example.ui.components.SplashScreen
import com.example.ui.theme.NgeeBg
import com.example.ui.theme.NgeeIndigo
import com.example.ui.theme.NgeeLime
import com.example.ui.theme.NgeePink
import com.example.ui.theme.NgeeVibeTheme
import com.example.webview.FileDownloadHelper
import com.example.webview.NetworkMonitor
import com.example.webview.NgeeVibeJsBridge
import com.example.webview.UrlAction
import com.example.webview.UrlSecurityPolicy
import com.example.webview.WebViewConfigurator
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            NgeeVibeTheme {
                NgeeVibeApp(onExitApp = { finish() })
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun NgeeVibeApp(
    onExitApp: () -> Unit,
    viewModel: NgeeVibeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val networkMonitor = remember(context) { NetworkMonitor(context) }

    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingWebPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
    var allowMultipleFiles by remember { mutableStateOf(false) }

    var authPopupWebView by remember { mutableStateOf<WebView?>(null) }
    var authPopupProgress by remember { mutableIntStateOf(0) }

    val webViewRef = remember { arrayOfNulls<WebView>(1) }

    fun finishFileChooser(uris: Array<Uri>?) {
        pendingFileCallback?.onReceiveValue(uris)
        pendingFileCallback = null
        pendingCameraUri = null
    }

    fun closeAuthPopup() {
        authPopupWebView?.let { popup ->
            popup.stopLoading()
            popup.destroy()
        }
        authPopupWebView = null
        authPopupProgress = 0
    }

    fun openExternalUri(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) {
            viewModel.showMessage(context.getString(R.string.error_no_browser))
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            finishFileChooser(arrayOf(uri))
        } else {
            finishFileChooser(null)
        }
    }

    fun launchCameraCapture() {
        try {
            val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
            val photoFile = File(capturesDir, "ngeevibe_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile,
            )
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            finishFileChooser(null)
            viewModel.showMessage(context.getString(R.string.camera_permission_denied))
        }
    }

    val cameraPermissionForCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            finishFileChooser(null)
            viewModel.showMessage(context.getString(R.string.camera_permission_denied))
        }
    }

    val cameraPermissionForWebRtcLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val request = pendingWebPermissionRequest
        pendingWebPermissionRequest = null
        if (request != null) {
            if (granted) {
                request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
            } else {
                request.deny()
                viewModel.showMessage(context.getString(R.string.camera_permission_denied))
            }
        }
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val singleGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        finishFileChooser(if (uri != null) arrayOf(uri) else null)
    }

    val multiGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
    ) { uris ->
        finishFileChooser(if (uris.isNotEmpty()) uris.toTypedArray() else null)
    }

    // Zero-permission Storage Access Framework file picker
    val singleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        finishFileChooser(if (uri != null) arrayOf(uri) else null)
    }

    val multiFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        finishFileChooser(if (uris.isNotEmpty()) uris.toTypedArray() else null)
    }

    // Observe connectivity changes
    LaunchedEffect(networkMonitor) {
        networkMonitor.isConnected.collect { isOnline ->
            viewModel.onConnectivityChanged(isOnline)
        }
    }

    // Show transient messages in Snackbar
    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    val webContainer = remember(context) {
        val webView = WebView(context)
        webViewRef[0] = webView
        WebViewConfigurator.applySecureSettings(webView)

        val jsBridge = NgeeVibeJsBridge(
            context = context,
            webViewProvider = { webViewRef[0] },
            onNotify = { viewModel.showMessage(it) },
        )
        webView.addJavascriptInterface(jsBridge, NgeeVibeJsBridge.INTERFACE_NAME)

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            FileDownloadHelper.enqueueDownload(
                context = context,
                url = url,
                userAgent = userAgent,
                contentDisposition = contentDisposition,
                mimeType = mimeType,
                onNotify = { viewModel.showMessage(it) },
            )
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val url = request?.url?.toString() ?: return true
                return when (val action = UrlSecurityPolicy.classifyUrl(url)) {
                    UrlAction.LoadInternal -> false
                    is UrlAction.OpenExternal -> {
                        openExternalUri(action.uri)
                        true
                    }
                    is UrlAction.BlockUntrusted -> {
                        viewModel.showMessage(context.getString(R.string.error_untrusted_blocked))
                        true
                    }
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                viewModel.onPageStarted(url, networkMonitor.isCurrentlyConnected())
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                WebViewConfigurator.flushCookies()
                viewModel.onPageFinished(url, view?.canGoBack() == true)
            }

            override fun doUpdateVisitedHistory(
                view: WebView?,
                url: String?,
                isReload: Boolean,
            ) {
                super.doUpdateVisitedHistory(view, url, isReload)
                viewModel.onCanGoBackChanged(view?.canGoBack() == true)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val code = error?.errorCode?.toString() ?: "NETWORK_ERROR"
                    viewModel.onMainFrameError(
                        codeLabel = code,
                        failingUrl = request.url?.toString(),
                        isOffline = !networkMonitor.isCurrentlyConnected(),
                    )
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?,
            ) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request?.isForMainFrame == true && errorResponse != null) {
                    viewModel.onHttpError(
                        statusCode = errorResponse.statusCode,
                        failingUrl = request.url?.toString(),
                    )
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?,
            ) {
                // Never bypass SSL validation
                handler?.cancel()
                val primaryError = error?.primaryError?.let { "SSL_$it" } ?: "SSL_ERROR"
                viewModel.onSslError(
                    codeLabel = primaryError,
                    failingUrl = error?.url,
                )
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
            ): Boolean {
                viewModel.onMainFrameError(
                    codeLabel = "RENDER_RESET",
                    failingUrl = view?.url ?: UrlSecurityPolicy.BASE_URL,
                    isOffline = !networkMonitor.isCurrentlyConnected(),
                )
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                viewModel.onProgressChanged(newProgress)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                pendingFileCallback?.onReceiveValue(null)
                pendingFileCallback = filePathCallback
                allowMultipleFiles =
                    fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                viewModel.setShowFileSourceSheet(true)
                return true
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                if (request == null) return
                val originUrl = request.origin?.toString()
                if (!UrlSecurityPolicy.isTrustedPrimaryUrl(originUrl)) {
                    request.deny()
                    return
                }
                val wantsVideo = request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                if (!wantsVideo) {
                    request.deny()
                    return
                }
                val hasCamera = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasCamera) {
                    request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
                } else {
                    pendingWebPermissionRequest = request
                    cameraPermissionForWebRtcLauncher.launch(Manifest.permission.CAMERA)
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                closeAuthPopup()

                val popup = WebView(context)
                WebViewConfigurator.applySecureSettings(popup)
                popup.webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        authPopupProgress = newProgress
                    }

                    override fun onCloseWindow(window: WebView?) {
                        closeAuthPopup()
                    }
                }
                popup.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val url = request?.url?.toString() ?: return true
                        return if (UrlSecurityPolicy.isTrustedAuthPopupUrl(url)) {
                            false
                        } else {
                            when (val action = UrlSecurityPolicy.classifyUrl(url)) {
                                is UrlAction.OpenExternal -> openExternalUri(action.uri)
                                is UrlAction.BlockUntrusted -> {
                                    viewModel.showMessage(context.getString(R.string.error_untrusted_blocked))
                                }
                                UrlAction.LoadInternal -> {
                                    closeAuthPopup()
                                    webView.loadUrl(url)
                                }
                            }
                            true
                        }
                    }

                    override fun onReceivedSslError(
                        view: WebView?,
                        handler: SslErrorHandler?,
                        error: SslError?,
                    ) {
                        handler?.cancel()
                        closeAuthPopup()
                        viewModel.onSslError(
                            codeLabel = error?.primaryError?.let { "SSL_$it" } ?: "SSL_ERROR",
                            failingUrl = error?.url,
                        )
                    }
                }

                authPopupWebView = popup
                transport.webView = popup
                resultMsg.sendToTarget()
                return true
            }
        }

        if (networkMonitor.isCurrentlyConnected()) {
            webView.loadUrl(UrlSecurityPolicy.BASE_URL)
        } else {
            viewModel.onConnectivityChanged(false)
        }

        PullToRefreshWebContainer(
            context = context,
            webView = webView,
            onRefreshTriggered = {
                viewModel.onRefreshStarted()
                if (networkMonitor.isCurrentlyConnected()) {
                    webView.reload()
                } else {
                    viewModel.onConnectivityChanged(false)
                }
            },
        )
    }

    // Lifecycle sync & secure cookie persistence
    DisposableEffect(lifecycleOwner, webContainer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webContainer.webView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    WebViewConfigurator.flushCookies()
                    webContainer.webView.onPause()
                }
                Lifecycle.Event.ON_STOP -> WebViewConfigurator.flushCookies()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            closeAuthPopup()
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            WebViewConfigurator.flushCookies()
            webContainer.webView.removeJavascriptInterface(NgeeVibeJsBridge.INTERFACE_NAME)
            webContainer.webView.destroy()
            webViewRef[0] = null
        }
    }

    // Android hardware / gesture Back button behavior
    BackHandler {
        when {
            authPopupWebView != null -> {
                val popup = authPopupWebView
                if (popup?.canGoBack() == true) popup.goBack() else closeAuthPopup()
            }
            webContainer.webView.canGoBack() && uiState.pageStatus !is WebPageStatus.Error -> {
                webContainer.webView.goBack()
            }
            else -> viewModel.setShowExitDialog(true)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(NgeeBg),
        containerColor = NgeeBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(NgeeBg),
        ) {
            val isErrorVisible = uiState.pageStatus is WebPageStatus.Error ||
                uiState.pageStatus is WebPageStatus.Offline

            AndroidView(
                factory = { webContainer },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("ngeevibe_webview"),
                update = { container ->
                    container.visibility = if (isErrorVisible) View.INVISIBLE else View.VISIBLE
                },
            )

            // Unobtrusive top gradient loading bar
            if (!uiState.showSplash && !isErrorVisible && uiState.progress in 1..99) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth(fraction = (uiState.progress / 100f).coerceIn(0.08f, 1f))
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(NgeeIndigo, NgeePink, NgeeLime),
                            ),
                        )
                        .testTag("loading_progress_bar"),
                )
            }

            // Native offline / SSL / HTTP error / 404 screen
            AnimatedVisibility(
                visible = isErrorVisible && !uiState.showSplash,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
            ) {
                ErrorStateScreen(
                    status = uiState.pageStatus,
                    onRetry = {
                        viewModel.onRetryStarted()
                        if (networkMonitor.isCurrentlyConnected()) {
                            val target = (uiState.pageStatus as? WebPageStatus.Error)
                                ?.failingUrl
                                ?.takeIf { UrlSecurityPolicy.isTrustedPrimaryUrl(it) }
                                ?: uiState.currentUrl.takeIf { UrlSecurityPolicy.isTrustedPrimaryUrl(it) }
                                ?: UrlSecurityPolicy.BASE_URL
                            webContainer.webView.loadUrl(target)
                        } else {
                            viewModel.onConnectivityChanged(false)
                        }
                    },
                    onGoHome = {
                        viewModel.onRetryStarted()
                        if (networkMonitor.isCurrentlyConnected()) {
                            webContainer.webView.loadUrl(UrlSecurityPolicy.BASE_URL)
                        } else {
                            viewModel.onConnectivityChanged(false)
                        }
                    },
                    onOpenInBrowser = {
                        val target = (uiState.pageStatus as? WebPageStatus.Error)?.failingUrl
                            ?: UrlSecurityPolicy.BASE_URL
                        if (UrlSecurityPolicy.isSafeShareUrl(target)) {
                            openExternalUri(Uri.parse(target))
                        } else {
                            openExternalUri(Uri.parse(UrlSecurityPolicy.BASE_URL))
                        }
                    },
                )
            }

            // Branded splash screen overlay
            AnimatedVisibility(
                visible = uiState.showSplash,
                enter = fadeIn(tween(100)),
                exit = fadeOut(tween(320)),
                modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
            ) {
                SplashScreen()
            }
        }
    }

    // Secure popup dialog for Firebase Google Sign-In
    val activePopup = authPopupWebView
    if (activePopup != null) {
        AuthPopupDialog(
            popupWebView = activePopup,
            progress = authPopupProgress,
            onDismiss = { closeAuthPopup() },
        )
    }

    // Exit confirmation dialog
    if (uiState.showExitDialog) {
        ExitConfirmDialog(
            onConfirmExit = {
                viewModel.setShowExitDialog(false)
                WebViewConfigurator.flushCookies()
                onExitApp()
            },
            onDismiss = { viewModel.setShowExitDialog(false) },
        )
    }

    // Zero-permission file upload chooser sheet
    if (uiState.showFileSourceSheet) {
        FileSourceBottomSheet(
            onPickCamera = {
                viewModel.setShowFileSourceSheet(false)
                val hasCamera = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasCamera) {
                    launchCameraCapture()
                } else {
                    cameraPermissionForCaptureLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onPickGallery = {
                viewModel.setShowFileSourceSheet(false)
                val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                if (allowMultipleFiles) {
                    multiGalleryLauncher.launch(request)
                } else {
                    singleGalleryLauncher.launch(request)
                }
            },
            onPickFile = {
                viewModel.setShowFileSourceSheet(false)
                if (allowMultipleFiles) {
                    multiFileLauncher.launch(arrayOf("*/*"))
                } else {
                    singleFileLauncher.launch(arrayOf("*/*"))
                }
            },
            onDismiss = {
                viewModel.setShowFileSourceSheet(false)
                finishFileChooser(null)
            },
        )
    }
}
