package dev.manuelnoriega.retrodroidsync.presentation.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dev.manuelnoriega.retrodroidsync.RetrodroidApplication
import dev.manuelnoriega.retrodroidsync.domain.model.ConsoleConfig
import dev.manuelnoriega.retrodroidsync.domain.model.SyncStatus
import dev.manuelnoriega.retrodroidsync.worker.SyncWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.TimeUnit

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as RetrodroidApplication).syncRepository
    private val workManager = WorkManager.getInstance(application)

    // Exponer el flujo de base de datos como un StateFlow observable por Compose
    val consoleConfigs: StateFlow<List<ConsoleConfig>> = repository.getConsoleConfigs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _syncEvents = kotlinx.coroutines.flow.MutableSharedFlow<String>()
    val syncEvents = _syncEvents.asSharedFlow()

    init {
        setupPeriodicSync()
    }

    /**
     * Programa la sincronización periódica en segundo plano usando WorkManager.
     * Requiere que el dispositivo tenga conexión activa a internet.
     */
    private fun setupPeriodicSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicSyncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
            2, TimeUnit.HOURS // Ejecutar periódicamente cada 2 horas
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            "retrodroid_sync_periodic",
            ExistingPeriodicWorkPolicy.KEEP, // Mantiene la tarea programada existente para evitar re-programaciones
            periodicSyncRequest
        )
    }

    /**
     * Agrega una nueva consola a la base de datos de Room.
     */
    fun addConsoleConfig(name: String, emulatorName: String, localUri: String) {
        viewModelScope.launch {
            val newConfig = ConsoleConfig(
                id = UUID.randomUUID().toString(),
                name = name,
                emulatorName = emulatorName,
                localUri = localUri,
                lastSyncTime = null,
                lastSyncStatus = SyncStatus.PENDING
            )
            repository.saveConsoleConfig(newConfig)
        }
    }

    /**
     * Elimina una consola configurada de Room.
     */
    fun deleteConsoleConfig(id: String) {
        viewModelScope.launch {
            repository.deleteConsoleConfig(id)
        }
    }

    /**
     * Fuerza de manera explícita la sincronización inmediata de una consola.
     * Emite el resultado exacto o el stacktrace de error a través de _syncEvents.
     */
    fun forceSync(config: ConsoleConfig) {
        viewModelScope.launch {
            val result = repository.syncConsoleSaves(config)
            result.fold(
                onSuccess = {
                    _syncEvents.emit("✓ Sincronización exitosa para ${config.name}")
                },
                onFailure = { error ->
                    _syncEvents.emit("✗ Fallo en ${config.name}: ${error.localizedMessage ?: "Error de conexión"}")
                }
            )
        }
    }
}
