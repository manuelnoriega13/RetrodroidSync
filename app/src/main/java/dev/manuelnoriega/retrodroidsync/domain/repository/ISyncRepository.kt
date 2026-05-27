package dev.manuelnoriega.retrodroidsync.domain.repository

import dev.manuelnoriega.retrodroidsync.domain.model.ConsoleConfig
import kotlinx.coroutines.flow.Flow

interface ISyncRepository {
    fun getConsoleConfigs(): Flow<List<ConsoleConfig>>
    suspend fun getConsoleConfigById(id: String): ConsoleConfig?
    suspend fun saveConsoleConfig(config: ConsoleConfig)
    suspend fun deleteConsoleConfig(id: String)
    suspend fun syncConsoleSaves(config: ConsoleConfig): Result<Unit>
}
