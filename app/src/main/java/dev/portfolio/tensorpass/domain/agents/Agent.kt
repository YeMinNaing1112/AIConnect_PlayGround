package dev.portfolio.tensorpass.domain.agents

import dev.portfolio.tensorpass.domain.wallet.AiProvider as ProviderId

/** A list projection. The demo provider records a choice at creation, never an account. */
data class Agent(
    val id: Long,
    val name: String,
    val description: String,
    val demoProvider: ProviderId?,
    val updatedAt: Long,
    val latestMessage: String?
)
