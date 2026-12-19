package dev.portfolio.tensorpass.presentation.agents

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.presentation.wallet.WalletViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AgentChatScreen(
    model: AgentChatViewModel,
    wallet: WalletViewModel,
    onBack: () -> Unit,
    onWallet: () -> Unit
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val accounts by wallet.uiState.collectAsStateWithLifecycle()
    val agent = state.agent
    var showProviders by rememberSaveable { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize(), color = agentBackground) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(end = 14.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.agents_back))
                    }
                    if (agent != null) AgentAvatar(artFor(agent.description), 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(agent?.name ?: stringResource(R.string.agents), fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val provider = accounts.wallet?.selectedProvider
                        Text(if (provider == null) stringResource(R.string.agents_offline)
                            else stringResource(R.string.agents_provider_tag, provider.name),
                            style = MaterialTheme.typography.labelMedium, color = agentAccent)
                    }
                }
                when {
                    state.loading || state.loadFailed -> LoadingOrError(state.loadFailed, model::reload)
                    agent == null -> Text(stringResource(R.string.agents_missing), Modifier.padding(20.dp))
                    else -> {
                        Text(stringResource(R.string.chat_preview), Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodySmall, color = agentMuted)
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (state.messages.isEmpty()) {
                                Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AgentAvatar(artFor(agent.description), 70.dp)
                                    Text(stringResource(R.string.chat_start), style = MaterialTheme.typography.titleLarge)
                                    Text(agent.description, color = agentMuted, textAlign = TextAlign.Center)
                                }
                            } else MessageHistory(state)
                        }
                        if (state.saveFailed) SaveError()
                        AgentComposer(
                            text = state.draft, onText = model::type, provider = accounts.wallet?.selectedProvider,
                            onProvider = { showProviders = true }, sending = state.saving,
                            onSend = model::send, chat = true
                        )
                    }
                }
            }
        }
    }
    if (showProviders) {
        ProviderPanel(accounts, false, wallet::selectAccount, onWallet) { showProviders = false }
    }
}

@Composable
private fun MessageHistory(state: AgentChatUiState) {
    val list = rememberLazyListState()
    val latest = state.messages.last().id
    var shown by rememberSaveable { mutableLongStateOf(latest) }
    LaunchedEffect(latest) {
        if (latest != shown) {
            list.animateScrollToItem(0)
            shown = latest
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(), state = list, reverseLayout = true, contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
        horizontalAlignment = Alignment.End
    ) {
        items(state.messages.asReversed(), key = { it.id }) { message ->
            Surface(Modifier.animateItem().widthIn(max = 330.dp), shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    SelectionContainer { Text(message.text) }
                    Text(messageTime(message.createdAt), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
    }
}
