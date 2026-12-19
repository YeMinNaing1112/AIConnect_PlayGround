package dev.portfolio.tensorpass.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.portfolio.tensorpass.data.agents.AgentDatabase
import dev.portfolio.tensorpass.data.agents.AgentRepositoryImpl
import dev.portfolio.tensorpass.domain.agents.AgentRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AgentModule {
    @Binds
    @Singleton
    abstract fun repository(impl: AgentRepositoryImpl): AgentRepository

    companion object {
        @Provides
        @Singleton
        fun database(@ApplicationContext context: Context): AgentDatabase =
            Room.databaseBuilder(context, AgentDatabase::class.java, "agents.db").build()

        @Provides
        fun dao(database: AgentDatabase) = database.agentDao()
    }
}
