package dev.manuelnoriega.retrodroidsync.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.manuelnoriega.retrodroidsync.RetrodroidApplication
import kotlinx.coroutines.flow.first

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // Acceder de forma segura al repositorio de sincronización a través de la clase de aplicación
        val app = applicationContext as RetrodroidApplication
        val repository = app.syncRepository

        return try {
            val configs = repository.getConsoleConfigs().first()
            var anyFailure = false

            for (config in configs) {
                if (config.localUri.isNotEmpty()) {
                    val result = repository.syncConsoleSaves(config)
                    if (result.isFailure) {
                        anyFailure = true
                    }
                }
            }

            if (anyFailure) {
                Result.retry() // Permite a WorkManager reintentar bajo políticas predefinidas
            } else {
                Result.success()
            }
        } catch (e: Exception) {
            Result.failure()
        }
    }
}
