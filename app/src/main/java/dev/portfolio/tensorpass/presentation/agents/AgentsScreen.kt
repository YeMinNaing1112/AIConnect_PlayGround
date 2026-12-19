package dev.portfolio.tensorpass.presentation.agents

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.agents.Agent
import dev.portfolio.tensorpass.presentation.wallet.ProviderIcon
import dev.portfolio.tensorpass.presentation.wallet.WalletViewModel
import java.util.Calendar
import java.util.Date

private enum class Panel { Profile, Providers }

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun AgentsScreen(
    model: AgentsViewModel,
    wallet: WalletViewModel,
    showNotice: Boolean,
    dismissNotice: () -> Unit,
    onChat: (Long) -> Unit,
    onWallet: () -> Unit
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val accounts by wallet.uiState.collectAsStateWithLifecycle()
    val provider = accounts.wallet?.selectedProvider
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    var templates by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val list = rememberLazyListState()

    BackHandler(templates) { templates = false }
    LaunchedEffect(state.openChatId) {
        state.openChatId?.let {
            model.chatOpened()
            onChat(it)
        }
    }

    Surface(Modifier.fillMaxSize(), color = agentBackground) {
        Column(Modifier.imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            LazyColumn(
                Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth(), state = list,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item("header") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Wordmark()
                        IconButton(onClick = { panel = Panel.Profile },
                            modifier = Modifier.background(agentCard, CircleShape)
                                .border(1.dp, Color(0xFF303139), CircleShape)) {
                            Icon(Icons.Filled.Person, stringResource(R.string.agents_profile))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.agents), Modifier.weight(1f).semantics { heading() },
                            fontSize = 38.sp, lineHeight = 46.sp, letterSpacing = (-1.3).sp,
                            fontWeight = FontWeight.Black, color = Color.White)
                        if (state.agents.isNotEmpty()) {
                            IconButton(onClick = { templates = !templates }) {
                                Icon(if (templates) Icons.Filled.Close else Icons.Filled.Add,
                                    stringResource(if (templates) R.string.agents_cancel else R.string.agents_templates))
                            }
                        }
                    }
                    ProviderSelector(accounts) { panel = Panel.Providers }
                }
                when {
                    state.loading || state.loadFailed -> item {
                        LoadingOrError(state.loadFailed, model::reload)
                    }
                    else -> {
                        item("suggestions") {
                            AnimatedVisibility(visible = state.agents.isEmpty() || templates) {
                                Suggestions(first = state.agents.isEmpty()) { text ->
                                    model.describe(text)
                                    templates = false
                                    focus.requestFocus()
                                }
                            }
                        }
                        items(state.agents, key = { it.id }) { agent ->
                            AgentCard(agent, onOpen = { onChat(agent.id) }, onRename = { model.edit(agent) },
                                onDelete = { model.requestDelete(agent) }, modifier = Modifier.animateItem())
                        }
                    }
                }
            }
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                AnimatedVisibility(showNotice && !WindowInsets.isImeVisible) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.notice), Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall, color = agentMuted)
                        TextButton(onClick = dismissNotice) { Text(stringResource(R.string.dismiss)) }
                    }
                }
                if (state.saveFailed && state.dialog == null) SaveError()
                AgentComposer(
                    text = state.description, onText = model::describe, provider = provider,
                    onProvider = { panel = Panel.Providers }, sending = state.saving,
                    onSend = {
                        focusManager.clearFocus()
                        templates = false
                        model.create(provider)
                    },
                    focus = focus
                )
            }
        }
    }
    panel?.let {
        ProviderPanel(accounts, it == Panel.Profile, wallet::selectAccount, onWallet) { panel = null }
    }
    state.dialog?.let { AgentActionDialog(it, state, model) }
}

@Composable
private fun Suggestions(first: Boolean, choose: (String) -> Unit) {
    Surface(color = agentCard, shape = RoundedCornerShape(23.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(if (first) R.string.agents_first else R.string.agents_templates),
                Modifier.padding(3.dp), fontWeight = FontWeight.Bold, fontSize = 20.sp)
            AgentTemplate.entries.forEach { template ->
                val text = stringResource(template.text)
                Surface(onClick = { choose(text) }, shape = MaterialTheme.shapes.large, color = Color(0xFF24252E)) {
                    Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AgentAvatar(template.art, 46.dp)
                        Text(text, Modifier.weight(1f), fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyLarge)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = agentMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentCard(
    agent: Agent,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menu by rememberSaveable { mutableStateOf(false) }
    Surface(onClick = onOpen, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        color = agentCard, shadowElevation = 3.dp) {
        Row(Modifier.padding(start = 12.dp, top = 11.dp, bottom = 11.dp, end = 10.dp).animateContentSize(),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            AgentAvatar(artFor(agent.description), 64.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(agent.name, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(agent.latestMessage ?: agent.description.takeIf { it != agent.name }
                    ?: stringResource(R.string.chat_empty_preview), color = agentMuted,
                    style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Surface(color = Color(0xFF272831), shape = CircleShape) {
                    Row(Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        agent.demoProvider?.let { ProviderIcon(it, 17.dp) }
                        Text(agent.demoProvider?.let { stringResource(R.string.agents_provider_tag, it.name) }
                            ?: stringResource(R.string.agents_offline), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(messageTime(agent.updatedAt), style = MaterialTheme.typography.labelSmall, color = agentMuted)
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, stringResource(R.string.agents_options, agent.name), tint = agentMuted)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.agents_rename)) },
                        leadingIcon = { Icon(Icons.Filled.Edit, null) }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.agents_delete)) },
                        leadingIcon = { Icon(Icons.Filled.Delete, null) }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
internal fun messageTime(timestamp: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = timestamp }
    val today = now[Calendar.YEAR] == then[Calendar.YEAR] && now[Calendar.DAY_OF_YEAR] == then[Calendar.DAY_OF_YEAR]
    val context = LocalContext.current
    val format = if (today) DateFormat.getTimeFormat(context) else DateFormat.getDateFormat(context)
    return format.format(Date(timestamp))
}

@Composable
private fun AgentActionDialog(dialog: AgentDialog, state: AgentsUiState, model: AgentsViewModel) {
    val rename = dialog as? AgentDialog.Rename
    AlertDialog(
        onDismissRequest = model::dismissDialog,
        title = {
            Text(when (dialog) {
                is AgentDialog.Delete -> stringResource(R.string.agents_delete_title, dialog.name)
                is AgentDialog.Rename -> stringResource(R.string.agents_rename)
            }, maxLines = 3, overflow = TextOverflow.Ellipsis)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (rename != null) {
                    OutlinedTextField(value = rename.name, onValueChange = model::changeName, singleLine = true,
                        label = { Text(stringResource(R.string.agents_name)) })
                } else Text(stringResource(R.string.agents_delete_detail))
                if (state.saveFailed) SaveError()
            }
        },
        confirmButton = {
            TextButton(enabled = !state.saving && (rename == null || rename.name.isNotBlank()),
                onClick = model::confirmDialog) {
                if (rename != null) Text(stringResource(R.string.agents_save))
                else Text(stringResource(R.string.agents_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = model::dismissDialog) { Text(stringResource(R.string.agents_cancel)) }
        }
    )
}
