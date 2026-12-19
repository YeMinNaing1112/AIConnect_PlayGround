package dev.portfolio.tensorpass.presentation.browser

import dev.portfolio.tensorpass.presentation.aiconnect.AiConnectEntry
import android.view.View
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun BrowserScreen(model: BrowserViewModel, session: BrowserSession) {
    val state by model.uiState.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val dismissEditor: () -> Unit = {
        editing = false
        keyboard?.hide()
    }

    BackHandler(enabled = editing || state.canGoBack) {
        if (editing) dismissEditor() else session.back()
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        if (editing) {
            AddressEditor(
                initialUrl = state.url,
                onCancel = dismissEditor,
                onSubmit = { text ->
                    val url = model.resolveAddress(text)
                    if (url != null) {
                        dismissEditor()
                        session.navigate(url)
                    }
                    url != null
                }
            )
        } else {
            BrowserToolbar(
                state = state,
                onEdit = { editing = true },
                onBack = session::back,
                onForward = session::forward,
                onReload = session::reload,
                onStop = session::stop
            )
        }
        AiConnectEntry(onBrowse = session::navigate)
        Box(Modifier.fillMaxWidth().weight(1f)) {
            // The host belongs to this destination. The page belongs to the longer-lived shell.
            AndroidView(
                factory = { context -> FrameLayout(context).also(session::attach) },
                modifier = Modifier.fillMaxSize(),
                onRelease = { it.removeAllViews() },
                update = { it.visibility = if (state.error == null) View.VISIBLE else View.INVISIBLE }
            )
            state.error?.let { BrowserErrorContent(it, session::reload) }
            if (state.isLoading) {
                LinearProgressIndicator(
                    progress = { state.progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = BrowserAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer
                )
            }
        }
    }

    // Navigation Compose also pauses this destination when another bottom tab is active.
    LifecycleResumeEffect(session) {
        session.resume()
        onPauseOrDispose { session.pause() }
    }
}
