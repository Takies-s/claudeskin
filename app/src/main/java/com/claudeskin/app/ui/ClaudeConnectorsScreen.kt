package com.claudeskin.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.ConnectorEntry
import com.claudeskin.app.data.ConnectorId
import com.claudeskin.app.data.ConnectorRepo
import com.claudeskin.app.data.McpTool
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant
import kotlinx.coroutines.launch

/**
 * Connectors: bring-your-own credentials for GitHub and Google Drive. Files are
 * attached by merging their text into the message, like the on-device file flow.
 */
@Composable
fun ClaudeConnectorsScreen(
    connectors: Map<ConnectorId, String>,
    onBack: () -> Unit,
    onConnect: suspend (ConnectorId, String, String) -> String,
    onDisconnect: (ConnectorId) -> Unit,
    githubRepos: suspend () -> List<ConnectorRepo>,
    githubTree: suspend (String, String) -> List<String>,
    githubFile: suspend (String, String, String) -> String?,
    driveFiles: suspend () -> List<ConnectorEntry>,
    driveFile: suspend (ConnectorEntry) -> String,
    mcpTools: suspend () -> Pair<String?, List<McpTool>>,
    mcpCall: suspend (String?, McpTool, String) -> String,
    onAttach: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf<ConnectorId?>(null) }
    var credential by remember { mutableStateOf("") }
    var extra by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var repos by remember { mutableStateOf<List<ConnectorRepo>?>(null) }
    var selectedRepo by remember { mutableStateOf<ConnectorRepo?>(null) }
    var branch by remember { mutableStateOf("") }
    var paths by remember { mutableStateOf<List<String>?>(null) }
    var driveList by remember { mutableStateOf<List<ConnectorEntry>?>(null) }
    var tools by remember { mutableStateOf<List<McpTool>?>(null) }
    var toolSession by remember { mutableStateOf<String?>(null) }
    var toolDialog by remember { mutableStateOf<McpTool?>(null) }
    var toolArgs by remember { mutableStateOf("{}") }

    fun loadFor(id: ConnectorId) {
        scope.launch {
            loading = true
            error = null
            try {
                when (id) {
                    ConnectorId.GitHub -> repos = githubRepos()
                    ConnectorId.GoogleDrive -> driveList = driveFiles()
                    ConnectorId.Mcp -> {
                        val (session, list) = mcpTools()
                        toolSession = session
                        tools = list
                    }
                }
            } catch (e: Exception) {
                error = e.message
            } finally {
                loading = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ClaudeScreenHeader(
                title = when (open) {
                    null -> "Connectors"
                    else -> open!!.label
                },
                onBack = {
                    when {
                        open == null -> onBack()
                        paths != null -> paths = null
                        selectedRepo != null -> selectedRepo = null
                        else -> open = null
                    }
                },
            )
        }

        val id = open
        when {
            id == null -> {
                item {
                    Text(
                        text = "Attach your own files from GitHub or Google Drive, or wire up any " +
                            "custom MCP server. Credentials stay on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClaudeMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                items(ConnectorId.entries.toList()) { connector ->
                    ConnectorCard(
                        id = connector,
                        account = connectors[connector],
                        onOpen = {
                            open = connector
                            loadFor(connector)
                        },
                        onDisconnect = {
                            onDisconnect(connector)
                            repos = null
                            driveList = null
                            tools = null
                        },
                    )
                }
            }

            connectors[id] == null -> {
                item {
                    ConnectForm(
                        id = id,
                        credential = credential,
                        extra = extra,
                        onCredentialChange = { credential = it },
                        onExtraChange = { extra = it },
                        loading = loading,
                        error = error,
                        onConnect = {
                            scope.launch {
                                loading = true
                                error = null
                                try {
                                    onConnect(id, credential, extra)
                                    loadFor(id)
                                } catch (e: Exception) {
                                    error = e.message
                                } finally {
                                    loading = false
                                }
                            }
                        },
                    )
                }
            }

            id == ConnectorId.GitHub && selectedRepo == null -> {
                if (error != null) {
                    item { ErrorNote(error!!) }
                }
                if (loading && repos == null) {
                    item { LoadingNote() }
                }
                val list = repos.orEmpty()
                items(list, key = { it.fullName }) { repo ->
                    ListRow(
                        title = repo.fullName,
                        subtitle = repo.defaultBranch + if (repo.isPrivate) " · private" else "",
                        onClick = {
                            selectedRepo = repo
                            branch = repo.defaultBranch
                            paths = null
                            error = null
                            scope.launch {
                                loading = true
                                try {
                                    paths = githubTree(repo.fullName, repo.defaultBranch)
                                } catch (e: Exception) {
                                    error = e.message
                                } finally {
                                    loading = false
                                }
                            }
                        },
                    )
                }
            }

            id == ConnectorId.GitHub -> {
                val repo = selectedRepo
                if (error != null) item { ErrorNote(error!!) }
                if (loading && paths == null) item { LoadingNote() }
                items(paths.orEmpty(), key = { it }) { path ->
                    ListRow(
                        title = path.substringAfterLast('/'),
                        subtitle = path,
                        icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
                        onClick = {
                            if (repo != null) {
                                scope.launch {
                                    loading = true
                                    error = null
                                    try {
                                        val text = githubFile(repo.fullName, path, branch)
                                        if (text == null) {
                                            error = "$path isn't readable text."
                                        } else {
                                            onAttach(text)
                                        }
                                    } catch (e: Exception) {
                                        error = e.message
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        },
                    )
                }
            }

            id == ConnectorId.GoogleDrive -> {
                if (error != null) item { ErrorNote(error!!) }
                if (loading && driveList == null) item { LoadingNote() }
                items(driveList.orEmpty(), key = { it.id }) { file ->
                    ListRow(
                        title = file.name,
                        subtitle = if (file.isText) "Tap to attach" else "Not a text file",
                        icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
                        onClick = {
                            scope.launch {
                                loading = true
                                error = null
                                try {
                                    onAttach(driveFile(file))
                                } catch (e: Exception) {
                                    error = e.message
                                } finally {
                                    loading = false
                                }
                            }
                        },
                    )
                }
            }

            id == ConnectorId.Mcp -> {
                if (error != null) item { ErrorNote(error!!) }
                if (loading && tools == null) item { LoadingNote() }
                val list = tools.orEmpty()
                if (list.isEmpty() && !loading && error == null) {
                    item {
                        Text(
                            text = "This server didn't expose any tools.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClaudeMuted,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
                items(list, key = { it.name }) { tool ->
                    ListRow(
                        title = tool.name,
                        subtitle = tool.description.ifBlank { tool.argsHint },
                        icon = Icons.Outlined.Build,
                        onClick = {
                            toolArgs = "{}"
                            toolDialog = tool
                        },
                    )
                }
            }
        }
    }

    toolDialog?.let { tool ->
        AlertDialog(
            onDismissRequest = { toolDialog = null },
            containerColor = ClaudeCream,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = ClaudeDark,
                )
            },
            text = {
                Column {
                    if (tool.description.isNotBlank()) {
                        Text(
                            text = tool.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = ClaudeMuted,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Text(
                        text = "Arguments (JSON) — expected: ${tool.argsHint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        BasicTextField(
                            value = toolArgs,
                            onValueChange = { toolArgs = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                            cursorBrush = SolidColor(ClaudeOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val args = toolArgs
                    val session = toolSession
                    toolDialog = null
                    scope.launch {
                        loading = true
                        error = null
                        try {
                            onAttach(mcpCall(session, tool, args))
                        } catch (e: Exception) {
                            error = e.message
                        } finally {
                            loading = false
                        }
                    }
                }) { Text(text = "Run", color = ClaudeOrange) }
            },
            dismissButton = {
                TextButton(onClick = { toolDialog = null }) {
                    Text(text = "Cancel", color = ClaudeMuted)
                }
            },
        )
    }
}

@Composable
private fun ConnectorCard(
    id: ConnectorId,
    account: String?,
    onOpen: () -> Unit,
    onDisconnect: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ClaudeSurfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Cloud,
                    contentDescription = null,
                    tint = ClaudeDark,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = id.label,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ClaudeDark,
                )
                Text(
                    text = account ?: id.blurb,
                    style = MaterialTheme.typography.bodySmall,
                    color = ClaudeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (account != null) {
                Icon(
                    imageVector = Icons.Outlined.LinkOff,
                    contentDescription = "Disconnect ${id.label}",
                    tint = ClaudeMuted,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDisconnect)
                        .padding(5.dp),
                )
            }
        }
    }
}

@Composable
private fun ConnectForm(
    id: ConnectorId,
    credential: String,
    extra: String,
    onCredentialChange: (String) -> Unit,
    onExtraChange: (String) -> Unit,
    loading: Boolean,
    error: String?,
    onConnect: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = when (id) {
                ConnectorId.GitHub ->
                    "Paste a personal access token. Create one at github.com/settings/tokens " +
                        "with the \"repo\" scope (\"Contents: read\" for fine-grained tokens)."

                ConnectorId.GoogleDrive ->
                    "Paste a Google Drive OAuth access token with the drive.readonly scope. " +
                        "Tokens expire — connect again with a fresh one when that happens."

                ConnectorId.Mcp ->
                    "Paste the server's Streamable-HTTP endpoint (https://…/mcp). " +
                        "An Authorization bearer token is optional."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeMuted,
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            BasicTextField(
                value = credential,
                onValueChange = onCredentialChange,
                singleLine = true,
                visualTransformation = if (id == ConnectorId.Mcp) VisualTransformation.None else CredentialVisualTransformation,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                cursorBrush = SolidColor(ClaudeOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                decorationBox = { inner ->
                    Box {
                        if (credential.isEmpty()) {
                            Text(
                                text = when (id) {
                                    ConnectorId.GitHub -> "ghp_…"
                                    ConnectorId.GoogleDrive -> "ya29.…"
                                    ConnectorId.Mcp -> "https://example.com/mcp"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClaudeMuted,
                            )
                        }
                        inner()
                    }
                },
            )
        }
        if (id == ConnectorId.Mcp) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicTextField(
                    value = extra,
                    onValueChange = onExtraChange,
                    singleLine = true,
                    visualTransformation = CredentialVisualTransformation,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                    cursorBrush = SolidColor(ClaudeOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        Box {
                            if (extra.isEmpty()) {
                                Text(
                                    text = "Bearer token (optional)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ClaudeMuted,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
        }
        if (error != null) ErrorNote(error)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (credential.isBlank()) ClaudeSurfaceVariant else ClaudeOrange,
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = credential.isNotBlank() && !loading, onClick = onConnect),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (loading) "Checking…" else "Connect ${id.label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (credential.isBlank()) ClaudeMuted else Color.White,
                )
            }
        }
    }
}

/** Shows the first and last characters so a pasted token is recognisable, not readable. */
private val CredentialVisualTransformation = VisualTransformation { text ->
    val masked = text.text.mapIndexed { index, c ->
        if (index < 4 || index >= text.text.length - 2) c else '•'
    }.joinToString("")
    TransformedText(androidx.compose.ui.text.AnnotatedString(masked), OffsetMapping.Identity)
}

@Composable
private fun ListRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Folder,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ClaudeDark,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = ClaudeDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank() && subtitle != title) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingNote() {
    Text(
        text = "Loading…",
        style = MaterialTheme.typography.bodyMedium,
        color = ClaudeMuted,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun ErrorNote(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ClaudeSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = ClaudeDark,
            modifier = Modifier.padding(12.dp),
        )
    }
}
