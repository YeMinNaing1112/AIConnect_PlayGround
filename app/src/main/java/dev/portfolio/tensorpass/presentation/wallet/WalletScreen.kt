package dev.portfolio.tensorpass.presentation.wallet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.wallet.AiProvider
import dev.portfolio.tensorpass.domain.wallet.WalletSnapshot

@Composable
fun WalletScreen(model: WalletViewModel) {
    val state by model.uiState.collectAsStateWithLifecycle()
    Surface(Modifier.fillMaxSize(), color = Color(0xFF0E1016)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.wallet), null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.wallet_heading), Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                DemoBadge()
            }
            when (state.status) {
                WalletStatus.Loading -> WalletFeedback(loading = true, model::reload)
                WalletStatus.Error -> WalletFeedback(loading = false, model::reload)
                WalletStatus.Disconnected, WalletStatus.ConnectedPreview -> {
                    val wallet = requireNotNull(state.wallet)
                    val allAdded = wallet.accounts.size == AiProvider.entries.size
                    Column(
                        Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp).padding(bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AccountSelector(wallet, model::selectAccount, model::showProviders, model::manageAccounts)
                        Spacer(Modifier.height(16.dp))
                        ConnectionStatus(wallet.selectedProvider)
                        Spacer(Modifier.height(16.dp))
                        ApprovedWebsites(wallet.selectedAccount, model::manageSites)
                        Spacer(Modifier.height(12.dp))
                        AccountAction(allAdded, if (allAdded) model::manageAccounts else model::showProviders)
                        Spacer(Modifier.height(14.dp))
                        RecoveryInfo()
                    }
                    WalletOverlay(state.panel, wallet, model)
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatus(provider: AiProvider?) {
    ConnectionRings(provider)
    Spacer(Modifier.height(12.dp))
    val title = if (provider == null) stringResource(R.string.wallet_disconnected)
        else stringResource(R.string.wallet_connected, provider.name)
    val body = if (provider == null) R.string.wallet_disconnected_body else R.string.wallet_connected_body
    Text(title, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold)
    Text(stringResource(body), Modifier.padding(top = 5.dp), textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun WalletFeedback(loading: Boolean, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        if (loading) {
            CircularProgressIndicator()
            Text(stringResource(R.string.wallet_loading))
        } else {
            Text(stringResource(R.string.wallet_error), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.wallet_error_body), textAlign = TextAlign.Center)
            Button(onClick = onRetry) { Text(stringResource(R.string.wallet_retry)) }
        }
    }
}

@Composable
private fun WalletOverlay(panel: WalletPanel?, wallet: WalletSnapshot, model: WalletViewModel) {
    when (panel) {
        null -> Unit
        WalletPanel.Providers -> ProviderSheet(wallet, model::addAccount, model::dismiss)
        WalletPanel.Accounts -> AccountSheet(wallet, model::selectAccount, model::requestRemoval, model::dismiss)
        WalletPanel.Sites -> SiteSheet(wallet, model::setApproval, model::dismiss)
        is WalletPanel.ConfirmRemoval -> RemovalDialog(panel.provider, model::confirmRemoval, model::dismiss)
    }
}
