package dev.manuelnoriega.retrodroidsync.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dev.manuelnoriega.retrodroidsync.data.database.dao.ConsoleConfigDao
import dev.manuelnoriega.retrodroidsync.data.database.entity.ConsoleConfigEntity

@Database(entities = [ConsoleConfigEntity::class], version = 1, exportSchema = false)
abstract class RetrodroidDatabase : RoomDatabase() {
    abstract fun consoleConfigDao(): ConsoleConfigDao

    companion object {
        @Volatile
        private var INSTANCE: RetrodroidDatabase? = null

        fun getDatabase(context: Context): RetrodroidDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RetrodroidDatabase::class.java,
                    "retrodroid_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
