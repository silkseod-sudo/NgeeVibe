package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NgeeVibeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(NgeeVibeUiState())
    val uiState: StateFlow<NgeeVibeUiState> = _uiState.asStateFlow()

    init {
        // Ensure splash never hangs indefinitely on slow mobile networks
        viewModelScope.launch {
            delay(3_200L)
            _uiState.update { it.copy(showSplash = false) }
        }
    }

    fun onConnectivityChanged(isOnline: Boolean) {
        _uiState.update { state ->
            val nextStatus = when {
                !isOnline && !state.hasInitialLoadCompleted -> WebPageStatus.Offline
                !isOnline && state.pageStatus is WebPageStatus.Error -> WebPageStatus.Offline
                else -> state.pageStatus
            }
            state.copy(
                isOnline = isOnline,
                pageStatus = nextStatus,
                showSplash = if (!isOnline) false else state.showSplash,
            )
        }
    }

    fun onPageStarted(url: String?, isOnline: Boolean) {
        _uiState.update { state ->
            state.copy(
                currentUrl = url ?: state.currentUrl,
                pageStatus = if (isOnline) WebPageStatus.Loading else WebPageStatus.Offline,
                progress = if (state.progress < 15) 15 else state.progress,
            )
        }
    }

    fun onProgressChanged(newProgress: Int) {
        _uiState.update { state ->
            val dismissSplash = state.showSplash && newProgress >= 90
            state.copy(
                progress = newProgress.coerceIn(0, 100),
                showSplash = if (dismissSplash) false else state.showSplash,
            )
        }
    }

    fun onPageFinished(url: String?, canGoBack: Boolean) {
        _uiState.update { state ->
            val preserveError = state.pageStatus is WebPageStatus.Error ||
                state.pageStatus is WebPageStatus.Offline
            state.copy(
                currentUrl = url ?: state.currentUrl,
                canGoBack = canGoBack,
                progress = 100,
                isRefreshing = false,
                showSplash = false,
                hasInitialLoadCompleted = if (!preserveError) true else state.hasInitialLoadCompleted,
                pageStatus = if (preserveError) state.pageStatus else WebPageStatus.Loaded,
            )
        }
    }

    fun onCanGoBackChanged(canGoBack: Boolean) {
        _uiState.update { it.copy(canGoBack = canGoBack) }
    }

    fun onRefreshStarted() {
        _uiState.update { it.copy(isRefreshing = true) }
    }

    fun onRetryStarted() {
        _uiState.update { state ->
            state.copy(
                pageStatus = WebPageStatus.Loading,
                progress = 15,
                isRefreshing = false,
            )
        }
    }

    fun onMainFrameError(codeLabel: String, failingUrl: String?, isOffline: Boolean) {
        _uiState.update {
            it.copy(
                showSplash = false,
                isRefreshing = false,
                progress = 100,
                pageStatus = if (isOffline) {
                    WebPageStatus.Offline
                } else {
                    WebPageStatus.Error(
                        codeLabel = codeLabel,
                        isSslError = false,
                        isNotFound = false,
                        failingUrl = failingUrl,
                    )
                },
            )
        }
    }

    fun onHttpError(statusCode: Int, failingUrl: String?) {
        if (statusCode == 404 || statusCode >= 500) {
            _uiState.update {
                it.copy(
                    showSplash = false,
                    isRefreshing = false,
                    progress = 100,
                    pageStatus = WebPageStatus.Error(
                        codeLabel = "HTTP $statusCode",
                        isSslError = false,
                        isNotFound = statusCode == 404,
                        failingUrl = failingUrl,
                    ),
                )
            }
        }
    }

    fun onSslError(codeLabel: String, failingUrl: String?) {
        _uiState.update {
            it.copy(
                showSplash = false,
                isRefreshing = false,
                progress = 100,
                pageStatus = WebPageStatus.Error(
                    codeLabel = codeLabel,
                    isSslError = true,
                    isNotFound = false,
                    failingUrl = failingUrl,
                ),
            )
        }
    }

    fun setShowExitDialog(show: Boolean) {
        _uiState.update { it.copy(showExitDialog = show) }
    }

    fun setShowFileSourceSheet(show: Boolean) {
        _uiState.update { it.copy(showFileSourceSheet = show) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
