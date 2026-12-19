package dev.portfolio.tensorpass.presentation.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.portfolio.tensorpass.R

internal val BrowserAccent = Color(0xFF58D6FA)

@Composable
internal fun BrowserToolbar(
    state: BrowserUiState,
    onEdit: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, enabled = state.canGoBack) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.browser_back))
        }
        Surface(
            modifier = Modifier.weight(1f),
            color = colors.surfaceContainer,
            shape = MaterialTheme.shapes.large
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clickable(onClickLabel = stringResource(R.string.browser_edit), onClick = onEdit)
                        .heightIn(min = 52.dp).padding(start = 12.dp, top = 5.dp, bottom = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.hasCertificate) {
                        Icon(Icons.Filled.Lock, stringResource(R.string.browser_secure),
                            Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                    } else {
                        Icon(painterResource(R.drawable.browser), null,
                            Modifier.size(17.dp), tint = colors.onSurfaceVariant)
                    }
                    Column {
                        // Keep the origin first, including on right-to-left devices.
                        Text(
                            state.url.removePrefix("https://").removeSuffix("/"),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr)
                        )
                        if (state.title.isNotBlank()) {
                            Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
                IconButton(onClick = if (state.isLoading) onStop else onReload) {
                    Icon(
                        if (state.isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                        stringResource(if (state.isLoading) R.string.browser_stop else R.string.browser_reload),
                        Modifier.size(20.dp), tint = BrowserAccent
                    )
                }
            }
        }
        IconButton(onClick = onForward, enabled = state.canGoForward) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.browser_forward))
        }
    }
}

@Composable
internal fun AddressEditor(initialUrl: String, onCancel: () -> Unit, onSubmit: (String) -> Boolean) {
    // Page title, progress and redirects must never overwrite a draft or move the cursor.
    var draft by remember { mutableStateOf(TextFieldValue(initialUrl, TextRange(0, initialUrl.length))) }
    var invalid by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val label = stringResource(R.string.browser_edit)
    val colors = MaterialTheme.colorScheme
    val submit = { invalid = !onSubmit(draft.text) }

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().background(colors.surfaceContainer, MaterialTheme.shapes.large)
                .border(1.dp, if (invalid) colors.error else BrowserAccent, MaterialTheme.shapes.large),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Filled.Close, stringResource(R.string.browser_cancel))
            }
            BasicTextField(
                value = draft,
                onValueChange = { draft = it; invalid = false },
                modifier = Modifier.weight(1f).focusRequester(focus)
                    .onFocusChanged {
                        val lostFocus = focused && !it.isFocused
                        focused = it.isFocused
                        if (lostFocus) onCancel()
                    }
                    .semantics { contentDescription = label },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.onSurface, textDirection = TextDirection.Ltr
                ),
                cursorBrush = SolidColor(BrowserAccent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri, autoCorrectEnabled = false, imeAction = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(onGo = { submit() }),
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = 52.dp), contentAlignment = Alignment.CenterStart) {
                        if (draft.text.isEmpty()) {
                            Text(label, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        inner()
                    }
                }
            )
            IconButton(onClick = submit, enabled = draft.text.isNotBlank()) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.browser_go),
                    tint = if (draft.text.isBlank()) colors.onSurfaceVariant else BrowserAccent)
            }
        }
        if (invalid) {
            Text(stringResource(R.string.browser_invalid), Modifier.padding(6.dp),
                color = colors.error, style = MaterialTheme.typography.bodySmall)
        }
    }
    LaunchedEffect(focus) { focus.requestFocus() }
}

@Composable
internal fun BrowserErrorContent(error: BrowserError, onRetry: () -> Unit) {
    val message = when (error) {
        BrowserError.Network -> stringResource(R.string.browser_offline)
        BrowserError.Certificate -> stringResource(R.string.browser_certificate)
        is BrowserError.Http -> stringResource(R.string.browser_http, error.status)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
            Icon(Icons.Filled.Warning, null, Modifier.padding(18.dp).size(32.dp),
                tint = MaterialTheme.colorScheme.error)
        }
        Text(stringResource(R.string.browser_failed), style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center)
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = BrowserAccent, contentColor = Color.Black)) {
            Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.browser_retry))
        }
    }
}
