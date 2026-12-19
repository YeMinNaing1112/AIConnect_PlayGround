package dev.portfolio.tensorpass.presentation.agents

import androidx.lifecycle.SavedStateHandle
import dev.portfolio.tensorpass.data.wallet.DemoWalletRepository
import dev.portfolio.tensorpass.domain.agents.Agent
import dev.portfolio.tensorpass.domain.agents.AgentRepository
import dev.portfolio.tensorpass.domain.agents.ChatMessage
import dev.portfolio.tensorpass.domain.wallet.AiProvider
import dev.portfolio.tensorpass.presentation.wallet.WalletStatus
import dev.portfolio.tensorpass.presentation.wallet.WalletViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AgentsViewModelTest {
    private val repository = TestStore()
    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun disconnectedWalletStillAllowsLocalCreationAndChat() = runTest {
        val wallet = WalletViewModel(DemoWalletRepository())
        val agents = AgentsViewModel(repository)
        assertTrue(agents.uiState.value.loading)
        runCurrent()
        wallet.requestRemoval(AiProvider.ChatGPT)
        wallet.confirmRemoval()
        runCurrent()
        assertEquals(WalletStatus.Disconnected, wallet.uiState.value.status)
        agents.describe("  Local tutor ")
        agents.create(wallet.uiState.value.wallet?.selectedProvider)
        runCurrent()
        val row = agents.uiState.value.agents.single()
        assertNull(row.demoProvider)
        assertEquals("Local tutor", row.description)
        assertEquals(row.id, agents.uiState.value.openChatId)
        agents.chatOpened()
        assertNull(agents.uiState.value.openChatId)
        val chat = chat(row.id)
        runCurrent()
        chat.type(" My own words ")
        chat.send()
        chat.send()
        runCurrent()
        assertEquals("My own words", chat.uiState.value.messages.single().text)
        assertEquals("", chat.uiState.value.draft)
        val reopened = chat(row.id)
        runCurrent()
        assertEquals(chat.uiState.value.messages, reopened.uiState.value.messages)
    }

    @Test fun creationReadsCurrentWalletSelectionAndGuardsDuplicateTaps() = runTest {
        val wallet = WalletViewModel(DemoWalletRepository())
        val agents = AgentsViewModel(repository)
        runCurrent()
        wallet.addAccount(AiProvider.Claude)
        runCurrent()
        agents.describe("Explain contracts")
        agents.create(wallet.uiState.value.wallet!!.selectedProvider)
        agents.create(AiProvider.ChatGPT)
        runCurrent()
        assertEquals(AiProvider.Claude, agents.uiState.value.agents.single().demoProvider)
        assertEquals("", agents.uiState.value.description)
    }

    @Test fun emptyInputCannotCreateRenameOrSend() = runTest {
        val model = AgentsViewModel(repository)
        model.describe(" \n")
        model.create(null)
        runCurrent()
        assertTrue(model.uiState.value.agents.isEmpty())
        val id = repository.create("Tutor", null)
        val chat = chat(id)
        runCurrent()
        model.edit(model.uiState.value.agents.single())
        model.changeName("  ")
        model.confirmDialog()
        chat.type("   ")
        chat.send()
        runCurrent()
        assertEquals("Tutor", model.uiState.value.agents.single().name)
        assertTrue(chat.uiState.value.messages.isEmpty())
    }

    @Test fun confirmRenamesAndCancelPreventsDeletion() = runTest {
        val model = AgentsViewModel(repository)
        repository.create("Agent", null)
        runCurrent()
        model.edit(model.uiState.value.agents.single())
        model.changeName("Dinner plans")
        model.confirmDialog()
        runCurrent()
        val row = model.uiState.value.agents.single()
        assertEquals("Dinner plans", row.name)
        model.requestDelete(row)
        model.dismissDialog()
        model.confirmDialog()
        runCurrent()
        assertEquals(row, model.uiState.value.agents.single())
        model.requestDelete(row)
        model.confirmDialog()
        runCurrent()
        assertTrue(model.uiState.value.agents.isEmpty())
    }

    @Test fun readAndWriteFailuresCanBeRetriedWithoutLosingDrafts() = runTest {
        repository.fail = true
        val model = AgentsViewModel(repository)
        runCurrent()
        assertTrue(model.uiState.value.loadFailed)
        repository.fail = false
        model.reload()
        runCurrent()
        assertFalse(model.uiState.value.loadFailed)
        repository.fail = true
        model.describe("Read notes")
        model.create(null)
        runCurrent()
        assertTrue(model.uiState.value.saveFailed)
        assertEquals("Read notes", model.uiState.value.description)
        repository.fail = false
        model.create(null)
        runCurrent()
        val chat = chat(model.uiState.value.agents.single().id)
        runCurrent()
        repository.fail = true
        chat.type("Keep me")
        chat.send()
        runCurrent()
        assertTrue(chat.uiState.value.saveFailed)
        assertEquals("Keep me", chat.uiState.value.draft)
        repository.fail = false
        chat.send()
        runCurrent()
        assertEquals("Keep me", chat.uiState.value.messages.single().text)
    }

    private fun chat(id: Long) = AgentChatViewModel(repository, SavedStateHandle(mapOf("agentId" to id)))

    private class TestStore : AgentRepository {
        var fail = false
        private val rows = MutableStateFlow(emptyList<Agent>())
        private val history = MutableStateFlow(emptyList<ChatMessage>())
        override fun agents() = if (fail) flow<List<Agent>> { error("Read failure") } else rows
        override fun agent(id: Long) = rows.map { list -> list.find { it.id == id } }
        override fun messages(agentId: Long) = history.map { list -> list.filter { it.agentId == agentId } }
        override suspend fun create(description: String, provider: AiProvider?): Long {
            check(!fail)
            val id = rows.value.size + 1L
            rows.value += Agent(id, description, description, provider, 0, null)
            return id
        }
        override suspend fun rename(id: Long, name: String) {
            rows.value = rows.value.map { if (it.id == id) it.copy(name = name) else it }
        }
        override suspend fun delete(id: Long) {
            rows.value = rows.value.filterNot { it.id == id }
        }
        override suspend fun send(agentId: Long, text: String) {
            check(!fail)
            history.value += ChatMessage(history.value.size + 1L, agentId, text, 0)
        }
    }
}
