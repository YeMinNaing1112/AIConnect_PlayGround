package dev.portfolio.tensorpass.presentation.agents

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.wallet.AiProvider as ProviderId
import dev.portfolio.tensorpass.presentation.wallet.*

@Composable
internal fun ProviderSelector(state: WalletUiState, onClick: () -> Unit) {
    val provider = state.wallet?.selectedProvider
    val title = when (state.status) {
        WalletStatus.ConnectedPreview -> requireNotNull(provider).name
        WalletStatus.Loading -> stringResource(R.string.wallet_loading)
        WalletStatus.Error -> stringResource(R.string.agents_wallet_error)
        WalletStatus.Disconnected -> stringResource(R.string.agents_disconnected)
    }
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp).padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (provider != null) ProviderIcon(provider, 23.dp)
        else Icon(painterResource(R.drawable.wallet), null, tint = agentMuted)
        Column(Modifier.weight(1f, fill = false)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(if (provider == null) R.string.agents_offline else R.string.wallet_demo),
                style = MaterialTheme.typography.bodySmall, color = agentMuted)
        }
        Icon(Icons.Filled.Add, stringResource(R.string.agents_provider),
            Modifier.size(28.dp).background(Color(0xFF25262E), CircleShape).padding(5.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProviderPanel(
    state: WalletUiState,
    profile: Boolean,
    onSelect: (ProviderId) -> Unit,
    onWallet: () -> Unit,
    dismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = dismiss, containerColor = agentCard,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DemoBadge()
            Text(stringResource(if (profile) R.string.agents_profile else R.string.agents_provider),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (profile) Text(stringResource(R.string.agents_profile_info), color = agentMuted)
            when (state.status) {
                WalletStatus.Loading -> CircularProgressIndicator()
                WalletStatus.Disconnected -> Text(stringResource(R.string.agents_disconnected))
                WalletStatus.Error -> Text(stringResource(R.string.agents_wallet_error))
                WalletStatus.ConnectedPreview -> {
                    val wallet = requireNotNull(state.wallet)
                    wallet.accounts.forEach { account ->
                        val selected = account.provider == wallet.selectedProvider
                        Surface(
                            onClick = { dismiss(); onSelect(account.provider) },
                            shape = MaterialTheme.shapes.large,
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else agentBackground
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ProviderIcon(account.provider, 30.dp)
                                Text(account.provider.name, Modifier.weight(1f))
                                if (selected) Icon(Icons.Filled.Check, stringResource(R.string.wallet_selected))
                            }
                        }
                    }
                }
            }
            FilledTonalButton(onClick = { dismiss(); onWallet() }, modifier = Modifier.fillMaxWidth()) {
                Icon(painterResource(R.drawable.wallet), null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.agents_wallet))
            }
        }
    }
}

@Composable
internal fun AgentComposer(
    text: String,
    onText: (String) -> Unit,
    provider: ProviderId?,
    onProvider: () -> Unit,
    sending: Boolean,
    onSend: () -> Unit,
    chat: Boolean = false,
    focus: FocusRequester = remember { FocusRequester() }
) {
    val hint = stringResource(if (chat) R.string.chat_hint else R.string.agents_hint)
    val enabled = text.isNotBlank() && !sending
    val buttonColor by animateColorAsState(
        if (enabled) Color.White else Color(0xFF555760), label = "Send availability"
    )
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        color = agentCard, shape = RoundedCornerShape(28.dp), shadowElevation = 4.dp
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onProvider) {
                val label = stringResource(R.string.agents_provider)
                if (provider != null) {
                    Box(Modifier.size(40.dp).background(Color.White, CircleShape)
                        .border(2.dp, agentAccent, CircleShape).semantics { contentDescription = label },
                        contentAlignment = Alignment.Center) {
                        ProviderIcon(provider, 28.dp)
                    }
                } else {
                    Icon(painterResource(R.drawable.wallet), stringResource(R.string.agents_wallet), tint = agentAccent)
                }
            }
            Spacer(Modifier.padding(horizontal = 7.dp).width(1.dp).height(23.dp).background(Color(0xFF393A44)))
            BasicTextField(
                value = text, onValueChange = onText, enabled = chat || !sending,
                modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = hint },
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                cursorBrush = SolidColor(agentAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (enabled) onSend() }),
                decorationBox = { input ->
                    Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) Text(hint, color = agentMuted, style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        input()
                    }
                }
            )
            IconButton(onClick = onSend, enabled = enabled) {
                Box(Modifier.size(40.dp).background(buttonColor, CircleShape), contentAlignment = Alignment.Center) {
                    if (sending) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.AutoMirrored.Filled.ArrowForward,
                        stringResource(if (chat) R.string.chat_send else R.string.agents_create),
                        tint = if (enabled) agentBackground else Color.White)
                }
            }
        }
    }
}

@Composable
internal fun LoadingOrError(failed: Boolean, retry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (failed) {
            Text(stringResource(R.string.agents_load_error))
            FilledTonalButton(onClick = retry) { Text(stringResource(R.string.agents_retry)) }
        } else {
            CircularProgressIndicator()
            Text(stringResource(R.string.agents_loading), color = agentMuted)
        }
    }
}

@Composable
internal fun SaveError() {
    Text(stringResource(R.string.agents_save_error), Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}
