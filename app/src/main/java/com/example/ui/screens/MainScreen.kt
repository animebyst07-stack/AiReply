package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AgentLog
import com.example.data.model.ChatConfig
import com.example.data.model.TelegramAccount
import com.example.ui.viewmodel.AgentViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MainScreen(viewModel: AgentViewModel) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedAccountId.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTabIndex.collectAsStateWithLifecycle()
    val activeConfigs by viewModel.activeConfigs.collectAsStateWithLifecycle()
    val activeLogs by viewModel.activeLogs.collectAsStateWithLifecycle()
    val selectedAccount by viewModel.selectedAccount.collectAsStateWithLifecycle()

    val context = LocalContext.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val isWide = maxWidth > 720.dp

        Scaffold(
            topBar = {
                // Custom Top Bar with a stylish thin neon border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Divider(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp),
                        color = MaterialTheme.colorScheme.outline
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "TG AI Agents Hub",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("app_title")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "v1.4 PRO",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (selectedAccount != null && !isWide) {
                            TextButton(onClick = { viewModel.selectAccount(null) }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Назад", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Аккаунты", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    // --- Tablet Layout ---
                    Box(
                        modifier = Modifier
                            .width(320.dp)
                            .fillMaxHeight()
                    ) {
                        AccountListSection(
                            accounts = accounts,
                            selectedId = selectedId,
                            onSelect = { viewModel.selectAccount(it) },
                            onToggle = { id, active -> viewModel.toggleAccountActive(id, active) },
                            onDelete = { viewModel.deleteAccount(it) },
                            onAddClick = { viewModel.openAddWizard() }
                        )
                        Divider(
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(1.dp),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (selectedAccount != null) {
                            AccountDetailSection(
                                account = selectedAccount!!,
                                activeTab = activeTab,
                                setTab = { viewModel.setTabIndex(it) },
                                configs = activeConfigs,
                                logs = activeLogs,
                                viewModel = viewModel,
                                onBack = { viewModel.selectAccount(null) },
                                showBackButton = false
                            )
                        } else {
                            EmptyDetailState()
                        }
                    }
                } else {
                    // --- Mobile Layout ---
                    if (selectedAccount == null) {
                        AccountListSection(
                            accounts = accounts,
                            selectedId = selectedId,
                            onSelect = { viewModel.selectAccount(it) },
                            onToggle = { id, active -> viewModel.toggleAccountActive(id, active) },
                            onDelete = { viewModel.deleteAccount(it) },
                            onAddClick = { viewModel.openAddWizard() }
                        )
                    } else {
                        AccountDetailSection(
                            account = selectedAccount!!,
                            activeTab = activeTab,
                            setTab = { viewModel.setTabIndex(it) },
                            configs = activeConfigs,
                            logs = activeLogs,
                            viewModel = viewModel,
                            onBack = { viewModel.selectAccount(null) },
                            showBackButton = true
                        )
                    }
                }
            }
        }
    }

    // Modal Add Account wizard
    val showAddWizard by viewModel.showAddWizard.collectAsStateWithLifecycle()
    if (showAddWizard) {
        AddAccountWizardDialog(viewModel = viewModel)
    }

    // Modal Interactive Chat sandbox
    val simulatorOpen by viewModel.simulatorOpen.collectAsStateWithLifecycle()
    if (simulatorOpen) {
        ChatSimulationSandboxDialog(viewModel = viewModel)
    }
}

