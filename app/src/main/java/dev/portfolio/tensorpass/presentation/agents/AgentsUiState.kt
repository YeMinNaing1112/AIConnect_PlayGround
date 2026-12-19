package dev.portfolio.tensorpass.presentation.agents

import dev.portfolio.tensorpass.domain.agents.Agent
import dev.portfolio.tensorpass.domain.agents.ChatMessage

sealed interface AgentDialog {
    data class Rename(val id: Long, val name: String) : AgentDialog
    data class Delete(val id: Long, val name: String) : AgentDialog
}

data class AgentsUiState(
    val agents: List<Agent> = emptyList(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val description: String = "",
    val dialog: AgentDialog? = null,
    val openChatId: Long? = null
)

data class AgentChatUiState(
    val agent: Agent? = null,
    val messages: List<ChatMessage> = emptyList(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val draft: String = ""
)
