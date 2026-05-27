package dev.manuelnoriega.retrodroidsync.domain.model

data class ConsoleConfig(
    val id: String,
    val name: String, // Ej. "PlayStation Portable", "Nintendo NES"
    val emulatorName: String, // Ej. "ppsspp", "nestopia" (usado en el backend como identificador)
    val localUri: String, // Uri de Storage Access Framework persistente
    val lastSyncTime: Long? = null,
    val lastSyncStatus: SyncStatus = SyncStatus.PENDING
)

enum class SyncStatus {
    PENDING,
    SUCCESS,
    ERROR
}
