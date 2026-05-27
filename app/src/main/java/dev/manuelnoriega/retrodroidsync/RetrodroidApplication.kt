package dev.manuelnoriega.retrodroidsync

import android.app.Application
import dev.manuelnoriega.retrodroidsync.data.database.RetrodroidDatabase
import dev.manuelnoriega.retrodroidsync.data.network.SyncApiService
import dev.manuelnoriega.retrodroidsync.data.repository.SyncRepositoryImpl
import dev.manuelnoriega.retrodroidsync.domain.repository.ISyncRepository
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RetrodroidApplication : Application() {

    lateinit var syncRepository: ISyncRepository
        private set

    override fun onCreate() {
        super.onCreate()

        // Inicializar Base de Datos de Room
        val database = RetrodroidDatabase.getDatabase(this)

        // Configurar OkHttpClient para logs
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        }
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .build()

        // Configurar Retrofit con la URL base del Backend local
        val retrofit = Retrofit.Builder()
            .baseUrl("http://192.168.0.38:8080/") // IP por defecto para apuntar a localhost de la máquina de desarrollo desde el Emulador de Android
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val apiService = retrofit.create(SyncApiService::class.java)

        // Inicializar Repositorio
        syncRepository = SyncRepositoryImpl(
            context = this,
            consoleConfigDao = database.consoleConfigDao(),
            apiService = apiService
        )
    }
}
