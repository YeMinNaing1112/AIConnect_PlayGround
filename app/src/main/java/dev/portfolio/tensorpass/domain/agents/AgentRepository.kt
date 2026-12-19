package dev.portfolio.tensorpass.domain.agents

import dev.portfolio.tensorpass.domain.wallet.AiProvider as ProviderId
import kotlinx.coroutines.flow.Flow

interface AgentRepository {
    fun agents(): Flow<List<Agent>>
    fun agent(id: Long): Flow<Agent?>
    fun messages(agentId: Long): Flow<List<ChatMessage>>
    suspend fun create(description: String, provider: ProviderId?): Long
    suspend fun rename(id: Long, name: String)
    suspend fun delete(id: Long)
    suspend fun send(agentId: Long, text: String)
}
