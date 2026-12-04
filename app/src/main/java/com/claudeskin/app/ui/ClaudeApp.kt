package com.claudeskin.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.outlined.MoreHoriz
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.claudeskin.app.data.ConnectorId
import com.claudeskin.app.data.MediaStore
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.data.Provider
import com.claudeskin.app.data.artifactsOf
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeSans
import com.claudeskin.app.theme.ClaudeSerif
import com.claudeskin.app.theme.LocalAssistantFont
import com.claudeskin.app.theme.ClaudeOutline
import kotlinx.coroutines.launch

/** Screens that stack on top of the tab pager. */
private sealed interface Pushed {
    data object Settings : Pushed
    data object Connectors : Pushed
    data object Skills : Pushed
    data class ProjectChats(val projectId: String) : Pushed
}

@Composable
fun ClaudeApp() {
    val viewModel: ClaudeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    val conversations by viewModel.conversations.collectAsState()
    val projects by viewModel.projects.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val activeProjectId by viewModel.activeProjectId.collectAsState()
    val activeId by viewModel.activeId.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val generating by viewModel.generating.collectAsState()
    val input by viewModel.input.collectAsState()
    val pendingAttachments by viewModel.pendingAttachments.collectAsState()
    val models by viewModel.models.collectAsState()
    val selectedModelId by viewModel.selectedModelId.collectAsState()
    val apiKey by viewModel.apiKey.collectAsState()
    val provider by viewModel.provider.collectAsState()
    val baseUrl by viewModel.baseUrl.collectAsState()
    val responseSerif by viewModel.responseSerif.collectAsState()
    val error by viewModel.error.collectAsState()
    val effort by viewModel.effort.collectAsState()
    val maxNudgeDismissed by viewModel.maxNudgeDismissed.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val activeSessionId by viewModel.activeSessionId.collectAsState()
    val connectors by viewModel.connectors.collectAsState()
    val skills by viewModel.skills.collectAsState()
    val systemPrompt by viewModel.systemPrompt.collectAsState()

    var tab by remember { mutableStateOf(Tab.Chat) }
    var pushed by remember { mutableStateOf<Pushed?>(null) }
    var drawerOpen by remember { mutableStateOf(false) }
    var modelSheetOpen by remember { mutableStateOf(false) }
    var plusOpen by remember { mutableStateOf(false) }
    var effortOpen by remember { mutableStateOf(false) }
    var recentTab by remember { mutableStateOf<Tab?>(null) }
    var overflowOpen by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { Tab.entries.size })
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun notice(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun goTo(target: Tab) {
        scope.launch { pagerState.animateScrollToPage(target.ordinal) }
    }

    LaunchedEffect(pagerState.currentPage) {
        tab = Tab.entries[pagerState.currentPage]
    }

    // Photo picker, camera and text files all feed the same composer.
    val photos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MediaStore.MAX_IMAGES),
    ) { uris ->
        val room = MediaStore.MAX_IMAGES - pendingAttachments.size
        uris.take(room).forEach { viewModel.addAttachment(it) }
        if (uris.size > room) notice("You can attach up to ${MediaStore.MAX_IMAGES} images.")
    }

    val camera = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap: Bitmap? ->
        if (bitmap != null) viewModel.addAttachment(bitmap)
    }

    val files = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = MediaStore.readText(appContext, uri)
        if (text.isNullOrBlank()) {
            notice("That file isn't plain text. Try a .txt, .md or .json file.")
        } else {
            val merged = if (input.isBlank()) text else "${input.trimEnd()}\n\n$text"
            viewModel.updateInput(merged)
            notice("Added the file's text to your message.")
        }
    }

    BackHandler(enabled = drawerOpen) { drawerOpen = false }
    BackHandler(enabled = !drawerOpen && pushed != null) { pushed = null }
    BackHandler(enabled = !drawerOpen && pushed == null && tab != Tab.Chat) {
        goTo(Tab.Chat)
    }

    LaunchedEffect(error) {
        val err = error
        if (err != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearError()
        }
    }

    val selectedModel: OpenRouterModel? = models.firstOrNull { it.id == selectedModelId }

    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    Scaffold(
        containerColor = ClaudeCream,
        topBar = {
            if (pushed == null && tab == Tab.Chat) {
                ClaudeTopBar(
                    onMenuClick = { drawerOpen = true },
                    onNewChat = {
                        viewModel.newChat(projectId = null)
                        goTo(Tab.Chat)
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
                        pushed = Pushed.Settings
                    },
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = pushed == null && !imeVisible,
                enter = slideInVertically(ClaudeMotion.spatial()) { it / 2 } +
                    fadeIn(ClaudeMotion.fastEffects()),
                exit = slideOutVertically(ClaudeMotion.spatial()) { it / 2 } +
                    fadeOut(ClaudeMotion.fastEffects()),
            ) {
                ClaudeTabBar(
                    selected = tab,
                    onSelect = { goTo(it) },
                    onLongPress = { recentTab = it },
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
            val screen = pushed
            if (screen != null) {
                when (current@ screen) {
                    is Pushed.Settings -> {
                        ClaudeSettingsScreen(
                            provider = provider,
                            apiKey = apiKey,
                            userName = userName,
                            onUserNameChange = { name -> viewModel.setUserName(name) },
                            baseUrl = baseUrl,
                            onProviderChange = { viewModel.setProvider(it) },
                            onApiKeyChange = { key -> viewModel.setApiKey(key) },
                            onBaseUrlChange = { url -> viewModel.setBaseUrl(url) },
                            models = models,
                            selectedModelId = selectedModelId,
                            onRefreshModels = { viewModel.refreshModels() },
                            onOpenModelPicker = { modelSheetOpen = true },
                            onBack = { pushed = null },
                            responseSerif = responseSerif,
                            onResponseFontChange = { viewModel.setResponseFont(it) },
                            systemPrompt = systemPrompt,
                            onSystemPromptChange = { viewModel.setSystemPrompt(it) },
                            onSystemPromptReset = { viewModel.resetSystemPrompt() },
                        )
                    }

                    is Pushed.Connectors -> {
                        ClaudeConnectorsScreen(
                            connectors = connectors,
                            onBack = { pushed = null },
                            onConnect = { id, credential, extra ->
                                when (id) {
                                    ConnectorId.GitHub -> viewModel.connectGitHub(credential)
                                    ConnectorId.GoogleDrive -> viewModel.connectGoogleDrive(credential)
                                    ConnectorId.Mcp -> viewModel.connectMcp(credential, extra, "")
                                }
                            },
                            onDisconnect = { viewModel.disconnectConnector(it) },
                            githubRepos = { viewModel.githubRepos() },
                            githubTree = { repo, branch -> viewModel.githubTree(repo, branch) },
                            githubFile = { repo, path, branch ->
                                viewModel.githubFile(repo, path, branch)
                            },
                            driveFiles = { viewModel.driveFiles() },
                            driveFile = { viewModel.driveFile(it) },
                            mcpTools = { viewModel.mcpTools() },
                            mcpCall = { session, tool, args ->
                                viewModel.mcpCall(session, tool, args)
                            },
                            onAttach = { text ->
                                val merged = if (input.isBlank()) text else "${input.trimEnd()}\n\n$text"
                                viewModel.updateInput(merged)
                                pushed = null
                                notice("Added the file's text to your message.")
                            },
                        )
                    }

                    is Pushed.Skills -> {
                        ClaudeSkillsScreen(
                            skills = skills,
                            onBack = { pushed = null },
                            onAdd = { name, body ->
                                viewModel.addSkill(name, body)
                            },
                            onRename = { id, name, body ->
                                viewModel.renameSkill(id, name, body)
                            },
                            onDelete = { viewModel.deleteSkill(it) },
                            onToggle = { viewModel.toggleSkill(it) },
                        )
                    }

                    is Pushed.ProjectChats -> {
                        val project = projects.firstOrNull { it.id == screen.projectId }
                        if (project == null) {
                            pushed = null
                        } else {
                            ClaudeProjectDetailScreen(
                                project = project,
                                conversations = conversations,
                                onBack = { pushed = null },
                                onOpenChat = { id ->
                                    viewModel.selectChat(id)
                                    pushed = null
                                    goTo(Tab.Chat)
                                },
                                onNewChat = {
                                    viewModel.newChat(projectId = project.id)
                                    pushed = null
                                    goTo(Tab.Chat)
                                },
                                onDeleteChat = { viewModel.deleteConversation(it) },
                            )
                        }
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                ) { page ->
                    when (Tab.entries[page]) {
                        Tab.Chat -> CompositionLocalProvider(
                            LocalAssistantFont provides if (responseSerif) ClaudeSerif else ClaudeSans,
                        ) {
                        ClaudeChatScreen(
                            messages = messages,
                            generating = generating,
                            input = input,
                            pendingAttachments = pendingAttachments,
                            onInputChange = { viewModel.updateInput(it) },
                            onSend = { text -> viewModel.send(text) },
                            onStop = { viewModel.stopGenerating() },
                            onRetry = { id -> viewModel.retry(id) },
                            selectedModel = selectedModel,
                            onModelClick = { modelSheetOpen = true },
                            needsApiKey = apiKey.isBlank() && provider.requiresKey,
                            onOpenSettings = { pushed = Pushed.Settings },
                            onNotice = { notice(it) },
                            onOpenPlus = { plusOpen = true },
                            onRemoveAttachment = { viewModel.removeAttachment(it) },
                            activeProjectName = projects.firstOrNull { it.id == activeProjectId }?.name,
                            greetingName = userName,
                            onUseMaxEffort = {
                                viewModel.useMaxEffort()
                                notice("Max thinking on for ${selectedModel?.name ?: "this model"}.")
                            },
                            onDismissMaxNudge = {
                                selectedModel?.let { viewModel.dismissMaxNudge(it.id) }
                            },
                            maxNudgeVisible = selectedModel?.supportsMaxEffort == true &&
                                effort != Effort.Max &&
                                selectedModel?.id !in maxNudgeDismissed,
                            maxNudgeModelName = selectedModel
                                ?.name
                                ?.substringAfter(": ", selectedModel.name),
                            onModelLongPress = { effortOpen = true },
                            activeSession = sessions.firstOrNull { it.id == activeSessionId }
                                ?.let { session ->
                                    listOfNotNull(
                                        session.title.ifBlank { null },
                                        session.repo.ifBlank { null },
                                        session.branch.takeIf { it.isNotBlank() && it != "main" },
                                    ).joinToString(" · ")
                                },
                            onLeaveSession = { viewModel.leaveSession() },
                            returning = conversations.isNotEmpty(),
                            effortLabel = effort.label,
                        )
                        }

                        Tab.Projects -> ClaudeProjectsScreen(
                            projects = projects,
                            conversations = conversations,
                            onCreate = { name ->
                                viewModel.createProject(name)?.let {
                                    pushed = Pushed.ProjectChats(it)
                                }
                            },
                            onOpen = { id -> pushed = Pushed.ProjectChats(id) },
                            onRename = { id, name -> viewModel.renameProject(id, name) },
                            onDelete = { id -> viewModel.deleteProject(id) },
                            onPin = { id -> viewModel.toggleProjectPin(id) },
                        )

                        Tab.Code -> ClaudeCodeScreen(
                            sessions = sessions,
                            conversations = conversations,
                            onCreateSession = { title, repo, branch, instructions ->
                                viewModel.createSession(title, repo, branch, instructions)?.let {
                                    viewModel.openSession(it.id)
                                    goTo(Tab.Chat)
                                }
                            },
                            onOpenSession = { id ->
                                viewModel.openSession(id)
                                goTo(Tab.Chat)
                            },
                            onRenameSession = { id, title -> viewModel.renameSession(id, title) },
                            onDeleteSession = { id -> viewModel.deleteSession(id) },
                            onEditInstructions = { id, text -> viewModel.editInstructions(id, text) },
                            onOpenChat = { id ->
                                viewModel.selectChat(id)
                                goTo(Tab.Chat)
                            },
                        )

                        Tab.Artifacts -> ClaudeArtifactsScreen(
                            conversations = conversations,
                            onOpenConversation = { id ->
                                viewModel.selectChat(id)
                                goTo(Tab.Chat)
                            },
                        )
                    }
                }
            }
        }
    }

    ClaudeDrawer(
        open = drawerOpen,
        conversations = conversations,
        activeId = activeId,
        onNewChat = {
            viewModel.newChat(projectId = null)
            goTo(Tab.Chat)
            drawerOpen = false
        },
        onSelectChat = { id ->
            viewModel.selectChat(id)
            goTo(Tab.Chat)
            drawerOpen = false
        },
        onClose = { drawerOpen = false },
        onOpenSettings = {
            drawerOpen = false
            pushed = Pushed.Settings
        },
        onRenameChat = { id, title -> viewModel.renameConversation(id, title) },
        onDeleteChat = { id -> viewModel.deleteConversation(id) },
    )

    ClaudeModelSheet(
        visible = modelSheetOpen,
        models = models,
        selectedModelId = selectedModelId,
        providerLabel = provider.label,
        warnOnPaid = provider.billsAccount,
        onSelect = { modelId ->
            viewModel.setSelectedModel(modelId)
            modelSheetOpen = false
        },
        onRefreshModels = { viewModel.refreshModels() },
        onDismiss = { modelSheetOpen = false },
    )

    if (plusOpen) {
        ClaudePlusSheet(
            onDismiss = { plusOpen = false },
            onCamera = {
                plusOpen = false
                camera.launch(null)
            },
            onPhotos = {
                plusOpen = false
                photos.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onFiles = {
                plusOpen = false
                files.launch(
                    arrayOf(
                        "text/*",
                        "text/markdown",
                        "text/x-markdown",
                        "application/json",
                        "application/xml",
                        "application/yaml",
                        "application/toml",
                        "text/csv",
                    ),
                )
            },
            onProjects = {
                plusOpen = false
                goTo(Tab.Projects)
            },
            onConnectors = {
                plusOpen = false
                pushed = Pushed.Connectors
            },
            onSkills = {
                plusOpen = false
                pushed = Pushed.Skills
            },
            onModel = {
                plusOpen = false
                modelSheetOpen = true
            },
            onUnavailable = { notice(it) },
        )
    }

    if (effortOpen) {
        ClaudeEffortSheet(
            effort = effort,
            onSelect = { option ->
                viewModel.setEffort(option)
                effortOpen = false
                notice("Effort set to ${option.label.lowercase()}.")
            },
            supportedEfforts = selectedModel?.supportedEfforts ?: emptyList(),
            onDismiss = { effortOpen = false },
        )
    }

    recentTab?.let { activeTab ->
        val rows = when (activeTab) {
            Tab.Chat -> conversations.take(6).map {
                RecentRow(it.id, it.title, relativeTime(it.updatedAt))
            }

            Tab.Projects -> projects.take(6).map { RecentRow(it.id, it.name) }

            Tab.Code -> conversations
                .filter { chat -> chat.messages.any { it.content.contains("```") } }
                .take(6)
                .map { RecentRow(it.id, it.title, relativeTime(it.updatedAt)) }

            Tab.Artifacts -> artifactsOf(conversations).take(6).map { artifact ->
                RecentRow(
                    id = artifact.conversationId,
                    title = artifact.conversationTitle,
                    meta = artifact.language?.ifBlank { "text" } ?: "text",
                )
            }
        }

        ClaudeRecentSheet(
            tab = activeTab,
            rows = rows,
            onDismiss = { recentTab = null },
            onOpen = { id ->
                recentTab = null
                when (activeTab) {
                    Tab.Projects -> pushed = Pushed.ProjectChats(id)
                    else -> {
                        viewModel.selectChat(id)
                        goTo(Tab.Chat)
                    }
                }
            },
        )
    }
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
            shape = RoundedCornerShape(15.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(15.dp))
                .clickable(onClick = onMenuClick),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ClaudeIcons.Hamburger,
                    contentDescription = "Open sidebar",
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
                        imageVector = ClaudeIcons.Compose,
                        contentDescription = "New chat",
                        tint = ClaudeDark,
                        modifier = Modifier.size(20.dp),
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
                            imageVector = Icons.Outlined.MoreHoriz,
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
            enter = fadeIn(animationSpec = ClaudeMotion.menuFade) +
                scaleIn(
                    animationSpec = ClaudeMotion.enter(),
                    initialScale = 0.9f,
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
