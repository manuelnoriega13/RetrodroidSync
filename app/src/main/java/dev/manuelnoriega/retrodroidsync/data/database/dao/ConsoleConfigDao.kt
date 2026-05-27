package dev.manuelnoriega.retrodroidsync.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.manuelnoriega.retrodroidsync.data.database.entity.ConsoleConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsoleConfigDao {
    @Query("SELECT * FROM console_configs")
    fun getConsoleConfigsFlow(): Flow<List<ConsoleConfigEntity>>

    @Query("SELECT * FROM console_configs")
    suspend fun getConsoleConfigsList(): List<ConsoleConfigEntity>

    @Query("SELECT * FROM console_configs WHERE id = :id")
    suspend fun getConsoleConfigById(id: String): ConsoleConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsoleConfig(config: ConsoleConfigEntity)

    @Query("DELETE FROM console_configs WHERE id = :id")
    suspend fun deleteConsoleConfig(id: String)
}
