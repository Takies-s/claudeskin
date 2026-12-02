package com.claudeskin.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOutline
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
                    overflowOpen = overflowOpen,
                    onOverflowClick = { overflowOpen = !overflowOpen },
                    onOverflowDismiss = { overflowOpen = false },
                    canClear = messages.isNotEmpty(),
                    onClearChat = {
                        overflowOpen = false
                        viewModel.clearConversation()
                    },
                    onOpenSettings = {
                        overflowOpen = false
                        screen = ClaudeScreen.Settings
                    },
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
                        onRetry = { id -> viewModel.retry(id) },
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
        onRefreshModels = { viewModel.refreshModels() },
        onDismiss = { modelSheetOpen = false },
    )
}

@Composable
fun ClaudeTopBar(
    onMenuClick: () -> Unit,
    onNewChat: () -> Unit,
    overflowOpen: Boolean,
    onOverflowClick: () -> Unit,
    onOverflowDismiss: () -> Unit,
    canClear: Boolean,
    onClearChat: () -> Unit,
    onOpenSettings: () -> Unit,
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
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClick = onMenuClick),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ClaudeMenuGlyph(modifier = Modifier.size(19.dp))
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.height(44.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNewChat),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddComment,
                        contentDescription = "New chat",
                        tint = ClaudeDark,
                        modifier = Modifier.size(21.dp),
                    )
                }

                Box {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOverflowClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreHoriz,
                            contentDescription = "More options",
                            tint = ClaudeDark,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    ClaudeOverflowMenu(
                        open = overflowOpen,
                        onDismiss = onOverflowDismiss,
                        canClear = canClear,
                        onNewChat = {
                            onOverflowDismiss()
                            onNewChat()
                        },
                        onClearChat = onClearChat,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        }
    }
}

/** Three hand-drawn-feeling rules, matching the reference hamburger. */
@Composable
private fun ClaudeMenuGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = h * 0.11f
        val xs = w * 0.08f
        val topLen = w * 0.76f
        val midLen = w * 0.84f
        val botLen = w * 0.64f
        drawLine(
            color = ClaudeDark,
            start = Offset(xs, h * 0.22f),
            end = Offset(xs + topLen, h * 0.22f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = ClaudeDark,
            start = Offset(xs, h * 0.5f),
            end = Offset(xs + midLen, h * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = ClaudeDark,
            start = Offset(xs, h * 0.78f),
            end = Offset(xs + botLen, h * 0.78f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ClaudeOverflowMenu(
    open: Boolean,
    onDismiss: () -> Unit,
    canClear: Boolean,
    onNewChat: () -> Unit,
    onClearChat: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (!open) return

    val density = LocalDensity.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, with(density) { 48.dp.roundToPx() }),
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(animationSpec = tween(110)) +
                scaleIn(
                    animationSpec = tween(130),
                    initialScale = 0.93f,
                    transformOrigin = TransformOrigin(1f, 0f),
                ),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFCFBF8),
                border = BorderStroke(1.dp, ClaudeOutline),
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .width(236.dp)
                        .padding(vertical = 6.dp),
                ) {
                    OverflowMenuRow(
                        icon = Icons.Filled.AddComment,
                        label = "New chat",
                        onClick = onNewChat,
                    )
                    OverflowMenuRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Clear conversation",
                        enabled = canClear,
                        onClick = onClearChat,
                    )
                    HorizontalDivider(
                        color = ClaudeOutline,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                    OverflowMenuRow(
                        icon = Icons.Outlined.Settings,
                        label = "Settings",
                        onClick = onOpenSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun OverflowMenuRow(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .alpha(if (enabled) 1f else 0.38f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ClaudeDark,
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = ClaudeDark,
        )
    }
}
