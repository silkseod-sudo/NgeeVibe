package com.example.ui

sealed interface WebPageStatus {
    data object Loading : WebPageStatus
    data object Loaded : WebPageStatus
    data object Offline : WebPageStatus
    data class Error(
        val codeLabel: String,
        val isSslError: Boolean = false,
        val isNotFound: Boolean = false,
        val failingUrl: String? = null,
    ) : WebPageStatus
}

data class NgeeVibeUiState(
    val pageStatus: WebPageStatus = WebPageStatus.Loading,
    val progress: Int = 0,
    val isRefreshing: Boolean = false,
    val showSplash: Boolean = true,
    val hasInitialLoadCompleted: Boolean = false,
    val canGoBack: Boolean = false,
    val isOnline: Boolean = true,
    val currentUrl: String = "https://ngeevibe.web.id",
    val showExitDialog: Boolean = false,
    val showFileSourceSheet: Boolean = false,
    val snackbarMessage: String? = null,
)
