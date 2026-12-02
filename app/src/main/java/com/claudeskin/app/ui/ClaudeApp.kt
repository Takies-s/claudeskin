package com.claudeskin.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import kotlinx.coroutines.launch

enum class ClaudeScreen {
    Chat,
    Settings,
}

@Composable
fun ClaudeApp() {
    val viewModel: ClaudeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    val conversations by viewModel.conversations.collectAsState()
    val activeId by viewModel.activeId.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val generating by viewModel.generating.collectAsState()
    val input by viewModel.input.collectAsState()
    val models by viewModel.models.collectAsState()
    val selectedModelId by viewModel.selectedModelId.collectAsState()
    val apiKey by viewModel.apiKey.collectAsState()
    val error by viewModel.error.collectAsState()

    var screen by remember { mutableStateOf(ClaudeScreen.Chat) }
    var drawerOpen by remember { mutableStateOf(false) }
    var modelSheetOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerOpen) { drawerOpen = false }
    BackHandler(enabled = screen == ClaudeScreen.Settings) { screen = ClaudeScreen.Chat }

    LaunchedEffect(error) {
        val err = error
        if (err != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearError()
        }
    }

    LaunchedEffect(screen, apiKey.isNotBlank()) {
        if (screen == ClaudeScreen.Chat && apiKey.isNotBlank() && models.isEmpty()) {
            viewModel.refreshModels()
        }
    }

    val selectedModel: OpenRouterModel? = models.firstOrNull { it.id == selectedModelId }

    Scaffold(
        containerColor = ClaudeCream,
        topBar = {
            if (screen == ClaudeScreen.Chat) {
                ClaudeTopBar(
                    onMenuClick = { drawerOpen = true },
                    onNewChat = {
                        viewModel.newChat()
                        screen = ClaudeScreen.Chat
                    },
                    onOverflowClick = { overflowOpen = true },
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            when (screen) {
                ClaudeScreen.Chat -> {
                    ClaudeChatScreen(
                        messages = messages,
                        generating = generating,
                        input = input,
                        onInputChange = { viewModel.updateInput(it) },
                        onSend = { text -> viewModel.send(text) },
                        onStop = { viewModel.stopGenerating() },
                        selectedModel = selectedModel,
                        onModelClick = { modelSheetOpen = true },
                        needsApiKey = apiKey.isBlank(),
                        onOpenSettings = { screen = ClaudeScreen.Settings },
                        onNotice = { message ->
                            scope.launch { snackbarHostState.showSnackbar(message) }
                        },
                    )
                }
                ClaudeScreen.Settings -> {
                    ClaudeSettingsScreen(
                        apiKey = apiKey,
                        onApiKeyChange = { key -> viewModel.setApiKey(key) },
                        models = models,
                        selectedModelId = selectedModelId,
                        onRefreshModels = { viewModel.refreshModels() },
                        onOpenModelPicker = { modelSheetOpen = true },
                        onBack = { screen = ClaudeScreen.Chat },
                    )
                }
            }
        }
    }

    ClaudeDrawer(
        open = drawerOpen,
        conversations = conversations,
        activeId = activeId,
        onNewChat = {
            viewModel.newChat()
            screen = ClaudeScreen.Chat
            drawerOpen = false
        },
        onSelectChat = { id ->
            viewModel.selectChat(id)
            screen = ClaudeScreen.Chat
            drawerOpen = false
        },
        onClose = { drawerOpen = false },
        onOpenSettings = {
            drawerOpen = false
            screen = ClaudeScreen.Settings
        },
    )

    ClaudeModelSheet(
        visible = modelSheetOpen,
        models = models,
        selectedModelId = selectedModelId,
        onSelect = { modelId ->
            viewModel.setSelectedModel(modelId)
            modelSheetOpen = false
        },
        onDismiss = { modelSheetOpen = false },
    )

    ClaudeOverflowMenu(
        open = overflowOpen,
        onDismiss = { overflowOpen = false },
        onNewChat = {
            overflowOpen = false
            viewModel.newChat()
            screen = ClaudeScreen.Chat
        },
        onOpenSettings = {
            overflowOpen = false
            screen = ClaudeScreen.Settings
        },
        onClearChat = {
            overflowOpen = false
            viewModel.clearConversation()
        },
    )
}

@Composable
fun ClaudeTopBar(
    onMenuClick: () -> Unit,
    onNewChat: () -> Unit,
    onOverflowClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(58.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onMenuClick),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Open menu",
                    tint = ClaudeDark,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.height(40.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNewChat),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddComment,
                        contentDescription = "New chat",
                        tint = ClaudeDark,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOverflowClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        tint = ClaudeDark,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ClaudeOverflowMenu(
    open: Boolean,
    onDismiss: () -> Unit,
    onNewChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearChat: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        DropdownMenu(
            expanded = open,
            onDismissRequest = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 52.dp, end = 12.dp),
        ) {
            DropdownMenuItem(text = { Text(text = "New chat") }, onClick = onNewChat)
            DropdownMenuItem(text = { Text(text = "Clear conversation") }, onClick = onClearChat)
            DropdownMenuItem(text = { Text(text = "Settings") }, onClick = onOpenSettings)
        }
    }
}
