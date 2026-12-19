package dev.portfolio.tensorpass.domain.agents

/**
 * Future transport boundary. No implementation is bound in preview mode.
 * This is distinct from the Wallet enum, which only identifies a demo provider.
 */
fun interface AiProvider {
    suspend fun reply(agent: Agent, history: List<ChatMessage>): String
}