@Composable
fun AccountListSection(
    accounts: List<TelegramAccount>,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
    onToggle: (Int, Boolean) -> Unit,
    onDelete: (Int) -> Unit,
    onAddClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Telegram Аккаунты",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Пулы: ${accounts.size}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
            }

            if (accounts.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "No accounts",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Нет добавленных аккаунтов",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Добавьте первый Telegram аккаунт, используя api_id и api_hash для запуска ИИ-агентов.",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(accounts, key = { it.id }) { acc ->
                        val isSelected = acc.id == selectedId
                        val glowBrush = if (isSelected) {
                            BorderStroke(1.5.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)))
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_card_${acc.id}")
                                .clickable { onSelect(acc.id) },
                            shape = RoundedCornerShape(12.dp),
                            border = glowBrush,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = acc.name,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = acc.phoneNumber,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }

                                    Switch(
                                        checked = acc.isActive,
                                        onCheckedChange = { onToggle(acc.id, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        ),
                                        modifier = Modifier.scale(0.85f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(if (acc.isActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (acc.isActive) "Агент Активен" else "Приостановлен",
                                            fontSize = 12.sp,
                                            color = if (acc.isActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Text(
                                        text = "${acc.totalRequests} отв. • ${(acc.totalTokens / 1000.0).format(1)}k токенов",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "API: " + acc.apiType,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    IconButton(
                                        onClick = { onDelete(acc.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Add Account Action Label
            Button(
                onClick = onAddClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(48.dp)
                    .testTag("add_account_btn"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Добавить Аккаунт", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AccountDetailSection(
    account: TelegramAccount,
    activeTab: Int,
    setTab: (Int) -> Unit,
    configs: List<ChatConfig>,
    logs: List<AgentLog>,
    viewModel: AgentViewModel,
    onBack: () -> Unit,
    showBackButton: Boolean
) {
    val tabs = listOf("Чаты", "Модели", "Промпты", "Логи", "Статс", "Настройки")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // --- Detail Header ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Divider(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = account.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "АКТИВЕН",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "${account.username} • id: ${account.apiId} • ${account.phoneNumber}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
        }

        // --- Custom Horizontal M3 Tab row ---
        ScrollableTabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 12.dp,
            divider = { Divider(color = MaterialTheme.colorScheme.outline) }
        ) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = activeTab == index,
                    onClick = { setTab(index) },
                    text = {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (activeTab == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (activeTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                )
            }
        }

        // --- Active Tab Panel ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTab) {
                0 -> ChatsTab(configs, viewModel)
                1 -> ModelsTab(account, viewModel)
                2 -> PromptsTab(account, viewModel)
                3 -> LogsTab(logs, account.id, viewModel)
                4 -> StatsTab(account, configs, logs)
                5 -> SettingsTab(account, viewModel)
            }
        }
    }
}

@Composable
fun ChatsTab(configs: List<ChatConfig>, viewModel: AgentViewModel) {
    var showEditChatDialog by remember { mutableStateOf<ChatConfig?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Транслируемые Диалоги",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )

            TextButton(
                onClick = {
                    showEditChatDialog = ChatConfig(
                        accountId = viewModel.selectedAccountId.value ?: 0,
                        chatId = "new_chat_" + (100..999).random(),
                        chatTitle = "Новый Чат / Личный",
                        chatType = "Personal"
                    )
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add chat")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Получить новый чат", fontSize = 12.sp)
            }
        }

        if (configs.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.List,
                    contentDescription = "No chats",
                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Чаты не подключены",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(configs, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.chatTitle,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                        ) {
                                            Text(
                                                text = item.chatType,
                                                fontSize = 8.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.chatId,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.launchSimulator(item) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Test Drive AI",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    IconButton(
                                        onClick = { showEditChatDialog = item },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Config",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Switch(
                                        checked = item.isActive,
                                        onCheckedChange = { viewModel.toggleChatActive(item, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.scale(0.75f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Отвечать: ${item.replyProbability}%",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Задержка: ${item.delayBeforeReply} сек.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Поведение: ${item.agentBehavior}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }

                            if (item.lastMessage.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "Последнее: " + item.lastMessage,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditChatDialog != null) {
        EditChatDialog(
            config = showEditChatDialog!!,
            onDismiss = { showEditChatDialog = null },
            onSave = {
                viewModel.saveChatConfig(it)
                showEditChatDialog = null
            },
            onDelete = {
                viewModel.deleteChatConfig(it)
                showEditChatDialog = null
            }
        )
    }
}

@Composable
fun ModelsTab(account: TelegramAccount, viewModel: AgentViewModel) {
    var apiKeyText by remember { mutableStateOf(account.apiKey) }
    var apiTypeSelected by remember { mutableStateOf(account.apiType) }
    var selectedModel by remember { mutableStateOf(account.selectedModel) }

    val context = LocalContext.current

    val modelsFavorite = listOf(
        "gemini-3.0-flash-thinking" to ("Рассуждения ИИ • 200k контекст • Бесплатно"),
        "gemini-3.0-flash" to ("Супербыстрый старт • 200k контекст • Бесплатно"),
        "gemini-2.5-flash-thinking" to ("Предыдущее поколение • 200k контекст"),
        "gemini-2.5-flash" to ("Базовая Google • 200k контекст"),
        "gemini-3.0-flash-thinking-64k" to ("Тонкий контекст • 64k • Высокая скорость")
    )

    val modelsOpenRouter = listOf(
        "google/gemini-2.5-flash" to ("Экономичный • 1M Окно • Скорость 70т/с"),
        "meta-llama/llama-3.3-70b-instruct" to ("Профи • 128k • $0.30 за млн."),
        "deepseek/deepseek-chat" to ("Дешевый • 64k • Популярная модель"),
        "openai/gpt-4o-mini" to ("Быстрый • 128k • Минимальные лимиты")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Интеграция ИИ Шлюзов",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Выберите Шлюз API", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("FavoriteAPI", "OpenRouter", "LocalGemini").forEach { type ->
                            val active = apiTypeSelected == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.background)
                                    .border(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                                    .clickable {
                                        apiTypeSelected = type
                                        selectedModel = when (type) {
                                            "FavoriteAPI" -> "gemini-3.0-flash-thinking"
                                            "OpenRouter" -> "google/gemini-2.5-flash"
                                            else -> "gemini-3.0-flash-thinking"
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    type,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (apiTypeSelected != "LocalGemini") {
            item {
                Column {
                    Text(
                        text = "Ключ авторизации API",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it },
                        modifier = Modifier.fillMaxWidth().testTag("api_key_field"),
                        placeholder = {
                            Text(
                                if (apiTypeSelected == "FavoriteAPI") "Начало: fa_sk_..." else "sk-or-...",
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true
                    )
                }
            }
        } else {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "info",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Используется встроенный ключ Gemini 2.5 Flash платформы AI Studio. Настройки внешних ключей API не требуются.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Доступные ИИ Модели",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        val modelsList = if (apiTypeSelected == "OpenRouter") modelsOpenRouter else modelsFavorite

        items(modelsList) { pair ->
            val active = selectedModel == pair.first
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedModel = pair.first },
                colors = CardDefaults.cardColors(
                    containerColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = active,
                        onClick = { selectedModel = pair.first },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            pair.first,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            pair.second,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    viewModel.updateAccountSettings(
                        account.copy(
                            apiType = apiTypeSelected,
                            apiKey = apiKeyText,
                            selectedModel = selectedModel
                        )
                    )
                    Toast.makeText(context, "ИИ шлюзы настроены", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .height(46.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = "Save")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Сохранить настройки API", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PromptsTab(account: TelegramAccount, viewModel: AgentViewModel) {
    var promptText by remember { mutableStateOf(account.customSystemPrompt) }
    val context = LocalContext.current

    val presets = listOf(
        Triple(
            "ИТ-Писатель / Tech Lead",
            "Ты — технический лидер команды, опытный программист. Отвечай кратко, экспертно, конструктивно. Говори о компиляции, логах и деплое. Язык: русский.",
            "💻"
        ),
        Triple(
            "Сарказм / Юмор",
            "Ты вредный сарказм-бот. Общайся в ироничном тоне, шути над банальными вещами, не пиши знаки препинания на конце и заглавные буквы. Будь уморительным.",
            "🌶️"
        ),
        Triple(
            "Продавец / Менеджер",
            "Ты — заботливый, вежливый и энергичный менеджер по продажам. Отвечай доброжелательно, закрывай боли клиента, предлагай созвониться в Telegram для уточнения.",
            "🤝"
        ),
        Triple(
            "Лаконичный Автоответ",
            "Ты — быстрый личный ассистент Артема. Отвечай максимально лаконично, в 1-2 предложениях. Вежливо скажи, что он скоро вернется и ответит лично.",
            "⏱️"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Системные инструкции ИИ-Агента",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }

        item {
            Text("Готовые шаблоны поведения", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                presets.forEach { trip ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                            .clickable { promptText = trip.second }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(trip.third, fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(trip.first, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Column {
                Text("Глобальный System Prompt", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .testTag("system_prompt_textarea"),
                    placeholder = { Text("Опишите характер, имя агента и инструкции поведения...") },
                    maxLines = 10
                )
            }
        }

        item {
            Button(
                onClick = {
                    viewModel.updateAccountSettings(account.copy(customSystemPrompt = promptText))
                    Toast.makeText(context, "Промпт успешно сохранен", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = "Save")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Обновить температуру & промпт", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LogsTab(logs: List<AgentLog>, accountId: Int, viewModel: AgentViewModel) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss • dd.MM", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Системный Журнал Действий (Лог)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            TextButton(
                onClick = { viewModel.clearLogHistory(accountId) }
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Очистить логи", fontSize = 12.sp)
            }
        }

        if (logs.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "No logs",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Логи отсутствуют",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(logs, key = { log -> log.id }) { log ->
                    val (bgColor, textColor, label) = when (log.direction) {
                        "Incoming" -> Triple(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            MaterialTheme.colorScheme.onSurface,
                            "💬 Входящее от ${log.chatTitle}"
                        )
                        "Outgoing" -> Triple(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.primary,
                            "🤖 Ответ Агента ➜ ${log.chatTitle}"
                        )
                        else -> Triple(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            "⚙️ Системное уведомление"
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(bgColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .padding(10.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                Text(
                                    text = formatter.format(Date(log.timestamp)),
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = log.messageText,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = FontFamily.Monospace
                            )

                            if (log.tokensUsed > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Модель: " + log.modelUsed,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "${log.tokensUsed} токенов (${if(log.cost > 0) "$" + log.cost.format(5) else "Бесплатно"})",
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsTab(account: TelegramAccount, configs: List<ChatConfig>, logs: List<AgentLog>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Статистика & Расход Токенов",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Всего ответов", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(account.totalRequests.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Токенов потреблено", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text((account.totalTokens / 1000.0).format(1) + "k", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Расходы (USD)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("$" + account.totalCost.format(4), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Активные чаты", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${configs.count { it.isActive }} из ${configs.size}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Контекстный лимит ключа", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("18.4% заполнено", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = 0.18f,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Лимит context_kb FavoriteAPI составляет 180 KB на сессию. Авто-очистка удалит старую историю при заполнении на 150 KB.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsTab(account: TelegramAccount, viewModel: AgentViewModel) {
    var proxyActive by remember { mutableStateOf(account.useProxy) }
    var proxyHost by remember { mutableStateOf(account.proxyHost) }
    var proxyPort by remember { mutableStateOf(account.proxyPort.toString()) }
    var proxyUser by remember { mutableStateOf(account.proxyUser) }
    var proxyPass by remember { mutableStateOf(account.proxyPass) }

    var typingSim by remember { mutableStateOf(account.typingSimulation) }
    var delayMin by remember { mutableStateOf(account.randomDelayMin.toString()) }
    var delayMax by remember { mutableStateOf(account.randomDelayMax.toString()) }

    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Тонкие настройки & Защита лимитов",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Имитация живого общения", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Индикатор статуса печати (\"печатает...\")", fontSize = 12.sp)
                            Text("Показывает статус набора текста перед отправкой.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        }
                        Switch(
                            checked = typingSim,
                            onCheckedChange = { typingSim = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Диапазон случайных задержек (секунд)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = delayMin,
                            onValueChange = { delayMin = it },
                            label = { Text("Мин (сек)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = delayMax,
                            onValueChange = { delayMax = it },
                            label = { Text("Макс (сек)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Использовать Прокси MTProto / SOCKS", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = proxyActive,
                            onCheckedChange = { proxyActive = it }
                        )
                    }

                    if (proxyActive) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = proxyHost,
                            onValueChange = { proxyHost = it },
                            label = { Text("Хост SOCKS5 / MTProto") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = proxyPort,
                                onValueChange = { proxyPort = it },
                                label = { Text("Порт") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = proxyUser,
                                onValueChange = { proxyUser = it },
                                label = { Text("Логин") },
                                modifier = Modifier.weight(2f),
                                singleLine = true
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Резервное копирование", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Экспортируйте или импортируйте настроенные чаты в формате JSON для переноса на другое устройство.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                val json = viewModel.exportAccountConfigs(account.id)
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("TG AI Config", json)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Конфиг скопирован в буфер обмена!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "export", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Экспорт JSON", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }

                        var showImportBox by remember { mutableStateOf(false) }
                        if (showImportBox) {
                            ImportJsonDialog(
                                onDismiss = { showImportBox = false },
                                onImport = { json ->
                                    val ok = viewModel.importAccountConfigs(account.id, json)
                                    if (ok) {
                                        Toast.makeText(context, "Шаблоны чатов успешно ввезены!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Ошибка валидации JSON", Toast.LENGTH_SHORT).show()
                                    }
                                    showImportBox = false
                                }
                            )
                        }

                        Button(
                            onClick = { showImportBox = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "import", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Импорт JSON", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    viewModel.updateAccountSettings(
                        account.copy(
                            useProxy = proxyActive,
                            proxyHost = proxyHost,
                            proxyPort = proxyPort.toIntOrNull() ?: 8080,
                            proxyUser = proxyUser,
                            proxyPass = proxyPass,
                            typingSimulation = typingSim,
                            randomDelayMin = delayMin.toIntOrNull() ?: 2,
                            randomDelayMax = delayMax.toIntOrNull() ?: 5
                        )
                    )
                    Toast.makeText(context, "Параметры сохранены", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = "Save")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Сохранить общую конфигурацию", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EditChatDialog(
    config: ChatConfig,
    onDismiss: () -> Unit,
    onSave: (ChatConfig) -> Unit,
    onDelete: (Int) -> Unit
) {
    var title by remember { mutableStateOf(config.chatTitle) }
    var idField by remember { mutableStateOf(config.chatId) }
    var prob by remember { mutableStateOf(config.replyProbability.toFloat()) }
    var delaySec by remember { mutableStateOf(config.delayBeforeReply.toString()) }
    var customPromptText by remember { mutableStateOf(config.customPrompt ?: "") }
    var overrideModelText by remember { mutableStateOf(config.modelOverride ?: "") }
    var behaviorSelected by remember { mutableStateOf(config.agentBehavior) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (config.id == 0) "Подключить Новый Чат" else "Настройка чата",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название контакта / группы") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = idField,
                    onValueChange = { idField = it },
                    label = { Text("ID или Юзернейм (например, @sales_chat)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Вероятность ответа", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text("${prob.toInt()}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = prob,
                        onValueChange = { prob = it },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = delaySec,
                        onValueChange = { delaySec = it },
                        label = { Text("Задержка (сек)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Тон / Поведение", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                                .clickable {
                                    behaviorSelected = when (behaviorSelected) {
                                        "Friendly" -> "Expert"
                                        "Expert" -> "Sarcastic"
                                        "Sarcastic" -> "Concise"
                                        else -> "Friendly"
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (behaviorSelected) {
                                    "Friendly" -> "дружелюбный"
                                    "Expert" -> "экспертный"
                                    "Sarcastic" -> "саркастичный"
                                    else -> "лаконичный"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customPromptText,
                    onValueChange = { customPromptText = it },
                    label = { Text("Промпт (оставьте пустым для глобального)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                OutlinedTextField(
                    value = overrideModelText,
                    onValueChange = { overrideModelText = it },
                    label = { Text("Переопределить модель ИИ") },
                    placeholder = { Text("например, gemini-3.0-flash") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (config.id != 0) {
                        Button(
                            onClick = { onDelete(config.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Удалить", color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Button(
                        onClick = {
                            if (title.isNotBlank() && idField.isNotBlank()) {
                                onSave(
                                    config.copy(
                                        chatTitle = title,
                                        chatId = idField,
                                        replyProbability = prob.toInt(),
                                        delayBeforeReply = delaySec.toIntOrNull() ?: 3,
                                        customPrompt = customPromptText.ifBlank { null },
                                        modelOverride = overrideModelText.ifBlank { null },
                                        agentBehavior = behaviorSelected
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Сохранить")
                    }
                }
            }
        }
    }
}

@Composable
fun ImportJsonDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Вставьте JSON для импорта", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    placeholder = { Text("Скопированный ранее JSON из настроек...") }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    Button(onClick = { if (text.isNotBlank()) onImport(text) }) { Text("Импорт") }
                }
            }
        }
    }
}

@Composable
fun AddAccountWizardDialog(viewModel: AgentViewModel) {
    val step by viewModel.wizardStep.collectAsStateWithLifecycle()
    val isConnecting by viewModel.isConnecting.collectAsStateWithLifecycle()

    val phone by viewModel.phoneInput.collectAsStateWithLifecycle()
    val apiId by viewModel.apiIdInput.collectAsStateWithLifecycle()
    val apiHash by viewModel.apiHashInput.collectAsStateWithLifecycle()
    val session by viewModel.sessionNameInput.collectAsStateWithLifecycle()
    val code by viewModel.verificationCode.collectAsStateWithLifecycle()
    val password by viewModel.passwords2FA.collectAsStateWithLifecycle()

    Dialog(onDismissRequest = { viewModel.closeAddWizard() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Подключение сессии Telegram",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (step) {
                                1 -> "Шаг 1: Реквизиты сессии"
                                2 -> "Шаг 2: Ввод кода СМС"
                                else -> "Шаг 3: Двухфакторный пароль"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(onClick = { viewModel.closeAddWizard() }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..3).forEach { i ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        )
                    }
                }

                if (isConnecting) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Соединение с MTProto серверами Telegram...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                } else {
                    when (step) {
                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { viewModel.phoneInput.value = it },
                                    label = { Text("Номер телефона (+7...)") },
                                    modifier = Modifier.fillMaxWidth().testTag("phone_field"),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = apiId,
                                    onValueChange = { viewModel.apiIdInput.value = it },
                                    label = { Text("api_id") },
                                    modifier = Modifier.fillMaxWidth().testTag("api_id_field"),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = apiHash,
                                    onValueChange = { viewModel.apiHashInput.value = it },
                                    label = { Text("api_hash") },
                                    modifier = Modifier.fillMaxWidth().testTag("api_hash_field"),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = session,
                                    onValueChange = { viewModel.sessionNameInput.value = it },
                                    label = { Text("Имя сессии (опционально)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Получить api_id и api_hash можно бесплатно на сайте my.telegram.org. Все ключи сохраняются исключительно в локальной SQLite базе данных телефона.",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                        }
                        2 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Мы отправили проверочный код в Telegram на телефон $phone.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                OutlinedTextField(
                                    value = code,
                                    onValueChange = { viewModel.verificationCode.value = it },
                                    label = { Text("Код подтверждения СМС") },
                                    modifier = Modifier.fillMaxWidth().testTag("sms_code_field"),
                                    singleLine = true
                                )
                            }
                        }
                        3 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Если у вас включена двухэтапная аутентификация (2FA), введите пароль учетной записи ниже для входа.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { viewModel.passwords2FA.value = it },
                                    label = { Text("Пароль 2FA") },
                                    modifier = Modifier.fillMaxWidth().testTag("2fa_password_field"),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }

                if (!isConnecting) {
                    Button(
                        onClick = { viewModel.triggerWizardNext() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("wizard_next_btn"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (step == 3) "Завершить вход" else "Далее"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatSimulationSandboxDialog(viewModel: AgentViewModel) {
    val chat by viewModel.selectedSimChat.collectAsStateWithLifecycle()
    val msgText by viewModel.testMessageText.collectAsStateWithLifecycle()
    val logs by viewModel.activeLogs.collectAsStateWithLifecycle()

    val chatLogs = remember(logs, chat) {
        logs.filter { it.chatTitle == chat?.chatTitle }.take(15).reversed()
    }

    Dialog(onDismissRequest = { viewModel.simulatorOpen.value = false }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(500.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Divider(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Тест-Драйв ИИ-Агента",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = chat?.chatTitle ?: "Диалог",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(onClick = { viewModel.simulatorOpen.value = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "💡 Это симулятор переписки. Напишите входящее сообщение в поле внизу. ИИ-Агент обработает его с учетом настроенного промпта, выбранной модели ИИ и вероятности.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }

                    items(chatLogs) { item ->
                        val isSelf = item.direction == "Outgoing"
                        val isSystem = item.direction == "System"

                        if (isSystem) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = item.messageText,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelf) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    shape = RoundedCornerShape(
                                        topStart = 10.dp,
                                        topEnd = 10.dp,
                                        bottomStart = if (isSelf) 10.dp else 0.dp,
                                        bottomEnd = if (isSelf) 0.dp else 10.dp
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelf) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Box(modifier = Modifier.padding(10.dp).widthIn(max = 220.dp)) {
                                        Text(
                                            text = item.messageText,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Divider(
                        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(1.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = msgText,
                            onValueChange = { viewModel.testMessageText.value = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_message_input"),
                            placeholder = { Text("Напишите сообщение...", fontSize = 13.sp) },
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { viewModel.sendSimulateMessage() },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("test_message_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyDetailState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "Settings",
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            modifier = Modifier.size(100.dp)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            "Панель настройки ИИ-агентов",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Выберите аккаунт из списка слева, чтобы детально настрочить промты, вероятности ответов чатов, API шлюзы (Favorite/OpenRouter) и просмотреть системный лог работы.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 440.dp)
        )
    }
}

fun Double.format(digits: Int) = String.format(Locale.US, "%.${digits}f", this)
