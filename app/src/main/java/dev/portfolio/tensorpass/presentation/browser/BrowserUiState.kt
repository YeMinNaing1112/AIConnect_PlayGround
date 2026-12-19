package dev.portfolio.tensorpass.presentation.browser

import dev.portfolio.tensorpass.domain.BrowserAddress

data class BrowserUiState(
    val url: String = BrowserAddress.HOME,
    val title: String = "",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val hasCertificate: Boolean = false,
    val error: BrowserError? = null
)

sealed interface BrowserError {
    data object Network : BrowserError
    data object Certificate : BrowserError
    data class Http(val status: Int) : BrowserError
}
