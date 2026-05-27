package dev.manuelnoriega.retrodroidsync.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import dev.manuelnoriega.retrodroidsync.data.database.dao.ConsoleConfigDao
import dev.manuelnoriega.retrodroidsync.data.database.entity.ConsoleConfigEntity
import dev.manuelnoriega.retrodroidsync.data.network.SyncApiService
import dev.manuelnoriega.retrodroidsync.domain.model.ConsoleConfig
import dev.manuelnoriega.retrodroidsync.domain.model.SyncStatus
import dev.manuelnoriega.retrodroidsync.domain.repository.ISyncRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SyncRepositoryImpl(
    private val context: Context,
    private val consoleConfigDao: ConsoleConfigDao,
    private val apiService: SyncApiService
) : ISyncRepository {

    companion object {
        private const val TAG = "RetrodroidSync"
    }

    override fun getConsoleConfigs(): Flow<List<ConsoleConfig>> {
        return consoleConfigDao.getConsoleConfigsFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getConsoleConfigById(id: String): ConsoleConfig? {
        return consoleConfigDao.getConsoleConfigById(id)?.toDomain()
    }

    override suspend fun saveConsoleConfig(config: ConsoleConfig) {
        consoleConfigDao.insertConsoleConfig(ConsoleConfigEntity.fromDomain(config))
    }

    override suspend fun deleteConsoleConfig(id: String) {
        consoleConfigDao.deleteConsoleConfig(id)
    }

    override suspend fun syncConsoleSaves(config: ConsoleConfig): Result<Unit> = withContext(Dispatchers.IO) {
        Log.i(TAG, "Iniciando sincronización para la consola: ${config.name} (Emulador: ${config.emulatorName})")
        try {
            // Crear un archivo zip temporal en el directorio cache de la app
            val tempZipFile = File(context.cacheDir, "${config.emulatorName}-${System.currentTimeMillis()}.zip")
            Log.d(TAG, "Creando archivo temporal ZIP: ${tempZipFile.absolutePath}")

            if (config.localUri.startsWith("content://")) {
                // MODO SAF (Storage Access Framework)
                val treeUri = Uri.parse(config.localUri)
                Log.d(TAG, "Resolviendo directorio local SAF desde URI: $treeUri")
                val rootDirectory = DocumentFile.fromTreeUri(context, treeUri)
                
                if (rootDirectory == null || !rootDirectory.exists() || !rootDirectory.isDirectory) {
                    Log.e(TAG, "Error: El directorio local SAF para ${config.name} no existe o no es accesible.")
                    updateSyncStatus(config, SyncStatus.ERROR)
                    return@withContext Result.failure(Exception("Directorio local SAF no encontrado o inaccesible"))
                }

                ZipOutputStream(BufferedOutputStream(FileOutputStream(tempZipFile))).use { zipOut ->
                    zipDirectorySaf(rootDirectory, "", zipOut)
                }
            } else {
                // MODO FILE SYSTEM DIRECTO (MANAGE_EXTERNAL_STORAGE)
                var rawPath = config.localUri
                
                // Normalización inteligente de rutas locales de Android/data
                if (rawPath.startsWith("/android/data", ignoreCase = true)) {
                    rawPath = "/storage/emulated/0/Android/data" + rawPath.substring(13)
                } else if (rawPath.startsWith("android/data", ignoreCase = true)) {
                    rawPath = "/storage/emulated/0/Android/data" + rawPath.substring(12)
                } else if (rawPath.startsWith("/storage/emulated/0/android/data", ignoreCase = true)) {
                    rawPath = "/storage/emulated/0/Android/data" + rawPath.substring(32)
                }

                val rootDirectory = if (rawPath.startsWith("/")) {
                    File(rawPath)
                } else {
                    File(android.os.Environment.getExternalStorageDirectory(), rawPath)
                }
                Log.d(TAG, "Resolviendo directorio local físico normalizado: ${rootDirectory.absolutePath}")

                if (!rootDirectory.exists() || !rootDirectory.isDirectory) {
                    Log.e(TAG, "Error: El directorio local físico para ${config.name} no existe o no es accesible en: ${rootDirectory.absolutePath}")
                    updateSyncStatus(config, SyncStatus.ERROR)
                    return@withContext Result.failure(Exception("Directorio local físico no encontrado en: ${rootDirectory.name}"))
                }

                ZipOutputStream(BufferedOutputStream(FileOutputStream(tempZipFile))).use { zipOut ->
                    zipDirectoryRaw(rootDirectory, "", zipOut)
                }
            }

            if (!tempZipFile.exists() || tempZipFile.length() == 0L) {
                Log.w(TAG, "El directorio de partidas de ${config.name} está vacío o no contiene archivos válidos.")
                tempZipFile.delete()
                updateSyncStatus(config, SyncStatus.SUCCESS)
                return@withContext Result.success(Unit)
            }

            Log.d(TAG, "ZIP generado exitosamente. Tamaño: ${tempZipFile.length()} bytes. Preparando petición multipart...")

            // Construir el RequestBody para el nombre del emulador y el MultipartBody.Part para el archivo
            val emulatorPart = config.emulatorName.toRequestBody("text/plain".toMediaTypeOrNull())
            val requestFile = tempZipFile.asRequestBody("application/zip".toMediaTypeOrNull())
            val filePart = MultipartBody.Part.createFormData("file", tempZipFile.name, requestFile)

            Log.i(TAG, "Enviando archivo ZIP al servidor backend...")
            // Realizar llamada de subida con Retrofit
            val response = apiService.uploadSaveFile(emulatorPart, filePart)
            
            Log.d(TAG, "Petición HTTP finalizada. Limpiando archivo temporal zip...")
            // Eliminar archivo zip temporal del almacenamiento cache
            tempZipFile.delete()

            if (response.isSuccessful) {
                Log.i(TAG, "✓ Sincronización exitosa para la consola ${config.name}. Código HTTP: ${response.code()}")
                updateSyncStatus(config, SyncStatus.SUCCESS)
                Result.success(Unit)
            } else {
                val errorBody = response.errorBody()?.string() ?: ""
                Log.e(TAG, "✗ Fallo en la sincronización del servidor. Código HTTP: ${response.code()}. Mensaje: ${response.message()}. Error: $errorBody")
                updateSyncStatus(config, SyncStatus.ERROR)
                Result.failure(Exception("Fallo en sincronización. Código HTTP: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "✗ Excepción crítica durante la sincronización de la consola ${config.name}: ${e.message}", e)
            updateSyncStatus(config, SyncStatus.ERROR)
            Result.failure(e)
        }
    }

    private suspend fun updateSyncStatus(config: ConsoleConfig, status: SyncStatus) {
        val updated = config.copy(
            lastSyncTime = System.currentTimeMillis(),
            lastSyncStatus = status
        )
        consoleConfigDao.insertConsoleConfig(ConsoleConfigEntity.fromDomain(updated))
    }

    private fun zipDirectorySaf(dir: DocumentFile, basePath: String, zipOut: ZipOutputStream) {
        val files = dir.listFiles()
        val buffer = ByteArray(4096)
        
        files.forEach { file ->
            if (file.isDirectory) {
                Log.v(TAG, "Comprimiendo subdirectorio SAF: ${file.name}")
                zipDirectorySaf(file, "$basePath${file.name}/", zipOut)
            } else if (file.isFile) {
                val entryName = "$basePath${file.name}"
                Log.v(TAG, "Comprimiendo archivo de partida SAF: $entryName")
                zipOut.putNextEntry(ZipEntry(entryName))
                context.contentResolver.openInputStream(file.uri)?.use { input ->
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        zipOut.write(buffer, 0, bytesRead)
                    }
                }
                zipOut.closeEntry()
            }
        }
    }

    private fun zipDirectoryRaw(dir: File, basePath: String, zipOut: ZipOutputStream) {
        val files = dir.listFiles() ?: return
        val buffer = ByteArray(4096)
        
        files.forEach { file ->
            if (file.isDirectory) {
                Log.v(TAG, "Comprimiendo subdirectorio físico: ${file.name}")
                zipDirectoryRaw(file, "$basePath${file.name}/", zipOut)
            } else if (file.isFile) {
                val entryName = "$basePath${file.name}"
                Log.v(TAG, "Comprimiendo archivo de partida físico: $entryName")
                zipOut.putNextEntry(ZipEntry(entryName))
                file.inputStream().use { input ->
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        zipOut.write(buffer, 0, bytesRead)
                    }
                }
                zipOut.closeEntry()
            }
        }
    }
}
