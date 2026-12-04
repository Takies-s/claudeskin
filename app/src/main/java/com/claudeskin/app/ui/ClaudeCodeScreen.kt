package com.claudeskin.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.CodeSession
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant

@Composable
fun ClaudeCodeScreen(
    sessions: List<CodeSession>,
    conversations: List<Conversation>,
    onCreateSession: (String, String, String, String) -> Unit,
    onOpenSession: (String) -> Unit,
    onRenameSession: (String, String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onEditInstructions: (String, String) -> Unit,
    onOpenChat: (String) -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<CodeSession?>(null) }
    var editingInstructions by remember { mutableStateOf<CodeSession?>(null) }

    val codingChats = remember(conversations) {
        conversations.filter { chat ->
            chat.messages.any { it.content.contains("```") }
        }
    }
    val codeChatIds = remember(sessions) {
        sessions.mapNotNull { it.conversationId }.toSet()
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
                title = "Code",
                trailing = {
                    Surface(
                        shape = CircleShape,
                        color = ClaudeDark,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { creating = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = "New session",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }
                    }
                },
            )
        }

        item {
            Text(
                text = "Sessions carry a repo, a branch and standing instructions that are sent with every message.",
                style = MaterialTheme.typography.bodyMedium,
                color = ClaudeMuted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        if (sessions.isEmpty()) {
            item { EmptySessions(onCreate = { creating = true }) }
        } else {
            items(sessions, key = { it.id }) { session ->
                SessionCard(
                    session = session,
                    hasChat = session.conversationId != null,
                    onOpen = { onOpenSession(session.id) },
                    onRename = { renaming = session },
                    onDelete = { onDeleteSession(session.id) },
                    onEditInstructions = { editingInstructions = session },
                )
            }
        }

        val looseChats = codingChats.filterNot { it.id in codeChatIds }
        if (looseChats.isNotEmpty()) {
            item {
                Text(
                    text = "Code chats",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    ),
                    color = ClaudeMuted,
                    modifier = Modifier.padding(top = 10.dp, start = 4.dp),
                )
            }
            items(looseChats.take(6), key = { it.id }) { chat ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ClaudeOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenChat(chat.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = ClaudeDark,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = chat.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ClaudeDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = relativeTime(chat.updatedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = ClaudeMuted,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Claude Code runs on Anthropic's cloud, so sessions that start on your " +
                    "desktop can't be controlled from this local skin. Use the official app for those.",
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            )
        }
    }

    if (creating) {
        NewSessionDialog(
            onDismiss = { creating = false },
            onCreate = { title, repo, branch, instructions ->
                onCreateSession(title, repo, branch, instructions)
                creating = false
            },
        )
    }

    editingInstructions?.let { session ->
        InstructionsDialog(
            initial = session.instructions.orEmpty(),
            onDismiss = { editingInstructions = null },
            onConfirm = { text ->
                onEditInstructions(session.id, text)
                editingInstructions = null
            },
        )
    }

    renaming?.let { session ->
        NameDialog(
            title = "Rename session",
            initial = session.title,
            confirmLabel = "Save",
            onDismiss = { renaming = null },
            onConfirm = { name ->
                onRenameSession(session.id, name)
                renaming = null
            },
        )
    }
}

@Composable
private fun EmptySessions(onCreate: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ClaudeSurfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = null,
                        tint = ClaudeDark,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                    text = "No sessions yet",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ClaudeDark,
                )
            }
            Text(
                text = "Start one for the repo you're poking at. Claude gets the repo and branch " +
                    "up front, and the chat stays attached to the session.",
                style = MaterialTheme.typography.bodyMedium,
                color = ClaudeMuted,
                modifier = Modifier.padding(top = 10.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ClaudeSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onCreate),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = ClaudeDark,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = "Start a coding session",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClaudeDark,
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: CodeSession,
    hasChat: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onEditInstructions: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ClaudeDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = "Session options",
                        tint = ClaudeMuted,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable { menu = true }
                            .padding(4.dp),
                    )
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Instructions") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menu = false
                                onEditInstructions()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menu = false
                                onRename()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menu = false
                                onDelete()
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.size(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SessionChip(text = session.repo.ifBlank { "No repo" }, icon = true)
                SessionChip(text = session.branch.ifBlank { "main" })
            }
            Spacer(modifier = Modifier.size(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (hasChat) "Continue chat" else "Start session",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClaudeOrange,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = relativeTime(session.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                )
            }
        }
    }
}

@Composable
private fun SessionChip(text: String, icon: Boolean = false) {
    Surface(shape = CircleShape, color = ClaudeSurfaceVariant) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = ClaudeMuted,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NewSessionDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var repo by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("main") }
    var instructions by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClaudeCream,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "New session",
                style = MaterialTheme.typography.titleLarge,
                color = ClaudeDark,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogField(value = title, onValueChange = { title = it }, placeholder = "What are you working on?")
                DialogField(value = repo, onValueChange = { repo = it }, placeholder = "Repo (owner/name), optional")
                DialogField(value = branch, onValueChange = { branch = it }, placeholder = "Branch")
                DialogField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    placeholder = "Standing instructions, optional (stack, conventions…)",
                    singleLine = false,
                )
                HorizontalDivider(color = ClaudeOutline)
                Text(
                    text = "The repo, branch and instructions are sent with every message in this session's chat.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onCreate(title, repo, branch, instructions) },
            ) {
                Text("Start", color = if (title.isNotBlank()) ClaudeOrange else ClaudeMuted)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ClaudeMuted)
            }
        },
    )
}

@Composable
private fun DialogField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
            cursorBrush = SolidColor(ClaudeOrange),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (singleLine) Modifier else Modifier.height(84.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClaudeMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun InstructionsDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClaudeCream,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Standing instructions",
                style = MaterialTheme.typography.titleLarge,
                color = ClaudeDark,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogField(
                    value = value,
                    onValueChange = { value = it },
                    placeholder = "Stack, conventions, what to focus on…",
                    singleLine = false,
                )
                Text(
                    text = "Sent to the model with every message in this session, like a CLAUDE.md.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank(),
            ) {
                Text("Save", color = if (value.isBlank()) ClaudeMuted else ClaudeOrange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ClaudeMuted)
            }
        },
    )
}
