package com.example.data.dao

import androidx.room.*
import com.example.data.model.TelegramAccount
import com.example.data.model.ChatConfig
import com.example.data.model.AgentLog
import kotlinx.coroutines.flow.Flow

@Dao
interface TelegramAccountDao {
    @Query("SELECT * FROM telegram_accounts ORDER BY id DESC")
    fun getAllAccounts(): Flow<List<TelegramAccount>>

    @Query("SELECT * FROM telegram_accounts WHERE id = :id")
    suspend fun getAccountById(id: Int): TelegramAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: TelegramAccount): Long

    @Update
    suspend fun updateAccount(account: TelegramAccount)

    @Query("DELETE FROM telegram_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: Int)
}

@Dao
interface ChatConfigDao {
    @Query("SELECT * FROM chat_configs WHERE accountId = :accountId ORDER BY lastMessageTime DESC")
    fun getConfigsForAccount(accountId: Int): Flow<List<ChatConfig>>

    @Query("SELECT * FROM chat_configs WHERE accountId = :accountId AND chatId = :chatId LIMIT 1")
    suspend fun getConfigByChatId(accountId: Int, chatId: String): ChatConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: ChatConfig)

    @Update
    suspend fun updateConfig(config: ChatConfig)

    @Query("DELETE FROM chat_configs WHERE id = :id")
    suspend fun deleteConfigById(id: Int)
}

@Dao
interface AgentLogDao {
    @Query("SELECT * FROM agent_logs WHERE accountId = :accountId ORDER BY timestamp DESC LIMIT 300")
    fun getLogsForAccount(accountId: Int): Flow<List<AgentLog>>

    @Query("SELECT * FROM agent_logs ORDER BY timestamp DESC LIMIT 50")
    fun getAllLogs(): Flow<List<AgentLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AgentLog)

    @Query("DELETE FROM agent_logs WHERE accountId = :accountId")
    suspend fun clearLogsForAccount(accountId: Int)
}
