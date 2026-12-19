package dev.portfolio.tensorpass.data.agents

import dev.portfolio.tensorpass.domain.wallet.AiProvider as ProviderId
import dev.portfolio.tensorpass.domain.agents.AgentRepository
import javax.inject.Inject

class AgentRepositoryImpl @Inject constructor(private val dao: AgentDao) : AgentRepository {
    override fun agents() = dao.agents()
    override fun agent(id: Long) = dao.agent(id)
    override fun messages(agentId: Long) = dao.messages(agentId)

    override suspend fun create(description: String, provider: ProviderId?): Long {
        val text = checked(description)
        val firstLine = text.lineSequence().first().trim()
        val name = firstLine.take(60).dropLastWhile { it.isHighSurrogate() }.trimEnd()
        return dao.insertAgent(AgentRow(
            name = name, description = text, demoProvider = provider, createdAt = System.currentTimeMillis()
        ))
    }

    override suspend fun rename(id: Long, name: String) {
        check(dao.rename(id, checked(name)) == 1)
    }

    override suspend fun delete(id: Long) {
        check(dao.delete(id) == 1)
    }

    override suspend fun send(agentId: Long, text: String) {
        dao.insertMessage(MessageRow(agentId = agentId, text = checked(text), createdAt = System.currentTimeMillis()))
    }

    private fun checked(text: String) = text.trim().also { require(it.isNotBlank()) }
}
