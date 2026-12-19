package dev.portfolio.tensorpass.data.agents

import dev.portfolio.tensorpass.domain.wallet.AiProvider as ProviderId
import androidx.room.*
import dev.portfolio.tensorpass.domain.agents.Agent
import dev.portfolio.tensorpass.domain.agents.ChatMessage
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "agents")
data class AgentRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val demoProvider: ProviderId?,
    val createdAt: Long
)

@Entity(
    tableName = "messages",
    foreignKeys = [ForeignKey(
        entity = AgentRow::class,
        parentColumns = ["id"],
        childColumns = ["agentId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("agentId")]
)
data class MessageRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agentId: Long,
    val text: String,
    val createdAt: Long
)

// A single indexed query also invalidates the list when a new local message arrives.
private const val AGENT_SUMMARY = """
    SELECT a.id, a.name, a.description, a.demoProvider, m.text AS latestMessage,
           COALESCE(m.createdAt, a.createdAt) AS updatedAt
    FROM agents AS a
    LEFT JOIN messages AS m ON m.id = (
        SELECT MAX(id) FROM messages WHERE agentId = a.id
    )
"""

@Dao
interface AgentDao {
    @Query(AGENT_SUMMARY + " ORDER BY updatedAt DESC, a.id DESC")
    fun agents(): Flow<List<Agent>>

    @Query(AGENT_SUMMARY + " WHERE a.id = :id")
    fun agent(id: Long): Flow<Agent?>

    @Query("SELECT * FROM messages WHERE agentId = :agentId ORDER BY id ASC")
    fun messages(agentId: Long): Flow<List<ChatMessage>>

    @Insert
    suspend fun insertAgent(row: AgentRow): Long

    @Query("UPDATE agents SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String): Int

    @Query("DELETE FROM agents WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Insert
    suspend fun insertMessage(row: MessageRow)
}

@Database(entities = [AgentRow::class, MessageRow::class], version = 1)
abstract class AgentDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao
}
