package dev.portfolio.tensorpass.presentation.browser

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.portfolio.tensorpass.domain.BrowserAddress
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class BrowserViewModel @Inject constructor() : ViewModel() {
    private val state = MutableStateFlow(BrowserUiState())
    val uiState = state.asStateFlow()

    fun resolveAddress(input: String) = BrowserAddress.resolve(input)

    fun started(url: String) {
        state.update {
            it.copy(url = url, title = "", isLoading = true, progress = 0, hasCertificate = false, error = null)
        }
    }

    fun progressChanged(progress: Int) {
        state.update { if (it.isLoading) it.copy(progress = progress.coerceIn(0, 100)) else it }
    }

    fun titleChanged(title: String) {
        state.update { if (it.error == null) it.copy(title = title) else it }
    }

    fun historyChanged(url: String?, back: Boolean, forward: Boolean) {
        state.update {
            // Same-document links and pushState can update the address without a page load.
            val current = if (it.error == null && url != null) url else it.url
            it.copy(url = current, canGoBack = back, canGoForward = forward)
        }
    }

    fun finished(url: String, hasCertificate: Boolean) {
        state.update {
            // WebView can finish an earlier load or the built-in error page after a failure.
            if (it.url != url || it.error != null || !it.isLoading) it
            else it.copy(isLoading = false, progress = 100, hasCertificate = hasCertificate)
        }
    }

    fun stopped(committedUrl: String?, committedTitle: String?) {
        state.update {
            // Cancelling before a commit leaves the old document visible.
            it.copy(
                url = committedUrl ?: it.url,
                title = committedTitle.orEmpty(),
                isLoading = false,
                hasCertificate = false
            )
        }
    }

    fun failed(url: String, error: BrowserError) {
        state.update {
            val cause = if (url == it.url && it.error == BrowserError.Certificate) it.error else error
            it.copy(url = url, title = "", isLoading = false, hasCertificate = false, error = cause)
        }
    }
}
