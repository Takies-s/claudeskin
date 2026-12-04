package com.claudeskin.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.claudeskin.app.theme.ClaudeSerif
import com.claudeskin.app.theme.ClaudeSans
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.data.Project
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant

@Composable
fun ClaudeProjectsScreen(
    projects: List<Project>,
    conversations: List<Conversation>,
    onBack: (() -> Unit)? = null,
    onCreate: (String) -> Unit,
    onOpen: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onPin: (String) -> Unit = {},
) {
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Project?>(null) }
    var pinnedOnly by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val visible = remember(projects, pinnedOnly, query) {
        projectList(projects, pinnedOnly, query)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream),
    ) {
        ClaudeScreenHeader(title = "Projects", onBack = onBack)

        Text(
            text = "Group related chats into a project. Everything stays on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeMuted,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.size(14.dp))

        Row(modifier = Modifier.padding(horizontal = 20.dp)) {
            Surface(
                shape = CircleShape,
                color = ClaudeDark,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { creating = true },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "New project",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.size(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(false to "All", true to "Pinned").forEach { (pinned, label) ->
                val selected = pinnedOnly == pinned
                Surface(
                    shape = CircleShape,
                    color = if (selected) ClaudeDark else Color.Transparent,
                    border = if (selected) null else BorderStroke(1.dp, ClaudeOutline),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { pinnedOnly = pinned },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color.White else ClaudeMuted,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.size(10.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, ClaudeOutline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = ClaudeMuted,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                    cursorBrush = SolidColor(ClaudeOrange),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search projects",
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

        Spacer(modifier = Modifier.size(16.dp))

        if (projects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = ClaudeOutline,
                        modifier = Modifier.size(46.dp),
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(
                        text = "No projects yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ClaudeMuted,
                    )
                }
            }
        } else if (visible.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when {
                        query.isNotBlank() -> "No projects match \"${query.trim()}\""
                        pinnedOnly -> "Nothing pinned yet"
                        else -> "No projects yet"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = ClaudeMuted,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visible, key = { it.id }) { project ->
                    ProjectCard(
                        project = project,
                        chatCount = conversations.count { it.projectId == project.id },
                        onOpen = { onOpen(project.id) },
                        onRename = { renaming = project },
                        onDelete = { onDelete(project.id) },
                        onPin = { onPin(project.id) },
                    )
                }
            }
        }
    }

    if (creating) {
        NameDialog(
            title = "New project",
            initial = "",
            confirmLabel = "Create",
            onDismiss = { creating = false },
            onConfirm = { name ->
                creating = false
                onCreate(name)
            },
        )
    }

    renaming?.let { project ->
        NameDialog(
            title = "Rename project",
            initial = project.name,
            confirmLabel = "Save",
            onDismiss = { renaming = null },
            onConfirm = { name ->
                renaming = null
                onRename(project.id, name)
            },
        )
    }
}

/**
 * Pinned projects first, then most recently touched. The tabs and the search
 * box both narrow this same list.
 */
fun projectList(projects: List<Project>, pinnedOnly: Boolean = false, query: String = ""): List<Project> {
    val q = query.trim()
    return projects
        .filter { !pinnedOnly || it.pinned }
        .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
        .sortedWith(compareByDescending<Project> { it.pinned }.thenByDescending { it.updatedAt })
}

@Composable
fun ClaudeScreenHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = ClaudeDark,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = ClaudeDark,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onBack != null) 12.dp else 4.dp),
        )
        trailing?.invoke()
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    chatCount: Int,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit = {},
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ClaudeSurfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = ClaudeDark,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = ClaudeDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (project.pinned) {
                        Text(
                            text = "Pinned",
                            style = MaterialTheme.typography.labelSmall,
                            color = ClaudeOrange,
                        )
                        Text(
                            text = "  ·  ",
                            style = MaterialTheme.typography.labelSmall,
                            color = ClaudeMuted,
                        )
                    }
                    Text(
                        text = when (chatCount) {
                            0 -> "No chats"
                            1 -> "1 chat"
                            else -> "$chatCount chats"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                    )
                }
            }
            Box {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = "Project options",
                        tint = ClaudeMuted,
                        modifier = Modifier.size(19.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = Color(0xFFFCFBF8),
                ) {
                    DropdownMenuItem(
                        text = { Text(if (project.pinned) "Unpin" else "Pin", color = ClaudeDark) },
                        onClick = {
                            menuOpen = false
                            onPin()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Rename", color = ClaudeDark) },
                        onClick = {
                            menuOpen = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = ClaudeOrange) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun ClaudeProjectDetailScreen(
    project: Project,
    conversations: List<Conversation>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onNewChat: () -> Unit,
    onDeleteChat: (String) -> Unit,
) {
    val chats = conversations.filter { it.projectId == project.id }.sortedByDescending { it.updatedAt }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream),
    ) {
        ClaudeScreenHeader(title = project.name, onBack = onBack)

        Text(
            text = if (project.description.isBlank()) {
                "${chats.size} chat${if (chats.size == 1) "" else "s"} in this project"
            } else {
                project.description
            },
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeMuted,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.size(12.dp))

        Row(modifier = Modifier.padding(horizontal = 20.dp)) {
            Surface(
                shape = CircleShape,
                color = ClaudeOrange,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onNewChat),
            ) {
                Text(
                    text = "New chat here",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

        Spacer(modifier = Modifier.size(12.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 12.dp,
                end = 12.dp,
                bottom = 24.dp,
            ),
        ) {
            items(chats, key = { it.id }) { convo ->
                ConversationRow(
                    conversation = convo,
                    onClick = { onOpenChat(convo.id) },
                    onDelete = { onDeleteChat(convo.id) },
                )
            }
            if (chats.isEmpty()) {
                item {
                    Text(
                        text = "Start a chat to fill this project.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClaudeMuted,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ConversationRow(
    conversation: Conversation,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = conversation.title.ifBlank { "New chat" },
                style = MaterialTheme.typography.bodyLarge,
                color = ClaudeDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = relativeTime(conversation.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
            )
        }
        Text(
            text = "Delete",
            style = MaterialTheme.typography.labelSmall,
            color = ClaudeMuted,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDelete)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClaudeCream,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, color = ClaudeDark) },
        text = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, ClaudeOutline),
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it.take(80) },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = ClaudeDark,
                        fontSize = 16.sp,
                        fontFamily = ClaudeSans,
                    ),
                    cursorBrush = SolidColor(ClaudeOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    decorationBox = { inner ->
                        Box {
                            if (value.isEmpty()) {
                                Text("Name", color = ClaudeMuted)
                            }
                            inner()
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank(),
            ) {
                Text(confirmLabel, color = if (value.isBlank()) ClaudeMuted else ClaudeOrange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ClaudeMuted)
            }
        },
    )
}
