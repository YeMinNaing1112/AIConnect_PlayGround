package dev.portfolio.tensorpass.presentation.wallet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.wallet.AiProvider
import dev.portfolio.tensorpass.domain.wallet.WalletSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletSheet(
    title: String,
    description: String,
    dismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DemoBadge()
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium)
            content()
            FilledTonalButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.wallet_done))
            }
        }
    }
}

@Composable
internal fun ProviderSheet(wallet: WalletSnapshot, choose: (AiProvider) -> Unit, dismiss: () -> Unit) {
    WalletSheet(stringResource(R.string.wallet_choose), stringResource(R.string.wallet_choose_body), dismiss) {
        AiProvider.entries.forEach { provider ->
            val selected = wallet.selectedProvider == provider
            val action = when {
                selected -> R.string.wallet_selected
                wallet.accounts.any { it.provider == provider } -> R.string.wallet_switch
                else -> R.string.wallet_add
            }
            Surface(
                onClick = { choose(provider) }, enabled = !selected,
                shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProviderIcon(provider, 34.dp)
                    Text(provider.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(action), color = if (selected) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
internal fun AccountSheet(
    wallet: WalletSnapshot,
    select: (AiProvider) -> Unit,
    remove: (AiProvider) -> Unit,
    dismiss: () -> Unit
) {
    WalletSheet(stringResource(R.string.wallet_manage_accounts), stringResource(R.string.wallet_manage_body), dismiss) {
        Column(Modifier.selectableGroup()) {
            wallet.accounts.forEach { account ->
                val provider = account.provider
                val selected = wallet.selectedProvider == provider
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.weight(1f).selectable(selected, role = Role.RadioButton) { select(provider) }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProviderIcon(provider, 34.dp)
                        Text(provider.name, Modifier.weight(1f))
                        RadioButton(selected = selected, onClick = null)
                    }
                    IconButton(onClick = { remove(provider) }) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.wallet_remove_label, provider.name),
                            tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SiteSheet(wallet: WalletSnapshot, setApproval: (String, Boolean) -> Unit, dismiss: () -> Unit) {
    val account = requireNotNull(wallet.selectedAccount)
    WalletSheet(
        stringResource(R.string.wallet_sites),
        stringResource(R.string.wallet_sites_body, account.provider.name),
        dismiss
    ) {
        wallet.availableSites.forEach { site ->
            val selected = site in account.approvedSites
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    .toggleable(selected, role = Role.Switch) { setApproval(site, it) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(site, Modifier.weight(1f))
                Switch(checked = selected, onCheckedChange = null)
            }
        }
    }
}

@Composable
internal fun RemovalDialog(provider: AiProvider, confirm: () -> Unit, dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        icon = { ProviderIcon(provider, 42.dp) },
        title = { Text(stringResource(R.string.wallet_remove_heading, provider.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DemoBadge()
                Text(stringResource(R.string.wallet_remove_message))
            }
        },
        confirmButton = {
            TextButton(onClick = confirm) {
                Text(stringResource(R.string.wallet_remove), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text(stringResource(R.string.wallet_cancel)) }
        }
    )
}
