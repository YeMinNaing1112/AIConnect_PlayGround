package dev.portfolio.tensorpass.presentation.aiconnect

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.portfolio.tensorpass.BuildConfig
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.AiConnectDemoUrl

/** Sends only the fixed endpoint. It never reads a browser URL or a conversation. */
internal fun chromeIntent(configuredUrl: String): Intent? =
    AiConnectDemoUrl.validated(configuredUrl)?.let {
        Intent(Intent.ACTION_VIEW, Uri.parse(it))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage("com.android.chrome")
    }

internal fun openChrome(context: Context, configuredUrl: String): Boolean {
    val intent = chromeIntent(configuredUrl) ?: return false
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AiConnectEntry(onBrowse: (String) -> Unit) {
    val context = LocalContext.current
    val configured = BuildConfig.AI_CONNECT_DEMO_URL
    val endpoint = remember(configured) { AiConnectDemoUrl.validated(configured) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var launchFailed by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = { expanded = true; launchFailed = false }) {
            Text(stringResource(R.string.aiconnect_entry))
        }
    }
    if (expanded) {
        ModalBottomSheet(
            onDismissRequest = { expanded = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(stringResource(R.string.aiconnect_entry), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.aiconnect_detail))
                Text(stringResource(R.string.aiconnect_separate), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (endpoint == null) {
                    Text(stringResource(R.string.aiconnect_unconfigured))
                } else {
                    Text(endpoint, style = MaterialTheme.typography.bodySmall)
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        launchFailed = !openChrome(context, endpoint)
                    }) { Text(stringResource(R.string.aiconnect_chrome)) }
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                        onBrowse(endpoint)
                        expanded = false
                    }) { Text(stringResource(R.string.aiconnect_webview)) }
                }
                if (launchFailed) Text(
                    stringResource(R.string.aiconnect_launch_failed), color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
