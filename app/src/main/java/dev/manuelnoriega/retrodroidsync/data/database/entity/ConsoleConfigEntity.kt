package dev.manuelnoriega.retrodroidsync.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import dev.manuelnoriega.retrodroidsync.domain.model.ConsoleConfig
import dev.manuelnoriega.retrodroidsync.domain.model.SyncStatus

@Entity(tableName = "console_configs")
data class ConsoleConfigEntity(
    @PrimaryKey val id: String,
    val name: String,
    val emulatorName: String,
    val localUri: String,
    val lastSyncTime: Long?,
    val lastSyncStatus: String
) {
    fun toDomain(): ConsoleConfig = ConsoleConfig(
        id = id,
        name = name,
        emulatorName = emulatorName,
        localUri = localUri,
        lastSyncTime = lastSyncTime,
        lastSyncStatus = try {
            SyncStatus.valueOf(lastSyncStatus)
        } catch (e: Exception) {
            SyncStatus.PENDING
        }
    )

    companion object {
        fun fromDomain(config: ConsoleConfig): ConsoleConfigEntity = ConsoleConfigEntity(
            id = config.id,
            name = config.name,
            emulatorName = config.emulatorName,
            localUri = config.localUri,
            lastSyncTime = config.lastSyncTime,
            lastSyncStatus = config.lastSyncStatus.name
        )
    }
}
