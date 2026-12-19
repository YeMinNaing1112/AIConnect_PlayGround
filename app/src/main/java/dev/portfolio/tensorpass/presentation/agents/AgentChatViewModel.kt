package dev.portfolio.tensorpass.presentation.agents

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.portfolio.tensorpass.domain.agents.AgentRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AgentChatViewModel @Inject constructor(
    private val repository: AgentRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val id = checkNotNull(savedStateHandle.get<Long>("agentId"))
    private val state = MutableStateFlow(AgentChatUiState())
    val uiState = state.asStateFlow()
    private var observation: Job? = null

    init { reload() }

    fun reload() {
        observation?.cancel()
        state.update { it.copy(loading = true, loadFailed = false) }
        observation = viewModelScope.launch {
            combine(repository.agent(id), repository.messages(id)) { agent, messages -> agent to messages }
                .catch { state.update { it.copy(loading = false, loadFailed = true) } }
                .collect { (agent, messages) ->
                    state.update { it.copy(loading = false, agent = agent, messages = messages) }
                }
        }
    }

    fun type(value: String) {
        state.update { it.copy(draft = value, saveFailed = false) }
    }

    fun send() {
        val current = state.value
        val text = current.draft.trim()
        if (text.isEmpty() || current.saving || current.agent == null || current.loadFailed) return
        state.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                repository.send(id, text)
                // Only the user's message is written. Preview mode makes no provider request.
                state.update { it.copy(saving = false, draft = if (it.draft == current.draft) "" else it.draft) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }
}
