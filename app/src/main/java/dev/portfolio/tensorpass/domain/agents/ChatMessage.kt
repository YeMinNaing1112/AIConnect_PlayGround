package dev.portfolio.tensorpass.domain.agents

/** The preview stores only messages authored by the local user. */
data class ChatMessage(val id: Long, val agentId: Long, val text: String, val createdAt: Long)
