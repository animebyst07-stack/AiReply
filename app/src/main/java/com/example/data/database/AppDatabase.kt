package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.TelegramAccount
import com.example.data.model.ChatConfig
import com.example.data.model.AgentLog
import com.example.data.dao.TelegramAccountDao
import com.example.data.dao.ChatConfigDao
import com.example.data.dao.AgentLogDao

@Database(
    entities = [TelegramAccount::class, ChatConfig::class, AgentLog::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun telegramAccountDao(): TelegramAccountDao
    abstract fun chatConfigDao(): ChatConfigDao
    abstract fun agentLogDao(): AgentLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tg_ai_agents_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
