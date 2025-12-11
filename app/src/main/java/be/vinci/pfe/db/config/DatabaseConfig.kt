package be.vinci.pfe.db.config

import android.content.Context
import android.util.Log
import androidx.room.Room
import be.vinci.pfe.db.AppDatabase


object DatabaseConfig {

    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        Log.d("mylog", "GET DATABASE")
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "pfe_app_database"
            )
                .build()
            INSTANCE = instance
            instance
        }
    }
}