package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "telegram_accounts")
data class TelegramAccount(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val phoneNumber: String,
    val apiId: String,
    val apiHash: String,
    val sessionName: String,
    val status: String, // "Active", "Disconnected", "AuthRequired", "CodeRequired", "PasswordRequired"
    val isActive: Boolean = true,
    
    // API configurations
    val apiType: String = "FavoriteAPI", // "FavoriteAPI", "OpenRouter", "LocalGemini"
    val apiKey: String = "",
    val selectedModel: String = "gemini-3.0-flash-thinking",
    
    // Global Agent Behavior
    val customSystemPrompt: String = "Ты — дружелюбный ИИ-помощник. Отвечай кратко, грамотно, с юмором, имитируя живого человека. Пиши в разговорном стиле.",
    val typingSimulation: Boolean = true,
    val randomDelayMin: Int = 2, // seconds
    val randomDelayMax: Int = 5, // seconds
    val contextTokenLimit: Int = 2048,
    val avoidDuplicateReplies: Boolean = true,
    val autoClearHistoryHour: Int = 24,
    val floodLimitProtection: Boolean = true,
    
    // Proxy configuration
    val useProxy: Boolean = false,
    val proxyHost: String = "",
    val proxyPort: Int = 8080,
    val proxyUser: String = "",
    val proxyPass: String = "",
    
    // Statistics counters
    val totalRequests: Int = 0,
    val totalTokens: Int = 0,
    val totalCost: Double = 0.0,
    
    // Simulated fields for Telegram Session
    val name: String = "User",
    val username: String = "tg_username",
    val unreadCount: Int = 0
)

@Entity(tableName = "chat_configs")
data class ChatConfig(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val accountId: Int,
    val chatId: String, // username or ID
    val chatTitle: String,
    val chatType: String, // "Personal", "Group", "Channel"
    val replyProbability: Int = 100, // 0 to 100%
    val customPrompt: String? = null, // overrides global
    val modelOverride: String? = null, // overrides default
    val delayBeforeReply: Int = 3, // custom delay override
    val contextLimit: Int = 10, // context messages threshold
    val agentBehavior: String = "Friendly", // "Friendly", "Expert", "Sarcastic", "Concise", "Professional"
    val isActive: Boolean = true,
    val lastMessage: String = "",
    val lastMessageTime: Long = System.currentTimeMillis()
)

@Entity(tableName = "agent_logs")
data class AgentLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val accountId: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val chatTitle: String,
    val direction: String, // "Incoming", "Outgoing", "System"
    val messageText: String,
    val tokensUsed: Int = 0,
    val cost: Double = 0.0,
    val modelUsed: String = "",
    val status: String = "Ok" // "Ok", "Error", "Waiting", "Typing"
)
