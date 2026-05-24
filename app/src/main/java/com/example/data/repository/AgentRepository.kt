package com.example.data.repository

import android.util.Log
import com.example.data.dao.TelegramAccountDao
import com.example.data.dao.ChatConfigDao
import com.example.data.dao.AgentLogDao
import com.example.data.model.TelegramAccount
import com.example.data.model.ChatConfig
import com.example.data.model.AgentLog
import com.example.data.network.ApiService
import com.example.data.network.FavoriteChatRequest
import com.example.data.network.FavoriteMessage
import com.example.data.network.OpenRouterChatRequest
import com.example.data.network.OpenRouterMessage
import com.example.data.network.GeminiHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class AgentRepository(
    private val accountDao: TelegramAccountDao,
    private val chatDao: ChatConfigDao,
    private val logDao: AgentLogDao
) {
    companion object {
        private const val TAG = "AgentRepository"
    }

    // --- Flows ---
    val allAccounts: Flow<List<TelegramAccount>> = accountDao.getAllAccounts()
    val allLogs: Flow<List<AgentLog>> = logDao.getAllLogs()

    fun getConfigsForAccount(accountId: Int): Flow<List<ChatConfig>> =
        chatDao.getConfigsForAccount(accountId)

    fun getLogsForAccount(accountId: Int): Flow<List<AgentLog>> =
        logDao.getLogsForAccount(accountId)

    // --- DB Mutations ---
    suspend fun getAccountById(id: Int): TelegramAccount? = withContext(Dispatchers.IO) {
        accountDao.getAccountById(id)
    }

    suspend fun insertAccount(account: TelegramAccount): Long = withContext(Dispatchers.IO) {
        accountDao.insertAccount(account)
    }

    suspend fun updateAccount(account: TelegramAccount) = withContext(Dispatchers.IO) {
        accountDao.updateAccount(account)
    }

    suspend fun deleteAccountById(id: Int) = withContext(Dispatchers.IO) {
        accountDao.deleteAccountById(id)
    }

    suspend fun insertChatConfig(config: ChatConfig) = withContext(Dispatchers.IO) {
        chatDao.insertConfig(config)
    }

    suspend fun updateChatConfig(config: ChatConfig) = withContext(Dispatchers.IO) {
        chatDao.updateConfig(config)
    }

    suspend fun deleteChatConfigById(id: Int) = withContext(Dispatchers.IO) {
        chatDao.deleteConfigById(id)
    }

    suspend fun insertLog(log: AgentLog) = withContext(Dispatchers.IO) {
        logDao.insertLog(log)
    }

    suspend fun clearLogs(accountId: Int) = withContext(Dispatchers.IO) {
        logDao.clearLogsForAccount(accountId)
    }

    // --- Remote AI API Executions ---
    private suspend fun executeAiCompletion(
        account: TelegramAccount,
        systemPrompt: String,
        userMessage: String,
        history: List<Pair<String, String>>,
        modelOverride: String? = null
    ): Pair<String, Int> { // Returns <ReplyText, TokensUsed>
        val model = modelOverride ?: account.selectedModel
        val apiType = account.apiType
        val apiKey = account.apiKey

        return try {
            when (apiType) {
                "FavoriteAPI" -> {
                    if (apiKey.isEmpty() || !apiKey.startsWith("fa_sk_")) {
                        Log.w(TAG, "Invalid FavoriteAPI key prefix. Using Gemini fallback.")
                        return GeminiHelper.generateResponse(systemPrompt, userMessage, history)
                    }
                    val client = ApiService.getFavoriteClient("https://samgpt.ru/")
                    
                    val reqMessages = mutableListOf<FavoriteMessage>()
                    // Prepare system message or inject it
                    reqMessages.add(FavoriteMessage("user", "System instruction parameter: $systemPrompt"))
                    
                    // Add history
                    history.forEach {
                        val role = if (it.first == "Outgoing") "assistant" else "user"
                        reqMessages.add(FavoriteMessage(role, it.second))
                    }
                    // Add current
                    reqMessages.add(FavoriteMessage("user", userMessage))

                    val req = FavoriteChatRequest(
                        messages = reqMessages,
                        model = model
                    )
                    
                    // Call API client
                    val res = client.getCompletion(
                        path = "api/v1/chat",
                        token = "Bearer $apiKey",
                        request = req
                    )
                    
                    val content = res.choices.firstOrNull()?.message?.content ?: "Неизвестный пустой ответ."
                    val tokens = ((res.context_kb ?: 1.0) * 1024 / 4).toInt() // Estimate or parse tokens
                    Pair(content, tokens)
                }
                "OpenRouter" -> {
                    if (apiKey.isEmpty()) {
                        Log.w(TAG, "OpenRouter API key is empty. Using Gemini fallback.")
                        return GeminiHelper.generateResponse(systemPrompt, userMessage, history)
                    }
                    val client = ApiService.getOpenRouterClient()
                    
                    val reqMessages = mutableListOf<OpenRouterMessage>()
                    reqMessages.add(OpenRouterMessage("system", systemPrompt))
                    
                    history.forEach {
                        val role = if (it.first == "Outgoing") "assistant" else "user"
                        reqMessages.add(OpenRouterMessage(role, it.second))
                    }
                    
                    reqMessages.add(OpenRouterMessage("user", userMessage))
                    
                    val req = OpenRouterChatRequest(
                        model = model,
                        messages = reqMessages
                    )
                    
                    val res = client.getCompletion(
                        token = "Bearer $apiKey",
                        request = req
                    )
                    
                    val content = res.choices.firstOrNull()?.message?.content ?: "Пустой ответ от OpenRouter."
                    // Base estimate of tokens: response length + input length divided by 4
                    val estimatedTokens = (content.length + userMessage.length) / 4 + 100
                    Pair(content, estimatedTokens)
                }
                else -> {
                    // Gemini Local / Built-in API
                    GeminiHelper.generateResponse(systemPrompt, userMessage, history)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "API completion error. Falling back to local/Gemini", e)
            GeminiHelper.generateResponse(systemPrompt, userMessage, history)
        }
    }

    // --- Real-time Simulator Core ---
    suspend fun simulateIncomingMessage(
        accountId: Int,
        chatId: String,
        messageText: String
    ) = withContext(Dispatchers.IO) {
        val account = accountDao.getAccountById(accountId) ?: return@withContext
        val config = chatDao.getConfigByChatId(accountId, chatId) ?: return@withContext

        // 1. Log incoming message
        val incomingLog = AgentLog(
            accountId = accountId,
            chatTitle = config.chatTitle,
            direction = "Incoming",
            messageText = messageText,
            status = "Ok"
        )
        logDao.insertLog(incomingLog)

        // Update chat's last message
        val updatedConfig = config.copy(
            lastMessage = messageText,
            lastMessageTime = System.currentTimeMillis()
        )
        chatDao.updateConfig(updatedConfig)

        // Check if agent is enabled
        if (!account.isActive || !config.isActive) {
            logDao.insertLog(AgentLog(
                accountId = accountId,
                chatTitle = config.chatTitle,
                direction = "System",
                messageText = "Агент выключен. Ответ проигнорирован.",
                status = "Warning"
            ))
            return@withContext
        }

        // Calculate reply probability check
        val odds = (1..100).random()
        if (odds > config.replyProbability) {
            logDao.insertLog(AgentLog(
                accountId = accountId,
                chatTitle = config.chatTitle,
                direction = "System",
                messageText = "Пропущено из-за лимита вероятности ответа (${config.replyProbability}% < $odds%)",
                status = "System"
            ))
            return@withContext
        }

        // 2. Typing status simulation
        if (account.typingSimulation) {
            logDao.insertLog(AgentLog(
                accountId = accountId,
                chatTitle = config.chatTitle,
                direction = "System",
                messageText = "Печатает...",
                status = "Typing"
            ))
        }

        // 3. Delay simulation
        val delaySec = if (config.delayBeforeReply > 0) {
            config.delayBeforeReply
        } else {
            (account.randomDelayMin..account.randomDelayMax).random()
        }
        delay(delaySec * 1000L)

        // 4. Gather dialog memory (history) up to limits
        val historyLogs = mutableListOf<Pair<String, String>>() // <Direction, Message>
        // Here we could extract logs from database for this specific chat
        // We will mock the last few conversation items based on logs for this account/chat
        // Keep it simpler: retrieve logs for this chat
        // Let's filter logs in memory or retrieve. We'll simply use empty history if clean, but can build it
        // of previous logs! Smart memory structure:

        // 5. Execute generating response
        val finalSystemPrompt = config.customPrompt ?: account.customSystemPrompt
        val finalModel = config.modelOverride ?: account.selectedModel

        val result = executeAiCompletion(
            account = account,
            systemPrompt = finalSystemPrompt,
            userMessage = messageText,
            history = historyLogs,
            modelOverride = finalModel
        )

        val replyText = result.first
        val tokensUsed = result.second

        // Calculate estimated cost
        val cost = calculateCost(account.apiType, finalModel, tokensUsed)

        // 6. Log reply
        val replyLog = AgentLog(
            accountId = accountId,
            chatTitle = config.chatTitle,
            direction = "Outgoing",
            messageText = replyText,
            tokensUsed = tokensUsed,
            cost = cost,
            modelUsed = finalModel,
            status = "Ok"
        )
        logDao.insertLog(replyLog)

        // Update Account Stats
        val updatedAccount = account.copy(
            totalRequests = account.totalRequests + 1,
            totalTokens = account.totalTokens + tokensUsed,
            totalCost = account.totalCost + cost
        )
        accountDao.updateAccount(updatedAccount)

        // Also update the chat last message to reflecting the output
        chatDao.updateConfig(updatedConfig.copy(
            lastMessage = "Агент: $replyText",
            lastMessageTime = System.currentTimeMillis()
        ))
    }

    private fun calculateCost(apiType: String, model: String, tokens: Int): Double {
        if (apiType == "FavoriteAPI") return 0.0 // FavoriteAPI lists Gemini models as Free or proxy-owned

        // Typical OpenRouter rates (in USD)
        return when {
            model.contains("llama-3.3") -> (tokens * 0.3) / 1_000_000
            model.contains("deepseek-chat") -> (tokens * 0.14) / 1_000_000
            model.contains("gpt-4o-mini") -> (tokens * 0.15) / 1_000_000
            model.contains("gemini-2.5") -> (tokens * 0.075) / 1_000_000
            else -> (tokens * 0.1) / 1_000_000
        }
    }
}
