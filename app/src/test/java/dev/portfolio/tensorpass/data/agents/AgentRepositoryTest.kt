package dev.portfolio.tensorpass.data.agents

import android.app.Application
import androidx.room.Room
import dev.portfolio.tensorpass.domain.wallet.AiProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AgentRepositoryTest {
    private val file = "agent-test.db"
    private val context get() = RuntimeEnvironment.getApplication()
    private lateinit var db: AgentDatabase
    private lateinit var repository: AgentRepositoryImpl

    @Before fun open() {
        db = Room.databaseBuilder(context, AgentDatabase::class.java, file).build()
        repository = AgentRepositoryImpl(db.agentDao())
    }

    @After fun cleanup() {
        db.close()
        context.deleteDatabase(file)
    }

    @Test fun renamedAgentAndOrderedHistorySurviveReopening() = runBlocking {
        val id = repository.create("  Plan meals  ", AiProvider.Claude)
        val other = repository.create("Tutor", null)
        assertEquals("Plan meals", repository.agent(id).first()!!.name)
        repository.send(id, "  Monday  ")
        repository.send(other, "Hebrew")
        repository.send(id, "Tuesday")
        repository.rename(id, "  Dinners  ")
        db.close()
        open()

        val agent = repository.agents().first().single { it.id == id }
        assertEquals("Dinners", agent.name)
        assertEquals("Plan meals", agent.description)
        assertEquals(AiProvider.Claude, agent.demoProvider)
        assertEquals("Tuesday", agent.latestMessage)
        assertEquals(listOf("Monday", "Tuesday"), repository.messages(id).first().map { it.text })
        assertEquals("Hebrew", repository.messages(other).first().single().text)
    }

    @Test fun deletionCascadesOnlyForTargetAgent() = runBlocking {
        val one = repository.create("A", null)
        val two = repository.create("B", null)
        repository.send(one, "Remove this")
        repository.send(two, "Keep this")
        repository.delete(one)
        db.close()
        open()
        assertNull(repository.agent(one).first())
        assertTrue(repository.messages(one).first().isEmpty())
        assertEquals(two, repository.agents().first().single().id)
        assertEquals("Keep this", repository.messages(two).first().single().text)
        assertTrue(runCatching { repository.send(one, "orphan") }.isFailure)
    }

    @Test fun blankValuesNeverReachStorage() = runBlocking {
        assertTrue(runCatching { repository.create("   ", null) }.exceptionOrNull() is IllegalArgumentException)
        val id = repository.create("Local", null)
        assertTrue(runCatching { repository.rename(id, "\t") }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { repository.send(id, "\n") }.exceptionOrNull() is IllegalArgumentException)
        assertEquals("Local", repository.agents().first().single().name)
        assertTrue(repository.messages(id).first().isEmpty())
    }
}
