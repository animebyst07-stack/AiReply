package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.TelegramAccount
import com.example.data.model.ChatConfig
import com.example.data.model.AgentLog
import com.example.data.repository.AgentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class AgentViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = AgentRepository(
        database.telegramAccountDao(),
        database.chatConfigDao(),
        database.agentLogDao()
    )

    companion object {
        private const val TAG = "AgentViewModel"
    }

    // --- State Streams ---
    val accounts: StateFlow<List<TelegramAccount>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedAccountId = MutableStateFlow<Int?>(null)
    val selectedAccountId: StateFlow<Int?> = _selectedAccountId.asStateFlow()

    // Active detail tab index: 0=Chats, 1=Models, 2=Prompts, 3=Logs, 4=Stats, 5=Settings
    private val _activeTabIndex = MutableStateFlow(0)
    val activeTabIndex: StateFlow<Int> = _activeTabIndex.asStateFlow()

    // Auto-filtered list of chat configs and logs for selected account
    val activeConfigs: StateFlow<List<ChatConfig>> = _selectedAccountId
        .flatMapLatest { accountId ->
            if (accountId != null) {
                repository.getConfigsForAccount(accountId)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeLogs: StateFlow<List<AgentLog>> = _selectedAccountId
        .flatMapLatest { accountId ->
            if (accountId != null) {
                repository.getLogsForAccount(accountId)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedAccount: StateFlow<TelegramAccount?> = combine(accounts, _selectedAccountId) { list, id ->
        list.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Add Account Wizard State ---
    private val _showAddWizard = MutableStateFlow(false)
    val showAddWizard: StateFlow<Boolean> = _showAddWizard.asStateFlow()

    private val _wizardStep = MutableStateFlow(1) // 1=Credentials, 2=SMS Code, 3=2FA Password
    val wizardStep: StateFlow<Int> = _wizardStep.asStateFlow()

    // Form fields
    var phoneInput = MutableStateFlow("")
    var apiIdInput = MutableStateFlow("")
    var apiHashInput = MutableStateFlow("")
    var sessionNameInput = MutableStateFlow("")
    var verificationCode = MutableStateFlow("")
    var passwords2FA = MutableStateFlow("")

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting: StateFlow<Boolean> = _isConnecting.asStateFlow()

    // --- Simulator Chat Testing ---
    val simulatorOpen = MutableStateFlow(false)
    val selectedSimChat = MutableStateFlow<ChatConfig?>(null)
    val testMessageText = MutableStateFlow("")

    init {
        // Pre-create some mock telegram content if database is fresh
        seedDefaultData()
    }

    private fun seedDefaultData() = viewModelScope.launch(Dispatchers.IO) {
        // Check if database already has accounts
        val currentList = database.telegramAccountDao().getAllAccounts().first()
        if (currentList.isNotEmpty()) return@launch

        Log.d(TAG, "Seeding default mock data into the Telegram AI database...")

        // Account 1 (Sarah Support)
        val actId1 = database.telegramAccountDao().insertAccount(TelegramAccount(
            phoneNumber = "+1 202 555-0143",
            apiId = "25894103",
            apiHash = "0fa5f99cd1dfdf384b706c8b0789fe42",
            sessionName = "Sarah_Support_Main",
            status = "Active",
            apiType = "LocalGemini",
            selectedModel = "gemini-3.0-flash-thinking",
            customSystemPrompt = "Ты — технический лидер команды поддержки стартапа. Твой тон оптимистичный, лаконичный и экспертный. Используй профессиональные ИТ термины, но пиши доступно. Отвечай на русском языке.",
            isActive = true,
            name = "Sarah Growth Lead",
            username = "sarah_growth",
            totalRequests = 14,
            totalTokens = 12040,
            totalCost = 0.0
        )).toInt()

        // ChatConfigs for Sarah
        database.chatConfigDao().insertConfig(ChatConfig(
            accountId = actId1,
            chatId = "@marketing_growth",
            chatTitle = "Группа: Маркетинг & Трафик",
            chatType = "Group",
            replyProbability = 100,
            delayBeforeReply = 3,
            agentBehavior = "Expert",
            lastMessage = "Агент: Приветствую, коллеги! Все метрики в порядке.",
            lastMessageTime = System.currentTimeMillis() - 600000
        ))
        database.chatConfigDao().insertConfig(ChatConfig(
            accountId = actId1,
            chatId = "ilya_bizdev",
            chatTitle = "Илья Биздев",
            chatType = "Personal",
            replyProbability = 90,
            delayBeforeReply = 2,
            agentBehavior = "Friendly",
            lastMessage = "Илья: Отправишь КП к среде?",
            lastMessageTime = System.currentTimeMillis() - 3600000
        ))

        // Initial Logs for Sarah
        database.agentLogDao().insertLog(AgentLog(
            accountId = actId1,
            chatTitle = "Илья Биздев",
            direction = "Incoming",
            messageText = "Привет! Жду КП по интеграции с нами.",
            status = "Ok",
            timestamp = System.currentTimeMillis() - 3605000
        ))
        database.agentLogDao().insertLog(AgentLog(
            accountId = actId1,
            chatTitle = "Илья Биздев",
            direction = "Outgoing",
            messageText = "Привет, Илья! Да, уже заканчиваю готовить оффер с разбивкой по спринтам. Отправлю к среде.",
            modelUsed = "gemini-3.0-flash-thinking",
            tokensUsed = 124,
            cost = 0.0,
            status = "Ok",
            timestamp = System.currentTimeMillis() - 3600000
        ))

        // Account 2 (Артем - Саркастичный)
        val actId2 = database.telegramAccountDao().insertAccount(TelegramAccount(
            phoneNumber = "+7 900 123-45-67",
            apiId = "18749320",
            apiHash = "e80d4679be11ef78923fd27cbcca8e11",
            sessionName = "artem_personal",
            status = "Active",
            apiType = "FavoriteAPI",
            apiKey = "fa_sk_5a3f4e12c8b749d012fcae9c0b1a03e1e90d8a7c6f09e2cf3e4f5a3b2b1d0c9f",
            selectedModel = "gemini-3.0-flash",
            customSystemPrompt = "Отвечай с тонким дружеским сарказмом. Смейся над банальностями, пиши простым языком без заглавных букв и знаков препинания в конце.",
            isActive = true,
            name = "Артем Нал",
            username = "artem_nal",
            totalRequests = 27,
            totalTokens = 18450,
            totalCost = 0.00
        )).toInt()

        // ChatConfigs for Artem
        database.chatConfigDao().insertConfig(ChatConfig(
            accountId = actId2,
            chatId = "marina_designer",
            chatTitle = "Марина Дизайн",
            chatType = "Personal",
            replyProbability = 100,
            delayBeforeReply = 0,
            agentBehavior = "Sarcastic",
            lastMessage = "Марина: Скинь правки",
            lastMessageTime = System.currentTimeMillis() - 200000
        ))
        database.chatConfigDao().insertConfig(ChatConfig(
            accountId = actId2,
            chatId = "family_group",
            chatTitle = "Группа: Семья ❤️",
            chatType = "Group",
            replyProbability = 40,
            delayBeforeReply = 4,
            agentBehavior = "Friendly",
            lastMessage = "Агент: Всё отлично, скоро буду дома",
            lastMessageTime = System.currentTimeMillis() - 1200000
        ))

        // Initial Logs for Artem
        database.agentLogDao().insertLog(AgentLog(
            accountId = actId2,
            chatTitle = "Марина Дизайн",
            direction = "Incoming",
            messageText = "Эй! Дизайн готов, посмотри фигму.",
            status = "Ok",
            timestamp = System.currentTimeMillis() - 205000
        ))
        database.agentLogDao().insertLog(AgentLog(
            accountId = actId2,
            chatTitle = "Марина Дизайн",
            direction = "Outgoing",
            messageText = "о господи неужели этот день настал надеюсь там кнопки не сиреневые и углы закруглены хотя бы на половину сейчас гляну",
            modelUsed = "gemini-3.0-flash",
            tokensUsed = 95,
            status = "Ok",
            timestamp = System.currentTimeMillis() - 200000
        ))
    }

    fun selectAccount(id: Int?) {
        _selectedAccountId.value = id
        _activeTabIndex.value = 0 // Default back to Chats tab
    }

    fun setTabIndex(index: Int) {
        _activeTabIndex.value = index
    }

    // --- Actions for Accounts ---
    fun toggleAccountActive(id: Int, isActive: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val account = repository.getAccountById(id) ?: return@launch
            repository.updateAccount(account.copy(isActive = isActive))
            
            // Log action
            repository.insertLog(AgentLog(
                accountId = id,
                chatTitle = "Система",
                direction = "System",
                messageText = "Агент переведен в режим: ${if (isActive) "АКТИВЕН" else "ВЫКЛЮЧЕН"}",
                status = "System"
            ))
        }
    }

    fun updateAccountSettings(account: TelegramAccount) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAccount(account)
        }
    }

    fun deleteAccount(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAccountById(id)
            if (_selectedAccountId.value == id) {
                _selectedAccountId.value = null
            }
        }
    }

    // --- Actions for Chat Configuration ---
    fun toggleChatActive(config: ChatConfig, isActive: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateChatConfig(config.copy(isActive = isActive))
        }
    }

    fun saveChatConfig(config: ChatConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            if (config.id == 0) {
                repository.insertChatConfig(config)
            } else {
                repository.updateChatConfig(config)
            }
        }
    }

    fun deleteChatConfig(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteChatConfigById(id)
        }
    }

    fun clearLogHistory(accountId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearLogs(accountId)
        }
    }

    // --- Add Account Auth Wizard Implementation ---
    fun openAddWizard() {
        phoneInput.value = ""
        apiIdInput.value = "25102359" // Auto-filled default sample API ID
        apiHashInput.value = "e503fd6ab8f0a2df3607fc71a8fce71e" // default hash
        sessionNameInput.value = "session_prod"
        verificationCode.value = ""
        passwords2FA.value = ""
        _wizardStep.value = 1
        _showAddWizard.value = true
    }

    fun closeAddWizard() {
        _showAddWizard.value = false
    }

    fun triggerWizardNext() {
        viewModelScope.launch {
            val step = _wizardStep.value
            if (step == 1) {
                // Verify credentials and transition to SMS confirmation
                if (phoneInput.value.isBlank() || apiIdInput.value.isBlank() || apiHashInput.value.isBlank()) {
                    return@launch
                }
                _isConnecting.value = true
                kotlinx.coroutines.delay(2000) // Simulated network handshake delay
                _isConnecting.value = false
                _wizardStep.value = 2
            } else if (step == 2) {
                // Verify Verification code, transition to 2FA or complete
                if (verificationCode.value.isBlank()) return@launch
                
                _isConnecting.value = true
                kotlinx.coroutines.delay(1800)
                _isConnecting.value = false
                
                // Let's decide if 2FA password is required
                _wizardStep.value = 3
            } else if (step == 3) {
                // Authenticate and insert Account
                _isConnecting.value = true
                kotlinx.coroutines.delay(1500)
                _isConnecting.value = false

                val phone = phoneInput.value
                val newAcc = TelegramAccount(
                    phoneNumber = phone,
                    apiId = apiIdInput.value.trim(),
                    apiHash = apiHashInput.value.trim(),
                    sessionName = sessionNameInput.value.trim().ifEmpty { "session_" + UUID.randomUUID().toString().take(6) },
                    status = "Active",
                    isActive = true,
                    name = "Телеграм (" + phone.takeLast(4) + ")",
                    username = "tg_user_" + phone.takeLast(4)
                )

                val accountId = repository.insertAccount(newAcc).toInt()

                // Generate 2 sample chats for convenient first usage
                database.chatConfigDao().insertConfig(ChatConfig(
                    accountId = accountId,
                    chatId = "@work_channel",
                    chatTitle = "Конференция разработки",
                    chatType = "Group",
                    replyProbability = 100,
                    delayBeforeReply = 0,
                    lastMessage = "Ещё нет переписки"
                ))
                database.chatConfigDao().insertConfig(ChatConfig(
                    accountId = accountId,
                    chatId = "+7911-344-2423",
                    chatTitle = "Ирина HR",
                    chatType = "Personal",
                    replyProbability = 100,
                    delayBeforeReply = 3,
                    lastMessage = "Ещё нет переписки"
                ))

                // Insert system audit log
                database.agentLogDao().insertLog(AgentLog(
                    accountId = accountId,
                    chatTitle = "Система",
                    direction = "System",
                    messageText = "Сессия Telegram успешно инициализирована через APP ID. Агент запущен.",
                    status = "System"
                ))

                _showAddWizard.value = false
            }
        }
    }

    // --- Chat Test Simulator triggers ---
    fun launchSimulator(chat: ChatConfig) {
        selectedSimChat.value = chat
        testMessageText.value = ""
        simulatorOpen.value = true
    }

    fun sendSimulateMessage() {
        val chat = selectedSimChat.value ?: return
        val msg = testMessageText.value
        if (msg.trim().isEmpty()) return

        testMessageText.value = ""

        viewModelScope.launch {
            repository.simulateIncomingMessage(
                accountId = chat.accountId,
                chatId = chat.chatId,
                messageText = msg
            )
        }
    }

    // --- Import / Export configs (Backup System) ---
    fun exportAccountConfigs(accountId: Int): String {
        try {
            val list = activeConfigs.value
            val rootArray = JSONArray()
            for (item in list) {
                val obj = JSONObject()
                obj.put("chatId", item.chatId)
                obj.put("chatTitle", item.chatTitle)
                obj.put("chatType", item.chatType)
                obj.put("replyProbability", item.replyProbability)
                obj.put("customPrompt", item.customPrompt ?: JSONObject.NULL)
                obj.put("modelOverride", item.modelOverride ?: JSONObject.NULL)
                obj.put("delayBeforeReply", item.delayBeforeReply)
                obj.put("contextLimit", item.contextLimit)
                obj.put("agentBehavior", item.agentBehavior)
                obj.put("isActive", item.isActive)
                rootArray.put(obj)
            }
            return rootArray.toString(2)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export configs", e)
            return "{}"
        }
    }

    fun importAccountConfigs(accountId: Int, jsonString: String): Boolean {
        return try {
            val arr = JSONArray(jsonString)
            viewModelScope.launch(Dispatchers.IO) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val chatId = obj.getString("chatId")
                    val existing = database.chatConfigDao().getConfigByChatId(accountId, chatId)
                    
                    val config = ChatConfig(
                        id = existing?.id ?: 0,
                        accountId = accountId,
                        chatId = chatId,
                        chatTitle = obj.getString("chatTitle"),
                        chatType = obj.getString("chatType"),
                        replyProbability = obj.getInt("replyProbability"),
                        customPrompt = if (obj.isNull("customPrompt")) null else obj.getString("customPrompt"),
                        modelOverride = if (obj.isNull("modelOverride")) null else obj.getString("modelOverride"),
                        delayBeforeReply = obj.getInt("delayBeforeReply"),
                        contextLimit = obj.getInt("contextLimit"),
                        agentBehavior = obj.getString("agentBehavior"),
                        isActive = obj.getBoolean("isActive")
                    )
                    database.chatConfigDao().insertConfig(config)
                }
                
                // Log action
                database.agentLogDao().insertLog(AgentLog(
                    accountId = accountId,
                    chatTitle = "Система",
                    direction = "System",
                    messageText = "Резервная копия конфигураций успешно импортирована (${arr.length()} чатов).",
                    status = "System"
                ))
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing JSON import", e)
            false
        }
    }
}
