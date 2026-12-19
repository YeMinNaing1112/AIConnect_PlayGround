package dev.portfolio.tensorpass.presentation.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.portfolio.tensorpass.domain.agents.Agent
import dev.portfolio.tensorpass.domain.agents.AgentRepository
import dev.portfolio.tensorpass.domain.wallet.AiProvider as ProviderId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AgentsViewModel @Inject constructor(private val repository: AgentRepository) : ViewModel() {
    private val state = MutableStateFlow(AgentsUiState())
    val uiState = state.asStateFlow()
    private var observation: Job? = null

    init { reload() }

    fun reload() {
        observation?.cancel()
        state.update { it.copy(loading = true, loadFailed = false) }
        observation = viewModelScope.launch {
            repository.agents()
                .catch { state.update { it.copy(loading = false, loadFailed = true) } }
                .collect { rows -> state.update { it.copy(agents = rows, loading = false) } }
        }
    }

    fun describe(value: String) {
        state.update { it.copy(description = value, saveFailed = false) }
    }

    fun create(provider: ProviderId?) {
        val text = state.value.description.trim()
        if (text.isEmpty() || state.value.openChatId != null) return
        write {
            val id = repository.create(text, provider)
            state.update { it.copy(description = "", openChatId = id) }
        }
    }

    fun chatOpened() = state.update { it.copy(openChatId = null) }

    fun edit(agent: Agent) = show(AgentDialog.Rename(agent.id, agent.name))
    fun requestDelete(agent: Agent) = show(AgentDialog.Delete(agent.id, agent.name))
    fun dismissDialog() = show(null)

    fun changeName(value: String) {
        val dialog = state.value.dialog as? AgentDialog.Rename ?: return
        show(dialog.copy(name = value))
    }

    fun confirmDialog() {
        when (val target = state.value.dialog) {
            null -> return
            is AgentDialog.Delete -> write { repository.delete(target.id) }
            is AgentDialog.Rename -> if (target.name.isNotBlank()) {
                write { repository.rename(target.id, target.name) }
            }
        }
    }

    private fun show(dialog: AgentDialog?) {
        if (!state.value.saving) state.update { it.copy(dialog = dialog, saveFailed = false) }
    }

    private fun write(action: suspend () -> Unit) {
        if (state.value.saving) return
        state.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                action()
                state.update { it.copy(saving = false, dialog = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }
}
